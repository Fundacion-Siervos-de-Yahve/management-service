package org.fundacionsiervos.management.product.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Builder
@Table(name = "product_price_history")
@AllArgsConstructor
public class ProductPriceHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "previous_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal previousPrice;

    @Column(name = "new_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal newPrice;

    @Column(name = "previous_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal previousCost;

    @Column(name = "new_cost", nullable = false, precision = 10, scale = 2)
    private BigDecimal newCost;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal utility;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "batch_id")
    private Long batchId;

    protected ProductPriceHistory() {}
}
