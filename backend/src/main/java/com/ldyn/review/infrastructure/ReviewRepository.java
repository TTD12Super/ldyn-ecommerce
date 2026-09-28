package com.ldyn.review.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReviewRepository {
    public record Review(UUID id, UUID productId, UUID customerId, UUID orderId, int rating, String title, String body, String status, Instant createdAt) { }
    public record Question(UUID id, UUID productId, UUID customerId, String body, String status, Instant createdAt, List<Answer> answers) { }
    public record Answer(UUID id, UUID questionId, UUID staffId, String body, String status, Instant createdAt) { }
    private final JdbcTemplate jdbc;
    public ReviewRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public Optional<UUID> product(String slug) { return jdbc.queryForList("SELECT id FROM products WHERE slug=? AND status='PUBLISHED'", UUID.class, slug).stream().findFirst(); }
    public boolean eligible(UUID customer, UUID product, UUID order) { return jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM orders o JOIN order_items i ON i.order_id=o.id WHERE o.id=? AND o.customer_id=? AND o.status IN ('CONFIRMED','PREPARING','READY_TO_SHIP','COMPLETED') AND i.product_id=?)", Boolean.class, order, customer, product); }
    public boolean validMedia(UUID object, UUID product) { return jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM stored_objects WHERE id=? AND product_id=? AND state='READY' AND purpose IN ('PRODUCT_IMAGE','PRODUCT_ZOOM','PRODUCT_VIDEO'))", Boolean.class, object, product); }
    public Review insertReview(UUID id, UUID product, UUID customer, UUID order, int rating, String title, String body, UUID media, Instant now) { jdbc.update("INSERT INTO product_reviews(id,product_id,customer_id,order_id,rating,title,body,media_object_id,status,created_at,updated_at) VALUES(?,?,?,?,?,?,?,?,'PENDING',?,?)", id,product,customer,order,rating,title,body,media,ts(now),ts(now)); return jdbc.queryForObject("SELECT id,product_id,customer_id,order_id,rating,title,body,status,created_at FROM product_reviews WHERE id=?", this::review, id); }
    public Question insertQuestion(UUID id, UUID product, UUID customer, String body, Instant now) { jdbc.update("INSERT INTO product_questions(id,product_id,customer_id,body,status,created_at,updated_at) VALUES(?,?,?,?,'PENDING',?,?)",id,product,customer,body,ts(now),ts(now)); return questionsBy("WHERE q.id=?",id).getFirst(); }
    public List<Review> reviews(String slug) { return jdbc.query("SELECT r.id,r.product_id,r.customer_id,r.order_id,r.rating,r.title,r.body,r.status,r.created_at FROM product_reviews r JOIN products p ON p.id=r.product_id WHERE p.slug=? AND p.status='PUBLISHED' AND r.status='PUBLISHED' ORDER BY r.created_at DESC,r.id", this::review, slug); }
    public List<Question> questions(String slug) { return questionsBy("JOIN products p ON p.id=q.product_id WHERE p.slug=? AND p.status='PUBLISHED' AND q.status='PUBLISHED' ORDER BY q.created_at DESC,q.id",slug); }
    public List<Review> adminReviews() { return jdbc.query("SELECT id,product_id,customer_id,order_id,rating,title,body,status,created_at FROM product_reviews ORDER BY created_at DESC",this::review); }
    public List<Question> adminQuestions() { return questionsBy("ORDER BY q.created_at DESC,q.id"); }
    public void moderateReview(UUID id,String status){ jdbc.update("UPDATE product_reviews SET status=?,updated_at=clock_timestamp() WHERE id=?",status,id); }
    public void moderateQuestion(UUID id,String status){ jdbc.update("UPDATE product_questions SET status=?,updated_at=clock_timestamp() WHERE id=?",status,id); }
    public void answer(UUID id,UUID question,UUID staff,String body,Instant now){jdbc.update("INSERT INTO product_answers(id,question_id,staff_id,body,status,created_at,updated_at) VALUES(?,?,?,?,'PUBLISHED',?,?)",id,question,staff,body,ts(now),ts(now));}
    private List<Question> questionsBy(String suffix,Object...args){return jdbc.query("SELECT q.id,q.product_id,q.customer_id,q.body,q.status,q.created_at FROM product_questions q "+suffix,(rs,row)->new Question(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getObject(3,UUID.class),rs.getString(4),rs.getString(5),rs.getTimestamp(6).toInstant(),jdbc.query("SELECT id,question_id,staff_id,body,status,created_at FROM product_answers WHERE question_id=? AND status='PUBLISHED' ORDER BY created_at,id",(a,n)->new Answer(a.getObject(1,UUID.class),a.getObject(2,UUID.class),a.getObject(3,UUID.class),a.getString(4),a.getString(5),a.getTimestamp(6).toInstant()),rs.getObject(1,UUID.class))),args);}
    private Review review(java.sql.ResultSet rs,int row)throws java.sql.SQLException{return new Review(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getObject(3,UUID.class),rs.getObject(4,UUID.class),rs.getInt(5),rs.getString(6),rs.getString(7),rs.getString(8),rs.getTimestamp(9).toInstant());}
    private static Timestamp ts(Instant value){return Timestamp.from(value);}
}
