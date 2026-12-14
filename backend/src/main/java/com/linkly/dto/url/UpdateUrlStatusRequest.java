package com.linkly.dto.url;

import jakarta.validation.constraints.NotNull;

public record UpdateUrlStatusRequest(
        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
