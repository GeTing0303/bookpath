package cn.bookpath.shop.mapper;

import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface CatalogMapper {
    String COLUMNS = "b.id,b.category_id,b.title,b.author,b.publisher,b.summary,b.cover,b.active,b.featured," +
        "(SELECT MIN(s.price) FROM sku s WHERE s.book_id=b.id AND s.active=1) AS from_price ";
    String FILTER = """
        FROM book b JOIN category c ON c.id=b.category_id WHERE b.deleted=0
        <if test="!admin">AND b.active=1</if>
        <if test="featured">AND b.featured=1</if>
        <if test="category != null">AND (c.id=#{category} OR c.parent_id=#{category})</if>
        <if test="term != null">AND (b.title LIKE #{term} ESCAPE '!' OR b.author LIKE #{term} ESCAPE '!' OR b.publisher LIKE #{term} ESCAPE '!')</if>
        """;
    @Select("<script>SELECT " + COLUMNS + FILTER + " ORDER BY b.id DESC LIMIT #{size} OFFSET #{offset}</script>")
    List<Book> list(boolean admin, boolean featured, Long category, String term, int size, int offset);
    @Select("<script>SELECT COUNT(*) " + FILTER + "</script>")
    long count(boolean admin, boolean featured, Long category, String term);
    @Select("<script>SELECT " + COLUMNS + " FROM book b WHERE b.id=#{id} AND b.deleted=0 <if test='!admin'>AND b.active=1</if></script>")
    Book book(long id, boolean admin);
    @Select("SELECT id FROM book WHERE id=#{id} AND active=1 AND deleted=0 FOR SHARE") Long lockPublished(long id);
    @Select("SELECT id FROM book WHERE id=#{id} AND deleted=0 FOR UPDATE") Long lockAdmin(long id);
    @Select("SELECT id,parent_id,name FROM category ORDER BY id") List<Category> categories();
    @Select("SELECT COUNT(*) FROM category WHERE id=#{id}") int categoryExists(long id);
    @Select("<script>SELECT id,book_id,label,price,stock,active FROM sku WHERE book_id=#{id} <if test='!admin'>AND active=1</if> ORDER BY id</script>")
    List<Sku> variants(long id, boolean admin);
    @Select("SELECT id,book_id,label,price,stock,active FROM sku WHERE id=#{id}") Sku sku(long id);
    @Select("SELECT id,book_id,label,price,stock,active FROM sku WHERE id=#{id} FOR UPDATE") Sku lockSku(long id);
    @Insert("""
        INSERT INTO book(category_id,title,author,publisher,summary,cover,active,featured)
        VALUES(#{d.categoryId},#{d.title},#{d.author},#{d.publisher},#{d.summary},#{d.cover},#{d.active},#{d.featured})
        """) int insertBook(@Param("d") Inputs.BookInput d);
    @Select("SELECT LAST_INSERT_ID()") long lastId();
    @Update("""
        UPDATE book SET category_id=#{d.categoryId},title=#{d.title},author=#{d.author},publisher=#{d.publisher},
        summary=#{d.summary},cover=#{d.cover},active=#{d.active},featured=#{d.featured} WHERE id=#{id} AND deleted=0
        """) int editBook(long id, Inputs.BookInput d);
    @Insert("INSERT INTO sku(book_id,label,price,stock,active) VALUES(#{id},#{d.label},#{d.price},#{d.stock},#{d.active})")
    int addSku(long id, Inputs.VariantInput d);
    @Update("UPDATE sku SET label=#{d.label},price=#{d.price},stock=#{d.stock},active=#{d.active} WHERE id=#{d.id} AND book_id=#{id}")
    int editSku(long id, Inputs.VariantInput d);
    @Update("UPDATE sku SET active=0 WHERE id=#{id}") int hideSku(long id);
    @Update("UPDATE book SET active=#{active} WHERE id=#{id} AND deleted=0") int availability(long id, boolean active);
    @Update("UPDATE book SET active=0,deleted=1 WHERE id=#{id} AND deleted=0") int delete(long id);
    @Update("UPDATE sku SET stock=stock-#{quantity} WHERE id=#{id} AND active=1 AND stock>=#{quantity}")
    int reserve(long id, int quantity);
    @Update("UPDATE sku SET stock=stock+#{quantity} WHERE id=#{id}") int restore(long id, int quantity);
}
