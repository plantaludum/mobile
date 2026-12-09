# Implementation Plan: EXP-05 — Quiz favoris (mobile)

**Branch**: `feat/exp-05-quiz-favoris` (à créer en implement) | **Date**: 2026-12-08, amendé 2026-12-09 (gate 2 puis phase `speckit-tasks`) | **Statut**: **APPROUVÉ par l'utilisateur le 2026-12-09** (gate 2) ; périmètre élargi à la session hors ligne (FR-014, §H) | **Spec**: [spec.md](./spec.md) | **Tranche API**: `api/specs/EXP-05-quiz-favoris/plan.md`

## Summary

Un cœur sur chaque `QuizCard`, un store favori **durable** (deux tables Room hors purge, migration 3 → 4), une file d'envoi qui sert à la fois le toggle en ligne, le hors ligne et le merge au login, un écran « Quiz favoris » poussé depuis un raccourci d'Explorer. La liste connectée consomme `search?liked=true&sort=LIKED_AT` (SDK **0.5.0**) ; la liste anonyme se rend depuis le store.

## Technical Context

**Language/Version**: Kotlin 2.4.0 Multiplatform, Compose Multiplatform (Material 3), Koin, Ktor 3.5.0, Room 2.8.4.
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.4.0 → 0.5.0** (`includeBuild("../api/sdk")`) ; `com.composables:icons-lucide` 1.1.0 (`Heart` présent, **contour seul**). Aucune nouvelle dépendance.
**Storage**: `PlantaludumDatabase` v3 → **v4**.
**Testing**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`) ; `iosTest` pour tout ce qui exige le SQLite natif.
**Constraints**: pas de moteur de sync ; i18n `values`/`values-en`/`values-fr` ; attribution des images conservée ; appels via le SDK.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — clarify tranchée (2026-12-08) ; plan écrit ; tasks à suivre |
| Flux d'authentification existant | PASS — seul l'échec du *refresh* est reclassé (§H) ; login, register, logout volontaire, purge du cache inchangés |
| Cache et persistance (« pas de moteur de sync sans spec dédiée ») | PASS — la spec 005 est cette spec dédiée : file minimale, serveur fait foi, pas d'UI de conflit |
| SDK généré via la couche data ; version publiée | PASS — 0.5.0 ; validation finale au tag `sdk-v0.5.0` via l'`includeBuild` |
| i18n 3 dossiers | PASS — §F |
| États d'écran | PASS — loading, vide, erreur, retry, hors ligne, retour, accessibilité (§E) |
| Attribution | PASS — l'instantané conserve texte d'attribution et licence |
| Figma `0:1` | PASS — `97:3002`, `882:4791`, `878:4772` ; écarts : pas de « Jouer », pas de « récemment consultés » ; **cible tactile 48 dp** au lieu du bouton 38×38 de la maquette et **avatar de la top bar** non couvert par une FR (voir les deux notes ci-dessous) |
| Tests et gates | PASS — §G |

**Écarts Figma assumés** *(amendé post-checklist 2026-12-09 — M-3/M-4)* :

- **M-3 — cœur 48 dp vs 38×38.** La maquette `97:3002` est un `IconButtonStandard` 38×38 (icône 24×24). Le plan §D retient une **cible tactile de 48 dp** pour tenir le minimum d'accessibilité ; l'icône reste à 24 dp, la cible est élargie sans changer le rendu visuel. Écart assumé, à consigner au retour Figma de fin de tranche.
- **M-4 — avatar de la top bar (`882:4791`).** L'écran « Quiz favoris » affiche en action finale le bouton avatar de la maquette, qui ouvre l'onglet Profil. Aucune FR ne le nomme (FR-004 ne cite que l'icône retour) : l'élément est **conforme à la maquette mais hors exigence écrite**. Il est conservé tel quel (plan §E) et couvert par la validation V3/V10 ; s'il est retiré, aucun FR/SC n'est affecté.

## Couverture des FR

| FR | Comment | § |
|---|---|---|
| FR-001 store durable | `favorite_quiz` + `favorite_pending_op`, `FavoriteDao` | A |
| FR-002 cœur | `QuizCard`, état par flux d'ids | D |
| FR-003 serveur / file | `DefaultFavoriteRepository.toggle` + `flush` | B |
| FR-004 écran | `FavoritesViewModel` / `FavoritesScreen` | E |
| FR-005 raccourci | `FavoritesShortcut` dans `FeedScreen` | E |
| FR-006 merge | `sync` | B |
| FR-007 hydratation | `sync` une fois par session | B, C |
| FR-008 SDK | `libs.versions.toml` | G |
| FR-009 Room | `MIGRATION_3_4`, `4.json` | A |
| FR-010 i18n | | F |
| FR-011 gates | | G |
| FR-012 invariance | seuls ajouts : cœur, rangée, route | D, E |
| FR-013 jeton en cache | `clearAuthTokens()` au changement de compte | C |
| FR-014 session hors ligne | refresh : refus explicite ≠ échec transitoire ; `Rejected`/`Unreachable` | H |

## Project Structure

```text
specs/005-quiz-favoris/ : spec.md, plan.md (ce fichier) ; tasks.md (T280–T305) et quickstart.md écrits le 2026-12-09 (phase tasks)

shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── core/database/favorite/{FavoriteQuizEntity,FavoritePendingOpEntity,FavoriteDao}.kt   # NOUVEAU
├── core/database/{PlantaludumDatabase (v4), DatabaseMigrations (3→4), di/DatabaseModule}.kt
├── core/ui/icons/HeartFilled.kt                                  # NOUVEAU
├── features/favorites/domain/FavoriteRepository.kt               # NOUVEAU
├── features/favorites/data/{network/FavoriteRemoteDataSource, repository/DefaultFavoriteRepository,
│                            local/FavoriteSnapshotMapper, FavoriteSessionSync}.kt        # NOUVEAU
├── features/favorites/presentation/{FavoritesState,FavoritesViewModel,FavoritesScreen}.kt # NOUVEAU
├── features/favorites/di/FavoritesModule.kt                      # NOUVEAU (+ core/di/initKoin.kt)
├── features/explore/presentation/feed/{FeedState,FeedAction,FeedViewModel,FeedScreen}.kt
├── features/explore/presentation/feed/components/{QuizCard, FavoritesShortcut}.kt
├── features/search/presentation/search/{SearchState,SearchAction,SearchViewModel,SearchScreen}.kt
├── core/auth/model/AuthException.kt          # + Rejected
├── core/auth/service/{AuthService,SessionRepository}.kt   # §H
└── app/shell/{AppShell,AppNavigationBar,TopLevelDestination}.kt  # FavoritesRoute
shared/schemas/…/4.json
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
shared/src/commonTest/…/core/auth/{SessionRepositoryTest,AuthServiceRefreshTest}.kt   # NOUVEAUX (§H)
shared/src/iosTest/…/core/database/{RoomMigration3To4Test,FavoriteStoreTest}.kt
gradle/libs.versions.toml
```

## Design

### A. Store (FR-001, FR-009)

| Table | Colonnes |
|---|---|
| `favorite_quiz` | `quizId` TEXT PK ; `likedAt` TEXT NOT NULL (ISO-8601) ; `ownerSubject` TEXT NULL (null = anonyme) ; instantané : `name` TEXT NULL (null = pas d'instantané), `createdAt` TEXT NULL, `authorName` TEXT NULL, `isOfficial` INTEGER NOT NULL, `speciesJson` TEXT NULL (`taxonId`, noms, `imageUrl`, `attributionText`, `licenseType`) |
| `favorite_pending_op` | `quizId` TEXT PK (⇒ dernière action par quiz) ; `subject` TEXT NOT NULL ; `liked` INTEGER NOT NULL (état voulu) ; `queuedAt` INTEGER NOT NULL (ordre FIFO) |

- Aucune clé étrangère vers `quiz`/`taxon` ; `CacheMaintenanceDao` **non modifié**. L'instantané est autonome parce que le logout vide aussi `taxon`.
- `quiz.isFavorite` : colonne inchangée, inerte.
- `MIGRATION_3_4` : deux `CREATE TABLE`, DDL recopiée de `4.json` ; ajoutée à `addMigrations`. Aucune donnée déplacée.
- `FavoriteDao` : requêtes primitives + méthodes `@Transaction` à corps Kotlin (précédent `QuizDao.replaceFeed`, testable avec un faux DAO) : `toggle`, `reconcile`, `rememberSnapshots`, `absorbServerPage` ; flux `observeFavoriteIds()` et `observeFavorites()` (`likedAt DESC, quizId ASC`).

### B. Repository : toggle, file, merge (FR-003, FR-006, FR-007)

```kotlin
interface FavoriteRepository {
    val favoriteIds: Flow<Set<String>>
    fun observeFavoriteQuizzes(): Flow<List<Quiz>>   // instantanés connus seulement
    suspend fun toggle(quiz: Quiz)                   // écrit en local, n'attend pas le réseau
    suspend fun sync()                               // flush + hydratation/merge si pas encore fait
    suspend fun rememberSnapshots(quizzes: List<Quiz>)
    suspend fun likedPage(page: Int, size: Int): Result<QuizPage, DataError.Remote>
}
```

**`toggle`** (transaction ; `subject` = `ProfileSource.profile.value?.subject`) :
- supprime l'opération en attente du quiz ;
- ajout : insère le favori (`ownerSubject = subject`, instantané) ; si connecté, met `like` en file ;
- retrait : supprime le favori ; `owner = subject ?: ligne.ownerSubject` ; si `owner != null`, met `unlike` en file pour lui.

Puis `sync()` est lancé sur le scope applicatif. Le cœur suit le flux Room : l'affichage est optimiste par construction.

**`sync`** — sous un `Mutex`, sans effet si anonyme :
1. **flush** des opérations du compte courant, par `queuedAt` :

| Réponse | `like` | `unlike` |
|---|---|---|
| 2xx / 409 (like) / 404 (unlike) | opération retirée | opération retirée |
| 404 `like` (quiz invisible ou absent) | opération **et favori** retirés | — |
| autre 4xx (hors 401, 408, 429) | opération et favori retirés, log | opération retirée, log |
| réseau, 401, **403**, 408, 429, 5xx | arrêt du flush, tout reste | idem |

   L'opération n'est retirée que si elle porte toujours le même `liked` et le même compte (un toggle pendant l'envoi est conservé).

   *(Amendé 2026-12-09, retour de validation T303 : **403 rejoint les réponses « à réessayer »**. Un 403 vient d'un compte sans le rôle API `USER` (realm Keycloak non configuré), pas du quiz ; le classer « autre 4xx » retirait le favori de l'utilisateur pour une erreur de configuration. L'hydratation `GET /quiz-likes` en 403 était déjà retentée au déclencheur suivant, sans perte.)*
2. Si le compte n'est pas encore hydraté dans ce processus et que la file est vide : `GET /quiz-likes`.
3. **`reconcile(subject, serveur)`** (une transaction), en ignorant tout quiz ayant une opération en attente :
   - ligne d'un **autre** compte → retirée (son opération éventuelle reste en file pour lui) ;
   - ligne de ce compte absente du serveur → retirée (**serveur fait foi**) ;
   - like serveur → inséré ou mis à jour (`ownerSubject`, `likedAt` ; instantané conservé) ;
   - ligne **anonyme** absente du serveur → rattachée au compte et mise en file `like`, par `likedAt` croissant. L'ordre local donne un push déterministe, mais **l'ordre relatif n'est pas garanti côté serveur** : `BuildLikeStep` horodate chaque `POST` (`LocalDateTime.now()`) et l'API ordonne par `liked_at DESC, created_at DESC, id ASC` ; deux favoris poussés dans la même seconde sont donc départagés par la date de création du quiz, puis par `id`. Aucune FR/SC ne promet cet ordre (mobile SC-002 = ordre serveur ; api US2 #7 acte le départage). *(amendé post-checklist 2026-12-09 — M-2)*
4. Compte marqué hydraté, puis flush. Le push du merge emprunte donc la même file que le toggle : un arrêt au milieu reprend sans cas spécial.

**Data source** (`FavoriteRemoteDataSource`) : `like`, `unlike`, `likes` via `apiClient.quizLikes`, `likedQuizzes(page,size)` via `apiClient.quizzes.searchQuizzes(liked = true, sort = LIKED_AT, direction = DESC, includeTaxon/Preview/Author = true)`. `safeCall` écrase 404/409 en `UNKNOWN` : les écritures lisent le statut et renvoient `LikeOutcome { DONE, GONE, REJECTED, RETRY }`. Le mapping de la page réutilise `toQuiz` + `TaxonMetadataResolver`.

**Instantanés** : après `GET /quiz-likes` un favori venu d'un autre appareil n'a que son id. `FeedViewModel` et `SearchViewModel` appellent `rememberSnapshots(page.quizzes)` (mise à jour des seuls favoris existants) ; la liste serveur des favoris appelle `absorbServerPage` (met à jour, et insère les manquants sans opération en attente).

### C. Session (FR-007, FR-013)

`FavoriteSessionSync` (Koin `createdAtStart`, scope applicatif existant) observe `ProfileSource.profile.map { it?.subject }.distinctUntilChanged()`. Le repository, à tout changement de compte constaté (vérifié aussi en tête de `sync`, donc avant tout appel favori) : appelle `onAccountChanged` — câblé à `apiClient.httpClient.clearAuthTokens()` — et oublie le drapeau d'hydratation. Puis `sync()`. Le logout ne touche pas aux tables.

Déclencheurs de `sync` : changement de compte, `LifecycleResumeEffect` dans `AppShell`, chaque toggle, ouverture/retry de l'écran favoris. Pas d'observateur de connectivité (évite deux implémentations de plateforme).

### D. Cœur sur la carte (FR-002, FR-012)

- `QuizCard(quiz, isFavorite, onToggleFavorite, modifier)` : `IconButton` (cible 48 dp, icône 24 dp) en fin de la `Row` d'en-tête, après la `Column(weight(1f))`. `Lucide.Heart` (vide, `onSurfaceVariant`) / `HeartFilled` (même tracé rempli, `primary`).
- `contentDescription` : `feed_cd_favorite` ou `feed_cd_favorite_remove` — l'état se lit dans le libellé ; pas d'`IconToggleButton` (double annonce). Fonction pure `favoriteButtonUi(isFavorite)` pour le test.
- `FeedState`/`SearchState` : `favoriteIds: Set<String>` ; actions `OnToggleFavorite(quiz)` ; les ViewModels collectent `favoriteIds`. `Quiz` (domaine) inchangé.

### E. Écran et raccourci (FR-004, FR-005)

- `FavoritesRoute` dans le `NavHost` imbriqué d'`AppShell` (bottom bar conservée) ; `AppNavigationBar` garde Explorer sélectionné sur cette route.
- `FavoritesShortcut` : rangée 44 dp, `surface-container`, `Heart` 18 dp, `favorites_title`, chevron. Rendue au-dessus des segments dans la liste **et** au-dessus des états chargement/erreur/vide d'Explorer (les favoris restent accessibles hors ligne). `FeedAction.OnFavoritesClick` géré par `FeedScreenRoot`.
- Écran : `TopAppBar` (retour, avatar si connecté → onglet Profil), `LazyColumn` de `QuizCard`. Les composables d'état privés de `FeedScreen` passent `internal` et sont réutilisés.
- `FavoritesViewModel` :
  - **anonyme** : `observeFavoriteQuizzes()`, sans pagination ni réseau ;
  - **connecté** : `sync()` puis `likedPage(0)` ; seuil de 3 items ; jeton d'obsolescence (motif `SearchViewModel`) ; changement de compte ⇒ rechargement ;
  - liste affichée = résultats filtrés par `favoriteIds` : un cœur retiré fait disparaître la carte sans rechargement ;
  - page suivante = `nombre affiché / 20`, `distinctBy { id }` ; si rien de neuf et pas la dernière page, page + 1 (les retraits décalent les offsets) ;
  - échec réseau en page 0 : instantanés locaux + bannière `feed_offline` ; sans instantané : erreur + retry ;
  - vide = chargé, liste affichée vide, fin atteinte.

### H. Session hors ligne (FR-014)

**Constat** : `AuthService.refresh` lève `AuthException.Failed` pour tout statut non 2xx ; une panne réseau remonte telle quelle ; `SessionRepository.refresh` attrape `Throwable` et déconnecte dans tous les cas (démarrage via `resolve`, et `validAccessToken`).

**Où** : dans `core/auth/service` uniquement — `AuthService`, `SessionRepository`, `AuthException`. Aucun changement de `AuthModule`, de l'UI ni de `App.kt` (la navigation suit `SessionState` comme aujourd'hui).

1. **`AuthException.Rejected`** (nouveau sous-type scellé de `Failed` ou frère ; un `when` exhaustif éventuel se corrige à la compilation) : `AuthService.refresh` le lève quand le point de refresh répond **400 ou 401** (`invalid_grant`). Les autres statuts non 2xx (429, 5xx) gardent `Failed` ; les exceptions réseau/délai sont inchangées.
2. **Résultat de refresh typé** dans `SessionRepository` : `Refreshed(tokens)` · `Rejected` · `Unreachable`. `CancellationException` est toujours relancée. `Rejected` ⇒ comportement actuel (`authService.logout()`, `Unauthenticated`). Tout autre échec ⇒ `Unreachable` : **aucune écriture** dans le magasin de jetons, **aucun changement d'état**.
3. **`resolve(tokens)`** (démarrage) : jeton frais → `Authenticated` ; expiré → refresh ; `Unreachable` ⇒ `Authenticated(tokens)` **avec le jeton expiré** (le profil vient du jeton d'identité, valable) ; `Rejected` ⇒ `Unauthenticated`.
4. **`validAccessToken()`** : jeton frais → renvoyé ; expiré → refresh ; `Unreachable` ⇒ **`null` sans changer l'état** (jamais de jeton expiré donné à Ktor). Effet : les lectures publiques (feed, recherche) partent sans en-tête ; les appels d'écriture reçoivent 401 ⇒ « à réessayer » côté favoris (§B). `Rejected` ⇒ déconnexion.
5. **Frein** : après un `Unreachable`, aucun nouveau refresh pendant 30 s (évite un délai de 20 s à chaque requête hors ligne). Horloge injectable pour le test.
6. **Recontrôle en ligne uniquement** : aucune minuterie ni observateur de connectivité. Le prochain appel API (déclencheurs de §C) passe par `validAccessToken()`, ou par le 401 suivi de `refreshTokens` côté Ktor, et rafraîchit.
7. **Hors périmètre** : durée des jetons Keycloak, déconnexion volontaire, purge du cache au logout, `Cancelled`/`Failed` du flux de connexion.

Conséquence assumée : hors ligne plus de 30 min (inactivité SSO), le refus du serveur déconnecte au retour du réseau ; la file reste liée au compte et se rejoue à la reconnexion (C-M4).

### F. i18n (FR-010)

Clés nouvelles (EN / FR), 3 dossiers : `feed_cd_favorite_remove` (Remove from favorites / Retirer des favoris), `favorites_title` (Favorite quizzes / Quiz favoris), `favorites_empty` (No favorite quiz yet. / Aucun quiz favori pour le moment.), `favorites_cd_back` (Back / Retour). Réutilisées : `feed_cd_favorite`, `feed_offline`, `feed_loading`, `feed_error*`, `feed_retry`.

### G. SDK, tests, gates (FR-008, FR-011)

`plantaludum-apiSdk = "0.5.0"` après le tag `sdk-v0.5.0` (développement avant : `includeBuild`).

| Couche | Test | Cas |
|---|---|---|
| ViewModel | `FavoritesViewModelTest` | anonyme sans appel réseau ; pagination après retrait ; vide / erreur / repli local ; retrait immédiat ; changement de compte |
| ViewModel | `FeedViewModelTest`, `SearchViewModelTest` | `favoriteIds` et toggle ; assertions existantes intactes (constructeurs et fakes adaptés) |
| Data | `FavoriteRepositoryTest` (faux DAO héritant des transactions) | toggle anonyme/connecté ; coalescence ; tableau des statuts ; merge (anonyme poussé, retrait distant, autre compte, opération en attente préservée, reprise) ; une seule hydratation ; `onAccountChanged` avant tout appel |
| Data | `FavoriteRemoteDataSourceTest` (`MockEngine`) | paramètres `liked`/`LIKED_AT` ; 201/204/404/409/5xx |
| UI pure | `FavoriteButtonUiTest` | icône et libellé par état |
| Cache (`iosTest`) | `FavoriteStoreTest` (vraie base) | requêtes ; **survie à `clearCache()`** |
| Session (`commonTest`) | `SessionRepositoryTest` (vrai `AuthService` + `MockEngine`, faux stockage de jetons, faux `CacheMaintenanceDao`, `TestScope`) | relance hors ligne jeton expiré ⇒ `Authenticated`, jetons conservés, profil lu ; 400/401 ⇒ `Unauthenticated`, jetons effacés ; 503/429/délai ⇒ session conservée ; `validAccessToken()` hors ligne ⇒ `null`, état inchangé ; frein de 30 s ; retour en ligne ⇒ jeton rafraîchi sans reconnexion ; jeton frais ⇒ aucun appel réseau ; annulation propagée ; logout volontaire inchangé |
| Session (`commonTest`) | `AuthServiceRefreshTest` | 200 ⇒ jetons sauvegardés ; 400/401 ⇒ `Rejected` ; 429/500 ⇒ `Failed` ; panne réseau propagée |
| Data / ViewModel | `FavoriteRepositoryTest` | session `Authenticated` à jeton expiré : toggle en file, flush « réseau/401 » ⇒ tout reste, rejeu au retour |
| Migration (`iosTest`) | `RoomMigration3To4Test` | colonnes des deux tables ; lignes `quiz` intactes |

Le dépôt a **déjà** un test de migration (`RoomMigration2To3Test`) : on suit son modèle. Il vit dans `iosTest` car le SQLite natif est absent de la JVM hôte Android.

Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (obligatoire : seul à exécuter migration et store), `./gradlew :androidApp:assembleDebug`.

## Validation sur appareil (scénarios repris dans [quickstart.md](./quickstart.md), écrit le 2026-12-09)

| # | Scénario |
|---|---|
| V1 | Mise à jour depuis une app v3 avec cache : démarrage sans crash, feed hors ligne intact |
| V2 | Anonyme : cœur sur Explorer et Rechercher, relance, état conservé, cohérent entre écrans |
| V3 | Anonyme : écran favoris depuis le raccourci, hors ligne compris ; retrait immédiat |
| V4 | Connexion : favoris anonymes présents dans `GET /quiz-likes`, sans doublon |
| V5 | Connecté : liste dans l'ordre du like, plus de 20 favoris, retrait en cours de pagination |
| V6 | Connecté hors ligne : toggles, retour réseau, premier plan ⇒ serveur à jour |
| V7 | Mode avion, relance avec jeton expiré (> 5 min) : toujours connecté, cœurs et toggles fonctionnent ; retour du réseau ⇒ file rejouée, aucune reconnexion demandée |
| V7bis | Hors ligne > 30 min puis retour du réseau : déconnexion attendue ; reconnexion ⇒ retrait fait hors ligne rejoué |
| V8 | Logout : cœurs conservés ; compte B : aucun favori de A poussé ; retour à A : liste de A |
| V9 | Retrait depuis un autre appareil ⇒ appliqué à la session suivante |
| V10 | Navigation : retour sans rechargement du feed ; changement d'onglet depuis l'écran favoris |
| V11 | TalkBack et thèmes clair/sombre |
| V12 | Non-régression auth : connexion, inscription, déconnexion volontaire (cache purgé, favoris conservés), refresh token révoqué côté Keycloak ⇒ déconnexion |

## Risques

| Risque | Mitigation |
|---|---|
| Écriture sur le mauvais compte (jeton Ktor en cache) | FR-013, test + V8 |
| Relance hors ligne = déconnexion forcée (comportement d'auth existant) | **corrigé dans ce chantier (FR-014, §H)** ; test `SessionRepositoryTest`, V7 |
| Régression du flux d'authentification (changement de `SessionRepository`/`AuthService`) | périmètre limité à la classification de l'échec de refresh ; tests ci-dessus ; V12 (login, logout, refus réel) |
| Jeton expiré conservé sur disque, plus longtemps utilisable hors ligne | jamais transmis à l'API (§H.4) ; le refus du serveur reste l'autorité |
| Session SSO échue pendant le hors ligne ⇒ déconnexion au retour du réseau | attendu ; file rejouée à la reconnexion (C-M4) ; V7bis |
| Migration non conforme au schéma Room ⇒ crash au démarrage | DDL recopiée de `4.json`, test + V1 |
| File envoyée seulement à un déclencheur, pas à l'instant du retour réseau | assumé ; premier plan et toggle couvrent l'usage |
| Favori d'un autre appareil sans instantané ⇒ absent de la liste locale tant que sa carte n'a pas été vue | assumé ; l'écran favoris connecté les remplit |
| SDK 0.5.0 contre une API ancienne | déployer l'API avant l'app |

## Stratégie de branches et commits

Branche `feat/exp-05-quiz-favoris`. Commits : `fix(auth): keep the session when the token refresh cannot reach the server` ; `feat(database): add a durable favorite quiz store` ; `feat(favorites): sync favorites with the account` ; `feat(explore): add a favorite button to quiz cards` ; `build(deps): bump plantaludum api sdk to 0.5.0` ; `feat(favorites): add the favorite quizzes screen` ; `docs(exp-05): …`. `git add` par chemins explicites ; aucun commit sans gate verte ; aucun commit en phase plan.

## Ordre d'exécution

0. **H (session hors ligne)** + tests `commonTest` — indépendant des favoris, à livrer en premier pour que V6/V7 aient un sens.
1. A (store + migration) → tests `iosTest`.
2. B + C → tests data.
3. D + F (cœur, ViewModels) — compatible SDK 0.4.0.
4. API EXP-05 disponible (`includeBuild`) → data source `liked`, E (écran, raccourci).
5. Gates, tag `sdk-v0.5.0`, validation V1..V11.
6. Flow-back : `specs/001` (FR-010 supersédée), `002` (FR-011), `003`, `004` ; KDoc de `QuizCard`.

## Choix contestables — **validés par l'utilisateur le 2026-12-09** (gate 2)

- **C-M1 — `isFavorite` inerte** plutôt que supprimée (éviter la recréation de la table `quiz`) ou entretenue en miroir. *(validé 2026-12-09)*
- **C-M2 — Instantané JSON autonome** plutôt que tables normalisées ou dépendance au cache taxon purgé au logout. *(validé 2026-12-09)*
- **C-M3 — Favoris du compte A retirés du store quand B se connecte** ; ils ne sont jamais poussés vers B. *(validé et **confirmé tel quel** le 2026-12-09)*
- **C-M4 — Retrait anonyme d'un favori rattaché à un compte rejoué à sa reconnexion** (sinon un retrait hors ligne se perd après la déconnexion forcée). *(validé et **confirmé tel quel** le 2026-12-09)*
- **C-M5 — Pas d'observateur de connectivité.** *(validé 2026-12-09)*
- **C-M6 — Pas de note « favoris locaux »** en mode anonyme. *(validé 2026-12-09)*
- **C-M7 — Session hors ligne incluse au chantier (FR-014)** : décision de l'utilisateur du 2026-12-09, **contraire à la recommandation initiale** (ticket séparé). Sous-choix de plan, contestables : refus = 400/401 seulement ; frein de 30 s ; `null` plutôt que le jeton expiré ; aucun observateur de connectivité.
