package com.cartati.acquereur.repository;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import com.cartati.acquereur.domain.Paiement;

public interface Paiements extends JpaRepository<Paiement, UUID>, JpaSpecificationExecutor<Paiement> {
    Optional<Paiement> findByCommandeId(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Paiement p where p.id = :id")
    Optional<Paiement> verrouiller(UUID id);
}
