package ls.co.elearner.profile.mapper;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.teacher.dto.CreateTeacherRequest;

import java.time.Instant;

public final class ProfileMapper {

    private ProfileMapper() {
    }

    public static Profile toProfile(CreateTeacherRequest createTeacherRequest, Account account) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(createTeacherRequest.firstName());
        profile.setLastName(createTeacherRequest.lastName());
        profile.setContactNumber(createTeacherRequest.contactNumber());
        profile.setEmailAddress(createTeacherRequest.emailAddress().toLowerCase());
        profile.setRole(Role.TEACHER);
        profile.setStatus(AccountStatus.ACTIVE);
        profile.setCreatedAt(Instant.now());
        profile.setLastLogin(null);
        return profile;
    }

    public static Profile toProfile(CreateLearnerRequest createLearnerRequest, Account account) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(createLearnerRequest.firstName());
        profile.setLastName(createLearnerRequest.lastName());
        profile.setContactNumber(createLearnerRequest.contactNumber());
        profile.setEmailAddress(createLearnerRequest.emailAddress().toLowerCase());
        profile.setRole(Role.LEARNER);
        profile.setStatus(AccountStatus.ACTIVE);
        profile.setCreatedAt(Instant.now());
        profile.setLastLogin(null);
        return profile;
    }

    public static Profile toAdministratorEntity(FirstAdministratorRequest firstAdministratorRequest,
                                                Account account,
                                                String normalisedEmailAddress,
                                                Instant createdAt) {
        Profile profile = new Profile();
        profile.setAccount(account);
        profile.setFirstName(firstAdministratorRequest.firstName());
        profile.setLastName(firstAdministratorRequest.lastName());
        profile.setContactNumber(firstAdministratorRequest.contactNumber());
        profile.setEmailAddress(normalisedEmailAddress);
        profile.setRole(Role.ADMIN);
        profile.setStatus(AccountStatus.ACTIVE);
        profile.setCreatedAt(createdAt);
        profile.setLastLogin(null);
        return profile;
    }
}
