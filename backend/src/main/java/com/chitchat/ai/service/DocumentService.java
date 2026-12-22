package com.chitchat.ai.service;

import com.chitchat.ai.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class DocumentService {
    private static final int MAX_STORED_DOCUMENTS = 200;
    private final Map<String, StoredDocument> documents = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, StoredDocument> eldest) {
                    return size() > MAX_STORED_DOCUMENTS;
                }
            });

    public Map<String, String> upload(String userId, MultipartFile file) {
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a file.");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File exceeds the 10 MB upload limit.");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!filename.endsWith(".pdf") && !filename.endsWith(".txt")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF and TXT files are supported.");
        }
        try {
            String text;
            if (filename.endsWith(".pdf")) {
                try (PDDocument document = Loader.loadPDF(file.getBytes())) {
                    text = new PDFTextStripper().getText(document);
                }
            } else {
                text = new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
            if (text == null || text.isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "No readable text was found in the document.");
            }
            String id = UUID.randomUUID().toString();
            documents.put(id, new StoredDocument(userId, text.substring(0, Math.min(text.length(), 100000))));
            return Map.of("documentId", id, "filename", file.getOriginalFilename(), "characters",
                    String.valueOf(text.length()));
        } catch (IOException | IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded document.");
        }
    }

    public String getDocumentText(String userId, String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return null;
        }
        StoredDocument document = documents.get(documentId);
        if (document == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Uploaded document not found.");
        }
        if (!document.userId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot access this document.");
        }
        return document.text();
    }

    private record StoredDocument(String userId, String text) {}
}
