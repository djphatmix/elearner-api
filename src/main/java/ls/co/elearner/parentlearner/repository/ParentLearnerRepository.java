package ls.co.elearner.parentlearner.repository;

import ls.co.elearner.parentlearner.entity.ParentLearner;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParentLearnerRepository extends JpaRepository<ParentLearner, Long> {

    @EntityGraph(attributePaths = {"learner", "learner.profile", "learner.group", "learner.group.grade"})
    List<ParentLearner> findByProfileId(Long profileId);

    Optional<ParentLearner> findByProfileIdAndLearnerId(Long profileId, Long learnerId);
}
