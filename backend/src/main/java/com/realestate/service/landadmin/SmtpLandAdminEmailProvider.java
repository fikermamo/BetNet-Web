package com.realestate.service.landadmin;

import com.realestate.domain.entity.LandAdminCommunication.AttachmentMeta;
import com.realestate.service.seller.FileStorageService;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class SmtpLandAdminEmailProvider implements LandAdminEmailProvider {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final FileStorageService fileStorageService;
    private final String mailHost;

    public SmtpLandAdminEmailProvider(ObjectProvider<JavaMailSender> mailSenderProvider,
                                      FileStorageService fileStorageService,
                                      @Value("${spring.mail.host:}") String mailHost) {
        this.mailSenderProvider = mailSenderProvider;
        this.fileStorageService = fileStorageService;
        this.mailHost = mailHost;
    }

    @Override
    public EmailSendResult send(OutboundEmailCommand command) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank()) {
            return EmailSendResult.failed("SMTP mail provider is not configured (SMTP_HOST missing)");
        }
        if (command.fromEmail() == null || command.fromEmail().isBlank()) {
            return EmailSendResult.failed("Sender email address (SMTP_FROM) is not configured");
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            boolean hasAttachments = command.attachments() != null && !command.attachments().isEmpty();
            MimeMessageHelper helper = new MimeMessageHelper(message, hasAttachments, StandardCharsets.UTF_8.name());
            helper.setFrom(command.fromEmail(), command.fromName() == null ? "Bet Net" : command.fromName());
            helper.setTo(command.toEmail());
            helper.setSubject(command.subject());
            helper.setText(command.body(), false);

            if (command.messageIdHeader() != null && !command.messageIdHeader().isBlank()) {
                message.setHeader("Message-ID", command.messageIdHeader());
            }
            if (command.inReplyToHeader() != null && !command.inReplyToHeader().isBlank()) {
                message.setHeader("In-Reply-To", command.inReplyToHeader());
                message.setHeader("References", command.inReplyToHeader());
            }
            if (hasAttachments) {
                for (AttachmentMeta att : command.attachments()) {
                    Resource resource = fileStorageService.loadAsResource(att.storageKey());
                    helper.addAttachment(att.originalFilename(), resource, att.contentType());
                }
            }
            sender.send(message);
            return EmailSendResult.ok();
        } catch (Exception ex) {
            return EmailSendResult.failed("SMTP send failed: " + ex.getMessage());
        }
    }
}
