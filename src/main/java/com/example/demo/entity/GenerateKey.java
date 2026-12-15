package com.example.demo.entity;
import java.security.SecureRandom;
import java.util.Base64;

public class GenerateKey {
    public static void main(String[] args) {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);

        String encoded = Base64.getEncoder().encodeToString(key);

        System.out.println("Key: " + encoded);
        System.out.println("Decoded bytes: " +
            Base64.getDecoder().decode(encoded).length);
    }
}