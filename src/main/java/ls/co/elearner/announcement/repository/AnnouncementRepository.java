package ls.co.elearner.announcement.repository;

import ls.co.elearner.announcement.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findByGroupIdOrderByCreatedAtDesc(Long groupId);

    List<Announcement> findByGroupIdInAndCreatedAtAfterOrderByCreatedAtDesc(Collection<Long> groupIds, Instant since);
}
