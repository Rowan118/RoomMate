(() => {
    const isLocal = ["localhost", "127.0.0.1"].includes(window.location.hostname);
    const API_BASE = isLocal && window.location.port !== "8080"
        ? `http://${window.location.hostname}:8080` : "";

    const container = document.getElementById("systemInfo");
    if (!container) return;

    // "javaVersion" -> "Java Version"
    function prettyLabel(key) {
        const spaced = key.replace(/([A-Z])/g, " $1");
        return spaced.charAt(0).toUpperCase() + spaced.slice(1);
    }

    // Turns nested objects into flat label/value rows: { login: { file: "x" } } -> "Login File"
    function flatten(prefix, value, rows) {
        if (value !== null && typeof value === "object") {
            for (const [key, child] of Object.entries(value)) {
                flatten(prefix ? `${prefix} ${prettyLabel(key)}` : prettyLabel(key), child, rows);
            }
        } else {
            rows.push([prefix, String(value)]);
        }
    }

    // textContent (not innerHTML) so server values can never be interpreted as markup
    function renderSection(title, data) {
        const heading = document.createElement("h3");
        heading.textContent = title;

        const table = document.createElement("table");
        const rows = [];
        flatten("", data, rows);
        for (const [label, value] of rows) {
            const tr = document.createElement("tr");
            const th = document.createElement("th");
            const td = document.createElement("td");
            th.textContent = label;
            td.textContent = value;
            tr.append(th, td);
            table.append(tr);
        }
        container.append(heading, table);
    }

    async function load() {
        try {
            const response = await fetch(`${API_BASE}/api/systemInfo`, { credentials: "include" });

            if (response.status === 401) {
                window.location.href = "../login/login.html";
                return;
            }
            if (response.status === 403) {
                container.textContent = "Only administrators can view system information.";
                return;
            }

            const data = await response.json();
            if (!response.ok) {
                container.textContent = data.message || "Could not load system information.";
                return;
            }

            container.replaceChildren();
            renderSection("Server", data.system);
            renderSection("Memory (MB)", data.memory);
            renderSection("Databases", data.databases);
            renderSection("Clock", { serverTime: data.serverTime });
        } catch (err) {
            if (err.name === "AbortError") return;
            container.textContent = "Could not reach the server.";
        }
    }

    load();
})();