(() => {
    const error = document.getElementById("error");
    const resultContainer = document.getElementById("result-container");
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080`
        : "";

    async function loadAssignment() {
        error.textContent = "";
        resultContainer.innerHTML = "<p>Loading assignment...</p>";

        try {
            // FIX 1: Calling the correct API endpoint (/api/getMatch)
            const response = await fetch(`${API_BASE}/api/getMatch`, {
                method: "GET",
                credentials: "include"
            });
            const data = await response.json();

            if (!response.ok) {
                // This handles the 404 if the admin hasn't run the algorithm yet
                error.textContent = data.message || "Could not find assignment";
                resultContainer.innerHTML = ""; 
                return;
            }

            // FIX 2: Actually displaying the assignment information
            const match = data.match;
            let html = "";

            if (match.status === "SINGLE") {
                html = `<h2>You have been assigned a Single Room!</h2>`;
            } else if (match.status === "WAITLIST") {
                html = `<h2>You are currently on the waitlist.</h2><p>No roommate could be found for you at this time.</p>`;
            } else if (match.status === "MATCHED") {
                html = `
                    <h2>You have been matched!</h2>
                    <p><strong>Roommate Email:</strong> ${match.roommate_email}</p>
                    <p><strong>Compatibility Score:</strong> ${match.score}</p>
                `;
            }

            resultContainer.innerHTML = html;

        } catch (err) {
            error.textContent = "Could not reach the server. Is the backend running?";
            resultContainer.innerHTML = "";
        }
    }

    loadAssignment();
})();