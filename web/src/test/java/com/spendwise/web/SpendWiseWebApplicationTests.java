package com.spendwise.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SpendWiseWebApplicationTests {

    @TempDir
    static Path tempDataDir;

    @DynamicPropertySource
    static void overrideDataDir(DynamicPropertyRegistry registry) {
        registry.add("spendwise.storage.data-dir", () -> tempDataDir.toAbsolutePath().toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("SpendWise"));
    }

    @Test
    void corsPreflightAllowsConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/transactions")
                        .header("Origin", "http://localhost:8080")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8080"));
    }

    @Test
    void defaultCategoriesAreInitializedAndProtected() throws Exception {
        MvcResult res = mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode arr = objectMapper.readTree(res.getResponse().getContentAsString());

        boolean hasIncomeGeneral = false;
        boolean hasExpenseGeneral = false;
        int generalIncomeId = -1;
        for (JsonNode node : arr) {
            if ("General".equals(node.get("name").asText())) {
                if ("INCOME".equals(node.get("type").asText())) {
                    hasIncomeGeneral = true;
                    generalIncomeId = node.get("id").asInt();
                } else if ("EXPENSE".equals(node.get("type").asText())) {
                    hasExpenseGeneral = true;
                }
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(hasIncomeGeneral, "General INCOME category should exist");
        org.junit.jupiter.api.Assertions.assertTrue(hasExpenseGeneral, "General EXPENSE category should exist");

        // Built-in category cannot be deleted
        mockMvc.perform(delete("/api/categories/" + generalIncomeId))
                .andExpect(status().isConflict());

        // Record income and expense immediately using built-in categories without creating custom ones
        MvcResult incRes = mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"INCOME\",\"amount\":1500,\"category\":\"General\",\"date\":\"2026-12-05\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        MvcResult expRes = mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"amount\":250,\"category\":\"Food & Dining\",\"date\":\"2026-12-06\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        // Clean up test transactions
        mockMvc.perform(delete("/api/transactions/" + objectMapper.readTree(incRes.getResponse().getContentAsString()).get("id").asText()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/transactions/" + objectMapper.readTree(expRes.getResponse().getContentAsString()).get("id").asText()))
                .andExpect(status().isOk());
    }

    @Test
    void fullCrudBudgetValidationAndAnalyticsFlow() throws Exception {
        // 1. Create custom categories (INCOME & EXPENSE)
        MvcResult c1 = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bonus\",\"type\":\"INCOME\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bonus"))
                .andExpect(jsonPath("$.type").value("INCOME"))
                .andExpect(jsonPath("$.builtIn").value(false))
                .andReturn();
        int bonusId = objectMapper.readTree(c1.getResponse().getContentAsString()).get("id").asInt();

        MvcResult c2 = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Groceries\",\"type\":\"EXPENSE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Groceries"))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.builtIn").value(false))
                .andReturn();
        int groceriesId = objectMapper.readTree(c2.getResponse().getContentAsString()).get("id").asInt();

        // 2. Validation error on non-positive amount
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"amount\":-50,\"category\":\"Groceries\",\"date\":\"2026-12-10\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));

        // 3. Validation error on mismatched category type (INCOME category for EXPENSE)
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"amount\":100,\"category\":\"Bonus\",\"date\":\"2026-12-10\"}"))
                .andExpect(status().isBadRequest());

        // 4. Create Budget for Groceries 2026-12
        MvcResult budgetRes = mockMvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"Groceries\",\"month\":\"2026-12\",\"amount\":500}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NORMAL"))
                .andReturn();
        String budgetId = objectMapper.readTree(budgetRes.getResponse().getContentAsString()).get("id").asText();

        // 5. Add Income & Expense transactions (exceeding Groceries budget)
        MvcResult incRes = mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"INCOME\",\"amount\":25000,\"category\":\"Bonus\",\"date\":\"2026-12-01\",\"description\":\"Year-end Bonus\",\"source\":\"Employer\",\"recurring\":false}"))
                .andExpect(status().isCreated())
                .andReturn();
        String incId = objectMapper.readTree(incRes.getResponse().getContentAsString()).get("id").asText();

        MvcResult expRes = mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"amount\":650,\"category\":\"Groceries\",\"date\":\"2026-12-15\",\"description\":\"Weekly groceries\",\"paymentMode\":\"UPI\",\"vendor\":\"FreshMart\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String txId = objectMapper.readTree(expRes.getResponse().getContentAsString()).get("id").asText();

        // 6. Verify Dashboard & Budget Exceeded Alert
        mockMvc.perform(get("/api/analytics/dashboard").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monthIncome").value(25000.0))
                .andExpect(jsonPath("$.monthExpenses").value(650.0))
                .andExpect(jsonPath("$.monthSavings").value(24350.0))
                .andExpect(jsonPath("$.exceededBudgets[0].category").value("Groceries"))
                .andExpect(jsonPath("$.exceededBudgets[0].status").value("EXCEEDED"));

        // 7. Prevent deleting category with existing transactions/budgets
        mockMvc.perform(delete("/api/categories/" + groceriesId))
                .andExpect(status().isConflict());

        // 8. Edit transaction to 300 and verify budget returns to NORMAL
        mockMvc.perform(put("/api/transactions/" + txId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"EXPENSE\",\"amount\":300,\"category\":\"Groceries\",\"date\":\"2026-12-15\",\"description\":\"Weekly groceries\",\"paymentMode\":\"UPI\",\"vendor\":\"FreshMart\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(300.0));

        mockMvc.perform(get("/api/budgets").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spentAmount").value(300.0))
                .andExpect(jsonPath("$[0].status").value("NORMAL"));

        // 9. Delete transactions, budget, and custom categories
        mockMvc.perform(delete("/api/transactions/" + txId)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/transactions/" + incId)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/budgets/" + budgetId)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/categories/" + groceriesId)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/categories/" + bonusId)).andExpect(status().isOk());
    }

    @Test
    void goalsAndCsvExportWorkEndToEnd() throws Exception {
        MvcResult goalRes = mockMvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Emergency Fund\",\"targetAmount\":10000,\"currentAmount\":2000,\"targetDate\":\"2027-06-30\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Emergency Fund"))
                .andExpect(jsonPath("$.progressPercentage").value(20.0))
                .andReturn();
        String goalId = objectMapper.readTree(goalRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/goals/" + goalId + "/contribute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":3000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentAmount").value(5000.0))
                .andExpect(jsonPath("$.progressPercentage").value(50.0));

        mockMvc.perform(delete("/api/goals/" + goalId))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/transactions/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")));
    }
}
