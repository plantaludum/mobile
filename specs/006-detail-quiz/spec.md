# Feature Specification: EXP-04 — Écran « Quiz Detail » : consulter un quiz avant de s'engager (mobile)

**Feature Branch**: `feat/exp-04-detail-quiz` (à créer en phase implement — **aucune branche créée** à ce stade)

**Produit (ID stable)**: `EXP-04` (Linear **PLANT-46** « Voir le détail (simple) d'un quiz » + sa sous-tâche **PLANT-59** pour son volet affichage ; miroir `api/specs/EXP-04-detail-quiz/spec.md`). **Numérotation** : `006` continue la séquence `001`..`005` du dépôt mobile (001=EXP-01, 002=EXP-02A, 003=EXP-02B, 004=EXP-02C, 005=EXP-05) ; l'identifiant produit `EXP-04` est celui **déjà réservé** pour le détail par `specs/001` FR-013 (« le tap NE DOIT PAS encore ouvrir l'écran de détail (EXP-04) »), `specs/002` FR-011 amendée, `specs/004` l. 169 et `specs/005` § Hors périmètre (« détail de quiz au tap (EXP-04) »). Slug `detail-quiz` commun aux deux dépôts, d'après le nom d'écran Figma (`890:4537` « Quiz Detail »).

**Created**: 2026-12-09 | **Updated**: 2026-12-10 (retours de la gate 3 intégrés : zone cliquable, panneau « Informations », état favori du détail, position de liste au retour — voir § Retours de gate 3)

**Status**: **Specified — décisions de l'utilisateur intégrées (2026-12-09)** ; plan : [plan.md](./plan.md) (en attente de revue par l'utilisateur, gate 2). **Dépend de l'API EXP-04** (`api/specs/EXP-04-detail-quiz/`) et du SDK api **0.6.0** (via `includeBuild`, publication différée).

**Input**: Linear PLANT-46 — « En tant qu'utilisateur, je veux consulter le détail d'un quiz, afin de savoir à quoi m'attendre avant de m'engager dans une partie. » Critères : (1) un bouton permet de lancer le quiz directement depuis cet écran ; (2) si le quiz est un favori, l'état favori est visible et modifiable depuis cet écran. Notes : noms des pays dans la langue de l'utilisateur ; l'organe de la SpecieCard de la maquette n'est pas stocké/défini, on ne l'affiche pas. PLANT-59 (enfant) fournit côté API les données du panneau d'information : heure d'observation, localisation précise, institution source, URL de référence (stockage seul pour cette dernière).

## Décisions actées (revue de spec de l'utilisateur, 2026-12-09)

| # | Sujet | Décision | Où |
|---|---|---|---|
| **D1** | Accès anonyme | Le détail s'ouvre aussi **sans compte** (l'API le sert avec scoping de visibilité) ; quiz invisible ⇒ 404 ⇒ message dédié + retour. | FR-001, US1 |
| **D2** | Localisation | Valeur GBIF **telle quelle, langue source** (`locality`) ; **aucun reverse geocoding** ; seul le **pays** est localisé depuis `countryCode`. | FR-005, FR-013 |
| **D3** | « Lancer une partie » | Bouton **présent et actif**, action **placeholder** (« bientôt disponible »), **un seul point de branchement `onPlayClick`** pour l'épic Jeu. | FR-007, US4 |
| **D4** | Panneau « Informations » | **Tap sur l'image** bascule Default ↔ Information (état local par carte). | FR-004, US2 |
| **D5** | Images — **note de l'utilisateur** | Les images d'espèce sont des **médias d'observation** ; l'API charge le détail par un **endpoint dédié** (`GET /quizzes/{id}/detail`), **jusqu'à 3 images par espèce** (1-2 si le taxon n'a que 1-2 médias), en les **récupérant à la demande depuis GBIF** (batché, rythmé) quand l'espèce n'a pas de média en base. Le mobile **ne choisit rien** : il rend ce que l'API sert, et **re-sollicite** brièvement l'endpoint tant que des espèces sont `PENDING`. *Remplace la Q2 du draft (repli cache-only — ANNULÉ).* | FR-003, FR-010, FR-014 |
| **D6** | URL source | Stockée côté API, **non exposée**, **non affichée** (la maquette n'a pas de rangée). | FR-013 |
| **D7** | Rangées absentes | Masquées **une à une** (motif EXP-01 NQ1=A) : le panneau se réduit. | FR-004 |
| **D8** | Hors ligne | Détail d'un **favori** : repli instantané EXP-05 (`FavoriteQuizEntity.speciesJson`), **pas de nouvelle table Room** ; non-favori hors ligne : erreur + retry. | FR-008 |
| **D9** | SDK | SDK api **0.6.0** (additif), `includeBuild`, publication différée (décision 0.5.0 debout). | FR-010 |

## Contexte

Sixième temps de l'épic « Explorer les Quiz » (EXP-01 feed, EXP-02A recherche, EXP-02B filtres/tris, EXP-02C auteur, EXP-05 favoris). Trois spécificités :

1. **C'est la destination que les specs attendent depuis EXP-01** : le tap sur une carte est un no-op *« until the detail screen exists »* (KDoc de `QuizCard`). Cette spec le déverrouille : Explorer, Rechercher et l'écran favoris deviennent des **points d'entrée** du détail.
2. **Le cœur EXP-05 se branche tel quel** : l'état favori du détail = le store local + le toggle optimiste existants (`FavoriteRepository.toggle`, `favoriteIds: Flow<Set<String>>`) — **aucune nouvelle couche d'état**.
3. **Le panneau « Informations » affiche exactement les champs que PLANT-59 fait stocker côté API** (node `890:4759`) et **le serveur complète les images à la demande** (D5) : le mobile n'a rien à récupérer lui-même, il rend `getQuizDetail` et gère l'état intermédiaire `PENDING`. La maquette est un **guide, pas l'UI finale** : les écarts assumés sont consignés § Écarts maquette.

## Maquette (Figma VTyosuTSS8I19CmvY2nKM5, lue le 2026-12-09)

- **Screen Quiz Detail `890:4537`** : app bar **Medium/Flat** — retour (chevron), **deux** actions finales : une icône non identifiée (`97:2812`, hors périmètre — probablement partage) et **`LiHeart`** (cœur favori) ; headline « Nom du quiz », supporting text « Par Auteur ». Sous l'app bar : « 3 espèces » (`912:5178`, 16sp medium). Corps : liste **verticale** de 3 Specie Cards (`912:5383`/`5422`/`5460`). Bas : dégradé 93 px (`890:4578`) portant un **Button Round/Small « Lancer une partie »** (`890:4579`). Bottom bar : onglet Explorer sélectionné.
- **Specie Card `912:5260`** : bloc texte (vernaculaire `on-primary-container` 12sp régulier, scientifique italique `on-surface`) puis **rangée horizontale de 3 Specie Image Cards** de 223 px.
- **Specie Image Card `890:4758`** : **deux vues** — *Default* (`890:4707`, image pleine + bouton icône tonal XSmall en bas-droite portant une illustration **fleur** = marqueur d'**organe**, non affiché) et *Information* (`890:4759`) : panneau « Informations » avec 4 rangées — **`circle-user-round` créateur • licence** (`890:4803`), **`earth` pays › localisation précise** (`890:4816`), **`calendar` date + `clock-4` heure** (`890:4955`/`890:4983`), **`database` institution** (`890:4985`).
- **Aucune rangée « references/URL source »** → D6. Les **interactions prototype** n'ont pas pu être lues → D4 (tap sur l'image).

## État des lieux (lecture seule, `mobile` `main@ffdf48d` == origin, 2026-12-09)

Arbre **propre** — aucun fichier non commité à préserver.

- **Carte partagée** : `QuizCard` (`features/explore/presentation/feed/components/QuizCard.kt`) — `(quiz, isFavorite, onToggleFavorite, modifier)`. KDoc : *« a tap on the card body does nothing until the detail screen exists »* — le slot clic (`onQuizClick`) est **à créer**, sans casser les 3 appelants. Carrousel de `QuizSpeciesCard` (`SpeciesCard.kt`, base du bloc noms + image 223 dp + `ImageAttribution`).
- **Trois points d'entrée** : `FeedScreen.kt` l. 192, `SearchScreen.kt` l. 194, `FavoritesScreen.kt` l. 129 ; les ViewModels ont déjà le pattern d'action (`FeedAction.OnToggleFavorite`) ; `OnQuizClick` se propage à `AppShell` comme `onFavoritesClick`.
- **Navigation** : `AppShell` — `NavHost` type-safe, routes `@Serializable` ; précédent de route **poussée** : `FavoritesRoute` (`TopLevelDestination.kt` l. 27 ; `AppNavigationBar.kt` l. 40 garde Explorer sélectionné). Le détail suit le motif : `@Serializable data class QuizDetailRoute(val quizId: String)` — **première route avec argument** du dépôt.
- **Domaine** : `Quiz(id, name, species, createdAt, authorName?, isOfficial)` ; `QuizSpecies(taxonId, scientificName, vernacularName?, imageUrl?, attributionText?, licenseType?, displayName)`. Le détail a son propre domaine → feature dédiée (motif `features/favorites`).
- **Favoris (EXP-05, main)** : `FavoriteRepository` (`favoriteIds`, `toggle(quiz)` optimiste + file, `rememberSnapshots`, `likedPage`, `observeFavoriteQuizzes`) ; `FavoriteQuizEntity` : instantané durable (`name/createdAt/authorName/isOfficial/speciesJson`). `toggle` exige un `Quiz` → le détail en **dérive un** (`QuizDetail.toQuiz()`).
- **Room v4**, `CacheMaintenanceDao.clearCache()` purge `quiz`+`taxon` ; **le détail n'ajoute aucune table** (D8).
- **Data** : `DefaultQuizRepository` (feed réseau-d'abord + cache), `QuizSearchRemoteDataSource`, `FavoriteRemoteDataSource`. **Aucun code mobile n'appelle `QuizzesApi.getQuiz`** ; le nouvel `getQuizDetail` (SDK 0.6.0) est **consommé uniquement par cette feature**. `TaxonMetadataResolver` : écriture réservée à `replaceFeed` — le détail est **lecture seule** (invariant).
- **Pas de `kotlinx-datetime`** dans les dépendances (`kotlin.time.Instant` seulement) : pays, date et heure sont formatés par un **`expect/actual` plate-forme** (`java.util.Locale` + `java.text.DateFormat`/`SimpleDateFormat` sur Android, `NSLocale`/`NSDateFormatter` sur iOS) — **aucune nouvelle dépendance**.
- **i18n** : `composeResources` `values`/`values-en`/`values-fr` ; réutilisables : `feed_action_play`, `feed_image_unavailable`, `feed_cd_favorite`/`_remove`, `favorites_cd_back`, `feed_error`/`feed_retry`/`feed_offline`. À créer : titre d'écran (dynamique), `detail_action_start`, `detail_species_count`, libellés du panneau, `detail_coming_soon`, `detail_images_loading`, `detail_not_found`, lecteur d'écran du toggle.
- **Réseau** : le client n'a pas de timeout de requête dédié au détail ; l'API borne **son** attente à 4 s (budget de remplissage) — une requête de détail dure donc ≤ ~5 s en cas de quiz froid.
- **Gates** (constitution) : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test` quand le commun/iOS est touché, `:androidApp:assembleDebug` avant merge.

## Décisions techniques proposées (contestables, tranchées par le plan)

1. **Feature dédiée `features/quiz-detail`** (data/domain/presentation) : `QuizDetailRepository.getQuizDetail(id)` → `QuizzesApi.getQuizDetail(id)` réseau-seul ; repli favori hors ligne ; ViewModel dédié.
2. **Route poussée avec argument** `QuizDetailRoute(quizId)` ; `onQuizClick(quizId)` ajouté aux 3 racines, câblé dans `AppShell` ; bottom bar visible, Explorer sélectionné.
3. **Tap sur la carte** : `QuizCard` gagne `onQuizClick: () -> Unit = {}` (défaut : aucune rupture) ; le cœur reste un contrôle séparé.
4. **Écran** : `Scaffold` + `TopAppBar` medium (titre, « Par {auteur} » / `OfficialBadge` / rien), action finale **cœur seul** (`FavoriteButton` réutilisé) ; retour `ArrowLeft`. L'icône `97:2812` n'est pas rendue.
5. **`SpeciesDetailCard`** : bloc noms de `QuizSpeciesCard` réutilisé + `LazyRow` d'`ObservationImageCard` (223 dp, `ImageAttribution` sur la vue Default).
6. **`ObservationImageCard`**, deux vues locales (D4) : Information = 4 rangées icône+texte, chacune **masquée si absente** (D7).
7. **Statut `PENDING`** (D5) : la carte d'espèce affiche un **squelette** + `detail_images_loading` ; le ViewModel **re-sollicite** `getQuizDetail` jusqu'à **3 fois**, espacées de **3 s**, **silencieusement** (sans spinner plein écran), tant qu'au moins une espèce est `PENDING` ; s'arrête dès qu'aucune ne l'est, à la sortie de l'écran, ou sur échec réseau (l'état précédent est conservé). Après la 3ᵉ relance, une espèce encore `PENDING` est rendue comme `UNAVAILABLE`.
8. **`UNAVAILABLE`** : `feed_image_unavailable` à la place du carrousel (aucune relance) ; espèce **sans noms** (taxon non enregistré) : même repli `displayName` que le feed.
9. **Bouton « Lancer une partie »** (D3) : plein bas d'écran sur dégradé, `detail_action_start`, action → snackbar `detail_coming_soon` ; **un seul** `onPlayClick`.
10. **États** : chargement (`LoadingState`), erreur + retry, **404** (`detail_not_found` + retour), offline favori (D8), retour.
11. **Aucune écriture du cache taxon** depuis le détail.
12. **Accessibilité** : cœur = libellés existants ; toggle image/informations = `contentDescription` localisé avec l'état dans l'action ; panneau parcouru en un groupe.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ouvrir le détail depuis une carte (Priority: P1 — PLANT-46)

**Independent Test** : app anonyme → tap sur une carte Explorer → détail (nom, « N espèces », cartes d'espèces) ; retour → même position. Idem depuis Rechercher et l'écran favoris.

**Acceptance Scenarios**:

1. **Given** une carte du feed/de la recherche/des favoris, **When** tap sur l'en-tête (nom du quiz), **Then** navigation vers `QuizDetailRoute(quizId)` ; un tap sur le carrousel ne navigue pas *(gate 3)* ; le cœur ne déclenche **jamais** la navigation.
2. **Given** le détail ouvert, **When** retour, **Then** retour à l'écran d'origine, état de liste préservé.
3. **Given** un appelant anonyme (D1), **When** tap, **Then** le détail s'ouvre — aucune invitation à se connecter.
4. **Given** un quiz invisible (privé/supprimé entre-temps), **When** l'API répond 404, **Then** message dédié + retour, ni crash ni écran vide.

### User Story 2 - Consulter les espèces et leurs informations (Priority: P1)

Chaque espèce affiche ses noms et **jusqu'à 3 images** ; un tap sur une image révèle le panneau « Informations ». Si l'API est encore en train de récupérer les images d'une espèce, un squelette s'affiche puis les images apparaissent.

**Independent Test** : ouvrir un quiz seedé → chaque espèce montre jusqu'à 3 images ; tap sur une image iNaturalist → *(gate 3 : sans ligne créateur•licence, déjà sous l'image)* « Espagne › Marroquina, 28030 Madrid, España », date et heure locales, « iNaturalist ». Tap à nouveau → retour à l'image. Ouvrir un quiz contenant *Lotus corniculatus* (jamais rafraîchi) : squelette puis images (≤ 3 relances).

**Acceptance Scenarios**:

1. **Given** une espèce `READY`, **Then** 1 à 3 cartes image (une observation = une image) ; **Given** `UNAVAILABLE` ou aucune observation, **Then** `feed_image_unavailable` (D5, pas de relance).
2. **Given** une espèce `PENDING`, **Then** squelette + `detail_images_loading` ; **When** l'API la sert `READY` à une relance, **Then** les images remplacent le squelette sans scintillement de la liste ; après 3 relances, rendue comme `UNAVAILABLE`.
3. **Given** une image, **When** tap, **Then** panneau Informations ; pays puis localisation dessous, date et heure sur une ligne, institution *(gate 3)* — chaque donnée n'apparaît **que si elle existe** (D7) ; le **pays** est affiché **dans la langue de l'appareil** depuis `countryCode` ; la **localisation** est la valeur source non traduite (D2) ; **date et heure** sont formatées selon la locale de l'appareil.
4. **Given** une occurrence sans heure (cas fréquent), **Then** la rangée heure est absente — jamais « --:-- ».
5. **Given** l'attribution d'une image, **Then** elle reste visible sur la vue Default (FR-009 de `specs/001`) et le créateur•licence est répété dans le panneau.
6. **Given** un lecteur d'écran, **Then** le toggle annonce l'état dans l'action (« Voir les informations » / « Revoir l'image »).
7. **Given** l'utilisateur quitte l'écran pendant les relances, **Then** elles s'arrêtent (aucun appel orphelin).

### User Story 3 - Favori visible et modifiable depuis le détail (Priority: P1 — critère PLANT-46.2)

**Independent Test** : liker une carte → ouvrir son détail : cœur rempli ; le retirer au détail → retour : carte vide ; l'écran favoris reflète le retrait. Hors ligne : toggle local (store durable).

**Acceptance Scenarios**:

1. **Given** un quiz favori, **Then** le cœur est rempli (`favoriteIds`).
2. **Given** le cœur, **When** tap, **Then** toggle **optimiste** + file serveur si connecté (409/404 tolérés, EXP-05) ; l'état est partagé avec toutes les listes.
3. **Given** un anonyme, **When** tap sur le cœur, **Then** favori local seul — aucun prompt de connexion.
4. **Given** un favori **sans réseau** (D8), **Then** l'instantané rend noms et images, **sans** panneau d'informations, bandeau offline ; retour au réseau → le détail complet au prochain chargement. Un **non-favori** hors ligne : erreur + retry.

### User Story 4 - Lancer une partie (Priority: P1 — critère PLANT-46.1, D3)

**Acceptance Scenarios**:

1. **Given** le détail chargé, **Then** le bouton est visible en bas, libellé `detail_action_start`, action principale.
2. **Given** un tap, **Then** snackbar « bientôt disponible », retour possible ; **aucune navigation morte**.
3. **Given** l'épic Jeu livré, **Then** le même `onPlayClick` navigue vers la partie (branchement unique).

## Requirements fonctionnels

- **FR-001** *(D1, amendée gate 3)* : le tap sur l'**en-tête** d'une `QuizCard` — le bloc nom du quiz, nombre de plantes, auteur — DOIT naviguer vers le détail (Explorer, Rechercher, favoris), **anonyme compris** ; le carrousel d'espèces NE DOIT PAS naviguer ; le cœur DOIT rester indépendant. L'action est annoncée au lecteur d'écran (« Ouvrir le détail du quiz »). Au **retour**, la liste d'origine DOIT retrouver sa position de défilement (Rechercher compris). `specs/001` FR-013 est **supersédée** (flow-back).
- **FR-002** : l'écran DOIT exposer : titre, supporting « Par {auteur} » (USER_REGISTERED connu) **ou** badge Officiel (EDITORIAL) **ou** rien, ligne « N espèces », liste verticale des espèces, bouton « Lancer une partie » ; l'icône `97:2812` n'est PAS rendue.
- **FR-003** *(D5)* : chaque espèce DOIT afficher noms (repli NQ1=A) + **jusqu'à 3 images** servies par l'API (une par observation) + attribution sur la vue par défaut ; le mobile ne sélectionne, ne complète ni ne cache aucune image.
- **FR-004** *(D4, D7, amendée gate 3)* : un tap sur une image DOIT basculer le panneau : pays localisé avec, **sous lui**, la localisation ; date avec l'**heure à sa droite sur la même ligne** ; institution. Le créateur et la licence ne sont **pas** dans le panneau (déjà sous l'image). **Chaque donnée n'apparaît que si elle existe** ; le marqueur d'organe n'est PAS rendu.
- **FR-005** *(D2, note PLANT-46)* : le nom du pays DOIT être rendu dans la langue de l'utilisateur depuis `countryCode` (`expect/actual`, aucune dépendance) ; jamais un libellé anglais GBIF ; code inconnu ⇒ rangée pays masquée.
- **FR-006** *(précisée gate 3)* : l'état favori DOIT venir du store EXP-05 — **aucun** `isLiked` serveur, **aucune** nouvelle persistance — et le cœur du détail DOIT refléter le store **à chaque émission**, y compris une émission survenue pendant le chargement du détail (un quiz liké s'affiche liké, comme sur les cartes).
- **FR-007** *(D3)* : bouton présent et actif, destination = placeholder localisé ; un seul `onPlayClick`.
- **FR-008** *(D8)* : hors ligne, le détail d'un favori DOIT se rendre depuis l'instantané EXP-05 sans les rangées d'information ; un non-favori hors ligne rend l'erreur + retry.
- **FR-009** : états loading / erreur / retry / 404 / offline DOIVENT exister (composants du feed réutilisés) ; retour système fonctionnel.
- **FR-010** *(D5, D9)* : l'écran DOIT consommer **`QuizzesApi.getQuizDetail(id)`** du SDK **0.6.0** (aucun paramètre ; aucune route HTTP ad hoc) ; la réponse est le **seul** modèle du détail (`QuizDetail`, `SpeciesObservation`, statut `READY/PENDING/UNAVAILABLE`).
- **FR-011** : i18n complète des nouveaux libellés dans **les trois dossiers** ; libellés lecteur d'écran avec état dans l'action.
- **FR-012** : la feature NE DOIT PAS écrire le cache taxon ; lecture seule.
- **FR-013** *(D2, D6)* : le panneau rend **sans traduction** la localisation (langue source) et l'institution brute ; seul le pays est localisé ; date/heure formatées selon la locale ; **l'URL source n'est pas affichée** (non exposée par l'API).
- **FR-014** *(D5)* : tant qu'au moins une espèce est `PENDING`, le ViewModel DOIT re-solliciter `getQuizDetail` **au plus 3 fois**, espacées de **3 s**, silencieusement ; arrêt à la sortie de l'écran ou sur échec réseau (état conservé) ; aucune autre boucle de requêtes.

## Hors périmètre

Flux de jeu réel (épic Jeu) ; écran Espèces ; `isLiked` serveur ; partage (icône `97:2812`) ; marqueur d'organe ; affichage de l'URL source ; « quiz récemment consultés » ; boutons « Jouer » sur les cartes de liste ; modification des 5 onglets ; nouveau cache Room dédié ; reverse geocoding ; UI iPad/paysage spécifique ; mise en cache hors ligne du détail complet ; polling au-delà de 3 relances / pull-to-refresh.

## Écarts maquette assumés

- Icône `97:2812` et marqueur d'organe non rendus (notes PLANT-46).
- États **squelette** (`PENDING`) et **image indisponible** absents de la maquette (conséquence du remplissage GBIF à la demande).
- Cible tactile du cœur 48 dp (précédent EXP-05 M-3).

## Retours de gate 3 (2026-12-10)

Retours de l'utilisateur après sa validation sur appareil, corrigés avant merge :

1. **Position de liste au retour (V2)** : depuis Rechercher, le retour d'un détail remettait la liste en haut. Cause : un effet de composition indexé sur le terme se relançait quand l'écran revenait. Correction : le retour en haut est un événement ponctuel du ViewModel, émis au redémarrage d'une première page (nouveau terme, filtre, tri). FR-001.
2. **Zone cliquable de la carte** : seule la zone du nom (en-tête) ouvre le détail. FR-001.
3. **Cœur du détail** : un quiz liké s'affichait non liké sur le détail. Cause : l'état favori était copié avant la requête, et une émission du store pendant le chargement était ignorée. Correction côté mobile seul (pas de champ API) : l'état d'écran combine le store à chaque émission. FR-006.
4. **Panneau « Informations »** : heure à droite de la date, localisation sous le pays, créateur et licence retirés. FR-004.

## Flow-back prévu

- `specs/001-parcourir-quiz-disponibles/spec.md` FR-013 : « tap = no-op jusqu'à EXP-04 » → **supersédée** par FR-001.
- `specs/005-quiz-favoris/spec.md` § Hors périmètre (« détail de quiz au tap (EXP-04) ») : livré, pointer vers `006`.
- KDoc `QuizCard` (« until the detail screen exists ») à mettre à jour ; `specs/002` FR-011 amendée : navigation vers le détail **livrée**.

## Améliorations proposées aux descriptions Linear (signalées, non appliquées)

1. **PLANT-46, critère 1** : *« le bouton est présent et actif ; la navigation vers le flux de jeu arrive avec l'épic Jeu »*.
2. **PLANT-46, note pays** : le pays est localisé côté mobile depuis `country_code` (GBIF ne fournit que l'anglais).
3. **PLANT-46** : l'icône `97:2812` reste hors périmètre.
4. **PLANT-59** : volet mobile — les quatre données sont affichées dans le panneau ; l'URL de référence est stockée mais non affichée ; heure et localisation sont souvent absentes (jeux institutionnels) — l'UI masque les rangées vides.
5. **PLANT-46/59** : les images viennent du **read-through GBIF** de l'API (note de l'utilisateur), pas d'un choix mobile ; un quiz froid peut afficher brièvement des squelettes.

## Révision — flow-back REF-01 (2026-12-13, PLANT-64)

- Les ids de taxon sont des **ids Catalogue of Life** (`String`, ex. `3W7ZK`) partout dans l'app : modèles, cache Room, navigation (`SpeciesSelectRoute.excludedTaxonIds: List<String>`). SDK api **0.8.0**, consommé par `includeBuild`, sans release.
- Room **v5** : `MIGRATION_4_5` recrée `taxon` et `quiz_taxon_cross_ref` en `TEXT`, vide le cache `quiz` et met `favorite_quiz.speciesJson` à `NULL` ; tout se recharge au prochain rafraîchissement.
- `SpeciesObservation.creator` est retiré (jamais affiché) ; le crédit affiché reste `attributionText`. Le détail ne déclenche plus de remplissage GBIF par défaut côté api : une espèce sans photo en cache s'affiche indisponible.
- Détail côté api : `api/specs/REF-01-referentiel-taxonomique-ingestion/`.

## Révision — flow-back 009 (2026-12-14, PLANT-48 / PLANT-65 / PLANT-69)

- Les noms d'espèces du détail suivent la **langue de l'appareil** (`Accept-Language`, repli anglais côté API) ; l'application n'applique aucun repli de langue. Le détail ne passe pas par le cache taxon de Room.
- Détail : `specs/009-creer-quiz-recherche-especes/`.
