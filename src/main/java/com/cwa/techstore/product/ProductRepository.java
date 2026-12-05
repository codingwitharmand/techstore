package com.cwa.techstore.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * @param pattern lower-case LIKE pattern matched against brand and model, or null for no text filter
     * @param type    product type, or null for every type
     */
    @Query("""
            select p from Product p
            where (:type is null or p.productType = :type)
              and (:pattern is null
                   or lower(p.brand) like :pattern escape '\\'
                   or lower(p.model) like :pattern escape '\\')
            """)
    Page<Product> search(@Param("pattern") String pattern, @Param("type") ProductType type, Pageable pageable);

    @Query("select p.productType as type, count(p) as total from Product p group by p.productType")
    List<TypeCount> countByType();

    interface TypeCount {
        ProductType getType();

        long getTotal();
    }
}
