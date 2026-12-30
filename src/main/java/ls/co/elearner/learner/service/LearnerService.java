package ls.co.elearner.learner.service;

import ls.co.elearner.learner.dto.AllocateLearnersRequest;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import ls.co.elearner.timetable.dto.MyTimetableEntryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import ls.co.elearner.timetable.dto.MyTimetableEntryResponse;

import java.util.List;

public interface LearnerService {

    Long addLearner(CreateLearnerRequest createLearnerRequest);

    Page<Learner> listLearners(Long accountId, Long gradeId, Long groupId, Boolean unassignedOnly, Pageable pageable);

    void updateLearner(Long learnerId, UpdateLearnerRequest updateLearnerRequest);

    void allocateLearners(AllocateLearnersRequest allocateLearnersRequest);

    List<Learner> listAllocations(Long accountId);

    void deleteLearner(Long learnerId);

    Learner getLearner(Long learnerId);

    Learner getLearnerByProfile(Long profileId);

    List<MyTimetableEntryResponse> getLearnerTimetable(Long learnerId, Long callerProfileId, boolean staff);

    List<LearnerGroupAllocation> listAllocationHistory(Long learnerId);
}
