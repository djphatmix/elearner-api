package ls.co.elearner.notification.service;

import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.notification.dto.NoticeRequest;
import ls.co.elearner.notification.dto.NotificationResponse;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.repository.NotificationRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final ProfileRepository profileRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TeacherRepository teacherRepository;
    private final LearnerRepository learnerRepository;
    private final GroupRepository groupRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               ProfileRepository profileRepository,
                               TimetableEntryRepository timetableEntryRepository,
                               TeacherRepository teacherRepository,
                               LearnerRepository learnerRepository,
                               GroupRepository groupRepository) {
        this.notificationRepository = notificationRepository;
        this.profileRepository = profileRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.teacherRepository = teacherRepository;
        this.learnerRepository = learnerRepository;
        this.groupRepository = groupRepository;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(AuthenticatedUser caller, Notification.Kind kind, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE));
        Page<Notification> result = kind == null
                ? notificationRepository.findByRecipientIdOrderByCreatedAtDesc(caller.profileId(), pageable)
                : notificationRepository.findByRecipientIdAndKindOrderByCreatedAtDesc(caller.profileId(), kind, pageable);
        return result.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(AuthenticatedUser caller) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(caller.profileId());
    }

    @Transactional
    public NotificationResponse markRead(AuthenticatedUser caller, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, caller.profileId())
                .orElseThrow(() -> new ApiException("Notification not found", HttpStatus.NOT_FOUND));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllRead(AuthenticatedUser caller) {
        notificationRepository.markAllReadForRecipient(caller.profileId(), Instant.now());
    }

    /** Creates one class notice row per teacher of the group, including the author. Returns the shared reference. */
    @Transactional
    public long createClassNotice(Long authorProfileId, Group group, String title, String body) {
        Profile author = profileRepository.findById(authorProfileId)
                .orElseThrow(() -> new ApiException("Author profile not found", HttpStatus.NOT_FOUND));
        Set<Long> recipients = timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(group.getId()).stream()
                .filter(entry -> entry.getTeacher() != null && entry.getTeacher().getProfile() != null)
                .map(entry -> entry.getTeacher().getProfile().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(group.getId()).stream()
                .filter(learner -> learner.getProfile() != null)
                .forEach(learner -> recipients.add(learner.getProfile().getId()));
        long reference = notificationRepository.nextClassNoticeReference();
        saveFor(recipients, author, Notification.Kind.NOTICE, Notification.Scope.CLASS, group, reference, title, body);
        return reference;
    }

    @Transactional(readOnly = true)
    public List<Notification> listClassNotices(Long recipientProfileId, Long groupId) {
        return notificationRepository.findByRecipientIdAndKindAndScopeAndGroupIdOrderByCreatedAtDesc(
                recipientProfileId, Notification.Kind.NOTICE, Notification.Scope.CLASS, groupId);
    }

    /** Updates every row of a class notice. Only the sender may edit. */
    @Transactional
    public List<Notification> updateClassNotice(Long callerProfileId, Long reference, String title, String body) {
        List<Notification> rows = classNoticeRows(reference);
        assertSender(rows, callerProfileId, "Only the author can edit this announcement");
        Instant now = Instant.now();
        rows.forEach(n -> {
            n.setTitle(title);
            n.setBody(body);
            n.setUpdatedAt(now);
        });
        return rows;
    }

    /** Updates every row of any notice sent by the caller, regardless of audience. */
    @Transactional
    public List<Notification> updateNotice(Long callerProfileId, Long reference, String title, String body) {
        List<Notification> rows = notificationRepository.findByKindAndReferenceId(Notification.Kind.NOTICE, reference);
        if (rows.isEmpty()) {
            throw new ApiException("Notice not found", HttpStatus.NOT_FOUND);
        }
        assertSender(rows, callerProfileId, "Only the author can edit this notice");
        Instant now = Instant.now();
        rows.forEach(n -> {
            n.setTitle(title);
            n.setBody(body);
            n.setUpdatedAt(now);
        });
        return rows;
    }

    /** Deletes every row of a class notice. Only the sender may delete. */
    @Transactional
    public void deleteClassNotice(Long callerProfileId, Long reference) {
        List<Notification> rows = classNoticeRows(reference);
        assertSender(rows, callerProfileId, "Only the author can delete this announcement");
        notificationRepository.deleteAll(rows);
    }

    /** Deletes every row of a notice. Admins may delete any notice; other senders only their own. */
    @Transactional
    public void deleteNotice(AuthenticatedUser caller, Long reference) {
        List<Notification> rows = notificationRepository.findByKindAndReferenceId(Notification.Kind.NOTICE, reference);
        if (rows.isEmpty()) {
            throw new ApiException("Notice not found", HttpStatus.NOT_FOUND);
        }
        boolean isAdmin = caller.role() == Role.ADMIN || caller.role() == Role.SUPER_ADMIN;
        if (!isAdmin) {
            assertSender(rows, caller.profileId(), "Only the author can delete this notice");
        }
        notificationRepository.deleteAll(rows);
    }

    private List<Notification> classNoticeRows(Long reference) {
        List<Notification> rows = notificationRepository.findByKindAndScopeAndReferenceId(
                Notification.Kind.NOTICE, Notification.Scope.CLASS, reference);
        if (rows.isEmpty()) {
            throw new ApiException("Announcement not found", HttpStatus.NOT_FOUND);
        }
        return rows;
    }

    private static void assertSender(List<Notification> rows, Long callerProfileId, String message) {
        boolean isAuthor = rows.stream()
                .anyMatch(n -> n.getSender() != null && n.getSender().getId().equals(callerProfileId));
        if (!isAuthor) {
            throw new ApiException(message, HttpStatus.FORBIDDEN);
        }
    }

    /**
     * Sends a notice. Teachers may target other teachers in the school or a class they teach.
     * Admins may additionally target any class in the school or the whole school.
     */
    @Transactional
    public void sendNotice(AuthenticatedUser caller, NoticeRequest request) {
        if (caller.accountId() == null) {
            throw new ApiException("Only school staff can send notices", HttpStatus.FORBIDDEN);
        }
        boolean isAdmin = caller.role() == Role.ADMIN;
        if (!isAdmin && request.audience() == NoticeRequest.Audience.SCHOOL) {
            throw new ApiException("Only admins can send school-wide notices", HttpStatus.FORBIDDEN);
        }
        Profile sender = profileRepository.findById(caller.profileId())
                .orElseThrow(() -> new ApiException("Sender profile not found", HttpStatus.NOT_FOUND));
        String title = request.title().trim();
        String body = request.body().trim();

        switch (request.audience()) {
            case TEACHERS -> {
                Set<Long> recipients = new LinkedHashSet<>();
                teacherRepository.findByProfileAccountId(caller.accountId(), Pageable.unpaged())
                        .forEach(teacher -> recipients.add(teacher.getProfile().getId()));
                long reference = notificationRepository.nextClassNoticeReference();
                saveFor(recipients, sender, Notification.Kind.NOTICE, Notification.Scope.TEACHERS, null, reference, title, body);
            }
            case CLASS -> {
                if (request.classId() == null) {
                    throw new ApiException("classId is required for class notices", HttpStatus.BAD_REQUEST);
                }
                Group group = groupRepository.findByIdAndGradeAccountId(request.classId(), caller.accountId())
                        .orElseThrow(() -> new ApiException("Class not found", HttpStatus.NOT_FOUND));
                if (!isAdmin && !teachesGroup(caller.profileId(), group.getId())) {
                    throw new ApiException("You do not teach this class", HttpStatus.FORBIDDEN);
                }
                createClassNotice(caller.profileId(), group, title, body);
            }
            case SCHOOL -> {
                Set<Long> recipients = new LinkedHashSet<>();
                teacherRepository.findByProfileAccountId(caller.accountId(), Pageable.unpaged())
                        .forEach(teacher -> recipients.add(teacher.getProfile().getId()));
                long reference = notificationRepository.nextClassNoticeReference();
                saveFor(recipients, sender, Notification.Kind.NOTICE, Notification.Scope.SCHOOL, null, reference, title, body);
            }
        }
    }

    private boolean teachesGroup(Long profileId, Long groupId) {
        return timetableEntryRepository.findByGroupIdOrderByPeriodStartTimeAsc(groupId).stream()
                .anyMatch(entry -> entry.getTeacher() != null
                        && entry.getTeacher().getProfile() != null
                        && entry.getTeacher().getProfile().getId().equals(profileId));
    }

    private void saveFor(Set<Long> recipientIds, Profile sender, Notification.Kind kind, Notification.Scope scope,
                         Group group, Long referenceId, String title, String body) {
        if (recipientIds.isEmpty()) {
            return;
        }
        List<Notification> notifications = profileRepository.findAllById(recipientIds).stream()
                .map(recipient -> {
                    Notification n = new Notification();
                    n.setRecipient(recipient);
                    n.setSender(sender);
                    n.setKind(kind);
                    n.setScope(scope);
                    n.setTitle(title);
                    n.setBody(body);
                    n.setReferenceId(referenceId);
                    n.setGroup(group);
                    return n;
                })
                .toList();
        notificationRepository.saveAll(notifications);
    }
}
