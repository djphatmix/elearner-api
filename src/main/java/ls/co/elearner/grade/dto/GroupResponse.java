package ls.co.elearner.grade.dto;

public record GroupResponse(
        Long id,
        Long gradeId,
        String name,
        long learnerCount,
        Long classTeacherId
) {
}
