package com.aegisbank.service.impl;

import com.aegisbank.dto.request.TransactionRequest;
import com.aegisbank.dto.request.TransferRequest;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.User;
import com.aegisbank.enums.AccountStatus;
import com.aegisbank.enums.AccountType;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.InsufficientBalanceException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.AccountRepository;
import com.aegisbank.repository.TransactionRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.validator.AccountTypeValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock private AccountRepository accountRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private UserRepository userRepository;
    @Mock private EntityMapper entityMapper;
    @Mock private AccountTypeValidator accountTypeValidator;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private User user;
    private User admin;
    private Account savingsAccount;
    private Account receiverAccount;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .username("user")
                .email("user@test.com")
                .phone("+1234567890")
                .role(UserRole.USER)
                .enabled(true)
                .build();

        admin = User.builder()
                .id(2L)
                .username("admin")
                .email("admin@test.com")
                .phone("+1987654321")
                .role(UserRole.ADMIN)
                .enabled(true)
                .build();

        savingsAccount = Account.builder()
                .id(1L)
                .accountNumber("90000000000001")
                .accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("1000.00"))
                .transactionPinHash("hashedPin")
                .status(AccountStatus.ACTIVE)
                .user(user)
                .build();

        receiverAccount = Account.builder()
                .id(2L)
                .accountNumber("90000000000002")
                .accountType(AccountType.CURRENT)
                .balance(new BigDecimal("500.00"))
                .transactionPinHash("hashedPin")
                .status(AccountStatus.ACTIVE)
                .user(user)
                .build();
    }

    @Test
    void deposit_shouldIncreaseBalance_whenPerformerIsAdmin() {
        TransactionRequest request = TransactionRequest.builder()
                .accountNumber("90000000000001")
                .amount(new BigDecimal("200.00"))
                .build();

        when(accountRepository.findByAccountNumberForUpdate("90000000000001")).thenReturn(Optional.of(savingsAccount));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(entityMapper.toTransactionResponse(any())).thenReturn(null);

        transactionService.deposit(request, "admin");

        assertEquals(new BigDecimal("1200.00"), savingsAccount.getBalance());
        verify(accountRepository).save(savingsAccount);
    }

    @Test
    void withdraw_shouldFailWhenInsufficientBalance() {
        TransactionRequest request = TransactionRequest.builder()
                .accountNumber("90000000000001")
                .amount(new BigDecimal("600.00"))
                .build();

        when(accountRepository.findByAccountNumberForUpdate("90000000000001")).thenReturn(Optional.of(savingsAccount));
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        doThrow(new InsufficientBalanceException("Insufficient balance"))
                .when(accountTypeValidator).validateAccountForTransaction(savingsAccount, true, request.getAmount());

        assertThrows(InsufficientBalanceException.class,
                () -> transactionService.withdraw(request, "admin"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void transfer_shouldFailForSameAccount() {
        TransferRequest request = TransferRequest.builder()
                .senderAccountNumber("90000000000001")
                .receiverAccountNumber("90000000000001")
                .amount(new BigDecimal("100.00"))
                .transactionPin("1234")
                .build();

        assertThrows(InvalidTransactionException.class,
                () -> transactionService.transfer(request, "user"));
    }

    @Test
    void transfer_shouldUpdateBothAccounts_whenPinIsValid() {
        TransferRequest request = TransferRequest.builder()
                .senderAccountNumber("90000000000001")
                .receiverAccountNumber("90000000000002")
                .amount(new BigDecimal("200.00"))
                .transactionPin("1234")
                .build();

        when(accountRepository.findByAccountNumberForUpdate("90000000000001")).thenReturn(Optional.of(savingsAccount));
        when(accountRepository.findByAccountNumberForUpdate("90000000000002")).thenReturn(Optional.of(receiverAccount));
        when(userRepository.findByUsername("user")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("1234", "hashedPin")).thenReturn(true);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(entityMapper.toTransactionResponse(any())).thenReturn(null);

        transactionService.transfer(request, "user");

        assertEquals(new BigDecimal("800.00"), savingsAccount.getBalance());
        assertEquals(new BigDecimal("700.00"), receiverAccount.getBalance());
        verify(accountRepository, times(2)).save(any());
    }
}


