// @vitest-environment node
import { beforeEach, afterEach, describe, expect, it, vi } from "vitest";
import { proxyRequest } from "@/lib/proxy";

const fetchMock = vi.fn();
beforeEach(() => { fetchMock.mockReset(); vi.stubGlobal("fetch", fetchMock); vi.stubEnv("BACKEND_URL", "http://127.0.0.1:8081"); vi.stubEnv("FRONTEND_ORIGIN", ""); });
afterEach(() => { vi.unstubAllGlobals(); vi.unstubAllEnvs(); });
describe("same-origin fixed-upstream proxy", () => {
  it("forwards cookies and CSRF but not arbitrary identity headers", async () => {
    const headers = new Headers({ "Content-Type": "application/json" });
    headers.append("Set-Cookie", "JSESSIONID=new; Path=/; HttpOnly");
    headers.append("Set-Cookie", "OTHER=one; Path=/");
    fetchMock.mockResolvedValueOnce(new Response("{}", { status: 201, headers }));
    const response = await proxyRequest(new Request("http://localhost:3000/api/transactions?search=lunch", {
      method: "POST", body: "{}", headers: { Origin: "http://localhost:3000", Cookie: "JSESSIONID=old", "X-CSRF-TOKEN": "csrf", Authorization: "forged", "X-User-Id": "99" },
    }), ["transactions"]);
    expect(String(fetchMock.mock.calls[0][0])).toBe("http://127.0.0.1:8081/api/transactions?search=lunch");
    const sent = fetchMock.mock.calls[0][1].headers as Headers;
    expect(sent.get("cookie")).toBe("JSESSIONID=old"); expect(sent.get("x-csrf-token")).toBe("csrf");
    expect(sent.has("authorization")).toBe(false); expect(sent.has("x-user-id")).toBe(false);
    expect(sent.has("origin")).toBe(false);
    expect(response.headers.getSetCookie()).toHaveLength(2); expect(response.headers.get("cache-control")).toBe("no-store");
  });
  it("rejects foreign-origin writes without contacting the backend", async () => {
    const response = await proxyRequest(new Request("http://localhost:3000/api/transactions", { method: "POST", headers: { Origin: "https://evil.example" }, body: "{}" }), ["transactions"]);
    expect(response.status).toBe(403); expect(fetchMock).not.toHaveBeenCalled();
  });
  it.each([
    ["http://127.0.0.1:3000", 201],
    ["https://evil.example", 403],
  ])("checks browser origin %s against Host when Next normalizes its internal URL", async (origin, status) => {
    fetchMock.mockResolvedValueOnce(new Response("{}", { status: 201 }));
    const response = await proxyRequest(new Request("http://localhost:3000/api/v1/auth/register", {
      method: "POST", body: "{}", headers: { Host: "127.0.0.1:3000", Origin: origin, "X-Forwarded-Host": "evil.example" },
    }), ["v1", "auth", "register"]);
    expect(response.status).toBe(status);
    expect(fetchMock).toHaveBeenCalledTimes(status === 201 ? 1 : 0);
  });
  it("honors a pinned origin instead of an incoming Host", async () => {
    vi.stubEnv("FRONTEND_ORIGIN", "https://fintrack.example.com");
    const response = await proxyRequest(new Request("http://localhost:3000/api/v1/auth/register", {
      method: "POST", body: "{}", headers: { Host: "127.0.0.1:3000", Origin: "http://127.0.0.1:3000" },
    }), ["v1", "auth", "register"]);
    expect(response.status).toBe(403);
    expect(fetchMock).not.toHaveBeenCalled();
  });
  it("fails closed for incomplete production configuration", async () => {
    vi.stubEnv("FINTRACK_DEPLOYMENT", "production");
    const response = await proxyRequest(new Request("http://localhost:3000/api/categories"), ["categories"]);
    expect(response.status).toBe(503);expect(fetchMock).not.toHaveBeenCalled();
  });
  it("adds only the server-side proxy secret and preserves CSV headers", async () => {
    vi.stubEnv("FINTRACK_PROXY_SECRET", "test-only-server-secret");
    fetchMock.mockResolvedValueOnce(new Response("CSV", { headers: { "Content-Type": "text/csv", "Content-Disposition": "attachment; filename=export.csv" } }));
    const response = await proxyRequest(new Request("http://localhost:3000/api/transactions/export", { headers: { "X-FinTrack-Proxy-Key": "forged" } }), ["transactions", "export"]);
    expect((fetchMock.mock.calls[0][1].headers as Headers).get("x-fintrack-proxy-key")).toBe("test-only-server-secret");
    expect(response.headers.get("content-disposition")).toContain("export.csv");
    expect(await response.text()).toBe("CSV");
  });
  it("blocks unsupported endpoints and invalid upstream configuration", async () => {
    expect((await proxyRequest(new Request("http://localhost:3000/api/admin"), ["admin"])).status).toBe(404);
    vi.stubEnv("BACKEND_URL", "not a url");
    expect((await proxyRequest(new Request("http://localhost:3000/api/categories"), ["categories"])).status).toBe(503);
    expect(fetchMock).not.toHaveBeenCalled();
  });
  it("returns a safe unavailable response and preserves 204 logout", async () => {
    fetchMock.mockRejectedValueOnce(new Error("secret internals"));
    const failed = await proxyRequest(new Request("http://localhost:3000/api/categories"), ["categories"]);
    expect(failed.status).toBe(503); expect(await failed.text()).not.toContain("secret");
    fetchMock.mockResolvedValueOnce(new Response(null, { status: 204 }));
    const response = await proxyRequest(new Request("http://localhost:3000/api/v1/auth/logout", { method: "POST" }), ["v1", "auth", "logout"]);
    expect(response.status).toBe(204); expect(await response.text()).toBe("");
  });
});
