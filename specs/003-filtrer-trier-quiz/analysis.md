# Analyse pré-implémentation — EXP-02B (tranche mobile)

**Date** : 2026-12-02 | **Phase** : `speckit-analyze` (lecture seule, zéro code, zéro commit) | **Sha audités** : `mobile` `main@cb08b31` (+ `shared/build.gradle.kts` modifié par l'utilisateur — **non touché** ; `specs/003-filtrer-trier-quiz/` non suivi), `api` `main@eda69bd` (SDK `api/sdk` 0.2.0) | **Documents lus** : `spec.md`, `research.md`, `data-model.md`, `contracts/api-contract.md`, `plan.md`, `tasks.md` (T180–T196), `quickstart.md`, `checklists/requirements.md` ; analyse miroir : `api/specs/EXP-02B-filtrer-trier-quiz/analysis.md`.

**Verdict : implémentable SOUS CONDITIONS.** Les points d'insertion existent et le motif de jeton (`SearchViewModel`) est transposable. Mais **3 écarts de gravité haute** (§0) : une validation « sur la version publiée » irréalisable avec la configuration Gradle actuelle, un blocage de pagination latent dans `FeedViewModel`, et un affichage silencieusement périmé quand un rechargement échoue alors que la liste est conservée (M13).

Légende : ✅ conforme · ⚠️ écart · 🔴 haute · 🟠 moyenne · 🟡 faible.

## 0. Synthèse des écarts

| # | Gravité | Sujet | Tâche(s) | Résumé |
|---|---|---|---|---|
| M1 | 🔴 | « Version publiée » inatteignable par le build mobile | T180, T193, T194, T196 | `settings.gradle.kts:41` `includeBuild("../api/sdk")` est **permanent et versionné** : le module `org.plantaludum:plantaludum-api-kotlin-sdk` est **toujours substitué** par les sources locales, quelle que soit la version du catalogue ; et le seul dépôt Maven déclaré (`:27-34`) est `plantaludum/gbif-api-kotlin-sdk`, alors que le SDK Plantaludum est publié sur `plantaludum/api`. La validation « finale sur la 0.3.0 publiée » ne peut pas avoir lieu telle qu'écrite. |
| M2 | 🔴 | `isLoadingMore` jamais remis à faux au rechargement | T184, T186 | `FeedViewModel.loadFirstPage` (`:58-72`) n'écrit pas `isLoadingMore` et `applyFirstPage` (`:74-88`) non plus ; annuler un `loadNextPage` en vol (`:93-103`, sans `finally`) laisse `isLoadingMore = true` ⇒ la garde `:92` **bloque la pagination** de la nouvelle vue. |
| M3 | 🔴 | Rechargement échoué + liste conservée = erreur invisible | T184, T189 | L'écran n'affiche l'erreur que si `state.error != null && state.quizzes.isEmpty()` (`FeedScreen.kt:162`). Avec M13 (liste conservée pendant le rechargement), un échec laisse l'**ancienne liste** sous le **nouveau** filtre : mélange silencieux (FR-008 « aucun mélange »). |
| M4 | 🟠 | `canFilterMine` doit dépendre de `subject`, pas du profil | T180, T184 | `UserProfile.subject` est `String?` (`UserProfile.kt:14`). Un profil connecté sans `sub` enverrait `author = null` ⇒ « Mes quiz » = tous les communautaires. |
| M5 | 🟠 | « Sans modification d'assertion » : signatures de test | T181, T187 | `SearchRemoteDataSourceTest.kt` appelle `PlantaludumSearchQuizRemoteDataSource(client).searchQuizzes("pres", 0, 20)` ; la nouvelle signature (`name?, filters, authorId?, page, size`) modifie l'**appel**, pas seulement la construction. 6 constructions `SearchViewModel(repo)` et la construction `FeedViewModel(repo, profile)` changent. |
| M6 | 🟡 | États vide/erreur : composants sans slot d'action | T189 | `MessageState` (`FeedScreen.kt:224`) est privé et sans bouton ; `ErrorState` (`:236`) n'offre que « Réessayer ». |
| M7 | 🟡 | Divers | — | arbre non « propre » (préalable), nommage `FeedFilters` existant, première ressource plurielle, `values` = copie EN. |

## 1. FeedScreen / SearchScreen / ViewModels (point 6)

**FeedViewModel** (`features/explore/presentation/feed/FeedViewModel.kt`)
- ✅ Constat : pas de jeton ; garde `if (loadJob?.isActive == true) return` (`:59`) ; `loadNextPage` (`:90-104`) écrase `loadJob` sans garde de job ; `observeProfile()` (`:121-123`) copie le profil dans `FeedState.profile` (`FeedState.kt:26`) ⇒ **M14 conforme** (`FeedViewModel` observe déjà `ProfileSource`, `SearchViewModel` non — `ProfileSource` est un `StateFlow<UserProfile?>`, `ProfileSource.kt:9`, alimenté par `SessionRepository.kt:41`).
- ✅ État réel : `FeedState` = `isLoading`/`isLoadingMore`/`error`/`loadMoreError`/`hasLoaded`/`page`/`totalPages`/`endReached`/`isFromCache`/`profile` (pas de `isRefreshing`) ⇒ **M13 conforme** à la description du plan.
- ✅ Modèle à reproduire : `SearchViewModel` — `requestToken` `:45`, bump à chaque changement `:63`/`:96`, application conditionnelle `:114` et `:151`, annulation de `debounceJob`/`searchJob` `:59-62`.
- 🔴 **M2** : `SearchViewModel.searchFirstPage` remet explicitement `isLoadingMore = false` (`:102`) ; `FeedViewModel.loadFirstPage` **non** (`:61` : `isLoading = true, error = null, loadMoreError = false`). Scénario : l'utilisateur défile (`loadNextPage` en vol, `isLoadingMore = true`), change de tri ⇒ T184 annule `loadJob` ⇒ la coroutine n'atteint ni `applyNextPage` ni `onError` ⇒ drapeau coincé ⇒ `loadNextPage` retourne immédiatement (`:92`) pour toute la vue. **À mettre dans T184** : `reloadFirstPage` remet `isLoadingMore = false` (et `loadMoreError = false`), + test (`FeedViewModelFilterTest` : « changement pendant un `loadMore` en vol ⇒ la pagination reprend »).
- 🔴 **M3** : dans `loadFirstPage`/`onError` (`:65-69`), l'échec écrit `error`/`hasLoaded` mais **conserve** `quizzes`. `FeedScreen.kt:158-169` : `isLoading && quizzes.isEmpty()` → `LoadingState` ; `error != null && quizzes.isEmpty()` → `ErrorState` ; sinon **LazyColumn** de l'ancienne liste. Avec M13, un rechargement filtré qui échoue (hors ligne — V8) montre les anciens quiz sous la pastille du nouveau filtre, sans erreur. **À trancher en T184/T189** : (a) vider `quizzes` à l'échec d'un rechargement **déclenché par filtre** (⇒ `ErrorState` + « Voir tous les quiz »), ou (b) bandeau d'erreur au-dessus de la liste conservée. **Reco (a)** (cohérent avec V8) ; tester dans `FeedViewModelFilterTest`.
- 🟠 **M4** : `canFilterMine` ⇒ `profile?.subject != null`, et la réconciliation « `MINE` + sujet nul ⇒ `ALL` + rechargement » (plan §B : « profil nul ») doit porter sur `subject`. Test : profil sans `sub`.
- ✅ Réconciliation sur déconnexion : `profile` ne passe à `null` que sur changement de session (flux d'état) ; pas de clignotement `null` attendu hors login/logout — mais déclencher le rechargement **uniquement** quand `MINE` est actif **et** `subject` devient nul (pas à chaque émission), sinon rechargement parasite à chaque rafraîchissement de profil.
- ✅ Insertions UI : `LargeTopAppBar.actions` `FeedScreen.kt:139-148` (l'`AvatarButton` y est conditionné par `state.profile != null`) ; `listState` **hoisté** `:101` donc `scrollToItem(0)` reste valide même quand le `LazyColumn` quitte la composition (états Loading/Error/Empty `:158-170`) ; `FeedFilters()` `:175` = segments de contenu inertes (`:307-342`) — **collision de nommage** avec le futur `QuizFilters`/`FeedFilters` de l'état : prévoir des noms distincts (🟡).
- 🟡 **M6** : états vides/erreurs : `MessageState(message)` privé sans action ; vide filtré (`feed_filtered_empty`) + « Réinitialiser » et erreur filtrée + « Voir tous les quiz » exigent d'étendre `MessageState`/`ErrorState` (paramètre `action`). Le plan dit « composant EXP-01 réutilisé » (D5) : réutilisé **après** extension minimale.

**SearchViewModel / SearchScreen**
- ✅ `SearchScreen.kt:239-246` : `IconButton(onClick = {}, enabled = false)` + `search_cd_filter` (importé `:62`, utilisé `:242` seulement) ⇒ suppression de la clé (T190) **sans autre référence**. La rangée est dans un composable à signature `query`/`onQueryChange` : y faire passer `filters`/callbacks.
- ✅ `onQueryChange` (`:55-92`) remet à zéro la liste par `copy` — les filtres, stockés dans un champ distinct de `SearchState`, **survivent** (D3) tant que le `copy` n'écrase pas le champ ✅ ; branche terme < 2 (`:65-84`) = mémorisation seule ✅.
- ✅ `searchFirstPage` (`:94-124`) vide la liste (`quizzes = emptyList()` `:100`) : en Rechercher le « pas de flash blanc » (M13) ne s'applique pas (M13 ne vise que Feed) — cohérent avec le plan.
- ⚠️ `SearchViewModel(repo)` est construit **6 fois** dans `SearchViewModelTest.kt:98,110,123,136,151,174` (et un `FakeSearchRepository` `:57` à la signature `searchQuizzes(name, page, size)`) ; `FeedViewModelTest` construit `FeedViewModel(repo, FakeProfileSource())` (`:~76`) avec `FakeQuizRepository.getQuizzes(page, size)`. Ces tests restent **verts sans modification d'assertion**, mais la **construction** et la **signature des fakes** changent (M5).
- ✅ **V13 / `saveState`** : `AppNavigationBar.kt:19-23` — `popUpTo(startDestination){ saveState = true }; launchSingleTop; restoreState = true` ⇒ les `ViewModel` des entrées sauvegardées survivent au changement d'onglet (Explorer est la destination de départ, jamais dépilée ; Recherche est sauvegardée/restaurée). `navigateToTab` est une extension **publique** (`:19`) ⇒ l'action « Voir tous les quiz » de Rechercher (M1 du plan) peut l'appeler depuis l'écran. Perte des filtres à la mort du processus = comportement D8 voulu.

## 2. Data, Room, i18n (point 7)

- ✅ `SearchQuizRemoteDataSource.kt:15-49` : généralisable tel que prévu (appel unique `apiClient.quizzes.searchQuizzes(name, page, size, includeTaxon, includeTaxonPreview)` + mapping `QuizPageDto`). Aujourd'hui `sort` n'est **pas** passé ⇒ le SDK 0.2.0 envoie `sort=CREATED_AT` et `direction=DESC` par défaut (`QuizzesApi.kt`, signature générée). En 0.3.0, `sort` devient `null` par défaut (défaut retiré côté API) ; `direction` reste `DESC` ⇒ **toujours envoyée** (conforme au contrat : `direction` ignoré sans `sort`, côté API). RELEVANCE ⇒ ne pas passer `sort` ✅ (`SortSearchQuizzes? = null`).
- ✅ Mapper : `QuizMapper.toQuiz` ne lit pas `type` (`rg "\.Type|USER_REGISTERED" commonMain` : seul `previewType` média) ⇒ **aucun `when` exhaustif** cassé par `EDITORIAL` ; les tests utilisent `QuizDtoOut.Type.USER_REGISTERED` (`QuizCacheTest.kt:203`, `SearchRepositoryNoCacheTest.kt:42`) qui existe toujours en 0.3.0.
- ✅ **Room / cache feed isolé** : seules `DefaultQuizRepository.getQuizzes` (écrit `replaceFeed` et lit `getCachedQuizzes` en repli réseau, `DefaultQuizRepository.kt`) touche `QuizLocalDataSource`. Un `DefaultFilteredQuizRepository` **sans** `QuizLocalDataSource` en constructeur rend l'isolation **structurelle** (rien à faire de plus que le test T183) ; `TaxonMetadataResolver` ne fait que **lire** le cache (KDoc : « The cache is only read here ») ✅. Garde à poser côté ViewModel : ne jamais appeler `QuizRepository` en vue filtrée, ne jamais mettre `isFromCache` à vrai (plan ✅). Un point d'attention : au retour à la vue par défaut (reset), `DefaultQuizRepository` repart en page 0 et **remplace** le cache feed (comportement EXP-01 normal) — pas de contamination par la vue filtrée.
- ✅ **i18n** : 3 dossiers `composeResources/values`, `values-en`, `values-fr` (`strings.xml`, **47 `<string>` chacun**). `values` (défaut) est une **copie** de l'EN : les trois fichiers doivent rester synchronisés (SC-006). **Aucun `<plurals>` n'existe encore** : `filters_cd_active_count` est le premier ; Compose Multiplatform `1.11.1` (`libs.versions.toml:13`) fournit `Res.plurals.*` + `pluralStringResource`. FR : `one` couvre 0 et 1 (« 0 actif »/« 1 actif »), `other` ⇒ « %d actifs » ✅ (M8).
- 🟡 `ModalBottomSheet` : disponible dans M3 `1.11.0-alpha07` (`libs.versions.toml:48`/`material3`) ; `Lucide.Filter` déjà importé (`SearchScreen.kt`), `BadgedBox` standard.

## 3. SDK 0.3.0 côté mobile (point 8)

- Faits : `gradle/libs.versions.toml:20` `plantaludum-apiSdk = "0.2.0"` ; `:97` module `org.plantaludum:plantaludum-api-kotlin-sdk` ; `settings.gradle.kts:41` `includeBuild("../api/sdk")` (tracké, non modifié par l'utilisateur ; seul `shared/build.gradle.kts` l'est) ; dépôts `settings.gradle.kts:20-34` : google, mavenCentral et **`maven.pkg.github.com/plantaludum/gbif-api-kotlin-sdk`** uniquement. Précision vs brief : le SDK GBIF consommé est **0.1.2** (`plantaludum-gbifSdk`, `libs.versions.toml:21`) et **n'est pas concerné** ; le SDK touché est `api/sdk` (Plantaludum API), publié sur `plantaludum/api` (`api/sdk/build.gradle.kts` bloc `publishing`).
- 🔴 **M1** : une dépendance de composite build **substitue** `group:name` quelle que soit la version demandée. Conséquences : (1) le bump `0.3.0` de T180 est **cosmétique** tant que `includeBuild` est actif (utile surtout pour la validité du catalogue et le futur retrait) ; (2) T180 « le SDK 0.3.0 local sert via `includeBuild` » est exact — le SDK local (`0.2.0` dans `sdk/build.gradle.kts` jusqu'à T177) est substitué sans contrôle de version ✅ ; (3) **la validation « sur la version publiée »** (plan §Ordre d'exécution 6, T193/T194, T196, constitution) **ne peut pas se produire** : il faudrait désactiver l'`includeBuild` **et** déclarer le dépôt `https://maven.pkg.github.com/plantaludum/api` (+ identifiants `gpr.user`/`gpr.key`) dans `settings.gradle.kts` — modification d'un fichier tracké non prévue par le plan.
  **Proposition au lead** : ajouter à T193 une sous-étape « build contre l'artefact publié » : soit rendre l'`includeBuild` conditionnel (`-PusePublishedSdk`) **et** ajouter le dépôt `plantaludum/api`, soit consigner explicitement que « publié » = « construit depuis `api/sdk` au tag `sdk-v0.3.0` ». À décider **avant** T193.
- ✅ Le bump suit le motif habituel (commit `build(deps): bump plantaludum api sdk to 0.3.0`, T183). Ordre : le SDK local doit contenir `EDITORIAL`/`POPULARITY`/`PLANT_COUNT` **avant** T181 (sinon `TypeSearchQuizzes.EDITORIAL` n'existe pas) ⇒ dépendance sur **api T177** (régénération) et non seulement « T160–T170 » comme écrit en T180.

## 4. Granularité T180–T196 — signalements (sans réécriture)

| Tâche | Verdict | Signalement |
|---|---|---|
| Préalable | 🟡 | « arbre propre » faux : `shared/build.gradle.kts` modifié (utilisateur) + `specs/` non suivi. `git switch -c` conserve les modifications locales ; committer `specs/` **par chemins explicites** (déjà exigé en T191). |
| T180 | ⚠️ | Dépendance réelle = **api T177** (SDK régénéré localement) ; M1 ; M4 (`canFilterMine` sur `subject`). `QuizFiltersTest` réalisable (domaine pur). |
| T181 | ⚠️ | Réalisable. M5 : `SearchRemoteDataSourceTest` change d'appel (assertions identiques). Option moins coûteuse (C-M2 inverse) : garder `SearchQuizRemoteDataSource` comme façade de délégation. Retirer le KDoc « substring » (`SearchQuizRemoteDataSource.kt:12-13`) ✅ prévu. |
| T182 | ✅ | Motif `SearchRepositoryNoCacheTest` existant (`DefaultSearchQuizRepository` construit à `:114`) ; ajouter `filters`/`authorId` aux fakes. |
| T183 | ✅ | `MockEngine` déjà utilisé (`SearchRemoteDataSourceTest`) ; pour « chaque origine × tri » attention : `direction` est **toujours** présent dans la requête (`DESC`), ne pas asserter son absence. |
| T184 | 🔴 | M2 (reset `isLoadingMore`), M3 (échec avec liste conservée), M4 ; garder le comportement de `retry()` (`:49-56`) et les tests existants `errorThenRetryRecovers`/`loadMoreErrorKeepsTheListAndRetries` (`FeedViewModelTest:107,147`) verts. |
| T185 | ✅ | Réalisable ; injecter `ProfileSource` (Koin `viewModelOf` résout — `SearchModule.kt:17`) ; 6 constructions de test à adapter (M5). |
| T186 | ✅ | `StandardTestDispatcher` + `CompletableDeferred` déjà utilisés (`FeedViewModelTest:37-62`) : motif directement réutilisable pour « dernière réponse seule ». |
| T187 | ⚠️ | M5 : « adaptations de construction seules » ⇒ aussi **signatures de fakes et d'appel** (`getQuizzes`, `searchQuizzes`, `searchQuizzes` du data source). Assertions inchangées : tenable. |
| T188 | ✅ | `Modifier.selectableGroup()` + `Role.RadioButton` standard ; réutiliser le motif `semantics { role = Role.RadioButton }` de `FeedScreen.kt:331`. |
| T189 | ⚠️ | M3, M6 ; `FeedFilters` (nom existant) ; l'`AvatarButton` conditionnel `:140` : placer reset/filtre **hors** de ce `if`. « Réinitialiser » dans la barre : `LargeTopAppBar` replie le titre mais conserve `actions` ✅. |
| T190 | ✅ | 3 fichiers à 47 clés ; premier `<plurals>` ; supprimer `search_cd_filter` dans les 3 (`values:48`, `values-en:49`, `values-fr:49`) **et** l'import `SearchScreen.kt:62`. |
| T191 | ✅ | Preuve FR-016 par `git diff --stat` : aucun des fichiers de carte n'est dans le périmètre prévu (`QuizCard.kt`, `SpeciesCard.kt`, `QuizMapper.kt`) ✅ ; `git status` : `M shared/build.gradle.kts` confirmé présent. |
| T192 | ✅ | déjà fait. |
| T193/T194 | 🔴 | M1 ; prérequis API 8081 relancée (`mvn -DskipTests install`) — le mobile pointe `API_BASE_URL` `10.0.2.2:8081` (`shared/build.gradle.kts` buildkonfig dev) ✅ cohérent avec le port du plan. |
| T195 | ✅ | Chemins cibles existent (`specs/001-parcourir-quiz-disponibles/`, `specs/002-rechercher-quiz/`). |
| T196 | ✅ | Doit précéder la publication (api T178) ; à relier à M1 (nature de la « publication » pour le build mobile). |

## 5. Risques (gravité / atténuation)

| Risque | Gravité | Atténuation |
|---|---|---|
| M1 — validation sur artefact publié impossible | 🔴 | Décider avant T193 (§3) ; à défaut consigner que la validation s'est faite sur `includeBuild` au tag `sdk-v0.3.0`. |
| M2 — pagination bloquée après annulation | 🔴 | Reset `isLoadingMore`/`loadMoreError` dans `reloadFirstPage` + test. |
| M3 — liste périmée sous nouveau filtre après échec | 🔴 | Vider la liste à l'échec d'un rechargement déclenché par filtre (reco) ou bandeau ; test + V8. |
| M4 — « Mes quiz » sans `sub` | 🟠 | `canFilterMine = profile?.subject != null` ; réconciliation sur `subject`. |
| Rechargement parasite à chaque émission de profil | 🟠 | Ne réagir qu'au passage `subject != null → null` quand `MINE` est actif. |
| Ordre de dépendance SDK (T180 avant api T177) | 🟠 | Corriger la dépendance : SDK local régénéré (api T177) requis avant T181. |
| Fakes/constructions de tests | 🟡 | Lister dans le commit (adaptations de construction) ; aucune assertion modifiée. |
| Retention V13 | 🟡 | ✅ `saveState` ; tester manuellement (changement d'onglet), pas de test unitaire possible côté ViewModel. |
| Résidus visuels : `FeedFilters` homonyme | 🟡 | Nommer le nouvel état/composants `QuizFilter*` (déjà le cas dans `plan.md` pour les composables). |

## 6. Préalables d'implémentation

1. Tranche API locale verte **et SDK régénéré localement (api T177)** ; vérifier `includeBuild("../api/sdk")` actif (par défaut oui).
2. Trancher M1 (mode de « validation sur version publiée ») avant T193.
3. T184 : spécifier le comportement d'échec en rechargement filtré (M3) et le reset des drapeaux (M2) **avant** d'écrire les tests T186.
4. T180 : `canFilterMine` sur `subject` (M4).
5. `git add` par chemins explicites exclusivement ; ne pas indexer `shared/build.gradle.kts`.
6. Instance API 8081 : `mvn -DskipTests install` + relance + `curl /actuator/health` avant V1–V14.

## 7. Leçon

**Une dépendance « versionnée » dans un catalogue n'est pas forcément ce qui est compilé.** Avec `includeBuild` permanent, la ligne `plantaludum-apiSdk = "0.x"` ne reflète pas l'artefact réellement testé : la promesse constitutionnelle « valider sur la version publiée » devient invérifiable sans geste explicite. Règle : toute validation qui invoque une **version publiée** nomme la **commande qui force sa résolution** (ou documente son impossibilité), et tout état « conservé à l'écran » (M13) définit en même temps son comportement **d'échec** : conserver sans dire quoi faire quand le rechargement échoue crée un état périmé silencieux.
