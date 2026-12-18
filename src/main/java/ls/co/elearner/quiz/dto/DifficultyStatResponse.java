package ls.co.elearner.quiz.dto;

public record DifficultyStatResponse(String difficulty, int correct, int total, long averageMs) {
}
