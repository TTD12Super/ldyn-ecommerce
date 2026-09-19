package com.ldyn.media.infrastructure;

import com.ldyn.media.application.ObjectStorage.Inspection;
import com.ldyn.media.domain.MediaFailure;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Set;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.*;

/** Bounded, structural inspection of allowlisted containers, never a malware/verification claim. */
public final class ContentInspector {
    public Inspection inspect(Path file, String mime, long expectedSize) {
        try {
            long size = Files.size(file);
            if (size != expectedSize || size <= 0 || size > 104857600) throw MediaFailure.invalid();
            Integer width = null, height = null;
            if (mime.equals("image/png") || mime.equals("image/jpeg")) {
                byte[] data = Files.readAllBytes(file);
                if (mime.equals("image/png")) png(data); else jpeg(data);
                try (var input = ImageIO.createImageInputStream(file.toFile())) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) throw MediaFailure.invalid();
                    var reader = readers.next();
                    try {
                        reader.setInput(input, true, true);
                        width = reader.getWidth(0); height = reader.getHeight(0);
                        if (width < 1 || height < 1 || (long) width * height > 16_000_000 || width > 16000 || height > 16000) throw MediaFailure.tooLarge();
                        if (reader.read(0) == null) throw MediaFailure.invalid();
                    } finally { reader.dispose(); }
                }
            } else if (mime.equals("application/pdf")) pdf(file);
            else if (mime.equals("video/mp4")) mp4(file);
            else throw MediaFailure.invalid();
            var digest = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(file)) {
                byte[] buffer = new byte[8192]; int count;
                while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
            }
            return new Inspection(mime, size, HexFormat.of().formatHex(digest.digest()), width, height, null);
        } catch (MediaFailure failure) { throw failure; }
        catch (Exception exception) { throw MediaFailure.invalid(); }
    }
    private static void png(byte[] data) {
        if (data.length < 45 || ByteBuffer.wrap(data).getLong() != 0x89504e470d0a1a0aL) throw MediaFailure.invalid();
        int offset = 8, chunks = 0; boolean header = false, pixels = false, end = false;
        while (offset < data.length && ++chunks <= 10000) {
            if (data.length - offset < 12) throw MediaFailure.invalid();
            int length = ByteBuffer.wrap(data, offset, 4).getInt();
            if (length < 0 || length > data.length - offset - 12) throw MediaFailure.invalid();
            String type = new String(data, offset + 4, 4, java.nio.charset.StandardCharsets.US_ASCII);
            var crc = new java.util.zip.CRC32(); crc.update(data, offset + 4, length + 4);
            if ((int) crc.getValue() != ByteBuffer.wrap(data, offset + 8 + length, 4).getInt()) throw MediaFailure.invalid();
            if (chunks == 1 && (!type.equals("IHDR") || length != 13)) throw MediaFailure.invalid();
            if (type.equals("IHDR")) { if (header) throw MediaFailure.invalid(); header = true; }
            if (type.equals("IDAT")) pixels = true;
            offset += length + 12;
            if (type.equals("IEND")) { if (length != 0 || offset != data.length) throw MediaFailure.invalid(); end = true; break; }
        }
        if (!header || !pixels || !end) throw MediaFailure.invalid();
    }
    private static void jpeg(byte[] data) {
        if (data.length < 4 || (data[0] & 255) != 255 || (data[1] & 255) != 216
                || (data[data.length - 2] & 255) != 255 || (data[data.length - 1] & 255) != 217) throw MediaFailure.invalid();
    }
    private static void pdf(Path file) throws IOException {
        try (var input = Files.newInputStream(file)) {
            if (!new String(input.readNBytes(5), java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-")) throw MediaFailure.invalid();
        }
        try (var document = Loader.loadPDF(file.toFile())) {
            if (document.isEncrypted() || document.getNumberOfPages() < 1 || document.getNumberOfPages() > 50) throw MediaFailure.invalid();
            var seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<COSBase, Boolean>());
            var pending = new java.util.ArrayDeque<COSBase>(); pending.add(document.getDocument().getTrailer());
            Set<String> denied = Set.of("JS", "JavaScript", "AA", "OpenAction", "A", "Launch", "EmbeddedFiles", "EmbeddedFile", "RichMedia", "XFA", "AcroForm", "URI", "GoToR", "SubmitForm", "ImportData");
            while (!pending.isEmpty()) {
                COSBase item = pending.removeFirst();
                if (!seen.add(item)) continue;
                if (seen.size() > 10000) throw MediaFailure.invalid();
                if (item instanceof COSObject object) { if (object.getObject() != null) pending.add(object.getObject()); }
                else if (item instanceof COSDictionary dictionary) {
                    for (var entry : dictionary.entrySet()) {
                        if (denied.contains(entry.getKey().getName()) || entry.getValue() instanceof COSName name && denied.contains(name.getName())) throw MediaFailure.invalid();
                        pending.add(entry.getValue());
                    }
                } else if (item instanceof COSArray array) { for (COSBase child : array) pending.add(child); }
            }
        }
    }
    private static void mp4(Path file) throws IOException {
        try (var channel = FileChannel.open(file)) {
            boolean[] found = new boolean[4]; // ftyp, moov, video handler, mdat
            boxes(channel, 0, channel.size(), 0, new int[1], found, "");
            for (boolean value : found) if (!value) throw MediaFailure.invalid();
        }
    }
    private static void boxes(FileChannel channel, long start, long end, int depth, int[] count, boolean[] found, String parent) throws IOException {
        if (depth > 6) throw MediaFailure.invalid();
        for (long offset = start; offset < end;) {
            if (++count[0] > 10000 || end - offset < 8) throw MediaFailure.invalid();
            ByteBuffer header = read(channel, offset, 8);
            long length = Integer.toUnsignedLong(header.getInt()); byte[] name = new byte[4]; header.get(name);
            String type = new String(name, java.nio.charset.StandardCharsets.US_ASCII); int headerSize = 8;
            if (length == 1) { if (end - offset < 16) throw MediaFailure.invalid(); length = read(channel, offset + 8, 8).getLong(); headerSize = 16; }
            if (length == 0) length = end - offset;
            if (length < headerSize || length > end - offset) throw MediaFailure.invalid();
            long payload = offset + headerSize;
            if (depth == 0 && type.equals("ftyp")) {
                if (offset != 0 || length < 16) throw MediaFailure.invalid();
                byte[] brand = new byte[4]; read(channel, payload, 4).get(brand);
                if (!Set.of("isom", "iso2", "mp41", "mp42", "avc1").contains(new String(brand, java.nio.charset.StandardCharsets.US_ASCII))) throw MediaFailure.invalid();
                found[0] = true;
            }
            if (depth == 0 && type.equals("moov")) found[1] = true;
            if (type.equals("hdlr") && parent.equals("mdia") && length >= headerSize + 12) {
                byte[] handler = new byte[4]; read(channel, payload + 8, 4).get(handler);
                if (new String(handler, java.nio.charset.StandardCharsets.US_ASCII).equals("vide")) found[2] = true;
            }
            if (depth == 0 && type.equals("mdat") && length > headerSize) found[3] = true;
            if ((depth == 0 && type.equals("moov")) || (parent.equals("moov") && type.equals("trak")) || (parent.equals("trak") && type.equals("mdia")))
                boxes(channel, payload, offset + length, depth + 1, count, found, type);
            offset += length;
        }
    }
    private static ByteBuffer read(FileChannel channel, long offset, int count) throws IOException {
        var buffer = ByteBuffer.allocate(count);
        while (buffer.hasRemaining()) { int read = channel.read(buffer, offset + buffer.position()); if (read <= 0) throw MediaFailure.invalid(); }
        return buffer.flip();
    }
}
