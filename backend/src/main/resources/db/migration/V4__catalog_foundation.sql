-- Additive catalog foundation. Existing identity and RBAC data remain untouched.
CREATE TABLE products (
    id UUID PRIMARY KEY,
    sku VARCHAR(64) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    selling_price_vnd NUMERIC(15, 0) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT uk_products_slug UNIQUE (slug),
    CONSTRAINT ck_products_sku CHECK (length(trim(sku)) > 0 AND sku = trim(sku)),
    CONSTRAINT ck_products_slug CHECK (length(trim(slug)) > 0 AND slug = lower(trim(slug))),
    CONSTRAINT ck_products_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_products_price CHECK (selling_price_vnd > 0)
);
CREATE INDEX ix_products_status_created ON products(status, created_at DESC, id);

CREATE TABLE product_translations (
    product_id UUID NOT NULL REFERENCES products(id),
    locale VARCHAR(2) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(10000) NOT NULL DEFAULT '',
    seo_title VARCHAR(200) NOT NULL DEFAULT '',
    seo_description VARCHAR(500) NOT NULL DEFAULT '',
    PRIMARY KEY (product_id, locale),
    CONSTRAINT ck_product_translations_locale CHECK (locale IN ('vi', 'en')),
    CONSTRAINT ck_product_translations_name CHECK (length(trim(name)) > 0)
);

CREATE TABLE categories (
    id UUID PRIMARY KEY,
    slug VARCHAR(160) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_categories_slug UNIQUE (slug),
    CONSTRAINT ck_categories_slug CHECK (length(trim(slug)) > 0 AND slug = lower(trim(slug)))
);
CREATE TABLE category_translations (
    category_id UUID NOT NULL REFERENCES categories(id),
    locale VARCHAR(2) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    PRIMARY KEY (category_id, locale),
    CONSTRAINT ck_category_translations_locale CHECK (locale IN ('vi', 'en')),
    CONSTRAINT ck_category_translations_name CHECK (length(trim(name)) > 0)
);
CREATE TABLE collections (
    id UUID PRIMARY KEY,
    slug VARCHAR(160) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_collections_slug UNIQUE (slug),
    CONSTRAINT ck_collections_slug CHECK (length(trim(slug)) > 0 AND slug = lower(trim(slug)))
);
CREATE TABLE collection_translations (
    collection_id UUID NOT NULL REFERENCES collections(id),
    locale VARCHAR(2) NOT NULL,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    PRIMARY KEY (collection_id, locale),
    CONSTRAINT ck_collection_translations_locale CHECK (locale IN ('vi', 'en')),
    CONSTRAINT ck_collection_translations_name CHECK (length(trim(name)) > 0)
);
CREATE TABLE product_categories (
    product_id UUID NOT NULL REFERENCES products(id),
    category_id UUID NOT NULL REFERENCES categories(id),
    PRIMARY KEY (product_id, category_id)
);
CREATE TABLE product_collections (
    product_id UUID NOT NULL REFERENCES products(id),
    collection_id UUID NOT NULL REFERENCES collections(id),
    PRIMARY KEY (product_id, collection_id)
);
