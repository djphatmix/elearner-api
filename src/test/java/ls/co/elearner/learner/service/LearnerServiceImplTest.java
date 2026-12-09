package ls.co.elearner.learner.service;

import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.service.AccountService;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.grade.entity.Grade;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.service.GradeService;
import ls.co.elearner.learner.dto.BulkAllocateLearnersRequest;
import ls.co.elearner.learner.dto.BulkAllocateLearnersResponse;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.UpdateLearnerRequest;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.entity.LearnerGroupAllocation;
import ls.co.elearner.learner.enums.AllocationMethod;
import ls.co.elearner.learner.repository.LearnerGroupAllocationRepository;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearnerServiceImplTest {

    @Mock
    private LearnerRepository learnerRepository;

    @Mock
    private LearnerGroupAllocationRepository learnerGroupAllocationRepository;

    @Mock
    private ProfileService profileService;

    @Mock
    private AccountService accountService;

    @Mock
    private GradeService gradeService;

    @InjectMocks
    private LearnerServiceImpl learnerService;

    @Test
    void addLearnerRejectsDuplicateEmailAddress() {
        when(accountService.getAccount(1L)).thenReturn(new Account());
        when(profileService.isEmailAddressInUse("learner@school.test")).thenReturn(true);

        CreateLearnerRequest request = new CreateLearnerRequest(
                1L, "ADM-001", "Jane", "Doe", "Learner@School.test", "0821234567",
                null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.addLearner(request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void updateLearnerThrowsWhenLearnerNotFound() {
        when(learnerRepository.findById(99L)).thenReturn(Optional.empty());

        UpdateLearnerRequest request = new UpdateLearnerRequest("Jane", null, null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(99L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void updateLearnerRejectsEmailAddressInUseByAnotherProfile() {
        Profile profile = new Profile();
        profile.setEmailAddress("old@school.test");
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(profileService.isEmailAddressInUse("taken@school.test")).thenReturn(true);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, "Taken@School.test", null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.updateLearner(7L, request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(learnerRepository, never()).save(any(Learner.class));
    }

    @Test
    void updateLearnerAcceptsUnchangedEmailAddressWithoutUniquenessCheck() {
        Profile profile = new Profile();
        profile.setEmailAddress("same@school.test");
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(8L)).thenReturn(Optional.of(learner));

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, "Same@School.test", null, null, null, null, null, null, null);

        learnerService.updateLearner(8L, request);

        assertEquals("same@school.test", profile.getEmailAddress());
        verify(profileService, never()).isEmailAddressInUse(any());
        verify(learnerRepository).save(learner);
    }

    @Test
    void deleteLearnerRemovesLearner() {
        Profile profile = new Profile();
        Learner learner = new Learner();
        learner.setProfile(profile);
        when(learnerRepository.findById(5L)).thenReturn(Optional.of(learner));

        learnerService.deleteLearner(5L);

        verify(learnerRepository).delete(learner);
    }

    @Test
    void updateLearnerReassignsGroupAndRecordsAllocationHistory() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);

        Grade grade = new Grade();
        grade.setId(2L);
        Group previousGroup = new Group();
        previousGroup.setId(10L);
        previousGroup.setGrade(grade);
        Group newGroup = new Group();
        newGroup.setId(20L);
        newGroup.setGrade(grade);

        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(previousGroup);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(gradeService.getGroupForAccount(20L, 1L)).thenReturn(newGroup);
        when(accountService.getAccount(1L)).thenReturn(account);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, null, null, 20L, "admin@school.test");

        learnerService.updateLearner(7L, request);

        assertEquals(newGroup, learner.getGroup());
        ArgumentCaptor<LearnerGroupAllocation> captor = ArgumentCaptor.forClass(LearnerGroupAllocation.class);
        verify(learnerGroupAllocationRepository).save(captor.capture());
        LearnerGroupAllocation allocation = captor.getValue();
        assertEquals(previousGroup, allocation.getPreviousGroup());
        assertEquals(newGroup, allocation.getNewGroup());
        assertEquals(AllocationMethod.SINGLE, allocation.getAllocationMethod());
        assertEquals("admin@school.test", allocation.getPerformedBy());
    }

    @Test
    void updateLearnerSkipsAllocationHistoryWhenGroupUnchanged() {
        Account account = new Account();
        account.setId(1L);
        Profile profile = new Profile();
        profile.setAccount(account);

        Group group = new Group();
        group.setId(10L);

        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGroup(group);
        when(learnerRepository.findById(7L)).thenReturn(Optional.of(learner));
        when(gradeService.getGroupForAccount(10L, 1L)).thenReturn(group);

        UpdateLearnerRequest request = new UpdateLearnerRequest(
                null, null, null, null, null, null, null, null, 10L, null);

        learnerService.updateLearner(7L, request);

        verify(learnerGroupAllocationRepository, never()).save(any());
    }

    @Test
    void bulkAllocateMovesFoundLearnersAndReportsMissingOnes() {
        Account account = new Account();
        account.setId(1L);
        Grade grade = new Grade();
        grade.setId(5L);
        grade.setAccount(account);
        Group group = new Group();
        group.setId(20L);
        group.setGrade(grade);

        Learner foundLearner = new Learner();
        foundLearner.setId(100L);
        Profile profile = new Profile();
        profile.setAccount(account);
        foundLearner.setProfile(profile);

        when(gradeService.getGrade(5L)).thenReturn(grade);
        when(gradeService.getGroupForAccount(20L, 1L)).thenReturn(group);
        when(learnerRepository.findByIdInAndProfileAccountId(anyList(), eq(1L)))
                .thenReturn(List.of(foundLearner));
        when(accountService.getAccount(1L)).thenReturn(account);

        BulkAllocateLearnersRequest request = new BulkAllocateLearnersRequest(List.of(100L, 200L), "admin");

        BulkAllocateLearnersResponse response = learnerService.bulkAllocate(5L, 20L, request);

        assertEquals(List.of(100L), response.allocatedLearnerIds());
        assertEquals(1, response.failures().size());
        assertEquals(200L, response.failures().get(0).learnerId());
        assertEquals(group, foundLearner.getGroup());
        verify(learnerGroupAllocationRepository).save(any(LearnerGroupAllocation.class));
    }

    @Test
    void bulkAllocateRejectsGroupNotBelongingToGrade() {
        Account account = new Account();
        account.setId(1L);
        Grade grade = new Grade();
        grade.setId(5L);
        grade.setAccount(account);
        Grade otherGrade = new Grade();
        otherGrade.setId(6L);
        Group group = new Group();
        group.setId(20L);
        group.setGrade(otherGrade);

        when(gradeService.getGrade(5L)).thenReturn(grade);
        when(gradeService.getGroupForAccount(20L, 1L)).thenReturn(group);

        BulkAllocateLearnersRequest request = new BulkAllocateLearnersRequest(List.of(100L), null);

        ApiException exception = assertThrows(ApiException.class,
                () -> learnerService.bulkAllocate(5L, 20L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        verify(learnerRepository, never()).findByIdInAndProfileAccountId(anyList(), any());
    }
}
