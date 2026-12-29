package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAttendanceResponse;
import ls.co.elearner.assessment.dto.RecentAttendanceResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.event.enums.EventCategory;
import ls.co.elearner.event.repository.EventRepository;
import ls.co.elearner.term.entity.Term;
import ls.co.elearner.term.repository.TermRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.entity.AttendanceRecord;
import ls.co.elearner.teacher.repository.AttendanceRecordRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LearnerAttendanceServiceImpl implements LearnerAttendanceService {

    private final LearnerRepository learnerRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final TermRepository termRepository;
    private final EventRepository eventRepository;

    public LearnerAttendanceServiceImpl(LearnerRepository learnerRepository,
                                        AttendanceRecordRepository attendanceRecordRepository,
                                        TimetableEntryRepository timetableEntryRepository,
                                        TermRepository termRepository,
                                        EventRepository eventRepository) {
        this.learnerRepository = learnerRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.timetableEntryRepository = timetableEntryRepository;
        this.termRepository = termRepository;
        this.eventRepository = eventRepository;
    }

    @Override
    public LearnerAttendanceResponse getAttendance(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId, LocalDate from, LocalDate to) {
        Learner learner = learnerRepository.findById(learnerId)
                .filter(l -> l.getProfile() != null && Objects.equals(l.getProfile().getAccount().getId(), accountId))
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
        if (learner.getGroup() != null) {
            assertTeacherTeachesGroup(caller, learner.getGroup().getId());
        }
        List<LearnerAttendanceResponse.Day> days = attendanceRecordRepository
                .findByLearnerIdAndLessonDateBetween(learnerId, from, to)
                .stream()
                .filter(r -> subjectId == null || Objects.equals(r.getTimetableEntry().getSubject().getId(), subjectId))
                .sorted(Comparator.comparing(AttendanceRecord::getLessonDate))
                .map(r -> new LearnerAttendanceResponse.Day(r.getLessonDate(), r.getStatus().name()))
                .toList();
        return new LearnerAttendanceResponse(from, to, days);
    }

    @Override
    public RecentAttendanceResponse getRecentAttendance(AuthenticatedUser caller, Long accountId, Long learnerId, Long subjectId, int schoolDays) {
        List<Term> terms = termRepository.findByAccountId(accountId, Sort.by("startDate").descending()).stream()
                .filter(t -> t.getStartDate() != null && t.getEndDate() != null)
                .toList();
        if (terms.isEmpty()) {
            return new RecentAttendanceResponse(null, null, null, List.of());
        }

        LocalDate today = LocalDate.now();
        LocalDate earliest = terms.get(terms.size() - 1).getStartDate();
        Set<LocalDate> holidays = new HashSet<>();
        eventRepository.findByAccountIdAndCategoryAndEndDateGreaterThanEqualAndStartDateLessThanEqual(
                        accountId, EventCategory.HOLIDAY, earliest, today)
                .forEach(e -> {
                    LocalDate d = e.getStartDate().isBefore(earliest) ? earliest : e.getStartDate();
                    LocalDate end = e.getEndDate().isAfter(today) ? today : e.getEndDate();
                    for (; !d.isAfter(end); d = d.plusDays(1)) {
                        holidays.add(d);
                    }
                });

        List<LocalDate> schoolDayList = new ArrayList<>();
        String termName = null;
        LocalDate cursor = today;
        while (schoolDayList.size() < schoolDays && !cursor.isBefore(earliest)) {
            Term term = termContaining(terms, cursor);
            boolean weekday = cursor.getDayOfWeek() != DayOfWeek.SATURDAY && cursor.getDayOfWeek() != DayOfWeek.SUNDAY;
            if (term != null && weekday && !holidays.contains(cursor)) {
                if (schoolDayList.isEmpty()) {
                    termName = term.getName();
                }
                schoolDayList.add(cursor);
            }
            cursor = cursor.minusDays(1);
        }
        if (schoolDayList.isEmpty()) {
            return new RecentAttendanceResponse(null, null, null, List.of());
        }

        LocalDate to = schoolDayList.get(0);
        LocalDate from = schoolDayList.get(schoolDayList.size() - 1);
        LearnerAttendanceResponse window = getAttendance(caller, accountId, learnerId, subjectId, from, to);
        Map<LocalDate, String> byDate = window.days().stream()
                .collect(Collectors.toMap(LearnerAttendanceResponse.Day::date, LearnerAttendanceResponse.Day::status, (a, b) -> a));
        List<LearnerAttendanceResponse.Day> days = schoolDayList.stream()
                .sorted()
                .map(d -> new LearnerAttendanceResponse.Day(d, byDate.getOrDefault(d, "NONE")))
                .toList();
        return new RecentAttendanceResponse(from, to, termName, days);
    }

    private Term termContaining(List<Term> terms, LocalDate date) {
        return terms.stream()
                .filter(t -> !date.isBefore(t.getStartDate()) && !date.isAfter(t.getEndDate().toLocalDate()))
                .findFirst()
                .orElse(null);
    }

    private void assertTeacherTeachesGroup(AuthenticatedUser caller, Long groupId) {
        if (caller == null || caller.role() != Role.TEACHER) {
            return;
        }
        if (!timetableEntryRepository.existsByTeacherProfileIdAndGroupId(caller.profileId(), groupId)) {
            throw new ApiException("You can only view attendance for classes you teach", HttpStatus.FORBIDDEN);
        }
    }
}
