import "server-only";

const allowedPath = /^(v1\/auth\/(csrf|register|login|logout|me)|v1\/users\/me(\/(preferences|password))?|transactions\/export|savings-goals(\/\d+(\/contributions)?)?|(transactions|categories|budgets)(\/\d+)?|dashboard\/(comparison|summary|monthly|spending-by-category|recent-transactions|budget-progress))$/;

function problem(status: number, detail: string) {
  return Response.json({ status, title: status === 403 ? "Forbidden" : status === 404 ? "Not found" : "Service unavailable", detail },
    { status, headers: { "Cache-Control": "no-store", "Content-Type": "application/problem+json" } });
}

/** A fixed-upstream, allowlisted proxy. Spring still authenticates every request and validates CSRF. */
export async function proxyRequest(request: Request, path: string[]) {
  const route = path.join("/");
  if (!allowedPath.test(route)) return problem(404, "Endpoint not found");
  if (process.env.FINTRACK_DEPLOYMENT === "production") {
    const configuredOrigin = process.env.FRONTEND_ORIGIN || "";
    const secret = process.env.FINTRACK_PROXY_SECRET || "";
    let validOrigin = false;
    try { const parsed = new URL(configuredOrigin); validOrigin = parsed.protocol === "https:" && parsed.origin === configuredOrigin; } catch {}
    if (!validOrigin || !process.env.BACKEND_URL || secret.length < 32 || secret.startsWith("replace-"))
      return problem(503, "The service is not configured correctly");
  }
  const url = new URL(request.url);
  const origin = request.headers.get("origin");
  // Next may normalize request.url to localhost even when the browser uses 127.0.0.1.
  // Use the incoming Host, never untrusted forwarding headers; pinned origins take precedence.
  const appOrigin = process.env.FRONTEND_ORIGIN || url.protocol + "//" + (request.headers.get("host") || url.host);
  if (!["GET", "HEAD", "OPTIONS"].includes(request.method) && origin && origin !== appOrigin) {
    return problem(403, "Cross-origin requests are not allowed");
  }
  let backend: URL;
  try { backend = new URL(process.env.BACKEND_URL || "http://127.0.0.1:8081"); }
  catch { return problem(503, "The service is not configured correctly"); }
  if (!["http:", "https:"].includes(backend.protocol) || backend.username || backend.password
      || backend.search || backend.hash || !["", "/"].includes(backend.pathname)) {
    return problem(503, "The service is not configured correctly");
  }
  const target = new URL("/api/" + path.map(encodeURIComponent).join("/") + url.search, backend);
  const headers = new Headers({ Accept: "application/json" });
  for (const name of ["cookie", "content-type", "x-csrf-token"]) {
    const value = request.headers.get(name);
    if (value) headers.set(name, value);
  }
  if (process.env.FINTRACK_PROXY_SECRET) headers.set("X-FinTrack-Proxy-Key", process.env.FINTRACK_PROXY_SECRET);
  try {
    const upstream = await fetch(target, {
      method: request.method, headers, cache: "no-store", redirect: "manual",
      body: ["GET", "HEAD"].includes(request.method) ? undefined : await request.text(),
      signal: AbortSignal.timeout(route === "transactions/export" ? 60_000 : 15_000),
    });
    const responseHeaders = new Headers({ "Cache-Control": "no-store" });
    for (const name of ["content-type", "location", "content-disposition"]) {
      const value = upstream.headers.get(name);
      if (value) responseHeaders.set(name, value);
    }
    for (const cookie of upstream.headers.getSetCookie()) responseHeaders.append("set-cookie", cookie);
    return new Response(upstream.status === 204 ? null : upstream.body,
      { status: upstream.status, headers: responseHeaders });
  } catch {
    return problem(503, "We could not connect to FinTrack. Please try again shortly.");
  }
}
