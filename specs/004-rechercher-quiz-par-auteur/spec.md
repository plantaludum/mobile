# Feature Specification: EXP-02C — Rechercher un quiz par auteur & afficher l'auteur / le badge « Officiel » sur les cartes (mobile)

**Feature Branch**: `feat/exp-02c-rechercher-quiz-par-auteur` (à créer en phase implement — **aucune branche créée** à ce stade)

**Produit (ID stable)**: `EXP-02C` (Linear **PLANT-50** parent, **PLANT-51** tranche mobile ; miroir `api/specs/EXP-02C-rechercher-quiz-par-auteur/spec.md`). L'identifiant continue la séquence `002`/`003` de l'épic « Explorer les Quiz » ; choix de numérotation contestable, consigné ici.

**Created**: 2026-12-06 | **Updated**: 2026-12-07 (décisions clarify gate 1 intégrées ; `plan.md` écrit)

**Status**: **Approved** — décisions utilisateur du **2026-12-06 (gate 1, Q1..Q6)** intégrées ci-dessous ; `plan.md` écrit en phase `speckit-plan` ; **gate 2 approuvée le 2026-12-07** (amendements intégrés) ; aucun code, aucune branche, aucun commit.

**Input**: Linear PLANT-50 / PLANT-51 — « En tant qu'utilisateur, je veux rechercher des quiz en écrivant le nom d'un auteur, afin de trouver rapidement les quiz créés par la communauté. » Critères : (1) le nom de l'auteur est pris en compte dans la recherche de quiz ; (2) **voir l'auteur du quiz sur la carte si le quiz n'est pas un quiz système** (maquette Figma pour le design de la carte avec le nom de l'auteur).

## Contexte

Quatrième US de l'épic « Explorer les Quiz » après EXP-01 (feed paginé), EXP-02A (recherche par titre FTS) et EXP-02B (filtres/tri sur Rechercher). EXP-02C élargit la **boîte de recherche unique** au nom d'auteur (côté serveur, sans nouveau champ mobile) et enrichit la **carte de quiz** partagée par Explorer et Rechercher : une **ligne auteur** pour les quiz communautaires, un **badge « Officiel »** (sans nom) pour les quiz éditoriaux.

> **Flow-back assumé (à jour, décisions Q5=B/Q6=A)** : la FR-016 d'EXP-02B fixait « les cartes ne changent pas en v1 (pas de pastille d'origine, pas de compteur de popularité, **pas de nom d'auteur**) ». EXP-02C **supersède cette invariance pour deux éléments, et deux seulement** : (1) la **ligne auteur** des quiz communautaires ; (2) le **badge « Officiel »** des quiz éditoriaux — ce dernier est une marque d'origine (icône seule, gate 2) limitée à l'origine *officielle* (pas de pastille « Communautaire », pas de pastille par type). Les autres invariances de la FR-016 restent en vigueur : pas de compteur de popularité, nom/compteur de plantes/image/attribution inchangés.

## Décisions actées (gate 1 — utilisateur, 2026-12-06)

| # | Décision | Effet mobile |
|---|---|---|
| Q1=A | Recherche combinée titre **OU** auteur dans la boîte unique (`name` serveur élargi) | **aucun changement de flux mobile** : la même saisie matche aussi les auteurs ; aucun nouveau champ ni segment |
| Q2=B / Q3=A | (API) miroir local `user_profile` synchronisé avec Keycloak ; nom = `username` | transparent côté mobile : l'app affiche ce que l'API renvoie |
| Q4=A | API : `includeAuthor` (search **et** feed), `authorName: String?` plat → SDK **0.4.0** | bump `libs.versions.toml`, data sources envoient `includeAuthor=true`, domaine/cache/mappeurs enrichis |
| Q5=B | **Badge « Officiel » sans nom** (*remplace la proposition A du draft « Plantaludum »*) | le domaine porte l'origine officielle (le SDK expose déjà `QuizDtoOut.type`) ; `QuizCard` gagne le badge ; icône `BadgeCheck` seule, « Officiel » en chaîne d'accessibilité dans les 3 dossiers (gate 2) ; pas de nom sur les cartes officielles |
| Q6=A | Ligne auteur = **nom brut + icône `circle-user-round`** (12–14 dp), sans préfixe | chaîne d'accessibilité « Auteur : %1$s » dans les 3 dossiers ; ligne masquée si `authorName` null |

## État des lieux (lecture seule, `main@5850240`, 2026-12-06 — relu le 2026-12-07)

- **Carte partagée** : `QuizCard` (`features/explore/presentation/feed/components/QuizCard.kt`) sert **Explorer** (`FeedScreen`) et **Rechercher** (`SearchScreen`). Header actuel : titre (`bodyMedium`, `onSurface`) puis une rangée `Leaf` 14 dp + `feed_quiz_species_count` (`bodySmall`, `onSurfaceVariant`). Aucune action sur carte (EXP-01).
- **Domaine** : `Quiz(id, name, species, createdAt)` — **ni auteur, ni origine** ; `QuizMapper.toQuiz` ignore `type`, `visibility`, `author` (id), `assignedTo` du `QuizDtoOut` du SDK (qui expose déjà `type`, avec `EDITORIAL` et la valeur tolérante `UNKNOWN_DEFAULT_OPEN_API`).
- **Recherche** : `DefaultSearchQuizRepository` → `QuizSearchRemoteDataSource` (`GET /api/v1/quizzes/search`, `includeTaxon=true`, `includeTaxonPreview=true`, réseau seul, pas de cache) ; debounce 300 ms, seuil 2 caractères, pertinence par défaut, filtres EXP-02B sur Rechercher uniquement, application temps réel (révision PLANT-47). Segment « Personnes » : **réservé, non implémenté** — la recherche par auteur vit dans le segment **Quiz**.
- **Feed** : `PlantaludumQuizRemoteDataSource` (`GET /api/v1/feed`, `includeTaxon=true`, `includeTaxonPreview=true`) → cache Room (TTL, repli hors ligne).
- **i18n** : `composeResources` `values` (base EN) / `values-en` / `values-fr` ; `feed_quiz_species_count` ; `search_placeholder` générique.
- **Cache Room** : `PlantaludumDatabase` **version 2** (`MIGRATION_1_2`) ; `QuizEntity(id, name, isFavorite, cachedAt, createdAt)` ; schémas exportés `shared/schemas/…/1.json`, `2.json` ; aucun test de migration existant (pas de `MigrationTestHelper`).
- **SDK** : `plantaludum-apiSdk = "0.3.0"` (`gradle/libs.versions.toml`) ; l'API porte un bump **0.4.0** local non publié ; validation finale = build depuis `api/sdk` au tag via l'`includeBuild` existant (décision M1-b d'EXP-02B).
- **Maquette Figma v3** (page `0:1`, guide PAS interface finale) : composant « Quiz Card », variante **`Style=Full` (97:3036)** — la rangée de métadonnées (Frame 310, 790:6246) porte **deux groupes** : `leaf` + « 6 plantes », puis, séparé (x=84), **`circle-user-round` (Lucide 12 dp) + nom d'auteur** (placeholder « user »). Variantes `Style=No buttons` (100:2403) et `Style=Row` (120:2239) sans slot auteur. **La maquette ne montre aucun badge « Officiel »** : le design du badge est tranché à la gate 2 (icône `BadgeCheck` seule, voir `plan.md` §C), à reporter ensuite dans Figma.
- `git status` mobile : arbre propre hors `specs/004-…` non tracké.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - La recherche trouve les quiz par nom d'auteur (Priority: P1 — critère PLANT-50.1)

**Why this priority**: critère 1 ; **aucune UI mobile nouvelle** — la sémantique change côté serveur, le contrat documente l'élargissement.

**Independent Test**: sur la base dev enrichie (seeders API : pool d'auteurs + miroir), taper le `username` d'un auteur dans Rechercher → ses quiz visibles apparaissent, correspondances titre d'abord ; « pres fleur » retourne toujours « Les fleurs des prés ».

**Acceptance Scenarios**:

1. **Given** Rechercher avec le `username` d'un auteur (≥ 2 caractères), **When** le debounce se déclenche, **Then** les quiz visibles de cet auteur sont listés (aucune requête nouvelle, aucun écran nouveau).
2. **Given** un terme qui matche des titres **et** un auteur, **When** les résultats arrivent, **Then** les correspondances titre arrivent avant les correspondances auteur-seul (ordre serveur, non retravaillé côté mobile).
3. **Given** la même recherche avec des filtres d'origine/tri actifs, **When** elle s'applique, **Then** terme **et** filtres se combinent comme aujourd'hui (temps réel, reset, « Mes quiz » inchangés).
4. **Given** Rechercher sans terme ou < 2 caractères, **When** l'écran est affiché, **Then** comportement EXP-02A/02B strictement inchangé (invitation, seuil, états vide/erreur, hors ligne).
5. **Given** la recherche du mot « plantaludum », **When** les résultats arrivent, **Then** aucun quiz officiel n'est retourné *par nom d'auteur* (Q5=B : les officiels n'ont pas de nom) — comportement serveur, aucune logique mobile.

### User Story 2 - L'auteur apparaît sur les cartes des quiz communautaires (Priority: P1 — critère PLANT-50.2, PLANT-51)

**Why this priority**: critère 2 ; présentation nouvelle (maquette `97:3036`).

**Independent Test**: Explorer et Rechercher avec `includeAuthor=true` : chaque carte d'un quiz communautaire dont le nom d'auteur est connu montre « icône + nom » sur la rangée de métadonnées ; une carte sans nom connu n'affiche aucune ligne d'auteur.

**Acceptance Scenarios**:

1. **Given** un quiz communautaire avec `authorName` connu, **When** sa carte est affichée (Explorer **ou** Rechercher), **Then** la rangée de métadonnées montre : `Leaf` + nombre de plantes, puis, séparé, `circle-user-round` (12–14 dp) + le nom **brut** (sans « par ») — `bodySmall`, `onSurfaceVariant`, comme la maquette `97:3036`.
2. **Given** un quiz sans nom connu (`authorName` null — auteur absent du miroir serveur), **When** sa carte est affichée, **Then** **aucune** ligne d'auteur n'apparaît (pas de « Inconnu », pas de placeholder) ; le compteur de plantes reste seul.
3. **Given** une carte affichée, **When** un lecteur d'écran la parcourt, **Then** la ligne auteur est annoncée « Auteur : X » / « Author: X » (clé `feed_cd_author`, 3 dossiers) et l'icône reste décorative.
4. **Given** un nom d'auteur long, **When** la carte est affichée, **Then** la rangée reste sur une ligne : le nom est tronqué avec ellipse, le compteur de plantes garde la priorité d'affichage.
5. **Given** le cache Room utilisé hors ligne (feed par défaut), **When** une carte en cache porte un nom d'auteur, **Then** la ligne s'affiche depuis le cache ; **When** l'entrée du cache est antérieure à la feature, **Then** la ligne est masquée (dégradation douce, aucune erreur, aucun re-téléchargement forcé).

### User Story 3 - Le badge « Officiel » identifie les quiz éditoriaux (Priority: P1 — décision Q5=B)

**Why this priority**: décision utilisateur Q5=B ; remplace le nom « Plantaludum » du draft ; seul élément de carte absent de la maquette.

**Independent Test**: les 3 quiz éditoriaux (seed PROD) montrent l'icône « Officiel » (`BadgeCheck`) sur Explorer **et** Rechercher, sans nom d'auteur ; aucun quiz communautaire ne montre le badge.

**Acceptance Scenarios**:

1. **Given** un quiz de type `EDITORIAL`, **When** sa carte est affichée (Explorer **ou** Rechercher), **Then** la rangée de métadonnées montre `Leaf` + nombre de plantes puis le **badge « Officiel » = l'icône `BadgeCheck` seule** (14 dp, sans pastille ni texte visible — `plan.md` §C) ; **aucune** ligne d'auteur.
2. **Given** un quiz communautaire, **When** sa carte est affichée, **Then** **aucun** badge (pas de pastille « Communautaire »).
3. **Given** un quiz `EDITORIAL` dont la réponse porterait un `authorName` (cas non prévu par l'API), **When** sa carte est affichée, **Then** seul le badge (icône `BadgeCheck`) s'affiche (le badge prime ; la ligne auteur n'est jamais montrée sur une carte officielle).
4. **Given** une valeur de type inconnue (`UNKNOWN_DEFAULT_OPEN_API`) ou `SYSTEM_GENERATED`, **When** la carte est affichée, **Then** ni badge ni ligne auteur supplémentaire (le badge ne s'affiche que pour `EDITORIAL`).
5. **Given** un lecteur d'écran, **When** la carte est parcourue, **Then** l'icône annonce « Officiel » / « Official » (chaîne localisée, sans rôle de bouton) ; l'icône reste identifiable en thèmes clair et sombre (contraste non textuel ≥ 3:1).
6. **Given** le cache Room hors ligne, **When** une carte officielle est servie depuis le cache enrichi, **Then** le badge s'affiche ; **When** l'entrée du cache est antérieure à la feature, **Then** le badge est absent jusqu'au prochain rafraîchissement réseau (dégradation douce).
7. **Given** les cartes avant/après la feature, **When** elles sont comparées hors ligne auteur et badge, **Then** rien d'autre ne change (nom, compteur, images, attribution ; aucun compteur de popularité, aucune autre pastille d'origine).

### User Story 4 - Le SDK, le domaine et le cache transportent auteur et origine sans détour (Priority: P2 — dépendance PLANT-52)

**Why this priority**: sans SDK 0.4.0 et sans migration Room, la carte ne peut pas afficher ces éléments ; dépendance bloquante des US2/US3.

**Acceptance Scenarios**:

1. **Given** le SDK 0.4.0 publié (constitution : publication avant validation), **When** `libs.versions.toml` est bumpé, **Then** les data sources feed et search envoient `includeAuthor=true` ; aucune route HTTP ad hoc.
2. **Given** le domaine `Quiz` et le mappeur, **When** la réponse est mappée, **Then** `authorName: String?` et l'origine officielle traversent (domaine, mappeur, cache) sans valeur inventée ; null reste null.
3. **Given** la base Room en version 2 sur un appareil existant, **When** l'app se met à jour, **Then** la migration additive 2 → 3 (colonnes nullable/défaut) s'applique sans perte de cache.
4. **Given** les gates du dépôt, **When** la tranche est livrée, **Then** `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` et `./gradlew :androidApp:assembleDebug` passent.

### Edge Cases

- **Cache antérieur à la feature** : entrées sans nom ni origine → ligne auteur et badge masqués, jamais d'erreur ; le prochain rafraîchissement réseau complète l'entrée.
- **Auteur renommé côté serveur** : le miroir API suit Keycloak (≤ quelques secondes pour un tiers, décision Q2=B) ; l'app affiche ce que le serveur renvoie, **le cache Room hors ligne peut montrer l'ancien nom jusqu'au prochain rafraîchissement** (cache de consultation, pas de compensation).
- **Nom d'auteur long** : ellipse en fin de ligne (US2.4).
- **Anonyme** : recherche par auteur, ligne auteur et badge fonctionnent aussi sans compte (seuls quiz GLOBAL, authz serveur).
- **Quiz générés par le système** : jamais listés (authz serveur) — la carte n'a jamais à les traiter.
- **Réponse sans `includeAuthor`** (client tiers) : l'app envoie toujours `true` après le bump ; aucun état mobile ne dépend d'une réponse non enrichie. Le badge « Officiel » dépend de `type`, présent sans `includeAuthor`.
- **Hors ligne en vue filtrée** : inchangé (connexion requise + « Voir tous les quiz »).

## Requirements *(mandatory)*

> Les FR reflètent les décisions **actées** Q1/Q4/Q5=B/Q6=A. Les choix de conception sont tranchés dans `plan.md` et listés comme contestables pour la gate 2.

- **FR-001** *(Q1=A)*: Le flux de Rechercher NE change PAS : FTS côté serveur (désormais titre OU `username` d'auteur), debounce 300 ms, seuil 2 caractères, pertinence par défaut, filtres/tri EXP-02B, états vide/erreur/hors ligne, segments — aucun nouveau champ, bouton ou écran. La spec documente que la boîte unique matche aussi le nom d'auteur ; le segment « Personnes » (réservé) n'est pas activé.
- **FR-002** *(Q6=A)*: `QuizCard` DOIT afficher, pour tout quiz **communautaire (`USER_REGISTERED`)** dont l'auteur a un nom connu (`authorName != null` ; `EDITORIAL`, `SYSTEM_GENERATED` et types inconnus n'ont aucun nom par construction), une ligne auteur sur la rangée de métadonnées du header : icône **`circle-user-round`** (Lucide, 12–14 dp, décorative) suivie du **nom brut**, sans préfixe, `bodySmall` sur `onSurfaceVariant`, séparée du compteur de plantes par un espacement (maquette `97:3036` / Frame `790:6246`) ; ligne **absente** quand `authorName == null` (aucun libellé de repli) ; nom tronqué avec ellipse sur une ligne. Composant partagé Explorer/Rechercher.
- **FR-003** *(Q5=B, gate 2)*: `QuizCard` DOIT afficher, pour tout quiz **officiel** (type `EDITORIAL`), un **badge « Officiel » constitué de la seule icône `BadgeCheck`** (Lucide, 14 dp) sur la rangée de métadonnées, alignée comme `Leaf`/`circle-user-round`, **sans pastille, sans texte visible, sans nom d'auteur** ; aucun badge pour les autres quiz. Le domaine `Quiz` DOIT porter l'origine officielle (`isOfficial`, dérivée du `type` du SDK) ; le mappeur réseau et le cache Room la transportent. L'icône porte l'annonce localisée « Officiel » / « Official » (`feed_quiz_official`, chaîne d'accessibilité dans les **trois** dossiers) ; non interactive ; teinte sobre cohérente avec la rangée, arrêtée à l'implémentation contre le thème (contraste non textuel ≥ 3:1 clair/sombre) et **validée visuellement par l'utilisateur (V7)**.
- **FR-004**: Le SDK DOIT passer en **0.4.0** (développement via l'`includeBuild` local ; **validation finale sur la version publiée** — tag `sdk-v0.4.0` — consommée via l'`includeBuild` existant, décision M1-b d'EXP-02B ; un `includeBuild` sans ce tag ne vaut pas validation ; la version publiée reste déclarée dans `gradle/libs.versions.toml`) ; les data sources feed et search DOIVENT envoyer `includeAuthor=true` ; `Quiz` (domaine) gagne `authorName: String? = null` et `isOfficial: Boolean = false`, mappés depuis `QuizDtoOut` ; les appels restent exclusivement via le SDK et la couche data existante.
- **FR-005**: Le cache Room DOIT passer en **version 3** avec une migration **additive** (`MIGRATION_2_3` : `authorName` nullable, `isOfficial` `NOT NULL DEFAULT 0`) ; l'écriture du feed par défaut persiste les deux, la lecture les restitue ; schéma `3.json` exporté ; le cache reste un cache de consultation (aucune synchro offline nouvelle), les vues filtrées de Rechercher restent réseau-seul.
- **FR-006** *(Q6=A)*: L'icône auteur est décorative ; la sémantique expose « Auteur : %1$s » / « Author: %1$s » (clé `feed_cd_author`) dans les **trois** dossiers (`values`, `values-en`, `values-fr`).
- **FR-007**: Aucun nouveau contrôle interactif, aucune navigation ; la carte reste sans action (EXP-01) ; l'ordre de tabulation et les annonces du lecteur d'écran restent ceux d'EXP-01/02B, ligne auteur et badge s'insérant dans le groupe sémantique existant du header.
- **FR-008**: Invariance résiduelle : **hors ligne auteur et badge « Officiel »**, les cartes sont exactement celles d'EXP-01/02B (nom, nombre de plantes, image, attribution) ; pas de compteur de popularité, pas d'autre pastille d'origine (FR-016 d'EXP-02B supersédée pour la ligne auteur **et** le badge « Officiel » seuls ; note de contexte).
- **FR-009**: Gates minimales : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` (code commun touché), `./gradlew :androidApp:assembleDebug` avant merge.

### Key Entities

- **`authorName`** : `username` de l'auteur tel que publié par l'API (`includeAuthor=true`) ; transite SDK → domaine → carte et cache ; null = inconnu / officiel / système → ligne masquée.
- **`isOfficial`** : origine officielle (type `EDITORIAL`) ; transite SDK → domaine → carte et cache ; pilote le badge.
- **Ligne auteur** : groupe icône `circle-user-round` + nom, sur la rangée de métadonnées du header de `QuizCard`.
- **Badge « Officiel »** : icône `BadgeCheck` seule sur la même rangée, mutuellement exclusive avec la ligne auteur.
- **Cache Room enrichi** : `QuizEntity` + `authorName` (nullable) + `isOfficial` (défaut 0), migration 2 → 3.

## Success Criteria *(mandatory)*

- **SC-001**: 100 % des recherches par nom d'auteur (dev seedé) retournent les quiz visibles de l'auteur, ordre serveur respecté, sans changement de flux ; « pres fleur » inchangé.
- **SC-002**: 100 % des cartes de quiz communautaires à nom connu affichent la ligne auteur sur Explorer **et** Rechercher ; 100 % des cartes sans nom n'affichent **rien** ; 100 % des cartes officielles affichent le badge « Officiel » et **aucune** ligne auteur ; 0 badge sur une carte non officielle.
- **SC-003**: Migration Room 2 → 3 additive vérifiée sur un appareil avec cache existant (aucune perte, aucune erreur) ; `3.json` généré et revu.
- **SC-004**: 0 régression : sans nom d'auteur ni type officiel, Explorer (contenu, ordre, cache, hors ligne) et Rechercher (FTS, pertinence, debounce, filtres, reset) passent leurs tests existants sans modification d'assertion.
- **SC-005**: SDK **0.4.0 publié** avant validation (constitution) ; toutes les nouvelles chaînes (`feed_cd_author`, `feed_quiz_official`) présentes dans `values`, `values-en`, `values-fr`.
- **SC-006**: Validation sur appareil (base locale migrée + seeders enrichis) : recherche par auteur, carte communautaire, carte officielle (badge), cache hors ligne, hors-ligne filtré, thèmes clair/sombre, TalkBack — gates vertes.

## Assumptions

- **Q1=A** : la boîte unique matche titre OU auteur — aucun écran mobile ne change pour la recherche.
- **Q4=A** : `includeAuthor=true` envoyé systématiquement par l'app après le bump — réponse légèrement plus lourde, assumée ; valeur toujours présente sur les deux onglets.
- **Q5=B** : badge « Officiel » sans nom ; aucun nom « Plantaludum » ; évolution possible (badge cliquable, page éditeur) hors périmètre.
- **Q6=A** : nom **brut** après l'icône, sans préfixe « par », fidèle à la maquette.
- **Renvoi d'identité** : l'API publie le `username` tel que connu de son miroir ; l'app n'interprète pas, ne devine pas, ne compense pas les renommements dans le cache.
- **`circle-user-round`** : icône Lucide du jeu déjà utilisé (`Leaf`) ; taille finale 12 vs 14 dp tranchée au plan (14 dp, alignée sur `Leaf`).
- **Design du badge** (décidé à la gate 2) : icône `BadgeCheck` seule, 14 dp ; disponible dans `icons-lucide` 1.1.0 (vérifié le 2026-12-07) ; teinte arrêtée à l'implémentation, validée en V7 ; à reporter dans Figma ensuite.

## Clarifications

### Session 2026-12-06 — gate 1 (décisions utilisateur consignées, toutes questions répondues)

- **Q1** : **répondue A** — boîte unique, FTS combinée titre OU auteur côté serveur.
- **Q2 / Q3** (API) : **répondues B / A** — miroir local `user_profile` synchronisé « en temps réel » avec Keycloak (note utilisateur : les données de la base Plantaludum doivent être les mêmes que celles de Keycloak) ; valeur = `username`. Détail dans la spec API ; aucune contre-dépendance mobile au-delà de ce que le SDK publie.
- **Q4** : **répondue A** — `includeAuthor` défaut false côté API, l'app envoie toujours `true`, SDK 0.4.0.
- **Q5 — Carte des quiz officiels** : **répondue B** (*différent de la recommandation A du draft*) — **badge « Officiel » sans nom** ; pas de « Plantaludum » ; supersède aussi la partie résiduelle de la FR-016 d'EXP-02B pour ce seul badge.
- **Q6 — Libellé de la ligne auteur** : **répondue A** — nom brut + icône `circle-user-round` (12–14 dp), sans préfixe ; chaîne d'accessibilité « Auteur : %1$s ».

### Session 2026-12-07 — gate 2 (review du plan : approuvé avec amendements)

- **Badge « Officiel » (M3)** : **tranché** — interprétation de la note de l'utilisateur, consignée telle quelle : « **icône seule, sans pastille, sans texte** » (`BadgeCheck`) ; la validation visuelle V7 la confirme.

## Out of Scope

- Segment **Personnes** (réservé) : recherche d'utilisateurs, profil public, page auteur — aucun de ces écrans.
- Badge ou filtre « Communautaire » ; compteur de popularité ; autre pastille d'origine.
- Nouveau champ/filtre de recherche côté UI ; changement du placeholder/invitation (déjà génériques).
- Synchronisation offline, gestion de conflits ; compensation des renommements dans le cache.
- Détail de quiz (EXP-04), favoris (EXP-05).
- Landing EXP-02B (terminé, PLANT-47 Done) ; `.specify` non tracké ; les deux commits 0.4.0 locaux de l'API — non touchés.

## Traçabilité

- Tranche API : `api/specs/EXP-02C-rechercher-quiz-par-auteur/spec.md` et `plan.md` (PLANT-52 — `name` élargi, miroir `user_profile`, `includeAuthor`, `authorName`, SDK 0.4.0, seeders).
- Plan mobile : `./plan.md`.
- Issues Linear : **PLANT-50** (parent), **PLANT-51** (mobile, ce document), **PLANT-52** (API) — équipe PLANT.
- Maquette Figma v3 (guide, pas interface finale) : page `0:1` Maquette — « Quiz Card » variante **`Style=Full` (`97:3036`)**, rangée de métadonnées `790:6246` : « leaf + 6 plantes » puis « `circle-user-round` + user » ; instances `97:3037`, `97:3076`, `522:8401`. **Pas de badge « Officiel » en maquette** (décision de plan, à reporter).
- Specs antérieures et **flow-backs à exécuter en fin de tranche** : `specs/001-parcourir-quiz-disponibles/` (carte enrichie : ligne auteur + badge ; cache v3) ; `specs/002-rechercher-quiz/` (la recherche matche aussi l'auteur — élargit « titre seul ») ; `specs/003-filtrer-trier-quiz/` (**FR-016 supersédée pour la ligne auteur ET le badge « Officiel »** ; les autres invariances restent).
- Constitution : `.specify/memory/constitution.md` (SDK publié avant validation, i18n 3 dossiers, gates, `includeBuild` dev-only, cache = consultation seule).
- claude-mem : observations des phases specify/clarify/plan.

## Révision 2026-12-09 — flow-back EXP-05 (PLANT-18/PLANT-53)

- Ligne auteur et badge « Officiel » inchangés ; le cœur des favoris s'ajoute en fin de rangée de titre, la ligne auteur garde son ellipse.
- Détail : `specs/005-quiz-favoris/`.
