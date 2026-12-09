package com.tripsync.document;

import com.tripsync.document.service.FileSignatureValidator;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSignatureValidatorTest {

    private boolean check(String type, byte[] bytes) throws IOException {
        return FileSignatureValidator.matches(type, new ByteArrayInputStream(bytes));
    }

    @Test
    void acceptsRealPdfHeader() throws IOException {
        assertTrue(check("application/pdf", "%PDF-1.7 rest".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void rejectsScriptDisguisedAsPdf() throws IOException {
        assertFalse(check("application/pdf", "<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void acceptsPngAndRejectsFakePng() throws IOException {
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        assertTrue(check("image/png", png));
        assertFalse(check("image/png", "not a png".getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    void plainTextMustNotContainNullBytes() throws IOException {
        assertTrue(check("text/plain", "hello trip".getBytes(StandardCharsets.UTF_8)));
        assertFalse(check("text/plain", new byte[]{'a', 0, 'b'}));
    }

    @Test
    void emptyOrUnknownTypesAreRejected() throws IOException {
        assertFalse(check("application/pdf", new byte[0]));
        assertFalse(check("application/x-msdownload", "MZ".getBytes(StandardCharsets.US_ASCII)));
    }
}
