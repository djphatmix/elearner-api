package ls.co.elearner.auth.security;

import ls.co.elearner.account.enums.AccountStatus;
import ls.co.elearner.profile.entity.Profile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

public class ProfileUserDetails implements UserDetails {

    private final Profile profile;

    public ProfileUserDetails(Profile profile) {
        this.profile = profile;
    }

    public Profile getProfile() {
        return profile;
    }

    @Override
    public List<GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + profile.getRole().name()));
    }

    @Override
    public String getPassword() {
        return profile.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return profile.getEmailAddress();
    }

    @Override
    public boolean isEnabled() {
        return profile.getStatus() == AccountStatus.ACTIVE;
    }
}
