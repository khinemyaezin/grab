package com.grab.service.merchandising;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.Ordered;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.grab.service.merchandising")
@EnableScheduling
@EnableRetry(proxyTargetClass = true, order = Ordered.HIGHEST_PRECEDENCE)
public class MerchandisingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MerchandisingServiceApplication.class, args);
    }
}
