package ro.fils.recruitment.demo;

import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DemoReadiness implements HealthIndicator {
  private final JdbcTemplate database;
  private final boolean enabled;
  private final AtomicBoolean ready = new AtomicBoolean();

  public DemoReadiness(JdbcTemplate database, @Value("${app.demo}") boolean enabled) {
    this.database=database;
    this.enabled=enabled;
  }

  @Override public Health health() {
    if(!enabled || ready.get()) return Health.up().build();
    try {
      boolean seeded=database.queryForObject("SELECT COUNT(*) FROM demo_seed WHERE version=1",Integer.class)>0;
      boolean published=database.queryForObject("SELECT COUNT(*) FROM outbox_events WHERE status='PENDING'",Integer.class)==0;
      if(seeded && published){ready.set(true);return Health.up().build();}
      return Health.down().build();
    } catch(RuntimeException unavailable) {
      return Health.down().build();
    }
  }
}
