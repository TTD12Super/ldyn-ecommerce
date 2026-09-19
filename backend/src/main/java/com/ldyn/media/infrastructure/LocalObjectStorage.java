package com.ldyn.media.infrastructure;

import com.ldyn.media.application.ObjectStorage;
import com.ldyn.media.domain.MediaFailure;
import java.io.InputStream;
import java.nio.file.*;
import java.util.UUID;

/** Root is operator-controlled and private. Keys are generated internally, never HTTP filenames. */
public final class LocalObjectStorage implements ObjectStorage {
    private final Path root;
    private final ContentInspector inspector = new ContentInspector();
    public LocalObjectStorage(Path configuredRoot) {
        try {
            Path candidate = configuredRoot.toAbsolutePath().normalize();
            if (candidate.startsWith(Path.of("").toAbsolutePath().normalize()) || candidate.toString().contains("/src/")) throw new IllegalArgumentException("Media root must be outside source trees");
            Files.createDirectories(candidate);
            if (Files.isSymbolicLink(candidate)) throw new IllegalArgumentException("Media root must not use symbolic links");
            root = candidate.toRealPath(LinkOption.NOFOLLOW_LINKS);
            Files.setPosixFilePermissions(root, java.nio.file.attribute.PosixFilePermissions.fromString("rwx------"));
        } catch (java.io.IOException exception) { throw new IllegalArgumentException("Cannot initialize private media storage"); }
    }
    private Path object(String key) {
        if (key == null || !key.matches("[0-9a-f]{32}")) throw MediaFailure.invalid();
        Path file = root.resolve(key);
        if (Files.isSymbolicLink(root) || Files.isSymbolicLink(file)) throw MediaFailure.invalid();
        return file;
    }
    @Override public UploadTarget target(UUID id) { return new UploadTarget("PUT", "/api/v1/admin/uploads/" + id + "/content"); }
    @Override public void put(String key, InputStream source, long expectedSize) {
        Path destination = object(key); Path staging = null;
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) throw MediaFailure.conflict();
        try {
            staging = Files.createTempFile(root, "staging-", ".tmp");
            try (var output = Files.newOutputStream(staging, LinkOption.NOFOLLOW_LINKS)) {
                byte[] buffer = new byte[8192]; long total = 0; int count;
                while ((count = source.read(buffer)) != -1) {
                    total += count; if (total > expectedSize) throw MediaFailure.tooLarge();
                    output.write(buffer, 0, count);
                }
                if (total != expectedSize) throw MediaFailure.invalid();
            }
            // DB product lock serializes writes for a key; no REPLACE_EXISTING is ever used.
            Files.move(staging, destination);
        } catch (FileAlreadyExistsException exception) { throw MediaFailure.conflict(); }
        catch (java.io.IOException exception) { throw MediaFailure.unavailable(); }
        finally { if (staging != null) try { Files.deleteIfExists(staging); } catch (java.io.IOException ignored) { /* private staging orphan */ } }
    }
    @Override public Inspection inspect(String key, String type, long size) {
        Path file = object(key);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw MediaFailure.conflict();
        return inspector.inspect(file, type, size);
    }
    @Override public InputStream open(String key) {
        try { return Files.newInputStream(object(key), LinkOption.NOFOLLOW_LINKS); }
        catch (java.io.IOException exception) { throw MediaFailure.missing(); }
    }
    @Override public void delete(String key) {
        try { Files.deleteIfExists(object(key)); }
        catch (java.io.IOException exception) { throw MediaFailure.unavailable(); }
    }
}
