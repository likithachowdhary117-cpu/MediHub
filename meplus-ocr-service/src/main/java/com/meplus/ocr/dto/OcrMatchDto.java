package com.meplus.ocr.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OcrMatchDto {
    private Long medicineId;
    private String medicineName;
    private Integer quantitySuggested;
    private Double confidence;
}
