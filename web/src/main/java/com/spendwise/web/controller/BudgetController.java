package com.spendwise.web.controller;

import com.spendwise.web.dto.BudgetRequest;
import com.spendwise.web.dto.BudgetResponse;
import com.spendwise.web.service.SpendWiseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final SpendWiseService service;

    public BudgetController(SpendWiseService service) {
        this.service = service;
    }

    @GetMapping
    public List<BudgetResponse> list(@RequestParam(required = false) String month) {
        return service.listBudgets(month);
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(@RequestBody BudgetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createBudget(request));
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@PathVariable String id, @RequestBody BudgetRequest request) {
        return service.updateBudget(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        service.deleteBudget(id);
        return Map.of("deleted", true, "id", id);
    }
}
