package cn.bookpath.shop.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class Inputs {
    private Inputs() {}
    public record SignIn(@NotBlank @Size(max=32) String username, @NotBlank @Size(max=72) String password) {}
    public record Register(@NotBlank @Pattern(regexp="[A-Za-z][A-Za-z0-9_]{3,31}") String username,
                           @NotBlank @Pattern(regexp="(?=.*[A-Za-z])(?=.*[0-9])[!-~]{8,64}") String password,
                           @NotBlank @Size(max=40) String nickname) {}
    public record ProfileUpdate(@NotBlank @Size(max=40) String nickname,
                                @NotNull @Pattern(regexp="(?:1[3-9][0-9]{9})?") String phone) {}
    public record AddressInput(@NotBlank @Size(max=40) String recipient,
                               @NotBlank @Pattern(regexp="1[3-9][0-9]{9}") String phone,
                               @NotBlank @Size(max=180) String detail, boolean isDefault) {}
    public record AddCart(@Positive long skuId, @Min(1) @Max(99) int quantity) {}
    public record UpdateCart(@Min(1) @Max(99) Integer quantity, Boolean selected) {}
    public record SelectAll(@NotNull Boolean selected) {}
    public record PlaceOrder(@Positive long addressId) {}
    public record ChangeStatus(@NotNull Boolean active) {}
    public record VariantInput(@Positive Long id, @NotBlank @Size(max=60) String label,
                               @NotNull @DecimalMin("0.01") @Digits(integer=7,fraction=2) BigDecimal price,
                               @Min(0) @Max(1000000) int stock, boolean active) {}
    public record BookInput(@Positive long categoryId, @NotBlank @Size(max=100) String title,
                            @NotBlank @Size(max=70) String author, @NotBlank @Size(max=70) String publisher,
                            @NotBlank @Size(max=2000) String summary,
                            @NotBlank @Pattern(regexp="/(covers|api/uploads)/[a-zA-Z0-9_-]+\\.(svg|png|jpe?g)") String cover,
                            boolean active, boolean featured, @NotEmpty @Size(max=20) List<@Valid VariantInput> variants) {}
}
