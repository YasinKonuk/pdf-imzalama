package com.example.pdfsigner.service;

import com.example.pdfsigner.model.KeyRecord;
import com.example.pdfsigner.repository.KeyRecordRepository;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.List;

@Service
public class CryptoKeyService {

    @Autowired
    private KeyRecordRepository keyRecordRepository;

    public KeyRecord generateKeyPairAndCertificate(String subjectName) throws Exception {
        // Generate RSA Key Pair
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA", "BC");
        keyPairGenerator.initialize(2048, new SecureRandom());
        KeyPair keyPair = keyPairGenerator.generateKeyPair();

        // Create X.509 Certificate
        X500Name issuerName = new X500Name("CN=" + subjectName);
        X500Name subjectDN = new X500Name("CN=" + subjectName);
        BigInteger serialNumber = new BigInteger(64, new SecureRandom());
        Date notBefore = new Date(System.currentTimeMillis() - 24 * 60 * 60 * 1000); // Yesterday
        Date notAfter = new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000); // 1 Year

        JcaX509v3CertificateBuilder certBuilder = new JcaX509v3CertificateBuilder(
                issuerName, serialNumber, notBefore, notAfter, subjectDN, keyPair.getPublic());

        ContentSigner contentSigner = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider("BC").build(keyPair.getPrivate());

        X509CertificateHolder certHolder = certBuilder.build(contentSigner);
        X509Certificate cert = new JcaX509CertificateConverter().setProvider("BC").getCertificate(certHolder);

        // Save to Database
        KeyRecord keyRecord = new KeyRecord();
        keyRecord.setSubjectDn("CN=" + subjectName);
        keyRecord.setPrivateKey(keyPair.getPrivate().getEncoded());
        keyRecord.setPublicKey(keyPair.getPublic().getEncoded());
        keyRecord.setCertificate(cert.getEncoded());
        
        return keyRecordRepository.save(keyRecord);
    }

    public List<KeyRecord> getAllKeys() {
        return keyRecordRepository.findAll();
    }
    
    public KeyRecord getKeyById(Long id) {
        return keyRecordRepository.findById(id).orElse(null);
    }
}
