package ls.co.elearner.profile.service;

import ls.co.elearner.account.dto.FirstAdministratorRequest;
import ls.co.elearner.account.entity.Account;
import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.exception.BusinessRuleException;
import ls.co.elearner.profile.entity.Profile;
import ls.co.elearner.profile.mapper.ProfileMapper;
import ls.co.elearner.profile.repository.ProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class ProfileServiceImpl implements ProfileService {

    private final ProfileRepository profileRepository;

    public ProfileServiceImpl(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEmailAddressInUse(String emailAddress) {
        return profileRepository.existsByEmailAddress(normaliseEmailAddress(emailAddress));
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
    public void assertEmailAddressAvailable(String emailAddress) {
        String normalisedEmailAddress = normaliseEmailAddress(emailAddress);
        if (profileRepository.existsByEmailAddress(normalisedEmailAddress)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT,
                    "\"" + normalisedEmailAddress + "\" is already registered to another user");
        }
    }

    @Override
    @Transactional
    public Profile createProfile(Account account, FirstAdministratorRequest firstAdministratorRequest, Instant createdAt) {
        String normalisedEmailAddress = normaliseEmailAddress(firstAdministratorRequest.emailAddress());
        Profile administratorProfile = ProfileMapper.toAdministratorEntity(
                firstAdministratorRequest, account, normalisedEmailAddress, createdAt);
        return profileRepository.save(administratorProfile);
    }

    @Override
    @Transactional
    public void setStartingPassword(Profile profile) {
        // Set the profile to ACTIVE with an initial password hash
        profile.setStatus(AccountStatus.ACTIVE);
        // The password hash is handled by the password encoder
        profileRepository.save(profile);
    }

    private static String normaliseEmailAddress(String emailAddress) {
        return emailAddress.toLowerCase();
    }
}
