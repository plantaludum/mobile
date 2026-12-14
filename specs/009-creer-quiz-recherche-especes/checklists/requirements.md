# Specification Quality Checklist: 009-creer-quiz-recherche-especes — Langue de l'appareil, images progressives, écran de sélection épuré (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-14
**Updated**: 2026-12-14 (phase `speckit-checklist`, Spec Kit light — **vérification seule** : aucun `spec.md`/`plan.md` modifié, aucun code, aucune branche, aucun commit, aucun build ni test lancé)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md) | **Tranche API**: [api/specs/009-creer-quiz-recherche-especes/checklists/requirements.md](../../../../api/specs/009-creer-quiz-recherche-especes/checklists/requirements.md)
**Statut**: spec **Approved** (Q1..Q12, 2026-12-14) et plan approuvé par le lead le 2026-12-14 (l'en-tête du `plan.md` dit encore « Draft », M-7). Les **14 FR** sont couvertes par le plan et par un test, une gate ou une validation appareil. **Aucune divergence bloquante sur le fond** ; **1 prérequis de coordination non tranché** (M-1 : DataStore exige d'éditer `shared/build.gradle.kts`, modifié et non commité) et **3 constats à porter en `tasks` avant d'écrire le code** (M-2 fichier d'écriture du cache, M-3 FR-004 sans test, M-4 cas de fraîcheur manquant).

## Content Quality

- [x] Focus sur le comportement observable (noms dans la langue de l'appareil, cartes réduites aux noms puis agrandies par l'image, relances bornées, scroll remis en haut au nouveau terme, toggle « Photo » mémorisé, nav bar absente, insets/clavier) et sur le contrat consommé (SDK 0.9.0 par `includeBuild`, `includePreview`, `previewStatus`, lecture groupée, Room v6, DataStore)
- [x] Sections obligatoires complétées (Contexte, Maquette + node IDs, État des lieux, US1..US3, FR-001..FR-014, Hors périmètre, Risques et dépendances, Q1..Q12 « effets mobiles », Flow-back) — **sans `Key Entities` ni `Success Criteria` numérotés** ; les scénarios et les gates en tiennent lieu
- [x] Décisions Q1..Q12 intégrées **avec leur effet mobile** (colonne dédiée), y compris les renversements assumés (nav bar masquée contre 007/008, 1 photo, pas de placeholder)
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; les 4 points ouverts spécifiquement mobiles (OQ7..OQ10) sont tranchés par leur recommandation
- [x] Exigences testables ; les preuves purement visuelles (carte qui grandit, toggle, search bar, insets, clavier) sont portées par une validation appareil nommée (gate 6), assumé pour une tranche UI sans infra Compose (constat 008 confirmé)
- [x] Périmètre borné (Hors périmètre : choix manuel de la langue, traduction de l'interface au-delà de EN/FR, galerie multi-photos, refonte de la recherche de quiz, autres changements du formulaire, tri/filtres, offline-first, release SDK)
- [x] Détail d'implémentation borné aux artefacts normés (`SystemLanguage`, `AcceptLanguagePlugin`, `TaxonEntity.vernacularLanguage`, `PlantaludumSearchBar`, `UserPreferences`, `resultsGeneration`, routes) — assumé pour une tranche UI + data
- [x] Aucun secret ni configuration locale dans `specs/`

## Requirement Completeness

- [x] **PLANT-48 — noms dans la langue de l'appareil** couvert : FR-001 (`expect/actual` tag + langue), FR-002 (`Accept-Language` à chaque requête), FR-003 (fraîcheur du cache liée à la langue), FR-004 (aucun repli côté app) ; preuve `SystemLanguageTest`, `AcceptLanguagePluginTest`, `TaxonMetadataResolverTest`, migration Room, `FavoriteRepositoryTest`
- [x] **PLANT-65 — noms affichés pendant que les images arrivent** couvert : FR-005 (carte réduite aux noms, aucun placeholder), FR-006 (relances bornées 1/2/3/3 s, annulation, jamais de retrait ni de réordonnancement), FR-007 (scroll au nouveau terme) ; preuve `SpeciesSelectViewModelTest`
- [x] **PLANT-65 — recherche (« quelicot » ⇒ « Coquelicot »)** couvert côté API (miroir FR-004, Q5) et déclaré sans code mobile (US2 #5) — la preuve est la validation appareil de la gate 6
- [x] **PLANT-69 — écran épuré** couvert : FR-008 (search bar seule `469:6340`, indicateur fin, « quiz complet »), FR-009 (toggle « Photo » mémorisé, coupé = rien n'est chargé), FR-010 (nav bar absente, insets/clavier) ; FR-012 (i18n) et validation appareil
- [x] **Q4 — invalidation des noms en cache** épinglée : FR-003, plan §B (colonne `vernacularLanguage`, `MIGRATION_5_6`, résolveur, snapshot favoris) ; l'ancienne règle « fraîche sans réécriture » est identifiée au code (`TaxonMetadataResolver.kt` l. 31-38)
- [x] **Q10 — toggle actif par défaut et mémorisé** épinglé : FR-009, `UserPreferences` (DataStore), défaut `true`, non effacé à la déconnexion (OQ10)
- [x] **Q11 — 1 photo** épinglé : FR-005, plan §E (zone photo conditionnée à `showPhotos && photo != null && chargement réussi`) ; aligné sur le miroir API (`previewMedia` singulier)
- [x] **Q12 — en-tête** épinglé : FR-008, composant extrait de `QuizSearchBar` (vérifié : `features/search/.../components/QuizSearchBar.kt`, pilule 56 dp, loupe, effacer), placeholder `select_search_label` = « Nom scientifique ou vernaculaire » dans `values-fr` (vérifié)
- [x] **SDK 0.9.0 via `includeBuild`, sans release** épinglé : FR-011, plan §Technical Context/§I ; `settings.gradle.kts` l. 41 `includeBuild("../api/sdk")` (vérifié) ; `libs.versions.toml` l. 20 `0.8.0` (vérifié)
- [x] **Room reste un cache** épinglé : FR-003, plan §B (une colonne, migration manuelle v5 → v6, aucun moteur de sync) ; base en v5 avec `MIGRATION_1_2`..`MIGRATION_4_5` (vérifié)
- [x] Scénarios d'acceptation définis (US1 Independent Test, US2 5, US3 4)
- [x] Cas limites identifiés : hors ligne (noms anciens servis), passage de langue, item `PENDING` qui n'arrive jamais, relance en échec (silencieuse), changement de terme pendant une relance, coupure du toggle, plafond atteint, insets avec clavier, retour système sans app bar
- [x] Dépendances/assumptions identifiées : chantier I de l'API (SDK 0.9.0) avant le mobile, DataStore KMP à versionner avec Kotlin 2.4, fichiers locaux non commités à préserver, iOS `NSLocale.preferredLanguages` (et non `currentLocale`)

## Feature Readiness

- [x] Chaque FR a un scénario et un test/une validation nommés — matrice §1 ; **8 `covered`**, **3 `testable`** (FR-004, FR-005, FR-008), **3 `traceable`** (FR-011, FR-012, FR-014)
- [x] Les scénarios couvrent les flux principaux : nom dans la langue, changement de langue, page sans image, image qui arrive, nouveau terme, toggle, écran épuré, plafond, retour
- [x] Les invariants de constitution sont respectés (matrice §6) : SDK via la couche data, dépendances par catalogue, Room = cache, i18n 3 dossiers, états d'écran, Figma avec node IDs, attribution, gates Gradle
- [x] Les flow-backs sont consignés (008, 007, 006, 005) — exécution planifiée en implement
- [x] Les décisions Q1..Q12 et OQ7..OQ10 sont reflétées sans contradiction de fond ; les écarts sont des précisions de fichier (M-2), de test (M-3, M-4), de forme (M-5..M-7)
- [x] Le miroir API est cohérent : même `Accept-Language`, même repli serveur, même `previewStatus`, même lecture groupée `GET /observations/taxa/previews`, `includePreview`, SDK 0.9.0, 1 image (matrice §4)
- [x] Les risques du plan couvrent les points sensibles (contrat API non prêt, DataStore/Kotlin 2.4, fichiers non commités, insets sans nav bar, sauts de mise en page, `NSLocale.currentLocale` par erreur)

## Phase checklist — vérification des exigences (2026-12-14)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §Tests) |
| `testable` | scénario présent, preuve **manuelle** (validation appareil) ou partielle (état/événement testé, rendu ou navigation non testés) |
| `traceable` | exigence de livraison/contrat suivie par une gate, un diff ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 `expect/actual` `getSystemLanguageTag()` / `getSystemLanguage()` | Q1 ; plan §A | US1 Independent Test | `SystemLanguageTest` (`zh-Hans-CN` ⇒ `zh`, `nb-NO` ⇒ `nb`, tag non vide sur Android host et simulateur iOS) ; actuals lues au diff | **covered** |
| FR-002 `Accept-Language` à chaque requête, client Plantaludum seul | Q1 ; plan §A | US1 | `AcceptLanguagePluginTest` (en-tête posé, **réévalué** entre deux appels, en-tête explicite conservé) ; `ApiClient` porte bien un `configure` où installer le plugin (vérifié) | **covered** |
| FR-003 fraîcheur du cache liée à la langue (marqueur + Room v6) | Q4 ; plan §B | US1 #2 | `TaxonMetadataResolverTest` (même langue ⇒ servie, autre langue ⇒ rafraîchie, `null` ⇒ rafraîchie, périmée sans taxon ⇒ servie), migration 5 → 6, `FavoriteRepositoryTest` | **covered** (+ M-2, M-4) |
| FR-004 aucun repli de langue dans l'app | Q2/Q3 ; plan §Couverture (« `displayName` inchangé ») | US1 | **aucun test nommé** : `displayName` replie déjà sur `scientificNameFull` (`SpeciesSearchRepository.kt` l. 38-42), mais rien n'asserte l'absence de repli | **testable** (+ M-3) |
| FR-005 carte sans image réduite aux noms et à la case, aucun placeholder | Q11 ; plan §E | US2 #1/#2 | `SpecieCard` : zone photo rendue seulement si `showPhotos && photo != null && chargement réussi` ; **validation appareil** (aucune infra Compose, vérifié en 008) | **testable** |
| FR-006 relances de la lecture groupée (≤ 4 : 1/2/3/3 s), annulation, jamais de retrait | Q6 ; plan §D | US2 #2, #3, #4 | `SpeciesSelectViewModelTest` : relances en temps virtuel, arrêt sans `PENDING`, abandon après 4 ⇒ `UNAVAILABLE`, ordre et sélection conservés, annulation au nouveau terme et à la coupure, échec silencieux | **covered** |
| FR-007 reset du scroll au nouveau terme uniquement | plan §E | US3 #3 | `SpeciesSelectViewModelTest` : `resultsGeneration++` sur la première page d'un terme et sur la réactivation du toggle ; pas sur page suivante ni sur images ; rendu **appareil** | **covered** (état) + appareil |
| FR-008 en-tête : search bar seule, indicateur fin, « quiz complet » | Q12 ; plan §E | US3 #1 | `PlantaludumSearchBar` extrait (diff sans changement visuel) ; `QuizSearchBar` délègue ; rendu et TalkBack **appareil** ; clé `select_quiz_full` à créer (vérifié absente) | **testable** |
| FR-009 toggle « Photo » actif par défaut, mémorisé, coupé = rien n'est chargé | Q10 ; plan §C/§D | US2 #2, US3 #2 | `UserPreferencesTest` (défaut `true`, écriture relue), `SpeciesSelectViewModelTest` (off ⇒ `includePreview=false`, aucune relance ; on ⇒ page 0 relancée, `resultsGeneration++`, sélection gardée) | **covered** |
| FR-010 nav bar masquée sur `CreateQuizRoute` et `SpeciesSelectRoute`, insets/clavier gérés par les écrans | Q12 rev. ; plan §F | US3 #1, #4 | `showsNavigationBar` (fonction pure) faux sur les 2 routes, vrai ailleurs ; **validation appareil** Android (gestes et 3 boutons) + iOS (indicateur, clavier) | **covered** (état) + appareil |
| FR-011 recherche et lecture groupée via le SDK généré, aucune route ad hoc | plan §D | US1/US2 | `SpeciesSearchRepositoryTest` (`includePreview` transmis, `getTaxaPreviews` avec `taxonIds`, mapping des statuts, erreurs) ; gate 5 (`includeBuild`, `libs.versions.toml`) | **traceable** (gate) |
| FR-012 nouvelles chaînes ×3, chaînes inutiles retirées | plan §G | US3 | script de synchronisation des 3 dossiers (gate 4) ; clés à créer/vérifier (§5 ci-dessous) | **traceable** (parité i18n) |
| FR-013 états d'écran conservés (invitation, chargement, vide, erreur + réessayer, erreur de page suivante) et sélections survivantes | plan §D | US2, US3 | `SpeciesSelectViewModelTest` (états 008 non régressés, sélections conservées à l'erreur, au toggle et aux nouvelles recherches) | **covered** |
| FR-014 tests + gates (`testAndroidHostTest`, `iosSimulatorArm64Test`, `assembleDebug`) | plan §Tests/§Gates | — | gates 1-3 ; validation appareil 6 après le lot API | **traceable** (gates) |

**Success criteria** : la spec 009 ne définit **pas** de `SC-xxx` numérotés ; les scénarios US1..US3 et les 6 gates en tiennent lieu. Sur les 14 FR : **8 `covered`** (FR-001, FR-002, FR-003, FR-006, FR-007, FR-009, FR-010, FR-013 — FR-007 et FR-010 avec preuve d'état + validation appareil), **3 `testable`** (FR-004, FR-005, FR-008), **3 `traceable`** (FR-011, FR-012, FR-014).

**Revue FR par FR (spec ↔ plan)** : FR-001 ↔ plan §A — les deux fonctions et les deux actuals sont décrites, `NSLocale.currentLocale` explicitement écartée ; Testable sur simulateur. FR-002 ↔ plan §A — plugin `onRequest` évalué par requête, client Plantaludum seul (le client GBIF est une autre instance, vérifié `ApiClient.kt`). FR-003 ↔ plan §B — colonne, migration, règle de fraîcheur et snapshot favoris ; le fichier qui écrit le marqueur n'est pas nommé (M-2) et le cas « nom servi en repli » manque (M-4). FR-004 ↔ plan §Couverture — aucune ligne de plan, aucun test (M-3). FR-005 ↔ plan §E — zone photo conditionnelle, `onError` ⇒ retirée ; rendu non testable en `commonTest`. FR-006 ↔ plan §D — un job par page, liste d'attentes, fusion par `taxonId` ; cohérent avec US2 #2..#4. FR-007 ↔ plan §E — `resultsGeneration` incrémenté aux deux seuls endroits exigés. FR-008 ↔ plan §E — composant extrait, indicateur 2 dp, message près de la barre d'action ; OQ7 garde le bouton effacer (écart assumé). FR-009 ↔ plan §C/§D — DataStore, défaut, coupure/réactivation, sélection conservée. FR-010 ↔ plan §F — `HIDDEN_NAV_ROUTES`, `consumeWindowInsets` + `imePadding` + `statusBars`. FR-011 ↔ plan §D — SDK, ≤ 20 ids, ≤ 5 par lot. FR-012 ↔ plan §G — clés listées, retraits vérifiables (§5). FR-013 ↔ plan §D — états 008 conservés. FR-014 ↔ plan §Tests/§Gates — cas nommés, validation appareil.

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-48 | « obtenir la langue système par `expect/actual` et recevoir les noms vernaculaires dans cette langue » | US1, FR-001..FR-004 ; `SystemLanguageTest`, `AcceptLanguagePluginTest`, resolver | couvert (état + contrat), rendu sur appareil |
| PLANT-65 | « noms affichés pendant que les images arrivent ; pas de placeholder ; scroll remis à zéro quand la recherche change » | US2, FR-005/FR-006/FR-007 ; `SpeciesSelectViewModelTest` + appareil | couvert (état) + appareil pour le cartes |
| PLANT-65 | « recherche combinée (`quelicot` ⇒ `Coquelicot`) » | aucun code mobile (US2 #5), miroir API FR-004 | couvert par l'API, validé sur appareil (gate 6) |
| PLANT-69 | « en-tête réduit à la search bar, toggle d'affichage des previews, pas de navigation bar sur la création et la sélection » | US3, FR-008/FR-009/FR-010 ; fonction pure + appareil | couvert (état) + appareil |
| PLANT-69 | « UI/UX » (insets, clavier, retour) | FR-010, plan §F | couvert, validation appareil obligatoire |

### 3. Décisions actées Q1..Q12 et OQ7..OQ10 — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| Q1 — `Accept-Language`, tag brut | FR-001, FR-002, plan §A | aucune ; pas de table BCP 47 → ISO 639-3 côté app (écrit deux fois) |
| Q2/Q3 — repli anglais aussi quand le nom manque ; anglais toujours cherchable | FR-004, plan §Couverture | aucune sur le fond ; FR-004 n'a pas de test (M-3) |
| Q4 — tous les écrans, invalidation Room + snapshot favoris | FR-003, plan §B | aucune ; l'écriture du marqueur doit être nommée (M-2) |
| Q5 — recherche combinée côté API | US2 #5, §Questions clarify (« aucun code mobile ») | aucune |
| Q6 — lecture groupée relancée | FR-006, plan §D | aucune ; bornée à 4 relances des deux côtés (API sans attente) |
| Q7/Q8 — remplissage serveur de la page servie | §Questions clarify (« aucun code mobile au-delà de FR-006 ») | aucune |
| Q10 — toggle actif par défaut, mémorisé, coupé = rien n'est chargé | FR-009, plan §C/§D | aucune ; défaut couplé au `includePreview=true` de l'API (M-9) |
| Q11 — 1 photo | FR-005, plan §E | aucune sur le fond ; la ligne « galerie horizontale » de la maquette contredit encore 1 photo (M-6) |
| Q12 — search bar seule, indicateur fin, « quiz complet », retour par « Annuler » et geste | FR-008, FR-010, plan §E/§F | aucune ; la nav bar masquée renverse 007/008, déclaré au §Flow-back |
| OQ7 — garder le bouton effacer | plan §E | aucune ; écart maquette assumé (déjà accepté en EXP-02A) |
| OQ8 — une seule langue envoyée | FR-001, plan §A | aucune ; l'API replie sur l'anglais |
| OQ9 — réactivation du toggle ⇒ première page | FR-007/FR-009 | aucune |
| OQ10 — préférence non effacée à la déconnexion | plan §C | aucune |

### 4. Cohérence inter-dépôts (mobile ↔ contrat API)

| Point | Mobile (source) | API (miroir) | Verdict |
|---|---|---|---|
| Langue | plugin Ktor, tag brut, à chaque requête (FR-002) | `Accept-Language` sur les 5 lectures, jamais `400` (FR-001) | cohérent |
| Repli | aucun, `vernacularName` sinon scientifique (FR-004) | demandée → `eng` → `null` (FR-003) | cohérent |
| Recherche | `TaxaApi.searchTaxons(..., includePreview)` (FR-011) | `GET /api/v1/taxons/search`, `operationId=searchTaxons` | cohérent ; le SDK 0.9.0 ajoute `includePreview` (+ `acceptLanguage?` laissé nul) |
| Toggle | défaut actif, `includePreview=false` coupé (FR-009) | défaut `true`, `previewMedia: null` + `UNAVAILABLE` (Q10) | cohérent ; défauts à faire évoluer ensemble (M-9) |
| Statuts | `PreviewStatus` {READY, PENDING, UNAVAILABLE}, inconnu ⇒ UNAVAILABLE (plan §D) | `ObservationsAvailability` (FR-008) | cohérent |
| Lecture groupée | `ObservationsApi.getTaxaPreviews(taxonIds)`, ≤ 5 par lot (FR-006/plan §D) | `GET /api/v1/observations/taxa/previews`, 1..20, aucun GBIF (FR-010) | cohérent |
| Relances | 1/2/3/3 s, abandon après 4, silencieux (FR-006) | remplissage asynchrone de la page, statuts seuls (FR-009) | cohérent (l'API n'impose aucun rythme) |
| Images | 1 photo, attribution obligatoire (FR-005) | `previewMedia` singulier (Q11) | cohérent |
| Cache | Room v6, marqueur = langue **demandée** (FR-003) | nom servi peut être le repli anglais (FR-003) | cohérent ; cas à tester (M-4) |
| Accès | Bearer automatique | `/api/**` authentifié (FR-010 API) | cohérent |
| SDK | catalogue 0.8.0 → 0.9.0, `includeBuild`, aucune release (FR-011) | régénéré 0.9.0, aucune release (FR-014 API) | cohérent |
| Création de quiz | payload 007 inchangé, sélection transportée par `savedStateHandle` | `POST /quizzes` inchangé | cohérent |

### 5. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| `specs/008-…/` FR-001 (barre visible), FR-002 (champ outlined), FR-003 (placeholder « Image indisponible »), FR-011/FR-014 | spec §Flow-back, plan §E/§F | **non appliqué** — vérifié : `SpeciesSelectScreen.kt` a encore `TopAppBar` (l. 129), `OutlinedTextField` (l. 163), instruction (l. 171), compteur (l. 193) ; `SpecieCard.kt` l. 173 affiche encore « Image indisponible » |
| `specs/007-…/` : barre visible sur le formulaire | spec §Flow-back, plan §F | **non appliqué** — `AppShell` rend `AppNavigationBar` sans condition (l. 60) |
| `specs/006-detail-quiz/`, `specs/005-quiz-favoris/` : noms dans la langue de l'appareil, fraîcheur du cache | spec §Flow-back, plan §B | **non appliqué** |
| i18n : retraits et ajouts de clés | FR-012, plan §G | **non appliqué** — clés à retirer présentes (vérifié), `select_quiz_full` absente (vérifié) |
| `api/specs/009-…/` : SDK 0.9.0 livré avant le lot mobile | plan §Risques, gate 6 | **non appliqué** — `libs.versions.toml` à `0.8.0` (vérifié) |
| Descriptions Linear PLANT-48/65/69 | spec §Input | **signalé, non appliqué** (le lead gère) |

### 6. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Chaîne Spec Kit (`specify → clarify → plan → checklist → tasks → analyze → implement`) | Statut spec/plan ; checklist avant `tasks.md` (absent, vérifié) | **respecté** |
| Appels API via le SDK généré + couche data, pas de route/DTO ad hoc | FR-011, plan §D | **respecté** |
| `includeBuild` = dev local ; aucune publication | plan §Constitution Check (réserve assumée : app non déployée, même dérogation que 0.7.0/0.8.0), FR-011 | **respecté** (réserve écrite) |
| Dépendances déclarées dans `gradle/libs.versions.toml` | plan §C/§Project Structure (DataStore), gate 5 | **respecté** ; M-1 sur le fichier de build modifié |
| Room = cache, migration additive manuelle | FR-003, plan §B (`MIGRATION_5_6`, schéma v6) | **respecté** |
| i18n synchronisée `values`, `values-en`, `values-fr` | FR-012, plan §G, gate 4 | **respecté** ; retraits vérifiables (§5), `feed_image_unavailable` à garder (M-5) |
| États d'écran (invitation, chargement, vide, erreur + réessayer, page suivante, plafond, retour) | FR-013, plan §D | **respecté** |
| Référence Figma `0:1` avec node IDs, écarts assumés | §Maquette (`469:6340`, `469:6166`, `999:9567`), plan §Constitution | **respecté** (+ M-6 sur la formulation) |
| Attribution obligatoire sur chaque photo | FR-005, plan §E (`ImageAttribution`) | **respecté** |
| Périmètre MVP | §Hors périmètre | **respecté** |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` + `assembleDebug` | plan §Gates | **respecté** |
| Aucun code, commit, branche en phase checklist ; fichiers non commités préservés | cette checklist | **respecté** (voir §9) |

### 7. Couverture des tests et validations — points non couverts

- [x] Langue : primaire du tag, tag non vide sur Android host et simulateur iOS
- [x] En-tête : posé, réévalué entre deux appels, explicite conservé
- [x] Cache : fraîche même langue / autre langue / `null` / périmée sans taxon ; migration 5 → 6 (colonne ajoutée, lignes conservées, marqueur nul) ; snapshot favoris reconstruit
- [x] Préférence : défaut `true`, écriture relue
- [x] Repository : `includePreview` transmis, `previewStatus` mappé (inconnu ⇒ `UNAVAILABLE`), `previews()` (ids répétés, mapping, erreurs)
- [x] ViewModel : relances 1/2/3/3 s, arrêt sans `PENDING`, abandon après 4, ordre/sélection conservés, annulations, toggle off/on, load-more sans reset, échec silencieux
- [x] Nav bar : `showsNavigationBar` sur les 2 routes et ailleurs
- [x] *(fait, T548)* **FR-004 n'a aucune assertion** : ajouter au moins « `vernacularName = null` ⇒ `displayName == scientificNameFull` » dans `SpeciesSearchRepositoryTest` ou le VM, et corriger le KDoc de `displayName` (« the French name when known ») qui décrit encore l'ancienne règle — **M-3**
- [x] *(fait, T543)* **Cas « nom servi en repli anglais » absent** : une entrée écrite sous `de` affichant un nom anglais doit être fraîche pour `de` (sinon boucle de rafraîchissement) et périmée pour `fr` — **M-4**
- [x] *(porté en tâches ; la validation appareil a ensuite été sautée, T555)* **Aucune infra Compose dans le dépôt** (vérifié en 008) : FR-005 (rendu, carte qui grandit), FR-008 (search bar, indicateur, message), FR-010 (insets, clavier, retour) reposent sur la validation appareil et le diff. À écrire ainsi en `tasks`
- [x] *(revue de l'actual au diff seulement ; application iOS non exécutée)* **`NSLocale.preferredLanguages`** : seule une exécution sur simulateur/appareil iOS prouve qu'on ne lit pas `currentLocale` ; le test `SystemLanguageTest` ne fait que constater un tag non vide — assumé, revue de l'actual au diff
- [x] *(script : 121 clés par dossier)* **Parité i18n** : preuve par diff/lecture des 3 dossiers + script, aucun test de rendu — assumé
- [ ] *(non prouvé côté mobile : T555 sautée)* **Recherche combinée (`quelicot`)** : aucune preuve mobile possible ; preuve = API FR-004 + validation appareil
- [ ] *(non prouvé : T555 sautée)* **Recherche de bout en bout** : jamais exercée avant la livraison du SDK 0.9.0 (gate 6 après le lot API) — assumé

### 8. Divergences constatées

- **M-1 — Moyenne (coordination, à trancher avant `implement`) — DataStore exige d'éditer `shared/build.gradle.kts`, modifié et non commité.** Le plan §C et §Project Structure ajoutent `androidx.datastore:datastore-preferences-core` en `commonMain`, donc une ligne dans `shared/build.gradle.kts` ; le plan §Constraints et §Risques disent « ne pas écraser ; demander à l'utilisateur avant d'éditer ce fichier », et ces modifications sont en cours de commit par ailleurs (`iosApp/Podfile`, `iosApp/Podfile.lock`, `shared/build.gradle.kts` modifiés au moment de la vérification). Aucune décision n'est consignée. **Recommandation** : au moment d'implémenter, repartir d'un `main` qui contient ces commits (si c'est le cas) et n'ajouter que la ligne DataStore ; sinon demander à l'utilisateur. À écrire comme étape 0 de M3 en `tasks`, pas comme une note de risque.
- **M-2 — Moyenne (fichier à nommer) — l'écriture du marqueur de langue n'est pas au bon endroit dans le plan.** Plan §Project Structure : `features/explore/data/local/QuizCacheMapper.kt (ou équivalent) # écrit la langue`. Le writer réel de `TaxonEntity` est `features/explore/data/local/RoomQuizLocalDataSource.kt` (`TaxonMetadata.toEntity(now)`, l. 41) ; `TaxonMetadataResolver` ne fait que lire. **Recommandation** : nommer `RoomQuizLocalDataSource.kt` et `TaxonMetadata` (ajout de `vernacularLanguage`), et dire que le résolveur reçoit la langue courante sans écrire.
- **M-3 — Moyenne (FR-004 sans preuve) — « aucun repli de langue côté app » n'a ni test ni ligne de plan.** FR-004 est une règle vérifiable (le client ne doit pas choisir une langue) ; le plan la renvoie à « `displayName` inchangé ». Or `SpeciesCandidate.displayName` porte un KDoc qui dit encore « the French name when known » (`SpeciesSearchRepository.kt` l. 38-42) : la règle est juste mais la documentation et la preuve manquent. **Recommandation** : corriger le KDoc (« the name served in the device language, else the scientific name ») et ajouter l'assertion de repli dans un test existant.
- **M-4 — Moyenne (test de fraîcheur incomplet) — la langue stockée est celle *demandée*, pas celle servie.** Plan §B le décide correctement (« langue **demandée**, `getSystemLanguage()`, au moment de l'écriture »), mais `TaxonMetadataResolverTest` ne couvre que « autre langue ⇒ rafraîchie ». Une implémentation qui stockerait la langue du nom **servi** (anglais en repli) passerait ces tests et provoquerait un rafraîchissement à chaque ouverture. **Recommandation** : ajouter le cas « entrée écrite sous `de` affichant un nom anglais ⇒ fraîche pour `de`, périmée pour `fr` ».
- **M-5 — Faible (i18n) — les trois retraits peuvent être figés maintenant, un garde reste.** Vérifié : `select_title`, `select_instruction` et `select_remaining_slots` (un `<plurals>`, pas un `<string>`) ne sont utilisés que par `SpeciesSelectScreen.kt` (l. 130, 171, 193) ⇒ supprimables des 3 dossiers ; `feed_image_unavailable` reste utilisé par le feed, le détail de quiz et `SpecieCard` (l. 173) ⇒ à garder. **Recommandation** : remplacer le « (vérifier) » du plan par cette liste fermée, et noter que le compteur `remainingSlots` reste dans l'état (plafond) même si l'affichage disparaît.
- **M-6 — Faible (maquette) — « galerie horizontale de photos » contredit « 1 photo » dans la même phrase.** Spec §Maquette : « Les cartes montrent une **galerie horizontale** de photos … (écarts déjà tranchés en 008 : 1 photo, case à cocher ; Q11 confirmé) ». FR-005 et le plan §E décrivent une photo pleine largeur. **Recommandation** : reformuler la ligne (photo unique pleine largeur, galerie hors périmètre) pour qu'un implémenteur ne réintroduise pas 3 cellules depuis la lecture Figma.
- **M-7 — Faible (forme) — l'en-tête du plan dit encore « Statut: Draft (plan light, à valider) »** alors qu'il est approuvé. Aligner l'en-tête (`Approved`, 2026-12-14) pour que `analyze` et `tasks` ne traitent pas le plan comme non validé.
- **M-8 — Info (constantes) — ne pas redéclarer debounce, seuil et taille de page.** `SPECIES_PAGE_SIZE = 5`, `SPECIES_MIN_TERM_LENGTH = 2`, `SPECIES_DEBOUNCE_MILLIS = 300L`, `SPECIES_MAX_QUERY_LENGTH = 100` existent déjà avec leur KDoc de miroir (`SpeciesSearchRepository.kt` l. 9-18). Le plan §D dit « états 008 conservés » : `tasks` doit réutiliser ces constantes, pas en créer.
- **M-9 — Info (défauts couplés) — toggle `true` côté app et `includePreview=true` côté API doivent bouger ensemble.** Aucun test ne peut le prouver (deux dépôts) ; une phrase dans les deux plans et une ligne de flow-back suffisent.
- **M-10 — Info (preuve appareil) — la gate 6 dépend du lot API complet** (SDK 0.9.0 régénéré) : sans lui, `includePreview`/`getTaxaPreviews` ne compilent pas. L'ordre M1..M4 avant SDK (plan §Ordre des chantiers) est cohérent ; garder M5/M6 après la livraison du contrat.

### 9. Ce qui a été lu pour vérifier

- `mobile/specs/009-…/{spec.md (99 l.), plan.md (189 l.)}` intégralement ; `api/specs/009-…/{spec.md (141 l.), plan.md (279 l.)}` intégralement.
- Convention de forme : `mobile/specs/008-…/checklists/requirements.md` et `api/specs/008-…/checklists/requirements.md` (intégralement).
- Constitutions : `mobile/.specify/memory/constitution.md` (§Dépendances et SDK, §Cache et persistance, §Ressources et i18n, §États d'écran et attribution, §Figma, §Tests et gates), `mobile/AGENTS.md`.
- Code recoupé en lecture seule, `mobile` `main@5d8df7e` :
  - `core/data/ApiClient.kt` (`configure` disponible, client GBIF séparé) ; `core/i18n/LocaleFormatter.kt` (précédent `expect object`) ;
  - `core/database/PlantaludumDatabase.kt` (l. 25 `version = 5`, l. 43 migrations 1→5), `core/database/DatabaseMigrations.kt`, `core/database/quiz/TaxonEntity.kt` (colonnes, `cachedAt`, `lastAccessedAt`) ;
  - `features/explore/data/repository/TaxonMetadataResolver.kt` (règle fraîcheur TTL, « fraîche servie sans réécriture »), `features/explore/data/local/{RoomQuizLocalDataSource,QuizCacheMapper}.kt` (writer `toEntity` l. 41) ;
  - `features/favorites/{domain/FavoriteRepository,data/repository/DefaultFavoriteRepository}.kt` (`likedPage`, `rememberSnapshots`), `core/database/favorite/FavoriteDao.kt` ;
  - `features/species-select/domain/SpeciesSearchRepository.kt` (`SPECIES_*`, `MediaUi`, `SpeciesCandidate`, `displayName`, `SpeciesPage`, `SpeciesSearchError`), `presentation/{SpeciesSelectState,SpeciesSelectViewModel,SpeciesSelectScreen}.kt` (`remainingSlots`, `isAtCapacity`, `requestToken`, `rememberLazyListState` l. 211), `presentation/components/SpecieCard.kt` (`PHOTO_HEIGHT = 223.dp` l. 51, `UnavailableText` l. 173) ;
  - `app/shell/AppShell.kt` (Scaffold, `AppNavigationBar` sans condition l. 60, `savedStateHandle` du formulaire) ;
  - `features/search/presentation/search/components/QuizSearchBar.kt` (pilule 56 dp, loupe, bouton effacer, `search_cd_bar`/`search_placeholder`) ;
  - `composeResources/values{,-en,-fr}/strings.xml` : `select_title` (l. 114), `select_search_label` = « Nom scientifique ou vernaculaire » (l. 116), `select_instruction` (l. 117), `<plurals name="select_remaining_slots">` (l. 125), `feed_image_unavailable` (l. 41) ; `select_quiz_full` absente ;
  - `gradle/libs.versions.toml` l. 20 (`plantaludum-apiSdk = "0.8.0"`), `settings.gradle.kts` l. 41 (`includeBuild("../api/sdk")`) ;
  - `api/sdk/src/commonMain/.../api/TaxaApi.kt` l. 137 (`searchTaxons(q, page, size, excludeTaxonIds)` aujourd'hui) et `ObservationsApi.kt` (`getTaxonImages`, `ingestTaxonObservations` ; pas encore `getTaxaPreviews`) — cohérent avec un contrat 0.9.0 à produire.
- État git : `mobile` sur `main@5d8df7e`, non trackés `specs/009-…/` et `.specify/*` ; **modifiés par ailleurs (non touchés)** : `iosApp/Podfile`, `iosApp/Podfile.lock`, `iosApp/iosApp.xcodeproj/project.pbxproj`, `shared/build.gradle.kts`, `core/i18n/LocaleFormatter*.kt`.

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ miroir API ↔ code (lecture seule). **Aucun fichier hors `checklists/` écrit** ; aucun code, aucune branche, aucun commit, aucun build ni test lancé ; issues Linear non modifiées ; fichiers non commités de l'utilisateur intacts (aucun d'entre eux n'a été ouvert en écriture).
- **Aucune divergence bloquante sur le fond** : les 14 FR sont couvertes et Q1..Q12 sont reflétées. À porter en `tasks` : M-2 (fichier d'écriture du marqueur), M-3 (preuve de FR-004), M-4 (cas de fraîcheur « nom servi en repli »). M-1 est une étape 0 de coordination (fichier de build modifié ailleurs).
- Le découpage reste cohérent avec l'API : mêmes noms (`includePreview`, `previewStatus`, `GET /observations/taxa/previews`), même vocabulaire de statuts, même SDK 0.9.0, 1 photo des deux côtés, aucun repli côté app.
- La preuve du parcours complet reste une **validation appareil** (gate 6, après le lot API) : aucune infra Compose, et le repli de langue comme la recherche combinée ne peuvent être prouvés que côté API.
