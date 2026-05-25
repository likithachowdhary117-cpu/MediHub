package com.meplus.ocr.controller;

import com.meplus.ocr.dto.OcrResponseDto;
import com.meplus.ocr.service.OcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ocr")
@RequiredArgsConstructor
public class OcrController {

    private final OcrService ocrService;

    @PostMapping("/upload")
    public ResponseEntity<OcrResponseDto> uploadPrescription(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ocrService.processPrescription(file));
    }
}
