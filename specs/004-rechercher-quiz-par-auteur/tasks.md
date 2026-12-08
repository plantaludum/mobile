# Tasks: EXP-02C — Rechercher un quiz par auteur, ligne auteur et badge « Officiel » (mobile)

**Input**: Design documents from `specs/004-rechercher-quiz-par-auteur/`

**Prerequisites**: `spec.md` (Approved, décisions gate 1 du 2026-12-06), `plan.md` (gate 2 **approuvée le 2026-12-07** : badge = `BadgeCheck` **icône seule**, 14 dp, contraste non textuel ≥ 3:1), `checklists/requirements.md` (couverture vérifiée ; M-3 = flow-backs à exécuter en clôture)

**Feature**: tranche `mobile` de EXP-02C (Linear **PLANT-51**, parent **PLANT-50**). Ordre imposé : **attente API + SDK régénéré → data/domaine (`includeAuthor=true`, `authorName`/`isOfficial`) → cache Room 2→3 + test de migration → carte (`QuizCard`, ligne auteur, badge) + i18n → gates → validation V1..V9 → flow-back**. C'est l'ordre du plan §Ordre d'exécution (1..6) ; aucun écart admis sans flow-back.

**Tests**: inclus (constitution : `commonTest` ; gates `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`).

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (T200–T224) vivent dans `api/specs/EXP-02C-rechercher-quiz-par-auteur/tasks.md`. Les préoccupations miroir (SDK 0.4.0, flow-backs 001/002/003, retour Figma) sont signalées `[miroir api T200–T224]`.

**Numérotation** : bloc EXP-02C — dernier bloc utilisé **EXP-02B T160–T196** (api T160–T178, mobile T180–T196) ; **T197–T199 et T225–T229 sont libres**. Cette tranche occupe **T230–T242** côté `mobile` et **T200–T224** côté `api`.

**Dépendances externes** : le SDK **0.4.0 régénéré** (api **T223**) est servi par l'`includeBuild("../api/sdk")` existant pour le développement ; la **validation finale** exige le tag **`sdk-v0.4.0`** (hors tâches api, go explicite de l'utilisateur — décision M1-b d'EXP-02B, réaffirmée M10 ici). Un `includeBuild` sans tag **ne vaut pas** validation (FR-004).

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (recherche par nom d'auteur, aucune UI), US2 (ligne auteur), US3 (badge « Officiel »), US4 (SDK/domaine/cache)
- **Chemins** : relatifs à `mobile/` (`shared/src/commonMain/…`, `shared/src/commonTest/…`)

---

## Phase 0: Setup + attente API/SDK (bloquant)

**Goal** : branche, baseline verte, et certitude que la surface SDK 0.4.0 (`includeAuthor`, `authorName`) est réellement celle que le build résout.

- [x] T230 [mobile] Préalable de tranche : créer `feat/exp-02c-rechercher-quiz-par-auteur` depuis `main` **sans toucher** `shared/build.gradle.kts` (fichier utilisateur, jamais indexé — `git add` par chemins explicites, jamais `git add -A`) ; committer `specs/004-rechercher-quiz-par-auteur/` ; baseline **`./gradlew :shared:testAndroidHostTest`** ; vérifier que l'API EXP-02C locale est disponible (branche api mergée ou buildée : `mvn -DskipTests install`, serveur, `mvn -N liquibase:update`, seeders pool d'auteurs) et que **api T223** a régénéré le SDK. Consigner l'état des gates et la présence/absence du tag `sdk-v0.4.0`. Gate : baseline **SUCCESS, 0 échec** (hors échec environnemental pré-existant `SharedCommonTest.gbifOccurrenceTest` sur iOS, documenté en EXP-02B). *(plan §Ordre 1, §Constraints ; constitution « Cache et persistance »/« Tests et gates »)*
- [x] T231 [US4] [mobile] **Bump SDK** : `gradle/libs.versions.toml` — `plantaludum-apiSdk = "0.4.0"` (cosmétique tant que l'`includeBuild` substitue, dette M1 inchangée) ; **preuve de résolution** : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` ⇒ `0.4.0 -> project :sdk (by composite build)`. Aucun autre changement de catalogue. Gate : la commande affiche 0.4.0 **et** la surface compile (`includeAuthor`, `authorName` présents dans `QuizDtoOut`/`searchQuizzes`/`getFeed`). *(plan §A.1 ; FR-004 ; US4 #1 ; SC-005)*

**Checkpoint** : build mobile branché sur la surface 0.4.0 ; aucun fichier utilisateur indexé.

---

## Phase 1: A — data et domaine (US4, priorité P2 mais bloquant US2/US3)

**Goal** : le nom d'auteur et l'origine officielle traversent le SDK, le mappeur et les data sources, sans aucune valeur inventée.

- [x] T232 [US4] [mobile] **Domaine + mappeur** : `features/explore/domain/Quiz.kt` — `authorName: String? = null`, `isOfficial: Boolean = false` (défauts ⇒ tous les constructeurs de tests existants compilent sans changement) ; `features/explore/data/mappers/QuizMapper.kt` — `toQuiz` : `authorName = authorName?.takeIf { it.isNotBlank() }` (un nom blanc **n'est pas** un nom), `isOfficial = (type == QuizDtoOut.Type.EDITORIAL)` ; **le domaine n'importe pas l'enum du SDK** ; tout type inconnu/`SYSTEM_GENERATED` ⇒ `false`. Tests : `QuizMapperTest` (nouveau — `authorName` transporté, blanc ⇒ null, absent ⇒ null ; `EDITORIAL ⇒ true` ; `USER_REGISTERED`/`SYSTEM_GENERATED`/`UNKNOWN_DEFAULT_OPEN_API ⇒ false`) et cas ajouté à `QuizEnumToleranceTest` (un `QuizDtoOut` `EDITORIAL` + `authorName = null` se désérialise et mappe `isOfficial = true`). Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizMapperTest" --tests "*QuizEnumToleranceTest"`. *(plan §A.3-5, §F ; FR-004 ; US4 #2 ; SC-004 ; M1)*
- [x] T233 [US4] [mobile] **Data sources — `includeAuthor=true`** : `features/explore/data/network/PlantaludumQuizRemoteDataSource.kt` (`getFeed`, ajout `includeAuthor = true` après `includeTaxon`/`includeTaxonPreview`) et `features/explore/data/network/QuizSearchRemoteDataSource.kt` (`searchQuizzes`, idem) ; **aucune autre modification de requête** (`RELEVANCE ⇒ sort = null` d'EXP-02B inchangé ; aucune route ad hoc). Tests : assertions **ajoutées** à `FeedRemoteDataSourceTest` et `QuizSearchRemoteDataSourceTest` (la chaîne de requête contient `includeAuthor=true`), **assertions existantes inchangées**. Gate : `./gradlew :shared:testAndroidHostTest --tests "*FeedRemoteDataSourceTest" --tests "*QuizSearchRemoteDataSourceTest"`. *(plan §A.2, §F ; FR-004 ; US4 #1 ; SC-004)*

**Checkpoint** : la carte peut disposer d'un nom et d'une origine ; la recherche envoie `includeAuthor=true` sans changer de flux (FR-001).

---

## Phase 2: B — cache Room 2 → 3 (US4, priorité P2)

**Goal** : le repli hors ligne du feed affiche la ligne auteur **et** le badge, via une migration additive qui ne perd aucune entrée.

- [x] T234 [US4] [mobile] **Cache v3** : `core/database/quiz/QuizEntity.kt` — `authorName: String? = null`, `isOfficial: Boolean = false` ; `features/explore/data/local/QuizCacheMapper.kt` — `QuizWithTaxons.toQuiz` **et** `List<Quiz>.toCache` transportent les 2 champs (`isFavorite` et préservation au rafraîchissement inchangés) ; `core/database/DatabaseMigrations.kt` — `MIGRATION_2_3` additive (`ALTER TABLE quiz ADD COLUMN authorName TEXT;` puis `ALTER TABLE quiz ADD COLUMN isOfficial INTEGER NOT NULL DEFAULT 0;`) ; `core/database/PlantaludumDatabase.kt` — `version = 3` et `.addMigrations(MIGRATION_1_2, MIGRATION_2_3)` (chaîne 1→3 couverte) ; schéma `shared/schemas/org.plantaludum.mobileapp.core.database.PlantaludumDatabase/3.json` généré (KSP) et **relu en diff** (seules les 2 colonnes de `quiz`). Tests `QuizCacheTest` : cas **ajoutés** (aller-retour `authorName`/`isOfficial` ; entrée antérieure ⇒ `authorName = null`, `isOfficial = false`), assertions existantes inchangées. Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizCacheTest"`. *(plan §B, §F ; FR-005 ; US4 #3 ; SC-003 ; M2)*
- [x] T235 [US4] [mobile] **Test de migration 2 → 3** : `shared/src/commonTest/…/RoomMigration2To3Test.kt` — `BundledSQLiteDriver` en mémoire, créer le schéma **v2** (DDL de `2.json` : `quiz`, `taxon`, `quiz_taxon_cross_ref`), insérer une ligne de quiz, appliquer `MIGRATION_2_3` via `migrate(connection)`, vérifier `PRAGMA table_info(quiz)` (colonnes `authorName`/`isOfficial`, `notnull`, défaut 0) **et** la survie de la ligne (valeurs par défaut). Si le driver bundled ne fonctionne pas en `commonTest` iOS, le consigner comme écart (M8) et garder la preuve V6 sur appareil. Gate : `./gradlew :shared:testAndroidHostTest --tests "*RoomMigration2To3Test"`. *(plan §B, §F ; FR-005 ; SC-003 ; M8)*

**Checkpoint** : cache enrichi et migration prouvée ; une entrée v2 reste lisible (dégradation douce : ligne et badge absents jusqu'au rafraîchissement).

---

## Phase 3: C + D — carte, ligne auteur, badge « Officiel », i18n (US2/US3, priorité P1) 🎯

**Goal** : la rangée de métadonnées de la carte partagée porte **un seul** élément de plus, mutuellement exclusif — ligne auteur (communautaire nommé) **ou** badge icône (officiel) —, accessible et localisé sur 3 dossiers.

- [x] T236 [US2/US3] [mobile] **Règle d'affichage pure** : `features/explore/presentation/feed/components/QuizCardTrailing.kt` (nouveau) — `sealed interface QuizCardTrailing { data object Official; data class Author(val name: String); data object None }` + `Quiz.toCardTrailing()` : `Official` si `isOfficial` (**prime sur tout nom**, M4), sinon `Author(name)` si `authorName != null`, sinon `None` ; exclusion mutuelle **garantie par le type**. Test `QuizCardTrailingTest` (nouveau) : `Official` prime même avec un nom ; `Author` seulement si non officiel et nom non vide ; `None` sinon. Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizCardTrailingTest"`. *(plan §C, §F ; FR-002/FR-003 ; US2 #1/#2, US3 #1..#4 ; SC-002)*
- [x] T237 [US2/US3] [mobile] **`QuizCard` + `OfficialBadge`** : `features/explore/presentation/feed/components/OfficialBadge.kt` (nouveau) — `Icon(Lucide.BadgeCheck, contentDescription = stringResource(Res.string.feed_quiz_official), size = 14.dp)` seule, **sans pastille ni texte**, teinte arrêtée contre le thème (départ `onSurfaceVariant`), **contraste non textuel ≥ 3:1 clair/sombre**, non interactive ; `QuizCard.kt` — header : `Row` parente `Arrangement.spacedBy(12.dp)` + `CenterVertically` enveloppant le groupe « plantes » (priorité, sans `weight`) et le groupe trailing (`Modifier.weight(1f, fill = false)`) ; **ligne auteur** = `Icon(Lucide.CircleUserRound, contentDescription = null, 14.dp, onSurfaceVariant)` + 4 dp + `Text(name, bodySmall, onSurfaceVariant, maxLines = 1, TextOverflow.Ellipsis)`, groupe enveloppé de `clearAndSetSemantics { contentDescription = stringResource(feed_cd_author, name) }` (icône décorative, pas de double annonce) ; badge rendu via `when (quiz.toCardTrailing())` ; **seule la rangée de métadonnées change** (nom, compteur de plantes, image, attribution, hauteur intacts — FR-008) ; `QuizCardPreview` étendu à **3 variantes** (communautaire nommé, officiel, sans nom). Gate : compilation + `./gradlew :androidApp:assembleDebug` (voir T240) ; revue visuelle des 3 previews. *(plan §C, §F ; FR-002/FR-003/FR-006/FR-007 ; US2 #1..#5, US3 #1..#7 ; SC-002 ; M4/M5/M6/M9)*
- [x] T238 [US2/US3] [mobile] **i18n — 3 dossiers** : `shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml` — `feed_cd_author` = `Author: %1$s` / `Auteur : %1$s` (accessibilité de la ligne auteur) et `feed_quiz_official` = `Official` / `Officiel` (**accessibilité seule, jamais affichée**). Aucune autre chaîne ; `search_placeholder` reste générique. Contrôle de **parité des clés** entre les 3 dossiers (script ou test de contrôle) en gate. Gate : 3 fichiers portent les 2 clés, aucune clé orpheline. *(plan §D ; FR-003/FR-006 ; SC-005 ; constitution « Ressources et i18n »)*

**Checkpoint** : Explorer et Rechercher montrent la ligne auteur ou le badge officiel, jamais les deux ; TalkBack annonce « Auteur : X » / « Officiel » une seule fois ; l'APK s'assemble.

---

## Phase 4: Gates (constitution)

- [x] T239 [mobile] **GATE TESTS — domaine/data/cache/carte** : `./gradlew :shared:testAndroidHostTest` **et** `./gradlew :shared:iosSimulatorArm64Test` sur l'arbre des T231–T238, tâche à part entière. Attendu : **SUCCESS, 0 échec** (hors échec environnemental pré-existant GBIF iOS) ; `QuizMapperTest`, `QuizCardTrailingTest`, `QuizCacheTest` étendu et `RoomMigration2To3Test` ajoutés, `QuizEnumToleranceTest` étendu par un cas, **sans modification d'assertion** des tests EXP-01/02A/02B. Échec ⇒ pas de passage à T240. *(plan §Gates ; FR-009 ; SC-004)*
- [x] T240 [mobile] **GATE BUILD + preuves de périmètre** : `./gradlew :androidApp:assembleDebug` (troisième gate de la constitution, **exécutée ici pour la clôture**) puis re-exécution des deux gates de test de T239 sur l'arbre final. Preuves jointes : (1) `git diff --stat` de la tranche — `QuizCard.kt` modifié **uniquement** sur la rangée de métadonnées (FR-008) ; (2) `git status` — `shared/build.gradle.kts` toujours modifié par l'utilisateur et **jamais indexé**, aucun fichier hors périmètre ; (3) **`3.json` committé** et son diff limité aux 2 colonnes. Attendu : **`assembleDebug` SUCCESS + 2 × tests SUCCESS**, `FeedViewModelTest`/`SearchViewModelTest`/`SearchViewModelFilterTest`/`SearchRepositoryNoCacheTest` verts **sans modification d'assertion**. *(plan §Gates ; FR-008/FR-009 ; SC-004 ; constitution « Tests et gates »)*

**Checkpoint** : gates vertes et périmètre prouvé par le diff.

---

## Phase 5: Validation sur appareil V1..V9 (SC-001/002/003/006)

- [x] T241 [US1..US4] [mobile] **Validation sur appareil/émulateur** — prérequis : API EXP-02C locale migrée + seedée (`./seed up --type prod` ; `./seed replay quiz:demo-quizzes` puis `./seed up --type dev`), **SDK au tag `sdk-v0.4.0`** consommé via l'`includeBuild` existant (M1-b ; en attendant le tag, valider sur `includeBuild` local et **revalider V1, V2, V7** au tag — non suffisant pour clore, M10). Scénarios : **V1** Explorer — cartes communautaires = ligne auteur, officielles = badge sans nom, aucune autre différence (hauteur, nom, images) ; **V2** Rechercher `username` d'un auteur du pool ⇒ ses quiz ; `elo`/`élodie` ⇒ « élodie » ; `jane` ⇒ `jane.doe` ; « pres fleur » inchangé ; **V3** « plantaludum » ⇒ aucun quiz officiel par auteur (sauf titre) ; **V4** carte sans nom (auteur absent du miroir) ⇒ aucune ligne, compteur seul ; **V5** nom long ⇒ ellipse, compteur intact, rotation + taille de police maximale ; **V6** migration — installer la v2 avec cache, mettre à jour v3 ⇒ aucune erreur, cartes sans ligne/badge puis enrichies au rafraîchissement, hors ligne après rafraîchissement ⇒ ligne **et** badge servis du cache ; **V7** thèmes clair/sombre — `BadgeCheck` seule identifiable à 14 dp, teinte retenue, **contraste ≥ 3:1**, **validation visuelle par l'utilisateur** de l'interprétation « icône seule, sans pastille, sans texte », ligne auteur comparée à la maquette `97:3036` ; **V8** TalkBack — « Auteur : X » une seule fois, icône officielle annoncée « Officiel » une seule fois, aucun focus supplémentaire ; **V9** filtres EXP-02B combinés au terme d'auteur, hors ligne filtré inchangé. Attendu : **V1..V9 verts** sur appareil, écarts consignés (T242) — c'est la **preuve de validation** de la tranche. *(plan §Validation, §Ordre 5 ; FR-001/FR-002/FR-003/FR-005 ; SC-001/SC-002/SC-003/SC-006)*

**Checkpoint** : les 6 SC sont démontrés sur appareil ; V7 est validé par l'utilisateur.

---

## Phase 6: Flow-back (clôture obligatoire, M-3)

- [x] T242 [US1..US4] [mobile] **Flow-back documentaire et retour Figma** : (1) `specs/003-filtrer-trier-quiz/` — **FR-016 supersédée pour la ligne auteur ET le badge « Officiel »** (les autres invariances restent : pas de compteur de popularité, pas d'autre pastille d'origine), note en section Révisions + `checklists/requirements.md` là où FR-016 est citée comme couverte ; (2) `specs/002-rechercher-quiz/` — la recherche matche aussi le `username` d'auteur (élargit « titre seul »), segment « Personnes » toujours réservé ; (3) `specs/001-parcourir-quiz-disponibles/` — carte enrichie (ligne auteur / badge), cache v3 (`authorName`, `isOfficial`) ; (4) **Figma** — compléter la variante `Style=Full` (`97:3036`) avec l'icône `badge-check` (badge absent de la maquette, décision gate 2) après validation V7 ; (5) consigner dans `specs/004-…/` les résultats V1..V9 et les écarts. Gate : relecture croisée spec ↔ plan ↔ specs amont, **aucune contradiction résiduelle** ; `/speckit.analyze` relancé. *(plan §Flow-back ; constitution IV ; M-3 ; `[miroir api T224]`)*

**Checkpoint final** : specs amont alignées, Figma à jour, plus aucune lecture croisée contradictoire.

---

## Dependencies & Execution Order

- **T230** d'abord (branche + baseline + attente SDK). **T231** après **api T223** (SDK régénéré) — sans lui, `includeAuthor`/`authorName` n'existent pas.
- **T232** ∥ **T233** (fichiers distincts : domaine/mappeur vs data sources) ; T233 dépend fonctionnellement de la surface 0.4.0 (T231).
- **T234** après T232 (`isOfficial`/`authorName` dans le domaine) ; **T235** après T234 (`MIGRATION_2_3` + `2.json`).
- **T236** après T232 (`isOfficial`/`authorName`) ; **T237** après T236 (règle pure) et T238 (clés `feed_cd_author`/`feed_quiz_official` référencées par le code — écrire les chaînes d'abord ou compiler après T238) ; T236 ∥ T238.
- **T239** après T232–T238 (tâche de gate, arbre complet) ; **T240** après T239 ; **T241** après T240 et après le **tag `sdk-v0.4.0`** (hors tâches api) ; **T242** après T241.
- **Miroir api** : T231 ↔ api T223 (régénération) ; T241 ↔ api §Publication (tag, go utilisateur) ; T242 ↔ api T224 (flow-backs symétriques).

## Implementation Strategy

- **MVP First** : T231–T233 + T236/T237 livrent la ligne auteur et le badge sur le feed en ligne ; le cache enrichi (T234/T235) est la seconde moitié du critère hors ligne.
- **Incremental Delivery** : chaque phase laisse sa gate verte ; aucune nouvelle route HTTP, aucun nouveau ViewModel/écran, aucun contrôle interactif ; `FeedScreen`/`SearchScreen` non touchés (ils appellent déjà `QuizCard(quiz)`).
- **Non-régression sans modification d'assertion** : seules les **constructions** et **assertions ajoutées** sont permises (valeurs par défaut de `Quiz` ⇒ aucune adaptation attendue).
- **Interdits** : `git add -A`, indexer `shared/build.gradle.kts`, bumper le SDK hors 0.4.0, introduire un badge « Communautaire »/compteur de popularité, dupliquer une route HTTP.
- Push **sans merge** ; merge et publication = décision utilisateur.

## Notes

- **Aucune tâche pour le flux de recherche** (FR-001) : la sémantique change côté serveur ; le mobile n'ajoute ni champ ni écran — seuls le data source (`includeAuthor`) et, indirectement, `QuizCard` sont touchés.
- **Badge = icône seule** (gate 2) : `feed_quiz_official` n'est **jamais affichée**, uniquement annoncée ; la pastille et le texte visible sont explicitement exclus (M3).
- **Cache = consultation** : aucun renommage n'est compensé hors ligne (M7) ; une entrée antérieure à la feature n'affiche ni ligne ni badge, sans erreur ni re-téléchargement forcé.
- **Preuves visuelles** (ellipse, contraste, TalkBack) : V5/V7/V8 sont les **seules** preuves (pas d'infra de test Compose) — assumé au plan §F et checklist §6.
- **3 flow-backs mobiles obligatoires** (T242) : 003, 002, 001 + retour Figma — sans quoi les specs se contredisent en lecture croisée (M-3).
- `implement` ne démarre qu'après `/speckit.analyze` sans divergence critique/élevée.


---

## Implémentation (branche `feat/exp-02c-rechercher-quiz-par-auteur`, 2026-12-08, non poussée)

### Commits

| Sha | Message | Tâches |
|---|---|---|
| `b3a7ab5` | `docs(exp-02c): add author search and author line specs` | T230 |
| `01237bd` | `build(deps): bump plantaludum api sdk to 0.4.0` | T231 |
| `ab51922` | `feat(explore): carry author name and official origin through the quiz model and cache` | T232–T235 |
| `51bcc53` | `feat(explore): show the author line and the official badge on quiz cards` | T236–T238 |
| (ce commit) | `docs(exp-02c): record the implementation, quickstart and flow-back` | T239–T242 (docs) |

### Gates (commandes et chiffres réels)

| Commande | Résultat |
|---|---|
| `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` | `org.plantaludum:plantaludum-api-kotlin-sdk:0.4.0 -> project :sdk` (SDK régénéré, api `47564e3`) |
| `./gradlew :shared:testAndroidHostTest` | **108 tests, 0 échec** (98 → 108 : `QuizMapperTest` 3, `QuizCardTrailingTest` 3, `QuizCacheTest` +3, `QuizEnumToleranceTest` +1 ; assertions ajoutées à `FeedRemoteDataSourceTest`/`QuizSearchRemoteDataSourceTest`) |
| `./gradlew :shared:iosSimulatorArm64Test` | **109 tests**, dont `RoomMigration2To3Test` vert ; **1 échec pré-existant** `SharedCommonTest.gbifOccurrenceTest` (`DarwinHttpRequestException` NSURLError -1202, certificat `api.gbif.org` — identique à EXP-02B, hors périmètre) |
| `./gradlew :androidApp:assembleDebug --rerun-tasks` | **SUCCESS** |
| Parité i18n | 63 clés dans `values`, `values-en`, `values-fr` ; diff des noms de clés vide |
| `3.json` | diff vs `2.json` limité à `quiz` (+`authorName TEXT`, +`isOfficial INTEGER NOT NULL`) et au hash d'identité |
| FR-008 (diff de tranche) | `QuizCard.kt` : hunks uniquement dans les imports, `QuizHeader` (rangée de métadonnées) et les previews ; aucun `*Screen`, `*ViewModel` ni `build.gradle.kts` modifié |

Non-régression : `FeedViewModelTest` 6, `SearchViewModelTest` 19, `SearchViewModelFilterTest` 9, `SearchRepositoryNoCacheTest` verts **sans modification d'assertion** ; seule adaptation neutre : signature de `FakeQuizDao.upsertQuizKeepingFavorite` (2 paramètres ajoutés).

### Écarts au plan

- **`RoomMigration2To3Test` dans `iosTest`** (pas `commonTest`) : sur l'hôte Android (JVM), le driver bundled charge sa variante Android et échoue (`UnsatisfiedLinkError: no sqliteJni`) — risque M8 du plan avéré. Sur iOS, le vrai SQLite bundled exécute `MIGRATION_2_3` : vert. Côté Android, la preuve reste V6 sur appareil.
- **`QuizDao.kt` modifié** (absent de la liste du plan) : l'upsert colonne par colonne aurait sinon ignoré `authorName`/`isOfficial`.
- Le badge utilise la teinte `onSurfaceVariant` (point de départ du plan) ; le contraste ≥ 3:1 reste à **valider visuellement (V7)**.

### Validation sur appareil (T241) — validée par l'utilisateur le 2026-12-08

V1..V9 validées par l'utilisateur le 2026-12-08 : code relu, interfaces mobiles testées, synchronisation testée. Validation faite sur le SDK 0.4.0 servi par l'`includeBuild` local ; la publication de `sdk-v0.4.0` est différée par décision de la gate 3 (pré-prod et déploiement de l'application à venir). Branches fusionnées et poussées sur `main` (mobile `26525ac`, api `5a053bf`).

### Retour Figma (T242) — À FAIRE, non touché

Variante « Quiz Card » `Style=Full` (`97:3036`), rangée de métadonnées `790:6246` : ajouter une variante/état **Officiel** où, après « leaf + N plantes » (même espacement que le groupe auteur, x≈84), figure l'icône Lucide **`badge-check`** seule, 14 dp, teinte `on-surface-variant`, sans texte ni pastille (annotation accessibilité : « Officiel »). Aligner aussi l'icône `circle-user-round` du groupe auteur sur **14 dp** (12 dp en maquette, M5).

### Retours de la review gate 3 (2026-12-08) — appliqués

- **Commentaires de code sans référence de feature** : 28 corrections dans 20 fichiers (KDoc et commentaires réécrits en « pourquoi », références `EXP-02C`/`Q4=A`/`gate 2`/`V7`/`plan M8` et tirets cadratins retirés, commentaires `// EXP-02C` et séparateurs de section supprimés, commentaire XML des chaînes réduit au seul fait utile : `feed_quiz_official` n'est jamais affichée). Commit `bc87987`, aucun changement de code. Gates rejouées (`--rerun-tasks`) : `:shared:testAndroidHostTest` **108/108**, `:shared:iosSimulatorArm64Test` **109** (108 passés, seul échec préexistant `gbifOccurrenceTest`, certificat GBIF), `:androidApp:assembleDebug` **BUILD SUCCESSFUL**.
- **`.env` côté API** : le quickstart §Prérequis remplace l'export de variables par `api/.env` (`cp -n .env.example .env`, `SERVER_PORT=8081`, secret optionnel) ; voir api `tasks.md` (commit api `b6a9eea`).
