package com.example.bai5ss14.service;

import com.example.bai5ss14.dto.OperationResult;
import com.example.bai5ss14.model.Wallet;
import com.example.bai5ss14.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public List<Wallet> getAllWallets() {
        return walletRepository.findAll();
    }

    public Optional<Wallet> findWallet(long walletId) {
        return walletRepository.findById(walletId);
    }

    @Transactional
    public OperationResult<Wallet> deposit(long walletId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return OperationResult.failure("So tien nap phai lon hon 0.");
        }

        Optional<Wallet> wallet = walletRepository.findByIdForUpdate(walletId);
        if (wallet.isEmpty()) {
            return OperationResult.failure("Khong tim thay vi co ma " + walletId + ".");
        }

        walletRepository.addBalance(walletId, amount);
        return walletRepository.findById(walletId)
                .map(updatedWallet -> OperationResult.success("Nap tien thanh cong.", updatedWallet))
                .orElseGet(() -> OperationResult.failure("Khong the doc lai vi sau khi nap tien."));
    }
}
