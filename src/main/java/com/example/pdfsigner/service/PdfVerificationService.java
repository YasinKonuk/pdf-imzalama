package com.example.pdfsigner.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.SignerInformationStore;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder;
import org.bouncycastle.util.Store;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Service
public class PdfVerificationService {

    public static class VerificationReport {
        private boolean valid;
        private String signerName;
        private String signDate;
        private String details;

        public VerificationReport(boolean valid, String signerName, String signDate, String details) {
            this.valid = valid;
            this.signerName = signerName;
            this.signDate = signDate;
            this.details = details;
        }

        public boolean isValid() { return valid; }
        public String getSignerName() { return signerName; }
        public String getSignDate() { return signDate; }
        public String getDetails() { return details; }
    }

    public List<VerificationReport> verifyPdf(byte[] pdfData) {
        List<VerificationReport> reports = new ArrayList<>();
        
        try (PDDocument document = Loader.loadPDF(pdfData)) {
            List<PDSignature> signatures = document.getSignatureDictionaries();
            if (signatures.isEmpty()) {
                reports.add(new VerificationReport(false, "Bilinmeyen", "Bilinmeyen", "Belgede dijital imza bulunamadı."));
                return reports;
            }

            for (PDSignature signature : signatures) {
                try {
                    byte[] signedContent = signature.getSignedContent(pdfData);
                    byte[] signatureContent = signature.getContents(pdfData);

                    CMSSignedData cms = new CMSSignedData(new CMSProcessableByteArray(signedContent), signatureContent);
                    Store<X509CertificateHolder> certStore = cms.getCertificates();
                    SignerInformationStore signers = cms.getSignerInfos();
                    Collection<SignerInformation> c = signers.getSigners();
                    
                    boolean sigValid = false;
                    String subjectName = signature.getName() != null ? signature.getName() : "Bilinmeyen İmzalayan";
                    String dateStr = signature.getSignDate() != null ? signature.getSignDate().getTime().toString() : "Bilinmeyen Tarih";
                    
                    for (SignerInformation signer : c) {
                        Collection<X509CertificateHolder> certCollection = certStore.getMatches(signer.getSID());
                        if (!certCollection.isEmpty()) {
                            X509CertificateHolder certHolder = certCollection.iterator().next();
                            if (signer.verify(new JcaSimpleSignerInfoVerifierBuilder().setProvider("BC").build(certHolder))) {
                                sigValid = true;
                                if (subjectName.equals("Bilinmeyen İmzalayan")) {
                                    subjectName = certHolder.getSubject().toString();
                                }
                            }
                        }
                    }

                    if (sigValid) {
                        reports.add(new VerificationReport(true, subjectName, dateStr, "İmza geçerli ve belge bütünlüğü doğrulandı."));
                    } else {
                        reports.add(new VerificationReport(false, subjectName, dateStr, "İmza doğrulaması başarısız oldu. Belge değiştirilmiş olabilir."));
                    }
                } catch (Exception e) {
                    reports.add(new VerificationReport(false, "Hata", "Hata", "İmza işlenirken hata oluştu: " + e.getMessage()));
                }
            }
        } catch (Exception e) {
            reports.add(new VerificationReport(false, "Sistem Hatası", "Sistem Hatası", "PDF belgesi ayrıştırılamadı: " + e.getMessage()));
        }

        return reports;
    }
}
