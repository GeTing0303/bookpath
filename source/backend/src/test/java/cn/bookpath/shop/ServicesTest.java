package cn.bookpath.shop;

import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.mapper.*;
import cn.bookpath.shop.security.Tokens;
import cn.bookpath.shop.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import static org.junit.jupiter.api.Assertions.*;

class ServicesTest {
    private final Fixture<AccountMapper> accounts = new Fixture<>(AccountMapper.class);
    private final Fixture<CatalogMapper> catalog = new Fixture<>(CatalogMapper.class);
    private final Fixture<OrderMapper> mapper = new Fixture<>(OrderMapper.class);
    private final CacheProbe cache = new CacheProbe();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final Tokens tokens = new Tokens("");
    private final Instant now = Instant.parse("2026-01-01T12:00:00Z");
    private AccountService user;
    private CartService cart;
    private CatalogService books;
    private OrderService orders;
    private final BigDecimal price = new BigDecimal("39.90");

    @BeforeEach void setUp() {
        user = new AccountService(accounts.proxy, tokens, encoder);
        cart = new CartService(mapper.proxy, catalog.proxy, accounts.proxy);
        books = new CatalogService(catalog.proxy, cache);
        orders = new OrderService(mapper.proxy, catalog.proxy, accounts.proxy, cache, Clock.fixed(now, ZoneOffset.UTC), 15);
    }
    @Test void registerEncodesPasswordAndAssignsReader() {
        user.register(new Inputs.Register("testuser", "ReadBook123", "reader"));
        List<Object> insert = accounts.only("insert");
        assertEquals("testuser",insert.get(0));
        assertTrue(encoder.matches("ReadBook123",(String) insert.get(1)));
        assertEquals(Role.USER,insert.get(3));
    }
    @Test void registerMapsConcurrentUniqueConflict() {
        accounts.behavior.put("insert",a->{throw new DuplicateKeyException("duplicate");});
        assertEquals(40901,assertThrows(ShopException.class,()->user.register(new Inputs.Register("testuser","ReadBook123","reader"))).code);
    }
    @Test void loginIssuesTokenBoundToId() {
        accounts.result("byName",reader());
        var session=user.login(new Inputs.SignIn("reader","ReadBook123"));
        assertEquals(7,tokens.verify("Bearer "+session.token()));
        assertEquals(Role.USER,session.profile().role());
    }
    @Test void wrongPasswordReturnsAuthError() {
        accounts.result("byName",reader());
        assertEquals(40101,assertThrows(ShopException.class,()->user.login(new Inputs.SignIn("reader","wrong"))).code);
    }
    @Test void firstAddressIsDefault() {
        user.saveAddress(7,null,new Inputs.AddressInput("Reader","13800138000","Demo street",false));
        assertEquals(List.of(7L),accounts.only("lock"));
        assertEquals(true,accounts.only("addAddress").get(2));
    }
    @Test void listEscapesWildcardsAndKeepsPagination() {
        books.list(false,false,1L,"a%_!",2,4);
        assertEquals(List.of(false,false,1L,"%a!%!_!!%",4,4),catalog.only("list"));
        assertEquals(List.of(false,false,1L,"%a!%!_!!%"),catalog.only("count"));
    }
    @Test void cartRejectsQuantityAboveStock() {
        catalog.result("sku",new Sku(1,1,"平装",price,1,true));
        catalog.result("book",new Book(1,4,"book","a","p","sample","/covers/web.png",true,false,price));
        assertEquals(40902,assertThrows(ShopException.class,()->cart.add(7,new Inputs.AddCart(1,2))).code);
        assertFalse(mapper.calls.containsKey("add"));
    }
    @Test void checkoutRequiresOwnedAddress() {
        assertEquals(40400,assertThrows(ShopException.class,()->orders.place(7,42)).code);
        assertFalse(mapper.calls.containsKey("selected"));
    }
    @Test void checkoutRefusesFailedConditionalDeduction() {
        accounts.result("address",new Address(1,"Reader","13800138000","Demo street",true));
        mapper.result("selected",List.of(new CartLine(1,1,1,"book","flat","cover",price,2,1,true,true)));
        catalog.result("lockPublished",1L);
        catalog.result("lockSku",new Sku(1,1,"flat",price,0,true));
        assertEquals(40902,assertThrows(ShopException.class,()->orders.place(7,1)).code);
        assertFalse(mapper.calls.containsKey("create"));
    }
    @Test void paymentAtDeadlineIsRejected() {
        mapper.result("lock",order(Status.PENDING,now));
        assertEquals(40903,assertThrows(ShopException.class,()->orders.move(7L,1,Status.PAID)).code);
    }
    @Test void cancelRestoresStockAndInvalidatesCache() {
        mapper.result("lock",order(Status.PENDING,now));
        mapper.result("transition",1);
        mapper.result("lines",List.of(new OrderLine(1,1,2,"book","flat",price,3)));
        assertTrue(orders.expire(1));
        assertEquals(List.of(2L,3),catalog.only("restore"));
        assertEquals(1,cache.invalidations);
    }
    @Test void expiryDoesNotRestoreStockAgain() {
        mapper.result("lock",order(Status.CANCELLED,now));
        assertFalse(orders.expire(1));
        assertFalse(catalog.calls.containsKey("restore"));
    }
    @Test void orderOwnedByDifferentAccountIsHidden() {
        mapper.result("get",order(Status.PENDING,now));
        assertEquals(40400,assertThrows(ShopException.class,()->orders.detail(8L,1)).code);
    }
    @Test void paidOrderCannotSkipShipment() {
        mapper.result("lock",order(Status.PAID,now));
        assertThrows(ShopException.class,()->orders.move(7L,1,Status.COMPLETED));
        assertFalse(mapper.calls.containsKey("transition"));
    }
    private Account reader() { return new Account(7,"reader",encoder.encode("ReadBook123"),"Reader","",Role.USER); }
    private Order order(Status status, Instant expires) {
        return new Order(1,7,"BP-demo",status,price,"Reader","13800138000","Demo street",now.minusSeconds(20),expires,null,null,null,null);
    }
    private static final class CacheProbe extends CatalogCache {
        int invalidations;
        CacheProbe() { super(null,null,false,"test"); }
        @Override public void invalidateAfterCommit() { invalidations++; }
    }
    private static final class Fixture<T> {
        final Map<String,Function<List<Object>,Object>> behavior=new HashMap<>();
        final Map<String,List<List<Object>>> calls=new HashMap<>();
        final T proxy;
        Fixture(Class<T> type) {
            proxy=type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(obj,method,arguments)->{
                String name=method.getName();
                List<Object> args=arguments==null?List.of():Arrays.asList(arguments);
                calls.computeIfAbsent(name,key->new ArrayList<>()).add(args);
                if(behavior.containsKey(name)) return behavior.get(name).apply(args);
                Class<?> result=method.getReturnType();
                if(result==int.class) return 0;
                if(result==long.class) return 0L;
                if(result==List.class) return List.of();
                return null;
            }));
        }
        void result(String method,Object value) { behavior.put(method,ignored->value); }
        List<Object> only(String method) {
            List<List<Object>> matches=calls.getOrDefault(method,List.of());
            assertEquals(1,matches.size(),method);
            return matches.get(0);
        }
    }
}
