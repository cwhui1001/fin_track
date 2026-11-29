const fs = require("node:fs");
const path = require("node:path");
const { parseArgs } = require("node:util");
const project = path.resolve(__dirname, "..");
const output = process.env.FINTRACK_BUILD_DIR || ".next";
const build = path.resolve(project, output);
if (path.relative(project, build).startsWith("..") || path.isAbsolute(path.relative(project, build))) {
  throw new Error("FINTRACK_BUILD_DIR must stay inside the frontend directory.");
}
const standalone = path.join(build, "standalone");
const server = path.join(standalone, "server.js");
if (!fs.existsSync(server)) {
  console.error("Production build missing. Run npm run build first.");
  process.exit(1);
}
fs.cpSync(path.join(build, "static"), path.join(standalone, output, "static"), { recursive: true });
if (fs.existsSync(path.join(project, "public"))) {
  fs.cpSync(path.join(project, "public"), path.join(standalone, "public"), { recursive: true });
}
const { values } = parseArgs({ options: { port: { type: "string" } } });
process.env.PORT = values.port || process.env.PORT || "3000";
process.env.HOSTNAME = process.env.FINTRACK_HOSTNAME || "127.0.0.1";
require(server);

