package xyz.wmmp.bandform_backend.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import xyz.wmmp.bandform_backend.repositories.NotificationRepository;
import xyz.wmmp.bandform_backend.data.Notification;
import xyz.wmmp.bandform_backend.data.User;

@Service
public class NotificationService{
  private final NotificationRepository notificationRepository;
  private final NotificationPublisher notificationPublisher;

  @Autowired
  public NotificationService(NotificationRepository notificationRepository, NotificationPublisher notificationPublisher){
    this.notificationRepository = notificationRepository;
    this.notificationPublisher = notificationPublisher;
  }

  /** Stores an unread notification and pushes it to the recipient if they're connected. */
  public Notification send(User recipient, String sender, String message){
    Notification n = new Notification();
    n.setUser(recipient);
    n.setSender(sender);
    n.setMessage(message);
    n.setRead(false);
    n = notificationRepository.save(n);
    notificationPublisher.publish(recipient.getId(), n);
    return n;
  }


  public List<Notification> getUnreadNotifications(Long userId){
    return notificationRepository.findByUserIdAndReadFalse(userId);
  }

  public void markAsRead(Long id){
    notificationRepository.findById(id).ifPresent(n -> {
      n.setRead(true);
      notificationRepository.save(n);
    });
  }
}
