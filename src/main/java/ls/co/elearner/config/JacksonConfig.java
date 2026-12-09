package ls.co.elearner.config;

import com.fasterxml.jackson.databind.module.SimpleModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public SimpleModule stringSanitizerModule() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(String.class, new StringSanitizer());
        return module;
    }
}
