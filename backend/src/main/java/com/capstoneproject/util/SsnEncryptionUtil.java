package com.capstoneproject.util;

import com.capstoneproject.exception.SsnEncryptionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.logging.Level;
import java.util.logging.Logger;

@Component
public class SsnEncryptionUtil {

    private static final Logger LOGGER = Logger.getLogger(SsnEncryptionUtil.class.getName());
    private static final String ALGORITHM = "AES";

    private final SecretKeySpec secretKey;

    public SsnEncryptionUtil(@Value("${ssn.encryption.key}") String encryptionKey) {
        byte[] keyBytes = encryptionKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new IllegalArgumentException(
                    "SSN encryption key must be exactly 16, 24, or 32 characters long.");
        }
        this.secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
    }

    public String encrypt(String plainText) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Failed to encrypt SSN", ex);
            throw new SsnEncryptionException("Failed to encrypt SSN.", ex);
        }
    }

    public String decrypt(String encryptedText) {
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedText));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Failed to decrypt SSN", ex);
            throw new SsnEncryptionException("Failed to decrypt SSN.", ex);
        }
    }
}
