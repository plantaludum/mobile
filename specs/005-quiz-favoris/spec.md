# Feature Specification: EXP-05 — Quiz favoris : cœur sur les cartes & écran « Quiz favoris » (mobile)

**Feature Branch**: `feat/exp-05-quiz-favoris` (à créer en phase implement — **aucune branche créée** à ce stade)

**Produit (ID stable)**: `EXP-05` (Linear **PLANT-18** « Mettre un quiz en favori » + **PLANT-53** « Parcourir mes quiz favoris », traités ensemble ; miroir `api/specs/EXP-05-quiz-favoris/spec.md`). **Numérotation** : `005` continue la séquence `001`..`004` du dépôt mobile (l'identifiant produit `EXP-05` est celui déjà réservé pour les favoris par `specs/001` FR-010, `specs/002` FR-011, `specs/003` et `specs/004`) ; le slug `quiz-favoris` est commun aux deux dépôts et reprend le nom de l'écran Figma (`882:4791` « Quiz favoris »). Choix contestable, consigné ici.

**Created**: 2026-12-08 | **Updated**: 2026-12-09 (amendements post-checklist M-1/M-5 ; phase `speckit-tasks`)

**Status**: **Approved** — décisions utilisateur du **2026-12-08** (**A aux six questions**) et **gate 2 du 2026-12-09** (plan approuvé ; choix C-M1..C-M6 validés ; C-M3/C-M4 confirmés ; **session hors ligne incluse au périmètre, FR-014**, story technique interne « User Story T »). `plan.md` et `tasks.md` écrits puis **implémentés le 2026-12-09** ; **validé par l'utilisateur le 2026-12-09 (scénarios partiellement rejoués, accord explicite)** ; mergé sur `main` ; SDK 0.5.0 consommé via `includeBuild`, **publication différée** (décision utilisateur du 2026-12-09, app pas en production).

**Input**: Linear PLANT-18 / PLANT-53 — « En tant qu'utilisateur connecté, je veux ajouter un quiz à mes favoris afin de le retrouver facilement sans avoir à le rechercher à nouveau. » Critères : (1) chaque quiz propose une action ajouter/retirer des favoris ; (2) les quiz favoris accessibles depuis une section dédiée (PLANT-53) ; (3) l'état favori est sauvegardé entre les sessions ; (4) **il est possible de mettre des quiz en favoris sans être connecté**. PLANT-53 — « En tant qu'utilisateur, je veux parcourir les quiz que j'ai mis en favoris afin de retrouver les quiz que j'aime rapidement. »

> **Contradiction PLANT-18 tranchée (Q1=A, 2026-12-08)** : PLANT-18 dit « connecté » mais son critère (4) exige des favoris hors connexion. Les favoris **anonymes vivent en local** (store durable Room) ; les favoris **connectés vivent aussi côté serveur** (likes).

## Contexte

Cinquième temps de l'épic « Explorer les Quiz » (EXP-01 feed, EXP-02A recherche FTS, EXP-02B filtres/tris sur Rechercher, EXP-02C auteur/badge). EXP-01 avait **explicitement différé** l'action ici : FR-010 de `specs/001` (« l'action ajouter aux favoris est différée à EXP-05 », cœur retiré de la carte) — la chaîne i18n `feed_cd_favorite` « Ajouter aux favoris / Add to favorites » existe **depuis EXP-01 dans les trois dossiers** et n'est référencée par aucun code. Le backend, lui, **possède déjà** les trois endpoints like (SDK 0.4.0 : `QuizLikesApi.likeQuiz`/`unlikeQuiz`/`getLikedQuizzes`) — l'app ne les utilise pas encore.

Deux spécificités de ce chantier : (a) **le cœur est la première action interactive sur une carte de quiz** (EXP-01 à EXP-02C ont livré des cartes sans aucune action) ; (b) **le premier état utilisateur durable hors auth** (le cache Room actuel est purgé au logout ; la constitution mobile interdit un moteur de sync offline sans spec dédiée — cette spec est la spec dédiée, volontairement minimale : un merge au login, pas de conflits distribués).

## Décisions normatives (utilisateur, 2026-12-08)

| # | Décision actée | Effet mobile |
|---|---|---|
| Q1=A | Favoris anonymes = store local durable seul ; connecté = likes serveur ; merge au login | Tables Room dédiées, hors purge ; aucun device id |
| Q2=A | « like » serveur / « favori » produit : **un favori d'un utilisateur connecté EST un like serveur** | UI et chaînes en « favori » ; SDK `QuizLikesApi` tel quel |
| Q3=A | Liste connectée = `GET /quizzes/search?liked=true&sort=LIKED_AT` (401 si anonyme) ; `GET /quiz-likes` pour hydratation et merge | SDK 0.5.0 |
| Q4=A | Écran dédié « Quiz favoris », liste simple sans filtre ni tri (maquette `882:4791`), accès par le raccourci Explorer | Route poussée, pas d'onglet |
| Q5=A | Merge au login (push des favoris locaux manquants, 409 toléré ; pull ; serveur fait foi) ; connecté hors ligne = toggle local + file FIFO, dernière action par quiz | File durable, sans moteur de sync |
| Q6=A | `GET /quiz-likes` une fois par session + store local | Aucun `isLiked` serveur |

**Gate 2 — 2026-12-09** : (1) plan approuvé, choix de plan validés ; (2) **C-M3 et C-M4 confirmés tels quels** : un changement de compte retire du store les favoris de l'ancien compte, jamais poussés vers le nouveau ; un favori retiré hors ligne est aussi retiré du serveur à la reconnexion ; (3) **décision contraire à la recommandation du plan** : la déconnexion à la relance hors ligne (jeton expiré → `SessionRepository.refresh` déconnecte) est **incluse** au chantier (FR-014).

## État des lieux (lecture seule, `main@018cd41`, 2026-12-08)

- **Carte partagée** : `QuizCard` (`features/explore/presentation/feed/components/QuizCard.kt`) sert Explorer (`FeedScreen`) et Rechercher (`SearchScreen`). Header : titre (`bodyMedium`) puis rangée de métadonnées — `Leaf` 14 dp + `feed_quiz_species_count`, puis le slot `QuizCardTrailing` (`Author`/`Official`/`None`, EXP-02C). KDoc : « EXP-01 deliberately has no card action: no favorite (FR-010), no share/menu, tap = no-op until EXP-04 ». **Aucun bouton sur la carte aujourd'hui**.
- **Maquette carte** : composant « Quiz Card » variante **`Style=Full` (`97:3036`)** — en fin de rangée de titre, un **bouton icône 38×38** (instance `97:3002`, IconButtonStandard Round/Small, icône 24×24) : le **slot cœur** (EXP-01 parlait du « cœur » sur la carte) ; sous le carrousel, une rangée de 3 boutons (icône, **« Jouer »**, icône) **non implémentée et hors périmètre** (flux de jeu, EXP-04).
- **Écran cible** : maquette **« Quiz favoris » (`882:4791`)** — app bar small « Quiz favoris » (icône retour + bouton avatar en action finale), liste verticale de cartes pleines, barre de navigation 5 onglets, **aucun filtre/tri/champ de recherche**.
- **Accès** : maquette **Explore (`469:4488`)** — au-dessus des segments (Quiz/Espèces/Identification), deux rangées raccourcis 44 px sur `surface-container` : **`878:4772` = li:heart 18 dp + « Quiz favoris » + chevron-right**, et `878:4778` = li:clock-5 + « Quiz récemment consultés » + chevron (**non planifié**). Aujourd'hui `FeedScreen` n'a **aucune** de ces rangées (top bar = Menu inerte + `AvatarButton` quand `profile != null`).
- **Navigation** : `AppShell`/`TopLevelDestination` — **5 onglets fixes** (Explore, Ranking placeholder, Search, Species placeholder, Profile) ; « Quiz favoris » sera une **route poussée** depuis Explorer, pas un onglet (maquette : l'écran garde la bottom bar mais n'est pas une destination top-level ; motif existant : `navigateToTab` pour les tabs, route simple pour le reste).
- **Persistance locale disponible** :
  - **Room `PlantaludumDatabase` version 3** (`MIGRATION_1_2`, `MIGRATION_2_3`, schémas exportés `shared/schemas/…/1..3.json`). **Un test de migration existe** : `shared/src/iosTest/…/core/database/RoomMigration2To3Test.kt` (SQL brut sur `BundledSQLiteDriver`, dans `iosTest` car le driver natif est absent de la JVM hôte Android) ; pas de `MigrationTestHelper`. *(Correction 2026-12-08 en phase plan : le draft affirmait qu'il n'y en avait aucun.)*
  - **`QuizEntity.isFavorite` existe dès la v1** (colonne `isFavorite: Boolean`, doc : « Policy: cache (TTL, purgeable, cleared on logout). isFavorite is preserved across feed refetches. »). Le DAO est **conçu pour les favoris** : `upsertQuizKeepingFavorite` ne l'écrase jamais (l. 22-35), `deleteStaleQuizzes` **conserve les lignes `isFavorite = 1`** (« keep favorited ones for offline », l. 38-39), `replaceFeed` les préserve. **Mais** : `QuizCacheMapper.toCache` écrit toujours `isFavorite = false`, `QuizCacheMapper.toQuiz()` (lecture cache) **ignore** `isFavorite`, le domaine `Quiz` (`features/explore/domain/Quiz.kt` : `id, name, species, createdAt, authorName, isOfficial`) **n'a pas de champ favori**, et **aucune méthode DAO ne permet de le positionner** — la colonne est un socle inerte, jamais alimentée.
  - **Purge au logout** : `SessionRepository.logout()` → `cacheMaintenanceDao.clearCache()` (`SessionRepository.kt` l. 57-61) qui fait `DELETE FROM quiz` + taxons (« the single place that knows what is disposable ») — **l'état favori ne peut pas vivre dans la table cache** sans être effacé à la déconnexion ; un store favori durable doit être **hors** de `CacheMaintenanceDao` (table dédiée).
  - **DataStore : aucun usage dans le dépôt** (persistance = Room + `SecureTokenStore` AppAuth). Aucun device id n'est généré aujourd'hui.
- **Session** : `SessionRepository` (implémente `ProfileSource.profile: StateFlow<UserProfile?>`) — **null = anonyme/chargement** ; l'app shell est atteignable signée ou anonyme (« Continue without account ») ; `validAccessToken()` rafraîchit le jeton.
- **Jeton en cache dans le client API** *(constat phase plan)* : `PlantaludumClient` installe le bearer Ktor avec `cacheTokens = true` (défaut) et rien n'appelle `clearAuthTokens()` ; après une déconnexion ou un changement de compte sans relance, l'ancien jeton reste envoyé jusqu'à son expiration (300 s en dev). Sans effet visible aujourd'hui, mais un merge au login pourrait écrire sur le mauvais compte (FR-013).
- **Relance hors ligne** *(constat phase plan, **traité par FR-014**, décision du 2026-12-09)* : aujourd'hui, si le jeton d'accès est expiré au démarrage et que le rafraîchissement échoue — **y compris faute de réseau** — `SessionRepository.refresh` déconnecte et efface les jetons. FR-014 limite la déconnexion au refus explicite du serveur.
- **Réseau** : feed `PlantaludumQuizRemoteDataSource` (`GET /api/v1/feed`, `includeTaxon=true`, `includeTaxonPreview=true`) → cache Room réseau-d'abord + repli hors ligne (`DefaultQuizRepository`) ; recherche `QuizSearchRemoteDataSource` (`GET /api/v1/quizzes/search`) réseau-seul, debounce 300 ms, seuil 2 caractères, filtres/tris EXP-02B (`QuizFilters` : origines `ALL/OFFICIAL/COMMUNITY/MINE`, tris `NEWEST/RELEVANCE/POPULAR/PLANT_COUNT`) sur **Rechercher** seul (décision user 2026-12-04 : Explorer = feed par défaut sans filtres). `TaxonMetadataResolver` : **une seule règle de cache** (frais servi tel quel, manquant/périmé rafraîchi depuis le payload, périmé sans payload servi périmé) pour tout chemin qui rend des cartes ; **écriture réservée à `replaceFeed`** du feed.
- **Authz côté API (contrainte directe)** : `GET /api/v1/quizzes/{id}` exige un compte (`SecurityConfig` : seuls `GET search` et `GET feed` sont ouverts) → **un anonyme ne peut pas ré-hydrater un favori par son id** : la liste anonyme doit se rendre depuis des données **locales** (instantané du store + cache).
- **SDK** : `plantaludum-apiSdk = "0.4.0"` (`gradle/libs.versions.toml` l. 20) ; `QuizLikesApi` (like/unlike/liste) **disponible mais jamais appelé** ; le filtre `liked` + tri `LIKED_AT` (Q3=A) exigent **0.5.0** (additif, publié avant validation — constitution).
- **i18n** : `composeResources` `values`/`values-en`/`values-fr` ; `feed_cd_favorite` (« Add to favorites » / « Ajouter aux favoris ») **existant et inutilisé** ; il manquera l'état « retirer » (clé à créer).
- **Git mobile** : arbre **propre**, `main` == `origin/main` @ `018cd41` — **aucun fichier non commité à préserver** (contrairement aux chantiers précédents).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ajouter / retirer un favori depuis une carte (Priority: P1 — critère PLANT-18.1)

Sur **toute carte de quiz** (Explorer, Rechercher, écran favoris), un bouton cœur en fin de rangée de titre ajoute ou retire le favori ; l'état survit à l'app et à la déconnexion.

**Why this priority**: critère 1 de PLANT-18 ; **première action interactive sur les cartes** ; tout le reste du chantier en découle.

**Independent Test**: lancer l'app anonyme ; toquer le cœur d'une carte Explorer → rempli ; tuer/relancer → toujours rempli ; toquer à nouveau → vide. Se connecter → le cœur persiste localement et le like est poussé au serveur (merge US4).

**Acceptance Scenarios**:

1. **Given** une carte non favorite, **When** le cœur est toqué, **Then** l'état passe **optimiste** à rempli (jamais d'attente réseau), le store local durable est écrit, et — si l'utilisateur est connecté — `POST /quiz-likes` part (un 409 `QUIZ_ALREADY_LIKED` est traité en **succès**).
2. **Given** une carte favorite, **When** le cœur est toqué, **Then** l'état passe à vide ; si connecté, `DELETE /quiz-likes/{quizId}` part (un 404 `QUIZ_LIKE_NOT_FOUND` traité en **succès**) ; l'entrée quitte le store durable.
3. **Given** l'app relancée (session nouvelle), **When** les cartes s'affichent, **Then** les cœurs reflètent le store durable — **critère PLANT-18.3** (anonyme : local seul ; connecté : hydraté au login, US4).
4. **Given** un visiteur **non connecté**, **When** le cœur est toqué, **Then** le favori est conservé **localement uniquement** (aucun appel réseau de like) — **critère PLANT-18.4** ; aucun message d'erreur, aucune invitation forcée à se connecter.
5. **Given** un utilisateur connecté **sans réseau**, **When** le cœur est toqué, **Then** l'état passe localement et l'action est **mise en file** (push au retour du réseau, US4) — jamais un refus bloquant (le feed, lui, marche hors ligne via cache).
6. **Given** un lecteur d'écran, **When** le cœur est parcouru, **Then** le bouton annonce son état localisé (« Ajouter aux favoris » / « Retirer des favoris » — `feed_cd_favorite` réutilisée, clé « retirer » à créer, **trois dossiers**) ; le bouton est le seul élément interactif nouveau de la carte (tap sur le corps = no-op EXP-04 inchangé).
7. **Given** la même carte rendue sur Explorer, Rechercher ou l'écran favoris, **When** son cœur est toqué, **Then** l'état est partagé (une seule source de vérité locale par quiz id) et reste cohérent entre écrans.

### User Story 2 - Parcourir mes quiz favoris (Priority: P1 — PLANT-53)

Depuis Explorer, le raccourci « Quiz favoris » ouvre l'écran dédié : la liste paginée de mes quiz favoris, du plus récemment liké au plus ancien.

**Why this priority**: cœur de PLANT-53 ; seule **nouvelle destination de navigation** du chantier.

**Independent Test**: liker 3 quiz (dont un en anonyme avant connexion), ouvrir « Quiz favoris » → les 3 cartes pleines (nom, plantes, images avec attribution, auteur/badge EXP-02C), ordre = like le plus récent d'abord ; connectivity perdue → la liste se sert du local avec bannière.

**Acceptance Scenarios**:

1. **Given** un utilisateur **connecté**, **When** l'écran s'ouvre, **Then** `GET /api/v1/quizzes/search?liked=true&sort=LIKED_AT` (SDK 0.5.0, `includeTaxon=true`, `includeTaxonPreview=true`, `includeAuthor=true`) alimente la liste, pagination au seuil de 3 items (motif feed), ordre serveur respecté.
2. **Given** un utilisateur **anonyme**, **When** l'écran s'ouvre, **Then** la liste se rend **depuis le store local** (instantané nom + espèces + cache taxon pour les images) ; pas d'appel `liked` (le filtre exige une identité) ; aucune note « favoris locaux » *(plan)*. Seuls les favoris dont l'instantané est connu sont rendus.
3. **Given** un favori **devenu invisible** (quiz `PRIVATE` d'un tiers retiré de mes amis), **When** la liste serveur arrive, **Then** il **n'apparaît pas** (l'authz serveur prime, spec API) — jamais d'erreur. Le like existe toujours côté serveur (`GET /quiz-likes` le renvoie) : l'entrée locale est **conservée** et peut apparaître dans la liste locale (anonyme ou hors ligne). *(Correction phase plan : la liste brute ne permet pas de détecter l'invisibilité.)*
4. **Given** l'écran sans favoris, **Then** état vide explicite localisé (distinct de l'erreur) ; **Given** un échec réseau (connecté), **Then** erreur + retry (motif feed), avec repli local possible (bannière hors ligne, motif `isFromCache`).
5. **Given** le cœur toqué **depuis cet écran**, **Then** la carte se met à jour et quitte la liste (retrait) sans rechargement complet ; la pagination reste stable.
6. **Given** la top bar « Quiz favoris » (small, maquette `882:4791`), **Then** icône retour fonctionne ; la carte ne propose **ni** bouton « Jouer », **ni** partage (hors périmètre) ; la bottom bar 5 onglets reste présente et Explorer conserve son état au retour.

### User Story 3 - Le raccourci « Quiz favoris » dans Explorer (Priority: P1 — accès, maquette 878:4772)

**Independent Test**: Explorer montre la rangée `li:heart` + « Quiz favoris » + chevron au-dessus des segments ; tap → écran favoris ; la rangée « Quiz récemment consultés » n'est pas livrée (choix de plan : rangée absente, pas un contrôle inerte).

**Acceptance Scenarios**:

1. **Given** l'écran Explorer, **When** il s'affiche, **Then** la rangée raccourci « Quiz favoris » (icône `Heart` Lucide 18 dp + libellé + chevron, 44 dp, `surface-container`) apparaît entre la top bar et les segments, visible **connecté ou anonyme** (le store local existe toujours).
2. **Given** un tap sur le raccourci, **Then** navigation vers la route favoris (push, retour propre) ; le feed n'est pas rechargé au retour.
3. **Given** la rangée voisine « Quiz récemment consultés » (maquette `878:4778`), **Then** elle n'est **pas** implémentée en EXP-05 (aucun contrôle inert livré — choix de plan consigné).

### User Story 4 - Le store durable et la réconciliation local↔serveur (Priority: P1 — critères PLANT-18.3/18.4, Q1=A/Q5=A)

**Independent Test**: liker en anonyme, se connecter → le like apparaît côté serveur (le cœur reste) ; liker depuis un autre appareil → la réconciliation au login aligne le store ; se déconnecter → les cœurs restent visibles localement.

**Acceptance Scenarios**:

1. **Given** des favoris **anonymes** dans le store, **When** l'utilisateur se connecte, **Then** (merge au login) : la file du compte est vidée, `GET /quiz-likes` est lu, chaque favori anonyme absent du serveur est poussé par `POST /quiz-likes` (**409 toléré**), du plus ancien au plus récent ; **le serveur fait foi** : un favori déjà rattaché à ce compte, absent du serveur et sans action en attente, est retiré du store.
2. **Given** des actions like/unlike **connectés sans réseau** en file, **When** la connectivité revient, **Then** la file est vidée dans l'ordre (FIFO, dernière action par quiz) **au prochain déclencheur** : session établie, retour de l'app au premier plan, nouveau toggle, ouverture de l'écran favoris *(plan : aucun observateur de connectivité)* ; 409/404 tolérés ; pas d'UI de conflit.
3. **Given** une **déconnexion**, **When** l'utilisateur redevient anonyme, **Then** le store local **survit** (hors `CacheMaintenanceDao`) ; l'écran favoris anonyme liste les favoris dont l'instantané est présent sur l'appareil. **Given** ensuite la connexion d'un **autre compte**, **Then** les favoris rattachés au compte précédent sont retirés du store (ils restent sur son compte serveur) et **jamais poussés** vers le nouveau *(plan)*.
4. **Given** une session connectée, **Then** `GET /quiz-likes` est lu **une fois par session** (Q6=A ; un échec est retenté au déclencheur suivant jusqu'au premier succès) ; jamais d'appel par carte.
5. **Given** la migration Room **3 → 4**, **When** un appareil existant met à jour l'app, **Then** les tables favoris sont créées **additivement sans perte de cache** (`quiz.isFavorite` vaut toujours `false` : rien à reprendre) ; schéma `4.json` exporté ; test de migration `iosTest` sur le modèle de `RoomMigration2To3Test`.

### User Story T - Session hors ligne avec jetons en cache (technique interne, Priority: P1 — FR-014)

**Why this priority**: la gate 2 du 2026-12-09 a **élargi le périmètre** à la session hors ligne (FR-014, décision contraire à la recommandation du plan). Sans cette story, le cœur et la file de favoris sont inutilisables hors ligne sur un appareil dont le jeton d'accès a expiré. Elle est rattachée explicitement à **FR-014**, à **SC-007** et aux tests `SessionRepositoryTest`/`AuthServiceRefreshTest` (+ V7/V7bis). *(amendé post-checklist 2026-12-09 — M-1, précédent « User Story T » d'EXP-02B.)*

**Independent Test**: mode avion, app relancée avec un jeton d'accès expiré (> 300 s) : l'utilisateur **reste connecté**, ses cœurs s'affichent, un toggle de favori passe localement et reste en file ; au retour du réseau, la file est rejouée et le jeton rafraîchi sans redemander de connexion (SC-007). Avec un refresh token révoqué côté Keycloak, la session se termine comme aujourd'hui.

**Acceptance Scenarios**:

1. **Given** un appareil avec jetons en cache et un jeton d'accès expiré, **When** l'app démarre **hors ligne**, **Then** la session reste `Authenticated` (profil lu dans le jeton d'identité), les jetons ne sont **pas** effacés, aucune redirection vers l'accueil ; cœurs, toggles et file restent actifs.
2. **Given** une session connectée dont le refresh vient d'échouer faute de réseau, **When** un toggle de favori part, **Then** l'action est mise en file (401/réseau = « à réessayer »), **aucun jeton expiré n'est présenté à l'API** ; au retour du réseau (déclencheurs de US4.2), la file est rejouée et le jeton est rafraîchi **sans reconnexion**.
3. **Given** un refus **explicite** du serveur d'authentification (400/401 du point de refresh), **When** le rafraîchissement s'exécute (démarrage ou appel API), **Then** la déconnexion est identique à aujourd'hui (jetons effacés, `Unauthenticated`) ; **Given** un 429, un 5xx, un délai dépassé ou une panne réseau, **Then** la session est conservée, sans écriture dans le magasin de jetons ni changement d'état (FR-014).

## Edge Cases

- **Cache antérieur à la feature** : toutes les lignes `quiz.isFavorite` valent `false` → migration triviale ; à consigner pour ne pas « réveiller » des faux favoris.
- **Hors ligne plus longtemps que la session SSO** (1800 s d'inactivité côté Keycloak) : au retour du réseau le refresh est **refusé** ⇒ déconnexion (FR-014) ; la file reste liée au compte et est rejouée à la reconnexion.
- **Une seule source pour le cœur** : le store durable ; la colonne `quiz.isFavorite` reste **inerte**, jamais lue ni écrite *(plan)*.
- **Favori local dont le quiz n'est plus visible ou n'existe plus** : `POST` refusé par 404 (resserrage API FR-003) ⇒ le favori est retiré du store à l'envoi (compte) ; il reste local tant que l'utilisateur est anonyme ; jamais d'erreur bloquante.
- **Jeton expiré pendant un like** : le rafraîchissement existant s'applique ; en cas d'échec l'action reste en file (liée au compte), cœur local inchangé.
- **Like de son propre quiz / d'un quiz officiel** : permis (le serveur vérifie l'existence et la visibilité ; les deux sont visibles pour le caller).
- **Anonyme avec favoris nombreux** : liste locale complète (volume MVP), images depuis l'instantané (cache image Coil ; placeholder sinon).
- **Double-tap rapide** : toggles optimistes successifs ; la file ne conserve que la **dernière** action par quiz (coalescence simple — plan).
- **Recherche plein texte dans les favoris** : non livrée en v1 (aucun champ de recherche sur l'écran, maquette) ; le filtre `liked` server-side le permettra plus tard sans changement mobile majeur.
- **Thèmes clair/sombre, TalkBack** : le cœur rempli/vide doit rester contrasté et annoncé (état + action) dans les deux thèmes.

## Requirements *(mandatory)*

> Les FR ci-dessous décrivent les décisions actées du 2026-12-08. Les précisions marquées *(plan)* sont des choix de plan, contestables à la gate 2.

### Functional Requirements

- **FR-001** *(Q1=A — store durable)* : L'état favori DOIT vivre dans un **store local durable** (Room, **migration additive 3 → 4**) : table `favorite_quiz` (id quiz, `likedAt`, compte propriétaire nullable, instantané de rendu nullable — nom, auteur/badge, espèces avec image **et attribution**) et table `favorite_pending_op` (file), **hors** de `CacheMaintenanceDao` (ni la purge ni le logout ne les effacent — PLANT-18.3/18.4). La colonne cache `quiz.isFavorite` reste inchangée et inerte *(plan)*.
- **FR-002** *(critère 1 — cœur sur carte)* : `QuizCard` DOIT exposer en fin de rangée de titre un **bouton cœur** (IconButton, slot maquette `97:3002`, icône `Heart` Lucide — vérifier l'exposition dans `icons-lucide` comme `Leaf`/`BadgeCheck`) : état initial = store local (une seule source de vérité), toggle **optimiste**, partagé par Explorer/Rechercher/favoris ; **aucune** autre action nouvelle sur la carte (pas de « Jouer », pas de partage ; tap corps = no-op EXP-04). Annonce lecteur d'état localisée : `feed_cd_favorite` (existante) + clé « retirer » **nouvelle dans les trois dossiers**.
- **FR-003** *(connecté — serveur)* : Pour un utilisateur connecté, chaque toggle DOIT appeler l'API via le SDK (`POST /quiz-likes` / `DELETE /quiz-likes/{quizId}`), **409/404 tolérés comme succès** ; toute action passe par une **file durable simple** (dernière action par quiz, FIFO), envoyée immédiatement puis, à défaut de réseau, aux déclencheurs de US4.2. Aucun appel de like pour un anonyme.
- **FR-004** *(critère 2 / PLANT-53 — écran)* : Une route poussée **« Quiz favoris »** (app bar small + retour, maquette `882:4791`) DOIT lister les favoris en **cartes pleines** (`QuizCard` inchangées hors cœur) : connecté = `GET /quizzes/search?liked=true&sort=LIKED_AT&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true` (SDK **0.5.0**) réseau d'abord, pagination au seuil de 3, ordre serveur respecté, repli local + bannière hors ligne (motif feed) ; anonyme = store local seul (instantané + cache taxon). États : loading, vide (distinct de l'erreur), erreur + retry. Aucun filtre/tri/champ de recherche (maquette). En mode anonyme, **aucune note « favoris locaux »** n'est affichée (le libellé de l'écran suffit) *(plan validé gate 2 — C-M6)*. *(amendé post-checklist 2026-12-09 — M-5)*
- **FR-005** *(accès)* : Explorer DOITporter la rangée raccourci **« Quiz favoris »** (icône + libellé + chevron, 44 dp, maquette `878:4772`) **au-dessus des segments**, visible connecté ou anonyme, naviguant vers la route favoris ; la rangée « Quiz récemment consultés » n'est **pas** livrée (ni contrôle inert) — écart maquette consigné.
- **FR-006** *(Q5=A — merge au login)* : À chaque établissement de session, le mobile DOIT réconcilier : (1) vider la file de ce compte ; (2) lire `GET /quiz-likes` ; (3) aligner le store, **serveur faisant foi** sans écraser une action en attente ; (4) pousser les favoris anonymes absents du serveur (409 toléré, 404 = favori retiré). **Retrait d'un favori rattaché à un compte alors que la session est anonyme** (par exemple après un refus du serveur à la reprise, FR-014) : l'action est mise en file pour ce compte et rejouée à sa reconnexion *(plan)*. Lorsqu'un **autre compte** se connecte, les favoris rattachés au compte précédent sont **retirés du store** et ne sont **jamais poussés** vers le nouveau (ils restent sur le compte serveur de l'ancien) *(plan validé gate 2 — C-M3)*. Pas de sync bidirectionnelle, pas d'horodatages distribués, pas d'UI de conflit. Au logout, le store survit (hypothèse appareil personnel). *(amendé post-checklist 2026-12-09 — M-5)*
- **FR-007** *(Q6=A — hydratation)* : L'état initial des cœurs d'une session connectée DOIT venir de **`GET /quiz-likes` appelé une fois** (jamais par carte) ; anonyme = store local ; **aucune dépendance** à un champ `isLiked` serveur (aucun changement des réponses feed/search).
- **FR-008** *(SDK)* : `gradle/libs.versions.toml` passe à **`plantaludum-apiSdk = "0.5.0"`** **après publication du tag `sdk-v0.5.0`** (constitution : validation finale sur la version publiée via l'`includeBuild` existant — décision M1-b d'EXP-02C) ; développement local via l'`includeBuild` ; aucun appel HTTP ad hoc hors SDK. *(Amendé 2026-12-09, décision utilisateur : tant que l'app n'est pas en production, le SDK n'est pas publié ; le catalogue passe à `0.5.0` et la validation se fait via `includeBuild("../api/sdk")` sur `main` api.)*
- **FR-009** *(Room)* : Migration **3 → 4 additive** (deux nouvelles tables), schéma `4.json` exporté, **test de migration** `RoomMigration3To4Test` dans `iosTest` (précédent `RoomMigration2To3Test`, sans nouvelle dépendance) *(plan)*.
- **FR-010** *(i18n)* : Toute chaîne nouvelle (« retirer des favoris », titre/retour de l'écran, état vide, bannière locale éventuelle) définie dans `composeResources` **dans les trois dossiers** `values`/`values-en`/`values-fr` ; `feed_cd_favorite` réutilisée pour l'état « ajouter ».
- **FR-011** *(gates)* : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code commun touché), `./gradlew :androidApp:assembleDebug` avant merge ; tests nouveaux : ViewModel favoris (pagination, états, offline), repository favoris (store, file, merge, tolérance 409/404), data source (Ktor `MockEngine`), cœur de carte (états, annonce), store Room réel (survie à `clearCache`) et migration 3 → 4.
- **FR-012** *(invariance)* : Hors le bouton cœur, la carte est exactement celle d'EXP-01/02C (nom, compteur, images + attribution, ligne auteur/badge) ; Explorer (feed par défaut, cache, hors ligne) et Rechercher (FTS, filtres EXP-02B, pertinence) **inchangés** ; les 5 onglets de la bottom bar sont inchangés (favoris = route poussée).
- **FR-013** *(session — phase plan)* : À chaque changement de compte (connexion, déconnexion, bascule), le mobile DOIT **purger le jeton mis en cache par le client API** avant toute requête liée aux favoris, pour qu'aucune action ne parte avec le jeton d'un autre compte.
- **FR-014** *(session hors ligne — gate 2, 2026-12-09)* : Une session **dont les jetons sont en cache doit rester utilisable hors ligne**.
  - **Relance hors ligne** avec jeton d'accès expiré : la session reste `Authenticated` (profil lu dans le jeton d'identité), les jetons ne sont **pas** effacés, aucune redirection vers l'accueil. Favoris locaux, toggles et file restent actifs ; la file est rejouée au retour du réseau (déclencheurs de US4.2).
  - **Seul un refus explicite du serveur d'authentification** (réponse 400/401 du point de refresh : refresh token expiré, révoqué ou session SSO échue) déconnecte, comme aujourd'hui. Un échec réseau, un délai dépassé ou une réponse 5xx/429 **ne déconnecte pas**.
  - Tant que le rafraîchissement n'a pas pu aboutir, aucun jeton expiré n'est présenté à l'API : les requêtes partent sans jeton ou échouent faute de réseau ; les écritures de favoris sont rejouées plus tard (401 traité comme « à réessayer »).
  - La **fraîcheur du jeton n'est recontrôlée qu'en ligne** : au prochain appel API, l'échec d'authentification déclenche le rafraîchissement existant. Après un refus à la reprise, la file reste liée au compte et est rejouée à sa reconnexion (FR-006).
  - Le flux de connexion, d'inscription, de déconnexion volontaire et la purge du cache au logout sont **inchangés**.
  - **Rattachement** : FR-014 est couverte par la story technique interne **« User Story T — Session hors ligne avec jetons en cache »**, **SC-007**, les tests `SessionRepositoryTest`/`AuthServiceRefreshTest` et la validation V7/V7bis. *(amendé post-checklist 2026-12-09 — M-1)*

### Key Entities

- **Store favori durable** (nouveau, Room) : `favorite_quiz` + `favorite_pending_op` — source de vérité UI, survit à la purge et au logout.
- **Cœur** : IconButton en fin de header de `QuizCard`, toggle optimiste, icône `Heart`, annonce d'état localisée ; première action interactive d'une carte quiz.
- **Écran « Quiz favoris »** : route poussée, cartes pleines, ordre `LIKED_AT DESC`, connecté = filtre serveur `liked`, anonyme = local.
- **Raccourci Explorer** : rangée `li:heart` + « Quiz favoris » + chevron au-dessus des segments (maquette `878:4772`).
- **Merge au login** : push des favoris locaux manquants + pull `GET /quiz-likes` + alignement (serveur fait foi) ; **file d'actions hors ligne** (FIFO, dernière action par quiz).
- **`liked` / `LIKED_AT`** (SDK 0.5.0) : filtre et tri serveurs de la liste connectée — vocabulaire serveur « like », produit « favori » (Q2=A).

## Success Criteria *(mandatory)*

- **SC-001**: 100 % des toggles cœur (connecté ou anonyme, en ligne ou hors ligne) aboutissent à un état local correct persistant entre les sessions (relance d'app) ; jamais d'état bloquant ni d'attente réseau visible.
- **SC-002**: L'écran « Quiz favoris » liste exactement les favoris attendus (connecté : la liste serveur `liked=true`, ordre liké-récent-d'abord ; un favori devenu invisible n'y apparaît pas) ; anonyme : les favoris du store dont l'instantané est connu ; états vide/erreur/hors ligne conformes.
- **SC-003**: Après login : les favoris anonymes sont **présents côté serveur** (vérifiés par `GET /quiz-likes`) ; après logout : les cœurs restent visibles localement ; après re-login : la réconciliation ne crée ni doublon ni perte (409/404 tolérés).
- **SC-004**: Migration Room 3 → 4 additive vérifiée sur un appareil avec cache existant ; `4.json` généré et revu ; `RoomMigration3To4Test` vert.
- **SC-005**: SDK **0.5.0 publié avant validation** (tag via `includeBuild`, version publiée dans `libs.versions.toml`) ; toutes les chaînes nouvelles présentes dans `values`, `values-en`, `values-fr` ; `feed_cd_favorite` réutilisée. *(Amendé 2026-12-09 : « publié » remplacé par « SDK 0.5.0 du `main` api via `includeBuild` » tant que l'app n'est pas en production.)*
- **SC-006**: 0 régression : Explorer (contenu, ordre, cache, hors ligne), Rechercher (FTS, pertinence, filtres/tris EXP-02B, reset) et cartes EXP-02C (auteur, badge) passent leurs tests existants sans modification d'assertion ; validation sur appareil : cœur clair/sombre, TalkBack, anonyme→login→logout complet.
- **SC-007**: Relance en mode avion avec un jeton expiré : l'utilisateur reste connecté, ses cœurs et sa file fonctionnent ; au retour du réseau la file est rejouée et le jeton rafraîchi sans reconnexion ; un refresh token révoqué ou échu déconnecte toujours.

## Assumptions

- **Q1=A (acté 2026-12-08)** : favoris anonymes locaux, serveur pour les connectés.
- **Appareil personnel** : au logout, les favoris restent visibles localement (une seule liste par appareil, non scopée par compte) — hypothèse MVP documentée ; un scoping par compte est une extension future.
- **Le serveur fait foi pour un compte** après réconciliation (pas de résolution d'horodatage) ; la file hors ligne est « dernière action par quiz ».
- **Inventaire des favoris** : volume MVP ≪ 1000 par utilisateur/appareil ; la liste brute `GET /quiz-likes` (non paginée) reste l'outil d'hydratation/merge.
- **`Heart` disponible** dans `icons-lucide` (à vérifier comme `BadgeCheck` en son temps — EXP-02C) ; sinon icône équivalente Lucide validée visuellement.
- **Choix de plan (gate 2, détaillés dans `plan.md` § Choix contestables)** : colonne `isFavorite` inerte ; instantané JSON autonome ; pas de note « favoris locaux » ; déclencheurs de file sans observateur de connectivité ; favoris d'un autre compte retirés à la connexion ; retrait anonyme d'un favori rattaché rejoué ; test de migration en `iosTest`.

## Clarifications — tranchées le 2026-12-08

> Décisions de l'utilisateur : **A aux six questions**. Numérotation identique à la spec API miroir.

- **Q1 — Favoris anonymes.** **Retenu : A**, persistance locale seule (store Room durable), likes serveur pour les connectés, merge au login. *Non retenu : B (device id côté API)* — identité pseudonyme serveur que rien ne justifie (nettoyage, RGPD, spam). *Non retenu : C (abandon du critère 4)* — contredit un critère écrit de PLANT-18.
- **Q2 — Vocabulaire.** **Retenu : A**, « like » serveur / « favori » produit. *Non retenu : B (renommer le serveur)* — contrat cassé par purisme. *Non retenu : C (« like » partout)* — renie la maquette et l'i18n livrée.
- **Q3 — Liste PLANT-53.** **Retenu : A**, filtre `liked` + tri `LIKED_AT` sur `/quizzes/search`. *Non retenu : B (endpoint dédié)* — data source et serveur dupliqués. *Non retenu : C (liste brute + N+1)* — fragile, sans ordre.
- **Q4 — Écran PLANT-53.** **Retenu : A**, écran dédié « Quiz favoris », liste simple sans filtre ni tri, accès par le raccourci Explorer. *Non retenu : B (origine « Favoris » dans la feuille de Rechercher seule)* — contredit le parcours Figma. *Non retenu : C (les deux)* — hors périmètre ; extension possible ensuite.
- **Q5 — Sync local↔serveur.** **Retenu : A**, merge au login + file minimale hors ligne. *Non retenu : B (sync bidirectionnelle)* — hors MVP (constitution). *Non retenu : C (mondes étanches)* — favoris anonymes perdus à la connexion. *Non retenu : D (cœur strict réseau)* — seul contrôle mort hors ligne.
- **Q6 — État initial des cœurs.** **Retenu : A**, `GET /quiz-likes` une fois par session + store. *Non retenu : B (`isLiked` sur `QuizDtoOut`)* — jointure à chaque page, store local de toute façon nécessaire. *Non retenu : C (état par quiz)* — N+1.

## Out of Scope

- Rangée « Quiz récemment consultés » (maquette `878:4778`, non planifiée) ; recherche/filtres/tris **dans** l'écran favoris ; origine « Favoris » dans la sheet EXP-02B (extension future, Q4=C) ; compteurs de likes ; partage ; boutons « Jouer »/FAB de la variante Full de carte ; détail de quiz au tap (EXP-04, **livré** le 2026-12-09 : `specs/006-detail-quiz/`, le cœur du détail lit ce même store) ; scoping des favoris par compte (une liste par appareil en v1) ; sync bidirectionnelle/moteur offline complet ; iOS spécifique au-delà du code commun (`iosSimulatorArm64Test` requis) ; modification des 5 onglets de la bottom bar ; refonte du flux d'authentification (connexion, inscription, déconnexion volontaire — inchangés, FR-014).
- Landing EXP-02C (terminé) ; `.specify` non tracké côté api — non touchés.

## Traçabilité

- Tranche API : `api/specs/EXP-05-quiz-favoris/spec.md` (PLANT-18/53 — endpoints like existants, filtre `liked` + `LIKED_AT`, SDK 0.5.0, resserrage authz du like).
- Issues Linear : **PLANT-18**, **PLANT-53** — équipe PLANT (le lead gère le tracking ; cette spec ne modifie pas Linear).
- Maquette Figma v3 (guide, pas interface finale) : page `0:1` — « Quiz Card » **`Style=Full` (`97:3036`)** (bouton icône 38×38 en fin de rangée de titre = slot cœur ; rangée « Jouer » hors périmètre) ; **« Quiz favoris » (`882:4791`)** (app bar small, 3 cartes pleines, bottom bar, aucun contrôle) ; **Explore (`469:4488`)** (raccourcis `878:4772` « Quiz favoris » + `878:4778` « Quiz récemment consultés », segments, feed).
- Specs antérieures et **flow-backs attendus en fin de tranche** : `specs/001-parcourir-quiz-disponibles/` (**FR-010 supersédée** : la carte gagne le cœur, seule action ; le reste de la carte inchangé) ; `specs/002-rechercher-quiz/` (les cartes des résultats portent aussi le cœur — FR-011 amendée sur ce point seul) ; `specs/003-filtrer-trier-quiz/` (Explorer reste sans filtres ; l'écran favoris n'ajoute rien à la sheet) ; `specs/004-rechercher-quiz-par-auteur/` (cartes inchangées hors cœur).
- Constitution : `.specify/memory/constitution.md` (cache = consultation ; pas de moteur de sync sans spec dédiée — la présente spec est cette spec, minimale ; i18n 3 dossiers ; SDK publié avant validation ; gates).
- claude-mem : observations des phases specify/clarify (chantier « Quiz favoris », PLANT-18+53).

## Révision — flow-back 009 (2026-12-14, PLANT-48 / PLANT-65 / PLANT-69)

- Les noms d'espèces suivent la **langue de l'appareil** (`Accept-Language`). Le snapshot des favoris est reconstruit avec les nouveaux noms au prochain chargement en ligne ; hors ligne, les anciens noms restent affichés.
- Room **v6** : `taxon.vernacularLanguage` enregistre la langue demandée ; une entrée d'une autre langue est périmée.
- Détail : `specs/009-creer-quiz-recherche-especes/`.
