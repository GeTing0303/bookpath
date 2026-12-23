package cn.bookpath.shop.common;

public final class ShopException extends RuntimeException {
    public final int status;
    public final int code;
    public ShopException(int status, int code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
    public static ShopException bad(String message) { return new ShopException(400, 40000, message); }
    public static ShopException auth() { return new ShopException(401, 40100, "请登录后继续"); }
    public static ShopException denied() { return new ShopException(403, 40300, "当前角色无此权限"); }
    public static ShopException missing(String name) { return new ShopException(404, 40400, name + "不存在或已移除"); }
    public static ShopException conflict(int code, String message) { return new ShopException(409, code, message); }
}
