package cn.bookpath.shop.service;

import cn.bookpath.shop.common.Result.Page;
import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.mapper.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
public class OrderService {
    private final OrderMapper mapper;
    private final CatalogMapper catalog;
    private final AccountMapper accounts;
    private final CatalogCache cache;
    private final Clock clock;
    private final int expiry;
    public OrderService(OrderMapper mapper, CatalogMapper catalog, AccountMapper accounts, CatalogCache cache,
                        Clock clock, @Value("${shop.order-expiry-minutes}") int expiry) {
        this.mapper = mapper; this.catalog = catalog; this.accounts = accounts; this.cache = cache;
        this.clock = clock; this.expiry = expiry;
        if (expiry < 1) throw new IllegalArgumentException("ORDER_EXPIRY_MINUTES must be positive");
    }
    @Transactional public OrderDetail place(long uid, long addressId) {
        accounts.lock(uid);
        Address address = accounts.address(uid, addressId);
        if (address == null) throw ShopException.missing("收货地址");
        List<CartLine> selected = mapper.selected(uid);
        if (selected.isEmpty()) throw ShopException.bad("请先选择购物车商品");
        var bookIds = selected.stream().map(CartLine::bookId).collect(Collectors.toCollection(TreeSet::new));
        for (long id : bookIds) {
            if (catalog.lockPublished(id) == null) throw stockError();
        }
        var snapshots = new java.util.ArrayList<OrderLine>();
        BigDecimal total = BigDecimal.ZERO;
        // The SELECT FOR UPDATE and subsequent UPDATE are ordered by SKU id for all checkouts.
        for (CartLine line : selected) {
            Sku sku = catalog.lockSku(line.skuId());
            if (sku == null || !sku.active() || catalog.reserve(sku.id(), line.quantity()) != 1) throw stockError();
            total = total.add(sku.price().multiply(BigDecimal.valueOf(line.quantity())));
            snapshots.add(new OrderLine(0, 0, sku.id(), line.title(), sku.label(), sku.price(), line.quantity()));
        }
        mapper.create(uid, "BP" + UUID.randomUUID().toString().replace("-", ""), total, address,
            clock.instant().plus(expiry, ChronoUnit.MINUTES));
        long orderId = mapper.lastId();
        for (OrderLine line : snapshots) mapper.addLine(orderId, line.skuId(), line.title(), line.label(), line.price(), line.quantity());
        mapper.removeSelected(uid);
        cache.invalidateAfterCommit();
        return detail(uid, orderId);
    }
    public OrderDetail detail(Long uid, long id) {
        Order order = requireOrder(uid, mapper.get(id));
        return new OrderDetail(order, mapper.lines(id));
    }
    public Page<Order> list(Long uid, Status status, int page, int size) {
        if (page < 1 || page > 100000 || size < 1 || size > 50) throw ShopException.bad("分页参数超出范围");
        return new Page<>(mapper.list(uid, status, size, (page - 1) * size), mapper.count(uid, status), page, size);
    }
    @Transactional public OrderDetail move(Long uid, long id, Status target) {
        Order order = requireOrder(uid, mapper.lock(id));
        Instant now = clock.instant();
        Status source = switch (target) {
            case PAID, CANCELLED -> Status.PENDING;
            case SHIPPED -> Status.PAID;
            case COMPLETED -> Status.SHIPPED;
            default -> throw stateError();
        };
        if (order.status() != source || (target == Status.PAID && !now.isBefore(order.expiresAt()))) throw stateError();
        transition(order, target, now);
        return detail(uid, id);
    }
    @Transactional public boolean expire(long id) {
        Order order = mapper.lock(id);
        Instant now = clock.instant();
        if (order == null || order.status() != Status.PENDING || now.isBefore(order.expiresAt())) return false;
        transition(order, Status.CANCELLED, now);
        return true;
    }
    private void transition(Order order, Status target, Instant at) {
        if (mapper.transition(order.id(), order.status(), target, at) != 1) throw stateError();
        if (target == Status.CANCELLED) {
            for (OrderLine line : mapper.lines(order.id())) catalog.restore(line.skuId(), line.quantity());
            cache.invalidateAfterCommit();
        }
    }
    public Dashboard dashboard() {
        Instant today = clock.instant().truncatedTo(ChronoUnit.DAYS);
        Instant since = today.minus(6, ChronoUnit.DAYS);
        Map<String, Daily> counts = mapper.orderCounts(since).stream().collect(Collectors.toMap(Daily::day, Function.identity()));
        Map<String, Daily> sales = mapper.paidSales(since).stream().collect(Collectors.toMap(Daily::day, Function.identity()));
        var daily = IntStream.range(0, 7).mapToObj(i -> since.plus(i, ChronoUnit.DAYS).toString().substring(0, 10))
            .map(day -> new Daily(day, counts.containsKey(day) ? counts.get(day).orders() : 0,
                sales.containsKey(day) ? sales.get(day).sales() : BigDecimal.ZERO)).toList();
        return new Dashboard(daily, mapper.ranking(since));
    }
    public List<Long> due() { return mapper.expired(clock.instant()); }
    private Order requireOrder(Long uid, Order order) {
        if (order == null || (uid != null && order.userId() != uid.longValue())) throw ShopException.missing("订单");
        return order;
    }
    private ShopException stockError() { return ShopException.conflict(40902, "商品已下架或库存不足，请检查购物车"); }
    private ShopException stateError() { return ShopException.conflict(40903, "当前状态或付款时限不允许此操作"); }
}
