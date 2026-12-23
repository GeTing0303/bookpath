package cn.bookpath.shop.controller;

import cn.bookpath.shop.common.Result;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.security.Access;
import cn.bookpath.shop.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.bookpath.shop.security.WebConfig.UID;

@RestController @RequestMapping("/api")
public class AccountController {
    private final AccountService service;
    public AccountController(AccountService service) { this.service = service; }
    @PostMapping("/auth/register") Result<Void> register(@Valid @RequestBody Inputs.Register input) { service.register(input); return Result.ok(); }
    @PostMapping("/auth/login") Result<AccountService.Login> login(@Valid @RequestBody Inputs.SignIn input) { return Result.ok(service.login(input)); }
    @Access @GetMapping("/me") Result<Profile> profile(@RequestAttribute(UID) long uid) { return Result.ok(service.profile(uid)); }
    @Access @PutMapping("/me") Result<Profile> update(@RequestAttribute(UID) long uid, @Valid @RequestBody Inputs.ProfileUpdate input) { return Result.ok(service.profile(uid,input)); }
    @Access @GetMapping("/addresses") Result<List<Address>> addresses(@RequestAttribute(UID) long uid) { return Result.ok(service.addresses(uid)); }
    @Access @PostMapping("/addresses") Result<List<Address>> create(@RequestAttribute(UID) long uid, @Valid @RequestBody Inputs.AddressInput input) { return Result.ok(service.saveAddress(uid,null,input)); }
    @Access @PutMapping("/addresses/{id}") Result<List<Address>> edit(@RequestAttribute(UID) long uid, @PathVariable long id, @Valid @RequestBody Inputs.AddressInput input) { return Result.ok(service.saveAddress(uid,id,input)); }
    @Access @PutMapping("/addresses/{id}/default") Result<List<Address>> primary(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(service.defaultAddress(uid,id)); }
    @Access @DeleteMapping("/addresses/{id}") Result<List<Address>> remove(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(service.deleteAddress(uid,id)); }
}
