# Specification Quality Checklist: EXP-02C — Rechercher un quiz par auteur & afficher l'auteur / le badge « Officiel » sur les cartes (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-07
**Updated**: 2026-12-07 (phase `speckit-checklist`, Spec Kit light — **vérification seule** : aucun fichier de `spec.md`/`plan.md` modifié, aucun code, aucune branche, aucun commit)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md)
**Statut**: **Approved** (décisions gate 1 du 2026-12-06, Q1..Q6) ; `plan.md` écrit en phase `speckit-plan` ; **gate 2 approuvée le 2026-12-07** (amendements intégrés). Checklist = couverture exigence → scénario → test/validation. **M-1 et M-2 ont été corrigés le 2026-12-07 par l'agent Plan** ; **M-3 (flow-backs amont) reste un point de clôture de fin de tranche** (voir §7).

## Content Quality

- [x] Focus sur le comportement observable de la carte partagée et sur le contrat consommé (SDK, domaine, cache, i18n)
- [x] Toutes les sections obligatoires complétées (Contexte, Décisions, État des lieux, User Scenarios, Edge Cases, FR, Key Entities, SC, Assumptions, Clarifications, Out of Scope, Traçabilité)
- [x] Décisions Q1/Q4/Q5=B/Q6=A intégrées ; Q5=B — qui **inverse la recommandation A du draft** (« Plantaludum ») — est signalée comme telle, ainsi que la supersession de FR-016 d'EXP-02B
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; le design du badge (absent de Figma) est tranché à la gate 2 (M3 : icône `BadgeCheck` seule)
- [x] Exigences testables ; les preuves purement visuelles (ellipse, contraste, TalkBack) sont portées par des scénarios de validation sur appareil (V1..V9), ce qui est assumé pour une tranche UI
- [x] Périmètre borné (Out of Scope : segment Personnes, badge « Communautaire », popularité, synchro offline, détail/favoris)

## Requirement Completeness

- [x] **Critère PLANT-50.1 (recherche par nom d'auteur)** couvert : US1 #1..#5, FR-001 — aucune UI nouvelle, sémantique serveur
- [x] **Critère PLANT-50.2 / PLANT-51 (auteur sur la carte)** couvert : US2 #1..#5, FR-002/FR-006, Key Entity `authorName` + ligne auteur
- [x] **Q5=B (badge « Officiel » sans nom)** couvert : US3 #1..#7, FR-003, Key Entity `isOfficial` + badge
- [x] **Q4=A (SDK 0.4.0, `includeAuthor=true`, domaine/cache)** couvert : US4 #1..#3, FR-004/FR-005
- [x] **Q6=A (nom brut + `circle-user-round`)** couvert : US2 #1/#3/#4, FR-002/FR-006
- [x] **Invariance résiduelle (hors ligne auteur/badge)** couverte : US3 #7, FR-008, plan §F (preuve par diff + V1)
- [x] Success criteria mesurables (SC-001..SC-006)
- [x] Scénarios d'acceptation définis (US1 5, US2 5, US3 7, US4 4)
- [x] Edge cases identifiés (cache antérieur, renommage serveur, nom long, anonyme, quiz système, client tiers sans `includeAuthor`, hors ligne filtré)
- [x] Dependencies/assumptions identifiées (SDK 0.4.0 publié, seeds API enrichis, badge hors maquette, 14 dp, icône Lucide du jeu existant)

## Feature Readiness

- [x] Chaque FR a un scénario **et** un test planifié ou une validation sur appareil nommée — matrice §1
- [x] Les scénarios couvrent les flux principaux (recherche inchangée, carte communautaire, carte officielle, transport SDK/domaine/cache)
- [x] Les gates mobiles sont normées (FR-009, plan §Gates)
- [x] Les invariants de constitution sont respectés (matrice §5) ; la formulation d'`includeBuild` de FR-004 (**M-1**) a été alignée sur M1-b le 2026-12-07 par l'agent Plan
- [x] Les flow-backs sont consignés **côté mobile** (002 élargie, 003 FR-016 supersédée pour la ligne **et** le badge, 001, Figma) — exécution restant planifiée en fin de tranche (§4, M-3)

## Phase checklist — vérification des exigences (2026-12-07)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §F) |
| `testable` | scénario présent, preuve **manuelle** (V-scénario) ou partielle (diff, test de logique pure sans rendu) |
| `traceable` | exigence de livraison/documentation suivie par une gate ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 | Q1=A | US1 #1..#5 | Aucun code de flux ; non-régression `SearchViewModelTest`, `SearchViewModelFilterTest`, `QuizSearchRemoteDataSourceTest` (assertions inchangées) ; V2, V3 | **covered** |
| FR-002 | Q6=A | US2 #1..#5 | `QuizCardTrailingTest` (nom présent/absent, blanc ⇒ null) ; V1 (rendu), V4 (sans nom), V5 (ellipse), V7 (thème) | **covered** (rendu prouvé par V1/V4/V5/V7) — M-2 corrigé (ligne réservée à `USER_REGISTERED`, garanti par le contrat API) |
| FR-003 | Q5=B | US3 #1..#7 | `QuizCardTrailingTest` (`Official` prime, exclusion mutuelle) ; `QuizMapperTest` (`EDITORIAL ⇒ isOfficial`, autres ⇒ false) ; `QuizEnumToleranceTest` ; V1, V7 (icône seule, contraste ≥ 3:1, validation visuelle), V8 (annonce « Officiel ») | **covered** (rendu par V7) — M3 acté : `BadgeCheck` seule, disponibilité vérifiée |
| FR-004 | Q4=A | US4 #1, #2 | `FeedRemoteDataSourceTest` / `QuizSearchRemoteDataSourceTest` (`includeAuthor=true`) ; `QuizMapperTest` (`authorName` transporté, null reste null) | **covered** — M-1 corrigé (validation finale au tag `sdk-v0.4.0` via l'`includeBuild`, M1-b) |
| FR-005 | Q4=A | US4 #3 ; SC-003 | `RoomMigration2To3Test` (DDL v2 → `MIGRATION_2_3`, colonnes/`notnull`/défaut, survie de la ligne) ; `3.json` revu ; `QuizCacheTest` (aller-retour, entrée antérieure) ; V6 | **covered** |
| FR-006 | Q6=A | US2 #3 | Sémantique `clearAndSetSemantics` + `feed_cd_author` normée au plan §C ; V8 (annonce unique) | **testable** (pas de test Compose automatisé) |
| FR-007 | Q4=A, Q6=A | US2 #3, US3 #5 | Plan §C (icône auteur décorative, icône « Officiel » annoncée et non interactive, ordre de lecture) ; V8 | **testable** |
| FR-008 | Invariance EXP-01/02B | US3 #7, US2 #2 | Preuve par **diff de tranche** (`QuizCard` modifié uniquement sur la rangée de métadonnées) ; V1 | **testable** |
| FR-009 | Gates | US4 #4 | `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test`, `:androidApp:assembleDebug` | **traceable** (gate de livraison) |

**Success criteria** : SC-001 `covered` (FR-001 + tests existants + V2) ; SC-002 `testable` (logique pure testée ; 100 % des cartes prouvées par V1/V4/V7) ; SC-003 `covered` (`RoomMigration2To3Test` + V6) ; SC-004 `covered` (non-régression sans modification d'assertion) ; SC-005 `traceable` (publication SDK + parité des 3 dossiers — réserve M-1 levée le 2026-12-07 par l'agent Plan) ; SC-006 `testable` (validation appareil V1..V9).

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-50 | « rechercher en écrivant le nom d'un auteur » | US1, FR-001 (sémantique serveur, boîte unique) | couvert |
| PLANT-50 | « voir l'auteur du quiz sur la carte si le quiz n'est pas un quiz système » | US2, FR-002 ; les quiz système ne sont jamais listés (edge case) | couvert |
| PLANT-51 | « voir le nom de l'auteur apparaître sur la carte du quiz » | US2 #1..#5, FR-002, `QuizCardTrailingTest`, V1/V4/V5 | couvert |
| PLANT-50 / PLANT-52 | paramètre d'informations d'auteur (volet consommation) | US4 #1, FR-004 (SDK 0.4.0, `includeAuthor=true`) | couvert (volet API : EXP-02C api) |

### 3. Décisions gate 1 — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| Q1=A — boîte unique, FTS titre OU auteur | §Contexte, Q1, US1, FR-001, plan §E | aucune |
| Q2=B / Q3=A (API) | Q2/Q3, §Clarifications, Assumptions (« l'app affiche ce que l'API renvoie ») | aucune ; l'app ne compense pas les renommages dans le cache (assumé, M7) |
| Q4=A — `includeAuthor` + `authorName` + SDK 0.4.0 | Q4, US4, FR-004/FR-005, plan §A/§B | **M-1 corrigé le 2026-12-07 par l'agent Plan** : FR-004 est alignée sur §État des lieux et plan §Validation (validation finale au tag `sdk-v0.4.0` via l'`includeBuild` existant, M1-b d'EXP-02B) |
| Q5=B — badge « Officiel » sans nom | §Contexte (flow-back assumé), Q5, US3, FR-003, plan §C | aucune ; supersession de FR-016 limitée à la ligne auteur **et** au badge (FR-008) |
| Q6=A — nom brut + `circle-user-round` | Q6, US2, FR-002/FR-006, plan §C/§D | aucune (14 dp tranché, M5) |

### 4. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| 003 FR-016 supersédée pour la ligne auteur **et** le badge | spec §Contexte (encadré), FR-008, §Traçabilité, plan §Flow-back | **non encore appliqué** : `003-filtrer-trier-quiz/spec.md` porte toujours FR-016 (l. 142), US4 #8 (l. 108) et « aucun nom d'auteur » (l. 194) — et sa checklist cite FR-016 comme couverte (**M-3**) |
| 002 recherche « titre seul » élargie | spec §Traçabilité, plan §Flow-back | **non encore appliqué** : `002-rechercher-quiz/spec.md` porte Q1=B « titre seul » (**M-3**) |
| 001 carte enrichie + cache v3 | spec §Traçabilité, plan §Flow-back | **non encore appliqué** (**M-3**) |
| Figma : icône « Officiel » (`badge-check`) à ajouter à `97:3036` | spec §Traçabilité (badge absent de la maquette), plan §C/§Flow-back | à faire après validation visuelle (M3) |

### 5. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Appels API via le SDK généré + couche data ; pas de route ad hoc | FR-004, plan §A | **respecté** |
| SDK **publié** avant la validation finale ; `includeBuild` = dev local | FR-004/SC-005, plan §Validation/M10 ; constitution mobile l. 34 | **respecté** (validation sur le tag `sdk-v0.4.0` via l'`includeBuild`, M1-b ; **M-1 corrigé le 2026-12-07 par l'agent Plan**) |
| i18n dans `values`, `values-en`, `values-fr` | FR-003/FR-006, SC-005, plan §D (`feed_cd_author`, `feed_quiz_official`) | **respecté** |
| Room = cache de consultation, pas de synchro offline | FR-005, plan §B/M7 ; aucun conflit/merge introduit | **respecté** |
| Migration Room **additive** | FR-005, US4 #3, plan §B (`MIGRATION_2_3`, colonnes nullable/défaut, `3.json`) | **respecté** (vérifié : la vérification Room du défaut ne s'applique que si l'entité déclare `defaultValue` — Room 2.8.4 `TableInfo.equalsCommon`, b/136019383 — donc `DEFAULT 0` sans annotation ne casse pas) |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` + `assembleDebug` | FR-009, plan §Gates | **respecté** |
| Référence Figma `0:1`, variantes précises | §État des lieux, §Traçabilité, plan §C | **respecté**, avec l'écart assumé du badge hors maquette |
| Aucun écran/contrôle interactif nouveau ; la carte reste sans action | FR-007, US3 #5, plan §C | **respecté** |
| `mobile/shared/build.gradle.kts` (fichier utilisateur) non touché | plan §Non touché / §Constitution | **respecté** |

### 6. Couverture des tests et validations — points non couverts

- [x] Mappeur réseau : `authorName` (dont blanc), `isOfficial` (EDITORIAL / USER_REGISTERED / SYSTEM_GENERATED / UNKNOWN_DEFAULT_OPEN_API) — plan §F
- [x] Logique d'affichage pure : `Official` prime, `Author` seulement si non officiel et nom non vide, `None` sinon — plan §F
- [x] Data sources : `includeAuthor=true` (feed + search), assertions existantes inchangées — plan §F
- [x] Cache : aller-retour des 2 champs, entrée antérieure (défauts), migration 2 → 3 — plan §B/§F
- [x] Non-régression Explorer/Rechercher sans modification d'assertion — plan §F
- [x] Validation appareil : V1..V9 (carte, recherche, badge, cache, ellipse, thèmes, TalkBack, filtres) — plan §Validation
- [ ] **Aucun test automatisé** de rendu/sémantique Compose (FR-006/FR-007, contraste FR-003, ellipse FR-002) : preuves uniquement V7/V8/V5. Assumé (pas d'infra UI test dans le dépôt), mais c'est la seule preuve de ces FR.
- [x] **M-1** : gate « SDK publié » — spec et plan réalignés sur M1-b (validation au tag `sdk-v0.4.0` via l'`includeBuild` existant) — **corrigé le 2026-12-07 par l'agent Plan**

### 7. Défauts constatés — état après corrections du 2026-12-07

- **M-1 — Moyenne — contradiction interne sur `includeBuild` et la validation finale du SDK.** `spec.md` §FR-004 : « version publiée, **jamais `includeBuild` pour la validation finale** » ; le même `spec.md` §État des lieux (l. 37) dit « validation finale = build depuis `api/sdk` au tag **via l'`includeBuild` existant** (décision M1-b d'EXP-02B) », et `plan.md` §Constraints (l. 15) / §Validation (l. 138) / §Ordre (l. 162) confirment le tag consommé via `includeBuild`. Deux lectures inconciliables de « publié ». Lieu : `spec.md` FR-004 (l. 115) vs l. 37 ; `plan.md` l. 15, 138, 162, 188 (M10). Action suggérée (lead) : aligner FR-004 sur M1-b (« tag `sdk-v0.4.0` publié, consommé via l'`includeBuild` existant ; l'`includeBuild` seul, sans tag, ne vaut pas validation ») **ou** rouvrir M1-b (dette dépôt Maven, hors périmètre EXP-02B). → **Corrigé le 2026-12-07 par l'agent Plan** (FR-004 alignée sur M1-b).
- **M-2 — Faible — FR-002 et US3 #4 divergent sur un type inconnu porteur d'un nom.** US3 #4 : type `UNKNOWN_DEFAULT_OPEN_API` ou `SYSTEM_GENERATED` ⇒ « ni badge ni ligne auteur supplémentaire » ; FR-002 affiche la ligne pour « tout quiz **non officiel** dont `authorName != null` ». Comme `isOfficial` ne couvre que `EDITORIAL`, un type inconnu avec un `authorName` (aujourd'hui impossible : l'API ne renvoie un nom que pour `USER_REGISTERED`) afficherait une ligne. Faire dire à FR-002 « quiz communautaire (`USER_REGISTERED`) » lèverait l'ambiguïté. Lieu : `spec.md` l. 113 vs l. 82. → **Corrigé le 2026-12-07 par l'agent Plan** (FR-002 restreinte aux quiz communautaires `USER_REGISTERED`).
- **M-3 — Faible (process) — flow-backs amont non appliqués.** 003 (FR-016, US4 #8, Clarifications/Assumptions), 002 (Q1=B « titre seul ») et 001 sont encore dans leur état antérieur ; l'exécution est planifiée en fin de tranche (plan §Flow-back) et la checklist 003 cite FR-016 comme couverte. Tant que ce n'est pas fait, les specs se contredisent en lecture croisée (une recherche « 003 » seule interdit la ligne auteur). **Ce n'est pas un défaut du plan** (étape tracée) : **toujours ouvert, point de clôture de fin de tranche** (inchangé au 2026-12-07).
- **Info — preuves visuelles uniques.** FR-002 (ellipse/priorité du compteur), FR-003 (contraste non textuel ≥ 3:1) et FR-006/FR-007 (sémantique) ne sont prouvées que par V5/V7/V8 ; le plan le dit (M3, M8, M9). Aucune action requise, mention pour la revue.

### 8. Ce qui a été lu pour vérifier

- `mobile/specs/004-rechercher-quiz-par-auteur/spec.md` (176 l.) et `plan.md` (192 l.), intégralement.
- `api/specs/EXP-02C-rechercher-quiz-par-auteur/spec.md` (234 l.) et `plan.md` (324 l.), intégralement (contrat `authorName`/`includeAuthor`, Q5=B, seeders, SDK 0.4.0).
- Specs amont citées : `mobile/specs/003-filtrer-trier-quiz/spec.md` (FR-016 l. 142, US4 #8 l. 108, l. 194/238), `mobile/specs/002-rechercher-quiz/spec.md` (Q1=B, FR-007), `api/specs/EXP-02A-rechercher-quiz/spec.md` (Q1=B).
- Checklists de convention : `mobile/specs/003-filtrer-trier-quiz/checklists/requirements.md`, `api/specs/EXP-02B-filtrer-trier-quiz/checklists/requirements.md`.
- Constitutions : `mobile/.specify/memory/constitution.md` (l. 25-57), `api/.specify/memory/constitution.md` (SDK/contrat, l. 40-43).
- Issues Linear **PLANT-51** (critère) et **PLANT-50** (critères 1-3, miroir).
- Code recoupé en lecture seule : `QuizCard.kt` (rangée `Leaf` + `feed_quiz_species_count`), `Quiz.kt` / `QuizMapper.kt` (`toQuiz` ignore `type`/`author`), `QuizCacheMapper.kt`, `QuizEntity.kt`, `PlantaludumDatabase.kt` (`version = 2`), `DatabaseMigrations.kt` (`MIGRATION_1_2`, motif additif), schéma Room `2.json` (colonnes `isFavorite`/`createdAt`), data sources `PlantaludumQuizRemoteDataSource` / `QuizSearchRemoteDataSource` (`includeTaxon`, `includeTaxonPreview`), `gradle/libs.versions.toml` (`plantaludum-apiSdk = "0.3.0"`), `api/sdk/build.gradle.kts` (`0.4.0`), `QuizDtoOut` du SDK (`type`, `UNKNOWN_DEFAULT_OPEN_API`, pas encore d'`authorName`), sources Room 2.8.4 (`TableInfo.equalsCommon`, b/136019383).

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ spec/plan API ↔ specs amont ↔ issues Linear ↔ constitution ↔ code (lecture seule). Aucun fichier hors `checklists/` écrit ; aucun commit, aucune branche.
- Les preuves de rendu (V5/V7/V8) et de migration sur appareil (V6) restent à exécuter en phase implement ; les scénarios sont prêts dans `plan.md` §Validation.
- Points soumis à la gate 2, plan approuvé le 2026-12-07 (consignés au plan, non des défauts) : design du badge (M3, **acté à la gate 2** : icône seule ; validation visuelle V7), icône 14 dp (M5), priorité de troncature (M6), cache hors ligne des renommages (M7), test de migration par driver bundled (M8), sémantique d'accessibilité (M9), calendrier de validation dépendant du tag SDK (M10).
- **Corrections du 2026-12-07 (agent Plan)** : M-1 et M-2 corrigés en place dans `spec.md`/`plan.md`. **M-3** (flow-backs amont 003/002/001 et retour Figma) reste un point de clôture de fin de tranche ; il ne remet pas en cause le plan.

## Clôture implement (2026-12-08)

- **M-3 fermé côté specs** : flow-backs appliqués — `specs/003-filtrer-trier-quiz/spec.md` (FR-016 et US4 #8 annotés, §Révision 2026-12-07) + sa checklist (ligne FR-016), `specs/002-rechercher-quiz/spec.md` et `specs/001-parcourir-quiz-disponibles/spec.md` (§Révision). **Retour Figma restant** (non touché, voir `tasks.md` §Implémentation).
- Preuves : `tasks.md` §Implémentation ; validation appareil V1..V9 : `quickstart.md` (à dérouler par l'utilisateur).
