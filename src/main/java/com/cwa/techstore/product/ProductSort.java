package com.cwa.techstore.product;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;

/** The sort orders offered in the product list. Only these reach the database. */
@Getter
@RequiredArgsConstructor
public enum ProductSort {
    NEWEST("Newest first", Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))),
    BRAND("Brand A to Z", Sort.by("brand", "model")),
    PRICE_ASC("Price: low to high", Sort.by(Sort.Order.asc("price"), Sort.Order.asc("id"))),
    PRICE_DESC("Price: high to low", Sort.by(Sort.Order.desc("price"), Sort.Order.asc("id"))),
    YEAR_DESC("Most recent model", Sort.by(Sort.Order.desc("year"), Sort.Order.asc("brand")));

    private final String label;
    private final Sort sort;
}
