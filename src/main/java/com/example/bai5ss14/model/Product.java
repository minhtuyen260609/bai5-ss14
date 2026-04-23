package com.example.bai5ss14.model;

import java.math.BigDecimal;

public record Product(
        long id,
        String name,
        long vendorId,
        String vendorName,
        BigDecimal price,
        int stock,
        boolean active
) {
}
