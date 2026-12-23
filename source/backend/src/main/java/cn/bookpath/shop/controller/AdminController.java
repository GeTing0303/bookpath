package cn.bookpath.shop.controller;

import cn.bookpath.shop.common.Result;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.security.Access;
import cn.bookpath.shop.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import static cn.bookpath.shop.entity.Models.Role.*;

@Access({ADMIN, OPERATOR}) @RestController @RequestMapping("/api/admin")
public class AdminController {
    private final CatalogService catalog;
    private final OrderService orders;
    private final CatalogCache cache;
    private final UploadService uploads;
    public AdminController(CatalogService catalog, OrderService orders, CatalogCache cache, UploadService uploads) {
        this.catalog = catalog; this.orders = orders; this.cache = cache; this.uploads = uploads;
    }
    @GetMapping("/goods") Result<Result.Page<Book>> list(@RequestParam(required=false) String q,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="8") int size) {
        return Result.ok(catalog.list(true,false,null,q,page,size));
    }
    @GetMapping("/goods/{id}") Result<BookDetail> detail(@PathVariable long id) { return Result.ok(catalog.detail(id,true)); }
    @Access(ADMIN) @PostMapping("/goods") Result<BookDetail> create(@Valid @RequestBody Inputs.BookInput input) { return Result.ok(catalog.save(null,input)); }
    @Access(ADMIN) @PutMapping("/goods/{id}") Result<BookDetail> edit(@PathVariable long id,@Valid @RequestBody Inputs.BookInput input) { return Result.ok(catalog.save(id,input)); }
    @Access(ADMIN) @DeleteMapping("/goods/{id}") Result<Void> remove(@PathVariable long id) { catalog.delete(id); return Result.ok(); }
    @PatchMapping("/goods/{id}/availability") Result<Void> availability(@PathVariable long id,@Valid @RequestBody Inputs.ChangeStatus input) { catalog.availability(id,input.active()); return Result.ok(); }
    @GetMapping("/dashboard") Result<Dashboard> dashboard() { return Result.ok(orders.dashboard()); }
    @Access(ADMIN) @GetMapping("/cache/stats") Result<CatalogCache.Stats> stats() { return Result.ok(cache.stats()); }
    @GetMapping("/orders") Result<Result.Page<Order>> orders(@RequestParam(required=false) Status status,
            @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="8") int size) {
        return Result.ok(orders.list(null,status,page,size));
    }
    @GetMapping("/orders/{id}") Result<OrderDetail> order(@PathVariable long id) { return Result.ok(orders.detail(null,id)); }
    @Access(ADMIN) @PostMapping("/orders/{id}/ship") Result<OrderDetail> ship(@PathVariable long id) { return Result.ok(orders.move(null,id,Status.SHIPPED)); }
    @Access(ADMIN) @PostMapping("/upload") Result<UploadService.Uploaded> upload(@RequestParam("file") MultipartFile file) throws IOException { return Result.ok(uploads.save(file)); }
}
