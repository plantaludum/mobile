# Tasks: EXP-05 — Quiz favoris (mobile) : cœur sur les cartes, écran « Quiz favoris », store durable

**Input**: Design documents from `specs/005-quiz-favoris/`

**Prerequisites**: `spec.md` (Approved, amendé post-checklist 2026-12-09 : US-T session hors ligne), `plan.md` (approuvé gate 2 du 2026-12-09, amendé post-checklist 2026-12-09), `checklists/requirements.md`

**Feature**: tranche `mobile` de EXP-05 (Linear **PLANT-18** + **PLANT-53**) — un cœur sur chaque `QuizCard`, un store favori **durable** (deux tables Room hors purge, migration 3 → 4), une file d'envoi qui sert le toggle en ligne, le hors ligne et le merge au login, un écran « Quiz favoris » poussé depuis un raccourci d'Explorer, et la **session hors ligne** (FR-014, story technique interne US-T) livrée **en premier**.

**Tests**: inclus (constitution : tests par couche ; gates `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug`). `commonTest` pour tout le code commun ; `iosTest` pour ce qui exige le SQLite natif (migration, store réel).

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (T250–T268) vivent dans `api/specs/EXP-05-quiz-favoris/tasks.md`.

**Numérotation**: bloc EXP-05. Dernier ID utilisé côté mobile : **T242** (spec 004) ; cette tranche occupe **T280–T305**, l'api **T250–T268**. Aucun ID réutilisé.

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (cœur persistant), US2 (parcourir les favoris), US3 (raccourci Explorer), US4 (store durable + réconciliation), US-T (session hors ligne, story technique interne)
- **Chemins**: relatifs à `mobile/` (`shared/src/commonMain/…`, `commonTest`, `iosTest`)

## Couverture FR → tâches

| FR / SC | Tâches |
|---|---|
| FR-001 (store durable, 2 tables hors purge) | T284, T285, T286, T287 |
| FR-002 (cœur sur carte, toggle optimiste, annonce) | T292, T293, T294, T295 |
| FR-003 (serveur + file, 409/404 tolérés) | T287, T288, T289, T291 |
| FR-004 (écran, connecté/anonyme, états) | T296, T297, T299, T300 |
| FR-005 (raccourci Explorer) | T298 |
| FR-006 (merge au login, serveur fait foi, C-M3/C-M4) | T288, T291, T300 |
| FR-007 (hydratation `GET /quiz-likes` 1×/session) | T288, T291 |
| FR-008 (SDK 0.5.0 après tag) | T296 |
| FR-009 (Room 3 → 4, `4.json`, test) | T285, T286 |
| FR-010 (i18n 3 dossiers) | T295 |
| FR-011 (gates + tests par couche) | T286, T291, T295, T300, T301 |
| FR-012 (invariance Explorer/Rechercher/cartes) | T293, T294, T301 |
| FR-013 (purge du jeton en cache au changement de compte) | T290, T291 |
| FR-014 / US-T / SC-007 (session hors ligne) | T281, T282, T283 |
| SC-001..SC-007 | T283, T286, T291, T295, T300, T301, T303 |

---

## Phase 1: Setup

- [x] T280 [mobile] **Préalable de tranche** : créer la branche `feat/exp-05-quiz-favoris` depuis `main` (`018cd41`, arbre propre — `git status` ne montre que `specs/005-quiz-favoris/` non suivi), committer `specs/005-quiz-favoris/` **par chemins explicites** ; établir la baseline `./gradlew :shared:testAndroidHostTest` et `./gradlew :shared:iosSimulatorArm64Test` (consigner l'échec **pré-existant** `SharedCommonTest.gbifOccurrenceTest` s'il se reproduit — certificat GBIF, hors périmètre) ; vérifier que `includeBuild("../api/sdk")` est actif (`./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath`) et que l'artefact `icons-lucide` 1.1.0 expose `Heart` mais **aucune icône cœur plein** (`HeartFilled` est à dessiner, T292). **Ne toucher à aucun fichier source** en phase de setup.

**Checkpoint** : baseline verte (ou échec GBIF pré-existant identifié), SDK composite actif, branche prête.

---

## Phase 2: §H — Session hors ligne (US-T, FR-014, SC-007) — **EN PREMIER** 🎯

**Goal** : une session dont les jetons sont en cache **reste utilisable hors ligne** ; seul un **refus explicite** du point de refresh (400/401) déconnecte. Indépendant des favoris, livré en premier pour que V6/V7 aient un sens ; périmètre strictement `core/auth/service` + `core/auth/model` (ni `AuthModule`, ni UI, ni `App.kt`).

- [x] T281 [US-T] [mobile] **Classer l'échec du refresh** : `core/auth/model/AuthException.kt` — nouveau sous-type **`Rejected`** (sous-type de `Failed` ou frère ; corriger le `when` exhaustif éventuel à la compilation — `WelcomeViewModel` a un `else`, donc rien ne casse) ; `core/auth/service/AuthService.kt` — `refresh` lève `Rejected` quand le point de refresh répond **400 ou 401** (`invalid_grant`), garde `Failed` pour les autres statuts non 2xx (429, 5xx) et **laisse inchangées** les exceptions réseau/délai. KDoc mise à jour (« only an explicit rejection ends the session »). *(plan §H.1 ; FR-014)*

- [x] T282 [US-T] [mobile] **Résultat de refresh typé** : `core/auth/service/SessionRepository.kt` — résultat privé `Refreshed(tokens)` · `Rejected` · `Unreachable` ; `CancellationException` **toujours relancée** ; `Rejected` ⇒ comportement actuel (`authService.logout()`, `Unauthenticated`) ; tout autre échec ⇒ `Unreachable` : **aucune écriture** dans le magasin de jetons, **aucun changement d'état**. `resolve(tokens)` : frais ⇒ `Authenticated` ; expiré ⇒ refresh ; `Unreachable` ⇒ **`Authenticated(tokens)` avec le jeton expiré** (le profil vient du jeton d'identité, valable) ; `Rejected` ⇒ `Unauthenticated`. `validAccessToken()` : frais ⇒ renvoyé ; expiré ⇒ refresh ; `Unreachable` ⇒ **`null` sans changer l'état** (jamais de jeton expiré donné à Ktor). **Frein de 30 s** après un `Unreachable` (horloge injectable, paramètre par défaut ⇒ `AuthModule` inchangé). Aucune minuterie ni observateur de connectivité (recontrôle au prochain appel API). *(plan §H.2..§H.6 ; FR-014 ; SC-007)*

- [x] T283 [US-T] [mobile] **Tests de session** (`commonTest`, nouveaux dossiers `core/auth/service/`) : `AuthServiceRefreshTest` (vrai `AuthService` + `MockEngine` + faux `TokenStore`) — 200 ⇒ jetons sauvegardés ; **400/401 ⇒ `Rejected`** ; 429/500 ⇒ `Failed` ; panne réseau propagée. `SessionRepositoryTest` (vrai `AuthService` + `MockEngine`, faux stockage de jetons, faux `CacheMaintenanceDao`, `TestScope`) — **relance hors ligne jeton expiré ⇒ `Authenticated`, jetons conservés, profil lu** (US-T #1) ; 400/401 ⇒ `Unauthenticated`, jetons effacés ; 503/429/délai ⇒ session conservée ; `validAccessToken()` hors ligne ⇒ `null`, état inchangé ; frein de 30 s ; retour en ligne ⇒ jeton rafraîchi **sans reconnexion** (US-T #2) ; jeton frais ⇒ aucun appel réseau ; annulation propagée ; **logout volontaire et purge du cache inchangés**. Gate : `./gradlew :shared:testAndroidHostTest --tests "*SessionRepositoryTest" --tests "*AuthServiceRefreshTest"` ; **commit `fix(auth): keep the session when the token refresh cannot reach the server`** (premier commit de code de la tranche). *(plan §G/§H.7 ; FR-011/FR-014 ; SC-007 ; V7/V7bis/V12)*

**Checkpoint** : relance en mode avion avec jeton expiré ⇒ toujours connecté, jetons conservés ; refus réel ⇒ déconnexion comme avant ; login/register/logout inchangés.

---

## Phase 3: A — Store favori durable (US1/US4, FR-001/FR-009)

**Goal** : deux tables Room **hors** `CacheMaintenanceDao` qui survivent à la purge et au logout, migration **3 → 4 additive**, schéma `4.json` exporté, test de migration `iosTest`.

- [x] T284 [US1] [mobile] **Entités et DAO** : `shared/src/commonMain/kotlin/org/plantaludum/mobileapp/core/database/favorite/` (NOUVEAU) —
  - `FavoriteQuizEntity` : `quizId` TEXT PK ; `likedAt` TEXT NOT NULL (ISO-8601) ; `ownerSubject` TEXT NULL (null = anonyme) ; instantané : `name` TEXT NULL (null = pas d'instantané), `createdAt` TEXT NULL, `authorName` TEXT NULL, `isOfficial` INTEGER NOT NULL, `speciesJson` TEXT NULL (`taxonId`, noms, `imageUrl`, `attributionText`, `licenseType`).
  - `FavoritePendingOpEntity` : `quizId` TEXT PK (⇒ dernière action par quiz), `subject` TEXT NOT NULL, `liked` INTEGER NOT NULL (état voulu), `queuedAt` INTEGER NOT NULL (ordre FIFO).
  - `FavoriteDao` : requêtes primitives + méthodes **`@Transaction` à corps Kotlin** (précédent `QuizDao.replaceFeed`, testable avec un faux DAO) : `toggle`, `reconcile`, `rememberSnapshots`, `absorbServerPage` ; flux `observeFavoriteIds()` et `observeFavorites()` (`likedAt DESC, quizId ASC`). **Aucune clé étrangère** vers `quiz`/`taxon` ; `CacheMaintenanceDao` **non modifié** ; `quiz.isFavorite` **inerte** (C-M1 : jamais lu ni écrit).
  - **Frontière de couches** : `core/database` **ne dépend pas** du domaine `Quiz`. Les méthodes transactionnelles du DAO prennent les **colonnes de l'instantané** (noms, `speciesJson` déjà sérialisé…), et `FavoriteSnapshotMapper` vit côté features (`features/favorites/data/local/FavoriteSnapshotMapper.kt`, T287) : `Quiz` ⇄ instantané JSON, autonome (le logout vide aussi `taxon`). *(plan §A ; FR-001 ; C-M1/C-M2)*

- [x] T285 [US1] [mobile] **Base v4 + migration** : `core/database/PlantaludumDatabase.kt` — `entities += FavoriteQuizEntity, FavoritePendingOpEntity`, `version = 4`, `abstract fun favoriteDao()` ; `core/database/DatabaseMigrations.kt` — `MIGRATION_3_4` (deux `CREATE TABLE`, **DDL recopiée de `4.json`**, aucune donnée déplacée) ajoutée à `addMigrations` ; `core/database/di/DatabaseModule.kt` — `single { get<PlantaludumDatabase>().favoriteDao() }` ; **exporter `shared/schemas/…/4.json`** (build schemas) et le committer. `quiz.isFavorite` reste à `false` pour toutes les lignes existantes (migration triviale, à consigner). *(plan §A ; FR-001/FR-009 ; US4 #5 ; SC-004)*

- [x] T286 [US1] [mobile] **Tests `iosTest`** (modèle `RoomMigration2To3Test`, SQL brut sur `BundledSQLiteDriver`, **sans nouvelle dépendance**) : `RoomMigration3To4Test` — colonnes des deux tables, **lignes `quiz` intactes** (données existantes préservées) ; `FavoriteStoreTest` (vraie base) — insert/lecture/suppression, ordre `likedAt DESC, quizId ASC`, coalescence par `quizId`, **survie à `clearCache()`** (la purge du cache ne touche pas les favoris). Gate : `./gradlew :shared:iosSimulatorArm64Test --tests "*RoomMigration3To4Test" --tests "*FavoriteStoreTest"` ; **commit `feat(database): add a durable favorite quiz store`**. *(plan §A/§G ; FR-001/FR-009/FR-011 ; SC-004 ; V1)*

**Checkpoint** : migration additive vérifiée, `4.json` généré et revu, favoris survivants à la purge et au logout, aucune régression du cache feed.

---

## Phase 4: B + C — Toggle, file, merge au login, hydratation, FR-013 (US1/US4) 🎯

**Goal** : une seule source de vérité locale par quiz, un toggle **optimiste** qui n'attend jamais le réseau, une file FIFO « dernière action par quiz », une hydratation `GET /quiz-likes` **une fois par session**, un merge « serveur fait foi », et la purge du jeton Ktor au changement de compte.

- [x] T287 [US1] [mobile] **Port + mapper + repository** : `features/favorites/domain/FavoriteRepository.kt` (NOUVEAU) — `favoriteIds: Flow<Set<String>>`, `observeFavoriteQuizzes(): Flow<List<Quiz>>` (instantanés connus seulement), `suspend toggle(quiz: Quiz)`, `suspend sync()`, `suspend rememberSnapshots(quizzes: List<Quiz>)`, `suspend likedPage(page, size): Result<QuizPage, DataError.Remote>`. `features/favorites/data/local/FavoriteSnapshotMapper.kt` (NOUVEAU) — `Quiz` ⇄ colonnes/JSON d'instantané (`speciesJson` avec `taxonId`, noms, `imageUrl`, `attributionText`, `licenseType`), autonome : le logout vide aussi `taxon`, donc rien n'est relu du cache. `features/favorites/data/repository/DefaultFavoriteRepository.kt` (NOUVEAU) — **`toggle`** en transaction (`subject = ProfileSource.profile.value?.subject`) : supprime l'opération en attente du quiz ; ajout ⇒ insère le favori (`ownerSubject = subject`, instantané) et, si connecté, met `like` en file ; retrait ⇒ supprime le favori, `owner = subject ?: ligne.ownerSubject`, et si `owner != null` met `unlike` en file **pour lui** (C-M4) ; **puis `sync()` sur le scope applicatif**. Le cœur suit le flux Room : l'affichage est optimiste **par construction** (jamais d'attente réseau). *(plan §B ; FR-001/FR-003 ; US1 #1/#2 ; C-M4)*

- [x] T288 [US4] [mobile] **`sync()` — flush, hydratation, réconciliation** (sous `Mutex`, sans effet si anonyme, dans `DefaultFavoriteRepository`) :
  1. **flush** des opérations du compte courant par `queuedAt` — tableau complet : 2xx / 409 (like) / 404 (unlike) ⇒ opération retirée ; **404 `like`** (quiz invisible ou absent) ⇒ opération **et favori** retirés ; autre 4xx (hors 401, 408, 429) ⇒ opération retirée (+ favori pour un like), log ; réseau / 401 / 408 / 429 / 5xx ⇒ **arrêt du flush, tout reste**. L'opération n'est retirée que si elle porte **toujours le même `liked` et le même compte** (un toggle pendant l'envoi est conservé).
  2. **Hydratation** : si le compte n'est pas encore hydraté **dans ce processus** et que la file est vide ⇒ `GET /quiz-likes` (**une seule fois par session**, jamais par carte — FR-007 ; un échec est retenté au déclencheur suivant jusqu'au premier succès).
  3. **`reconcile(subject, serveur)`** en une transaction, **en ignorant tout quiz ayant une opération en attente** : ligne d'un **autre** compte ⇒ retirée (son opération éventuelle reste en file pour lui — **C-M3**, jamais poussée vers le nouveau compte) ; ligne de **ce** compte absente du serveur ⇒ retirée (**serveur fait foi**) ; like serveur ⇒ inséré ou mis à jour (`ownerSubject`, `likedAt`, instantané conservé) ; ligne **anonyme** absente du serveur ⇒ rattachée au compte et mise en file `like`, par `likedAt` croissant (l'ordre relatif n'est **pas** garanti côté serveur — cf. plan §B.3 amendé M-2).
  4. Compte marqué hydraté, puis flush. Le push du merge emprunte la **même file** que le toggle : un arrêt au milieu reprend sans cas spécial. *(plan §B.3 ; FR-003/FR-006/FR-007 ; US4 #1..#4 ; C-M3/C-M4)*

- [x] T289 [US1] [mobile] **Data source** : `features/favorites/data/network/FavoriteRemoteDataSource.kt` (NOUVEAU) — `like`, `unlike`, `likes` via `apiClient.quizLikes` ; `likedQuizzes(page, size)` via `apiClient.quizzes.searchQuizzes(liked = true, sort = LIKED_AT, direction = DESC, includeTaxon = true, includeTaxonPreview = true, includeAuthor = true)` — **SDK régénéré par la branche api (api T262) via l'`includeBuild`**, sans attendre le bump catalogue (T296, après le tag). **Ne pas** laisser `safeCall` écraser 404/409 en `UNKNOWN` : les écritures lisent le **statut HTTP** et renvoient `LikeOutcome { DONE, GONE, REJECTED, RETRY }` (401/408/429/5xx/réseau ⇒ `RETRY`). Le mapping de la page réutilise `toQuiz` + `TaxonMetadataResolver` (lecture seule du cache taxon). *(plan §B ; FR-003/FR-004 ; US2 #1)*

- [x] T290 [US1] [mobile] **Session mobile + FR-013** : `features/favorites/data/local/FavoriteSessionSync.kt` (NOUVEAU, Koin `createdAtStart`, scope applicatif existant) — observe `ProfileSource.profile.map { it?.subject }.distinctUntilChanged()` ; à **tout changement de compte constaté** (vérifié **aussi en tête de `sync`**, donc avant tout appel favori) : `onAccountChanged` — câblé à `apiClient.httpClient.clearAuthTokens()` (**FR-013** : aucune action ne part avec le jeton d'un autre compte) — puis oublie le drapeau d'hydratation, puis `sync()`. **Déclencheurs de `sync`** : changement de compte, `LifecycleResumeEffect` dans `AppShell`, chaque toggle, ouverture/retry de l'écran favoris. **Pas d'observateur de connectivité** (C-M5). Le logout **ne touche pas** aux tables. Câblage `core/di/initKoin.kt`. *(plan §C ; FR-006/FR-007/FR-013 ; US4 #2/#3 ; C-M5)*

- [x] T291 [US4] [mobile] **Tests data** : `FavoriteRepositoryTest` (faux DAO héritant des corps `@Transaction`) — toggle anonyme/connecté ; coalescence (dernière action par quiz) ; **tableau complet des statuts** ; merge : anonyme poussé, retrait distant appliqué, **favoris d'un autre compte retirés et jamais poussés (C-M3)**, opération en attente préservée, **retrait anonyme d'un favori rattaché rejoué à la reconnexion (C-M4)**, reprise après arrêt au milieu du flush, **une seule hydratation**, **`onAccountChanged` avant tout appel** ; session `Authenticated` à jeton expiré : toggle en file, flush « réseau/401 » ⇒ tout reste, rejeu au retour. `FavoriteRemoteDataSourceTest` (`MockEngine`) — paramètres `liked`/`LIKED_AT`/`include*` ; 201/204/404/409/5xx → `LikeOutcome` attendu. Gate : `./gradlew :shared:testAndroidHostTest --tests "*FavoriteRepositoryTest" --tests "*FavoriteRemoteDataSourceTest"` ; **commit `feat(favorites): sync favorites with the account`**. *(plan §G ; FR-003/FR-006/FR-007/FR-011/FR-013 ; SC-003 ; V4/V6/V8)*

**Checkpoint** : le cœur est optimiste et persistant ; la file tolère 409/404 ; le merge pousse les favoris anonymes, applique le serveur et ne mélange jamais deux comptes ; `GET /quiz-likes` n'est lu qu'une fois par session ; aucun appel favori avec un jeton périmé d'un autre compte.

---

## Phase 5: D + F — Cœur sur la carte et i18n (US1, Priority P1) 🎯

**Goal** : le cœur est la **première action interactive** d'une carte de quiz, partagé par Explorer / Rechercher / favoris, annoncé correctement, sans aucune autre action nouvelle.

- [x] T292 [US1] [mobile] **Icône cœur plein** : `core/ui/icons/HeartFilled.kt` (NOUVEAU) — même tracé que `Lucide.Heart` (contour seul dans `icons-lucide` 1.1.0), **rempli**, teinte `primary` à l'usage. Fonction **pure** `favoriteButtonUi(isFavorite)` (dans le composant de carte, T293) retournant l'icône et la **ressource de libellé** (`feed_cd_favorite` / `feed_cd_favorite_remove`) — testable sans rendu. *(plan §D ; FR-002)*

- [x] T293 [US1] [mobile] **`QuizCard`** : `features/explore/presentation/feed/components/QuizCard.kt` — signature `QuizCard(quiz, isFavorite: Boolean, onToggleFavorite: () -> Unit, modifier)` ; `IconButton` (**cible 48 dp, icône 24 dp** — écart Figma M-3 assumé) en **fin de la `Row` d'en-tête**, après la `Column(weight(1f))` (slot maquette `97:3002`) ; `Lucide.Heart` (vide, `onSurfaceVariant`) / `HeartFilled` (`primary`) ; `contentDescription` = libellé localisé (l'état se lit dans le libellé, **pas d'`IconToggleButton`** — double annonce) ; **aucune** autre action nouvelle (pas de « Jouer », pas de partage ; tap corps = no-op EXP-04). KDoc : remplacer « no card action … no favorite (FR-010) » par la règle EXP-05 (cœur seul ; FR-010 de `specs/001` supersédée au flow-back). *(plan §D ; FR-002/FR-012 ; US1 #6/#7)*

- [x] T294 [US1] [mobile] **État partagé et ViewModels** : `FeedState`/`SearchState` — `favoriteIds: Set<String>` ; `FeedAction`/`SearchAction` — `OnToggleFavorite(quiz)` ; `FeedViewModel`/`SearchViewModel` collectent `favoriteIds` (flux du repository) et appellent `favoriteRepository.toggle(quiz)` ; après chaque page chargée (feed et recherche), `rememberSnapshots(page.quizzes)` (met à jour les seuls favoris existants — un favori venu d'un autre appareil n'a que son id) ; `Quiz` (domaine) **inchangé** ; écrans : `QuizCard(quiz = quiz, isFavorite = quiz.id in state.favoriteIds, onToggleFavorite = …)`. Explorer (feed par défaut, cache, hors ligne) et Rechercher (FTS, filtres/tris, pertinence) **inchangés** par ailleurs. *(plan §B/§D ; FR-002/FR-012 ; US1 #3/#7)*

- [x] T295 [US1] [mobile] **i18n + tests de carte** : `composeResources` **trois dossiers** (`values`, `values-en`, `values-fr`) — `feed_cd_favorite_remove` (Remove from favorites / Retirer des favoris), `favorites_title` (Favorite quizzes / Quiz favoris), `favorites_empty` (No favorite quiz yet. / Aucun quiz favori pour le moment.), `favorites_cd_back` (Back / Retour) ; `feed_cd_favorite` **réutilisée** ; réutiliser `feed_offline`, `feed_loading`, `feed_error*`, `feed_retry`. Tests : `FavoriteButtonUiTest` (icône + libellé par état) ; `FeedViewModelTest`/`SearchViewModelTest` étendus (`favoriteIds`, toggle) avec **assertions existantes intactes** (constructeurs et fakes adaptés seulement). Gate : `./gradlew :shared:testAndroidHostTest` ; **commit `feat(explore): add a favorite button to quiz cards`**. *(plan §D/§F ; FR-002/FR-010/FR-011 ; SC-005 ; V2)*

**Checkpoint** : cœur rempli/vide sur les trois écrans, état partagé, persistant, optimiste, annoncé et contrasté ; aucune autre action de carte ; i18n complet dans les trois dossiers.

---

## Phase 6: SDK 0.5.0, écran « Quiz favoris » et raccourci Explorer (US2/US3) 🎯

**Goal** : `search?liked=true&sort=LIKED_AT` alimente l'écran dédié ; l'écran est une route poussée accessible par un raccourci d'Explorer, connecté comme anonyme ; la bottom bar à 5 onglets ne change pas.

- [x] T296 *(adapté 2026-12-09 : `includeBuild` maintenu, catalogue `0.5.0`, aucune publication — voir §Validation et clôture)* [US2] [mobile] **Bump SDK** : `gradle/libs.versions.toml` — `plantaludum-apiSdk = "0.5.0"` **après** publication du tag `sdk-v0.5.0` (api T265), vérifié (`git ls-remote --tags origin sdk-v0.5.0`) ; développement local autorisé avant le tag via l'`includeBuild` existant. Preuve : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` affiche `0.5.0 -> project :sdk (by composite build)` ; le code compile contre `SortSearchQuizzes.LIKED_AT` et le paramètre `liked`. Aucun appel HTTP ad hoc hors SDK. **Commit `build(deps): bump plantaludum api sdk to 0.5.0`**. *(plan §G ; FR-008 ; SC-005 ; constitution)*

- [x] T297 [US2] [mobile] **Route poussée** : `app/shell/TopLevelDestination.kt` — objet type-safe `FavoritesRoute` (pas un onglet) ; `app/shell/AppShell.kt` — `composable<FavoritesRoute> { FavoritesScreenRoot(...) }` dans le `NavHost` imbriqué (bottom bar conservée) ; retour = `popBackStack` vers Explorer **sans recharger le feed** ; `AppNavigationBar` garde **Explorer sélectionné** sur cette route (sélection par `hierarchy` déjà en place). Les 5 onglets sont inchangés. *(plan §E ; FR-004/FR-012 ; US2 #6 ; V10)*

- [x] T298 [US3] [mobile] **Raccourci Explorer** : `features/explore/presentation/feed/components/FavoritesShortcut.kt` (NOUVEAU) — rangée **44 dp**, fond `surface-container`, `Heart` 18 dp, `favorites_title`, chevron-right ; rendue **au-dessus des segments** : `item { FavoritesShortcut(...) }` **avant** `item { FeedFilters() }` dans la `LazyColumn`, **et** au-dessus des états chargement / erreur / vide (les favoris restent accessibles hors ligne) ; `FeedAction.OnFavoritesClick` géré par `FeedScreenRoot` (navigation) ; visible **connecté ou anonyme**. La rangée « Quiz récemment consultés » (`878:4778`) n'est **pas** livrée (aucun contrôle inerte). *(plan §E ; FR-005 ; US3 #1..#3 ; V3)*

- [x] T299 [US2] [mobile] **`FavoritesViewModel` + `FavoritesState`** (`features/favorites/presentation/`) — **anonyme** : `observeFavoriteQuizzes()`, sans pagination ni réseau (instantané + cache taxon), aucune note « favoris locaux » (**C-M6**) ; **connecté** : `sync()` puis `likedPage(0)`, **seuil de 3 items** (motif feed), jeton d'obsolescence (motif `SearchViewModel`), **changement de compte ⇒ rechargement** ; liste affichée = résultats **filtrés par `favoriteIds`** (un cœur retiré fait disparaître la carte sans rechargement complet, pagination stable) ; page suivante = `nombre affiché / 20`, `distinctBy { id }` ; si rien de neuf et pas la dernière page ⇒ page + 1 (les retraits décalent les offsets) ; **échec réseau en page 0** : instantanés locaux + bannière `feed_offline`, sans instantané ⇒ erreur + retry ; **vide** = chargé, liste affichée vide, fin atteinte (distinct de l'erreur) ; ordre serveur respecté. *(plan §E ; FR-004/FR-006 ; US2 #1..#5 ; C-M6 ; V5)*

- [x] T300 [US2] [mobile] **Écran + DI + tests** : `features/favorites/presentation/FavoritesScreen.kt` — `TopAppBar` small (icône retour `favorites_cd_back`, avatar si connecté → onglet Profil — élément de maquette **hors FR**, M-4) ; `LazyColumn` de `QuizCard` (cartes pleines, cœur actif) ; **les composables d'état privés de `FeedScreen` passent `internal`** et sont réutilisés (loading, message, erreur + retry, bannière, footer) ; aucun filtre/tri/champ de recherche, ni « Jouer », ni partage. `features/favorites/di/FavoritesModule.kt` (NOUVEAU) + `core/di/initKoin.kt`. Tests : `FavoritesViewModelTest` — anonyme sans appel réseau ; pagination après retrait ; vide / erreur / repli local ; retrait immédiat ; changement de compte. Gate : `./gradlew :shared:testAndroidHostTest` ; **commit `feat(favorites): add the favorite quizzes screen`**. *(plan §E/§G ; FR-004/FR-011 ; US2 #1..#6 ; SC-002 ; V3/V10)*

**Checkpoint** : écran poussé alimenté par le serveur (connecté) ou le store (anonyme), ordre = like le plus récent, états complets, retrait immédiat, raccourci au-dessus des segments, bottom bar intacte.

---

## Phase 7: Gates, quickstart, validation et flow-back

- [x] T301 [mobile] **Gates transverses** : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (**obligatoire** : seul à exécuter migration et store), `./gradlew :androidApp:assembleDebug`. **Non-régression** : Explorer (contenu, ordre, cache, hors ligne), Rechercher (FTS, pertinence, filtres/tris EXP-02B, reset) et cartes EXP-02C passent leurs tests existants **sans modification d'assertion** (adaptations de constructeurs/fakes seulement — autorisées et neutres). L'échec `SharedCommonTest.gbifOccurrenceTest` est toléré **s'il se reproduit à l'identique sur `main`** (environnemental, consigné). *(plan §G ; FR-011/FR-012 ; SC-006)*

- [x] T302 [mobile] **Quickstart (déjà écrit en phase tasks, 2026-12-09)** : `specs/005-quiz-favoris/quickstart.md` reprend **V1–V12** (dont **V7 réécrit** pour FR-014, V7bis et V12) en étapes numérotées avec commandes, attendu par étape et preuve SQL/curl : prérequis (API de branche sur `:8081` après `mvn -DskipTests install`, seeds, **SDK `sdk-v0.5.0` via `includeBuild`**, comptes A/B, `$TOKEN`, fixture de volumétrie V5, build v3 pour V1), gates API/mobile, curls de contrat (401/400, liste brute, invariance feed/search) et points d'attention. **Avant la validation (T303)** : le relire et l'ajuster au contexte réel (port/URL de l'API, tag SDK effectivement publié, comptes Keycloak, méthode de révocation retenue, ids des fixtures), puis y consigner les résultats. *(plan §Validation ; constitution)*

- [x] T303 [mobile] **Validation sur appareil/émulateur V1–V12** : mise à jour depuis v3 (cache), anonyme (cœur, relance, cohérence entre écrans), écran favoris hors ligne, merge au login sans doublon, pagination > 20 avec retraits, connecté hors ligne, **relance en mode avion jeton expiré (V7)**, hors ligne > 30 min (V7bis), logout/comptes A/B (V8), retrait depuis un autre appareil (V9), navigation (V10), TalkBack et thèmes (V11), non-régression auth (V12). Consigner écarts et résultats dans ce fichier (§Implémentation). **Si aucun appareil n'est attaché, marquer la tâche bloquée (comme EXP-02B T193/T194) — ne pas la cocher.**

- [x] T304 [mobile] **Flow-back** : `specs/001-parcourir-quiz-disponibles/spec.md` — **FR-010 supersédée** (la carte gagne le cœur, seule action ; le reste inchangé) ; `specs/002-rechercher-quiz/` — FR-011 amendée (les cartes des résultats portent le cœur) ; `specs/003`/`specs/004` — cartes inchangées hors cœur, pas de filtre dans l'écran favoris ; **KDoc `QuizCard`** déjà corrigé en T293 (vérifier) ; retour Figma : icône cœur plein (`HeartFilled`) à réintégrer au composant carte après validation visuelle. Cocher `checklists/requirements.md` (sections à cocher en implement). *(plan §Ordre d'exécution ; constitution)*

- [x] T305 [mobile] **Clôture** : consigner dans ce fichier (§Implémentation) commits, chiffres réels des gates, dérive SDK (`dependencyInsight`), résultats V1–V12 et écarts ; rappeler les **conditions de merge** (aucune sans accord du lead, gates vertes, `/speckit.analyze` sans divergence critique/élevée) et l'**ordre de déploiement** : API EXP-05 **puis** SDK `sdk-v0.5.0` **puis** bump mobile **puis** app (une app 0.5.0 contre une API ancienne verrait `liked` ignoré et `LIKED_AT` en 400). `git add` **par chemins explicites**, jamais d'indexation de fichier utilisateur. *(plan §Risques/§Ordre d'exécution)*

**Checkpoint final** : gates vertes (ou échec GBIF pré-existant identifié), validation appareil faite ou explicitement bloquée, flow-backs consignés, aucun merge non décidé.

---

## Dependencies & Execution Order

- **Phase 1 (T280)** immédiate.
- **Phase 2 (T281–T283) avant tout le reste** (contrainte du lead et plan §Ordre d'exécution §0) : la session hors ligne est indépendante des favoris et conditionne V6/V7. Le commit `fix(auth)` est le **premier commit de code** de la tranche.
- **Phase 3 (T284–T286)** après la phase 2 : T284 → T285 → T286 (mêmes fichiers en cascade). T285 exige `4.json` (généré par le build Room) avant d'écrire `MIGRATION_3_4`.
- **Phase 4 (T287–T291)** après la phase 3 : T287 → T288 (même classe) → T291 ; T289 ∥ T287 (fichiers distincts) mais T288 dépend de T289 pour le flush ; T290 après T288 (déclencheurs) et T291 en clôture. **`likedPage` (T289) et `sync` (T288) précèdent l'écran (T299)** : la liste connectée en dépend.
- **Phase 5 (T292–T295)** après la phase 4 (le cœur lit `favoriteIds` et appelle `toggle`) : T292 → T293 → T294 → T295 ; T295 (i18n) peut se faire ∥ T293 (ressources vs composant), mais les tests de carte exigent T293.
- **Phase 6 (T296–T300)** : T296 (bump) **après le tag `sdk-v0.5.0`** (api T265) ; T297 (route) ∥ T298 (raccourci) ; T299 après T297/T298/phase 4 ; T300 après T299. Développement de T289/T299 possible **avant** le tag via l'`includeBuild` local, mais la validation finale se fait sur la version publiée.
- **Phase 7 (T301–T305)** en clôture : T301 après T300, T302 avant T303, T303 après T301 et une API EXP-05 déployée, T304/T305 après validation (T304 peut être partiellement fait plus tôt pour les specs).
- **Parallèle** : T289 ∥ T287 ; T292 ∥ T295 (i18n) ; T297 ∥ T298 ; T302 (docs) ∥ T301 (gates).
- **Couplage api** : la branche api doit compiler (phase 3 api) pour que `includeBuild` expose `liked`/`LIKED_AT` ; le **déploiement API précède l'app** ; le **tag SDK précède le bump mobile**.

## Implementation Strategy

- **MVP First** : livrer d'abord la session hors ligne (T281–T283), puis le store (T284–T286) et le cœur anonyme (phase 5) — un utilisateur anonyme a des favoris persistants sans aucune dépendance serveur. La liste connectée arrive en phase 6 avec le SDK.
- **Incremental Delivery** : chaque phase laisse ses gates vertes ; aucun commit sans gate verte ; aucun `git add -A` ; push sans merge.
- **Une seule source de vérité pour le cœur** : le store durable ; `quiz.isFavorite` reste inerte (C-M1) et n'est jamais lu.
- Aucun merge sans tests du périmètre + revue de diff + flow-back.

## Notes

- **Pas de moteur de sync** : la spec 005 est la spec dédiée (file minimale, serveur fait foi, pas d'UI de conflit) ; `Mutex` + drapeau d'hydratation suffisent.
- **Pas d'observateur de connectivité** (C-M5) : les déclencheurs sont le changement de compte, le retour au premier plan, chaque toggle et l'écran favoris.
- **Jeton expiré jamais transmis** : `validAccessToken()` renvoie `null` hors ligne ; les écritures favoris reçoivent 401 ⇒ `RETRY`.
- **C-M3 / C-M4 confirmés à la gate 2** : favoris d'un autre compte retirés et jamais poussés ; retrait anonyme d'un favori rattaché rejoué à la reconnexion.
- **FR-013** : `clearAuthTokens()` au changement de compte, **avant** tout appel favori (vérifié en tête de `sync`).
- **FR-014 / US-T** : refus 400/401 seulement ⇒ déconnexion ; réseau/429/5xx/délai ⇒ session conservée ; frein de 30 s.
- **Écarts Figma déclarés** (plan §Constitution Check amendé M-3/M-4) : cible cœur 48 dp (maquette 38×38) ; avatar de la top bar conservé sans FR.
- **M-2** : l'ordre relatif des favoris poussés au merge n'est pas garanti côté serveur en cas d'égalité de `liked_at` (départage `created_at DESC, id ASC`).
- `implement` ne démarre qu'après validation du lead et `/speckit.analyze` sans divergence critique/élevée.

## Implémentation (branche `feat/exp-05-quiz-favoris`, 2026-12-09)

Branche locale créée depuis `main@018cd41` (arbre propre), **non mergée, non poussée** (gate 3 = revue utilisateur). `git add` par chemins explicites uniquement.

### Commits

| Sha | Message | Contenu |
|---|---|---|
| `910c50f` | `docs(exp-05): add favorite quizzes spec, plan, tasks and quickstart` | dossier `specs/005-quiz-favoris/` seul |
| `0dafc60` | `fix(auth): keep the session when the token refresh cannot reach the server` | **T281–T283 (§H, premier commit de code)** |
| `8261e14` | `feat(database): add a durable favorite quiz store` | T284–T286 : entités, `FavoriteDao`, v4, `MIGRATION_3_4`, `4.json`, tests `iosTest` |
| `32c821f` | `feat(favorites): sync favorites with the account` | T287–T291 : port, repository (toggle, file, merge, hydratation), data source, `FavoriteSessionSync`, FR-013, déclencheur premier plan |
| `760b1d6` | `feat(explore): add a favorite button to quiz cards` | T292–T295 : `HeartFilled`, cœur de `QuizCard`, `favoriteIds` Explorer/Rechercher, i18n |
| `03bada2` | `feat(favorites): add the favorite quizzes screen` | T297–T300 : `FavoritesRoute`, raccourci Explorer, `FavoritesViewModel`, `FavoritesScreen` |
| (ce commit) | `docs(exp-05): record the mobile implementation and flow-back` | T301, T302, T304, T305 : ce bilan, flow-back 001–004 |

**Non commité** : `build(deps): bump plantaludum api sdk to 0.5.0` (T296), en attente du tag `sdk-v0.5.0`.

### Gates (commandes et chiffres réels)

| Commande | Baseline `main` | Final (`03bada2`) |
|---|---|---|
| `./gradlew :shared:testAndroidHostTest` | 108 tests, 0 échec | **158** tests, **0 échec** |
| `./gradlew :shared:iosSimulatorArm64Test` | 109 tests, 1 échec | **164** tests, 1 échec |
| `./gradlew :androidApp:assembleDebug` | — | **succès** (APK 09:46) |

L'unique échec iOS est **pré-existant et environnemental** : `SharedCommonTest.gbifOccurrenceTest` (certificat GBIF de production), reproduit à l'identique sur la baseline `main` avant toute modification. Les tests propres au chantier passent sur iOS : `RoomMigration3To4Test` (1) et `FavoriteStoreTest` (4) en `iosTest`, plus tout `commonTest`.

Tests ajoutés (`commonTest` sauf mention) : `AuthServiceRefreshTest` 4, `SessionRepositoryTest` 10, `FavoriteRepositoryTest` 16, `FavoriteRemoteDataSourceTest` 6, `FavoriteButtonUiTest` 3, `FavoritesViewModelTest` 9, `FeedViewModelTest` +1, `SearchViewModelTest` +1 ; `iosTest` : `RoomMigration3To4Test` 1, `FavoriteStoreTest` 4. **Aucune assertion existante modifiée** : seuls les constructeurs de `FeedViewModel`/`SearchViewModel` gagnent le `FakeFavoriteRepository`.

**SDK** : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` ⇒ `org.plantaludum:plantaludum-api-kotlin-sdk:0.4.0 -> project :sdk (by composite build)`. Le code compile contre la surface 0.5.0 (`liked`, `SortSearchQuizzes.LIKED_AT`) **du checkout de la branche api** `feat/exp-05-quiz-favoris` : si `api/` revient sur `main` avant la publication, le mobile ne compile plus.

### Statut des tâches non faites

- **T296 — bump SDK 0.5.0 : en attente.** Le tag `sdk-v0.5.0` n'existe pas : sa publication (api T265, `release.sh minor`) exige le merge api sur `main` et un push, interdits dans cette phase. Le catalogue reste à `0.4.0` (ordre imposé : tag avant bump).
- **T303 — validation V1–V12 : en attente de l'utilisateur** (non cochée). Un émulateur était attaché (`emulator-5554`), mais la consigne réserve ces scénarios à la validation utilisateur ; l'instance `:8081` sert en outre l'ancien code api. Guide : `quickstart.md`.

### Écarts par rapport aux tâches

- **§H, testabilité** : `AuthService` et `SecureStorage` sont des classes `expect` construites avec des objets de plateforme, donc pas instanciables en `commonTest`. Deux coutures ajoutées : l'interface `SessionAuthenticator` (ce que `SessionRepository` consomme, implémentée par `AuthService`) et la fonction `HttpClient.requestTokenRefresh` (requête et classement 400/401 ⇒ `Rejected`, 429/5xx ⇒ `Failed`). `AuthServiceRefreshTest` teste cette fonction ; `SessionRepositoryTest` utilise un authentificateur en mémoire qui appelle la vraie fonction sur `MockEngine`. La sauvegarde des jetons après un 200 n'est pas couverte en `commonTest` (ligne `tokenStore.save` de `AuthService`). Seule retouche de `AuthModule` : `get<AuthService>()` pour le type du paramètre.
- **T284** : le mapper d'instantané vit côté feature (`features/favorites/data/local`) pour que `core/database` ne dépende pas du domaine (déjà annoncé dans la tâche).
- **T288/T289** : `completePendingOp` (transaction DAO) remplace la suppression conditionnelle ; un toggle fait pendant l'envoi n'est jamais effacé (testé).
- **Bug trouvé et corrigé** : `likedAt` est trié par SQL comme texte, or `Instant.toString()` omet une fraction nulle (`…:01Z` se classait après `…:01.001Z`). Les heures de like sont désormais stockées à largeur fixe (`YYYY-MM-DDTHH:MM:SS.mmmZ`, `LikedAt.kt`) ; l'heure serveur (date-heure locale sans fuseau) est lue en UTC, ce qui garde l'ordre relatif des likes serveur.
- **T290** : `FavoriteSessionSync` est résolu par `AppShell` (présent en anonyme comme connecté) au lieu de `createdAtStart`, pour ne pas construire la pile d'auth au démarrage de Koin, risque non vérifiable sans appareil. Une connexion depuis l'accueil mène à `AppShell`, qui lance alors la synchro.
- **T300** : l'écran favoris réutilise `FeedError` et les composables d'état d'Explorer (passés `internal`).

### Ordre de déploiement (rappel, non exécuté)

API EXP-05 mergée et déployée ⇒ `sdk-v0.5.0` publié ⇒ bump mobile T296 ⇒ validation V1–V12 ⇒ distribution de l'app. Une app 0.5.0 face à une API ancienne verrait `liked` ignoré (catalogue complet) et `LIKED_AT` refusé en 400. Aucun merge sans accord du lead, gates vertes et `/speckit.analyze` sans divergence critique/élevée.

### Validation sur appareil

| # | Scénario | Résultat |
|---|---|---|
| V1..V12 | `quickstart.md` §4 | **en attente de la validation utilisateur** |

## Retour de validation utilisateur (T303 en cours, 2026-12-09)

- **403 sur `POST`/`GET /quiz-likes`** (logs : `Server refused like … dropped`, `Unexpected HTTP status 403`). Cause racine côté **realm Keycloak de dev**, pas côté code : ni rôle `USER` ni claim plat `roles` ⇒ aucune autorité ⇒ `HasRole.USER` refuse. Corrigé par `api/dev/keycloak-dev-setup.sh` (api `7a4361b`) ; preuve : un vrai jeton passe de 403 à 201/200/204.
- **Comportement mobile face au 403** : le plan classait 403 en « autre 4xx » ⇒ favori **et** opération supprimés, ce qui perdait le favori pour une erreur de configuration. **403 rejoint « à réessayer »** (`722f1d6`, plan §B amendé, tests `FavoriteRemoteDataSourceTest` + `FavoriteRepositoryTest.aForbiddenLike…`). L'hydratation (`likes not read (UNKNOWN)`) était déjà retentée au déclencheur suivant, sans perte : inchangée. Le favori `0a6cb886…` supprimé sur l'appareil pendant l'essai est à recocher.
- **Raccourci « Quiz favoris »** restylé selon Figma `878:4765` (`c1bdbb3`) : groupe inset 16 dp, coins 16 dp, ligne 44 dp à coins 4 dp sur `surfaceContainer`, cœur **plein** 18 dp `onSurfaceVariant`, libellé `titleMedium` `onSurface`, chevron 20 dp, padding 16/10 dp, 16 dp d'écart avec les segments.
- **Quickstart** : prérequis Keycloak (script, comptes `dev-user-a`/`dev-user-b`, client `plantaludum-dev-cli`, contrôle du claim `roles`) et section « Logs ».
- Gates rejouées : Android host **159/159**, iOS **165** (seul échec : GBIF pré-existant), `assembleDebug` OK ; api `mvn clean test` **446**, 0 échec.

## Validation et clôture (2026-12-09)

- **T303 — validé par l'utilisateur le 2026-12-09, scénarios partiellement rejoués, accord explicite** : « Je n'ai pas tout testé, mais je valide, tu peux merge […]. La feature est terminée. » V1–V12 n'ont pas tous été rejoués sur appareil ; aucun résultat V par V n'est consigné, et les scénarios non rejoués reposent sur les tests automatisés.
- **T296 — adapté** : catalogue `plantaludum-apiSdk = "0.5.0"`, **`includeBuild("../api/sdk")` maintenu** (le SDK local d'api `412a14a` est en `0.5.0`). *(amendé 2026-12-09 — décision utilisateur : publication du SDK différée tant que l'app n'est pas en production)* Le lead a annulé le run `sdk-publish` 48358316528 (jamais exécuté : aucun runner macOS) et retiré la release et le tag `sdk-v0.5.0` (local et origin) : **aucune publication n'a eu lieu**. Côté api, T265 est **différée** jusqu'à la mise en production.
- **T305** : merge en fast-forward sur `main` et push `origin` (habitude du dépôt : historique linéaire, branche feature conservée).

