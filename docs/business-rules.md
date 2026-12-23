# Neuf règles transverses • proposition CRT-38 du 23 décembre 2026

Base de discussion pour A, B et C. Références locales du socle à d340c70, [contrat A → B](https://github.com/Cartati/cartati-socle/blob/d340c70/contracts/acquereur-switch.yaml), [types communs](https://github.com/Cartati/cartati-socle/blob/d340c70/contracts/commun.yaml), tous deux en 0.2.0, et §5 du cahier des charges. Relecture interéquipes en attente.

1. **Montant.** Un montant de 8 500,00 MAD devient 850000 centimes entiers signés sur 64 bits. Le calcul et le stockage reposent sur BigDecimal et NUMERIC(19,2). L'acquéreur additionne le produit et la livraison. Le montant du formulaire doit correspondre au prix de la commande. Une valeur nulle, négative, fractionnaire en centimes ou hors capacité est rejetée.
2. **Identité.** La commande existe avant le paiement. Au premier paiement valide, A crée un UUID de transaction. B puis C le conservent. Le MDC distingue cet UUID de la corrélation HTTP, qui change entre deux appels. Un remboursement possède un UUID supplémentaire.
3. **Idempotence.** Une ligne de paiement par commande. A compare une empreinte HMAC liée à la commande, au montant, au numéro et à l'expiration. CVV et OTP sont exclus. Le même achat renvoie l'état connu. Un autre contenu sur cette commande produit un conflit. Le Switch déduplique par transactionId. Deux commandes distinctes restent deux achats.
4. **États.** Conserver les sept états du contrat, dont OTP_REQUIS. Voir le diagramme ci-dessous. Le commerçant de CRT-66 peut annuler une autorisation avant capture. Le Switch peut aussi annuler pendant l'attente ou l'OTP. Un remboursement partiel confirmé laisse la possibilité de compléter le remboursement au moyen du cumul.
5. **Refus.** Une décision REFUSEE est une réponse 200 avec un code parmi SOLDE_INSUFFISANT, CARTE_BLOQUEE, CARTE_EXPIREE, PLAFOND_DEPASSE, OTP_INVALIDE, SUSPICION_FRAUDE, BANQUE_INDISPONIBLE et BIN_INCONNU. Les erreurs techniques ont un code stable et un ProblemDetail. Les libellés sont traduits par A.
6. **Délais.** B attend C 5 s et répond à A en moins de 8 s. A limite chaque appel à B à 10 s, connexion à 2 s, sans répétition automatique du POST. Angular limite une requête à 15 s et Nginx la lecture à 16 s. Sans décision, consulter le Switch. B pilote le reversal. Un OTP expire au bout de 5 min. Seul un retour bancaire confirme l'annulation.
7. **Concurrence.** Verrou de ligne avant création ou réservation, contrainte unique et version JPA. Aucun appel HTTP sous verrou. Une demande de remboursement sans réponse bloque toute nouvelle restitution jusqu'à clarification du cumul. La banque émettrice protège les soldes et provisions.
8. **Confidentialité.** Le format masqué conserve les six premiers et quatre derniers chiffres. Exception à faire confirmer par les trois équipes, le schéma Carte impose le numéro complet pendant la seule requête d'autorisation. A le traite transitoirement. Aucune persistance du PAN complet, du CVV, de l'expiration en clair ou du code OTP. Utiliser uniquement des cartes fictives. Le mot de passe et les jetons ne doivent pas figurer dans les diagnostics.
9. **Temps.** Horodatages ISO 8601 en UTC, suffixe Z. Le relevé porte sur les mouvements constatés entre minuit inclus et le minuit suivant exclu. Un remboursement de J+1 ne réécrit pas le chiffre de J. Le net correspond aux captures diminuées des remboursements confirmés. Les autorisations sont suivies séparément. L'instant de constat local peut différer de la date de compensation du Switch.

## Transitions permises

```mermaid
stateDiagram-v2
  [*] --> EN_ATTENTE
  EN_ATTENTE --> OTP_REQUIS
  EN_ATTENTE --> AUTORISEE
  EN_ATTENTE --> REFUSEE
  EN_ATTENTE --> ANNULEE
  OTP_REQUIS --> AUTORISEE
  OTP_REQUIS --> REFUSEE
  OTP_REQUIS --> ANNULEE
  AUTORISEE --> CAPTUREE
  AUTORISEE --> ANNULEE
  CAPTUREE --> REMBOURSEE
  REMBOURSEE --> REMBOURSEE : partiel supplémentaire
  REFUSEE --> [*]
  ANNULEE --> [*]
```

`operation` est un indicateur local de demande en vol. Il n'étend jamais la liste des statuts. Une lecture identique est sans effet. Une contradiction ou un saut d'état impose une investigation, sans paiement supplémentaire.
