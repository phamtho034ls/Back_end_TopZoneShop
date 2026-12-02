package com.example.first.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(@NotNull @Min(-100000) @Max(100000) Integer delta) {

  // Reported as "delta" via ApiExceptionHandler.FIELD_ALIASES.
  @AssertTrue(message = "delta phải khác 0")
  public boolean isDeltaValid() {
    return delta == null || delta != 0;
  }
}
