package com.fintrack.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.web.filter.OncePerRequestFilter;
/** Optional locally; mandatory in production for the trusted frontend service. */
public final class ProxyAuthenticationFilter extends OncePerRequestFilter {
 private final byte[] expected;
 public ProxyAuthenticationFilter(String secret) { expected = secret.getBytes(StandardCharsets.UTF_8); }
 @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
  if (expected.length != 0 && !request.getRequestURI().startsWith("/api/health/")) {
   String supplied = request.getHeader("X-FinTrack-Proxy-Key");
   if (supplied == null || !MessageDigest.isEqual(expected, supplied.getBytes(StandardCharsets.UTF_8))) {
    response.setStatus(403);response.setContentType("application/problem+json");
    response.getWriter().write("{\"status\":403,\"title\":\"Forbidden\",\"detail\":\"Access is denied\"}");return;
   }
  }
  chain.doFilter(request,response);
 }
}
