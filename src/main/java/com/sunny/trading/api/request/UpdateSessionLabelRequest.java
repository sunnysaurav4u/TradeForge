package com.sunny.trading.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSessionLabelRequest(
        @NotBlank
        @Size(max = 120)
        String deviceLabel
) {
}
