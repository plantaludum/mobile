# Specification Quality Checklist: 007-creer-quiz — FAB menu, formulaire « Créer un quiz » et publication (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-11
**Updated**: 2026-12-11 (phase `speckit-checklist`, Spec Kit light — **vérification seule** : aucun fichier de `spec.md`/`plan.md` modifié, aucun code, aucune branche, aucun commit)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md) | **Tranche API**: [api/specs/007-creer-quiz/plan.md](../../../../api/specs/007-creer-quiz/plan.md)
**Statut**: spec **Approved** (décisions D1..D6 du 2026-12-11), `plan.md` **approuvé** (gate 2), choix **C-M3 tranché** : aucune injection d'espèces de développement, la publication est prouvée par les tests seuls jusqu'à PLANT-35. La présente checklist consigne la couverture exigence → scénario → test/validation. **Aucun défaut bloquant pour `tasks`** : 4 constats (M-1..M-4) et 2 notes (M-5, M-6), aucun n'affecte une décision ou le comportement attendu.

## Content Quality

- [x] Focus sur le comportement observable (FAB connecté seulement, menu à une option, formulaire nom/visibilité, espèces en attente, soumission, navigation vers le détail créé) et sur le contrat consommé (SDK 0.6.0 `createQuiz`, Room inchangée, i18n 3 dossiers)
- [x] Sections obligatoires complétées (Contexte, Maquette, État des lieux, Décisions techniques 1..12, US1..US3, FR-001..FR-014, Hors périmètre, Écarts maquette, Décisions D1..D6, Flow-back) — **sans `Key Entities`, `Success Criteria` ni `Assumptions` numérotées** ; les Acceptance Scenarios et V1..V7 en tiennent lieu (M-6)
- [x] Décisions utilisateur D1..D6 intégrées, y compris les écarts à la maquette déclarés (FAB sans « Identification », 2 visibilités au lieu de 3, défaut **Privé** alors que la maquette montre « Public »)
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; la tension `MIN_SPECIES = 4` / PLANT-35 est traitée sans faux-semblant (bouton désactivé, publication prouvée par les tests, C-M3)
- [x] Exigences testables ; les preuves purement visuelles (FAB, radios, TalkBack, thèmes, clavier) sont portées par des validations sur appareil nommées (V1..V7), assumé pour une tranche UI
- [x] Périmètre borné (Hors périmètre : sélection d'espèces/PLANT-35+63, « Identification », « Mes quiz »/onglet Créés, brouillon, Amis/Non répertorié, édition/suppression, refresh du feed, offline, iPad/paysage)
- [x] Pas de détail d'implémentation hors des artefacts normés (noms de composants, route, clés i18n, SDK) — assumé pour une tranche UI + data
- [x] Aucun secret ni configuration locale dans `specs/`

## Requirement Completeness

- [x] **PLANT-61 — utilisateur connecté accède au formulaire** couvert : FR-001 (FAB seulement si `state.profile != null`, précédent avatar `FeedScreen` l. 147), FR-002 ; US1 #1 ; V1
- [x] **PLANT-62 — Creation FAB menu sur l'écran de feed** couvert : FR-001, D4, plan §A (composants Material 3, états fermé/ouvert, fermeture), US1 #1/#2 ; V2
- [x] **PLANT-33 — saisie du nom** couvert : FR-003, plan §D/§E (`OnNameChange`), US2 #2 ; V4/V6
- [x] **PLANT-33 — visibilité « tous / uniquement moi », par défaut privé** couvert : FR-004, D3, plan §C/§D (`QuizVisibilityChoice.Private`), US2 #1 ; V4
- [x] **PLANT-33 — le formulaire empêche la soumission si le nom est vide** couvert : FR-005 (`canSubmit = name.isNotBlank() && …`), US2 #1, plan §D ; le 400 serveur reste le filet (FR-005)
- [x] **PLANT-30 — bouton de soumission/enregistrement** couvert : FR-007, plan §C/§D (repository dédié, une requête en vol)
- [x] **PLANT-30 — apparaît dans l'onglet Créés** **partiellement ouvert** (D5) : aucun écran dans ce lot ; le contrat `search?author=<moi>` est épinglé côté api (FR-004 api) ; flow-back épic Profil
- [x] **PLANT-30 — si public, visible par les autres** couvert : FR-010 (aucun scoping local, contrat serveur) ; US3 #3 ; preuve api FR-001/US1 #2
- [x] **PLANT-30 — message de confirmation** couvert : D6, FR-008 (navigation directe vers le détail du quiz créé) ; US3 #2
- [x] **Frontière PLANT-35** couvert par exclusion : FR-006 (compte + bouton placeholder « Ajouter une espèce » → snackbar), `OnSpeciesChanged` = point de retour, aucune sélection réelle
- [x] **MIN_SPECIES = 4** reflété : FR-005/FR-006, plan §D (`MIN_SPECIES`), US2 #2
- [x] **i18n 3 dossiers + accessibilité** couverts : FR-012, plan §F (21 clés, `detail_coming_soon` et `favorites_cd_back` réutilisées — présentes dans les 3 dossiers, l. 85/86 et 23/24)
- [x] **Room inchangée, aucune nouvelle dépendance** couvert : FR-013, plan §C/§Technical Context (repository sans DAO, aucune migration)
- [x] **SDK 0.6.0 `createQuiz` déjà disponible** couvert : FR-007, plan §Technical Context (`libs.versions.toml` l. 20 ; `QuizzesApi.createQuiz`)
- [x] Scénarios d'acceptation définis (US1 4, US2 4, US3 5) et validations V1..V7
- [x] Flow-backs identifiés (routage `FeedAction.OnCreateQuiz`, PLANT-35, épic Profil)

## Feature Readiness

- [x] Chaque FR a un scénario et un test/une validation nommés — matrice §1 ; FR-001/FR-002/FR-003/FR-006/FR-008/FR-014 sont `testable` (rendu et navigation sans infra Compose, preuve V1..V6), FR-010/FR-012 sont `traceable` (contrat serveur, parité i18n)
- [x] Les scénarios couvrent les flux principaux (anonyme sans FAB, ouverture/fermeture du menu, formulaire vierge, nom saisi, soumission, succès, erreurs, retour)
- [x] Les invariants de constitution sont respectés (matrice §5) : SDK + couche data, Room en lecture seule, i18n 3 dossiers, états d'écran, Figma `0:1`, MVP (Privé par défaut, Amis non exposé), gates Gradle
- [x] Les flow-backs sont consignés côté mobile — exécution planifiée en implement (§4) ; vérifié : `specs/001` **ne mentionne pas** `OnCreateQuiz`, le flow-back annoncé est donc sans objet
- [x] Les décisions D1..D6 et les choix C-M1..C-M3 sont reflétés ; C-M3 (aucune injection d'espèces de dev) est écrit dans le plan et dans la spec §Contexte
- [x] Le miroir API est cohérent : `POST /api/v1/quizzes` existant, auteur JWT, `MIN_SPECIES = 4`, `GLOBAL`/`PRIVATE`, `search?author=` épinglé ; aucune dépendance de build nouvelle, aucune régénération de SDK
- [x] Les risques du plan couvrent les points sensibles (succès jamais exercé sur appareil, `popUpTo` non testé, doublon après timeout, retour système pendant l'envoi, API FAB `Experimental`, fermeture hors-menu/retour système à câbler)

## Phase checklist — vérification des exigences (2026-12-11)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §G) |
| `testable` | scénario présent, preuve **manuelle** (V-scénario) ou partielle (état/événement testé, rendu ou navigation non testés) |
| `traceable` | exigence de livraison/documentation suivie par une gate, un diff ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 FAB menu | D4, C-M1 | US1 #1/#2 | `CreateQuizViewModelTest` n'en couvre rien (UI) ; **V1/V2** (visible connecté seul, ouverture/fermeture) ; risque d'API `Experimental` isolé | **testable** (preuve appareil) |
| FR-002 navigation | D4 | US1 #3/#4 | plan §B (`CreateQuizRoute`, `AppNavigationBar`) ; aucun test de navigation (pas d'infra Compose) ; **V3** + revue du diff | **testable** (preuve appareil + diff) |
| FR-003 nom | — | US2 #1/#2/#3 | `CreateQuizViewModelTest` (`OnNameChange`, état conservé dans le ViewModel) ; survie à la rotation non testable en `commonTest` → **V6** | **testable** (état testé, rotation manuelle) |
| FR-004 visibilité | D3 | US2 #1, US2 #3 | `CreateQuizViewModelTest` (état initial `Private`, `OnVisibilityChange` → `Public`) ; `QuizVisibilityChoice` → `GLOBAL`/`PRIVATE` empêche `FRIEND`/`UNLISTED` par construction ; **V4** | **covered** (état) + V4 |
| FR-005 bouton désactivé | D2 | US2 #1/#2 | `CreateQuizViewModelTest` (nom blanc, 3 puis 4 espèces, `trim`, `canSubmit`, anti double-tap) | **covered** |
| FR-006 espèces | D2, PLANT-35 | US2 #1, US3 | `CreateQuizViewModelTest` (`OnAddSpeciesClick` ⇒ `ShowComingSoon`) ; compte « 0 espèce — 4 minimum » **V5** | **testable** (événement testé, rendu V5) |
| FR-007 soumission | — | US3 #1 | `QuizCreateRepositoryTest` (`MockEngine` : `POST /api/v1/quizzes`, corps nom/visibilité/espèces, 201 ⇒ id) ; `CreateQuizViewModelTest` (une seule requête en double-tap) | **covered** |
| FR-008 succès | D6 | US3 #2 | `CreateQuizViewModelTest` (événement `Created(quizId)` unique) ; navigation `popUpTo<CreateQuizRoute>` **non testée automatiquement** → **V3** + revue | **testable** (événement testé) |
| FR-010 visibilité serveur | D3 | US3 #3 | aucun code mobile ; contrat épinglé côté api (FR-001/FR-004 api) ; invariant vérifié par le diff (aucun scoping local) | **traceable** (contrat api) |
| FR-011 états d'écran | — | US3 #4/#5 ; US2 #4 | `CreateQuizViewModelTest` (erreurs : saisie conservée, nouvel essai possible) ; `QuizCreateRepositoryTest` (400/401/403/5xx/réseau) ; rendu **V7** | **covered** (état) + V7 |
| FR-012 i18n, accessibilité | — | US1, US2, US3 | diff des **3 dossiers** (`values`, `values-en`, `values-fr`) ; descriptions FAB par état, aide « 4 espèces minimum » ; **V7** (TalkBack, FR/EN) | **traceable** (parité i18n + V7) |
| FR-013 aucune écriture cache | — | US3 | construction : `DefaultQuizCreateRepository(apiClient)` sans DAO ; invariant vérifié par le diff (aucune dépendance Room) | **covered** (construction) |
| FR-014 sortie sans dialogue | — | US2 #4 | aucun dialogue dans le plan §B/§D (`OnBack`, `popBackStack`) ; aucun brouillon persisté ; **V5** | **testable** (absence par diff + V5) |

**Success criteria** : la spec 007 ne définit **pas** de `SC-xxx` numérotés (M-6) ; les Acceptance Scenarios US1..US3 et V1..V7 en tiennent lieu. FR-004/FR-005/FR-007/FR-011/FR-013 sont `covered` ; FR-001/FR-002/FR-003/FR-006/FR-008/FR-014 sont `testable` ; FR-010/FR-012 sont `traceable`.

**Revue FR par FR (cohérence interne)** : FR-001 ↔ US1 #1/#2 + plan §A — rendu conditionné à `state.profile != null`, une option, fermeture triple. FR-002 ↔ US1 #3/#4 + plan §A/§B — `FeedAction.OnCreateQuiz` émis et routé, `CreateQuizRoute`, Explorer sélectionné, retour avec position conservée. FR-003 ↔ US2 #3 + plan §D/§E — état dans le ViewModel, champ une ligne. FR-004 ↔ US2 #1 + plan §C/§D/§E — énumération à deux valeurs, défaut `Private`, descriptions. FR-005 ↔ US2 #1/#2 + plan §D — `canSubmit` et `trim`. FR-006 ↔ US2 #1 + plan §D/§E — compte, aide, `onAddSpeciesClick` unique. FR-007 ↔ US3 #1 + plan §C — SDK via couche data, statut HTTP lu (précédent `QuizDetailRemoteDataSource` l. 26-54). FR-008 ↔ US3 #2 + plan §B/§D — événement unique, `popUpTo` inclusif, aucun snackbar. FR-010 ↔ US3 #3 + plan §Couverture — aucun code. FR-011 ↔ US3 #4/#5 + plan §D/§E — erreurs typées. FR-012 ↔ plan §F — 3 dossiers. FR-013 ↔ plan §C — pas de DAO. FR-014 ↔ US2 #4 + plan §B — `popBackStack` nu.

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-61 | « utilisateur connecté, accéder au formulaire » | FR-001 (FAB masqué anonyme), FR-002 ; US1 #1 ; V1 | couvert |
| PLANT-62 | « Creation FAB menu sur l'écran de feed » | FR-001, D4, plan §A ; US1 #2 ; V2 | couvert |
| PLANT-33 | « saisir un nom pour son quiz » | FR-003, plan §D/§E ; US2 #2 ; V4/V6 | couvert |
| PLANT-33 | « visible par tous ou uniquement par lui, par défaut privé » | FR-004, D3, plan §C ; US2 #1 | couvert |
| PLANT-33 | « le formulaire empêche la soumission si le nom est vide » | FR-005 (`isNotBlank`), plan §D ; US2 #1 | couvert |
| PLANT-30 | « un bouton permet de soumettre et enregistrer le quiz » | FR-007/FR-008, plan §C/§D ; US3 #1/#2 | couvert (tests `MockEngine`/ViewModel), jamais atteint sur appareil avant PLANT-35 |
| PLANT-30 | « après création, le quiz apparaît dans l'onglet Créés du profil » | **partiellement ouvert** (D5) ; contrat api FR-004 | couvert côté contrat, écran différé — flow-back épic Profil |
| PLANT-30 | « si la visibilité est publique, le quiz est visible par les autres » | FR-010 (contrat serveur), US3 #3 | couvert (aucun code mobile) |
| PLANT-30 | « un message de confirmation est affiché après la création » | FR-008, D6 (arrivée sur le détail) ; US3 #2 | couvert (confirmation = navigation) |
| PLANT-35 / PLANT-63 | sélection des espèces, Specie Card | Hors périmètre ; FR-006 placeholder | exclu, assumé ; reprend `007` |

### 3. Décisions actées D1..D6 — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| D1 — `007-creer-quiz` pour les deux dépôts | titre, en-tête, plan §Branche | aucune |
| D2 — bouton désactivé < 4 espèces, « Ajouter une espèce » = snackbar, contrat serveur inchangé, aucun brouillon | §Contexte 3, FR-005/FR-006, US2 #2, plan §D | aucune ; « tant que PLANT-35 n'est pas livré, le bouton reste désactivé dans l'app » est écrit dans le plan §Summary |
| D3 — Public/Privé, défaut Privé, pas d'Amis | FR-004, §Écarts maquette, plan §C, US2 #1 | aucune ; l'écart avec la maquette (Public présélectionné) est déclaré |
| D4 — FAB menu sans « Identification » | FR-001, §Écarts maquette, plan §A | aucune |
| D5 — « Mes quiz » différé | §Contexte, US3 (encadré), §Hors périmètre | aucune ; le critère PLANT-30 « onglet Créés » est présenté comme partiellement ouvert, jamais comme fermé |
| D6 — après création, détail du quiz créé | FR-008, plan §B, US3 #2 | aucune |

### 3.1 Coordination inter-dépôts

| Point | Source | Effet sur cette tranche |
|---|---|---|
| Aucune dépendance API nouvelle | spec §Contexte 2, plan §Summary | Aucune attente de branche api ; le SDK 0.6.0 expose déjà `createQuiz` (`QuizzesApi` l. 68) |
| Contrat de publication épinglé côté api (`QuizCreateTest`, `author=`) | api FR-002/FR-004 | Le mobile consomme un contrat déjà couvert ; aucune validation croisée à attendre |
| `MIN_SPECIES = 4` | api `Quiz.kt` l. 14 | Miroir exact de `canSubmit` (mobile) ; le 400 serveur reste le filet |
| Visibilité bornée par le groupe d'autorisation | api spec §B | FR-010 : aucun scoping local, aucun test mobile de visibilité |
| Aucune migration Room, SDK `includeBuild` local | plan §Technical Context, `libs.versions.toml` l. 20 | Rien à publier ; publication toujours différée (décision 2026-12-09) |

### 4. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| `FeedAction.OnCreateQuiz` (no-op actuel, `FeedViewModel` l. 53) remplacé par le routage réel | spec §Flow-back, plan §A | **non appliqué** — normal, c'est le lot |
| `specs/001-parcourir-quiz-disponibles/spec.md` : note si sa doc mentionne le no-op | spec §Flow-back (« à vérifier en implement ») | **vérifié : aucun `OnCreateQuiz` ni « créer un quiz » dans `001`** ; flow-back **sans objet** |
| **PLANT-35** reprend `007` (destination « Ajouter une espèce », retour de sélection, validation appareil de la publication) | spec §Flow-back, plan §D (`OnSpeciesChanged`), §Risques | hors lot ; point de branchement unique prévu |
| **Épic Profil** : onglet « Créés » (critère PLANT-30, D5) | spec §Hors périmètre/§Flow-back | hors dépôt |
| Descriptions Linear PLANT-61/62/33/30 | spec §Améliorations proposées | **signalé, non appliqué** (par décision) |

### 5. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Chaîne Spec Kit (`specify → clarify → plan → checklist → tasks → analyze → implement`) | Statut spec/plan ; checklist avant `tasks.md` (non créé) | **respecté** |
| Appels API via le SDK généré + couche data, pas de route/DTO ad hoc | FR-007, plan §C (`DefaultQuizCreateRepository`) | **respecté** |
| `includeBuild` = dev local ; validation finale sur la version publiée | plan §Constitution Check (réserve assumée), FR-007 | **respecté** (réserve consignée) |
| Room = cache/local store, pas de moteur de sync offline | FR-013, plan §C/§Technical Context | **respecté** (aucune écriture, aucune table) |
| Migration Room additive : aucune | FR-013, plan §Technical Context | **respecté** |
| i18n synchronisée `values`, `values-en`, `values-fr` | FR-012, plan §F ; les 3 dossiers existent | **respecté** (preuve par diff) |
| États d'écran (saisie, soumission, succès, erreur/retry, 400, 401/403, retour, accessibilité) | FR-011, US2/US3, plan §D/§E | **respecté** |
| Référence Figma `0:1` avec node IDs précis ; écarts assumés | §Maquette (`522:8044`, `469:6116`), §Écarts maquette | **respecté** |
| Périmètre MVP : création privée par défaut, **Amis hors MVP** | D3, FR-004, constitution §VI | **respecté** (option Amis non rendue) |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` + `assembleDebug` | plan §G | **respecté** |
| Flux d'authentification inchangé ; anonyme sans prompt | FR-001 (FAB masqué), US1 #1 | **respecté** |
| Aucun secret ni configuration locale dans `specs/` | spec/plan | **respecté** |
| Aucun code, commit, branche en phase checklist | cette checklist | **respecté** |

### 6. Couverture des tests et validations — points non couverts

- [x] Data : `QuizCreateRepositoryTest` (`MockEngine`) — chemin exact, corps (nom, `GLOBAL`/`PRIVATE`, espèces), 201 ⇒ id, 400/401/403/5xx/réseau, `CancellationException` relancée — plan §G
- [x] ViewModel : état initial (Privé, désactivé), nom blanc, 3 puis 4 espèces, `trim`, une seule requête en double-tap, `Created` unique, erreurs conservant la saisie, `OnAddSpeciesClick` ⇒ `ShowComingSoon` — plan §G
- [x] Non-régression : `FeedViewModelTest`, `DetailOriginTest` inchangés — plan §G
- [x] Validation appareil V1..V7 — plan §Validation
- [ ] **Aucune infra de test Compose dans le dépôt** (vérifié : aucun `createComposeRule`/`runComposeUiTest`, aucun `FloatingActionButton` existant) : FR-001/FR-002/FR-004/FR-006 (rendu) et FR-014 reposent sur V1..V5 et la revue du diff
- [ ] **Navigation après succès (`popUpTo`) non testée automatiquement** — risque déjà consigné au plan, à rejouer avec PLANT-35 (V3)
- [ ] **Survie à la configuration** (FR-003/US2 #3) : non testable en `commonTest` ; ViewModel + V6 seulement
- [ ] **Parité i18n** : preuve par diff/lecture des 3 dossiers, aucun test automatisé
- [ ] **FR-010** : aucun test mobile possible (contrat serveur) ; preuve = api FR-001/FR-004 + diff « aucun scoping local »
- [ ] **Parcours de succès jamais atteint sur appareil avant PLANT-35** (C-M3 tranché) : preuve = `MockEngine` + ViewModel ; validation appareil reportée
- [ ] **Fermeture hors-menu / retour système du FAB menu** : l'API du composant ne les fournit pas (plan §Risques) ; à câbler, V2 seulement

### 7. Défauts constatés

- **M-1 — Faible — numérotation des FR trouée : FR-009 absent.** La spec passe de FR-008 (l. 102) à FR-010 (l. 103), et le plan §Couverture (l. 42-46) saute également FR-009. Aucune exigence ne manque en substance : le segment « Identification » est exclu par D4 et §Écarts maquette, et le trou suit exactement sa disparition. **Action** (en `tasks` ou flow-back) : renuméroter FR-010..FR-014 en FR-009..FR-013, ou consigner explicitement « FR-009 retirée avec le segment Identification (D4) ». Aucun impact comportemental.
- **M-2 — Faible — l'accessibilité de FR-012 n'est pas itemisée au plan §F.** FR-012 exige des libellés lecteur d'écran pour le FAB, l'option du menu, **les radios** et **le bouton désactivé** « avec état dans l'action quand pertinent ». Le plan §F ne nomme que les descriptions du FAB (`create_fab_cd_open/close`) et l'aide « 4 espèces minimum » ; les radios sont traitées en §E (`Modifier.selectable`, rôle `RadioButton`, libellé + description) et le bouton désactivé par la sémantique `disabled` + l'aide. Couverture réelle mais implicite : à nommer dans `tasks` (assertion V7 par élément) pour que l'implémentation ne l'omette pas.
- **M-3 — Faible — « Annuler » désactivé pendant l'envoi n'est pas dans les FR.** Plan §E (dernier alinéa) et §Risques le prévoient ; ni FR-011, ni US3, ni FR-014 ne le mentionnent. L'ajout est cohérent (évite une sortie pendant l'envoi) mais doit être réinjecté (FR-011 ou `tasks`), sinon il peut être omis sans contredire la spec.
- **M-4 — Faible (doublon de clé) — `create_species_count` recouvre `detail_species_count`.** Le plan §F crée une clé de pluriel pour « 0 espèce sélectionnée — 4 minimum » alors que `detail_species_count` existe déjà en pluriel dans **les 3 dossiers** (`values` l. 81, `values-en` l. 82, `values-fr` l. 82, « %d species / espèces »), comme `feed_quiz_species_count` (« %d plants / plantes », l. 10). La sémantique du formulaire (« espèces sélectionnées » sur 4 minimum) diffère assez pour justifier une clé propre, mais `tasks` doit le dire (réutiliser ou justifier), plutôt que dupliquer silencieusement.
- **M-5 — Info — ligne Statut du plan encore « Draft — à revoir par l'utilisateur ».** Le plan est approuvé ; la ligne n'a pas été mise à jour (même constat que M-9 de la checklist 006).
- **M-6 — Info — pas de `Success Criteria`, `Key Entities` ni `Assumptions` numérotés.** Template allégé ; Acceptance Scenarios et V1..V7 en tiennent lieu (même constat que M-8 de la checklist 006). Sans incidence sur les FR.

### 8. Ce qui a été lu pour vérifier

- `mobile/specs/007-creer-quiz/spec.md` (143 l.) et `plan.md` (160 l.), intégralement.
- `api/specs/007-creer-quiz/spec.md` (142 l.) et `plan.md` (95 l.), intégralement (miroir : contrat, `MIN_SPECIES`, `search?author=`, D5/D6).
- Checklists de convention : `mobile/specs/006-detail-quiz/checklists/requirements.md`, `mobile/specs/003-filtrer-trier-quiz/checklists/requirements.md`, `mobile/specs/005-quiz-favoris/checklists/requirements.md`, `api/specs/EXP-02C-rechercher-quiz-par-auteur/checklists/requirements.md`.
- Constitutions : `mobile/.specify/memory/constitution.md` (§I..§VI, §Dépendances et SDK, §Cache et persistance, §Ressources et i18n, §États d'écran, §Tests et gates), `api/.specify/memory/constitution.md` (§VI).
- Code recoupé en lecture seule : `FeedAction.kt` l. 9 (`OnCreateQuiz` déclaré) ; `FeedViewModel.kt` l. 53 (journalisation, no-op) et `observeProfile` ; `FeedScreen.kt` l. 75-93 (`FeedScreenRoot`, routage des seules actions de navigation, `OnCreateQuiz` non routé), l. 123-133 (`Scaffold` + `LargeTopAppBar`), l. 147 (`state.profile != null` pour l'avatar) ; `AppShell.kt` l. 60-95 (routes `Explore`, `Favorites`, `QuizDetail`, `Profile` → `DebugProfileScreenRoot`) ; `AppNavigationBar.kt` l. 34-46 (sélection détail + condition `FavoritesRoute` sur l'onglet Explore) ; `TopLevelDestination.kt` l. 20-36 (`FavoritesRoute`, `QuizDetailRoute`, `DetailOrigin { Explore, Search, Favorites }`) ; `libs.versions.toml` l. 20 (`0.6.0`) ; `core/data/HttpClientFactory.kt` + `core/di/Modules.kt` l. 45 (`validAccessToken`, Bearer automatique) ; `features/quiz-detail/data/network/QuizDetailRemoteDataSource.kt` l. 26-54 (lecture du statut, `DataError.Remote.UNKNOWN`) ; `composeResources/values{,-en,-fr}/strings.xml` (`detail_coming_soon` l. 85/86, `favorites_cd_back` l. 23/24, pluriel `detail_species_count` l. 81/82, `feed_quiz_species_count` l. 10 ; aucune clé `create_*`) ; absence de `FloatingActionButton`/`createComposeRule`/`runComposeUiTest` dans `shared/src` ; `commonTest` (`FeedViewModelTest`, `DetailOriginTest` présents) ; `specs/001-parcourir-quiz-disponibles/spec.md` et `plan.md` (aucune mention de `OnCreateQuiz`).
- SDK api : `sdk/.../model/CreateQuizDtoIn.kt` (`Visibility { GLOBAL, UNLISTED, FRIEND, PRIVATE }`, `species`) et `QuizSpeciesDtoIn` (`taxonId`, `observationIds = emptyList()`).
- État git : `mobile` propre hors `specs/007-creer-quiz/` non tracké (conforme à l'état des lieux de la spec).

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ miroir API ↔ specs amont ↔ code (lecture seule). Aucun fichier hors `checklists/` écrit ; aucun code, aucune branche, aucun commit.
- FR-010 et FR-012 sont `traceable` par nature (contrat serveur, parité i18n) ; FR-001/FR-002/FR-003/FR-006/FR-008/FR-014 sont `testable` faute d'infra Compose (preuve appareil V1..V7 + revue du diff).
- **Aucune décision restante avant `tasks`** : M-1 est une renumérotation, M-2/M-3/M-4 des précisions à porter en `tasks`, M-5/M-6 des notes de forme. Aucun ne change une FR, une décision ou le contrat.
- Le découpage est cohérent avec l'API : le formulaire n'a aucune dépendance de build nouvelle, le contrat est déjà épinglé côté api, et la publication reste prouvée par les tests seuls jusqu'à PLANT-35 (C-M3).

## Résolution en implement (2026-12-11)

- **M-1** : pas de renumérotation ; FR-009 est déclarée *retirée* (D4) dans `spec.md` et `plan.md` §Couverture.
- **M-2** : libellés lecteur d'écran posés élément par élément (T409) ; preuve finale V7, non jouée.
- **M-3** : « Annuler » désactivé pendant l'envoi (écran) ; précision ajoutée à FR-011.
- **M-4** : `detail_species_count` réutilisée, aucune clé `create_species_count` (20 nouvelles clés dans les 3 dossiers).
- **M-5** : corrigé en phase `tasks`.
- Flow-back `specs/001` : sans objet (vérifié), mention retirée de la spec et du plan.
