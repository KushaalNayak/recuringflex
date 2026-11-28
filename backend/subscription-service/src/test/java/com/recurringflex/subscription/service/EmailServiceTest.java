package com.recurringflex.subscription.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService service;

    @Test
    void sendUsesConfiguredSenderAndFromAddress() throws Exception {
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "from", "noreply@gmail.com");
        ReflectionTestUtils.setField(service, "fromName", "RecurringFlex");

        service.send("user@example.com", "Subject", "Body");

        ArgumentCaptor<MimeMessagePreparator> captor = ArgumentCaptor.forClass(MimeMessagePreparator.class);
        verify(mailSender).send(captor.capture());
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        captor.getValue().prepare(message);
        assertThat(message.getFrom()[0].toString()).contains("noreply@gmail.com").contains("RecurringFlex");
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("user@example.com");
        assertThat(message.getSubject()).isEqualTo("Subject");
        assertThat(message.getContent()).isEqualTo("Body");
    }

    @Test
    void sendRejectsUnconfiguredMail() {
        ReflectionTestUtils.setField(service, "enabled", false);

        assertThatThrownBy(() -> service.send("user@example.com", "Subject", "Body"))
                .hasMessage("Mail is not configured");
        verifyNoInteractions(mailSender);
    }
}
