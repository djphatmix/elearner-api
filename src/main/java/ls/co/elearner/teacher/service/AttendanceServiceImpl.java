package ls.co.elearner.teacher.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.dto.AttendanceClassLessonsResponse;
import ls.co.elearner.teacher.dto.AttendanceRegisterResponse;
import ls.co.elearner.teacher.dto.RecordedAttendanceLessonDto;
import ls.co.elearner.teacher.dto.SaveAttendanceRequest;
import ls.co.elearner.teacher.entity.AttendanceRecord;
import ls.co.elearner.teacher.repository.AttendanceRecordRepository;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.entity.TimetableEntry;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final TeacherRepository teacherRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final LearnerRepository learnerRepository;

    @Override
    @Transactional(readOnly = true)
    public List<RecordedAttendanceLessonDto> listRecordedLessons(Long profileId, LocalDate date, AuthenticatedUser caller) {
        requireAccessibleTeacher(profileId, caller);
        requireSchoolDay(date);
        Map<String, RecordedAttendanceLessonDto> unique = new LinkedHashMap<>();
        for (AttendanceRecord record : attendanceRecordRepository.findByTimetableEntryTeacherProfileIdAndLessonDate(profileId, date)) {
            TimetableEntry entry = record.getTimetableEntry();
            if (!entry.getTeacher().getProfile().getId().equals(profileId)) {
                continue;
            }
            unique.putIfAbsent(
                    entry.getGroup().getId() + ":" + entry.getPeriod().getId(),
                    new RecordedAttendanceLessonDto(entry.getGroup().getId(), entry.getPeriod().getId()));
        }
        return new ArrayList<>(unique.values());
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceClassLessonsResponse listClassLessons(Long profileId, Long groupId, LocalDate date, AuthenticatedUser caller) {
        requireAccessibleTeacher(profileId, caller);
        if (date.isAfter(LocalDate.now())) {
            throw new ApiException("Attendance cannot be recorded for a future date", HttpStatus.BAD_REQUEST);
        }
        if (isWeekend(date)) {
            return new AttendanceClassLessonsResponse(true, List.of());
        }
        String dayOfWeek = date.getDayOfWeek().name();
        List<TimetableEntry> entries = timetableEntryRepository
                .findByTeacherProfileIdAndDayOfWeekOrderByPeriodStartTimeAsc(profileId, dayOfWeek)
                .stream()
                .filter(entry -> entry.getGroup().getId().equals(groupId))
                .toList();

        Set<Long> recordedPeriodIds = attendanceRecordRepository
                .findByTimetableEntryTeacherProfileIdAndLessonDate(profileId, date)
                .stream()
                .filter(record -> record.getTimetableEntry().getGroup().getId().equals(groupId))
                .map(record -> record.getTimetableEntry().getPeriod().getId())
                .collect(Collectors.toSet());

        List<AttendanceClassLessonsResponse.LessonDto> lessons = entries.stream()
                .map(entry -> new AttendanceClassLessonsResponse.LessonDto(
                        entry.getPeriod().getId(),
                        entry.getPeriod().getName(),
                        entry.getPeriod().getStartTime().toString(),
                        entry.getPeriod().getEndTime().toString(),
                        entry.getSubject().getId(),
                        entry.getSubject().getName(),
                        recordedPeriodIds.contains(entry.getPeriod().getId())))
                .toList();
        return new AttendanceClassLessonsResponse(false, lessons);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceRegisterResponse getRegister(Long profileId, Long groupId, Long periodId, LocalDate date, AuthenticatedUser caller) {
        requireAccessibleTeacher(profileId, caller);
        requireSchoolDay(date);
        TimetableEntry entry = findLesson(profileId, groupId, periodId, date);
        List<Learner> learners = learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(groupId);
        Map<Long, AttendanceRecord> existing = attendanceRecordRepository
                .findByTimetableEntryIdAndLessonDate(entry.getId(), date)
                .stream()
                .collect(Collectors.toMap(record -> record.getLearner().getId(), record -> record, (a, b) -> a));
        Instant recordedAt = existing.values().stream()
                .map(AttendanceRecord::getRecordedAt)
                .filter(value -> value != null)
                .max(Instant::compareTo)
                .orElse(null);
        return toRegister(learners, existing, recordedAt);
    }

    @Override
    public AttendanceRegisterResponse saveRegister(Long profileId, SaveAttendanceRequest request, AuthenticatedUser caller) {
        requireAccessibleTeacher(profileId, caller);
        requireSchoolDay(request.lessonDate());
        if (request.lessonDate().isAfter(LocalDate.now())) {
            throw new ApiException("Attendance cannot be recorded for a future date", HttpStatus.BAD_REQUEST);
        }
        TimetableEntry entry = findLesson(profileId, request.groupId(), request.periodId(), request.lessonDate());
        List<Learner> learners = learnerRepository.findByGroupIdOrderByProfileFirstNameAscProfileLastNameAsc(request.groupId());
        Set<Long> classLearnerIds = learners.stream().map(Learner::getId).collect(Collectors.toSet());

        Map<Long, AttendanceRecord.Status> statusByLearner = new HashMap<>();
        for (SaveAttendanceRequest.AttendanceEntryDto item : request.entries()) {
            if (!classLearnerIds.contains(item.learnerId())) {
                throw new ApiException("A learner in this register is not in the class", HttpStatus.BAD_REQUEST);
            }
            statusByLearner.put(item.learnerId(), parseStatus(item.status()));
        }
        if (!statusByLearner.keySet().containsAll(classLearnerIds)) {
            long missing = classLearnerIds.size() - statusByLearner.size();
            throw new ApiException("Mark " + missing + " more learner(s) before saving", HttpStatus.BAD_REQUEST);
        }

        Map<Long, AttendanceRecord> existing = attendanceRecordRepository
                .findByTimetableEntryIdAndLessonDate(entry.getId(), request.lessonDate())
                .stream()
                .collect(Collectors.toMap(record -> record.getLearner().getId(), record -> record, (a, b) -> a));

        Instant now = Instant.now();
        Map<Long, Learner> learnerById = learners.stream().collect(Collectors.toMap(Learner::getId, l -> l));
        for (Map.Entry<Long, AttendanceRecord.Status> status : statusByLearner.entrySet()) {
            AttendanceRecord record = existing.get(status.getKey());
            if (record == null) {
                record = new AttendanceRecord();
                record.setTimetableEntry(entry);
                record.setLearner(learnerById.get(status.getKey()));
                record.setLessonDate(request.lessonDate());
            }
            record.setStatus(status.getValue());
            record.setRecordedAt(now);
            existing.put(status.getKey(), attendanceRecordRepository.save(record));
        }
        return toRegister(learners, existing, now);
    }

    private AttendanceRegisterResponse toRegister(List<Learner> learners, Map<Long, AttendanceRecord> existing, Instant recordedAt) {
        List<AttendanceRegisterResponse.RegisterLearnerDto> rows = learners.stream()
                .map(learner -> {
                    AttendanceRecord record = existing.get(learner.getId());
                    return new AttendanceRegisterResponse.RegisterLearnerDto(
                            learner.getId(),
                            learner.getProfile().getFirstName(),
                            learner.getProfile().getLastName(),
                            record == null ? null : record.getStatus().name());
                })
                .toList();
        return new AttendanceRegisterResponse(rows, recordedAt);
    }

    private TimetableEntry findLesson(Long profileId, Long groupId, Long periodId, LocalDate date) {
        Optional<TimetableEntry> entry = timetableEntryRepository
                .findFirstByTeacherProfileIdAndGroupIdAndPeriodIdAndDayOfWeek(profileId, groupId, periodId, date.getDayOfWeek().name());
        return entry.orElseThrow(() -> new ApiException("Lesson not found for this teacher", HttpStatus.NOT_FOUND));
    }

    private AttendanceRecord.Status parseStatus(String value) {
        try {
            return AttendanceRecord.Status.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ApiException("Choose Present, Late or Absent for each learner", HttpStatus.BAD_REQUEST);
        }
    }

    private void requireSchoolDay(LocalDate date) {
        if (isWeekend(date)) {
            throw new ApiException("Attendance is only recorded on school days", HttpStatus.BAD_REQUEST);
        }
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek().getValue() >= 6;
    }

    private void requireAccessibleTeacher(Long profileId, AuthenticatedUser caller) {
        teacherRepository.findByProfileId(profileId)
                .orElseThrow(() -> new ApiException("Teacher not found", HttpStatus.NOT_FOUND));
        boolean isAdmin = caller.role() == Role.SUPER_ADMIN || caller.role() == Role.ADMIN;
        if (!isAdmin && !profileId.equals(caller.profileId())) {
            throw new ApiException("You can only access your own attendance", HttpStatus.FORBIDDEN);
        }
    }
}
