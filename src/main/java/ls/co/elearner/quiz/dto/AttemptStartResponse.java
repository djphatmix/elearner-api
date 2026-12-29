package ls.co.elearner.quiz.dto;

public record AttemptStartResponse(Long attemptId, boolean generalKnowledge, String gradeName) {

    public AttemptStartResponse(Long attemptId) {
        this(attemptId, false, null);
    }
}
