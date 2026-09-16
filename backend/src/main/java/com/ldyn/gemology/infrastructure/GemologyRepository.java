package com.ldyn.gemology.infrastructure;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ldyn.gemology.domain.*;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** All SQL identifiers are fixed; one lookup per optional section. */
@Repository
public class GemologyRepository {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public GemologyRepository(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc = jdbc; this.mapper = mapper; }

    public ProductGemology find(UUID productId) {
        var profile = jdbc.query("SELECT * FROM gemological_profiles WHERE product_id=?", (rs, row) -> profile(rs), productId);
        var jewelry = jdbc.query("SELECT * FROM jewelry_attributes WHERE product_id=?", (rs, row) -> jewelry(rs), productId);
        return new ProductGemology(profile.isEmpty() ? null : profile.getFirst(), jewelry.isEmpty() ? null : jewelry.getFirst());
    }

    public void replace(UUID productId, ProductGemology value, Instant now) {
        saveProfile(productId, value.gemology(), now);
        saveJewelry(productId, value.jewelry(), now);
    }

    private void saveProfile(UUID id, GemologicalProfile value, Instant now) {
        if (value == null) { jdbc.update("DELETE FROM gemological_profiles WHERE product_id=?", id); return; }
        jdbc.update("""
                INSERT INTO gemological_profiles(product_id,species,variety,primary_color,color_distribution,transparency,shape,cut,origin,treatment,jade_treatment_classification,stone_weight_ct,length_mm,width_mm,depth_mm,comments,additional_attributes,created_at,updated_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,CAST(? AS jsonb),?,?)
                ON CONFLICT (product_id) DO UPDATE SET
                species=EXCLUDED.species,
                variety=EXCLUDED.variety,
                primary_color=EXCLUDED.primary_color,
                color_distribution=EXCLUDED.color_distribution,
                transparency=EXCLUDED.transparency,
                shape=EXCLUDED.shape,
                cut=EXCLUDED.cut,
                origin=EXCLUDED.origin,
                treatment=EXCLUDED.treatment,
                jade_treatment_classification=EXCLUDED.jade_treatment_classification,
                stone_weight_ct=EXCLUDED.stone_weight_ct,
                length_mm=EXCLUDED.length_mm,
                width_mm=EXCLUDED.width_mm,
                depth_mm=EXCLUDED.depth_mm,
                comments=EXCLUDED.comments,
                additional_attributes=EXCLUDED.additional_attributes,updated_at=EXCLUDED.updated_at
                """, id, value.species(),
                value.variety(),
                value.primaryColor(),
                value.colorDistribution(),
                value.transparency(),
                value.shape(),
                value.cut(),
                value.origin(),
                value.treatment(),
                value.jadeTreatmentClassification(),
                value.stoneWeightCt(),
                value.lengthMm(),
                value.widthMm(),
                value.depthMm(),
                value.comments(),
                json(value.additionalAttributes()), Timestamp.from(now), Timestamp.from(now));
    }
    private GemologicalProfile profile(ResultSet rs) throws SQLException {
        return new GemologicalProfile(
                rs.getString("species"),
                rs.getString("variety"),
                rs.getString("primary_color"),
                rs.getString("color_distribution"),
                rs.getString("transparency"),
                rs.getString("shape"),
                rs.getString("cut"),
                rs.getString("origin"),
                rs.getString("treatment"),
                rs.getString("jade_treatment_classification"),
                rs.getBigDecimal("stone_weight_ct"),
                rs.getBigDecimal("length_mm"),
                rs.getBigDecimal("width_mm"),
                rs.getBigDecimal("depth_mm"),
                rs.getString("comments"),
                extensions(rs.getString("additional_attributes")));
    }

    private void saveJewelry(UUID id, JewelryAttributes value, Instant now) {
        if (value == null) { jdbc.update("DELETE FROM jewelry_attributes WHERE product_id=?", id); return; }
        jdbc.update("""
                INSERT INTO jewelry_attributes(product_id,jewelry_type,inner_diameter_mm,outer_diameter_mm,width_mm,thickness_mm,circumference_mm,bead_diameter_mm,bead_count,jewelry_weight_g,adjustable,material,metal_details,ring_size,necklace_length_mm,additional_attributes,created_at,updated_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,CAST(? AS jsonb),?,?)
                ON CONFLICT (product_id) DO UPDATE SET
                jewelry_type=EXCLUDED.jewelry_type,
                inner_diameter_mm=EXCLUDED.inner_diameter_mm,
                outer_diameter_mm=EXCLUDED.outer_diameter_mm,
                width_mm=EXCLUDED.width_mm,
                thickness_mm=EXCLUDED.thickness_mm,
                circumference_mm=EXCLUDED.circumference_mm,
                bead_diameter_mm=EXCLUDED.bead_diameter_mm,
                bead_count=EXCLUDED.bead_count,
                jewelry_weight_g=EXCLUDED.jewelry_weight_g,
                adjustable=EXCLUDED.adjustable,
                material=EXCLUDED.material,
                metal_details=EXCLUDED.metal_details,
                ring_size=EXCLUDED.ring_size,
                necklace_length_mm=EXCLUDED.necklace_length_mm,
                additional_attributes=EXCLUDED.additional_attributes,updated_at=EXCLUDED.updated_at
                """, id, value.jewelryType().name(),
                value.innerDiameterMm(),
                value.outerDiameterMm(),
                value.widthMm(),
                value.thicknessMm(),
                value.circumferenceMm(),
                value.beadDiameterMm(),
                value.beadCount(),
                value.jewelryWeightG(),
                value.adjustable(),
                value.material(),
                value.metalDetails(),
                value.ringSize(),
                value.necklaceLengthMm(),
                json(value.additionalAttributes()), Timestamp.from(now), Timestamp.from(now));
    }
    private JewelryAttributes jewelry(ResultSet rs) throws SQLException {
        return new JewelryAttributes(
                JewelryType.valueOf(rs.getString("jewelry_type")),
                rs.getBigDecimal("inner_diameter_mm"),
                rs.getBigDecimal("outer_diameter_mm"),
                rs.getBigDecimal("width_mm"),
                rs.getBigDecimal("thickness_mm"),
                rs.getBigDecimal("circumference_mm"),
                rs.getBigDecimal("bead_diameter_mm"),
                rs.getObject("bead_count", Integer.class),
                rs.getBigDecimal("jewelry_weight_g"),
                rs.getObject("adjustable", Boolean.class),
                rs.getString("material"),
                rs.getString("metal_details"),
                rs.getString("ring_size"),
                rs.getBigDecimal("necklace_length_mm"),
                extensions(rs.getString("additional_attributes")));
    }

    private String json(Map<String, BigDecimal> value) {
        try { return mapper.writeValueAsString(value); }
        catch (com.fasterxml.jackson.core.JsonProcessingException exception) { throw new IllegalStateException("Invalid stored extensions", exception); }
    }
    private Map<String, BigDecimal> extensions(String value) {
        try { return mapper.readValue(value, new TypeReference<Map<String, BigDecimal>>() { }); }
        catch (com.fasterxml.jackson.core.JsonProcessingException exception) { throw new IllegalStateException("Invalid stored extensions", exception); }
    }
}
