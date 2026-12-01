package io.github.artiyadav23.wallet.service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import io.github.artiyadav23.wallet.exception.WalletError;
import io.github.artiyadav23.wallet.exception.WalletException;
import io.github.artiyadav23.wallet.model.Account;
import io.github.artiyadav23.wallet.model.TransferResult;
import org.springframework.stereotype.Service;

@Service
public class WalletService {
    private static final long MAX_BALANCE_PAISE = 9_007_199_254_740_991L;
    private final Map<String, Account> accounts = new HashMap<>();

    public synchronized Account createAccount() {
        String id = UUID.randomUUID().toString();
        Account account = new Account(id, 0);
        accounts.put(id, account);
        return account;
    }

    public synchronized Account getAccount(String id) {
        Account account = accounts.get(id);
        if (account == null) {
            throw new WalletException(WalletError.ACCOUNT_NOT_FOUND);
        }
        return account;
    }

    public synchronized Account deposit(String id, long amountPaise) {
        validateAmount(amountPaise);
        Account updated = credit(getAccount(id), amountPaise);
        accounts.put(id, updated);
        return updated;
    }

    public synchronized TransferResult transfer(String fromId, String toId, long amountPaise) {
        validateAmount(amountPaise);
        if (fromId == null || fromId.isBlank() || toId == null || toId.isBlank()
                || fromId.equals(toId)) {
            throw new WalletException(WalletError.INVALID_TRANSFER_ACCOUNTS);
        }

        Account from = getAccount(fromId);
        Account to = getAccount(toId);
        if (from.balancePaise() < amountPaise) {
            throw new WalletException(WalletError.INSUFFICIENT_FUNDS);
        }

        // Validate both resulting balances before updating either account.
        Account credited = credit(to, amountPaise);
        Account debited = new Account(from.id(), from.balancePaise() - amountPaise);
        accounts.put(debited.id(), debited);
        accounts.put(credited.id(), credited);
        return new TransferResult(debited, credited, amountPaise);
    }

    private static void validateAmount(long amountPaise) {
        if (amountPaise <= 0 || amountPaise > MAX_BALANCE_PAISE) {
            throw new WalletException(WalletError.INVALID_AMOUNT);
        }
    }

    private static Account credit(Account account, long amountPaise) {
        if (amountPaise > MAX_BALANCE_PAISE - account.balancePaise()) {
            throw new WalletException(WalletError.BALANCE_LIMIT_EXCEEDED);
        }
        return new Account(account.id(), account.balancePaise() + amountPaise);
    }
}
