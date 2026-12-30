package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public interface ProfileService {

    Page<Profile> getProfilesByAccountAndRole(Long accountId, Role role, Pageable pageable);

    Page<Profile> getProfilesByAccount(Long accountId, Pageable pageable);

    Page<Profile> searchProfilesByAccount(Long accountId, String search, Pageable pageable);

    Optional<Profile> findByEmailAddress(String emailAddress);

    void checkIfEmailAddressAlreadyExists(String emailAddress);

    void checkIfIdentificationNumberAlreadyExists(Long accountId, String identificationNumber);

    Profile saveProfile(Profile profile);

    void deleteProfile(Profile profile);

    Profile getProfile(Long profileId);

    Profile updateProfileStatus(Long profileId, AccountStatus status);

    Profile updateProfileRole(Long profileId, Role role);

    Profile updateProfile(Long profileId, String firstName, String lastName, String contactNumber, String emailAddress, LocalDate dateOfBirth);

    void deleteProfileById(Long profileId);

    Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Role role, Instant createdAt);

    Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Role role, Instant createdAt, LocalDate dateOfBirth);

    void issueTemporaryPassword(Profile profile);

    void resendTemporaryPassword(Long profileId);
}
