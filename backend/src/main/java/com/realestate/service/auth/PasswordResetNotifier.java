package com.realestate.service.auth;

import com.realestate.domain.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Abstraction for delivering password reset tokens once an email/SMS provider is configured.
 * Never logs raw reset tokens or credentials in standard logs.
 */
public interface PasswordResetNotifier {

    void notifyResetRequested(User user, String rawToken);

    @Component
    class LoggingPasswordResetNotifier implements PasswordResetNotifier {
        private static final Logger log = LoggerFactory.getLogger(LoggingPasswordResetNotifier.class);

        @Override
        public void notifyResetRequested(User user, String rawToken) {
            log.info("Password reset token generated for userId={}", user.id());
        }
    }
}
