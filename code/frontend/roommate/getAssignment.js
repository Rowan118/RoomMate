(() => {
    const error = document.getElementById("error");
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080`
        : "";

    async function loadAssignment() {
        error.textContent = "";

        try {
            const response = await fetch(`${API_BASE}/api/assignment`, {
                method: "GET",
                credentials: "include"
            });
            const data = await response.json();

            if (!response.ok) {
                error.textContent = data.message || "Could not find assignment";
                return;
            }

            // TODO: Display the assignment information on the page
        } catch (err) {
            error.textContent = "Could not reach the server. Is the backend running?";
        }
    }

    loadAssignment();
})();