(() => {
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080` : "";

   
    submitInput.addEventListener("click", async function(e) {
        e.preventDefault();
        error.innerText = "";

        try {
            const response = await fetch(`${API_BASE}/api/modifyPreferences`, {
                method: "POST",
                credentials: "include",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(formData)
            });
            const data = await response.json();

            if (!response.ok) {
                error.innerText = data.message || "Could not save preferences at this time";
                return false;
            }

        } 
        catch (err) {
            error.innerText = "Something went wrong. Try again later.";
        }
    });
})();