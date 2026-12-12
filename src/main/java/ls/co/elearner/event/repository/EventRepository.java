package ls.co.elearner.event.repository;

import ls.co.elearner.event.entity.Event;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {

    Page<Event> findByAccountId(Long accountId, Pageable pageable);
}
