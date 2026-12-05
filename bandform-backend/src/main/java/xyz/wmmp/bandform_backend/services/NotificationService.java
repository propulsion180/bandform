package xyz.wmmp.bandform_backend.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import xyz.wmmp.bandform_backend.repositories.NotificationRepository;
import xyz.wmmp.bandform_backend.data.Notification;
import xyz.wmmp.bandform_backend.data.User;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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
    Notification saved = n;
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      // Push only once the change behind the notification is committed, so a
      // client that refetches on receipt sees it.
      TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
        @Override
        public void afterCommit() {
          notificationPublisher.publish(recipient.getId(), saved);
        }
      });
    } else {
      notificationPublisher.publish(recipient.getId(), n);
    }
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
