package com.example.pdfsigner.service;

import com.example.pdfsigner.model.DocumentRecord;
import com.example.pdfsigner.model.KeyRecord;
import com.example.pdfsigner.repository.DocumentRecordRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureInterface;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cms.CMSProcessableByteArray;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.SignerInfoGenerator;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.Calendar;
import java.util.Collections;

@Service
public class PdfSigningService {

    @Autowired
    private DocumentRecordRepository documentRecordRepository;

    public DocumentRecord signPdf(byte[] pdfData, String fileName, KeyRecord keyRecord) throws Exception {
        // Reconstruct keys
        KeyFactory keyFactory = KeyFactory.getInstance("RSA", "BC");
        PrivateKey privateKey = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(keyRecord.getPrivateKey()));
        
        CertificateFactory certFactory = CertificateFactory.getInstance("X.509", "BC");
        X509Certificate certificate = (X509Certificate) certFactory.generateCertificate(new ByteArrayInputStream(keyRecord.getCertificate()));

        try (PDDocument document = Loader.loadPDF(pdfData)) {
            PDSignature signature = new PDSignature();
            signature.setFilter(PDSignature.FILTER_ADOBE_PPKLITE);
            signature.setSubFilter(PDSignature.SUBFILTER_ADBE_PKCS7_DETACHED);
            signature.setName(keyRecord.getSubjectDn());
            signature.setLocation("Online");
            signature.setReason("Document digitally signed.");
            signature.setSignDate(Calendar.getInstance());

            // Create signature options and interface
            SignatureOptions signatureOptions = new SignatureOptions();
            signatureOptions.setPreferredSignatureSize(SignatureOptions.DEFAULT_SIGNATURE_SIZE * 2);
            document.addSignature(signature, new BCSignature(privateKey, certificate), signatureOptions);

            ByteArrayOutputStream signedOutputStream = new ByteArrayOutputStream();
            document.saveIncremental(signedOutputStream);

            // Save to DB
            DocumentRecord documentRecord = new DocumentRecord();
            documentRecord.setDocumentName(fileName);
            documentRecord.setSignerIdentity(keyRecord.getSubjectDn());
            documentRecord.setTimestamp(LocalDateTime.now());
            documentRecord.setFileContent(signedOutputStream.toByteArray());

            return documentRecordRepository.save(documentRecord);
        }
    }

    private static class BCSignature implements SignatureInterface {
        private final PrivateKey privateKey;
        private final X509Certificate certificate;

        public BCSignature(PrivateKey privateKey, X509Certificate certificate) {
            this.privateKey = privateKey;
            this.certificate = certificate;
        }


        @Override
        public byte[] sign(InputStream content) throws java.io.IOException {
            try {
                byte[] buffer = new byte[8 * 1024];
                int bytesRead;
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                while ((bytesRead = content.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }
                byte[] messageBytes = output.toByteArray();

                CMSSignedDataGenerator gen = new CMSSignedDataGenerator();
                ContentSigner sha256Signer = new JcaContentSignerBuilder("SHA256withRSA").setProvider("BC").build(privateKey);
                SignerInfoGenerator signerInfoGenerator = new JcaSignerInfoGeneratorBuilder(
                        new JcaDigestCalculatorProviderBuilder().setProvider("BC").build())
                        .build(sha256Signer, certificate);

                gen.addSignerInfoGenerator(signerInfoGenerator);
                gen.addCertificates(new JcaCertStore(Collections.singletonList(certificate)));
                
                CMSProcessableByteArray msg = new CMSProcessableByteArray(messageBytes);
                CMSSignedData signedData = gen.generate(msg, false);

                return signedData.getEncoded();
            } catch (Exception e) {
                throw new java.io.IOException("Could not sign PDF", e);
            }
        }
    }
}
