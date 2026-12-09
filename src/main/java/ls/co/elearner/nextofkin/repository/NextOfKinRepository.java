package ls.co.elearner.nextofkin.repository;

import ls.co.elearner.nextofkin.entity.NextOfKin;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NextOfKinRepository extends JpaRepository<NextOfKin, Long> {

    @EntityGraph(attributePaths = {"learner", "learner.profile"})
    List<NextOfKin> findByLearnerId(Long learnerId);
}
