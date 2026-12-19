package com.example.plateforme_de_don.dto;

import jakarta.validation.constraints.NotNull;

public record FavoriInput(@NotNull Long annonceId) {
}
