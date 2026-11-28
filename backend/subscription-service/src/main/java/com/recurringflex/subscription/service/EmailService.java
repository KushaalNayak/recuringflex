package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.MailRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.mail.from:}")
    private String from;

    @Value("${app.mail.from-name:RecurringFlex}")
    private String fromName;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean isEnabled() {
        return enabled && !isBlank(from);
    }

    public void send(String to, String subject, String body) {
        if (!isEnabled()) {
            throw new IllegalStateException("Mail is not configured");
        }
        MimeMessagePreparator preparator = mimeMessage -> {
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from, fromName);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);
        };
        mailSender.send(preparator);
    }

    public void sendAdminMail(MailRequest request) {
        send(request.getTo(), request.getSubject(), request.getBody());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
