// Dirty-form warning and save state for the Annex II entry screen.
// Bound by element id because inline <script> is forbidden by the bank CSP.

document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("report-edit-form");
    if (!form) {
        return;
    }

    let dirty = false;
    let submitting = false;

    // The Part I and II boxes sit in two tabs and join the form by their form attribute.
    function markDirty(event) {
        if (event.target.form === form) {
            dirty = true;
        }
    }

    document.addEventListener("input", markDirty);
    document.addEventListener("change", markDirty);

    form.addEventListener("submit", function () {
        submitting = true;
        document.querySelectorAll(".save-button").forEach(function (button) {
            button.disabled = true;
            button.textContent = "Saving…";
        });
    });

    window.addEventListener("beforeunload", function (event) {
        if (!dirty || submitting) {
            return;
        }
        event.preventDefault();
        event.returnValue = "";
    });

    // Come back to the same tab after a save or an add.
    const tabKey = "eoi-tab" + window.location.pathname;
    document.querySelectorAll("#part-tabs button").forEach(function (tab) {
        tab.addEventListener("shown.bs.tab", function () {
            window.sessionStorage.setItem(tabKey, tab.id);
        });
    });
    const last = document.getElementById(window.sessionStorage.getItem(tabKey));
    if (last && window.bootstrap) {
        window.bootstrap.Tab.getOrCreateInstance(last).show();
    }

    document.querySelectorAll(".child-delete-form").forEach(function (deleteForm) {
        deleteForm.addEventListener("submit", function (event) {
            const msg = deleteForm.getAttribute("data-confirm");
            if (msg && !window.confirm(msg)) {
                event.preventDefault();
            }
        });
    });
});
