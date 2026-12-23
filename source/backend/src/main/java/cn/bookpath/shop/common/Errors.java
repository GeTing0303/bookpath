package cn.bookpath.shop.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class Errors {
    private static final Logger LOG = LoggerFactory.getLogger(Errors.class);
    private ResponseEntity<Result<Void>> reply(int status, int code, String message) {
        return ResponseEntity.status(status).body(new Result<>(code, message, null));
    }
    @ExceptionHandler(ShopException.class)
    ResponseEntity<Result<Void>> business(ShopException e) { return reply(e.status, e.code, e.getMessage()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Result<Void>> validation(MethodArgumentNotValidException e) {
        var error = e.getBindingResult().getFieldError();
        return reply(400, 40000, error == null ? "参数校验失败" : error.getField() + " " + error.getDefaultMessage());
    }
    @ExceptionHandler({ConstraintViolationException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class, ServletRequestBindingException.class})
    ResponseEntity<Result<Void>> invalid() { return reply(400, 40000, "请求参数不符合要求"); }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Result<Void>> large() { return reply(413, 41300, "图片不能超过 2 MB"); }
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Result<Void>> absent() { return reply(404, 40400, "资源不存在"); }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Result<Void>> method() { return reply(405, 40500, "请求方法不受支持"); }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<Result<Void>> media() { return reply(415, 41500, "请求类型不受支持"); }
    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<Result<Void>> duplicate() { return reply(409, 40904, "记录已存在，请刷新后重试"); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<Result<Void>> unexpected(Exception e) {
        LOG.error("Unhandled request failure", e);
        return reply(500, 50000, "服务器暂时无法处理请求");
    }
}
