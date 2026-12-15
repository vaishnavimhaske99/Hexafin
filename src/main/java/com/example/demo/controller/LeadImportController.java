
package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.dto.LeadImportPreviewDTO;
import com.example.demo.dto.LeadImportResultDTO;
import com.example.demo.service.SmartLeadImportService;

@RestController
@RequestMapping("/api/leads/import")
public class LeadImportController {

    private final SmartLeadImportService smartLeadImportService;

    public LeadImportController(
            SmartLeadImportService smartLeadImportService) {

        this.smartLeadImportService = smartLeadImportService;
    }

    // =====================================
    // FILE VALIDATION
    // =====================================

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a file to upload"
            );
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null ||
                !(fileName.toLowerCase().endsWith(".xlsx")
                || fileName.toLowerCase().endsWith(".xls")
                || fileName.toLowerCase().endsWith(".csv"))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only XLSX, XLS and CSV files are allowed"
            );
        }
    }

    // =====================================
    // SMART IMPORT PREVIEW
    // =====================================

    @PostMapping(
            value = "/preview",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public ResponseEntity<LeadImportPreviewDTO> previewImport(
            @RequestParam("file") MultipartFile file) {

        validateFile(file);

        return ResponseEntity.ok(
                smartLeadImportService.previewImport(file)
        );
    }

    // =====================================
    // SMART IMPORT SAVE RAW LEADS
    // =====================================

    @PostMapping(
            value = "/save-raw",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'TEAM_LEAD')")
    public ResponseEntity<LeadImportResultDTO> saveRawLeads(
            @RequestParam("file") MultipartFile file) {

        validateFile(file);

        return ResponseEntity.ok(
                smartLeadImportService.saveImport(file)
        );
    }
}
