package com.ldyn.media;

import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.infrastructure.ContentInspector;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.ByteBuffer;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ContentInspectorTest {
    private final ContentInspector inspector = new ContentInspector();
    @Test void acceptsDecodedPngAndPdfAndReportsServerMetadata() throws Exception {
        var png = Files.createTempFile("ldyn-media", ".png");
        ImageIO.write(new BufferedImage(2, 3, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
        var image = inspector.inspect(png, "image/png", Files.size(png));
        assertThat(image.width()).isEqualTo(2); assertThat(image.height()).isEqualTo(3); assertThat(image.sha256()).hasSize(64);
        var pdf = Files.createTempFile("ldyn-cert", ".pdf");
        try (var document = new PDDocument()) { document.addPage(new PDPage()); document.save(pdf.toFile()); }
        assertThat(inspector.inspect(pdf, "application/pdf", Files.size(pdf)).contentType()).isEqualTo("application/pdf");
    }
    @Test void rejectsSpoofedHtmlAndPngWithTrailingContent() throws Exception {
        var html = Files.createTempFile("ldyn-media", ".png"); Files.writeString(html, "<script>alert(1)</script>");
        assertThatThrownBy(() -> inspector.inspect(html, "image/png", Files.size(html))).isInstanceOf(MediaFailure.class);
        var png = Files.createTempFile("ldyn-media", ".png");
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", png.toFile());
        Files.write(png, new byte[]{1, 2, 3}, java.nio.file.StandardOpenOption.APPEND);
        assertThatThrownBy(() -> inspector.inspect(png, "image/png", Files.size(png))).isInstanceOf(MediaFailure.class);
    }
    @Test void acceptsAValidMinimalMp4Container() throws Exception {
        byte[] ftyp = box("ftyp", bytes("isom", "\0\0\0\1", "isom"));
        byte[] hdlr = box("hdlr", new byte[]{0,0,0,0, 0,0,0,0, 'v','i','d','e', 0,0,0,0});
        byte[] mdia = box("mdia", hdlr); byte[] trak = box("trak", mdia); byte[] moov = box("moov", trak);
        byte[] mp4 = concat(ftyp, moov, box("mdat", new byte[]{1}));
        var file = Files.createTempFile("ldyn-video", ".mp4"); Files.write(file, mp4);
        assertThat(inspector.inspect(file, "video/mp4", mp4.length).contentType()).isEqualTo("video/mp4");
    }
    private static byte[] bytes(String... values) { var out=new ByteArrayOutputStream(); for(String value:values) try { out.write(value.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1)); } catch(Exception e) { throw new AssertionError(e); } return out.toByteArray(); }
    private static byte[] box(String name, byte[] payload) { var out=ByteBuffer.allocate(8+payload.length); out.putInt(8+payload.length).put(name.getBytes(java.nio.charset.StandardCharsets.US_ASCII)).put(payload); return out.array(); }
    private static byte[] concat(byte[]... values) { var out=new ByteArrayOutputStream(); for(byte[] value:values) try { out.write(value); } catch(Exception e) { throw new AssertionError(e); } return out.toByteArray(); }
}
