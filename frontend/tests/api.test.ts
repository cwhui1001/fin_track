import { beforeEach, afterEach, describe, expect, it, vi } from "vitest";
import { api, ApiError, onUnauthorized, request, resetCsrf } from "@/lib/api";
import { transaction, user } from "./fixtures";

const fetchMock = vi.fn();
function json(value: unknown, status = 200) { return new Response(JSON.stringify(value), { status }); }
beforeEach(() => { resetCsrf(); fetchMock.mockReset(); vi.stubGlobal("fetch", fetchMock); });
afterEach(() => vi.unstubAllGlobals());
describe("typed session API client", () => {
  it("fetches CSRF and sends credentials and token on mutations", async () => {
    fetchMock.mockResolvedValueOnce(json({ headerName: "X-CSRF-TOKEN", token: "csrf" }))
      .mockResolvedValueOnce(json(transaction, 201));
    await api.saveTransaction({ description: "Lunch", amount: "12.34", type: "EXPENSE", transactionDate: "2026-11-07", categoryId: 6 });
    expect(fetchMock.mock.calls[0][0]).toBe("/api/v1/auth/csrf");
    expect(fetchMock.mock.calls[1][1]).toMatchObject({ method: "POST", credentials: "include", headers: { "X-CSRF-TOKEN": "csrf" } });
    expect(JSON.parse(fetchMock.mock.calls[1][1].body).amount).toBe("12.34");
  });
  it("drops the old CSRF token after login", async () => {
    fetchMock.mockResolvedValueOnce(json({ headerName: "X-CSRF-TOKEN", token: "old" })).mockResolvedValueOnce(json(user))
      .mockResolvedValueOnce(json({ headerName: "X-CSRF-TOKEN", token: "new" })).mockResolvedValueOnce(new Response(null, { status: 204 }));
    await api.login({ email: user.email, password: "TestPassword123!" }); await api.logout();
    expect(fetchMock.mock.calls[3][1].headers["X-CSRF-TOKEN"]).toBe("new");
  });
  it("does not automatically replay a financial mutation after CSRF failure", async () => {
    fetchMock.mockResolvedValueOnce(json({ headerName: "X-CSRF-TOKEN", token: "old" }))
      .mockResolvedValueOnce(json({ detail: "Missing or invalid CSRF token" }, 403));
    await expect(api.deleteTransaction(10)).rejects.toMatchObject({ status: 403 });
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });
  it("notifies on protected 401 while ordinary anonymous profile checks return null", async () => {
    const listener = vi.fn(); const unsubscribe = onUnauthorized(listener);
    fetchMock.mockResolvedValueOnce(json({ detail: "Authentication is required" }, 401)).mockResolvedValueOnce(json({}, 401));
    await expect(api.categories()).rejects.toMatchObject({ status: 401 });
    expect(listener).toHaveBeenCalledOnce(); expect(await api.me()).toBeNull(); expect(listener).toHaveBeenCalledOnce();
    unsubscribe();
  });
  it("preserves field errors and rejects unexpected response shapes", async () => {
    fetchMock.mockResolvedValueOnce(json({ detail: "Invalid", errors: { amount: "Too small" } }, 400))
      .mockResolvedValueOnce(json([{ unexpected: true }]));
    await expect(request("/transactions")).rejects.toMatchObject({ fields: { amount: "Too small" } });
    await expect(api.categories()).rejects.toBeInstanceOf(ApiError);
  });
  it("handles network failures without exposing connection internals", async () => {
    fetchMock.mockRejectedValueOnce(new TypeError("private upstream details"));
    await expect(api.me()).rejects.toMatchObject({ status: 0, message: "We couldn't connect. Please try again." });
  });
  it("keeps large backend decimal values exact", async () => {
    fetchMock.mockResolvedValueOnce(new Response('{"content":[{"id":10,"description":"Exact","amount":99999999999999999.99,"type":"EXPENSE","transactionDate":"2026-11-07","category":{"id":6,"name":"Food","type":"EXPENSE"}}],"page":0,"size":10,"totalElements":1,"totalPages":1}'));
    expect((await api.transactions({})).content[0].amount).toBe("99999999999999999.99");
  });
});
