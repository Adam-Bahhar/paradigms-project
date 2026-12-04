package ro.fils.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import jakarta.validation.Validator;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {

  private final ObjectMapper json;
  private final Validator validator;
  private final InboxService service;

  public NotificationConsumer(ObjectMapper j, Validator v, InboxService s) {
    json = j;
    validator = v;
    service = s;
  }

  @RabbitListener(queues = "notification.inbox.v1")
  public void receive(Message message, Channel channel)
    throws java.io.IOException {
    long tag = message.getMessageProperties().getDeliveryTag();
    Envelope e;
    try {
      if (
        message.getBody().length > 1024 * 1024
      ) throw new IllegalArgumentException();
      e = json.readValue(message.getBody(), Envelope.class);
      if (
        !validator.validate(e).isEmpty()
      ) throw new IllegalArgumentException();
    } catch (Exception invalid) {
      channel.basicNack(tag, false, false);
      return;
    }
    for (int attempt = 0; attempt < 3; attempt++) {
      try {
        service.accept(e);
        channel.basicAck(tag, false);
        return;
      } catch (RuntimeException failure) {
        if (attempt == 2) {
          channel.basicNack(tag, false, false);
          return;
        }
        try {
          Thread.sleep(500L * (attempt + 1));
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
          channel.basicNack(tag, false, true);
          return;
        }
      }
    }
  }
}
