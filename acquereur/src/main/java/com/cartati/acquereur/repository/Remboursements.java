package com.cartati.acquereur.repository;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import com.cartati.acquereur.domain.Remboursement;

public interface Remboursements extends JpaRepository<Remboursement, UUID> {
    Optional<Remboursement> findByPaiementIdAndCle(UUID paiementId, UUID cle);
}
