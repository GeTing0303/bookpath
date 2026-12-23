package cn.bookpath.shop.service;

import cn.bookpath.shop.common.ShopException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class UploadService {
    public record Uploaded(String url) {}
    private final Path root;
    public UploadService(@Value("${shop.upload-path}") String root) { this.root = Path.of(root).toAbsolutePath().normalize(); }
    public Uploaded save(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > 2L * 1024 * 1024) throw new ShopException(413, 41300, "图片大小应在 1 字节至 2 MB");
        String name;
        try (InputStream input = file.getInputStream(); var bytes = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(bytes);
            if (!readers.hasNext()) throw unsupported();
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!(format.equals("png") || format.equals("jpeg"))) throw unsupported();
                reader.setInput(bytes);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 12000000) throw ShopException.bad("图片像素总数不能超过 1200 万");
                var image = reader.read(0);
                name = UUID.randomUUID() + (format.equals("png") ? ".png" : ".jpg");
                Files.createDirectories(root);
                Path target = root.resolve(name);
                try (var out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                    if (!ImageIO.write(image, format, out)) throw unsupported();
                } catch (IOException | RuntimeException e) {
                    Files.deleteIfExists(target);
                    throw e;
                }
            } finally { reader.dispose(); }
        } catch (javax.imageio.IIOException e) { throw unsupported(); }
        return new Uploaded("/api/uploads/" + name);
    }
    public FileSystemResource load(String filename) {
        if (!filename.matches("[0-9a-f-]{36}\\.(png|jpg)")) throw ShopException.missing("图片");
        Path path = root.resolve(filename);
        if (!Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) throw ShopException.missing("图片");
        return new FileSystemResource(path);
    }
    private ShopException unsupported() { return new ShopException(415, 41500, "仅支持有效的 PNG 或 JPEG 图片"); }
}
