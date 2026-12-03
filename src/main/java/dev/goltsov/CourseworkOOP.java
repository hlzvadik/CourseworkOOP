package dev.goltsov;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CourseworkOOP {
    public static void main(String[] args) {
        SpringApplication.run(CourseworkOOP.class);
    }
}
