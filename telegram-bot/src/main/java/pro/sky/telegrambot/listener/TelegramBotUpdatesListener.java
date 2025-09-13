package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.Notification;
import pro.sky.telegrambot.repository.NotificationRepository;

import javax.annotation.PostConstruct;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class TelegramBotUpdatesListener implements UpdatesListener {

    private static final Pattern NOTIFICATION_PATTERN = Pattern.compile("(\\d{2}\\.\\d{2}\\.\\d{4}\\s\\d{2}:\\d{2})\\s+(.+)");

    @Autowired
    private NotificationRepository repository;

    @Autowired
    private TelegramBot telegramBot;

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
        startScheduler();
    }

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            log.info("Processing update: {}", update);
            // Process your updates here
            if (update.message() != null && update.message().text()!=null) {
                updateHandle(update);
            }
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage sendMessage = new SendMessage(chatId,text);
        try {
            telegramBot.execute(sendMessage);
        }catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateHandle(Update update) {
        String messageText = update.message().text();
        long chatId = update.message().chat().id();
        Matcher matcher = NOTIFICATION_PATTERN.matcher(messageText);

        if(messageText.equalsIgnoreCase("/start")){
            handleStartCommand(chatId);
            return;
        } else if (matcher.find()) {
           try {
               Notification notification = toNotification(matcher, update);
               Notification savedNotification = repository.save(notification);
               String response = "Напоминание добавлено!\n" + savedNotification;
               sendMessage(chatId, response);
           } catch (IllegalArgumentException e) {
               sendMessage(chatId,e.getMessage());
           }

        } else if (messageText.equalsIgnoreCase("/all")) {
           List<Notification> notifications = repository.findAllByChatIdAndIsCompleteFalse(chatId);
            if (!notifications.isEmpty()) {
                for (Notification n : notifications) {
                    sendMessage(chatId, n.toString());
                }
            } else {
                sendMessage(chatId,"У Вас нет напоминаний.");
            }

        } else if (messageText.equalsIgnoreCase("/deleteAll")) {
            repository.deleteAll();
        } else {
            sendMessage(chatId, "Не понимаю о чем Вы.");
            handleStartCommand(chatId);
        }

    }

    private Notification toNotification(Matcher matcher,Update update) {
        String dateTimeStr = matcher.group(1);
        String notificationText = matcher.group(2).trim();
        long chatId = update.message().chat().id();
        LocalDateTime notificationDateTime = null;
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
          notificationDateTime  = LocalDateTime.parse(dateTimeStr, formatter);
        } catch (DateTimeException e) {
            sendMessage(chatId,"Неверный формат даты и(или) времени! Пример:\n 10.07.2024 10:00 Выйти на пробежку.");
        }

        if (LocalDateTime.now().isBefore(notificationDateTime)) {
            return Notification.builder()
                    .chatId(chatId)
                    .dateTime(notificationDateTime)
                    .notificationText(notificationText)
                    .userName(update.message().chat().firstName())
                    .isComplete(false)
                    .build();
        }
        else throw new IllegalArgumentException("Мы не можем отправить напоминание в прошлое :)");

    }

    private void handleStartCommand(long chatId) {
        String text = "Установите напоминание в формате:\n dd.mm.yyyy hh:mm (Ваш текст)\n Например: 10.07.2024 10:00 Выйти на пробежку.";
        sendMessage(chatId,text);
    }

    public void sendCurrentNotifications() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        List<Notification> notifications = repository.findNotificationsByDateTimeAndIsCompleteFalse(now);
        if (!notifications.isEmpty()) {
            for (Notification n : notifications) {
                sendMessage(n.getChatId(),n.getNotification());
                repository.markAsCompleted(n.getId());
            }
        }

    }




    public void startScheduler() {
        scheduler.scheduleAtFixedRate(
                this::sendCurrentNotifications,
                0, 60, TimeUnit.SECONDS
        );
    }

}
