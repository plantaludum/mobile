# Implementation Plan: EXP-04 — Écran « Quiz Detail » (mobile)

**Branch**: `feat/exp-04-detail-quiz` (à créer en implement) | **Date**: 2026-12-09 | **Statut**: **Validé à la gate 2 (2026-12-09) — en implémentation** | **Spec**: [spec.md](./spec.md) | **Tranche API**: `api/specs/EXP-04-detail-quiz/plan.md`

## Summary

Un tap sur le corps d'une `QuizCard` (Explorer, Rechercher, favoris) ouvre un écran poussé `QuizDetailRoute`, alimenté par **un seul appel** `QuizzesApi.getQuizDetail(id)` (SDK **0.6.0**, `includeBuild`). L'écran rend noms, jusqu'à 3 images par espèce et, au tap sur une image, le panneau « Informations » (rangées masquées si absentes). Les espèces dont l'API récupère encore les images (`PENDING`) montrent un squelette ; le ViewModel re-sollicite l'endpoint **≤ 3 fois / 3 s**. Le cœur réutilise le store favori EXP-05 ; le bouton « Lancer une partie » est un placeholder à **un seul point de branchement**. **Aucune migration Room, aucune nouvelle dépendance.**

## Technical Context

**Language/Version**: Kotlin 2.4.0 Multiplatform, Compose Multiplatform (Material 3), Koin, Ktor 3.5.0, Room 2.8.4 (v4, **inchangée**).
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.5.0 → 0.6.0** (`includeBuild("../api/sdk")`) ; `icons-lucide` (icônes du panneau à vérifier). Aucune nouvelle dépendance.
**Storage**: aucune table nouvelle ; le repli hors ligne lit l'instantané favori existant.
**Testing**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test` pour le temps virtuel) ; `iosTest` pour l'`actual` iOS du formateur de locale.
**Constraints**: appels via le SDK ; i18n `values`/`values-en`/`values-fr` ; attribution des images conservée ; cache taxon en lecture seule ; cœur = store EXP-05.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — revue de spec intégrée (D1..D9) ; plan écrit ; tasks à suivre |
| SDK généré via la couche data ; version publiée | PASS **avec réserve** — 0.6.0 via `includeBuild` ; **publication différée** (décision utilisateur 2026-12-09, comme 0.5.0) : la validation sur artefact publié est repoussée à la mise en production, consigné |
| Cache et persistance | PASS — aucune table ; repli sur l'instantané EXP-05 |
| i18n 3 dossiers | PASS — §F |
| États d'écran | PASS — chargement, squelette `PENDING`, indisponible, erreur, retry, 404, offline, retour, accessibilité |
| Attribution | PASS — vue Default conservée, répétée dans le panneau |
| Figma `0:1` | PASS — `890:4537`, `912:5260`, `890:4758` ; écarts § spec |
| Tests et gates | PASS — §G |

## Couverture des FR

| FR | Comment | § |
|---|---|---|
| FR-001 entrée (anonyme compris) | `QuizCard.onQuizClick`, 3 racines, `AppShell` | A |
| FR-002 écran | `QuizDetailScreen` | D |
| FR-003 images servies par l'API | `SpeciesDetailCard`, `QuizDetail` | C, D |
| FR-004 panneau | `ObservationImageCard`, `observationRows` | D |
| FR-005 pays localisé | `LocaleFormatter` expect/actual | E |
| FR-006 favori | `FavoriteRepository` réutilisé | B |
| FR-007 bouton | `onPlayClick` | D |
| FR-008 hors ligne | `DefaultQuizDetailRepository` | B |
| FR-009 états | composants du feed | D |
| FR-010 SDK | `QuizDetailRemoteDataSource`, `libs.versions.toml` | B, G |
| FR-011 i18n | | F |
| FR-012 cache taxon lecture seule | aucune écriture | B |
| FR-013 valeurs sources | `observationRows` | D, E |
| FR-014 relances `PENDING` | `QuizDetailViewModel` | C |

## Project Structure

```text
specs/006-detail-quiz/ : spec.md, plan.md (ce fichier) ; tasks.md à écrire en phase tasks

shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/quiz-detail/domain/{QuizDetail,SpeciesObservation,QuizDetailRepository,QuizDetailMappers}.kt   # NOUVEAU
├── features/quiz-detail/data/{network/QuizDetailRemoteDataSource,repository/DefaultQuizDetailRepository}.kt # NOUVEAU
├── features/quiz-detail/presentation/{QuizDetailState,QuizDetailAction,QuizDetailViewModel,QuizDetailScreen}.kt   # NOUVEAU
├── features/quiz-detail/presentation/components/{SpeciesDetailCard,ObservationImageCard,InformationPanel,PlayButton}.kt  # NOUVEAU
├── features/quiz-detail/di/QuizDetailModule.kt                  # NOUVEAU (+ core/di/initKoin.kt)
├── core/i18n/LocaleFormatter.kt                                  # NOUVEAU (expect)
├── features/explore/presentation/feed/{FeedAction,FeedScreen}.kt # + OnQuizClick
├── features/explore/presentation/feed/components/QuizCard.kt     # + onQuizClick
├── features/search/presentation/search/{SearchAction,SearchScreen}.kt   # + OnQuizClick
├── features/favorites/presentation/{FavoritesScreen}.kt          # + onQuizClick
└── app/shell/{AppShell,AppNavigationBar,TopLevelDestination}.kt  # QuizDetailRoute (+ origin)
shared/src/androidMain/kotlin/…/core/i18n/LocaleFormatter.android.kt   # NOUVEAU (actual)
shared/src/iosMain/kotlin/…/core/i18n/LocaleFormatter.ios.kt           # NOUVEAU (actual)
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
shared/src/commonTest/…/features/quizdetail/*                         # §G
shared/src/iosTest/…/core/i18n/LocaleFormatterIosTest.kt              # NOUVEAU
gradle/libs.versions.toml                                             # 0.6.0
```

## Design

### A. Entrée et navigation (FR-001)

1. `QuizCard(quiz, isFavorite, onToggleFavorite, modifier, onQuizClick: () -> Unit = {})` : `Modifier.clickable` sur le conteneur ; le `FavoriteButton` (48 dp) consomme son propre clic (propagation Compose standard : test). KDoc « until the detail screen exists » mis à jour.
2. `FeedAction.OnQuizClick(quizId)`, `SearchAction.OnQuizClick(quizId)` ; `FeedScreenRoot`/`SearchScreenRoot`/`FavoritesScreenRoot` reçoivent `onQuizClick: (String) -> Unit` (motif `onFavoritesClick`) ; **ni les ViewModels ni leurs états ne changent** (navigation = effet d'UI).
3. `TopLevelDestination.kt` : `@Serializable data class QuizDetailRoute(val quizId: String, val origin: DetailOrigin)` avec `enum class DetailOrigin { Explore, Search, Favorites }` (**première route à argument** du dépôt ; navigation-compose type-safe : `composable<QuizDetailRoute> { entry.toRoute<QuizDetailRoute>() }`).
4. **Onglet sélectionné** : le `NavHost` est **unique** pour tous les onglets (`AppShell`), et `AppNavigationBar` sélectionne par hiérarchie de route : sans traitement, le détail ne sélectionnerait **aucun** onglet. Règle : `QuizDetailRoute` sélectionne l'onglet de son `origin` (`Favorites` → Explorer, comme `FavoritesRoute`). Pousser le détail **sur la pile de l'onglet d'origine** (`navigate(QuizDetailRoute(...))`, sans `popUpTo`) ; `navigateToTab` conserve `saveState/restoreState` (un détail ouvert survit au changement d'onglet et se restaure).
5. `AppShell` : `composable<QuizDetailRoute> { QuizDetailScreenRoot(quizId, contentPadding = innerPadding, onBack = { nestedNav.popBackStack() }) }` ; bottom bar visible.

### B. Data et repli (FR-006, FR-008, FR-010, FR-012)

- `QuizDetailRemoteDataSource.getQuizDetail(id): QuizDetailOutcome` — via `apiClient.quizzes.getQuizDetail(id)` ; `safeCall` écrase les statuts : on lit le **statut HTTP** pour distinguer `Found(dto)`, `NotFound` (404), `Failure(kind)` (réseau/timeout/5xx).
- `QuizDetailMappers` : DTO → `QuizDetail(id, name, type, authorName?, isOfficial, species)` ; `QuizDetailSpecies(taxonId, scientificName?, vernacularName?, availability, observations)` ; `SpeciesObservation(id, imageUrl, attributionText, licenseType, creator?, rightsHolder?, eventDate, eventTime?, countryCode?, locality?, institutionCode?)`. Statut inconnu (valeur d'enum future) ⇒ `UNAVAILABLE` (jamais un crash). `QuizDetail.toQuiz()` produit le `Quiz` attendu par `FavoriteRepository.toggle` (nom, auteur, `isOfficial`, espèces avec la **première** image comme `imageUrl`/attribution/licence).
- `QuizDetailRepository.load(id): QuizDetailResult` = `Loaded(detail)` | `OfflineSnapshot(quiz)` | `NotFound` | `Error(kind)`. `DefaultQuizDetailRepository` : appel réseau ; sur échec réseau **et** si `favoriteRepository.observeFavoriteQuizzes().first()` contient l'id ⇒ `OfflineSnapshot` (rendu noms + images de l'instantané, **sans** panneau, bandeau `feed_offline`) ; sinon `Error`. **Aucune écriture** (`TaxonMetadataResolver`, Room) — test.
- Le cœur : `FavoriteRepository.favoriteIds` collecté par le ViewModel ; `toggle(detail.toQuiz())`.

### C. ViewModel, états et relances `PENDING` (FR-003, FR-014)

`QuizDetailState` : `Loading` | `Content(detail, pendingRetries: Int, isFavorite: Boolean)` | `Snapshot(quiz, isFavorite)` | `NotFound` | `Error(kind)`. `QuizDetailAction` : `OnRetry`, `OnToggleFavorite`, `OnPlayClick`, `OnBack`.

- Chargement initial → `repository.load`. Pour `Content`, si une espèce est `PENDING` et `pendingRetries < 3` : `delay(3 000)` puis re-`load` **silencieux** (pas de retour à `Loading`), l'état précédent est conservé si l'appel échoue (la boucle s'arrête). Fusion : la nouvelle réponse **remplace** l'ancienne (l'API est stable sur l'ordre/le choix des images). Après la 3ᵉ relance, toute espèce `PENDING` est **rendue** `UNAVAILABLE` (dérivation d'affichage, pas de mutation du domaine).
- La boucle vit dans `viewModelScope` (annulée à la sortie ; test) ; `OnRetry` repart de zéro. Aucune relance pour `UNAVAILABLE`.
- `OnPlayClick` → événement `ShowComingSoon` (snackbar) — **seul** point de branchement futur ; KDoc « Game epic hook ».

### D. Écran et composants (FR-002, FR-004, FR-007, FR-009, FR-013)

- `QuizDetailScreen` : `Scaffold` + `TopAppBar` medium (titre = nom ; supporting « Par {auteur} » / `OfficialBadge` / rien ; retour `ArrowLeft` ; action finale `FavoriteButton` seul — l'icône `97:2812` n'est pas rendue), ligne « N espèces », `LazyColumn` de `SpeciesDetailCard`, **bouton plein** `PlayButton` ancré en bas sur dégradé (`890:4578`) en tenant compte de la bottom bar (`contentPadding`). États `Loading`/`Error`+retry/`NotFound`(`detail_not_found` + retour)/`Snapshot` via les composables d'état du feed (déjà `internal`).
- `SpeciesDetailCard` : bloc noms de `QuizSpeciesCard` (repli `displayName` identique au feed) ; selon `availability` : `READY` ⇒ `LazyRow` d'`ObservationImageCard` ; `PENDING` ⇒ squelettes + `detail_images_loading` ; `UNAVAILABLE`/liste vide ⇒ `feed_image_unavailable`.
- `ObservationImageCard` : `var showInfo by rememberSaveable { mutableStateOf(false) }` (par carte) ; tap sur la carte bascule ; `contentDescription` localisé avec l'état dans l'action ; Default = image + `ImageAttribution` ; Information = `InformationPanel`.
- **`observationRows(observation, formatter): List<InfoRow>`** — **fonction pure** (testée) : `Creator(creator ?: rightsHolder, license)`, `Place(countryName?, locality?)` (sinon masquée), `Date(formatDate)`, `Time(formatTime)` quand `eventTime != null`, `Institution(institutionCode)` ; **chaque rangée est omise si sa donnée est absente/vide** ; zéro rangée ⇒ pas de panneau (le tap ne bascule pas).
- Icônes `CircleUserRound`, `Earth`, `Calendar`, `Clock4`, `Database` (+ chevron) : **à vérifier dans `icons-lucide` 1.1.0** à l'implémentation (précédent EXP-05 `Heart`) ; repli : tracé local dans `core/ui/icons`.

### E. Formateur de locale (FR-005, FR-013)

`expect object LocaleFormatter { fun countryName(isoCode: String): String?; fun formatDate(isoDate: String): String; fun formatTime(isoTime: String): String }` — `actual` Android : `java.util.Locale("", code).getDisplayCountry(Locale.getDefault())` (vide ⇒ `null`) ; date et heure via **`java.text`** (`DateFormat.getDateInstance(DateFormat.MEDIUM, loc)` et `SimpleDateFormat("HH:mm", loc)`), **instanciés par appel** car ces formateurs ne sont pas thread-safe ; **pas de `java.time`** (`minSdk 24` conservé, **pas de desugaring**) ; `actual` iOS : `NSLocale.currentLocale.displayNameForKey(NSLocaleCountryCode, code)`, `NSDateFormatter` (date/heure moyenne/courte). **Heure affichée = heure locale du lieu, secondes retirées** (`HH:mm`). Entrée invalide ⇒ valeur brute pour la date, `null`/omission pour pays/heure (jamais d'exception). L'injection (paramètre de `observationRows`) permet les tests communs avec un faux formateur.

### F. i18n (FR-011)

Clés EN / FR dans les **3 dossiers** : `detail_action_start` (Start a game / Lancer une partie), `detail_species_count` (`%1$d species` / `%1$d espèces`, pluriel), `detail_coming_soon` (Coming soon / Bientôt disponible), `detail_images_loading` (Loading images… / Chargement des images…), `detail_not_found` (This quiz is no longer available. / Ce quiz n'est plus disponible.), `detail_info_show` / `detail_info_hide` (Show information / See the image again ; Voir les informations / Revoir l'image), `detail_info_title` (Information / Informations), `detail_cd_back` (réutilise `favorites_cd_back` si identique). Réutilisées : `feed_image_unavailable`, `feed_cd_favorite`/`_remove`, `feed_error*`, `feed_retry`, `feed_offline`, `feed_loading`. Libellés d'auteur : réutiliser la clé « Par {auteur} » de `QuizCard` si elle existe.

### G. SDK, tests, gates (FR-010)

`plantaludum-apiSdk = "0.6.0"` (`gradle/libs.versions.toml`) ; développement via `includeBuild("../api/sdk")` après régénération côté api ; **publication GitHub Packages différée** (aucun `release.sh`). Le détail ne compile qu'une fois l'API/SDK 0.6.0 disponibles localement : l'ordre §Ordre d'exécution le prévoit.

| Couche | Test | Cas |
|---|---|---|
| UI pure | `ObservationRowsTest` | 4 rangées pleines ; chaque rangée absente masquée ; zéro rangée ⇒ liste vide ; pays inconnu masqué ; heure absente jamais « --:-- » |
| Domaine | `QuizDetailMappersTest` | DTO → domaine ; statut inconnu ⇒ `UNAVAILABLE` ; `toQuiz()` (1ʳᵉ image, `isOfficial`, auteur) |
| Data | `QuizDetailRemoteDataSourceTest` (`MockEngine`) | 200 / 404 (`NotFound`) / 5xx / timeout / réseau ; aucun paramètre ; chemin `/quizzes/{id}/detail` |
| Data | `DefaultQuizDetailRepositoryTest` | réseau OK ; hors ligne + favori ⇒ `OfflineSnapshot` ; hors ligne + non-favori ⇒ `Error` ; **aucune écriture** (faux DAO strict) |
| ViewModel | `QuizDetailViewModelTest` (temps virtuel) | chargement ; `PENDING` ⇒ 3 relances à 3 s puis rendu indisponible ; arrêt à `READY` ; arrêt à la sortie (scope annulé) ; échec réseau en relance ⇒ état conservé, plus de relance ; `OnRetry` ; 404 ; toggle favori (store partagé, anonyme sans réseau) ; `OnPlayClick` ⇒ un seul événement |
| Navigation/UI | `QuizCardClickTest` (si le dépôt a des tests Compose) sinon test de propagation sur fonctions pures | le cœur ne navigue pas ; le corps navigue |
| Locale (`commonTest` + JVM hôte) | `LocaleFormatterAndroidTest` | pays en `fr`/`en` ; code invalide ; date/heure |
| Locale (`iosTest`) | `LocaleFormatterIosTest` | idem côté iOS |
| Non-régression | `FeedViewModelTest`, `SearchViewModelTest`, `FavoritesViewModelTest` | assertions existantes intactes (seules les signatures d'écran changent) |

Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (obligatoire : seul à exécuter l'`actual` iOS), `./gradlew :androidApp:assembleDebug`.

## Validation sur appareil (reprise dans `quickstart.md`, phase tasks)

| # | Scénario |
|---|---|
| V1 | Anonyme : tap sur une carte Explorer → détail complet ; retour ⇒ même position |
| V2 | Idem depuis Rechercher et depuis l'écran favoris ; onglet sélectionné correct (Explorer/Rechercher/Explorer) |
| V3 | Quiz seedé : 3 images/espèce ; tap image ⇒ panneau (4 rangées si données) ; re-tap ⇒ image ; attribution visible |
| V4 | Quiz avec *Lotus corniculatus* (jamais rafraîchi) : squelette puis images (≤ 3 relances) ; quitter l'écran en cours ⇒ plus d'appels |
| V5 | Occurrence sans heure / sans localisation : rangées absentes, pas de trou |
| V6 | Pays dans la langue de l'appareil (FR/EN) ; localisation non traduite |
| V7 | Cœur : toggle depuis le détail, cohérent avec les listes ; anonyme sans réseau |
| V8 | Hors ligne : détail d'un favori (instantané + bandeau) ; non-favori (erreur + retry) |
| V9 | Quiz rendu privé entre-temps ⇒ 404 ⇒ message + retour |
| V10 | « Lancer une partie » ⇒ snackbar ; aucune navigation |
| V11 | TalkBack, thèmes clair/sombre, changement d'onglet depuis le détail puis retour |
| V12 | Espèce sans noms (taxon non enregistré, ids factices des seeders) ⇒ repli `displayName`, « image indisponible » |

## Risques

| Risque | Mitigation |
|---|---|
| API/SDK 0.6.0 non déployés ⇒ l'écran ne charge pas | ordre d'exécution (API d'abord) ; **déployer l'API avant l'app** (comme EXP-05) |
| Latence du premier détail d'un quiz froid (≤ ~5 s) | squelettes, relances silencieuses ; aucune attente bloquante au-delà d'une requête |
| Boucle de relances / appels orphelins | plafond 3, annulation par `viewModelScope`, tests |
| Aucun onglet sélectionné pour une route à argument | `origin` explicite + test de sélection |
| `safeCall` écrase les statuts (404 vs erreur) | lecture du statut dans la data source (précédent `FavoriteRemoteDataSource`) |
| Icônes Lucide manquantes | vérification + repli local |
| Formatage date/heure divergent entre plateformes | `expect/actual` + tests des deux côtés ; format moyen/court natif |
| Détail non en cache hors ligne (non-favori) | assumé (consultation réseau-d'abord) ; hors périmètre |

## Stratégie de branches et commits

Branche `feat/exp-04-detail-quiz`. Commits : `feat(i18n): add locale-aware country, date and time formatting` ; `feat(quiz-detail): load a quiz detail from the api` ; `build(deps): bump plantaludum api sdk to 0.6.0` ; `feat(explore): open the quiz detail from a quiz card` ; `feat(quiz-detail): add the quiz detail screen` ; `docs(exp-04): …`. `git add` par chemins explicites ; aucun commit sans gate verte ; aucun commit en phase plan.

## Ordre d'exécution

1. `LocaleFormatter` + `observationRows` (pur, indépendant de l'API) + tests.
2. Domaine, mappers, data source, repository (contre le SDK 0.6.0 local dès que l'API en a produit la régénération — **dépend de la tranche API §G**).
3. ViewModel (relances) + tests en temps virtuel.
4. Écran, composants, i18n, route, `QuizCard.onQuizClick`, 3 écrans d'entrée.
5. Gates, validation V1..V12.
6. Flow-back : `specs/001` (FR-013), `002`, `005`, KDoc `QuizCard`.

## Choix contestables — **à valider en revue de plan**

- **C-M1 — Relances côté client (≤ 3 × 3 s) tant que `PENDING`** plutôt qu'attente longue côté serveur ou poll illimité (cohérent avec le budget serveur de 4 s, C-A1 api).
- **C-M2 — Route `QuizDetailRoute(quizId, origin)`** (onglet d'origine explicite) plutôt que d'inférer l'onglet depuis `previousBackStackEntry`.
- **C-M3 — Formateur de locale `expect/actual`** (pas de `kotlinx-datetime`, pas de CLDR embarqué) ; heure sans secondes.
- **C-M4 — Aucune relance pour `UNAVAILABLE`** (la garde serveur la rendrait inutile pendant 30 j / 1 h).
- **C-M5 — Une observation = une carte image** (3 max) ; les images d'une même observation au-delà de la première ne sont pas montrées (alignement API C-A7).
- **C-M6 — Le repli hors ligne ne montre pas le panneau** (instantané non enrichi) plutôt que d'élargir `speciesJson` (EXP-05 reste inchangé).
- **C-M7 — Espèces sans noms** : repli identique au feed, sans libellé « inconnu » dédié.
