package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.enums.Role;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class ProfileServiceImpl implements ProfileService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String TEMPORARY_PASSWORD_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int TEMPORARY_PASSWORD_LENGTH = 12;

    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileServiceImpl(ProfileRepository profileRepository, PasswordEncoder passwordEncoder) {
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Profile> findByEmailAddress(String emailAddress) {
        return profileRepository.findByEmailAddressIgnoreCase(emailAddress);
    }

    @Override
    @Transactional(readOnly = true)
    public void checkIfEmailAddressAlreadyExists(String emailAddress) {
        String normalisedEmailAddress = normaliseEmailAddress(emailAddress);
        if (profileRepository.existsByEmailAddress(normalisedEmailAddress)) {
            throw new ApiException("\"" + normalisedEmailAddress + "\" is already registered to another user", HttpStatus.CONFLICT);
        }
    }

    @Override
    @Transactional
    public Profile saveProfile(Profile profile) {
        return profileRepository.save(profile);
    }

    @Override
    @Transactional
    public void deleteProfile(Profile profile) {
        profileRepository.delete(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public Profile getProfile(Long profileId) {
        return profileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException("Profile with id " + profileId + " not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional
    public Profile updateProfileStatus(Long profileId, AccountStatus status) {
        Profile profile = getProfile(profileId);
        profile.setStatus(status);
        return profileRepository.save(profile);
    }

    @Override
    @Transactional
    public Profile updateProfileRole(Long profileId, Role role) {
        Profile profile = getProfile(profileId);
        if (role == Role.SUPER_ADMIN) {
            throw new ApiException("Super admin role cannot be assigned", HttpStatus.BAD_REQUEST);
        }
        profile.setRole(role);
        return profileRepository.save(profile);
    }

    @Override
    @Transactional
    public Profile updateProfile(Long profileId, String firstName, String lastName, String contactNumber, String emailAddress, LocalDate dateOfBirth) {
        Profile profile = getProfile(profileId);
        String normalisedEmailAddress = normaliseEmailAddress(emailAddress);
        if (!normalisedEmailAddress.equalsIgnoreCase(profile.getEmailAddress())) {
            checkIfEmailAddressAlreadyExists(normalisedEmailAddress);
        }
        profile.setFirstName(firstName);
        profile.setLastName(lastName);
        profile.setContactNumber(contactNumber);
        profile.setEmailAddress(normalisedEmailAddress);
        profile.setDateOfBirth(dateOfBirth);
        return profileRepository.save(profile);
    }

    @Override
    @Transactional
    public void deleteProfileById(Long profileId) {
        profileRepository.delete(getProfile(profileId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Profile> getProfilesByAccountAndRole(Long accountId, Role role, Pageable pageable) {
        return profileRepository.findByAccountIdAndRole(accountId, role, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Profile> getProfilesByAccount(Long accountId, Pageable pageable) {
        return profileRepository.findByAccountId(accountId, pageable);
    }

    @Override
    @Transactional
    public Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Role role, Instant createdAt) {
        return createProfile(account, firstAdministratorRequest, role, createdAt, null);
    }

    @Override
    @Transactional
    public Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Role role, Instant createdAt, LocalDate dateOfBirth) {
        String normalisedEmailAddress = normaliseEmailAddress(firstAdministratorRequest.emailAddress());
        Profile administratorProfile = ProfileMapper.toAdministratorEntity(
                firstAdministratorRequest, account, normalisedEmailAddress, role, createdAt, dateOfBirth);
        return profileRepository.save(administratorProfile);
    }

    @Override
    @Transactional
    public String generateTemporaryPassword(Profile profile) {
        String temporaryPassword = randomPassword();
        profile.setPassword(passwordEncoder.encode(temporaryPassword));
        profile.setStatus(AccountStatus.ACTIVE);
        profileRepository.save(profile);
        return temporaryPassword;
    }

    private static String randomPassword() {
        StringBuilder password = new StringBuilder(TEMPORARY_PASSWORD_LENGTH);
        for (int i = 0; i < TEMPORARY_PASSWORD_LENGTH; i++) {
            password.append(TEMPORARY_PASSWORD_CHARACTERS.charAt(SECURE_RANDOM.nextInt(TEMPORARY_PASSWORD_CHARACTERS.length())));
        }
        return password.toString();
    }

    private static String normaliseEmailAddress(String emailAddress) {
        return emailAddress.toLowerCase();
    }
}
