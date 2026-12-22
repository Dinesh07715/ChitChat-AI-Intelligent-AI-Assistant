package com.chitchat.ai.service;

import com.chitchat.ai.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentServiceTest {
    private final DocumentService service = new DocumentService();

    @Test
    void storesAndRestrictsUploadedTextByOwner() {
        String text = "Quarterly project notes";
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", text.getBytes(StandardCharsets.UTF_8));

        Map<String, String> result = service.upload("user-1", file);

        assertEquals(text, service.getDocumentText("user-1", result.get("documentId")));
        ApiException exception = assertThrows(ApiException.class,
                () -> service.getDocumentText("user-2", result.get("documentId")));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

    @Test
    void rejectsUnsupportedFilesWithBadRequest() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.docx", "application/octet-stream", new byte[]{1, 2, 3});

        ApiException exception = assertThrows(ApiException.class, () -> service.upload("user-1", file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void rejectsMalformedPdfWithBadRequestInsteadOfServerError() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "not a PDF".getBytes(StandardCharsets.UTF_8));

        ApiException exception = assertThrows(ApiException.class, () -> service.upload("user-1", file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }
}
