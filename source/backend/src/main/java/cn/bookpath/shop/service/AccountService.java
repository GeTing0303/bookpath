package cn.bookpath.shop.service;

import cn.bookpath.shop.common.ShopException;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.mapper.AccountMapper;
import cn.bookpath.shop.security.Tokens;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class AccountService {
    public record Login(String token, Profile profile) {}
    private final AccountMapper mapper;
    private final Tokens tokens;
    private final BCryptPasswordEncoder encoder;
    private final String dummyHash;
    public AccountService(AccountMapper mapper, Tokens tokens, BCryptPasswordEncoder encoder) {
        this.mapper = mapper;
        this.tokens = tokens;
        this.encoder = encoder;
        dummyHash = encoder.encode("dummy-not-an-account");
    }
    public void register(Inputs.Register input) {
        if (mapper.byName(input.username()) != null) throw nameTaken();
        try {
            mapper.insert(input.username(), encoder.encode(input.password()), input.nickname(), Role.USER);
        } catch (DuplicateKeyException e) { throw nameTaken(); }
    }
    private ShopException nameTaken() { return ShopException.conflict(40901, "用户名已被注册"); }
    public Login login(Inputs.SignIn input) {
        Account account = mapper.byName(input.username());
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72 ||
            !encoder.matches(input.password(), account == null ? dummyHash : account.passwordHash()) || account == null) {
            throw new ShopException(401, 40101, "用户名或密码错误");
        }
        return new Login(tokens.issue(account.id()), account.profile());
    }
    public Profile profile(long uid) { return mapper.byId(uid).profile(); }
    public Profile profile(long uid, Inputs.ProfileUpdate data) {
        mapper.update(uid, data);
        return profile(uid);
    }
    public List<Address> addresses(long uid) { return mapper.addresses(uid); }
    @Transactional public List<Address> saveAddress(long uid, Long id, Inputs.AddressInput input) {
        mapper.lock(uid);
        if (id == null) {
            boolean chosen = input.isDefault() || mapper.addresses(uid).isEmpty();
            if (chosen) mapper.clearDefault(uid);
            mapper.addAddress(uid, input, chosen);
        } else {
            Address previous = address(uid, id);
            boolean chosen = input.isDefault() || previous.isDefault();
            if (chosen) mapper.clearDefault(uid);
            mapper.editAddress(uid, id, input, chosen);
        }
        return addresses(uid);
    }
    @Transactional public List<Address> defaultAddress(long uid, long id) {
        mapper.lock(uid);
        address(uid, id);
        mapper.clearDefault(uid);
        mapper.makeDefault(uid, id);
        return addresses(uid);
    }
    @Transactional public List<Address> deleteAddress(long uid, long id) {
        mapper.lock(uid);
        Address previous = address(uid, id);
        mapper.deleteAddress(uid, id);
        var remaining = addresses(uid);
        if (previous.isDefault() && !remaining.isEmpty()) {
            mapper.makeDefault(uid, remaining.get(0).id());
            return addresses(uid);
        }
        return remaining;
    }
    public Address address(long uid, long id) {
        Address address = mapper.address(uid, id);
        if (address == null) throw ShopException.missing("收货地址");
        return address;
    }
}
