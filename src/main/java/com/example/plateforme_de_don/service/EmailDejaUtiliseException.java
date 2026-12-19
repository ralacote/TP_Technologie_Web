package com.example.plateforme_de_don.service;

public class EmailDejaUtiliseException extends RuntimeException {

    public EmailDejaUtiliseException(String message) {
        super(message);
    }
}
