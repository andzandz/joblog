package com.andycknight.joblog;

import org.springframework.boot.SpringApplication;

public class TestJoblogApplication {

    public static void main(String[] args) {
        SpringApplication.from(JoblogApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
