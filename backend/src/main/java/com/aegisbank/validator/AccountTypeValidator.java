package com.aegisbank.validator;

import com.aegisbank.entity.Account;
import com.aegisbank.enums.AccountStatus;
import com.aegisbank.enums.AccountType;
import com.aegisbank.exception.AccountFrozenException;
import com.aegisbank.exception.InsufficientBalanceException;
import com.aegisbank.exception.InvalidTransactionException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class AccountTypeValidator {

    public void validateAccountForTransaction(Account account, boolean isDebit, BigDecimal amount) {
        validateAccountStatus(account);

        if (isDebit) {
            if (account.getBalance().compareTo(amount) < 0) {
                throw new InsufficientBalanceException("Insufficient balance in account: " + account.getAccountNumber());
            }
        }
    }

    public void validateTransfer(Account sender, Account receiver) {
        validateAccountStatus(sender);
        validateAccountStatus(receiver);

        if (sender.getAccountNumber().equals(receiver.getAccountNumber())) {
            throw new InvalidTransactionException("Cannot transfer to the same account");
        }

        if (sender.getStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException("Sender account is frozen and cannot transfer funds");
        }

        if (receiver.getStatus() == AccountStatus.FROZEN || receiver.getStatus() == AccountStatus.CLOSED) {
            throw new InvalidTransactionException("Receiver account is not eligible to receive funds");
        }
    }

    private void validateAccountStatus(Account account) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new InvalidTransactionException("Account is closed and cannot perform transactions");
        }
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException("Account is frozen");
        }
    }
}
