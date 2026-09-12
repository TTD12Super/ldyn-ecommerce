package com.ldyn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Identity is a later task; do not create Spring's default user or log a generated password.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class LdynApplication {

    public static void main(String[] args) {
        SpringApplication.run(LdynApplication.class, args);
    }
}
