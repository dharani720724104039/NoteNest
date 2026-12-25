package com.notenest;

import com.notenest.config.UploadProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Main entry point for the NoteNest - Smart Notes Exchange Platform.
 */
@SpringBootApplication
@EnableConfigurationProperties(UploadProperties.class)
public class NoteNestApplication {

    public static void main(String[] args) {
        SpringApplication.run(NoteNestApplication.class, args);
    }
}
