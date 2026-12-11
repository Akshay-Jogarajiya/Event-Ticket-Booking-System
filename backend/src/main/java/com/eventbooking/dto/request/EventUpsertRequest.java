package com.eventbooking.dto.request;

import com.eventbooking.domain.enums.EventCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventUpsertRequest(
        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "event code may contain only letters, digits, _ and -")
        String eventCode,

        @NotBlank @Size(max = 200) String name,

        @NotBlank @Size(max = 200) String venue,

        @NotNull EventCategory category,

        @NotNull LocalDateTime eventDateTime,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 8, fraction = 2)
        BigDecimal ticketPrice,

        @NotNull @Min(0) Integer seatsAvailable
) {
}
