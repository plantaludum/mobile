# Tasks: 009-creer-quiz-recherche-especes — Langue de l'appareil, images progressives, écran de sélection épuré (mobile)

**Input**: Design documents from `specs/009-creer-quiz-recherche-especes/`

**Prerequisites**: `spec.md` (**Approved**, Q1..Q12 du 2026-12-14 ; amendée par la checklist : §Maquette, 1 photo), `plan.md` (**Amended 2026-12-14**, approuvé par le lead puis amendé selon M-1..M-10, § Amendements), `checklists/requirements.md` (phase checklist du 2026-12-14 : 14 FR couvertes par un test, une gate ou une validation appareil). **Dépendance contractuelle** : la tranche `api` (`T519–T538`) livre le contrat et régénère le SDK **0.9.0** en T536 ; M1–M4 n'en ont pas besoin, **M5–M6 et la validation appareil (gate 6) en dépendent**. Aucune branche créée ici ; la branche `feat/009-creer-quiz-recherche-especes` part de `main` en phase implement. **Aucun merge ni push : accord de l'utilisateur requis.**

**Prérequis hors lot 009 — à ne pas transformer en tâche** : le commit par l'utilisateur des **6 fichiers non commités** (3 de build + 3 `LocaleFormatter`) est l'**étape 0 de M3** (checklist M-1, plan §Constraints). M3 repart d'un `main` qui les contient et n'ajoute que la ligne DataStore ; si le commit n'est pas fait au moment de M3, **demander à l'utilisateur avant d'éditer le fichier de build** — ne jamais écraser sa modification. Ces fichiers ne sont pas ouverts en écriture dans ce lot.

**Risque/blocage hors lot 009 — à ne pas transformer en tâche** : la gate `./gradlew :shared:iosSimulatorArm64Test` est **actuellement bloquée par `SharedCommonTest.gbifOccurrenceTest`** (smoke test qui fait un vrai appel réseau à GBIF ; le runtime iOS 26.5 rejette la chaîne TLS renouvelée le 2026-11-29). La décision de déblocage est en cours côté lead. Consigner l'échec préexistant à chaque run iOS, **ne pas le réparer ici** (aucun fichier GBIF touché), ne pas le compter comme échec du lot.

**Feature**: tranche `mobile` de l'épic « Créer un Quiz » (Linear **PLANT-48** langue de l'appareil, **PLANT-65** noms d'abord/images ensuite, **PLANT-69** écran épuré). Le tag BCP 47 brut est posé par un plugin Ktor à chaque requête (la correspondance ISO 639-3 reste côté API) ; les noms en cache sont rafraîchis par marqueur de langue (Room v5 → v6) ; la recherche affiche les noms seuls puis agrandit les cartes quand les images arrivent (relances bornées 1/2/3/3 s) ; l'écran de sélection devient search bar seule + toggle « Photo » mémorisé, navigation bar masquée sur création et sélection. SDK **0.9.0** par `includeBuild("../api/sdk")`, **aucune release ni publication**.

**Tests**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`, temps virtuel), tests Room existants. **Aucune infra de test Compose dans le dépôt** : le rendu (carte qui grandit, search bar, toggle, insets, clavier, retour) est prouvé par **validation appareil** + revue du diff ; les états, la data, la langue et la préférence sont testés en `commonTest`. Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (blocage préexistant ci-dessus), `./gradlew :androidApp:assembleDebug`, parité i18n des 3 dossiers.

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (**T519–T538**) vivent dans `api/specs/009-creer-quiz-recherche-especes/tasks.md`.

**Numérotation**: dernier ID réellement utilisé : **T518** (REF-01). Cette tranche occupe **T519–T538** côté api, **T539–T556** côté mobile. **Aucun ID réutilisé.**

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (noms dans la langue de l'appareil), US2 (noms d'abord, images ensuite), US3 (écran épuré)
- **Chemins**: relatifs à `mobile/` ; le dossier KMP s'écrit entre backticks (`features.\`species-select\``).
- **Gate de lot** : `./gradlew :shared:testAndroidHostTest` ; un commit par lot vert ; `git add` par chemins explicites.
- Les cases restent **non cochées** : cette phase `tasks` n'écrit ni code, ni test, ni branche, ni commit.

**Hors périmètre rappelé** : aucune tâche de release, de tag ou de publication du SDK (app non déployée ; `includeBuild` local uniquement) ; aucun merge ni push ; aucun choix manuel de langue, galerie multi-photos, tri/filtres ni route HTTP ad hoc.

## Couverture FR → tâches

| FR | Tâches |
|---|---|
| FR-001 `expect/actual` `getSystemLanguageTag()`/`getSystemLanguage()` | T540 |
| FR-002 `Accept-Language` à chaque requête, client Plantaludum seul | T541 |
| FR-003 fraîcheur du cache liée à la langue (Room v6, marqueur demandé) | T542, T543 |
| FR-004 aucun repli de langue côté app, KDoc corrigé, test dédié | T548 |
| FR-005 carte sans placeholder, 1 photo avec attribution | T552 |
| FR-006 relances groupées 1/2/3/3 s, annulation, jamais de retrait | T548, T549, T550, T551 |
| FR-007 scroll remis en haut au nouveau terme uniquement | T550, T551 |
| FR-008 en-tête : search bar seule, indicateur fin, « quiz complet » | T545, T552, T553 |
| FR-009 toggle « Photo » actif par défaut, mémorisé, coupé = rien chargé | T544, T550, T551 |
| FR-010 nav bar masquée sur les 2 routes, insets/clavier gérés | T546 |
| FR-011 recherche et previews via le SDK généré, aucune route ad hoc | T547, T549 |
| FR-012 i18n 3 dossiers, chaînes mortes retirées | T553 |
| FR-013 états d'écran conservés, sélections survivantes | T550, T551 |
| FR-014 tests + gates (`testAndroidHostTest`, `iosSimulatorArm64Test`, `assembleDebug`) | T539, T554, T555 |

## Constats de la checklist intégrés

| Constat | Traitement en tâches |
|---|---|
| **M-1** (coordination, hors lot) | **Prérequis hors 009** ci-dessus : commit utilisateur des 6 fichiers non commités = étape 0 de M3 ; T544 ne touche le fichier de build qu'après vérification, sinon demande à l'utilisateur. |
| **M-2** (writer du marqueur) | T543 : `RoomQuizLocalDataSource` (`TaxonMetadata.toEntity(now)`) est le **seul writer** de `TaxonEntity.vernacularLanguage` ; `QuizCacheMapper` lit en lecture seule, le résolveur n'écrit rien. |
| **M-3** (FR-004 sans preuve) | T548 : KDoc de `SpeciesCandidate.displayName` corrigé + `SpeciesCandidateTest` (`vernacularName` vide ⇒ nom scientifique ; nom anglais reçu sur appareil allemand affiché tel quel, aucune substitution). |
| **M-4** (cas de fraîcheur manquant) | T543 : `TaxonMetadataResolverTest` ajoute « entrée écrite sous `de` avec un nom anglais servi ⇒ fraîche pour `de`, périmée pour `fr` » — preuve que le marqueur est la langue **demandée**, pas celle du nom servi. |
| **M-5** (i18n) | T553 : retraits figés (`select_title`, `select_instruction`, `<plurals> select_remaining_slots`) ; **`feed_image_unavailable` gardée** (feed et détail) ; `remainingSlots` reste dans l'état pour le plafond. |
| **M-6** (maquette, 1 photo) | T552 : une seule photo pleine largeur, galerie horizontale hors périmètre ; `SpecieCard` ne rend la zone photo que si `showPhotos && photo != null && onError` réussi. |
| **M-7** (forme) | En-tête du plan aligné en `Amended 2026-12-14` ; `/speckit.analyze` final en T556. |
| **M-8** (constantes) | T548 : réutiliser `SPECIES_PAGE_SIZE`, `SPECIES_MIN_TERM_LENGTH`, `SPECIES_DEBOUNCE_MILLIS`, `SPECIES_MAX_QUERY_LENGTH` ; seule `SPECIES_PREVIEW_RETRY_DELAYS_MILLIS` est nouvelle. |
| **M-9** (défauts couplés) | T549 : le repository envoie **toujours** `includePreview` explicitement ; toggle `true` ici et `includePreview=true` côté API évoluent ensemble (noté dans les deux flow-backs). |
| **M-10** (preuve appareil) | T547 puis T555 : gate 6 **après** le SDK 0.9.0 livré par T536 ; M1–M4 avant SDK, M5–M6 après. |

---

## Phase 1: Setup (avant SDK)

- [x] T539 [mobile] **Préalable de tranche** : vérifier `git status --porcelain` — **ne pas ouvrir en écriture** les 6 fichiers non commités de l'utilisateur (3 build + 3 `LocaleFormatter`) ; seuls les artefacts de `specs/009-…/` sont à committer, **jamais `.specify/` ni les fichiers de l'utilisateur**. Créer `feat/009-creer-quiz-recherche-especes` depuis `main@5d8df7e` ; committer `specs/009-creer-quiz-recherche-especes/` (spec, plan, checklist, ce fichier) par chemins explicites. Baseline : `./gradlew :shared:testAndroidHostTest`. Vérifier `includeBuild("../api/sdk")` actif (SDK encore 0.8.0 à ce stade), **aucune dépendance Gradle ajoutée ici**, **aucune migration Room hors v6 (T542)**, **aucun fichier GBIF touché**. Consigner l'échec préexistant `gbifOccurrenceTest` côté iOS s'il se reproduit (blocage hors lot). *(plan §Technical Context/§Gates ; constitution ; M-1/M-7)*

**Checkpoint** : branche créée depuis `main`, baseline Android verte, fichiers non commités intacts, blocage iOS identifié comme préexistant.

---

## Phase 2: M1 — Langue de l'appareil et en-tête (US1, Priority P1) 🎯 — avant SDK

**Goal** : le tag BCP 47 de l'appareil posé à chaque requête Plantaludum, sans table de correspondance côté app.

- [x] T540 [US1] [mobile] **`core/i18n/SystemLanguage.kt`** (NOUVEAU) : `expect fun getSystemLanguageTag(): String`, `expect fun getSystemLanguage(): String` et `fun interface DeviceLanguage { fun tag(): String }` injectable (Koin `single { DeviceLanguage(::getSystemLanguageTag) }`). Actuals : Android `Locale.getDefault().toLanguageTag()`/`.language` (conversion `in`/`iw`, langue par app Android 13) ; **iOS `NSLocale.preferredLanguages.firstOrNull()`**, repli `"en"` — **jamais `NSLocale.currentLocale`**, limitée aux localisations EN/FR du bundle (KDoc de l'actual). `getSystemLanguage()` = sous-étiquette primaire du tag, règle commune en `commonMain`. `SystemLanguageTest` : primaire de `zh-Hans-CN` ⇒ `zh`, `nb-NO` ⇒ `nb` ; tag non vide sur Android host et simulateur iOS (revue de l'actual au diff pour `preferredLanguages`). Gate : `./gradlew :shared:testAndroidHostTest` (+ `iosSimulatorArm64Test` en gate 2, blocage préexistant noté). *(plan §A ; FR-001 ; constitution §Ressources/i18n)*

- [x] T541 [US1] [mobile] **`AcceptLanguagePlugin`** (NOUVEAU) : `core/data/AcceptLanguagePlugin.kt` — `createClientPlugin("AcceptLanguage") { onRequest { request, _ -> if (HttpHeaders.AcceptLanguage !in request.headers) request.headers[HttpHeaders.AcceptLanguage] = tag() } }`, installé dans le `configure` de `ApiClient` — **évalué à chaque requête**, client Plantaludum seul (le client GBIF de l'onboarding est une autre instance). Remplace l'en-tête Darwin par défaut de NSURLSession. Une seule langue envoyée (OQ8) ; l'API fait la correspondance et le repli. `AcceptLanguagePluginTest` (MockEngine) : en-tête posé, **réévalué entre deux appels** (fournisseur qui change), en-tête explicite conservé. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §A ; FR-002 ; OQ8)*

**Checkpoint** : le tag est posé et réévalué, aucun `400` serveur attendu sur l'en-tête (preuve API T520/T523).

---

## Phase 3: M2 — Fraîcheur du cache selon la langue (US1, Priority P1) 🎯 — avant SDK

- [x] T542 [US1] [mobile] **Room v6** : `core/database/quiz/TaxonEntity.kt` gagne `vernacularLanguage: String?` (langue **demandée** au moment de l'écriture) ; `core/database/{PlantaludumDatabase,DatabaseMigrations}.kt` — `version = 6`, `MIGRATION_5_6` = `ALTER TABLE taxon ADD COLUMN vernacularLanguage TEXT` (null ⇒ périmé pour toute langue, une fois après mise à jour), schéma exporté v6. Test migration 5 → 6 : colonne ajoutée, lignes conservées, marqueur nul. **Aucun moteur de synchronisation** : Room reste un cache. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §B ; FR-003 ; constitution §Cache)*

- [x] T543 [US1] [mobile] **Writer, résolveur et snapshot** : `features/explore/domain/TaxonMetadata.kt` gagne `vernacularLanguage` (**M-2**) ; `features/explore/data/local/RoomQuizLocalDataSource.kt` — `TaxonMetadata.toEntity(now)` est le **seul writer** de `TaxonEntity` et écrit la langue demandée ; `QuizCacheMapper.toTaxonMetadata()` la relit (lecture seule) ; `QuizSpeciesDtoOut.toTaxonMetadata(now, language)` pose la langue demandée sur une entrée réseau (**jamais** la langue du nom servi, qui peut être l'anglais en repli). `TaxonMetadataResolver` reçoit la langue courante en paramètre et **n'écrit rien** : `fresh = now < cachedAt + ttl && cached.vernacularLanguage == currentLanguage` ; règle « périmée sans taxon dans la réponse ⇒ servie périmée » conservée (**hors ligne, anciens noms affichés**). Snapshot des favoris reconstruit par `likedPage`/`rememberSnapshots` sans changement de schéma. `TaxonMetadataResolverTest` (étendu) : même langue ⇒ servie ; autre langue ⇒ rafraîchie ; `null` ⇒ rafraîchie ; périmée sans taxon ⇒ servie ; **cas M-4** (`de` + nom anglais servi ⇒ fraîche pour `de`, périmée pour `fr`). `FavoriteRepositoryTest` étendu : snapshot reconstruit avec les nouveaux noms. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §B ; FR-003 ; M-2/M-4)*

**Checkpoint** : un changement de langue invalide les noms en ligne dans feed, recherche, détail et favoris ; hors ligne les anciens noms restent.

---

## Phase 4: M3 — Préférence « Photo » (US3, Priority P2) 🎯 — avant SDK, **prérequis M-1**

- [x] T544 [US3] [mobile] **Prérequis hors lot puis `UserPreferences`** : **vérifier d'abord** que le commit utilisateur des 6 fichiers non commités est sur `main` ; sinon **demander à l'utilisateur avant d'éditer `shared/build.gradle.kts`** (M-1, hors 009 — ne pas écraser ses lignes). Ensuite : déclarer `androidx.datastore:datastore-preferences-core` dans `gradle/libs.versions.toml` et l'ajouter en `commonMain` de `shared/build.gradle.kts` (**une seule ligne ajoutée**, version KMP compatible Kotlin 2.4 choisie à l'implement) ; `core/preferences/UserPreferences.kt` (`val showSpeciesPhotos: Flow<Boolean>` défaut `true`, `suspend fun setShowSpeciesPhotos(Boolean)`) et `DataStoreUserPreferences.kt` (`PreferenceDataStoreFactory.createWithPath` via okio, `single` Koin) ; `expect fun dataStorePath(): String` avec actuals `DataStorePath.android.kt` (`filesDir/plantaludum.preferences_pb`, contexte via Koin) et `DataStorePath.ios.kt` (`NSDocumentDirectory`). Préférence d'appareil : **non effacée à la déconnexion** (OQ10). `UserPreferencesTest` : défaut `true`, écriture relue sur fichier temporaire. Gate : `./gradlew :shared:testAndroidHostTest` + `assembleDebug` (version DataStore). *(plan §C ; FR-009 ; OQ10 ; M-1)*

**Checkpoint** : la préférence survit aux sessions, le fichier de build de l'utilisateur est préservé (une ligne ajoutée seulement après son commit).

---

## Phase 5: M4 — Structure de l'écran épuré (US3, Priority P1) 🎯 — avant SDK

- [x] T545 [P] [US3] [mobile] **`PlantaludumSearchBar` extraite** : `core/ui/components/PlantaludumSearchBar.kt` (NOUVEAU) — signature `PlantaludumSearchBar(query, onQueryChange, placeholder, contentDescription, modifier, interactionSource)`, extraite **sans changement visuel** de `features/search/.../components/QuizSearchBar.kt` (pilule 56 dp, rayon 28, `surfaceContainerHigh`, loupe, focus, bouton effacer conservé **OQ7** malgré la maquette) ; `QuizSearchBar` devient un simple appel avec ses propres chaînes. La sélection utilise `select_search_label` (« Nom scientifique ou vernaculaire »), sans nouvelle chaîne. Gate : `./gradlew :shared:testAndroidHostTest` (non-régression `SearchViewModelTest`). *(plan §E ; FR-008 ; OQ7 ; M-6)*

- [x] T546 [P] [US3] [mobile] **Navigation bar masquée et insets** : `app/shell/AppShell.kt` — `bottomBar = { if (showsNavigationBar(currentDestination)) AppNavigationBar(...) }` avec `HIDDEN_NAV_ROUTES = [CreateQuizRoute, SpeciesSelectRoute]` (fonction pure testée) ; `EXPLORE_PUSHED_ROUTES` conservé pour la sélection d'onglet au retour. Sans barre, `innerPadding` bas = inset système : `CreateQuizScreen.kt` pose `consumeWindowInsets(contentPadding)` puis `imePadding()` sur la barre d'action, et `windowInsetsPadding(WindowInsets.statusBars)` en haut ; même traitement sur l'écran de sélection (T552). Test de la fonction pure : faux sur les 2 routes, vrai ailleurs. **Validation appareil V (T555)** : gestes/3 boutons Android, indicateur d'accueil et clavier iOS. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §F ; FR-010)*

**Checkpoint** : composant partagé sans régression visuelle, barre absente des deux écrans, insets 008 non régressés.

---

## Phase 6: M5 — Données et ViewModel (US2/US3, Priority P1) 🎯 — **après SDK 0.9.0 (T536)**

- [x] T547 [mobile] **SDK 0.9.0** : `gradle/libs.versions.toml` — `plantaludum-apiSdk = "0.9.0"` (bump explicite ; `includeBuild("../api/sdk")` déjà actif). Prouver la substitution : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` ⇒ **`0.9.0 -> project :sdk`**. Vérifier `TaxaApi.searchTaxons(q, page, size, excludeTaxonIds, includePreview, acceptLanguage?)` et `ObservationsApi.getTaxaPreviews(taxonIds)`, ~~`ObservationsAvailability` partagé~~ **(écart, plan §Implémentation : une énumération générée par modèle, mêmes valeurs)**. **Aucune release, aucun tag, aucune publication** ; ne pas consommer les previews avant T536 (api). *(plan §Summary/§Technical Context ; FR-011/FR-014 ; M-10)*

- [x] T548 [US2] [mobile] **Domaine `species-select` étendu** : `features/species-select/domain/SpeciesSearchRepository.kt` — `enum class PreviewStatus { READY, PENDING, UNAVAILABLE }` ; `SpeciesCandidate.previewStatus` ; `search(term, excluded, page, includePreview)` ; `suspend fun previews(taxonIds): Result<List<SpeciesPreview>, SpeciesSearchError>` avec `SpeciesPreview(taxonId, status, photo?)`. **Réutiliser les constantes existantes** `SPECIES_PAGE_SIZE`, `SPECIES_MIN_TERM_LENGTH`, `SPECIES_DEBOUNCE_MILLIS`, `SPECIES_MAX_QUERY_LENGTH` (**M-8**, aucune redéclaration) ; seule `SPECIES_PREVIEW_RETRY_DELAYS_MILLIS = [1000, 2000, 3000, 3000]` est nouvelle, à côté des autres. **FR-004/M-3** : KDoc de `displayName` remplacé par « the vernacular name the API served for the device language, else the scientific name » — aucun code mobile ne choisit une langue ni ne lit un autre champ de nom. `SpeciesCandidateTest` : `vernacularName` nul/blanc ⇒ `scientificNameFull` ; nom anglais reçu sur appareil allemand ⇒ affiché tel quel. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §D ; FR-004/FR-006 ; M-3/M-8)*

- [x] T549 [US2] [mobile] **Repository par défaut** : `DefaultSpeciesSearchRepository.kt` — `TaxaApi.searchTaxons(..., includePreview)` avec **`includePreview` toujours explicite** (**M-9**, défauts découplés) ; `ObservationsApi.getTaxaPreviews(taxonIds)` en lots de **≤ 5** ids (borne serveur 20, non atteinte) ; statut inconnu du SDK ⇒ `UNAVAILABLE` ; erreurs typées conservées (`Network`/`Server`/`Validation`/`Auth`/`Unknown`, `CancellationException` relancée). Aucune route HTTP ad hoc, aucun DAO. `SpeciesSearchRepositoryTest` étendu : `includePreview` transmis (true et false), mapping des statuts (inconnu ⇒ `UNAVAILABLE`), `previews()` avec `taxonIds` répétés, erreurs. Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §D ; FR-006/FR-011 ; M-9)*

- [x] T550 [US2] [mobile] **`SpeciesSelectState` et `SpeciesSelectViewModel`** : `+ showPhotos: Boolean`, `+ resultsGeneration: Int` (incrémenté à l'application de la **première** page d'un terme) ; `remainingSlots` reste interne au plafond (plus d'affichage à l'écran). Le ViewModel collecte `userPreferences.showSpeciesPhotos` : **coupure** ⇒ annuler les jobs de previews, `includePreview=false` pour les pages suivantes, photos masquées (cartes conservées) ; **réactivation** ⇒ relance de la page 0 du terme courant (`resultsGeneration++` ⇒ retour en haut), sélection conservée (OQ9). **Relances** : après chaque page, si `showPhotos` et des items `PENDING`, un job lié au `requestToken` attend `[1000, 2000, 3000, 3000]` ms et appelle `previews(idsPending)` à chaque pas **(écart, plan §Implémentation : jobs non liés au `requestToken`, annulés quand un terme est recherché ; après un échec, le pas suivant a lieu)** ; fusion par `taxonId` (photo + statut remplacés, **jamais retrait ni réordonnancement**) ; fin dès qu'il n'y a plus de `PENDING` ; après le 4ᵉ pas les restants passent `UNAVAILABLE` ; échec réseau d'un pas ⇒ ignoré silencieusement, pas de pas suivant. Un job par page (pages suivantes comprises), tous annulés au changement de terme (token), à la coupure du toggle et par `viewModelScope`. États 008 conservés (debounce, seuil 2, token, pages de 5, erreurs non destructives). Gate : `./gradlew :shared:testAndroidHostTest`. *(plan §D ; FR-006/FR-007/FR-009/FR-013 ; M-8/M-9/M-10 ; OQ9)*

- [x] T551 [US2] [mobile] **`SpeciesSelectViewModelTest` étendu** (temps virtuel, repository fake) : relances 1/2/3/3 s, arrêt sans `PENDING`, abandon après 4 ⇒ `UNAVAILABLE`, ordre et sélection conservés ; annulation au nouveau terme et à la coupure du toggle ; toggle off ⇒ `includePreview=false` et **aucune relance** ; toggle on ⇒ page 0 relancée, `resultsGeneration++`, sélection gardée ; **load-more ne touche pas `resultsGeneration`** ; échec d'une relance silencieux ; états 008 non régressés (invitation, chargement, vide, erreur + réessayer, erreur de page suivante), sélection survivant aux erreurs et aux nouvelles recherches ; `401` ⇒ `Auth` (session), jamais page vide. Gate : `./gradlew :shared:testAndroidHostTest --tests "*SpeciesSelectViewModelTest"`. *(plan §Tests ; FR-006/FR-007/FR-009/FR-013/FR-014)*

**Checkpoint** : les images arrivent sans déplacer la première carte visible ; la liste revient en haut au seul nouveau terme ; le toggle est mémorisé et coupe tout chargement.

---

## Phase 7: M6 — Écran, i18n et clôture (US2/US3) — **après SDK 0.9.0**

- [x] T552 [US2] [mobile] **`SpeciesSelectScreen` épuré et `SpecieCard`** : mise en page `469:6166` — plus d'app bar : `WindowInsets.statusBars` en haut ; `PlantaludumSearchBar` (marges 16) ; `LinearProgressIndicator` fin (2 dp) sous la barre quand `isLoading` ; `PhotoToggle` (`OutlinedIconToggleButton`/`FilterChip` outline, icône image, 48 dp, `Role.Switch`, `stateDescription` i18n) ; `LazyColumn` (`key = taxonId`) ; barre « Ajouter » / « Annuler » en bas ; message `select_quiz_full` au-dessus des boutons quand `isAtCapacity` (le compteur `select_remaining_slots` disparaît de l'écran). `SpecieCard` : zone photo rendue **seulement** si `showPhotos && photo != null && chargement Coil réussi` (`onError` ⇒ zone retirée) — **une seule photo pleine largeur**, aucun placeholder, aucun texte ni indicateur pour `PENDING`/`UNAVAILABLE` ; `ImageAttribution` sur la photo. Scroll : `LaunchedEffect(state.resultsGeneration) { listState.scrollToItem(0) }` ; page suivante, arrivée d'images et coupure du toggle ne changent pas `resultsGeneration` ; clés stables pour garder la carte visible en place. Retour : système + « Annuler » (inchangés). **Aucune infra Compose** : rendu, TalkBack, insets et clavier = **validation appareil T555** + revue du diff. Gate : `./gradlew :shared:testAndroidHostTest` + `assembleDebug`. *(plan §E ; FR-005/FR-007/FR-008/FR-010 ; M-6)*

- [x] T553 [P] [mobile] **i18n (3 dossiers)** : `shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml` — ajouter `select_photo_toggle` (« Photo »), `select_photo_toggle_on` / `select_photo_toggle_off` (état lecteur d'écran), `select_quiz_full` (« Quiz complet »). Retirer des 3 dossiers (liste fermée **M-5**, usages vérifiés) : `select_title`, `select_instruction`, le `<plurals>` `select_remaining_slots`. **Garder `feed_image_unavailable`** (utilisé par le feed, le détail et — jusqu'à T552 — `SpecieCard`). `remainingSlots` reste dans l'état pour le plafond. Aucune chaîne ni nom d'espèce en dur. Gate 4 : script/grep de parité des 3 dossiers (aucune clé orpheline ni doublon). *(plan §G ; FR-008/FR-012 ; M-5)*

- [x] T554 [mobile] **Gates transverses** : (1) `./gradlew :shared:testAndroidHostTest` ; (2) `./gradlew :shared:iosSimulatorArm64Test` — **blocage préexistant `gbifOccurrenceTest` (TLS iOS 26.5) consigné, hors lot 009, non réparé ici** ; (3) `./gradlew :androidApp:assembleDebug` ; (4) parité i18n ; (5) `dependencyInsight` (`0.9.0 -> project :sdk`, catalogue cohérent `apiSdk` + `datastore`). Vérifier `git diff --stat` : **aucun fichier non commité de l'utilisateur modifié** (hors l'unique ligne DataStore ajoutée en T544 après son commit), aucune route HTTP ad hoc, aucun appel direct hors SDK, aucune migration hors v6, aucun `NSLocale.currentLocale`. Non-régression : `SearchViewModelTest`, `FeedViewModelTest`, `FavoritesViewModelTest`, `CreateQuizViewModelTest`, `QuizCreateRepositoryTest`. *(plan §Gates ; constitution §Tests et gates)*

- [ ] T555 [mobile] **NON FAITE, sautée sur décision utilisateur du 2026-12-14** (rien installé sur `emulator-5554`, car la migration Room v6 est sans retour ; aucun appareil ni simulateur iOS n'a été vérifié pour ce parcours). **Validation appareil (gate 6, après T536)** : jouer le parcours sur Android et iOS — appareil allemand ⇒ noms allemands, sinon anglais, sinon scientifique ; passage en français + rafraîchissement en ligne ⇒ feed, recherche, favoris en français ; `quelicot` ⇒ Coquelicot (preuve API T527) ; résultats sans image ⇒ cartes réduites aux noms, image qui arrive ⇒ carte agrandie **sans déplacer la première carte ni perdre la sélection** ; toggle « Photo » mémorisé après redémarrage, coupé ⇒ aucune photo demandée ; nav bar absente sur création et sélection, clavier et retour corrects (gestes/3 boutons Android, indicateur d'accueil iOS). **Hors ligne : anciens noms affichés.** Si aucun appareil n'est attaché, **marquer bloquée — ne pas cocher**. Gate 6 du plan. *(plan §Gates ; FR-004/FR-005/FR-008/FR-010 ; M-10)*

- [x] T556 [mobile] **Clôture et flow-back** : cocher les cases de `checklists/requirements.md` ; consigner §Implémentation (commits + SHAs, chiffres réels des gates, échec iOS préexistant, résultats des vérifications appareil, écarts) ; **flow-backs** : `specs/008-creer-quiz-selection-especes/` (barre visible, champ outlined, placeholder « Image indisponible », `ObservationsApi.getTaxonImages` inutilisé), `specs/007-creer-quiz/` (barre visible sur le formulaire), `specs/006-detail-quiz/` et `specs/005-quiz-favoris/` (noms dans la langue de l'appareil, fraîcheur du cache), et la note **M-9** (défauts couplés `includePreview`/toggle). Rappeler que le SDK 0.9.0 reste local (`includeBuild`), **aucune release**, et que le blocage iOS est hors lot. `/speckit.analyze` sans divergence critique/élevée ; **merge/push uniquement après le go de l'utilisateur**. *(plan §Flow-back/§Gates ; constitution II/IV)*

**Checkpoint final** : gates vertes (ou échec GBIF préexistant identifié), i18n paritaire, SDK 0.9.0 via `includeBuild`, validation appareil faite ou explicitement bloquée, aucun merge non décidé.

---

## Dependencies & Execution Order

- **Phase 1 (T539)** immédiate : sans branche ni baseline, les gates ne sont pas interprétables.
- **M1** : T540 → T541. **M2** : T542 → T543 (indépendante du SDK, peut démarrer en parallèle de M1). **M3** : T544 après le **commit utilisateur hors lot** ; indépendante du SDK. **M4** : T545/T546 `[P]` dès T539 (fichiers disjoints), avant T552.
- **Ordre sans SDK respecté** : M1 → M2 → M3 → M4, toutes avant T547, exactement comme le plan §Ordre des chantiers ; le prérequis M-1 est **hors 009** et ne compte pas comme tâche.
- **M5 (après T536 api)** : T547 (SDK) → T548 (types) → T549 (data) → T550 (état/VM) → T551 (tests VM).
- **M6 (après T547)** : T552 après T545, T546, T548–T550 ; T553 `[P]` dès T539 (fichiers i18n disjoints) ; T554 après T551/T552/T553 ; **T555 après T554 et la livraison API complète** ; **T556 en dernier**, après les gates et la validation appareil.
- **Aucune dépendance à la branche api au-delà du SDK** : le contrat est figé par les tasks api ; l'appel réel n'est possible qu'après T536.

## Implementation Strategy

- **Quatre lots verts avant SDK** : langue, cache, préférence, structure d'écran — chacun laisse `:shared:testAndroidHostTest` vert et fait un commit `feat(i18n)/feat(explore)/feat(preferences)/refactor(search)` distinct.
- **Data, puis ViewModel, puis écran** après le SDK : `feat(species-select): …` ; un commit par lot vert.
- **Aucune promesse hors contrat** : pas de repli de langue côté app, pas de galerie, pas de `getTaxonImages`, pas de route ad hoc, pas de Room autre que la colonne de fraîcheur, pas de publication.
- **Le marqueur est la langue demandée** : la stocker depuis le nom **servi** provoquerait un rafraîchissement à chaque ouverture (M-4) — T543 porte la preuve.
- **Le toggle coupe tout** : `includePreview=false` explicite, aucun job de relance, photos masquées mais cartes conservées ; la réactivation relance la page 0 (retour en haut) sans toucher à la sélection.
- **Fichiers de l'utilisateur** : lecture seule ; l'unique ligne DataStore n'est ajoutée qu'après son commit, sinon on demande (M-1).

## Notes

- **Aucun test Compose** : FR-005 (rendu), FR-008 (search bar, indicateur, message) et FR-010 (insets, clavier, retour) sont des **validations appareil** (T555) + revue du diff ; les états, la data et la préférence sont testés en `commonTest`.
- **iOS `NSLocale.preferredLanguages`** : seul un run simulateur/appareil prouve qu'on ne lit pas `currentLocale` ; le test `SystemLanguageTest` constate seulement un tag non vide — revue de l'actual au diff assumée.
- **`iosSimulatorArm64Test` bloqué** : `gbifOccurrenceTest` fait un vrai appel GBIF, rejeté par iOS 26.5 depuis le renouvellement TLS du 2026-11-29 ; décision de déblocage en cours côté lead — **hors lot 009**, aucun correctif GBIF ici.
- **Prérequis M-1 hors lot** : 6 fichiers non commités (3 build + 3 `LocaleFormatter`) ; référencés comme étape 0 de M3, **jamais comme tâche 009**, jamais modifiés hors la ligne DataStore autorisée après commit.
- **Défauts couplés (M-9)** : toggle `true` ici et `includePreview=true` côté API ; le repository envoie toujours `includePreview` explicitement, si bien que les deux défauts ne dépendent pas l'un de l'autre ; tout changement est noté dans les deux flow-backs.
- **Recherche combinée (`quelicot`)** : aucune preuve mobile possible ; preuve = API T527 + validation appareil T555.
- **Aucune release, aucun tag, aucun déploiement** : SDK 0.9.0 local par `includeBuild`, conforme au hors-périmètre et au precedent 0.7.0/0.8.0.
- Cette phase n'écrit **que** ce `tasks.md` ; aucune branche, aucun commit, aucune implémentation, aucune issue Linear modifiée.
