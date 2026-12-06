package com.rinconsur.conteo.api.seguridad;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria por usuario.
 *
 * <p>Formato guardado: {@code iteraciones:salBase64:hashBase64}. No se usa texto
 * plano ni un hash simple, así una copia de la base no revela las contraseñas.</p>
 */
public final class HashClave {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 120_000;
    private static final int LONGITUD_BITS = 256;
    private static final int BYTES_SAL = 16;

    private HashClave() {
    }

    public static String crear(String clave) {
        byte[] sal = new byte[BYTES_SAL];
        new SecureRandom().nextBytes(sal);
        byte[] hash = calcular(clave, sal, ITERACIONES);
        return ITERACIONES
                + ":" + Base64.getEncoder().encodeToString(sal)
                + ":" + Base64.getEncoder().encodeToString(hash);
    }

    /** Compara en tiempo constante para no filtrar información por el tiempo de respuesta. */
    public static boolean verificar(String clave, String almacenado) {
        if (clave == null || almacenado == null) {
            return false;
        }
        String[] partes = almacenado.split(":");
        if (partes.length != 3) {
            return false;
        }
        try {
            int iteraciones = Integer.parseInt(partes[0]);
            byte[] sal = Base64.getDecoder().decode(partes[1]);
            byte[] esperado = Base64.getDecoder().decode(partes[2]);
            return MessageDigest.isEqual(esperado, calcular(clave, sal, iteraciones));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static byte[] calcular(String clave, byte[] sal, int iteraciones) {
        PBEKeySpec especificacion = new PBEKeySpec(
                clave.toCharArray(), sal, iteraciones, LONGITUD_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO)
                    .generateSecret(especificacion)
                    .getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", ex);
        } finally {
            especificacion.clearPassword();
        }
    }
}
