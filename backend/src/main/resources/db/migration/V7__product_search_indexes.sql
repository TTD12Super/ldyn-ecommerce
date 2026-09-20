-- Task 010: indexes used by published discovery predicates and measured plans.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX ix_products_status_price ON products(status, selling_price_vnd, id);
CREATE INDEX ix_product_translation_name_trgm ON product_translations USING gin (lower(name) gin_trgm_ops);
CREATE INDEX ix_product_translation_description_trgm ON product_translations USING gin (lower(description) gin_trgm_ops);

CREATE INDEX ix_gemology_species ON gemological_profiles(species, product_id);
CREATE INDEX ix_gemology_color ON gemological_profiles(primary_color, product_id);
CREATE INDEX ix_gemology_transparency ON gemological_profiles(transparency, product_id);
CREATE INDEX ix_gemology_treatment ON gemological_profiles(treatment, product_id);
CREATE INDEX ix_gemology_jade_classification ON gemological_profiles(jade_treatment_classification, product_id);
CREATE INDEX ix_gemology_origin ON gemological_profiles(origin, product_id);
CREATE INDEX ix_jewelry_type_inner_diameter ON jewelry_attributes(jewelry_type, inner_diameter_mm, product_id);
CREATE INDEX ix_jewelry_type_bead_diameter ON jewelry_attributes(jewelry_type, bead_diameter_mm, product_id);

CREATE INDEX ix_product_categories_category_product ON product_categories(category_id, product_id);
CREATE INDEX ix_product_collections_collection_product ON product_collections(collection_id, product_id);
CREATE INDEX ix_certificates_public_laboratory ON product_certificates(lower(laboratory), product_id) WHERE publicly_visible;
