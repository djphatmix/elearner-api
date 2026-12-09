package ls.co.elearner.learner.mapper;

import ls.co.elearner.learner.dto.AllocationHistoryResponse;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;

public final class LearnerGroupAllocationMapper {

    private LearnerGroupAllocationMapper() {
    }

    public static AllocationHistoryResponse toResponse(LearnerGroupAllocation allocation) {
        return new AllocationHistoryResponse(
                allocation.getId(),
                allocation.getLearner().getId(),
                allocation.getPreviousGroup() == null ? null : allocation.getPreviousGroup().getId(),
                allocation.getPreviousGroup() == null ? null : allocation.getPreviousGroup().getName(),
                allocation.getNewGroup() == null ? null : allocation.getNewGroup().getId(),
                allocation.getNewGroup() == null ? null : allocation.getNewGroup().getName(),
                allocation.getAllocationMethod().name(),
                allocation.getPerformedBy(),
                allocation.getAllocatedAt()
        );
    }
}
