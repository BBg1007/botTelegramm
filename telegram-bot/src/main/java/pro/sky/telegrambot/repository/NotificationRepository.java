package pro.sky.telegrambot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import pro.sky.telegrambot.Notification;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByChatIdAndIsCompleteFalse(Long chatId);

    Notification save(Notification notification);

    List<Notification> findNotificationsByDateTimeAndIsCompleteFalse(LocalDateTime dateTime);

    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.isComplete = true WHERE n.id = :id")
    void markAsCompleted(@Param("id") Long notificationId);


}
