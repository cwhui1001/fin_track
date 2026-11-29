package com.fintrack.savings;
import com.fintrack.FinanceApiTestSupport;
import java.util.Map;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class SavingsApiTest extends FinanceApiTestSupport {
 long create(String amount) throws Exception {
  var result = mvc.perform(post("/api/savings-goals").contentType("application/json").content(mapper.writeValueAsString(Map.of("name","Emergency fund","targetAmount",amount,"targetDate","2028-02-29","description","Safety"))))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.savedAmount").value(0)).andExpect(jsonPath("$.status").value("ACTIVE")).andReturn();
  return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
 }
 void allocate(long id, String kind, String amount, int statusCode) throws Exception {
  mvc.perform(post("/api/savings-goals/"+id+"/contributions").contentType("application/json").content(mapper.writeValueAsString(Map.of("kind",kind,"amount",amount,"note","Test allocation")))).andExpect(status().is(statusCode));
 }
 @Test void crudAndHistoryNeverChangeTransactionBalances() throws Exception {
  persist(com.fintrack.transaction.TransactionType.INCOME,"500","2026-11-01");
  long id=create("100");
  allocate(id,"CONTRIBUTION","120.25",200);
  mvc.perform(get("/api/savings-goals/"+id)).andExpect(jsonPath("$.status").value("COMPLETED")).andExpect(jsonPath("$.remainingAmount").value(0)).andExpect(jsonPath("$.progressPercentage").value(120.25));
  allocate(id,"WITHDRAWAL","40.25",200);
  mvc.perform(get("/api/savings-goals/"+id)).andExpect(jsonPath("$.savedAmount").value(80)).andExpect(jsonPath("$.status").value("ACTIVE"));
  mvc.perform(get("/api/savings-goals/"+id+"/contributions?size=1")).andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.content[0].kind").value("WITHDRAWAL")).andExpect(jsonPath("$.content[0].balanceAfter").value(80));
  mvc.perform(get("/api/dashboard/summary?year=2026&month=11")).andExpect(jsonPath("$.netBalance").value(500));
  mvc.perform(put("/api/savings-goals/"+id).contentType("application/json").content("{\"name\":\"Updated\",\"targetAmount\":\"50\",\"targetDate\":\"2027-01-01\"}")).andExpect(jsonPath("$.status").value("COMPLETED"));
  mvc.perform(delete("/api/savings-goals/"+id)).andExpect(status().isNoContent());
  mvc.perform(get("/api/savings-goals/"+id)).andExpect(status().isNotFound());
  assertThat(repository.count()).isEqualTo(1);
 }
 @Test void rejectsOverWithdrawalAndOverflowAtomically() throws Exception {
  long id=create("99999999999999999.99");
  allocate(id,"WITHDRAWAL","0.01",400);
  allocate(id,"CONTRIBUTION","99999999999999999.99",200);
  allocate(id,"CONTRIBUTION","0.01",400);
  mvc.perform(get("/api/savings-goals/"+id+"/contributions")).andExpect(jsonPath("$.totalElements").value(1));
  assertThat(goalRepository.findById(id).orElseThrow().getSavedAmount()).isEqualByComparingTo(new BigDecimal("99999999999999999.99"));
 }
 @Test void ownedGoalsCannotBeReadModifiedDeletedOrAllocatedByOthers() throws Exception {
  long id=create("200");
  var other=authenticatedMvc(createUser("Other","goals-other@example.test"));
  other.perform(get("/api/savings-goals")).andExpect(jsonPath("$.totalElements").value(0));
  other.perform(get("/api/savings-goals/"+id)).andExpect(status().isNotFound());
  other.perform(get("/api/savings-goals/"+id+"/contributions")).andExpect(status().isNotFound());
  other.perform(post("/api/savings-goals/"+id+"/contributions").contentType("application/json").content("{\"kind\":\"CONTRIBUTION\",\"amount\":1}")).andExpect(status().isNotFound());
  other.perform(delete("/api/savings-goals/"+id)).andExpect(status().isNotFound());
  other.perform(put("/api/savings-goals/"+id).contentType("application/json").content("{\"name\":\"Hijack\",\"targetAmount\":1,\"targetDate\":\"2027-01-01\"}")).andExpect(status().isNotFound());
 }
 @Test void concurrentWithdrawalsCannotOverdrawTheSameGoal() throws Exception {
  long id=create("100");
  allocate(id,"CONTRIBUTION","100",200);
  java.util.function.Supplier<Integer> withdraw=()-> {
   try { return mvc.perform(post("/api/savings-goals/"+id+"/contributions").contentType("application/json").content("{\"kind\":\"WITHDRAWAL\",\"amount\":80}")).andReturn().getResponse().getStatus(); }
   catch(Exception e) { throw new RuntimeException(e); }
  };
  var a=java.util.concurrent.CompletableFuture.supplyAsync(withdraw);
  var b=java.util.concurrent.CompletableFuture.supplyAsync(withdraw);
  assertThat(java.util.List.of(a.join(),b.join())).containsExactlyInAnyOrder(200,400);
  assertThat(goalRepository.findById(id).orElseThrow().getSavedAmount()).isEqualByComparingTo("20");
 }
 @Test void validatesInputAndPagination() throws Exception {
  mvc.perform(post("/api/savings-goals").contentType("application/json").content("{\"name\":\" \",\"targetAmount\":-1,\"targetDate\":\"2026-02-29\"}")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/savings-goals?size=101")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/savings-goals?page=-1")).andExpect(status().isBadRequest());
  mvc.perform(get("/api/savings-goals")).andExpect(jsonPath("$.totalElements").value(0));
  long id=create("200");
  allocate(id,"CONTRIBUTION","0.001",400); allocate(id,"OTHER","1",400); allocate(id,"CONTRIBUTION","-1",400);
  anonymousMvc.perform(get("/api/savings-goals")).andExpect(status().isUnauthorized());
  anonymousMvc.perform(post("/api/savings-goals")).andExpect(status().isForbidden());
 }
}
