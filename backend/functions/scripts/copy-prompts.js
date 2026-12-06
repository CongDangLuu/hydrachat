// Copies the app's prompt file next to the compiled functions, so the backend and the app share one source.
const fs = require("node:fs");
const path = require("node:path");

const source = path.join(__dirname, "..", "..", "..", "app", "src", "main", "assets", "prompts.json");
const target = path.join(__dirname, "..", "lib", "prompts.json");

fs.mkdirSync(path.dirname(target), { recursive: true });
fs.copyFileSync(source, target);
