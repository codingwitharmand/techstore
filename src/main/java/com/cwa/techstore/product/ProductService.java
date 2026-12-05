package com.cwa.techstore.product;

import com.cwa.techstore.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    public static final int PAGE_SIZE = 10;

    private final ProductRepository productRepository;

    public Page<Product> search(String query, ProductType type, ProductSort sort, int page) {
        String pattern = StringUtils.hasText(query) ? "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%" : null;
        return productRepository.search(pattern, type, PageRequest.of(Math.max(page, 0), PAGE_SIZE, sort.getSort()));
    }

    /** Number of products per type, with every type present (zero when there are none). */
    public Map<ProductType, Long> countByType() {
        Map<ProductType, Long> counts = new EnumMap<>(ProductType.class);
        for (ProductType type : ProductType.values()) {
            counts.put(type, 0L);
        }
        productRepository.countByType().forEach(row -> counts.put(row.getType(), row.getTotal()));
        return counts;
    }

    public Product get(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " does not exist"));
    }

    @Transactional
    public Product create(ProductForm form) {
        Product product = new Product();
        apply(form, product);
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductForm form) {
        Product product = get(id);
        apply(form, product);
        return product;
    }

    @Transactional
    public Product delete(Long id) {
        Product product = get(id);
        productRepository.delete(product);
        return product;
    }

    private static void apply(ProductForm form, Product product) {
        product.setProductType(form.getProductType());
        product.setBrand(form.getBrand().trim());
        product.setModel(form.getModel().trim());
        product.setPrice(form.getPrice());
        product.setYear(form.getYear());
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
