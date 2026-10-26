package org.fundacionsiervos.management.supplier.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.ToString;

@Entity
@ToString
@Table(name = "suppliers")
public class Supplier {
    @Id
    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    protected Supplier() {}

    public Supplier(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public int getNumericValueFromCode() {
        return Integer.parseInt(this.code.substring(2));
    }

    public String getName() {
        return name;
    }
}
