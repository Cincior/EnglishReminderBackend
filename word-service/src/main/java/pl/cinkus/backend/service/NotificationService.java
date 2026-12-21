package pl.cinkus.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.cinkus.backend.client.RabbitMqMessageSender;
import pl.cinkus.backend.entity.Notification;
import pl.cinkus.backend.entity.NotificationOutbox;
import pl.cinkus.backend.repository.NotificationRepository;
import pl.cinkus.messages.SendMobileNotificationMessage;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final RabbitMqMessageSender rabbitMqMessageSender;
    private final NotificationOutboxService notificationOutboxService;

    public void sendPendingNotifications() {
        // We retry to send a notification every time scheduler fires because we want to make sure
        // that user gets their notification on time or at least with the minimum delay possible
        List<NotificationOutbox> notificationOutboxes =
                notificationOutboxService.claimPendingNotifications();
        if (notificationOutboxes.isEmpty()) {
            return;
        }
        log.info("Found {} pending notification outboxes", notificationOutboxes.size());

        for (NotificationOutbox notificationOutbox : notificationOutboxes) {
            Notification n = notificationOutbox.getNotification();
            if (n == null) {
                log.warn("Notification with given id could not be found and could not be sent to rabbitmq");
                notificationOutboxService.releasePublishing(notificationOutbox.getId());
                continue;
            }

            final Instant scheduledTime;
            try {
                scheduledTime = Instant.parse(n.getDateTime());
            } catch (DateTimeParseException exception) {
                log.warn("Invalid notification dateTime, skipping outbox {}", notificationOutbox.getId(), exception);
                notificationOutboxService.releasePublishing(notificationOutbox.getId());
                continue;
            }

            if (scheduledTime.isAfter(Instant.now())) {
                notificationOutboxService.releasePublishing(notificationOutbox.getId());
                continue;
            }

            if (notificationOutbox.getPublishTries() >= 5) {
                notificationOutboxService.markPublishAttemptFailed(notificationOutbox.getId());
                continue;
            }
            log.info("Publishing notification outbox {}", notificationOutbox.getId());
            rabbitMqMessageSender.sendMessage(SendMobileNotificationMessage.builder()
                            .outboxId(notificationOutbox.getId())
                            .wordId(n.getWord().getId())
                            .word(n.getWord().getWord())
                            .userId(n.getOwnerId())
                            .translation(n.getWord().getTranslation())
                            .dateTime(n.getDateTime())
                            .build())
                    .whenComplete((published, exception) -> {
                        if (exception != null) {
                            notificationOutboxService.markPublishAttemptFailed(notificationOutbox.getId());
                            return;
                        }

                        notificationOutboxService.markPublished(notificationOutbox.getId());
                    });
        }
    }
}
