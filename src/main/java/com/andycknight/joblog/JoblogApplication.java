package com.andycknight.joblog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
@RestController
public class JoblogApplication {

    public static void main(String[] args) {
        SpringApplication.run(JoblogApplication.class, args);
    }

}
