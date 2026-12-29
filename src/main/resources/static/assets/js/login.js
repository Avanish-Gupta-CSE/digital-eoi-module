// Two-step sign-in and one-click test users. External file: the bank CSP forbids inline script.
document.addEventListener("DOMContentLoaded", function () {
    const emp = document.getElementById("empNo");
    const otp = document.getElementById("otp");
    const step = document.getElementById("otp-step");
    const request = document.getElementById("otp-request");
    const signIn = document.getElementById("sign-in");
    if (!emp || !otp || !step || !request || !signIn) {
        return;
    }

    function showOtp() {
        step.classList.remove("d-none");
        signIn.classList.remove("d-none");
        request.classList.add("d-none");
        otp.focus();
    }

    step.classList.add("d-none");
    signIn.classList.add("d-none");
    request.classList.remove("d-none");

    request.addEventListener("click", function () {
        if (emp.reportValidity()) {
            showOtp();
        }
    });
    emp.addEventListener("keydown", function (event) {
        if (event.key === "Enter" && step.classList.contains("d-none")) {
            event.preventDefault();
            request.click();
        }
    });
    document.querySelectorAll(".test-user").forEach(function (button) {
        button.addEventListener("click", function () {
            emp.value = button.getAttribute("data-emp");
            showOtp();
            otp.value = button.parentElement.getAttribute("data-otp");
            signIn.focus();
        });
    });
});
