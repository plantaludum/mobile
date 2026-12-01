# Tasks: EXP-01 — Parcourir les quiz disponibles

**Input**: Design documents from `specs/001-parcourir-quiz-disponibles/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`

**Feature**: transverse `api` + `mobile`. Ordre imposé : **API (contrat → vernaculaire → seed) → SDK → mobile**.

**Tests**: inclus (la constitution exige des tests ; gates mobiles et API).

**Repo tag**: chaque tâche porte son dépôt — `[api]` ou `[mobile]`.

## Format: `[ID] [P?] [Story?] [repo] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1…US6 (phases de story uniquement)
- **[repo]**: `api` ou `mobile`

## Path Conventions

- API : `api/…` (modules Maven `common`, `taxon`, `taxon-api`, `quiz`, `quiz-api`, `feed`, `feed-api`, `sdk`).
- Mobile : `mobile/shared/src/…` (KMP `commonMain`, `commonTest`, `androidHostTest`, `iosMain`).

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose** : préparer les deux dépôts.

- [ ] T001 [api] Créer la branche `feat/exp-01-api` depuis `main` (arbre propre) et vérifier `gbif-api-kotlin-sdk` 0.1.2 disponible (root `api/pom.xml`).
- [x] T002 [mobile] Vérifier `includeBuild("../api/sdk")` et l'état du `gradle/libs.versions.toml` (aucune nouvelle dépendance prévue).

---

## Phase 2: Foundational (Blocking Prerequisites) — API

**Purpose** : rendre le contrat exploitable (pagination), exposer le vernaculaire, seeder les quiz GLOBAL. **Bloque toutes les stories mobile.**

### A. Contrat `PagedResult` + flow-back

- [ ] T010 [api] Ajouter `QuizSearchPageDtoOut(items, page, size, totalElements, totalPages)` dans `api/quiz-api/src/main/kotlin/org/plantaludum/base/quiz/application/port/in/QuizDtos.kt`.
- [ ] T011 [P] [api] Ajouter `FeedPageDtoOut(items, page, size, totalElements, totalPages)` dans `api/feed-api/src/main/kotlin/org/plantaludum/base/feed/application/port/in/FeedDtos.kt`.
- [ ] T012 [api] Mapper `PagedResult<QuizDtoOut>` → `QuizSearchPageDtoOut` et `@ApiResponse(Schema(implementation = QuizSearchPageDtoOut::class))` dans `api/quiz/src/main/kotlin/org/plantaludum/base/quiz/adapter/in/web/api/v1/QuizController.kt`.
- [ ] T013 [P] [api] Mapper `PagedResult<FeedItemDtoOut>` → `FeedPageDtoOut` et `@ApiResponse` dans `api/feed/src/main/kotlin/org/plantaludum/base/feed/adapter/in/web/api/v1/FeedController.kt`.
- [ ] T014 [api] Adapter `api/quiz/src/test/kotlin/org/plantaludum/base/quiz/adapter/in/web/api/v1/QuizSearchControllerTest.kt` au wrapper DTO (assertion enveloppe).
- [ ] T015 [api] Étendre `api/server/src/test/kotlin/org/plantaludum/base/web/integration/feed/FeedTest.kt` : `items`/`totalElements`/`totalPages` + `includeTaxon=true` → `items[0].quiz.species[0].taxon.vernacularName`.
- [ ] T016 [api] **Flow-back** : corriger `api/.specify/memory/constitution.md` ligne 43 (« l'existant n'a pas d'enveloppe de pagination » → faux).

### B. Nom vernaculaire FR (contrat quiz/feed)

- [ ] T020 [api] Ajouter `vernacularName: String?` à `TaxonDtoIn` et `TaxonDtoOut` dans `api/taxon-api/src/main/kotlin/org/plantaludum/base/taxon/application/port/in/TaxonDtos.kt`.
- [ ] T021 [P] [api] Créer le VO `api/taxon/src/main/kotlin/org/plantaludum/base/taxon/domain/VernacularName.kt` et l'ajouter à `Taxon.kt`.
- [ ] T022 [api] Ajouter le changeSet Liquibase `taxon-2-vernacular-names` (table `taxon_vernacular_name` : taxon_id, language, name, preferred ; PK composite ; FK CASCADE ; rollback documenté) dans `api/taxon/src/main/resources/db/changelog/taxon/db.changelog-taxon.yaml`.
- [ ] T023 [P] [api] Persister `vernacularNames` via `@MappedCollection` dans `api/taxon/.../adapter/out/persistence/TaxonEntity.kt` + mapping `TaxonPersistenceAdapter.kt`.
- [ ] T024 [api] Valider le DTO dans `RegisterTaxonUseCase.kt` ; exposer (préférer FR/`preferred`) dans `GetTaxonUseCase.kt`.
- [ ] T025 [P] [api] Ajouter `QuizTaxonDtoOut.vernacularName: String?` dans `api/quiz-api/.../QuizDtos.kt` et le passer dans `api/quiz/.../application/mappers/QuizMappers.kt`.
- [ ] T026 [api] Ingestion GBIF : `GbifTaxonPort` + `GbifTaxonClientAdapter` appelant `species.species.getNameUsageVernacularNames(usageKey)` (filtre `FRA`, `preferred` prioritaire, best-effort) ; ajouter `gbif-api-kotlin-sdk` à `api/taxon/pom.xml` ; règle ArchUnit `out.gbif`.
- [ ] T027 [api] Tests : `RegisteredTaxonTest`, `TaxonPersistenceAdapterArrowContractTest` (migration + round-trip), `TaxonTest` (web), `SearchQuizzesUseCaseTest` (`vernacularName`), ArchUnit taxon.

### C. Seeder GLOBAL éditoriaux

- [ ] T030 [api] Créer `api/quiz/src/main/kotlin/org/plantaludum/base/quiz/adapter/out/persistence/seeders/EditorialQuizzesSeeder.kt` : `SeederType.PROD`, `order=40`, `USER_REGISTERED` + `visibility=GLOBAL` + auteur UUID fixe (pas de FK), **≥4 espèces** (`MIN_SPECIES=4`), ids déterministes, idempotent, `down()` exact, taxons enregistrés (avec vernaculaire FR) en tolérant `TaxonAlreadyExistError`.
- [ ] T031 [api] Test `api/server/src/test/kotlin/org/plantaludum/base/server/seeder/EditorialQuizzesSeederTest.kt` via `SeederTestSupport`.
- [ ] T032 [api] Exécuter `./seed up --type prod --only quiz:editorial-quizzes` et vérifier `GET /api/v1/quizzes/search?size=5` sans auth → `items` non vide, `visibility=GLOBAL`.

**Checkpoint** : API prête — contrat paginé, vernaculaire exposé, seed GLOBAL ; `mvn -pl taxon,quiz,feed -am test` vert.

---

## Phase 3: SDK (Contract) — bloquant pour le mobile

- [ ] T040 [api] Lancer `api/sdk/scripts/generate.sh` (API démarrée) → régénérer `api/sdk/specs/api-docs.json` + modèles ; vérifier `QuizSearchPageDtoOut`/`FeedPageDtoOut` + `totalPages`.
- [ ] T041 [api] Vérifier le build SDK et **publier** la version ; noter la version publiée (validation finale mobile).
- [ ] T042 [api] Contrôler l'absence de dérive : `QuizzesApi.searchQuizzes`/`FeedApi.getFeed` renvoient l'enveloppe ; skip `SKIP_FETCH=0`.

## Phase 4: User Story 1 — Liste/permissions/carte (Priority: P1) 🎯 MVP

**Goal** : liste des quiz accessibles + carte (nom, plantes, image+attribution, scientifique + vernaculaire).
**Independent Test** : ouvrir Explorer (anonyme/connecté) → liste filtrée par permissions, cartes complètes.

- [x] T050 [P] [US1] [mobile] `FeedState` : champs liste + `isEmpty`/`isFromCache` (dans `shared/.../features/explore/presentation/feed/FeedState.kt`).
- [x] T051 [US1] [mobile] `DefaultQuizRepository`/`PlantaludumQuizRemoteDataSource` : consommer l'enveloppe SDK (`QuizSearchPageDtoOut`) ; retirer `QuizSearchResponseDto`.
- [x] T052 [US1] [mobile] `FeedViewModel` : charger via le repo, mapper vernaculaire (repli scientifique), exposer `Quizzes`.
- [x] T053 [US1] [mobile] `QuizCard` : afficher vernaculaire + scientifique (repli), attribution image ; **retirer le bouton favori**.
- [x] T054 [US1] [mobile] Mapping : `QuizTaxonDtoOut.vernacularName` → `QuizSpecies` ; test de repli scientifique.
- [x] T055 [US1] [mobile] Test ViewModel : chargement liste + permissions (anonyme GLOBAL vs connecté).

## Phase 5: User Story 2 — Ordre déterministe (Priority: P1)

- [x] T060 [US2] [mobile] Vérifier/garantir l'ordre `CREATED_AT DESC` (serveur) préservé côté liste ; test sur deux quiz datés.

## Phase 6: User Story 3 — États loading/vide/erreur+retry (Priority: P2)

- [x] T070 [US3] [mobile] `FeedScreen` + `FeedAction.OnRetry` : chargement, **état vide explicite**, erreur lisible + « Réessayer » (remplacer l'enum brut).
- [x] T071 [US3] [mobile] Test : trois états (loading / empty / error+retry).

## Phase 7: User Story 4 — Défilement infini (Priority: P2)

- [x] T080 [US4] [mobile] `FeedState`/`FeedAction.OnLoadMore` : `page`, `totalPages`, `isLoadingMore`, `endReached` ; déclenchement en bas de `LazyColumn` ; arrêt propre ; erreur de page non bloquante.
- [x] T081 [US4] [mobile] Test pagination : page suivante chargée, fin de liste, erreur de page.

## Phase 8: User Story 5 — Cache taxon robuste (Priority: P1)

- [x] T090 [US5] [mobile] Migration Room : `TaxonEntity` + `vernacularName`, `classification`, `metadataJson`, `lastAccessedAt` ; bump version + schéma.
- [x] T091 [US5] [mobile] `QuizDao`/`LocalDataSource` : lecture/écriture cache + **TTL 30 j** + **éviction LRU configurable** (borne via config).
- [x] T092 [US5] [mobile] Repository : serve stale, refresh à l'usage si périmé, purge au logout.
- [x] T093 [US5] [mobile] Tests : TTL 30 j, éviction LRU, aucune requête taxon redondante (SC-006), purge logout.

## Phase 9: User Story 6 — Repli hors réseau best-effort (Priority: P2)

- [x] T100 [US6] [mobile] Erreur réseau + cache non vide → servir le cache ; cache vide → erreur+retry ; test.

## Phase 10: Polish & Cross-Cutting

- [x] T110 [P] [mobile] Composant d'attribution (licence/attributionText) réutilisable ; appliquer aux cartes.
- [x] T111 [P] [mobile] i18n : ajouter loading/vide/erreur/retry/attribution/vernaculaire dans `values/`, `values-en/`, `values-fr/` ; localiser le titre « Explorer ».
- [x] T112 [mobile] Nettoyage : retirer le toggle favori en mémoire (VM + carte) ; `FeedFab` (corps vide) laissé hors périmètre ou neutralisé explicitement.
- [x] T113 [mobile] Gates : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`.
- [x] T114 [api] Gate transverse : `mvn test` (avant merge).
- [x] T115 [mobile] Validation `quickstart.md` scénarios V1–V10.
- [x] T120 [mobile] Entrée anonyme (FR-014) : câbler « Continuer sans compte » → shell sans jeton (manquait aux tasks ; V1 était inatteignable).
- [x] T121 [mobile] URL API falsifiée en validation : override `-Pplantaludum.api.baseUrl`, journalisation de l'URL/statut, preuve curl du conflit de port hôte.
- [x] T122 [mobile] Profil « Test API » : vérifier le statut HTTP avant `.body()` et attacher le jeton dès la première requête.
- [x] T123 [mobile] Tests de régression URL/prefixe/jeton + erreurs HTTP du profil (`ApiClientTest`, `DebugProfileViewModelTest`).
- [x] T124 [mobile] Humaniser les libellés de licence dans l'attribution : table enum → libellé lisible (`CC_BY_NC` → `CC BY-NC`), `UNKNOWN` retiré, repli générique sans underscore, couche présentation uniquement.
- [x] T125 [mobile] Aligner les images des species cards : réserver la ligne vernaculaire (placeholder d'une espace, une ligne max) pour que le bloc de noms garde une hauteur constante, avec ou sans nom vernaculaire.

---

## Dependencies & Execution Order

### Phase Dependencies
- **Phase 1 Setup** : immédiat.
- **Phase 2 Foundational (API)** : après Setup ; **bloque** SDK et mobile.
- **Phase 3 SDK** : après Phase 2 (contrat + vernaculaire) ; **bloque** Phase 4+.
- **Phase 4–9 (mobile stories)** : après SDK ; US1 (P1) d'abord, puis US2/US3/US4/US5/US6.
- **Phase 10 Polish** : après les stories.

### Story Dependencies
- US1 (P1) : dépend du SDK (enveloppe + vernaculaire) ; aucune dépendance interne.
- US2 (P1) : dépend de US1 (liste).
- US3/US4/US6 : dépendent de US1 (états/liste).
- US5 (P1) : dépend de US1 (accès taxon) ; autonome techniquement (Room).

### Within Each Story
- Modèles/état avant services avant UI ; tests avant implémentation (TDD recommandé) ; story validée avant la suivante.

### Parallel Opportunities
- T011∥T012-013 ; T021∥T023/T025 ; T110∥T111 ; tests [P] par story.

---

## Implementation Strategy

### MVP First (US1)
1. Phase 1 → Phase 2 (API) → Phase 3 (SDK) → Phase 4 (US1).
2. **STOP & VALIDATE** US1 indépendamment (liste + carte + vernaculaire).
3. Puis US2 → US3 → US4 → US5 → US6.

### Incremental Delivery
- API d'abord (contrat/vernaculaire/seed), SDK publié, puis chaque story mobile livrable séparément.
- Aucun merge sans tests du périmètre + revue diff + flow-back + `/speckit.analyze` propre.

## Notes
- `MIN_SPECIES=4` appliqué à la lecture : un quiz seedé < 4 espèces casse la page.
- `TaxonDtoOut.scientificName` = nom **complet** (`Bellis perennis L.`).
- Ne pas éditer `api/sdk/specs/api-docs.json` à la main : passer par `generate.sh`.
- `tasks`/`implement` ne démarrent qu'après `/speckit.analyze` sans divergence critique/élevée.

---

## Flow-back implémentation mobile (2026-11-29)

Statut : Phases 4–9 et polish (T110–T112) implémentées sur `feat/exp-01-parcourir-quiz` avec le SDK **0.2.0** (run de publication `46298451369` : `completed/success`, release `sdk-v0.2.0`).

Découvertes réinjectées :

- **Préalable build cassé** : `:shared:testAndroidHostTest` échouait déjà sur `main` au merge de manifest (`appAuthRedirectScheme` manquant pour AppAuth dans le module `:shared`). Correctif : AppAuth est désormais `compileOnly` dans `:shared` et `implementation` dans `:androidApp` (le manifest et le runtime appartiennent à l'app). Sans ce correctif, aucune gate mobile ne peut tourner.
- **SC-006 sans appel taxon séparé** : les métadonnées taxon arrivent dans la réponse `quizzes/search` (`includeTaxon`/`includeTaxonPreview`). L'exigence « aucune requête redondante » est donc tenue en servant l'entrée de cache fraîche à la place du payload **sans réinitialiser `cachedAt`** ; un taxon périmé est réécrit avec `cachedAt = now`. Le mobile n'appelle jamais GBIF.
- **LRU = accès réels** : `lastAccessedAt` est mis à jour à l'écriture (taxons de la page) **et** à la lecture du cache (`touchTaxons`), sinon l'éviction ne refléterait pas l'usage.
- **Ordre en cache** : `QuizEntity.createdAt` ajouté (migration v2) et `ORDER BY createdAt DESC, id ASC`, pour que le repli hors ligne conserve l'ordre déterministe du serveur.
- **Fin de liste** : `endReached` est vrai quand `page + 1 >= totalPages` **ou** quand une page servie par le cache est vide (défilement infini sans boucle).
- **Configuration** : `TaxonCachePolicy(ttlMillis = 30 j, maxEntries = 1000)` fournie par Koin ; remplaçable en test/DI.
- **T115 (V1–V10)** : non exécuté ici — nécessite l'API seedée et un appareil/émulateur ; les gates automatisées et les tests unitaires couvrent les règles, pas l'E2E live.

---

## Flow-back validation manuelle V1–V10 (2026-11-29)

Trois écarts constatés à la validation manuelle, corrigés sur `fix/exp-01-validation` (détail et preuves : `phase3-validation-fixes.md`).

- **Entrée anonyme absente** : la spec retenait la navigation anonyme (Q3=A) et V1 la suppose, mais aucune task ne câblait « Continuer sans compte » (no-op hérité du squelette d'onboarding). Ajout de **FR-014** + scénario US1 n°6, et de **T120** (fait). Portée : session en cours, pas de préférence invitée persistée.
- **URL API fausse en validation** : ce n'était pas le préfixe ni le port du code (`http://10.0.2.2:8080` + `/api/v1/quizzes/search` = correct) mais un **conflit de port sur l'hôte** : un proxy local occupait `127.0.0.1:8080` (IPv4) et répondait 404 ; l'API n'écoutait qu'en `::1`/LAN. Correctifs : **T121** (override `-Pplantaludum.api.baseUrl`, log URL+statut) et procédure de validation dans `quickstart.md`.
- **Profil « Test API » trompeur** : un corps non-2xx (401 API ou 404 proxy) était désérialisé en `AuthenticatedUser` → « fields … required ». Correctifs : **T122** (statut avant `.body()`, message HTTP + URL + corps) et jeton bearer attaché dès la première requête (la comparaison `request.url.host == BuildKonfig.API_BASE_URL` était toujours fausse).
- **T114/T115** : clôturés le 2026-11-30 après merge de `fix/exp-01-validation` — T114 par la suite API complète verte (`mvn -o test` : 250 tests, 0 échec, `BUILD SUCCESS`), T115 par la re-validation utilisateur V1–V10 et le contenu mobile identique avant/après le fast-forward.
- **Licences illisibles (round 2)** : les cartes affichaient l'enum brute de l'API (`Photo : Alexpttnt — CC_BY_NC`) et, sur les médias au cache obsolète, `UNKNOWN`. **T124** (fait) humanise au rendu (`CC BY-NC`), retire `UNKNOWN` (y compris une queue `— UNKNOWN` d'une API non redémarrée) et dé-underscore toute valeur future ; l'API, le SDK et le cache restent inchangés.
- **Images désalignées (round 3)** : dans une carte, le bloc de noms faisait une ou deux lignes selon la présence du vernaculaire, donc l'image (hauteur fixe 223 dp) démarrait plus bas sur les cartes à deux lignes. **T125** (fait) réserve la ligne vernaculaire (placeholder d'une espace, `maxLines = 1`) : le bloc de noms garde une hauteur constante et les images s'alignent, y compris entre une carte avec et sans vernaculaire côte à côte. Présentation uniquement (`SpeciesCard.kt`).


