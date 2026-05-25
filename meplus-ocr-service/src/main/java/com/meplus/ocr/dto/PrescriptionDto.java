package com.meplus.ocr.dto;

import lombok.*;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class PrescriptionDto {
    private String rawText;
    private List<String> detectedMedicines;
    private List<MedicineLineItem> lineItems;
    private String patientName;
    private String doctorName;
    private String prescriptionDate;
    private boolean valid;
    private String message;

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MedicineLineItem {
        private String medicineName;
        private String dosage;
        private String frequency;
        private int quantity;
    }
}
