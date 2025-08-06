package com.example.app_jadwaltugas;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.OutputStream;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

import javax.crypto.Cipher;

public class RSAHelper {
    private static final String ALGORITHM = "RSA";
    private static final int KEY_SIZE = 2048;
    private static final int MAX_ENCRYPT_BLOCK = (KEY_SIZE / 8) - 11;
    private static final int MAX_DECRYPT_BLOCK = KEY_SIZE / 8;

    public static KeyPair generateKeyPair() throws Exception {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(ALGORITHM);
        keyPairGenerator.initialize(KEY_SIZE);
        return keyPairGenerator.generateKeyPair();
    }

    private static byte[] readFileToBytes(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int len;
            while ((len = fis.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        }
    }

    public static PublicKey loadPublicKey(File file) throws Exception {
        byte[] keyBytes = readFileToBytes(file);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        return keyFactory.generatePublic(spec);
    }

    public static PrivateKey loadPrivateKey(File file) throws Exception {
        byte[] keyBytes = readFileToBytes(file);
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
        return keyFactory.generatePrivate(spec);
    }

    public static void encryptFile(byte[] fileData, File outputFile, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            int inputLen = fileData.length;
            int offSet = 0;
            while (inputLen - offSet > 0) {
                byte[] cache;
                if (inputLen - offSet > MAX_ENCRYPT_BLOCK) {
                    cache = cipher.doFinal(fileData, offSet, MAX_ENCRYPT_BLOCK);
                } else {
                    cache = cipher.doFinal(fileData, offSet, inputLen - offSet);
                }
                fos.write(cache, 0, cache.length);
                offSet += MAX_ENCRYPT_BLOCK;
            }
        }
    }

    public static void decryptFile(File inputFile, OutputStream outputStream, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        try (FileInputStream fis = new FileInputStream(inputFile)) {
            byte[] buffer = new byte[MAX_DECRYPT_BLOCK];
            int len;
            while ((len = fis.read(buffer)) > 0) {
                byte[] decryptedBytes = cipher.doFinal(buffer, 0, len);
                outputStream.write(decryptedBytes);
            }
        }
    }

    public static String generateMd5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(input.getBytes());
            BigInteger no = new BigInteger(1, messageDigest);
            String hashtext = no.toString(16);
            while (hashtext.length() < 32) {
                hashtext = "0" + hashtext;
            }
            return hashtext;
        } catch (Exception e) {
            return String.valueOf(System.currentTimeMillis());
        }
    }
}
