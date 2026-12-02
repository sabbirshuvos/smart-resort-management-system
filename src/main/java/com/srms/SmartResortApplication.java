package com.srms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SmartResortApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartResortApplication.class, args);
    }
}
