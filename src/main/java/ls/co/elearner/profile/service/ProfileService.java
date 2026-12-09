package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.profile.entity.Profile;

import java.time.Instant;

public interface ProfileService {

    void assertEmailAddressAvailable(String emailAddress);

    boolean isEmailAddressInUse(String emailAddress);

    Profile saveProfile(Profile profile);

    void deleteProfile(Profile profile);

    Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Instant createdAt);

    /** Sets a starting password for a profile. */
    void setStartingPassword(Profile profile);
}
