package ls.co.elearner.profile.dto;

import java.util.List;

public record ProfilePageResponse(
        List<ProfileResponse> profiles,
        long total,
        int pageNumber,
        int pageSize
) {
}
