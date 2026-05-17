package com.example.nova_publish.mail;

import com.example.nova_publish.user.AppUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendTemporaryPassword(AppUser user, String temporaryPassword) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(user.getEmail());
        message.setSubject("Your Nova Publish temporary password");
        message.setText("""
                Hello %s,

                Your Nova Publish account has been created.
                Temporary password: %s

                Please log in and change this password as soon as password change support is enabled.
                """.formatted(user.getFirstName(), temporaryPassword));

        try {
            mailSender.send(message);
            LOGGER.info("Email send successfully");
        } catch (MailException ex) {
            LOGGER.info("Unable to  send emial");

            LOGGER.warn("Temporary password email could not be sent to {}", user.getEmail(), ex);
        }
    }
}
