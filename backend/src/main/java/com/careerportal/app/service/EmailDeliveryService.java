package com.careerportal.app.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailDeliveryService {
    private final JavaMailSender mailSender;
    private final String from;
    private final String host;

    public EmailDeliveryService(
            JavaMailSender mailSender,
            @Value("${careerportal.email.from}") String from,
            @Value("${spring.mail.host:}") String host
    ) {
        this.mailSender = mailSender;
        this.from = from;
        this.host = host;
    }

    public void sendCode(String to, String code, boolean verification) {
        if (host.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured on the server."
            );
        }
        sendMessage(
                to,
                verification ? "CareerPortal email verification" : "CareerPortal password reset",
                "Your verification code is " + code + ". It expires in 10 minutes."
        );
    }

    public boolean isConfigured() {
        return !host.isBlank();
    }

    public void sendNotification(String to, String subject, String body) {
        if (!isConfigured()) return;
        sendMessage(to, subject, body);
    }

    private void sendMessage(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
