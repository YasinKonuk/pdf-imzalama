package com.example.pdfsigner.repository;

import com.example.pdfsigner.model.KeyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface KeyRecordRepository extends JpaRepository<KeyRecord, Long> {
}
