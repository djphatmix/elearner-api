package ls.co.elearner.dashboard.controller;

import ls.co.elearner.dashboard.dto.DashboardStatsResponse;
import ls.co.elearner.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public DashboardStatsResponse getStats(@RequestParam Long accountId) {
        return dashboardService.getStats(accountId);
    }
}
