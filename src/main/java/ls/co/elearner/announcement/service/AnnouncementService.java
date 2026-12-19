package ls.co.elearner.announcement.service;

import ls.co.elearner.announcement.dto.AnnouncementResponse;
import ls.co.elearner.announcement.dto.CreateAnnouncementRequest;
import ls.co.elearner.announcement.dto.UpdateAnnouncementRequest;
import ls.co.elearner.announcement.entity.Announcement;
import ls.co.elearner.announcement.repository.AnnouncementRepository;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.notification.service.NotificationService;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.teacher.service.TeacherService;
import ls.co.elearner.timetable.entity.TimetableEntry;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnnouncementService {

    private static final int MAX_TITLE = 120;
    private static final int MAX_BODY = 2000;

    private final AnnouncementRepository announcementRepository;
    private final TeacherService teacherService;
    private final ProfileRepository profileRepository;
    private final NotificationService notificationService;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               TeacherService teacherService,
                               ProfileRepository profileRepository,
                               NotificationService notificationService) {
        this.announcementRepository = announcementRepository;
        this.teacherService = teacherService;
        this.profileRepository = profileRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listForClass(Long profileId, AuthenticatedUser caller, Long groupId) {
        teacherService.getTaughtSubjects(profileId, caller, groupId);
        return announcementRepository.findByGroupIdOrderByCreatedAtDesc(groupId).stream()
                .map(a -> toResponse(a, profileId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> listRecent(Long profileId, AuthenticatedUser caller, int days) {
        Collection<Long> groupIds = teacherGroups(profileId, caller).keySet();
        if (groupIds.isEmpty()) {
            return List.of();
        }
        Instant since = Instant.now().minus(Duration.ofDays(Math.max(1, days)));
        return announcementRepository.findByGroupIdInAndCreatedAtAfterOrderByCreatedAtDesc(groupIds, since).stream()
                .map(a -> toResponse(a, profileId))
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

        Announcement announcement = new Announcement();
        announcement.setGroup(group);
        announcement.setAuthor(author);
        announcement.setTitle(title);
        announcement.setBody(body);
        Announcement saved = announcementRepository.save(announcement);
        notificationService.notifyClassNotice(profileId, group.getId(), saved.getId(), title, body);
        return toResponse(saved, profileId);
    }

    @Transactional
    public AnnouncementResponse update(Long profileId, Long announcementId, UpdateAnnouncementRequest request) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ApiException("Announcement not found", HttpStatus.NOT_FOUND));
        if (!announcement.getAuthor().getId().equals(profileId)) {
            throw new ApiException("Only the author can edit this announcement", HttpStatus.FORBIDDEN);
        }
        String title = trimmed(request.title());
        String body = trimmed(request.body());
        validateFields(title, body);
        announcement.setTitle(title);
        announcement.setBody(body);
        return toResponse(announcementRepository.save(announcement), profileId);
    }

    @Transactional
    public void delete(Long profileId, Long announcementId) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new ApiException("Announcement not found", HttpStatus.NOT_FOUND));
        if (!announcement.getAuthor().getId().equals(profileId)) {
            throw new ApiException("Only the author can delete this announcement", HttpStatus.FORBIDDEN);
        }
        announcementRepository.delete(announcement);
    }

    private Map<Long, Group> teacherGroups(Long profileId, AuthenticatedUser caller) {
        Map<Long, Group> groups = new LinkedHashMap<>();
        for (TimetableEntry lesson : teacherService.getOwnTimetable(profileId, caller)) {
            groups.putIfAbsent(lesson.getGroup().getId(), lesson.getGroup());
        }
        return groups;
    }

    private AnnouncementResponse toResponse(Announcement announcement, Long callerProfileId) {
        Group group = announcement.getGroup();
        Profile author = announcement.getAuthor();
        return new AnnouncementResponse(
                announcement.getId(),
                group.getId(),
                group.getName(),
                announcement.getTitle(),
                announcement.getBody(),
                (author.getFirstName() + " " + author.getLastName()).trim(),
                announcement.getCreatedAt(),
                author.getId().equals(callerProfileId));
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
