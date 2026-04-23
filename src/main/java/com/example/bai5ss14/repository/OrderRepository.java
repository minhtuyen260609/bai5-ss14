package com.example.bai5ss14.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;

@Repository
public class OrderRepository {

    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Long insert(String orderCode, long walletId, BigDecimal totalAmount, String status) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "insert into customer_orders (order_code, wallet_id, total_amount, status) values (?, ?, ?, ?)",
                    new String[]{"id"}
            );
            statement.setString(1, orderCode);
            statement.setLong(2, walletId);
            statement.setBigDecimal(3, totalAmount);
            statement.setString(4, status);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.longValue();
    }

    public long countSuccessfulOrders() {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from customer_orders where status = 'SUCCESS'",
                Long.class
        );
        return count == null ? 0 : count;
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("select count(*) from customer_orders", Long.class);
        return count == null ? 0 : count;
    }

    public BigDecimal totalRevenue() {
        BigDecimal amount = jdbcTemplate.queryForObject(
                "select coalesce(sum(total_amount), 0) from customer_orders where status = 'SUCCESS'",
                BigDecimal.class
        );
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
