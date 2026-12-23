# CARTATI • Rapport technique de l'équipe A

**Projet Web Services et SOA, GI5, ENSA Marrakech, 2026–2027.** Version de travail du 23 décembre 2026 pour Rida et Mouad. Le coordinateur doit recevoir la partie validée au plus tard deux jours avant la remise finale. Aucune date de remise ou validation humaine n'est présumée.

## Problème

Un client a cliqué sur Payer. Le navigateur n'a reçu aucune décision. Une seconde autorisation pourrait créer une opération bancaire en double. A doit conserver une référence consultable, protéger le commerçant contre une livraison sur un état incertain et restituer l'information dès qu'elle devient disponible.

## Responsabilités

```mermaid
flowchart LR
  Client --> Angular
  Commerçant --> Angular
  Angular --> G[Gateway 8080]
  G --> U[User Service 8081]
  G --> A[Acquéreur 8083]
  G -. découverte .-> E[Eureka 8761]
  A -. découverte .-> E
  A --> DB[(cartati_acquereur)]
  A --> B[Switch 8082]
  B -. cible .-> C[Autorisation émetteur 8085]
```

L'équipe A gère les commandes et l'encaissement, puis présente le résultat. L'équipe B sélectionne la banque et déduplique les appels. L'équipe C contrôle la carte, le solde et les plafonds, génère l'OTP et décide. Dans la version locale de B testée, un composant simulé prend cette dernière décision. Le scénario n'établit donc aucune preuve de mouvement bancaire chez C.

## Anatomie d'un paiement

```mermaid
sequenceDiagram
  participant U as Angular via Gateway
  participant A as Acquéreur
  participant D as PostgreSQL
  participant B as Switch
  participant C as Émetteur cible
  U->>A: Produit sélectionné
  A->>D: Commande, prix serveur et propriétaire
  A-->>U: Identifiant commande, total MAD
  U->>A: Commande, centimes et carte transitoire
  A->>D: Verrou commande, contrôle du propriétaire et du prix
  alt Commande déjà traitée
    A-->>U: Paiement connu ou 409 si conflit
  else Première soumission
    A->>D: UUID, état EN_ATTENTE, carte masquée, commit
    A->>B: POST autorisations
    B->>C: Routage et décision
    opt OTP demandé
      C-->>B: OTP_REQUIS
      B-->>A: OTP_REQUIS
      A-->>U: Afficher six chiffres et décompte
      U->>A: Saisie éphémère
      A->>B: POST autorisations/{id}/otp
      B->>C: Vérifier le code
    end
    alt Réponse exploitable
      B-->>A: Décision et même UUID
      A->>D: Transition contrôlée et historique
      A-->>U: Statut et éventuel motif traduit
    else Délai dépassé
      A-->>U: Attente sans promesse de succès
      B->>C: Reversal si timeout émetteur
      U->>A: Consultation bornée
      A->>B: GET transactions/{id}
      B-->>A: Décision tardive ou annulation confirmée
      A->>D: Transition si cohérente
    end
  end
```

Le flux OTP dépend encore d'une opération absente de B. Le [diagramme d'états](business-rules.md) distingue AUTORISEE (réservation), CAPTUREE (inclusion en compensation) et REMBOURSEE (cumul positif). L'espace commerçant ne comptabilise aucune autorisation dans le net.

## Modèle de données et concurrence

```mermaid
erDiagram
  COMMANDE ||--o| PAIEMENT : "une seule initiation"
  PAIEMENT ||--|{ HISTORIQUE : "transitions ordonnées"
  PAIEMENT ||--o{ REMBOURSEMENT : "partiels ou total"
  COMMANDE {
    uuid id PK
    uuid acheteur
    string commercant
    string canal
    decimal montant
    timestamp expire_le
  }
  PAIEMENT {
    uuid id PK
    uuid commande_id UK
    string statut
    string carte_masquee
    string operation
    decimal rembourse
    long version
  }
  HISTORIQUE {
    uuid paiement_id FK
    int rang
    string statut
    timestamp date_heure
    long centimes_rembourses
  }
  REMBOURSEMENT {
    uuid id PK
    uuid paiement_id FK
    uuid cle
    decimal cumul_attendu
    timestamp confirme_le
  }
```

Un verrou sur la ligne de commande sérialise deux clics simultanés. La première transaction SQL se termine avant l'appel réseau. Le second client peut lire EN_ATTENTE pendant l'appel. En cas d'arrêt du processus entre le commit et l'envoi, A peut n'avoir aucune trace correspondante chez B. Les champs de carte n'étant pas conservés, la reprise requiert une investigation sur l'UUID. Aucun rejeu en arrière-plan n'est déclenché.

```mermaid
sequenceDiagram
  participant M as Commerçant
  participant A as Service A
  participant D as Base A
  participant S as Switch
  M->>A: Action sur une transaction
  A->>D: Verrou et contrôle du commerçant
  alt Autorisée
    A->>D: Réserver l'annulation
    A->>S: POST annulation
    S-->>A: Confirmation ou conflit de capture
  else Capturée ou partiellement remboursée
    A->>D: Vérifier clé locale et reste, réserver UUID et cumul
    A->>S: POST remboursements
    S-->>A: État et total remboursé
  end
  A->>D: Vérifier transition et enregistrer le mouvement confirmé
  A-->>M: État courant et opération éventuelle en attente
```

Exemple de soutenance. Sur 1 000 MAD capturés, un premier remboursement de 300 MAD laisse 700 MAD disponibles. Un deuxième remboursement de 800 MAD échoue. Une réémission avec la même clé ne déclenche pas de second crédit. Si la première réponse est perdue, le verrou logique empêche de dépenser deux fois le reste.

## Décisions de conception

| Problème | Option retenue et raison | Autre option étudiée | Conséquence ou limite |
|---|---|---|---|
| Frontières de service non approuvées | Module marchand dans acquereur-service, API routée par le préfixe existant | Service autonome | Extraction possible après accord sur port et routes |
| Reconnaître un double clic initial | Identifiant de commande créé avant saisie, contrainte SQL et verrou bref | UUID créé à chaque requête HTTP | Le client doit conserver le chemin de la commande |
| Utilisateur falsifiable | JWT signé au socle et revalidé localement | Confiance dans un en-tête libre | Clé publique à distribuer et durée de validité à surveiller |
| Retours tardifs | Lecture explicite du journal B et transitions fermées | Retenter le POST ou écouter Kafka | L'état local évolue à la consultation. L'automatisation sans session attend un contrat machine |
| Réservation de remboursement | Une demande en vol par paiement, clé et comparaison du cumul | Plusieurs paiements concurrents sous transaction réseau longue | Moins de parallélisme sur un même paiement, rapprochement manuel en cas d'ambiguïté |
| Cohérence des interfaces | Angular standalone, PrimeNG, ngx-translate, CSS partagé dérivé de Figma | Builds distincts par langue | Une seule application et changement en direct. Diffusion de la bibliothèque à valider |
| Jour comptable | Agrégation SQL sur les transitions en UTC, montants exacts | Somme des paiements créés le jour concerné | Permet le remboursement d'une vente ancienne, dépend du moment de constat local |

## Livraison

```mermaid
flowchart LR
  PR[PR ou main] --> C[Contrats A et B]
  C --> J[Tests H2 et PostgreSQL]
  J --> U[Angular, Vitest et Chromium]
  U --> D[Deux images Docker]
  D --> M{main validée}
  M -->|oui| R[GHCR, SHA et latest]
  R --> G{Accord et environnement}
  G -->|oui| H[Contrôles de santé et version]
  H -->|échec| B[Dernière version saine]
```

La chaîne a été vérifiée par composants sur le poste local. Les [tests](testing.md), les [points à arbitrer](integration-switch.md) et le [suivi des tickets](implementation-progress.md) précisent les limites avant une démonstration intégrée. Les captures, le règlement et la réconciliation réels nécessitent encore le parcours B/C.
