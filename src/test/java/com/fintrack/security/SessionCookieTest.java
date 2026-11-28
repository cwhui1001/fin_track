package com.fintrack.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.servlet.session.cookie.secure=true", "server.servlet.session.cookie.same-site=strict"})
@ActiveProfiles("test")
class SessionCookieTest {
    @LocalServerPort int port;

    @Test
    void sessionCookieIsHttpOnlySecureAndSameSiteWhenConfiguredForHttps() throws Exception {
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + port + "/api/v1/auth/csrf")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("set-cookie").orElseThrow())
                .contains("JSESSIONID=", "HttpOnly", "Secure", "SameSite=Strict", "Path=/");
        assertThat(response.headers().firstValue("cache-control").orElseThrow()).contains("no-store");
        assertThat(response.body()).contains("X-CSRF-TOKEN").doesNotContain("password");
    }
}
