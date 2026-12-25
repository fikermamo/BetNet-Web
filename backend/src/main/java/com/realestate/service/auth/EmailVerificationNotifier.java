package com.realestate.service.auth;

import com.realestate.domain.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Abstraction for delivering email verification tokens once an email provider is configured.
 * Never logs raw tokens or secrets in standard application logs.
 */
public interface EmailVerificationNotifier {

    void notifyVerificationRequested(User user, String rawToken);

    @Component
    class LoggingEmailVerificationNotifier implements EmailVerificationNotifier {
        private static final Logger log = LoggerFactory.getLogger(LoggingEmailVerificationNotifier.class);

        @Override
        public void notifyVerificationRequested(User user, String rawToken) {
            log.info("Email verification token generated for userId={}", user.id());
        }
    }
}
