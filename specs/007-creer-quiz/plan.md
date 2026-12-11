# Implementation Plan: 007-creer-quiz — FAB menu et formulaire « Créer un quiz » (mobile)

**Branch**: `feat/007-creer-quiz` (à créer en implement, depuis `main@2c6b3ec`) | **Date**: 2026-12-11 | **Statut**: **Approuvé le 2026-12-11** | **Spec**: [spec.md](./spec.md) | **Tranche API**: `api/specs/007-creer-quiz/plan.md`

## Summary

Un FAB menu à une option sur Explorer (connecté seulement) ouvre `CreateQuizRoute` : nom, visibilité Public/Privé (défaut Privé), section Espèces en attente de PLANT-35, « Créer le quiz » / « Annuler ». La soumission appelle `QuizzesApi.createQuiz` puis ouvre le détail du quiz créé. **Tant que PLANT-35 n'est pas livré, le bouton reste désactivé dans l'app** : soumission et navigation de succès sont prouvées par les tests seuls. Aucune nouvelle dépendance, aucune migration Room.

## Technical Context

**Language/Version**: Kotlin 2.4.0 Multiplatform, Compose Multiplatform 1.11.1, Material 3 `1.11.0-alpha07`, Koin, Ktor 3.5.0, navigation-compose 2.9.2.
**Primary Dependencies**: `plantaludum-api-kotlin-sdk` **0.6.0** (déjà déclaré ; `includeBuild("../api/sdk")`), `icons-lucide`.
**Storage**: aucune écriture.
**Testing**: `commonTest` (fakes, Ktor `MockEngine`, `kotlinx-coroutines-test`) ; pas de test d'UI Compose dans le dépôt.
**Constraints**: appels via le SDK ; i18n `values`/`values-en`/`values-fr` ; tout le code en `commonMain`.

## Constitution Check

| Gate | Statut |
|---|---|
| Chaîne Spec Kit | PASS — specify + décisions ; plan écrit ; checklist, tasks, analyze à suivre |
| SDK généré via la couche data ; version publiée | PASS **avec réserve** — 0.6.0 via `includeBuild` ; publication toujours différée (décision du 2026-12-09, plan 006) |
| Cache et persistance | PASS — aucune écriture |
| i18n 3 dossiers | PASS — §F |
| États d'écran | PASS — saisie, soumission, succès, erreurs, retour, accessibilité ; pas d'état loading/vide (formulaire sans chargement) |
| Figma `0:1` | PASS — `522:8044`, `469:6116` ; écarts consignés dans la spec |
| Tests et gates | PASS — §G |
| Périmètre MVP | PASS — création privée par défaut, Amis non exposé |

## Couverture des FR

| FR | Comment | § |
|---|---|---|
| FR-001 FAB menu | `CreationFabMenu`, `FeedScreen` | A |
| FR-002 navigation | `FeedAction.OnCreateQuiz`, `CreateQuizRoute`, `AppShell` | A, B |
| FR-003 nom | `CreateQuizViewModel`, `CreateQuizScreen` | D, E |
| FR-004 visibilité | `QuizVisibilityChoice` | C, E |
| FR-005 bouton désactivé | `CreateQuizState.canSubmit` | D |
| FR-006 espèces | section placeholder, `OnAddSpeciesClick` | D, E |
| FR-007 soumission | `DefaultQuizCreateRepository` | C, D |
| FR-008 succès | événement `Created`, `popUpTo` | B, D |
| FR-009 | *retirée* avec le segment « Identification » (D4) | — |
| FR-010 visibilité serveur | aucun code | — |
| FR-011 états | `CreateQuizState` | D, E |
| FR-012 i18n, accessibilité | | F |
| FR-013 aucune écriture cache | aucun DAO injecté | C |
| FR-014 sortie sans dialogue | `OnCancel`, retour système | B |

## Project Structure

```text
shared/src/commonMain/kotlin/org/plantaludum/mobileapp/
├── features/quiz-create/domain/QuizCreateRepository.kt           # NOUVEAU (interface, visibilité, erreurs, MIN_SPECIES)
├── features/quiz-create/data/DefaultQuizCreateRepository.kt      # NOUVEAU
├── features/quiz-create/presentation/{CreateQuizState,CreateQuizViewModel,CreateQuizScreen}.kt  # NOUVEAU
├── features/quiz-create/di/QuizCreateModule.kt                   # NOUVEAU
├── core/di/initKoin.kt                                           # + quizCreateModule
├── features/explore/presentation/feed/components/CreationFabMenu.kt  # NOUVEAU
├── features/explore/presentation/feed/{FeedScreen,FeedViewModel}.kt  # FAB, routage OnCreateQuiz
└── app/shell/{AppShell,AppNavigationBar,TopLevelDestination}.kt  # CreateQuizRoute
shared/src/commonMain/composeResources/values{,-en,-fr}/strings.xml
shared/src/commonTest/kotlin/…/features/quiz-create/{QuizCreateRepositoryTest,CreateQuizViewModelTest}.kt  # NOUVEAU
```

## Design

### A. FAB menu (FR-001, FR-002)

- Composants Material 3 `FloatingActionButtonMenu` + `ToggleFloatingActionButton` + `FloatingActionButtonMenuItem` (présents dans la version utilisée, `@ExperimentalMaterial3ExpressiveApi` déjà employé dans le dépôt) : leurs états fermé/ouvert correspondent à la maquette (`primary-container` coins 16 → `primary` rond). Icônes `Lucide.Plus` / `Lucide.X`.
- Posé en surimpression bas-droite du contenu de `FeedScreen` (le composant porte ses propres marges), rendu **seulement si `state.profile != null`**. Il couvre les états liste, chargement, erreur et vide.
- Ouvert/fermé : `rememberSaveable` local. Fermeture : re-tap, tap hors-menu (zone transparente), retour système, choix de l'option.
- `LazyColumn` du feed : marge basse suffisante pour que le FAB ne masque pas le cœur de la dernière carte.
- `FeedScreenRoot` route `FeedAction.OnCreateQuiz` vers `onCreateQuizClick` ; la branche `Logger.i` du `FeedViewModel` rejoint les actions de navigation.

### B. Navigation (FR-002, FR-008, FR-014)

- `@Serializable data object CreateQuizRoute` ; `AppNavigationBar` garde Explorer sélectionné (même condition que `FavoritesRoute`).
- Succès : `navigate(QuizDetailRoute(id, DetailOrigin.Explore)) { popUpTo<CreateQuizRoute> { inclusive = true } }` ⇒ le retour depuis le détail mène au feed.
- « Annuler », flèche et retour système : `popBackStack()`, sans dialogue.
- Le feed n'est pas rechargé : un quiz public y apparaît à son prochain chargement.

### C. Domaine et data (FR-007, FR-013)

- `enum class QuizVisibilityChoice { Public, Private }` → `CreateQuizDtoIn.Visibility.GLOBAL` / `PRIVATE` : `FRIEND`/`UNLISTED` impossibles à envoyer.
- `QuizCreateRepository.create(name, visibility, taxonIds): Result<String, QuizCreateError>` (id du quiz créé). `QuizCreateError` : `Network`, `Server`, `Validation` (400), `Auth` (401/403), `Unknown`.
- `DefaultQuizCreateRepository(apiClient)` : `apiClient.quizzes.createQuiz(...)` ; **lit le statut HTTP** (`safeCall` confond 400/401/403 en `UNKNOWN`, précédent `QuizDetailRemoteDataSource`) ; `observationIds` vides ; `CancellationException` relancée. Pas de data source séparée : le repository n'aurait rien à y ajouter.

### D. ViewModel et état (FR-003, FR-005, FR-006, FR-008, FR-011)

- `CreateQuizState(name = "", visibility = Private, taxonIds = emptyList(), isSubmitting = false, error: QuizCreateError? = null)` ; `canSubmit = name.isNotBlank() && taxonIds.size >= MIN_SPECIES && !isSubmitting`.
- Actions : `OnNameChange`, `OnVisibilityChange`, `OnSpeciesChanged(taxonIds)`, `OnAddSpeciesClick`, `OnSubmit`, `OnBack`.
- `OnSpeciesChanged` est le **point de retour de PLANT-35** ; dans ce lot, seuls les tests l'émettent.
- Événements (`Channel`, motif détail) : `ShowComingSoon` (« Ajouter une espèce »), `Created(quizId)`.
- `OnSubmit` : ignoré si `!canSubmit` (anti double-tap) ; nom envoyé après `trim()` ; toute modification du formulaire efface l'erreur ; nouvel essai = le même bouton.

### E. Écran (FR-003, FR-004, FR-006, FR-011)

`Scaffold` + `TopAppBar` small (retour) + `SnackbarHost` ; colonne défilante : `OutlinedTextField` une ligne ; section « Visibilité » : `SectionTitle` (`core/ui/components`) puis deux `ListItem` radio sur `surfaceContainer`, groupés dans un bloc arrondi (16 dp dehors, 4 dp dedans, 2 dp d'écart ; `Modifier.selectable`, rôle `RadioButton`, libellé + description) ; section « Espèces » : `SectionTitle` avec le **compte à droite** (`detail_species_count`), aide « 4 espèces minimum » **dans la section** tant que le compte est insuffisant, bouton « Ajouter une espèce » pleine largeur. **Barre d'actions fixée en bas**, superposée au contenu sur le dégradé du détail : message d'erreur éventuel, puis **« Créer le quiz » et « Annuler » sur une seule ligne** (largeurs égales ; indicateur de progression pendant l'envoi ; « Annuler » désactivé pendant l'envoi). La colonne réserve la hauteur mesurée de la barre. `imePadding` sur l'écran, après `consumeWindowInsets(contentPadding)` pour ne pas compter deux fois la bottom bar du shell.

*Révisé après la revue d'implémentation, boucle 1 (2026-12-11) : barre d'actions sur une ligne et toujours visible, aide dans la section Espèces, compte dans le titre, `SectionTitle` partagé.*

### F. i18n et accessibilité (FR-012)

Clés dans les 3 dossiers : `create_fab_cd_open`, `create_fab_cd_close`, `create_menu_quiz`, `create_screen_title`, `create_name_label`, `create_visibility_title`, `create_visibility_public`, `create_visibility_public_desc`, `create_visibility_private`, `create_visibility_private_desc`, `create_species_title`, `create_species_add`, `create_species_min_hint`, `create_action_publish`, `create_action_cancel`, `create_publishing`, `create_error_network`, `create_error_server`, `create_error_validation`, `create_error_auth`. Réutilisées : `detail_species_count` (compte — **pas de `create_species_count`**, doublon de pluriel, checklist M-4), `detail_coming_soon`, `favorites_cd_back`. Description du FAB selon son état ; l'aide « 4 espèces minimum » explique le bouton désactivé au lecteur d'écran.

### G. Tests et gates

| Test | Cas |
|---|---|
| `QuizCreateRepositoryTest` (`MockEngine`) | `POST /api/v1/quizzes` et corps (nom, `GLOBAL`/`PRIVATE`, espèces) ; 201 ⇒ id ; 400, 401, 403, 5xx, exception réseau |
| `CreateQuizViewModelTest` | état initial (Privé, désactivé) ; nom blanc ; 3 puis 4 espèces ; `trim` ; une seule requête en double-tap ; succès ⇒ un événement `Created` ; chaque erreur conserve la saisie et permet un nouvel essai ; `OnAddSpeciesClick` ⇒ `ShowComingSoon` |
| Non-régression | `FeedViewModelTest`, `DetailOriginTest` inchangés |

Gates : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (commun touché), `./gradlew :androidApp:assembleDebug` avant merge.

## Validation sur appareil

| # | Scénario |
|---|---|
| V1 | Anonyme : aucun FAB |
| V2 | Connecté : FAB au-dessus de la bottom bar ; ouverture, fermeture (re-tap, hors-menu, retour système) |
| V3 | « Créer un quiz » ⇒ formulaire, Explorer sélectionné ; retour ⇒ même position de liste |
| V4 | Privé par défaut ; bouton désactivé même avec un nom ; aide visible |
| V5 | « Ajouter une espèce » ⇒ snackbar ; « Annuler » ⇒ retour sans dialogue |
| V6 | Rotation : saisie conservée ; changement d'onglet puis retour |
| V7 | TalkBack, thèmes clair/sombre, FR/EN, clavier ouvert |

La publication réelle (201 puis détail) **n'est pas validable sur appareil** avant PLANT-35.

## Risques

| Risque | Mitigation |
|---|---|
| Parcours de succès jamais exercé de bout en bout dans l'app | tests `MockEngine` + ViewModel, contrat figé côté api ; validation sur appareil reportée à PLANT-35 |
| Navigation après succès (`popUpTo`) non testée automatiquement | revue du diff ; à rejouer avec PLANT-35 |
| `POST` non idempotent, nom non unique : un nouvel essai après timeout peut créer un doublon | accepté pour le MVP ; à reconsidérer quand le parcours devient atteignable |
| Retour système pendant l'envoi : le quiz peut être créé sans retour visible | « Annuler » désactivé pendant l'envoi ; reste accepté |
| API FAB menu `Experimental` | isolée dans `CreationFabMenu` |
| Retour système/tap hors-menu non fournis par le composant | à câbler ; vérifier l'API de retour disponible en `commonMain` à l'implémentation |

## Branche et commits

`feat/007-creer-quiz`. Commits : `feat(quiz-create): create a quiz through the api` ; `feat(quiz-create): add the quiz creation screen` ; `feat(explore): add the creation fab menu` ; `docs(007): …`. `git add` par chemins explicites ; aucun commit sans gate verte.

## Ordre d'exécution

1. Domaine, repository, tests `MockEngine`.
2. ViewModel et tests.
3. Écran, chaînes, route.
4. FAB menu et routage depuis le feed.
5. Gates, validation V1..V7, flow-back (`FeedAction.OnCreateQuiz` désormais émis et routé ; `specs/001` ne mentionne pas `OnCreateQuiz`, rien à y faire ; PLANT-35 reprend `007`).

Indépendant de la branche API : aucun changement serveur n'est attendu.

## Hors périmètre

Sélection d'espèces (PLANT-35/63) ; « Identification » ; « Mes quiz » / onglet « Créés » (épic Profil — PLANT-30 reste partiellement ouvert) ; brouillon ; Amis / non répertorié ; édition, suppression ; refresh du feed ; offline ; iPad/paysage.

## Choix contestables — à valider en revue de plan

- **C-M1** : composants Material 3 expressifs pour le FAB menu plutôt qu'un menu maison.
- **C-M2** : repository seul, sans data source distante séparée.
- **C-M3** : aucun moyen de développement pour injecter 4 espèces dans l'app ; la publication attend PLANT-35 pour être essayée.
