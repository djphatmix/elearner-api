package ls.co.elearner.announcement.service;

import ls.co.elearner.announcement.dto.AnnouncementResponse;
import ls.co.elearner.announcement.dto.CreateAnnouncementRequest;
import ls.co.elearner.announcement.dto.UpdateAnnouncementRequest;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.notification.entity.Notification;
import ls.co.elearner.notification.service.NotificationService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.teacher.service.TeacherService;
import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnnouncementService {

    private static final int MAX_TITLE = 120;
    private static final int MAX_BODY = 2000;

    private final TeacherService teacherService;
    private final ProfileRepository profileRepository;
    private final NotificationService notificationService;

    public AnnouncementService(TeacherService teacherService,
                               ProfileRepository profileRepository,
                               NotificationService notificationService) {
        this.teacherService = teacherService;
        this.profileRepository = profileRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listForClass(Long profileId, AuthenticatedUser caller, Long groupId) {
        teacherService.getTaughtSubjects(profileId, caller, groupId);
        return notificationService.listClassNotices(profileId, groupId).stream()
                .map(n -> toResponse(n, profileId))
                .toList();
    }

    @Transactional
    public AnnouncementResponse create(Long profileId, AuthenticatedUser caller, CreateAnnouncementRequest request) {
        String title = trimmed(request.title());
        String body = trimmed(request.body());
        validateFields(title, body);
        Group group = teacherGroups(profileId, caller).get(request.classId());
        if (group == null) {
            throw new ApiException("You do not teach this class", HttpStatus.FORBIDDEN);
        }
        Profile author = profileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        long reference = notificationService.createClassNotice(profileId, group, title, body);
        return new AnnouncementResponse(
                reference,
                group.getId(),
                group.getName(),
                title,
                body,
                fullName(author),
                Instant.now(),
                true);
    }

    @Transactional
    public AnnouncementResponse update(Long profileId, Long announcementId, UpdateAnnouncementRequest request) {
        String title = trimmed(request.title());
        String body = trimmed(request.body());
        validateFields(title, body);
        List<Notification> rows = notificationService.updateClassNotice(profileId, announcementId, title, body);
        return toResponse(rows.get(0), profileId);
    }

    @Transactional
    public void delete(Long profileId, Long announcementId) {
        notificationService.deleteClassNotice(profileId, announcementId);
    }

    private Map<Long, Group> teacherGroups(Long profileId, AuthenticatedUser caller) {
        Map<Long, Group> groups = new LinkedHashMap<>();
        for (TimetableEntry lesson : teacherService.getOwnTimetable(profileId, caller)) {
            groups.putIfAbsent(lesson.getGroup().getId(), lesson.getGroup());
        }
        return groups;
    }

    private AnnouncementResponse toResponse(Notification notification, Long callerProfileId) {
        Profile author = notification.getSender();
        return new AnnouncementResponse(
                notification.getReferenceId(),
                notification.getGroup().getId(),
                notification.getGroup().getName(),
                notification.getTitle(),
                notification.getBody(),
                author == null ? "" : fullName(author),
                notification.getCreatedAt(),
                author != null && author.getId().equals(callerProfileId));
    }

    private static String fullName(Profile profile) {
        return (profile.getFirstName() + " " + profile.getLastName()).trim();
    }

    private static void validateFields(String title, String body) {
        if (title.isEmpty()) {
            throw bad("Title is required.");
        }
        if (title.length() > MAX_TITLE) {
            throw bad("Title must be " + MAX_TITLE + " characters or fewer.");
        }
        if (body.isEmpty()) {
            throw bad("Message is required.");
        }
        if (body.length() > MAX_BODY) {
            throw bad("Message must be " + MAX_BODY + " characters or fewer.");
        }
    }

    private static String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private static ApiException bad(String message) {
        return new ApiException(message, HttpStatus.BAD_REQUEST);
    }
}
