-- Additive customer discovery taxonomy. V5 gemology and V7 search contracts stay intact.
CREATE TABLE product_discovery_profiles (
    product_id UUID PRIMARY KEY REFERENCES products(id),
    gemstone_type_code VARCHAR(32),
    product_type_code VARCHAR(32),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_discovery_gemstone_type CHECK (gemstone_type_code IS NULL OR gemstone_type_code = upper(trim(gemstone_type_code))),
    CONSTRAINT ck_discovery_product_type CHECK (product_type_code IS NULL OR product_type_code = upper(trim(product_type_code)))
);

CREATE TABLE product_discovery_attributes (
    product_id UUID NOT NULL REFERENCES product_discovery_profiles(product_id) ON DELETE CASCADE,
    attribute_key VARCHAR(16) NOT NULL,
    value_code VARCHAR(48) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (product_id, attribute_key, value_code),
    CONSTRAINT ck_discovery_attribute_key CHECK (attribute_key IN ('GRADE','COLOR','ORIGIN','TREATMENT')),
    CONSTRAINT ck_discovery_attribute_value CHECK (length(trim(value_code)) > 0 AND value_code = upper(trim(value_code)))
);

CREATE INDEX ix_discovery_profiles_type ON product_discovery_profiles(gemstone_type_code, product_id);
CREATE INDEX ix_discovery_profiles_product_type ON product_discovery_profiles(product_type_code, product_id);
CREATE INDEX ix_discovery_attributes_key_value ON product_discovery_attributes(attribute_key, value_code, product_id);
CREATE INDEX ix_discovery_attributes_product_key ON product_discovery_attributes(product_id, attribute_key);

-- Only exact, unambiguous legacy values are copied. Unknown values remain in V5 untouched.
INSERT INTO product_discovery_profiles(product_id, gemstone_type_code, product_type_code)
SELECT g.product_id,
       upper(trim(g.species)),
       CASE j.jewelry_type
           WHEN 'BANGLE' THEN 'BANGLE'
           WHEN 'BEAD_BRACELET' THEN 'BEAD_BRACELET'
           WHEN 'RING' THEN 'RING'
           WHEN 'NECKLACE' THEN 'NECKLACE'
           WHEN 'OTHER' THEN 'OTHER'
           ELSE NULL
       END
FROM gemological_profiles g
LEFT JOIN jewelry_attributes j ON j.product_id = g.product_id
WHERE lower(trim(g.species)) IN ('jadeite','nephrite','ruby','sapphire','agate','chalcedony','emerald','aquamarine','quartz','amethyst','citrine','tourmaline','spinel','topaz','peridot','garnet','opal','zircon')
ON CONFLICT (product_id) DO UPDATE SET product_type_code = COALESCE(EXCLUDED.product_type_code, product_discovery_profiles.product_type_code);

INSERT INTO product_discovery_profiles(product_id, product_type_code)
SELECT j.product_id,
       CASE j.jewelry_type WHEN 'BANGLE' THEN 'BANGLE' WHEN 'BEAD_BRACELET' THEN 'BEAD_BRACELET'
            WHEN 'RING' THEN 'RING' WHEN 'NECKLACE' THEN 'NECKLACE' WHEN 'OTHER' THEN 'OTHER' END
FROM jewelry_attributes j
WHERE j.jewelry_type IN ('BANGLE','BEAD_BRACELET','RING','NECKLACE','OTHER')
ON CONFLICT (product_id) DO UPDATE SET product_type_code = COALESCE(product_discovery_profiles.product_type_code, EXCLUDED.product_type_code);

INSERT INTO product_discovery_attributes(product_id, attribute_key, value_code)
SELECT product_id, 'TREATMENT', CASE jade_treatment_classification WHEN 'B+C' THEN 'B_PLUS_C' ELSE jade_treatment_classification END
FROM gemological_profiles
WHERE jade_treatment_classification IN ('A','B','C','B+C')
ON CONFLICT DO NOTHING;

INSERT INTO product_discovery_attributes(product_id, attribute_key, value_code)
SELECT product_id, 'COLOR', upper(primary_color)
FROM gemological_profiles
WHERE lower(trim(primary_color)) IN ('green','lavender','violet','white','black','blue','yellow','red','brown','gray','grey','pink','orange')
  AND EXISTS (SELECT 1 FROM product_discovery_profiles p WHERE p.product_id = gemological_profiles.product_id)
ON CONFLICT DO NOTHING;

INSERT INTO product_discovery_attributes(product_id, attribute_key, value_code)
SELECT product_id, 'ORIGIN', upper(trim(origin))
FROM gemological_profiles
WHERE upper(trim(origin)) IN ('MYANMAR','GUATEMALA','MOZAMBIQUE','SRI_LANKA','VIETNAM','THAILAND','CHINA','CANADA','NEW_ZEALAND','BRAZIL','URUGUAY')
  AND EXISTS (SELECT 1 FROM product_discovery_profiles p WHERE p.product_id = gemological_profiles.product_id)
ON CONFLICT DO NOTHING;
