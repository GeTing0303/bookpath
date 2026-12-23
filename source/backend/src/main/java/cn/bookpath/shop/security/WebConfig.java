package cn.bookpath.shop.security;

import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.entity.Models.Account;
import cn.bookpath.shop.mapper.AccountMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.time.Clock;
import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    public static final String UID = "bookpath.uid";
    private final Tokens tokens;
    private final AccountMapper accounts;
    public WebConfig(Tokens tokens, AccountMapper accounts) { this.tokens = tokens; this.accounts = accounts; }
    @Bean BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean Clock clock() { return Clock.systemUTC(); }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
                if (!(handler instanceof HandlerMethod method)) return true;
                Access access = method.getMethodAnnotation(Access.class);
                if (access == null) access = method.getBeanType().getAnnotation(Access.class);
                if (access == null) return true;
                long uid = tokens.verify(req.getHeader("Authorization"));
                Account account = accounts.byId(uid);
                if (account == null) throw ShopException.auth();
                if (!Arrays.asList(access.value()).contains(account.role())) throw ShopException.denied();
                req.setAttribute(UID, uid);
                return true;
            }
        }).addPathPatterns("/api/**");
    }
}
