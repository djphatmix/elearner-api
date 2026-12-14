package ls.co.elearner.gradingscale.dto;

public record GradeBandResponse(
        Long id,
        String letter,
        Integer minPercent
) {
}
