# Implementation Plan: 009-creer-quiz-recherche-especes — Langue de l'appareil, images progressives, écran de sélection épuré (mobile)

**Branch**: `feat/009-creer-quiz-recherche-especes` (à créer en implement, depuis `main`) | **Date**: 2026-12-14 | **Statut**: **Amended 2026-12-14** (approuvé par le lead, puis amendé selon `checklists/requirements.md` M-1..M-10, § Amendements) | **Spec**: [spec.md](./spec.md) (Approved 2026-12-14) | **Tranche API**: `api/specs/009-creer-quiz-recherche-especes/plan.md`

## Summary

1. **Langue (PLANT-48)** : `expect/actual` `getSystemLanguageTag()`/`getSystemLanguage()` ; plugin Ktor qui pose `Accept-Language` à chaque requête de l'`ApiClient` ; fraîcheur du cache taxon liée à la langue (Room v5 → v6, colonne `vernacularLanguage`) ⇒ feed, recherche, favoris rafraîchis au prochain chargement en ligne.
2. **Images progressives (PLANT-65)** : `previewStatus` par carte, lecture groupée relancée (1 s, 2 s, 3 s, 3 s), aucun placeholder, reset du scroll au nouveau terme.
3. **Écran épuré (PLANT-69)** : search bar extraite de `QuizSearchBar`, toggle « Photo » mémorisé (DataStore, nouvelle dépendance), indicateur fin, « quiz complet » près de la barre d'action, navigation bar masquée sur création et sélection.

SDK **0.9.0** par `includeBuild("../api/sdk")`, sans release. **Prérequis : chantier I de l'API (contrat régénéré).**

## Technical Context

**Language/Version**: Kotlin 2.4.0 Multiplatform, Compose Multiplatform, Material 3, Koin, Ktor 3.5.0, Room 2.8.4, navigation-compose.
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` 0.8.0 → **0.9.0** ; **nouvelle** `androidx.datastore:datastore-preferences-core` (KMP, version stable compatible Kotlin 2.4 choisie à l'implement, déclarée dans `gradle/libs.versions.toml`) ; Coil inchangé.
**Storage**: Room v6 (une colonne) ; DataStore Preferences (un booléen).
**Testing**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`, `runTest` + temps virtuel), tests Room existants du dépôt ; pas de test d'UI Compose.
**Constraints**: code en `commonMain`, actuals minimes ; appels via le SDK ; i18n ×3 ; **ne pas toucher** aux modifications non commitées de `shared/build.gradle.kts`, `iosApp/Podfile` et `iosApp/Podfile.lock`. **Prérequis de M3 (M-1)** : le commit de ces fichiers par l'utilisateur, en cours par ailleurs (« étape 0 de M3 », non planifiée ici). M3 repart d'un `main` qui les contient et n'ajoute que la ligne DataStore ; si ce commit n'est pas fait au moment de M3, demander à l'utilisateur avant d'éditer le fichier.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — specify + clarify (Q1..Q12 tranchées) ; plan ; checklist, tasks, analyze à suivre |
| SDK via la couche data ; version publiée | PASS **avec réserve assumée** — 0.9.0 par `includeBuild`, pas de publication (app non déployée, même dérogation que 0.7.0/0.8.0) |
| Dépendances par `libs.versions.toml` | PASS — DataStore déclaré dans le catalogue |
| Cache et persistance | PASS — Room reste un cache : une colonne de fraîcheur, migration manuelle v5 → v6 ; aucune synchronisation nouvelle |
| i18n 3 dossiers | PASS — §G |
| États d'écran | PASS — invitation, chargement (indicateur fin), vide, erreur + réessayer, erreur de page suivante, plafond, retour système |
| Figma `0:1` | PASS — `469:6340`, `469:6166`, `999:9567` ; écarts (1 photo, case, bouton effacer) consignés |
| Attribution des photos | PASS — `ImageAttribution` sur la photo |
| Périmètre MVP | PASS |
| Tests et gates | PASS — §Tests, §Gates |

## Couverture des FR

| FR | Comment | § |
|---|---|---|
| FR-001 expect/actual | `core/i18n/SystemLanguage` | A |
| FR-002 en-tête | plugin `AcceptLanguage` dans `ApiClient` | A |
| FR-003 invalidation | `TaxonEntity.vernacularLanguage`, `TaxonMetadataResolver`, Room v6 | B |
| FR-004 aucun repli | règle de `displayName` inchangée (`vernacularName` reçu, sinon nom scientifique), KDoc corrigé, test dédié | D, Tests |
| FR-005 carte sans placeholder | `SpecieCard` | E |
| FR-006 relances | `SpeciesSelectViewModel` | D |
| FR-007 scroll | `resultsGeneration` | E |
| FR-008 en-tête | `PlantaludumSearchBar`, écran | E |
| FR-009 toggle | `UserPreferences` (DataStore) + VM | C, D |
| FR-010 nav bar | `AppShell`, insets | F |
| FR-011 SDK | repository | D |
| FR-012 i18n | §G | G |
| FR-013 états | `SpeciesSelectState` | D |
| FR-014 tests | §Tests | — |

## Project Structure

```text
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── core/i18n/SystemLanguage.kt                       # NOUVEAU : expect getSystemLanguageTag()/getSystemLanguage() + interface DeviceLanguage
├── core/data/{ApiClient,AcceptLanguagePlugin}.kt     # plugin Ktor (NOUVEAU), ApiClient reçoit languageTag: () -> String
├── core/preferences/{UserPreferences,DataStoreUserPreferences}.kt   # NOUVEAU
├── core/database/{PlantaludumDatabase,DatabaseMigrations}.kt         # v6, MIGRATION_5_6
├── core/database/quiz/TaxonEntity.kt                 # + vernacularLanguage
├── core/ui/components/PlantaludumSearchBar.kt        # NOUVEAU (extrait de QuizSearchBar)
├── features/search/.../components/QuizSearchBar.kt   # délègue, comportement inchangé
├── features/explore/data/repository/TaxonMetadataResolver.kt   # fraîcheur = TTL ET langue
├── features/explore/domain/TaxonMetadata.kt          # + vernacularLanguage (M-2)
├── features/explore/data/local/RoomQuizLocalDataSource.kt  # TaxonMetadata.toEntity(now) : écrit vernacularLanguage (seul writer de TaxonEntity, M-2)
├── features/explore/data/local/QuizCacheMapper.kt    # TaxonEntity.toTaxonMetadata() : lit vernacularLanguage (lecture seule)
├── features/explore/data/mappers/QuizMapper.kt       # QuizSpeciesDtoOut.toTaxonMetadata(now, language) : langue demandée posée sur une entrée venue du réseau
├── features/species-select/domain/SpeciesSearchRepository.kt  # KDoc de displayName corrigé (M-3) ; constantes SPECIES_* réutilisées (M-8)
├── features/species-select/domain/SpeciesSearchRepository.kt   # PreviewStatus, includePreview, previews()
├── features/species-select/data/DefaultSpeciesSearchRepository.kt
├── features/species-select/presentation/{SpeciesSelectState,SpeciesSelectViewModel,SpeciesSelectScreen}.kt
├── features/species-select/presentation/components/{SpecieCard,PhotoToggle}.kt
├── features/quiz-create/presentation/CreateQuizScreen.kt        # insets sans nav bar
├── app/shell/{AppShell,AppNavigationBar}.kt                     # barre masquée sur 2 routes
└── core/di/*                                                    # câblage
shared/src/{androidMain,iosMain}/kotlin/.../core/i18n/SystemLanguage.{android,ios}.kt   # NOUVEAUX
shared/src/{androidMain,iosMain}/kotlin/.../core/preferences/DataStorePath.{android,ios}.kt  # NOUVEAUX
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
gradle/libs.versions.toml                                        # apiSdk 0.9.0, datastore
shared/build.gradle.kts                                          # datastore-preferences-core (commonMain)
shared/src/commonTest/... (§Tests)
```

## Design

### A. Langue de l'appareil et en-tête (FR-001, FR-002)

- `core/i18n/SystemLanguage.kt` : `expect fun getSystemLanguageTag(): String` et `expect fun getSystemLanguage(): String` (PLANT-48) + `fun interface DeviceLanguage { fun tag(): String }` injectée (Koin `single { DeviceLanguage(::getSystemLanguageTag) }`) pour les tests.
  - Android : `Locale.getDefault().toLanguageTag()` / `.language` (convertit `in`/`iw` en `id`/`he` ; suit aussi la langue par app d'Android 13).
  - iOS : `NSLocale.preferredLanguages.firstOrNull() as? String` (ex. `de-DE`, `zh-Hans-CN`), repli `"en"` ; **pas** `NSLocale.currentLocale` : limitée aux localisations du bundle (EN/FR), elle renverrait `en` sur un appareil allemand.
  - `getSystemLanguage()` = sous-étiquette primaire du tag (règle commune en `commonMain`).
- **Aucune correspondance BCP 47 → ISO 639-3 côté mobile** : l'API la fait (une seule table, plan API §A).
- `AcceptLanguagePlugin` : `createClientPlugin("AcceptLanguage") { onRequest { request, _ -> if (HttpHeaders.AcceptLanguage !in request.headers) request.headers[HttpHeaders.AcceptLanguage] = tag() } }`, installé dans le `configure` de `ApiClient` : **évalué à chaque requête**, limité au client Plantaludum (le client GBIF de l'onboarding est une autre instance). Il remplace l'en-tête par défaut de NSURLSession (Darwin). Si le SDK 0.9.0 expose `acceptLanguage` en paramètre, les repositories le laissent nul.
- Un changement de langue en cours de session : Android recrée l'activité, iOS relance l'app ; la prochaine requête porte le nouveau tag.

### B. Fraîcheur du cache selon la langue (FR-003, Q4)

Constat : `TaxonMetadataResolver` sert une entrée fraîche sans la réécrire ; feed, quiz en cache et snapshot des favoris (`likedPage`, `rememberSnapshots`) passent par lui. Corriger ce point suffit à rafraîchir tous les noms en ligne.

- `TaxonEntity.vernacularLanguage: String?` (langue **demandée**, `getSystemLanguage()`, au moment de l'écriture) ; `MIGRATION_5_6` : `ALTER TABLE taxon ADD COLUMN vernacularLanguage TEXT` (null ⇒ périmée pour toute langue : une fois après mise à jour) ; schéma exporté v6.
- Écriture (M-2) : `TaxonMetadata` gagne `vernacularLanguage` ; une entrée venue du réseau reçoit la langue **demandée** (`QuizSpeciesDtoOut.toTaxonMetadata(now, language)`) — jamais la langue du nom servi, qui peut être l'anglais en repli (M-4) ; le **seul writer** de `TaxonEntity` est `RoomQuizLocalDataSource` (`TaxonMetadata.toEntity(now)`) ; `QuizCacheMapper.toTaxonMetadata()` relit la colonne.
- Résolveur : reçoit la langue courante en paramètre et **n'écrit rien** ; `fresh = now < cachedAt + ttl && cached.vernacularLanguage == currentLanguage` ; la règle « périmée sans taxon dans la réponse ⇒ servie périmée » reste : **hors ligne, les anciens noms restent affichés**.
- Snapshot des favoris : aucun schéma ; reconstruit par `likedPage`/`rememberSnapshots` avec les taxons résolus, donc dans la nouvelle langue dès le prochain chargement en ligne.
- Alternative écartée : marqueur global en DataStore + purge au démarrage (dépend de l'ordre d'initialisation, efface aussi les images).

### C. Préférence « Photo » (FR-009, Q10)

- `core/preferences/UserPreferences` : `val showSpeciesPhotos: Flow<Boolean>` (défaut `true`), `suspend fun setShowSpeciesPhotos(Boolean)`.
- `DataStoreUserPreferences` : `PreferenceDataStoreFactory.createWithPath { path }` (okio) ; chemin par `expect fun dataStorePath(): String` — Android `context.filesDir/plantaludum.preferences_pb` (contexte via Koin Android), iOS `NSDocumentDirectory`. Une seule instance (`single`).
- Effacée ? Non à la déconnexion : préférence d'affichage de l'appareil, pas de données de compte.

### D. Données et ViewModel (FR-006, FR-009, FR-011, FR-013)

- Domaine : `enum class PreviewStatus { READY, PENDING, UNAVAILABLE }` ; `SpeciesCandidate.previewStatus` ; `search(term, excluded, page, includePreview)` ; `suspend fun previews(taxonIds: List<String>): Result<List<SpeciesPreview>, SpeciesSearchError>` (`SpeciesPreview(taxonId, status, photo?)`).
- `DefaultSpeciesSearchRepository` : `TaxaApi.searchTaxons(..., includePreview)` ; `ObservationsApi.getTaxaPreviews(taxonIds)` (≤ 20 ids, ici ≤ 5 par lot) ; statut inconnu du SDK ⇒ `UNAVAILABLE`.
- `SpeciesSelectState` : `+ showPhotos: Boolean`, `+ resultsGeneration: Int` (incrémenté à l'application de la **première** page d'un terme), suppression de l'usage de `remainingSlots` à l'écran (le compteur reste interne pour le plafond).
- ViewModel :
  - collecte `userPreferences.showSpeciesPhotos` ; `OnTogglePhotos` ⇒ persiste ; **coupure** : annule les jobs de previews, `includePreview=false` pour les pages suivantes, photos masquées (les cartes restent) ; **réactivation** : relance de la page 0 du terme courant (`resultsGeneration++` ⇒ retour en haut), sélection conservée.
  - **Relances** : après l'application d'une page, si `showPhotos` et des items `PENDING` ⇒ job lié au `requestToken` (révisé, voir §Implémentation) : attentes `[1000, 2000, 3000, 3000]` ms, à chaque pas `previews(idsPending)` ; fusion par `taxonId` (photo + statut remplacés, **jamais** retrait ni réordonnancement) ; fin quand plus rien n'est `PENDING` ; après le 4e pas, les restants passent `UNAVAILABLE` ; échec réseau d'un pas ⇒ ignoré silencieusement, pas suivant. Un job par page (pages suivantes comprises), tous annulés au changement de terme (token), à la coupure du toggle et par `viewModelScope`.
  - États 008 conservés (debounce, seuil 2, token, pages de 5, erreurs non destructives) **avec les constantes existantes** `SPECIES_PAGE_SIZE`, `SPECIES_MIN_TERM_LENGTH`, `SPECIES_DEBOUNCE_MILLIS`, `SPECIES_MAX_QUERY_LENGTH` (`SpeciesSearchRepository.kt`) : aucune redéclaration (M-8). Seules les attentes de relance sont nouvelles (`SPECIES_PREVIEW_RETRY_DELAYS_MILLIS = [1000, 2000, 3000, 3000]`, à côté des autres).
- **Aucun repli de langue côté app (FR-004, M-3)** : `SpeciesCandidate.displayName` garde sa règle (`vernacularName` non vide, sinon `scientificNameFull`) ; son KDoc, qui dit encore « the French name when known », devient « the vernacular name the API served for the device language, else the scientific name ». Aucun code mobile ne choisit une langue ni ne lit un autre champ de nom.
- **Défauts couplés (M-9)** : le toggle vaut `true` par défaut et l'API a `includePreview=true` par défaut ; le repository envoie **toujours** `includePreview` explicitement, si bien que les deux défauts ne dépendent pas l'un de l'autre. Tout changement de défaut est noté dans le flow-back des deux dépôts.

### E. Écran (FR-005, FR-007, FR-008, Q12)

- `PlantaludumSearchBar(query, onQueryChange, placeholder, contentDescription, modifier, interactionSource)` dans `core/ui/components`, extrait **sans changement visuel** de `QuizSearchBar` (pilule 56 dp, rayon 28, `surfaceContainerHigh`, focus, bouton effacer) ; `QuizSearchBar` devient un appel avec ses chaînes. Placeholder sélection : `select_search_label` (« Nom scientifique ou vernaculaire »).
- Mise en page `469:6166` : `statusBars` en haut (plus d'app bar), search bar (marges 16), `LinearProgressIndicator` fin (2 dp) sous la barre quand `isLoading`, `PhotoToggle` (`OutlinedIconToggleButton`/`FilterChip` outline avec icône image, 48 dp, `Role.Switch`, `stateDescription` i18n), `LazyColumn` (`key = taxonId`), barre d'action en bas ; message `select_quiz_full` (« Quiz complet ») au-dessus des boutons quand `isAtCapacity`.
- `SpecieCard` : zone photo rendue **seulement** si `showPhotos && photo != null && chargement Coil réussi` (`onError` ⇒ zone retirée) ; aucun texte ni indicateur pour `PENDING`/`UNAVAILABLE`.
- Scroll : `LaunchedEffect(state.resultsGeneration) { listState.scrollToItem(0) }` ; page suivante, arrivée d'images et coupure du toggle ne changent pas `resultsGeneration`. Les clés stables gardent la première carte visible en place quand une carte grandit.
- Retour : `SystemBackHandler` + « Annuler » (inchangés).

### F. Navigation bar masquée (FR-010)

- `AppShell` : `bottomBar = { if (showsNavigationBar(currentDestination)) AppNavigationBar(...) }` avec `HIDDEN_NAV_ROUTES = [CreateQuizRoute, SpeciesSelectRoute]` (une seule fonction, testée).
- Sans barre, `innerPadding` bas = inset système (Scaffold `contentWindowInsets` bas) : les deux écrans posent `consumeWindowInsets(contentPadding)` puis `imePadding()` sur la barre d'action, et `windowInsetsPadding(WindowInsets.statusBars)` en haut. `EXPLORE_PUSHED_ROUTES` reste utile pour la sélection d'onglet au retour.
- Vérification appareil Android (gestes et 3 boutons) et iOS (indicateur d'accueil, clavier).

### G. i18n (FR-012)

Nouvelles clés ×3 : `select_photo_toggle` (« Photo »/« Photo »), `select_photo_toggle_on`/`_off` (état lecteur d'écran), `select_quiz_full`. Retirées des 3 dossiers, liste fermée (M-5, usages vérifiés : `SpeciesSelectScreen.kt` seul) : `select_title`, `select_instruction` et le `<plurals>` `select_remaining_slots`. **Gardée** : `feed_image_unavailable` (feed, détail de quiz ; seul son usage dans `SpecieCard` disparaît). `remainingSlots` reste dans l'état pour le plafond, seul son affichage disparaît. Script de synchronisation des 3 dossiers en gate.

## Tests

| Fichier | Cas |
|---|---|
| `SystemLanguageTest` (common + actuals) | primaire d'un tag (`zh-Hans-CN` ⇒ `zh`, `nb-NO` ⇒ `nb`) ; tag non vide sur Android host et simulateur iOS |
| `AcceptLanguagePluginTest` (MockEngine) | en-tête posé sur chaque requête, **réévalué** (fournisseur qui change entre deux appels) ; en-tête explicite conservé |
| `TaxonMetadataResolverTest` (étendu) | fraîche même langue ⇒ servie ; fraîche autre langue ⇒ rafraîchie ; `null` ⇒ rafraîchie ; périmée sans taxon dans la réponse ⇒ servie ; **repli anglais (M-4)** : entrée écrite sous `de` dont le nom servi est anglais ⇒ **fraîche pour `de`** (aucun rafraîchissement, pas de boucle) et **périmée pour `fr`** — preuve que le marqueur est la langue demandée, pas celle du nom servi |
| `RoomQuizLocalDataSourceTest` (ou test DAO existant) | `toEntity` écrit `vernacularLanguage` ; `toTaxonMetadata` le relit (M-2) |
| `SpeciesCandidateTest` (ou `SpeciesSearchRepositoryTest`) | **FR-004 (M-3)** : `vernacularName = null` ou blanc ⇒ `displayName == scientificNameFull` ; `vernacularName` anglais reçu pour un appareil allemand ⇒ affiché tel quel (aucune substitution) |
| Migration Room 5 → 6 | colonne ajoutée, lignes conservées, `vernacularLanguage` nul |
| `FavoriteRepositoryTest` (étendu) | `likedPage` après changement de langue ⇒ snapshot avec les nouveaux noms |
| `UserPreferencesTest` | défaut `true`, écriture relue (DataStore sur fichier temporaire) |
| `SpeciesSearchRepositoryTest` (étendu) | `includePreview` transmis ; `previewStatus` mappé (inconnu ⇒ UNAVAILABLE) ; `previews()` : requête `taxonIds` répétés, mapping, erreurs |
| `SpeciesSelectViewModelTest` (étendu) | relances 1/2/3/3 s en temps virtuel, arrêt quand plus de PENDING, abandon après 4 ⇒ UNAVAILABLE ; ordre et sélection conservés ; annulation au nouveau terme et à la coupure ; toggle off ⇒ `includePreview=false` et aucune relance ; on ⇒ page 0 relancée, `resultsGeneration++`, sélection gardée ; load-more ne touche pas `resultsGeneration` ; échec d'une relance silencieux |
| `AppShell` (fonction pure) | `showsNavigationBar` faux sur les 2 routes, vrai ailleurs |
| i18n | script de synchronisation |

## Risques

| Risque | Mitigation |
|---|---|
| Contrat API non prêt | lot mobile après le chantier I de l'API ; SDK par `includeBuild` |
| DataStore KMP : version/okio avec Kotlin 2.4 | version choisie à l'implement, `assembleDebug` + `iosSimulatorArm64Test` en gate |
| Modifications locales non commitées de `shared/build.gradle.kts` | prérequis M-1 (commit utilisateur en cours) ; sinon demander avant d'éditer |
| Insets sans nav bar (double padding, clavier) | §F ; validation appareil |
| Sauts de mise en page à l'arrivée des images | clés stables ; accepté par la spec |
| `NSLocale.currentLocale` utilisé par erreur | test iOS + revue ; KDoc de l'actual |

## Gates

1. `./gradlew :shared:testAndroidHostTest`
2. `./gradlew :shared:iosSimulatorArm64Test`
3. `./gradlew :androidApp:assembleDebug`
4. Synchronisation i18n des 3 dossiers ; aucune chaîne ni nom d'espèce en dur.
5. SDK 0.9.0 résolu par `includeBuild` ; `libs.versions.toml` cohérent (apiSdk, datastore).
6. Validation appareil (Android + iOS) — **dépend du lot API complet et du SDK 0.9.0 régénéré** (M-10 : sans lui, `includePreview` et `getTaxaPreviews` ne compilent pas ; M5/M6 et cette gate restent après la livraison du contrat) : appareil en allemand ⇒ noms allemands/anglais ; passage en français ⇒ feed, favoris, recherche en français après rafraîchissement ; `quelicot` ⇒ Coquelicot ; images qui arrivent sans placeholder ; toggle mémorisé après redémarrage ; nav bar absente, clavier et retour corrects.

## Open questions (avec recommandation)

| # | Question | Recommandation |
|---|---|---|
| OQ7 | Garder le bouton « effacer » de `QuizSearchBar` (la maquette n'a pas d'icône de fin) ? | **Oui** : composant partagé, écart déjà accepté en EXP-02A |
| OQ8 | Envoyer une seule langue ou la liste iOS `preferredLanguages` (jusqu'à 3) ? | **Une seule** (FR-001) ; l'API replie sur l'anglais |
| OQ9 | Réactiver le toggle : relancer toutes les pages chargées ou la première ? | **La première** (FR-007/009), retour en haut |
| OQ10 | Préférence « Photo » effacée à la déconnexion ? | **Non** : préférence d'appareil |

## Ordre des chantiers

1. **M1** `SystemLanguage` + plugin `Accept-Language` (+ tests) — peut commencer avant le SDK.
2. **M2** Room v6 + résolveur (+ tests) — indépendant du SDK.
3. **M3** DataStore `UserPreferences` — indépendant du SDK ; **prérequis** : étape 0 (commit par l'utilisateur de `shared/build.gradle.kts`, `iosApp/Podfile`, `iosApp/Podfile.lock`), en cours par ailleurs (M-1).
4. **M4** `PlantaludumSearchBar` extrait, nav bar masquée + insets — indépendant.
5. **M5** (après SDK 0.9.0) repository + ViewModel (previews, toggle, `resultsGeneration`).
6. **M6** écran et `SpecieCard`, i18n ; gates ; validation appareil après l'API.

## Amendements

**2026-12-14 — checklist `checklists/requirements.md`** :
- M-1 : commit utilisateur des fichiers non commités = prérequis de M3 (Constraints, Risques, Ordre).
- M-2 : writer du marqueur = `RoomQuizLocalDataSource` (`TaxonMetadata.toEntity`) ; résolveur en lecture (§B, structure, tests).
- M-3 : FR-004 couvert par un test ; KDoc de `displayName` corrigé (§D, structure, tests).
- M-4 : cas « nom anglais servi sous `de` » fraîche pour `de`, périmée pour `fr` (§B, tests).
- M-5 : retraits i18n figés ; `feed_image_unavailable` gardée (§G).
- M-6 : spec §Maquette, galerie remplacée par 1 photo.
- M-7 : en-tête de statut.
- M-8 : constantes `SPECIES_*` réutilisées (§D).
- M-9 : `includePreview` toujours explicite ; défauts découplés (§D ; même note dans le plan API).
- M-10 : gate 6 dépend du SDK 0.9.0 (§Gates).

## Implémentation

### Écarts plan ↔ code

- **T547, pas de type `ObservationsAvailability` partagé** : le SDK 0.9.0 (api `e679d56`) génère une énumération par modèle, avec les mêmes valeurs `READY` / `PENDING` / `UNAVAILABLE` : `TaxonSearchDtoOut.PreviewStatus`, `TaxonPreviewDtoOut.PreviewStatus`, `QuizDetailSpeciesDtoOut.ObservationsStatus`. Un type partagé aurait renommé l'énumération du détail de quiz déjà utilisée côté mobile. Le repository de sélection convertit les deux premières vers son `PreviewStatus` de domaine ; une valeur inconnue devient `UNAVAILABLE`.
- **§D, échec d'une relance** : `tasks.md` T550 dit « pas de pas suivant », le plan « pas suivant ». Le code passe au pas suivant : une panne passagère ne prive pas la page de ses images, et la borne de 4 relances (FR-006) reste tenue.
- **§D, annulation des relances** : les jobs sont annulés quand un terme est réellement recherché (ou passe sous le seuil, ou à la coupure du toggle), pas à la frappe. Ils ne sont donc pas liés à `requestToken` : une frappe aussitôt annulée ne laisse pas de cartes `PENDING` sans relance.
- **§E, retour en haut** : la génération déjà traitée est sauvegardée (`rememberSaveable`), pour qu'un changement de configuration conserve la position.
- **§F, formulaire de création** : seul un commentaire change. Le `consumeWindowInsets` + `imePadding` existant convient sans la barre, et la `TopAppBar` réserve déjà la barre d'état ; ajouter `statusBars` la doublerait.
- **§F, `showsNavigationBar`** : la fonction reçoit un prédicat de route, pour être testable sans `NavDestination`.
- **§G, i18n** : `select_capacity_reached` est aussi retirée, car `select_quiz_full` la remplace.
- **T543** : les trois repositories reçoivent `DeviceLanguage`, lisent la langue avant leur requête et la passent au résolveur.

### Gates (avant validation appareil)

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | 272 tests, 0 échec |
| `./gradlew :shared:iosSimulatorArm64Test` | 280 tests, 0 échec (le blocage `gbifOccurrenceTest` est levé par `2b942ca`) |
| `./gradlew :androidApp:assembleDebug` | succès |
| Parité i18n | 121 clés dans chacun des 3 dossiers, aucun doublon |
| `dependencyInsight` | `plantaludum-api-kotlin-sdk:0.9.0 -> project :sdk` ; `datastore-preferences-core:1.2.1` |

- **§A, Android** : `getSystemLanguage()` dérive du tag et non de `Locale.language`, qui renvoie les codes obsolètes `in` / `iw` sur les anciennes versions.
- **§C** : DataStore `1.2.1`.

### Validation appareil non faite

La gate 6 (T555) a été **sautée sur décision utilisateur du 2026-12-14**. Rien n'a été installé sur `emulator-5554` (la migration Room v6 est sans retour). Aucun appareil ni simulateur iOS n'a été vérifié pour ce parcours ; le run `iosSimulatorArm64Test` exécute les tests, pas l'application. Restent donc **non prouvés** :

- l'apparition de la photo sur la carte (chargement Coil lancé avant la mise en page, taille de décodage explicite) et l'absence de saut au défilement ;
- la search bar, le toggle, l'indicateur, le message « Quiz complet », TalkBack ;
- la navigation bar masquée, les insets, le clavier et le retour ;
- les noms dans la langue de l'appareil et `quelicot` ⇒ Coquelicot de bout en bout avec l'API ;
- la préférence « Photo » après un redémarrage de l'application.

### Clôture

T539..T554 et T556 faites ; T555 non faite. SDK 0.9.0 local par `includeBuild`, **aucune release**. Le blocage iOS `gbifOccurrenceTest` annoncé par les tâches est levé. **Aucun merge ni push** : review utilisateur puis go explicite.

**Défauts couplés (M-9)** : le toggle « Photo » (actif par défaut) et `includePreview=true` côté API évoluent ensemble ; l'application envoie toujours le paramètre.

**Bug 008 corrigé dans 009** (décision utilisateur du 2026-12-14) : dans la sélection d'espèces, taper puis annuler un caractère en moins de 300 ms pendant une recherche ou une pagination en cours laissait l'indicateur de chargement affiché. Le retour anticipé de `onQueryChange` ne s'applique plus qu'à un écran sans chargement en cours ; sinon le terme est recherché de nouveau (retour à la première page). Test : `anEditUndoneDuringASearchStillEndsTheLoading` (rouge sans le correctif, vert avec).

