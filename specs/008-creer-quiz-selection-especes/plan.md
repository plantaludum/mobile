# Implementation Plan: 008-creer-quiz-selection-especes — Écran d'ajout d'espèces, Specie Card, résumé/suppression, plafond 10 (mobile)

**Branch**: `feat/008-creer-quiz-selection-especes` (à créer en implement, depuis `main`) | **Date**: 2026-12-12 | **Statut**: **Approved (review utilisateur 2026-12-12, décisions t2/t6/t8 verrouillées)** | **Spec**: [spec.md](./spec.md) (Approved 2026-12-12) | **Tranche API**: `api/specs/008-creer-quiz-selection-especes/plan.md`

## Summary

Le bouton « Ajouter une espèce » du formulaire (007) pousse un **écran d'ajout pur** : recherche par nom (debounce, seuil 2, token d'obsolescence), **Specie Card** (≤ 3 photos + attribution), **load-more par pages de 5**, sélection multiple **vierge à chaque ouverture**, barre « Ajouter (n) / Annuler ». Les espèces déjà au brouillon sont **exclues par le serveur** (`excludeTaxonIds`), jamais affichées. Le formulaire devient l'écran de **gestion** : liste ordonnée avec nom vernaculaire/scientifique et suppression, plafond **10** (entrée bloquée + message). SDK **0.7.0** via `includeBuild`, sans release.

## Technical Context

**Language/Version**: Kotlin 2.4.0 Multiplatform, Compose Multiplatform 1.11.1, Material 3 `1.11.0-alpha07`, Koin, Ktor 3.5.0, navigation-compose 2.9.2.
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.7.0** (`gradle/libs.versions.toml` : `plantaludum-apiSdk` 0.6.0 → 0.7.0 ; `includeBuild("../api/sdk")`), `icons-lucide`, Coil (images, déjà utilisé).
**Storage**: aucune écriture, **aucune lecture Room**, aucune nouvelle table (FR-011).
**Testing**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`) ; pas de test d'UI Compose dans le dépôt.
**Constraints**: appels via le SDK ; i18n `values`/`values-en`/`values-fr` ; code en `commonMain`.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — specify + clarify intégrés ; plan écrit ; checklist, tasks, analyze à suivre |
| SDK via la couche data ; version publiée | PASS **avec réserve assumée** — 0.7.0 via `includeBuild`, **pas de publication** (décision utilisateur : app non déployée ; même dérogation que 0.6.0) |
| Cache et persistance | PASS — aucun accès Room |
| i18n 3 dossiers | PASS — §H |
| États d'écran | PASS — vide (invitation), chargement, aucun résultat, erreur + réessayer, plafond atteint, retour système |
| Figma `0:1` | PASS — `469:6166`, `52:4099`, `109:4462` ; écarts consignés (spec) |
| Attribution des photos | PASS — `ImageAttribution` sur chaque photo (FR-003) |
| Périmètre MVP | PASS — aucun élément hors MVP |
| Tests et gates | PASS — §Tests, §Gates |

## Couverture des FR

| FR | Comment | § |
|---|---|---|
| FR-001 navigation | `SpeciesSelectRoute`, `AppShell`, `OnAddSpeciesClick` | B |
| FR-002 recherche | `SpeciesSelectViewModel` (debounce, seuil, token) | D |
| FR-003/004 Specie Card | `SpecieCard` | E |
| FR-005 actions | barre Ajouter/Annuler, résultat | C, F |
| FR-006/007 résumé + suppression | `SpeciesSection` + `DraftSpecies` | G |
| FR-008 publication | `CreateQuizViewModel` inchangé sauf brouillon enrichi | G |
| FR-009 états | `SpeciesSelectState` | D |
| FR-010 i18n | 3 dossiers | H |
| FR-011 cache | aucun DAO injecté | — |
| FR-012 SDK | `SpeciesSearchRepository` via `TaxaApi.searchTaxons` | A |
| FR-013 plafond 10 | `MAX_SPECIES`, `remainingSlots`, bouton désactivé | G |
| FR-014 écran d'ajout pur | route sans pré-sélection, `excludeTaxonIds` | B, D |
| FR-015 pagination 5 | `PAGE_SIZE = 5`, load-more | D |

## Project Structure

```text
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/species-select/domain/{SpeciesSearchRepository,SpeciesSearchResult,SpeciesCandidate}.kt   # NOUVEAU (PAGE_SIZE, MIN_TERM_LENGTH, erreurs)
├── features/species-select/data/DefaultSpeciesSearchRepository.kt        # NOUVEAU (TaxaApi.searchTaxons, mapping erreurs)
├── features/species-select/presentation/{SpeciesSelectState,SpeciesSelectViewModel,SpeciesSelectScreen}.kt  # NOUVEAU
├── features/species-select/presentation/components/SpecieCard.kt         # NOUVEAU (ou core/ui/components si partagé — voir §E)
├── features/species-select/di/SpeciesSelectModule.kt                     # NOUVEAU
├── features/quiz-create/domain/{QuizCreateRepository.kt}                 # + MAX_SPECIES = 10, DraftSpecies
├── features/quiz-create/presentation/{CreateQuizState,CreateQuizViewModel,CreateQuizScreen}.kt  # brouillon enrichi, résumé, suppression, plafond
├── core/di/initKoin.kt                                                   # + speciesSelectModule
└── app/shell/{AppShell,TopLevelDestination,AppNavigationBar}.kt          # SpeciesSelectRoute, résultat de navigation
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
gradle/libs.versions.toml                                                 # plantaludum-apiSdk = "0.7.0"
shared/src/commonTest/kotlin/…/features/species-select/{SpeciesSearchRepositoryTest,SpeciesSelectViewModelTest}.kt   # NOUVEAU
shared/src/commonTest/kotlin/…/features/quiz-create/CreateQuizViewModelTest.kt   # ÉTENDU
```

## Design

### A. Données (FR-012, FR-015)

- `SpeciesSearchRepository.search(term: String, excludeTaxonIds: List<Long>, page: Int): Either/Result<SpeciesPage, SpeciesSearchError>` ; `SpeciesPage(items: List<SpeciesCandidate>, page, totalElements, hasMore)` ; `SpeciesCandidate(taxonId, scientificName, vernacularName?, media: List<MediaUi>)` — `displayName` = vernaculaire sinon scientifique (règle partagée, `vernacularLineText`).
- `DefaultSpeciesSearchRepository` : `TaxaApi.searchTaxons(q, page, size = PAGE_SIZE (5), excludeTaxonIds)` ; erreurs par statut HTTP (400/401/réseau/serveur) comme `SearchQuizRepository` ; **jamais** de route HTTP ad hoc ; aucun Room.
- Garde client : `excludeTaxonIds` = ids du brouillon (≤ 9 en pratique).

### B. Navigation et résultat (FR-001, FR-014)

- `@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<Long>, val remainingSlots: Int)` ; `composable<SpeciesSelectRoute>` dans `AppShell`, bottom bar visible, Explorer sélectionné (extension de la condition de `AppNavigationBar` comme `CreateQuizRoute`).
- `CreateQuizScreenRoot` reçoit `onAddSpecies: (excluded, remaining) -> Unit` ; l'`OnAddSpeciesClick` du ViewModel émet un `CreateQuizEvent.OpenSpeciesSelect(excluded, remaining)` (remplace `ShowComingSoon` pour ce chemin ; `ShowComingSoon` reste déclaré si d'autres usages, sinon supprimé — vérifier).
- **Transport du résultat** : l'écran d'ajout dépose la sélection (`List<DraftSpecies>` sérialisée JSON) dans `savedStateHandle` de l'entrée précédente (`CreateQuizRoute`) puis `popBackStack()` ; `CreateQuizScreenRoot` observe la clé et émet `OnSpeciesAdded(species)` — survit à la mort de processus, aucun singleton global. **Décision t6=A (utilisateur, 2026-12-12) : `savedStateHandle`.** Alternative écartée : holder Koin `SpeciesSelectionResultHolder` (perd le résultat si le processus meurt entre les deux écrans).
- Le `CreateQuizViewModel` reste lié à l'entrée `CreateQuizRoute` (brouillon préservé pendant que l'écran d'ajout est au-dessus).

### C. Modèle du brouillon (FR-006, FR-007)

- `DraftSpecies(taxonId: Long, vernacularName: String?, scientificName: String)` (serializable) ; `CreateQuizState.species: List<DraftSpecies>` ; `taxonIds` devient propriété dérivée (`species.map { it.taxonId }`) → `hasEnoughSpecies`, `canSubmit`, payload `createQuiz` inchangés.
- **Évolution de 007** : `CreateQuizAction.OnSpeciesChanged(taxonIds: List<Long>)` (jamais émise) est **remplacée** par `OnSpeciesAdded(species)` et `OnSpeciesRemoved(taxonId)` ; les tests 007 qui utilisaient `OnSpeciesChanged` sont adaptés (documenté en flow-back 007).
- `OnSpeciesAdded` : concatène en **dédoublonnant par `taxonId`** (garde de défense, l'exclusion serveur rend le doublon impossible) et **tronque à `MAX_SPECIES`** ; `OnSpeciesRemoved` : retire ; `canSubmit` recalculé ; `MAX_SPECIES = 10` dans `quiz-create/domain` (miroir de `MIN_SPECIES`) ; `isAtCapacity`, `remainingSlots` dérivés.

### D. Écran d'ajout — ViewModel (FR-002, FR-009, FR-015)

`SpeciesSelectState(term, results: List<SpeciesCandidate>, selected: LinkedHashMap/List<DraftSpecies> (ordre de sélection), isLoading, isLoadingMore, hasMore, error, hasSearched, remainingSlots)` ; actions : `OnTermChange`, `OnToggle(candidate)`, `OnLoadMore`, `OnRetry`, `OnConfirm`, `OnCancel/OnBack`.

- Motif `SearchViewModel` (EXP-02A) : debounce 300 ms (constante `DEBOUNCE_MILLIS`), `MIN_TERM_LENGTH = 2` (sous le seuil : aucune requête, liste vide, état « invitation »), annulation de la requête en vol + **token d'obsolescence**, la liste reste visible pendant la recherche.
- `PAGE_SIZE = 5` ; load-more : page n+1 si `hasMore` ; erreur de page suivante **non destructive** (items conservés, « Réessayer » ligne de pied) ; déduplication défensive par `taxonId` entre pages.
- **Sélection** : état local vierge à l'ouverture ; `OnToggle` ajoute/retire ; si `selected.size == remainingSlots` les non sélectionnées sont **désactivées** (`enabled=false`) et un message de plafond (« Vous pouvez ajouter encore N espèce(s) ») s'affiche ; la sélection survit aux erreurs et aux nouvelles recherches (carte déjà sélectionnée qui réapparaît dans un autre résultat reste cochée).
- `OnConfirm` (désactivé à 0) : émet l'événement de fin avec la sélection ordonnée ; `OnCancel`/retour système : sans résultat.
- **Aucun filtrage local** ; **aucune pré-coche** ; les ids exclus sont passés tels quels à chaque page (stable pendant la vie de l'écran).

### E. Specie Card (PLANT-63, FR-003/FR-004)

`SpecieCard(candidate, selected, enabled, onToggle)` : header vernaculaire (`primary`, 12) + scientifique italique (`onSurface`) ; galerie de **≤ 3** images (hauteur 223, coins 12, `ContentScale.Crop`) avec `ImageAttribution` **sur chaque photo** ; 0 photo ⇒ placeholder `feed_image_unavailable` (état de données) ; état sélectionné = bordure `primary` + halo + coche (indicateur non-couleur) ; neutre = bordure `outlineVariant` ; désactivé = atténué + non focalisable ; `toggleable`/`Role.Checkbox` sur la carte entière, `stateDescription` i18n, libellé = noms. Emplacement : `features/species-select/presentation/components/` ; **promotion en `core/ui/components`** si un second consommateur apparaît (non dans ce lot — YAGNI ; PLANT-63 « réutilisable » = paramétrable et sans dépendance feature). Réutilise `vernacularLineText` et `ImageAttribution`.

### F. Écran — mise en page (maquette `469:6166`, guide)

App bar Small/Flat « Ajouter une espèce » + chevron retour ; `OutlinedTextField` (label « Nom scientifique ou vernaculaire ») ; instruction sous le champ ; `LazyColumn` de Specie Cards (marges 16, gap 16, padding bas = hauteur de la barre) + ligne de pied load-more/erreur ; barre d'action sur dégradé `surface` (motif `ActionBar` 007, remonte avec le clavier) : « Ajouter (n) » plein, « Annuler » outline. États : invitation (champ vide), chargement initial, vide (« Aucune espèce trouvée » — peut aussi signifier « toutes déjà ajoutées » : formulation neutre), erreur + « Réessayer », plafond.

### G. Formulaire (FR-006/007/013, Q6=B)

`SpeciesSection` : titre + compte (pluriel `detail_species_count`) ; aide `create_species_min_hint` si < 4 ; **liste** des `DraftSpecies` (`ListItem` 64 dp : headline vernaculaire/repli scientifique, supporting scientifique italique, trailing `IconButton` supprimer avec `contentDescription` i18n incluant le nom) ; bouton « Ajouter une espèce » **désactivé à 10** avec message `create_species_max_reached` visible (pas seulement un bouton grisé) ; suppression sans dialogue.

### H. i18n (FR-010)

Clés ×3 dossiers : `select_title`, `select_search_label`, `select_instruction`, `select_add_action` (pluriel avec compte), `select_cancel_action`, `select_empty`, `select_prompt` (invitation), `select_remaining_slots` (pluriel), `select_card_selected/unselected` (state description), `select_load_more_error`, `create_species_remove` (a11y), `create_species_max_reached`. Vérif de synchronisation des 3 fichiers (script/grep) en gate.

## Tests

| Fichier | Cas |
|---|---|
| `SpeciesSearchRepositoryTest` (MockEngine) | requête `GET /taxons/search` avec `q`, `size=5`, `excludeTaxonIds` répétés ; mapping page/`hasMore` ; 400/401/réseau/serveur ; media ≤ 3 → `MediaUi` ; vernaculaire nul → repli |
| `SpeciesSelectViewModelTest` | sous le seuil aucune requête ; debounce ; token d'obsolescence ; pagination 5 (page 2 ajoutée, `hasMore` faux au bout) ; **exclusion transmise à chaque page** ; erreur page suivante non destructive ; toggle ; **plafond** (`remainingSlots`) désactive/bloque ; sélection survit erreur/nouvelle recherche ; `OnConfirm` désactivé à 0 et émet l'ordre de sélection ; `OnCancel` n'émet rien ; état vide vs erreur |
| `CreateQuizViewModelTest` (étendu) | `OnSpeciesAdded` concatène à la suite, dédoublonne, tronque à 10 ; `OnSpeciesRemoved` ; `canSubmit` à 3/4/10 ; `OnAddSpeciesClick` émet `OpenSpeciesSelect(excluded, remaining)` ; **bloqué à 10** (aucun événement) ; soumission avec 10 espèces inchangée (payload dans l'ordre) |
| `QuizCreateRepositoryTest` | inchangé (non-régression `createQuiz`) ; cas 11 espèces ⇒ `400` mappé |
| i18n | script de synchro des clés des 3 dossiers |

## Risques

| Risque | Mitigation |
|---|---|
| Dépend de l'API non publiée (`searchTaxons`, `excludeTaxonIds`, 400 > 10) | `includeBuild` ; implémenter l'api d'abord ; gate de régénération |
| Exclusion serveur : si l'API ignore `excludeTaxonIds` (régression), doublons possibles | dédoublonnage défensif `OnSpeciesAdded` ; test d'intégration côté api |
| « Aucune espèce trouvée » ambigu quand tout le catalogue correspondant est déjà au quiz | libellé neutre ; cas rare (catalogue DEV 32 taxons) — point d'observation de la validation appareil (gate 6), pas une décision ouverte |
| Catalogue DEV petit, photos absentes (cache froid) | placeholders ; hors lot : pré-chauffage |
| Résultat de navigation perdu / double émission | savedStateHandle consommé puis supprimé ; test ViewModel idempotent |
| Plafond désynchronisé api/mobile | constante miroir + 400 côté serveur (message mappé) ; test 11 |
| Changement d'API interne de 007 (`OnSpeciesChanged`) | tests 007 adaptés ; flow-back 007 |
| Maquette radio/« sélectionné » vs écran d'ajout pur | écarts consignés en spec |

## Gates

1. `./gradlew :shared:testAndroidHostTest`
2. `./gradlew :shared:iosSimulatorArm64Test` (code commun touché)
3. `./gradlew :androidApp:assembleDebug`
4. Synchronisation i18n des 3 dossiers ; aucune chaîne en dur ; aucun nom d'espèce en dur.
5. SDK 0.7.0 résolu **par `includeBuild`** (pas de release) ; `libs.versions.toml` cohérent.
6. Validation appareil (parcours complet : ajouter ×2, exclusion visible, plafond 10, suppression, publication) — après l'api.

## Addendum — revue d'implémentation (utilisateur, 2026-12-12) — statut Approved maintenu

- §A/§E : `SpeciesCandidate.photo: MediaUi?` remplace `media: List<MediaUi>` ; le repository mappe `previewMedia`. `SpecieCard` : une photo pleine largeur (hauteur 223, coins 12, `Crop`), badge de crédit, « Image indisponible » sans photo ; la galerie 3/2/1/0 est supprimée.
- §C/§G : `CreateQuizState.pendingRemoval: DraftSpecies?` ; actions `OnRemoveSpeciesClick` (ouvre la modal), `OnSpeciesRemoved` (confirmation, inchangée), `OnRemovalDismissed` (annulation). `AlertDialog` avec « Supprimer » en couleur `error`.
- §H : clés `create_species_remove_title`, `create_species_remove_message`, `create_species_remove_confirm` ×3 ; « Annuler » réutilise `create_action_cancel`.
- §Tests : `CreateQuizViewModelTest` (corbeille ⇒ demande sans changement ; annuler ⇒ rien ne change ; confirmer ⇒ retrait), `SpeciesSearchRepositoryTest` (photo unique, champ absent ou `null`).
