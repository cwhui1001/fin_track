package com.fintrack.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
@Configuration
@Profile("prod")
public class ProductionConfiguration {
 public ProductionConfiguration(@Value("${spring.datasource.url}") String url,
   @Value("${server.servlet.session.cookie.secure}") boolean secure,
   @Value("${fintrack.security.proxy-secret:}") String proxySecret) {
  if (proxySecret.length() < 32 || proxySecret.startsWith("replace-")) throw new IllegalStateException("Production requires a random proxy secret of at least 32 characters");
  if (!secure) throw new IllegalStateException("Production session cookies must be Secure");
  if (!url.startsWith("jdbc:mysql:") || !url.matches("(?i).*([?&])sslMode=VERIFY_IDENTITY(&.*)?$"))
   throw new IllegalStateException("Production requires MySQL sslMode=VERIFY_IDENTITY");
 }
}
