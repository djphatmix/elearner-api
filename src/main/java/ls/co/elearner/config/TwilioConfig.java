package ls.co.elearner.config;

import com.twilio.Twilio;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TwilioConfig {

    private final String accountSid;
    private final String authToken;

    public TwilioConfig(@Value("${twilio.account-sid}") String accountSid,
                        @Value("${twilio.auth-token}") String authToken) {
        this.accountSid = accountSid;
        this.authToken = authToken;
    }

    @PostConstruct
    void initTwilio() {
        if (accountSid == null || accountSid.isBlank() || authToken == null || authToken.isBlank()) {
            return;
        }
        Twilio.init(accountSid, authToken);
    }
}
