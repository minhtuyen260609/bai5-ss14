package com.example.bai5ss14.repository;

import com.example.bai5ss14.model.Wallet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class WalletRepository {

    private static final RowMapper<Wallet> ROW_MAPPER = (rs, rowNum) -> new Wallet(
            rs.getLong("id"),
            rs.getString("customer_name"),
            rs.getBigDecimal("balance")
    );

    private final JdbcTemplate jdbcTemplate;

    public WalletRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Wallet> findAll() {
        return jdbcTemplate.query("select id, customer_name, balance from wallets order by id", ROW_MAPPER);
    }

    public Optional<Wallet> findById(long walletId) {
        List<Wallet> wallets = jdbcTemplate.query(
                "select id, customer_name, balance from wallets where id = ?",
                ROW_MAPPER,
                walletId
        );
        return wallets.stream().findFirst();
    }

    public Optional<Wallet> findByIdForUpdate(long walletId) {
        List<Wallet> wallets = jdbcTemplate.query(
                "select id, customer_name, balance from wallets where id = ? for update",
                ROW_MAPPER,
                walletId
        );
        return wallets.stream().findFirst();
    }

    public void addBalance(long walletId, BigDecimal amount) {
        jdbcTemplate.update("update wallets set balance = balance + ? where id = ?", amount, walletId);
    }

    public void subtractBalance(long walletId, BigDecimal amount) {
        jdbcTemplate.update("update wallets set balance = balance - ? where id = ?", amount, walletId);
    }
}
