package ls.co.elearner.profile.mapper;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.dto.ProfilePageResponse;
import ls.co.elearner.profile.dto.ProfileResponse;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.time.LocalDate;

public final class ProfileMapper {

    private ProfileMapper() {
    }

    public static ProfileResponse toResponse(Profile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getAccount() == null ? null : profile.getAccount().getId(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getContactNumber(),
                profile.getEmailAddress(),
                profile.getRole(),
                profile.getStatus(),
                profile.getCreatedAt(),
                profile.getLastLogin(),
                profile.getDateOfBirth());
    }

    public static ProfilePageResponse toPageResponse(Page<Profile> page) {
        return new ProfilePageResponse(
                page.getContent().stream().map(ProfileMapper::toResponse).toList(),
                page.getTotalElements(),
                page.getNumber(),
                page.getSize());
    }

    public static Profile toProfile(CreateTeacherRequest createTeacherRequest, Account account) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(createTeacherRequest.firstName());
        profile.setLastName(createTeacherRequest.lastName());
        profile.setContactNumber(createTeacherRequest.contactNumber());
        profile.setEmailAddress(createTeacherRequest.emailAddress().toLowerCase());
        profile.setIdentificationType(createTeacherRequest.identificationType());
        profile.setIdentificationNumber(createTeacherRequest.identificationNumber());
        profile.setRole(Role.TEACHER);
        profile.setStatus(AccountStatus.PENDING);
        profile.setCreatedAt(Instant.now());
        profile.setLastLogin(null);
        return profile;
    }

    public static Profile toProfile(CreateLearnerRequest createLearnerRequest, Account account, String emailAddress) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(createLearnerRequest.firstName());
        profile.setLastName(createLearnerRequest.lastName());
        profile.setContactNumber(createLearnerRequest.contactNumber());
        profile.setEmailAddress(emailAddress.toLowerCase());
        profile.setIdentificationType(createLearnerRequest.identificationType());
        profile.setIdentificationNumber(createLearnerRequest.identificationNumber());
        profile.setRole(Role.LEARNER);
        profile.setStatus(AccountStatus.ACTIVE);
        profile.setCreatedAt(Instant.now());
        profile.setLastLogin(null);
        return profile;
    }

    public static Profile toAdministratorEntity(FirstAdministratorRequest firstAdministratorRequest,
                                                Account account,
                                                String normalisedEmailAddress,
                                                Role role,
                                                Instant createdAt) {
        return toAdministratorEntity(firstAdministratorRequest, account, normalisedEmailAddress, role, createdAt, null);
    }

    public static Profile toAdministratorEntity(FirstAdministratorRequest firstAdministratorRequest,
                                                Account account,
                                                String normalisedEmailAddress,
                                                Role role,
                                                Instant createdAt,
                                                LocalDate dateOfBirth) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(firstAdministratorRequest.firstName());
        profile.setLastName(firstAdministratorRequest.lastName());
        profile.setContactNumber(firstAdministratorRequest.contactNumber());
        profile.setEmailAddress(normalisedEmailAddress);
        profile.setIdentificationType(firstAdministratorRequest.identificationType());
        profile.setIdentificationNumber(firstAdministratorRequest.identificationNumber());
        profile.setDateOfBirth(dateOfBirth);
        profile.setRole(role);
        profile.setStatus(role == Role.LEARNER ? AccountStatus.ACTIVE : AccountStatus.PENDING);
        profile.setCreatedAt(createdAt);
        profile.setLastLogin(null);
        return profile;
    }
}
