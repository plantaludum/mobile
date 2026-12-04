# API Contract — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 (amendé le 2026-12-01 pour les correctifs post-revue ; **flow-back EXP-02B (041) le 2026-12-02**) | Phase 1 | Réf. : `api/sdk/specs/api-docs.json` (**inchangé**)

## Verdict : contrat inchangé (Q1=B)

EXP-02A ne modifie **aucun** contrat. La recherche mobile consomme le paramètre `name` déjà exposé par l'OpenAPI et le SDK **0.2.0** (référence maintenue) ; l'Explorer consomme l'endpoint feed **déjà exposé** par le même SDK (`FeedApi.getFeed`, correctif post-revue). Aucune régénération, aucune publication, aucun bump.

## `GET /api/v1/quizzes/search` (recherche, inchangé — consommé par le module search)

- **Auth** : `permitAll` (anonyme → visibilité GLOBAL uniquement).
- **Query params** : `name`, `visibility`, `type`, `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT|POPULARITY|PLANT_COUNT`, **sans défaut depuis le SDK 0.3.0** — `CREATED_AT` si absent et pas de `name` ; pertinence si `name`), `direction` (`ASC|DESC`, défaut `DESC`), `page` (0), `size` (20, clamp 1..100), `includeTaxonPreview` (false), `includeTaxon` (false).
- **`name`** : la description OpenAPI dit encore « case-insensitive substring match on the quiz name » (texte non régénéré, contrat inchangé) ; **le comportement serveur est désormais la recherche par mots** (FTS natif, cf. §Sémantique de `name`) — c'est **ce** paramètre que la recherche mobile passe avec le terme saisi.
- **200** : enveloppe paginée `QuizSearchPageDtoOut` (`items`, `page`, `size`, `totalElements`, `totalPages`).
- **Visibilité** : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.
- **Tri** : par défaut `CREATED_AT DESC` + `id ASC` (stable) ; **dès que `name` est présent sans `sort`**, le classement est la **pertinence** (`ts_rank` DESC) puis `created_at DESC`, `id ASC` ; **avec un `sort` explicite** (EXP-02B), l'ordre demandé remplace la pertinence : `<critère> <dir>, created_at <dir>, id ASC`. `direction` seul est ignoré. *(EXP-02A n'exposait aucun contrôle de tri ; EXP-02B (041) l'expose sur Rechercher.)*

## `GET /api/v1/feed` (Explorer, inchangé — consommé par le chemin feed après correctif post-revue)

- **Auth** : `permitAll` (anonyme → GLOBAL).
- **Query params** : `page`, `size`, `includeTaxon`, `includeTaxonPreview`.
- **200** : enveloppe `FeedPageDtoOut` : `{ items: [ { type: "QUIZ", quiz: QuizDtoOut } ], page, size, totalElements, totalPages }`.
- **Comportement** : read-through sur `searchQuizzes(CREATED_AT DESC, page)` — tri serveur garanti, mêmes permissions, mêmes décorations (`includeTaxon`/`includeTaxonPreview`).
- **Mapping mobile** : `items.mapNotNull { it.quiz }` — le feed v1 n'émet que des items `QUIZ` ; un éventuel item non-quiz serait ignoré (comportement documenté).

## Sémantique de `name` (remplacement FTS natif, 2026-12-02 — décision user)

| Aspect | Comportement |
|---|---|
| Correspondance | **recherche par mots** sur le titre : **tous** les mots du terme (séquences alphanumériques) doivent être présents dans le titre (**ET strict**), n'importe où — plus de correspondance « sous-chaîne » |
| Préfixe | chaque mot correspond en **préfixe** (`token:*`) : « fleur » trouve « fleurs », « de » trouve « des » |
| Stemming / mots vides | **aucun** — configuration **`simple`**, aucune langue choisie (décision user) : « de » reste indexé et recherchable |
| Casse | ignorée (le FTS normalise la casse) |
| Accents | **ignorés** (`unaccent` conservé dans la chaîne du vecteur — décision user) : « espece » trouve « espèce », « pres » trouve « prés » ; la désaccentuation est faite **côté serveur**, le mobile n'envoie que le terme brut |
| Jokers `%`/`_`/ponctuation | **inert** — éliminés par la tokenisation côté serveur (plus d'échappement) ; un terme sans aucun mot valide (« %_! ») renvoie une page vide documentée |
| Ordre | **sans `sort`** : pertinence (`ts_rank` décroissant), départage récence (`created_at` décroissant), clé finale stable. **Avec `sort` explicite** (EXP-02B) : `<critère> <dir>, created_at <dir>, id ASC` — l'ordre demandé remplace la pertinence |
| Terme vide/blanc | ignoré (aucun filtrage) — le mobile n'envoie jamais de terme vide (seuil 2 caractères) |
| **Critère d'acceptation user** | **« pres fleur » DOIT retourner « Les fleurs des prés »** |

## Tranche `api` associée (sans contrat)

Optimisation serveur du filtrage `name`, détaillée dans `api/specs/EXP-02A-rechercher-quiz/` :
- **Round 1 (2026-12-01/02, implémenté, supersédé sur la sémantique)** : échappement des jokers, extension `unaccent` + wrapper IMMUTABLE `plantaludum_unaccent`, prédicat LIKE pré-requête + index trigram — consolidé en `quiz-3..5`.
- **Remplacement FTS natif (2026-12-02, décision user, T140+ — à implémenter)** : `pg_trgm` et l'index trigram **quittent le changelog** ; le vecteur de titre devient une **colonne générée** `name_search tsvector GENERATED ALWAYS AS (to_tsvector('simple', plantaludum_unaccent(name))) STORED` + index **GIN** (changeSets reconsolidés `quiz-3-unaccent-extension` / `quiz-4-quiz-name-unaccent-function` / `quiz-5-quiz-name-search-fts`) ; le prédicat passe en **branche SQL native** (`name_search @@ to_tsquery('simple', …)`, ET + préfixes) avec tri par pertinence.
**Aucun impact** sur les paramètres, la réponse ou les permissions. **EXP-02A** : l'arbre `api/sdk/` restait byte-identique et le mobile n'envoyait aucun tri ; sa requête portait `name` (terme brut), `page`, `size`, `includeTaxon`, `includeTaxonPreview`, plus `sort=CREATED_AT`/`direction=DESC` **par défaut du SDK 0.2.0**, ignorés par le serveur. **Depuis EXP-02B (041) / SDK 0.3.0** : `sort` n'a plus de défaut ; la pertinence n'envoie **aucun `sort`**, et un tri choisi envoie `CREATED_AT`/`POPULARITY`/`PLANT_COUNT` + `direction=DESC`, honoré par la branche FTS.

## SDK consommé (inchangé)

- `QuizzesApi.searchQuizzes(name = <terme>, page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<QuizSearchPageDtoOut>` — module **search** (data source dédié).
- `FeedApi.getFeed(page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<FeedPageDtoOut>` — module **feed/exlore** (Explorer).
- Version déclarée par le mobile : **0.2.0** en EXP-02A ; **0.3.0 depuis EXP-02B (041)** (`gradle/libs.versions.toml`, consommé via l'`includeBuild` existant).

## Flow-back EXP-02B (041) — filtres et tri (2026-12-02)

- **Rechercher** : origine (Tous / Officiels / Communautaires / Mes quiz) et tri (Pertinence — défaut — / Plus récents / Populaires / Nombre de plantes) ; **pertinence ⇒ aucun `sort` envoyé**. Les choix de la feuille sont en attente jusqu'à « Appliquer » (révision 2026-12-04, PLANT-47).
- **SDK** : **0.3.0** (`TypeSearchQuizzes.EDITORIAL`, `SortSearchQuizzes.POPULARITY|PLANT_COUNT`, `sort` nullable), consommé via l'`includeBuild` existant de `api/sdk`.
- **C-A4** : le SDK 0.3.0 tolère les valeurs d'enum inconnues (`UNKNOWN_DEFAULT_OPEN_API`) ; un quiz d'origine/visibilité inconnue s'affiche comme une carte normale (les cartes ignorent `type`/`visibility`).
- **Réseau uniquement** : la recherche filtrée ne lit ni n'écrit le cache Explorer (FR-014 d'EXP-02A inchangé).

## Compatibilité / versionnement

- Aucun changement de contrat → **aucune** régénération `sdk/scripts/generate.sh`, aucune publication, aucun contrôle de dérive requis pour EXP-02A.
- Vérification de non-régression côté `api` : `git status --porcelain api/sdk/` vide après la tranche pg_trgm **et** après les correctifs `unaccent`.
