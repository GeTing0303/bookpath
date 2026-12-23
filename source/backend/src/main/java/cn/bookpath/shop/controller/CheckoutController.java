package cn.bookpath.shop.controller;

import cn.bookpath.shop.common.Result;
import cn.bookpath.shop.dto.Inputs;
import cn.bookpath.shop.entity.Models.*;
import cn.bookpath.shop.security.Access;
import cn.bookpath.shop.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import static cn.bookpath.shop.security.WebConfig.UID;

@Access @RestController @RequestMapping("/api")
public class CheckoutController {
    private final CartService cart;
    private final OrderService orders;
    public CheckoutController(CartService cart, OrderService orders) { this.cart = cart; this.orders = orders; }
    @GetMapping("/cart") Result<List<CartLine>> cart(@RequestAttribute(UID) long uid) { return Result.ok(cart.list(uid)); }
    @PostMapping("/cart") Result<List<CartLine>> add(@RequestAttribute(UID) long uid, @Valid @RequestBody Inputs.AddCart input) { return Result.ok(cart.add(uid,input)); }
    @PatchMapping("/cart/{id}") Result<List<CartLine>> edit(@RequestAttribute(UID) long uid, @PathVariable long id, @Valid @RequestBody Inputs.UpdateCart input) { return Result.ok(cart.edit(uid,id,input)); }
    @PutMapping("/cart/selection") Result<List<CartLine>> select(@RequestAttribute(UID) long uid, @Valid @RequestBody Inputs.SelectAll input) { return Result.ok(cart.select(uid,input.selected())); }
    @DeleteMapping("/cart/{id}") Result<List<CartLine>> remove(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(cart.remove(uid,id)); }
    @PostMapping("/orders") Result<OrderDetail> place(@RequestAttribute(UID) long uid, @Valid @RequestBody Inputs.PlaceOrder input) { return Result.ok(orders.place(uid,input.addressId())); }
    @GetMapping("/orders") Result<Result.Page<Order>> list(@RequestAttribute(UID) long uid,
            @RequestParam(required=false) Status status,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="8") int size) {
        return Result.ok(orders.list(uid,status,page,size));
    }
    @GetMapping("/orders/{id}") Result<OrderDetail> detail(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(orders.detail(uid,id)); }
    @PostMapping("/orders/{id}/pay") Result<OrderDetail> pay(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(orders.move(uid,id,Status.PAID)); }
    @PostMapping("/orders/{id}/cancel") Result<OrderDetail> cancel(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(orders.move(uid,id,Status.CANCELLED)); }
    @PostMapping("/orders/{id}/complete") Result<OrderDetail> complete(@RequestAttribute(UID) long uid, @PathVariable long id) { return Result.ok(orders.move(uid,id,Status.COMPLETED)); }
}
