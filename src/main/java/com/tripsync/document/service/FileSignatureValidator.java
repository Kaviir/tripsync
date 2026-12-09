package com.tripsync.document.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Checks that the first bytes of an upload really match the declared content type,
 * because the Content-Type header is controlled by the client.
 */
public final class FileSignatureValidator {
    private static final int HEADER_SIZE = 512;

    private FileSignatureValidator(){
    }

    public static boolean matches(String contentType, InputStream in) throws IOException {
        byte[] header = in.readNBytes(HEADER_SIZE);
        return matches(contentType, header);
    }

    static boolean matches(String contentType, byte[] header){
        if (contentType == null || header.length == 0){
            return false;
        }
        return switch (contentType) {
            case "application/pdf" -> startsWith(header, "%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "image/jpeg" -> startsWith(header, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            case "image/png" -> startsWith(header,
                    new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            case "image/webp" -> header.length >= 12
                    && startsWith(header, "RIFF".getBytes(StandardCharsets.US_ASCII))
                    && Arrays.equals(Arrays.copyOfRange(header, 8, 12), "WEBP".getBytes(StandardCharsets.US_ASCII));
            case "application/msword" -> startsWith(header,
                    new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1});
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" ->
                    startsWith(header, new byte[]{0x50, 0x4B, 0x03, 0x04});
            case "text/plain" -> isProbablyText(header);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] data, byte[] prefix){
        if (data.length < prefix.length){
            return false;
        }
        for (int i = 0; i < prefix.length; i++){
            if (data[i] != prefix[i]){
                return false;
            }
        }
        return true;
    }

    private static boolean isProbablyText(byte[] data){
        for (byte b : data){
            if (b == 0){
                return false;
            }
        }
        return true;
    }
}
