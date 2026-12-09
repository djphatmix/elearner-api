package ls.co.elearner.learner.service;

import ls.co.elearner.learner.dto.BulkAllocateLearnersRequest;
import ls.co.elearner.learner.dto.BulkAllocateLearnersResponse;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface LearnerService {

    void addLearner(CreateLearnerRequest createLearnerRequest);

    Page<Learner> listLearners(Long accountId, Long gradeId, Long groupId, Boolean unassignedOnly, Pageable pageable);

    void updateLearner(Long learnerId, UpdateLearnerRequest updateLearnerRequest);

    void deleteLearner(Long learnerId);

    Learner getLearner(Long learnerId);

    BulkAllocateLearnersResponse bulkAllocate(Long gradeId, Long groupId, BulkAllocateLearnersRequest request);

    List<LearnerGroupAllocation> listAllocationHistory(Long learnerId);
}
