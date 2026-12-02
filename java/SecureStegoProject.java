/*
=========================================================
 Secure Steganography + RSA + Watermarking Project
 Java Core Logic
=========================================================

FEATURES:
1. RSA Key Generation
2. RSA Encrypt / Decrypt
3. AES-GCM Encryption
4. LSB Image Steganography
5. Image Watermarking

REQUIRED:
- Java 17+
- No external libraries needed
=========================================================
*/

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.nio.ByteBuffer;
import java.util.Base64;
import javax.imageio.ImageIO;

public class SecureStegoProject {

    // =====================================================
    // RSA SECTION
    // =====================================================

    // OAEP padding instead of the provider default (PKCS#1 v1.5)
    private static final String RSA_TRANSFORMATION = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding";

    public static KeyPair generateRSAKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);

        return generator.generateKeyPair();
    }

    public static String rsaEncrypt(String message, PublicKey publicKey) throws Exception {

        Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);

        byte[] encrypted = cipher.doFinal(message.getBytes(StandardCharsets.UTF_8));

        return Base64.getEncoder().encodeToString(encrypted);
    }

    public static String rsaDecrypt(String encryptedMessage, PrivateKey privateKey) throws Exception {

        Cipher cipher = Cipher.getInstance(RSA_TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, privateKey);

        byte[] decrypted = cipher.doFinal(
                Base64.getDecoder().decode(encryptedMessage));

        return new String(decrypted, StandardCharsets.UTF_8);
    }

    // =====================================================
    // AES-GCM ENCRYPTION
    // =====================================================

    // Authenticated encryption; a fresh random 12-byte IV is
    // generated per message and stored in front of the ciphertext.
    private static final String AES_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    public static SecretKey generateAESKey() throws Exception {

        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(256);

        return generator.generateKey();
    }

    public static String aesEncrypt(String message, SecretKey secretKey) throws Exception {

        byte[] iv = new byte[GCM_IV_BYTES];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);

        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_BITS, iv));

        byte[] encrypted = cipher.doFinal(message.getBytes(StandardCharsets.UTF_8));

        byte[] output = ByteBuffer.allocate(iv.length + encrypted.length)
                .put(iv)
                .put(encrypted)
                .array();

        return Base64.getEncoder().encodeToString(output);
    }

    public static String aesDecrypt(String encryptedMessage, SecretKey secretKey) throws Exception {

        byte[] input = Base64.getDecoder().decode(encryptedMessage);

        Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);

        cipher.init(Cipher.DECRYPT_MODE, secretKey,
                new GCMParameterSpec(GCM_TAG_BITS, input, 0, GCM_IV_BYTES));

        byte[] decrypted = cipher.doFinal(input, GCM_IV_BYTES, input.length - GCM_IV_BYTES);

        return new String(decrypted, StandardCharsets.UTF_8);
    }

    // =====================================================
    // WATERMARKING
    // =====================================================

    public static void addWatermark(
            String inputImage,
            String outputImage,
            String watermarkText) throws Exception {

        BufferedImage image = ImageIO.read(new File(inputImage));

        Graphics2D g2d = image.createGraphics();

        g2d.setFont(new Font("Arial", Font.BOLD, 40));

        g2d.setColor(new Color(255, 255, 255, 120));

        FontMetrics metrics = g2d.getFontMetrics();

        // Bottom-right corner, kept inside the image
        int x = Math.max(10, image.getWidth() - metrics.stringWidth(watermarkText) - 20);
        int y = Math.max(metrics.getAscent(), image.getHeight() - 40);

        g2d.drawString(watermarkText, x, y);

        g2d.dispose();

        ImageIO.write(image, "png", new File(outputImage));

        System.out.println("Watermark Added Successfully!");
    }

    // =====================================================
    // STEGANOGRAPHY (LSB)
    // =====================================================

    public static void hideMessage(
            String imagePath,
            String outputPath,
            String secretMessage) throws Exception {

        BufferedImage image = ImageIO.read(new File(imagePath));

        byte[] messageBytes = secretMessage.getBytes(StandardCharsets.UTF_8);

        int messageLength = messageBytes.length;

        int width = image.getWidth();

        int height = image.getHeight();

        // One bit per pixel (blue channel LSB)
        if ((long) messageLength * 8 > (long) width * height) {
            throw new IllegalArgumentException(
                    "Message too long: needs " + (messageLength * 8L)
                            + " pixels, image has " + ((long) width * height));
        }

        int messageIndex = 0;
        int bitIndex = 0;

        outerLoop: for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {

                int pixel = image.getRGB(x, y);

                int alpha = (pixel >> 24) & 0xff;
                int red = (pixel >> 16) & 0xff;
                int green = (pixel >> 8) & 0xff;
                int blue = pixel & 0xff;

                if (messageIndex < messageLength) {

                    int bit = (messageBytes[messageIndex] >> (7 - bitIndex)) & 1;

                    blue = (blue & 0xFE) | bit;

                    bitIndex++;

                    if (bitIndex == 8) {
                        bitIndex = 0;
                        messageIndex++;
                    }

                } else {
                    break outerLoop;
                }

                int newPixel = (alpha << 24) |
                        (red << 16) |
                        (green << 8) |
                        blue;

                image.setRGB(x, y, newPixel);
            }
        }

        ImageIO.write(image, "png", new File(outputPath));

        System.out.println("Message Hidden Successfully!");
    }

    // =====================================================
    // EXTRACT MESSAGE
    // =====================================================

    public static String extractMessage(
            String imagePath,
            int messageLength) throws Exception {

        BufferedImage image = ImageIO.read(new File(imagePath));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        int width = image.getWidth();

        int height = image.getHeight();

        int currentByte = 0;
        int bitCount = 0;

        int extractedBytes = 0;

        outerLoop: for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {

                int pixel = image.getRGB(x, y);

                int blue = pixel & 0xff;

                int bit = blue & 1;

                currentByte = (currentByte << 1) | bit;

                bitCount++;

                if (bitCount == 8) {

                    baos.write(currentByte);

                    extractedBytes++;

                    bitCount = 0;
                    currentByte = 0;

                    if (extractedBytes == messageLength) {
                        break outerLoop;
                    }
                }
            }
        }

        return baos.toString(StandardCharsets.UTF_8.name());
    }

    // =====================================================
    // MAIN METHOD
    // =====================================================

    public static void main(String[] args) {

        // Usage: java SecureStegoProject [input-image]
        String inputImage = args.length > 0 ? args[0] : "input.png";

        try {

            // ==========================
            // RSA
            // ==========================

            KeyPair keyPair = generateRSAKeys();

            String originalMessage = "Hello Secure World";

            String encryptedRSA = rsaEncrypt(originalMessage, keyPair.getPublic());

            String decryptedRSA = rsaDecrypt(encryptedRSA, keyPair.getPrivate());

            System.out.println("RSA Encrypted:");
            System.out.println(encryptedRSA);

            System.out.println("\nRSA Decrypted:");
            System.out.println(decryptedRSA);

            // ==========================
            // AES
            // ==========================

            SecretKey aesKey = generateAESKey();

            String aesEncrypted = aesEncrypt(originalMessage, aesKey);

            String aesDecrypted = aesDecrypt(aesEncrypted, aesKey);

            System.out.println("\nAES Encrypted:");
            System.out.println(aesEncrypted);

            System.out.println("\nAES Decrypted:");
            System.out.println(aesDecrypted);

            // ==========================
            // WATERMARK
            // ==========================

            addWatermark(
                    inputImage,
                    "watermarked.png",
                    "© SecureProject");

            // ==========================
            // STEGANOGRAPHY
            // ==========================

            String secretMessage = "Hidden Secret Message";

            hideMessage(
                    inputImage,
                    "stego.png",
                    secretMessage);

            int secretLength = secretMessage.getBytes(StandardCharsets.UTF_8).length;

            String extracted = extractMessage("stego.png", secretLength);

            System.out.println("\nExtracted Message:");
            System.out.println(extracted);

        } catch (Exception e) {

            e.printStackTrace();
        }
    }
}