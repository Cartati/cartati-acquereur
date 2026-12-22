create table commande (
    id uuid primary key,
    acheteur uuid not null,
    commercant varchar(64) not null,
    produit varchar(48) not null,
    terminal varchar(48),
    canal varchar(16) not null check (canal in ('EN_LIGNE','TPE')),
    montant numeric(19,2) not null check (montant > 0),
    cree_le timestamp with time zone not null,
    expire_le timestamp with time zone not null
);
create index commande_commercant on commande(commercant, id);
create table paiement (
    id uuid primary key,
    commande_id uuid not null unique references commande(id),
    carte_masquee varchar(19) not null check (carte_masquee like '%*%'),
    empreinte varchar(64) not null,
    statut varchar(20) not null check (statut in ('EN_ATTENTE','OTP_REQUIS','AUTORISEE','REFUSEE','ANNULEE','CAPTUREE','REMBOURSEE')),
    code_refus varchar(64),
    numero_autorisation varchar(6),
    cree_le timestamp with time zone not null,
    maj_le timestamp with time zone not null,
    otp_fin timestamp with time zone,
    consulter_apres timestamp with time zone not null,
    operation varchar(32),
    operation_id uuid,
    rembourse numeric(19,2) not null check (rembourse >= 0),
    version bigint not null
);
create index paiement_date on paiement(cree_le);
create index paiement_statut on paiement(statut, cree_le);
create table historique (
    paiement_id uuid not null references paiement(id),
    rang integer not null,
    statut varchar(20) not null,
    date_heure timestamp with time zone not null,
    origine varchar(32) not null,
    centimes_rembourses bigint not null,
    primary key(paiement_id, rang)
);
create index historique_date on historique(date_heure, paiement_id);
