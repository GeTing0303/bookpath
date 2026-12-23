package cn.bookpath.shop.service;

import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.CartLine;
import cn.bookpath.shop.entity.Models.Sku;
import cn.bookpath.shop.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CartService {
    private final OrderMapper cart;
    private final CatalogMapper catalog;
    private final AccountMapper accounts;
    public CartService(OrderMapper cart, CatalogMapper catalog, AccountMapper accounts) {
        this.cart = cart; this.catalog = catalog; this.accounts = accounts;
    }
    public List<CartLine> list(long uid) { return cart.cart(uid); }
    @Transactional public List<CartLine> add(long uid, Inputs.AddCart input) {
        accounts.lock(uid);
        Sku sku = catalog.sku(input.skuId());
        if (sku == null || !sku.active() || catalog.book(sku.bookId(), false) == null) throw ShopException.missing("在售规格");
        CartLine previous = cart.bySku(uid, sku.id());
        int wanted = input.quantity() + (previous == null ? 0 : previous.quantity());
        requireStock(wanted, sku.stock());
        if (previous == null) cart.add(uid, sku.id(), wanted);
        else cart.edit(uid, previous.id(), wanted, true);
        return list(uid);
    }
    @Transactional public List<CartLine> edit(long uid, long id, Inputs.UpdateCart input) {
        accounts.lock(uid);
        CartLine previous = cart.line(uid, id);
        if (previous == null) throw ShopException.missing("购物车商品");
        int qty = input.quantity() == null ? previous.quantity() : input.quantity();
        boolean selected = input.selected() == null ? previous.selected() : input.selected();
        if (selected || input.quantity() != null) {
            if (!previous.available()) throw ShopException.missing("在售规格");
            requireStock(qty, previous.stock());
        }
        cart.edit(uid, id, qty, selected);
        return list(uid);
    }
    @Transactional public List<CartLine> select(long uid, boolean selected) {
        accounts.lock(uid);
        cart.selectAll(uid, selected);
        return list(uid);
    }
    @Transactional public List<CartLine> remove(long uid, long id) {
        accounts.lock(uid);
        if (cart.remove(uid, id) == 0) throw ShopException.missing("购物车商品");
        return list(uid);
    }
    private void requireStock(int wanted, int stock) {
        if (wanted < 1 || wanted > 99) throw ShopException.bad("单个规格最多购买 99 册");
        if (wanted > stock) throw ShopException.conflict(40902, "库存不足，请调整数量");
    }
}
