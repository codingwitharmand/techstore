package com.cwa.techstore.product;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

/** What the product form submits. Kept apart from the entity so a request can only set these fields. */
@Data
public class ProductForm {

    public static final int MIN_YEAR = 1990;

    @NotNull(message = "Choose a product type")
    private ProductType productType;

    @NotBlank(message = "Enter the brand")
    @Size(max = 100, message = "Brand must be at most 100 characters")
    private String brand;

    @NotBlank(message = "Enter the model")
    @Size(max = 150, message = "Model must be at most 150 characters")
    private String model;

    @NotNull(message = "Enter the price")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Price can have at most 2 decimals")
    private BigDecimal price;

    @NotNull(message = "Enter the release year")
    @Min(value = MIN_YEAR, message = "Year must be " + MIN_YEAR + " or later")
    private Integer year;

    public static ProductForm from(Product product) {
        ProductForm form = new ProductForm();
        form.setProductType(product.getProductType());
        form.setBrand(product.getBrand());
        form.setModel(product.getModel());
        form.setPrice(product.getPrice());
        form.setYear(product.getYear());
        return form;
    }
}
