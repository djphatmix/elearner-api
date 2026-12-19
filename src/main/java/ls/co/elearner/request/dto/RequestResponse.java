package ls.co.elearner.request.dto;

import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.request.enums.RequestKind;
import ls.co.elearner.request.enums.RequestStatus;

import java.time.Instant;

public record RequestResponse(
        Long id,
        RequestKind kind,
        RequestStatus status,
        String requesterName,
        String requesterLogin,
        Role role,
        String learnerName,
        String learnerClassLabel,
        Instant requestedAt,
        Instant resolvedAt,
        String rejectionReason,
        Long learnerId,
        Long targetProfileId) {
}
