package ls.co.elearner.assessment.service;

import lombok.RequiredArgsConstructor;
import ls.co.elearner.assessment.entity.Assessment;
import ls.co.elearner.assessment.entity.AssessmentKind;
import ls.co.elearner.assessment.entity.AssessmentMark;
import ls.co.elearner.assessment.repository.AssessmentMarkRepository;
import ls.co.elearner.assessment.repository.AssessmentRepository;
import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.grade.repository.GroupRepository;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.quiz.entity.Quiz;
import ls.co.elearner.quiz.entity.QuizPublication;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class QuizAssessmentSync {

    private final AssessmentRepository assessmentRepository;
    private final AssessmentMarkRepository assessmentMarkRepository;
    private final GroupRepository groupRepository;

    public void syncPublication(QuizPublication publication, Long accountId) {
        Quiz quiz = publication.getQuiz();
        Set<Long> groupIds = publication.getGroupIds() == null ? Set.of() : new HashSet<>(publication.getGroupIds());
        LocalDate date = publication.getPublishedAt().atZone(ZoneOffset.UTC).toLocalDate();
        BigDecimal maxScore = BigDecimal.valueOf(Math.max(1, quiz.getQuestions().size()));

        for (Long groupId : groupIds) {
            Assessment assessment = assessmentRepository.findByQuizIdAndGroupId(quiz.getId(), groupId)
                    .orElseGet(Assessment::new);
            if (assessment.getId() == null) {
                Group group = groupRepository.getReferenceById(groupId);
                assessment.setQuiz(quiz);
                assessment.setGroup(group);
                assessment.setKind(AssessmentKind.QUIZ);
                assessment.setSubject(quiz.getSubject());
                assessment.setAssignedDate(date);
            }
            assessment.setAccountId(accountId);
            assessment.setTitle(truncate(quiz.getTopic()));
            assessment.setMaxScore(maxScore);
            assessment.setDueDate(date);
            assessmentRepository.save(assessment);
        }
        removeGroupsNotIn(quiz.getId(), groupIds);
    }

    public void removeAllForQuiz(Long quizId) {
        removeGroupsNotIn(quizId, List.of());
    }

    public void recordMark(Quiz quiz, Group group, Learner learner, BigDecimal score) {
        Assessment assessment = assessmentRepository.findByQuizIdAndGroupId(quiz.getId(), group.getId()).orElse(null);
        if (assessment == null) {
            return;
        }
        AssessmentMark mark = assessmentMarkRepository
                .findByAssessmentIdInAndLearnerId(List.of(assessment.getId()), learner.getId())
                .stream().findFirst().orElseGet(AssessmentMark::new);
        mark.setAssessment(assessment);
        mark.setLearner(learner);
        mark.setScore(score);
        assessmentMarkRepository.save(mark);
    }

    private void removeGroupsNotIn(Long quizId, Collection<Long> keepGroupIds) {
        List<Assessment> existing = assessmentRepository.findByQuizId(quizId);
        for (Assessment assessment : existing) {
            if (!keepGroupIds.contains(assessment.getGroup().getId())) {
                assessmentRepository.delete(assessment);
            }
        }
    }

    private static String truncate(String value) {
        if (value == null) {
            return "Quiz";
        }
        return value.length() > 200 ? value.substring(0, 200) : value;
    }
}
