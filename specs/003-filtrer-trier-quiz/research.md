# Research — EXP-02B Filtrer et trier les quiz (mobile + état des lieux API/SDK)

**Date**: 2026-12-02 | Phases `speckit-specify` → `clarify` → `plan` | **Statut : Approved** (décisions utilisateur du 2026-12-02 consignées §0). Sha audités : `api` **`eda69bd`** (`main`), `mobile` **`cb08b31`** (`main`). Fichier non commité de l'utilisateur repéré et **non touché** : `mobile/shared/build.gradle.kts`.

## 0. Décisions consignées (normatives)

| # | Décision | Rationale | Alternatives écartées |
|---|---|---|---|
| Q1 | Périmètre v1 = origine + Populaires + Nombre de plantes + Réinitialiser + **« Mes quiz »** | choix utilisateur | « Plus anciens », « A–Z » (exclus malgré coût nul) |
| Q2 | Popularité = `COUNT(quiz_game WHERE status = 'COMPLETED')` ; calcul **isolé** côté API (composant dédié, remplaçable) | usage réel ; cohérent avec `quiz_progression.times_played` qui ignore déjà `ABANDONED` ; note utilisateur « changer le calcul facilement » | favoris (extension future documentée), composite |
| Q3 | Vue filtrée hors ligne = erreur réseau + « Réessayer » + « Voir tous les quiz » ; vues filtrées jamais en cache | honnêteté (un cache par filtre n'est pas livré) | repli sur le cache par défaut (trompeur) |
| Q4 | Officiel = **nouvelle valeur `EDITORIAL` de `QuizType`**, visibilité GLOBAL ; backfill des 3 quiz éditoriaux (`author = 438bc830-df5e-3c75-baad-be64b1f08d1e`) ; filtre via le paramètre `type` existant | note utilisateur (prime sur la reco « colonne `origin` ») | colonne `quiz.origin` (reco antérieure), magie `author` côté client |
| Q5 | Icône filtre → **bottom sheet M3** ; indicateur hors feuille + « Réinitialiser » en un tap | choix utilisateur ; motif maquette `522:8880`/`23:1327` | barre de puces fixe |
| Q6 | Origine **et** tri sur Explorer **et** Rechercher ; tri choisi remplace la pertinence ; sans tri, pertinence | choix utilisateur | origine seule sur Rechercher |
| Q7 | **Fusionnée dans Q6** — la question distincte « origine et/ou tri sur l'onglet Rechercher ? » a été absorbée par la décision Q6 ; aucune décision séparée (décision lead 2026-12-02, traçabilité de la numérotation Q1..Q9 — M9/A10) | traçabilité | — |
| Q8 | Défaut Explorer = Plus récents (`CREATED_AT DESC`) | statu quo EXP-01 | Populaires |
| Q9 | Livrer « Populaires » malgré 0 partie | s'activera aux premières parties | différer |
| T | **Seeder dev enrichi** (tâche technique utilisateur) | pagination et tris démontrables | valider sur 13 quiz |

### Défauts encodés (sans question, issus de clarify)

| # | Défaut | Où |
|---|---|---|
| D1 | Ordre **total déterministe à données figées** + dédoublonnage client ; un élément peut glisser entre pages si les compteurs bougent ; pas d'instantané serveur | spec Edge Cases, SC-002 |
| D2 | Départage des tris d'agrégat : `created_at` suit la direction, `id ASC` final | API data-model §4 |
| D3 | Pas de réinitialisation de l'origine au changement de terme | spec Edge Cases |
| D5 | État vide filtré : nouvelle chaîne + « Réinitialiser » ; composant EXP-01 réutilisé | FR-011 |
| D6 | Pas d'en-tête fixe : la feuille porte les contrôles ; les segments de contenu d'Explorer continuent de défiler ; indicateur + « Réinitialiser » dans la barre supérieure (Explorer) / la rangée du champ (Rechercher), visibles pendant le défilement | FR-005/006, plan |
| D7 | Cache Room du feed ni lu ni écrit en vue filtrée ; métadonnées taxon lisibles (motif `TaxonMetadataResolver`, lecture seule) | FR-009, data-model |
| D8 | État des filtres porté par le ViewModel (survit au changement d'onglet via `saveState`, perdu à la mort du process) ; pas de `SavedStateHandle`, pas de Room | FR-014 |
| D9 | Changement de filtre/tri court-circuite le debounce, page 0 ; « Réinitialiser » garde le terme sur Rechercher | FR-007/008 |
| D10 | « Mes quiz » = option **exclusive** du groupe origine, masquée hors connexion ; `author=<sujet>` + `type=USER_REGISTERED` | FR-001 |
| D11 | Libellés FR/EN figés ; le bouton annonce le tri courant | FR-015 |
| D12 | Annulation de la requête en vol par **jeton** (motif `SearchViewModel`) — `FeedViewModel` n'en a pas (`if (loadJob?.isActive == true) return`, `FeedViewModel.kt:59`) ; retour en haut ; pas de flash blanc si liste peuplée | FR-008 |
| D13 | L'icône filtre inerte de `SearchScreen` (`IconButton(onClick = {}, enabled = false)`) devient le même contrôle actif | FR-005 |
| D14 | Pas de pastille d'origine sur les cartes ; `QuizDtoOut` sans nouveau champ | FR-016 |
| D15 | Extension `QuizType` (enum + OpenAPI + whitelist + test anti-dérive) ; backfill Liquibase par auteur éditorial ; description OpenAPI de `type` et de `name` (FTS) corrigées | API spec |
| D16 | `PLANT_COUNT` = `COUNT(DISTINCT taxon_id)` sur le quiz entier (non restreint par `taxonId`) ; `POPULARITY` v1 = parties `COMPLETED` via stratégie dédiée ; `quiz_progression.times_played` jamais sommé | API data-model §4 |
| D17 | Validation = seeder enrichi | plan §Validation |

## 1. État des lieux — schéma réel (`api`, preuves)

Changelogs : `api/quiz/src/main/resources/db/changelog/quiz/db.changelog-quiz.yaml` (`quiz-1`, `quiz-2-search-indexes`, `quiz-3-unaccent-extension`, `quiz-4-quiz-name-unaccent-function`, `quiz-5-quiz-name-search-fts`) + `-like`, `-game`, `-progression` ; appliqués par `mvn -N liquibase:update`, jamais au boot.

| Table | Colonnes utiles | Usage EXP-02B |
|---|---|---|
| `quiz` | `id`, `name`, `type VARCHAR(20)` (**aucune contrainte CHECK** — `EDITORIAL` tient sans DDL), `visibility`, `author` (NULL pour SYSTEM_GENERATED), `assigned_to`, `created_at`, `name_search` (tsvector généré + GIN) | filtre `type`, tri `created_at` |
| `quiz_species` | `quiz_id` (FK, **non indexée**), `taxon_id` (indexée) | `PLANT_COUNT` |
| `quiz_game` | `user_id`, `quiz_id` (**non indexée**), `status` (`COMPLETED`/`ABANDONED`), timestamps | `POPULARITY` |
| `quiz_like` | `user_id`, `quiz_id`, `liked_at` | extension future de la popularité |
| `quiz_progression` | par utilisateur (`times_played` hors ABANDONED) | hors périmètre |

Données dev (vérifiées en clarify, port 5455) : **13 quiz** (10 démo × 5 espèces, 3 éditoriaux × 4), **0 `quiz_game`, 0 `quiz_like`** ; les 10 quiz démo partagent **le même `created_at`** ; collation `en_US.utf8` (tri A–Z correct en français : accents et casse repliés au niveau primaire). Prod : attendue avec les 3 éditoriaux seulement (seeder DEV refusé sous profil prod).

### L'officiel aujourd'hui : un auteur synthétique
- `EditorialQuizzesSeeder` (PROD, ordre 40) : 3 quiz `USER_REGISTERED`, `GLOBAL`, `author = UUID.nameUUIDFromBytes("plantaludum:editorial-author")` = **`438bc830-df5e-3c75-baad-be64b1f08d1e`** (recalculé et vérifié), `createdAt` fixe 2026-01-01.
- `DemoQuizzesSeeder` (DEV, ordre 30) : 10 quiz `USER_REGISTERED`, `GLOBAL`, auteurs aléatoires, `createdAt = now` identique, 5 espèces tirées d'un pool de 33 taxons.
- Domaine `Quiz.kt` : sealed `UserRegisteredQuiz(author)` / `SystemGeneratedQuiz(assignedTo, toujours PRIVATE)` ; `QuizType` (quiz-api `QuizDtos.kt`) « mirrors the domain's sealed Quiz types » et est **exposé dans la réponse** (`QuizDtoOut.type`).

## 2. État des lieux — endpoints

### `GET /api/v1/quizzes/search` (`QuizController.kt:98-136`)
Params : `name`, `visibility`, `type` (`QuizType`), `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT`, **défaut `CREATED_AT`**), `direction` (défaut `DESC`), `page`, `size` (≤ 100), `includeTaxonPreview`, `includeTaxon`. Authz (`QuizPersistenceAdapter.authorizationCriteria`) : `GLOBAL OR author = caller OR (FRIEND AND author IN amis)`. Deux chemins : Criteria (sans `name`) ; SQL natif FTS (avec `name`) — filtres annexes appliqués, **`sort`/`direction` ignorés** (`QuizPersistenceAdapter.kt:57`, `:129-131`).

### `GET /api/v1/feed`
`page`, `size`, `includeTaxon`, `includeTaxonPreview` ; read-through `searchQuizzes(CREATED_AT DESC)`. **Aucun paramètre ne change** ; mais ses items portent `QuizDtoOut.type` → les 3 quiz éditoriaux y apparaîtront en `EDITORIAL` après migration.

### Identité « Mes quiz »
`AuthenticatedUser.id` = « Stable user id (Keycloak subject) » (`user-api`) ; côté mobile `UserProfile.subject` (nullable) → `author=<subject>`. Sujet absent → option masquée.

## 3. SDK — 0.2.0 publié, 0.3.0 requis

- 0.2.0 : `QuizzesApi.searchQuizzes(..., sort: SortSearchQuizzes? = CREATED_AT, direction = DESC, ...)` — le SDK **envoie toujours `sort=CREATED_AT`** par défaut : le serveur ne peut pas distinguer « tri choisi » de « tri absent ». D'où, en 0.3.0, `sort` **sans défaut** (absent = ordre par défaut : pertinence avec `name`, `CREATED_AT DESC` sinon).
- **Rupture de lecture** : `PlantaludumClient.json = Json { ignoreUnknownKeys = true; isLenient = true }` (pas de `coerceInputValues`) et `QuizDtoOut.type` est `@Required` sans valeur par défaut → un client 0.2.0 **échoue à désérialiser toute page contenant un quiz `EDITORIAL`** (feed compris). 0.3.0 est donc une montée **coordonnée** (api `plan.md` §Versionnement).
- Dérive documentaire : la description de `name` « Case-insensitive substring match » (`QuizController.kt:101`, `api-docs.json:618`, `QuizzesApi.kt:174`, KDoc `SearchQuizRemoteDataSource.kt:13`) est fausse depuis le FTS ; corrigée dans la régénération 0.3.0 + flow-back mobile.

## 4. État des lieux — mobile (`main@cb08b31`)

- `FeedScreen.kt` : `LargeTopAppBar` (actions : avatar profil…), `LazyColumn` dont `FeedFilters` (segments Quiz/Espèce/Identification) est **un item** (défile) ; états loading/erreur/vide (`feed_empty`) + bannière hors ligne.
- `FeedViewModel.kt` : `loadFirstPage()` **ignore** un rechargement si `loadJob` est actif (l. 59) et n'a **pas de jeton** d'obsolescence — à reprendre (D12).
- `SearchScreen.kt` : en-tête **hors liste** (champ + segments) ; `IconButton(onClick = {}, enabled = false)` + `Lucide.Filter` + `search_cd_filter` (« bientôt disponible ») l. 239-242.
- `SearchViewModel.kt` : debounce 300 ms, seuil 2, `requestToken` + annulation — motif de référence.
- Navigation : `AppNavigationBar.kt` `saveState = true` / `restoreState = true` → les ViewModels d'onglet survivent au changement d'onglet.
- Ressources : `values` (base, EN), `values-en`, `values-fr` — **2 langues, 3 dossiers**, 47 entrées chacun.

## 5. Maquette Figma v3 (guide non contraignant)

| Nœud | Contenu | Enseignement |
|---|---|---|
| `469:4488` Explore | pas de filtre/tri ; carte avec « user » (auteur) | auteur non exposé (P7) ; icône filtre à ajouter dans la barre (Q5) |
| `522:8880` Research | champ + icône filtre | point d'insertion (D13) |
| `23:1327` Levels Selection Bottom Sheet | bottom sheet M3, sections + sliders | motif retenu (Q5 = B) |

## 6. Verdicts par critère Notion (après décisions)

| Critère | Verdict | Moyen |
|---|---|---|
| 1. Origine | Faisable | `QuizType.EDITORIAL` + backfill + `type=EDITORIAL|USER_REGISTERED` ; « Mes quiz » via `author` |
| 2. Popularité / plantes | Faisable | `QuizSortField.POPULARITY|PLANT_COUNT`, branche SQL native d'agrégation, stratégie de popularité isolée |
| 3. Visible + reset un tap | Faisable (mobile) | pastille sur l'icône + « Réinitialiser » hors feuille |

## 7. Propositions d'autres filtres/tris (demande utilisateur — statut après Q1)

| # | Proposition | Statut v1 |
|---|---|---|
| P1 | A–Z | **Exclu** (Q1) — correct sous `en_US.utf8`, coût nul, à rouvrir |
| P2 | Plus anciens | **Exclu** (Q1) |
| P3 | Mes quiz | **Retenu** (Q1) |
| P4 | Mes favoris | Plus tard (EXP-05 ; paramètre serveur à créer) |
| P5 | Joués / jamais joués | Plus tard (anti-jointure serveur, besoin à valider) |
| P6 | Fourchette de plantes | Plus tard (seeder enrichi : 4..10 → deviendra discriminant) |
| P7 | Auteur tiers | Rejeté v1 — l'API expose l'**id** d'auteur mais **aucun nom** |
| P8 | Difficulté | Rejeté (aucune donnée) |
| P9 | Langue | Rejeté (aucune donnée) |
| P10 | Visibilité | Rejeté (sans valeur utilisateur) |

## 8. Risques

- **Chemin critique SDK 0.3.0** : publication avant validation mobile ; montée coordonnée (rupture de lecture 0.2.0).
- **Ordre de déploiement API** : l'ancienne API ne sait pas lire `type = 'EDITORIAL'` (`QuizType.valueOf`) → déployer l'API nouvelle **avant** `liquibase:update` ; rollback dans l'ordre inverse (api `plan.md`).
- **Popularité vide en prod** (aucun flux de jeu) : fonctionnalité visible mais inerte jusqu'à EXP-jeu — assumé (Q9).
- **Agrégats sans index** (`quiz_species.quiz_id`, `quiz_game.quiz_id`) : `EXPLAIN` documenté, index en évolution.
- **Seeder enrichi** : `demo-quizzes` déjà appliqué en dev → `./seed replay` nécessaire (ids changent de nombre) ; à documenter dans le quickstart.
