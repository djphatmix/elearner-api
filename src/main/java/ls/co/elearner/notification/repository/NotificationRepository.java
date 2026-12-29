package ls.co.elearner.notification.repository;

import ls.co.elearner.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @EntityGraph(attributePaths = "sender")
    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId, Pageable pageable);

    @EntityGraph(attributePaths = "sender")
    Page<Notification> findByRecipientIdAndKindOrderByCreatedAtDesc(Long recipientId, Notification.Kind kind, Pageable pageable);

    @EntityGraph(attributePaths = {"sender", "group"})
    List<Notification> findByRecipientIdAndKindAndScopeAndGroupIdOrderByCreatedAtDesc(
            Long recipientId, Notification.Kind kind, Notification.Scope scope, Long groupId);

    @EntityGraph(attributePaths = {"sender", "group"})
    List<Notification> findByKindAndScopeAndReferenceId(Notification.Kind kind, Notification.Scope scope, Long referenceId);

    @EntityGraph(attributePaths = {"sender", "group"})
    List<Notification> findByKindAndReferenceId(Notification.Kind kind, Long referenceId);

    @Query(value = "SELECT nextval('class_notice_seq')", nativeQuery = true)
    long nextClassNoticeReference();

    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    @EntityGraph(attributePaths = "sender")
    Optional<Notification> findByIdAndRecipientId(Long id, Long recipientId);

    List<Notification> findByRecipientIdAndReadAtIsNull(Long recipientId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.recipient.id = :recipientId and n.readAt is null")
    int markAllReadForRecipient(@Param("recipientId") Long recipientId, @Param("now") java.time.Instant now);
}
