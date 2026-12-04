# Implementation Plan: EXP-01 — Parcourir les quiz disponibles

**Branch**: `feat/exp-01-parcourir-quiz` | **Date**: 2026-11-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/001-parcourir-quiz-disponibles/spec.md`

**Note**: feature **transverse** `mobile` + `api`. Le contrat paginé et le nom vernaculaire doivent être produits côté API puis consommés par le SDK ; exécution **API d'abord**.

## Summary

Explorer doit lister les quiz accessibles (visiteur = GLOBAL ; connecté = GLOBAL + ses quiz + FRIEND d'amis), avec **défilement infini**, ordre création décroissante, états loading/vide/erreur+retry, attribution des images, et un **cache local robuste des métadonnées taxon** (nom scientifique + vernaculaire, TTL long) pour limiter les appels GBIF/Plantaludum. Le nom vernaculaire étant absent du contrat actuel, EXP-01 inclut une tranche API : (a) exposer `vernacularName` dans `QuizTaxonDtoOut` (source GBIF `getNameUsageVernacularNames`, FR), (b) corriger le contrat `PagedResult` + régénérer le SDK, (c) seeder des quiz GLOBAL éditoriaux. Le mobile réutilise `features/explore/presentation/feed`, étend `FeedState`/`FeedViewModel`, étend la base Room et corrige les états d'écran.

## Technical Context

**Language/Version**: Kotlin (KMP + Compose Multiplatform) côté mobile ; Kotlin / Spring Boot 3.x côté API.
**Primary Dependencies**: mobile — `plantaludum-api-kotlin-sdk` (Ktor, kotlinx.serialization), Room KMP, Coil3, Koin ; API — Spring Boot, springdoc-openapi, Spring JDBC, Liquibase, `gbif-api-kotlin-sdk` 0.1.2.
**Storage**: Room (`PlantaludumDatabase`, cache local) côté mobile ; PostgreSQL (Liquibase) côté API.
**Testing**: mobile — `kotlin-test` ; gates `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`. API — Kotest/AssertK/Testcontainers/ArchUnit ; `mvn -pl quiz -am test`, `mvn -pl taxon -am test`, `mvn -pl feed -am test`, puis `mvn test`.
**Target Platform**: Android + iOS ; serveur API.
**Project Type**: mobile-app + web-service (transverse).
**Performance Goals**: défilement infini fluide ; **aucune requête taxon redondante** pour des données en cache non périmées (SC-006).
**Constraints**: pas de full offline (cache best-effort) ; aucune dépendance hors `gradle/libs.versions.toml` ; SDK via `includeBuild("../api/sdk")` en dev, **version publiée** en validation finale ; chaînes i18n `values/values-en/values-fr` ; Figma `0:1` node `469:4488` ; contrat API → OpenAPI/SDK régénérés.
**Scale/Scope**: liste Explore ; pages de 20 (max 100) ; cache taxon à TTL long.

**Décisions produit résolues**: **NQ1=A** repli = nom scientifique ; **NQ2=A** TTL 30 j, serve stale, refresh à l'usage, purge au logout ; **NQ3=C** cache de **toutes** les métadonnées taxon + **borne LRU configurable**.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Statut |
|---|---|
| Chaîne Spec Kit dans l'ordre (specify→clarify→plan→checklist→tasks→analyze→implement) | PASS (plan en cours ; tasks/implement non lancés) |
| Périmètre MVP : cache consultation seul, profil privé, création privée ; hors classement / classification d'organe / FSRS / partage | PASS |
| Stack mobile inchangée, version catalog, SDK, Room cache, i18n, états d'écran, Figma 0:1 | PASS |
| Frontières API (contextes, `*-api`), Liquibase, OpenAPI/SDK régénérés à chaque changement de contrat, flow-back | PASS — inclut la correction de la constitution API ligne 43 |
| Aucun secret / config locale dans `specs/` ou `.specify/` | PASS |
| Flow-back : toute découverte réinjectée | PASS — voir §Prérequis API |

**Re-check après Phase 1** : à effectuer ; aucun gate ne doit régresser.

## Project Structure

### Documentation (this feature)

```text
specs/001-parcourir-quiz-disponibles/
├── spec.md
├── plan.md                    # ce fichier
├── research.md                # Phase 0
├── data-model.md              # Phase 1
├── quickstart.md              # Phase 1
├── contracts/api-contract.md  # Phase 1
├── checklists/requirements.md
└── tasks.md                   # /speckit.tasks (NON créé ici)
```

### Source Code (repository root)

**Mobile (`mobile/`)**
```text
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/explore/
│   ├── presentation/feed/FeedScreen.kt        # défilement infini, états, attribution
│   ├── presentation/feed/FeedViewModel.kt     # pagination (page, loadMore, endReached), retry
│   ├── presentation/feed/FeedState.kt         # + page/totalPages/isLoadingMore/endReached/isEmpty/cache
│   ├── presentation/feed/FeedAction.kt        # + OnLoadMore, OnRetry
│   ├── presentation/feed/components/QuizCard.kt  # + vernaculaire, attribution, - favori
│   ├── data/repository/DefaultQuizRepository.kt  # getQuizzes(page,size) + cache
│   ├── data/network/PlantaludumQuizRemoteDataSource.kt
│   └── data/dto/QuizSearchResponseDto.kt      # retiré après fix SDK
├── core/database/quiz/TaxonEntity.kt          # + vernacularName
├── core/database/quiz/QuizDao.kt              # lecture cache
└── composeResources/values{,-en,-fr}/strings.xml  # loading/vide/erreur/retry/attribution/vernaculaire

shared/src/commonTest/.../features/explore/    # FeedViewModel pagination, cache, mapper
```

**API (`api/`)** — chemins exacts au §Prérequis API.

**Structure Decision**: transverse mobile+api ; **API d'abord** (contrat + vernaculaire + seed), mobile ensuite.

## Prérequis API (transverse, ordre d'exécution)

### A. Corriger le contrat `PagedResult` + régénérer le SDK
- `quiz-api/src/main/kotlin/org/plantaludum/base/quiz/application/port/in/QuizDtos.kt` : ajouter `QuizSearchPageDtoOut(items, page, size, totalElements, totalPages)`.
- `feed-api/src/main/kotlin/org/plantaludum/base/feed/application/port/in/FeedDtos.kt` : ajouter `FeedPageDtoOut(...)`.
- `quiz/.../adapter/in/web/api/v1/QuizController.kt` : mapper `PagedResult<QuizDtoOut>` → `QuizSearchPageDtoOut` et `@ApiResponse(Schema(implementation = QuizSearchPageDtoOut::class))`.
- `feed/.../adapter/in/web/api/v1/FeedController.kt` : idem avec `FeedPageDtoOut`.
- `sdk/scripts/generate.sh` (API démarrée) → `sdk/specs/api-docs.json` + SDK `searchQuizzes`/`getFeed` renvoient l'enveloppe.
- **Flow-back** : corriger `api/.specify/memory/constitution.md:43` (« l'existant n'a pas d'enveloppe de pagination » → faux).

### B. Exposer le nom vernaculaire (FR) dans le contrat quiz/feed
- `taxon-api/.../application/port/in/TaxonDtos.kt` : `vernacularName: String?` dans `TaxonDtoIn` et `TaxonDtoOut`.
- `taxon/.../domain/VernacularName.kt` (nouveau VO) ; `Taxon.kt` : `vernacularNames: List<VernacularName>`.
- `taxon/.../adapter/out/persistence/TaxonEntity.kt` : `@MappedCollection` `taxon_vernacular_name` (taxon_id, language, name, preferred).
- `taxon/src/main/resources/db/changelog/taxon/db.changelog-taxon.yaml` : changeSet `taxon-2-vernacular-names` + rollback documenté.
- `TaxonPersistenceAdapter.kt`, `RegisterTaxonUseCase.kt`, `GetTaxonUseCase.kt` : mapping/validation.
- `quiz-api/.../QuizDtos.kt` : `QuizTaxonDtoOut.vernacularName: String?` ; `quiz/.../application/mappers/QuizMappers.kt` : passer la valeur.
- **Ingestion GBIF** (recommandé) : `taxon/pom.xml` + `GbifTaxonPort` + `GbifTaxonClientAdapter` appelant `species.species.getNameUsageVernacularNames(usageKey)`, filtre `language == FRA`, préférer `preferred`, jamais bloquant ; règle ArchUnit `out.gbif`.
- Repli quand FR absent : **nom scientifique** (NQ1=A).
- Régénérer le SDK (même pipeline qu'en A).

### C. Seeder des quiz GLOBAL éditoriaux (anonyme non vide)
- `quiz/.../adapter/out/persistence/seeders/EditorialQuizzesSeeder.kt` (nouveau) : `SeederType.PROD`, `order=40`, `USER_REGISTERED` + `visibility=GLOBAL` + auteur UUID fixe (pas de FK), ≥4 espèces (`MIN_SPECIES=4`), ids déterministes, idempotent, `down()` exact ; enregistre les taxons (avec vernaculaire FR) via `TaxonApi` en tolérant `TaxonAlreadyExistError`.
- ArchUnit : classe top-level `…Seeder` dans `..seeders..`.
- Test : `EditorialQuizzesSeederTest` via `SeederTestSupport`.
- Exécution : `./seed up --type prod --only quiz:editorial-quizzes`.

### D. Ordre
1. A+B+C côté API (contrat + vernaculaire + seed), tests API verts.
2. Régénération/publication SDK (version publiée déclarée pour la validation finale mobile).
3. Mobile consomme le SDK régénéré, étend Room, l'UI et les états.

## Mobile — conception

- **Pagination** : `FeedState` gagne `page`, `totalPages`, `isLoadingMore`, `endReached`, `isEmpty`, `isFromCache` ; `FeedViewModel` charge la page 0 puis `OnLoadMore` tant que `page < totalPages` ; arrêt propre en fin de liste ; erreur de page non bloquante.
- **Cache robuste (NQ2=A, NQ3=C)** : `TaxonEntity` stocke **toutes** les métadonnées taxon utiles (nom scientifique, vernaculaire, classification, URL de prévisualisation, autres) ; `cachedAt` + **TTL 30 jours** enfin lu pour décider d'un rafraîchissement ; on sert toujours le cache avant réseau (serve stale) et on rafraîchit à l'usage si périmé ; **borne LRU configurable** ; purge au logout. Le cache quiz (feed) garde son comportement de remplacement ; le cache taxon est le cache « long » des métadonnées.
- **Carte** : nom + nombre de plantes + image (attribution) + nom scientifique + **vernaculaire** (repli NQ1) ; suppression de l'action favori (Q4).
- **États** : loading, vide, erreur+retry ; i18n en/fr/base ; titre « Explorer » localisé.
- **SDK** : après régénération, `searchQuizzes`/`getFeed` exposent l'enveloppe ; suppression du `QuizSearchResponseDto` local.

## Complexity Tracking

| Violation / complexité | Pourquoi | Alternative rejetée |
|---|---|---|
| EXP-01 devient transverse (api + mobile) | Vernaculaire et enveloppe paginée absents du contrat ; impossible sans dupliquer le contrat côté mobile | Appel GBIF direct depuis le mobile : interdit par la constitution et surcharge GBIF |
| Wrapper DTO (`QuizSearchPageDtoOut`/`FeedPageDtoOut`) | Springdoc ne peut pas inférer `PagedResult<T>` via `ResponseEntity<*>` | `@Schema(implementation = PagedResult::class)` → type générique non résolu |
| Seeder PROD (premier du dépôt) | Anonyme doit voir des quiz GLOBAL | Laisser Explore vide pour un visiteur : non démontrable |

## Décisions produit résolues
- **NQ1=A** repli vernaculaire = **nom scientifique**.
- **NQ2=A** TTL **30 jours**, serve stale, rafraîchissement à l'usage, purge au logout.
- **NQ3=C** cache de **toutes les métadonnées taxon** + **borne LRU configurable**.

---

## Flow-back correctif EXP-02A (2026-12-01)

Décision utilisateur post-revue EXP-02A : la page Explorer ne consomme plus `GET /api/v1/quizzes/search` (sans filtre, héritage de l'implémentation EXP-01) mais l'**endpoint feed dédié** `GET /api/v1/feed` — via `FeedApi.getFeed` du SDK 0.2.0, enveloppe `FeedPageDtoOut`, tri serveur `CREATED_AT DESC` inchangé.

- **Périmètre du changement** : `QuizRemoteDataSource`/`PlantaludumQuizRemoteDataSource` (feed-only, méthode `getFeed`) ; `DefaultQuizRepository.getQuizzes` change uniquement l'appel remote — le cache Room (accumulation page 0+, TTL 30 j, repli hors ligne), les états d'écran et les tests Explorer restent ceux de cette spec (fakes adaptés à la nouvelle signature, **aucune assertion modifiée**).
- **Raison** : l'endpoint feed est le contrat dédié à la liste de découverte (« read-through sur `searchQuizzes(CREATED_AT DESC)` », cf. §Prérequis API de ce plan) ; la recherche textuelle, elle, reste sur `GET /api/v1/quizzes/search?name=…` avec son propre data source dans le module search (correctifs post-revue items 2–3 de `specs/002-rechercher-quiz/`).
- **Aucun changement de contrat** : les deux endpoints existaient déjà dans l'OpenAPI et le SDK 0.2.0 livrés par EXP-01 ; cette note documente le choix d'endpoint côté mobile, pas une révision du contrat.

---

## Flow-back EXP-02B (041) — filtres et tri (2026-12-02)

- **Vue par défaut inchangée** : sans choix utilisateur, Explorer reste exactement EXP-01 — feed dédié `GET /api/v1/feed`, même contenu, même ordre `CREATED_AT DESC`, même cache Room, même repli hors ligne, même pagination.
- **Explorer n'a plus de vues filtrées (révision 2026-12-04, PLANT-47)** : le bouton filtre, la pastille, le reset et la feuille ont été retirés de la page Explorer ; le feed est toujours la vue par défaut, avec son cache et son repli hors ligne. Les filtres/tri vivent uniquement sur l'onglet Rechercher et ne touchent jamais ce cache (le repository filtré feed-side a été supprimé).
- **Cartes inchangées** : ni pastille d'origine, ni compteur de popularité, ni nom d'auteur (FR-016 d'EXP-02B) ; le mapping des cartes n'est pas modifié.
- **Hors ligne en vue filtrée** : erreur réseau + « Réessayer » + « Voir tous les quiz » (reset vers la vue par défaut, lisible via le cache EXP-01).
- **Références** : `specs/003-filtrer-trier-quiz/` (T180–T196).
