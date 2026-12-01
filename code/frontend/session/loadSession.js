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

        if (response.headers.get("X-Session-Redirect") === "access_denied") {
            window.location.href = "/session/access_denied.html";
            return;
        }

        if (response.status === 401) {
            window.location.href = "../login/login.html";
            return;
        }

        const data = await response.json();
        if (data.redirect === "access_denied") {
            window.location.href = "/session/access_denied.html";
            return;
        }

        if (!response.ok) {
            if (sessionMessage) {
                sessionMessage.textContent = data.message || "Could not load session.";
            }
            return;
        }

        if (sessionMessage) {
            sessionMessage.textContent = data.email;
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
