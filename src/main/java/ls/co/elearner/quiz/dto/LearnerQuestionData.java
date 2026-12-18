package ls.co.elearner.quiz.dto;

import java.util.List;

/** A question as a learner sees it before submitting: no correct answer, no explanation. */
public record LearnerQuestionData(String text, List<String> options, String difficulty) {
}
