# Specification Quality Checklist: EXP-02B — Filtrer et trier les quiz

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-02
**Updated**: 2026-12-02 (phase `speckit-tasks` — **écarts M résolus selon décisions lead 2026-12-02** : retouches chirurgicales de `spec.md`/`research.md`/`data-model.md`/`contracts/api-contract.md`/`plan.md` ; `tasks.md` (T180–T196) et `quickstart.md` (V1–V14) écrits) ; **même jour, raffinement round 2 sur l'analyze** (`analysis.md`, écarts M1–M6) : `tasks.md`/`plan.md`/`quickstart.md` ajustés selon décisions lead — traçabilité §6 ; **phase implement mobile : C-A1/A6 confirmé user 2026-12-02 — aucune version publiée, aucun store** (§7)
**Feature**: [spec.md](../spec.md)
**Statut**: **Approved** puis **révisé le 2026-12-04 (PLANT-47)** — Explorer sans UI de filtres/tris, feuille Rechercher à application différée (« Réinitialiser » + « Appliquer », maquette `841:4265`) ; `research.md`, `data-model.md`, `contracts/api-contract.md`, `plan.md` écrits ; **`tasks.md`/`quickstart.md` écrits en phase tasks puis raffinés sur l'analyze (round 2, 2026-12-02)** ; `analysis.md` ajouté en phase analyze ; **phase implement mobile exécutée sur `feat/exp-02b-filtrer-trier-quiz` (non mergée, non publiée)** ; C-A1/A6 clos (voir §7).

## Content Quality

- [x] No implementation details in §Requirements (détails dans `research.md`/`data-model.md`/`contracts/`/`plan.md` ; seuls les noms contractuels `type`/`sort`/`EDITORIAL` apparaissent, en §Key Entities)
- [x] Focused on user value and business needs (US1..US3 = critères Notion 1..3 ; US4 = honnêteté hors ligne et non-régression)
- [x] Written for non-technical stakeholders (§User Scenarios ; §Requirements nomme les paramètres du contrat, attendu pour une tranche produit + API)
- [x] All mandatory sections completed (Périmètre, User Scenarios, Edge Cases, FR, Key Entities, SC, Assumptions, Clarifications, Out of Scope, Traçabilité)
- [x] Aucun marqueur « à trancher » ne subsiste (Q1..Q9 tranchées le 2026-12-02 ; **Q7 fusionnée dans Q6, trace consignée — M9 résolu** ; choix de plan C-M1..C-M6 **adoptés** par les décisions lead 2026-12-02, voir §Choix contestables du plan — M12)

## Requirement Completeness

- [x] Les 3 critères Notion sont couverts (FR-001 ; FR-002/FR-003 ; FR-005/FR-006/FR-007) — preuves US1/US2/US3 + V2..V5
- [x] « Mes quiz » couvert (FR-001, US1 #4 et #7, V3 : exclusivité, anonyme, déconnexion)
- [x] Tâche technique « seeder dev enrichi » identifiée (Assumptions, `plan.md` §Validation V4/V6, dépendance `api` FR-014)
- [x] Contrainte SDK 0.3.0 coordonnée identifiée (Assumptions, SC-007, `contracts/api-contract.md` §Verdict, `plan.md` §Ordre d'exécution)
- [x] « Autres filtres/tris » traités (research §7 : P3 retenu ; P1/P2/P4..P10 consignés ; FR-017 exclut le reste)
- [x] Requirements testable and unambiguous (matrice §1 ; réserves M1, M2, M4, M7 **résolues — décision lead 2026-12-02**)
- [x] Success criteria measurable (SC-001..SC-007) — SC-002 = ordre déterministe à données figées (D1)
- [x] Success criteria technology-agnostic (SC-001..SC-006 produit ; SC-007 est une gate de livraison assumée)
- [x] Acceptance scenarios defined (US1..US4 : 7 + 7 + 6 + 7 scénarios)
- [x] Edge cases identified (zéro partie structurel, compteurs mouvants, anonyme, déconnexion/session expirée, terme court, changement de terme, quiz système, hors ligne par défaut)
- [x] Scope clearly bounded (tableau §Périmètre v1 + Out of Scope + FR-017)
- [x] Dependencies and assumptions identified (SDK 0.3.0, seeder enrichi, ordre de déploiement, maquette)

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria (**M5, M1, M2 résolus — décision lead 2026-12-02** : FR-016 gagne US4 #8 + preuve par diff + V1 ; FR-010/FR-011 normés sur les deux onglets)
- [x] User scenarios cover primary flows (filtre, tri, visibilité/reset, concurrence/hors ligne)
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification
- [x] Dependencies resolved (décisions Q1..Q9, Q7 fusionnée dans Q6) — **restent ouverts côté livraison** : publication SDK 0.3.0 (**accord utilisateur + go explicite** — `release.sh minor` depuis `main`, tasks api T178, analyze A3 ; **C-A1/A6 confirmé user 2026-12-02 : aucune version publiée, aucun store**), seeder enrichi (tasks api T172–T175) ; **choix C-M1..C-M6 adoptés** (décisions lead 2026-12-02 : M4, M13, M14 + tranches tasks T180–T191 — M12 résolu)

## Corrections clarify intégrées

- [x] 2 langues (3 dossiers de ressources : `values`, `values-en`, `values-fr`)
- [x] Zéro partie structurellement (pas « froid »)
- [x] Aucun **nom** d'auteur exposé (l'id l'est)
- [x] FR-013 : « aucune différence de contenu ni d'ordre »
- [x] Ordre stable → ordre total déterministe + dédoublonnage (D1)
- [x] Départage : date suit la direction, id ASC (D2)
- [x] Pas de reset d'origine au changement de terme (D3)
- [x] État vide filtré : nouvelle chaîne + action (D5)
- [x] Dérive `name` « substring » → corrigée au flow-back (plan)
- [x] EXP-03/EXP-02B dans les specs 002/EXP-02A → alignement au flow-back (plan)
- [x] A–Z correct sous `en_US.utf8` (hors périmètre v1)
- [x] Commentaire `./seed` obsolète → corrigé côté api (plan)

## Phase checklist — vérification des exigences (2026-12-02)

### 1. Matrice FR → décision → preuve

| FR | Décision / défaut | Scénario(s) | Test / validation | Verdict |
|---|---|---|---|---|
| FR-001 | Q1, Q4, D10 | US1 #1..#7 | `QuizSearchRemoteDataSourceTest`, `FeedViewModelFilterTest`, `SearchViewModelFilterTest` ; V2, V3 | OK (**analyze M4** : `canFilterMine = profile?.subject != null`, réconciliation sur `subject` — décision lead 2026-12-02) |
| FR-002 | Notion 2, D16 | US2 #2 | `QuizFiltersTest` + ordre serveur ; V4 | OK |
| FR-003 | Q2, Q9, D16 | US2 #1, #3 | idem + `api` FR-008 ; V4 | OK (test de remplaçabilité côté `api` — **A1 résolu**, normé dans FR-012 api) |
| FR-004 | Q1, Q6, Q8 | US2 #5, #6 | `QuizFiltersTest` ; V1, V10 | OK |
| FR-005 | Q5, D13 | US3 #6 | UI device ; V5, V14 | OK (a11y feuille **normée** FR-005/FR-015 — décision lead 2026-12-02, M7) |
| FR-006 | Q5, D6 | US3 #1, #3 | UI device ; V5 | OK (Independent Test aligné pastille comptée + bouton — décision lead 2026-12-02, M4) |
| FR-007 | D9 | US3 #2, #5 | `FeedViewModelFilterTest`, `SearchViewModelFilterTest` ; V5, V12 | OK |
| FR-008 | D9, D12 | US4 #1 | `FeedViewModelFilterTest`, `SearchViewModelFilterTest` ; SC-005 ; V7 | OK (**analyze M2/M3** : reset `isLoadingMore`/`loadMoreError` au rechargement ; échec avec liste conservée ⇒ liste vidée + `ErrorState` — décision lead 2026-12-02) |
| FR-009 | Q3, D7 | US4 #4 | `FilteredQuizRepositoryNoCacheTest` ; V8 | OK |
| FR-010 | Q3 | US4 #3 | V8 | OK (M1 résolu : Rechercher ⇒ navigation Explorer, état conservé via `saveState` — décision lead 2026-12-02 ; V8 élargi) |
| FR-011 | D5 | US1 #5, US3 #4 | V9 | OK (M2 résolu : FR-011 norme le vide filtré de Rechercher, V9 élargi « terme + filtres » — décision lead 2026-12-02) |
| FR-012 | Permissions EXP-01/02A | US1 #3 | authz `api` (FR-012) | OK |
| FR-013 | Corrections clarify | US2 #5, US4 #5 | SC-004 (tests existants inchangés) | OK |
| FR-014 | D8 | US4 #7 | V13 (+ `QuizFiltersTest`) | OK (M11 partiel : défauts par onglet couverts par `QuizFiltersTest` (T180) ; perte au process = V13, conception mémoire) |
| FR-015 | D11 | US2 #7 | SC-006 ; V14 | OK (M3 + M8 résolus : clés énumérées + pluriel correct « 1 actif / 2 actifs » — décision lead 2026-12-02) |
| FR-016 | D14 | US4 #8 | diff sans carte + V1 | OK (M5 résolu — décision lead 2026-12-02) — **supersédée le 2026-12-07 par EXP-02C pour la ligne auteur et le badge « Officiel » seuls** (`specs/004-…`) |
| FR-017 | Q1, research §7 | — | `QuizFiltersTest` (options autorisées) | OK (M6 résolu : la feuille n'expose que les options autorisées — décision lead 2026-12-02) |

### 2. Couverture

- [x] **Notion 1 — origine** : FR-001, US1 #1..#7, V2/V3 ; sémantique officiels/communautaires/Mes quiz alignée sur `api` (`EDITORIAL`, `USER_REGISTERED`, `author`)
- [x] **Notion 2 — popularité et nombre de plantes** : FR-002/FR-003, US2 #1..#4, V4 ; popularité = parties `COMPLETED` (Q2), `PLANT_COUNT` = `COUNT(DISTINCT taxon_id)` du quiz entier
- [x] **Notion 3 — filtres visibles + reset un tap** : FR-005/FR-006/FR-007, US3 #1..#6, V5 ; bottom sheet M3 + pastille + reset hors feuille, visible pendant le défilement
- [x] **Mes quiz** : FR-001, US1 #4 (exclusif, toute visibilité), #7 (déconnexion → Tous), V3
- [x] **Seeder dev enrichi** : Assumptions, `plan.md` §Validation, `api` FR-014 ; dépendance explicite pour V4/V6/V9
- [x] **SDK 0.3.0** : SC-007, Assumptions, contrat §SDK ; publication avant validation finale
- [x] **Popularité remplaçable** : FR-003 (définition serveur) ; composant + test de substituabilité portés par `api` FR-008/plan D et **normés dans FR-012 api (A1 résolu — décision lead 2026-12-02)**
- [x] **Départages** : FR-002/FR-003 (« plus récents d'abord ») + contrat §Ordre + `api` FR-007 ; **X1 résolu : contrat corrigé (décision lead A5 — 2026-12-02)**
- [x] **i18n FR/EN (3 dossiers)** : FR-015, SC-006 ; **M3/M8 résolus : clés énumérées dans FR-015, pluriel correct via ressource plurielle**
- [x] **Accessibilité du contrôle de tri** : FR-015, US2 #7, V14 ; **M7 résolu : groupes radio de la feuille normés (FR-005/FR-015)**

### 3. Cohérence inter-dépôts (contrat mobile ↔ spec/data-model API)

| Élément | Mobile | API | Verdict |
|---|---|---|---|
| Origine → `type` | `OFFICIAL → EDITORIAL`, `COMMUNITY/MINE → USER_REGISTERED` | `QuizType.EDITORIAL` ; FR-001/FR-004 | OK |
| Mes quiz → `author` | `UserProfile.subject` | US1 #4 (authz `author = caller`) | OK |
| Tris | `NEWEST`, `POPULAR`, `PLANT_COUNT`, `RELEVANCE` | FR-005 (`NAME`, `CREATED_AT`, `POPULARITY`, `PLANT_COUNT`) | OK |
| `sort` absent | pertinence si `name`, sinon `CREATED_AT` | FR-006 | OK |
| `direction` | toujours `DESC` | défaut `DESC` | OK |
| Popularité | parties `COMPLETED` | FR-008 (métrique `CompletedGamesPopularity`) | OK |
| Nombre de plantes | espèces distinctes du quiz entier | FR-008 (non restreint par `taxonId`) | OK |
| Ordre / départage | `<col> <dir>, id ASC` sans `name` ; `<critère>, created_at <dir>, id ASC` pour agrégats et FTS avec tri (contrat corrigé) | FR-007 : agrégats seulement ; NAME/CREATED_AT sans `name` = `<col> <dir>, id ASC` | OK (**X1 résolu : contrat corrigé — décision lead A5, 2026-12-02**) |
| SDK 0.3.0 | bump + validation (« publié » = tag `sdk-v0.3.0` via `includeBuild` — analyze M1-b) | FR-011 + §Versionnement (montée coordonnée) | OK |
| Ordre de déploiement | renvoi au plan API | API nouvelle **avant** `liquibase:update` ; rollback inverse | OK, **X2** (non repris côté mobile) |
| Quickstart | V1..V14 **écrits (phase tasks 2026-12-02)** | gates §Gates + curls | OK |
| Feed | inchangé | FR-010 (`GetFeedUseCase` passe `CREATED_AT`) | OK |
| Erreurs enum | — | 400 Spring existant | OK |

> **X1** = écart de formulation A5 côté api (ordre `NAME`/`CREATED_AT` sans `name`) — **résolu le 2026-12-02 (décision lead)** : le contrat mobile §Ordre est corrigé. **X2** = l'ordre de déploiement (API avant `liquibase:update`) est normé côté api mais seulement référencé côté mobile ; renvoi au plan api assumé (aucune décision lead — reste informationnel).

### 4. Constitution

- [x] **Architecture** : `features/search` dépend déjà de `features/explore` (C-M2) ; domaine `QuizFilters` dans `features/explore/domain` ; aucun module nouveau ; aucune migration Room (D7)
- [x] **Choix de plan C-M1..C-M6 consignés et cohérents — adoptés** (décision lead 2026-12-02 — **M12 résolu**) : C-M1 (Pertinence + Plus récents sur Rechercher), C-M2 (data source généralisé dans `explore`, repris par la tranche T181), C-M3 (reset en barre supérieure, tranche T189), C-M4 (`UserProfile.subject`, confirmé par M14), C-M5 (pastille = nombre, confirmé par M4), C-M6 (application immédiate) ; statut consigné dans `plan.md` §Choix contestables
- [x] **Cache** : vues filtrées réseau uniquement, cache feed ni lu ni écrit (FR-009, D7) ; vue par défaut = EXP-01 intact
- [x] **Tests par dépôt** : `QuizSearchRemoteDataSourceTest`, `FilteredQuizRepositoryNoCacheTest`, `FeedViewModelFilterTest`, `SearchViewModelFilterTest`, `QuizFiltersTest` + tests existants inchangés (plan §F)
- [x] **Gates** : `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug` (plan §Gates)
- [x] **i18n** : 3 dossiers de ressources (FR-015, plan §E) — **clés énumérées + pluriel correct (`filters_cd_active_count`), M3/M8 résolus**
- [x] **États d'écran** : chargement sans flash, vide filtré (les deux onglets), erreur + retry, hors ligne + « Voir tous les quiz » (M1 : navigation Explorer sur Rechercher), partiel/cache (plan §D)
- [x] **Accessibilité** : content description du bouton, pastille non annoncée séparément, `selectableGroup`/`Role.RadioButton` (plan §D) — **normé produit FR-005/FR-015 (M7 résolu)**
- [x] **Figma** : `522:8880`, `23:1327` ; Explorer `469:4488` sans filtre → écart assumé (Q5)
- [x] **SDK généré** : consommé via la couche data, 0.3.0 déclarée, validation finale sur le tag `sdk-v0.3.0` via l'`includeBuild` existant (« publié », analyze M1-b, décision lead 2026-12-02) ; dette includeBuild conditionnel + dépôt Maven consignée hors périmètre (§Choix contestables du plan)
- [x] **Documentation / flow-back** : specs 001/002/EXP-02A, KDoc « substring » → FTS, checklist à cocher (plan §Flow-back)
- [x] **Fichier utilisateur** : `mobile/shared/build.gradle.kts` non touché
- [x] **Zéro code / commit / branche** en phase checklist

### 5. Écarts (gravité + où corriger)

- [x] **M1 — Moyenne — « Voir tous les quiz » hors ligne en Rechercher** — **résolu (décision lead 2026-12-02)** : sur Rechercher, l'action **navigue vers l'onglet Explorer** (feed lisible hors ligne via le cache EXP-01) ; l'état Rechercher (terme + filtres) survit via `saveState`, **aucun reset forcé** ; sur Explorer, reset + vue par défaut inchangés. Appliqué : `spec.md` FR-010 + US4 #3 ; `plan.md` §D ; V8 élargi.
- [x] **M2 — Moyenne — état vide filtré de Rechercher incomplet** — **résolu (décision lead 2026-12-02)** : FR-011 norme le vide filtré de Rechercher (terme + filtres ⇒ aucun résultat : `search_filtered_empty` avec le terme rappelé + « Réinitialiser » conservant le terme) ; le scénario **V9 couvre « terme + filtres → aucun résultat »** (plan §Validation + quickstart). Appliqué : `spec.md` FR-011 ; `plan.md` §Validation V9 ; `quickstart.md` V9.
- [x] **M3 — Moyenne — i18n incomplète** — **résolu (décision lead 2026-12-02)** : FR-015 énumère désormais **toutes** les clés (`filters_title`, `filters_section_origin`, `filters_section_sort`, `search_filtered_empty`, `filters_cd_button` avec son format EN) avec les libellés EN. Appliqué : `spec.md` FR-015.
- [x] **M4 — Faible — « résumé des choix actifs » non défini** — **résolu (décision lead 2026-12-02)** : l'Independent Test d'US3 attend désormais **pastille comptée + bouton « Réinitialiser » visible**, pas un résumé textuel. Appliqué : `spec.md` US3 (Independent Test).
- [x] **M5 — Faible — FR-016 sans preuve** — **résolu (décision lead 2026-12-02)** : l'invariance des cartes gagne le scénario **US4 #8**, une preuve par **diff de tranche** (aucun fichier carte modifié, `plan.md` §F) et **V1** sur appareil. Appliqué : `spec.md` FR-016 + US4 #8 ; `plan.md` §F + V1 ; matrice §1.
- [x] **M6 — Faible — FR-017 sans test d'exclusion** — **résolu (décision lead 2026-12-02)** : `plan.md` §F exige un test « la feuille n'expose que les options autorisées » (origines sans `MINE` hors connexion, tris par onglet, jamais A–Z/Plus anciens), porté par `QuizFiltersTest` (tranche T180). Appliqué : `plan.md` §F ; matrice §1.
- [x] **M7 — Faible — accessibilité de la feuille** — **résolu (décision lead 2026-12-02)** : FR-005 exige des groupes à choix unique **annoncés et navigables** au lecteur d'écran (rôle radio, groupe sélectionnable) ; FR-015 y renvoie. Appliqué : `spec.md` FR-005 + FR-015.
- [x] **M8 — Faible — pluralisation** — **résolu (décision lead 2026-12-02)** : le compte de `filters_cd_button` passe par la **ressource plurielle** `filters_cd_active_count` (FR « 1 actif » / « 2 actifs », EN « active »), jamais « 1 actifs ». Appliqué : `plan.md` §E ; principe normé dans FR-015.
- [x] **M9 — Faible — Q7 absent** — **résolu (décision lead 2026-12-02)** : trace « Q7 fusionnée dans Q6 » consignée dans `research.md` §0 (ligne dédiée) et `spec.md` §Clarifications.
- [x] **M10 — Faible — session expirée** — **résolu (décision lead 2026-12-02)** : edge case « 401 / session expirée en vue filtrée non-`MINE` » ajouté (erreur serveur + « Réessayer », filtres conservés, « Mes quiz » masqué tant que la session n'est pas rétablie). Appliqué : `spec.md` §Edge Cases.
- [ ] **M11 — Faible — rétention par onglet** : FR-014 reste vérifiée par V13 ; **partiellement couvert en phase tasks** — `QuizFiltersTest` (T180) couvrira les **défauts distincts par onglet** ; la perte au process relève de la conception mémoire (aucun test automatisé sans instrumentation). *Aucune décision lead sur M11 : reste ouvert en flow-back (V13).*
- [x] **M12 — Info — choix de plan** : C-M1..C-M6 **adoptés** (décision lead 2026-12-02) — statut consigné `plan.md` §Choix contestables ; tranches tasks T180–T191 et décisions M4/M13/M14 les entérinent.
- [x] **M13 — Faible — cohérence plan ↔ data-model : `isRefreshing`** — **résolu (décision lead 2026-12-02)** : `plan.md` §B aligné sur le `FeedState` réel (pas de champ `isRefreshing`) — liste non vide ⇒ conservée à l'écran avec indicateur discret ; liste vide ⇒ `isLoading`. Appliqué : `plan.md` §B.
- [x] **M14 — Faible — cohérence plan ↔ data-model : résolution de `authorId`** — **résolu (décision lead 2026-12-02)** : code vérifié (`FeedViewModel` observe déjà `ProfileSource`, aucun repository ne l'injecte) ⇒ le **ViewModel résout `authorId`** depuis `UserProfile.subject` et le **passe en paramètre** au repository/data source ; `data-model.md` aligné sur `plan.md` §A.5. Appliqué : `data-model.md` §Couche data.

## À cocher en phase implement / validation

- [ ] SDK 0.3.0 publié avant validation (constitution) — **« publié » = tag `sdk-v0.3.0` servi par l'`includeBuild` existant** (décision lead M1-b, 2026-12-02) ; **dev prouvé le 2026-12-02** : `dependencyInsight` → `plantaludum-api-kotlin-sdk:0.3.0 -> project :sdk (by composite build)` ; **C-A1/A6 confirmé user 2026-12-02 : aucune version publiée** (aucun store) ⇒ pas de fenêtre de montée coordonnée imposée ; publication et tag restent sous **go explicite** de l'utilisateur
- [x] Gates mobile exécutées (`:shared:testAndroidHostTest` 96/96 après la révision 2026-12-04, `:androidApp:assembleDebug` OK, `:shared:iosSimulatorArm64Test` 96 tests avec **1 échec pré-existant** `SharedCommonTest.gbifOccurrenceTest` — certificat GBIF production, reproduit sur `main` : environnemental, hors périmètre ; aucun test de la tranche en échec)
- [ ] Validation appareil V1..V14 (plan §Validation ; seeder enrichi + API migrée) — **non exécutée dans la tranche** : aucun émulateur/appareil attaché, instance 8081 de l'utilisateur intacte ; scénario prêt dans `quickstart.md`
- [x] Flow-back : specs 001/002 + KDoc + checklist cochée — **fait le 2026-12-02** : KDoc « substring » supprimé, libellés EXP-02A harmonisés (3 dossiers), `specs/002-rechercher-quiz/` réaligné (filtres+tri, pertinence par défaut sans tri, EXP-03 → EXP-02B (041), recherche d'espèce non planifiée), `specs/001-parcourir-quiz-disponibles/plan.md` complété ; volet `api/specs/EXP-02A-rechercher-quiz/` laissé au dépôt api

### 6. Raffinement `tasks.md` round 2 — analyze (2026-12-02), décisions lead appliquées

Lecture préalable : `analysis.md` (écarts M1–M6 + §9). Traçabilité des ajustements (« décision lead 2026-12-02 + analysis.md ») :

| Item analyze | Décision appliquée | Tâche(s)/lieu |
|---|---|---|
| M1 | **Option b** : « validation sur la 0.3.0 publiée » = build depuis `api/sdk` au **tag `sdk-v0.3.0`** via l'`includeBuild` EXISTANT (le build mobile ne résout jamais le dépôt Maven) ; dette « includeBuild conditionnel (`-PusePublishedSdk`) + dépôt Maven `plantaludum/api` » consignée **extension future** (adjacente à C-A4 api), hors périmètre ; dépendance T180 corrigée = api **T177** | T180, T192, T193, T194, T196 ; `plan.md` §Validation/§Ordre d'exécution/§Constitution/§Choix contestables ; `quickstart.md` |
| M2 | Reset `isLoadingMore`/`loadMoreError` au rechargement (un `loadNextPage` en vol annulé ne doit pas bloquer la pagination de la nouvelle vue) + tests | T184, T186 ; `plan.md` §B/§F |
| M3 | Échec de rechargement avec liste conservée ⇒ **vider la liste** puis `ErrorState` + « Voir tous les quiz » (pas d'échec silencieux sous un filtre) + tests | T184, T186, T189 ; `plan.md` §B/§D/§F |
| M4 | `canFilterMine = profile?.subject != null` (`subject` nullable) ; réconciliation uniquement sur la transition non-nul → nul quand `MINE` est actif | T180, T184, T186 ; `plan.md` §B |
| M5 | Ajustements de signatures de fakes/appels autorisés s'ils sont **neutres d'assertion** ; alternative moins coûteuse consignée (façade `SearchQuizRemoteDataSource` au-dessus du data source généralisé) | T181, T187 ; `plan.md` §F |
| M6/§9 | `MessageState`/`ErrorState` étendus d'un slot d'action ; nommage `QuizFilter*` vs `FeedFilters` existant ; premier `<plurals>` ; arbre non propre ⇒ **lecture préalable obligatoire de `analysis.md`** | T189, préalable de tranche (`tasks.md`) |
| Couplage api | Publication SDK = `release.sh minor` **depuis `main`** (analyze A3 api), accord explicite préalable ; **question magasin tranchée le 2026-12-02 (aucune version publiée)** | T196 ; `quickstart.md` ; ligne « Dependencies » ci-dessus |

**C-A1/A6 (question magasin) — CLOS le 2026-12-02** : confirmé par l'utilisateur, **aucune version publiée** ; voir §7. Merge, tag et publication restent sous go explicite.

## Notes

- Vérification faite par lecture croisée de `spec.md`, `research.md`, `data-model.md`, `contracts/api-contract.md`, `plan.md` et des checklists EXP-01/EXP-02A ; faits de code recoupés (SDK 0.2.0 `sort = CREATED_AT` par défaut, `FeedViewModel` sans jeton, icône filtre de Rechercher inerte, 3 dossiers de ressources).
- Aucun fichier non commité de l'utilisateur touché (`mobile/shared/build.gradle.kts`).
- M1..M10, M12, M13 et M14 **résolus (décisions lead 2026-12-02)** ; M11 reste ouvert (perte au process = V13 uniquement) ; X2 informationnel (renvoi au plan API assumé). **Round 2 (analyze, 2026-12-02)** : écarts `analysis.md` M1–M6 tranchés et appliqués (§6 ci-dessus). **Implémentation mobile (2026-12-02)** : C-A1/A6 clos (aucune version publiée), T180–T191 exécutées sur branche non mergée, gates et preuve SDK consignées §7.

### 7. Implémentation mobile (2026-12-02) — décisions et gates

- **C-A1/A6 — question magasin : CLOS** — confirmé user 2026-12-02 : **aucune version publiée, aucun store** (ni 0.2.0 ni autre). Conséquences : aucune fenêtre de montée coordonnée n'est imposée par une version installée ; la montée coordonnée API → SDK → mobile reste la règle de versionnement. Merge API, tag `sdk-v0.3.0`, `release.sh minor` et publication **restent sous go explicite de l'utilisateur** — non exécutés par la tranche.
- **T180–T191** exécutées sur `feat/exp-02b-filtrer-trier-quiz` (mobile), **non mergée** ; `shared/build.gradle.kts` (fichier utilisateur) jamais indexé.
- **Gates** : `:shared:testAndroidHostTest` **96/96 après la révision 2026-12-04** ; `:androidApp:assembleDebug` **OK** ; `:shared:iosSimulatorArm64Test` **1 échec pré-existant** (`SharedCommonTest.gbifOccurrenceTest`, certificat GBIF production) reproduit sur `main` ⇒ environnemental, aucun test de la tranche en échec.
- **SDK** : `dependencyInsight` → `plantaludum-api-kotlin-sdk:0.3.0 -> project :sdk (by composite build)` ; `EDITORIAL`, `POPULARITY`, `PLANT_COUNT` et `sort` nullable compilés et couverts par `QuizSearchRemoteDataSourceTest`.
- **T193/T194** (validation appareil V1–V14) restent à jouer ; scénario prêt dans `quickstart.md`. **T195 volet mobile fait** (specs 001/002).
- **C-A4 (tolérance d'enum, api `b97f6c6`) revérifiée le 2026-12-02** : l'`includeBuild` résout le SDK régénéré ; aucun `when` mobile sur les enums de modèles ⇒ aucune branche ajoutée, comportement figé par `QuizEnumToleranceTest` (quiz d'origine/visibilité inconnue = carte normale, FR-016 ; item de feed inconnu gardé seulement avec payload quiz). La dette distincte « includeBuild conditionnel + dépôt Maven » reste ouverte (hors périmètre).

### 8. Révision user feedback 2026-12-04 (PLANT-47) — point 2 supersédé le 2026-12-05

- [x] **Explorer sans filtres du tout** : bouton, pastille, reset, déclencheur de feuille et états/actions `FeedViewModel` dédiés retirés ; `FilteredQuizRepository`/`DefaultFilteredQuizRepository` supprimés ; feed de nouveau exactement EXP-01 (pagination, cache, hors ligne, ordre Plus récents).
- [x] ~~**Feuille Rechercher à application différée**~~ — **supersédé par §9 (2026-12-05)** : l'application différée et le bouton « Appliquer » sont retirés ; seul le point exploré ci-dessus (Explorer sans filtres) reste en vigueur, ainsi que la pastille et le raccourci de reset de l'état vide filtré.
- [x] **i18n** : `filters_apply` ajoutée dans les 3 dossiers ; `feed_filtered_empty` supprimée ; pluriel `filters_cd_active_count` inchangé.
- [x] **Tests** : `FeedViewModelFilterTest` + `FilteredQuizRepositoryNoCacheTest` retirés (chemin feed filtré) ; `FeedViewModelTest` revenu à la construction EXP-01 ; `SearchViewModelFilterTest` réécrit (brouillon/Apply, 8 tests). Gate **96/96** ; `:androidApp:assembleDebug` OK ; iOS 96 tests avec l'unique échec pré-existant GBIF.
- [x] **Docs** : `spec.md` (US3, FR-001..FR-015, SC-003, Q6, section Révision), `tasks.md` section Révision, `quickstart.md` V1–V14, flow-backs `specs/001`/`specs/002`.
- [ ] Validation appareil des scénarios révisés (V1, V5, V7, V12–V14) — non exécutée : aucun émulateur dans la tranche.

### 9. Révision user feedback 2026-12-05 (PLANT-47, round 2)

- [x] **Application en temps réel** : `SearchState.draftFilters`, `OnApplyFilters` et le plumbing d'application différée supprimés ; un choix d'origine/tri (`OnOriginChange`/`OnSortChange`) applique et relance immédiatement (hors debounce, terme conservé) ; fermer la feuille n'abandonne plus rien.
- [x] **Bouton unique** : la rangée « Réinitialiser » + « Appliquer » est remplacée par l'unique bouton **outline « Réinitialiser »**, pleine largeur, pilule M3 (48 dp), **toujours visible** en bas de la feuille ; il remet les filtres **appliqués** au défaut immédiatement et laisse la feuille ouverte. Le reset un tap de l'état vide filtré est conservé.
- [x] **Inchangé** : badge compté + pluriel « 1 actif », icône `ListFilter`, hors ligne/Q3, « Voir tous les quiz ».
- [x] **i18n** : `filters_apply` supprimée des 3 dossiers (61 chaînes par dossier) ; `filters_reset` conservée.
- [x] **Tests** : `SearchViewModelFilterTest` revenu à la sémantique directe (8 tests : application immédiate, reset immédiat, reset sans filtre actif, terme conservé, seuil court, MINE). Gate **96/96** ; `:androidApp:assembleDebug` OK ; iOS 96 tests avec l'unique échec pré-existant GBIF.
- [x] **Docs** : `spec.md` (§Révision 2026-12-04 marquée supersédée sur l'application différée, §Révision 2026-12-05, US3, FR-005..FR-008/014/015, SC-003, Q6), `tasks.md` §Révision round 2, `quickstart.md` V1–V14, flow-back `specs/002`.
- [ ] Validation appareil des scénarios révisés (V1, V5, V7, V12–V14) — non exécutée : aucun émulateur dans la tranche.

### 10. Révision user feedback 2026-12-06 (PLANT-47, round 3)

- [x] **Feuille en pleine hauteur** : `rememberModalBottomSheetState(skipPartiallyExpanded = true)` ; contenu (origines, tris, bouton reset) visible d'un coup à hauteur d'écran normale ; scroll de sécurité conservé pour les écrans très courts.
- [x] **Barre de recherche M3** (`522:9181`) : composable custom — `Surface` 56 dp, rayon 28 dp, `surface-container-high`, loupe en tête, `bodyLarge`, aucun élément trailing ; placeholder localisé conservé (« Coquelicot » = contenu d'exemple de la maquette). Le `SearchBar` M3 (conteneur plein écran) n'a pas été retenu pour ne pas restructurer le flux.
- [x] **i18n** : `search_cd_clear` supprimée (60 chaînes par dossier) ; `search_placeholder` et `search_cd_bar` conservées.
- [x] **Inchangé** : debounce 300 ms, terme conservé à l'application des filtres, application temps réel + reset toujours visible, badge compté, hors-ligne/Q3, « Voir tous les quiz ».
- [x] **Gates** : `:shared:testAndroidHostTest` **96/96** ; `:androidApp:assembleDebug` **SUCCESS** ; iOS 96 tests avec l'unique échec pré-existant GBIF.
- [x] **Docs** : `spec.md` (§Révision 2026-12-06, FR-005/FR-018), `tasks.md` §Révision round 3, `quickstart.md` V5/V15, flow-back `specs/002` (barre `522:9181`).
- [ ] Validation appareil (V5 pleine hauteur, V15 barre, V14 TalkBack) — non exécutée : aucun émulateur attaché.

### 11. Révision user feedback 2026-12-06 (PLANT-47, round 4)

- [x] **Refonte Compose** : `QuizSearchBar` extrait dans `search/presentation/search/components/` (stateless, KDoc, `modifier`/`interactionSource`), pilule = `BasicTextField`, couleurs animées lues en `drawBehind` ; identité visuelle du round 3 conservée (56 dp, rayon 28, `surface-container-high`, loupe, `bodyLarge`).
- [x] **Croix d'effacement** : visible seulement avec du texte, vide le champ via le flux existant ; **dérogation explicite** à `522:9181` (trailing masqués), documentée en FR-018 et dans le KDoc.
- [x] **Focus** : `surface-container-high → surface-container-highest` + indicateur `primary` 2 dp, `animateColorAsState`, tokens `MaterialTheme` uniquement ; sémantique de champ éditable/focus intacte.
- [x] **i18n** : `search_cd_clear` réintroduite dans `values`, `values-en`, `values-fr` (61 chaînes par dossier).
- [x] **Inchangé** : debounce 300 ms, terme conservé, application temps réel + reset toujours visible, badge compté, hors-ligne/Q3.
- [x] **Gates** : `:shared:testAndroidHostTest` **98/98** (0 échec), `:androidApp:assembleDebug` **SUCCESS**.
- [x] **Docs** : `spec.md` (FR-018 amendé, §Round 4), `tasks.md` §Révision round 4, `quickstart.md` V15, `plan.md`, flow-back `specs/002`.
- [ ] Validation appareil (V15 croix + focus, V14 TalkBack) — non exécutée : aucun émulateur attaché.
