package com.spendwise.web.controller;

import com.spendwise.web.dto.TransactionRequest;
import com.spendwise.web.dto.TransactionResponse;
import com.spendwise.web.service.SpendWiseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final SpendWiseService service;

    public TransactionController(SpendWiseService service) {
        this.service = service;
    }

    @GetMapping
    public List<TransactionResponse> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return service.listTransactions(type, category, month, search, startDate, endDate);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv() {
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"spendwise-transactions.csv\"")
                .body(service.exportTransactionsCsv());
    }

    @GetMapping("/{id}")
    public TransactionResponse getById(@PathVariable String id) {
        return service.getTransaction(id);
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@RequestBody TransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createTransaction(request));
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@PathVariable String id, @RequestBody TransactionRequest request) {
        return service.updateTransaction(id, request);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        service.deleteTransaction(id);
        return Map.of("deleted", true, "id", id);
    }
}
