package org.fundacionsiervos.management.product.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Builder
@Table(name = "product_price_history")
@AllArgsConstructor
public class ProductPriceHistory extends CreatedByUser {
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

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "batch_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID batchId;

    protected ProductPriceHistory() {}
}
