package com.meplus.ocr.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcrResponseDto {
    private String rawText;
    private String status; // e.g. "SUCCESS", "NO_MATCH"
    private List<OcrMatchDto> matches;
}
