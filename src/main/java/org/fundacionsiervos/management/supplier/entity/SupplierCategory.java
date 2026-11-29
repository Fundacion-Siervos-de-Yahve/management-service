package org.fundacionsiervos.management.supplier.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.fundacionsiervos.management.category.entity.Category;

@Getter
@Entity
@Table(name = "supplier_categories")
public class SupplierCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "supplier_category_code", nullable = false, length = 40)
    private String supplierCategoryCode;

    protected SupplierCategory() {}

    public SupplierCategory(Supplier supplier, Category category) {
        this.supplier = supplier;
        this.category = category;
        this.supplierCategoryCode = supplier.getCode() + category.getCode();
    }

    public void setSupplierCategoryCode(String supplierCategoryCode) {
        this.supplierCategoryCode = supplierCategoryCode;
    }
}