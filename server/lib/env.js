"use strict";

const fs = require("fs");
const path = require("path");

/**
 * Lightweight zero-dependency .env loader.
 * Never overrides environment variables already provided by the host platform or shell.
 */
function loadEnvFile(envPath) {
  const target = envPath || path.join(__dirname, "..", ".env");
  if (!fs.existsSync(target)) return false;

  const content = fs.readFileSync(target, "utf8");
  const lines = content.split(/\r?\n/);

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;

    const eqIndex = line.indexOf("=");
    if (eqIndex <= 0) continue;

    const key = line.slice(0, eqIndex).trim();
    if (!/^[A-Za-z_][A-Za-z0-9_]*$/.test(key)) continue;

    let value = line.slice(eqIndex + 1).trim();
    if (
      (value.startsWith('"') && value.endsWith('"')) ||
      (value.startsWith("'") && value.endsWith("'"))
    ) {
      value = value.slice(1, -1);
    }

    if (process.env[key] === undefined) {
      process.env[key] = value;
    }
  }
  return true;
}

module.exports = { loadEnvFile };
