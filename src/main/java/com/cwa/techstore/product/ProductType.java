package com.cwa.techstore.product;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProductType {
    SMARTPHONE("Smartphone", "bi-phone"),
    TABLET("Tablet", "bi-tablet"),
    LAPTOP("Laptop", "bi-laptop");

    private final String label;
    /** Bootstrap Icons class used to represent the type in the UI. */
    private final String icon;
}
