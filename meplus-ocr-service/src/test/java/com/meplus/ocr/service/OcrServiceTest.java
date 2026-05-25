package com.meplus.ocr.service;

import com.meplus.ocr.dto.OcrResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;

class OcrServiceTest {

    @Test
    void processPrescriptionReturnsNoMatchForUnknownText() {
        OcrService service = new OcrService();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "note.txt",
                "text/plain",
                "take rest and drink water".getBytes());

        OcrResponseDto response = service.processPrescription(file);

        assertThat(response.getStatus()).isEqualTo("NO_MATCH");
        assertThat(response.getMatches()).isEmpty();
        assertThat(response.getRawText()).contains("take rest");
    }
}
