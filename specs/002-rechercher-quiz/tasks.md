# Tasks: EXP-02A — Rechercher un quiz

**Input**: Design documents from `specs/002-rechercher-quiz/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/api-contract.md`, `quickstart.md`

**Feature**: transverse `api` + `mobile`, **sans changement de contrat** (Q1=B). Ordre imposé : **API (échappement → extension+index → vérification) → mobile (data → UI → états)**. Les deux tranches sont indépendantes ; l'ordre est retenu pour corriger la dette des jokers avant la validation mobile.

**Tests**: inclus (la constitution exige des tests ; gates mobiles et API).

**Repo tag**: chaque tâche porte son dépôt — `[api]` ou `[mobile]`.

## Format: `[ID] [P?] [Story?] [repo] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1–US4 de la spec mobile ; US-api1–US-api3 de la spec API
- **[repo]**: `api` ou `mobile`

## Path Conventions

- API : `api/…` (module Maven `quiz` ; changelog `quiz/src/main/resources/db/changelog/quiz/`).
- Mobile : `mobile/shared/src/…` (KMP `commonMain`, `commonTest`, `androidHostTest`, `iosMain`).

---

## Phase 1: Setup

**Purpose** : préparer les deux dépôts (branches séparées, baselines vertes, specs embarquées).

- [ ] T001 [api] Créer la branche `feat/exp-02a-rechercher-quiz` depuis `main` (arbre propre), committer les specs/plan/tasks du dossier `specs/EXP-02A-rechercher-quiz/`, et établir la baseline : `mvn -q -pl quiz -am test`.
- [ ] T002 [P] [mobile] Créer la branche `feat/exp-02a-rechercher-quiz` depuis `main` (arbre propre), committer les specs/plan/tasks du dossier `specs/002-rechercher-quiz/`, et vérifier que le SDK référencé est bien **0.2.0** (`gradle/libs.versions.toml`) — aucune régénération prévue.

---

## Phase 2: API — A. Échappement des jokers (US-api1, P1) 🎯

**Goal** : `%`, `_` et `\` dans `name` deviennent du texte littéral ; sémantique sous-chaîne/casse inchangée.

- [ ] T010 [US-api1] [api] `api/quiz/src/main/kotlin/org/plantaludum/base/quiz/adapter/out/persistence/QuizPersistenceAdapter.kt` : ajouter le helper privé `escapeLike` (`\` → `\\`, `%` → `\%`, `_` → `\_`) et construire le motif `"%<échappé>%"` pour le filtre `name` (évitement des jokers `LIKE` par défaut de PostgreSQL ; aucune clause `ESCAPE`).
- [ ] T011 [US-api1] [api] Étendre `api/quiz/src/test/kotlin/org/plantaludum/base/quiz/adapter/out/persistence/QuizPersistenceAdapterArrowContractTest.kt` : quiz « 100% fleurs » trouvé par `name=100% fleurs` (littéral) et introuvable via un joker ; `_` littéral ; `\` sans erreur SQL ; le test existant « casse ignorée » reste **vert sans modification d'assertion** (0 régression de sémantique).
- [ ] T012 [US-api1] [api] Gate : `mvn -pl quiz -am test` ; commit `fix(quiz): treat like wildcards in the name filter as literal text`.

---

## Phase 3: API — B. Extension `pg_trgm` + index trigram (US-api2, P1)

**Goal** : le filtrage par titre est indexé ; migrations idempotentes et réversibles ; jamais au boot.

- [ ] T020 [US-api2] [api] Ajouter le changeSet `quiz-3-pg-trgm-extension` dans `api/quiz/src/main/resources/db/changelog/quiz/db.changelog-quiz.yaml` : `sql: CREATE EXTENSION IF NOT EXISTS pg_trgm;` — rollback `DROP EXTENSION IF EXISTS pg_trgm;` (idempotent ; exécuté par `mvn -N liquibase:update`, jamais au boot).
- [ ] T021 [US-api2] [api] Ajouter le changeSet `quiz-4-quiz-name-trgm-index` (postérieur) : `CREATE INDEX idx_quiz_name_trgm ON quiz USING gin (lower(name) gin_trgm_ops);` — rollback `DROP INDEX idx_quiz_name_trgm;`. L'ordre des changeSets garantit que le rollback retire **l'index avant l'extension** (pas de `CASCADE`).
- [ ] T022 [US-api2] [api] **Vérifier le SQL réellement rendu** par Spring Data pour le filtre `name` (`ignoreCase` → `LOWER(name) LIKE LOWER(?)`) au moyen d'une trace/log sur la base dev, et aligner l'expression d'index si le rendu diffère (exigence FR-004 API : alignement vérifié, pas supposé).
- [ ] T023 [US-api2] [api] Test de présence dans `QuizPersistenceAdapterArrowContractTest` (le test applique déjà le changelog sur Testcontainers) : `pg_extension` contient `pg_trgm` et `pg_indexes` contient `idx_quiz_name_trgm` après migrations.
- [ ] T024 [US-api2] [api] Gate : `mvn -pl quiz -am test` ; commit `feat(quiz): install pg_trgm and add a trigram index on quiz name`.

---

## Phase 4: API — C. Vérification EXPLAIN + D. non-régression de contrat (US-api3, P2)

**Goal** : le gain est mesuré et consigné ; le contrat est prouvé intact.

- [ ] T030 [US-api3] [api] Appliquer la migration sur la base dev (`mvn -N liquibase:update`), vérifier `pg_extension`/`pg_indexes`, capturer `EXPLAIN` de la requête paramétrée sur un jeu peuplé (seed + volume) et **consigner la décision plans génériques** : acceptation au volume MVP (recommandé) ou `SET LOCAL plan_cache_mode = force_custom_plan` local à la recherche ; résultat consigné en flow-back (livrable de validation).
- [ ] T031 [P] [US-api3] [api] Documenter le repli « privilèges refusés » (échappement conservé, changeSets extension/index non appliqués, seq scan assumé) dans `api/docs/liquibase-notes.md` (addition, pas de réécriture) — miroir de `api/specs/EXP-02A-rechercher-quiz/tasks.md` T031.
- [ ] T032 [US-api3] [api] Preuve de contrat intact : `git status --porcelain api/sdk/` vide (aucune régénération) ; `QuizSearchControllerTest`/`SearchQuizzesUseCaseTest` verts sans modification d'assertions d'origine.
- [ ] T033 [US-api3] [api] Gate transverse : `mvn test` depuis `api/`.

**Checkpoint** : tranche API prête — jokers littéraux, extension + index en place, EXPLAIN consigné, contrat inchangé ; `mvn test` vert.

---

## Phase 5: Mobile — data/domain (fondation US1)

**Goal** : un chemin de recherche réseau-only, isolé du cache du feed.

- [ ] T040 [US1] [mobile] `shared/.../features/explore/data/network/QuizRemoteDataSource.kt` + `PlantaludumQuizRemoteDataSource.kt` : ajouter le paramètre `name: String? = null` et le passer au SDK `QuizzesApi.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` (paramètre déjà publié en 0.2.0 ; l'appel du feed ne change pas).
- [ ] T041 [US1] [mobile] `shared/.../features/explore/domain/QuizRepository.kt` : ajouter `suspend fun searchQuizzes(name: String, page: Int = 0, size: Int = DEFAULT_PAGE_SIZE): Result<QuizPage, DataError.Remote>` ; implémentation dans `DefaultQuizRepository` **réseau uniquement** : résolution des métadonnées taxon **en lecture** (`resolveTaxons`), mapping `Quiz`, **aucun appel** à `replaceFeed`/`getCachedQuizzes`, erreur réseau retournée telle quelle (pas de repli cache).
- [ ] T042 [US1] [mobile] `shared/src/commonTest/.../features/search/SearchRepositoryNoCacheTest.kt` : `name` transmis au remote ; **aucune** lecture/écriture du cache feed (fake local) ; une erreur réseau n'est pas masquée par le cache ; le cache taxon reste lisible pour les cartes.
- [ ] T043 [US1] [mobile] Gate : `./gradlew :shared:testAndroidHostTest` ; commit `feat(search): add a network-only quiz search repository path`.

---

## Phase 6: User Story 1 — Rechercher par titre (Priority: P1) 🎯 MVP

**Goal** : l'onglet Rechercher affiche les résultats d'une recherche par titre.
**Independent Test** : ouvrir Rechercher, saisir un mot d'un titre de quiz accessible → le quiz apparaît (carte complète).

- [ ] T050 [P] [US1] [mobile] Créer `shared/.../features/search/presentation/search/SearchState.kt` (états + `SearchError` miroir de `FeedError`) et `SearchAction.kt` (`OnQueryChange`, `OnRetry`, `OnLoadMore`).
- [ ] T051 [US1] [mobile] Créer `SearchViewModel.kt` : `OnQueryChange` → mise à jour du texte + debounce programmé ; terme normalisé (trim, max 100) ; page 0 via `searchQuizzes` ; garde d'obsolétisme (un résultat d'un ancien terme n'est jamais appliqué) ; `OnRetry` relance la recherche courante.
- [ ] T052 [P] [US1] [mobile] Créer `SearchScreen.kt` (`SearchScreenRoot` + `SearchScreen`) : barre de recherche (Material3 `SearchBar` si disponible dans `1.11.0-alpha07`, sinon `OutlinedTextField` + icône recherche/effacer — décision consignée) ; segments `ToggleButton` connectés **Quiz actif / Espèces / Personnes inertes** (style `FeedFilters`) ; icône de filtre visible mais **inerte** ; résultats `LazyColumn` + `QuizCard` réutilisé tel quel.
- [ ] T053 [US1] [mobile] `shared/.../app/shell/AppShell.kt` : remplacer `PlaceholderScreen` de `SearchRoute` par `SearchScreenRoot(contentPadding = innerPadding)` ; créer `features/search/di/SearchModule.kt` (`viewModelOf(::SearchViewModel)`) et l'enregistrer dans `core/di/initKoin.kt`.
- [ ] T054 [P] [US1] [mobile] i18n : ajouter les clés `search_*` (placeholder, invitation, saisie insuffisante, aucun résultat avec le terme en paramètre, chargement, erreurs, réessayer, accessibilité barre/effacer/filtres/segments, libellés Quiz/Espèces/Personnes) dans `values/`, `values-en/`, `values-fr/` ; **retirer** `feed_search_placeholder` (trompeur : mentionne la plante, Q1=B ne la livre pas).
- [ ] T055 [US1] [mobile] `SearchViewModelTest.kt` : recherche déclenchée pour un terme valide, aucun résultat → état vide distinct, permissions déléguées au serveur (aucun filtrage client), **ordre serveur préservé** (aucun tri client, FR-009).
- [ ] T056 [US1] [mobile] Gate : `./gradlew :shared:testAndroidHostTest` et `:shared:iosSimulatorArm64Test` ; commit `feat(search): search screen with debounced queries, segments and infinite scroll` (+ `feat(shell): wire the search tab` si séparé).

---

## Phase 7: User Story 2 — Fluidité : debounce, annulation, défilement infini (Priority: P1)

**Goal** : une seule requête par pause de frappe, aucune requête sous 2 caractères, pagination automatique.

- [ ] T060 [US2] [mobile] `SearchViewModel` : debounce **300 ms** (job annulable + `delay`, testé en temps virtuel) ; seuil **2 caractères significatifs** (aucune requête, annulation en vol, retour à l'état saisie insuffisante) ; changement de terme → annulation de la requête précédente + reset liste/position.
- [ ] T061 [US2] [mobile] Défilement infini : `OnLoadMore` tant que `page + 1 < totalPages`, concaténation `distinctBy { it.id }`, `endReached` propre, pied de chargement, erreur de page non bloquante + pied « Réessayer » (miroir `FeedViewModel`/`FeedScreen`, seuil 3 items).
- [ ] T062 [US2] [mobile] Tests (`SearchViewModelTest`, temps virtuel `kotlinx-coroutines-test`) : une requête par pause, aucune sous 2 caractères, annulation en vol (aucun résultat obsolète), reset au changement de terme, page suivante + fin de liste + reprise après erreur de page.

---

## Phase 8: User Story 3 — États explicites (Priority: P2)

**Goal** : invitation, saisie insuffisante, chargement, aucun résultat, erreur — jamais de page blanche.

- [ ] T070 [US3] [mobile] `SearchScreen` : état initial (invitation, aucune requête émise), état « saisie insuffisante », état chargement (première page), état « aucun résultat » **distinct** de l'initial, état erreur + « Réessayer » ; tous localisés 3 locales.
- [ ] T071 [US3] [mobile] Tests : chaque état couvert par `SearchViewModelTest` (+ test UI léger si le projet en a l'habitude) ; SC-006 vérifié.

---

## Phase 9: User Story 4 — Explorer reste intact (Priority: P2)

**Goal** : la recherche ne touche ni le cache ni l'état du feed.

- [ ] T080 [US4] [mobile] Régression Explorer : `FeedViewModelTest` et `QuizCacheTest` verts **sans modification** ; scénario quickstart V9 (rechercher puis revenir à Explorer → liste/position/bannière hors ligne inchangées).
- [ ] T081 [US4] [mobile] Vérifier qu'aucun code du chemin feed (`getQuizzes`, `replaceFeed`) n'est partagé avec la recherche autrement que par le remote/les mappers ; consigner le point d'insertion en flow-back si découverte.

---

## Phase 10: Polish & gates transverses

- [ ] T090 [P] [mobile] Accessibilité : libellés (`contentDescription`) de la barre, du bouton effacer, de l'icône filtre et des segments ; ordre de lecture cohérent ; tailles de touche minimales.
- [ ] T091 [mobile] Gates finales : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug` ; côté api : `mvn test` (T033 déjà fait) — aucune gate avant validation lead.
- [ ] T092 [mobile] Validation `quickstart.md` V1–V11 (appareil/émulateur + API locale migrée/seedée ; nécessite le port hôte libre — cf. procédure EXP-01) ; consigner les écarts en flow-back.
- [ ] T093 [api+mobile] **Flow-back** : cocher `checklists/requirements.md` des deux dépôts ; consigner les décisions d'implémentation (`SearchBar` vs repli, EXPLAIN/plan générique, repli privilèges) ; re-run `/speckit.analyze` (0 divergence critique/élevée attendue) ; statut Notion à la discrétion du lead.

---

## Dependencies & Execution Order

### Phase Dependencies
- **Phase 1 Setup** : immédiat ; branches séparées par dépôt, committer les specs avec T001/T002.
- **Phase 2 → 3 → 4 (api)** : séquentiel (l'index dépend de l'extension ; la vérification dépend des deux). **Indépendant du mobile** : peut avancer en parallèle des phases 5–8.
- **Phase 5 (data)** : après T002 ; fondation de toutes les stories mobile.
- **Phase 6 (US1)** : après Phase 5.
- **Phase 7 (US2)** : après Phase 6 (liste affichée).
- **Phase 8 (US3)** : après Phase 6 ; peut chevaucher Phase 7.
- **Phase 9 (US4)** : après Phase 5 (l'isolation est data) ; la régression feed est une gate de fin.
- **Phase 10** : après tout ; T092 exige l'API locale migrée (Phases 3–4).

### Parallel Opportunities
- T001 ∥ T002 (dépôts distincts) ; T011 ∥ T020/T021 (test vs changelog) ; T050 ∥ T054 ; T090 ∥ T092.

### Story Dependencies
- US1 (P1) : dépend de Phase 5 uniquement (le SDK 0.2.0 est déjà publié).
- US2 (P1) : dépend d'US1 (liste).
- US3 (P2) : dépend d'US1 ; orthogonal à US2.
- US4 (P2) : dépend de Phase 5 (chemin sans cache) ; la preuve finale est une régression feed.

---

## Implementation Strategy

### MVP First (US1)
1. Phases 1–4 (API) et Phase 5 peuvent avancer en parallèle ; l'ordre des **commits** reste api d'abord.
2. **STOP & VALIDATE** US1 seul : saisir un terme → résultats triés, cartes complètes, aucune requête sous 2 caractères.
3. Puis US2 (fluidité) → US3 (états) → US4 (régression Explorer).

### Incremental Delivery
- Chaque phase laisse les gates de son périmètre vertes ; chaque story est démontrable seule.
- Aucun merge sans tests du périmètre + revue de diff + flow-back + `/speckit.analyze` propre ; push **sans merge** (décision au lead).

## Notes

- Le contrat ne change pas : **aucune** régénération/publication SDK ; `api/sdk/` doit rester intact (T031).
- La sémantique de `name` est inchangée (sous-chaîne, casse ignorée, accents non normalisés) ; seul le traitement des jokers est corrigé (T010).
- L'échappement vit dans l'adapter API ; le mobile n'échappe rien (il envoie le terme brut, encodé par le client HTTP).
- Le cache Explorer ne doit **jamais** être écrit par la recherche : `replaceFeed`/`getCachedQuizzes` interdits sur le chemin `searchQuizzes` (T041/T042).
- `FeedAction.OnSearchClick` (no-op) et `FeedScreen` restent inchangés : l'onglet dédié est le point d'entrée, pas un bouton dans Explorer.
- `SearchBar` Material3 est en version alpha : vérifier la disponibilité réelle avant de l'adopter, sinon repli `OutlinedTextField` (décision consignée en T093).
- `implement` ne démarre qu'après validation lead et `/speckit.analyze` sans divergence critique/élevée.
