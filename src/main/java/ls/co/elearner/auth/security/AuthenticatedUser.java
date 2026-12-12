package ls.co.elearner.auth.security;

import ls.co.elearner.profile.enums.Role;

/** accountId is null for SUPER_ADMIN, which is not linked to any account. */
public record AuthenticatedUser(Long profileId, Long accountId, String emailAddress, Role role) {
}
