package com.ldyn.media;

import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.infrastructure.LocalObjectStorage;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class LocalObjectStorageTest {
    @Test void writesImmutableServerKeyAndRejectsTraversal() throws Exception {
        var root = Files.createTempDirectory("ldyn-private-media");
        var storage = new LocalObjectStorage(root);
        assertThatThrownBy(() -> storage.put("../unsafe", new java.io.ByteArrayInputStream(new byte[]{1}), 1)).isInstanceOf(MediaFailure.class);
        String key = "0123456789abcdef0123456789abcdef";
        storage.put(key, new java.io.ByteArrayInputStream(new byte[]{1, 2, 3}), 3);
        assertThatThrownBy(() -> storage.put(key, new java.io.ByteArrayInputStream(new byte[]{4}), 1)).isInstanceOf(MediaFailure.class);
        assertThat(storage.open(key).readAllBytes()).containsExactly(1, 2, 3);
    }
}
