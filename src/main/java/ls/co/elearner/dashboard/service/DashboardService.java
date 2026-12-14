package ls.co.elearner.dashboard.service;

import ls.co.elearner.dashboard.dto.DashboardStatsResponse;

public interface DashboardService {

    DashboardStatsResponse getStats(Long accountId);
}
