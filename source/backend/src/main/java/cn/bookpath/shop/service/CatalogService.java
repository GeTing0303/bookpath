package cn.bookpath.shop.service;

import cn.bookpath.shop.common.Result.Page;
import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.mapper.CatalogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CatalogService {
    private final CatalogMapper mapper;
    private final CatalogCache cache;
    public CatalogService(CatalogMapper mapper, CatalogCache cache) { this.mapper = mapper; this.cache = cache; }
    public List<Category> categories() { return mapper.categories(); }
    public Page<Book> list(boolean admin, boolean featured, Long category, String query, int page, int size) {
        if (page < 1 || page > 100000 || size < 1 || size > 50) throw ShopException.bad("分页参数超出范围");
        String term = query == null || query.isBlank() ? null : "%" + query.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        if (term != null && term.length() > 202) throw ShopException.bad("搜索词过长");
        return new Page<>(mapper.list(admin, featured, category, term, size, (page - 1) * size),
            mapper.count(admin, featured, category, term), page, size);
    }
    public BookDetail detail(long id, boolean admin) {
        return admin ? fetch(id, true) : cache.read(id, () -> fetch(id, false));
    }
    private BookDetail fetch(long id, boolean admin) {
        Book book = mapper.book(id, admin);
        if (book == null) throw ShopException.missing("图书");
        return new BookDetail(book, mapper.variants(id, admin));
    }
    @Transactional public BookDetail save(Long id, Inputs.BookInput input) {
        if (mapper.categoryExists(input.categoryId()) == 0) throw ShopException.bad("分类无效");
        if (input.active() && input.variants().stream().noneMatch(Inputs.VariantInput::active)) throw ShopException.bad("上架图书至少需要一个有效规格");
        Set<String> labels = new HashSet<>();
        Set<Long> retained = new HashSet<>();
        for (var sku : input.variants()) {
            if (!labels.add(sku.label().strip().toLowerCase(Locale.ROOT)) || (sku.id() != null && !retained.add(sku.id()))) {
                throw ShopException.bad("规格名称或编号重复");
            }
        }
        long key;
        if (id == null) {
            if (!retained.isEmpty()) throw ShopException.bad("新图书不能使用已有规格编号");
            mapper.insertBook(input);
            key = mapper.lastId();
        } else {
            if (mapper.lockAdmin(id) == null) throw ShopException.missing("图书");
            key = id;
            var previous = mapper.variants(key, true);
            if (!previous.stream().map(Sku::id).collect(java.util.stream.Collectors.toSet()).containsAll(retained)) {
                throw ShopException.bad("规格不属于该图书");
            }
            mapper.editBook(key, input);
            previous.stream().filter(s -> !retained.contains(s.id())).forEach(s -> mapper.hideSku(s.id()));
        }
        for (var sku : input.variants()) {
            if (sku.id() == null) mapper.addSku(key, sku);
            else mapper.editSku(key, sku);
        }
        cache.invalidateAfterCommit();
        return fetch(key, true);
    }
    @Transactional public void availability(long id, boolean active) {
        if (mapper.lockAdmin(id) == null) throw ShopException.missing("图书");
        if (active && mapper.variants(id, false).isEmpty()) throw ShopException.bad("请先启用一个规格");
        mapper.availability(id, active);
        cache.invalidateAfterCommit();
    }
    @Transactional public void delete(long id) {
        if (mapper.delete(id) == 0) throw ShopException.missing("图书");
        cache.invalidateAfterCommit();
    }
}
