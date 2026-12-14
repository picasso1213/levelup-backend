package com.levelup.backend.security;

import com.levelup.backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private static final String CLAIM_TIPO = "tipo";
    private static final String TIPO_ACCESS = "access";
    private static final String TIPO_REFRESH = "refresh";

    private final SecretKey clave;
    private final long expiracionMs;

    // Vida del refresh token (por defecto 7 días). Si falta en la config, usa el valor por defecto.
    @Value("${app.jwt.refresh-expiration-ms:604800000}")
    private long refreshExpiracionMs = 604800000L;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiration-ms}") long expiracionMs) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "El secreto JWT (app.jwt.secret / JWT_SECRET) debe tener al menos 32 caracteres.");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.expiracionMs = expiracionMs;
    }

    public String generarToken(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getCorreo())
                .claim("rol", usuario.getRol().name())
                .claim(CLAIM_TIPO, TIPO_ACCESS)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expiracionMs))
                .signWith(clave)
                .compact();
    }

    public String generarRefreshToken(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getCorreo())
                .claim(CLAIM_TIPO, TIPO_REFRESH)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + refreshExpiracionMs))
                .signWith(clave)
                .compact();
    }

    /** Correo del access token si es válido, no expiró y no es un refresh token. */
    public Optional<String> obtenerCorreo(String token) {
        return leer(token, TIPO_ACCESS);
    }

    /** Correo del refresh token si es válido, no expiró y es de tipo refresh. */
    public Optional<String> obtenerCorreoDeRefresh(String token) {
        return leer(token, TIPO_REFRESH);
    }

    private Optional<String> leer(String token, String tipoEsperado) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(clave)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String tipo = claims.get(CLAIM_TIPO, String.class);
            String efectivo = tipo == null ? TIPO_ACCESS : tipo; // tokens antiguos sin "tipo" cuentan como access
            if (!efectivo.equals(tipoEsperado)) return Optional.empty();
            return Optional.ofNullable(claims.getSubject());
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}