# Feature Specification: 007-creer-quiz — Créer un quiz : FAB menu, formulaire « Créer un quiz », publication (mobile)

**Feature Branch**: `feat/007-creer-quiz` (à créer en phase implement — **aucune branche créée** à ce stade)

**Produit (ID stable)**: `007-creer-quiz` (identifiant commun aux deux dépôts, décision utilisateur du 2026-12-11) — Linear **PLANT-61** « Accéder au formulaire de création d'un quiz » + sous-tâche **PLANT-62** « Creation FAB menu sur l'écran de feed » + **PLANT-33** « Nommer et paramétrer son quiz » + **PLANT-30** « Publier son quiz », traitées ensemble ; miroir `api/specs/007-creer-quiz/spec.md`. **Hors lot** : **PLANT-35** « Sélectionner les espèces du quiz » (+ **PLANT-63** « Specie Card »).

**Created**: 2026-12-11 | **Updated**: 2026-12-11

**Status**: **Approved** (2026-12-11, décisions utilisateur intégrées — § Décisions) ; plan : [plan.md](./plan.md). **Aucune dépendance API** : le contrat existe (`POST /api/v1/quizzes`) et le SDK **0.6.0** l'expose déjà (`QuizzesApi.createQuiz`).

**Input**: Linear PLANT-61 — accéder au formulaire de création (utilisateur **connecté**). PLANT-62 — point d'entrée : FAB (menu) sur l'écran de feed. PLANT-33 — saisir un nom ; définir la visibilité (« visible par tous / uniquement par moi », **défaut privé**) ; le formulaire empêche la soumission si le nom est vide. PLANT-30 — bouton de soumission/enregistrement ; après création, le quiz apparaît dans l'onglet « Créés » du profil ; si public, visible par les autres ; message de confirmation après création.

## Contexte

Trois spécificités :

1. **Le point d'entrée est déjà esquissé dans le code** : `FeedAction.OnCreateQuiz` existe — le `FeedViewModel` ne fait que `Logger.i { "Create quiz" }`, aucune UI ne l'émet, `FeedScreenRoot` ne la route pas. Cette spec le débloque : FAB menu sur l'écran Explorer (maquette PLANT-62), câblé jusqu'à l'écran de création.
2. **Le contrat serveur existe déjà** (`POST /api/v1/quizzes`, miroir api) : cette feature est **purement mobile** — `QuizzesApi.createQuiz` (SDK 0.6.0), aucune couche serveur à attendre, aucune régénération de SDK.
3. **La tension `MIN_SPECIES = 4`** : la sélection d'espèces est PLANT-35 (hors lot). Ce lot livre le FAB menu, le formulaire (nom, visibilité), la couche de soumission et la navigation vers le détail créé, mais le bouton « Créer le quiz » reste **désactivé** tant qu'il n'y a pas ≥ 4 espèces — donc **toujours** dans l'app jusqu'à PLANT-35 ; « Ajouter une espèce » est un **placeholder** (D2). La soumission est prouvée par les tests (ViewModel, `MockEngine`), pas sur appareil.

## Maquette (Figma VTyosuTSS8I19CmvY2nKM5, lue le 2026-12-11)

- **Composant « Creation FAB menu » (`522:8044`)** : deux états — *Closed* : FAB 56 dp, fond `primary-container`, coins 16 dp, icône « + » (l'asset SVG est un « × » tourné de −45°) ; *Opened* : FAB fond `primary`, coins 28 dp, icône « × » blanche ; menu au-dessus, **2 segments** : « Créer un quiz » (prototype : `NAVIGATE_TO 469:6116`) et « Identification » (**aucune destination** — flux inexistant ; segments 3-6 cachés). Posé sur l'écran Explore (instance `522:8381`, bas-droite, au-dessus de la bottom bar).
- **Écran « Create a quiz » (`469:6116`)** : app bar Small/Flat « Créer un quiz » (icône retour ; action finale « × », prototype `GO_BACK`) ; `OutlinedTextField` label « Nom du quiz » (supporting text non affiché) ; section « **Visibilité** » : **3 options radio** — « Public » (« Le quiz est visible par tous le monde », **sélectionnée dans la maquette**), « Privé » (« Le quiz est uniquement visible par vous »), « Amis » (« Le quiz est visible par vos amis ») + une 4ᵉ cachée ; section « **Espèces** » : liste des espèces sélectionnées + bouton « Ajouter une espèces » (prototype : `NAVIGATE_TO 469:6166` — écran de sélection PLANT-35) ; bas sur dégradé : « **Créer le quiz** » (bouton plein) + « **Annuler** » (outline) — **aucune interaction définie** dans le prototype.
- **Bottom bar de la maquette** : 5ᵉ onglet « Jeux » (l'app livrée a « Profil ») — écart consigné, sans effet sur ce lot.

## État des lieux (lecture seule, `mobile` `main@2c6b3ec` == origin, 2026-12-11)

Arbre propre — aucun fichier non commité à préserver.

- **Point d'entrée esquissé** : `FeedAction.OnCreateQuiz` (`FeedAction.kt` l. 9) est déclaré ; `FeedViewModel` l. 53 le journalise ; **aucun FAB n'existe dans le code** (grep `FloatingActionButton` : néant) ; `FeedScreenRoot` ne route que `OnProfileClick`, `OnFavoritesClick`, `OnQuizClick` vers `AppShell`.
- **Feed** : `FeedScreen` — `Scaffold` + `LargeTopAppBar` (menu hamburger ; `AvatarButton` **rendu seulement si `state.profile != null`** — le précédent du « visible si connecté »), liste + filtres, états loading/vide/erreur/offline ; `contentPadding` fourni par le shell (bottom bar).
- **Session** : `SessionRepository` (source de vérité) — `state: StateFlow<SessionState>` (`Loading`/`Unauthenticated`/`Authenticated`), `profile: StateFlow<UserProfile?>` (via `ProfileSource`, déjà collecté par `FeedViewModel.observeProfile`) ; `HttpClientFactory` attache le **Bearer automatiquement** (`validAccessToken`) — le POST partira authentifié sans code dédié.
- **Profil** : `ProfileRoute` → `DebugProfileScreenRoot` — **placeholder debug** (claims Keycloak, « Test API », déconnexion). **Aucun onglet, aucune liste « Créés »** ; l'écran Profil produit n'existe pas (épic non spécifié).
- **Data** : motif `Result<T, DataError.Remote>` ; remote data sources → SDK ; repositories ; Koin par feature. `QuizzesApi.createQuiz(CreateQuizDtoIn(name, visibility, species))` **déjà exposé par le SDK 0.6.0** consommé (`libs.versions.toml` l. 20) ; **aucun code mobile ne l'appelle aujourd'hui**.
- **Réutilisable** : `QuizDetailRoute(quizId, origin)` — l'auteur lit toujours son quiz (`isReadableBy`, EXP-04), le détail d'un quiz fraîchement créé s'ouvre donc directement.
- **i18n** : `composeResources` ×3 (`values`, `values-en`, `values-fr`).
- **Gates** (constitution) : `:shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test` si commun/iOS touché, `:androidApp:assembleDebug` avant merge.

## Décisions techniques (détail dans le plan)

1. **Feature dédiée `features/quiz-create`** (data/domain/presentation, motif `quiz-detail`) + **route poussée `@Serializable data object CreateQuizRoute`** ; bottom bar visible, Explorer sélectionné (motif `FavoritesRoute`).
2. **`CreationFabMenu`** (composant explore, posé dans `FeedScreen` bas-droite au-dessus de la bottom bar) : **visible seulement si `state.profile != null`** (précédent avatar — anonyme : pas de FAB, pas d'invite de connexion) ; fermé = « + » (`primary-container`, coins 16 dp), ouvert = « × » (`primary`, coins 28 dp).
3. **Menu à une seule option** (D4) : « Créer un quiz » → `CreateQuizRoute` — `FeedAction.OnCreateQuiz` (existant, no-op) devient l'action **émise et routée** (`FeedScreenRoot` → `AppShell`). Le segment « Identification » de la maquette n'est pas rendu.
4. **Écran `QuizCreateScreen`** : `Scaffold` + `TopAppBar` small « Créer un quiz » + retour ; le « × » de la maquette n'est **pas rendu** (le prototype le fait `GO_BACK`, identique au retour).
5. **Formulaire** : `OutlinedTextField` « Nom du quiz », une ligne, sans compteur ; **radio « Visibilité » à 2 options** — « Public » / « Privé », **défaut Privé** (D3).
6. **Section « Espèces »** : titre « Espèces », « 0 espèce sélectionnée — 4 minimum », bouton « Ajouter une espèce » → **snackbar « bientôt disponible »** (point de branchement unique pour PLANT-35). La liste d'espèces de la maquette n'est pas rendue.
7. **Bouton « Créer le quiz »** : **désactivé** si nom blanc **ou** < 4 espèces, aide « 4 espèces minimum » ; « Annuler » → retour **sans dialogue** (aucun brouillon).
8. **Soumission** : repository dédié → `QuizzesApi.createQuiz` (SDK 0.6.0) ; une seule requête en vol.
9. **Succès** (D6) : **navigation directe** vers `QuizDetailRoute(<id>, DetailOrigin.Explore)`, le formulaire étant retiré de la pile (retour ⇒ feed). Pas de snackbar, pas de refresh forcé du feed.
10. **Erreurs** : réseau/5xx → message + nouvel essai ; `400` → message de validation ; `401`/`403` → message session/permissions, sans boucle.
11. **Aucune écriture de cache** (Room inchangé), aucun offline-first.
12. **i18n** : nouvelles chaînes dans **les trois dossiers** (liste dans le plan).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Accéder au formulaire de création (Priority: P1 — PLANT-61 + PLANT-62)

**Independent Test** : app connectée → écran Explorer → FAB visible en bas-droite → tap → menu ouvert (« × ») → « Créer un quiz » → écran « Créer un quiz » ; retour à chaque étape (menu refermé au re-tap, hors-menu ou retour système ; retour depuis le formulaire → feed, position de liste préservée).

**Acceptance Scenarios**:

1. **Given** l'utilisateur connecté sur Explorer, **Then** le FAB (« + ») est visible ; **Given** un anonyme, **Then** pas de FAB (aucune invite de connexion dans ce lot).
2. **Given** FAB tapé, **Then** menu ouvert avec la seule option « Créer un quiz » ; re-tap sur « × », tap hors-menu ou navigation ⇒ menu fermé.
3. **Given** « Créer un quiz » tapé, **Then** `CreateQuizRoute` poussée, bottom bar visible, Explorer sélectionné.
4. **Given** retour depuis le formulaire, **Then** feed à l'identique (position conservée, motif V2 gate 3).

### User Story 2 - Nommer et paramétrer (Priority: P1 — PLANT-33)

**Independent Test** : formulaire vierge → « Privé » pré-sélectionné ; « Créer le quiz » désactivé (nom vide ET 0 espèce) ; saisir un nom → toujours désactivé (espèces) ; « Public » sélectionnable et mémorisé.

**Acceptance Scenarios**:

1. **Given** le formulaire vierge, **Then** champ « Nom du quiz » vide, visibilité **Privé** par défaut, bouton **désactivé**, aide « 4 espèces minimum ».
2. **Given** nom saisi, **Then** le bouton reste désactivé tant que < 4 espèces (D2 — jusqu’à PLANT-35 : toujours).
3. **Given** une saisie et une visibilité, **When** changement de configuration (rotation), **Then** l'état du formulaire survit (ViewModel ; la mort du processus n'est pas couverte).
4. **Given** « Annuler » ou retour système avec un nom saisi, **Then** retour sans dialogue (décision technique 7) — la saisie est perdue (aucun brouillon).

### User Story 3 - Publier son quiz (Priority: P1 — PLANT-30)

**Independent Test** : tests automatisés (ViewModel avec 4 espèces injectées, data source en `MockEngine`). **Aucun parcours sur appareil** n'atteint la soumission avant PLANT-35.

**Acceptance Scenarios**:

1. **Given** un formulaire valide, **When** soumission, **Then** `POST` via SDK (`CreateQuizDtoIn(name, visibility, species)`), bouton en progression, **une seule requête** (double-tap protégé).
2. **Given** 201, **Then** navigation directe vers `QuizDetailRoute(<id>, DetailOrigin.Explore)` (l'auteur lit toujours son quiz, EXP-04 FR-001) ; **When** retour, **Then** feed (pas le formulaire rempli). L'arrivée sur le détail **est** le « message de confirmation » de PLANT-30 (D6).
3. **Given** création **publique** / **privée**, **Then** les autres la voient / ne la voient pas (contrat serveur, miroir api US1).
4. **Given** échec réseau pendant la soumission, **Then** message + nouvel essai ; **pas** de navigation.
5. **Given** `400`/`401`/`403`, **Then** message dédié ; aucune relance automatique.

> **Critère PLANT-30 « apparaît dans l'onglet Créés » : partiellement ouvert** (D5). Le contrat `search?author=<moi>` le sert (épinglé côté api, FR-004) ; aucun écran ne le montre dans ce lot — flow-back vers l'épic Profil.

## Requirements fonctionnels

- **FR-001** *(PLANT-62)* : un **FAB menu** DOIT apparaître sur l'écran Explorer, **uniquement pour l'utilisateur connecté** (`state.profile != null`, précédent avatar), en bas-droite au-dessus de la bottom bar ; fermé il porte « + » ; tapé il s'ouvre en « × » et montre **une seule option**, « Créer un quiz » ; tap hors-menu, re-tap ou retour système le referme.
- **FR-002** *(PLANT-61)* : l'option « Créer un quiz » DOIT pousser `CreateQuizRoute` (bottom bar visible, Explorer sélectionné) ; `FeedAction.OnCreateQuiz` (existant, no-op) devient l'action émise et routée par `AppShell` ; retour ⇒ feed, **position de liste préservée** (motif V2 gate 3).
- **FR-003** *(PLANT-33.1)* : l'écran DOIT exposer un champ « Nom du quiz » (une ligne) dont la saisie survit aux changements de configuration ; aucune limite de longueur locale (le contrat n'en porte pas — point ouvert api).
- **FR-004** *(PLANT-33.2)* : la visibilité DOIT offrir exactement deux options radio — **Public** (`GLOBAL`) et **Privé** (`PRIVATE`) — avec leur description ; **Privé sélectionné par défaut** ; l'option « Amis » de la maquette n'est PAS rendue (Amis hors MVP, constitution § VI ; `FRIEND`/`UNLISTED` restent au contrat API).
- **FR-005** *(PLANT-33.3)* : le bouton « Créer le quiz » DOIT être **désactivé** si le nom est **blanc** **ou** si moins de 4 espèces sont sélectionnées (`MIN_SPECIES`), avec texte d'aide « 4 espèces minimum » ; le nom est envoyé sans espaces de début/fin ; le 400 serveur reste un filet de sécurité.
- **FR-006** *(frontière PLANT-35)* : la section « Espèces » DOIT rendre le compte courant (« 0 espèce sélectionnée — 4 minimum ») et un bouton « Ajouter une espèce » **placeholder** (snackbar « bientôt disponible », un seul `onAddSpeciesClick`) ; aucune sélection réelle dans ce lot.
- **FR-007** *(PLANT-30.1)* : « Créer le quiz » (actif) DOIT appeler `QuizzesApi.createQuiz` (`CreateQuizDtoIn(name, visibility ∈ {GLOBAL, PRIVATE}, species)`) via un repository dédié `features/quiz-create/data` ; une seule requête en vol (bouton en progression) ; les appels passent par le client HTTP Bearer existant.
- **FR-008** *(PLANT-30.4, D6)* : une création réussie (2xx) DOIT **naviguer directement** vers `QuizDetailRoute(<id>, DetailOrigin.Explore)` en retirant le formulaire de la pile ; pas de snackbar de succès ; aucune double création (FR-005/FR-007).
- **FR-009** : *retirée* avec le segment « Identification » du FAB menu (D4). Les numéros suivants sont conservés, car la checklist, le plan et les tâches les citent.
- **FR-010** *(PLANT-30.3)* : aucune couche serveur ne doit être ajoutée pour la visibilité : publique ⇒ visible des autres, privée ⇒ invisible des tiers (contrat existant, miroir api US1) ; le mobile n'ajoute **aucun** scoping local.
- **FR-011** : états d'écran obligatoires (constitution) : saisie, soumission, succès (navigation), erreur réseau + nouvel essai, `400` (validation serveur), `401`/`403` (session/permissions), retour système ; pendant la soumission, « Annuler » est **désactivé** (le retour système reste possible, risque accepté au plan).
- **FR-012** : i18n complète des nouveaux libellés dans **les trois dossiers** ; libellés lecteur d'écran (FAB, option du menu, radios, bouton désactivé) avec état dans l'action quand pertinent.
- **FR-013** : la feature NE DOIT PAS écrire le cache Room (feed/taxon) ni créer une nouvelle table ; aucune promesse offline.
- **FR-014** : quitter le formulaire (« Annuler », retour système) NE DOIT PAS demander de confirmation dans ce lot (décision technique 7) ; aucun brouillon n'est persisté.

## Hors périmètre

Sélection des espèces, recherche d'espèces, Specie Card d'ajout, épinglage d'observations (**PLANT-35/63**) ; entrée « Identification » du FAB menu (D4) ; **écran « Mes quiz » / onglet « Créés »** (épic Profil, D5) ; brouillon/enregistrement automatique ; visibilité « Amis »/« Non répertorié » ; édition/suppression d'un quiz créé ; jeu (« Lancer une partie ») ; UI iPad/paysage ; offline-first ; publication différée.

## Retours de revue d'implémentation — boucle 1 (2026-12-11)

L'utilisateur a demandé un rendu plus proche de la maquette `469:6116`. Aucune FR ne change ; seule la présentation de l'écran évolue.

- Rangées de visibilité en `ListItem` groupés sur `surfaceContainer`, titres de section en couleur `primary` (modifications de l'utilisateur, reprises).
- « Créer le quiz » et « Annuler » sur **une seule ligne**, dans une barre **toujours visible** en bas, au-dessus du contenu défilant, qui remonte avec le clavier.
- L'aide « 4 espèces minimum » est affichée **dans la section Espèces** (plus sous les boutons) ; le bouton désactivé la lit toujours au lecteur d'écran (FR-012).
- Le nombre d'espèces est affiché **à droite du titre** de la section Espèces.
- Les titres de section utilisent un composant partagé `SectionTitle` (`core/ui/components`).

## Écarts maquette assumés

- **FAB menu à une option** : le segment « Identification » n'est pas rendu (D4).
- **2 options de visibilité** au lieu de 3 (« Amis » retiré — Amis hors MVP, constitution § VI).
- **Défaut Privé** (PLANT-33 : « par défaut le quiz est privé » ; constitution § VI) — la maquette montre « Public » sélectionné.
- **Section « Espèces »** : résumé « 0 espèce — 4 minimum » + bouton placeholder, au lieu de la liste d'espèces de la maquette (PLANT-35 hors lot).
- **« × » de l'app bar non rendu** : le prototype le fait `GO_BACK`, identique au retour ; une seule action de retour.
- Fautes de la maquette corrigées dans les chaînes : « Le quiz est visible par tous le monde » → « …par tout le monde » ; « Ajouter une espèces » → « Ajouter une espèce ».
- 5ᵉ onglet « Jeux » de la maquette : sans objet (l'app livrée a « Profil »).

## Décisions (utilisateur, 2026-12-11 — plus aucune question ouverte)

- **D1 — Identifiant** : `007-creer-quiz` pour les deux dépôts.
- **D2 — `MIN_SPECIES`** : bouton désactivé sans ≥ 4 espèces, aide « 4 espèces minimum » ; « Ajouter une espèce » = snackbar attendant PLANT-35 ; contrat serveur inchangé ; aucun brouillon.
- **D3 — Visibilité** : Public / Privé uniquement, défaut Privé.
- **D4 — FAB menu** : conforme à la maquette **sans** le segment « Identification » (une seule option).
- **D5 — « Mes quiz »** : différé à l'épic Profil ; PLANT-30 « apparaît dans l'onglet Créés » reste partiellement ouvert.
- **D6 — Après création** : navigation directe vers le détail du quiz créé, qui tient lieu de message de confirmation.

## Flow-back prévu

- `FeedAction.OnCreateQuiz` : **livré** — émis par le FAB menu, routé par `FeedScreenRoot` vers `AppShell` ; la branche `Logger.i` du `FeedViewModel` est retirée. `specs/001` ne mentionne pas `OnCreateQuiz` : aucune note croisée.
- **i18n (checklist M-4)** : le compte d'espèces réutilise le pluriel `detail_species_count` ; aucune clé `create_species_count`.
- **PLANT-35** reprendra `007` : destination du bouton « Ajouter une espèce » et retour de la sélection au formulaire ; validation sur appareil du parcours de publication.
  > **Note croisée (008-creer-quiz-selection-especes, 2026-12-12)** : repris par 008. « Ajouter une espèce » ouvre l'écran d'ajout (`SpeciesSelectRoute`) ; `CreateQuizEvent.ShowComingSoon` est **supprimé** (plus aucun émetteur) au profit de `OpenSpeciesSelect` ; `CreateQuizAction.OnSpeciesChanged` est **remplacée** par `OnSpeciesAdded`/`OnSpeciesRemoved` et `CreateQuizState.taxonIds` devient une propriété dérivée de `species: List<DraftSpecies>` (les tests 007 de `CreateQuizViewModelTest` sont adaptés, assertions de fond inchangées). Plafond `MAX_SPECIES = 10`. La validation appareil de la publication de bout en bout est désormais jouable (V8 de 008).
- **Épic Profil** : onglet « Créés » (critère PLANT-30, D5).

## Améliorations proposées aux descriptions Linear (signalées, non appliquées)

1. **PLANT-62** : description à compléter (aujourd'hui un lien seul) — voir miroir api.
2. **PLANT-33** : formaliser l'absence d'option « Amis » dans le MVP.
3. **PLANT-30** : sortir « onglet "Créés" » vers l'épic Profil ; le message de confirmation s'entend comme l'arrivée sur le détail du quiz créé.
4. **PLANT-61** : « utilisateur connecté » ⇒ FAB masqué pour l'anonyme.

## Révision — flow-back 009 (2026-12-14, PLANT-48 / PLANT-65 / PLANT-69)

- **FR-002 révisée** : la navigation bar est **masquée** sur `CreateQuizRoute` ; le formulaire ne reçoit en bas que l'inset système. Explorer reste sélectionné au retour.
- Détail : `specs/009-creer-quiz-recherche-especes/`.
