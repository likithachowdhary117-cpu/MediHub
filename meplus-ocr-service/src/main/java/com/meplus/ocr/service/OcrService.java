package com.meplus.ocr.service;

import com.meplus.ocr.dto.OcrMatchDto;
import com.meplus.ocr.dto.OcrResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OcrService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${services.inventory.url:http://localhost:8082}")
    private String inventoryServiceUrl;

    // Simulated dictionary of keyword mappings for prescription processing demonstration
    private static final Map<String, Integer> POPULAR_MEDICINES = Map.of(
            "dolo", 10,
            "dolo 650", 15,
            "paracetamol", 20,
            "aspirin", 10,
            "ibuprofen", 12,
            "amoxicillin", 14
    );

    public OcrResponseDto processPrescription(MultipartFile file) {
        log.info("Processing uploaded prescription file: {}", file.getOriginalFilename());
        
        StringBuilder rawTextBuilder = new StringBuilder();
        List<OcrMatchDto> matches = new ArrayList<>();

        try {
            // Read simulated text contents of the uploaded file if it's a text file
            // Otherwise, we read metadata and filename to match popular terms
            String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase() : "";
            rawTextBuilder.append("Uploaded file name: ").append(filename).append("\n");

            if (file.getContentType() != null && file.getContentType().startsWith("text/")) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        rawTextBuilder.append(line).append(" ");
                    }
                }
            } else {
                // If it is an image, we simulate text content extraction from OCR by scanning standard keywords from filename
                rawTextBuilder.append("[OCR Scan] Found handwriting keywords:\n");
                for (String key : POPULAR_MEDICINES.keySet()) {
                    if (filename.contains(key)) {
                        rawTextBuilder.append("Found Rx: ").append(key.toUpperCase()).append("\n");
                    }
                }
            }

            String scanContent = rawTextBuilder.toString().toLowerCase();

            // Match extracted text with inventory service database
            for (Map.Entry<String, Integer> entry : POPULAR_MEDICINES.entrySet()) {
                String medicineKey = entry.getKey();
                if (scanContent.contains(medicineKey)) {
                    // Query inventory service to verify medicine existence and retrieve correct ID
                    try {
                        String targetUrl = inventoryServiceUrl + "/api/medicines/search?name=" + medicineKey;
                        log.info("Checking medicine availability with url: {}", targetUrl);
                        
                        ResponseEntity<Map> response = restTemplate.getForEntity(targetUrl, Map.class);
                        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                            Map<String, Object> body = response.getBody();
                            
                            Number idVal = (Number) body.get("id");
                            String name = (String) body.get("name");
                            
                            matches.add(OcrMatchDto.builder()
                                    .medicineId(idVal.longValue())
                                    .medicineName(name)
                                    .quantitySuggested(entry.getValue())
                                    .confidence(0.96)
                                    .build());
                        }
                    } catch (Exception ex) {
                        log.warn("Could not find matching medicine in database for key {}: {}", medicineKey, ex.getMessage());
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error processing OCR prescription simulation", e);
            throw new RuntimeException("Failed to scan prescription prescription image", e);
        }

        return OcrResponseDto.builder()
                .rawText(rawTextBuilder.toString())
                .status(matches.isEmpty() ? "NO_MATCH" : "SUCCESS")
                .matches(matches)
                .build();
    }
}
