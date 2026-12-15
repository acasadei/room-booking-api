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

## Sécurité, rôles et comptes de test

L'authentification repose sur **Spring Security** en mode **stateless** via jeton **JWT** (`POST /api/auth/login`), à transmettre dans l'en-tête `Authorization: Bearer <token>`.

### Comptes initialisés au démarrage (`DataInitializer`)

| Utilisateur | Mot de passe | Rôle | Périmètre |
| :--- | :--- | :--- | :--- |
| `admin` | `Admin1234!` | `ROLE_ADMIN` | Gestion des salles (`POST /api/rooms`), consultation, création et annulation de toute réservation |
| `user` | `User1234!` | `ROLE_USER` | Consultation des salles/réservations, création de réservations, annulation de ses propres réservations |

### Règles d'accès et ownership

- **`POST /api/rooms`** : réservé à `ROLE_ADMIN` (`403 Forbidden` pour un `ROLE_USER`).
- **`GET /api/rooms`**, **`GET /api/rooms/{roomId}/bookings`**, **`POST /api/bookings`** : accessibles aux rôles `ROLE_USER` et `ROLE_ADMIN`.
- **`DELETE /api/bookings/{bookingId}`** : autorisé uniquement si l'utilisateur authentifié est l'auteur de la réservation (`booking.createdBy`) ou possède `ROLE_ADMIN` (`403 Forbidden` sinon).

### Connexion et récupération d'un token (`curl`)

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "user",
    "password": "User1234!"
  }'