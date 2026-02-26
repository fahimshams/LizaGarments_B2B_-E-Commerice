package com.lizagarments.garments.product.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class ProductRequest {

    @NotBlank
    @Size(min = 2, max = 255)
    private String name;

    @Size(max = 2000)
    private String description;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 13, fraction = 2)
    private BigDecimal price;

    @NotNull
    @Min(0)
    private Integer stockQuantity;

    @NotBlank
    @Pattern(regexp = "^(NEW|USED|REFURBISHED)$", message = "must be NEW, USED, or REFURBISHED")
    private String condition;

    @Size(max = 2048)
    private String imageUrl;

    @NotNull
    private UUID categoryId;
}
