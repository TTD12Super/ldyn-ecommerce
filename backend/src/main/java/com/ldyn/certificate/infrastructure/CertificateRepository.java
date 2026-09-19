package com.ldyn.certificate.infrastructure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.certificate.domain.*;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CertificateRepository {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public CertificateRepository(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc = jdbc; this.mapper = mapper; }
    public List<CertificateRecord> list(UUID product, boolean publicOnly) {
        return jdbc.query("SELECT c.* FROM product_certificates c JOIN products p ON p.id=c.product_id WHERE c.product_id=?"
                + (publicOnly ? " AND c.publicly_visible AND p.status='PUBLISHED'" : "") + " ORDER BY c.created_at,c.id", this::row, product);
    }
    public Optional<CertificateRecord> find(UUID product, UUID id) {
        return jdbc.query("SELECT * FROM product_certificates WHERE product_id=? AND id=?", this::row, product, id).stream().findFirst();
    }
    public void insert(UUID id, UUID product, CertificateInput input, Instant now) {
        jdbc.update("INSERT INTO product_certificates(id,product_id,laboratory,report_number,issue_date,verification_url,verification_reference,reported_snapshot,publicly_visible,created_at,updated_at) VALUES(?,?,?,?,?,?,?,CAST(? AS jsonb),?,?,?)",
                id, product, input.laboratory(), input.reportNumber(), input.issueDate(), input.verificationUrl(), input.verificationReference(), input.reportedSnapshot().toString(), input.publiclyVisible(), java.sql.Timestamp.from(now), java.sql.Timestamp.from(now));
    }
    public void update(UUID id, CertificateInput input, Instant now) {
        jdbc.update("UPDATE product_certificates SET laboratory=?,report_number=?,issue_date=?,verification_url=?,verification_reference=?,reported_snapshot=CAST(? AS jsonb),publicly_visible=?,updated_at=? WHERE id=?",
                input.laboratory(), input.reportNumber(), input.issueDate(), input.verificationUrl(), input.verificationReference(), input.reportedSnapshot().toString(), input.publiclyVisible(), java.sql.Timestamp.from(now), id);
    }
    public void delete(UUID id) {
        // Stored-object audit rows retain their certificate binding. Do not destructively cascade them.
        if (jdbc.queryForObject("SELECT count(*) FROM stored_objects WHERE certificate_id=?", Integer.class, id) != 0) throw com.ldyn.media.domain.MediaFailure.conflict();
        jdbc.update("DELETE FROM product_certificates WHERE id=?", id);
    }
    private CertificateRecord row(ResultSet row, int index) throws SQLException {
        try {
            return new CertificateRecord(row.getObject("id", UUID.class), row.getObject("product_id", UUID.class),
                    new CertificateInput(row.getString("laboratory"), row.getString("report_number"), row.getObject("issue_date", java.time.LocalDate.class), row.getString("verification_url"), row.getString("verification_reference"), mapper.readTree(row.getString("reported_snapshot")), row.getBoolean("publicly_visible")),
                    row.getObject("created_at", OffsetDateTime.class).toInstant(), row.getObject("updated_at", OffsetDateTime.class).toInstant());
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) { throw new SQLException("Invalid certificate snapshot"); }
    }
}
