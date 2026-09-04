package com.shivansh.payment_ledger_service.repository;

import com.shivansh.payment_ledger_service.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    List<LedgerEntry> findByPaymentId(Long paymentId);
}