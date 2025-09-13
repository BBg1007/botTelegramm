package pro.sky.telegrambot;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    private long chatId;
    private String notificationText;
    private LocalDateTime dateTime;
    private String userName;
    private Boolean isComplete;

    @Override
    public String toString() {
        return this.getDateTime().toLocalDate().toString() +
                " в " + this.getDateTime().toLocalTime().toString() + " напомнить " + this.getNotificationText();
    }

    public String getNotification() {
        return this.getUserName()+", Вы просили напомнить о том, что "+ this.getDateTime().toLocalDate()+
                " в " +this.getDateTime().toLocalTime()+" Вам нужно "+this.getNotificationText();
    }
}
