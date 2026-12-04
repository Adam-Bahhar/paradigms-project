package ro.fils.notification;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import jakarta.validation.Validation;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;

class ConsumerTest {
  final ObjectMapper json=new ObjectMapper().findAndRegisterModules();
  final InboxService service=mock(InboxService.class);
  final Channel channel=mock(Channel.class);
  final NotificationConsumer consumer=new NotificationConsumer(json,Validation.buildDefaultValidatorFactory().getValidator(),service);

  Message message(byte[] bytes) {var props=new MessageProperties();props.setDeliveryTag(17);return new Message(bytes,props);}
  Envelope event(){return new Envelope(1,UUID.randomUUID().toString(),"APPLICATION_SUBMITTED",Instant.now(),"APPLICATION",1L,0,"qa",List.of(new Envelope.Message(2L,"APPLICATION_SUBMITTED","New application","Emma applied for Java Developer.","APPLICATION",1L)));}
  @Test void malformedPayloadIsDeadLetteredWithoutProcessing() throws Exception {
    consumer.receive(message("not JSON".getBytes()),channel);
    verify(channel).basicNack(17,false,false);verifyNoInteractions(service);verify(channel,never()).basicAck(anyLong(),anyBoolean());
  }
  @Test void acknowledgementFollowsSuccessfulTransaction() throws Exception {
    var e=event();consumer.receive(message(json.writeValueAsBytes(e)),channel);
    var ordered=inOrder(service,channel);ordered.verify(service).accept(e);ordered.verify(channel).basicAck(17,false);
  }
  @Test void oversizedDeliveryIsRejectedBeforeInboxProcessing() throws Exception {
    consumer.receive(message(new byte[1024*1024+1]),channel);
    verify(channel).basicNack(17,false,false);verifyNoInteractions(service);verify(channel,never()).basicAck(anyLong(),anyBoolean());
  }
  @Test void exhaustedTransientFailureHasBoundedAttemptsThenDeadLetter() throws Exception {
    doThrow(new IllegalStateException("Database unavailable")).when(service).accept(any());
    consumer.receive(message(json.writeValueAsBytes(event())),channel);
    verify(service,times(3)).accept(any());verify(channel).basicNack(17,false,false);verify(channel,never()).basicAck(anyLong(),anyBoolean());
  }
}
