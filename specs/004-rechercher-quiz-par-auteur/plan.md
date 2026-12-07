# Implementation Plan: EXP-02C — Rechercher par auteur, ligne auteur et badge « Officiel » (mobile)

**Branch**: `feat/exp-02c-rechercher-quiz-par-auteur` (à créer en implement — **aucune branche créée**) | **Date**: 2026-12-07 (phase `speckit-plan`, décisions clarify gate 1 du 2026-12-06 intégrées) | **Spec**: [spec.md](./spec.md) | **Tranche API**: `api/specs/EXP-02C-rechercher-quiz-par-auteur/plan.md` | **Linear**: PLANT-50 (parent), PLANT-51 (mobile)

## Summary

La recherche ne change pas côté mobile (le serveur matche titre **ou** `username` d'auteur). La carte de quiz partagée (`QuizCard`, Explorer + Rechercher) gagne **un élément de plus sur sa rangée de métadonnées, mutuellement exclusif** : la **ligne auteur** (`circle-user-round` + nom brut, quiz communautaires dont `authorName` est connu) **ou** le **badge « Officiel »** (quiz `EDITORIAL`, sans nom, Q5=B). Pour cela : SDK **0.3.0 → 0.4.0** (`includeAuthor`, `authorName`), les data sources feed et search envoient `includeAuthor=true`, le domaine `Quiz` gagne `authorName: String?` et `isOfficial: Boolean`, le cache Room passe **2 → 3** (migration additive, les deux champs sont persistés pour que le repli hors ligne du feed affiche ligne et badge), i18n sur 3 dossiers (`feed_cd_author`, `feed_quiz_official`). Le badge « Officiel » n'existe pas dans la maquette Figma : **icône `BadgeCheck` seule**, décidée à la gate 2 (§C).

## Technical Context

**Language/Version**: Kotlin Multiplatform, Compose Multiplatform (Material 3), Koin, Ktor, Room 2.8.4 (driver SQLite bundled).
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.3.0 → 0.4.0** (`gradle/libs.versions.toml:20`) ; dev local via `includeBuild("../api/sdk")` ; icônes `com.composables:icons-lucide` 1.1.0 (`Leaf` déjà utilisé ; `CircleUserRound` du même jeu).
**Storage**: Room v2 → **v3** (`MIGRATION_2_3`), schéma exporté `shared/schemas/org.plantaludum.mobileapp.core.database.PlantaludumDatabase/3.json`.
**Testing**: `commonTest` (`QuizCacheTest`, `QuizEnumToleranceTest`, `FeedRemoteDataSourceTest`, `QuizSearchRemoteDataSourceTest`, `FeedViewModelTest`, `SearchViewModelTest`, …), Ktor `MockEngine`, `kotlinx-coroutines-test`.
**Constraints**: validation finale sur SDK **0.4.0 publié** (tag via `includeBuild`, décision M1-b d'EXP-02B) ; i18n `values`/`values-en`/`values-fr` ; non-régression EXP-01/02A/02B **sans modification d'assertion** ; `git add` par chemins explicites ; cache = consultation seule (pas de synchro).

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — clarify tranchée (gate 1) ; plan écrit ; **gate 2 approuvée le 2026-12-07** (amendements intégrés) |
| Périmètre MVP (cache de consultation seul, profil privé) | PASS — cache enrichi (consultation), aucune synchro ; l'app n'affiche qu'un `username` public déjà décidé |
| SDK généré consommé via la couche data ; version publiée déclarée | PASS — 0.4.0 déclarée ; validation finale sur le tag `sdk-v0.4.0` ; **publié avant la validation** (dépend de l'API, §Ordre) |
| i18n 3 dossiers | PASS — §E |
| États d'écran (loading, vide, erreur, retry, partiel/cache, accessibilité) | PASS — aucun nouvel écran ; états inchangés ; cache partiel : ligne/badge absents sur entrées antérieures ; accessibilité §C/§D |
| Figma `0:1` | PASS sous réserve — ligne auteur fidèle à `97:3036`/`790:6246` ; **badge hors maquette** (décision gate 2, retour Figma à faire) |
| Gates mobiles | PASS — §Gates |

## Project Structure

### Documentation (this feature)
```text
specs/004-rechercher-quiz-par-auteur/
├── spec.md          # Approved (gate 1)
└── plan.md          # ce fichier
```

### Source Code (impact)
```text
gradle/libs.versions.toml                                          # plantaludum-apiSdk = "0.4.0"
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/explore/domain/Quiz.kt                                # + authorName: String? = null, isOfficial: Boolean = false
├── features/explore/data/mappers/QuizMapper.kt                    # toQuiz : authorName, isOfficial = (type == EDITORIAL)
├── features/explore/data/network/PlantaludumQuizRemoteDataSource.kt   # includeAuthor = true
├── features/explore/data/network/QuizSearchRemoteDataSource.kt        # includeAuthor = true
├── features/explore/data/local/QuizCacheMapper.kt                 # QuizWithTaxons.toQuiz + List<Quiz>.toCache : 2 champs
├── core/database/quiz/QuizEntity.kt                               # + authorName: String? = null, isOfficial: Boolean = false
├── core/database/PlantaludumDatabase.kt                           # version = 3 ; .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
├── core/database/DatabaseMigrations.kt                            # + MIGRATION_2_3
├── features/explore/presentation/feed/components/QuizCard.kt      # rangée de métadonnées + trailing
├── features/explore/presentation/feed/components/QuizCardTrailing.kt   # NOUVEAU : sealed + Quiz.toCardTrailing() (pur, testable)
└── features/explore/presentation/feed/components/OfficialBadge.kt      # NOUVEAU : icône BadgeCheck + annonce « Officiel »
shared/schemas/org.plantaludum.mobileapp.core.database.PlantaludumDatabase/3.json   # généré (KSP), à committer
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml    # feed_cd_author, feed_quiz_official
shared/src/commonTest/…                                            # tests §F
```
**Non touché** : `FeedScreen`/`SearchScreen` (ils appellent déjà `QuizCard(quiz)`), `SearchViewModel`, `FeedViewModel`, filtres EXP-02B, `shared/build.gradle.kts`.

## Design

### A. SDK, data et domaine

1. `libs.versions.toml` : `plantaludum-apiSdk = "0.4.0"` (cosmétique tant que `includeBuild` substitue — dette M1 d'EXP-02B inchangée).
2. `PlantaludumQuizRemoteDataSource.getFeed` et `QuizSearchRemoteDataSource.searchQuizzes` : `includeAuthor = true` (toujours — décision Q4). Aucune autre modification de requête ; `RELEVANCE ⇒ sort = null` d'EXP-02B inchangé.
3. `Quiz` : `authorName: String? = null`, `isOfficial: Boolean = false` (valeurs par défaut ⇒ tous les constructeurs de tests existants compilent sans changement).
4. `QuizDtoOut.toQuiz` : `authorName = authorName?.takeIf { it.isNotBlank() }` (un nom vide n'est pas un nom : ligne masquée), `isOfficial = (type == QuizDtoOut.Type.EDITORIAL)`. **Pourquoi un booléen et non le type du SDK** : le domaine n'importe pas l'enum du SDK (qui porte `UNKNOWN_DEFAULT_OPEN_API`) ; la seule distinction utile est « officiel ou non » ; tout type inconnu/`SYSTEM_GENERATED` ⇒ `false` (aucun badge) — contestable M1.
5. Aucune interprétation du nom côté app (pas de trim d'affichage hors blank, pas de formatage) : l'API publie le `username` tel quel.

### B. Cache Room 2 → 3 (décision : le cache porte `authorName` **et** `isOfficial`)

- Le repli hors ligne du feed sert les cartes depuis le cache : sans `isOfficial` persistant, les quiz officiels perdraient leur badge hors ligne alors qu'ils le montrent en ligne ; coût : une colonne. **Retenu : les deux** (contestable M2 ; alternative « `authorName` seul » rejetée car incohérente avec US3.6).
- `MIGRATION_2_3` (additive, motif `MIGRATION_1_2`) :
  ```sql
  ALTER TABLE quiz ADD COLUMN authorName TEXT;
  ALTER TABLE quiz ADD COLUMN isOfficial INTEGER NOT NULL DEFAULT 0;
  ```
  Lignes existantes : `authorName = NULL`, `isOfficial = 0` ⇒ ligne et badge masqués jusqu'au prochain rafraîchissement réseau (dégradation douce, aucun re-téléchargement forcé).
- `QuizEntity(authorName: String? = null, isOfficial: Boolean = false)` ; Room mappe `Boolean` → `INTEGER NOT NULL`. `getRoomDatabase` : `.addMigrations(MIGRATION_1_2, MIGRATION_2_3)` (chaîne 1→3 couverte). `3.json` généré par KSP et revu en diff (seules les 2 colonnes de `quiz`).
- `QuizCacheMapper` : lecture (`QuizWithTaxons.toQuiz`) et écriture (`toCache`) transportent les 2 champs ; `isFavorite` et la préservation au rafraîchissement inchangés.
- **Hors ligne et renommement** : le cache peut afficher un ancien `username` jusqu'au prochain rafraîchissement ; assumé (cache de consultation), aucune compensation.
- **Test de migration** : pas d'infrastructure `MigrationTestHelper` dans le dépôt (instrumenté seulement). Plan : test `commonTest` via `BundledSQLiteDriver` en mémoire — créer le schéma v2 (DDL de `2.json`), insérer une ligne, appliquer `MIGRATION_2_3.migrate(connection)`, vérifier `PRAGMA table_info(quiz)` (colonnes, `notnull`, défaut) et la survie de la ligne ; **plus** vérification sur appareil (SC-003, V6) où Room valide le schéma réel (contestable M8).

### C. Carte : ligne auteur et badge « Officiel » (M3 tranché à la gate 2)

**Règle d'affichage (pure, testée)** : `Quiz.toCardTrailing(): QuizCardTrailing` :
```kotlin
sealed interface QuizCardTrailing {
    data object Official : QuizCardTrailing      // isOfficial = true (prime sur tout nom)
    data class Author(val name: String) : QuizCardTrailing   // !isOfficial && authorName != null
    data object None : QuizCardTrailing
}
```
Exclusion mutuelle garantie par le type ; le badge prime (US3.3). `QuizCard` reçoit `Quiz` inchangé en signature.

**Disposition** (rangée de métadonnées, sous le titre — Frame `790:6246` pour la ligne auteur) :
```
[Leaf 14dp] 6 plantes        [circle-user-round 14dp] instelce        ← communautaire (nom connu)
[Leaf 14dp] 6 plantes        [badge-check 14dp]                        ← officiel
[Leaf 14dp] 6 plantes                                                  ← inconnu / sans nom
```
- Conteneur : la `Row` existante (`Arrangement.spacedBy(4.dp)` interne au groupe feuille) est enveloppée par une `Row` parente `Arrangement.spacedBy(12.dp)`, `verticalAlignment = CenterVertically` ; le groupe « plantes » garde sa priorité (`Modifier` sans `weight`), le groupe trailing prend `Modifier.weight(1f, fill = false)` pour que **le nom s'ellipse en fin de ligne** et jamais le compteur (`maxLines = 1`, `TextOverflow.Ellipsis`).
- **Ligne auteur** : `Icon(Lucide.CircleUserRound, contentDescription = null, tint = onSurfaceVariant, size = 14.dp)` — **14 dp** (la maquette a 12 dp ; 14 dp aligne sur `Leaf` 14 dp du même rang, tranché ici ; contestable M5) ; `Text(name, bodySmall, onSurfaceVariant)` ; espacement icône↔nom 4 dp ; **sémantique** : `clearAndSetSemantics { contentDescription = stringResource(feed_cd_author, name) }` sur le groupe (l'icône reste décorative, le texte n'est pas annoncé deux fois).
- **Badge « Officiel »** (`OfficialBadge`) — **icône `BadgeCheck` seule** (décision gate 2 ; interprétation de la note : « icône seule, sans pastille, sans texte ») :
  - `Icon(Lucide.BadgeCheck, contentDescription = stringResource(Res.string.feed_quiz_official), size = 14.dp)`, alignée sur la rangée de métadonnées comme `Leaf` et `circle-user-round` ;
  - **aucune** pastille (ni conteneur, ni padding), **aucun** texte visible ; 14 dp tient dans l'interligne de la rangée ⇒ aucun saut de hauteur ;
  - teinte : sobre et cohérente avec la rangée, **arrêtée à l'implémentation contre le thème** (point de départ : `onSurfaceVariant`, comme `Leaf`), contraste non textuel ≥ 3:1 en clair et sombre, **validée visuellement en V7** ;
  - accessibilité : l'icône porte l'annonce localisée « Officiel » ; non interactive ; lue **après** le compteur de plantes ;
  - disponibilité **vérifiée** : `BadgeCheck` est présent dans `com.composables:icons-lucide` 1.1.0 (`commonMain/com/composables/icons/lucide/BadgeCheck.kt`, et klibs `iosArm64` / `iosSimulatorArm64`).
- `QuizCardPreview` étendu (3 variantes : communautaire, officiel, sans nom) pour la revue visuelle ; **retour Figma** à faire (ajouter l'icône `badge-check` à la variante `Style=Full` `97:3036`) après validation.

### D. i18n (3 dossiers : `values` = EN base, `values-en`, `values-fr`)

| Clé | `values` / `values-en` | `values-fr` |
|---|---|---|
| `feed_cd_author` | `Author: %1$s` | `Auteur : %1$s` |
| `feed_quiz_official` (accessibilité seule, jamais affichée) | `Official` | `Officiel` |

Aucune autre chaîne ; `search_placeholder` reste générique. Vérification de parité des 3 fichiers (test ou script de contrôle des clés) en gate.

### E. Recherche (aucun changement de flux)

`SearchViewModel`, debounce, seuil, filtres, états : **inchangés**. Le serveur matche titre OU auteur ; l'ordre serveur est affiché tel quel. Les seuls fichiers de la feature Rechercher touchés sont le data source (paramètre `includeAuthor`) et, indirectement, `QuizCard`.

### F. Tests (commonTest)

- `QuizMapperTest` (nouveau) : `authorName` transporté, blanc ⇒ null ; `type = EDITORIAL ⇒ isOfficial`, `USER_REGISTERED`/`SYSTEM_GENERATED`/`UNKNOWN_DEFAULT_OPEN_API ⇒ false` ; `authorName` absent ⇒ null.
- `QuizCardTrailingTest` (nouveau) : `Official` prime même avec un nom ; `Author(name)` seulement si non officiel et nom non vide ; `None` sinon.
- `FeedRemoteDataSourceTest` / `QuizSearchRemoteDataSourceTest` : requête contient `includeAuthor=true` (assertion **ajoutée**, les existantes inchangées).
- `QuizCacheTest` (existant, assertions inchangées) + cas ajoutés : aller-retour `authorName`/`isOfficial` dans le cache ; entrée antérieure (colonnes par défaut) ⇒ `authorName = null`, `isOfficial = false`.
- `RoomMigration2To3Test` (nouveau, §B) via `BundledSQLiteDriver`.
- `QuizEnumToleranceTest` (existant) : cas ajouté — un `QuizDtoOut` avec `type = EDITORIAL` et `authorName = null` se désérialise et mappe `isOfficial = true`.
- **Non-régression** : `FeedViewModelTest`, `SearchViewModelTest`, `SearchViewModelFilterTest`, `SearchRepositoryNoCacheTest`, `QuizFiltersTest` verts **sans modification d'assertion** (seules adaptations de construction permises, neutres d'assertion — grâce aux valeurs par défaut de `Quiz`, aucune n'est attendue).
- **FR-008 (cartes inchangées hors ligne auteur/badge)** : preuve par **diff de tranche** — `QuizCard` modifié **uniquement** sur la rangée de métadonnées ; V1 vérifie le rendu inchangé sur appareil (nom, compteur de plantes, image, attribution, hauteur de carte).

## Validation (sur appareil — V1..V9)

Prérequis : API EXP-02C locale (`mvn -DskipTests install` + relance + health), `mvn -N liquibase:update`, seeds : `./seed up --type prod --only quiz:editorial-quizzes` (3 officiels), `./seed replay quiz:demo-quizzes` puis `./seed up --type dev` (pool d'auteurs + miroir) ; **SDK 0.4.0** : développement via `includeBuild`, validation finale au tag `sdk-v0.4.0` (checkout dans `api/`) ; compte Keycloak de dev optionnel.

| # | Scénario |
|---|---|
| V1 | Explorer : cartes communautaires = ligne auteur ; officielles = badge sans nom ; aucune autre différence (hauteur, nom, images) |
| V2 | Rechercher : `username` d'un auteur du pool ⇒ ses quiz ; `elo`/`élodie` ⇒ « élodie » ; `jane` ⇒ `jane.doe` ; « pres fleur » inchangé |
| V3 | Rechercher « plantaludum » ⇒ aucun quiz officiel par auteur (sauf titre) |
| V4 | Carte sans nom (auteur absent du miroir) ⇒ aucune ligne, compteur seul |
| V5 | Nom long ⇒ ellipse, compteur intact ; rotation/taille de police maximale |
| V6 | Migration : installer l'app v2 avec cache, mettre à jour v3 ⇒ aucune erreur, cartes sans ligne/badge puis enrichies au rafraîchissement ; hors ligne après rafraîchissement ⇒ ligne **et** badge servis du cache |
| V7 | Thèmes clair/sombre : icône `BadgeCheck` seule, identifiable à 14 dp, teinte retenue (contraste ≥ 3:1) ; **validation visuelle par l'utilisateur** de l'interprétation « icône seule, sans pastille, sans texte » ; ligne auteur comparée à la maquette `97:3036` |
| V8 | TalkBack : « Auteur : X » une seule fois ; sur une carte officielle, l'icône annonce « Officiel » une seule fois (aucun texte visible) ; aucun focus supplémentaire |
| V9 | Filtres EXP-02B combinés au terme d'auteur ; hors ligne filtré inchangé |

## Gates

`./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code common touché), `./gradlew :androidApp:assembleDebug` ; contrôle de parité des clés de chaînes ; `git status` : aucun fichier hors périmètre (jamais `git add -A`) ; `3.json` committé.

## Stratégie de branches et commits

Branche `feat/exp-02c-rechercher-quiz-par-auteur` (mobile) ; commits : `build(deps): bump plantaludum api sdk to 0.4.0` ; `feat(explore): carry author name and official origin through the quiz model and cache` ; `feat(explore): show the author line and the official badge on quiz cards` ; `docs(exp-02c): …`. Aucun commit sans gate verte ; aucun commit en phase plan.

## Ordre d'exécution

1. Attendre l'API (tranches du plan API) et le **SDK 0.4.0 régénéré** (servi par `includeBuild`) ; **publication du tag `sdk-v0.4.0` avant la validation finale** (sous go explicite côté api).
2. A (SDK, data, domaine) + tests data/mappeur → gate.
3. B (Room 2→3, `3.json`, test de migration) → gate.
4. C + D (carte, badge, i18n) → `assembleDebug` + prévisualisations.
5. Validation V1..V9 sur 0.4.0.
6. Flow-back.

## Flow-back documentaire (clôture obligatoire de la tranche)

- `specs/003-filtrer-trier-quiz/` : **FR-016 supersédée pour la ligne auteur ET le badge « Officiel »** — les autres invariances (pas de compteur de popularité, pas d'autre pastille d'origine) restent ; note dans la spec 003 (section Révisions) et dans `checklists/requirements.md` si elle cite la FR-016.
- `specs/002-rechercher-quiz/` : la recherche matche aussi le `username` d'auteur (élargit « titre seul ») ; le segment « Personnes » reste réservé.
- `specs/001-parcourir-quiz-disponibles/` : carte enrichie (ligne auteur / badge), cache v3 (`authorName`, `isOfficial`).
- Figma : variante `Style=Full` (`97:3036`) à compléter avec l'icône « Officiel » (`badge-check`).
- `specs/004-…/` : résultats de validation, écarts éventuels.

## Choix contestables (gate 2)

- **M1 — Booléen `isOfficial` dans le domaine** (retenu) vs porter un `QuizOrigin`/`QuizType` du domaine (extensible à d'autres pastilles) vs importer l'enum du SDK. Retenu car seule la distinction officielle/non est utile et la FR-016 interdit d'autres pastilles.
- **M2 — Le cache porte `authorName` et `isOfficial`** (retenu, cohérence hors ligne) vs `authorName` seul (le badge disparaîtrait hors ligne).
- **M3 — Design du badge** : **décision actée (gate 2, 2026-12-07)** — icône `BadgeCheck` seule, 14 dp, sans pastille ni texte (§C) ; reste la validation visuelle V7 et le retour Figma.
- **M4 — Le badge prime sur la ligne auteur** (exclusion mutuelle par type) vs afficher les deux si l'API renvoyait un nom pour un officiel (non prévu).
- **M5 — Icône auteur 14 dp** (alignée sur `Leaf`) vs 12 dp de la maquette.
- **M6 — Priorité de troncature** : le nom s'ellipse, le compteur de plantes n'est jamais tronqué ; espacement 12 dp entre groupes (maquette : x=84 ≈ 12 dp après « 6 plantes »).
- **M7 — Cache hors ligne et renommement** : ancien nom possible jusqu'au prochain rafraîchissement (assumé) vs ne pas persister le nom.
- **M8 — Test de migration** par SQL en mémoire (driver bundled, commonTest) + validation appareil vs infrastructure `MigrationTestHelper` instrumentée (non existante).
- **M9 — Sémantique d'accessibilité** : `clearAndSetSemantics` sur la ligne auteur (« Auteur : X ») vs annonce native du nom seul.
- **M10 — Dépendance externe de calendrier** : la validation finale exige que l'API EXP-02C soit mergée et le tag `sdk-v0.4.0` publié ; sinon validation sur `includeBuild` local uniquement (non suffisante pour clore).

## Relu pour établir ce plan

`api/specs/EXP-02C-…/spec.md` (version décidée), `mobile/.specify/memory/constitution.md`, `mobile/specs/003-filtrer-trier-quiz/plan.md`, code : `QuizCard.kt`, `Quiz.kt`, `QuizMapper.kt`, `QuizEntity.kt`, `QuizCacheMapper.kt`, `PlantaludumDatabase.kt`, `DatabaseMigrations.kt`, `PlantaludumQuizRemoteDataSource.kt`, `libs.versions.toml`, strings `values-fr`/`values`, schémas `1.json`/`2.json`, liste des tests `commonTest` ; SDK local (`QuizDtoOut.Type` : `EDITORIAL`, `UNKNOWN_DEFAULT_OPEN_API`). **Non vérifié** (à l'implémentation) : teinte et contraste réels de l'icône `BadgeCheck` sur le thème de l'app (présence de l'icône, elle, vérifiée), faisabilité du test de migration avec le driver bundled en `commonTest` iOS.
