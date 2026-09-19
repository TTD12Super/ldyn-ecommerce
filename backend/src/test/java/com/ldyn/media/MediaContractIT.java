package com.ldyn.media;

import com.ldyn.catalog.support.CatalogPostgresSupport;
import com.ldyn.media.domain.MediaRules.Purpose;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.assertThat;

class MediaContractIT extends CatalogPostgresSupport {
    private static final java.nio.file.Path MEDIA_ROOT;
    static {
        try { MEDIA_ROOT = Files.createTempDirectory("ldyn-media-it"); }
        catch (java.io.IOException exception) { throw new ExceptionInInitializerError(exception); }
    }
    @DynamicPropertySource static void mediaProperties(DynamicPropertyRegistry registry) {
        registry.add("ldyn.media.adapter", () -> "local");
        registry.add("ldyn.media.storage-root", MEDIA_ROOT::toString);
    }
    @Test void adminStagesInspectsFinalizesAndPublishesImageWithoutLeakingStorageKey() throws Exception {
        var admin = admin(); var guest = browser();
        var product = createProduct(admin, product("MEDIA-1", "media-product"));
        UUID productId = UUID.fromString(product.get("id").asText());
        var png = png();
        var auth = admin.postJson("/api/v1/admin/products/" + productId + "/media/uploads", Map.of(
                "purpose", Purpose.PRODUCT_IMAGE.name(), "contentType", "image/png", "size", png.length, "filename", "ring.png"));
        assertThat(auth.getStatus()).isEqualTo(200);
        UUID upload = UUID.fromString(admin.json(auth).get("id").asText());
        assertThat(admin.putBinary("/api/v1/admin/uploads/" + upload + "/content", "image/png", png).getStatus()).isEqualTo(204);
        assertThat(admin.postJson("/api/v1/admin/products/" + productId + "/media/uploads/" + upload + "/finalize", Map.of(
                "kind", "IMAGE", "sortOrder", 0, "primary", true, "altText", Map.of("vi", "Nhẫn ngọc", "en", "Jade ring"))).getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/products/" + productId + "/publish", Map.of()).getStatus()).isEqualTo(200);
        var detail = guest.getPath("/api/v1/products/media-product");
        assertThat(detail.getStatus()).isEqualTo(200);
        var media = guest.json(detail).get("media").get(0);
        assertThat(media.get("url").asText()).startsWith("/api/v1/assets/");
        assertThat(media.toString()).doesNotContain("object_key", "staging");
        assertThat(guest.getPath(media.get("url").asText()).getStatus()).isEqualTo(200);
        assertThat(guest.json(guest.getPath("/api/v1/products?locale=en")).get("items").get(0).get("primaryMedia").get("url").asText()).startsWith("/api/v1/assets/");
    }
    @Test void invalidContentAndNonAdminAccessAreRejected() throws Exception {
        var admin = admin(); var product = createProduct(admin, product("MEDIA-2", "media-invalid")); UUID id=UUID.fromString(product.get("id").asText());
        var guest = browser(); assertThat(guest.postJson("/api/v1/admin/products/"+id+"/media/uploads", Map.of("purpose","PRODUCT_IMAGE","contentType","text/html","size",4,"filename","x.html")).getStatus()).isEqualTo(401);
        byte[] html = "<html>".getBytes();
        var bad = admin.postJson("/api/v1/admin/products/"+id+"/media/uploads", Map.of("purpose","PRODUCT_IMAGE","contentType","image/png","size",html.length,"filename","x.png"));
        assertThat(bad.getStatus()).isEqualTo(200); UUID upload=UUID.fromString(admin.json(bad).get("id").asText());
        admin.putBinary("/api/v1/admin/uploads/"+upload+"/content","image/png", html);
        assertThat(admin.postJson("/api/v1/admin/products/"+id+"/media/uploads/"+upload+"/finalize",Map.of("kind","IMAGE","sortOrder",0,"primary",true,"altText",Map.of("en","x"))).getStatus()).isEqualTo(400);
    }
    @Test void certificateReportedSnapshotAndPublicPdfRemainSeparateFromGemology() throws Exception {
        var admin=admin(); var guest=browser(); var product=createProduct(admin,product("CERT-1","cert-product")); UUID id=UUID.fromString(product.get("id").asText());
        var certificate=admin.postJson("/api/v1/admin/products/"+id+"/certificates",Map.of("laboratory","GIA","reportNumber","GIA-001","publiclyVisible",true,"reportedSnapshot",Map.of("species","jadeite","treatment","A")));
        assertThat(certificate.getStatus()).isEqualTo(201); UUID cert=UUID.fromString(admin.json(certificate).get("id").asText());
        byte[] pdf=pdf(); var upload=admin.postJson("/api/v1/admin/products/"+id+"/media/uploads",Map.of("purpose","CERTIFICATE_PDF","certificateId",cert.toString(),"contentType","application/pdf","size",pdf.length,"filename","report.pdf"));
        assertThat(upload.getStatus()).isEqualTo(200); UUID object=UUID.fromString(admin.json(upload).get("id").asText());
        assertThat(admin.putBinary("/api/v1/admin/uploads/"+object+"/content","application/pdf",pdf).getStatus()).isEqualTo(204);
        assertThat(admin.postJson("/api/v1/admin/products/"+id+"/certificates/"+cert+"/attachments/"+object+"/finalize",Map.of("sortOrder",0,"publiclyVisible",true)).getStatus()).isEqualTo(200);
        assertThat(admin.postJson("/api/v1/admin/products/"+id+"/publish",Map.of()).getStatus()).isEqualTo(200);
        var detail=guest.json(guest.getPath("/api/v1/products/cert-product")); assertThat(detail.get("certificates").get(0).get("metadata").get("laboratory").asText()).isEqualTo("GIA");
        assertThat(detail.get("certificateAssets").get(cert.toString()).get(0).get("url").asText()).startsWith("/api/v1/assets/");
    }
    private static byte[] png() throws Exception { var output=new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),"png",output); return output.toByteArray(); }
    private static byte[] pdf() throws Exception { var output=Files.createTempFile("ldyn-test", ".pdf"); try(var d=new org.apache.pdfbox.pdmodel.PDDocument()){d.addPage(new org.apache.pdfbox.pdmodel.PDPage());d.save(output.toFile());} return Files.readAllBytes(output); }
}
