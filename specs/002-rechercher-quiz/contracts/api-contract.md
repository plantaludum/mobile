# API Contract — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 (amendé le 2026-12-01 pour les correctifs post-revue) | Phase 1 | Réf. : `api/sdk/specs/api-docs.json` (**inchangé**)

## Verdict : contrat inchangé (Q1=B)

EXP-02A ne modifie **aucun** contrat. La recherche mobile consomme le paramètre `name` déjà exposé par l'OpenAPI et le SDK **0.2.0** (référence maintenue) ; l'Explorer consomme l'endpoint feed **déjà exposé** par le même SDK (`FeedApi.getFeed`, correctif post-revue). Aucune régénération, aucune publication, aucun bump.

## `GET /api/v1/quizzes/search` (recherche, inchangé — consommé par le module search)

- **Auth** : `permitAll` (anonyme → visibilité GLOBAL uniquement).
- **Query params** : `name`, `visibility`, `type`, `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT`, défaut `CREATED_AT`), `direction` (`ASC|DESC`, défaut `DESC`), `page` (0), `size` (20, clamp 1..100), `includeTaxonPreview` (false), `includeTaxon` (false).
- **`name`** : « case-insensitive substring match on the quiz name » — c'est **ce** paramètre que la recherche mobile passe avec le terme saisi.
- **200** : enveloppe paginée `QuizSearchPageDtoOut` (`items`, `page`, `size`, `totalElements`, `totalPages`).
- **Visibilité** : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.
- **Tri** : `CREATED_AT DESC` + `id ASC` (stable) — le mobile n'expose aucun contrôle de tri (Q6=A).

## `GET /api/v1/feed` (Explorer, inchangé — consommé par le chemin feed après correctif post-revue)

- **Auth** : `permitAll` (anonyme → GLOBAL).
- **Query params** : `page`, `size`, `includeTaxon`, `includeTaxonPreview`.
- **200** : enveloppe `FeedPageDtoOut` : `{ items: [ { type: "QUIZ", quiz: QuizDtoOut } ], page, size, totalElements, totalPages }`.
- **Comportement** : read-through sur `searchQuizzes(CREATED_AT DESC, page)` — tri serveur garanti, mêmes permissions, mêmes décorations (`includeTaxon`/`includeTaxonPreview`).
- **Mapping mobile** : `items.mapNotNull { it.quiz }` — le feed v1 n'émet que des items `QUIZ` ; un éventuel item non-quiz serait ignoré (comportement documenté).

## Sémantique de `name`

| Aspect | Comportement |
|---|---|
| Correspondance | sous-chaîne sur le titre du quiz |
| Casse | ignorée |
| Accents | **ignorés après le correctif api `unaccent` (T100+)** : « espece » trouve « espèce », « pres » trouve « prés » — **comportement attendu**, plus une limitation ; la désaccentuation est faite **côté serveur** (colonne et terme dans le même SQL), le mobile n'envoie que le terme brut |
| Jokers `%`/`_` | **littéraux** (échappement `LIKE` implémenté, conservé par le correctif `unaccent`) ; avant la tranche API déployée, ils agissaient comme des jokers SQL |
| Terme vide/blanc | ignoré (aucun filtrage) — le mobile n'envoie jamais de terme vide (seuil 2 caractères) |

## Tranche `api` associée (sans contrat)

Optimisation serveur du filtrage `name`, détaillée dans `api/specs/EXP-02A-rechercher-quiz/` :
- **Implémenté** : extension `pg_trgm` (changeSet `quiz-3`) + index GIN trigram sur `upper(name)` (changeSet `quiz-4`) + échappement des jokers.
- **Correctifs post-revue (T100+)** : extension `unaccent` (changeSet `quiz-5`) + fonction wrapper IMMUTABLE `plantaludum_unaccent` (changeSet `quiz-6`) + index réaligné sur `plantaludum_unaccent(upper(name))` et prédicat en pré-requête SQL brute (changeSet `quiz-7`).
**Aucun impact** sur les paramètres, la réponse, les permissions, la pagination ou le SDK ; l'arbre `api/sdk/` reste intact (`quiz-3`/`quiz-4` déjà exécutés en dev ne sont pas modifiés).

## SDK consommé (inchangé)

- `QuizzesApi.searchQuizzes(name = <terme>, page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<QuizSearchPageDtoOut>` — module **search** (data source dédié).
- `FeedApi.getFeed(page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<FeedPageDtoOut>` — module **feed/exlore** (Explorer).
- Version déclarée par le mobile : **0.2.0** (`gradle/libs.versions.toml`) — aucun changement.

## Compatibilité / versionnement

- Aucun changement de contrat → **aucune** régénération `sdk/scripts/generate.sh`, aucune publication, aucun contrôle de dérive requis pour EXP-02A.
- Vérification de non-régression côté `api` : `git status --porcelain api/sdk/` vide après la tranche pg_trgm **et** après les correctifs `unaccent`.
