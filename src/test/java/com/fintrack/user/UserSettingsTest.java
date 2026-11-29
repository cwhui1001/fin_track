package com.fintrack.user;
import com.fintrack.FinanceApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class UserSettingsTest extends FinanceApiTestSupport {
 @Test void preferencesPersistAndRejectCurrencyRelabeling() throws Exception {
  mvc.perform(put("/api/v1/users/me/preferences").contentType("application/json").content("{\"theme\":\"DARK\",\"defaultCurrency\":\"MYR\",\"currencyDisplay\":\"CODE\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.currencyDisplay").value("CODE")).andExpect(jsonPath("$.theme").value("DARK"));
  mvc.perform(get("/api/v1/auth/me")).andExpect(jsonPath("$.theme").value("DARK"));
  mvc.perform(put("/api/v1/users/me/preferences").contentType("application/json").content("{\"theme\":\"BAD\",\"defaultCurrency\":\"USD\",\"currencyDisplay\":\"SYMBOL\"}")).andExpect(status().isBadRequest());
  assertThat(userRepository.findById(user.getId()).orElseThrow().getDefaultCurrency()).isEqualTo("MYR");
 }
 @Test void wrongCurrentPasswordDoesNotChangeCredentials() throws Exception {
  mvc.perform(put("/api/v1/users/me/password").contentType("application/json").content(mapper.writeValueAsString(Map.of("currentPassword","Wrong!Password123","newPassword","NewStrong!Password123")))).andExpect(status().isUnauthorized());
  assertThat(userRepository.findById(user.getId()).orElseThrow().getPasswordVersion()).isZero();
  mvc.perform(get("/api/v1/auth/me")).andExpect(status().isOk());
 }
 @Test void changingPasswordInvalidatesEveryOlderPrincipalAndPermitsNewLogin() throws Exception {
  String next="NewStrong!Password123";
  var otherSession=authenticatedMvc(user);
  mvc.perform(put("/api/v1/users/me/password").contentType("application/json").content(mapper.writeValueAsString(Map.of("currentPassword",TEST_PASSWORD,"newPassword",next)))).andExpect(status().isNoContent());
  otherSession.perform(get("/api/transactions")).andExpect(status().isUnauthorized());
  User updated=userRepository.findById(user.getId()).orElseThrow();
  assertThat(updated.getPasswordVersion()).isEqualTo(1);
  assertThat(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().matches(next,updated.getPasswordHash())).isTrue();
  authenticatedMvc(updated).perform(get("/api/transactions")).andExpect(status().isOk());
  anonymousMvc.perform(post("/api/v1/auth/login").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",updated.getEmail(),"password",TEST_PASSWORD)))).andExpect(status().isUnauthorized());
  anonymousMvc.perform(post("/api/v1/auth/login").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",updated.getEmail(),"password",next)))).andExpect(status().isOk());
 }
 @Test void weakIdenticalOrOversizedPasswordsAreRejected() throws Exception {
  for(String next:new String[]{"weak",TEST_PASSWORD,"Aa!1".repeat(30)}) {
   mvc.perform(put("/api/v1/users/me/password").contentType("application/json").content(mapper.writeValueAsString(Map.of("currentPassword",TEST_PASSWORD,"newPassword",next)))).andExpect(status().isBadRequest());
  }
 }
}
