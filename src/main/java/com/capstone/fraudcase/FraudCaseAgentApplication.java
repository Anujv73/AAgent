package com.capstone.fraudcase;

import com.capstone.fraudcase.config.CapstoneProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CapstoneProperties.class)
public class FraudCaseAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(FraudCaseAgentApplication.class, args);
    }
}
