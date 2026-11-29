package com.fintrack.security;
import com.fintrack.user.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
/** Reject all sessions issued before a password change, including sessions on other replicas. */
public final class SessionVersionFilter extends OncePerRequestFilter {
 private final UserRepository users;
 public SessionVersionFilter(UserRepository users) { this.users = users; }
 @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
  var authentication = SecurityContextHolder.getContext().getAuthentication();
  if (authentication != null && authentication.getPrincipal() instanceof SecurityUser principal) {
   boolean valid = users.findById(principal.getId()).map(u -> u.getPasswordVersion() == principal.getPasswordVersion()).orElse(false);
   if (!valid) {
    var session = request.getSession(false);
    if (session != null) session.invalidate();
    SecurityContextHolder.clearContext();
   }
  }
  chain.doFilter(request, response);
 }
}
