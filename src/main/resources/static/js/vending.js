const grid = document.getElementById("coilGrid");
const statusText = document.getElementById("status");

// 🔢 Create 60 coil buttons
for (let i = 1; i <= 60; i++) {
    const btn = document.createElement("button");
    btn.innerText = "Coil " + i;

    btn.addEventListener("click", () => vend(i));
    grid.appendChild(btn);
}

function vend(coil) {
    const amount = document.getElementById("amount").value;

    if (!amount || amount < 0) {
        alert("Please enter valid amount");
        return;
    }

    statusText.innerText = `Status: Dispensing Coil ${coil}...`;

    fetch(`/api/v1/vend/${coil}/${amount}`)
        .then(res => res.text())
        .then(data => {
            statusText.innerText = `Response: ${data}`;
        })
        .catch(err => {
            statusText.innerText = "Error: " + err;
        });
}

// Poll for logs every 2 seconds
function pollLogs() {
    fetch('/api/v1/logs')
        .then(response => response.json())
        .then(logs => {
            const consoleDiv = document.getElementById('logConsole');
            consoleDiv.innerHTML = logs.map(log => `<div class="log-entry">${log}</div>`).join('');
            consoleDiv.scrollTop = consoleDiv.scrollHeight; // Auto scroll to bottom
        })
        .catch(err => console.error("Log fetch failed", err));
}

setInterval(pollLogs, 2000); // 2s polling
