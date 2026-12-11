# Tasks: 007-creer-quiz — FAB menu et formulaire « Créer un quiz » (mobile)

**Input**: Design documents from `specs/007-creer-quiz/`

**Prerequisites**: `spec.md` (**Approved**, décisions D1..D6 du 2026-12-11), `plan.md` (**approuvé le 2026-12-11**, choix C-M1..C-M3 arrêtés — **C-M3 = tests seuls**, aucune injection d'espèces de développement), `checklists/requirements.md` (phase checklist du 2026-12-11 ; constats M-1..M-6, aucun bloquant)

**Feature**: tranche `mobile` de l'épic « Créer un Quiz » (Linear **PLANT-61**, **PLANT-62**, **PLANT-33**, **PLANT-30**). Un **FAB menu** à une option sur Explorer (connecté seulement) ouvre `CreateQuizRoute` : nom, visibilité Public/Privé (**défaut Privé**), section Espèces en attente de PLANT-35, « Créer le quiz » / « Annuler ». La soumission appelle `QuizzesApi.createQuiz` (SDK **0.6.0**, `includeBuild`) via un repository dédié, puis ouvre le détail du quiz créé. **Tant que PLANT-35 n'est pas livré, le bouton reste désactivé dans l'app** : soumission, navigation de succès et erreurs sont prouvées par les tests (`MockEngine`, ViewModel) uniquement. **Aucune migration Room, aucune nouvelle dépendance, aucune route HTTP ad hoc, aucun scoping local.**

**Tests**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`) ; pas d'infra de test Compose dans le dépôt (les preuves de rendu sont V1..V7, checklist §6). Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code commun touché), `./gradlew :androidApp:assembleDebug`.

**Repo tag**: chaque tâche porte `[mobile]` ; les tâches api (**T390–T396**) vivent dans `api/specs/007-creer-quiz/tasks.md`.

**Numérotation**: bloc 007. Dernier ID utilisé côté mobile : **T383** (EXP-04) ; cette tranche occupe **T400–T415**, l'api **T390–T396** ; **T384–T399 restent libres** (T397–T399 le sont aussi côté api). Aucun ID réutilisé.

## Format: `[ID] [P?] [Story?] [mobile] Description`

- **[P]**: parallélisable (fichiers différents, pas de dépendance bloquante)
- **[Story]**: US1 (accéder au formulaire : FAB + route), US2 (nommer et paramétrer), US3 (publier)
- **Chemins**: relatifs à `mobile/` (`shared/src/commonMain/…`, `commonTest`, `androidHostTest`, `iosTest`) ; le dossier KMP `features/quiz-create` s'écrit entre backticks en Kotlin (`features.\`quiz-create\``), comme `quiz-detail`.
- **Gate de lot** : `./gradlew :shared:testAndroidHostTest` ; un commit par lot vert, `git add` par chemins explicites.
- Les cases restent **non cochées** : cette phase `tasks` n'écrit ni code, ni test, ni branche, ni commit.

## Couverture FR → tâches

| FR | Tâches |
|---|---|
| FR-001 (FAB menu, connecté seulement, une option, fermeture) | T411, T409 (V1/V2) |
| FR-002 (option ⇒ `CreateQuizRoute`, Explorer sélectionné, retour = feed) | T410, T412, T409 (V3) |
| FR-003 (champ nom une ligne, survit à la configuration) | T405, T408, T413 (V4/V6) |
| FR-004 (2 radios Public/Privé, défaut Privé, pas d'Amis) | T401, T408, T409 (V4) |
| FR-005 (bouton désactivé si nom blanc ou < 4 espèces, `trim`) | T405, T406 |
| FR-006 (compte + « Ajouter une espèce » placeholder ⇒ snackbar) | T405, T408 (V5) |
| FR-007 (SDK via repository dédié, une requête en vol) | T402, T403, T406 |
| FR-008 (succès ⇒ détail du quiz créé, formulaire retiré de la pile) | T405, T410, T413 (V3) |
| FR-010 (aucun scoping local — contrat serveur) | T413 (diff + T402) |
| FR-011 (états : saisie, envoi, succès, erreurs, retour) | T405, T406, T408 (V7) |
| FR-012 (i18n 3 dossiers + accessibilité) | T407, T409 |
| FR-013 (aucune écriture cache/Room) | T402, T403, T413 |
| FR-014 (sortie sans dialogue, aucun brouillon) | T408, T410 (V5) |

## Constats de la checklist intégrés

| Constat | Traitement en tâches |
|---|---|
| **M-1** — trou de numérotation FR-009 (008 → 010) depuis la suppression du segment Identification | **Pas de renumérotation** (une spec approuvée garde ses ids : la matrice de la checklist et le plan les citent). **T414** ajoute la mention explicite « FR-009 retirée avec le segment Identification (D4) » dans `spec.md` (§Requirements) et `plan.md` (§Couverture), et aligne la checklist. |
| **M-2** — libellés lecteur d'écran non itemisés (radios, bouton désactivé, option du menu) | **T409** : tâche dédiée, élément par élément, avec vérification V7. |
| **M-3** — « Annuler » désactivé pendant l'envoi absent des FR | **T408** : exigence de l'écran (`enabled = !isSubmitting`), vérifiée par le diff et V7 ; consignée en T414 comme précision de FR-011. |
| **M-4** — `create_species_count` recouvre `detail_species_count` (3 dossiers) | **T407** : **réutiliser `detail_species_count`** (pluriel déjà présent dans les 3 dossiers) pour le compte et `create_species_min_hint` (`%1$d espèces minimum`) pour l'aide, sur deux lignes ; **aucune nouvelle clé de pluriel**. La copie « sélectionnée » de la spec est rendue par le libellé de section + le compte ; si l'utilisateur exige « N sélectionnée(s) », rouvrir une clé `create_species_count` en la justifiant (décision consignée en T414). |
| **M-5** — ligne Statut du plan encore « Draft » | Corrigée dans `plan.md` (approuvé le 2026-12-11) ; pas de tâche. |
| **M-6** — pas de `Success Criteria`/`Key Entities` numérotés | Sans objet : US1..US3 + V1..V7 tiennent lieu de critères. |
| **Flow-back `specs/001`** | Vérifié : `specs/001` **ne mentionne pas** `OnCreateQuiz` ; la mention « à vérifier » est retirée du plan (fait dans cette phase) et **T414** la clôt dans `spec.md` §Flow-back. |

---

## Phase 1: Setup

- [x] T400 [mobile] **Préalable de tranche** : créer `feat/007-creer-quiz` depuis `main@2c6b3ec` (arbre propre — `git status` ne montre que `specs/007-creer-quiz/`), committer `specs/007-creer-quiz/` par chemins explicites ; baseline `./gradlew :shared:testAndroidHostTest` (consigner l'échec **pré-existant** `SharedCommonTest.gbifOccurrenceTest` s'il apparaît côté iOS ; hors périmètre). Vérifier : `includeBuild("../api/sdk")` actif et `plantaludum-api-kotlin-sdk:0.6.0` (`./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath`) ; `QuizzesApi.createQuiz` et `CreateQuizDtoIn` visibles ; **aucune** dépendance nouvelle, **aucune** migration Room, **aucune** injection d'espèces de dev (**C-M3**). *(plan §Technical Context/§Ordre d'exécution ; C-M3)*

**Checkpoint** : baseline verte, SDK 0.6.0 substitué par le composite, périmètre sans nouvelle dépendance ni cache.

---

## Phase 2: Domaine, data et soumission (US3, Priority P1) 🎯

**Goal** : un repository dédié qui appelle `QuizzesApi.createQuiz` par le client Bearer existant, lit le **statut HTTP** (le `safeCall` du SDK confond 400/401/403 en `UNKNOWN`) et rend des erreurs typées ; aucune écriture de cache.

- [x] T401 [US3] [mobile] **Domaine de création** (NOUVEAU) : `shared/src/commonMain/kotlin/org/plantaludum/mobileapp/features/quiz-create/domain/QuizCreateRepository.kt` —
  - `enum class QuizVisibilityChoice { Public, Private }` (KDoc : seules valeurs exposées, D3 ; `FRIEND`/`UNLISTED` restent au contrat API et sont **inatteignables** par construction) ;
  - `sealed interface QuizCreateError : org.plantaludum.mobileapp.core.domain.Error` (`Network`, `Server`, `Validation`, `Auth`, `Unknown`) — implémente le marqueur `Error` de `core/domain/Result.kt` pour s'utiliser avec `Result<String, QuizCreateError>` ;
  - `const val MIN_SPECIES = 4` (KDoc : miroir du `MIN_SPECIES` de `quiz/.../domain/Quiz.kt`, source unique côté client) ;
  - `interface QuizCreateRepository { suspend fun create(name: String, visibility: QuizVisibilityChoice, taxonIds: List<Long>): Result<String, QuizCreateError> }` (rend **l'id** du quiz créé).
  Aucun type SDK dans le domaine, aucune dépendance Compose. *(plan §C ; FR-004/FR-005/FR-007)*

- [x] T402 [US3] [mobile] **Repository par défaut** (NOUVEAU) : `features/quiz-create/data/DefaultQuizCreateRepository.kt` — `apiClient.quizzes.createQuiz(CreateQuizDtoIn(name, visibility = GLOBAL|PRIVATE, species = taxonIds.map { QuizSpeciesDtoIn(taxonId = it) }))` ; **`observationIds` vides** (épinglage = PLANT-35) ; mapper `QuizVisibilityChoice` : `Public → CreateQuizDtoIn.Visibility.GLOBAL`, `Private → PRIVATE` (exhaustif, aucun `else`) ; **lire `HttpResponse.status`** : 2xx ⇒ `Result.Success(body.id)`, 400 ⇒ `Validation`, 401/403 ⇒ `Auth`, 5xx ⇒ `Server`, exception réseau/timeout ⇒ `Network`, autre ⇒ `Unknown` ; **`CancellationException` relancée** (jamais avalée) ; **pas de data source séparée** (C-M2), **aucun DAO injecté** (FR-013). *(plan §C ; FR-007/FR-013 ; C-M2)*

- [x] T403 [US3] [mobile] **Tests data** (NOUVEAU) : `shared/src/commonTest/kotlin/org/plantaludum/mobileapp/features/quiz-create/QuizCreateRepositoryTest.kt` — `MockEngine` : méthode et chemin `POST /api/v1/quizzes` ; en-tête `Authorization: Bearer …` présent (client existant) ; **corps** : `name`, `visibility = GLOBAL` puis `PRIVATE`, `species[].taxonId` dans l'ordre, `observationIds` vides et **aucun champ `author`/`type`** ; `201` ⇒ id du corps ; `400` ⇒ `Validation`, `401`/`403` ⇒ `Auth`, `500` ⇒ `Server`, exception réseau ⇒ `Network` ; **`CancellationException` relancée** ; construction du repository sans DAO (faux strict : aucune écriture). Gate : `./gradlew :shared:testAndroidHostTest --tests "*QuizCreateRepositoryTest"`. *(plan §G ; FR-007/FR-013 ; US3 #1)*

- [x] T404 [mobile] **Injection** (à jouer **après T405**, le ViewModel doit exister) : `features/quiz-create/di/QuizCreateModule.kt` (NOUVEAU) — lier `QuizCreateRepository` à `DefaultQuizCreateRepository`, déclarer le ViewModel ; enregistrer `quizCreateModule` dans `core/di/initKoin.kt` (liste actuelle : `sharedModule`, `platformModule`, `databaseModule`, `authModule`, `onboardingModule`, `exploreModule`, `searchModule`, `favoritesModule`, `quizDetailModule`, `debugProfileModule`). *(plan §Project Structure)*

**Checkpoint** : la création passe par le SDK 0.6.0 avec Bearer, statuts typés, aucune écriture ; tests `MockEngine` verts (l'enregistrement Koin du ViewModel se termine avec T405).

---

## Phase 3: ViewModel et tests (US2/US3, Priority P1) 🎯

**Goal** : l'état du formulaire, la règle `canSubmit` (nom non blanc **et** ≥ 4 espèces **et** pas d'envoi en cours), l'anti double-tap, les événements (`ShowComingSoon`, `Created`) et les erreurs typées qui conservent la saisie.

- [x] T405 [US2] [mobile] **ViewModel et état** (NOUVEAU) : `features/quiz-create/presentation/CreateQuizState.kt` + `CreateQuizViewModel.kt` —
  - `CreateQuizState(name = "", visibility = Private, taxonIds = emptyList(), isSubmitting = false, error: QuizCreateError? = null)` ; `canSubmit = name.isNotBlank() && taxonIds.size >= MIN_SPECIES && !isSubmitting` (FR-005) ;
  - actions : `OnNameChange`, `OnVisibilityChange`, `OnSpeciesChanged(taxonIds)` (**point de retour de PLANT-35**, KDoc explicite ; dans ce lot seuls les tests l'émettent), `OnAddSpeciesClick`, `OnSubmit`, `OnBack` ;
  - `OnSubmit` **ignoré si `!canSubmit`** (anti double-tap + garde de fond) ; nom envoyé après **`trim()`** ; toute modification du formulaire **efface `error`** ; `isSubmitting` vrai pendant l'appel, faux à la sortie ;
  - résultats : succès ⇒ **un seul** événement `Created(quizId)` ; échec ⇒ `error` typée, saisie **conservée**, nouvel essai = le même bouton ;
  - événements : `Channel` (motif `QuizDetailViewModel`) `ShowComingSoon` / `Created(quizId)` ; `OnAddSpeciesClick` ⇒ `ShowComingSoon` (aucune navigation, aucun appel réseau) ;
  - `OnBack` = effet d'UI (la racine dépile), aucune confirmation (FR-014) ;
  - aucun accès Room, aucune action sur le feed (FR-013).
  *(plan §D ; FR-003/FR-005/FR-006/FR-007/FR-008/FR-011/FR-014)*

- [x] T406 [mobile] **Tests ViewModel** (NOUVEAU) : `commonTest/.../features/quiz-create/CreateQuizViewModelTest.kt` (temps virtuel, repository fake) — état initial (Privé, nom vide, 0 espèce, **désactivé**) ; nom blanc/espaces ⇒ désactivé ; **3 puis 4 espèces** ⇒ activé ; `trim` (nom envoyé sans espaces) ; **double-tap ⇒ une seule requête** ; succès ⇒ **un seul** `Created(quizId)` ; `400`/`401`/`403`/`500`/réseau ⇒ erreur typée, saisie conservée, nouvel essai possible ; `OnAddSpeciesClick` ⇒ `ShowComingSoon` ; `OnVisibilityChange` ⇒ `Public` puis `Private` (l'énumération rend `FRIEND`/`UNLISTED` inatteignables) ; une modification efface l'erreur. Gate : `./gradlew :shared:testAndroidHostTest --tests "*CreateQuizViewModelTest"`. *(plan §G ; FR-003/FR-004/FR-005/FR-007/FR-008/FR-011 ; US2/US3)*

**Checkpoint** : la règle de publication est testée sans appareil ; le parcours de succès est prouvé par l'événement `Created` unique.

---

## Phase 4: Écran, i18n et accessibilité (US1/US2, Priority P1) 🎯

**Goal** : un écran conforme à la maquette `469:6116` (moins les écarts assumés), **20 nouvelles clés i18n** (+ 3 réutilisées) dans les **trois** dossiers, et des libellés lecteur d'écran nommés pour chaque contrôle.

- [x] T407 [P] [US2] [mobile] **i18n (3 dossiers)** : `shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml` — ajouter : `create_fab_cd_open`, `create_fab_cd_close`, `create_menu_quiz`, `create_screen_title`, `create_name_label`, `create_visibility_title`, `create_visibility_public`, `create_visibility_public_desc`, `create_visibility_private`, `create_visibility_private_desc`, `create_species_title`, `create_species_add`, `create_species_min_hint` (formaté, `%1$d espèces minimum` / `%1$d species minimum`), `create_action_publish`, `create_action_cancel`, `create_publishing`, `create_error_network`, `create_error_server`, `create_error_validation`, `create_error_auth`. **Réutilisées** : `detail_species_count` (pluriel du compte — **M-4 : ne pas créer `create_species_count`**), `detail_coming_soon`, `favorites_cd_back`. Parité des trois dossiers vérifiée par diff (aucune clé orpheline, aucun doublon). *(plan §F ; FR-012 ; M-4)*

- [x] T408 [US1] [US2] [mobile] **Écran** (NOUVEAU) : `features/quiz-create/presentation/CreateQuizScreen.kt` (+ composants locaux si utile) —
  - `Scaffold` + `TopAppBar` small « Créer un quiz » avec retour (`favorites_cd_back`) ; **pas de « × »** (le prototype le fait `GO_BACK`, écart assumé) ; `SnackbarHost` ; colonne défilante + `imePadding` ;
  - `OutlinedTextField` « Nom du quiz », une ligne, sans compteur (FR-003) ;
  - section « Visibilité » : **deux** rangées radio (`Modifier.selectable(role = Role.RadioButton)`) — « Public »/`GLOBAL`, « Privé »/`PRIVATE` — avec description ; **Privé sélectionné par défaut** ; « Amis » **non rendu** (D3) ;
  - section « Espèces » : titre, `detail_species_count` (compte, via `pluralStringResource`), `create_species_min_hint` tant que `< MIN_SPECIES`, bouton « Ajouter une espèce » ⇒ `onAddSpeciesClick` (placeholder, FR-006) ; aucune liste d'espèces ;
  - bas d'écran : message d'erreur typé (chaîne selon `QuizCreateError`), aide « 4 espèces minimum » tant que désactivé, « Créer le quiz » (`enabled = canSubmit`, indicateur de progression pendant l'envoi, `create_publishing`), « Annuler » ⇒ `onBack`, **désactivé pendant l'envoi** (**M-3**) ;
  - racine `CreateQuizScreenRoot` : collecte l'état, `onCreated(quizId)` remonté à la navigation, `ShowComingSoon` ⇒ snackbar `detail_coming_soon`, retour système fonctionnel, aucune boîte de dialogue (FR-014) ; aucun rechargement du feed, aucune écriture Room.
  *(plan §E ; FR-003/FR-004/FR-005/FR-006/FR-011/FR-014 ; D2/D3 ; M-3)*

- [x] T409 [mobile] **Accessibilité itemisée** (M-2) : nommer et vérifier **chaque** libellé dans `CreationFabMenu`/`CreateQuizScreen` — (1) FAB fermé : `create_fab_cd_open` ; (2) FAB ouvert : `create_fab_cd_close` (libellé **avec l'état dans l'action**) ; (3) option du menu : `create_menu_quiz` (rôle bouton) ; (4) chaque rangée radio : libellé + description, `Role.RadioButton`, état sélectionné exposé ; (5) bouton « Créer le quiz » désactivé : sémantique `disabled` + aide `create_species_min_hint`/`create_error*` annoncée comme explication ; (6) « Annuler » désactivé pendant l'envoi ; (7) titre de l'écran et champ nom correctement étiquetés. Preuve : diff + **V7** (TalkBack, FR/EN) ; pas de test Compose dans le dépôt. *(FR-012 ; plan §F ; M-2)*

**Checkpoint** : écran conforme aux écarts actés, i18n paritaire, chaque contrôle porte un libellé d'action explicite.

---

## Phase 5: Route, FAB menu et routage (US1, Priority P1) 🎯

**Goal** : le FAB visible seulement connecté ouvre un menu à **une** option qui pousse `CreateQuizRoute` ; Explorer reste sélectionné ; le retour rend le feed intact ; le succès ouvre le détail du quiz créé sans laisser le formulaire dans la pile.

- [x] T410 [US1] [mobile] **Route et navigation** : `app/shell/TopLevelDestination.kt` — `@Serializable data object CreateQuizRoute` (KDoc : écran poussé depuis Explorer, bottom bar visible) ; `app/shell/AppNavigationBar.kt` — garder **Explorer** sélectionné sur `CreateQuizRoute` (même condition que `FavoritesRoute` : étendre le test `hasRoute(...)` de la branche `TopLevelDestination.Explore`) ; `app/shell/AppShell.kt` — `composable<CreateQuizRoute> { CreateQuizScreenRoot(contentPadding = innerPadding, onBack = { nestedNav.popBackStack() }, onCreated = { id -> nestedNav.navigate(QuizDetailRoute(id, DetailOrigin.Explore)) { popUpTo<CreateQuizRoute> { inclusive = true } } }) }` ; retour ⇒ feed, **position de liste préservée** (route poussée, pas d'onglet recréé). Le feed n'est pas rechargé (un quiz public apparaît au prochain chargement). *(plan §B ; FR-002/FR-008/FR-014 ; US1 #3/#4 ; US3 #2)*

- [x] T411 [US1] [mobile] **FAB menu** (NOUVEAU) : `features/explore/presentation/feed/components/CreationFabMenu.kt` — `FloatingActionButtonMenu` + `ToggleFloatingActionButton` + `FloatingActionButtonMenuItem` (API expressive Material 3 déjà employée dans le dépôt ; isoler l'`@ExperimentalMaterial3ExpressiveApi`) ; **une seule** entrée « Créer un quiz » (D4, segment « Identification » **non rendu**) ; fermé = « + » (`primary-container`, coins 16 dp), ouvert = « × » (`primary`, coins 28 dp), icônes `Lucide.Plus`/`Lucide.X` ; état ouvert/fermé en `rememberSaveable` ; fermeture par re-tap, tap hors-menu, **retour système** (vérifier l'API de retour disponible en `commonMain` : `BackHandler`/`PredictiveBackHandler` ; si absente, le consigner comme écart et s'en tenir à re-tap + hors-menu, plan §Risques) et par le choix de l'option ; rendu **seulement si `state.profile != null`** (précédent avatar) ; posé en bas-droite au-dessus de la bottom bar dans `FeedScreen` (couvre liste, chargement, erreur, vide) avec marge basse du `LazyColumn` pour ne pas masquer la dernière carte. *(plan §A ; FR-001 ; D4 ; C-M1)*

- [x] T412 [US1] [mobile] **Routage depuis le feed** : `FeedScreenRoot` — nouveau paramètre `onCreateQuizClick: () -> Unit = {}`, router `FeedAction.OnCreateQuiz` vers lui (aux côtés de `OnProfileClick`/`OnFavoritesClick`/`OnQuizClick`) ; `FeedScreen` — émettre `OnCreateQuiz` à la sélection de l'option du menu ; `FeedViewModel` — **retirer la branche `FeedAction.OnCreateQuiz -> Logger.i`** (navigation = effet d'UI, l'action reste dans le `sealed interface`) ; `AppShell` — `onCreateQuizClick = { nestedNav.navigate(CreateQuizRoute) }`. Non-régression : `FeedViewModelTest` passe **sans modification d'assertion** (adaptations de fakes/constructeurs seulement). *(plan §A ; FR-002 ; US1 #3)*

**Checkpoint** : anonyme sans FAB ; connecté ⇒ FAB ⇒ menu ⇒ formulaire ⇒ retour au feed ; succès ⇒ détail du quiz créé.

---

## Phase 6: Gates, validation, flow-back et clôture

- [x] T413 [mobile] **Gates transverses** : `./gradlew :shared:testAndroidHostTest` ; `./gradlew :shared:iosSimulatorArm64Test` (**obligatoire**, code commun touché) ; `./gradlew :androidApp:assembleDebug`. Vérifier `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` (`0.6.0 -> project :sdk`) ; `git diff --stat` : **aucun** fichier Room/schéma, **aucune** dépendance Gradle nouvelle, **aucune** route HTTP ad hoc, **aucun** scoping local (FR-010/FR-013) ; parité i18n des 3 dossiers. Non-régression : `FeedViewModelTest`, `DetailOriginTest`, `FavoritesViewModelTest` **assertions intactes**. L'échec `SharedCommonTest.gbifOccurrenceTest` est toléré **s'il se reproduit à l'identique sur `main`** (environnemental, consigné). *(plan §G ; FR-001/FR-010/FR-013)*

- [x] T414 [mobile] **Flow-backs et alignements de spec** (docs seulement, aucun code) : (a) `spec.md` + `plan.md` §Couverture — consigner explicitement « **FR-009 retirée** avec le segment Identification (D4) » (M-1 : **pas de renumérotation**, les ids sont cités par la checklist et les tests) ; (b) `spec.md` §Requirements — préciser dans FR-011/FR-014 que « Annuler » est **désactivé pendant l'envoi** (M-3) ; (c) `spec.md` §Flow-back — `FeedAction.OnCreateQuiz` désormais émis et routé (livré), et **retirer** la mention « note croisée dans `specs/001` » : vérifié, `specs/001` ne mentionne pas `OnCreateQuiz` (sans objet) ; (d) consigner la décision M-4 (réutilisation de `detail_species_count`, ou justification d'une clé `create_species_count` si l'utilisateur a exigé « sélectionnée ») ; (e) rappeler le point de reprise PLANT-35 (`OnSpeciesChanged`, destination de « Ajouter une espèce », validation appareil de la publication). *(plan §Ordre d'exécution ; checklist §4 ; M-1/M-3/M-4)*

- [ ] T415 [mobile] **Validation V1..V7 et clôture** : jouer le tableau du plan §Validation — (V1) anonyme : aucun FAB ; (V2) connecté : FAB au-dessus de la bottom bar, ouverture/fermeture (re-tap, hors-menu, retour système) ; (V3) option ⇒ formulaire, Explorer sélectionné ; retour ⇒ même position de liste ; succès non atteignable sur appareil (C-M3) ; (V4) Privé par défaut, bouton désactivé même avec un nom, aide visible ; (V5) « Ajouter une espèce » ⇒ snackbar ; « Annuler » ⇒ retour sans dialogue ; (V6) rotation : saisie conservée ; changement d'onglet puis retour ; (V7) TalkBack (chaque libellé de T409), thèmes clair/sombre, FR/EN, clavier ouvert. **Si aucun appareil n'est attaché, marquer bloquée — ne pas cocher.** Puis : cocher `checklists/requirements.md` (sections à cocher en implement), consigner §Implémentation (commits + SHAs, chiffres réels des gates, résultats V1..V7, écarts), rappeler les **conditions de merge** (aucune sans accord du lead, gates vertes, `/speckit.analyze` sans divergence critique/élevée) et l'**ordre de déploiement** : API 007 inchangée à l'exécution, SDK 0.6.0 **non publié** (consommé par `includeBuild`), publication du SDK toujours différée à la mise en production. `git add` par chemins explicites. *(plan §Validation/§Branche ; constitution)*

**Checkpoint final** : gates vertes (ou échec GBIF pré-existant identifié), V1..V7 faits ou explicitement bloqués, flow-backs et alignements consignés, aucun merge non décidé, aucun code de développement pour injecter des espèces (C-M3).

---

## Dependencies & Execution Order

- **Phase 1 (T400)** immédiate.
- **Phase 2** : T401 → T402 → T403 ; T404 est l'enregistrement Koin (repository puis ViewModel) et se joue **après T405**.
- **Phase 3** : T405 après T401 (types) ; T406 après T405 ; T404 après T405.
- **Phase 4** : T407 (i18n) peut se faire dès T400 (fichiers disjoints) ; T408 après T405 (état) et T407 (chaînes) ; T409 après T408 et T411 (il vérifie aussi le FAB) — peut être joué en fin de phase 5.
- **Phase 5** : T410 après T408 (route vers l'écran) ; T411 après T407 (chaînes du FAB et du menu) ; T412 après T410 **et** T411 (le FAB émet, le shell route).
- **Phase 6** : T413 après T406/T408/T410/T411/T412 ; T414 peut être rédigé dès que les décisions sont stables ; T415 en dernier.
- **Aucune dépendance à la branche api** : le contrat est déjà publié et le SDK 0.6.0 est consommé par `includeBuild` ; les deux tranches peuvent être mergées dans n'importe quel ordre.
- **PLANT-35** reprend T405 (`OnSpeciesChanged`), T408 (destination du bouton) et T415 (validation appareil de la publication).

## Implementation Strategy

- **Data d'abord, puis ViewModel, puis écran, puis FAB** (ordre du plan §Ordre d'exécution) : chaque lot laisse `:shared:testAndroidHostTest` vert ; un commit par lot (`feat(quiz-create): …`, `feat(explore): add the creation fab menu`).
- **Le parcours de succès n'est pas exerçable dans l'app** avant PLANT-35 (C-M3) : ne pas ajouter de bouton de développement, d'injection d'espèces ou de route cachée pour « tester » la publication ; la preuve est `MockEngine` + ViewModel.
- **Ne pas déborder** : pas de brouillon, pas d'option Amis, pas d'écran « Mes quiz », pas de refresh du feed, pas d'édition/suppression, pas de nouvelle dépendance, pas de migration Room.
- **i18n** : toute nouvelle chaîne va dans les trois dossiers dans le même commit ; les clés réutilisées (`detail_species_count`, `detail_coming_soon`, `favorites_cd_back`) ne sont pas dupliquées.

## Notes

- **C-M3 est tranché** : tests seuls, aucune injection d'espèces de développement ; la validation appareil de la publication est reportée à PLANT-35.
- **Aucun test Compose** dans le dépôt : FR-001/FR-002/FR-004/FR-006 (rendu) et FR-014 reposent sur V1..V5, V7 et la revue du diff ; FR-008 (navigation `popUpTo`) est prouvé par l'événement `Created` et revu dans le diff.
- **`MIN_SPECIES`** n'existe pas encore côté mobile : T401 l'introduit dans le domaine de la feature (miroir de l'API), pas dans un module partagé.
- **`Annuler` désactivé pendant l'envoi** est une exigence d'écran (T408), pas du ViewModel : `OnSubmit` reste protégé par `canSubmit`.
- Cette phase n'écrit **que** `tasks.md` et les lignes de statut/flow-back des plans ; aucune branche, aucun commit, aucune implémentation.

---

## Implémentation (branche `feat/007-creer-quiz`, 2026-12-11)

Branche locale créée depuis `main@2c6b3ec`, **non mergée, non poussée** (revue utilisateur). `git add` par chemins explicites.

### Commits

| Sha | Message | Tâches |
|---|---|---|
| `839d492` | `docs(007): add quiz creation spec, plan, checklist and tasks` | T400 |
| `3d5fa80` | `feat(quiz-create): create a quiz through the api` | T401–T406 |
| `c99ab82` | `feat(quiz-create): add the quiz creation screen` | T407, T408, T409 (écran), T410 (route, barre) |
| `89fa388` | `feat(explore): add the creation fab menu` | T409 (FAB), T410 (`AppShell`), T411, T412 |
| (ce commit) | `docs(007): record the mobile implementation and flow-back` | T413, T414 |

### Gates (commandes et chiffres réels, sur l'arbre complet)

| Commande | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest --tests "*QuizCreateRepositoryTest" --tests "*CreateQuizViewModelTest"` | 5 + 10 tests, 0 échec |
| `./gradlew :shared:testAndroidHostTest` | **BUILD SUCCESSFUL**, exit 0 ; **210 tests, 0 échec** (195 avant le lot + 15) |
| `./gradlew :shared:iosSimulatorArm64Test` | exit 1 ; 216 tests, **1 échec : `SharedCommonTest.gbifOccurrenceTest`** (`DarwinHttpRequestException`, appel réseau GBIF réel) |
| idem sur un worktree `main` (`--tests "*SharedCommonTest*"`) | **même échec reproduit** ⇒ préexistant, toléré (règle T413) ; worktree supprimé |
| `./gradlew :androidApp:assembleDebug` | **BUILD SUCCESSFUL**, exit 0 |

Aucune assertion existante modifiée ; aucune dépendance Gradle, aucune table/migration Room, aucune écriture de cache.

### Écarts par rapport aux tâches

- **T411, retour système** : aucune API de retour n'est commune aux deux cibles sans nouvelle dépendance (`ui-backhandler` n'est transitif que sur iOS, `activity-compose` que sur Android). Ajout de `core/ui/SystemBackHandler` (`expect`/`actual`) : Android ⇒ `androidx.activity.compose.BackHandler`, iOS ⇒ `androidx.compose.ui.backhandler.BackHandler`. Ce dernier est **déprécié** (avertissement de compilation iOS « Use NavigationEventHandler ») ; son remplaçant (`navigationevent-compose`) n'est pas sur le classpath iOS. À migrer quand il le sera.
- **T411, tap hors-menu** : couche transparente plein écran sous le menu ouvert (sans sémantique ; au lecteur d'écran, fermeture par le bouton ou le retour).
- **T405** : après un succès, `isSubmitting` **reste vrai** pour qu'un tap avant la navigation ne crée pas un second quiz.
- **T402** : `CancellationException` relancée explicitement (une annulation levée par le moteur ne déclenche pas `ensureActive`).
- **T408** : l'aide « 4 espèces minimum » est affichée au-dessus du bouton (une seule fois) et lue avec lui via `stateDescription` ; la section Espèces montre le compte (`detail_species_count`). Un `Unknown` affiche le message serveur.
- **T412** : `OnCreateQuiz` rejoint les actions de navigation ignorées du `FeedViewModel` (le `when` reste exhaustif).

### Ce qui reste — T415 (non jouée, aucun appareil piloté)

V1..V7 à valider par l'utilisateur sur appareil/émulateur : (V1) anonyme sans FAB ; (V2) FAB connecté au-dessus de la bottom bar, ouverture/fermeture par re-tap, hors-menu, retour système ; (V3) « Créer un quiz » ⇒ formulaire, Explorer sélectionné, retour ⇒ même position ; (V4) Privé par défaut, bouton désactivé même avec un nom, aide visible ; (V5) « Ajouter une espèce » ⇒ snackbar, « Annuler » ⇒ retour sans dialogue ; (V6) rotation, changement d'onglet ; (V7) TalkBack (libellés de T409), thèmes, FR/EN, clavier ouvert. La publication réelle (201 puis détail) n'est **pas** atteignable avant PLANT-35 (C-M3). SDK 0.6.0 non publié, consommé par `includeBuild`.

## Retours de revue d'implémentation — boucle 1 (2026-12-11)

| # | Retour | Traitement | Fichiers |
|---|---|---|---|
| 0 | Modifications de l'utilisateur, non commitées (rendu plus proche de la maquette) | **Reprises telles quelles** : rangées de visibilité en `ListItem` sur `surfaceContainer`, groupées dans un bloc arrondi 16 dp (coins de rangée 4 dp, écart 2 dp) ; titres de section en `primary`, décalés de 16 dp ; bouton « Ajouter une espèce » pleine largeur. Le titre local est remplacé par le composant partagé, avec le même style et le même décalage par défaut. | `features/quiz-create/presentation/CreateQuizScreen.kt` |
| 1 | « Annuler » et « Créer le quiz » sur une ligne, toujours visibles en bas | `ActionBar` : barre fixée en bas, superposée au contenu sur le dégradé du détail ; les deux boutons sur un `Row` en largeurs égales (« Créer le quiz » plein à gauche, « Annuler » contour à droite, comme dans la maquette) ; le message d'erreur reste au-dessus des boutons ; la colonne réserve la hauteur mesurée de la barre ; `imePadding` après `consumeWindowInsets(contentPadding)`, sinon la hauteur de la bottom bar du shell serait comptée deux fois clavier ouvert | `CreateQuizScreen.kt` |
| 2 | Aide de la section Espèces dans la section | « 4 espèces minimum » sous le titre Espèces, tant que le compte est inférieur à `MIN_SPECIES` ; plus de texte d'aide sous les boutons ; le bouton désactivé garde l'aide en `stateDescription` (lecteur d'écran) | `CreateQuizScreen.kt` |
| 3 | Compte d'espèces à droite du titre | slot `trailing` de `SectionTitle` avec `detail_species_count` (pluriel existant) | `CreateQuizScreen.kt` |
| 4 | Composant générique `SectionTitle` | `core/ui/components/SectionTitle.kt` (NOUVEAU), utilisé pour « Visibilité » et « Espèces ». Les autres textes de type titre (compte du détail, panneau « Informations », écran de debug) ne sont pas des titres de section : les migrer changerait leur rendu sans demande, donc ils ne changent pas. | `core/ui/components/SectionTitle.kt` |

i18n : aucun libellé nouveau ni modifié (réutilisation de `detail_species_count` et `create_species_min_hint`).
