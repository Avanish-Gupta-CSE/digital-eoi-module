package com.uco.eoi.auth;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Reads the token the bank SSO portal sends to /entry?Value=..., the same way as the bank's other
 * applications (UcoRealtyStaff): Base64 of [12-byte IV][ciphertext + 128-bit tag], AES/GCM, and the
 * key is the plain text of sso.encryption.key used as bytes (16, 24 or 32 characters).
 * The text inside is "emp_id=61801&amp;sol_id=7115" or "xx~61801&amp;yy~7115".
 */
@Component
public class SsoToken {

    private static final Pattern EMP_NO = Pattern.compile("^[^=~&]*[=~]\\s*([A-Za-z0-9]{1,10})\\s*(&|$)");

    /** @throws IllegalArgumentException when the key or the token is wrong or was changed on the way */
    public String decrypt(String token, String key) {
        // As forgiving as UcoRealtyStaff: "+" arriving as a space, URL-safe letters, line breaks, gzip
        String base64 = token.strip().replace(' ', '+').replace('-', '+').replace('_', '/').replaceAll("\\s", "");
        byte[] raw = unzipped(Base64.getDecoder().decode(base64));
        if (raw.length <= 12) {
            throw new IllegalArgumentException("The SSO token is too short.");
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES"),
                    new GCMParameterSpec(128, raw, 0, 12));
            return new String(cipher.doFinal(raw, 12, raw.length - 12), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("The SSO token could not be read.", e);
        }
    }

    private static byte[] unzipped(byte[] bytes) {
        if (bytes.length < 2 || bytes[0] != 0x1f || bytes[1] != (byte) 0x8b) {
            return bytes;
        }
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
            return gzip.readNBytes(4096);   // a token is small; do not inflate more
        } catch (IOException e) {
            return bytes;                   // only looked like gzip
        }
    }

    /** The first value in the token text, or "" when it is not an employee number. */
    public String employeeNumber(String text) {
        Matcher m = EMP_NO.matcher(text);
        return m.find() ? m.group(1) : "";
    }
}
