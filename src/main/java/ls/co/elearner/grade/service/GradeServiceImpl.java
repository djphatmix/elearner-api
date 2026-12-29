package ls.co.elearner.grade.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.dto.GradeListResponse;
import ls.co.elearner.grade.dto.GradeResponse;
import ls.co.elearner.grade.dto.UpdateGradeRequest;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.mapper.GradeMapper;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.teacher.entity.Teacher;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GradeServiceImpl implements GradeService {

    private final GradeRepository gradeRepository;
    private final GroupRepository groupRepository;
    private final LearnerRepository learnerRepository;
    private final AccountService accountService;
    private final TeacherRepository teacherRepository;
    private final GradeTopicCatalogue gradeTopicCatalogue;

    public GradeServiceImpl(GradeRepository gradeRepository,
                            GroupRepository groupRepository,
                            LearnerRepository learnerRepository,
                            AccountService accountService,
                            TeacherRepository teacherRepository,
                            GradeTopicCatalogue gradeTopicCatalogue) {
        this.gradeRepository = gradeRepository;
        this.groupRepository = groupRepository;
        this.learnerRepository = learnerRepository;
        this.accountService = accountService;
        this.teacherRepository = teacherRepository;
        this.gradeTopicCatalogue = gradeTopicCatalogue;
    }

    @Override
    @Transactional
    public Grade createGrade(CreateGradeRequest request) {
        Account account = accountService.getAccount(request.accountId());
        String name = request.name();
        if (gradeRepository.existsByAccountIdAndName(account.getId(), name)) {
            throw new ApiException("Grade with name " + name + " already exists", HttpStatus.CONFLICT);
        }

        Grade grade = GradeMapper.toGrade(request, account);
        grade.setGradeLevel(GradeLevelParser.parse(name));
        if (!grade.isMultiGrouped()) {
            grade.getGroups().add(GradeMapper.toGroup(grade, name));
        }
        Grade saved = gradeRepository.save(grade);
        gradeTopicCatalogue.apply(saved);
        return saved;
    }

    @Override
    @Transactional
    public List<Grade> createGrades(Long accountId, List<String> names, boolean multiGrouped, List<String> skipped) {
        Account account = accountService.getAccount(accountId);
        List<Grade> created = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            String trimmed = name.trim();
            if (!seen.add(trimmed.toLowerCase(Locale.ROOT))
                    || gradeRepository.existsByAccountIdAndName(account.getId(), trimmed)) {
                skipped.add(trimmed);
                continue;
            }
            Grade grade = GradeMapper.toGrade(new CreateGradeRequest(accountId, trimmed, multiGrouped), account);
            grade.setGradeLevel(GradeLevelParser.parse(trimmed));
            if (!multiGrouped) {
                grade.getGroups().add(GradeMapper.toGroup(grade, trimmed));
            }
            Grade saved = gradeRepository.save(grade);
            gradeTopicCatalogue.apply(saved);
            created.add(saved);
        }
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Grade> listGrades(Long accountId) {
        return gradeRepository.findByAccountIdOrderByNameAsc(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public GradeResponse toResponse(Grade grade) {
        return GradeMapper.toGradeResponse(grade);
    }

    @Override
    @Transactional(readOnly = true)
    public GradeListResponse toListResponse(Grade grade) {
        long learnerCount = learnerRepository.countByProfileAccountIdAndGroupGradeId(
                grade.getAccount().getId(), grade.getId());
        long unallocatedLearners = learnerRepository.countByProfileAccountIdAndGroupIsNull(grade.getAccount().getId());
        return GradeMapper.toGradeListResponse(grade, learnerCount, unallocatedLearners);
    }

    @Override
    @Transactional(readOnly = true)
    public Grade getGrade(Long gradeId) {
        return findGrade(gradeId);
    }

    @Override
    @Transactional
    public Grade updateGrade(Long gradeId, UpdateGradeRequest request) {
        Grade grade = findGrade(gradeId);
        if (request.name() != null) {
            String name = request.name();
            Long accountId = grade.getAccount().getId();
            if (!name.equals(grade.getName()) && gradeRepository.existsByAccountIdAndName(accountId, name)) {
                throw new ApiException("Grade with name " + name + " already exists", HttpStatus.CONFLICT);
            }
            grade.setName(name);
            grade.setGradeLevel(GradeLevelParser.parse(name));
            gradeTopicCatalogue.apply(grade);
        }
        return grade;
    }

    @Override
    @Transactional
    public void deleteGrade(Long gradeId) {
        gradeRepository.delete(findGrade(gradeId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Group> listGroups(Long gradeId) {
        findGrade(gradeId);
        return groupRepository.findByGradeIdOrderByNameAsc(gradeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Group> listGroupsForAccount(Long accountId) {
        return groupRepository.findByGradeAccountIdOrderByGradeNameAscNameAsc(accountId);
    }

    @Override
    @Transactional
    public Group addGroup(Long gradeId, CreateGroupRequest request) {
        Grade grade = findGrade(gradeId);
        String name = request.name();
        ensureGroupNameAvailable(gradeId, name);

        if (!grade.isMultiGrouped()) {
            grade.getGroups().removeIf(existing -> existing.getName().equals(grade.getName()));
        }
        Group group = GradeMapper.toGroup(grade, name);
        group.setClassTeacher(resolveClassTeacher(request.classTeacherId(), grade));
        grade.getGroups().add(group);
        grade.setMultiGrouped(true);
        return groupRepository.save(group);
    }

    @Override
    @Transactional
    public Group updateGroup(Long gradeId, Long groupId, CreateGroupRequest request) {
        Group group = findGroup(gradeId, groupId);
        String name = request.name();
        if (!name.equals(group.getName())) {
            ensureGroupNameAvailable(gradeId, name);
        }
        group.setName(name);
        group.setClassTeacher(resolveClassTeacher(request.classTeacherId(), group.getGrade()));
        return group;
    }

    @Override
    @Transactional
    public void deleteGroup(Long gradeId, Long groupId) {
        Group group = findGroup(gradeId, groupId);
        if (learnerRepository.existsByGroupId(groupId)) {
            throw new ApiException("Group " + group.getName() + " has learners assigned and cannot be deleted", HttpStatus.CONFLICT);
        }
        Grade grade = group.getGrade();
        grade.getGroups().remove(group);
        groupRepository.delete(group);
        if (grade.getGroups().isEmpty()) {
            grade.setMultiGrouped(false);
            grade.getGroups().add(GradeMapper.toGroup(grade, grade.getName()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Group getGroupForAccount(Long groupId, Long accountId) {
        return groupRepository.findByIdAndGradeAccountId(groupId, accountId)
                .orElseThrow(() -> new ApiException("Group with id " + groupId + " not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> countLearnersByGroupIds(List<Long> groupIds) {
        if (groupIds.isEmpty()) {
            return Map.of();
        }
        return learnerRepository.countByGroupIdIn(groupIds).stream()
                .collect(Collectors.toMap(LearnerRepository.GroupLearnerCount::getGroupId,
                        LearnerRepository.GroupLearnerCount::getTotal));
    }

    private Grade findGrade(Long gradeId) {
        return gradeRepository.findById(gradeId)
                .orElseThrow(() -> new ApiException("Grade with id " + gradeId + " not found", HttpStatus.NOT_FOUND));
    }

    private Group findGroup(Long gradeId, Long groupId) {
        return groupRepository.findByIdAndGradeId(groupId, gradeId)
                .orElseThrow(() -> new ApiException("Group with id " + groupId + " not found in grade " + gradeId, HttpStatus.NOT_FOUND));
    }

    private void ensureGroupNameAvailable(Long gradeId, String name) {
        if (groupRepository.existsByGradeIdAndName(gradeId, name)) {
            throw new ApiException("Group with name " + name + " already exists in this grade", HttpStatus.CONFLICT);
        }
    }

    /** Resolves a class-teacher id to a teacher of the grade's account, or null to clear the class teacher. */
    private Teacher resolveClassTeacher(Long classTeacherId, Grade grade) {
        if (classTeacherId == null) {
            return null;
        }
        return teacherRepository.findByIdAndProfileAccountId(classTeacherId, grade.getAccount().getId())
                .orElseThrow(() -> new ApiException("Teacher with id " + classTeacherId + " not found", HttpStatus.NOT_FOUND));
    }
}
