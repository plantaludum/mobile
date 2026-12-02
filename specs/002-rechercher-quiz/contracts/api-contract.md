# API Contract — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 (amendé le 2026-12-01 pour les correctifs post-revue) | Phase 1 | Réf. : `api/sdk/specs/api-docs.json` (**inchangé**)

## Verdict : contrat inchangé (Q1=B)

EXP-02A ne modifie **aucun** contrat. La recherche mobile consomme le paramètre `name` déjà exposé par l'OpenAPI et le SDK **0.2.0** (référence maintenue) ; l'Explorer consomme l'endpoint feed **déjà exposé** par le même SDK (`FeedApi.getFeed`, correctif post-revue). Aucune régénération, aucune publication, aucun bump.

## `GET /api/v1/quizzes/search` (recherche, inchangé — consommé par le module search)

- **Auth** : `permitAll` (anonyme → visibilité GLOBAL uniquement).
- **Query params** : `name`, `visibility`, `type`, `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT`, défaut `CREATED_AT`), `direction` (`ASC|DESC`, défaut `DESC`), `page` (0), `size` (20, clamp 1..100), `includeTaxonPreview` (false), `includeTaxon` (false).
- **`name`** : la description OpenAPI dit encore « case-insensitive substring match on the quiz name » (texte non régénéré, contrat inchangé) ; **le comportement serveur est désormais la recherche par mots** (FTS natif, cf. §Sémantique de `name`) — c'est **ce** paramètre que la recherche mobile passe avec le terme saisi.
- **200** : enveloppe paginée `QuizSearchPageDtoOut` (`items`, `page`, `size`, `totalElements`, `totalPages`).
- **Visibilité** : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.
- **Tri** : par défaut `CREATED_AT DESC` + `id ASC` (stable) ; **dès que `name` est présent** (recherche par titre), le classement est la **pertinence** (`ts_rank` DESC) puis `created_at DESC`, `id ASC` — `sort`/`direction` sont ignorés dans ce cas. Le mobile n'expose aucun contrôle de tri (Q6=A).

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
| Ordre | **pertinence** (`ts_rank` décroissant), départage récence (`created_at` décroissant), clé finale stable ; `sort`/`direction` ignorés quand `name` est présent |
| Terme vide/blanc | ignoré (aucun filtrage) — le mobile n'envoie jamais de terme vide (seuil 2 caractères) |
| **Critère d'acceptation user** | **« pres fleur » DOIT retourner « Les fleurs des prés »** |

## Tranche `api` associée (sans contrat)

Optimisation serveur du filtrage `name`, détaillée dans `api/specs/EXP-02A-rechercher-quiz/` :
- **Round 1 (2026-12-01/02, implémenté, supersédé sur la sémantique)** : échappement des jokers, extension `unaccent` + wrapper IMMUTABLE `plantaludum_unaccent`, prédicat LIKE pré-requête + index trigram — consolidé en `quiz-3..5`.
- **Remplacement FTS natif (2026-12-02, décision user, T140+ — à implémenter)** : `pg_trgm` et l'index trigram **quittent le changelog** ; le vecteur de titre devient une **colonne générée** `name_search tsvector GENERATED ALWAYS AS (to_tsvector('simple', plantaludum_unaccent(name))) STORED` + index **GIN** (changeSets reconsolidés `quiz-3-unaccent-extension` / `quiz-4-quiz-name-unaccent-function` / `quiz-5-quiz-name-search-fts`) ; le prédicat passe en **branche SQL native** (`name_search @@ to_tsquery('simple', …)`, ET + préfixes) avec tri par pertinence.
**Aucun impact** sur les paramètres, la réponse, les permissions, la pagination ou le SDK ; l'arbre `api/sdk/` reste byte-identique. Le mobile n'envoie aucun tri choisi : sa requête porte `name` (terme brut), `page`, `size`, `includeTaxon`, `includeTaxonPreview`, plus les valeurs par défaut du SDK `sort=CREATED_AT`/`direction=DESC` — **ignorées par le serveur dès que `name` est présent** (l'ordre vient de `ts_rank` côté serveur, le client n'a aucun tri). **Aucun code mobile à changer.**

## SDK consommé (inchangé)

- `QuizzesApi.searchQuizzes(name = <terme>, page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<QuizSearchPageDtoOut>` — module **search** (data source dédié).
- `FeedApi.getFeed(page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<FeedPageDtoOut>` — module **feed/exlore** (Explorer).
- Version déclarée par le mobile : **0.2.0** (`gradle/libs.versions.toml`) — aucun changement.

## Compatibilité / versionnement

- Aucun changement de contrat → **aucune** régénération `sdk/scripts/generate.sh`, aucune publication, aucun contrôle de dérive requis pour EXP-02A.
- Vérification de non-régression côté `api` : `git status --porcelain api/sdk/` vide après la tranche pg_trgm **et** après les correctifs `unaccent`.
