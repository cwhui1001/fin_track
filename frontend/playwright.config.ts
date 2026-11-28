import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "./tests/e2e", fullyParallel: false, workers: 1, timeout: 120_000,
  expect: { timeout: 15_000 }, reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL: process.env.PLAYWRIGHT_BASE_URL || "http://127.0.0.1:3000",
    browserName: "chromium", channel: process.env.PLAYWRIGHT_CHANNEL || (process.platform === "win32" ? "msedge" : undefined),
    headless: true, trace: "retain-on-failure", screenshot: "only-on-failure",
    viewport: { width: 1440, height: 1000 }, timezoneId: "Asia/Kuala_Lumpur",
  },
});
