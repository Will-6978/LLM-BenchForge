package com.example.benchforge.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class FileUtil {

    private static final int MAX_CONTEXT_LENGTH = 16000;

    private FileUtil() {
    }

    public static String readFile(Path path) throws IOException {
        return Files.readString(path);
    }

    public static String readMultipartFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件为空");
        }
        String filename = file.getOriginalFilename();
        if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
            return extractPdfText(file.getInputStream());
        }
        return sanitizeAndLimit(new String(file.getBytes(), detectCharset(filename)));
    }

    private static Charset detectCharset(String filename) {
        // 简化：目前直接返回 UTF-8，可扩展基于文件后缀做编码探测
        return StandardCharsets.UTF_8;
    }

    private static String extractPdfText(InputStream inputStream) throws IOException {
        try (PDDocument document = PDDocument.load(inputStream)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);
            return sanitizeAndLimit(text);
        }
    }

    private static String sanitizeAndLimit(String content) {
        if (content == null) {
            return null;
        }
        String sanitized = content.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").trim();
        if (sanitized.length() > MAX_CONTEXT_LENGTH) {
            return sanitized.substring(0, MAX_CONTEXT_LENGTH);
        }
        return sanitized;
    }
}
