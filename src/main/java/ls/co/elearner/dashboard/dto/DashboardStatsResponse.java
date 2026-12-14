package ls.co.elearner.dashboard.dto;

public record DashboardStatsResponse(
        long grades,
        long subjects,
        long teachers,
        long learners,
        long unallocatedLearners,
        long lessonPeriods,
        long classes,
        long timetableEntries,
        long assignments,
        long pendingRequests
) {
}
