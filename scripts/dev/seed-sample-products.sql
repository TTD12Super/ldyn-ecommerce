-- Local/dev-only deterministic catalog fixtures. Never run this in production.
BEGIN;

CREATE TEMP TABLE sample_products (
    id UUID PRIMARY KEY,
    sku TEXT NOT NULL,
    slug TEXT NOT NULL,
    vi_name TEXT NOT NULL,
    en_name TEXT NOT NULL,
    price NUMERIC(15,0) NOT NULL,
    gemstone TEXT NOT NULL,
    product_type TEXT NOT NULL,
    grade TEXT,
    color TEXT,
    origin TEXT,
    treatment TEXT,
    species TEXT,
    primary_color TEXT,
    transparency TEXT,
    legacy_shape TEXT,
    stone_weight_ct NUMERIC(12,3),
    jewelry_type TEXT,
    inner_diameter NUMERIC(12,3),
    outer_diameter NUMERIC(12,3),
    width NUMERIC(12,3),
    thickness NUMERIC(12,3),
    jewelry_weight NUMERIC(12,3),
    ring_size TEXT,
    necklace_length NUMERIC(12,3),
    circumference NUMERIC(12,3),
    bead_diameter NUMERIC(12,3),
    bead_count INTEGER,
    category_slug TEXT,
    category_vi TEXT,
    category_en TEXT
);

INSERT INTO sample_products VALUES
('00000000-0000-4000-8000-000000000101','LDYN-SAMPLE-JADE-BANGLE-01','sample-jadeite-bangle-nep-bang','Vòng kiềng Phỉ Thúy Nếp Băng Dương Lục','Jadeite Icy Glutinous Yang Green Bangle',28000000,'JADEITE','BANGLE','NEP_BANG','YANG_GREEN','MYANMAR','A','jadeite','green','TRANSLUCENT','BANGLE',48,'BANGLE',55,67,12,8,48,NULL,NULL,NULL,NULL,NULL,'sample-bangles','Vòng kiềng','Bangles'),
('00000000-0000-4000-8000-000000000102','LDYN-SAMPLE-JADE-PENDANT-02','sample-jadeite-lavender-pendant','Mặt Ngọc Phỉ Thúy Băng Lavender','Lavender Icy Jadeite Pendant',18000000,'JADEITE','PENDANT','BANG','LAVENDER','MYANMAR','A','jadeite','lavender','TRANSLUCENT','PENDANT',12,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'sample-pendants','Mặt dây','Pendants'),
('00000000-0000-4000-8000-000000000103','LDYN-SAMPLE-RUBY-RING-03','sample-ruby-vivid-red-ring','Nhẫn Ruby Đỏ Rực','Vivid Red Ruby Ring',35000000,'RUBY','RING',NULL,'VIVID_RED','MOZAMBIQUE','HEATED','ruby','red','TRANSPARENT','OVAL',2.1,'RING',NULL,NULL,NULL,NULL,NULL,'US 7',NULL,NULL,NULL,NULL,'sample-rings','Nhẫn','Rings'),
('00000000-0000-4000-8000-000000000104','LDYN-SAMPLE-SAPPHIRE-NECKLACE-04','sample-sapphire-blue-necklace','Dây Chuyền Sapphire Xanh','Blue Sapphire Necklace',24000000,'SAPPHIRE','NECKLACE',NULL,'BLUE','SRI_LANKA','UNTREATED','sapphire','blue','TRANSPARENT','OVAL',3.4,'NECKLACE',NULL,NULL,NULL,NULL,NULL,NULL,450,NULL,NULL,NULL,'sample-necklaces','Dây chuyền','Necklaces'),
('00000000-0000-4000-8000-000000000105','LDYN-SAMPLE-NEPHRITE-BEAD-05','sample-nephrite-green-bead-bracelet','Vòng Hạt Nephrite Xanh','Green Nephrite Bead Bracelet',9500000,'NEPHRITE','BEAD_BRACELET',NULL,'GREEN','CANADA','UNTREATED','nephrite','green','OPAQUE','ROUND',18.0,'BEAD_BRACELET',NULL,NULL,NULL,NULL,NULL,NULL,NULL,180,10,18,'sample-bead-bracelets','Vòng hạt','Bead bracelets'),
('00000000-0000-4000-8000-000000000106','LDYN-SAMPLE-AGATE-CAB-06','sample-moss-agate-cabochon','Cabochon Mã Não Rêu','Moss Agate Cabochon',4500000,'AGATE','CABOCHON','MOSS_AGATE','BROWN','BRAZIL','OTHER','agate','brown','TRANSLUCENT','CABOCHON',8.5,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,'sample-cabochons','Cabochon','Cabochons');

INSERT INTO products(id, sku, slug, status, selling_price_vnd, created_at, updated_at)
SELECT id, sku, slug, 'PUBLISHED', price, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM sample_products
ON CONFLICT (id) DO UPDATE SET sku=EXCLUDED.sku, slug=EXCLUDED.slug, status='PUBLISHED', selling_price_vnd=EXCLUDED.selling_price_vnd, updated_at=CURRENT_TIMESTAMP;

INSERT INTO product_translations(product_id, locale, name, description, seo_title, seo_description)
SELECT id, 'vi', vi_name, 'Sản phẩm mẫu local cho kiểm thử bộ lọc và trải nghiệm cửa hàng.', vi_name, vi_name FROM sample_products
ON CONFLICT (product_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description, seo_title=EXCLUDED.seo_title, seo_description=EXCLUDED.seo_description;
INSERT INTO product_translations(product_id, locale, name, description, seo_title, seo_description)
SELECT id, 'en', en_name, 'Local sample product for storefront filter and browsing checks.', en_name, en_name FROM sample_products
ON CONFLICT (product_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description, seo_title=EXCLUDED.seo_title, seo_description=EXCLUDED.seo_description;

INSERT INTO categories(id, slug, created_at, updated_at)
SELECT ('00000000-0000-4000-8000-' || lpad((row_number() over (ORDER BY category_slug) + 200)::text, 12, '0'))::uuid, category_slug, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (SELECT DISTINCT category_slug FROM sample_products) categories
ON CONFLICT (slug) DO UPDATE SET updated_at=CURRENT_TIMESTAMP;
INSERT INTO category_translations(category_id, locale, name, description)
SELECT c.id, 'vi', s.category_vi, 'Danh mục mẫu local.' FROM sample_products s JOIN categories c ON c.slug=s.category_slug
ON CONFLICT (category_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description;
INSERT INTO category_translations(category_id, locale, name, description)
SELECT c.id, 'en', s.category_en, 'Local sample category.' FROM sample_products s JOIN categories c ON c.slug=s.category_slug
ON CONFLICT (category_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description;
INSERT INTO product_categories(product_id, category_id)
SELECT s.id, c.id FROM sample_products s JOIN categories c ON c.slug=s.category_slug ON CONFLICT DO NOTHING;

INSERT INTO collections(id, slug, created_at, updated_at)
VALUES ('00000000-0000-4000-8000-000000000190','sample-local-showcase',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET slug=EXCLUDED.slug, updated_at=CURRENT_TIMESTAMP;
INSERT INTO collection_translations(collection_id, locale, name, description)
VALUES ('00000000-0000-4000-8000-000000000190','vi','Bộ sưu tập mẫu LDYN','Bộ sưu tập mẫu local để kiểm thử storefront.')
ON CONFLICT (collection_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description;
INSERT INTO collection_translations(collection_id, locale, name, description)
VALUES ('00000000-0000-4000-8000-000000000190','en','LDYN Sample Showcase','Local sample collection for storefront checks.')
ON CONFLICT (collection_id, locale) DO UPDATE SET name=EXCLUDED.name, description=EXCLUDED.description;
INSERT INTO product_collections(product_id, collection_id)
SELECT id, '00000000-0000-4000-8000-000000000190' FROM sample_products ON CONFLICT DO NOTHING;

INSERT INTO gemological_profiles(product_id, species, primary_color, transparency, shape, origin, treatment, jade_treatment_classification, stone_weight_ct, created_at, updated_at)
SELECT id, species, primary_color, transparency, legacy_shape, origin, treatment, CASE WHEN gemstone='JADEITE' THEN 'A' END, stone_weight_ct, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM sample_products
ON CONFLICT (product_id) DO UPDATE SET species=EXCLUDED.species, primary_color=EXCLUDED.primary_color, transparency=EXCLUDED.transparency, shape=EXCLUDED.shape, origin=EXCLUDED.origin, treatment=EXCLUDED.treatment, jade_treatment_classification=EXCLUDED.jade_treatment_classification, stone_weight_ct=EXCLUDED.stone_weight_ct, updated_at=CURRENT_TIMESTAMP;

INSERT INTO jewelry_attributes(product_id, jewelry_type, inner_diameter_mm, outer_diameter_mm, width_mm, thickness_mm, jewelry_weight_g, ring_size, necklace_length_mm, circumference_mm, bead_diameter_mm, bead_count, additional_attributes, created_at, updated_at)
SELECT id, jewelry_type, inner_diameter, outer_diameter, width, thickness, jewelry_weight, ring_size, necklace_length, circumference, bead_diameter, bead_count, '{}'::jsonb, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM sample_products WHERE jewelry_type IS NOT NULL
ON CONFLICT (product_id) DO UPDATE SET jewelry_type=EXCLUDED.jewelry_type, inner_diameter_mm=EXCLUDED.inner_diameter_mm, outer_diameter_mm=EXCLUDED.outer_diameter_mm, width_mm=EXCLUDED.width_mm, thickness_mm=EXCLUDED.thickness_mm, jewelry_weight_g=EXCLUDED.jewelry_weight_g, ring_size=EXCLUDED.ring_size, necklace_length_mm=EXCLUDED.necklace_length_mm, circumference_mm=EXCLUDED.circumference_mm, bead_diameter_mm=EXCLUDED.bead_diameter_mm, bead_count=EXCLUDED.bead_count, updated_at=CURRENT_TIMESTAMP;

INSERT INTO product_discovery_profiles(product_id, gemstone_type_code, product_type_code, created_at, updated_at)
SELECT id, gemstone, product_type, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM sample_products
ON CONFLICT (product_id) DO UPDATE SET gemstone_type_code=EXCLUDED.gemstone_type_code, product_type_code=EXCLUDED.product_type_code, updated_at=CURRENT_TIMESTAMP;
DELETE FROM product_discovery_attributes WHERE product_id IN (SELECT id FROM sample_products);
INSERT INTO product_discovery_attributes(product_id, attribute_key, value_code)
SELECT id, 'GRADE', grade FROM sample_products WHERE grade IS NOT NULL
UNION ALL SELECT id, 'COLOR', color FROM sample_products WHERE color IS NOT NULL
UNION ALL SELECT id, 'ORIGIN', origin FROM sample_products WHERE origin IS NOT NULL
UNION ALL SELECT id, 'TREATMENT', treatment FROM sample_products WHERE treatment IS NOT NULL;

INSERT INTO inventory_items(product_id, quantity, sold_quantity, enabled)
SELECT id, 5, 0, TRUE FROM sample_products
ON CONFLICT (product_id) DO UPDATE SET quantity=GREATEST(inventory_items.quantity, 5), enabled=TRUE;

INSERT INTO product_certificates(id, product_id, laboratory, report_number, issue_date, verification_url, verification_reference, reported_snapshot, publicly_visible, created_at, updated_at)
SELECT ('00000000-0000-4000-8000-' || lpad((row_number() over (ORDER BY id) + 300)::text, 12, '0'))::uuid, id, 'LDYN DEMO LAB', 'LDYN-DEMO-CERT-' || lpad((row_number() over (ORDER BY id))::text, 3, '0'), CURRENT_DATE, NULL, 'LOCAL-DEMO-NOT-INDEPENDENTLY-VERIFIED', jsonb_build_object('additionalAttributes', jsonb_build_object('source','LOCAL_DEMO','verificationStatus','NOT_INDEPENDENTLY_VERIFIED')), TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM sample_products
ON CONFLICT (id) DO UPDATE SET product_id=EXCLUDED.product_id, laboratory=EXCLUDED.laboratory, report_number=EXCLUDED.report_number, issue_date=EXCLUDED.issue_date, verification_reference=EXCLUDED.verification_reference, reported_snapshot=EXCLUDED.reported_snapshot, publicly_visible=TRUE, updated_at=CURRENT_TIMESTAMP;

COMMIT;
