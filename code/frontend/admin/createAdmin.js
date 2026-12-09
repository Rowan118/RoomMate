(() => {
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080` : "";

    const form = document.getElementById("createAdminForm");
    const message = document.getElementById("createAdminMessage");
    if (!form || !message) return;

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        message.textContent = "";

        const email = document.getElementById("newAdminEmail").value.trim();
        const password = document.getElementById("newAdminPassword").value;

        try {
            const response = await fetch(`${API_BASE}/api/createAdmin`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                credentials: "include",
                body: JSON.stringify({ email, password })
            });
            const data = await response.json();
            message.textContent = data.message || (response.ok ? "Admin created" : "Could not create admin");
            if (response.ok) form.reset();
        } catch (err) {
            if (err.name === "AbortError") return;
            message.textContent = "Could not reach the server.";
        }
    });
})();