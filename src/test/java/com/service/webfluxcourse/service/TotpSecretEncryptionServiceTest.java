package com.service.webfluxcourse.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TotpSecretEncryptionServiceTest {

    // Clé AES 256 bits (32 octets) encodée en Base64 -> valide pour le constructeur
    private static final String VALID_KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private TotpSecretEncryptionService totpSecretEncryptionService(String encodedKey) {
        return new TotpSecretEncryptionService(encodedKey);
    }

    @Test
    @DisplayName("doit chiffrer puis déchiffrer et retrouver le texte original")
    void encryptThenDecryptRoundTrip() {
        // Given
        TotpSecretEncryptionService service = totpSecretEncryptionService(VALID_KEY);
        String secret = "JBSWY3DPEHPK3PXP";

        //When
        String encrypted = service.encrypt(secret);
        String decrypted = service.decrypt(encrypted);

        // Then
        assertThat(encrypted).isNotNull().isNotEqualTo(secret);
        assertThat(decrypted).isEqualTo(secret);

    }

    @Test
    @DisplayName("deux chiffrements du même texte doivent produire des ciphertexts différents(IV aléatoire)")
    void samePlainTextProducesDifferentCipherText() {

        //GIVEN
        TotpSecretEncryptionService service = totpSecretEncryptionService(VALID_KEY);
        String secret = "JBSWY3DPEHPK3PXP";

        // WHEN
        String encrypted = service.encrypt(secret);
        String encrypted2 = service.encrypt(secret);

        //Then
        assertThat(encrypted).isNotEqualTo(encrypted2);
        // Mais les 2 doivent se déchiffer vers le même secret
        assertThat(service.decrypt(encrypted)).isEqualTo(secret);
        assertThat(service.decrypt(encrypted2)).isEqualTo(secret);
    }

    @Test
    @DisplayName("Une clé dont la longueur n'est pas 32 octets doit lever une IllegalArgumentException")
    void invalidKeyLengthThrowsException() {

        //GIVEN: clé de seulement 16 octest
        String shortKey = Base64.getEncoder().encodeToString(new byte[16]);

        // WHEN // THEN
        assertThatThrownBy(() -> totpSecretEncryptionService(shortKey)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("La clé AES doit contenir 256 bits.");

    }

    @Test
    @DisplayName("Le déchiffrement d'un texte corrompu doit lever une exception")
    void decryptTampredCipherTextThrows() {

        // GIVEN
        TotpSecretEncryptionService service = totpSecretEncryptionService(VALID_KEY);
        String secret = "JBSWY3DPEHPK3PXP";
        String encrypted = service.encrypt(secret);

        // WHEN: on corrompt un octet du texte chiffré (après l'IV)
        byte[] decoded = Base64.getDecoder().decode(encrypted);
        decoded[decoded.length - 1] ^= 0xFF; // On inverse le dernier octet
        String tampered = Base64.getEncoder().encodeToString(decoded);

        // THEN: l'authentification GCM doit échouer
        assertThatThrownBy(() -> service.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }


    @Test
    @DisplayName("Lé déchiffrement d'une Base64 invalide doit lever une exception")
    void decryptInvalidBase64Throws() {

        // GIVEN
        TotpSecretEncryptionService service = totpSecretEncryptionService(VALID_KEY);

        //WHEN //THEN
        assertThatThrownBy(() -> service.decrypt("!!!pas-du-base64-valide!!!")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("le chiffrement d'une chaîne vide doit fonctionner")
    void encryptedEmptyStringWorks() {

        // GIVEN
        TotpSecretEncryptionService service = totpSecretEncryptionService(VALID_KEY);

        // WHEN
        String encrypted = service.encrypt("");
        String decrypted = service.decrypt(encrypted);

        // THEN
        assertThat(encrypted).isNotNull();
        assertThat(decrypted).isEmpty();

    }
}