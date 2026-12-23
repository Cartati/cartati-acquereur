# Sécurité de la démonstration

Le socle local de CRT-22 est l'unique émetteur des jetons. Son contrat doit être examiné par B et C avant activation. Les données de démonstration sont fictives. Le transport HTTP sur boucle locale, les clés éphémères et les doubles de test ne constituent pas une configuration bancaire exploitable.

## Connexion et droits

1. La Gateway laisse passer le POST de connexion et retire les en-têtes d'identité envoyés par le client. Le User Service signe un JWT RS256 de 15 minutes. La clé privée PKCS#8 reste dans le processus de ce service.
2. La Gateway vérifie le Bearer avec la clé publique X.509. Elle contrôle la signature, l'émetteur cartati-user-service, l'audience cartati, le sujet UUID, le rôle et l'expiration, puis reconstruit X-User-Id et X-User-Role. Un jeton provisoire ne sert qu'au changement du mot de passe. Il faut ensuite se reconnecter.
3. A utilise [Spring Security Resource Server](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html) avec sa propre vérification de la signature et des claims du socle. Il ignore les en-têtes d'identité libres. Les choix d'algorithme et d'audience s'appuient sur les [recommandations JWT de l'IETF](https://www.rfc-editor.org/rfc/rfc8725.html#section-3). Le login et les mots de passe restent du ressort du User Service.
4. Le portail associe un seul UUID habilité, de rôle CLIENT ou AGENT, à COM-0001. Une configuration vide ferme cet accès. Un rôle ADMIN seul n'accorde aucun droit de caisse. Les lectures et mutations filtrent sur le propriétaire ou sur le commerçant dérivé côté serveur. Un objet d'un autre titulaire est introuvable. L'identifiant ne constitue jamais une autorisation.
5. Le navigateur garde le jeton en mémoire. Seuls la langue et le thème persistent dans le stockage local. L'API utilise une authentification explicite par Bearer, sans session par cookie. En cas de 401, se reconnecter et consulter la commande existante avant toute nouvelle action.

## Ce qui circule et ce qui reste

| Donnée | Usage et limite |
|---|---|
| PAN et expiration | Envoi temporaire à B suivant le schéma Carte. A conserve un masque à six premiers et quatre derniers chiffres ainsi qu'une empreinte HMAC de la commande, du montant, du PAN et de l'expiration. Faire approuver l'exception de transit et la politique de rétention par les équipes |
| CVV et OTP | Contrôle du format et transmission lors de l'opération concernée. Exclus de la base et de l'empreinte. Aucun code bancaire généré par A |
| Mot de passe, clé privée et JWT | Exclus des journaux et des URLs. Les tests génèrent leurs clés. Les exemples de configuration ne contiennent aucune valeur active |
| Montant et commande | Prix du catalogue calculé par le serveur, centimes entiers, UUID par achat. La contrainte unique et les verrous empêchent un deuxième paiement sur la même commande |
| Diagnostics | Statut, transactionId et X-Correlation-Id. Proscrire les traces HTTP détaillées, corps de requête, en-têtes d'autorisation, copies d'écran de saisie et exports réseau |

Ne jamais ajouter un secret à Git, aux variables Angular ou aux images. Garder les fichiers locaux en mode 600 et désactiver le traçage shell. Une rotation de la clé d'empreinte doit tenir compte des anciennes commandes rejouables. Une rotation RSA doit être coordonnée entre les trois processus. En cas d'exposition, suspendre les essais, révoquer les secrets concernés et prévenir les référents via le canal privé de l'équipe.

## Conditions avant une exposition commune

- Limiter l'entrée publique au proxy HTTPS, isoler Eureka, PostgreSQL, Swagger et Actuator. Autoriser seulement les chemins utiles. La route Switch du socle reste à restreindre aux appels internes. L'authentification d'un utilisateur seul ne démontre pas qu'une demande vient de A.
- Valider le transport protégé entre services et l'identité des traitements techniques. Éviter tout accès direct aux services B et C. Une instance Eureka doit être digne de confiance avant de lui transmettre un Bearer et les données de test.
- Le User Service relit l'état du compte. Les autres services peuvent accepter un jeton jusqu'à son expiration après un blocage. Décider du contrôle en ligne, de la rotation et d'une politique de limitation des tentatives avec B et C.
- Valider les habilitations multi-commerçants, la révocation de l'accès au terminal et la procédure de rapprochement des demandes incertaines. Toute correction d'état doit avoir une preuve du Switch.
- Rejouer les [cas 21 à 30](testing.md), inspecter les journaux sans recopier les données sensibles, puis obtenir la revue interéquipes. Aucun audit externe de sécurité ni conformité bancaire n'est revendiqué.
