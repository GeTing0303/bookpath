package cn.bookpath.shop.controller;

import cn.bookpath.shop.common.Result;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.service.CatalogService;
import cn.bookpath.shop.service.UploadService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.List;

@RestController @RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    private final UploadService uploads;
    public CatalogController(CatalogService catalog, UploadService uploads) { this.catalog = catalog; this.uploads = uploads; }
    @GetMapping("/health") Result<String> health() { return Result.ok("up"); }
    @GetMapping("/categories") Result<List<Category>> categories() { return Result.ok(catalog.categories()); }
    @GetMapping("/goods") Result<Result.Page<Book>> list(@RequestParam(required=false) Long category,
            @RequestParam(required=false) String q, @RequestParam(defaultValue="false") boolean featured,
            @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="8") int size) {
        return Result.ok(catalog.list(false, featured, category, q, page, size));
    }
    @GetMapping("/goods/{id}") Result<BookDetail> detail(@PathVariable long id) { return Result.ok(catalog.detail(id,false)); }
    @GetMapping("/uploads/{file}") ResponseEntity<Resource> image(@PathVariable String file) {
        Resource image = uploads.load(file);
        return ResponseEntity.ok().contentType(file.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
            .header("X-Content-Type-Options", "nosniff").cacheControl(CacheControl.maxAge(Duration.ofDays(30))).body(image);
    }
}
