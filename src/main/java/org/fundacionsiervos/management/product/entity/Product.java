package org.fundacionsiervos.management.product.entity;

import org.fundacionsiervos.management.common.audit.ModifiedByUser;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.category.entity.Category;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Builder
@Table(name = "products")
@AllArgsConstructor
public class Product extends ModifiedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String code;

    @Column(name = "quito_code", length = 20)
    private String quitoCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String variant;

    @Column(name = "current_sale_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal currentSalePrice;

    @Column(name = "current_cost_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal currentCostPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal utility;

    @Enumerated(EnumType.STRING)
    @Column(name = "acquisition_type", nullable = false, length = 30)
    private AcquisitionType acquisitionType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    protected Product() {}
}
