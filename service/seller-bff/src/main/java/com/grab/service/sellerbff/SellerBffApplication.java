package com.grab.service.sellerbff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.session.SessionAutoConfiguration;

@SpringBootApplication(exclude = SessionAutoConfiguration.class)
public class SellerBffApplication {
    public static void main(String[] args) {
        SpringApplication.run(SellerBffApplication.class, args);
    }
}
