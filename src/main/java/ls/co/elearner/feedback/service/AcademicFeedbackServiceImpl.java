package ls.co.elearner.feedback.service;

import lombok.RequiredArgsConstructor;
import ls.co.elearner.auth.security.AuthenticatedUser;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.feedback.dto.FeedbackPageResponse;
import ls.co.elearner.feedback.dto.FeedbackRequest;
import ls.co.elearner.feedback.dto.FeedbackResponse;
import ls.co.elearner.feedback.entity.AcademicFeedback;
import ls.co.elearner.feedback.repository.AcademicFeedbackRepository;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.repository.LearnerRepository;
import ls.co.elearner.parentlearner.repository.ParentLearnerRepository;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.repository.ProfileRepository;
import ls.co.elearner.timetable.repository.TimetableEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AcademicFeedbackServiceImpl implements AcademicFeedbackService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final String FORMER_TEACHER_LABEL = "A former teacher";

    private final AcademicFeedbackRepository feedbackRepository;
    private final LearnerRepository learnerRepository;
    private final ProfileRepository profileRepository;
    private final TimetableEntryRepository timetableEntryRepository;
    private final ParentLearnerRepository parentLearnerRepository;

    @Override
    @Transactional(readOnly = true)
    public FeedbackPageResponse list(AuthenticatedUser user, Long learnerId, int page, int size) {
        Learner learner = loadLearner(learnerId);
        assertCanView(user, learner);
        boolean parentView = user.role() == Role.PARENT;
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);

        Page<AcademicFeedback> result = feedbackRepository.findByLearnerIdOrderByCreatedAtDesc(
                learnerId, PageRequest.of(safePage, safeSize));
        List<FeedbackResponse> items = result.getContent().stream()
                .map(f -> toResponse(f, user, parentView))
                .toList();
        return new FeedbackPageResponse(items, result.getTotalElements(), safePage, safeSize);
    }

    @Override
    @Transactional
    public FeedbackResponse create(AuthenticatedUser user, Long learnerId, FeedbackRequest request) {
        Learner learner = loadLearner(learnerId);
        assertCanWrite(user, learner);
        Profile author = profileRepository.findById(user.profileId())
                .orElseThrow(() -> new ApiException("Author profile not found", HttpStatus.UNAUTHORIZED));

        AcademicFeedback feedback = new AcademicFeedback();
        feedback.setLearner(learner);
        feedback.setAuthorProfile(author);
        feedback.setCategory(request.category());
        feedback.setComment(request.comment().trim());
        return toResponse(feedbackRepository.save(feedback), user, false);
    }

    @Override
    @Transactional
    public FeedbackResponse update(AuthenticatedUser user, Long feedbackId, FeedbackRequest request) {
        AcademicFeedback feedback = loadFeedback(feedbackId);
        assertAuthor(user, feedback);
        feedback.setCategory(request.category());
        feedback.setComment(request.comment().trim());
        return toResponse(feedbackRepository.save(feedback), user, false);
    }

    @Override
    @Transactional
    public void delete(AuthenticatedUser user, Long feedbackId) {
        AcademicFeedback feedback = loadFeedback(feedbackId);
        assertAuthor(user, feedback);
        feedbackRepository.delete(feedback);
    }

    private Learner loadLearner(Long learnerId) {
        return learnerRepository.findById(learnerId)
                .orElseThrow(() -> new ApiException("Learner not found", HttpStatus.NOT_FOUND));
    }

    private AcademicFeedback loadFeedback(Long feedbackId) {
        return feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ApiException("Feedback not found", HttpStatus.NOT_FOUND));
    }

    private void assertCanView(AuthenticatedUser user, Learner learner) {
        switch (user.role()) {
            case SUPER_ADMIN, ADMIN -> { }
            case TEACHER -> assertTeacherTeachesLearner(user, learner);
            case PARENT -> {
                if (parentLearnerRepository.findByProfileIdAndLearnerId(user.profileId(), learner.getId()).isEmpty()) {
                    throw new ApiException("You can only view feedback for your own children", HttpStatus.FORBIDDEN);
                }
            }
            default -> throw new ApiException("You cannot view academic feedback", HttpStatus.FORBIDDEN);
        }
    }

    private void assertCanWrite(AuthenticatedUser user, Learner learner) {
        if (user.role() == Role.TEACHER) {
            assertTeacherTeachesLearner(user, learner);
            return;
        }
        throw new ApiException("Only teachers can add academic feedback", HttpStatus.FORBIDDEN);
    }

    private void assertTeacherTeachesLearner(AuthenticatedUser user, Learner learner) {
        Long groupId = learner.getGroup() == null ? null : learner.getGroup().getId();
        if (groupId == null || !timetableEntryRepository.existsByTeacherProfileIdAndGroupId(user.profileId(), groupId)) {
            throw new ApiException("You can only manage feedback for learners in your classes", HttpStatus.FORBIDDEN);
        }
    }

    private void assertAuthor(AuthenticatedUser user, AcademicFeedback feedback) {
        if (user.role() != Role.TEACHER || !feedback.getAuthorProfile().getId().equals(user.profileId())) {
            throw new ApiException("Only the author can change this feedback", HttpStatus.FORBIDDEN);
        }
    }

    private FeedbackResponse toResponse(AcademicFeedback feedback, AuthenticatedUser viewer, boolean parentView) {
        Profile author = feedback.getAuthorProfile();
        boolean isAuthor = viewer.role() == Role.TEACHER && author.getId().equals(viewer.profileId());
        String authorName = parentView
                ? FORMER_TEACHER_LABEL
                : (author.getFirstName() + " " + author.getLastName()).trim();
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getLearner().getId(),
                feedback.getCategory(),
                feedback.getComment(),
                author.getId(),
                authorName,
                isAuthor,
                feedback.getCreatedAt(),
                feedback.getUpdatedAt());
    }
}
