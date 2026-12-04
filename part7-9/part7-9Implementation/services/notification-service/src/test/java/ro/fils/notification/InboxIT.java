package ro.fils.notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.validation.Validator;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InboxIT {

  @Autowired
  InboxService service;

  @Autowired
  InboxRepository inbox;

  @Autowired
  Validator validator;

  @Autowired
  MockMvc http;

  @org.springframework.beans.factory.annotation.Value("${app.internal-secret}")
  String key;

  Envelope event() {
    return new Envelope(
      1,
      UUID.randomUUID().toString(),
      "APPLICATION_SUBMITTED",
      Instant.now(),
      "APPLICATION",
      1L,
      0,
      "qa",
      List.of(
        new Envelope.Message(
          501L,
          "APPLICATION_SUBMITTED",
          "New application",
          "Emma Wilson applied for Java Developer.",
          "APPLICATION",
          1L
        ),
        new Envelope.Message(
          502L,
          "APPLICATION_SUBMITTED",
          "New application",
          "Emma Wilson applied for Java Developer.",
          "APPLICATION",
          1L
        )
      )
    );
  }

  @Test
  void duplicateDeliveryHasOneEffectAndReadIsOwned() {
    var e = event();
    assertTrue(validator.validate(e).isEmpty());
    long before = inbox.count();
    service.accept(e);
    service.accept(e);
    assertEquals(before + 2, inbox.count());
    var row = inbox
      .findByRecipientIdOrderByOccurredAtDescIdDesc(501L)
      .getFirst();
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> service.read(row.id, 502L)
    );
    service.read(row.id, 501L);
    assertEquals(0, inbox.countByRecipientIdAndReadAtIsNull(501L));
  }

  @Test
  void internalEndpointsRequireServiceKey() throws Exception {
    http
      .perform(get("/internal/notifications").param("recipientId", "501"))
      .andExpect(status().isUnauthorized());
    http
      .perform(
        get("/internal/notifications")
          .param("recipientId", "501")
          .header("X-Service-Key", "wrong")
      )
      .andExpect(status().isUnauthorized());
    http
      .perform(
        get("/internal/notifications")
          .param("recipientId", "501")
          .header("X-Service-Key", key)
      )
      .andExpect(status().isOk());
  }

  @Test
  void contractRejectsUnsupportedSchema() {
    var e = event();
    var bad = new Envelope(
      2,
      e.eventId(),
      e.eventType(),
      e.occurredAt(),
      e.aggregateType(),
      e.aggregateId(),
      0,
      "qa",
      e.messages()
    );
    assertFalse(validator.validate(bad).isEmpty());
  }
}
