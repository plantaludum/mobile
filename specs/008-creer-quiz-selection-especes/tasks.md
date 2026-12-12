# Tasks: 008-creer-quiz-selection-especes — Écran d'ajout d'espèces, Specie Card, résumé/suppression, plafond 10 (mobile)

**Input**: Design documents from `specs/008-creer-quiz-selection-especes/`

**Prerequisites**: `spec.md` (**Approved**, Q1..Q8 du 2026-12-12), `plan.md` (**approuvé le 2026-12-12**, t6=A verrouillée), `checklists/requirements.md` (phase checklist du 2026-12-12 ; constats M-1..M-16, aucun bloquant). **Dépendance contractuelle** : la tranche `api` (`T416–T431`) crée `GET /api/v1/taxons/search` et le SDK **0.7.0** ; implémenter l'api d'abord.

**Feature**: tranche `mobile` de l'épic « Créer un Quiz » (Linear **PLANT-35** + sous-tâche **PLANT-63** « Specie Card »). Le bouton « Ajouter une espèce » du formulaire (007) pousse un **écran d'ajout pur** : recherche debounce/seuil 2/token d'obsolescence, **Specie Card** (noms + ≤ 3 photos avec attribution), **load-more par pages de 5**, sélection multiple **vierge à chaque ouverture**, barre « Ajouter (n) / Annuler ». Les espèces du brouillon sont **exclues par le serveur** (`excludeTaxonIds`), jamais affichées. Le formulaire devient l'écran de **gestion** : liste ordonnée avec suppression, plafond **10**. SDK **0.7.0** via `includeBuild`, **aucune release GitHub**. **Aucune lecture/écriture Room, aucune nouvelle table, aucune route HTTP ad hoc.**

**Tests**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`). **Aucune infra de test Compose dans le dépôt** (vérifié) : FR-001 (navigation), FR-003 (rendu), FR-004 (a11y/TalkBack) et FR-006 (rendu du résumé) sont prouvées par **validation appareil** + revue du diff ; les états et la data sont testés (`MockEngine`/ViewModel). Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code commun), `./gradlew :androidApp:assembleDebug`, parité i18n des 3 dossiers.

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (**T416–T431**) vivent dans `api/specs/008-creer-quiz-selection-especes/tasks.md`.

**Numérotation**: dernier ID réellement utilisé : **T415** (mobile 007). Cette tranche occupe **T416–T431** côté api, **T432–T447** côté mobile ; **T384–T399 restent libres**. Aucun ID réutilisé.

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (rechercher), US2 (sélectionner/désélectionner + Specie Card), US3 (valider et revenir), US4 (supprimer), US5 (publier de bout en bout)
- **Chemins**: relatifs à `mobile/` ; le dossier KMP de la feature s'écrit entre backticks en Kotlin (`features.\`species-select\``, comme `quiz-create`).
- **Gate de lot** : `./gradlew :shared:testAndroidHostTest` ; un commit par lot vert ; `git add` par chemins explicites.
- Les cases restent **non cochées** : cette phase `tasks` n'écrit ni code, ni test, ni branche, ni commit.

## Couverture FR → tâches

| FR | Tâches |
|---|---|
| FR-001 (bouton ⇒ écran plein écran, ids exclus + places restantes, retour = abandon) | T441, T444 |
| FR-002 (champ, debounce, seuil 2, token, aucun filtrage local) | T434, T435, T437, T438 |
| FR-003 (Specie Card : noms + ≤ 3 photos + attribution, exclusion serveur) | T434, T435, T439 |
| FR-004 (composant réutilisable, Role.Checkbox, état annoncé, sans couleur seule) | T439, T440 |
| FR-005 (toggle immédiat, « Ajouter » ajoute, « Annuler »/retour n'émettent rien) | T437, T438, T441, T442, T444 |
| FR-006 (résumé ordonné du formulaire, compte, aide) | T442, T443 |
| FR-007 (suppression par ligne, `canSubmit` recalculé) | T442, T443, T445 |
| FR-008 (publication 007 : ≥ 4, une requête, ordre préservé) | T442, T445, T447 |
| FR-009 (états : invitation, chargement, vide, erreur + retry, plafond, session) | T437, T438, T441 |
| FR-010 (i18n 3 dossiers + a11y) | T440, T446 |
| FR-011 (aucun cache Room, aucune table) | T434, T435, T446 |
| FR-012 (SDK `TaxaApi.searchTaxons`, 0.7.0 via `includeBuild`) | T433, T435, T446 |
| FR-013 (plafond 10 : entrée bloquée, `remainingSlots`, i18n) | T437, T442, T443, T445 |
| FR-014 (écran d'ajout pur : vierge, `excludeTaxonIds`, pas de pré-coche) | T437, T444 |
| FR-015 (load-more, page 5, erreur de page suivante non destructive) | T434, T435, T437, T438 |

## Constats de la checklist intégrés

| Constat | Traitement en tâches |
|---|---|
| **M-1** (`MediaUi` manquant) | T434 : `MediaUi(url, attributionText, licenseType)` (les champs `type`/`title`/`allowsReuse` ne sont pas affichés) ; T435 : mapping depuis `MediaDtoOut`, sans réutiliser `QuizDetailMappers` (feature distincte) ; T436 teste le mapping. |
| **M-2** (`savedStateHandle` non câblé) | T444 : clé unique, écriture JSON `String` (Bundle-safe) dans `previousBackStackEntry.savedStateHandle`, lecture par `CreateQuizScreenRoot`, **consommation puis suppression**, idempotence (double émission inoffensive + clé retirée), repli documenté si `getStateFlow` n'est pas disponible en `commonMain` (lecture unique dans `LaunchedEffect(Unit)` + `remove`). |
| **M-3** (nom affiché) | T434/T435 : le modèle porte **`scientificNameFull`** (maquette « Papaver dubium. L »), mappé depuis le champ homonyme du DTO avec repli sur `scientificName` s'il est blanc ; le canonique n'est pas mappé (aucun consommateur). T439/T443 l'affichent en italique. |
| **M-4** (galerie < 3 photos) | T439 : 3 photos ⇒ 3 cellules égales (hauteur 223, coins 12, `Crop`) ; 2 ⇒ 2 cellules égales ; 1 ⇒ pleine largeur ; 0 ⇒ **une** zone pleine largeur `feed_image_unavailable` ; chargement ⇒ placeholders (motif `PendingImages`). |
| **M-5** (troncature) | T442 : la troncature à `MAX_SPECIES` reste une **défense** (log), inatteignable par l'UI ; T445 asserte **d'abord** l'entrée bloquée à 10 et `remainingSlots`, la troncature seulement comme garde. |
| **M-6** (i18n) | T440 : noms de clés **figés** (deux clés distinctes pour l'état de carte, aucune barre oblique) ; parité des 3 dossiers vérifiée. |
| **M-7** (encodage liste) | T436 : asserter l'**ensemble décodé** des `excludeTaxonIds` (`request.url.parameters.getAll(...)` normalisés), jamais la forme brute ; vérifier la forme générée une fois le SDK 0.7.0 en place. |
| **M-8** (nommage de route) | T444 : `SpeciesSelectRoute` distincte de `SpeciesRoute` (onglet) ; commentaire dans `AppNavigationBar` sur la condition Explorer. |
| **M-9** (constante miroir) | T442 : `MAX_SPECIES = 10` avec le **même KDoc de miroir** que `MIN_SPECIES` (« both values must change together »). |
| **M-10** (constantes dupliquées) | T434 : `PAGE_SIZE = 5`, `MIN_TERM_LENGTH = 2`, `DEBOUNCE_MILLIS = 300L`, `MAX_QUERY_LENGTH = 100` déclarées localement, KDoc « mirror of the EXP-02A search pattern » ; `5` est une décision produit, pas un défaut global. |
| **M-11** (briques partagées) | T439 : import explicite d'`ImageAttribution` depuis `features/explore` (précédent `quiz-detail`) ; la règle de nom est portée par `SpeciesCandidate.displayName` (T434), identique à `QuizSpecies.displayName` — ne pas dupliquer `ImageAttribution`. |
| **M-12** (impact 007) | T442 : `OnSpeciesChanged` remplacé par `OnSpeciesAdded`/`OnSpeciesRemoved` sur les **3 sites** (`CreateQuizState.kt`, `CreateQuizViewModel.kt`, `CreateQuizViewModelTest.kt`) + `taxonIds` devient dérivé de `species` ; T445 adapte les assertions. |
| **M-13** (forme) | Aucune renumérotation FR (aucun numéro manquant) ; T447 consigne l'ordre FR et « 6bis » dans le flow-back, sans réécriture. |
| **M-14** (preuves) | T446/T447 : FR-001/FR-003/FR-004/FR-006 marquées **validation appareil** + revue du diff ; les états restent testés en `commonTest`. |
| **M-15** (pas d'appel ad hoc) | T439 : `ObservationsApi.getTaxonImages` **reste inutilisé** ; aucune photo complétée hors réponse de recherche. |
| **M-16** (401 en recherche) | T434/T437 : un `401`/`403` produit l'erreur `Auth` (message « session »), **jamais** l'état « aucune espèce trouvée » ; T438 teste ; T441 affiche le message dédié. |

---

## Phase 1: Setup

- [x] T432 [mobile] **Préalable de tranche** : vérifier `git status --porcelain` (seul `specs/008-creer-quiz-selection-especes/` non tracké), créer `feat/008-creer-quiz-selection-especes` depuis `main@474f535`, committer `specs/008-creer-quiz-selection-especes/` par chemins explicites. Baseline : `./gradlew :shared:testAndroidHostTest` (consigner tout échec pré-existant, notamment `SharedCommonTest.gbifOccurrenceTest` côté iOS, s'il se reproduit). Vérifier : `includeBuild("../api/sdk")` actif ; **aucune** dépendance Gradle nouvelle, **aucune** migration Room. *(plan §Technical Context ; constitution)*

- [x] T433 [mobile] **SDK 0.7.0** : `gradle/libs.versions.toml` — `plantaludum-apiSdk = "0.7.0"` (**bump explicite**, A-10 côté api). Prouver la substitution : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` doit montrer **`0.7.0 -> project :sdk`**. Vérifier que le SDK régénéré expose `TaxaApi.searchTaxons` (paramètres `q`, `page`, `size`, `excludeTaxonIds`) et les modèles `TaxonSearchDtoOut`/`TaxonSearchPageDtoOut`/`MediaDtoOut`. **Aucune release, aucun tag, aucune publication** ; ne pas consommer la recherche avant que T430 (api) ait régénéré le SDK. *(plan §A/§Décisions ; FR-012 ; Q2=A)*

**Checkpoint** : baseline verte, SDK 0.7.0 substitué par le composite, `searchTaxons` visible, aucune dépendance ajoutée.

---

## Phase 2: Domaine et data de la recherche (US1, Priority P1) 🎯

**Goal** : une couche data qui appelle `TaxaApi.searchTaxons` par le client Bearer existant, mappe noms + ≤ 3 médias et rend des erreurs typées, sans Room ni route ad hoc.

- [x] T434 [US1] [mobile] **Domaine `species-select`** (NOUVEAU) : `features/species-select/domain/SpeciesSearchRepository.kt` —
  - `data class SpeciesCandidate(taxonId: Long, scientificNameFull: String, vernacularName: String?, media: List<MediaUi>)` (KDoc **M-3** : nom complet affiché ; repli `scientificName` fait au mapping) avec `displayName` = vernaculaire non blanc sinon `scientificNameFull` (même règle que `QuizSpecies.displayName`, **M-11**) ;
  - `data class MediaUi(url: String, attributionText: String, licenseType: String)` (**M-1**) ;
  - `data class SpeciesPage(items: List<SpeciesCandidate>, page: Int, totalElements: Long, hasMore: Boolean)` ;
  - `sealed interface SpeciesSearchError : core.domain.Error` (`Network`, `Server`, `Validation`, `Auth`, `Unknown`) — `Auth` couvre 401/403 et produit le message **session**, pas l'état vide (**M-16**) ;
  - constantes locales documentées (**M-10**) : `PAGE_SIZE = 5`, `MIN_TERM_LENGTH = 2`, `DEBOUNCE_MILLIS = 300L`, `MAX_QUERY_LENGTH = 100` ;
  - `interface SpeciesSearchRepository { suspend fun search(term: String, excludeTaxonIds: List<Long>, page: Int): Result<SpeciesPage, SpeciesSearchError> }`.
  Aucun type SDK dans le domaine, aucune dépendance Compose, aucun DAO. *(plan §A ; FR-002/FR-003/FR-011/FR-015 ; M-1/M-3/M-10/M-16)*

- [x] T435 [US1] [mobile] **Repository par défaut** (NOUVEAU) : `features/species-select/data/DefaultSpeciesSearchRepository.kt` — `apiClient.taxa.searchTaxons(q = term.trim(), page = page, size = PAGE_SIZE, excludeTaxonIds = excludeTaxonIds)` ; lire le **statut HTTP** (le `safeCall` du SDK confond les 4xx) : 2xx ⇒ `SpeciesPage` (mapping `items`, `page`, **`totalElements`**, `hasMore = body.page + 1 < body.totalPages` — utiliser la page **servie**, pas la demandée), **400 ⇒ Validation**, **401/403 ⇒ Auth**, **5xx ⇒ Server**, réseau/timeout ⇒ `Network`, autre ⇒ `Unknown` ; `CancellationException` **relancée** ; `media` mappé en `MediaUi` et **borné à 3** (défense, le serveur en sert ≤ 3) ; `scientificNameFull` avec repli `scientificName` ; **aucun** `TaxonMetadataResolver`, **aucun** DAO, **aucun** `ObservationsApi.getTaxonImages`. *(plan §A ; FR-003/FR-011/FR-012/FR-014/FR-015 ; M-1/M-3)*

- [x] T436 [US1] [mobile] **Tests data** (NOUVEAU) : `shared/src/commonTest/.../features/species-select/SpeciesSearchRepositoryTest.kt` (`MockEngine` + `ApiClient` + SDK) — chemin `GET /api/v1/taxons/search` ; `q` ; **`size=5`** ; `excludeTaxonIds` : asserter l'**ensemble décodé** (forme répétée ou virgulée acceptée, **M-7**) ; mapping page/`hasMore` (dernière page) ; médias ≤ 3 → `MediaUi` ; vernaculaire nul ⇒ repli ; `scientificNameFull` mappé ; `400`/`401`/`403`/`500`/réseau ⇒ erreurs typées ; `CancellationException` relancée ; construction sans DAO. Gate : `./gradlew :shared:testAndroidHostTest --tests "*SpeciesSearchRepositoryTest"`. *(plan §Tests ; FR-002/FR-003/FR-012/FR-015 ; M-1/M-7)*

**Checkpoint** : la recherche passe par le SDK 0.7.0 avec Bearer, les erreurs sont typées, le mapping média/noms est prouvé.

---

## Phase 3: ViewModel de l'écran d'ajout (US1/US2, Priority P1) 🎯

**Goal** : l'état de l'écran d'ajout — debounce, token, load-more 5, sélection ordonnée vierge, plafond, erreurs — sans filtrage local ni pré-coche.

- [x] T437 [US2] [mobile] **État et ViewModel** (NOUVEAU) : `features/species-select/presentation/SpeciesSelectState.kt` + `SpeciesSelectViewModel.kt` —
  - `SpeciesSelectState(term, results, selected: List<DraftSpecies>, isLoading, isLoadingMore, hasMore, error, hasSearched, remainingSlots)` ; le ViewModel reçoit `excludedTaxonIds` et `remainingSlots` (route) ;
  - actions : `OnTermChange`, `OnToggle(candidate)`, `OnLoadMore`, `OnRetry`, `OnConfirm`, `OnCancel` ;
  - motif `SearchViewModel` (EXP-02A) : debounce `DEBOUNCE_MILLIS`, seuil `MIN_TERM_LENGTH` appliqué après `trim()`, annulation en vol + **token d'obsolescence**, liste existante visible pendant la recherche, **aucune requête sur un terme identique** ;
  - `OnTermChange` sous le seuil ⇒ aucune requête, résultats vidés, état « invitation » ; `MAX_QUERY_LENGTH` borné ;
  - load-more : page n+1 si `hasMore` ; **erreur de page suivante non destructive** (items conservés, état de pied + `OnRetry`) ; déduplication défensive par `taxonId` ;
  - sélection **locale, vierge à l'ouverture**, ordre de sélection ; `OnToggle` ajoute/retire ; quand `selected.size == remainingSlots`, les non-sélectionnées deviennent **désactivées** (état exposé) ; **aucune pré-coche**, **aucun filtrage local**, `excludedTaxonIds` transmis **tel quel à chaque page** ;
  - `OnConfirm` (désactivé à 0) émet `Confirmed(selected)` ; `OnCancel` n'émet aucun résultat ; la sélection **survit** aux erreurs et aux nouvelles recherches ; un `401` devient `Auth` (**M-16**), jamais l'état vide.
  *(plan §D ; FR-002/FR-005/FR-009/FR-013/FR-014/FR-015 ; M-16)*

- [x] T438 [US2] [mobile] **Tests ViewModel** (NOUVEAU) : `commonTest/.../SpeciesSelectViewModelTest.kt` (temps virtuel, repository fake) — sous le seuil aucune requête ; debounce ; terme identique sans requête ; token d'obsolescence (réponse tardive ignorée) ; pagination 5 (page 2 ajoutée, `hasMore` faux au bout) ; **exclusion transmise à chaque page** ; erreur de page suivante non destructive + retry ; toggle (ajout/retrait, ordre) ; **plafond** (`remainingSlots` atteint ⇒ cartes non sélectionnées désactivées, sélection encore réductible) ; sélection conservée après erreur/nouvelle recherche ; `OnConfirm` désactivé à 0, émet l'ordre de sélection ; `OnCancel` n'émet rien ; état vide vs erreur ; `401` ⇒ `Auth` (session), **pas** page vide. Gate : `./gradlew :shared:testAndroidHostTest --tests "*SpeciesSelectViewModelTest"`. *(plan §Tests ; FR-002/FR-005/FR-009/FR-013/FR-014/FR-015 ; M-16)*

**Checkpoint** : la recherche et la sélection sont testées sans appareil ; l'écran peut être branché sur un état stable.

---

## Phase 4: Specie Card, i18n et écran (US1/US2, Priority P1) 🎯

- [x] T439 [US2] [mobile] **Specie Card (PLANT-63)** (NOUVEAU) : `features/species-select/presentation/components/SpecieCard.kt` —
  - header : vernaculaire (`primary`, 12 ; repli `displayName` de `SpeciesCandidate`, même règle que `QuizSpecies.displayName`), **nom scientifique complet en italique** (`scientificNameFull`, `onSurface`) — **M-3** ;
  - galerie **≤ 3** : hauteur 223, coins 12, `ContentScale.Crop` ; disposition **M-4** (3 ⇒ 3 cellules égales ; 2 ⇒ 2 ; 1 ⇒ pleine largeur ; 0 ⇒ **une** zone pleine largeur `feed_image_unavailable`) ; chargement ⇒ placeholders (motif `PendingImages`) ; **`ImageAttribution` sur chaque photo** (import depuis `features/explore`, **M-11**) ;
  - états : sélectionné = bordure `primary` + halo + coche (lisible **sans** la couleur seule) ; neutre = bordure `outlineVariant` ; désactivé = atténué, non focalisable ;
  - carte **entière tapable**, `Modifier.toggleable`/`Role.Checkbox`, `stateDescription` i18n (sélectionné/non sélectionné), libellé = noms ; aucun nom d'espèce en dur ;
  - **`ObservationsApi.getTaxonImages` reste inutilisé** (**M-15**) ; aucune lecture Room.
  Emplacement : `features/species-select/presentation/components/` (promotion `core/ui` hors lot, YAGNI). *(plan §E ; FR-003/FR-004/FR-011 ; PLANT-63 ; M-3/M-4/M-11/M-15)*

- [x] T440 [P] [mobile] **i18n (3 dossiers)** : `shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml` — clés **figées** (**M-6**) : `select_title`, `select_search_label`, `select_instruction`, `select_prompt`, `select_empty`, `select_cancel_action`, `select_add_action` (**pluriel avec compte**, « Ajouter (%1$d) »/« Add (%1$d) »), `select_remaining_slots` (pluriel), `select_card_state_selected`, `select_card_state_unselected`, `select_load_more_retry`, `select_load_more_error`, `select_error_network`, `select_error_server`, `select_error_auth` (session), `select_error_unknown`, `create_species_remove` (a11y, avec `%1$s`), `create_species_max_reached`. **Réutilisées** : `detail_species_count`, `detail_coming_soon` (si un autre chemin l'utilise encore), `feed_image_unavailable`, `favorites_cd_back`, `create_species_add`, `create_species_min_hint`. Parité des 3 dossiers vérifiée (aucune clé orpheline ni doublon). *(plan §H ; FR-010 ; M-6)*

- [x] T441 [US1] [mobile] **Écran d'ajout** (NOUVEAU) : `features/species-select/presentation/SpeciesSelectScreen.kt` —
  - `Scaffold` + app bar Small/Flat « Ajouter une espèce » + chevron retour (`favorites_cd_back`) ;
  - `OutlinedTextField` (label `select_search_label`), instruction statique sous le champ (`select_instruction`), états d'erreur/chargement ;
  - `LazyColumn` de `SpecieCard` (marges 16, gap 16, padding bas = hauteur de la barre d'action) + ligne de pied load-more/erreur/réessayer ;
  - `ActionBar` (motif 007, remonte avec le clavier) : « **Ajouter (n)** » plein, **désactivé à 0** ; « **Annuler** » outline ; retour système ≡ Annuler ; **aucun dialogue** ;
  - états : **invitation** (champ vide), **chargement initial** (la liste existante reste visible), **vide** (`select_empty`, formulation neutre pouvant couvrir « tout est déjà ajouté »), **erreur + Réessayer**, **session expirée** (`select_error_auth`), **plafond** (`select_remaining_slots` + cartes non sélectionnées désactivées) — **M-16** ;
  - `SpeciesSelectScreenRoot` : collecte l'état, remonte `Confirmed`/`Cancel` à la navigation, aucune logique métier dans le composable.
  *(plan §F ; FR-002/FR-005/FR-009/FR-013 ; Q4=A)*

**Checkpoint** : l'écran rend les cartes conformes aux écarts actés, chaque photo porte son attribution, tous les états sont présents, l'i18n est paritaire.

---

## Phase 5: Brouillon du formulaire et navigation (US3/US4, Priority P1) 🎯

- [x] T442 [US3] [mobile] **Brouillon enrichi de 007** : `features/quiz-create/domain/QuizCreateRepository.kt` — `MAX_SPECIES = 10` avec KDoc miroir de `MIN_SPECIES` (**M-9**) ; nouveau `data class DraftSpecies(taxonId: Long, vernacularName: String?, scientificNameFull: String)` (`@Serializable`, **M-3**). `CreateQuizState.kt` — `species: List<DraftSpecies>` remplace `taxonIds` ; `taxonIds` devient **propriété dérivée** (`species.map { it.taxonId }`) ; `hasEnoughSpecies`, `canSubmit`, `isAtCapacity`, `remainingSlots = MAX_SPECIES - species.size` ; actions `OnSpeciesAdded(species)` et `OnSpeciesRemoved(taxonId)` **remplacent** `OnSpeciesChanged` (**M-12**) ; événement `OpenSpeciesSelect(excludedTaxonIds, remainingSlots)` (remplace `ShowComingSoon` sur ce chemin ; supprimer `ShowComingSoon` s'il n'a plus d'autre émetteur). `CreateQuizViewModel.kt` — `OnSpeciesAdded` **concatène à la suite**, **dédoublonne par `taxonId`**, **tronque à `MAX_SPECIES`** (défense + log, inatteignable par l'UI, **M-5**) ; `OnSpeciesRemoved` retire ; `OnAddSpeciesClick` émet `OpenSpeciesSelect(taxonIds, remainingSlots)` et **n'émet rien à 10** ; la soumission utilise les `taxonIds` dérivés (payload 007 inchangé, ordre préservé). *(plan §C ; FR-005/FR-006/FR-007/FR-008/FR-013 ; M-3/M-5/M-9/M-12)*

- [x] T443 [US4] [mobile] **Gestion des espèces dans le formulaire** : `CreateQuizScreen.kt` — `SpeciesSection` reçoit `species` et `onRemove` : compte à droite du titre (`detail_species_count`), aide `create_species_min_hint` si `< MIN_SPECIES`, **liste ordonnée** de `ListItem` (64 dp) — headline = vernaculaire (repli scientifique), supporting = **`scientificNameFull` en italique**, trailing = `IconButton` supprimer (`create_species_remove`, `contentDescription` **incluant le nom**) ; libellé/nom depuis l'état, aucun nom en dur ; bouton « Ajouter une espèce » **sous la liste**, **désactivé à 10** avec message **visible** `create_species_max_reached` (pas seulement grisé). Suppression sans dialogue ; compte/`canSubmit` recalculés par le ViewModel (T442). *(plan §G ; FR-006/FR-007/FR-013 ; Q6=B)*

- [x] T444 [US1] [mobile] **Navigation et résultat (`savedStateHandle`, t6=A)** : `app/shell/TopLevelDestination.kt` — `@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<Long>, val remainingSlots: Int)` (**M-8** : distincte de `SpeciesRoute`) ; vérifier que `List<Long>` est un type d'argument supporté par navigation-compose 2.9.2 (sinon encoder en `String` CSV et documenter l'écart) ; `app/shell/AppNavigationBar.kt` — garder **Explorer** sélectionné sur `SpeciesSelectRoute` (même condition que `CreateQuizRoute`) + **commentaire** distinguant l'onglet `SpeciesRoute` de l'écran poussé. `app/shell/AppShell.kt` — `composable<CreateQuizRoute> { entry -> CreateQuizScreenRoot(savedState = entry.savedStateHandle, onAddSpecies = { excluded, remaining -> nestedNav.navigate(SpeciesSelectRoute(excluded, remaining)) }, …) }` ; `composable<SpeciesSelectRoute>` ⇒ écran, avec `onConfirm = { species -> nestedNav.previousBackStackEntry?.savedStateHandle?.set(KEY, encode(species)); nestedNav.popBackStack() }` et `onCancel = { nestedNav.popBackStack() }`. Résultat (**M-2**) : clé unique (constante partagée), valeur **`String` JSON** (Bundle-safe, `Json.encodeToString(List<DraftSpecies>)`), `CreateQuizScreenRoot` observe la clé (`getStateFlow<String?>(KEY, null)` ; repli : lecture unique dans `LaunchedEffect(Unit)` si l'API manque en `commonMain`), émet **une fois** `OnSpeciesAdded`, puis **supprime la clé** ; double émission inoffensive (dédoublonnage T442). `CreateQuizEvent.OpenSpeciesSelect` routé depuis la racine ; `ShowComingSoon` **n'est plus émis** de ce chemin. *(plan §B ; FR-001/FR-005/FR-014 ; Q8/t6=A ; M-2/M-8)*

**Checkpoint** : formulaire → écran vierge → recherche → sélection → « Ajouter » → lignes du brouillon ; « Annuler »/retour ne changent rien ; le résultat survit à une mort de processus.

---

## Phase 6: Tests du formulaire, gates et validation

- [x] T445 [mobile] **`CreateQuizViewModelTest` étendu** : `commonTest/.../features/quiz-create/CreateQuizViewModelTest.kt` (14 tests existants) — adapter les **3 sites** de `OnSpeciesChanged` (**M-12**) ; `OnSpeciesAdded` concatène à la suite et dédoublonne ; `OnSpeciesRemoved` ; `canSubmit` à 3/4/10 ; `OnAddSpeciesClick` émet `OpenSpeciesSelect(excluded, remaining)` et **rien à 10** ; **troncature = défense** : asserter d'abord le blocage UI, la troncature ensuite (**M-5**) ; soumission avec 10 espèces inchangée (payload dans l'ordre, `observationIds` vides) ; non-régression des cas 007 (nom, visibilité, erreurs). `QuizCreateRepositoryTest` reste vert ; ajouter le cas 11 espèces ⇒ `400` mappé `Validation`. Gate : `./gradlew :shared:testAndroidHostTest --tests "*CreateQuizViewModelTest" --tests "*QuizCreateRepositoryTest"`. *(plan §Tests ; FR-005/FR-007/FR-008/FR-013 ; M-5/M-12)*

- [x] T446 [mobile] **Gates transverses** : `./gradlew :shared:testAndroidHostTest` ; `./gradlew :shared:iosSimulatorArm64Test` (**obligatoire**, code commun) ; `./gradlew :androidApp:assembleDebug`. Vérifier : `dependencyInsight` (`plantaludum-api-kotlin-sdk:0.7.0 -> project :sdk`) ; **parité i18n** des 3 dossiers (script/grep de synchro, aucune chaîne en dur, aucun nom d'espèce en dur) ; `git diff --stat` : **aucun** fichier Room/schéma/migration, **aucune** dépendance Gradle nouvelle, **aucune** route HTTP ad hoc, **aucun** appel `ObservationsApi.getTaxonImages` (**M-15**), aucune écriture cache (FR-011/FR-012). Non-régression : `SearchViewModelTest`, `FeedViewModelTest`, `FavoritesViewModelTest`, `QuizCreateRepositoryTest` (assertions intactes). Marquer FR-001/FR-003/FR-004/FR-006 comme **validations appareil** (**M-14**). *(plan §Gates ; FR-010/FR-011/FR-012)*

- [ ] T447 [mobile] **Validation appareil V1..V8 et clôture** : jouer le parcours — (V1) formulaire → « Ajouter une espèce » ⇒ écran plein écran vierge (champ vide, aucune carte, instruction), Explorer sélectionné, retour système = formulaire inchangé ; (V2) « coquelicot » puis « Papaver » ⇒ cartes avec **une seule photo** pleine largeur **et son crédit posé dessus**, « Image indisponible » si absente (revue 2026-12-12 : plus de galerie) ; (V3) toggle carte entière (bordure + coche), état annoncé par TalkBack, non-sélectionnées désactivées à la borne ; (V4) « Ajouter (n) » ajoute à la suite, compte/lignes/`canSubmit` recalculés ; (V5) « Annuler » et retour système n'émettent rien ; (V6) rouvrir ⇒ **écran vierge**, les ids du brouillon **absents** des résultats ; la corbeille d'une ligne ouvre la **modal de confirmation** (« Annuler » ⇒ rien ne change ; « Supprimer » ⇒ retrait) et l'espèce supprimée redevient trouvable (revue 2026-12-12) ; (V7) plafond : entrée « Ajouter une espèce » désactivée à 10 avec message, garde dans l'écran d'ajout ; (V8) publication de bout en bout (4..10 espèces → `POST /quizzes` → détail du quiz créé) + suppression depuis le formulaire. **Si aucun appareil n'est attaché, marquer bloquée — ne pas cocher.** Puis cocher la checklist aux endroits prévus, consigner §Implémentation (commits + SHAs, chiffres réels, V1..V8, écarts), flow-backs 007 (placeholder résolu, `OnSpeciesChanged` remplacé, point ouvert « validation appareil de la publication » levé, ouverture des 3 sites) et la note **M-13** (aucune renumérotation FR). Conditions de merge : gates vertes, `/speckit.analyze` sans divergence critique/élevée, accord du lead. *(plan §Gates/§Validation ; US5 ; constitution)*

**Checkpoint final** : gates vertes (ou échec GBIF pré-existant identifié), V1..V8 faits ou explicitement bloqués, i18n paritaire, SDK 0.7.0 via `includeBuild`, aucun merge non décidé.

---

## Dependencies & Execution Order

- **Phase 1** : T432 puis **T433** (le bump conditionne la compilation des types SDK) ; **T433 dépend de T430 (api)**.
- **Phase 2** : T434 → T435 → T436.
- **Phase 3** : T437 après T434 (types) ; T438 après T437.
- **Phase 4** : T440 (i18n) peut démarrer dès T432 (fichiers disjoints) ; T439 après T434 + T440 ; T441 après T437 + T439 + T440.
- **Phase 5** : T442 après T434 (`DraftSpecies`) ; T443 après T442 ; **T444 après T441 et T442** (route + événement + lecture du résultat).
- **Phase 6** : T445 après T442/T444 ; **T446 après T438/T441/T444/T445** ; **T447 en dernier**.
- **Aucune dépendance à la branche api au-delà de T433** : le contrat est figé par les tasks api ; l'appel réel n'est possible qu'après T430.

## Implementation Strategy

- **Data, puis ViewModel, puis carte, puis écran, puis navigation, puis formulaire** : chaque lot laisse `:shared:testAndroidHostTest` vert ; commits `feat(species-select): …`, `feat(quiz-create): …`.
- **Écran d'ajout pur, sans compromis** : aucune pré-coche, aucune liste des espèces du brouillon, aucun filtrage local ; l'exclusion est serveur, le doublon est impossible par construction (le dédoublonnage de T442 reste une garde).
- **Le plafond est local d'abord** : `remainingSlots` et l'entrée désactivée empêchent d'atteindre 11 ; le `400` serveur est un filet, pas un comportement normal.
- **Aucune promesse hors contrat** : pas d'appel `getTaxonImages`, pas de Room, pas de route HTTP ad hoc, aucune complétion artificielle des photos.
- **i18n dans le même commit que l'écran** ; les clés réutilisées ne sont jamais dupliquées.

## Notes

- **Aucun test Compose** dans le dépôt : FR-001/FR-003 (rendu)/FR-004/FR-006 sont **validations appareil** + revue du diff (M-14) ; les états, la data et le plafond sont testés en `commonTest`.
- **`savedStateHandle` n'existe nulle part aujourd'hui** : T444 est le premier usage ; le contrat (clé, JSON `String`, lecture, suppression, idempotence) est écrit dans la tâche pour ne pas l'inventer au code (M-2).
- **`List<Long>` en argument de route** : à vérifier avec navigation-compose 2.9.2 ; repli CSV documenté si le type de collection n'est pas supporté.
- **Nom scientifique** : `scientificNameFull` partout où la maquette montre « Papaver dubium. L » (M-3) ; le canonique n'est pas mappé faute de consommateur.
- **Aucune renumérotation FR** (M-13) ; « 6bis » reste une précision de forme.
- Cette phase n'écrit **que** ce `tasks.md` ; aucune branche, aucun commit, aucune implémentation.

---

## Implémentation (branche `feat/008-creer-quiz-selection-especes`, 2026-12-12)

Branche locale créée depuis `main@474f535`, **non mergée, non poussée** (revue utilisateur). `git add` par chemins explicites. La tranche api (`api` `feat/008-creer-quiz-selection-especes`) a été implémentée d'abord ; le SDK 0.7.0 régénéré est consommé par `includeBuild("../api/sdk")`.

### Commits

| Sha | Message | Tâches |
|---|---|---|
| `9d6b06b` | `docs(008): add species selection spec, plan, checklist and tasks` | T432 |
| `a176028` | `feat(species-select): search species through the sdk 0.7.0` | T433–T436 |
| `056f2f8` | `feat(species-select): add the species search and selection state` | T437, T438 |
| `ad911a7` | `feat(species-select): add the specie card and the species adding screen` | T439–T441 |
| `72b83b1` | `feat(quiz-create): list, remove and add the species of the quiz draft` | T442–T445 |
| (ce commit) | `docs(008): record the mobile implementation and flow-back` | T446, flow-back 007 |

### Gates (commandes et chiffres réels)

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` (baseline T432) | exit 0 |
| `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` | `org.plantaludum:plantaludum-api-kotlin-sdk:0.7.0 -> project :sdk` (composite) |
| `./gradlew :shared:testAndroidHostTest` (T446) | **exit 0 ; 241 tests, 0 échec** (dont `SpeciesSearchRepositoryTest` 7, `SpeciesSelectViewModelTest` 16, `CreateQuizViewModelTest` 15, `QuizCreateRepositoryTest` 6, `SpeciesSelectionResultTest` 2) |
| `./gradlew :shared:iosSimulatorArm64Test` | exit 1 ; 247 tests, **1 échec : `SharedCommonTest.gbifOccurrenceTest`** (`DarwinHttpRequestException`, appel réseau GBIF réel) — même test et même exception que l'échec préexistant consigné et reproduit sur `main` en 007 ; aucun fichier GBIF touché par ce lot ; toléré, non réparé (hors lot) |
| `./gradlew :androidApp:assembleDebug` | exit 0 |
| Parité i18n (`grep -o 'name="…"'` triés, diff des 3 dossiers) | identique ; 114 chaînes + 4 pluriels par dossier |

`git diff main --name-only` : aucun fichier Room/schéma/migration, aucun `build.gradle.kts`, seule la version `plantaludum-apiSdk` change dans `gradle/libs.versions.toml` ; aucun appel `ObservationsApi.getTaxonImages`, aucun `TaxonMetadataResolver` ni DAO dans le code ajouté.

### Écarts par rapport aux tâches

- **T437** : la sélection est une liste de `SpeciesCandidate` (domaine `species-select`), pas de `DraftSpecies` : la feature d'ajout ne dépend pas de `quiz-create`. `AppShell` convertit en `DraftSpecies` au moment d'écrire le résultat.
- **T439** : le crédit de chaque photo est un badge posé sur la photo (comme la maquette) qui réutilise `attributionLabel` et la chaîne `feed_image_attribution` d'`explore` ; le composant `ImageAttribution` lui-même ajoute une marge de 16 dp prévue pour une ligne sous l'image, trop large pour un tiers de carte. Sans nom français, la carte n'affiche que le nom scientifique (italique) au lieu de le répéter sur deux lignes. Le chargement d'une photo montre le fond `surfaceContainerHigh` (pas d'état PENDING dans la réponse de recherche).
- **T440** : clés ajoutées en plus de la liste : `select_add_action_none` (« Ajouter » sans compte, à 0), `select_capacity_reached` (plus aucune place) et `select_retry` (un seul « Réessayer » pour la page et le pied de liste, à la place de `select_load_more_retry`). 18 chaînes et 2 pluriels par dossier, parité vérifiée (114 chaînes, 4 pluriels par dossier).
- **T441** : le retour système n'a pas de `BackHandler` dédié : la pile de navigation dépile l'écran, ce qui revient à « Annuler » (aucun résultat écrit).
- **T442** : `CreateQuizEvent.ShowComingSoon` est supprimé (plus d'émetteur) ; le snackbar disparaît de `CreateQuizScreen`.
- **T444** : `List<Long>` est accepté tel quel comme argument de route (navigation-compose 2.9.2) ; aucun repli CSV. Le résultat passe par `SpeciesSelectionResult` (clé, JSON, décodage tolérant) ; le formulaire supprime la clé **avant** d'appliquer la sélection.
- **T445** : `SpeciesSelectionResultTest` (aller-retour JSON, valeur illisible ignorée) ajouté ; `QuizCreateRepositoryTest` gagne le cas « 11 espèces ⇒ 400 ⇒ `Validation` ».

### Ce qui reste — T447 (non jouée, aucun appareil piloté)

Validation appareil V1..V8 à jouer par l'utilisateur, avec l'API 008 lancée localement (voir le rapport de phase). Ne pas cocher T447 avant.

## Retours de revue d'implémentation — boucle 1 (utilisateur, 2026-12-12)

| # | Retour | Traitement | Commit |
|---|---|---|---|
| 0 | Modification de style de l'utilisateur, non commitée (`SpeciesSelectScreen.kt`, barre d'action : `disabledContainerColor = surfaceContainer` sur « Ajouter », `containerColor = surface` sur « Annuler ») | **Reprise telle quelle**, commitée seule et en premier ; aucun retour suivant ne touche ces lignes | `f6302f7` `style(species-select): soften the action bar buttons` |
| 1 | Un seul média par taxon (le média de preview) ; l'écran n'affiche qu'une photo | `SpeciesCandidate.photo: MediaUi?` mappé depuis `previewMedia` ; `SpecieCard` à photo unique pleine largeur + badge de crédit + « Image indisponible » ; galerie 3/2/1/0 et `SPECIES_MAX_PHOTOS` supprimés ; tests repository (photo unique, champ absent/`null`) et ViewModel à jour. Aucune clé i18n n'était propre à la galerie : rien à retirer, l'attribution (`feed_image_attribution`) et `feed_image_unavailable` restent | `7354253` `feat(species-select): show one preview photo per species card` |
| 2 | Modal de confirmation avant suppression d'une espèce du brouillon | `pendingRemoval` dans l'état ; `OnRemoveSpeciesClick` / `OnSpeciesRemoved` / `OnRemovalDismissed` ; `AlertDialog` (« Supprimer » en `error`, « Annuler ») ; 3 clés ×3 dossiers ; 3 tests ViewModel | `a24cbd8` `feat(quiz-create): confirm before removing a species from the draft` |

Aucun test Compose dans le dépôt : le rendu de la carte et de la modal est prouvé par la validation appareil (V2, V6) et la revue du diff.

Gates de la boucle 1 : `./gradlew :shared:testAndroidHostTest` exit 0, **245 tests, 0 échec** (dont `CreateQuizViewModelTest` 18, `SpeciesSearchRepositoryTest` 8, `SpeciesSelectViewModelTest` 16) ; `./gradlew :shared:iosSimulatorArm64Test` 251 tests, seul échec `SharedCommonTest.gbifOccurrenceTest` (`DarwinHttpRequestException`, préexistant, toléré) ; `./gradlew :androidApp:assembleDebug` exit 0 ; parité i18n des 3 dossiers (117 chaînes + 4 pluriels chacun) ; `dependencyInsight` toujours `0.7.0 -> project :sdk`.

