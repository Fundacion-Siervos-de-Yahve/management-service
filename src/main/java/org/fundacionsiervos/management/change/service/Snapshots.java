package org.fundacionsiervos.management.change.service;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.customer.entity.Customer;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.sale.entity.Proforma;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.entity.Role;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** The fields of each record that the history follows, with the names the administrator reads. */
public final class Snapshots {
    private Snapshots() {}

    public static Map<String, Object> of(Supplier s) {
        return map("Código", s.getCode(), "Nombre", s.getName(), "Cédula", s.getNationalId(), "Dirección", s.getAddress(),
                "Teléfono", s.getPhone(), "Observaciones", s.getNotes());
    }

    public static Map<String, Object> of(Category c) {
        return map("Código", c.getCode(), "Nombre", c.getName());
    }

    public static Map<String, Object> of(Customer c) {
        return map("Nombre", c.getName(), "Cédula", c.getNationalId(), "Dirección", c.getAddress(), "Teléfono", c.getPhone(),
                "Celular", c.getMobile(), "Correo", c.getEmail());
    }

    public static Map<String, Object> of(Product p) {
        return map("Número", p.getCode(), "Categoría", p.getCategory().getName(), "Nombre", p.getName(),
                "Variante", p.getVariant(), "Código de Quito", p.getQuitoCode(), "Modalidad", p.getAcquisitionType(),
                "Costo", p.getCurrentCostPrice(), "PVP", p.getCurrentSalePrice());
    }

    public static Map<String, Object> of(Proforma p) {
        String lines = p.getLines().stream().map(l -> l.getQuantity() + " x " + l.getName())
                .collect(Collectors.joining("\n"));
        return map("Fecha", p.getDate(), "Cliente", p.getCustomer().getName(), "Artículos", lines,
                "Transporte", p.getTransport(), "Otros", p.getOther(), "Total", p.getTotal(), "Observaciones", p.getNotes());
    }

    public static Map<String, Object> of(AppUser u) {
        return map("Nombre", u.getFullName(), "Tipo", u.getRole() == Role.ADMIN ? "Administrador" : "Usuario",
                "Activo", u.isActive() ? "Sí" : "No");
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            result.put((String) pairs[i], pairs[i + 1]);
        }
        return result;
    }
}
