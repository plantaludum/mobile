# API Contract — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 | Phase 1 | Réf. : `api/sdk/specs/api-docs.json` (**inchangé**)

## Verdict : contrat inchangé (Q1=B)

EXP-02A ne modifie **aucun** contrat. La recherche mobile consomme le paramètre `name` déjà exposé par l'OpenAPI et le SDK **0.2.0** (référence maintenue). Aucune régénération, aucune publication, aucun bump.

## `GET /api/v1/quizzes/search` (existant, inchangé)

- **Auth** : `permitAll` (anonyme → visibilité GLOBAL uniquement).
- **Query params** : `name`, `visibility`, `type`, `author`, `taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME|CREATED_AT`, défaut `CREATED_AT`), `direction` (`ASC|DESC`, défaut `DESC`), `page` (0), `size` (20, clamp 1..100), `includeTaxonPreview` (false), `includeTaxon` (false).
- **`name`** : « case-insensitive substring match on the quiz name » — c'est **ce** paramètre que le mobile passe avec le terme saisi.
- **200** : enveloppe paginée `QuizSearchPageDtoOut` (`items`, `page`, `size`, `totalElements`, `totalPages`).
- **Visibilité** : `GLOBAL OR author=caller OR (FRIEND AND author IN amisAcceptés)` ; anonyme = GLOBAL.
- **Tri** : `CREATED_AT DESC` + `id ASC` (stable) — le mobile n'expose aucun contrôle de tri (Q6=A).

## Sémantique de `name` (inchangée par EXP-02A)

| Aspect | Comportement |
|---|---|
| Correspondance | sous-chaîne sur le titre du quiz |
| Casse | ignorée |
| Accents | **non normalisés** (« espece » ne trouve pas « espèce ») — limitation documentée, reportée à une décision produit ultérieure |
| Jokers `%`/`_` | **littéraux** après la tranche API (échappement `LIKE`) ; avant, ils agissaient comme des jokers SQL (dette corrigée, sémantique utile inchangée) |
| Terme vide/blanc | ignoré (aucun filtrage) — le mobile n'envoie jamais de terme vide (seuil 2 caractères) |

## Tranche `api` associée (sans contrat)

Optimisation serveur du filtrage `name`, détaillée dans `api/specs/EXP-02A-rechercher-quiz/` :
extension `pg_trgm` + index GIN trigram sur la colonne de titre + échappement des jokers.
**Aucun impact** sur les paramètres, la réponse, les permissions, la pagination ou le SDK ; l'arbre `api/sdk/` reste intact.

## SDK consommé (inchangé)

- `QuizzesApi.searchQuizzes(name = <terme>, page = …, size = …, includeTaxon = true, includeTaxonPreview = true): HttpResponse<QuizSearchPageDtoOut>`
- Version déclarée par le mobile : **0.2.0** (`gradle/libs.versions.toml`) — aucun changement.

## Compatibilité / versionnement

- Aucun changement de contrat → **aucune** régénération `sdk/scripts/generate.sh`, aucune publication, aucun contrôle de dérive requis pour EXP-02A.
- Vérification de non-régression côté `api` : `git status --porcelain api/sdk/` vide après la tranche pg_trgm.
