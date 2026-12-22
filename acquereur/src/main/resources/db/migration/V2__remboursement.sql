create table remboursement (
    id uuid primary key,
    paiement_id uuid not null references paiement(id),
    cle uuid not null,
    montant numeric(19,2) not null check (montant > 0),
    cumul_attendu numeric(19,2) not null check (cumul_attendu >= montant),
    cree_le timestamp with time zone not null,
    confirme_le timestamp with time zone,
    refuse boolean not null,
    unique(paiement_id, cle)
);
