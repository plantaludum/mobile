# Specification Quality Checklist: EXP-05 — Quiz favoris : cœur sur les cartes, écran « Quiz favoris » et store durable (mobile)

**Purpose**: Validate specification completeness and quality before proceeding to tasks
**Created**: 2026-12-09
**Updated**: 2026-12-09 (phase `speckit-checklist`, Spec Kit light — **vérification seule** : aucun fichier de `spec.md`/`plan.md` modifié, aucun code, aucune branche, aucun commit ; seuls les `checklists/` sont écrits)
**Feature**: [spec.md](../spec.md)
**Plan**: [plan.md](../plan.md)
**Statut**: **Approved** (décisions gate 1 du 2026-12-08, Q1..Q6 = A) ; **`plan.md` approuvé le 2026-12-09** (gate 2 ; C-M1..C-M6 validés, C-M3/C-M4 confirmés ; **FR-014 session hors ligne incluse**, C-M7). La checklist consigne la couverture exigence → scénario → test/validation. **Aucun défaut bloquant** : 1 écart faible (M-1, FR-014 sans scénario d'acceptation), 1 réserve de plan (M-2), 4 notes (M-3..M-6).

## Content Quality

- [x] Focus sur le comportement observable (cœur sur la carte, écran, raccourci, store durable, merge, session hors ligne) et sur le contrat consommé (SDK 0.5.0, Room 3 → 4, i18n)
- [x] Toutes les sections obligatoires complétées (Contexte, Décisions normatives, État des lieux, User Scenarios, Edge Cases, FR, Key Entities, SC, Assumptions, Clarifications, Out of Scope, Traçabilité)
- [x] Décisions Q1..Q6 intégrées ; la contradiction PLANT-18 (« connecté » vs critère 4 « sans être connecté ») est explicitement tranchée (Q1=A) et non masquée
- [x] Aucun marqueur `[NEEDS CLARIFICATION]` ; la gate 2 tranche C-M3/C-M4 et **inverse la recommandation du plan** sur la session hors ligne (FR-014, consigné comme tel)
- [x] Exigences testables ; les preuves purement visuelles (contraste, TalkBack, thèmes) sont portées par des scénarios de validation sur appareil (V2, V7, V8, V11), assumé pour une tranche UI
- [x] Périmètre borné (Out of Scope : rangée « récemment consultés », filtres/recherche dans l'écran, origine « Favoris » dans la sheet, compteurs, partage, « Jouer », détail EXP-04, scoping par compte, moteur de sync complet, refonte de l'auth)
- [x] Pas de détail d'implémentation hors des artefacts normés (noms de tables, migration, SDK, clés i18n) — assumé pour une tranche de persistance + UI

## Requirement Completeness

- [x] **Critère PLANT-18.1 (action ajouter/retirer sur chaque quiz)** couvert : US1 #1..#7, FR-002
- [x] **Critère PLANT-18.2 / PLANT-53 (section dédiée, parcourir)** couvert : US2 #1..#6, US3 #1..#3, FR-004/FR-005
- [x] **Critère PLANT-18.3 (état sauvegardé entre sessions)** couvert : FR-001 (store durable hors purge), FR-007 (hydratation), US1 #3, US4 #3/#5
- [x] **Critère PLANT-18.4 (favoris sans être connecté)** couvert : FR-001, US1 #4, US4 #1 ; aucun appel réseau anonyme (FR-003)
- [x] **Q5=A (merge au login + file minimale, serveur fait foi)** couvert : US4 #1..#4, FR-003/FR-006/FR-007 ; C-M3/C-M4 confirmés (US4 #3, FR-006)
- [x] **Q6=A (hydratation une fois, aucun `isLiked`)** couvert : FR-007, US4 #4
- [x] **SDK 0.5.0 coordonné** couvert : FR-008, SC-005, plan §G
- [x] **Room 3 → 4 additive** couverte : FR-001/FR-009, US4 #5, SC-004
- [x] **i18n 3 dossiers** couverte : FR-010, SC-005, plan §F (4 clés nouvelles + `feed_cd_favorite` réutilisée)
- [x] **Session hors ligne (gate 2)** couverte par FR-014, SC-007, plan §H, V7/V7bis — **mais sans scénario d'acceptation dédié** (M-1)
- [x] Success criteria mesurables (SC-001..SC-007)
- [x] Scénarios d'acceptation définis (US1 7, US2 6, US3 3, US4 5)
- [x] Edge cases identifiés (cache antérieur `isFavorite = false`, hors ligne > SSO, une seule source pour le cœur, favori invisible/inexistant, jeton expiré pendant un like, double-tap, volume, thèmes/TalkBack)
- [x] Dependencies/assumptions identifiées (SDK 0.5.0 publié, `Heart` Lucide, appareil personnel, volume MVP, choix de plan)

## Feature Readiness

- [x] Chaque FR a un scénario **et** un test planifié ou une validation sur appareil nommée — matrice §1 ; seule FR-014 voit sa preuve portée par SC-007 + tests + V7 (M-1)
- [x] Les scénarios couvrent les flux principaux (cœur + persistance, écran connecté/anonyme, raccourci, merge/file, migration)
- [x] Les gates mobiles sont normées (FR-011, plan §G)
- [x] Les invariants de constitution sont respectés (matrice §6), notamment « pas de moteur de sync offline sans spec dédiée » : 005 **est** la spec dédiée, avec une politique de conflit minimale explicite
- [x] Les flow-backs sont consignés côté mobile (001, 002, 003, 004, KDoc `QuizCard`, retour Figma) — exécution planifiée en fin de tranche (§5)
- [x] Les décisions Q1..Q6 et les choix C-M1..C-M7 sont reflétés sans contradiction résiduelle ; C-M3 et C-M6 ne sont ancrés que dans des scénarios (M-5, non bloquant)

## Phase checklist — vérification des exigences (2026-12-09)

### 0. Vocabulaire des statuts

| Statut | Sens |
|---|---|
| `covered` | scénario d'acceptation **et** test automatisé planifié nommé (plan §G) |
| `testable` | scénario présent, preuve **manuelle** (V-scénario) ou partielle (diff, logique pure sans rendu) |
| `traceable` | exigence de livraison/documentation suivie par une gate, un diff ou un flow-back |

### 1. Matrice FR → décision → scénario → test/validation

| FR | Décision / défaut | Scénario(s) | Test / validation planifié | Statut |
|---|---|---|---|---|
| FR-001 | Q1=A, C-M1, C-M2 | US1 #1..#5 ; US4 #1..#3, #5 | `FavoriteRepositoryTest` (faux DAO transactionnel), `FavoriteStoreTest` (iosTest, **survie à `clearCache()`**), `RoomMigration3To4Test`, V1/V2/V3/V8 | **covered** |
| FR-002 | critère PLANT-18.1, C-M1 | US1 #1..#7 | `FavoriteButtonUiTest` (icône + libellé par état), `FeedViewModelTest`/`SearchViewModelTest` (`favoriteIds`, toggle, assertions existantes intactes) ; V2 (rendu), V8 (TalkBack), V11 (thèmes) | **covered** (rendu par V2/V11) |
| FR-003 | Q5=A, C-M4, C-M5 | US1 #1/#2/#5 ; US4 #2 | `FavoriteRepositoryTest` (toggle anonyme/connecté, coalescence, tableau des statuts, reprise), `FavoriteRemoteDataSourceTest` (`MockEngine` : 201/204/404/409/5xx) ; V6 | **covered** |
| FR-004 | Q3=A, Q4=A | US2 #1..#6 | `FavoritesViewModelTest` (anonyme sans réseau, pagination après retrait, vide/erreur/repli, retrait immédiat, changement de compte), `FavoriteRemoteDataSourceTest` (paramètres `liked`/`LIKED_AT`/`include*`) ; V3, V5, V10 | **covered** |
| FR-005 | Q4=A | US3 #1..#3 | Preuve par **diff de tranche** (`FavoritesShortcut` seul ajout dans `FeedScreen`) ; V3 (accès), V10 (retour sans rechargement) | **testable** (pas de test Compose) |
| FR-006 | Q5=A, C-M3, C-M4 | US4 #1..#3 | `FavoriteRepositoryTest` (merge : anonyme poussé, retrait distant, autre compte, opération en attente préservée, reprise) ; V4, V8 | **covered** |
| FR-007 | Q6=A | US4 #4 | `FavoriteRepositoryTest` (« une seule hydratation », échec retenté au déclencheur suivant) ; V4 | **covered** |
| FR-008 | — (livraison SDK) | SC-005 | `gradle/libs.versions.toml` = `0.5.0` **après** tag `sdk-v0.5.0` ; développement via `includeBuild` ; version publiée vérifiée (`dependencyInsight`) | **traceable** (gate de publication) |
| FR-009 | C-M1 | US4 #5 | `RoomMigration3To4Test` (colonnes des deux tables, lignes `quiz` intactes), schéma `4.json` exporté ; V1 | **covered** |
| FR-010 | — | US1 #6, US2 #4, US3 #1 | Diff/lecture des 3 dossiers (`feed_cd_favorite_remove`, `favorites_title`, `favorites_empty`, `favorites_cd_back`) + `feed_cd_favorite` réutilisée ; V2 | **traceable** (parité par diff) |
| FR-011 | — (gates) | US4 #5 ; SC-004/SC-006 | `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test` (obligatoire), `:androidApp:assembleDebug` | **traceable** (gate de livraison) |
| FR-012 | Invariance EXP-01/02B/02C | US1 #6, US2 #6 | Preuve par **diff de tranche** (seuls ajouts : cœur, rangée, route) ; V1, V10 | **testable** |
| FR-013 | phase plan (jeton en cache) | US4 #3 | `FavoriteRepositoryTest` (`onAccountChanged` avant tout appel favori), V8 (compte A → B) | **covered** |
| FR-014 | gate 2 / C-M7 | **aucun scénario dédié** (M-1) ; SC-007 ; US4 #2/#3 (renvois) | `SessionRepositoryTest` (relance hors ligne jeton expiré ⇒ `Authenticated`, 400/401 ⇒ `Unauthenticated`, 503/429/délai ⇒ session conservée, `validAccessToken()` ⇒ `null`, frein 30 s, retour en ligne) ; `AuthServiceRefreshTest` ; V7, V7bis, V12 | **covered** (tests + SC-007) — **scénario manquant (M-1)** |

**Success criteria** : SC-001 `covered` (FR-002/FR-003 + `FavoriteRepositoryTest` + V2) ; SC-002 `covered` (FR-004 + V3/V5, favori invisible exclu = contrat API) ; SC-003 `covered` (FR-006 + V4/V8) ; SC-004 `covered` (FR-009 + `RoomMigration3To4Test` + V1) ; SC-005 `traceable` (publication SDK + parité i18n par diff) ; SC-006 `testable` (diff de tranche + non-régression sans modification d'assertion + V1/V10) ; SC-007 `covered` (`SessionRepositoryTest` + V7/V7bis).

**Revue FR par FR (cohérence interne)** : FR-001 ↔ US1 #3/#4 + US4 #1..#3 + plan §A (deux tables hors `CacheMaintenanceDao`, `quiz.isFavorite` inerte). FR-002 ↔ US1 #1..#7 + plan §D (état initial = store, toggle optimiste, une seule source, annonce localisée). FR-003 ↔ US1 #1/#2/#5 + plan §B (file durable, dernière action par quiz, 409/404 = succès, aucun appel anonyme). FR-004 ↔ US2 #1..#6 + plan §E (`liked=true&sort=LIKED_AT`, include*, seuil 3, ordre serveur, états). FR-005 ↔ US3 #1..#3 + plan §E (rangée au-dessus des segments, visible anonyme, pas de contrôle inerte). FR-006 ↔ US4 #1..#3 + plan §B (flush → GET → réconcile, serveur fait foi, autre compte, C-M4) — C-M3 non énoncé dans la FR (M-5). FR-007 ↔ US4 #4 + plan §B/§C (une hydratation par session, déclencheurs). FR-008 ↔ SC-005 + plan §G (tag avant bump). FR-009 ↔ US4 #5 + plan §A/C (migration additive, `4.json`, test `iosTest`). FR-010 ↔ plan §F (4 clés × 3 dossiers). FR-011 ↔ plan §G. FR-012 ↔ plan §D/§E (invariance). FR-013 ↔ plan §C (`clearAuthTokens()` au changement de compte, vérifié en tête de `sync`). FR-014 ↔ plan §H (refus 400/401 = déconnexion ; réseau/5xx/429 = session conservée ; jeton expiré jamais transmis ; frein 30 s ; recontrôle en ligne seule). Aucune contradiction interne détectée hors M-1/M-2.

### 2. Critères Linear

| Issue | Critère | Couverture mobile | Verdict |
|---|---|---|---|
| PLANT-18 | « chaque quiz propose une action ajouter/retirer des favoris » | US1, FR-002, `FavoriteButtonUiTest` ; V2 | couvert |
| PLANT-18 | « quiz favoris accessibles depuis une section dédiée » (PLANT-53) | US2 + US3, FR-004/FR-005 ; V3 | couvert |
| PLANT-18 | « état favori sauvegardé entre les sessions » | FR-001/FR-007, US1 #3, US4 #5 ; V2, V4 | couvert |
| PLANT-18 | « possible de mettre des quiz en favoris sans être connecté » | FR-001 (store local seul), US1 #4 ; V2/V3 | couvert |
| PLANT-53 | « parcourir les quiz mis en favoris » | US2, FR-004 (connecté) / FR-001 (anonyme) ; V3, V5 | couvert |

### 3. Décisions gate 1 (Q1..Q6) — reflètement et contradictions

| Décision | Où (mobile) | Contradiction ? |
|---|---|---|
| Q1=A — favoris anonymes = store durable, connectés = likes serveur, merge au login | §Décisions, FR-001/FR-003, US1 #4, US4, plan §A/§B | aucune ; la contradiction PLANT-18 est explicitement traitée (encadré §Input) |
| Q2=A — « like » serveur / « favori » produit | §Décisions, §Contexte, UI et i18n en « favori » ; SDK `QuizLikesApi` tel quel | aucune |
| Q3=A — liste connectée = `search?liked=true&sort=LIKED_AT`, liste brute pour hydratation/merge | §Décisions, FR-004/FR-007/FR-008, US2 #1, US4 | aucune ; cohérent avec le contrat API EXP-05 |
| Q4=A — écran dédié, route poussée, accès par le raccourci Explorer | §Décisions, FR-004/FR-005, US2 #6, US3, plan §E | aucune |
| Q5=A — merge au login + file FIFO, dernière action par quiz, serveur fait foi | §Décisions, FR-003/FR-006, US4 #1..#3, plan §B | aucune ; C-M3/C-M4 confirmés à la gate 2 |
| Q6=A — `GET /quiz-likes` une fois par session + store local | §Décisions, FR-007, US4 #4, plan §B | aucune (aucune dépendance à `isLiked`) |

### 4. Choix de plan gate 2 (C-M1..C-M7) — validés le 2026-12-09

| Choix | Ancrage dans les FR / décisions | Verdict |
|---|---|---|
| C-M1 — `quiz.isFavorite` inerte (ni supprimée ni entretenue) | FR-001 (« la colonne cache reste inchangée et inerte »), FR-009, US4 #5 | cohérent ; vérifié : `QuizCacheMapper.toCache` force `false` et `toQuiz()` l'ignore |
| C-M2 — instantané JSON autonome | FR-001 (instantané nullable avec attribution/licence), §Contexte (purge au logout vide aussi `taxon`) | cohérent |
| C-M3 — favoris de A retirés du store quand B se connecte, jamais poussés vers B | US4 #3 *(plan)* — **pas d'énoncé dans FR-006** (M-5) | cohérent, traçabilité à compléter si le lead le souhaite |
| C-M4 — retrait anonyme d'un favori rattaché rejoué à la reconnexion | FR-006 (explicitement *(plan)*), plan §B (`owner = subject ?: ligne.ownerSubject`) | cohérent |
| C-M5 — pas d'observateur de connectivité | FR-003 (déclencheurs de US4.2), US4 #2 *(plan)*, plan §C | cohérent |
| C-M6 — pas de note « favoris locaux » en mode anonyme | US2 #2 *(plan)* — **pas d'énoncé dans une FR** (M-5) | cohérent (choix d'UI mineur) |
| C-M7 — session hors ligne incluse (FR-014), refus 400/401 seulement, frein 30 s, `null` plutôt que jeton expiré | FR-014 (1er..5e alinéas), SC-007, plan §H | cohérent ; **scénario d'acceptation manquant** (M-1) |

### 5. Flow-backs

| Flow-back | Consigné côté nouvel artefact (mobile) | État du document amont |
|---|---|---|
| 001 FR-010 supersédée : la carte gagne le cœur (seule action) | spec §Traçabilité, plan §Ordre d'exécution | **non appliqué** : `001-parcourir-quiz-disponibles/spec.md` porte toujours FR-010 « aucune action de favori » (l. 138) — prévu en fin de tranche |
| 002 FR-011 amendée : les cartes des résultats portent aussi le cœur | spec §Traçabilité, plan §Ordre d'exécution | **non appliqué** : `002-rechercher-quiz/spec.md` FR-011 exclut encore favori/partage (l. 139) |
| 003 / 004 : Explorer reste sans filtres, écran favoris sans filtre/tri, cartes inchangées hors cœur | spec §Traçabilité, plan §Ordre d'exécution | **non appliqué** (aucune contradiction de fond : ces specs ne décrivent pas le cœur) |
| KDoc `QuizCard` (« no card action », « no favorite (FR-010) ») | plan §Ordre d'exécution | **non appliqué** : le KDoc actuel affirme l'absence d'action (vérifié l. 33-36) |
| Figma : icône cœur **plein** (`HeartFilled`) à ajouter au composant carte | spec §Traçabilité, plan §D | à faire après validation visuelle (l'icône Lucide `Heart` est contour seul) |

### 6. Invariants de constitution

| Invariant | Où | Verdict |
|---|---|---|
| Chaîne Spec Kit (`specify → clarify → plan → checklist → tasks → analyze → implement`) | Statut spec/plan ; checklist avant `tasks.md` (non créé) | **respecté** |
| Appels API via le SDK généré + couche data, pas de route/DTO ad hoc | FR-003/FR-004/FR-008, plan §B (`FavoriteRemoteDataSource`) | **respecté** |
| `includeBuild` = dev local ; validation finale sur la version **publiée** déclarée dans le plan | FR-008, SC-005, plan §G (tag `sdk-v0.5.0`, précédent M1-b d'EXP-02C) | **respecté** |
| Room = cache/local store ; **pas de moteur de sync offline sans spec dédiée** (conflits, états d'UI) | §Contexte, FR-006 (serveur fait foi, pas d'horodatage distribué, pas d'UI de conflit), plan §B/§H | **respecté** — 005 est la spec dédiée, politique de conflit minimale écrite |
| Migration Room **additive** | FR-001/FR-009, US4 #5, plan §A (`MIGRATION_3_4`, `4.json`, test `iosTest` au modèle de `RoomMigration2To3Test`) | **respecté** |
| i18n synchronisée `values`, `values-en`, `values-fr` | FR-010, SC-005, plan §F | **respecté** (4 clés nouvelles, `feed_cd_favorite` existante vérifiée dans les 3 dossiers) |
| États d'écran (loading, vide, erreur, retry, partiel/cache, retour, accessibilité) | FR-004, US2 #4/#6, plan §E | **respecté** |
| Attribution des assets distants conservée | FR-001 (instantané `attributionText`/`licenseType`), plan §A/§Constitution | **respecté** |
| Référence Figma `0:1` avec node IDs précis ; écarts assumés déclarés | §État des lieux, §Traçabilité, plan §E/§Constitution (`97:3002`, `882:4791`, `878:4772` ; écarts « Jouer » et « récemment consultés ») | **respecté** — cible tactile 48 dp et avatar non déclarés (M-3/M-4, non bloquant) |
| Gates `testAndroidHostTest` + `iosSimulatorArm64Test` (code commun/iOS) + `assembleDebug` | FR-011, plan §G | **respecté** |
| Flux d'authentification inchangé hors classification de l'échec de refresh | FR-014, plan §H.7, V12 | **respecté** |
| Aucun secret ni configuration locale dans `specs/` | spec/plan | **respecté** |
| Aucun code, commit, branche en phase checklist ; arbre source propre | `git status` mobile = seul `specs/005-quiz-favoris/` non tracké | **respecté** |

### 7. Couverture des tests et validations — points non couverts

- [x] Store : tables, requêtes, survie à `clearCache()`, migration 3 → 4 — plan §A/§G (`FavoriteStoreTest`, `RoomMigration3To4Test`)
- [x] Repository : toggle anonyme/connecté, coalescence, tableau complet des réponses (2xx/409/404/401/408/429/5xx), merge (anonyme poussé, retrait distant, autre compte, opération en attente), une hydratation, `onAccountChanged` — plan §B/§G
- [x] Data source : paramètres `liked`/`LIKED_AT`/`include*` et statuts — plan §G (`MockEngine`)
- [x] ViewModels : `favoriteIds`, toggle, pagination après retrait, états vide/erreur/repli, changement de compte — plan §G
- [x] Session : refus explicite vs échec transitoire, jeton expiré jamais transmis, frein 30 s, retour en ligne — plan §H/§G
- [x] Non-régression Explorer/Rechercher/cartes sans modification d'assertion — plan §G, SC-006
- [x] Validation appareil V1..V12 (dont V7/V7bis hors ligne et V12 non-régression auth) — plan §Validation
- [ ] **Aucun test automatisé de rendu/sémantique Compose** (cœur, raccourci, écran, contraste, ellipse) : preuves V2/V3/V8/V10/V11. Assumé (pas d'infra UI test), c'est la seule preuve de FR-002/FR-005 et d'une partie de FR-004/FR-012.
- [ ] **Aucun test automatisé de parité i18n** : preuve par diff/lecture des 3 dossiers (SC-005).
- [ ] **Aucun test de la politique d'ordre serveur après merge** au-delà de l'égalité de `liked_at` (M-2) : le contrat API fixe un ordre total, le mobile ne le teste pas (couvert côté api).
- [ ] **FR-014 sans scénario d'acceptation** : la preuve repose sur SC-007, `SessionRepositoryTest`/`AuthServiceRefreshTest` et V7/V7bis (M-1).

### 8. Défauts constatés

- **M-1 — Faible — FR-014 sans scénario d'acceptation.** La gate 2 du 2026-12-09 a **élargi le périmètre** (session hors ligne, « décision contraire à la recommandation du plan »), mais les User Scenarios restent US1..US4 : le comportement central de FR-014 (relance hors ligne avec jeton d'accès expiré ⇒ session `Authenticated`, jetons conservés, file rejouée) n'apparaît dans **aucun** scénario Given/When/Then ; il n'est couvert que par SC-007, le plan §H/§G et V7/V7bis. Précédent : EXP-02B « A3 — FR-014 sans scénario d'acceptance », résolu par une mini story technique interne US-T. Lieu : `spec.md` FR-014 et §User Scenarios ; `plan.md` §H/§Validation V7. **Rapporté pour décision (non corrigé)** — ajouter une US-T « session hors ligne » ou rattacher explicitement FR-014 à SC-007 + US4 #2/#3.
- **M-2 — Faible — « l'ordre relatif survit côté serveur » n'est pas garanti en cas d'égalité.** Plan §B.3 justifie le push des favoris anonymes « par `likedAt` croissant » par la conservation de l'ordre relatif ; or le serveur horodate chaque `POST` (`LocalDateTime.now()` dans `BuildLikeStep`) et l'API ordonne par `liked_at DESC, created_at DESC, id ASC`. Deux favoris poussés dans la même seconde sont donc départagés par la date de création du quiz, pas par l'ordre local. Aucune FR/SC ne promet cet ordre (mobile SC-002 = ordre serveur ; api US2 #7 acte le départage), c'est une justification de plan trop forte. Lieu : `plan.md` §B.3 (l. 127). **Rapporté (non corrigé)** — reformuler la justification ou l'assumer en `tasks`/`implement`.
- **M-3 — Info — cible tactile 48 dp non déclarée comme écart maquette.** La maquette `97:3002` est un bouton 38×38 (icône 24×24) ; le plan §D retient « cible 48 dp, icône 24 dp ». Adaptation d'accessibilité légitime, mais le plan §Constitution Check ne déclare comme écarts Figma que « pas de Jouer » et « pas de récemment consultés ». Lieu : `plan.md` §D (l. 142) vs §Constitution Check (l. 28). **Rapporté (non corrigé).**
- **M-4 — Info — action « avatar → onglet Profil » non ancrée dans une FR.** Le plan §E ajoute sur la top bar de l'écran favoris un avatar qui navigue vers le Profil ; cet élément figure dans la maquette (`882:4791`, §État des lieux) mais FR-004/US2 #6 ne mentionnent que l'icône retour. Élément conforme à la maquette, donc acceptable, mais à confirmer à l'implémentation (et à couvrir par V3/V10 si conservé). Lieu : `plan.md` §E (l. 150). **Rapporté (non corrigé).**
- **M-5 — Info — C-M3 et C-M6 ancrés uniquement dans des scénarios.** C-M4 est énoncé dans FR-006 ; C-M3 (favoris d'un autre compte retirés, jamais poussés) n'apparaît que dans US4 #3 *(plan)* et C-M6 (« pas de note favoris locaux ») que dans US2 #2 *(plan)*. Pas de contradiction, mais deux choix validés sans FR de rattachement. Lieu : `spec.md` US2 #2 / US4 #3 ; `plan.md` §Choix contestables. **Rapporté (non corrigé).**
- **M-6 — Info — ordre des sections du plan.** L'amendement du 2026-12-09 a inséré §H (session hors ligne) entre §E et §F ; la lecture suit A, B, C, D, E, H, F, G. Les renvois par lettre (table §Couverture des FR, `plan.md` §H) restent corrects : défaut de forme uniquement. Lieu : `plan.md` (l. 159). **Rapporté (non corrigé — déplacement de bloc non purement rédactionnel).**

### 9. Ce qui a été lu pour vérifier

- `mobile/specs/005-quiz-favoris/spec.md` (204 l.) et `plan.md` (254 l.), intégralement.
- `api/specs/EXP-05-quiz-favoris/spec.md` (208 l.) et `plan.md` (173 l.), intégralement (contrat `liked`/`LIKED_AT`, authz du like, SDK 0.5.0, liste brute).
- Specs amont citées : `001-parcourir-quiz-disponibles/spec.md` (FR-010 l. 138, l. 170/188), `002-rechercher-quiz/spec.md` (FR-011 l. 139, l. 236), `003-filtrer-trier-quiz/spec.md` (l. 243), `004-rechercher-quiz-par-auteur/spec.md` (l. 169).
- Checklists de convention : `mobile/specs/003-filtrer-trier-quiz/checklists/requirements.md`, `api/specs/EXP-02B-filtrer-trier-quiz/checklists/requirements.md`, `mobile/specs/004-rechercher-quiz-par-auteur/checklists/requirements.md`, `api/specs/EXP-02C-rechercher-quiz-par-auteur/checklists/requirements.md`.
- Constitutions : `mobile/.specify/memory/constitution.md` (l. 25-57), `api/.specify/memory/constitution.md` (l. 25-54).
- Code recoupé en lecture seule : `QuizCard.kt` (signature `(quiz, modifier)`, KDoc « no card action … no favorite (FR-010) »), `QuizEntity.kt` (`isFavorite`, politique cache), `QuizDao.kt` (`upsertQuizKeepingFavorite`, `deleteStaleQuizzes … isFavorite = 0`), `QuizCacheMapper.kt` (`toCache` force `isFavorite = false`, `toQuiz` l'ignore), `PlantaludumDatabase.kt` (`version = 3`), `DatabaseMigrations.kt` (`MIGRATION_1_2`, `MIGRATION_2_3`), `RoomMigration2To3Test.kt` (`iosTest`, `BundledSQLiteDriver`), `SessionRepository.kt` (`logout` ⇒ `clearCache()`, `refresh` attrape `Throwable` et déconnecte, `validAccessToken`), `AuthService.kt` (`refresh` lève `AuthException.Failed` sur tout non-2xx, l. 94-96), `AuthException.kt` (`Cancelled`, `Failed` ; `WelcomeViewModel` a un `else`, donc ajouter un sous-type ne casse rien), `ApiClient.kt` (`PlantaludumClient` avec `tokenProvider`) + SDK `PlantaludumClient` (Ktor `bearer`, `loadTokens`/`refreshTokens`), aucune occurrence de `cacheTokens`/`clearAuthTokens` dans `mobile/`, `FeedScreen.kt` (`LOAD_MORE_THRESHOLD = 3`, top bar Menu + `AvatarButton`, états `private`), `FeedViewModel.kt` (`PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE` = 20), `AppNavigationBar.kt` (sélection par `hierarchy`), `TaxonMetadataResolver.kt` (« cache is only read here; writing stays with the feed's `replaceFeed` »), `composeResources/values{,-en,-fr}/strings.xml` (`feed_cd_favorite` présent dans les 3), `gradle/libs.versions.toml` (SDK `0.4.0`, Kotlin 2.4.0, Room 2.8.4, Ktor 3.5.0, Compose 1.11.1, Lucide 1.1.0), artefact `icons-lucide` 1.1.0 (`HeartKt` présent, aucune icône cœur plein).

## Notes

- Vérification faite par lecture croisée spec ↔ plan ↔ spec/plan API ↔ specs amont ↔ constitution ↔ code (lecture seule). Aucun fichier hors `checklists/` écrit ; aucun commit, aucune branche.
- FR-008, FR-010 et FR-011 sont `traceable` par nature (publication, parité i18n par diff, gates) ; ce ne sont pas des FR sans preuve.
- Les preuves de rendu (V2/V3/V8/V10/V11) et de migration sur appareil (V1) restent à exécuter en phase implement ; les scénarios sont prêts dans `plan.md` §Validation.
- **M-1** est le seul point qui mérite une décision explicite du lead avant `tasks` : soit une story technique « session hors ligne » (précédent EXP-02B US-T), soit un rattachement FR-014 → SC-007 + US4 #2/#3 consigné. Les autres points (M-2..M-6) sont des notes de forme ou de justification, sans incidence sur le contrat ni sur les scénarios.
- Cohérence inter-dépôts vérifiée : `liked` booléen défaut `false`, `LIKED_AT` (SDK 0.5.0), `includeTaxon`/`includeTaxonPreview`/`includeAuthor` déjà publiés, 401 anonyme côté API / jamais d'appel `liked` anonyme côté mobile, 409/404 tolérés des deux côtés, liste brute `GET /quiz-likes` non paginée et non ordonnée utilisée pour l'hydratation/merge, order serveur `liked_at DESC, created_at DESC, id ASC` consommé tel quel.
