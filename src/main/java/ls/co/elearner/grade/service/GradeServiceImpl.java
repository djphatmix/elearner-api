package ls.co.elearner.grade.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.dto.UpdateGradeRequest;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.mapper.GradeMapper;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class GradeServiceImpl implements GradeService {

    private final GradeRepository gradeRepository;
    private final GroupRepository groupRepository;
    private final LearnerRepository learnerRepository;
    private final AccountService accountService;

    public GradeServiceImpl(GradeRepository gradeRepository,
                            GroupRepository groupRepository,
                            LearnerRepository learnerRepository,
                            AccountService accountService) {
        this.gradeRepository = gradeRepository;
        this.groupRepository = groupRepository;
        this.learnerRepository = learnerRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional
    public Grade createGrade(CreateGradeRequest request) {
        Account account = accountService.getAccount(request.accountId());
        String name = request.name();
        if (gradeRepository.existsByAccountIdAndName(account.getId(), name)) {
            throw new ApiException("Grade with name " + name + " already exists", HttpStatus.CONFLICT);
        }

        Instant now = Instant.now();
        Grade grade = GradeMapper.toGrade(request, account, now);
        grade.getGroups().add(GradeMapper.toGroup(grade, name, now));
        return gradeRepository.save(grade);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Grade> listGrades(Long accountId) {
        return gradeRepository.findByAccountIdOrderByNameAsc(accountId);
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
            grade.setUpdatedAt(Instant.now());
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
    @Transactional
    public Group addGroup(Long gradeId, CreateGroupRequest request) {
        Grade grade = findGrade(gradeId);
        String name = request.name();
        ensureGroupNameAvailable(gradeId, name);

        Instant now = Instant.now();
        Group group = GradeMapper.toGroup(grade, name, now);
        grade.getGroups().add(group);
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
        group.setUpdatedAt(Instant.now());
        return group;
    }

    @Override
    @Transactional
    public void deleteGroup(Long gradeId, Long groupId) {
        Group group = findGroup(gradeId, groupId);
        if (learnerRepository.existsByGroupId(groupId)) {
            throw new ApiException("Group " + group.getName() + " has learners assigned and cannot be deleted", HttpStatus.CONFLICT);
        }
        group.getGrade().getGroups().remove(group);
        groupRepository.delete(group);
    }

    @Override
    @Transactional(readOnly = true)
    public Group getGroupForAccount(Long groupId, Long accountId) {
        return groupRepository.findByIdAndGradeAccountId(groupId, accountId)
                .orElseThrow(() -> new ApiException("Group with id " + groupId + " not found", HttpStatus.NOT_FOUND));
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
}
