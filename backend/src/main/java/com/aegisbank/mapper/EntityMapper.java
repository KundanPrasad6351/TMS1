package com.aegisbank.mapper;

import com.aegisbank.dto.response.AccountResponse;
import com.aegisbank.dto.response.BeneficiaryResponse;
import com.aegisbank.dto.response.TransactionResponse;
import com.aegisbank.dto.response.UserResponse;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.Beneficiary;
import com.aegisbank.entity.Transaction;
import com.aegisbank.entity.User;
import com.aegisbank.entity.AccountApplication;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EntityMapper {

    UserResponse toUserResponse(User user);

    List<UserResponse> toUserResponseList(List<User> users);

    @Mapping(source = "user.id", target = "userId")
    AccountResponse toAccountResponse(Account account);

    List<AccountResponse> toAccountResponseList(List<Account> accounts);

    @Mapping(source = "transactionReference", target = "referenceNumber")
    @Mapping(source = "senderAccount.accountNumber", target = "senderAccount")
    @Mapping(source = "receiverAccount.accountNumber", target = "receiverAccount")
    @Mapping(source = "status", target = "transactionStatus")
    TransactionResponse toTransactionResponse(Transaction transaction);

    List<TransactionResponse> toTransactionResponseList(List<Transaction> transactions);

    BeneficiaryResponse toBeneficiaryResponse(Beneficiary beneficiary);

    List<BeneficiaryResponse> toBeneficiaryResponseList(List<Beneficiary> beneficiaries);

    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "user.username", target = "username")
    AccountApplicationResponse toAccountApplicationResponse(AccountApplication application);

    List<AccountApplicationResponse> toAccountApplicationResponseList(List<AccountApplication> applications);
}
