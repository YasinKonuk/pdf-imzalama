package com.example.pdfsigner.controller;

import com.example.pdfsigner.model.DocumentRecord;
import com.example.pdfsigner.model.KeyRecord;
import com.example.pdfsigner.repository.DocumentRecordRepository;
import com.example.pdfsigner.service.CryptoKeyService;
import com.example.pdfsigner.service.PdfSigningService;
import com.example.pdfsigner.service.PdfVerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
public class WebViewController {

    @Autowired
    private CryptoKeyService cryptoKeyService;

    @Autowired
    private PdfSigningService pdfSigningService;

    @Autowired
    private PdfVerificationService pdfVerificationService;

    @Autowired
    private DocumentRecordRepository documentRecordRepository;

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("documents", documentRecordRepository.findAll());
        return "dashboard";
    }

    @GetMapping("/keys")
    public String keys(Model model) {
        model.addAttribute("keys", cryptoKeyService.getAllKeys());
        return "keys";
    }

    @PostMapping("/keys/generate")
    public String generateKey(@RequestParam("subjectName") String subjectName, RedirectAttributes redirectAttributes) {
        try {
            cryptoKeyService.generateKeyPairAndCertificate(subjectName);
            redirectAttributes.addFlashAttribute("successMessage", subjectName + " için Anahtar Çifti ve Sertifika başarıyla oluşturuldu.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Anahtar oluşturulurken hata: " + e.getMessage());
        }
        return "redirect:/keys";
    }

    @GetMapping("/share-sign")
    public String shareSign(Model model) {
        model.addAttribute("keys", cryptoKeyService.getAllKeys());
        return "sign";
    }

    @PostMapping("/documents/execute-sign")
    public String executeSign(@RequestParam("file") MultipartFile file,
                              @RequestParam("keyId") Long keyId,
                              RedirectAttributes redirectAttributes) {
        try {
            KeyRecord keyRecord = cryptoKeyService.getKeyById(keyId);
            if (keyRecord == null) {
                throw new IllegalArgumentException("Seçilen Anahtar bulunamadı.");
            }
            pdfSigningService.signPdf(file.getBytes(), file.getOriginalFilename(), keyRecord);
            redirectAttributes.addFlashAttribute("successMessage", "Belge başarıyla imzalandı ve kaydedildi.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Belge imzalanırken hata: " + e.getMessage());
            return "redirect:/share-sign";
        }
        return "redirect:/";
    }

    @GetMapping("/verify")
    public String verify() {
        return "verify";
    }

    @PostMapping("/documents/execute-verify")
    public String executeVerify(@RequestParam("file") MultipartFile file, Model model) {
        try {
            List<PdfVerificationService.VerificationReport> reports = pdfVerificationService.verifyPdf(file.getBytes());
            model.addAttribute("reports", reports);
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Belge doğrulanırken hata: " + e.getMessage());
        }
        return "verify";
    }

    @GetMapping("/documents/download/{id}")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable Long id) {
        Optional<DocumentRecord> docOpt = documentRecordRepository.findById(id);
        if (docOpt.isPresent()) {
            DocumentRecord doc = docOpt.get();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", "signed_" + doc.getDocumentName());
            return new ResponseEntity<>(doc.getFileContent(), headers, HttpStatus.OK);
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/keys/download/{id}")
    public ResponseEntity<byte[]> downloadCertificate(@PathVariable Long id) {
        KeyRecord key = cryptoKeyService.getKeyById(id);
        if (key != null) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", "cert_" + key.getId() + ".cer");
            return new ResponseEntity<>(key.getCertificate(), headers, HttpStatus.OK);
        }
        return ResponseEntity.notFound().build();
    }
}
