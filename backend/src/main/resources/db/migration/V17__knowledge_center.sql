CREATE TABLE knowledge_articles (
    id UUID PRIMARY KEY,
    slug VARCHAR(160) NOT NULL UNIQUE,
    status VARCHAR(16) NOT NULL CHECK (status IN ('DRAFT','PUBLISHED')),
    seo_image_url VARCHAR(1024),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE TABLE knowledge_article_translations (
    article_id UUID NOT NULL REFERENCES knowledge_articles(id) ON DELETE CASCADE,
    locale VARCHAR(2) NOT NULL CHECK (locale IN ('vi','en')),
    title VARCHAR(240) NOT NULL,
    excerpt VARCHAR(600) NOT NULL,
    body TEXT NOT NULL,
    seo_title VARCHAR(240),
    seo_description VARCHAR(600),
    PRIMARY KEY(article_id, locale)
);
CREATE INDEX ix_knowledge_public ON knowledge_articles(status, published_at DESC, id);
