package com.aqcs;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.aqcs.mapper")
public class AqcsApplication {
    public static void main(String[] args) {
        SpringApplication.run(AqcsApplication.class, args);
    }
}
