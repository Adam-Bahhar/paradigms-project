package ro.fils.recruitment.demo;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
public class DemoRunner implements ApplicationRunner {

  private final DemoSeed seed;

  public DemoRunner(DemoSeed s) {
    seed = s;
  }

  public void run(ApplicationArguments args) throws Exception {
    seed.seed();
  }
}
