package ls.co.elearner.config;

import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final String DEFAULT_COUNTRY_CODE = "+266";
    private static final String SOUTH_AFRICA_COUNTRY_CODE = "+27";

    private final String fromNumber;
    private final boolean enabled;

    public SmsService(@Value("${twilio.phone-number}") String fromNumber,
                      @Value("${twilio.enabled:true}") boolean enabled) {
        this.fromNumber = fromNumber;
        this.enabled = enabled;
    }

    public void sendMessage(String to, String body) {
        String normalised = normalisePhoneNumber(to);
        if (!enabled) {
            log.warn("SMS disabled (twilio.enabled=false); skipping message to recipient ending in {}", lastFour(normalised));
            return;
        }
        try {
            Message.creator(new PhoneNumber(normalised), new PhoneNumber(fromNumber), body).create();
        } catch (RuntimeException ex) {
            log.error("Failed to send SMS to recipient ending in {}", lastFour(normalised));
            throw new IllegalStateException("Failed to send SMS", ex);
        }
    }

    static String normalisePhoneNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("A contact number is required to send an SMS");
        }
        String trimmed = raw.replaceAll("[\\s\\-()]", "");
        if (trimmed.startsWith("+")) {
            return trimmed;
        }
        if (trimmed.startsWith("0") && trimmed.length() == 10) {
            return SOUTH_AFRICA_COUNTRY_CODE + trimmed.substring(1);
        }
        return DEFAULT_COUNTRY_CODE + trimmed;
    }

    private static String lastFour(String number) {
        return number.length() <= 4 ? number : number.substring(number.length() - 4);
    }
}
