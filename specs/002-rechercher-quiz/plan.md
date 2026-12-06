# Implementation Plan: EXP-02A — Rechercher un quiz

**Branch**: `feat/exp-02a-rechercher-quiz` | **Date**: 2026-12-01 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/002-rechercher-quiz/spec.md`

**Note**: feature **transverse** `api` + `mobile`, mais **sans changement de contrat** (Q1=B). La tranche `api` (extension `pg_trgm` + index trigram + échappement des jokers) est une **optimisation serveur indépendante** : le mobile fonctionne avec le SDK **0.2.0** déjà publié, aucune des deux tranches ne bloque l'autre. Ordre retenu : **api d'abord** (dette corrigée avant que la validation mobile n'envoie de jokers), puis mobile. *(Round 2, 2026-12-02 : la tranche `api` est remplacée par le **FTS natif** — voir §« Correctifs post-revue round 2 » ; le mobile ne change toujours pas.)*

## Summary

L'onglet Rechercher (aujourd'hui un placeholder `SearchRoute`) devient un écran de recherche fonctionnel : l'utilisateur tape un terme, la recherche part côté serveur après un **debounce de 300 ms** (seuil : **2 caractères significatifs**), les quiz accessibles dont le **titre** contient les mots saisis s'affichent avec la carte d'EXP-01, paginés en **défilement infini** (20/page). *Sémantique et ordre amendés le 2026-12-02 (FTS natif) : correspondance **par mots** (ET + préfixes, casse et accents ignorés) et classement **par pertinence** puis récence — l'ancienne correspondance « sous-chaîne » et le tri chronologique ne s'appliquent plus à la recherche (le feed Explorer garde `CREATED_AT DESC`).* États explicites : invitation initiale (aucune requête avant le seuil), chargement, « aucun résultat », erreur + « Réessayer ». La recherche est **réseau uniquement** : elle ne lit ni n'écrit le cache du feed Explorer (Q5=A) ; seul le cache taxon (métadonnées des cartes) reste lisible.

Côté `api`, la **note utilisateur** (« Utiliser Postgres FTS… Utilise pg_trgm. Utilise un index optimisé ») est appliquée comme **tranche sans contrat** : extension `pg_trgm` + index GIN trigram sur la colonne de titre + **échappement des jokers `%`/`_`** (dette confirmée au kickoff : aujourd'hui `name=100%` agit comme un joker SQL). **Sémantique inchangée** — sous-chaîne insensible à la casse, pas de `tsvector` qui changerait la correspondance. Aucun paramètre nouveau, aucun changement d'OpenAPI, **aucune régénération/publication SDK** (0.2.0 reste la référence). *(Round 1, implémenté ; **supersédé le 2026-12-02** par le remplacement FTS natif — §« Correctifs post-revue round 2 » : `pg_trgm` quitte le changelog, sémantique par mots.)*

## Technical Context

**Language/Version**: Kotlin (KMP + Compose Multiplatform) côté mobile ; Kotlin / Spring Boot côté API.
**Primary Dependencies**: mobile — `plantaludum-api-kotlin-sdk` **0.2.0** (déjà publié ; expose `searchQuizzes(name = …)`), Ktor, Room (non modifié), Koin, kotlinx-coroutines 1.11 (test : `kotlinx-coroutines-test`, temps virtuel pour le debounce). API — Spring Data JDBC (Criteria), Liquibase, PostgreSQL 17.
**Storage**: aucun changement côté mobile (pas de migration Room) ; côté API, deux changeSets additifs (`pg_trgm`, index) sans migration de données.
**Testing**: mobile — `kotlin-test` ; gates `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`. API — Kotest/AssertK/Testcontainers (`QuizPersistenceAdapterArrowContractTest` applique le changelog quiz) ; gates `mvn -pl quiz -am test` puis `mvn test`.
**Target Platform**: Android + iOS ; serveur API.
**Project Type**: mobile-app + web-service (tranche optimisation).
**Performance Goals**: première page de résultats affichée dans la seconde après la fin de la frappe (SC-002) ; une seule requête par pause de frappe ; côté API, filtrage par titre indexé (trigram) une fois le volume significatif.
**Constraints**: aucun changement de contrat/OpenAPI/SDK ; pas de full offline ; aucune dépendance hors `gradle/libs.versions.toml` ; chaînes i18n `values`/`values-en`/`values-fr` ; Figma `0:1` node `522:8880` ; migrations Liquibase **jamais au boot** (commande `mvn -N liquibase:update`).
**Scale/Scope**: mobile — 1 nouvel écran (package `features/search`), 1 méthode de repository, ~14 chaînes i18n ×3 locales ; API — 2 changeSets, 1 helper d'échappement, tests.

**Décisions produit résolues (clarify 2026-12-01)** : **Q1=B** titre seul via `name` (mobile-only côté contrat) ; **Q2=A** onglet dédié, segments Quiz/Espèces/Personnes (Quiz actif) ; **Q3=A** debounce 300 ms + seuil 2 + annulation + défilement infini ; **Q4=A** invitation sans requête + « aucun résultat » ; **Q5=A** réseau uniquement, cache Explorer intact ; **Q6=A** texte seul, tri fixe, aucun filtre. **Note utilisateur** : `pg_trgm` + index optimisé → tranche API sans contrat (voir §Prérequis API).

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Gate | Statut |
|---|---|
| Chaîne Spec Kit dans l'ordre (specify → clarify → plan → checklist → tasks → analyze → implement) | PASS — clarify résolu (Q1–Q6) ; plan + research/data-model/quickstart/contracts écrits ; `implement` non lancé |
| Périmètre MVP : cache consultation seul ; hors classement/FSRS/gamification/partage | PASS — pas de cache de recherche, pas de favori, pas de jeu |
| Stack mobile inchangée, version catalog, SDK **publié** consommé, Room cache non modifié, i18n, états d'écran, Figma `0:1` | PASS — SDK 0.2.0 inchangé ; aucune dépendance nouvelle ; états spécifiés ; node `522:8880` |
| API : Liquibase + rollback documenté, **pas d'exécution au boot**, contrats régénérés **seulement si le contrat change** | PASS — 2 changeSets additifs avec rollback ; commande de migration existante ; contrat inchangé → aucune régénération SDK |
| Frontières de modules API (pas de jointure inter-contextes, couches) | PASS — l'échappement vit dans `adapter.out.persistence` ; aucun autre module touché |
| Aucun secret / config locale dans `specs/` ou `.specify/` | PASS |
| Flow-back : toute découverte réinjectée | PASS — l'échappement (comportement changé) est consigné en spec API FR-002 pour éviter une dérive silencieuse |

**Re-check après Phase 1** : à effectuer à l'implémentation ; aucun gate ne doit régresser.

## Project Structure

### Documentation (this feature)

```text
specs/002-rechercher-quiz/
├── spec.md                     # spec principale (clarify résolu)
├── plan.md                     # ce fichier
├── research.md                 # Phase 0 (R1–R8)
├── data-model.md               # Phase 1 (aucune migration Room ; +1 méthode repo)
├── quickstart.md               # Phase 1 (V1–V11)
├── contracts/api-contract.md    # Phase 1 (contrat INCHANGÉ — référence)
├── checklists/requirements.md  # cochée après clarify
└── tasks.md                    # découpage [api]/[mobile]
```

### Source Code (repository root)

**Mobile (`mobile/`)**
```text
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/search/                                   # NOUVEAU package
│   ├── di/SearchModule.kt                             # viewModelOf(::SearchViewModel) ; repo réutilisé de explore
│   ├── presentation/search/SearchScreen.kt            # root + screen : barre, segments, états, défilement infini
│   ├── presentation/search/SearchViewModel.kt         # debounce 300 ms, seuil 2, annulation, pagination, retry
│   ├── presentation/search/SearchState.kt             # états + SearchError
│   └── presentation/search/SearchAction.kt            # OnQueryChange, OnRetry, OnLoadMore
├── features/explore/domain/QuizRepository.kt           # + searchQuizzes(name, page, size)
├── features/explore/data/repository/DefaultQuizRepository.kt   # impl. réseau-only, sans cache feed
├── features/explore/data/network/QuizRemoteDataSource.kt       # + param name
├── features/explore/data/network/PlantaludumQuizRemoteDataSource.kt  # passe name au SDK 0.2.0
├── features/explore/presentation/feed/components/QuizCard.kt    # RÉUTILISÉ tel quel (aucune action)
├── app/shell/AppShell.kt                                # SearchRoute : PlaceholderScreen → SearchScreenRoot
├── core/di/initKoin.kt                                  # + searchModule
└── composeResources/values{,-en,-fr}/strings.xml        # ~14 clés search_* ×3 (retire feed_search_placeholder)

shared/src/commonTest/kotlin/org/plantaludum/mobileapp/features/search/
├── SearchViewModelTest.kt                               # debounce (temps virtuel), seuil, annulation, pagination, états
└── SearchRepositoryNoCacheTest.kt                       # aucune écriture/lecture du cache feed ; name transmis au remote
```

**API (`api/`)** — détail complet dans `api/specs/EXP-02A-rechercher-quiz/plan.md`.
```text
quiz/src/main/resources/db/changelog/quiz/db.changelog-quiz.yaml   # quiz-3 (pg_trgm) + quiz-4 (index trigram)
quiz/src/main/kotlin/org/plantaludum/base/quiz/adapter/out/persistence/QuizPersistenceAdapter.kt  # escapeLike
quiz/src/test/kotlin/org/plantaludum/base/quiz/adapter/out/persistence/QuizPersistenceAdapterArrowContractTest.kt
```

**Structure Decision**: la présentation vit dans un nouveau package `features/search` (l'onglet est une destination top-level) ; la donnée et le domaine restent dans `features/explore` (le repository, le remote et la carte sont partagés avec le feed) — pas de duplication de logique. Côté API, tout reste dans le module `quiz`.

## Prérequis API — tranche « support d'optimisation du filtrage par titre » (sans contrat)

> Interprétation **explicite** de la note utilisateur (« Utiliser Postgres FTS… Utilise pg_trgm. Utilise un index optimisé »), pour relecture : le contrat ne change pas (Q1=B) ; nous optimisons le support du filtrage `name` existant. **`pg_trgm`, pas `tsvector`** : une bascule FTS changerait la sémantique de correspondance (mots, stemming) du filtre déjà publié — la sémantique reste « sous-chaîne insensible à la casse ». *(Round 1 — supersédé le 2026-12-02 : l'utilisateur a tranché pour le FTS natif avec la config `simple` ; voir §« Correctifs post-revue round 2 » et `api/specs/EXP-02A-rechercher-quiz/plan.md` §Design F.)*

### A. Échappement des jokers `%`/`_` (correctif de dette, premier livrable)

1. `QuizPersistenceAdapter.buildCriteria` : aujourd'hui `criteria.name?.let { predicates += where("name").like("%$it%").ignoreCase(true) }` — un `%`/`_` saisi agit comme un joker SQL.
2. Ajouter un helper privé `escapeLike(term: String) : String` : `\` → `\\`, puis `%` → `\%`, `_` → `\_` ; le motif devient `%<échappé>%`. L'échappement `LIKE` **par défaut** de PostgreSQL (barre oblique inverse) s'applique : aucune clause `ESCAPE` à maintenir.
3. L'échappement vit dans l'**adapter** (seul endroit où le motif est construit) ; contrôleur, use case et contrat inchangés.
4. **Comportement changé assumé et consigné** (flow-back, spec API FR-002) : avant, `%`/`_` étaient des jokers (défaut) ; après, ils sont littéraux. Un terme sans caractère spécial donne les mêmes résultats qu'avant (0 régression attendue, testée).
5. Tests (`QuizPersistenceAdapterArrowContractTest`) : quiz « 100% fleurs » trouvé par `name=100% fleurs` (littéral) et introuvable via un joker ; `_` littéral ; `\` sans erreur SQL ; le cas existant « casse ignorée » reste vert sans modification d'assertion.

### B. Extension `pg_trgm` + index GIN trigram (changeSets additifs)

1. **ChangeSet `quiz-3-pg-trgm-extension`** (`quiz/src/main/resources/db/changelog/quiz/db.changelog-quiz.yaml`) :
   `sql: CREATE EXTENSION IF NOT EXISTS pg_trgm;` — rollback `DROP EXTENSION IF EXISTS pg_trgm;`. Idempotent ; exécuté par la commande existante (`mvn -N liquibase:update`), jamais au boot ; les tests Testcontainers l'appliquent comme le reste du changelog (l'utilisateur du conteneur en a le droit).
2. **ChangeSet `quiz-4-quiz-name-trgm-index`** (postérieur, fichier séparé si le style du changelog le demande) :
   `CREATE INDEX idx_quiz_name_trgm ON quiz USING gin (upper(name) gin_trgm_ops);` — rollback `DROP INDEX idx_quiz_name_trgm;`. *(Flow-back : le plan initial supposait `lower(name)` ; la trace du prepared statement a donné `UPPER("quiz"."name") LIKE UPPER(?)` — l'index est sur `upper(name)`, cf. `api/specs/EXP-02A-rechercher-quiz/tasks.md` §Implémentation.)*
3. **Alignement de l'expression** : le prédicat est rendu par Spring Data JDBC (`ignoreCase`) — **tracé à l'implémentation : `UPPER(name) LIKE UPPER(?)`**, donc l'index porte sur `upper(name)`. Le SQL réellement émis a été **vérifié** (log/trace) et l'expression ajustée — l'alignement est une exigence (spec API FR-004), pas une supposition. *(Correctif post-revue T102 : l'expression devient `plantaludum_unaccent(upper(name))`, réalignée avec le prédicat en pré-requête.)*
4. **Ordre des rollbacks** : index supprimé **avant** l'extension (Liquibase inverse l'ordre des changeSets) → jamais de `DROP EXTENSION … CASCADE`.
5. **Privilèges** : dev/Testcontainers — l'utilisateur est superuser (conteneur `postgres:17`) → OK ; `pg_trgm` est de toute façon une extension **de confiance** depuis PostgreSQL 13 (le propriétaire de base suffit). Production : si `CREATE EXTENSION` est refusé, **repli explicite** — échappement conservé, changeSets extension/index non appliqués, parcours séquentiel assumé au volume MVP ; la tranche ne doit jamais bloquer un déploiement pour un index.
6. **Tests** : dans `QuizPersistenceAdapterArrowContractTest`, un test vérifie après migrations que `pg_extension` contient `pg_trgm` et que l'index `idx_quiz_name_trgm` existe (le test applique déjà le changelog sur un conteneur réel).

### C. Vérification de performance (EXPLAIN) — et sa limite connue

1. Sur la base dev peuplée (seed + volume), capturer `EXPLAIN` de la requête paramétrée réelle (`UPPER(name) LIKE UPPER(?)` ; après le correctif `unaccent` : `plantaludum_unaccent(upper(name)) LIKE …`) et consigner le plan (index utilisé ou parcours séquentiel assumé à petit volume — sur une petite table, le seq scan est un choix normal du planner, pas un échec). *Mesure faite (2026-12-01, 200 000 lignes) : terme sélectif → index trigram utilisé, y compris en plan générique forcé ; décision = acceptation au volume MVP.*
2. **Limite documentée** : un motif `LIKE` **paramétré** ne permet l'extraction des trigrammes qu'en plan **custom** ; après bascule du prepared statement en plan **générique**, le planner peut perdre l'index. Mitigation au choix, tranchée sur la base de l'EXPLAIN et consignée en flow-back : (a) **accepter** au volume MVP (recommandé par défaut — la table est petite et le seq scan y est le bon plan), ou (b) `SET LOCAL plan_cache_mode = force_custom_plan` autour de la recherche (transaction locale), uniquement si la mesure montre une dégradation réelle.
3. Aucun index n'est ajouté sur `taxon`/`taxon_vernacular_name` : Q1=B limite la recherche au titre (une extension future étendra le cas échéant).

### D. Non-régression de contrat (preuve)

1. Aucune régénération SDK : `git status --porcelain api/sdk/` doit rester **vide** après la tranche.
2. `sdk/specs/api-docs.json` inchangé ; les tests existants (`QuizSearchControllerTest`, `SearchQuizzesUseCaseTest`, contrat adapter) restent verts **sans modification de leurs assertions d'origine**.

## Mobile — conception

### Data / domaine

- **`QuizRemoteDataSource.searchQuizzes(page, size, name: String? = null)`** ; `PlantaludumQuizRemoteDataSource` passe `name` au SDK (`QuizzesApi.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` — paramètre déjà publié en 0.2.0). Signature étendue avec valeur par défaut : l'appel du feed ne change pas.
- **`QuizRepository.searchQuizzes(name, page, size)`** (nouvelle méthode) : réseau uniquement ; en cas de succès, résolution des métadonnées taxon **en lecture** (`resolveTaxons` existant : payload + cache taxon) puis mapping vers `Quiz` ; **aucun appel** à `quizLocalDataSource.replaceFeed` ni `getCachedQuizzes` (FR-014). En cas d'erreur réseau : `Result.Error` direct, **sans repli cache** (Q5=A). `QuizPage(isFromCache = false)` par construction.
- Le cache taxon reste **lu** (données de référence stables, cohérence des cartes) mais la recherche n'y **écrit** pas : `replaceFeed` n'est jamais appelé sur ce chemin.

### ViewModel (`SearchViewModel`)

- **Debounce** : `onAction(OnQueryChange(q))` met à jour `state.query` immédiatement (affichage), annule le job de debounce en cours et programme `delay(300)` avant d'évaluer le terme. Testé en **temps virtuel** (`kotlinx-coroutines-test`, `advanceTimeBy(300)`) — pas d'attente réelle.
- **Seuil** : terme normalisé (`trim()`) ; `< 2` caractères → retour à l'état « saisie insuffisante », annulation de toute requête en vol, aucune requête émise. Terme borné à 100 caractères (coupe locale).
- **Recherche** : page 0, annulation de la requête précédente (`searchJob?.cancel()`), résultats remplacés, `hasLoaded = true`. Un résultat qui arrive pour un terme obsolète est ignoré (garde sur le terme courant).
- **Défilement infini** : `OnLoadMore` tant que `page + 1 < totalPages` et `!endReached` ; concaténation avec `distinctBy { it.id }` ; pied de chargement ; erreur de page non bloquante + pied « Réessayer » (miroir du `FeedViewModel` d'EXP-01).
- **Retry** : erreur première page → relance la recherche courante ; erreur de page → relance la page suivante.
- **Permissions** : aucune logique locale — le serveur borne (anonyme = GLOBAL). Aucun filtrage client.

### UI (`SearchScreen`)

- **Barre de recherche** en haut : composant Material3 `SearchBar` si disponible dans `1.11.0-alpha07`, sinon repli **équivalent visuel** `OutlinedTextField` + icône recherche en tête + bouton « effacer » en queue (décision d'implémentation consignée, spec inchangée). Placeholder localisé « Rechercher un quiz… » (Q1=B : le placeholder existant « un quiz, une plante… » est trompeur et retiré). **Flow-back 2026-12-06** : le champ est finalement un composable custom fidèle à la Search bar M3 `522:9181` (56 dp, rayon 28, `surface-container-high`, loupe, **sans trailing**) — voir `specs/003-filtrer-trier-quiz/spec.md` §Révision 2026-12-06.
- **Segments** : rangée `ToggleButton` connectés (même style que `FeedFilters`) — **Quiz** actif/activable, **Espèces** et **Personnes** visibles mais inertes (recherche d'espèce non planifiée / hors MVP). À droite, l'**icône de filtre de la maquette** — inerte en EXP-02A, **active depuis EXP-02B (041)** (feuille de filtres/tri).
- **Résultats** : `LazyColumn` + `QuizCard` d'EXP-01 **réutilisé tel quel** (aucune action : pas de tap vers EXP-04, pas de favori EXP-05, pas de partage) ; déclenchement `OnLoadMore` à 3 items du bas (même seuil que le feed) ; pied de chargement/erreur.
- **États** : invitation initiale (aucune requête), saisie insuffisante, chargement (première page), aucun résultat (distinct de l'initial), erreur + « Réessayer » (première page). Aucun de ces états ne rend une page blanche (SC-006).
- **Navigation** : `AppShell.kt` — `composable<SearchRoute> { SearchScreenRoot(contentPadding = innerPadding) }` remplace le placeholder. `FeedScreen`/`FeedViewModel`/`FeedAction.OnSearchClick` **inchangés** (aucune UI ne l'émet ; hors périmètre).
- **DI** : `features/search/di/SearchModule.kt` — `viewModelOf(::SearchViewModel)` ; `QuizRepository` déjà fourni par `exploreModule` ; enregistrer `searchModule` dans `core/di/initKoin.kt`.

### i18n (3 locales : `values`, `values-en`, `values-fr`)

Nouvelles clés `search_*` (placeholder, invitation, saisie insuffisante, aucun résultat avec le terme en paramètre, chargement, erreur générique/réseau/timeout, réessayer, libellés d'accessibilité barre/effacer/filtres/segments, segments Quiz/Espèces/Personnes). Retrait de `feed_search_placeholder` (trompeur : mentionne la plante, Q1=B ne la livre pas ; une extension future la révisera). Toutes les clés existent dans les **trois** locales avant merge (FR-015, SC-007).

### Tests (commonTest)

- `SearchViewModelTest` : debounce (une requête par pause), seuil 2 caractères (aucune requête), terme vide/blanc, annulation en vol (aucun résultat obsolète affiché), reset liste/scroll au changement de terme, pagination + `endReached`, erreur première page + retry, erreur de page + reprise, aucun résultat.
- `SearchRepositoryNoCacheTest` : `searchQuizzes` transmet `name` au remote, n'appelle **jamais** `quizLocalDataSource` (ni lecture feed ni écriture), ne masque pas une erreur réseau par le cache ; le cache taxon reste lisible pour la résolution des cartes.
- Régression Explorer : les tests existants (`FeedViewModelTest`, `QuizCacheTest`) restent verts sans modification (SC-005).

## Complexity Tracking

| Violation / complexité | Pourquoi | Alternative rejetée |
|---|---|---|
| Tranche `api` dans une feature « mobile-only » (Q1=B) | La note utilisateur exige un support indexé et la dette des jokers doit être corrigée ; le contrat ne bouge pas, donc la tranche reste additive et indépendante | Ignorer la note utilisateur ; ou traiter `pg_trgm` comme un changement de contrat (faux : sémantique inchangée) |
| Échappement des jokers = changement de comportement d'un paramètre publié | `%`/`_` étaient des jokers SQL (défaut, jamais spécifié) ; les traiter littéralement est la correction minimale | Laisser le défaut : un terme contenant `%` fausse les résultats |
| Index sur **expression** `upper(name)` (pas une simple colonne ; `plantaludum_unaccent(upper(name))` après le correctif) | Le prédicat rendu par Spring Data (`ignoreCase`) porte sur `UPPER(name)` (tracé) ; l'expression doit matcher pour que l'index soit utilisable | Index sur `name` seul : jamais candidat pour `UPPER(name) LIKE …` |
| Recherche « réseau uniquement » alors que le repo du feed sert le cache | Servir le cache feed comme résultats afficherait des résultats dépendants de l'historique de consultation (trompeur) ; Q5=A l'exclut | Réutiliser `getQuizzes` : écraserait le cache Explorer (US4 mobile violée) |
| Segments Espèces/Personnes visibles mais inertes | La maquette `522:8880` les montre ; les cacher changerait l'écran ; les activer promettrait une fonctionnalité absente | Les activer sans fonction (mensonge) ; les retirer (écart de maquette non décidé) |

## Rollback et risques

| Risque | Mitigation |
|---|---|
| `CREATE EXTENSION` refusé en production (privilèges) | Repli documenté (FR-010) : échappement conservé, changeSets extension/index non appliqués, seq scan assumé au volume MVP ; ne jamais bloquer un déploiement pour un index |
| Index non utilisé à l'exécution (plans génériques des prepared statements) | Vérification `EXPLAIN` + décision consignée (acceptation MVP ou `force_custom_plan` local) — cf. §Prérequis API C |
| Expression d'index désalignée du prédicat émis | Le SQL réellement rendu est **vérifié** avant de figer l'index ; l'expression est ajustée (FR-004) |
| Rollback extension avec dépendances | Ordre des changeSets : index d'abord, extension ensuite ; pas de `CASCADE` |
| Débounce cassé en test (attentes réelles) | Temps virtuel `kotlinx-coroutines-test` ; `SearchViewModelTest` sans sleep |
| Résultats obsolètes affichés (course terme/requête) | Annulation de job + garde sur le terme courant ; test dédié |
| Cache Explorer corrompu par la recherche | Chemin dédié sans `replaceFeed`/`getCachedQuizzes` ; test d'isolation + régression feed |
| Composant `SearchBar` absent de l'alpha Material3 | Repli `OutlinedTextField` + icônes, équivalent fonctionnel, consigné ; spec inchangée. **2026-12-06** : remplacé par un composable custom fidèle à la Search bar M3 `522:9181` ; **round 4** : extrait en `QuizSearchBar`, croix d'effacement avec texte, focus animé |
| Placeholder « une plante » trompeur | Remplacé par un placeholder quiz-only ; une extension future la révisera |

## Gates

| Étape | Commande |
|---|---|
| API — changeSets + échappement + tests | `mvn -pl quiz -am test` |
| API — migration dev | `mvn -N liquibase:update` puis vérifs SQL (`pg_extension`, `pg_indexes`, `EXPLAIN`) |
| API — avant merge | `mvn test` depuis `api/` + `git status --porcelain sdk/` vide |
| Mobile — unitaire | `./gradlew :shared:testAndroidHostTest` |
| Mobile — iOS/common | `./gradlew :shared:iosSimulatorArm64Test` |
| Mobile — build | `./gradlew :androidApp:assembleDebug` |
| Validation E2E | `quickstart.md` V1–V11 (appareil/émulateur + API locale) |
| Cohérence | `/speckit.analyze` re-run après flow-back |

## Stratégie de branches et commits

- **Branche** : `feat/exp-02a-rechercher-quiz` dans **chaque** dépôt, depuis `main` (arbre propre), **push sans merge** — décision de merge au lead.
- **Commits prévus (api)** : (1) `feat(quiz): install pg_trgm and add a trigram index on quiz name` (changeSets) ; (2) `fix(quiz): treat like wildcards in the name filter as literal text` (échappement + tests) ; (3) `test(quiz): cover wildcard escaping and trigram index presence` si non fusionné avec (2) ; (4) le cas échéant `docs(quiz): record the explain verification and generic-plan decision`.
- **Commits prévus (mobile)** : (1) `feat(search): add a network-only quiz search repository path` (repo + remote + tests) ; (2) `feat(search): search screen with debounced queries, segments and infinite scroll` (UI + VM + i18n + tests) ; (3) `feat(shell): wire the search tab to the search screen` (AppShell + DI) ; le cas échéant (4) `i18n(search): drop the misleading plant placeholder`.
- Chaque commit laisse les gates de son périmètre vertes ; les fichiers specs/plan/tasks voyagent avec le premier commit de chaque dépôt (docs), comme EXP-01.

## Ordre d'exécution

**Implémenté (2026-12-01)** :

1. **API — A** : échappement des jokers (helper + tests) — livrable seul, corrige la dette avant que la validation mobile n'envoie de `%`.
2. **API — B** : changeSets `pg_trgm` + index (migrations + tests de présence).
3. **API — C** : vérification `EXPLAIN` + décision plans génériques consignée ; **D** : preuve de non-régression de contrat (`sdk/` intact) ; `mvn clean test`.
4. **Mobile — data** : `searchQuizzes` repository (réseau-only) + `name` au remote + tests d'isolation du cache.
5. **Mobile — US1/US2** : `SearchState`/`SearchAction`/`SearchViewModel` (debounce, seuil, annulation, pagination) + `SearchScreen` (barre, segments, résultats, états) + wiring `AppShell`/DI + i18n.
6. **Mobile — US3/US4** : états (invitation/aucun résultat/erreur) et preuve que Explorer reste intact (régression feed).
7. **Gates** mobiles (68 tests shared, iOS filtré 24, `assembleDebug`) ; flow-back consigné (T092/V1–V11 restent à exécuter sur appareil).

**Correctifs post-revue utilisateur (2026-12-01, T100+ — à implémenter)** :

8. **API — E (unaccent)** : extension `unaccent` + wrapper IMMUTABLE + prédicat en pré-requête + index réaligné (`plantaludum_unaccent(upper(name))`) — détail dans `api/specs/EXP-02A-rechercher-quiz/plan.md` §Design E ; T100–T107.
9. **Mobile — feed dédié** : l'Explorer consomme `GET /api/v1/feed` (`FeedApi.getFeed`, FR-018) ; le data source du feed redevient feed-only.
10. **Mobile — module search dédié** : data source + repository de recherche déménagent dans `features/search` (FR-019) ; résolveur de métadonnées taxon partagé ; `SearchViewModel` injecte le repository de recherche.
11. **Mobile — hygiène des commentaires** : retrait des références méta (specs/questions) du code, contenu technique conservé.
12. **Gates** : tests Explorer non régressés (fakes adaptés, assertions intactes), tests search, `mvn clean test` api ; re-validation quickstart V1–V12.

## Correctifs post-revue (détail d'exécution mobile, T120+)

> Décisions de plan **contestables à la relecture** ; état vérifié du code dans `~/.claude-mem/deliverables/plantaludum/exp02a-fix-plan.md`.

1. **Feed dédié (item 2 de la revue)** — état vérifié : `DefaultQuizRepository.getQuizzes` appelle `quizRemoteDataSource.searchQuizzes(page, size)` (`GET /api/v1/quizzes/search` sans filtre, héritage EXP-01) ; le SDK 0.2.0 expose déjà `apiClient.feed.getFeed(page, size, includeTaxon, includeTaxonPreview): HttpResponse<FeedPageDtoOut>` (`FeedItemDtoOut { type: QUIZ|SPECIES, quiz: QuizDtoOut? }`) ; le serveur trie `CREATED_AT DESC` (`GetFeedUseCase`) et le contrat est celui d'EXP-01.
   - `QuizRemoteDataSource` (explore) : interface **feed-only**, méthode renommée `getFeed(page, size)` (plus de `name`) ; `PlantaludumQuizRemoteDataSource` appelle `apiClient.feed.getFeed(page, size, includeTaxon = true, includeTaxonPreview = true)` et mappe `FeedPageDtoOut` → `QuizPageDto` (`items = envelope.items.mapNotNull { it.quiz }` — le feed v1 n'émet que des items `QUIZ` ; un item non-quiz éventuel est ignoré, comportement documenté ; `totalElements`/`totalPages` relayés tels quels).
   - `QuizPageDto` : KDoc généralisé (« une page de quiz, en termes SDK », alimentée par `/feed` ou `/quizzes/search`) — pas de nouveau DTO (une seule définition du miroir SDK).
   - `DefaultQuizRepository.getQuizzes` : même logique de cache (accumulation, TTL, repli hors ligne) — seul l'appel remote change ; **aucune assertion de test modifiée** (les fakes suivent la signature).
   - Flow-back EXP-01 : consigner le changement d'endpoint dans `specs/001-parcourir-quiz-disponibles/plan.md` (section flow-back, addition datée) — fait dans ce plan de fix.
2. **Module search dédié (item 3)** — état vérifié : la recherche passe aujourd'hui par `QuizRemoteDataSource.searchQuizzes(page, size, name)` (explore) + `QuizRepository.searchQuizzes` implémenté dans `DefaultQuizRepository`.
   - Nouveau : `features/search/data/network/SearchQuizRemoteDataSource.kt` (+ interface), appelant `apiClient.quizzes.searchQuizzes(name = …, page, size, includeTaxon = true, includeTaxonPreview = true)` → `QuizPageDto`.
   - Nouveau : `features/search/domain/SearchQuizRepository.kt` + `features/search/data/repository/DefaultSearchQuizRepository.kt` — réseau uniquement, **aucun** `replaceFeed`/`getCachedQuizzes`, métadonnées taxon via le **résolveur partagé**.
   - Extraction : `TaxonMetadataResolver` (règle TTL/stale de `resolveTaxons`, utilisée par les deux repositories) — une seule définition de la règle de fusion cache+payload (décision de plan ; alternative rejetée : duplication de la règle).
   - Retrait : `QuizRepository.searchQuizzes` (l'interface du feed redevient `getQuizzes` seul) ; `DefaultQuizRepository.searchQuizzes` supprimé ; `QuizRemoteDataSource` perd son paramètre `name`.
   - ViewModel/DI : `SearchViewModel` injecte `SearchQuizRepository` ; `SearchModule` fournit data source + repository + ViewModel.
   - Tests : `SearchRepositoryNoCacheTest` → teste `DefaultSearchQuizRepository` avec un fake du data source search (assertions inchangées) ; `QuizCacheTest.FakeRemoteDataSource` → `getFeed(page, size)` ; `FeedViewModelTest.FakeQuizRepository` → suppression de l'override `searchQuizzes` (l'interface ne l'a plus) ; `SearchViewModelTest` → fake `SearchQuizRepository` (assertions inchangées).
3. **Hygiène des commentaires (item 4)** — état vérifié : ~56 références méta (`EXP-01`/`EXP-02A`/`Q…=A`/`NQ…`/`FR-…`/`SC-…`/`US…`) dans 25 fichiers de code mobile (sources + tests ; liste exacte dans le livrable de fix). Balayage complet demandé par l'utilisateur (« toutes ») : chaque commentaire garde son **contenu technique** (pourquoi, comportement, limite) sans l'identifiant de spec/décision ; les dossiers `specs/` ne sont pas touchés ; mobile uniquement (pas l'api). Décision contestable : inclusion des marqueurs hérités d'EXP-01 dans des fichiers non touchés par la branche (`QuizCard`, `FeedScreen`, `DatabaseMigrations`, `QuizDao`, `TaxonEntity`…) — si le lead préfère limiter aux fichiers de la branche, le filtre se réduit sans rien casser.

## Correctifs post-revue round 2 — remplacement par le FTS natif (2026-12-02, décision user, T140+ — AUCUN code mobile)

> Directive user (termes exacts) : « Utilise le FTS natif de PostgreSQL pour effectuer la recherche, on aura de meilleurs résultats, même si c'est que sur le champ titre, la recherche sera plus précise. Actuellement, si je recherche "pres fleur" le quiz "Les fleurs des prés" ne ressort pas. Ne pas choisir de langue (ex : 'french', 'english') dans la création des vecteurs. » → config **`simple`**. **Critère d'acceptation : « pres fleur » DOIT retourner « Les fleurs des prés ».**

1. **Périmètre mobile : zéro code.** Le paramètre HTTP `name` et le SDK 0.2.0 sont inchangés ; le mobile envoie toujours le terme brut. Seule la **documentation** change (quickstart V12/V12b/V14, contrat, data-model — tâche **T150 [mobile-docs]**, faite dans ce plan de révision, à relire).
2. **Sémantique** (miroir api FR-019..FR-031, encodée en FR-007/FR-008/FR-008b/FR-009 mobile) : recherche **par mots** — **ET strict** (tous les mots requis), **préfixe par mot** (« fleur » → « fleurs », « de » → « des »), **sans stemming ni mots vides** (aucune langue, config `simple`), casse et accents ignorés (`unaccent` conservé — V12 acquis). Un terme sans mot valide (`%_!`) → état « aucun résultat » (page vide documentée côté api), pas d'erreur.
3. **Ordre** (réécriture de FR-009) : **pertinence d'abord** (`ts_rank` décroissant côté serveur), **récence en départage**, clé finale stable — l'ancien tri « chronologique comme Explorer » ne s'applique qu'au feed. Le défilement infini mobile est inchangé (l'ordre vient du serveur).
4. **Jokers** (miroir FR-025 api) : `%`/`_`/ponctuation **inert** (éliminés par la tokenisation serveur) ; l'ancienne attente « jokers littéraux » (round 1) est supersédée.
5. **Validation** : quickstart amendé — **V12** réécrit sur le critère user, **V12b** (préfixes/accents/casse/jokers), **V14** (ordre pertinence) ; **procédure de relance 8081** (`mvn -DskipTests install` + curl health) rappelée en tête — cause du faux V12 précédent (`api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md` : instance servie depuis un jar `~/.m2` du 29 novembre).
6. Décisions de plan **contestables** (détail et alternatives rejetées dans `api/specs/EXP-02A-rechercher-quiz/plan.md` §Design F et le livrable `exp02a-fts-plan.md`) : colonne `tsvector` **générée STOCKÉE** (vs index d'expression) ; tokenisation **en SQL** (vs applicative) ; branche **SQL native** avec authz répliquée quand `name` est présent (vs pré-requête d'ids + Criteria sans pagination — qui chargerait toutes les entités correspondantes) ; deux instructions natives COUNT+page (vs fenêtre) ; `ts_rank` poids par défaut (vs `ts_rank_cd`) ; `sort`/`direction` ignorés quand `name` est présent.

## Décisions produit (clarify 2026-12-01, définitives — amendées le 2026-12-02)

- **Q1=B** : recherche **titre seul** via le filtre `name` existant — mobile-only côté contrat ; aucun changement OpenAPI/SDK (0.2.0).
- **Q2=A** : onglet Rechercher dédié ; segments Quiz/Espèces/Personnes, Quiz seul actif.
- **Q3=A** : debounce 300 ms, seuil 2 caractères, annulation, défilement infini.
- **Q4=A** : invitation sans requête avant le seuil ; « aucun résultat » explicite.
- **Q5=A** : réseau uniquement + « Réessayer » ; cache Explorer intact.
- **Q6=A** : texte seul, aucun filtre (icône inerte). *(Tri : amendé le 2026-12-02 — la recherche trie par pertinence puis récence, le tri chronologique reste celui du feed.)*
- **Note utilisateur (pg_trgm)** : tranche API sans contrat — extension + index trigram + échappement, sémantique inchangée (pas de `tsvector`). *(Supersédée le 2026-12-02 pour la sémantique : le FTS natif remplace l'approche LIKE/trigram — `pg_trgm` quitte le changelog.)*
- **Correctifs post-revue (2026-12-01)** : (1) « Utiliser unaccent dans la recherche » → filtre insensible aux accents (tranche api T100+, FR-008) ; (2) « Utiliser le /api/v1/feed » pour l'Explorer (FR-018) ; (3) data source + repository de recherche dédiés dans le module search (FR-019) ; (4) hygiène des commentaires du code mobile (références méta retirées, contenu technique conservé).
- **Remplacement FTS (2026-12-02)** : « Utilise le FTS natif de PostgreSQL… Ne pas choisir de langue » → recherche **par mots** (ET + préfixes, config `simple`), ordre **pertinence puis récence**, `unaccent` conservé, tolérance aux fautes refusée (`pg_trgm` sort du changelog) ; **zéro code mobile**, docs seules (T150) ; critère d'acceptation : « pres fleur » → « Les fleurs des prés ».

## Flow-back EXP-02B (041) — filtres et tri (2026-12-02)

- **Contrat** : `GET /api/v1/quizzes/search` reçoit `type` (dont `EDITORIAL`), `sort` (`POPULARITY`/`PLANT_COUNT`, **sans défaut**) et `author` (inchangé) ; le mobile consomme le **SDK 0.3.0** via l'`includeBuild` existant de `api/sdk`.
- **Écran Rechercher** : `SearchState.filters` (défaut `SearchDefault` = Tous + Pertinence), application **en temps réel** de chaque choix (le debounce ne couvre que la frappe), terme conservé, pastille comptée et unique bouton outline « Réinitialiser » toujours visible dans la feuille (révision 2026-12-05, PLANT-47 round 2).
- **Data source** : `SearchQuizRemoteDataSource` est remplacé par `QuizSearchRemoteDataSource` (`features/explore`), partagé avec les vues filtrées d'Explorer (C-M2 adopté) ; `DefaultSearchQuizRepository` reste réseau-only et transmet `filters`/`authorId` (résolu par le ViewModel, `UserProfile.subject`).
- **Non-régression** : sans choix utilisateur, la requête est identique à EXP-02A hors `sort` (plus envoyé) ; les tests EXP-02A restent verts **sans modification d'assertion** (constructions et signatures de fakes adaptées).
- **Références** : `specs/003-filtrer-trier-quiz/` (T180–T196).
