/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.radicall.radsync.util;

import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * @todo make methods static
 *
 * @author Warren - Work
 */
public class SecurityUtil {

    static Logger logger = LogManager.getLogger();

    private final String SECRET_KEY = "XfPwlN0DyG3ufSOhKZx7/MdjEmrGhPlyyV6CwrPP+Ew=";
    private final String SALT = "vFcDlmqBCAYaETlhoTUeUGPawNCcvQHpYqrRNK/k4ww=";

    public String encrypt(String strToEncrypt) {
        if (strToEncrypt != null) {
            if (!"".equals(strToEncrypt)) {
                try {
                    byte[] iv = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
                    IvParameterSpec ivspec = new IvParameterSpec(iv);
                    SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                    KeySpec spec = new PBEKeySpec(SECRET_KEY.toCharArray(), SALT.getBytes(), 65536, 256);
                    SecretKey tmp = factory.generateSecret(spec);
                    SecretKeySpec secretKey = new SecretKeySpec(tmp.getEncoded(), "AES");
                    Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
                    cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivspec);
                    return Base64.getEncoder()
                            .encodeToString(
                                    cipher.doFinal(
                                            strToEncrypt.getBytes(StandardCharsets.UTF_8)
                                    )
                            );
                } catch (NoSuchAlgorithmException
                        | InvalidKeySpecException
                        | NoSuchPaddingException
                        | InvalidKeyException
                        | InvalidAlgorithmParameterException
                        | IllegalBlockSizeException
                        | BadPaddingException e) {
                    logger.error("encryption error\n" + e.getMessage(), e);
                }
            }
        }
        return "";
    }

    public String decrypt(String strToDecrypt) {
        if (strToDecrypt != null) {
            if (!"".equals(strToDecrypt)) {
                try {
                    byte[] iv = {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
                    IvParameterSpec ivspec = new IvParameterSpec(iv);
                    SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                    KeySpec spec = new PBEKeySpec(SECRET_KEY.toCharArray(), SALT.getBytes(), 65536, 256);
                    SecretKey tmp = factory.generateSecret(spec);
                    SecretKeySpec secretKey = new SecretKeySpec(tmp.getEncoded(), "AES");
                    Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5PADDING");
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, ivspec);
                    return new String(cipher.doFinal(Base64.getDecoder().decode(strToDecrypt)));
                } catch (NoSuchAlgorithmException | InvalidKeySpecException | NoSuchPaddingException | InvalidKeyException | InvalidAlgorithmParameterException | IllegalBlockSizeException | BadPaddingException e) {
                    logger.error("decryption error\n" + e.getMessage(), e);
                }
            }
        }
        return "";
    }
}
