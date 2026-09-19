package com.ldyn.media.infrastructure;

import com.ldyn.media.domain.MediaFailure;
import com.ldyn.media.domain.MediaRules.Purpose;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MediaRepository {
    public record Upload(UUID id, UUID productId, UUID certificateId, String key, Purpose purpose, String declaredType,
            long declaredSize, String expectedChecksum, String state, UUID createdBy, Instant expiresAt) { }
    private final JdbcTemplate jdbc;
    public MediaRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public void insertUpload(Upload upload, Instant created) {
        jdbc.update("INSERT INTO stored_objects(id,product_id,certificate_id,object_key,purpose,state,declared_type,declared_size,expected_checksum,created_by,created_at,expires_at) VALUES(?,?,?,?,?,'PENDING',?,?,?,?,?,?)",
                upload.id(), upload.productId(), upload.certificateId(), upload.key(), upload.purpose().name(), upload.declaredType(), upload.declaredSize(), upload.expectedChecksum(), upload.createdBy(), java.sql.Timestamp.from(created), java.sql.Timestamp.from(upload.expiresAt()));
    }
    public Optional<Upload> upload(UUID id) {
        return jdbc.query("SELECT * FROM stored_objects WHERE id=?", this::uploadRow, id).stream().findFirst();
    }
    public void markReady(UUID id, com.ldyn.media.application.ObjectStorage.Inspection inspection, Instant now) {
        int updated = jdbc.update("UPDATE stored_objects SET state='READY',content_type=?,size_bytes=?,checksum_sha256=?,width_px=?,height_px=?,duration_ms=?,finalized_at=? WHERE id=? AND state='PENDING'",
                inspection.contentType(), inspection.size(), inspection.sha256(), inspection.width(), inspection.height(), inspection.durationMs(), java.sql.Timestamp.from(now), id);
        if (updated != 1) throw MediaFailure.conflict();
    }
    public void abort(UUID id) { jdbc.update("UPDATE stored_objects SET state='ABORTED' WHERE id=? AND state='PENDING'", id); }
    public void media(UUID id, UUID product, String kind, UUID display, UUID zoom, int order, boolean primary, Map<String,String> alt, Instant now) {
        jdbc.update("INSERT INTO product_media(id,product_id,kind,display_object_id,zoom_object_id,sort_order,is_primary,created_at) VALUES(?,?,?,?,?,?,?,?)",
                id, product, kind, display, zoom, order, primary, java.sql.Timestamp.from(now));
        alt.forEach((locale, text) -> jdbc.update("INSERT INTO product_media_translations(media_id,locale,alt_text) VALUES(?,?,?)", id, locale, text));
    }
    public void attachment(UUID id, UUID certificate, UUID object, int order, boolean visible, Instant now) {
        jdbc.update("INSERT INTO certificate_attachments(id,certificate_id,object_id,sort_order,publicly_visible,created_at) VALUES(?,?,?,?,?,?)", id, certificate, object, order, visible, java.sql.Timestamp.from(now));
    }
    public int mediaCount(UUID product) { return jdbc.queryForObject("SELECT count(*) FROM product_media WHERE product_id=?", Integer.class, product); }
    public int attachmentCount(UUID certificate) { return jdbc.queryForObject("SELECT count(*) FROM certificate_attachments WHERE certificate_id=?", Integer.class, certificate); }
    public record PublicAsset(String key, String type, long size, String filename) { }
    public Optional<PublicAsset> publicAsset(UUID id) {
        return jdbc.query("SELECT o.object_key,o.content_type,o.size_bytes, CASE WHEN o.content_type='application/pdf' THEN 'certificate.pdf' ELSE 'certificate-image' END AS filename FROM stored_objects o JOIN products p ON p.id=o.product_id WHERE o.id=? AND o.state='READY' AND p.status='PUBLISHED' AND ((o.purpose LIKE 'PRODUCT_%' AND EXISTS(SELECT 1 FROM product_media m WHERE m.display_object_id=o.id OR m.zoom_object_id=o.id)) OR (o.purpose LIKE 'CERTIFICATE_%' AND EXISTS(SELECT 1 FROM certificate_attachments a JOIN product_certificates c ON c.id=a.certificate_id WHERE a.object_id=o.id AND c.publicly_visible AND a.publicly_visible)) )", (rs, n) -> new PublicAsset(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getString(4)), id).stream().findFirst();
    }
    public List<Map<String,Object>> publicMedia(UUID product, String locale) {
        return jdbc.queryForList("SELECT m.id,m.kind,m.sort_order,m.is_primary,o.id AS object_id,o.content_type,o.size_bytes,t.alt_text FROM product_media m JOIN stored_objects o ON o.id=m.display_object_id AND o.state='READY' LEFT JOIN product_media_translations t ON t.media_id=m.id AND t.locale=? WHERE m.product_id=? ORDER BY m.sort_order,m.id", locale, product);
    }
    public Map<UUID, Map<String,Object>> primaryMedia(List<UUID> products, String locale) {
        if (products.isEmpty()) return Map.of();
        String placeholders = String.join(",", Collections.nCopies(products.size(), "?"));
        var args = new ArrayList<Object>(); args.add(locale); args.addAll(products);
        var rows = jdbc.queryForList("SELECT DISTINCT ON (m.product_id) m.product_id,m.id,m.kind,o.id AS object_id,o.content_type,o.size_bytes,t.alt_text FROM product_media m JOIN stored_objects o ON o.id=m.display_object_id AND o.state='READY' LEFT JOIN product_media_translations t ON t.media_id=m.id AND t.locale=? WHERE m.product_id IN (" + placeholders + ") AND m.is_primary ORDER BY m.product_id,m.id", args.toArray());
        var result = new HashMap<UUID,Map<String,Object>>();
        rows.forEach(row -> { var copy = new LinkedHashMap<String,Object>(row); copy.put("url", "/api/v1/assets/" + row.get("object_id")); copy.remove("object_id"); result.put((UUID) row.get("product_id"), copy); });
        return result;
    }
    public List<Map<String,Object>> publicCertificateAssets(UUID certificate) {
        return jdbc.queryForList("SELECT a.id,a.sort_order,o.id AS object_id,o.content_type,o.size_bytes FROM certificate_attachments a JOIN stored_objects o ON o.id=a.object_id JOIN product_certificates c ON c.id=a.certificate_id JOIN products p ON p.id=c.product_id WHERE a.certificate_id=? AND a.publicly_visible AND c.publicly_visible AND o.state='READY' AND p.status='PUBLISHED' ORDER BY a.sort_order,a.id", certificate);
    }
    public List<Map<String,Object>> adminMedia(UUID product) {
        return jdbc.queryForList("SELECT m.id,m.kind,m.sort_order,m.is_primary,m.display_object_id,m.zoom_object_id FROM product_media m WHERE m.product_id=? ORDER BY m.sort_order,m.id", product);
    }
    public List<UUID> mediaObjects(UUID media, UUID product) {
        return jdbc.query("SELECT display_object_id,zoom_object_id FROM product_media WHERE id=? AND product_id=?", (rs,n) -> {
            var values = new ArrayList<UUID>(); values.add(rs.getObject(1, UUID.class)); if (rs.getObject(2) != null) values.add(rs.getObject(2, UUID.class)); return values;
        }, media, product).stream().flatMap(Collection::stream).toList();
    }
    public void removeMedia(UUID media, UUID product) {
        jdbc.update("DELETE FROM product_media_translations WHERE media_id=?", media);
        jdbc.update("DELETE FROM product_media WHERE id=? AND product_id=?", media, product);
    }
    public void reorder(UUID product, List<UUID> ids) {
        if (ids.isEmpty()) return;
        jdbc.update("UPDATE product_media SET sort_order=sort_order+10000 WHERE product_id=?", product);
        for (int i=0;i<ids.size();i++) jdbc.update("UPDATE product_media SET sort_order=? WHERE id=? AND product_id=?", i, ids.get(i), product);
        if (jdbc.queryForObject("SELECT count(*) FROM product_media WHERE product_id=? AND sort_order>=10000", Integer.class, product) != 0) throw MediaFailure.invalid();
    }
    private Upload uploadRow(ResultSet rs, int n) throws SQLException {
        return new Upload(rs.getObject("id", UUID.class), rs.getObject("product_id", UUID.class), rs.getObject("certificate_id", UUID.class), rs.getString("object_key"), Purpose.valueOf(rs.getString("purpose")), rs.getString("declared_type"), rs.getLong("declared_size"), rs.getString("expected_checksum"), rs.getString("state"), rs.getObject("created_by", UUID.class), rs.getObject("expires_at", java.time.OffsetDateTime.class).toInstant());
    }
}
