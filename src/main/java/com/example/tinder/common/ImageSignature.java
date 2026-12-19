package com.example.tinder.common;

import lombok.experimental.UtilityClass;

/** Kiểm tra file có thật là ảnh không, dựa vào chữ ký ở đầu file (không tin Content-Type client gửi). */
@UtilityClass
public class ImageSignature {

    /** Nhận diện ảnh qua "magic bytes" ở đầu file (đổi đuôi .exe thành .jpg cũng không qua được). */
    public static boolean isImage(byte[] b) {
        return startsWith(b, 0, 0xFF, 0xD8, 0xFF)                                    // JPEG
                || startsWith(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)     // PNG
                || startsWith(b, 0, 'G', 'I', 'F', '8')                              // GIF87a / GIF89a
                || (startsWith(b, 0, 'R', 'I', 'F', 'F') && startsWith(b, 8, 'W', 'E', 'B', 'P')) // WEBP
                || startsWith(b, 0, 'B', 'M');                                       // BMP
    }

    private static boolean startsWith(byte[] data, int offset, int... signature) {
        if (data.length < offset + signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if ((data[offset + i] & 0xFF) != signature[i]) return false;
        }
        return true;
    }
}
