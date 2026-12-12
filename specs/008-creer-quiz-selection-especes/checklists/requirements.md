# Specification Quality Checklist: 008-creer-quiz-selection-especes — Écran d'ajout, Specie Card, résumé/suppression, plafond 10 (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-12
**Updated**: 2026-12-12 (phase `speckit-checklist`, Spec Kit light — **vérification seule** : aucun `spec.md`/`plan.md` modifié, aucun code, aucune branche, aucun commit)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md) | **Tranche API**: [api/specs/008-creer-quiz-selection-especes/checklists/requirements.md](../../../../api/specs/008-creer-quiz-selection-especes/checklists/requirements.md)
**Statut**: spec **Approved** (Q1..Q8, 2026-12-12) et `plan.md` **approuvé** (t6=A verrouillée). Les **15 FR** sont couvertes par le plan et par un test, une gate ou une validation appareil. **Aucune divergence bloquante** ; 16 constats (M-1..M-16) sont à porter en `tasks`, dont trois qui doivent être nommés avant d'écrire l'écran (M-1 modèle média, M-2 câblage `savedStateHandle`, M-3 nom scientifique affiché).

## Content Quality

- [x] Focus sur le comportement observable (ouverture de l'écran, recherche debounce, cartes ≤ 3 photos, toggle, « Ajouter (n) »/« Annuler », résumé du formulaire, suppression, plafond 10) et sur le contrat consommé (`TaxaApi.searchTaxons` 0.7.0, `excludeTaxonIds`, `size=5`, Room inchangée, i18n 3 dossiers)
- [x] Sections obligatoires complétées (Contexte, Maquette, État des lieux, Décisions techniques 1..11 + 6bis, US1..US5, FR-001..FR-015, Hors périmètre, Écarts maquette, Décisions Q1..Q8, Flow-back) — **sans `Key Entities`, `Success Criteria` ni `Assumptions` numérotées** ; les Acceptance Scenarios et V-gates en tiennent lieu (M-13)
- [x] Décisions utilisateur Q1..Q8 intégrées, y compris les écarts à la maquette déclarés (radio → case à cocher, écran d'ajout pur, compte sur « Ajouter », « jusqu'à 3 photos »)
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; le placeholder « Ajouter une espèce » de 007 est explicitement résolu, et `ShowComingSoon` disparaît de ce chemin
- [x] Exigences testables ; les preuves purement visuelles (rendu des cartes, TalkBack, galerie, plafond à l'écran) sont portées par des validations appareil nommées (§Tests/Gates plan), assumé pour une tranche UI
- [x] Périmètre borné (Hors périmètre : épinglage, gestion/pré-cochage des espèces du brouillon, pagination au-delà de 5, GBIF live, filtres/tri, « Mes quiz », édition/suppression, iPad/paysage, offline-first)
- [x] Détail d'implémentation borné aux artefacts normés (route, noms de composants, clés i18n, SDK) — assumé pour une tranche UI + data
- [x] Aucun secret ni configuration locale dans `specs/`

## Requirement Completeness

- [x] **PLANT-35 critère 1 — trouver des espèces par nom** couvert : FR-002, US1 #1..#6, plan §D ; la dépendance serveur est le miroir api FR-001/FR-002
- [x] **PLANT-35 critère 2 — cartes avec 3 photos** couvert : FR-003, plan §E ; « jusqu'à 3 » aligné sur le miroir api FR-003 et les écarts maquette #5
- [x] **PLANT-35 critère 3 — sélectionner/désélectionner** couvert : FR-005, US2, plan §D (toggle immédiat, carte entière tapable)
- [x] **PLANT-35 critère 4 — résumé dans le formulaire** couvert : FR-006, US3, plan §G (`SpeciesSection` → liste ordonnée)
- [x] **PLANT-35 critère 5 — supprimer depuis la création** couvert : FR-007, US4, plan §G (trailing `IconButton`, sans dialogue)
- [x] **PLANT-63 — Specie Card réutilisable** couvert : FR-004, plan §E (`SpecieCard` paramétrable, sémantique case à cocher, état annoncé, attribution sur chaque photo) ; emplacement `features/species-select/presentation/components`, promotion `core/ui` hors lot (YAGNI justifié)
- [x] **MIN_SPECIES = 4** préservé : FR-006, plan §G, US3 #3 (le seuil n'est pas modifié par ce lot)
- [x] **Plafond 10 (Q6=B)** épinglé : FR-013, plan §C/§D/§G, US2 #4 (`MAX_SPECIES`, `remainingSlots`, entrée désactivée + message)
- [x] **Écran d'ajout pur (Q8)** épinglé : FR-014, plan §B/§D, US2 #3 (sélection locale vierge, exclusion serveur, aucune pré-coche, doublon impossible)
- [x] **Pagination 5 (Q5)** épinglée : FR-015, plan §A/§D (`PAGE_SIZE = 5`, load-more, erreur de page suivante non destructive)
- [x] **SDK 0.7.0 via `includeBuild`** épinglé : FR-012, plan §A/§Technical Context ; aucune route HTTP ad hoc
- [x] **Cache inchangé** épinglé : FR-011, plan §Technical Context/§A (aucun DAO, aucune table)
- [x] **i18n 3 dossiers + accessibilité** couverts : FR-010, plan §H ; les 3 dossiers existent et sont synchronisés (96 chaînes chacun, vérifié)
- [x] Scénarios d'acceptation définis (US1 6, US2 4, US3 3, US4 2, US5 2) avec Independent Tests pour chaque US
- [x] Cas limites identifiés : sous le seuil, réponse tardive (token), terme sans résultat, échec réseau avec sélections conservées, plafond, réouverture vierge, espèce retirée redevenue trouvable, 400/401/403 à la soumission
- [x] Dépendances/assumptions identifiées : API 008 non publiée (implémenter l'api d'abord), `includeBuild`, absence d'infra Compose, catalogue DEV petit (32 taxons) et cache froid

## Feature Readiness

- [x] Chaque FR a un scénario et un test/une validation nommés — matrice §1 ; FR-008/FR-010/FR-012 sont `traceable` (contrat 007 inchangé, parité i18n, gate SDK), FR-001/FR-003/FR-004/FR-006 sont `testable` (rendu/navigation sans infra Compose, validation appareil)
- [x] Les scénarios couvrent les flux principaux : ouverture vierge, recherche par nom (vernaculaire et scientifique), toggle, ajout, annulation, suppression, plafond, publication de bout en bout
- [x] Les invariants de constitution sont respectés (matrice §6) : SDK + couche data, Room intacte, i18n 3 dossiers, états d'écran, Figma `0:1`, attribution, MVP, gates Gradle
- [x] Les flow-backs sont consignés côté mobile (007 : placeholder résolu, `OnSpeciesChanged` remplacé, validation appareil de la publication) — exécution planifiée en implement
- [x] Les décisions Q1..Q8 et t6 sont reflétées sans contradiction résiduelle **de fond** ; les écarts sont des précisions de modèle (M-1), de câblage (M-2), de champ affiché (M-3) et de forme (M-6..M-13)
- [x] Le miroir API est cohérent : même endpoint, `excludeTaxonIds` avant pagination, médias ≤ 3 du cache, plafond 10 des deux côtés ; le nom du type de page reste à aligner côté api (A-3 de la checklist api, sans effet sur `SpeciesPage`)
- [x] Les risques du plan couvrent les points sensibles (API non publiée, exclusion ignorée, libellé « aucune espèce trouvée » ambigu, cache froid, résultat de navigation perdu/double, plafond désynchronisé, changement interne de 007)

## Phase checklist — vérification des exigences (2026-12-12)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §Tests) |
| `testable` | scénario présent, preuve **manuelle** (validation appareil) ou partielle (état/événement testé, rendu ou navigation non testés) |
| `traceable` | exigence de livraison/contrat suivie par une gate, un diff ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 navigation plein écran | Q4, t6 ; motif `CreateQuizRoute` | US1 #1, US2 #3 | aucun test de navigation (pas d'infra Compose, vérifié) ; **validation appareil** (ouverture, retour = formulaire inchangé) + revue du diff (`SpeciesSelectRoute`, `AppShell`, `AppNavigationBar`) | **testable** |
| FR-002 recherche | motif EXP-02A | US1 #2..#5 | `SpeciesSelectViewModelTest` : sous le seuil aucune requête, debounce, token d'obsolescence, aucune requête sur terme identique | **covered** (+ M-10) |
| FR-003 Specie Card (données) | Q3, Q8 | US1 #3, US2 #1..#3 | `SpeciesSearchRepositoryTest` : mapping noms + médias ≤ 3, repli vernaculaire nul ; rendu **appareil** (photos manquantes → placeholder) | **testable** (+ M-1, M-3) |
| FR-004 Specie Card (composant, a11y) | PLANT-63 | US2 #1 | `Role.Checkbox` + `stateDescription` i18n + bordure/coche : rendu et TalkBack **appareil** ; aucun test Compose dans le dépôt | **testable** (+ M-11) |
| FR-005 toggle + Ajouter/Annuler | Q8 | US2 #1/#2, US3 #1/#2 | `SpeciesSelectViewModelTest` : toggle, `OnConfirm` émet l'ordre de sélection, `OnCancel` n'émet rien ; navigation **appareil** | **covered** (état) + appareil |
| FR-013 plafond 10 | Q6=B, t6 | US2 #4, US3 #1 | `CreateQuizViewModelTest` : `OnAddSpeciesClick` bloqué à 10, `remainingSlots` ; `SpeciesSelectViewModelTest` : cartes non sélectionnées désactivées à la borne ; **appareil** (message) | **covered** (état) + appareil (+ M-5, M-9) |
| FR-014 écran d'ajout pur | Q8 | US1 #1, US2 #3, US4 #1 | `SpeciesSearchRepositoryTest` : `excludeTaxonIds` transmis à chaque page ; sélection locale vierge à l'ouverture (ViewModel) ; exclusion serveur prouvée par l'api (FR-001/FR-004) | **covered** (+ M-2) |
| FR-015 pagination 5 | Q5 | US1 #2 | `SpeciesSelectViewModelTest` : page 2 ajoutée, `hasMore` faux au bout, déduplication par `taxonId`, erreur de page suivante non destructive | **covered** (+ M-7) |
| FR-006 résumé du formulaire | reprise 007 | US3 #1/#3, US4 | `CreateQuizViewModelTest` : état enrichi (`species`), compte, `canSubmit` ; rendu de la liste **appareil** | **testable** |
| FR-007 suppression | — | US4 #1/#2 | `CreateQuizViewModelTest` : `OnSpeciesRemoved`, compte/`canSubmit` recalculés ; rendu **appareil** | **covered** (état) |
| FR-008 publication (reprise 007) | Q7=A | US5 #1/#2 | `QuizCreateRepositoryTest` non régressé (payload = `taxonId`, `observationIds` vides, ordre) ; cas 11 espèces ⇒ 400 mappé ; rendu **appareil** | **traceable** (contrat 007 inchangé) |
| FR-009 états d'écran | — | US1 #1/#4/#5/#6, US3 | `SpeciesSelectViewModelTest` : invitation, chargement, vide, erreur + retry, sélections conservées ; plafond ; **appareil** | **covered** (état) + appareil (+ M-16) |
| FR-010 i18n 3 dossiers + a11y | — | US1/US2/US4 | diff des **3 dossiers** (96 chaînes chacun aujourd'hui) ; script/grep de synchro en gate ; libellés lecteur d'écran (champ, cartes avec état, actions, suppression) | **traceable** (parité i18n) (+ M-6) |
| FR-011 aucun cache Room | — | US1/US3 | construction : `DefaultSpeciesSearchRepository(apiClient)` sans DAO ; `TaxonMetadataResolver` **non injecté** (vérifié qu'il est le seul consommateur Room des noms) ; diff « aucune dépendance Room » | **covered** |
| FR-012 SDK 0.7.0 | — | US1 #2 | `TaxaApi.searchTaxons` via `DefaultSpeciesSearchRepository` ; `libs.versions.toml` 0.6.0 → 0.7.0 ; `includeBuild` ; aucune route ad hoc | **traceable** (gate) |

**Success criteria** : la spec 008 ne définit **pas** de `SC-xxx` numérotés (M-13) ; les Acceptance Scenarios US1..US5 et les validations appareil en tiennent lieu. Sur les 15 FR : **8 `covered`** (FR-002, FR-005, FR-007, FR-009, FR-011, FR-013, FR-014, FR-015 — dont FR-005 et FR-013 avec preuve d'état + validation appareil), **4 `testable`** (FR-001, FR-003, FR-004, FR-006 — validation appareil ou revue de diff), **3 `traceable`** (FR-008, FR-010, FR-012 — gate, diff, parité i18n).

**Revue FR par FR (spec ↔ plan)** : FR-001 ↔ plan §B — route, bottom bar et retour décrits ; le **transport** du résultat reste à câbler précisément (M-2). FR-002 ↔ plan §D — debounce 300 ms, seuil 2, token : constants alignées sur `SearchState` (l. 69/75), mais dupliquées (M-10). FR-003 ↔ plan §E — galerie ≤ 3 et attribution ; le **modèle média** n'existe pas encore et son mapping n'est pas nommé (M-1), le champ scientifique affiché n'est pas tranché (M-3). FR-004 ↔ plan §E — sémantique case à cocher, `stateDescription`, bordure + coche : couvrant. FR-005 ↔ plan §C/§D — toggle immédiat, `OnConfirm`/`OnCancel`, aucun dialogue : couvrant. FR-013 ↔ plan §C/§D/§G — les trois gardes (entrée, écran, serveur) sont décrites ; la troncature silencieuse de `OnSpeciesAdded` doit rester une défense, pas un comportement normal (M-5). FR-014 ↔ plan §B/§D — route sans pré-sélection, ids exclus transmis à chaque page : couvrant. FR-015 ↔ plan §A/§D — `PAGE_SIZE=5`, load-more, erreur non destructive : couvrant ; l'encodage du paramètre liste dépend du SDK généré (M-7). FR-006/FR-007 ↔ plan §C/§G — `DraftSpecies`, liste ordonnée, trailing suppression, `canSubmit` : couvrant ; l'adaptation des tests 007 est à lister (M-12). FR-008 ↔ plan §C/§G — payload inchangé, ordre préservé : couvrant. FR-009 ↔ plan §F — tous les états nommés ; la session expirée (401 en cours de recherche) n'est pas explicitement listée (M-16). FR-010 ↔ plan §H — liste de clés « indicative », à figer (M-6). FR-011 ↔ plan §A/§Technical Context — aucun DAO : couvrant. FR-012 ↔ plan §A — SDK via couche data : couvrant.

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-35 | « rechercher des espèces par nom » | FR-002, US1 ; `SpeciesSelectViewModelTest` | couvert (état) + appareil |
| PLANT-35 | « résultats sous forme de cartes avec 3 photos » | FR-003/FR-004, plan §E ; mapping testé, rendu appareil | couvert, en « jusqu'à 3 » (écart #5 assumé) |
| PLANT-35 | « sélectionner ou désélectionner une plante » | FR-005, US2 ; `SpeciesSelectViewModelTest` | couvert (état) + appareil |
| PLANT-35 | « plantes sélectionnées résumées dans le formulaire » | FR-006, US3 ; `CreateQuizViewModelTest` + rendu | couvert (état) + appareil |
| PLANT-35 | « supprimer une espèce depuis la page de création » | FR-007, US4 ; `CreateQuizViewModelTest` + rendu | couvert (état) + appareil |
| PLANT-63 | Specie Card réutilisable (noms, ≤ 3 photos, attribution, état) | FR-003/FR-004, plan §E | couvert (composant) ; preuve visuelle et TalkBack sur appareil |

### 3. Décisions actées Q1..Q8, t6 — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| Q1 — `008-creer-quiz-selection-especes` | titre, en-tête, plan §Branch | aucune ; aucune branche créée (vérifié) |
| Q2 — taxons enregistrés seulement, pas de GBIF live | §Décisions, FR-002, plan §A | aucune ; `ObservationsApi.getTaxonImages` reste inutilisé (M-15) |
| Q3 — photos dans la réponse, ≤ 3, cache | FR-003, §Écarts #5, plan §A/§E | aucune sur le fond ; le modèle `MediaUi` et son mapping restent à nommer (M-1) |
| Q4 — écran plein écran | FR-001, plan §B/§F, maquette `469:6166` | aucune |
| Q5 — load-more, page de 5 | FR-015, plan §A/§D, §Décisions | aucune ; `PAGE_SIZE=5` est distinct de `QuizRepository.DEFAULT_PAGE_SIZE=20` (M-10) |
| Q6=B — 10 espèces | FR-013, plan §C/§D/§G | aucune ; le message « at most 10 » du serveur reste le filet, le blocage est local (M-9) |
| Q7=A — épinglage exclu | FR-008, §Hors périmètre, US5 #1 | aucune ; `observationIds` vides, payload 007 inchangé |
| Q8=B — écran d'ajout pur | FR-014, §Décisions, plan §B/§D, US2 #3 | aucune ; la sélection locale est vierge et l'exclusion est serveur (M-2 pour le transport du résultat) |
| t6=A — `savedStateHandle` | plan §B, §Risques | aucune sur le choix ; le câblage (clé, écriture, lecture, consommation) n'est pas encore spécifié (M-2) |

### 4. Cohérence inter-dépôts (mobile ↔ contrat api)

| Point | Mobile (source) | API (miroir) | Verdict |
|---|---|---|---|
| Opération | `TaxaApi.searchTaxons(q, page, size, excludeTaxonIds)` | `GET /api/v1/taxons/search`, `operationId=searchTaxons` | cohérent |
| Terme | seuil 2, debounce 300 ms | `q` ≥ 2, 400 sinon | cohérent |
| Page | `PAGE_SIZE=5`, `hasMore`, load-more | `PageQuery` 1..100, `totalElements`/`totalPages` | cohérent (A-3 api sur le nom du type de page) |
| Exclusion | ids du brouillon à chaque page | `excludeTaxonIds` exclu avant `LIMIT`/`COUNT` | cohérent ; borne 9 en pratique / 10 au contrat (A-5 api) |
| Médias | `MediaUi` (à définir), ≤ 3, attribution | `MediaDtoOut`, ≤ 3 du cache, aucun GBIF | cohérent ; mapping à nommer (M-1) |
| Noms | vernaculaire (repli scientifique) + scientifique italique | `vernacularName?`, `scientificName`, `scientificNameFull` | cohérent ; le champ italique (canonique vs complet) reste à trancher (M-3) |
| Plafond | `MAX_SPECIES = 10`, entrée bloquée, `remainingSlots` | `MAX_SPECIES = 10`, 400 | cohérent |
| Création | payload 007, ordre de sélection, `observationIds` vides | `POST /quizzes` inchangé sauf plafond | cohérent |
| SDK | catalogue 0.7.0, `includeBuild`, pas de release | régénération 0.7.0, `includeBuild` | cohérent |

### 5. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| `specs/007-creer-quiz/` : le placeholder « Ajouter une espèce » est résolu ; `ShowComingSoon` n'est plus émis de ce chemin | spec §Flow-back, plan §B | **non appliqué** — vérifié : `CreateQuizEvent.ShowComingSoon` existe encore (`CreateQuizState.kt`) et est émis par `CreateQuizViewModel` l. 35 |
| `specs/007-creer-quiz/` : `OnSpeciesChanged` remplacé par `OnSpeciesAdded`/`OnSpeciesRemoved` | plan §C, §Risques | **non appliqué** ; **3 sites** vérifiés (`CreateQuizState.kt` l. 28, `CreateQuizViewModel.kt` l. 33, `CreateQuizViewModelTest.kt` l. 60/82) |
| `specs/007-creer-quiz/` : validation appareil de la publication (point ouvert) levée par US5 | spec §Flow-back, US5 | **non appliqué** ; la preuve reste une validation appareil (gate 6) |
| i18n : réutilisation de `detail_species_count`, nouvelles clés préfixées | spec §Flow-back, plan §H | **non appliqué** ; le pluriel existe dans les 3 dossiers (vérifié) |
| `specs/007-creer-quiz/` (api) : note croisée du plafond 10 | plan §Couverture (référence) | **non appliqué** — volet api, consigné dans la checklist api (§5) |
| Descriptions Linear PLANT-35/PLANT-63 | spec §Améliorations proposées | **signalé, non appliqué** (par décision) |

### 6. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Chaîne Spec Kit (`specify → clarify → plan → checklist → tasks → analyze → implement`) | Statut spec/plan ; checklist avant `tasks.md` (non créé) | **respecté** |
| Appels API via le SDK généré + couche data, pas de route/DTO ad hoc | FR-012, plan §A | **respecté** |
| `includeBuild` = dev local ; validation finale sur la version publiée | plan §Constitution Check (réserve assumée), FR-012 | **respecté** (réserve écrite : app non déployée, aucune release) |
| Room = cache/local store, pas de moteur de sync | FR-011, plan §Technical Context/§A | **respecté** (aucune lecture/écriture, aucune table, `TaxonMetadataResolver` non injecté) |
| Migration Room additive : aucune | FR-011 | **respecté** |
| i18n synchronisée `values`, `values-en`, `values-fr` | FR-010, plan §H | **respecté** (96 chaînes par dossier, vérifié) ; clés à figer (M-6) |
| États d'écran (invitation, chargement, vide, erreur + retry, plafond, retour) | FR-009, plan §D/§F | **respecté** ; session expirée à nommer (M-16) |
| Référence Figma `0:1` avec node IDs précis ; écarts assumés | §Maquette (`469:6166`, `52:4099`, `109:4462`), §Écarts | **respecté** |
| Attribution obligatoire sur chaque photo | FR-003, plan §E (`ImageAttribution`) | **respecté** |
| Périmètre MVP (privé par défaut, Amis hors MVP, pas d'épinglage) | Q7, 007 D3 | **respecté** |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` + `assembleDebug` | plan §Gates | **respecté** |
| Aucun secret ni configuration locale dans `specs/` | spec/plan | **respecté** |
| Aucun code, commit, branche en phase checklist | cette checklist | **respecté** |

### 7. Couverture des tests et validations — points non couverts

- [x] Data : `SpeciesSearchRepositoryTest` (`MockEngine`) — chemin, `q`, `size=5`, `excludeTaxonIds`, mapping page/`hasMore`, 400/401/réseau/serveur, médias ≤ 3, repli vernaculaire
- [x] ViewModel sélection : seuil, debounce, token, pagination 5, exclusion à chaque page, erreur de page suivante, toggle, plafond, sélections conservées, `OnConfirm`/`OnCancel`
- [x] ViewModel formulaire : `OnSpeciesAdded` (ordre, dédoublonnage), `OnSpeciesRemoved`, `canSubmit` à 3/4/10, `OnAddSpeciesClick` bloqué à 10
- [x] Validation appareil : parcours complet (ajouter ×2, exclusion visible, plafond 10, suppression, publication) — gate 6, après l'api
- [ ] **Aucune infra de test Compose dans le dépôt** (vérifié : ni `createComposeRule` ni `runComposeUiTest`) : FR-001/FR-003/FR-004/FR-006 (rendu, navigation, TalkBack, galerie) reposent sur la validation appareil et la revue du diff. À écrire ainsi en `tasks` (M-14)
- [ ] **Survie du résultat via `savedStateHandle`** (mort de processus entre les deux écrans) : non testable en `commonTest` ; le test ViewModel idempotent couvre la double émission, pas la restauration. Câblage à spécifier (M-2)
- [ ] **Parité i18n** : preuve par diff/lecture des 3 dossiers et script de synchro, aucun test automatisé de rendu — assumé
- [ ] **Exclusion serveur** : aucune preuve mobile possible (régression de l'API) ; preuve = api FR-001/FR-004 + test du repository qui transmet les ids
- [ ] **Encodage du paramètre liste** (`excludeTaxonIds`) : le SDK généré peut émettre la forme répétée ou virgulée ; asserter l'ensemble décodé, pas la forme brute (M-7)
- [ ] **Publication de bout en bout** : jamais exercée sur appareil avant la fin de la tranche api (gate 6) — assumé
- [ ] **Plafond 10 côté serveur** : le 400 est mappé en `QuizCreateError.Validation` (message générique) ; l'utilisateur ne voit pas « 10 maximum », le blocage local l'en empêche — assumé (M-9)

### 8. Divergences constatées

- **M-1 — Moyenne (modèle manquant) — `MediaUi` n'existe pas et le mapping des médias n'est pas spécifié.** Plan §A introduit `SpeciesCandidate(..., media: List<MediaUi>)` sans définir `MediaUi`. Le dépôt n'a **aucun** modèle multi-photos générique : `QuizSpecies` porte une seule image (`imageUrl`, `attributionText`, `licenseType`), `QuizDetailSpecies` porte `List<SpeciesObservation>` (≤ 3) avec les mêmes champs — et `ImageAttribution(attributionText, licenseType)` n'a besoin que de deux d'entre eux. **Action** : nommer `MediaUi(url, attributionText, licenseType)` (les champs `type`, `title`, `allowsReuse` du DTO ne sont pas affichés), et dire si le mapping réutilise `QuizDetailMappers` ou est propre à la feature. Sans cela, l'implémentation inventera un modèle au hasard.
- **M-2 — Moyenne (câblage non spécifié) — le transport `savedStateHandle` n'a aucun point d'accroche dans les signatures actuelles.** `CreateQuizScreenRoot(contentPadding, onBack, onCreated, viewModel)` n'expose ni entrée de navigation ni `SavedStateHandle`, et **aucun** `savedStateHandle` n'existe aujourd'hui dans le dépôt (vérifié). Le plan dit « l'écran d'ajout dépose la sélection dans le `savedStateHandle` de l'entrée précédente puis `popBackStack()` ; `CreateQuizScreenRoot` observe la clé », sans dire qui fournit l'entrée. **Action** : spécifier le contrat (p. ex. `composable<CreateQuizRoute> { entry -> CreateQuizScreenRoot(savedState = entry.savedStateHandle, …) }`, l'écran d'ajout écrivant `navController.previousBackStackEntry!!.savedStateHandle[key] = json`), le type sérialisé (`String` JSON, Bundle-safe), la consommation puis la suppression de la clé, et l'idempotence.
- **M-3 — Moyenne (champ affiché non tranché) — nom scientifique canonique ou complet ?** La maquette `109:4462` affiche « Papaver dubium. L » (avec l'auteur), alors que le plan mappe `SpeciesCandidate.scientificName` (le **canonique**, sans auteur). L'API sert les deux (`scientificName`, `scientificNameFull`), et le miroir mobile ne consomme que le canonique. **Action** : trancher en `tasks` (recommandation : `scientificNameFull` pour la carte, conforme à la maquette) et, si c'est le cas, ajouter le champ à `SpeciesCandidate` et au mapping du repository ; sinon corriger l'écart maquette en le déclarant.
- **M-4 — Moyenne (galerie) — la disposition avec moins de 3 photos n'est pas spécifiée.** Plan §E dit « galerie de ≤ 3 images (hauteur 223, coins 12, `ContentScale.Crop`) avec `ImageAttribution` sur chaque photo ; 0 photo ⇒ placeholder ». La maquette montre 3 conteneurs de largeur égale. Il manque : la largeur d'une carte à 1 ou 2 photos (pleine largeur ou cellules de 1/3 vides), le placeholder pour 0 photo (une zone pleine largeur ?), et le cas chargement (`PendingImages`). À nommer en `tasks`, sinon le rendu divergera d'un appareil à l'autre.
- **M-5 — Moyenne (défense vs comportement) — `OnSpeciesAdded` tronque silencieusement à `MAX_SPECIES`.** Plan §C prévoit « dédoublonne … et tronque à `MAX_SPECIES` », et le plan §Tests asserte la troncature. Or l'UI borne déjà la sélection (`remainingSlots`, entrée désactivée à 10) : la troncature devrait être **inatteignable**. La tester comme comportement normal légitime une perte silencieuse de sélections si une garde d'UI régresse. **Action** : garder la troncature comme défense (log), asserter d'abord que l'entrée est bloquée et que la sélection ne peut pas dépasser `remainingSlots`.
- **M-6 — Faible (i18n) — la liste de clés est « indicative » et contient une notation invalide.** Plan §H liste `select_card_selected/unselected` (barre oblique, impossible dans un nom de ressource Android) et d'autres clés à confirmer. **Action** : figer les noms exacts (2 clés distinctes), vérifier les **3 dossiers** (96 chaînes aujourd'hui, vérifié), et noter que `create_species_max_reached`/`create_species_remove` utilisent le préfixe `create_` (cohérent avec la réutilisation de `detail_species_count` décidée en 007 M-4).
- **M-7 — Faible (hypothèse de test) — « `excludeTaxonIds` répétés » dépend du SDK généré.** Plan §Tests attend une requête avec les ids « répétés ». Selon la configuration OpenAPI/générateur (`sdk/openapitools.json`), un tableau en query peut sortir en forme répétée ou virgulée ; Spring accepte les deux, mais l'assertion brute échouerait pour une raison d'encodage. **Action** : asserter l'ensemble décodé (`request.url.parameters.getAll("excludeTaxonIds")` normalisé) et vérifier la forme générée une fois le SDK régénéré.
- **M-8 — Faible (nommage) — `SpeciesSelectRoute` coexiste avec `SpeciesRoute` (onglet « Espèces »).** `TopLevelDestination.kt` déclare déjà `SpeciesRoute` (placeholder du bottom bar) ; `AppNavigationBar` code en dur la sélection d'Explorer pour `FavoritesRoute`/`CreateQuizRoute`. Ajouter `SpeciesSelectRoute` à cette condition est correct mais fragile en lecture. **Action** : nommer la modification avec précision (route + condition) et ajouter un commentaire, pour éviter de confondre l'onglet et l'écran poussé.
- **M-9 — Faible (plafond miroir) — `MAX_SPECIES = 10` doit porter le même KDoc de miroir que `MIN_SPECIES`.** `MIN_SPECIES` documente déjà « Mirrors `MIN_SPECIES` of the API … both values must change together » (`quiz-create/domain/QuizCreateRepository.kt` l. 5-11). Le plan ajoute `MAX_SPECIES` au même fichier sans reprendre cette règle. **Action** : KDoc miroir explicite (et renvoi à la checklist api A-7, où la constante serveur d'exclusion est une secondaire du même plafond).
- **M-10 — Faible (constantes dupliquées) — debounce, seuil et page size.** Plan §D re-déclare `DEBOUNCE_MILLIS`, `MIN_TERM_LENGTH` et `PAGE_SIZE`, alors que `SearchState` porte déjà `MIN_TERM_LENGTH = 2` (l. 69) et `DEBOUNCE_MILLIS = 300L` (l. 75), et `QuizRepository.DEFAULT_PAGE_SIZE = 20` (l. 26). La duplication est acceptable (features distinctes, `PAGE_SIZE=5` est une décision produit) mais doit être écrite : soit des constantes locales documentées comme miroir du motif EXP-02A, soit une promotion en `core`. Ne pas laisser croire que 5 est le défaut global.
- **M-11 — Info (emplacement des briques) — `ImageAttribution` et `vernacularLineText` vivent dans `features/explore/.../components`.** `vernacularLineText` est dans `SpeciesCard.kt` l. 126, `ImageAttribution` dans `ImageAttribution.kt` ; la nouvelle feature les importera depuis `explore`. Il existe un précédent (`quiz-detail` importe les deux), donc ce n'est pas une entorse — mais le plan ne réserve l'option `core/ui` qu'à `SpecieCard`. À dire explicitement en `tasks`.
- **M-12 — Info (impact 007) — le remplacement de `OnSpeciesChanged` touche 3 sites et 4 assertions de test.** Vérifié : `CreateQuizState.kt` l. 28, `CreateQuizViewModel.kt` l. 33, `CreateQuizViewModelTest.kt` l. 60/82 (14 tests dans le fichier). Le plan dit « tests 007 adaptés » ; `tasks` doit lister ce fichier et le passage de `taxonIds` à `species` (propriété dérivée) pour ne rien oublier.
- **M-13 — Info (forme) — numérotation des FR et « 6bis ».** L'ordre est FR-001..005, 013..015, 006..012 : aucun numéro manquant (contrairement à 007 M-1), donc **pas de renumérotation** ; la section « Décisions techniques » insère « 6bis ». Correction de forme seulement, sans incidence.
- **M-14 — Info (preuves) — le plan §Tests ne dit pas quelles FR sont seulement prouvées sur appareil.** L'absence d'infra Compose est vérifiée ; `tasks` doit marquer FR-001, FR-003 (rendu), FR-004 et FR-006 comme validations appareil, et garder les tests d'état là où ils existent.
- **M-15 — Info (périmètre) — `ObservationsApi.getTaxonImages` doit rester inutilisé.** Il est publié dans le SDK mais jamais appelé ; la carte ne doit pas compléter les photos manquantes par un appel ad hoc (Q2/Q3, FR-011). À rappeler dans la tâche de la Specie Card.
- **M-16 — Faible (état manquant) — la session expirée (401) en cours de recherche n'est pas listée.** Plan §D/§F nomme réseau/timeout, serveur, vide, plafond ; `QuizCreateError` distingue déjà `Auth`. Un jeton expiré pendant la recherche doit produire un message de session, pas l'état « aucune espèce trouvée ». **Action** : nommer l'état et son message dans FR-009/plan §D.

### 9. Ce qui a été lu pour vérifier

- `mobile/specs/008-creer-quiz-selection-especes/spec.md` (167 l.) et `plan.md` (145 l.), intégralement.
- `api/specs/008-creer-quiz-selection-especes/spec.md` (146 l.) et `plan.md` (205 l.), intégralement (miroir : contrat, plafond, médias, exclusion, `TaxonApi` non étendue).
- Convention de forme : `mobile/specs/007-creer-quiz/checklists/requirements.md` (intégralement).
- Constitutions : `mobile/.specify/memory/constitution.md` (§SDK/dépendances, §Cache et persistance, §Ressources et i18n, §États d'écran, §Tests et gates, §Figma, §Attribution), `mobile/AGENTS.md`.
- Code recoupé en lecture seule, `mobile` `main@474f535` :
  - `features/quiz-create/presentation/{CreateQuizState,CreateQuizViewModel,CreateQuizScreen}.kt` (`taxonIds`, `hasEnoughSpecies`, `canSubmit`, `OnSpeciesChanged` l. 28/33, `ShowComingSoon` l. 35, `SpeciesSection(count, onAddSpecies)` l. 226-248, `CreateQuizScreenRoot` l. 96-118) ;
  - `features/quiz-create/domain/QuizCreateRepository.kt` (`MIN_SPECIES = 4` l. 11 + KDoc miroir, `QuizCreateError`) ;
  - `features/quiz-create/data/DefaultQuizCreateRepository.kt` (SDK via `ApiClient`, mapping des statuts) ;
  - `app/shell/{AppShell,AppNavigationBar,TopLevelDestination}.kt` (routes `ExploreRoute`…`ProfileRoute`, `CreateQuizRoute`, `SpeciesRoute`, condition Explore/Favorites/CreateQuiz l. 41-46, `navigateToTab`) ;
  - `features/search/presentation/search/{SearchViewModel,SearchState}.kt` (`MIN_TERM_LENGTH = 2` l. 69, `DEBOUNCE_MILLIS = 300L` l. 75, token d'obsolescence, load-more) ;
  - `features/explore/domain/{Quiz,QuizRepository}.kt` (`displayName`, image unique, `DEFAULT_PAGE_SIZE = 20` l. 26) et `features/quiz-detail/domain/QuizDetail.kt` (`QuizDetailSpecies.observations` ≤ 3, `SpeciesObservation`) ;
  - `features/explore/presentation/feed/components/{SpeciesCard,ImageAttribution}.kt` (`vernacularLineText` l. 126, signature `ImageAttribution(attributionText, licenseType)`), `core/ui/components/SectionTitle.kt` ;
  - `gradle/libs.versions.toml` l. 20 (`plantaludum-apiSdk = "0.6.0"`), `settings.gradle.kts` l. 41 (`includeBuild("../api/sdk")`) ;
  - `composeResources/values{,-en,-fr}/strings.xml` (96 `<string>` par dossier, pluriel `detail_species_count` l. 81-84, clés `create_*` l. 92-111, `detail_coming_soon` l. 85) ;
  - `commonTest` : `CreateQuizViewModelTest.kt` (14 tests, `OnSpeciesChanged` l. 60/82), `QuizCreateRepositoryTest.kt` (`MockEngine` + `ApiClient` + SDK), `SearchViewModelTest.kt`, `SearchRemoteDataSourceTest.kt` ; absence de `createComposeRule`/`runComposeUiTest`.
- État git : `mobile` sur `main@474f535`, seul non tracké `specs/008-creer-quiz-selection-especes/` — conforme à l'état des lieux.

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ miroir API ↔ code (lecture seule). **Aucun fichier hors `checklists/` écrit** ; aucun code, aucune branche, aucun commit.
- **Aucune divergence bloquante** : les 15 FR sont couvertes et les décisions Q1..Q8/t6 sont reflétées. Les trois constats à traiter avant d'écrire l'écran sont M-1 (modèle média), M-2 (câblage `savedStateHandle`) et M-3 (nom scientifique affiché) ; les autres sont des précisions de test, de i18n ou de forme.
- Le découpage est cohérent avec l'API : le contrat est épinglé (search, exclusion, médias), le plafond est le même des deux côtés, et le seul écart de nommage (enveloppe de page) n'affecte pas la couche mobile (`SpeciesPage`).
- La preuve du parcours complet reste une **validation appareil** (gate 6, après l'api) : aucune infra Compose, et l'exclusion serveur ne peut être prouvée que côté api.
