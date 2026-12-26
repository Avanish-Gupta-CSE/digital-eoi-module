package com.uco.eoi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

/**
 * Signing in: the bank SSO token, the dev one-time password, and a wrong password.
 *
 * The HRMS schema is empty here, so the lookup finds no officer and the dev
 * stand-in officer is used. That is the laptop case.
 */
class AuthControllerTest {

    @Test
    @DisplayName("Scale 1 to 3 is maker, 4 and above or executive is checker, no scale gets nothing")
    void roleComesFromTheScale() {
        for (String scale : new String[] {"I", "II", "III", "3", "JMGS-I"}) {
            assertThat(HrmsLookupService.roleFor(scale, "OFF")).isEqualTo(StaffPrincipal.MAKER);
        }
        for (String scale : new String[] {"IV", "V", "VII", "4", "SMGS-IV"}) {
            assertThat(HrmsLookupService.roleFor(scale, "OFF")).isEqualTo(StaffPrincipal.CHECKER);
        }
        assertThat(HrmsLookupService.roleFor(null, "EXEC")).isEqualTo(StaffPrincipal.CHECKER);
        assertThat(HrmsLookupService.roleFor("", "CLERK")).isNull();
    }

    @Test
    @DisplayName("HRMS: today's posting wins, and a retired or unknown employee is refused")
    void hrms() {
        JdbcTemplate jdbc = database();
        jdbc.execute("CREATE SCHEMA hrms_dba");
        jdbc.execute("CREATE TABLE hrms_dba.employee_contact_details (empno VARCHAR(10), name VARCHAR(50), "
                + "posting_sol_id VARCHAR(4), scale_code VARCHAR(10), cadre_code VARCHAR(10), retire_flag VARCHAR(2))");
        jdbc.execute("CREATE TABLE hrms_dba.employee_tenure (empno VARCHAR(10), posting_sol VARCHAR(4), "
                + "scale_code VARCHAR(10), status_flag VARCHAR(1), eff_from_date DATE, eff_to_date DATE)");
        jdbc.execute("INSERT INTO hrms_dba.employee_contact_details VALUES ('100', 'A Officer', '0001', 'II', 'OFF', NULL)");
        jdbc.execute("INSERT INTO hrms_dba.employee_contact_details VALUES ('200', 'Retired', '0001', 'IV', 'OFF', 'RT')");
        jdbc.execute("INSERT INTO hrms_dba.employee_tenure VALUES ('100', '0002', 'IV', 'V', "
                + "DATE '2000-01-01', DATE '2999-01-01')");
        HrmsLookupService hrms = new HrmsLookupService(jdbc, "hrms_dba");

        assertThat(hrms.findByEmployeeNumber("100"))
                .isEqualTo(new StaffPrincipal("100", "A Officer", "0002", StaffPrincipal.CHECKER));
        assertThat(hrms.findByEmployeeNumber("200")).isNull();
        assertThat(hrms.findByEmployeeNumber("999")).isNull();
    }

    private static final String KEY_TEXT = "0123456789abcdef";
    private static final byte[] KEY = KEY_TEXT.getBytes(StandardCharsets.UTF_8);

    private MockMvc mockMvc() {
        // An empty schema means "no HRMS on this machine", which is the dev case.
        JdbcTemplate jdbc = database();
        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(jdbc.getDataSource());
        HrmsLookupService hrms = new HrmsLookupService(jdbc, "");
        AuthController controller = new AuthController(new SsoToken(), hrms,
                KEY_TEXT, true, "123456", new LoginThrottle(), jdbc);
        return MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(new InternalResourceViewResolver("/WEB-INF/jsp/", ".jsp"))
                .build();
    }

    private JdbcTemplate database() {
        SimpleDriverDataSource dataSource = new SimpleDriverDataSource();
        dataSource.setDriverClass(org.h2.Driver.class);
        dataSource.setUrl("jdbc:h2:mem:authtest_" + System.nanoTime() + ";MODE=Oracle;DB_CLOSE_DELAY=-1");
        dataSource.setUsername("sa");
        dataSource.setPassword("");
        return new JdbcTemplate(dataSource);
    }

    /** Encrypts plain text the way the bank gateway does, so the test can decrypt it. */
    private String encrypt(String plainText) {
        try {
            byte[] iv = "123456789012".getBytes(StandardCharsets.UTF_8);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"),
                    new GCMParameterSpec(128, iv));
            byte[] body = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] raw = new byte[iv.length + body.length];
            System.arraycopy(iv, 0, raw, 0, iv.length);
            System.arraycopy(body, 0, raw, iv.length, body.length);
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @DisplayName("the SSO token is read back as the employee number")
    void ssoToken_decrypts_theEmployeeNumberAndSolId() {
        SsoToken ssoToken = new SsoToken();

        String plainText = ssoToken.decrypt(encrypt("emp_id=E12345&sol_id=7115"), KEY_TEXT);

        assertThat(plainText).isEqualTo("emp_id=E12345&sol_id=7115");
        assertThat(ssoToken.employeeNumber(plainText)).isEqualTo("E12345");
    }

    @Test
    @DisplayName("the SSO token in the tilde form is read the same way")
    void ssoToken_reads_theTildeForm() {
        SsoToken ssoToken = new SsoToken();

        String plainText = ssoToken.decrypt(encrypt("xx~E99999&yy~7103"), KEY_TEXT);

        assertThat(ssoToken.employeeNumber(plainText)).isEqualTo("E99999");
    }

    @Test
    @DisplayName("a token signed with the wrong key is refused")
    void ssoToken_refuses_aWrongKey() {
        SsoToken ssoToken = new SsoToken();
        String otherKey = "fedcba9876543210";

        org.assertj.core.api.Assertions.assertThatThrownBy(
                        () -> ssoToken.decrypt(encrypt("emp_id=E12345"), otherKey))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("the token is read in the other shapes UcoRealtyStaff accepts")
    void ssoToken_reads_urlSafeWrappedAndZippedTokens() throws Exception {
        String plain = encrypt("emp_id=E12345&sol_id=7115");
        String urlSafe = plain.replace('+', '-').replace('/', '_').replace("=", "");
        String wrapped = plain.substring(0, 20) + "\r\n" + plain.substring(20);
        var zipped = new java.io.ByteArrayOutputStream();
        try (var gzip = new java.util.zip.GZIPOutputStream(zipped)) {
            gzip.write(Base64.getDecoder().decode(plain));
        }
        for (String token : new String[] {urlSafe, wrapped, Base64.getEncoder().encodeToString(zipped.toByteArray())}) {
            assertThat(new SsoToken().decrypt(token, KEY_TEXT)).contains("E12345");
        }
    }

    @Test
    @DisplayName("the bank SSO link signs the officer in and opens the dashboard")
    void entry_signsTheOfficerIn() throws Exception {
        mockMvc().perform(get("/entry").param("Value", encrypt("emp_id=E12345&sol_id=7115")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    @DisplayName("a broken SSO link sends the officer to the login screen")
    void entry_withABrokenToken_goesToTheLoginScreen() throws Exception {
        mockMvc().perform(get("/entry").param("Value", "not-a-token"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=sso"));
    }

    @Test
    @DisplayName("the correct one-time password signs the officer in")
    void login_withTheCorrectOtp_signsTheOfficerIn() throws Exception {
        mockMvc().perform(post("/login").param("empNo", "E12345").param("otp", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    @DisplayName("a wrong one-time password is refused and the screen comes back")
    void login_withAWrongOtp_isRefused() throws Exception {
        mockMvc().perform(post("/login").param("empNo", "E12345").param("otp", "000000"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .view().name("login"));
    }

    @Test
    @DisplayName("with no test OTP set, the OTP form lets nobody in")
    void login_withNoOtpConfigured_isRefused() throws Exception {
        JdbcTemplate jdbc = database();
        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(jdbc.getDataSource());
        AuthController controller = new AuthController(new SsoToken(), new HrmsLookupService(jdbc, ""),
                KEY_TEXT, true, "", new LoginThrottle(), jdbc);
        assertThat(controller.login("E12345", "", null, new MockHttpServletRequest(),
                new org.springframework.ui.ExtendedModelMap())).isEqualTo("login");
    }
}
