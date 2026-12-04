package ro.fils.recruitment.events;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.*;

@Configuration
public class BrokerConfig {

  @Bean
  TopicExchange exchange() {
    return new TopicExchange("recruitment.events.v1", true, false);
  }

  @Bean
  DirectExchange deadExchange() {
    return new DirectExchange("notification.dead.v1", true, false);
  }

  @Bean
  Queue inbox() {
    return QueueBuilder.durable("notification.inbox.v1")
      .deadLetterExchange("notification.dead.v1")
      .deadLetterRoutingKey("notification.failed.v1")
      .build();
  }

  @Bean
  Queue dead() {
    return QueueBuilder.durable("notification.inbox.v1.dlq").build();
  }

  @Bean
  Binding inboxBinding() {
    return BindingBuilder.bind(inbox())
      .to(exchange())
      .with("notification.requested.v1");
  }

  @Bean
  Binding deadBinding() {
    return BindingBuilder.bind(dead())
      .to(deadExchange())
      .with("notification.failed.v1");
  }
}
