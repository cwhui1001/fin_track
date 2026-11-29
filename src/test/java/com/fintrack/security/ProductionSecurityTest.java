package com.fintrack.security;
import com.fintrack.FinanceApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class ProductionSecurityTest extends FinanceApiTestSupport {
 @Test void productionConfigurationFailsClosed() {
  assertThatThrownBy(() -> new ProductionConfiguration("jdbc:mysql://db/fintrack",true,"a".repeat(40))).isInstanceOf(IllegalStateException.class);
  assertThatThrownBy(() -> new ProductionConfiguration("jdbc:mysql://db/fintrack?sslMode=VERIFY_IDENTITY",false,"a".repeat(40))).isInstanceOf(IllegalStateException.class);
  assertThatThrownBy(() -> new ProductionConfiguration("jdbc:mysql://db/fintrack?sslMode=VERIFY_IDENTITY",true,"short")).isInstanceOf(IllegalStateException.class);
  assertThatCode(() -> new ProductionConfiguration("jdbc:mysql://db/fintrack?sslMode=VERIFY_IDENTITY&connectionTimeZone=UTC",true,"a".repeat(40))).doesNotThrowAnyException();
 }
 @Test void proxySecretIsRequiredWhenConfigured() throws Exception {
  var filter=new ProxyAuthenticationFilter("test-only-secret");
  var request=new MockHttpServletRequest("GET","/api/transactions");var response=new MockHttpServletResponse();
  var called=new java.util.concurrent.atomic.AtomicBoolean();
  filter.doFilter(request,response,(a,b)->called.set(true));
  assertThat(response.getStatus()).isEqualTo(403);assertThat(called).isFalse();
  request=new MockHttpServletRequest("GET","/api/transactions");request.addHeader("X-FinTrack-Proxy-Key","test-only-secret");
  filter.doFilter(request,new MockHttpServletResponse(),(a,b)->called.set(true));assertThat(called).isTrue();
 }
 @Test void publicHealthDoesNotExposeInfrastructureDetails() throws Exception {
  anonymousMvc.perform(get("/api/health/live")).andExpect(status().isOk()).andExpect(content().json("{\"status\":\"UP\"}"));
  anonymousMvc.perform(get("/api/health/ready")).andExpect(status().isOk()).andExpect(content().json("{\"status\":\"UP\"}"));
 }
}
