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
- [x] T002 [P] [mobile] Créer la branche `feat/exp-02a-rechercher-quiz` depuis `main` (arbre propre), committer les specs/plan/tasks du dossier `specs/002-rechercher-quiz/`, et vérifier que le SDK référencé est bien **0.2.0** (`gradle/libs.versions.toml`) — aucune régénération prévue.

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
- [ ] T021 [US-api2] [api] Ajouter le changeSet `quiz-4-quiz-name-trgm-index` (postérieur) : `CREATE INDEX idx_quiz_name_trgm ON quiz USING gin (lower(name) gin_trgm_ops);` — rollback `DROP INDEX idx_quiz_name_trgm;`. L'ordre des changeSets garantit que le rollback retire **l'index avant l'extension** (pas de `CASCADE`). *(Supposition initiale `lower` — corrigée par la trace T022 : l'index livré porte sur `upper(name)`, voir « Miroir api » plus bas ; le correctif T102 réaligne sur `plantaludum_unaccent(upper(name))`.)*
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

- [x] T040 [US1] [mobile] `shared/.../features/explore/data/network/QuizRemoteDataSource.kt` + `PlantaludumQuizRemoteDataSource.kt` : ajouter le paramètre `name: String? = null` et le passer au SDK `QuizzesApi.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` (paramètre déjà publié en 0.2.0 ; l'appel du feed ne change pas).
- [x] T041 [US1] [mobile] `shared/.../features/explore/domain/QuizRepository.kt` : ajouter `suspend fun searchQuizzes(name: String, page: Int = 0, size: Int = DEFAULT_PAGE_SIZE): Result<QuizPage, DataError.Remote>` ; implémentation dans `DefaultQuizRepository` **réseau uniquement** : résolution des métadonnées taxon **en lecture** (`resolveTaxons`), mapping `Quiz`, **aucun appel** à `replaceFeed`/`getCachedQuizzes`, erreur réseau retournée telle quelle (pas de repli cache).
- [x] T042 [US1] [mobile] `shared/src/commonTest/.../features/search/SearchRepositoryNoCacheTest.kt` : `name` transmis au remote ; **aucune** lecture/écriture du cache feed (fake local) ; une erreur réseau n'est pas masquée par le cache ; le cache taxon reste lisible pour les cartes.
- [x] T043 [US1] [mobile] Gate : `./gradlew :shared:testAndroidHostTest` ; commit `feat(search): add a network-only quiz search repository path`.

---

## Phase 6: User Story 1 — Rechercher par titre (Priority: P1) 🎯 MVP

**Goal** : l'onglet Rechercher affiche les résultats d'une recherche par titre.
**Independent Test** : ouvrir Rechercher, saisir un mot d'un titre de quiz accessible → le quiz apparaît (carte complète).

- [x] T050 [P] [US1] [mobile] Créer `shared/.../features/search/presentation/search/SearchState.kt` (états + `SearchError` miroir de `FeedError`) et `SearchAction.kt` (`OnQueryChange`, `OnRetry`, `OnLoadMore`).
- [x] T051 [US1] [mobile] Créer `SearchViewModel.kt` : `OnQueryChange` → mise à jour du texte + debounce programmé ; terme normalisé (trim, max 100) ; page 0 via `searchQuizzes` ; garde d'obsolétisme (un résultat d'un ancien terme n'est jamais appliqué) ; `OnRetry` relance la recherche courante.
- [x] T052 [P] [US1] [mobile] Créer `SearchScreen.kt` (`SearchScreenRoot` + `SearchScreen`) : barre de recherche (**repli planifié `OutlinedTextField`** + icône recherche/effacer — `SearchBar` 1.11.0-alpha07 est un conteneur dépliant incompatible avec champ persistant + segments + liste séparée, décision consignée) ; segments `ToggleButton` connectés **Quiz actif / Espèces / Personnes inertes** (style `FeedFilters`) ; icône de filtre visible mais **inerte** ; résultats `LazyColumn` + `QuizCard` réutilisé tel quel.
- [x] T053 [US1] [mobile] `shared/.../app/shell/AppShell.kt` : remplacer `PlaceholderScreen` de `SearchRoute` par `SearchScreenRoot(contentPadding = innerPadding)` ; créer `features/search/di/SearchModule.kt` (`viewModelOf(::SearchViewModel)`) et l'enregistrer dans `core/di/initKoin.kt`.
- [x] T054 [P] [US1] [mobile] i18n : ajouter les clés `search_*` (placeholder, invitation, saisie insuffisante, aucun résultat avec le terme en paramètre, chargement, erreurs, réessayer, accessibilité barre/effacer/filtres/segments, libellés Quiz/Espèces/Personnes) dans `values/`, `values-en/`, `values-fr/` ; **retirer** `feed_search_placeholder` (trompeur : mentionne la plante, Q1=B ne la livre pas).
- [x] T055 [US1] [mobile] `SearchViewModelTest.kt` : recherche déclenchée pour un terme valide, aucun résultat → état vide distinct, permissions déléguées au serveur (aucun filtrage client), **ordre serveur préservé** (aucun tri client, FR-009).
- [x] T056 [US1] [mobile] Gate : `./gradlew :shared:testAndroidHostTest` et `:shared:iosSimulatorArm64Test` ; commit `feat(search): search screen with debounced queries, segments and infinite scroll` (+ `feat(shell): wire the search tab` si séparé).

---

## Phase 7: User Story 2 — Fluidité : debounce, annulation, défilement infini (Priority: P1)

**Goal** : une seule requête par pause de frappe, aucune requête sous 2 caractères, pagination automatique.

- [x] T060 [US2] [mobile] `SearchViewModel` : debounce **300 ms** (job annulable + `delay`, testé en temps virtuel) ; seuil **2 caractères significatifs** (aucune requête, annulation en vol, retour à l'état saisie insuffisante) ; changement de terme → annulation de la requête précédente + reset liste/position.
- [x] T061 [US2] [mobile] Défilement infini : `OnLoadMore` tant que `page + 1 < totalPages`, concaténation `distinctBy { it.id }`, `endReached` propre, pied de chargement, erreur de page non bloquante + pied « Réessayer » (miroir `FeedViewModel`/`FeedScreen`, seuil 3 items).
- [x] T062 [US2] [mobile] Tests (`SearchViewModelTest`, temps virtuel `kotlinx-coroutines-test`) : une requête par pause, aucune sous 2 caractères, annulation en vol (aucun résultat obsolète), reset au changement de terme, page suivante + fin de liste + reprise après erreur de page.

---

## Phase 8: User Story 3 — États explicites (Priority: P2)

**Goal** : invitation, saisie insuffisante, chargement, aucun résultat, erreur — jamais de page blanche.

- [x] T070 [US3] [mobile] `SearchScreen` : état initial (invitation, aucune requête émise), état « saisie insuffisante », état chargement (première page), état « aucun résultat » **distinct** de l'initial, état erreur + « Réessayer » ; tous localisés 3 locales.
- [x] T071 [US3] [mobile] Tests : chaque état couvert par `SearchViewModelTest`. Pas de test UI instrumenté dans ce dépôt (les écrans ne sont couverts que par leurs ViewModels, comme EXP-01) ; SC-006 vérifié par les états dérivés de `SearchState`.

---

## Phase 9: User Story 4 — Explorer reste intact (Priority: P2)

**Goal** : la recherche ne touche ni le cache ni l'état du feed.

- [x] T080 [US4] [mobile] Régression Explorer : `FeedViewModelTest` et `QuizCacheTest` verts **sans modification d'assertion** (seules les signatures des fakes ont suivi le nouveau paramètre `name` du remote et la nouvelle méthode de repository) ; scénario quickstart V9 (rechercher puis revenir à Explorer → liste/position/bannière hors ligne inchangées) reste à confirmer sur appareil.
- [x] T081 [US4] [mobile] Vérifier qu'aucun code du chemin feed (`getQuizzes`, `replaceFeed`) n'est partagé avec la recherche autrement que par le remote/les mappers ; consigner le point d'insertion en flow-back si découverte.

---

## Phase 10: Polish & gates transverses

- [x] T090 [P] [mobile] Accessibilité : libellés (`contentDescription`) de la barre, du bouton effacer, de l'icône filtre et des segments ; ordre de lecture cohérent ; tailles de touche minimales.
- [x] T091 [mobile] Gates finales : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test` (filtré sur `features.search.*`), `:androidApp:assembleDebug` ; côté api : `mvn test` (T033 déjà fait) — aucune gate avant validation lead.
- [ ] T092 [mobile] Validation `quickstart.md` V1–V11 (appareil/émulateur + API locale migrée/seedée ; nécessite le port hôte libre — cf. procédure EXP-01) ; consigner les écarts en flow-back. **Non exécutée ici** : exige un appareil + l'API locale ; gates automatisées seules dans cette session (voir flow-back).
- [x] T093 [api+mobile] **Flow-back** : cocher `checklists/requirements.md` des deux dépôts ; consigner les décisions d'implémentation (`SearchBar` vs repli, EXPLAIN/plan générique, repli privilèges) ; re-run `/speckit.analyze` (0 divergence critique/élevée attendue) ; statut Notion à la discrétion du lead. — volet mobile consigné ci-dessous ; `/speckit.analyze` CLI non exécuté dans cette session (revue manuelle de cohérence spec/plan/tasks faite) ; volets `api` laissés à la session parallèle.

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
- La sémantique de `name` est inchangée (sous-chaîne, casse ignorée, accents non normalisés) ; seul le traitement des jokers est corrigé (T010). *(Historique round 1 — supersédé le 2026-12-02 par le remplacement FTS : sémantique **par mots** avec préfixes, accents ignorés, jokers inert ; voir Phase 12.)*
- L'échappement vit dans l'adapter API ; le mobile n'échappe rien (il envoie le terme brut, encodé par le client HTTP).
- Le cache Explorer ne doit **jamais** être écrit par la recherche : `replaceFeed`/`getCachedQuizzes` interdits sur le chemin `searchQuizzes` (T041/T042).
- `FeedAction.OnSearchClick` (no-op) et `FeedScreen` restent inchangés : l'onglet dédié est le point d'entrée, pas un bouton dans Explorer.
- `SearchBar` Material3 est en version alpha : vérifier la disponibilité réelle avant de l'adopter, sinon repli `OutlinedTextField` (décision consignée en T093).
- `implement` ne démarre qu'après validation lead et `/speckit.analyze` sans divergence critique/élevée.

---

## Flow-back implémentation mobile (2026-12-01)

**Branche** `feat/exp-02a-rechercher-quiz` depuis `main` (= `2d3b987`), push **sans merge**. Commits :

1. `docs(exp-02a): add the quiz search spec, plan and tasks` — le dossier `specs/002-rechercher-quiz/` (T002).
2. `feat(search): add a network-only quiz search repository path` — T040–T043 (remote `name`, `QuizRepository.searchQuizzes`, `SearchRepositoryNoCacheTest`).
3. `feat(search): search screen with debounced queries, segments and infinite scroll` — T050–T056, T060–T062, T070–T071, T090 (State/Action/ViewModel/Screen, i18n ×3, `SearchViewModelTest`).
4. `feat(shell): wire the search tab to the search screen` — T053 (AppShell, `SearchModule`, `initKoin`).

**Miroir api (correction de plan)** : la tâche T021 ci-dessus écrivait `lower(name)` sur la seule supposition du plan initial ; la trace du prepared statement (T022 côté api) a donné `UPPER("quiz"."name") LIKE UPPER(?)` — l'index livré porte sur `upper(name) gin_trgm_ops`. Détail et preuves : `api/specs/EXP-02A-rechercher-quiz/tasks.md` §Implémentation. Le correctif post-revue (T102) réaligne l'index et le prédicat sur `plantaludum_unaccent(upper(name))`.

**Gates réelles (sorties Gradle de cette session)** :

| Gate | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **68 tests, 0 échec, 0 erreur, 0 ignoré** (44 avant EXP-02A + 24 nouveaux : `SearchViewModelTest` 18, `SearchRepositoryNoCacheTest` 6) |
| `./gradlew :shared:iosSimulatorArm64Test --tests "org.plantaludum.mobileapp.features.search.*"` | **24 tests, 0 échec** (les 2 classes de test filtrées) |
| `./gradlew :androidApp:assembleDebug` | **BUILD SUCCESSFUL** ; APK 27,7 Mo régénéré, classes `features.search` présentes dans les `.dex` |

**Décisions d'implémentation consignées**

- **`SearchBar` → repli `OutlinedTextField`** (décision du plan, T052/T093) : dans `1.11.0-alpha07`, `SearchBar` est un `Surface` expérimental piloté par `SearchBarState` destiné à héberger les résultats **dans** la barre dépliante ; il ne peut pas porter le champ persistant + segments + liste séparée décrits par la spec. Repli retenu : `OutlinedTextField` arrondi + icône recherche en tête + bouton effacer en queue (même rendu, API stable). Écart visuel assumé, spec inchangée.
- **Isolation du cache Explorer (FR-014)** : `DefaultQuizRepository.searchQuizzes` appelle `quizRemoteDataSource.searchQuizzes(page, size, name)` puis `resolveTaxons(...)` ; il n'appelle **ni** `replaceFeed` **ni** `getCachedQuizzes`. `resolveTaxons` ne fait que `getTaxons(...)` (cache taxon **en lecture**) et résout le payload en mémoire ; une erreur réseau remonte telle quelle. Test dédié : `SearchRepositoryNoCacheTest` (fake local qui échoue si le cache feed est touché).
- **Point d'insertion partagé avec le feed** (T081) : uniquement le remote HTTP (`QuizRemoteDataSource`, paramètre `name` avec valeur par défaut) et les mappers (`toQuiz`/`QuizSpecies.toQuizSpecies`/`resolveTaxons`), plus la carte `QuizCard` en présentation. `FeedViewModel.getQuizzes` et la logique `replaceFeed` restent intacts ; aucune feature flag ni branche dans le chemin feed.
- **Obsolescence** : chaque frappe annule le job de debounce et la requête en vol et incrémente `requestToken` ; une réponse dont le token a changé est ignorée. Pendant les 300 ms de debounce, la liste précédente reste affichée puis est remplacée (liste + pagination reparties à zéro) : « aucun résultat d'un ancien terme ne s'affiche » est tenu au moment où la requête du nouveau terme part.
- **Seuils** : `trim()` avant le seuil ; 1 caractère → état « saisie insuffisante » immédiat (aucune requête, annulation en vol) ; terme borné à 100 caractères (`take(100)`) ; vide/blanc → invitation immédiate.
- **i18n** : 16 clés `search_*` ajoutées dans `values`, `values-en`, `values-fr` ; `feed_search_placeholder` retiré des trois locales (aucun usage Kotlin, placeholder trompeur « un quiz, une plante… »).
- **Fakes de tests existants** : `FakeRemoteDataSource` (`QuizCacheTest`) et `FakeQuizRepository` (`FeedViewModelTest`) ont suivi les nouvelles signatures (paramètre `name`, méthode `searchQuizzes`) ; **aucune assertion modifiée**, les 20 tests Explorer restent verts.

**Reste à faire / limites**

- **T092 (V1–V11)** : non exécuté dans cette session — exige un appareil/émulateur et l'API locale migrée/seedée. Scénarios prêts dans `quickstart.md` (voir aussi le rapport au lead).
- **Tranche `api`** (T010–T033) : hors périmètre de cette session mobile ; l'échappement `%`/`_` et l'index trigram sont livrés côté `api`. Tant que la tranche API n'est pas déployée, `%`/`_` restent des jokers côté serveur (comportement inchangé, pas bloquant pour le mobile).
- **`/speckit.analyze` CLI** : non relancé ; revue manuelle spec ↔ plan ↔ tasks sans divergence critique/élevée sur la tranche mobile.

---

## Phase 11: Correctifs post-revue utilisateur (T100+, à implémenter)

**Contexte** : revue utilisateur du 2026-12-01, merge refusé temporairement ; quatre correctifs ordonnés. Détail des plans : `plan.md` §« Correctifs post-revue (détail d'exécution mobile) » et `api/specs/EXP-02A-rechercher-quiz/plan.md` §Design E ; état vérifié et risques : `~/.claude-mem/deliverables/plantaludum/exp02a-fix-plan.md`.

### A. [api] Filtre `name` insensible aux accents (miroir de `api/specs/EXP-02A-rechercher-quiz/tasks.md`)

- [ ] T100 [US-api4] [api] ChangeSet `quiz-5-unaccent-extension` (`CREATE EXTENSION IF NOT EXISTS unaccent`, rollback `DROP EXTENSION IF EXISTS`) — idempotent, `mvn -N liquibase:update`, jamais au boot.
- [ ] T101 [US-api4] [api] ChangeSet `quiz-6-unaccent-dictionary-function` : wrapper **IMMUTABLE** `plantaludum_unaccent(text)` (dictionnaire qualifié `'public.unaccent'::regdictionary`, rollback `DROP FUNCTION`) + note « dictionnaire gelé » dans `docs/liquibase-notes.md`.
- [ ] T102 [US-api4] [api] ChangeSet `quiz-7-quiz-name-trgm-unaccent-index` : drop `idx_quiz_name_trgm` puis recréation sur `plantaludum_unaccent(upper(name)) gin_trgm_ops` ; rollback qui restaure `upper(name) gin_trgm_ops`. **`quiz-3`/`quiz-4` non modifiés** (exécutés en dev).
- [ ] T103 [US-api4] [api] `QuizPersistenceAdapter` : filtre `name` en **pré-requête SQL brute** (`plantaludum_unaccent(upper(name)) LIKE '%' || plantaludum_unaccent(upper(:pattern)) || '%'`, `escapeLike` conservé) + `where("id").in(...)` ; ensemble vide → page vide ; authz/tri/pagination inchangés.
- [ ] T104 [US-api4] [api] Tests : « Espèces du jardin » ; `espece`/`ESPECES` → trouvé ; `pres` → « Flore des prés » ; jokers littéraux avec accents ; page vide sans correspondance ; test de migration mis à jour (extension `unaccent` + fonction + index réaligné) — assertions d'échappement inchangées.
- [ ] T105 [US-api4] [api] `EXPLAIN` refait sur la nouvelle expression (base de mesure ~200k, supprimée après) ; décision plans génériques reconsignée.
- [ ] T106 [US-api4] [api] Preuve de contrat intact : `git status --porcelain api/sdk/` vide ; tests web/use case verts sans modification d'assertions ; `mvn -N liquibase:update` + vérifs SQL sur dev.
- [ ] T107 [US-api4] [api] Gate : `mvn -pl quiz -am test` puis **`mvn clean test`** (caches `kotlin-ic` : `clean` exigé si la gate paraît trop rapide) ; commit `feat(quiz): make the name filter accent-insensitive with unaccent`.

### B. [mobile] Explorer sur l'endpoint feed dédié (item 2 de la revue)

- [x] T120 [US1-fix] [mobile] `shared/.../features/explore/data/network/QuizRemoteDataSource.kt` : interface **feed-only**, méthode `getFeed(page, size)` (le paramètre `name` disparaît de ce chemin) ; KDoc de `QuizPageDto` généralisé (« une page de quiz, en termes SDK »).
- [x] T121 [US1-fix] [mobile] `PlantaludumQuizRemoteDataSource` : appeler `apiClient.feed.getFeed(page, size, includeTaxon = true, includeTaxonPreview = true)` et mapper `FeedPageDtoOut` → `QuizPageDto` (`items = envelope.items.mapNotNull { it.quiz }` — feed v1 = items `QUIZ` seulement, un éventuel item non-quiz est ignoré, comportement documenté).
- [x] T122 [US1-fix] [mobile] `DefaultQuizRepository.getQuizzes` : basculer sur `getFeed(page, size)` — cache Room (accumulation page 0+), TTL, repli hors ligne et états **inchangés** (FR-014/EXP-01) ; supprimer `searchQuizzes` de l'implémentation et de l'interface `QuizRepository` (feed redevient feed-only).
- [x] T123 [US1-fix] [mobile] Extraction du **résolveur de métadonnées taxon** (`TaxonMetadataResolver`) à partir de `resolveTaxons` — une seule règle TTL/stale, partagée feed + recherche.
- [x] T124 [US1-fix] [mobile] Flow-back EXP-01 : consigner dans `specs/001-parcourir-quiz-disponibles/plan.md` (section flow-back, addition datée) le passage de l'Explorer à `GET /api/v1/feed` — fait dans ce plan de fix, à relire.

### C. [mobile] Data source + repository dédiés dans le module search (item 3)

- [x] T125 [US1-fix] [mobile] Créer `shared/.../features/search/data/network/SearchQuizRemoteDataSource.kt` (+ interface) : `apiClient.quizzes.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` → `QuizPageDto` (réutilise le DTO miroir SDK, pas de duplication).
- [x] T126 [US1-fix] [mobile] Créer `features/search/domain/SearchQuizRepository.kt` + `features/search/data/repository/DefaultSearchQuizRepository.kt` : réseau uniquement, **aucun** `replaceFeed`/`getCachedQuizzes`, métadonnées taxon via le résolveur partagé (cache taxon en lecture).
- [x] T127 [US1-fix] [mobile] `SearchViewModel` : injecter `SearchQuizRepository` ; `SearchModule` : fournir data source + repository + ViewModel ; `exploreModule` reste feed-only.
- [x] T128 [US1-fix] [mobile] Tests adaptés **sans toucher aux assertions** : `SearchRepositoryNoCacheTest` → `DefaultSearchQuizRepository` + fake du data source search ; `QuizCacheTest.FakeRemoteDataSource` → `getFeed(page, size)` ; `FeedViewModelTest.FakeQuizRepository` → suppression de l'override `searchQuizzes` ; `SearchViewModelTest` → fake `SearchQuizRepository`. Les 20 tests Explorer restent verts.

### D. [mobile] Hygiène des commentaires (item 4)

- [x] T129 [US1-fix] [mobile] Retirer des commentaires du **code mobile** (sources + tests, ~56 occurrences dans 25 fichiers — liste exacte dans le livrable de fix) toutes les références méta (`EXP-01`/`EXP-02A`/`Q…=A`/`NQ…`/`FR-…`/`SC-…`/`US…`), en **conservant le contenu technique** (pourquoi, comportement, limites) ; ne pas toucher aux dossiers `specs/` ; mobile uniquement. **Décision utilisateur (2026-12-01) : balayage LIMITÉ au périmètre de la branche** — seuls les fichiers de code ajoutés ou modifiés par `feat/exp-02a-rechercher-quiz` sont balayés (`features/search/**`, `features/explore/data/network/QuizRemoteDataSource.kt`, `PlantaludumQuizRemoteDataSource.kt`, `features/explore/data/repository/{DefaultQuizRepository,TaxonMetadataResolver}.kt`, `features/explore/domain/QuizRepository.kt`, `app/shell/AppShell.kt`, `core/di/initKoin.kt`, et les tests `features/search/*`, `FeedViewModelTest`, `QuizCacheTest`, `FeedRemoteDataSourceTest`). Les marqueurs hérités d'EXP-01 dans des fichiers **déjà sur `main` et non touchés par la branche** (`QuizCard`, `FeedScreen`, `SpeciesCard`, `QuizMapper`, `RoomQuizLocalDataSource`, `DatabaseMigrations`, `QuizDao`, `TaxonEntity`, `Modules.kt`, `App.kt`, …) **restent en place**. Preuve finale attendue : grep sur ce périmètre → 0 match.

### E. Gates et validation des correctifs

- [x] T130 [mobile+api] Gates : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug` ; côté api `mvn -pl quiz -am test` puis **`mvn clean test`**. — volet mobile fait (72 tests Android, 48 iOS filtrés, APK OK) ; volet api laissé à la session parallèle.
- [ ] T131 [mobile] Validation `quickstart.md` V1–**V12** sur appareil/émulateur avec l'api locale migrée (extension `unaccent` + index réaligné) : notamment **V12** — « espece » (sans accent) DOIT retrouver le quiz « Les fleurs des prés »/« Espèces… » ; Explorer chargé via `/feed` (V1–V3 inchangés côté UI).
- [x] T132 [api+mobile] Flow-back : cocher les checklists des deux dépôts ; consigner le rendu SQL final, l'`EXPLAIN` refait et les éventuels replis ; relecture manuelle spec ↔ plan ↔ tasks (0 divergence critique/élevée attendue). — volet mobile consigné ci-dessous ; volet api (SQL/`EXPLAIN`) laissé à la session parallèle.

**Checkpoint** : « espece » trouve « espèce » ; Explorer servi par `/api/v1/feed` avec cache/offline intacts ; la recherche vit dans son module (feed-only vs search-only) ; commentaires de code sans références méta ; gates vertes des deux côtés ; `sdk/` byte-identique.

---

## Flow-back correctifs post-revue — volet mobile (2026-12-01)

**Commits** (empilés sur `1767413`, push **sans merge**) :

1. `9d15adf docs(exp-02a): plan the post-review fixes (feed endpoint, search module, comment sweep)` — les 9 fichiers specs amendés (dont le flow-back EXP-01).
2. `f555aaf refactor(search): give the quiz search its own data source and repository` — T125–T129 (data source + repository search, `TaxonMetadataResolver` partagé, `SearchViewModel`/`SearchModule`, tests adaptés, 1 nouveau test d'endpoint).
3. `58564ca refactor(explore): serve the explorer from the dedicated feed endpoint` — T120–T124 (feed-only remote `getFeed`, mapping `FeedPageDtoOut`, retrait de `searchQuizzes` du repository du feed, 3 nouveaux tests d'endpoint).
4. `chore(search): drop spec references from the code comments` — T129 (sweep des commentaires du périmètre de la branche).

**Gates réelles (sorties Gradle de cette session, `clean` + `--rerun-tasks --no-build-cache`)** :

| Gate | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | **72 tests, 0 échec, 0 erreur** — 68 précédents + 4 nouveaux (`FeedRemoteDataSourceTest` 3, `SearchRemoteDataSourceTest` 1) ; relancé sans cache après `clean`. |
| `./gradlew :shared:iosSimulatorArm64Test --tests "features.search.*" --tests "features.explore.Feed*" --tests "…QuizCacheTest"` | **48 tests, 0 échec** (SearchViewModel 18, SearchRepositoryNoCache 6, SearchRemoteDataSource 1, FeedViewModel 6, FeedRemoteDataSource 3, QuizCache 14). |
| `./gradlew :androidApp:assembleDebug` | **BUILD SUCCESSFUL** ; APK 26,5 Mo régénéré, classes `features.search` présentes dans 5 `.dex`. |

Les 20 tests Explorer (FeedViewModel 6, QuizCache 14) restent verts avec les **assertions d'origine** : seuls les fakes ont suivi les signatures (`getFeed(page, size)` ; `FakeQuizRepository` sans override de recherche ; `DefaultQuizRepository` construit avec le résolveur).

**Décisions et écarts d'implémentation**

- **`TaxonMetadataResolver`** : `features/explore/data/repository/TaxonMetadataResolver.kt`, enregistré `singleOf` dans `exploreModule`, injecté dans les deux repositories (`DefaultQuizRepository`, `DefaultSearchQuizRepository`). La règle TTL/stale/fraîche n'existe plus qu'à un seul endroit ; la politique (`TaxonCachePolicy`) reste fournie par le conteneur.
- **`DefaultQuizRepository`** : constructeur étendu d'un paramètre `taxonMetadataResolver` (Koin le résout ; le helper de `QuizCacheTest` a été adapté). `getQuizzes` change **uniquement** l'appel remote (`getFeed(page, size)`) ; accumulation de cache, TTL, repli hors ligne et `QuizPage.isFromCache` inchangés.
- **`QuizPageDto`** : reste défini dans `features/explore/data/network/QuizRemoteDataSource.kt` avec un KDoc généralisé ; réutilisé tel quel par le data source search (aucune duplication du miroir SDK).
- **Mapping feed** : `items.mapNotNull { it.quiz }` — le feed v1 n'émet que des items `QUIZ` ; un item non-quiz est ignoré (testé) et `totalElements`/`totalPages` sont relayés tels quels (donc `totalElements` peut compter un item non affichable si le feed en émettait un jour — limite documentée).
- **Tests d'endpoint ajoutés** (non prévus explicitement, mais l'objet du correctif) : `FeedRemoteDataSourceTest` vérifie le chemin `/api/v1/feed` + les paramètres + le mapping et l'erreur serveur ; `SearchRemoteDataSourceTest` vérifie `/api/v1/quizzes/search` + `name`. Une régression d'endpoint était invisible aux tests de ViewModel/repository qui faussent le data source.
- **T129 — périmètre** (décision utilisateur) : balayage limité aux fichiers de code ajoutés/modifiés par la branche. Preuve : grep `EXP-0|Q[0-9]=|NQ[0-9]|FR-0|SC-0|US[0-9]` sur ce périmètre → **0 match** ; les marqueurs hérités d'EXP-01 dans des fichiers non touchés par la branche restent en place (`QuizCard`, `FeedScreen`, `SpeciesCard`, `QuizMapper`, `RoomQuizLocalDataSource`, `DatabaseMigrations`, `QuizDao`, `TaxonEntity`, `Modules.kt`, `App.kt`, `ApiClientTest`, `WelcomeScreen`).
- **Aucun** changement de contrat, de SDK (0.2.0), de migration Room ni du dépôt `api` (`git status --porcelain` vide côté api et `sdk/`).

**Reste à faire**

- **T131 / V12–V13** : validation device non exécutée ici (nécessite un appareil et l'API locale migrée avec `unaccent`). V12 exige la tranche api T100–T107 déployée ; V13 est vérifiable dès maintenant avec le SDK 0.2.0 (Explorer via `/feed`).
- Volets `api` T100–T107 (unaccent, index, `EXPLAIN`) et T132 api : session parallèle.

---

## Phase 12: Remplacement par le FTS natif PostgreSQL (2026-12-02, décision user — T140+, à implémenter)

**Contexte** : REVENu de décision user — « Utilise le FTS natif de PostgreSQL… Ne pas choisir de langue. » Critère d'acceptation : **« pres fleur » DOIT retourner « Les fleurs des prés »**. **AUCUN code mobile dans cette tranche** : le paramètre HTTP `name` et le SDK 0.2.0 sont inchangés ; seuls les documents `specs/002-rechercher-quiz/` changent (quickstart, contrat, data-model, spec/plan/tasks/checklist/research). Miroir exact de `api/specs/EXP-02A-rechercher-quiz/tasks.md` Phase 7 ; état vérifié + alternatives rejetées : `~/.claude-mem/deliverables/plantaludum/exp02a-fts-plan.md`.

### A. [api] FTS natif (miroir)

- [ ] T140 [US-api5] [api] Reconsolider le changelog : `quiz-3-unaccent-extension` (`pg_trgm` **supprimé**) + `quiz-4-quiz-name-unaccent-function` (inchangé) + **`quiz-5-quiz-name-search-fts`** (colonne générée `name_search` + index GIN `idx_quiz_name_search`) ; rollbacks index+colonne → fonction → extension, jamais `CASCADE`.
- [ ] T141 [US-api5] [api] Réconcilier la base dev : rollback des 3 changeSets actuels puis `mvn -N liquibase:update` ; vérifs SQL (`pg_extension` = `unaccent` seul, plus d'index trigram, colonne et index FTS présents, lexèmes du critère user).
- [ ] T142 [US-api5] [api] `QuizPersistenceAdapter` : branche SQL native quand `name` est présent — `tsquery` construite **en SQL** (tokenisation `[[:alnum:]]+` sur `lower(plantaludum_unaccent(:term))`, `string_agg(m[1] || ':*', ' & ')`, `to_tsquery('simple', :q)` lié) ; aucun mot valide → page vide documentée ; `COUNT` natif + page `ORDER BY ts_rank DESC, created_at DESC, id ASC LIMIT/OFFSET` ; entités rechargées par ids de page (authz en défense en profondeur) puis réordonnées ; `sort`/`direction` ignorés quand `name` est présent ; chemin sans `name` inchangé.
- [ ] T143 [US-api5] [api] Retirer du chemin FTS la pré-requête `LIKE` et **`escapeLike`** (consigné : `%`/`_` deviennent inert par tokenisation, plus littéraux).
- [ ] T144 [US-api5] [api] Tests : critère user « pres fleur » → « Les fleurs des prés » ; « pres » seul ; accents ; casse ; **ET strict** ; **préfixes** (« fleur »→« fleurs », « de »→« des ») ; aucun mot valide ; **ordre pertinence/récence/id** ; pagination stable ; authz × `name` ; `taxonId` + `name`. Remplacer les tests de l'ère LIKE (« 100% fleurs » trouvé par « 100 fleurs » **et** « 100% fleurs »).
- [ ] T145 [US-api5] [api] Test de migration : `unaccent` **seul**, fonction, colonne générée, GIN — **aucun** `pg_trgm`/`idx_quiz_name_trgm` ; `EXPLAIN` FTS consigné (base de mesure ~200k, supprimée après).
- [ ] T146 [US-api5] [api] Mettre à jour `docs/liquibase-notes.md` : dictionnaire gelé, **repli identité** si extension refusée, **FTS = noyau PostgreSQL** (aucune extension supplémentaire), colonne générée (réécriture de table), retrait des notes trigram.
- [ ] T147 [US-api5] [api] Preuve de contrat intact : `git status --porcelain api/sdk/` vide ; tests web/use case verts sans modification d'assertions.
- [ ] T148 [US-api5] [api] Gates : `mvn -pl quiz -am test` puis **`mvn clean test`** complet (piège `kotlin-ic`) ; commit `feat(quiz): replace the name filter with native postgres full-text search`.
- [ ] T149 [US-api5] [api] Relance de validation de l'instance locale : **`mvn -DskipTests install`** puis relance + curl health AVANT tout scénario (leçon du `diagnostic-v12-unaccent.md`).

### B. [mobile-docs] Documentation seule (aucun code mobile)

- [x] T150 [US-api5] [mobile-docs] Quickstart `specs/002-rechercher-quiz/quickstart.md` (DOCS SEULEMENT) : **V12 réécrit sur le critère user** — « pres fleur » → « Les fleurs des prés » ; « pres » seul → toujours trouvé ; + **V12b** (préfixes, accents, casse, jokers inert) et **V14** (ordre pertinence) ; blocs SQL/curl mis à jour vers le FTS (`to_tsvector`, lexèmes, `EXPLAIN` GIN) ; **rappel de la procédure de relance 8081** (`mvn -DskipTests install`, cause du faux V12 précédent — diagnostic dans `api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md`). *(Relu contre le code mobile le 2026-12-02 : lexèmes corrigés en `les`/`fleurs`/`des`/`pres` (config `simple` = pas de stemming), curls alignés sur le port 8081 de l'instance validée, commande de relance explicite, et précision ajoutée sur les paramètres réellement envoyés (`name` + pagination/décorations + défauts `sort`/`direction` du SDK, ignorés par le serveur). Les autres docs du dossier (spec, plan, contrat, data-model, research, checklist) sont amendées dans la même révision.)*

### C. Flow-back

- [ ] T151 [api+mobile] Flow-back : cocher les checklists des deux dépôts ; consigner le SQL final, l'`EXPLAIN` FTS, la réconciliation dev ; relecture manuelle spec ↔ plan ↔ tasks — plus aucune attente « sous-chaîne » ni « trigram » vivante côté mobile ou api.

**Checkpoint** : « pres fleur » retourne « Les fleurs des prés » (critère user) ; `%`/`_` inert ; ordre pertinence + départage récence, pages stables ; `pg_trgm` absent du changelog et de la base ; `unaccent` seul ; `sdk/` byte-identique ; `mvn clean test` vert ; **zéro code mobile modifié**.
