package cn.bookpath.shop.common;

import java.util.List;

public record Result<T>(int code, String message, T data) {
    public static <T> Result<T> ok(T data) { return new Result<>(0, "OK", data); }
    public static Result<Void> ok() { return ok(null); }
    public record Page<T>(List<T> items, long total, int page, int size) {
        public int offset() { return (page - 1) * size; }
    }
}
