package com.aegisbank.service.impl;

import com.aegisbank.dto.request.TransactionRequest;
import com.aegisbank.dto.request.TransferRequest;
import com.aegisbank.dto.response.TransactionResponse;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.Transaction;
import com.aegisbank.entity.User;
import com.aegisbank.enums.TransactionStatus;
import com.aegisbank.enums.TransactionType;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.AccountNotFoundException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.exception.UnauthorizedAccessException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.AccountRepository;
import com.aegisbank.repository.TransactionRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.service.TransactionService;
import com.aegisbank.util.ReferenceGenerator;
import com.aegisbank.validator.AccountTypeValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final EntityMapper entityMapper;
    private final AccountTypeValidator accountTypeValidator;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public TransactionResponse deposit(TransactionRequest request, String username) {
        validatePositiveAmount(request.getAmount());
        Account account = lockAccount(request.getAccountNumber());
        
        // Deposit is restricted to admin in controller, check here too
        User performer = findUserByUsername(username);
        if (performer.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admins can perform deposits");
        }

        accountTypeValidator.validateAccountForTransaction(account, false, request.getAmount());

        account.setBalance(account.getBalance().add(request.getAmount()));
        accountRepository.save(account);

        Transaction txn = persistTransaction(
                null,
                account,
                TransactionType.DEPOSIT,
                request.getAmount(),
                TransactionStatus.SUCCESS,
                request.getDescription(),
                true
        );

        log.info("[AUDIT LOG] Admin Username: {} | Action: Deposit | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                username, account.getAccountNumber(), LocalDateTime.now());

        log.info("Deposit successful: ref={} account={} amount={}", txn.getTransactionReference(),
                account.getAccountNumber(), request.getAmount());
        return entityMapper.toTransactionResponse(txn);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public TransactionResponse withdraw(TransactionRequest request, String username) {
        validatePositiveAmount(request.getAmount());
        Account account = lockAccount(request.getAccountNumber());

        // Withdrawal is restricted to admin in controller, check here too
        User performer = findUserByUsername(username);
        if (performer.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admins can perform withdrawals");
        }

        accountTypeValidator.validateAccountForTransaction(account, true, request.getAmount());

        account.setBalance(account.getBalance().subtract(request.getAmount()));
        accountRepository.save(account);

        Transaction txn = persistTransaction(
                account,
                null,
                TransactionType.WITHDRAWAL,
                request.getAmount(),
                TransactionStatus.SUCCESS,
                request.getDescription(),
                true
        );

        log.info("[AUDIT LOG] Admin Username: {} | Action: Withdrawal | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                username, account.getAccountNumber(), LocalDateTime.now());

        log.info("Withdrawal successful: ref={} account={} amount={}", txn.getTransactionReference(),
                account.getAccountNumber(), request.getAmount());
        return entityMapper.toTransactionResponse(txn);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public TransactionResponse transfer(TransferRequest request, String username) {
        validatePositiveAmount(request.getAmount());

        String senderAcc = request.getSenderAccountNumber().trim().toUpperCase();
        String receiverAcc = request.getReceiverAccountNumber().trim().toUpperCase();

        if (senderAcc.equals(receiverAcc)) {
            throw new InvalidTransactionException("Cannot transfer to the same account");
        }

        // Lock accounts in consistent order to prevent deadlocks
        String firstAcc = senderAcc.compareTo(receiverAcc) < 0 ? senderAcc : receiverAcc;
        String secondAcc = firstAcc.equals(senderAcc) ? receiverAcc : senderAcc;

        Account first = lockAccount(firstAcc);
        Account second = lockAccount(secondAcc);

        Account sender = first.getAccountNumber().equals(senderAcc) ? first : second;
        Account receiver = first.getAccountNumber().equals(receiverAcc) ? first : second;

        authorizeAccountAccess(sender, username);

        User requester = findUserByUsername(username);
        boolean isAdmin = requester.getRole() == UserRole.ADMIN;

        // Validate Transaction PIN (skip for ADMIN)
        if (!isAdmin) {
            if (request.getTransactionPin() == null) {
                throw new InvalidTransactionException("Transaction PIN is required");
            }
            if (!passwordEncoder.matches(request.getTransactionPin(), sender.getTransactionPinHash())) {
                throw new InvalidTransactionException("Invalid Transaction PIN");
            }
        }

        accountTypeValidator.validateTransfer(sender, receiver);
        accountTypeValidator.validateAccountForTransaction(sender, true, request.getAmount());

        sender.setBalance(sender.getBalance().subtract(request.getAmount()));
        receiver.setBalance(receiver.getBalance().add(request.getAmount()));

        accountRepository.save(sender);
        accountRepository.save(receiver);

        Transaction txn = persistTransaction(
                sender,
                receiver,
                TransactionType.TRANSFER,
                request.getAmount(),
                TransactionStatus.SUCCESS,
                request.getDescription(),
                isAdmin
        );

        if (isAdmin) {
            log.info("[AUDIT LOG] Admin Username: {} | Action: Transfer | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                    username, sender.getAccountNumber(), LocalDateTime.now());
        }

        log.info("Transfer successful: ref={} from={} to={} amount={}",
                txn.getTransactionReference(), sender.getAccountNumber(),
                receiver.getAccountNumber(), request.getAmount());
        return entityMapper.toTransactionResponse(txn);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public TransactionResponse selfTransfer(TransferRequest request, String username) {
        validatePositiveAmount(request.getAmount());

        String senderAcc = request.getSenderAccountNumber().trim().toUpperCase();
        String receiverAcc = request.getReceiverAccountNumber().trim().toUpperCase();

        if (senderAcc.equals(receiverAcc)) {
            throw new InvalidTransactionException("Cannot transfer to the same account");
        }

        // Lock accounts in consistent order to prevent deadlocks
        String firstAcc = senderAcc.compareTo(receiverAcc) < 0 ? senderAcc : receiverAcc;
        String secondAcc = firstAcc.equals(senderAcc) ? receiverAcc : senderAcc;

        Account first = lockAccount(firstAcc);
        Account second = lockAccount(secondAcc);

        Account sender = first.getAccountNumber().equals(senderAcc) ? first : second;
        Account receiver = first.getAccountNumber().equals(receiverAcc) ? first : second;

        // Authorize access: both sender and receiver must belong to the logged-in user
        authorizeAccountAccess(sender, username);
        authorizeAccountAccess(receiver, username);

        User requester = findUserByUsername(username);
        boolean isAdmin = requester.getRole() == UserRole.ADMIN;

        // Validate Transaction PIN (skip for ADMIN)
        if (!isAdmin) {
            if (request.getTransactionPin() == null) {
                throw new InvalidTransactionException("Transaction PIN is required");
            }
            if (!passwordEncoder.matches(request.getTransactionPin(), sender.getTransactionPinHash())) {
                throw new InvalidTransactionException("Invalid Transaction PIN");
            }
        }

        accountTypeValidator.validateTransfer(sender, receiver);
        accountTypeValidator.validateAccountForTransaction(sender, true, request.getAmount());

        sender.setBalance(sender.getBalance().subtract(request.getAmount()));
        receiver.setBalance(receiver.getBalance().add(request.getAmount()));

        accountRepository.save(sender);
        accountRepository.save(receiver);

        Transaction txn = persistTransaction(
                sender,
                receiver,
                TransactionType.SELF_TRANSFER,
                request.getAmount(),
                TransactionStatus.SUCCESS,
                request.getDescription(),
                isAdmin
        );

        if (isAdmin) {
            log.info("[AUDIT LOG] Admin Username: {} | Action: Transfer | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                    username, sender.getAccountNumber(), LocalDateTime.now());
        }

        log.info("Self-transfer successful: ref={} from={} to={} amount={}",
                txn.getTransactionReference(), sender.getAccountNumber(),
                receiver.getAccountNumber(), request.getAmount());
        return entityMapper.toTransactionResponse(txn);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionHistory(String accountNumber, String username) {
        String cleanAccountNumber = accountNumber.trim().toUpperCase();
        Account account = accountRepository.findByAccountNumber(cleanAccountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + cleanAccountNumber));
        authorizeAccountAccess(account, username);
        return entityMapper.toTransactionResponseList(
                transactionRepository.findByAccountNumber(cleanAccountNumber));
    }

    private Account lockAccount(String accountNumber) {
        String cleanAccountNumber = accountNumber.trim().toUpperCase();
        return accountRepository.findByAccountNumberForUpdate(cleanAccountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + cleanAccountNumber));
    }

    private Transaction persistTransaction(Account sender, Account receiver, TransactionType type,
                                           BigDecimal amount, TransactionStatus status, String description,
                                           boolean performedByAdmin) {
        Transaction txn = Transaction.builder()
                .transactionReference(ReferenceGenerator.generateTransactionReference())
                .senderAccount(sender)
                .receiverAccount(receiver)
                .transactionType(type)
                .amount(amount)
                .status(status)
                .description(description)
                .performedByAdmin(performedByAdmin)
                .build();
        return transactionRepository.save(txn);
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidTransactionException("Transaction amount must be positive");
        }
    }

    private User findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new AccountNotFoundException("User not found: " + username));
    }

    private void authorizeAccountAccess(Account account, String username) {
        User user = findUserByUsername(username);
        if (!account.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Not authorized for this account");
        }
    }
}
