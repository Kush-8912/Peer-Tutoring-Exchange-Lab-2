# Peer Tutoring Exchange — Spring Boot Lab 02

A directory of tutors (**TutorProfile**) and their tutoring offers (**TutoringOffer**). Each module has a REST
controller, a service and a Spring Data JPA repository, and the APIs take and return DTOs only.
The data is stored in MySQL.

- Base package: `edu.sst.peertutoringexchange`
- Entry point: `edu.sst.peertutoringexchange.PeerTutoringExchangeApplication`
- Stack: Java 21, Spring Boot 4.1.3 (Web MVC, Data JPA, Validation), MySQL 8+, H2 (tests only)

```
src/main/java/edu/sst/peertutoringexchange
├── PeerTutoringExchangeApplication.java
├── controller/   TutorProfileController, TutoringOfferController
├── service/      TutorProfileService, TutoringOfferService (+ Tags helper)
├── repository/   TutorProfileRepository, TutoringOfferRepository
├── entity/       TutorProfile, TutoringOffer
└── dto/          *CreateRequest, *ReplaceRequest, *PatchRequest, *Response
```

## 1. Setup and database

**Prerequisites:** JDK 21 or newer, and a running MySQL server. Maven is not needed because the `./mvnw` wrapper is included.

1. Start MySQL. On macOS with Homebrew, run `brew services start mysql`.
2. You don't need to create the schema yourself. The JDBC URL has `createDatabaseIfNotExist=true`, so the
   `peer_tutoring_exchange` database is created on first start. Hibernate (`ddl-auto=update`) then creates the tables:
   - `tutor_profiles` (id PK auto-increment, name, **email UNIQUE**, bio)
   - `tutor_profile_tags` (profile_id FK, tag)
   - `tutoring_offers` (id PK auto-increment, title, description, **owner_id FK → tutor_profiles.id NOT NULL**)
   - `tutoring_offer_tags` (offer_id FK, tag)
3. The defaults are `root` with an empty password on `localhost:3306`. You can override them with environment variables:

   ```bash
   export DB_URL='jdbc:mysql://localhost:3306/peer_tutoring_exchange?createDatabaseIfNotExist=true&serverTimezone=UTC'
   export DB_USERNAME=root
   export DB_PASSWORD=secret
   ```
4. Run the app:

   ```bash
   ./mvnw spring-boot:run
   # or
   ./mvnw package && java -jar target/peer-tutoring-exchange-0.0.1-SNAPSHOT.jar
   ```
   The API is served at `http://localhost:8080`.
5. Run the tests. They use an in-memory H2 database, so MySQL does not need to be running:

   ```bash
   ./mvnw test
   ```

To start with a clean database, run `mysql -uroot -e "DROP DATABASE peer_tutoring_exchange"`.

## 2. Data model

| Entity | Fields |
|---|---|
| `TutorProfile` | `Long id` (generated), `String name`, `String email` (unique, stored lower-case), `String bio`, `Set<String> tags`, `List<TutoringOffer> offers` (`@OneToMany(mappedBy = "owner")`) |
| `TutoringOffer` | `Long id` (generated), `String title`, `String description` (topic and learner level), `Set<String> tags`, `TutorProfile owner` (`@ManyToOne(optional = false)`, column `owner_id`) |

- JPA persists the relationship as a real foreign key. A profile owns many listings, and every listing has to
  reference an existing profile. The service checks this and returns 404 when the profile doesn't exist.
- Tags are `@ElementCollection`s. They are trimmed, lower-cased and de-duplicated before saving.

### Repositories

| Repository | Method | How it works |
|---|---|---|
| `TutorProfileRepository` | `findByEmailIgnoreCase(String)` | Derived query, used for the unique-email check |
| `TutorProfileRepository` | `findDistinctByTag(String)` | `select distinct p from TutorProfile p join p.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findDistinctByTag(String)` | `select distinct o from TutoringOffer o join o.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findByOwner_Id(Long)` | Derived query on the `owner` relationship |

The JPQL uses bound named parameters (`:tag`). The tag has to match in full, ignoring case, so `jav` does **not** match `java`.
`distinct` makes each record appear only once. The repositories reuse the inherited `save`, `findById`, `findAll` and `existsById`.

## 3. Endpoints

All request and response bodies are JSON.

### Profiles: `/api/profiles` (`TutorProfileController`)

| HTTP | Path | Method | Body → Response |
|---|---|---|---|
| POST | `/api/profiles` | `create` | `TutorProfileCreateRequest` → **201** `TutorProfileResponse` |
| GET | `/api/profiles` | `findAll` | → 200 `TutorProfileResponse[]` |
| GET | `/api/profiles/{id}` | `findById` | → 200 / 404 |
| PUT | `/api/profiles/{id}` | `replace` | `TutorProfileReplaceRequest` → 200 / 400 / 404 / 409 |
| PATCH | `/api/profiles/{id}` | `patch` | `TutorProfilePatchRequest` → 200 / 400 / 404 / 409 |
| GET | `/api/profiles/search?tag=java` | `searchByTag` | → 200 (`[]` when nothing matches) |

### Listings: `/api/listings` (`TutoringOfferController`)

| HTTP | Path | Method | Body → Response |
|---|---|---|---|
| POST | `/api/listings` | `create` | `TutoringOfferCreateRequest` → **201** / 400 / 404 (unknown owner) |
| GET | `/api/listings` | `findAll` | → 200 |
| GET | `/api/listings/{id}` | `findById` | → 200 / 404 |
| PUT | `/api/listings/{id}` | `replace` | `TutoringOfferReplaceRequest` → 200 / 400 / 404 |
| PATCH | `/api/listings/{id}` | `patch` | `TutoringOfferPatchRequest` → 200 / 400 / 404 |
| GET | `/api/listings/search?tag=collections` | `searchByTag` | → 200 (`[]` when nothing matches) |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | → 200 (`[]` when the owner has no listings) / 404 (unknown owner) |

Every controller method calls the service method with the same name. Errors are returned as Spring's default error body,
with `spring.web.error.include-message=always` so the reason is included. The lab asks for no global error handler, so
there isn't one. The services throw `ResponseStatusException` instead.

| Status | When |
|---|---|
| 400 | Bean Validation fails (`@Valid`), a path id is not numeric, or the search `tag` is blank |
| 404 | The profile or listing doesn't exist, or the owner doesn't exist (create/replace/patch listing, by-owner) |
| 409 | The contact email is already used by another profile (compared without case) |

### Examples (curl)

```bash
# Create the sample profile
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'
# → 201 {"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}

# Create the sample listing under that profile
curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}'
# → 201 {"id":1,"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1,"ownerName":"Asha Rao"}

# Find each record by tag, then get the listing through its owner
curl 'localhost:8080/api/profiles/search?tag=java'
curl 'localhost:8080/api/listings/search?tag=collections'
curl localhost:8080/api/listings/by-owner/1

# Partial update
curl -X PATCH localhost:8080/api/profiles/1 -H 'Content-Type: application/json' \
  -d '{"bio":"Teaches Java and DSA to beginners"}'
```

## 4. DTO decisions

| DTO | Fields | Why |
|---|---|---|
| `TutorProfileCreateRequest` | `name`*, `email`*, `bio`, `tags` | No `id`, because the database generates it. Email must be valid; bio and tags are optional. |
| `TutorProfileReplaceRequest` | `name`*, `email`*, `bio`, `tags`* | PUT sends the **full editable state**. `tags` must be present (it can be `[]`). A missing or null `bio` clears the bio. |
| `TutorProfilePatchRequest` | `name`, `email`, `bio`, `tags` (all optional) | Only the fields that are sent change. A value that is sent must still be valid. |
| `TutorProfileResponse` | `id`, `name`, `email`, `bio`, `tags` | Doesn't expose the `offers` collection. That avoids lazy-loading and recursion problems; use `/api/listings/by-owner/{id}` to get a profile's listings. |
| `TutoringOfferCreateRequest` | `title`*, `description`*, `tags`, `ownerId`* | The owner is referenced by id. The service loads the profile and returns 404 if it doesn't exist. |
| `TutoringOfferReplaceRequest` | `title`*, `description`*, `tags`*, `ownerId`* | Full editable state, which includes moving the listing to another owner. |
| `TutoringOfferPatchRequest` | `title`, `description`, `tags`, `ownerId` (all optional) | Only the fields that are sent change. A new `ownerId` has to exist. |
| `TutoringOfferResponse` | `id`, `title`, `description`, `tags`, `ownerId`, `ownerName` | A flat view of the relationship, so the JPA entity is never serialized. |

\* required (`@NotBlank` / `@NotNull`)

- DTOs are Java `record`s. Entities stay inside the service and persistence layers, and the services map in both directions.
- The id in the path is the only identifier. Request bodies can't change an id, so PUT and PATCH keep the generated ID.
- Tags in responses are sorted alphabetically.

### How PATCH handles explicit `null`

**An explicit `null` counts as "not supplied" and leaves that field unchanged.** `{"name": null}` does nothing to the name.
Supplied values are validated: a blank `name`, `email` or `title` returns 400.
To clear an optional field on purpose:
- bio: send `"bio": ""`, which is stored as `null`
- tags: send `"tags": []`

PATCH can't remove required fields (`name`, `email`, `title`, `description`, `ownerId`). To set the full state, use PUT.

## 5. Verification results

### Automated tests: `./mvnw test`

`PeerTutoringExchangeApiTests` (MockMvc + H2) runs the whole checklist:

```
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The tests cover: the sample walkthrough, GETs returning DTO fields only (no `offers`), PUT replacing everything while
keeping the id, PATCH changing one field and keeping the rest (including explicit null), empty search results,
whole-tag matching, 400 for invalid input, 404 for missing records and owners, and 409 for duplicate emails in any case.

### Manual run against MySQL (curl), including a restart

| # | Request | Result |
|---|---|---|
| 1 | `POST /api/profiles` Asha Rao | **201** `{"id":1,...,"tags":["java"]}` |
| 2 | `POST /api/listings` Java collections practice, ownerId 1 | **201** `{"id":1,...,"ownerId":1,"ownerName":"Asha Rao"}` |
| 3 | `GET /api/profiles`, `GET /api/profiles/1`, `GET /api/listings/1` | 200, DTO fields only |
| 4 | `GET /api/profiles/search?tag=JaVa` (mixed case) | 200, Asha returned once |
| 5 | `GET /api/listings/search?tag=COLLECTIONS` | 200, the listing returned once |
| 6 | `GET /api/listings/by-owner/1` | 200, `[Java collections practice]` |
| 7 | `GET /api/profiles/search?tag=python`, `GET /api/listings/search?tag=jav` | 200 `[]` (no match, partial tag not matched) |
| 8 | `PATCH /api/profiles/1 {"bio":"Teaches Java and DSA to beginners"}` | 200, bio changed; name, email and tags unchanged |
| 9 | `PATCH /api/profiles/1 {"name":null,"tags":null}` | 200, nothing changed |
| 10 | `PATCH /api/listings/1 {"title":"Java collections drills"}` | 200, title changed; description, tags and owner unchanged |
| 11 | `PUT /api/listings/1` (full body) / `PUT /api/profiles/1` (full body) | 200, every field replaced, id still 1 |
| 12 | `POST /api/profiles {"email":"ASHA@example.test",...}` | **409** "Contact email asha@example.test is already used by another profile" |
| 13 | `PATCH /api/profiles/2 {"email":"asha@example.test"}` | **409** |
| 14 | `POST /api/profiles {"name":"","email":"not-an-email"}` | **400** (2 field errors) |
| 15 | `PATCH /api/profiles/1 {"name":"  "}` | **400** |
| 16 | `POST /api/listings` without `ownerId` | **400** |
| 17 | `GET /api/profiles/99`, `GET /api/listings/99` | **404** |
| 18 | `GET /api/listings/by-owner/2` (existing owner, no listings) | 200 `[]` |
| 19 | `GET /api/listings/by-owner/99` (unknown owner) | **404** "Tutor profile 99 not found" |
| 20 | `POST /api/listings` with `ownerId: 99` | **404** |
| 21 | **Stop the app, start it again**, then `GET /api/profiles` and `GET /api/listings` | 200. Both profiles and the listing came back with the same ids and data, so records persist across restarts |

## 6. Postman collection

Import `postman/PeerTutoringExchange.postman_collection.json` into Postman. Collection variable: `baseUrl` = `http://localhost:8080`.
Run the collection in order (Profiles folder first, then Listings) against a fresh database. Every request has a status-code test,
and the PATCH requests also check that the fields you didn't send are unchanged. The `profileId` and `listingId` variables are
filled in from the create responses.
