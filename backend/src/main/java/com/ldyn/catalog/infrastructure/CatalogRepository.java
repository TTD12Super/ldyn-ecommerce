package com.ldyn.catalog.infrastructure;

import com.ldyn.catalog.domain.*;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogRepository {
    public record ProductRow(UUID id, String sku, String slug, ProductStatus status, BigDecimal sellingPriceVnd,
            Instant createdAt, Instant updatedAt) { }
    public record LocalizedProduct(ProductRow product, ProductTranslation translation, String availability) { }
    public record TaxonomyRow(UUID id, String slug, Instant createdAt, Instant updatedAt) { }
    public record LocalizedTaxonomy(TaxonomyRow taxonomy, TaxonomyTranslation translation) { }
    public record ProductContent(List<ProductTranslation> translations, List<UUID> categoryIds, List<UUID> collectionIds) { }
    public record FacetRow(String facet, String value, String label, long count) { }
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    public CatalogRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; this.named = new NamedParameterJdbcTemplate(jdbc); }

    public Optional<ProductRow> product(UUID id, boolean lock) {
        return jdbc.query("SELECT p.* FROM products p WHERE p.id=?" + (lock ? " FOR UPDATE" : ""),
                this::productRow, id).stream().findFirst();
    }
    public UUID createProduct(ProductInput input, Instant now) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO products(id,sku,slug,status,selling_price_vnd,created_at,updated_at) VALUES(?,?,?,'DRAFT',?,?,?)",
                id, input.sku(), input.slug(), input.sellingPriceVnd(), Timestamp.from(now), Timestamp.from(now));
        replaceProductContent(id, input);
        if (input.discovery() != null) replaceDiscovery(id, input.discovery(), now);
        return id;
    }
    public void updateProduct(UUID id, ProductInput input, Instant now) {
        jdbc.update("UPDATE products SET sku=?,selling_price_vnd=?,updated_at=? WHERE id=?",
                input.sku(), input.sellingPriceVnd(), Timestamp.from(now), id);
        replaceProductContent(id, input);
        if (input.discovery() != null) replaceDiscovery(id, input.discovery(), now);
    }
    private void replaceProductContent(UUID id, ProductInput input) {
        jdbc.update("DELETE FROM product_translations WHERE product_id=?", id);
        jdbc.update("DELETE FROM product_categories WHERE product_id=?", id);
        jdbc.update("DELETE FROM product_collections WHERE product_id=?", id);
        for (var translation : input.translations()) {
            jdbc.update("INSERT INTO product_translations(product_id,locale,name,description,seo_title,seo_description) VALUES(?,?,?,?,?,?)",
                    id, translation.locale(), translation.name(), translation.description(), translation.seoTitle(), translation.seoDescription());
        }
        for (UUID category : input.categoryIds()) jdbc.update("INSERT INTO product_categories(product_id,category_id) VALUES(?,?)", id, category);
        for (UUID collection : input.collectionIds()) jdbc.update("INSERT INTO product_collections(product_id,collection_id) VALUES(?,?)", id, collection);
    }
    private void replaceDiscovery(UUID id, ProductDiscoveryInput input, Instant now) {
        jdbc.update("DELETE FROM product_discovery_profiles WHERE product_id=?", id);
        jdbc.update("INSERT INTO product_discovery_profiles(product_id,gemstone_type_code,product_type_code,created_at,updated_at) VALUES(?,?,?,?,?)",
                id, input.gemstoneType(), input.productType(), Timestamp.from(now), Timestamp.from(now));
        for (String value : input.grades()) insertDiscoveryAttribute(id, "GRADE", value);
        for (String value : input.colors()) insertDiscoveryAttribute(id, "COLOR", value);
        for (String value : input.origins()) insertDiscoveryAttribute(id, "ORIGIN", value);
        for (String value : input.treatments()) insertDiscoveryAttribute(id, "TREATMENT", value);
    }
    private void insertDiscoveryAttribute(UUID id, String key, String value) {
        jdbc.update("INSERT INTO product_discovery_attributes(product_id,attribute_key,value_code) VALUES(?,?,?)", id, key, value);
    }
    public void changeStatus(UUID id, ProductStatus status, Instant now) {
        jdbc.update("UPDATE products SET status=?,updated_at=? WHERE id=?", status.name(), Timestamp.from(now), id);
    }
    public List<ProductRow> adminProducts(CatalogPage page) {
        return jdbc.query("SELECT p.* FROM products p ORDER BY " + page.orderBy() + " LIMIT ? OFFSET ?",
                this::productRow, page.size(), page.offset());
    }
    public long productCount(boolean published) {
        return jdbc.queryForObject("SELECT count(*) FROM products" + (published ? " WHERE status='PUBLISHED'" : ""), Long.class);
    }
    public List<LocalizedProduct> publicProducts(CatalogPage page, String locale) {
        return jdbc.query("SELECT p.*,t.locale,t.name,t.description,t.seo_title,t.seo_description" + availabilitySelect()
                        + "FROM products p LEFT JOIN inventory_items i ON i.product_id=p.id LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true JOIN product_translations t ON t.product_id=p.id AND t.locale=? "
                        + "WHERE p.status='PUBLISHED' ORDER BY " + page.orderBy() + " LIMIT ? OFFSET ?",
                this::localizedProduct, locale, page.size(), page.offset());
    }
    public List<LocalizedProduct> publicProducts(ProductDiscovery discovery) {
        var query = discoveryQuery(discovery);
        return named.query("SELECT p.*,t.locale,t.name,t.description,t.seo_title,t.seo_description" + availabilitySelect() + query.sql()
                        + " ORDER BY " + discovery.page().orderBy() + " LIMIT :limit OFFSET :offset",
                query.parameters().addValue("limit", discovery.page().size()).addValue("offset", discovery.page().offset()),
                this::localizedProduct);
    }
    public long productCount(ProductDiscovery discovery) {
        var query = discoveryQuery(discovery);
        return named.queryForObject("SELECT count(*)" + query.sql(), query.parameters(), Long.class);
    }
    public Optional<LocalizedProduct> publicProduct(String slug, String locale) {
        return jdbc.query("SELECT p.*,t.locale,t.name,t.description,t.seo_title,t.seo_description" + availabilitySelect()
                        + "FROM products p LEFT JOIN inventory_items i ON i.product_id=p.id LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true JOIN product_translations t ON t.product_id=p.id AND t.locale=? "
                        + "WHERE p.status='PUBLISHED' AND p.slug=?", this::localizedProduct, locale, slug).stream().findFirst();
    }
    public Map<String, List<FacetRow>> publicFacets(String locale) {
        String sql = """
                SELECT facet, value, label, count
                FROM (
                    SELECT 'jewelryTypes' AS facet, j.jewelry_type AS value,
                           initcap(replace(j.jewelry_type, '_', ' ')) AS label, count(DISTINCT p.id) AS count
                    FROM products p JOIN jewelry_attributes j ON j.product_id=p.id
                    WHERE p.status='PUBLISHED' GROUP BY j.jewelry_type
                    UNION ALL
                    SELECT 'species', g.species, initcap(replace(g.species, '_', ' ')), count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.species IS NOT NULL GROUP BY g.species
                    UNION ALL
                    SELECT 'primaryColors', g.primary_color, initcap(replace(g.primary_color, '_', ' ')), count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.primary_color IS NOT NULL GROUP BY g.primary_color
                    UNION ALL
                    SELECT 'transparencies', g.transparency, initcap(replace(g.transparency, '_', ' ')), count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.transparency IS NOT NULL GROUP BY g.transparency
                    UNION ALL
                    SELECT 'treatments', g.treatment, initcap(replace(g.treatment, '_', ' ')), count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.treatment IS NOT NULL GROUP BY g.treatment
                    UNION ALL
                    SELECT 'jadeClassifications', g.jade_treatment_classification, g.jade_treatment_classification, count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.jade_treatment_classification IS NOT NULL GROUP BY g.jade_treatment_classification
                    UNION ALL
                    SELECT 'origins', g.origin, initcap(replace(g.origin, '_', ' ')), count(DISTINCT p.id)
                    FROM products p JOIN gemological_profiles g ON g.product_id=p.id
                    WHERE p.status='PUBLISHED' AND g.origin IS NOT NULL GROUP BY g.origin
                    UNION ALL
                    SELECT 'laboratories', lower(c.laboratory), c.laboratory, count(DISTINCT p.id)
                    FROM products p JOIN product_certificates c ON c.product_id=p.id AND c.publicly_visible
                    WHERE p.status='PUBLISHED' GROUP BY lower(c.laboratory), c.laboratory
                    UNION ALL
                    SELECT 'collections', c.slug, coalesce(t.name, c.slug), count(DISTINCT p.id)
                    FROM products p JOIN product_collections pc ON pc.product_id=p.id
                    JOIN collections c ON c.id=pc.collection_id
                    LEFT JOIN collection_translations t ON t.collection_id=c.id AND t.locale=:locale
                    WHERE p.status='PUBLISHED' GROUP BY c.slug, t.name
                    UNION ALL
                    SELECT 'categories', c.slug, coalesce(t.name, c.slug), count(DISTINCT p.id)
                    FROM products p JOIN product_categories pc ON pc.product_id=p.id
                    JOIN categories c ON c.id=pc.category_id
                    LEFT JOIN category_translations t ON t.category_id=c.id AND t.locale=:locale
                    WHERE p.status='PUBLISHED' GROUP BY c.slug, t.name
                    UNION ALL
                    SELECT 'availability', CASE WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END,
                           CASE WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'Available' ELSE 'Unavailable' END,
                           count(DISTINCT p.id)
                    FROM products p LEFT JOIN inventory_items i ON i.product_id=p.id
                    LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r
                        WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true
                    WHERE p.status='PUBLISHED' GROUP BY 2,3
                    UNION ALL
                    SELECT 'hasCertificate', CASE WHEN c.product_id IS NULL THEN 'false' ELSE 'true' END,
                           CASE WHEN c.product_id IS NULL THEN 'Without certificate' ELSE 'With certificate' END,
                           count(DISTINCT p.id)
                    FROM products p LEFT JOIN product_certificates c ON c.product_id=p.id AND c.publicly_visible
                    WHERE p.status='PUBLISHED' GROUP BY 2,3
                ) facets
                ORDER BY facet, lower(label), value
                """;
        return named.query(sql, Map.of("locale", locale), (rs, row) -> new FacetRow(
                rs.getString("facet"), rs.getString("value"), rs.getString("label"), rs.getLong("count")))
                .stream().collect(Collectors.groupingBy(FacetRow::facet, LinkedHashMap::new, Collectors.toList()));
    }
    public Map<String, List<FacetRow>> publicFacets(String locale, ProductDiscovery discovery) {
        var result = new LinkedHashMap<>(publicFacets(locale));
        var scoped = discoveryQuery(discovery);
        var sql = new StringBuilder("WITH scoped AS (SELECT DISTINCT p.id").append(scoped.sql()).append("), facet_counts AS (")
                .append("SELECT 'gemstones' AS facet, d.gemstone_type_code AS value, count(*) AS count FROM products p JOIN product_translations t ON t.product_id=p.id AND t.locale=:locale JOIN product_discovery_profiles d ON d.product_id=p.id WHERE p.status='PUBLISHED' AND d.gemstone_type_code IS NOT NULL GROUP BY d.gemstone_type_code ")
                .append("UNION ALL SELECT 'productTypes', d.product_type_code, count(*) FROM scoped s JOIN product_discovery_profiles d ON d.product_id=s.id WHERE d.product_type_code IS NOT NULL GROUP BY d.product_type_code ")
                .append("UNION ALL SELECT CASE a.attribute_key WHEN 'GRADE' THEN 'grades' WHEN 'COLOR' THEN 'colors' WHEN 'ORIGIN' THEN 'stoneOrigins' ELSE 'stoneTreatments' END, a.value_code, count(*) FROM scoped s JOIN product_discovery_attributes a ON a.product_id=s.id WHERE a.attribute_key IN ('GRADE','COLOR','ORIGIN','TREATMENT') GROUP BY a.attribute_key,a.value_code")
                .append(") SELECT facet,value,count FROM facet_counts");
        Map<String, Map<String, Long>> counts = new LinkedHashMap<>();
        named.query(sql.toString(), scoped.parameters(), (rs, row) -> {
            counts.computeIfAbsent(rs.getString("facet"), ignored -> new LinkedHashMap<>())
                    .put(rs.getString("value"), rs.getLong("count"));
            return null;
        });

        result.put("gemstones", java.util.Arrays.stream(GemstoneType.values())
                .map(type -> new FacetRow("gemstones", type.name(), type.label(locale), counts.getOrDefault("gemstones", Map.of()).getOrDefault(type.name(), 0L)))
                .toList());
        result.put("productTypes", java.util.Arrays.stream(ProductType.values())
                .map(type -> new FacetRow("productTypes", type.name(), type.label(locale), counts.getOrDefault("productTypes", Map.of()).getOrDefault(type.name(), 0L)))
                .toList());

        var selectedTypes = discovery.gemstoneTypes().stream().map(GemstoneType::parse).toList();
        for (var key : GemstoneFacetKey.values()) {
            String facet = switch (key) {
                case GRADE -> "grades";
                case COLOR -> "colors";
                case ORIGIN -> "stoneOrigins";
                case TREATMENT -> "stoneTreatments";
            };
            var options = selectedTypes.stream().flatMap(type -> GemstoneFacetRegistry.options(type, key).stream())
                    .collect(Collectors.collectingAndThen(Collectors.toMap(GemstoneFacetRegistry.Option::code, option -> option,
                            (first, ignored) -> first, LinkedHashMap::new), map -> map.values().stream().toList()));
            result.put(facet, options.stream().map(option -> new FacetRow(facet, option.code(), option.label(locale),
                    counts.getOrDefault(facet, Map.of()).getOrDefault(option.code(), 0L))).toList());
        }
        return result;
    }
    /** Three bounded batch queries for any admin page; no query per product. */
    public Map<UUID, ProductContent> productContent(List<UUID> ids) {
        Map<UUID, ProductContent> content = new HashMap<>();
        ids.forEach(id -> content.put(id, new ProductContent(new ArrayList<>(), new ArrayList<>(), new ArrayList<>())));
        if (ids.isEmpty()) return content;
        var parameters = Map.of("ids", ids);
        named.query("SELECT product_id,locale,name,description,seo_title,seo_description FROM product_translations "
                        + "WHERE product_id IN (:ids) ORDER BY locale", parameters,
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> content.get(rs.getObject("product_id", UUID.class)).translations().add(translation(rs)));
        named.query("SELECT product_id,category_id FROM product_categories WHERE product_id IN (:ids) ORDER BY category_id", parameters,
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> content.get(rs.getObject("product_id", UUID.class)).categoryIds().add(rs.getObject("category_id", UUID.class)));
        named.query("SELECT product_id,collection_id FROM product_collections WHERE product_id IN (:ids) ORDER BY collection_id", parameters,
                (org.springframework.jdbc.core.RowCallbackHandler) rs -> content.get(rs.getObject("product_id", UUID.class)).collectionIds().add(rs.getObject("collection_id", UUID.class)));
        return content;
    }
    public boolean referencesExist(TaxonomyKind kind, List<UUID> ids) {
        if (ids.isEmpty()) return true;
        return named.queryForObject("SELECT count(*) FROM " + kind.table() + " WHERE id IN (:ids)", Map.of("ids", ids), Long.class) == ids.size();
    }
    public Optional<TaxonomyRow> taxonomy(TaxonomyKind kind, UUID id, boolean lock) {
        return jdbc.query("SELECT p.* FROM " + kind.table() + " p WHERE p.id=?" + (lock ? " FOR UPDATE" : ""),
                this::taxonomyRow, id).stream().findFirst();
    }
    public UUID createTaxonomy(TaxonomyKind kind, TaxonomyInput input, Instant now) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO " + kind.table() + "(id,slug,created_at,updated_at) VALUES(?,?,?,?)",
                id, input.slug(), Timestamp.from(now), Timestamp.from(now));
        replaceTaxonomyTranslations(kind, id, input.translations());
        return id;
    }
    public void updateTaxonomy(TaxonomyKind kind, UUID id, TaxonomyInput input, Instant now) {
        jdbc.update("UPDATE " + kind.table() + " SET updated_at=? WHERE id=?", Timestamp.from(now), id);
        replaceTaxonomyTranslations(kind, id, input.translations());
    }
    private void replaceTaxonomyTranslations(TaxonomyKind kind, UUID id, List<TaxonomyTranslation> translations) {
        jdbc.update("DELETE FROM " + kind.translations() + " WHERE " + kind.ownerColumn() + "=?", id);
        for (var translation : translations) {
            jdbc.update("INSERT INTO " + kind.translations() + "(" + kind.ownerColumn() + ",locale,name,description) VALUES(?,?,?,?)",
                    id, translation.locale(), translation.name(), translation.description());
        }
    }
    public List<TaxonomyTranslation> taxonomyTranslations(TaxonomyKind kind, UUID id) {
        return jdbc.query("SELECT locale,name,description FROM " + kind.translations() + " WHERE " + kind.ownerColumn() + "=? ORDER BY locale",
                (rs, row) -> taxonomyTranslation(rs), id);
    }
    public List<LocalizedTaxonomy> publicTaxonomies(TaxonomyKind kind, CatalogPage page, String locale) {
        return jdbc.query(taxonomySelect(kind) + " ORDER BY " + page.orderBy() + " LIMIT ? OFFSET ?",
                this::localizedTaxonomy, locale, page.size(), page.offset());
    }
    public long taxonomyCount(TaxonomyKind kind) {
        return jdbc.queryForObject("SELECT count(*) FROM " + kind.table(), Long.class);
    }
    public Optional<LocalizedTaxonomy> publicTaxonomy(TaxonomyKind kind, String slug, String locale) {
        return jdbc.query(taxonomySelect(kind) + " WHERE p.slug=?", this::localizedTaxonomy, locale, slug).stream().findFirst();
    }
    public List<LocalizedTaxonomy> productTaxonomies(TaxonomyKind kind, UUID productId, String locale) {
        return jdbc.query(taxonomySelect(kind) + " JOIN " + kind.productJoin() + " link ON link." + kind.ownerColumn()
                        + "=p.id WHERE link.product_id=? ORDER BY p.slug,p.id", this::localizedTaxonomy, locale, productId);
    }
    private String taxonomySelect(TaxonomyKind kind) {
        return "SELECT p.*,t.locale,t.name,t.description FROM " + kind.table() + " p JOIN " + kind.translations()
                + " t ON t." + kind.ownerColumn() + "=p.id AND t.locale=?";
    }

    private SearchSql discoveryQuery(ProductDiscovery search) {
        var sql = new StringBuilder(" FROM products p LEFT JOIN inventory_items i ON i.product_id=p.id LEFT JOIN LATERAL (SELECT COALESCE(SUM(r.quantity),0) AS held FROM inventory_reservations r WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>clock_timestamp()) h ON true JOIN product_translations t ON t.product_id=p.id AND t.locale=:locale WHERE p.status='PUBLISHED'");
        var parameters = new MapSqlParameterSource("locale", search.locale());
        if (search.query() != null) {
            parameters.addValue("query", "%" + escapeLike(search.query().toLowerCase(java.util.Locale.ROOT)) + "%");
            sql.append(" AND (lower(t.name) LIKE :query ESCAPE E'\\\\' OR lower(t.description) LIKE :query ESCAPE E'\\\\' OR lower(p.sku) LIKE :query ESCAPE E'\\\\' OR lower(p.slug) LIKE :query ESCAPE E'\\\\')");
        }
        in(sql, parameters, "jewelryTypes", search.jewelryTypes(),
                "EXISTS(SELECT 1 FROM jewelry_attributes j WHERE j.product_id=p.id AND j.jewelry_type IN (:jewelryTypes))");
        in(sql, parameters, "species", search.species(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.species IN (:species))");
        in(sql, parameters, "primaryColors", search.primaryColors(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.primary_color IN (:primaryColors))");
        in(sql, parameters, "transparencies", search.transparencies(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.transparency IN (:transparencies))");
        in(sql, parameters, "treatments", search.treatments(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.treatment IN (:treatments))");
        in(sql, parameters, "jadeClassifications", search.jadeClassifications(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.jade_treatment_classification IN (:jadeClassifications))");
        in(sql, parameters, "origins", search.origins(),
                "EXISTS(SELECT 1 FROM gemological_profiles g WHERE g.product_id=p.id AND g.origin IN (:origins))");
        in(sql, parameters, "gemstoneTypes", search.gemstoneTypes(),
                "EXISTS(SELECT 1 FROM product_discovery_profiles d WHERE d.product_id=p.id AND d.gemstone_type_code IN (:gemstoneTypes))");
        in(sql, parameters, "stoneGrades", search.stoneGrades(),
                "EXISTS(SELECT 1 FROM product_discovery_attributes a WHERE a.product_id=p.id AND a.attribute_key='GRADE' AND a.value_code IN (:stoneGrades))");
        in(sql, parameters, "stoneColors", search.stoneColors(),
                "EXISTS(SELECT 1 FROM product_discovery_attributes a WHERE a.product_id=p.id AND a.attribute_key='COLOR' AND a.value_code IN (:stoneColors))");
        in(sql, parameters, "stoneOrigins", search.stoneOrigins(),
                "EXISTS(SELECT 1 FROM product_discovery_attributes a WHERE a.product_id=p.id AND a.attribute_key='ORIGIN' AND a.value_code IN (:stoneOrigins))");
        in(sql, parameters, "stoneTreatments", search.stoneTreatments(),
                "EXISTS(SELECT 1 FROM product_discovery_attributes a WHERE a.product_id=p.id AND a.attribute_key='TREATMENT' AND a.value_code IN (:stoneTreatments))");
        in(sql, parameters, "productTypes", search.productTypes(),
                "EXISTS(SELECT 1 FROM product_discovery_profiles d WHERE d.product_id=p.id AND d.product_type_code IN (:productTypes))");
        range(sql, parameters, "innerDiameterMin", search.innerDiameterMinMm(), ">=", "inner_diameter_mm");
        range(sql, parameters, "innerDiameterMax", search.innerDiameterMaxMm(), "<=", "inner_diameter_mm");
        range(sql, parameters, "beadDiameterMin", search.beadDiameterMinMm(), ">=", "bead_diameter_mm");
        range(sql, parameters, "beadDiameterMax", search.beadDiameterMaxMm(), "<=", "bead_diameter_mm");
        scalar(sql, parameters, "minPrice", search.minPriceVnd(), "p.selling_price_vnd>=:minPrice");
        scalar(sql, parameters, "maxPrice", search.maxPriceVnd(), "p.selling_price_vnd<=:maxPrice");
        in(sql, parameters, "collections", search.collections(),
                "EXISTS(SELECT 1 FROM product_collections pc JOIN collections c ON c.id=pc.collection_id WHERE pc.product_id=p.id AND c.slug IN (:collections))");
        in(sql, parameters, "categories", search.categories(),
                "EXISTS(SELECT 1 FROM product_categories pc JOIN categories c ON c.id=pc.category_id WHERE pc.product_id=p.id AND c.slug IN (:categories))");
        if (search.hasCertificate() != null) {
            sql.append(search.hasCertificate() ? " AND " : " AND NOT ").append(publicCertificate(""));
        }
        if (!search.laboratories().isEmpty()) {
            parameters.addValue("laboratories", search.laboratories());
            sql.append(" AND ").append(publicCertificate(" AND lower(c.laboratory) IN (:laboratories)"));
        }
        if (search.availability() != null) {
            sql.append(search.availability().equals("AVAILABLE") ? " AND " : " AND NOT ")
                    .append("EXISTS(SELECT 1 FROM inventory_items i WHERE i.product_id=p.id AND i.enabled AND "
                            + "i.quantity-i.sold_quantity > (SELECT coalesce(sum(r.quantity),0) FROM inventory_reservations r "
                            + "WHERE r.product_id=p.id AND r.status='ACTIVE' AND r.expires_at>statement_timestamp()))");
        }
        return new SearchSql(sql.toString(), parameters);
    }

    private static String availabilitySelect() {
        return ",CASE WHEN p.status<>'PUBLISHED' THEN 'UNPUBLISHED' "
                + "WHEN i.enabled AND i.quantity-i.sold_quantity-COALESCE(h.held,0)>0 THEN 'AVAILABLE' ELSE 'UNAVAILABLE' END AS availability ";
    }

    private static String publicCertificate(String predicate) {
        return "EXISTS(SELECT 1 FROM product_certificates c WHERE c.product_id=p.id AND c.publicly_visible" + predicate + ")";
    }
    private static void in(StringBuilder sql, MapSqlParameterSource parameters, String name, java.util.Set<String> values, String predicate) {
        if (!values.isEmpty()) { parameters.addValue(name, values); sql.append(" AND ").append(predicate); }
    }
    private static void range(StringBuilder sql, MapSqlParameterSource parameters, String name, BigDecimal value, String operator, String column) {
        if (value != null) { parameters.addValue(name, value); sql.append(" AND EXISTS(SELECT 1 FROM jewelry_attributes j WHERE j.product_id=p.id AND j.").append(column).append(operator).append(':').append(name).append(')'); }
    }
    private static void scalar(StringBuilder sql, MapSqlParameterSource parameters, String name, BigDecimal value, String predicate) {
        if (value != null) { parameters.addValue(name, value); sql.append(" AND ").append(predicate); }
    }
    private static String escapeLike(String value) { return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_"); }
    private record SearchSql(String sql, MapSqlParameterSource parameters) { }
    private ProductRow productRow(ResultSet rs, int row) throws SQLException {
        return new ProductRow(rs.getObject("id", UUID.class), rs.getString("sku"), rs.getString("slug"),
                ProductStatus.valueOf(rs.getString("status")), rs.getBigDecimal("selling_price_vnd"),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant());
    }
    private ProductTranslation translation(ResultSet rs) throws SQLException {
        return new ProductTranslation(rs.getString("locale"), rs.getString("name"), rs.getString("description"),
                rs.getString("seo_title"), rs.getString("seo_description"));
    }
    private LocalizedProduct localizedProduct(ResultSet rs, int row) throws SQLException {
        return new LocalizedProduct(productRow(rs, row), translation(rs), rs.getString("availability"));
    }
    private TaxonomyRow taxonomyRow(ResultSet rs, int row) throws SQLException {
        return new TaxonomyRow(rs.getObject("id", UUID.class), rs.getString("slug"), rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant());
    }
    private TaxonomyTranslation taxonomyTranslation(ResultSet rs) throws SQLException {
        return new TaxonomyTranslation(rs.getString("locale"), rs.getString("name"), rs.getString("description"));
    }
    private LocalizedTaxonomy localizedTaxonomy(ResultSet rs, int row) throws SQLException {
        return new LocalizedTaxonomy(taxonomyRow(rs, row), taxonomyTranslation(rs));
    }
}
