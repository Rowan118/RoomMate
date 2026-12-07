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

        if (accountType === "student") {
            document.querySelector("button[onclick*='view_floor.html']").style.display = "none";
            document.querySelector("button[onclick*='view_info']").style.display = "none";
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
