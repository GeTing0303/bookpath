package cn.bookpath.shop.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class Models {
    private Models() {}
    public enum Role { USER, OPERATOR, ADMIN }
    public enum Status { PENDING, PAID, SHIPPED, COMPLETED, CANCELLED }
    public record Account(long id, String username, String passwordHash, String nickname, String phone, Role role) {
        public Profile profile() { return new Profile(id, username, nickname, phone, role); }
    }
    public record Profile(long id, String username, String nickname, String phone, Role role) {}
    public record Category(long id, Long parentId, String name) {}
    public record Book(long id, long categoryId, String title, String author, String publisher,
                       String summary, String cover, boolean active, boolean featured, BigDecimal fromPrice) {}
    public record Sku(long id, long bookId, String label, BigDecimal price, int stock, boolean active) {}
    public record BookDetail(Book book, List<Sku> variants) {}
    public record CartLine(long id, long skuId, long bookId, String title, String label, String cover,
                           BigDecimal price, int stock, int quantity, boolean selected, boolean available) {}
    public record Address(long id, String recipient, String phone, String detail, boolean isDefault) {}
    public record Order(long id, long userId, String orderNo, Status status, BigDecimal total,
                        String recipient, String phone, String address, Instant createdAt, Instant expiresAt,
                        Instant paidAt, Instant shippedAt, Instant completedAt, Instant cancelledAt) {}
    public record OrderLine(long id, long orderId, long skuId, String title, String label,
                            BigDecimal price, int quantity) {}
    public record OrderDetail(Order order, List<OrderLine> lines) {}
    public record Daily(String day, long orders, BigDecimal sales) {}
    public record Ranking(String title, long units) {}
    public record Dashboard(List<Daily> daily, List<Ranking> ranking) {}
}
