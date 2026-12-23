package cn.bookpath.shop.security;

import cn.bookpath.shop.entity.Models.Role;
import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Access {
    Role[] value() default {Role.USER, Role.OPERATOR, Role.ADMIN};
}
