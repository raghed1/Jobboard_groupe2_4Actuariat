# Atelier 3 : Communication synchrone avec Eureka et OpenFeign

Microservice **candidature** : il permet à un candidat de postuler à une offre d'emploi.

Une candidature relie un candidat et un job, mais ces deux objets n'appartiennent pas à candidature : ils sont stockés par leurs propres microservices. Candidature les demande donc par HTTP avec **OpenFeign**, en retrouvant les services par leur **nom dans Eureka** (aucune URL ni port écrits en dur).

## Architecture

| Composant | Port | Nom Eureka | Rôle | Stockage |
|---|---|---|---|---|
| Eureka Server (Discovery) | 8761 | n/a | Annuaire des services | n/a |
| candidat | 8081 | `CANDIDAT` | Fournisseur : renvoie un candidat par id | H2 |
| job | 8082 | `JOB` | Fournisseur : renvoie une offre par id | MySQL (`job_db`) |
| **candidature** | **8085** | `CANDITATURE` | Consommateur : appelle candidat et job avec OpenFeign | H2 (`candidature_db`) |

### Déroulement d'un appel Feign

1. Le service appelle `candidatClient.findById(1)`.
2. Feign construit la requête avec le nom du service : `GET http://CANDIDAT/mic1/candidates/1`.
3. Spring Cloud LoadBalancer lit le registre Eureka (en cache local) et remplace `CANDIDAT` par l'adresse d'une instance (par exemple `192.168.1.10:8081`).
4. La requête part directement vers l'instance, et la réponse JSON est convertie en DTO Java (`Candidate`).

## Technologies

- Java 17, Spring Boot 3.2.5, Spring Cloud 2023.0.4
- Spring Cloud OpenFeign, Netflix Eureka Client
- Spring Data JPA, H2
- Bean Validation, Lombok
- springdoc-openapi (Swagger UI)

## Structure du projet

```
canditature/src/main/java/esprit/canditature
├── CanditatureApplication.java     @EnableDiscoveryClient + @EnableFeignClients
├── CandidatureRestApi.java         contrôleur REST (/mic3/candidature)
├── OpenApiConfig.java              configuration Swagger
├── FeignClient/
│   ├── CandidatClient.java         @FeignClient(name = "CANDIDAT")
│   └── JobClient.java              @FeignClient(name = "JOB")
├── dto/
│   ├── Candidate.java, Address.java        réponse de CANDIDAT
│   ├── JobDto.java                         réponse de JOB
│   ├── ApplicationRequest.java             corps du POST
│   ├── ApplicationUpdateRequest.java       corps du PUT
│   └── ApplicationResponse.java            réponse (enrichie ou non)
├── entity/Application.java         entité JPA
├── Repository/CandidatureRepository.java
├── Service/
│   ├── ICandidatureService.java
│   └── CandidatureService.java     règles métier 1 à 5
└── exception/
    ├── ResourceNotFoundException.java   404
    ├── ConflictException.java           409
    ├── BadRequestException.java         400
    └── GlobalExceptionHandler.java      erreurs métier et erreurs Feign
```

## Clients OpenFeign

```java
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {
    @GetMapping("/mic1/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}

@FeignClient(name = "JOB")
public interface JobClient {
    @GetMapping("/api/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}
```

Les DTO reprennent exactement les clés du JSON renvoyé par chaque service :

```java
public record Candidate(Long id, String firstname, String lastname, String email, Address address) {}
public record Address(Long id, String street, String houseNumber, String zipCode, Long candidateId) {}
public record JobDto(Long id, String name, String description, Boolean available, LocalDate date) {}
```

## Entité `Application`

| Champ | Type | Remarque |
|---|---|---|
| `id` | Long | Clé primaire auto-incrémentée |
| `candidateId` | Long | Identifiant d'un candidat de CANDIDAT (pas de `@ManyToOne`) |
| `jobId` | Long | Identifiant d'un job de JOB (pas de `@ManyToOne`) |
| `motivation` | String | Obligatoire |
| `applicationDate` | LocalDate | Facultative, date du jour par défaut |

Une contrainte d'unicité porte sur le couple `(candidateId, jobId)`.

## Règles métier (création d'une candidature)

| Règle | Vérification | Code si non respectée |
|---|---|---|
| 1 | Le candidat existe (appel `CandidatClient`) | 404 Not Found |
| 2 | Le job existe (appel `JobClient`) | 404 Not Found |
| 3 | Le job est disponible (`available = true`) | 409 Conflict |
| 4 | Le candidat n'a pas déjà postulé à ce job | 409 Conflict |
| 5 | `applicationDate` n'est pas dans le futur | 400 Bad Request |

## API REST

Base : `http://localhost:8085/mic3/candidature`

| Méthode | URL | Description | Succès |
|---|---|---|---|
| GET | `/candidat/{id}` | Démonstration : récupère un candidat via Feign | 200 |
| GET | `/applications` | Liste des candidatures (filtres optionnels `candidateId`, `jobId`) | 200 |
| GET | `/applications/{id}` | Une candidature enrichie avec le candidat et le job (2 appels Feign) | 200 |
| POST | `/applications` | Postuler à un job (règles 1 à 5) | 201 |
| PUT | `/applications/{id}` | Modifier la motivation ou la date | 200 |
| DELETE | `/applications/{id}` | Retirer une candidature | 204 |

Exemple de corps pour le POST :

```json
{ "candidateId": 1, "jobId": 1, "motivation": "Je suis motivé par ce poste" }
```

Les erreurs sont renvoyées au format `ProblemDetail` (`application/problem+json`) :

```json
{ "type": "about:blank", "title": "Conflit", "status": 409,
  "detail": "Le candidat 1 a deja postule au job 1",
  "instance": "/mic3/candidature/applications" }
```

## Gestion des erreurs distantes

| Situation | Exception | Réponse de candidature |
|---|---|---|
| Candidat ou job introuvable | `FeignException.NotFound` | 404 Not Found |
| Service arrêté ou absent d'Eureka | `RetryableException` / `FeignException` | 503 Service Unavailable |
| Réponse JSON illisible pour le DTO | `DecodeException` | 502 Bad Gateway |

## Configuration (`application.properties`)

```properties
spring.application.name=canditature
server.port=8085
eureka.client.service-url.defaultZone=http://localhost:8761/eureka
eureka.instance.prefer-ip-address=true
spring.cloud.openfeign.client.config.default.logger-level=basic
logging.level.esprit.canditature.FeignClient=DEBUG
```

## Lancement

1. Démarrer **MySQL**. Au premier lancement, exécuter `microservices/job/database/job_db.sql` pour créer les tables et les jobs de test.
2. Démarrer **Discovery** (Eureka, port 8761).
3. Démarrer **candidat** (8081) et **job** (8082).
4. Démarrer **candidature** (8085).
5. Attendre que `CANDIDAT`, `JOB` et `CANDITATURE` apparaissent dans http://localhost:8761 (jusqu'à 30 s).

La base de candidat est en mémoire : après chaque redémarrage, il faut recréer un candidat avec `POST http://localhost:8081/mic1/candidates`.

| Service | Swagger UI |
|---|---|
| candidat | http://localhost:8081/swagger-ui.html |
| job | http://localhost:8082/swagger-ui.html |
| candidature | http://localhost:8085/swagger-ui.html |

## Tests réalisés

| N° | Scénario | Résultat attendu | Résultat obtenu |
|---|---|---|---|
| 1 | Postuler avec un candidat et un job existants | 201 Created | 201 |
| 2 | Postuler une deuxième fois au même job | 409 Conflict | 409 |
| 3 | Fermer le job 2 (`PATCH /api/jobs/2/availability?available=false`) puis postuler | 409 Conflict | 409 |
| 4 | Postuler avec un `candidateId` inexistant (99) | 404 Not Found | |
| 5 | Arrêter candidat, attendre son retrait d'Eureka, puis postuler | 503 Service Unavailable | |

## Captures

**Capture 13.** Les trois services `CANDIDAT`, `JOB` et `CANDITATURE` sont enregistrés et UP dans Eureka.

![Capture 13 : dashboard Eureka](../../docs/13-eureka-candidat-job-canditature.png)

**Capture 14.** Test 1 : la candidature est créée (201), enrichie avec le candidat et le job ; la date du jour est attribuée par défaut.

![Capture 14 : POST 201](../../docs/14-post-201.png)

**Capture 15.** Test 2 : une deuxième candidature au même job est refusée (409).

![Capture 15 : POST 409 déjà postulé](../../docs/15-post-409-doublon.png)

**Capture 16.** Test 3 : candidature à un job fermé refusée (409).

![Capture 16 : POST 409 job fermé](../../docs/16-post-409-job-ferme.png)

**Capture 17.** Test 4 : candidat inexistant (404).

![Capture 17 : POST 404](../../docs/17-post-404.png)

**Capture 18.** Test 5 : candidat arrêté et retiré d'Eureka (503).

![Capture 18 : POST 503](../../docs/18-post-503.png)
