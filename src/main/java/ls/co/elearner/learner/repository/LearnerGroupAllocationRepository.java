package ls.co.elearner.learner.repository;

import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearnerGroupAllocationRepository extends JpaRepository<LearnerGroupAllocation, Long> {

    @EntityGraph(attributePaths = {"previousGroup", "newGroup"})
    List<LearnerGroupAllocation> findByLearnerIdOrderByAllocatedAtDesc(Long learnerId);
}
