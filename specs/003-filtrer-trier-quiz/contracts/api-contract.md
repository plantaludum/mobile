# API Contract — EXP-02B Filtrer et trier les quiz (vue consommateur mobile)

**Date**: 2026-12-02 | Phase `speckit-plan`, §Ordre corrigé en phase `speckit-tasks` (décision lead A5/X1 — 2026-12-02) | **Statut : Approved** | Réf. : `api/sdk/specs/api-docs.json` (audit `main@eda69bd`) ; contrat normatif côté API : `api/specs/EXP-02B-filtrer-trier-quiz/spec.md`.

> **Révisions PLANT-47** : les requêtes filtrées décrites ici ne concernent plus que l'onglet **Rechercher** (Explorer n'a plus de vue filtrée). Les paramètres `type`/`sort`/`direction` restent inchangés ; **round 2 (2026-12-05)** : chaque choix s'applique en temps réel, la feuille n'a qu'un bouton outline « Réinitialiser » toujours visible.

## Verdict : extension du contrat, **montée SDK coordonnée 0.3.0**

EXP-02B modifie `GET /api/v1/quizzes/search` et ajoute une valeur à l'enum `QuizType`, qui est **aussi dans la réponse** (`QuizDtoOut.type`, feed compris). Le SDK 0.2.0 désérialise strictement cet enum (`PlantaludumClient.json` sans `coerceInputValues`, `type` `@Required` sans défaut) : un client 0.2.0 échoue sur toute page contenant un quiz officiel. La 0.3.0 est donc une **montée coordonnée** (décision de versionnement : api `plan.md` §Versionnement) : régénération OpenAPI + SDK solidaire, tag `sdk-v0.3.0`, publication **avant** la validation mobile, bump `plantaludum-apiSdk = "0.3.0"` dans la même livraison que le déploiement API.

## `GET /api/v1/quizzes/search` — après EXP-02B

| Param | Avant (0.2.0) | Après (0.3.0) | Usage mobile |
|---|---|---|---|
| `name` | « substring » (description fausse) | inchangé au runtime (FTS par mots, préfixes) ; **description corrigée** | terme Rechercher |
| `type` | `USER_REGISTERED \| SYSTEM_GENERATED` | `USER_REGISTERED \| SYSTEM_GENERATED \| EDITORIAL` | `EDITORIAL` = Officiels ; `USER_REGISTERED` = Communautaires / Mes quiz |
| `author` | id utilisateur | inchangé | Mes quiz (`UserProfile.subject`) |
| `sort` | `NAME \| CREATED_AT`, **défaut `CREATED_AT`** (toujours envoyé par le SDK) | `NAME \| CREATED_AT \| POPULARITY \| PLANT_COUNT`, **sans défaut** : absent ⇒ pertinence si `name`, sinon `CREATED_AT` | absent en Pertinence ; `CREATED_AT`/`POPULARITY`/`PLANT_COUNT` sinon |
| `direction` | `ASC \| DESC`, défaut `DESC` | inchangé | toujours `DESC` |
| `page`, `size`, `includeTaxon*`, `visibility`, `taxonId`, dates | — | inchangés | `includeTaxon = includeTaxonPreview = true` |

**Ordre** (serveur) : tris d'agrégat (`POPULARITY`/`PLANT_COUNT`) et **chemin FTS (`name`) avec `sort` explicite** ⇒ `<critère> <dir>, created_at <dir>, id ASC` ; **sans `name`, les tris `NAME`/`CREATED_AT` gardent exactement l'ordre actuel du chemin Criteria : `<colonne> <dir>, id ASC`** (pas de `created_at` intermédiaire — le départage `created_at <dir>, id ASC` ne vaut que pour les tris d'agrégat et la FTS avec tri explicite ; décision lead 2026-12-02, A5/X1) ; avec `name` et sans `sort` : `ts_rank DESC, created_at DESC, id ASC` (EXP-02A).
**Popularité** : parties `COMPLETED` par quiz. **Nombre de plantes** : espèces distinctes du quiz entier.
**Réponse** : `QuizSearchPageDtoOut` / `QuizDtoOut` **sans nouveau champ** ; `type` peut valoir `EDITORIAL`.
**Visibilité** : inchangée (anonyme = GLOBAL ; connecté = + ses quiz + FRIEND des amis). Les quiz `EDITORIAL` sont toujours GLOBAL.
**Erreurs** : valeur d'enum invalide ⇒ 400 (comportement Spring existant).

## `GET /api/v1/feed` — paramètres et enveloppe inchangés

Read-through `CREATED_AT DESC` inchangé ; seule nouveauté : des items `type = EDITORIAL` (les 3 quiz officiels). Le mobile ne lit pas `type` aujourd'hui (`QuizMapper.toQuiz`) — aucun impact au-delà de la désérialisation (d'où 0.3.0).

## SDK consommé

| Version | Apporte | Usage |
|---|---|---|
| 0.2.0 (actuelle) | recherche EXP-02A | **ne suffit pas** (pas d'`EDITORIAL`, ni de tris d'agrégat, `sort` toujours envoyé) et **ne peut plus lire** les pages contenant un quiz officiel après déploiement |
| **0.3.0** | `TypeSearchQuizzes.EDITORIAL`, `QuizDtoOut.Type.EDITORIAL`, `SortSearchQuizzes.POPULARITY/PLANT_COUNT`, `sort: SortSearchQuizzes? = null` | toute la feature + non-régression du feed |

Développement local : `includeBuild("../api/sdk")` (`mobile/settings.gradle.kts:41`) ; validation finale sur 0.3.0 publiée (constitution mobile).
