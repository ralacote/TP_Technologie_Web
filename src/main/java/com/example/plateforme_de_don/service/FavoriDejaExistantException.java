package com.example.plateforme_de_don.service;

public class FavoriDejaExistantException extends RuntimeException {

    public FavoriDejaExistantException(String message) {
        super(message);
    }
}
