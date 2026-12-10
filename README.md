# Room Booking API

API REST de réservation de salles développée avec **Java 21**, **Spring Boot 4.x** et **Spring Data JPA**.

## Prérequis

- **Java** : JDK 17 ou JDK 21 installé (`java -version`)
- **Build** : Wrapper Maven (`./mvnw`) ou Gradle (`./gradlew`) inclus dans le dépôt
- **Docker** (optionnel pour PostgreSQL) : Docker Engine et Docker Compose (`docker compose version`)

## Démarrage et tests

### Lancer les tests automatisés (H2 en mémoire)

```bash
./mvnw test