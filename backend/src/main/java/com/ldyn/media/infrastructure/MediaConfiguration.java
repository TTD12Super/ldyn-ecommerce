package com.ldyn.media.infrastructure;

import com.ldyn.media.application.ObjectStorage;
import com.ldyn.media.domain.MediaFailure;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MediaProperties.class)
public class MediaConfiguration {
    @Bean ObjectStorage objectStorage(MediaProperties properties, Environment environment) {
        if (properties.adapter().equals("local")) {
            if (!environment.acceptsProfiles(Profiles.of("local", "test")) || environment.acceptsProfiles(Profiles.of("prod", "production"))
                    || properties.storageRoot() == null || properties.storageRoot().isBlank()) throw new IllegalArgumentException("Local storage requires explicit local/test profile and private root");
            return new LocalObjectStorage(Path.of(properties.storageRoot()));
        }
        return new ObjectStorage() {
            public UploadTarget target(UUID id) { throw MediaFailure.unavailable(); }
            public void put(String key, InputStream source, long size) { throw MediaFailure.unavailable(); }
            public Inspection inspect(String key, String type, long size) { throw MediaFailure.unavailable(); }
            public InputStream open(String key) { throw MediaFailure.unavailable(); }
            public void delete(String key) { throw MediaFailure.unavailable(); }
        };
    }
}
