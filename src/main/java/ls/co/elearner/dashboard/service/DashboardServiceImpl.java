package ls.co.elearner.dashboard.service;

import ls.co.elearner.dashboard.dto.DashboardStatsResponse;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.period.entity.PeriodType;
import ls.co.elearner.period.repository.PeriodRepository;
import ls.co.elearner.subject.repository.SubjectRepository;
import ls.co.elearner.teacher.repository.TeacherRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final GradeRepository gradeRepository;
    private final GroupRepository groupRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final LearnerRepository learnerRepository;
    private final PeriodRepository periodRepository;
    private final TimetableEntryRepository timetableEntryRepository;

    public DashboardServiceImpl(GradeRepository gradeRepository,
                                GroupRepository groupRepository,
                                SubjectRepository subjectRepository,
                                TeacherRepository teacherRepository,
                                LearnerRepository learnerRepository,
                                PeriodRepository periodRepository,
                                TimetableEntryRepository timetableEntryRepository) {
        this.gradeRepository = gradeRepository;
        this.groupRepository = groupRepository;
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
        this.learnerRepository = learnerRepository;
        this.periodRepository = periodRepository;
        this.timetableEntryRepository = timetableEntryRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats(Long accountId) {
        // Pending requests have no backend module yet.
        return new DashboardStatsResponse(
                gradeRepository.countByAccountId(accountId),
                subjectRepository.countByAccountId(accountId),
                teacherRepository.countByProfileAccountId(accountId),
                learnerRepository.countByProfileAccountId(accountId),
                learnerRepository.countByProfileAccountIdAndGroupIsNull(accountId),
                periodRepository.countByAccountIdAndPeriodType(accountId, PeriodType.LESSON),
                groupRepository.countByGradeAccountId(accountId),
                timetableEntryRepository.countByGroupGradeAccountId(accountId),
                timetableEntryRepository.countDistinctClassesWithTimetableByAccountId(accountId),
                timetableEntryRepository.countDistinctTeachingAssignmentsByAccountId(accountId),
                0
        );
    }
}
