package com.example.bai5ss14.dto;

import com.example.bai5ss14.model.Product;

import java.math.BigDecimal;

public record LockedCartLine(Product product, int quantity, BigDecimal lineTotal) {
}
