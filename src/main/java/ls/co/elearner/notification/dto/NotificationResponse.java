package ls.co.elearner.notification.dto;

import ls.co.elearner.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Notification.Kind kind,
        Notification.Scope scope,
        String title,
        String body,
        Long referenceId,
        String senderName,
        Long senderId,
        Instant createdAt,
        Instant readAt
) {
    public static NotificationResponse from(Notification n) {
        String senderName = null;
        Long senderId = null;
        if (n.getSender() != null) {
            senderName = (n.getSender().getFirstName() + " " + n.getSender().getLastName()).trim();
            senderId = n.getSender().getId();
        }
        return new NotificationResponse(
                n.getId(), n.getKind(), n.getScope(), n.getTitle(), n.getBody(),
                n.getReferenceId(), senderName, senderId, n.getCreatedAt(), n.getReadAt());
    }
}
