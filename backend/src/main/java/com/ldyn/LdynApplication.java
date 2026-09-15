package com.ldyn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// LDYN owns customer authentication; never create or log a generated default password.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class LdynApplication {

    public static void main(String[] args) {
        SpringApplication.run(LdynApplication.class, args);
    }
}
