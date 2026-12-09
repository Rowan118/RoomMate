const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
const API_BASE = isLocal && window.location.port !== "8080"
    ? `http://${window.location.hostname}:8080`
    : "";

const sessionMessage = document.getElementById("sessionMessage");

async function loadUser() {
    try {
        const pageId = window.location.pathname;
        const response = await fetch(`${API_BASE}/api/session?pageId=${encodeURIComponent(pageId)}`, {
            credentials: "include",
        });

        if (!response.ok) {
            if (response.status === 401) {
                window.location.href = "../login/login.html";
            } else if (response.status === 403) {
                window.location.href = "../session/access_denied.html";
                return false;
            } else if (sessionMessage) {
                const error = await response.json();
                sessionMessage.textContent = error.message || "Could not load session.";
            }
            return;
        }

        const data = await response.json();
        
        if (sessionMessage) {
            sessionMessage.textContent = data.email;
        }

        const typeRes = await fetch(`${API_BASE}/api/getAccountType`, { credentials: "include" });
        const typeData = await typeRes.json();
        const accountType = (typeData.account_type || "").toLowerCase();  // <-- case-insensitive

        // ==========================================================
        // VISIBILITY MAP
        // List the button IDs each role is allowed to see.
        // Any button NOT in the list is hidden.
        // ==========================================================
        const visibilityByRole = {
            // Students: preferences + view their assignment
            "student": [
                "addPreferencesBtn",
                "modifyPreferencesBtn",
                "viewRoomAssignmentBtn"
            ],
            // RAs: view floor info + view their own assignment
            "ra": [
                "viewRoomAssignmentBtn",
                "viewFloorBtn"
            ],
            // Admins: dashboard only
            "admin": [
                "adminDashboardBtn"
            ]
        };

        const allowedButtons = visibilityByRole[accountType] || [];

        // Every button on the homepage that has role-based visibility
        const allRestrictedButtons = [
            "addPreferencesBtn",
            "modifyPreferencesBtn",
            "viewRoomAssignmentBtn",
            "viewFloorBtn",
            "adminDashboardBtn"
        ];

        for (const id of allRestrictedButtons) {
            const btn = document.getElementById(id);
            if (btn) {
                btn.style.display = allowedButtons.includes(id) ? "" : "none";
            }
        }

        // Also hide the (currently-nonexistent) "view system info" button if it exists
        const sysBtn = document.querySelector("button[onclick*='view_info']");
        if (sysBtn && accountType !== "admin") {
            sysBtn.style.display = "none";
        }

    } catch (err) {
        if (err.name === 'AbortError') {
            return;
        }
        
        if (sessionMessage) {
            sessionMessage.textContent = "Could not reach server.";
        }
    }
}

loadUser();