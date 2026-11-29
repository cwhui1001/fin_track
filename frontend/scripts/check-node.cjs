const major = Number(process.versions.node.split(".")[0]);
const minor = Number(process.versions.node.split(".")[1]);
if (major < 22 || (major === 22 && minor < 13)) {
 console.error("FinTrack requires Node >=22.13; use Node 24 LTS. Current: " + process.version);
 process.exit(1);
}
