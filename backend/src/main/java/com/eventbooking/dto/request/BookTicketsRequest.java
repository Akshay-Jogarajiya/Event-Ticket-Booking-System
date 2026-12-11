package com.eventbooking.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookTicketsRequest(
        @NotNull @Min(1) Integer tickets
) {
}
