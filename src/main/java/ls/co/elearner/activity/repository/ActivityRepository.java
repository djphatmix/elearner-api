package ls.co.elearner.activity.repository;

import ls.co.elearner.activity.entity.Activity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByAccountIdOrderByOccurredAtDesc(Long accountId, Pageable pageable);
}
