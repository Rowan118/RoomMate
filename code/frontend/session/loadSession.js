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
            // Only redirect if we know for sure the user is not logged in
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
        const accountType = typeData.account_type;

        // Fetch the buttons safely (they might not exist on every page)
        const floorBtn = document.querySelector("button[onclick*='view_floor.html']");
        const sysBtn = document.querySelector("button[onclick*='view_info']");
        const adminBtn = document.getElementById("adminDashboardBtn");

        if (accountType === "student") {
            if (floorBtn) floorBtn.style.display = "none";
            if (sysBtn) sysBtn.style.display = "none";
            if (adminBtn) adminBtn.style.display = "none";
        } else if (accountType === "RA") {
            // RAs can see the Admin Dashboard for now (to run matching)
            // But let's hide system info from them
            if (sysBtn) sysBtn.style.display = "none";
        }
    } catch (err) {
        // Ignore AbortError (happens when you click a link before the fetch finishes)
        if (err.name === 'AbortError') {
            return;
        }
        
        if (sessionMessage) {
            sessionMessage.textContent = "Could not reach server.";
        }
    }
}

loadUser();