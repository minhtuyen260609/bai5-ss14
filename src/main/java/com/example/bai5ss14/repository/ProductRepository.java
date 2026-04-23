package com.example.bai5ss14.repository;

import com.example.bai5ss14.model.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ProductRepository {

    private static final RowMapper<Product> ROW_MAPPER = (rs, rowNum) -> new Product(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getLong("vendor_id"),
            rs.getString("vendor_name"),
            rs.getBigDecimal("price"),
            rs.getInt("stock"),
            rs.getBoolean("active")
    );

    private static final String BASE_SELECT = """
            select p.id,
                   p.name,
                   p.vendor_id,
                   v.name as vendor_name,
                   p.price,
                   p.stock,
                   p.active
            from products p
            join vendors v on v.id = p.vendor_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public ProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Product> findAll() {
        return jdbcTemplate.query(BASE_SELECT + " order by p.id", ROW_MAPPER);
    }

    public Optional<Product> findById(long productId) {
        List<Product> products = jdbcTemplate.query(BASE_SELECT + " where p.id = ?", ROW_MAPPER, productId);
        return products.stream().findFirst();
    }

    public Optional<Product> findByIdForUpdate(long productId) {
        List<Product> products = jdbcTemplate.query(BASE_SELECT + " where p.id = ? for update", ROW_MAPPER, productId);
        return products.stream().findFirst();
    }

    public void decreaseStock(long productId, int quantity) {
        jdbcTemplate.update("update products set stock = stock - ? where id = ?", quantity, productId);
    }
}
