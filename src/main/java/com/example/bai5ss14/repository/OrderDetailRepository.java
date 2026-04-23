package com.example.bai5ss14.repository;

import com.example.bai5ss14.dto.LockedCartLine;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class OrderDetailRepository {

    private final JdbcTemplate jdbcTemplate;

    public OrderDetailRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insertBatch(long orderId, List<LockedCartLine> lines) {
        jdbcTemplate.batchUpdate(
                "insert into order_details (order_id, product_id, vendor_id, quantity, unit_price, line_total) values (?, ?, ?, ?, ?, ?)",
                lines,
                lines.size(),
                (ps, line) -> {
                    ps.setLong(1, orderId);
                    ps.setLong(2, line.product().id());
                    ps.setLong(3, line.product().vendorId());
                    ps.setInt(4, line.quantity());
                    ps.setBigDecimal(5, line.product().price());
                    ps.setBigDecimal(6, line.lineTotal());
                }
        );
    }
}
