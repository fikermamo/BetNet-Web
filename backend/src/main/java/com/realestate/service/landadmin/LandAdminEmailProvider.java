package com.realestate.service.landadmin;

import com.realestate.domain.entity.LandAdminCommunication.AttachmentMeta;

import java.util.List;

/**
 * Provider abstraction for outbound official emails to Ethiopian Land Administration Offices.
 * Implementations must report real delivery/submission failures honestly.
 */
public interface LandAdminEmailProvider {

    record OutboundEmailCommand(
            String fromEmail,
            String fromName,
            String toEmail,
            String subject,
            String body,
            String messageIdHeader,
            String inReplyToHeader,
            List<AttachmentMeta> attachments
    ) {
    }

    record EmailSendResult(
            boolean sent,
            String failureReason
    ) {
        public static EmailSendResult ok() {
            return new EmailSendResult(true, null);
        }

        public static EmailSendResult failed(String reason) {
            return new EmailSendResult(false, reason);
        }
    }

    EmailSendResult send(OutboundEmailCommand command);
}
