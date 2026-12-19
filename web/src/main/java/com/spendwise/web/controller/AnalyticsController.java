package com.spendwise.web.controller;

import com.spendwise.web.service.SpendWiseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final SpendWiseService service;

    public AnalyticsController(SpendWiseService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(@RequestParam(required = false) String month) {
        return service.getDashboardData(month);
    }

    @GetMapping("/monthly")
    public Map<String, Object> monthly(@RequestParam(required = false) String month) {
        return service.getMonthlyAnalytics(month);
    }

    @GetMapping("/overall")
    public Map<String, Object> overall() {
        return service.getOverallAnalytics();
    }

    @GetMapping("/categories")
    public Map<String, Object> categories(@RequestParam(required = false) String month) {
        return service.getCategoryAnalytics(month);
    }

    @GetMapping("/budgets")
    public Map<String, Object> budgets(@RequestParam(required = false) String month) {
        return service.getBudgetAnalytics(month);
    }
}
