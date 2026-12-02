package com.example.first.dto;

import com.example.first.entity.DeliveryMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

// Cross-field rules are isXValid() getters; ApiExceptionHandler.FIELD_ALIASES reports them under "x".
public record CreateOrderRequest(
    @NotBlank @Size(min = 2, max = 150) String customerName,
    @NotNull @Pattern(regexp = "^(0|\\+84)(3|5|7|8|9)\\d{8}$", message = "Số điện thoại không hợp lệ") String customerPhone,
    @Email @Size(max = 255) String customerEmail,
    @NotNull DeliveryMethod deliveryMethod,
    @Size(max = 500) String shippingAddress,
    @Size(max = 1000) String note,
    @NotNull @Size(min = 1, max = 20) List<@NotNull @Valid Item> items) {

  public CreateOrderRequest {
    customerEmail = customerEmail == null || customerEmail.isBlank() ? null : customerEmail.strip();
  }

  public record Item(@NotNull Long variantId, @Min(1) @Max(10) int quantity) {}

  @AssertTrue(message = "Cần địa chỉ giao hàng")
  public boolean isShippingAddressValid() {
    return deliveryMethod != DeliveryMethod.DELIVERY
        || (shippingAddress != null && shippingAddress.strip().length() >= 5 && shippingAddress.length() <= 500);
  }

  @AssertTrue(message = "Mỗi sản phẩm tối đa 10 chiếc")
  public boolean isItemsValid() {
    return items == null || mergedQuantities().values().stream().allMatch(q -> q <= 10);
  }

  /** variantId → summed quantity, ascending by id (the lock order used when decrementing stock). */
  public TreeMap<Long, Integer> mergedQuantities() {
    TreeMap<Long, Integer> merged = new TreeMap<>();
    items.stream().filter(Objects::nonNull).filter(i -> i.variantId() != null)
        .forEach(i -> merged.merge(i.variantId(), i.quantity(), Integer::sum));
    return merged;
  }
}
