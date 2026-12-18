package ls.co.elearner.assessment.service;

import ls.co.elearner.assessment.dto.LearnerAttendanceResponse;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.entity.AttendanceRecord;
import ls.co.elearner.teacher.repository.AttendanceRecordRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class LearnerAttendanceServiceImpl implements LearnerAttendanceService {

    private final LearnerRepository learnerRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public LearnerAttendanceServiceImpl(LearnerRepository learnerRepository,
                                        AttendanceRecordRepository attendanceRecordRepository,
                                        TimetableEntryRepository timetableEntryRepository) {
        this.learnerRepository = learnerRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.timetableEntryRepository = timetableEntryRepository;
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

    private void assertTeacherTeachesGroup(AuthenticatedUser caller, Long groupId) {
        if (caller == null || caller.role() != Role.TEACHER) {
            return;
        }
        if (!timetableEntryRepository.existsByTeacherProfileIdAndGroupId(caller.profileId(), groupId)) {
            throw new ApiException("You can only view attendance for classes you teach", HttpStatus.FORBIDDEN);
        }
    }
}
