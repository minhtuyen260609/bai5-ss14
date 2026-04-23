package com.example.bai5ss14.repository;

import com.example.bai5ss14.model.PaymentAudit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PaymentAuditRepository {

    private static final RowMapper<PaymentAudit> ROW_MAPPER = (rs, rowNum) -> new PaymentAudit(
            rs.getLong("id"),
            rs.getString("order_code"),
            rs.getObject("vendor_id", Long.class),
            rs.getString("stage"),
            rs.getString("message"),
            rs.getTimestamp("created_at").toLocalDateTime()
    );

    private final JdbcTemplate jdbcTemplate;

    public PaymentAuditRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(String orderCode, Long vendorId, String stage, String message) {
        jdbcTemplate.update(
                "insert into payment_audits (order_code, vendor_id, stage, message) values (?, ?, ?, ?)",
                orderCode,
                vendorId,
                stage,
                message
        );
    }

    public List<PaymentAudit> findByOrderCode(String orderCode) {
        return jdbcTemplate.query(
                "select id, order_code, vendor_id, stage, message, created_at from payment_audits where order_code = ? order by id",
                ROW_MAPPER,
                orderCode
        );
    }

    public List<PaymentAudit> findRecent(int limit) {
        return jdbcTemplate.query(
                "select id, order_code, vendor_id, stage, message, created_at from payment_audits order by id desc limit ?",
                ROW_MAPPER,
                limit
        );
    }
}
