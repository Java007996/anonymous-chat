package com.opencod;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.opencod.mapper")
public class OpencodApplication {
    public static void main(String[] args) {
        SpringApplication.run(OpencodApplication.class, args);
    }
}
