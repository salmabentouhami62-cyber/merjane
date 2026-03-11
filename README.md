### Consignes:
* Ignorez les migrations BDD
* Ne pas modifier les classes qui ont un commentaire: `// WARN: Should not be changed during the exercise`
* Pour lancer les tests (depuis le sous-répertoire `api`) :
  * unitaires: `mvnw test`
  * integration: `mvnw integration-test`
  * tous: `mvnw verify`

---

## Refactoring :

 Fix :  Remplacement de `UUID` par `Long`. .

---

 Fix :  Création de l'enum `ProductType`. `Product.type` devient `@Enumerated(EnumType.STRING) ProductType type`.

---

 Fix :  Consolidation en 3 méthodes autonomes et testables unitairement :
- `processNormalProduct(Product)` — décrémente ou notifie le délai
- `processSeasonalProduct(Product)` — gère les 4 cas saisonniers
- `processExpirableProduct(Product)` — décrémente ou notifie l'expiration

Injection par constructeur  remplace `@Autowired` .

---

 Fix :  `OrderService.processOrder(Long orderId)` charge la commande et délègue à `ProductService` via un `switch` sur l'enum.

---

 Fix :  Le controller est réduit à sa responsabilité unique — recevoir la requête HTTP et déléguer à `OrderService`. 12 lignes.

---

### Tests unitaires (11 cas)
 Couverture complète de tous les cas métiers par type : 

| Type | Cas | Comportement attendu |
|---|---|---|
| NORMAL | Stock > 0 | Décrémente available |
| NORMAL | Stock = 0, leadTime > 0 | sendDelayNotification |
| NORMAL | Stock = 0, leadTime = 0 | Aucune action |
| SEASONAL | En saison, stock > 0 | Décrémente available |
| SEASONAL | En saison, stock = 0, délai dans la saison | sendDelayNotification |
| SEASONAL | En saison, stock = 0, délai dépasse la saison | sendOutOfStockNotification |
| SEASONAL | Avant la saison | sendOutOfStockNotification |
| SEASONAL | Après la saison | sendOutOfStockNotification |
| EXPIRABLE | Pas expiré, stock > 0 | Décrémente available |
| EXPIRABLE | Expiré | sendExpirationNotification, available = 0 |
| EXPIRABLE | Pas expiré mais stock = 0 | sendExpirationNotification, available = 0 |

---

### Tests d'intégration (6 cas)
 Fix :  Mise à jour pour utiliser l'enum `ProductType`. Ajout de tests end-to-end via MockMvc couvrant les 3 types. Assertions précises sur l'état du produit après traitement.

<img width="1791" height="292" alt="image" src="https://github.com/user-attachments/assets/1151a114-4fd3-4e97-9566-ef12f74723e8" />

