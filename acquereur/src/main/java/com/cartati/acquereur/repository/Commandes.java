package com.cartati.acquereur.repository;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import com.cartati.acquereur.domain.Commande;

public interface Commandes extends JpaRepository<Commande, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Commande> findByIdAndAcheteur(UUID id, UUID acheteur);
}
