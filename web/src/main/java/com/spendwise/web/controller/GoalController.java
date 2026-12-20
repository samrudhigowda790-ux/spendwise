package com.spendwise.web.controller;

import com.spendwise.web.dto.GoalRequest;
import com.spendwise.web.dto.GoalResponse;
import com.spendwise.web.service.GoalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public List<GoalResponse> list() {
        return goalService.listGoals();
    }

    @PostMapping
    public ResponseEntity<GoalResponse> create(@RequestBody GoalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(goalService.createGoal(request));
    }

    @PostMapping("/{id}/contribute")
    public GoalResponse contribute(@PathVariable String id, @RequestBody Map<String, Double> body) {
        Double amount = (body != null) ? body.get("amount") : null;
        if (amount == null) {
            throw new IllegalArgumentException("Contribution amount is required.");
        }
        return goalService.contribute(id, amount);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable String id) {
        goalService.deleteGoal(id);
        return Map.of("deleted", true, "id", id);
    }
}
