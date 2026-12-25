package com.notenest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reads file upload settings from application.properties (app.upload.*).
 * Keeps the 10 MB limit and upload folder location configurable.
 */
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /**
     * Root folder where uploaded files are saved (outside static resources for security).
     */
    private String dir = "./uploads";

    /**
     * Maximum allowed single file size in bytes (default: 10 MB = 10 * 1024 * 1024).
     */
    private long maxFileSizeBytes = 10L * 1024L * 1024L;

    public String getDir() {
        return dir;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public void setMaxFileSizeBytes(long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }
}
