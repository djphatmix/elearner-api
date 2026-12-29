package ls.co.elearner.grade.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.auth.security.AuthContext;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.dto.CreateGradeRequest;
import ls.co.elearner.grade.dto.CreateGroupRequest;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GradeRepository;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.teacher.repository.TeacherRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GradeServiceImplTest {

    @Mock
    private GradeRepository gradeRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private LearnerRepository learnerRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private GradeTopicCatalogue gradeTopicCatalogue;

    @InjectMocks
    private GradeServiceImpl gradeService;

    @BeforeEach
    void setUpAuthContext() {
        AuthContext.set(new AuthenticatedUser(1L, 4L, "admin@test", Role.ADMIN));
    }

    @AfterEach
    void clearAuthContext() {
        AuthContext.clear();
    }

    @Test
    void createGradeAutoCreatesSameNamedGroup() {
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(gradeRepository.existsByAccountIdAndName(1L, "1")).thenReturn(false);
        when(gradeRepository.save(any(Grade.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Grade grade = gradeService.createGrade(new CreateGradeRequest(1L, "1", false));

        assertEquals("1", grade.getName());
        assertFalse(grade.isMultiGrouped());
        assertEquals(1, grade.getGroups().size());
        assertEquals("1", grade.getGroups().get(0).getName());
    }

    @Test
    void createMultiGroupedGradeHasNoDefaultGroup() {
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(gradeRepository.existsByAccountIdAndName(1L, "1")).thenReturn(false);
        when(gradeRepository.save(any(Grade.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Grade grade = gradeService.createGrade(new CreateGradeRequest(1L, "1", true));

        assertTrue(grade.isMultiGrouped());
        assertEquals(0, grade.getGroups().size());
    }

    @Test
    void listGroupsReturnsGroupsForGrade() {
        Grade grade = new Grade();
        grade.setId(10L);
        when(gradeRepository.findById(10L)).thenReturn(Optional.of(grade));
        Group group = new Group();
        group.setId(20L);
        group.setName("1A");
        group.setGrade(grade);
        when(groupRepository.findByGradeIdOrderByNameAsc(10L)).thenReturn(List.of(group));

        List<Group> groups = gradeService.listGroups(10L);

        assertEquals(1, groups.size());
        assertEquals("1A", groups.get(0).getName());
    }

    @Test
    void listGroupsForAccountReturnsGroupsAcrossGrades() {
        Group group = new Group();
        group.setId(20L);
        group.setName("1A");
        when(groupRepository.findByGradeAccountIdOrderByGradeNameAscNameAsc(5L)).thenReturn(List.of(group));

        List<Group> groups = gradeService.listGroupsForAccount(5L);

        assertEquals(1, groups.size());
        assertEquals("1A", groups.get(0).getName());
    }

    @Test
    void listGroupsThrowsWhenGradeNotFound() {
        when(gradeRepository.findById(10L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> gradeService.listGroups(10L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
        verify(groupRepository, never()).findByGradeIdOrderByNameAsc(anyLong());
    }

    @Test
    void createGradeRejectsDuplicateName() {
        Account account = new Account();
        account.setId(1L);
        when(accountService.getAccount(1L)).thenReturn(account);
        when(gradeRepository.existsByAccountIdAndName(1L, "1")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> gradeService.createGrade(new CreateGradeRequest(1L, "1", false)));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(gradeRepository, never()).save(any(Grade.class));
    }

    @Test
    void deleteGroupBlockedWhenLearnersAssigned() {
        Grade grade = new Grade();
        grade.setId(10L);
        Group group = new Group();
        group.setId(20L);
        group.setName("1A");
        group.setGrade(grade);
        when(groupRepository.findByIdAndGradeId(20L, 10L)).thenReturn(Optional.of(group));
        when(learnerRepository.existsByGroupId(20L)).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> gradeService.deleteGroup(10L, 20L));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(groupRepository, never()).delete(any(Group.class));
    }

    @Test
    void deleteLastGroupResetsMultiGrouped() {
        Grade grade = new Grade();
        grade.setId(10L);
        grade.setName("1");
        grade.setMultiGrouped(true);
        Group group = new Group();
        group.setId(20L);
        group.setName("1A");
        group.setGrade(grade);
        grade.getGroups().add(group);
        when(groupRepository.findByIdAndGradeId(20L, 10L)).thenReturn(Optional.of(group));
        when(learnerRepository.existsByGroupId(20L)).thenReturn(false);

        gradeService.deleteGroup(10L, 20L);

        assertFalse(grade.isMultiGrouped());
        assertEquals(1, grade.getGroups().size());
        assertEquals("1", grade.getGroups().get(0).getName());
        verify(groupRepository).delete(group);
    }

    @Test
    void getGroupForAccountNotFoundWhenOutsideSchool() {
        when(groupRepository.findByIdAndGradeAccountId(anyLong(), anyLong())).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> gradeService.getGroupForAccount(20L, 2L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getHttpStatus());
    }

    @Test
    void addGroupMarksGradeAsMultiGrouped() {
        Grade grade = new Grade();
        grade.setId(10L);
        grade.setName("1");
        when(gradeRepository.findById(10L)).thenReturn(Optional.of(grade));
        when(groupRepository.existsByGradeIdAndName(10L, "1A")).thenReturn(false);
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        gradeService.addGroup(10L, new CreateGroupRequest("1A", null));

        assertTrue(grade.isMultiGrouped());
        assertEquals(1, grade.getGroups().size());
        assertEquals("1A", grade.getGroups().get(0).getName());
    }

    @Test
    void addFirstClassReplacesDefaultGroup() {
        Grade grade = new Grade();
        grade.setId(10L);
        grade.setName("1");
        Group defaultGroup = new Group();
        defaultGroup.setId(19L);
        defaultGroup.setName("1");
        defaultGroup.setGrade(grade);
        grade.getGroups().add(defaultGroup);
        when(gradeRepository.findById(10L)).thenReturn(Optional.of(grade));
        when(groupRepository.existsByGradeIdAndName(10L, "1A")).thenReturn(false);
        when(groupRepository.save(any(Group.class))).thenAnswer(invocation -> invocation.getArgument(0));

        gradeService.addGroup(10L, new CreateGroupRequest("1A", null));

        assertTrue(grade.isMultiGrouped());
        assertEquals(1, grade.getGroups().size());
        assertEquals("1A", grade.getGroups().get(0).getName());
    }

    @Test
    void addGroupRejectsDuplicateNameInGrade() {
        Grade grade = new Grade();
        grade.setId(10L);
        when(gradeRepository.findById(10L)).thenReturn(Optional.of(grade));
        when(groupRepository.existsByGradeIdAndName(10L, "1A")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> gradeService.addGroup(10L, new CreateGroupRequest("1A", null)));

        assertEquals(HttpStatus.CONFLICT, ex.getHttpStatus());
        verify(groupRepository, never()).save(any(Group.class));
    }
}
