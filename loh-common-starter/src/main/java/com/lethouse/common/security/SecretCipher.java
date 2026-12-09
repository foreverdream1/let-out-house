package com.lethouse.common.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 敏感字段加解密（AES-GCM）。
 *
 * 用法：Agent 的 api_key 落库前 encrypt，取用时 decrypt；接口永不回显明文。
 * 密钥来自环境变量 LOH_SECRET_KEY；未配置时退化为固定开发密钥并打 WARN（生产必须配置）。
 */
@Slf4j
@Component
public class SecretCipher {

    private static final String DEV_FALLBACK = "loh-dev-only-secret-change-me";
    private static final int IV_LEN  =  12;
    private static final int TAG_BITS  =  128;

    private final SecretKeySpec key;
    private final SecureRandom random  =  new SecureRandom();

    public SecretCipher(@Value("${loh.secret-key:}") String rawKey) {
        String seed  =  (rawKey == null || rawKey.isBlank()) ? DEV_FALLBACK : rawKey;
        if (rawKey == null || rawKey.isBlank()) {
            log.warn("未配置 LOH_SECRET_KEY，使用内置开发密钥；生产环境必须配置，否则密钥可被反推");
        }
        try {
            byte[] k = MessageDigest.getInstance("SHA-256").digest(seed.getBytes(StandardCharsets.UTF_8));
            this.key = new SecretKeySpec(k, "AES");
        } catch (Exception e) {
            throw new IllegalStateException("初始化加密密钥失败", e);
        }
    }

    /** 空值返回 null（表示「沿用全局配置」），因此空 key 不会写库 */
    public String encrypt(String plain) {
        if (plain == null || plain.isBlank()) {
            return null;
        }
        try {
            byte[] iv  =  new byte[IV_LEN];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] ct  =  cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out  =  new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(ct, 0, out, iv.length, ct.length);
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException("加密失败", e);
        }
    }

    public String decrypt(String encrypted) {
        if (encrypted == null || encrypted.isBlank()) {
            return null;
        }
        try {
            byte[] all  =  Base64.getDecoder().decode(encrypted);
            byte[] iv  =  new byte[IV_LEN];
            System.arraycopy(all, 0, iv, 0, IV_LEN);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] pt  =  cipher.doFinal(all, IV_LEN, all.length - IV_LEN);
            return new String(pt, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("解密失败（可能是密钥变更），按未配置处理");
            return null;
        }
    }

    /** 展示用掩码：sk-abcd****wxyz */
    public String mask(String encrypted) {
        String plain  =  decrypt(encrypted);
        if (plain == null || plain.isBlank()) {
            return null;
        }
        if (plain.length() <= 8) {
            return "****";
        }
        return plain.substring(0, 4) + "****" + plain.substring(plain.length() - 4);
    }
}
