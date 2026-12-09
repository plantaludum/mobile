# Specification Quality Checklist: EXP-04 — Écran « Quiz Detail » : consulter un quiz avant de s'engager (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-09
**Updated**: 2026-12-09 (phase `speckit-checklist`, Spec Kit light — aucun code, aucune branche, aucun commit ; les `checklists/` sont écrits, puis l'**amendement lead du 2026-12-09** est appliqué à `spec.md`/`plan.md` : D5 « jusqu'à 3 images », formateur Android en `java.text`, `minSdk 24` conservé, sans desugaring)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md) | **Tranche API**: [api/specs/EXP-04-detail-quiz/plan.md](../../../../api/specs/EXP-04-detail-quiz/plan.md)
**Statut**: **Specified** (décisions D1..D9 de la revue de spec du 2026-12-09) ; plan arrêté à la **gate 2** (C-M1..C-M7) — `plan.md` porte encore « PROPOSÉ », attendu (M-9). La checklist consigne la couverture exigence → scénario → test/validation. **L'écart M-1 est arbitré par le lead le 2026-12-09 et appliqué à `plan.md` §E** ; **3 faibles (M-2..M-4) et 5 notes (M-5..M-9) restent rapportés** ; **aucun défaut bloquant pour `tasks`**.

## Content Quality

- [x] Focus sur le comportement observable (tap → détail, écran, jusqu'à 3 images, panneau Informations, cœur, « Lancer une partie », hors ligne, états) et sur le contrat consommé (SDK 0.6.0, Room v4 inchangée, i18n 3 dossiers)
- [x] Sections obligatoires complétées (Contexte, Décisions D1..D9, Maquette, État des lieux, Décisions techniques, US1..US4, FR-001..FR-014, Hors périmètre, Écarts maquette, Flow-back) — **sans sections `Key Entities`, `Success Criteria` ni `Assumptions` numérotées** ; les Acceptance Scenarios en tiennent lieu (M-8)
- [x] Décisions utilisateur du 2026-12-09 (D1..D9) intégrées, y compris la note « images = médias d'observation » qui **annule** la Q2 du draft (cache-only) : la contradiction est écrite, pas masquée
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; les états `PENDING`/`UNAVAILABLE` et le repli hors ligne sont explicitement traités (D5/D8)
- [x] Exigences testables ; les preuves purement visuelles (panneau, contraste, TalkBack, thèmes, restauration d'onglet) sont portées par des validations sur appareil nommées (V1..V12), assumé pour une tranche UI
- [x] Périmètre borné (Out of Scope : flux de jeu, écran Espèces, `isLiked` serveur, partage `97:2812`, organe, URL source affichée, « récemment consultés », boutons « Jouer » sur les listes, cache Room dédié, reverse geocoding, UI iPad, cache hors ligne complet, polling au-delà de 3 relances)
- [x] Pas de détail d'implémentation hors des artefacts normés (noms de composants, route, clés i18n, SDK) — assumé pour une tranche UI + data
- [x] Les écarts à la maquette sont déclarés (§Écarts maquette : icône `97:2812`, organe, squelette, image indisponible, cible 48 dp)
- [x] Aucun secret ni configuration locale dans `specs/`

## Requirement Completeness

- [x] **PLANT-46 — consulter le détail avant de s'engager** couvert : US1/US2, FR-001..FR-004
- [x] **PLANT-46.1 — lancer le quiz depuis l'écran** couvert : US4, FR-007 (bouton actif, placeholder, `onPlayClick` unique) ; V10
- [x] **PLANT-46.2 — favori visible et modifiable depuis l'écran** couvert : US3, FR-006 (store EXP-05 réutilisé, aucune nouvelle persistance) ; V7
- [x] **PLANT-46 — noms des pays dans la langue de l'utilisateur** couvert : FR-005, `LocaleFormatter` `expect/actual`, V6
- [x] **PLANT-46 — organe de la SpecieCard non stocké/défini** couvert par exclusion : non rendu, hors périmètre
- [x] **PLANT-59 — heure, localisation, institution dans le panneau** couverts : FR-004/FR-013, US2 #3, V3/V5
- [x] **PLANT-59 — URL de référence stockée mais non affichée** couvert : D6, FR-013, US2 #3
- [x] **PLANT-59 — données sparse masquées une à une** couvert : D7, FR-004, US2 #3/#4, V5
- [x] **Anonyme sans invitation à se connecter** couvert : D1, US1 #3, US3 #3, FR-001
- [x] **Images servies par l'API, mobile passif** couvert : D5, FR-003/FR-010, US2 #1/#2
- [x] **`PENDING` + 3 relances silencieuses** couvert : FR-014, US2 #2/#7, plan §C, V4
- [x] **Hors ligne favori = instantané EXP-05** couvert : D8, FR-008, US3 #4, V8 (limite M-3 sur le nombre d'images)
- [x] **Aucune écriture du cache taxon** couvert : FR-012, plan §B, invariant `TaxonMetadataResolver`
- [x] **i18n 3 dossiers + accessibilité** couverts : FR-011, plan §F, V6/V11
- [x] **SDK 0.6.0 via `includeBuild`, publication différée** couvert : FR-010, D9, plan §G
- [x] **Aucune table Room nouvelle, aucune dépendance nouvelle** couvert : D8, plan §Technical Context
- [x] Scénarios d'acceptation définis (US1 4, US2 7, US3 4, US4 3) et validation V1..V12
- [x] Flow-backs identifiés (001 FR-013, 002 FR-011, 005, KDoc `QuizCard`)

## Feature Readiness

- [x] Chaque FR a un scénario et un test/une validation nommés — matrice §1 ; FR-001/FR-002/FR-007 sont `testable` (pas d'infra Compose, preuve V1/V2/V3/V10), FR-010/FR-011 `traceable` (SDK, parité i18n)
- [x] Les scénarios couvrent les flux principaux (3 points d'entrée, anonyme, images et panneau, `PENDING`, favori, hors ligne, 404, placeholder)
- [x] Les invariants de constitution sont respectés (matrice §6), notamment : pas de route HTTP ad hoc, Room inchangée, cache taxon en lecture seule, i18n 3 dossiers
- [x] Les flow-backs sont consignés côté mobile — exécution planifiée en fin de tranche (§5)
- [x] Les décisions D1..D9 et les choix C-M1..C-M7 sont reflétés sans contradiction résiduelle détectée hors M-2..M-9 (faibles et notes)
- [x] Le miroir API est cohérent (endpoint public borné, 404, statuts `READY/PENDING/UNAVAILABLE`, `countryCode`, pas de `sourceUrl`, 3 observations, 3 × 3 s)
- [x] Les risques du plan couvrent les points sensibles (SDK non publié, latence à froid, boucle de relances, onglet sélectionné, icônes Lucide, formats de date)

## Phase checklist — vérification des exigences (2026-12-09)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §G) |
| `testable` | scénario présent, preuve **manuelle** (V-scénario) ou partielle (logique pure sans rendu Composables) |
| `traceable` | exigence de livraison/documentation suivie par une gate, un diff ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 | D1, C-M1 | US1 #1..#3 | `QuizCardClickTest` **si** infra Compose (absente) ; sinon diff de tranche + **V1/V2** (cœur ne navigue pas, corps navigue) | **testable** (preuve appareil) |
| FR-002 | maquette `890:4537` | US1 #1 ; US2 #1 | `QuizDetailScreen` rendu par **V3/V11** (titre, auteur/badge, « N espèces », liste, bouton) ; pas de test Compose | **testable** (preuve appareil) |
| FR-003 | D5, C-M5 | US2 #1/#2 ; US3 #4 | `QuizDetailMappersTest` (statut inconnu ⇒ `UNAVAILABLE`, `toQuiz()`) ; **V3** (1 à 3 cartes, attribution) ; hors ligne limité à 1 image/espèce (M-3) | **covered** (domaine) + V3 |
| FR-004 | D4, D7, C-M5 | US2 #3/#4/#6 | `ObservationRowsTest` (4 rangées pleines, chacune masquée si absente, zéro rangée ⇒ liste vide, pays inconnu masqué) ; **V3/V5/V11** | **covered** |
| FR-005 | D2, C-M3 | US2 #3 ; §Décisions | `LocaleFormatterAndroidTest` (fr/en, code invalide ; `actual` `java.text`, formateur instancié par appel) ; `LocaleFormatterIosTest` (idem) ; **V6** | **covered** |
| FR-006 | D8, C-M1 | US3 #1..#3 | `QuizDetailViewModelTest` (`favoriteIds`, toggle, anonyme sans réseau) ; store EXP-05 existant ; **V7** | **covered** |
| FR-007 | D3 | US4 #1..#3 | `QuizDetailViewModelTest` (`OnPlayClick` ⇒ **un seul** événement `ShowComingSoon`) ; **V10** | **testable** (événement testé, rendu V10) |
| FR-008 | D8, C-M6 | US3 #4 | `DefaultQuizDetailRepositoryTest` (hors ligne + favori ⇒ `OfflineSnapshot` ; non-favori ⇒ `Error`) ; **V8** | **covered** |
| FR-009 | — | US1 #4 ; US3 #4 | `QuizDetailViewModelTest` (chargement, `OnRetry`, 404) ; `DefaultQuizDetailRepositoryTest` (`NotFound`/`Error`) ; **V9** | **covered** |
| FR-010 | D5, D9 | US2 #1/#2 | `gradle/libs.versions.toml` = `0.6.0` (via `includeBuild`) ; `QuizDetailRemoteDataSourceTest` (`MockEngine` : chemin `/quizzes/{id}/detail`, aucun paramètre, 200/404/5xx/timeout) ; publication différée | **traceable** (gate SDK) |
| FR-011 | — | US1 #6 ; US2 #4 ; US4 #1 | diff/lecture des **3 dossiers** (`detail_action_start`, `detail_species_count`, `detail_coming_soon`, `detail_images_loading`, `detail_not_found`, `detail_info_show/hide`, `detail_info_title`) ; `feed_image_unavailable`/`feed_cd_favorite` réutilisées ; **V6** | **traceable** (parité par diff) |
| FR-012 | Invariance EXP-01/02B/05 | US1 #1 ; US2 #3 | `DefaultQuizDetailRepositoryTest` (faux DAO **strict** : aucune écriture) ; invariant `TaxonMetadataResolver` (écriture réservée à `replaceFeed`) | **covered** |
| FR-013 | D2, D6 | US2 #3/#5 | `ObservationRowsTest` (localisation et institution **brutes**, URL absente) ; **V5/V6** | **covered** |
| FR-014 | D5, C-M1 | US2 #2/#7 | `QuizDetailViewModelTest` (temps virtuel : 3 relances à 3 s puis `UNAVAILABLE`, arrêt à `READY`, arrêt à la sortie, échec réseau ⇒ état conservé, `OnRetry`) ; **V4** | **covered** |

**Success criteria** : la spec 006 ne définit **pas** de `SC-xxx` numérotés (M-8) ; les Acceptance Scenarios US1..US4 et V1..V12 en tiennent lieu. FR-003/FR-004/FR-005/FR-006/FR-008/FR-009/FR-012/FR-013/FR-014 sont `covered` ; FR-001/FR-002/FR-007 sont `testable` (appareil) ; FR-010/FR-011 sont `traceable`.

**Revue FR par FR (cohérence interne)** : FR-001 ↔ US1 #1..#3 + plan §A — `QuizCard.onQuizClick` avec défaut, cœur séparé, 3 racines, route poussée `QuizDetailRoute`. FR-002 ↔ US1 #1 + plan §D — titre dynamique, auteur ou badge ou rien, icône `97:2812` non rendue. FR-003 ↔ US2 #1/#2 + plan §C/§D — images servies, aucune sélection mobile, skeletons `PENDING`. FR-004 ↔ US2 #3/#4/#6 + plan §D — `observationRows` pur, rangées omises une à une, zéro rangée ⇒ pas de panneau. FR-005 ↔ US2 #3 + plan §E — pays localisé, localisation brute. FR-006 ↔ US3 + plan §B — store EXP-05, `toQuiz()`. FR-007 ↔ US4 + plan §C/§D — un seul `onPlayClick`, snackbar. FR-008 ↔ US3 #4 + plan §B — `OfflineSnapshot` favori, `Error` sinon (limite M-3 sur le nombre d'images). FR-009 ↔ US1 #4/US3 #4 + plan §D — loading/error/retry/404/offline. FR-010 ↔ plan §B/§G — SDK seul, pas de route ad hoc. FR-011 ↔ plan §F — 3 dossiers, libellés d'état d'action. FR-012 ↔ plan §B — aucune écriture Room/taxon. FR-013 ↔ plan §D/§E — valeurs sources, URL absente. FR-014 ↔ plan §C — ≤ 3 relances × 3 s, annulation par scope.

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-46 | « consulter le détail simple d'un quiz » | US1/US2, FR-001..FR-004 ; V1/V2/V3 | couvert |
| PLANT-46 | critère 1 — « un bouton permet de lancer le quiz depuis cet écran » | US4, FR-007 (actif, placeholder, `onPlayClick` unique) ; V10 | couvert |
| PLANT-46 | critère 2 — « si favori, l'état est visible et modifiable depuis cet écran » | US3, FR-006 (store EXP-05 partagé) ; V7 | couvert |
| PLANT-46 | note — « noms des pays dans la langue de l'utilisateur » | FR-005 (pays depuis `countryCode`, localisation brute) ; V6 | couvert |
| PLANT-46 | note — « l'organe de la SpecieCard n'est pas stocké/défini » | Hors périmètre, non rendu | couvert par exclusion |
| PLANT-59 | volet mobile — heure, localisation, institution dans le panneau | FR-004/FR-013, US2 #3 ; V3/V5 | couvert |
| PLANT-59 | volet mobile — URL de référence stockée mais non affichée | D6, FR-013, US2 #3 | couvert (non affichage) |
| PLANT-59 | volet mobile — données absentes (sparse) | D7, FR-004, US2 #3/#4 ; V5 | couvert |

### 3. Décisions actées D1..D9 — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| D1 — détail ouvert aux anonymes, 404 ⇒ message + retour | §Décisions, FR-001, US1 #3/#4, plan §A | aucune ; aucun prompt de connexion |
| D2 — localisation GBIF telle quelle, pays localisé depuis `countryCode` | §Décisions, FR-005/FR-013, US2 #3, plan §E | aucune |
| D3 — « Lancer une partie » présent/actif, placeholder, `onPlayClick` unique | §Décisions, FR-007, US4, plan §C/§D | aucune |
| D4 — tap image bascule Default ↔ Information | §Décisions, FR-004, US2 #3; plan §D | **note M-6** : D4 est impératif, le plan précise que zéro rangée ⇒ pas de bascule |
| D5 — images = médias d'observation, endpoint dédié, 3/espèce, `PENDING` + relances | §Décisions, FR-003/FR-010/FR-014, US2, plan §B/§C | aucune ; le mobile ne choisit ni ne complète |
| D6 — URL source non exposée, non affichée | §Décisions, FR-013, US2 #3 | aucune |
| D7 — rangées absentes masquées une à une | §Décisions, FR-004, US2 #3/#4, plan §D | aucune |
| D8 — hors ligne favori = instantané EXP-05, pas de nouvelle table | §Décisions, FR-008, US3 #4, plan §B | **réserves M-2/M-3** : l'instantané est écrit par `toggle(detail.toQuiz())` (une image/espèce, pas trois) |
| D9 — SDK api 0.6.0 additif, `includeBuild`, publication différée | §Décisions, FR-010, plan §G | aucune |

### 3.1 Coordination inter-dépôts

| Point | Source | Effet sur cette tranche |
|---|---|---|
| L'API EXP-04 doit être **déployée avant l'app** (SDK 0.6.0 local via `includeBuild`) | plan §Risques/§Ordre d'exécution | L'écran ne compile/charge qu'après la tranche API §G ; publication 0.6.0 **différée** |
| SDK GBIF 0.2.0 publié côté API (go user du 2026-12-09) | api spec §3.1 / décision user | Aucune dépendance directe du mobile au SDK GBIF ; prérequis de la tranche API uniquement |
| GBIF API v2 / Species v1 → Taxon v2 | note user 2026-12-09 ; vérification lead | Occurrence reste v1 ; aucune incidence sur l'écran (le mobile ne consomme que `getQuizDetail`) |
| Aucune migration Room, Room reste en v4 | plan §Technical Context, D8 | L'instantané EXP-05 (`speciesJson`) est réutilisé tel quel |

### 4. Choix de plan gate 2 (C-M1..C-M7) — arrêtés le 2026-12-09

| Choix | Ancrage dans les FR / décisions | Verdict |
|---|---|---|
| C-M1 — relances client ≤ 3 × 3 s tant que `PENDING` | FR-014, D5, US2 #2 | cohérent avec le budget serveur de 4 s |
| C-M2 — route `QuizDetailRoute(quizId, origin)` | FR-001, US1 #2, plan §A.3/#A.4 | cohérent ; **M-4** : le test de sélection d'onglet promis au §Risques n'est pas dans §G |
| C-M3 — formateur `expect/actual`, sans `kotlinx-datetime` | FR-005/FR-013, plan §E | cohérent ; **M-1 arbitré** : `actual` Android en `java.text` (formateur instancié par appel), `minSdk 24` conservé, sans desugaring |
| C-M4 — aucune relance pour `UNAVAILABLE` | FR-014, US2 #1, plan §C | cohérent (garde serveur 30 j/1 h) |
| C-M5 — une observation = une carte image (3 max) | FR-003, US2 #1, plan §D | cohérent (aligné C-A7 api) |
| C-M6 — le repli hors ligne ne montre pas le panneau | FR-008, US3 #4, plan §B | cohérent ; **M-3** : le nombre d'images hors ligne (1/espèce) n'est pas énoncé |
| C-M7 — espèces sans noms : repli `displayName` identique au feed | FR-003, US2 #1, plan §D | cohérent |

### 5. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| `001-parcourir-quiz-disponibles/spec.md` FR-013 : « tap = no-op jusqu'à EXP-04 » → **supersédée** | spec §Flow-back, plan §Ordre d'exécution | **non appliqué** : FR-013 dit encore que le tap ne doit pas ouvrir le détail (l. 141) |
| `005-quiz-favoris/spec.md` § Hors périmètre : détail livré, pointer vers `006` | spec §Flow-back | **non appliqué** |
| `002-rechercher-quiz/spec.md` FR-011 : navigation vers le détail livrée | spec §Flow-back | **non appliqué** : FR-011 exclut encore favori/partage/détail |
| KDoc `QuizCard` : « a tap on the card body does nothing until the detail screen exists » | plan §A.1 | **non appliqué** : le KDoc actuel affirme encore le no-op (l. 43-46) |
| Figma : icône `97:2812` et organe non rendus ; cible cœur 48 dp | spec §Écarts maquette | assumé et déclaré |

### 6. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Chaîne Spec Kit (`specify → clarify → plan → checklist → tasks → analyze → implement`) | Statut spec/plan ; checklist avant `tasks.md` (non créé) | **respecté** |
| Appels API via le SDK généré + couche data, pas de route/DTO ad hoc | FR-010, plan §B (`QuizDetailRemoteDataSource`) | **respecté** |
| `includeBuild` = dev local ; validation finale sur la version publiée | FR-010, plan §G (publication différée, décision 0.5.0 debout) | **respecté** (réserve assumée, consignée) |
| Room = cache/local store ; **pas de moteur de sync offline sans spec dédiée** | D8, FR-008, plan §B/§Technical Context (aucune table) | **respecté** |
| Migration Room **additive** : aucune | D8, FR-008, plan §Technical Context (v4 inchangée) | **respecté** |
| i18n synchronisée `values`, `values-en`, `values-fr` | FR-011, plan §F ; les 3 dossiers existent | **respecté** |
| États d'écran (loading, squelette, indisponible, erreur, retry, 404, offline, retour, accessibilité) | FR-009/FR-014, US2, plan §D/§C | **respecté** |
| Attribution des assets distants conservée | FR-003, US2 #5, plan §D | **respecté** |
| **Cache taxon en lecture seule** (écriture réservée à `replaceFeed`) | FR-012, plan §B | **respecté** |
| Référence Figma `0:1` avec node IDs précis ; écarts assumés | §Maquette, §Écarts maquette, plan §Constitution | **respecté** |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` + `assembleDebug` | FR-011 (gates), plan §G | **respecté** |
| Flux d'authentification inchangé ; anonyme sans prompt | D1, US1 #3, US3 #3 | **respecté** |
| Aucun secret ni configuration locale dans `specs/` | spec/plan | **respecté** |
| Aucun code, commit, branche en phase checklist | cette checklist | **respecté** |

### 7. Couverture des tests et validations — points non couverts

- [x] Logique pure : `observationRows` (4 rangées, masquage, zéro rangée), formateur de locale (pays/date/heure, entrées invalides) — plan §G
- [x] Domaine : mappers DTO → domaine, statut inconnu ⇒ `UNAVAILABLE`, `toQuiz()` (1ʳᵉ image, `isOfficial`, auteur) — plan §G
- [x] Data : `MockEngine` 200/404/5xx/timeout/réseau, chemin exact, aucun paramètre ; repository hors ligne favori/non-favori, aucune écriture — plan §G
- [x] ViewModel : chargement, 3 relances × 3 s, arrêt à `READY`/sortie/échec, `OnRetry`, 404, toggle favori, `OnPlayClick` unique — plan §G
- [x] Locale : tests Android (JVM hôte) et iOS (`iosTest`, seul exécuteur de l'`actual`) — plan §G
- [x] Non-régression : `FeedViewModelTest`, `SearchViewModelTest`, `FavoritesViewModelTest` (seules les signatures d'écran changent) — plan §G
- [x] Validation appareil V1..V12 — plan §Validation
- [ ] **Aucune infra de test Compose dans le dépôt** (aucun `createComposeRule`/`runComposeUiTest` détecté) : FR-001/FR-002/FR-004 (rendu) reposent sur V1/V2/V3/V11, et le `QuizCardClickTest` du plan est explicitement conditionnel
- [ ] **Aucun test de sélection d'onglet** alors que le §Risques du plan le promet (« `origin` explicite + test de sélection ») — **M-4**
- [ ] **Aucun test automatisé de parité i18n** : preuve par diff/lecture des 3 dossiers (FR-011)
- [ ] **Aucun test de timeout client** : le détail n'a pas de timeout dédié ; seule l'attente serveur (4 s) est bornée — **M-7**
- [ ] **Rendu hors ligne** : `OfflineSnapshot` restitue **une** image par espèce (instantané), pas trois ; seule V8 le constate — **M-3**

### 8. Défauts constatés

- **M-1 — Moyenne — ARBITRÉ (lead, 2026-12-09) — `java.time` remplacé par `java.text`, `minSdk 24` conservé.** Le plan §E prescrivait `java.time.format.DateTimeFormatter` dans l'`actual` Android ; vérifié `android-minSdk = "24"` et `coreLibraryDesugaringEnabled=false` (`shared/build.gradle.kts`), donc `NoClassDefFoundError` sur Android 7.0/7.1. **Décision** : utiliser `java.text.DateFormat.getDateInstance(DateFormat.MEDIUM, loc)` et `SimpleDateFormat("HH:mm", loc)` **instanciés par appel** (ces formateurs ne sont pas thread-safe), **pas de desugaring**, `minSdk 24` inchangé ; l'`actual` iOS reste `NSDateFormatter`. Le desugaring `java.time` reste une amélioration ultérieure possible. **Appliqué** : `plan.md` §E ; `spec.md` §État des lieux (mention `java.text`).
- **M-2 — Faible — « le mobile ne cache aucune image » en tension avec l'instantané EXP-05.** FR-003 dit que le mobile « ne sélectionne, ne complète ni ne **cache** aucune image » (l. 125), mais FR-006/US3 et le plan §B font `toggle(detail.toQuiz())` : le `Quiz` dérivé porte la première image, que `FavoriteRepository` écrit dans `speciesJson` (`FavoriteSnapshotMapper.kt` l. 36, `FavoriteDao.updateSnapshot` l. 148). Comportement voulu (D8), mais la formulation absolue est fausse. Lieu : `spec.md` FR-003 vs FR-006/FR-008 et plan §B. **Rapporté (non corrigé)** — reformuler en « aucune image du détail n'est mise en cache par cette feature ; seul l'instantané favori EXP-05, déjà existant, conserve la première image ».
- **M-3 — Faible — hors ligne : une image par espèce, pas trois.** D8/US3 #4 promettent que « l'instantané rend noms **et images** » (l. 111) ; l'instantané EXP-05 stocke `QuizSpecies.imageUrl` (une image par espèce), alors que le détail en ligne en affiche jusqu'à 3. C-M6 ne couvre que l'absence de panneau. L'écart est acceptable mais non énoncé. Lieu : `spec.md` D8/US3 #4, `plan.md` C-M6. **Rapporté (non corrigé)** — préciser « images de l'instantané (une par espèce) » dans US3 #4/tasks.
- **M-4 — Faible — test de sélection d'onglet promis mais absent du plan de tests.** Le §Risques du plan promet « `origin` explicite + **test de sélection** » (l. 157) pour la route à argument ; la table §G ne liste aucun test de navigation/sélection, et le dépôt n'a aucune infra Compose. La preuve repose sur V2/V11. Lieu : `plan.md` §Risques vs §G l. 119-129. **Rapporté (non corrigé)** — ajouter un test pur sur la règle `origin → onglet` ou l'assumer dans §G.
- **M-5 — Info — `detail_species_count` double une clé existante.** Le plan §F crée `detail_species_count` (« %1$d species / espèces ») alors que `feed_quiz_species_count` existe déjà dans les 3 dossiers (« %1$d plants / plantes », `strings.xml` l. 10/11) et est utilisée par `QuizCard`. La sémantique diffère (« plantes » vs « espèces ») mais la duplication mérite d'être justifiée ou la clé réutilisée. Lieu : `plan.md` §F l. 113, `shared/.../composeResources/values{,-en,-fr}/strings.xml`. **Rapporté (non corrigé)**.
- **M-6 — Info — D4 « tap sur l'image bascule » vs zéro rangée.** D4 (l. 20) et FR-004 énoncent la bascule sans condition ; le plan §D (l. 104) précise que zéro rangée ⇒ pas de panneau et **le tap ne bascule pas**. Raffinement cohérent, mais il doit être porté par la FR/US2 #3 pour l'accessibilité (ne pas annoncer un toggle inopérant). Lieu : `spec.md` D4/FR-004/US2 #3 vs `plan.md` §D. **Rapporté (non corrigé)**.
- **M-7 — Info — aucun timeout client pour la requête de détail.** Le plan borne l'attente **serveur** à 4 s mais ne fixe aucun timeout côté client ; le spec §État des lieux en déduit « ≤ ~5 s » sans mécanisme. En cas de serveur bloqué, l'écran peut attendre plus longtemps. Aucune FR ne l'exige ; à décider en implémentation (timeout Ktor du détail). Lieu : `spec.md` §État des lieux/§Réseau, `plan.md` §Risques. **Rapporté (non corrigé)**.
- **M-8 — Info — pas de `Success Criteria`, `Key Entities` ni `Assumptions` numérotés.** Template allégé ; les Acceptance Scenarios et V1..V12 en tiennent lieu. Lieu : `spec.md`. **Rapporté (non corrigé)** — sans incidence sur les FR.
- **M-9 — Info — ligne Statut de `plan.md` encore « PROPOSÉ — en attente de revue (gate 2) ».** La gate 2 est passée ; la ligne n'a pas été mise à jour (attendu en phase checklist). Lieu : `plan.md` l. 3. **Rapporté (non corrigé)**.

### 9. Ce qui a été lu pour vérifier

- `mobile/specs/006-detail-quiz/spec.md` (160 l.) et `plan.md` (184 l.), intégralement.
- `api/specs/EXP-04-detail-quiz/spec.md` (191 l.) et `plan.md` (248 l.), intégralement (miroir API : endpoint public borné, statuts, DTO, read-through, PLANT-59).
- Checklists de convention : `mobile/specs/005-quiz-favoris/checklists/requirements.md`, `mobile/specs/003-filtrer-trier-quiz/checklists/requirements.md`, `api/specs/EXP-04-detail-quiz/checklists/requirements.md`.
- Specs amont citées : `001-parcourir-quiz-disponibles/spec.md` (FR-013 l. 141), `002-rechercher-quiz/spec.md` (FR-011), `004-rechercher-quiz-par-auteur/spec.md` (l. 169), `005-quiz-favoris/spec.md` § Hors périmètre.
- Code recoupé en lecture seule : `QuizCard.kt` (KDoc l. 39-46, signature l. 49-54 **sans** `onQuizClick`, `FavoriteButton` séparé l. 138) ; `FeedScreen.kt` l. 192, `SearchScreen.kt` l. 194, `FavoritesScreen.kt` l. 129 (3 appelants) ; `TopLevelDestination.kt` l. 20-33 (`FavoritesRoute` précédent, aucune route à argument) ; `AppShell.kt`/`AppNavigationBar.kt` (NavHost unique, sélection par hiérarchie) ; `features/explore/domain/Quiz.kt` (`Quiz`, `QuizSpecies.displayName`) ; `FavoriteRepository.kt` (`favoriteIds`, `toggle`) ; `FavoriteQuizEntity.kt` l. 26 (`speciesJson`) ; `FavoriteSnapshotMapper.kt` l. 36-47 ; `FavoriteDao.kt` l. 32/148 ; `TaxonMetadataResolver` (« cache is only read here; writing stays with the feed's `replaceFeed` ») ; `gradle/libs.versions.toml` l. 3-4 (SDK 36 / minSdk 24), l. 20 (SDK `0.5.0`), l. 23 (Room `2.8.4`) ; `shared/build.gradle.kts` (androidLibrary, `jvmTarget = JVM_11`, **aucun** desugaring) ; métadonnées `coreLibraryDesugaringEnabled=false` ; `composeResources/values{,-en,-fr}/strings.xml` (`feed_action_play`, `feed_image_unavailable`, `feed_offline`, `feed_cd_favorite`, `favorites_cd_back`, `feed_quiz_species_count`) ; absence d'infra de test Compose (`createComposeRule`/`runComposeUiTest`).

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ miroir API ↔ specs amont ↔ code. Aucun code, aucune branche, aucun commit ; seuls `spec.md`/`plan.md` (**amendement lead du 2026-12-09**, D5 + §E) et les `checklists/` ont été modifiés.
- FR-010 et FR-011 sont `traceable` par nature (SDK, parité i18n par diff) ; FR-001/FR-002/FR-007 sont `testable` faute d'infra Compose (preuve appareil V1/V2/V3/V10).
- Le comportement est cohérent de bout en bout avec l'API EXP-04 : endpoint public borné, 404 non révélateur, statuts `READY/PENDING/UNAVAILABLE`, 3 observations maximum, `countryCode` seul, `sourceUrl` absent, relances 3 × 3 s.
- **Aucune décision restante avant `tasks`** : M-1 est arbitré et appliqué ; M-2..M-4 sont des formulations à préciser en `tasks`/`implement`, M-5..M-9 des notes de forme.
- US1 #4 mentionne un quiz « supprimé entre-temps » : aucune suppression de quiz n'existe (hors périmètre API) ; le 404 couvre l'inconnu et l'invisible. Formulation à corriger en `tasks` si le lead le souhaite.
