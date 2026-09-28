package com.ldyn.content.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class KnowledgeRepository {
    public record Article(UUID id, String slug, String status, String locale, String title, String excerpt, String body, String seoTitle, String seoDescription, String imageUrl, Instant publishedAt) {}
    private final JdbcTemplate jdbc;
    public KnowledgeRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public List<Article> publicArticles(String locale) { return jdbc.query("SELECT a.id,a.slug,a.status,t.locale,t.title,t.excerpt,t.body,t.seo_title,t.seo_description,a.seo_image_url,a.published_at FROM knowledge_articles a JOIN knowledge_article_translations t ON t.article_id=a.id AND t.locale=? WHERE a.status='PUBLISHED' ORDER BY a.published_at DESC,a.id", this::map, locale); }
    public Article publicArticle(String slug, String locale) { return jdbc.queryForObject("SELECT a.id,a.slug,a.status,t.locale,t.title,t.excerpt,t.body,t.seo_title,t.seo_description,a.seo_image_url,a.published_at FROM knowledge_articles a JOIN knowledge_article_translations t ON t.article_id=a.id AND t.locale=? WHERE a.slug=? AND a.status='PUBLISHED'", this::map, locale, slug); }
    public Article insert(UUID id, String slug, UUID creator, String status, String image, String locale, String title, String excerpt, String body, String seoTitle, String seoDescription, Instant now) { jdbc.update("INSERT INTO knowledge_articles(id,slug,status,seo_image_url,created_by,created_at,updated_at,published_at) VALUES(?,?,?,?,?,?,?,?)", id,slug,status,image,creator,ts(now),ts(now),"PUBLISHED".equals(status)?ts(now):null); jdbc.update("INSERT INTO knowledge_article_translations(article_id,locale,title,excerpt,body,seo_title,seo_description) VALUES(?,?,?,?,?,?,?)",id,locale,title,excerpt,body,seoTitle,seoDescription); return admin(id,locale); }
    public void publish(UUID id) { jdbc.update("UPDATE knowledge_articles SET status='PUBLISHED',published_at=clock_timestamp(),updated_at=clock_timestamp() WHERE id=?",id); }
    public Article admin(UUID id,String locale) { return jdbc.queryForObject("SELECT a.id,a.slug,a.status,t.locale,t.title,t.excerpt,t.body,t.seo_title,t.seo_description,a.seo_image_url,a.published_at FROM knowledge_articles a JOIN knowledge_article_translations t ON t.article_id=a.id AND t.locale=? WHERE a.id=?",this::map,locale,id); }
    public List<Article> adminList(String locale) { return jdbc.query("SELECT a.id,a.slug,a.status,t.locale,t.title,t.excerpt,t.body,t.seo_title,t.seo_description,a.seo_image_url,a.published_at FROM knowledge_articles a JOIN knowledge_article_translations t ON t.article_id=a.id AND t.locale=? ORDER BY a.updated_at DESC,a.id",this::map,locale); }
    private Article map(java.sql.ResultSet r,int n)throws java.sql.SQLException{return new Article(r.getObject(1,UUID.class),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8),r.getString(9),r.getString(10),r.getTimestamp(11)==null?null:r.getTimestamp(11).toInstant());}
    private static Timestamp ts(Instant i){return Timestamp.from(i);}
}
