package com.aegisbank.service;

import com.aegisbank.entity.User;
import com.aegisbank.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final UserRepository userRepository;
    
    private static final String FROM_EMAIL = "ck816041@gmail.com";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private void sendEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(FROM_EMAIL);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Successfully sent email to {} with subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {} via SMTP. Falling back to console simulation.", to, e);
        }
    }

    public void sendPasswordResetEmail(String email, String token) {
        String resetLink = "http://localhost:4200/auth/reset-password?token=" + token;
        String subject = "Aegis Capital - Password Reset Link";
        String body = String.format(
                "Dear User,\n\n" +
                "You requested to reset your password. Please click the following link to complete the reset:\n" +
                "%s\n\n" +
                "This link is valid for 1 hour.\n" +
                "If you did not make this request, please ignore this email.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", resetLink);

        // Print to log first (for ease of local debugging)
        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        // Send actual mail
        sendEmail(email, subject, body);
    }

    public void sendPinResetEmail(String email, String token, String accountNumber) {
        String resetLink = "http://localhost:4200/profile?action=reset-pin&token=" + token + "&account=" + accountNumber;
        String subject = "Aegis Capital - Transaction PIN Reset Link";
        String body = String.format(
                "Dear User,\n\n" +
                "A request has been initiated to reset the Transaction PIN for your account: %s.\n" +
                "Please click the following link to reset your Transaction PIN:\n" +
                "%s\n\n" +
                "If you did not request this, please contact support immediately.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", accountNumber, resetLink);

        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        sendEmail(email, subject, body);
    }

    @Async
    public void sendApplicationApprovedEmail(String email, String holderName, String accountNumber, String accountType, String pin) {
        String subject = "Aegis Capital - Account Application Approved!";
        String formattedDate = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        String body = String.format(
                "Dear %s,\n\n" +
                "Your account application has been approved.\n" +
                "Here are your new account details:\n\n" +
                "  - Account Holder: %s\n" +
                "  - Account Number: %s\n" +
                "  - Account Type: %s\n" +
                "  - Transaction PIN: %s\n" +
                "  - Creation Date: %s\n\n" +
                "Please keep your account details and transaction PIN secure. Do not share your PIN with anyone.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", 
                holderName, holderName, accountNumber, accountType, pin, formattedDate);

        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        sendEmail(email, subject, body);
    }

    @Async
    public void sendApplicationRejectedEmail(String email, String holderName, String remarks) {
        String subject = "Aegis Capital - Account Application Rejected";
        String body = String.format(
                "Dear %s,\n\n" +
                "We regret to inform you that your application for a bank account has been rejected.\n" +
                "Remarks: %s\n\n" +
                "If you have any questions, please contact support.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", holderName, remarks);

        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        sendEmail(email, subject, body);
    }

    public void sendPasswordChangedEmail(String email) {
        // Resolve username
        String username = userRepository.findByEmail(email)
                .map(User::getUsername)
                .orElse("N/A");
                
        String subject = "Aegis Capital - Security Alert: Password Changed";
        String formattedDate = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        String body = String.format(
                "Your password has been changed successfully.\n\n" +
                "Username: %s\n" +
                "Date and Time of Password Change: %s\n\n" +
                "If you did not perform this action, please reset your password immediately and contact support.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", username, formattedDate);

        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        sendEmail(email, subject, body);
    }

    public void sendPinChangedEmail(String email, String accountNumber) {
        String subject = "Aegis Capital - Security Alert: Transaction PIN Changed";
        String formattedDate = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        String body = String.format(
                "Your transaction PIN has been changed successfully.\n\n" +
                "Account Number: %s\n" +
                "Date and Time of PIN Change: %s\n\n" +
                "If you did not perform this action, please contact customer support immediately.\n\n" +
                "Best regards,\n" +
                "Aegis Capital Private Banking", accountNumber, formattedDate);

        log.info("\n" +
                "========================================================================\n" +
                "SIMULATED EMAIL SENT:\n" +
                "Recipient: {}\n" +
                "Subject: {}\n" +
                "Body:\n" +
                "{}\n" +
                "========================================================================",
                email, subject, body);

        sendEmail(email, subject, body);
    }
}
