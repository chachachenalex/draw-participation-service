# Plateforme d'Ingestion et de Consultation des Participations aux Tirages (Java / Quarkus)

## 1. Contexte et Objectifs
Cette application backend ingère en temps réel les événements de participation aux tirages depuis **Apache Kafka** (jusqu'à **5 000 000 participations/jour** et **1 000 événements/seconde** en pic), les persiste de manière fiable dans **MongoDB** sous une garantie de livraison **At-Least-Once**, et expose les données de consultation via des **APIs REST** à faible latence.

---

## 2. Choix d'Architecture et Justifications (ADR)

### 2.1 Garantie *At-Least-Once* et Gestion de l'Idempotence
* **Contrôle explicite des offsets Kafka :** L'auto-commit est désactivé (`enable.auto.commit=false`) avec une stratégie `commit-strategy=throttled`. L'offset Kafka n'est acquitté qu'après la persistance effective en base de données, garantissant l'absence de perte de messages en cas de crash ou de *rebalance*.
* **Idempotence en `O(1)` via clé naturelle MongoDB :** Les doublons inhérents au mode *At-Least-Once* sont absorbés nativement en utilisant `participationId` comme identifiant unique MongoDB (`_id`).
    * Lors de l'insertion (`ParticipationRepository.insertIfAbsent`), un doublon lève une `MongoWriteException` (code `11000` - *Duplicate Key*), interceptée proprement pour ignorer le retraitement sans verrou distribué ni lecture préalable (*read-before-write*).

### 2.2 Absorption des Pics de Charge (1 000 événements/sec & 5M/jour)
* **Parallélisme Kafka multi-canaux (`concurrency=6`) :** Configuration de 6 consommateurs indépendants (`mp.messaging.incoming.participations-in.concurrency=6`) avec pré-chargement par lots (`max.poll.records=500`) alignés sur un topic partitionné.
* **Isolation des E/S bloquantes (`@Blocking`) :** Le consommateur est annoté `@Blocking` afin de déporter les écritures synchrones MongoDB sur le pool de *Worker Threads* Quarkus et de ne jamais bloquer l'*Event Loop* Vert.x.
* **Dimensionnement MongoDB :** Pool de connexions dimensionné (`max-pool-size=100`, `min-pool-size=10`) avec `write-concern.w=1` pour maintenir une latence d'écriture inférieure à 2 ms par document.

### 2.3 Modèle de Lecture Pré-Agrégé : CQRS Léger (`draw_stats`)
* **Problématique :** Exécuter des agrégations (`count` ou `$group`) à la volée sur une collection dépassant plusieurs dizaines de millions de documents dégraderait les temps de réponse.
* **Solution retenue :** Maintien d'une collection dédiée `draw_stats` (1 document par `drawId`).
    * **Uniquement** lorsqu'une nouvelle participation est insérée avec succès (non-doublon), les compteurs du tirage sont incrémentés atomiquement via `$inc` + `upsert: true`.
    * L'endpoint `GET /api/v1/draws/{drawId}/stats` répond ainsi en **`O(1)`** (quelques millisecondes).

### 2.4 Modélisation MongoDB et Indexation Ciblée (`MongoIndexInitializer`)
1. **Historique par joueur (`idx_player_date`) :** Index composé `{ playerId: 1, participationDate: -1 }` permettant de servir les requêtes paginées triées par date décroissante directement via l'index.
2. **Gagnants par tirage (`idx_draw_winners_partial`) :** Index composé partiel `{ drawId: 1, participationDate: -1 }` avec filtre `partialFilterExpression: { winner: true }`. Les participations gagnantes représentant une minorité des événements, cet index partiel réduit fortement l'empreinte RAM et accélère les lectures.
3. **Pagination systématique :** Les endpoints de listes imposent une pagination bornée (`page >= 0`, `1 <= size <= 100`).

### 2.5 Résilience, Dead Letter Queue (DLQ) et Observabilité
* **Gestion des messages invalides (*Poison Pills*) :** Les événements malformés ou incomplets sont rejetés dès la validation et routés vers participations-events-dlq (via ParticipationEventSerializer) avec les en-têtes de diagnostic (`dead-letter-reason`), évitant tout blocage de partition.
* **Observabilité native :** Exposition des métriques Prometheus (`/q/metrics` via `quarkus-micrometer-registry-prometheus`) et sondes de santé (`/q/health`).

---

## 3. Lancement et Exécution des Tests

### Prérequis
* **Java 17+** (testé avec OpenJDK 21)
* **Maven 3.9+**
* **Docker / Docker Compose** (uniquement pour l'exécution complète avec Kafka et MongoDB réels)

### Exécuter la suite de tests automatisés (Sans dépendance Docker)
Les tests unitaires et tests de flux complet (via connecteur *SmallRye In-Memory*) s'exécutent en quelques secondes sans infrastructure externe :
```bash
mvn test
```

### Démarrer l'environnement complet (Kafka + MongoDB + Application)
```bash
# 1. Démarrer Kafka (KRaft) et MongoDB
docker compose up -d

# 2. Compiler et lancer le service Quarkus en mode production
mvn package -DskipTests
java -Dquarkus.profile=prod -jar target/quarkus-app/quarkus-run.jar
```

---

## 4. Endpoints REST Exposés (Swagger UI sur `/swagger-ui`)

| Méthode | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/v1/players/{playerId}/participations?page=0&size=20` | Liste paginée des participations d'un joueur |
| `GET` | `/api/v1/draws/{drawId}/winners?page=0&size=20` | Liste paginée des gagnants d'un tirage |
| `GET` | `/api/v1/draws/{drawId}/stats` | Statistiques temps réel (`totalParticipations`, `totalWinners`, `winRatePercent`) |
| `GET` | `/q/metrics` | Métriques Prometheus (latences HTTP, JVM, consommateur Kafka) |

---

## 5. Pistes d'Évolution en Production
* **Rejeu contrôlé de la DLQ (*DLQ Replay*) :** Mise en place d'une alerte Prometheus sur le *lag* de `participations-events-dlq` couplée à un job d'exploitation permettant de réinjecter les événements corrigés (avec compteur de tentatives) dans le topic principal, sécurisé par l'idempotence native en base.
* **Atomicité stricte multi-collections :** Utilisation de transactions MongoDB multi-documents (sur *Replica Set*) ou de *MongoDB Change Streams* pour synchroniser `draw_stats` de manière strictement transactionnelle en cas de crash entre les deux écritures.
* **Rétention et Archivage :** Mise en place d'un index TTL ou d'un archivage froid sur `participations` pour les tirages clôturés depuis plus de *N* mois tout en conservant `draw_stats` indéfiniment.
