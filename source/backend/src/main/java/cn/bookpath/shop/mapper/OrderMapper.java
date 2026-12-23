package cn.bookpath.shop.mapper;

import cn.bookpath.shop.entity.Models.*;
import org.apache.ibatis.annotations.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Mapper
public interface OrderMapper {
    String CART = """
        SELECT ci.id,ci.sku_id,b.id AS book_id,b.title,s.label,b.cover,s.price,s.stock,ci.quantity,ci.selected,
        (s.active=1 AND b.active=1 AND b.deleted=0) AS available
        FROM cart_item ci JOIN sku s ON s.id=ci.sku_id JOIN book b ON b.id=s.book_id WHERE ci.user_id=#{uid}
        """;
    @Select(CART + " ORDER BY ci.id DESC") List<CartLine> cart(long uid);
    @Select(CART + " AND ci.selected=1 ORDER BY ci.sku_id") List<CartLine> selected(long uid);
    @Select(CART + " AND ci.id=#{id}") CartLine line(long uid, long id);
    @Select(CART + " AND ci.sku_id=#{sku}") CartLine bySku(long uid, long sku);
    @Insert("INSERT INTO cart_item(user_id,sku_id,quantity,selected) VALUES(#{uid},#{sku},#{qty},1)")
    int add(long uid, long sku, int qty);
    @Update("UPDATE cart_item SET quantity=#{qty},selected=#{chosen} WHERE user_id=#{uid} AND id=#{id}")
    int edit(long uid, long id, int qty, boolean chosen);
    @Update("""
        UPDATE cart_item ci JOIN sku s ON s.id=ci.sku_id JOIN book b ON b.id=s.book_id
        SET ci.selected=(#{chosen} AND s.active=1 AND b.active=1 AND b.deleted=0 AND s.stock>=ci.quantity)
        WHERE ci.user_id=#{uid}
        """) int selectAll(long uid, boolean chosen);
    @Delete("DELETE FROM cart_item WHERE user_id=#{uid} AND id=#{id}") int remove(long uid, long id);
    @Delete("DELETE FROM cart_item WHERE user_id=#{uid} AND selected=1") int removeSelected(long uid);
    @Insert("""
        INSERT INTO shop_order(user_id,order_no,status,total,recipient,phone,address,expires_at)
        VALUES(#{uid},#{number},'PENDING',#{total},#{a.recipient},#{a.phone},#{a.detail},#{deadline})
        """) int create(long uid, String number, BigDecimal total, Address a, Instant deadline);
    @Select("SELECT LAST_INSERT_ID()") long lastId();
    @Insert("INSERT INTO order_line(order_id,sku_id,title,label,price,quantity) VALUES(#{id},#{sku},#{title},#{label},#{price},#{quantity})")
    int addLine(long id, long sku, String title, String label, BigDecimal price, int quantity);
    @Select("SELECT * FROM shop_order WHERE id=#{id}") Order get(long id);
    @Select("SELECT * FROM shop_order WHERE id=#{id} FOR UPDATE") Order lock(long id);
    @Select("SELECT * FROM order_line WHERE order_id=#{id} ORDER BY sku_id") List<OrderLine> lines(long id);
    @Select("<script>SELECT * FROM shop_order WHERE 1=1 <if test='uid != null'>AND user_id=#{uid}</if> <if test='status != null'>AND status=#{status}</if> ORDER BY id DESC LIMIT #{size} OFFSET #{offset}</script>")
    List<Order> list(Long uid, Status status, int size, int offset);
    @Select("<script>SELECT COUNT(*) FROM shop_order WHERE 1=1 <if test='uid != null'>AND user_id=#{uid}</if> <if test='status != null'>AND status=#{status}</if></script>")
    long count(Long uid, Status status);
    @Select("SELECT id FROM shop_order WHERE status='PENDING' AND expires_at<=#{now} ORDER BY expires_at,id LIMIT 100")
    List<Long> expired(Instant now);
    @Update("""
        UPDATE shop_order SET status=#{target},
          paid_at=IF(#{target}='PAID',#{now},paid_at), shipped_at=IF(#{target}='SHIPPED',#{now},shipped_at),
          completed_at=IF(#{target}='COMPLETED',#{now},completed_at), cancelled_at=IF(#{target}='CANCELLED',#{now},cancelled_at)
        WHERE id=#{id} AND status=#{source}
        """) int transition(long id, Status source, Status target, Instant now);
    @Select("""
        SELECT DATE_FORMAT(created_at,'%Y-%m-%d') AS day,COUNT(*) AS orders,CAST(0 AS DECIMAL(14,2)) AS sales
        FROM shop_order WHERE created_at>=#{since} GROUP BY day ORDER BY day
        """) List<Daily> orderCounts(Instant since);
    @Select("""
        SELECT DATE_FORMAT(paid_at,'%Y-%m-%d') AS day,COUNT(*) AS orders,SUM(total) AS sales
        FROM shop_order WHERE paid_at>=#{since} GROUP BY day ORDER BY day
        """) List<Daily> paidSales(Instant since);
    @Select("""
        SELECT l.title,SUM(l.quantity) AS units FROM order_line l JOIN shop_order o ON o.id=l.order_id
        WHERE o.paid_at>=#{since} GROUP BY l.title ORDER BY units DESC,l.title LIMIT 8
        """) List<Ranking> ranking(Instant since);
}
