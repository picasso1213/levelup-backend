package com.levelup.backend.dto;

public record AuthResponse(String token, String refreshToken, UsuarioDto usuario, boolean conReferido) {
}