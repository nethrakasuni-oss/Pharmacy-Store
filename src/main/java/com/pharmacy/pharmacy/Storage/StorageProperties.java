package com.pharmacy.pharmacy.Storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Using @Component allows Spring to create a bean of this class
@Component
// Binds properties starting with 'file.upload'
@ConfigurationProperties(prefix = "file.upload")
public class StorageProperties {

    /**
     * Folder location for storing files.
     * Defaults to './uploads' relative to the application's running directory.
     */
    private String location = "./uploads"; // Default value

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}