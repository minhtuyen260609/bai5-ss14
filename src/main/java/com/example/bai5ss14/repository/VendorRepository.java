package com.example.bai5ss14.repository;

import com.example.bai5ss14.model.Vendor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class VendorRepository {

    private static final RowMapper<Vendor> ROW_MAPPER = (rs, rowNum) -> new Vendor(
            rs.getLong("id"),
            rs.getString("name"),
            rs.getBigDecimal("revenue")
    );

    private final JdbcTemplate jdbcTemplate;

    public VendorRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Vendor> findAll() {
        return jdbcTemplate.query("select id, name, revenue from vendors order by id", ROW_MAPPER);
    }

    public Optional<Vendor> findById(long vendorId) {
        List<Vendor> vendors = jdbcTemplate.query("select id, name, revenue from vendors where id = ?", ROW_MAPPER, vendorId);
        return vendors.stream().findFirst();
    }

    public void increaseRevenue(long vendorId, BigDecimal amount) {
        jdbcTemplate.update("update vendors set revenue = revenue + ? where id = ?", amount, vendorId);
    }
}
