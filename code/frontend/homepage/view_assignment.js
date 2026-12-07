(() => {
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080` : "";

    const resultContainer = document.getElementById("result-container");

    async function loadMatch() {
        try {
            const response = await fetch(`${API_BASE}/api/getMatch`, { credentials: "include" });
            const data = await response.json();

            if (!response.ok) {
                resultContainer.innerHTML = `<p style="color: orange;">${data.message}</p>`;
                return;
            }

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
            resultContainer.innerHTML = "<p style='color:red;'>Error connecting to the server.</p>";
        }
    }

    loadMatch();
})();