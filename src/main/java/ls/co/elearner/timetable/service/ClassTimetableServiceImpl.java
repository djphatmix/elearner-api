package ls.co.elearner.timetable.service;

import ls.co.elearner.activity.service.ActivityActor;
import ls.co.elearner.activity.service.ActivityService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.period.entity.Period;
import ls.co.elearner.period.entity.PeriodType;
import ls.co.elearner.period.repository.PeriodRepository;
import ls.co.elearner.subject.entity.Subject;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.dto.TimetableLessonRequest;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ClassTimetableServiceImpl implements ClassTimetableService {

    private static final Set<String> VALID_DAYS = Set.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY");

    private final TimetableEntryRepository timetableEntryRepository;
    private final GroupRepository groupRepository;
    private final PeriodRepository periodRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final ActivityService activityService;
    private final ActivityActor activityActor;

    public ClassTimetableServiceImpl(TimetableEntryRepository timetableEntryRepository,
                                      GroupRepository groupRepository,
                                      PeriodRepository periodRepository,
                                      SubjectRepository subjectRepository,
                                      TeacherRepository teacherRepository,
                                      ActivityService activityService,
                                      ActivityActor activityActor) {
        this.timetableEntryRepository = timetableEntryRepository;
        this.groupRepository = groupRepository;
        this.periodRepository = periodRepository;
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
        this.activityService = activityService;
        this.activityActor = activityActor;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableEntry> listForAccount(Long accountId, Integer year) {
        return timetableEntryRepository.findByGroupGradeAccountIdAndYearOrderByPeriodStartTimeAsc(accountId, year);
    }

    @Override
    @Transactional
    public void replaceClassTimetable(Long classId, Long accountId, Integer year, List<TimetableLessonRequest> lessons) {
        Group group = groupRepository.findByIdAndGradeAccountId(classId, accountId)
                .orElseThrow(() -> new ApiException("Class with id " + classId + " not found", HttpStatus.NOT_FOUND));

        Map<String, TimetableEntry> existingBySlot = timetableEntryRepository.findByGroupIdAndYearOrderByPeriodStartTimeAsc(classId, year)
                .stream()
                .collect(Collectors.toMap(e -> slotKey(e.getDayOfWeek(), e.getPeriod().getId()), e -> e));

        Map<String, Subject> previousSubjects = existingBySlot.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getSubject()));
        Map<String, Teacher> previousTeachers = existingBySlot.entrySet().stream()
                .filter(e -> e.getValue().getTeacher() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getTeacher()));
        Set<String> seenSlots = new HashSet<>();
        List<TimetableEntry> toSave = new ArrayList<>();
        for (TimetableLessonRequest lesson : lessons) {
            String dayOfWeek = lesson.dayOfWeek() == null ? null : lesson.dayOfWeek().toUpperCase();
            if (!VALID_DAYS.contains(dayOfWeek)) {
                throw new ApiException("'" + lesson.dayOfWeek() + "' is not a valid day of the week", HttpStatus.BAD_REQUEST);
            }
            String slot = slotKey(dayOfWeek, lesson.periodId());
            if (!seenSlots.add(slot)) {
                throw new ApiException("Only one lesson can be scheduled per day and period", HttpStatus.BAD_REQUEST);
            }

            Period period = periodRepository.findByIdAndAccountId(lesson.periodId(), accountId)
                    .orElseThrow(() -> new ApiException("Period with id " + lesson.periodId() + " not found", HttpStatus.NOT_FOUND));
            if (period.getPeriodType() != PeriodType.LESSON) {
                throw new ApiException("Lessons cannot be scheduled during a break", HttpStatus.BAD_REQUEST);
            }
            Subject subject = subjectRepository.findByIdAndAccountId(lesson.subjectId(), accountId)
                    .orElseThrow(() -> new ApiException("Subject with id " + lesson.subjectId() + " not found", HttpStatus.NOT_FOUND));

            Teacher teacher = null;
            if (lesson.teacherId() != null) {
                teacher = teacherRepository.findByIdAndProfileAccountId(lesson.teacherId(), accountId)
                        .orElseThrow(() -> new ApiException("Teacher with id " + lesson.teacherId() + " not found", HttpStatus.NOT_FOUND));
                if (timetableEntryRepository.existsByTeacherIdAndYearAndDayOfWeekAndPeriodIdAndGroupIdNot(
                        teacher.getId(), year, dayOfWeek, lesson.periodId(), classId)) {
                    throw new ApiException("This teacher is already teaching another class at that time", HttpStatus.CONFLICT);
                }
            }

            TimetableEntry entry = existingBySlot.remove(slot);
            if (entry == null) {
                entry = new TimetableEntry();
                entry.setGroup(group);
            }
            entry.setPeriod(period);
            entry.setYear(year);
            entry.setDayOfWeek(dayOfWeek);
            entry.setSubject(subject);
            entry.setTeacher(teacher);
            entry.setRoom(lesson.room());
            toSave.add(entry);
        }

        String userName = activityActor.currentUserName();
        for (TimetableEntry entry : toSave) {
            Subject previous = previousSubjects.get(slotKey(entry.getDayOfWeek(), entry.getPeriod().getId()));
            if (previous == null) {
                activityService.record(accountId, userName, "added " + entry.getSubject().getName()
                        + " to " + entry.getPeriod().getName()
                        + " in " + group.getName(), entry.getSubject().getName());
            } else if (!previous.getId().equals(entry.getSubject().getId())) {
                activityService.record(accountId, userName, "changed " + entry.getPeriod().getName()
                        + " subject from " + previous.getName() + " to " + entry.getSubject().getName()
                        + " in " + group.getName(), null);
            }
            String slot = slotKey(entry.getDayOfWeek(), entry.getPeriod().getId());
            Teacher previousTeacher = previousTeachers.get(slot);
            Long previousTeacherId = previousTeacher == null ? null : previousTeacher.getId();
            Long newTeacherId = entry.getTeacher() == null ? null : entry.getTeacher().getId();
            if (previous != null && !Objects.equals(previousTeacherId, newTeacherId)) {
                String from = previousTeacher == null ? "unassigned" : previousTeacher.getProfile().getFirstName() + " " + previousTeacher.getProfile().getLastName();
                String to = entry.getTeacher() == null ? "unassigned" : entry.getTeacher().getProfile().getFirstName() + " " + entry.getTeacher().getProfile().getLastName();
                activityService.record(accountId, userName, "changed " + entry.getSubject().getName()
                        + " teacher from " + from + " to " + to
                        + " for " + entry.getPeriod().getName()
                        + " (" + group.getName() + ")", null);
            }
        }
        if (!existingBySlot.isEmpty()) {
            timetableEntryRepository.deleteAll(existingBySlot.values());
        }
        timetableEntryRepository.saveAll(toSave);
    }

    private static String slotKey(String dayOfWeek, Long periodId) {
        return dayOfWeek + "|" + periodId;
    }
}
