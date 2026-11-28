package com.recurringflex.subscription.service;

import com.recurringflex.subscription.model.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminNotificationServiceTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AdminNotificationService service;

    @Test
    void sendsNotificationToEachRecipient() {
        int created = service.send(List.of(42L, 43L), "Hello", "Body");

        assertThat(created).isEqualTo(2);
        verify(notificationService).createForUser(42L, NotificationType.ADMIN_MESSAGE, "Hello", "Body");
        verify(notificationService).createForUser(43L, NotificationType.ADMIN_MESSAGE, "Hello", "Body");
    }

    @Test
    void rejectsNullUserId() {
        assertThatThrownBy(() -> service.send(Arrays.asList(42L, null), "Hello", "Body"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User id is required");
        verify(notificationService, never()).createForUser(any(), any(), any(), any());
    }
}
