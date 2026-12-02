# Feature Specification: EXP-02B — Filtrer et trier les quiz (mobile)

**Feature Branch**: `feat/exp-02b-filtrer-trier-quiz` (à créer en phase implement — **aucune branche créée** à ce stade).

**Produit (ID stable)**: `EXP-02B` (Notion tâche **041**, epic « Explorer les Quiz », sprint S2 ; réutilisé dans `api`/`mobile`, Notion et claude-mem).

**Created**: 2026-12-02 | **Updated**: 2026-12-02 (phase `speckit-tasks` — écarts M1..M10, M13, M14 de la checklist résolus selon **décisions lead 2026-12-02** ; Q7 fusionnée dans Q6, consignée)

**Status**: **Approved** — arbitrage utilisateur du 2026-12-02 (Q1..Q9, §Clarifications ; Q7 fusionnée dans Q6) intégré, corrections de fait de la phase clarify appliquées (§Corrections) ; écarts de checklist résolus par **décisions lead 2026-12-02** (retouches chirurgicales, aucune réécriture). `plan.md` écrit ; **`tasks.md`/`quickstart.md` écrits en phase tasks** ; aucun code, aucun commit.

> **Traçabilité des identifiants** : les specs EXP-02A (`specs/002-rechercher-quiz/`, `api/specs/EXP-02A-rechercher-quiz/`) citaient « filtres et tri (EXP-03) » et « recherche d'espèce (EXP-02B) ». Ces libellés étaient des placeholders : **EXP-02B = tâche Notion 041 « Filtrer et trier les quiz »** (décision lead 2026-12-02) ; la recherche d'espèce n'a pas encore d'identifiant. L'alignement des specs EXP-02A est une tâche de flow-back (plan §Flow-back).

**Input**: Notion 041 — « En tant qu'utilisateur, je veux filtrer et trier la liste des quiz disponibles, afin de trouver plus facilement un quiz qui correspond à mes envies. 1. L'utilisateur peut filtrer les quiz par origine (officiels / communautaires) ; 2. L'utilisateur peut trier les quiz par popularité ou par nombre de plantes ; 3. Les filtres actifs sont visibles et peuvent être réinitialisés en un tap. »

**Contexte**: troisième US du sprint S2 après EXP-01 (feed paginé `GET /api/v1/feed`, cartes nom + nombre de plantes, cache Room best-effort) et EXP-02A (recherche par titre FTS natif via `GET /api/v1/quizzes/search?name=…`, ordre pertinence, debounce 300 ms). EXP-02B ajoute, sur **Explorer et Rechercher**, un contrôle de filtres/tri porté par une **bottom sheet** ouverte depuis une icône filtre, un indicateur d'état actif visible hors de la feuille et une réinitialisation en un tap.

## Périmètre v1 (décision Q1 = A + « Mes quiz »)

| Élément | Explorer | Rechercher |
|---|---|---|
| Filtre **origine** : Tous (défaut) / Officiels / Communautaires / **Mes quiz** (connecté seulement) | oui | oui |
| Tri **Plus récents** | oui — **défaut** | oui |
| Tri **Pertinence** | — | oui — **défaut** (EXP-02A inchangé) |
| Tri **Populaires** | oui | oui |
| Tri **Nombre de plantes** | oui | oui |
| **Réinitialiser** (un tap, visible hors de la feuille quand un choix non défaut est actif) | oui | oui |
| « Plus anciens », « A–Z », favoris, fourchette de plantes, auteur tiers, difficulté, langue | **exclus** | **exclus** |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Filtrer les quiz par origine (Priority: P1 — critère Notion 1)

Un utilisateur (connecté ou anonyme) restreint la liste aux quiz **officiels** (catalogue proposé par Plantaludum à tout le monde) ou **communautaires** (créés par des joueurs) ; un utilisateur connecté peut aussi n'afficher que **ses** quiz.

**Why this priority**: critère Notion 1 ; seule donnée nouvelle de la feature (l'origine officielle devient un type de quiz côté API).

**Independent Test**: sur Explorer, ouvrir la feuille de filtres, choisir « Officiels » → seuls les quiz officiels apparaissent ; « Communautaires » → seuls des quiz communautaires ; « Tous » → liste complète. Connecté : « Mes quiz » → seuls les quiz dont l'utilisateur est l'auteur.

**Acceptance Scenarios**:

1. **Given** Explorer sans filtre, **When** l'utilisateur choisit l'origine « Officiels », **Then** seuls des quiz officiels sont listés, la liste repart de la première page et revient en haut.
2. **Given** « Officiels » actif, **When** l'utilisateur choisit « Communautaires », **Then** seuls des quiz communautaires sont listés (aucun quiz officiel, aucun résultat de l'ancien filtre).
3. **Given** un visiteur anonyme, **When** il ouvre la feuille, **Then** l'option « Mes quiz » n'est pas proposée ; les filtres disponibles ne lui montrent que des quiz visibles de tous (permissions inchangées).
4. **Given** un utilisateur connecté, **When** il choisit « Mes quiz », **Then** seuls les quiz qu'il a créés sont listés (y compris ses quiz non publics, comme aujourd'hui) ; « Mes quiz » est **exclusif** des autres options d'origine (un seul choix d'origine à la fois).
5. **Given** un filtre d'origine sans aucun quiz accessible (ex. « Mes quiz » pour un utilisateur qui n'a rien créé), **When** la réponse arrive vide, **Then** l'état vide **filtré** s'affiche (message propre au filtre + action « Réinitialiser »), jamais une page blanche ni le message de l'état vide d'Explorer.
6. **Given** l'onglet Rechercher avec un terme saisi, **When** l'utilisateur choisit une origine, **Then** les résultats satisfont le terme **et** l'origine, dans l'ordre de tri courant (Pertinence par défaut).
7. **Given** « Mes quiz » actif, **When** l'utilisateur se déconnecte, **Then** l'option disparaît, l'origine revient à « Tous » et la liste se recharge (aucun contenu de l'ancien compte conservé).

---

### User Story 2 - Trier par popularité ou par nombre de plantes (Priority: P1 — critère Notion 2)

Un utilisateur change l'ordre de la liste : les quiz les plus joués d'abord, ou ceux qui couvrent le plus de plantes.

**Why this priority**: critère Notion 2.

**Independent Test**: sur une base dev enrichie (seeder enrichi — plan §Seeder), trier par « Nombre de plantes » et vérifier l'ordre décroissant des compteurs affichés sur les cartes ; trier par « Populaires » et vérifier que les quiz qui ont le plus de parties menées à terme apparaissent en premier.

**Acceptance Scenarios**:

1. **Given** Explorer, **When** l'utilisateur choisit « Populaires », **Then** les quiz ayant le plus de **parties menées à terme** apparaissent en premier ; à égalité, les plus récents d'abord.
2. **Given** Explorer, **When** l'utilisateur choisit « Nombre de plantes », **Then** les quiz couvrant le plus d'espèces apparaissent en premier ; à égalité, les plus récents d'abord.
3. **Given** aucun quiz n'a encore de partie enregistrée, **When** l'utilisateur choisit « Populaires », **Then** la liste complète s'affiche, ordonnée par récence (départage) — jamais d'erreur ni de liste vide.
4. **Given** un tri actif, **When** l'utilisateur fait défiler, **Then** les pages suivantes respectent le même tri, sans doublon visible (défilement infini conservé).
5. **Given** Explorer à l'ouverture, **When** l'utilisateur n'a rien choisi, **Then** le tri est « Plus récents » et la liste est exactement celle d'EXP-01 (même contenu, même ordre).
6. **Given** Rechercher avec un terme, **When** l'utilisateur n'a pas choisi de tri, **Then** l'ordre est la **pertinence** (EXP-02A inchangé) ; **When** il choisit « Populaires », « Nombre de plantes » ou « Plus récents », **Then** ce tri **remplace** la pertinence dans l'ordre des résultats (les résultats restent ceux qui correspondent au terme).
7. **Given** le bouton d'accès aux filtres, **When** un lecteur d'écran le focalise, **Then** il annonce le tri courant et le nombre de filtres actifs.

---

### User Story 3 - Voir ses filtres actifs et tout réinitialiser en un tap (Priority: P1 — critère Notion 3)

Les choix se font dans une feuille (bottom sheet) ; une fois la feuille fermée, l'utilisateur voit **sans rien ouvrir** qu'un filtre ou un tri non défaut est actif, et peut revenir à l'état par défaut **en un seul tap depuis l'écran**.

**Why this priority**: critère Notion 3 — un filtre invisible fait croire à un catalogue tronqué.

**Independent Test**: choisir « Officiels » + « Populaires », fermer la feuille ; vérifier la **pastille comptée** sur l'icône filtre (nombre de choix actifs) et le **bouton « Réinitialiser » visible** hors de la feuille ; faire défiler (la pastille et « Réinitialiser » restent accessibles) ; toucher « Réinitialiser » → liste par défaut, sans rouvrir la feuille. *(Décision lead 2026-12-02 — M4 : pastille comptée + bouton, pas un résumé textuel des choix.)*

**Acceptance Scenarios**:

1. **Given** au moins un choix non défaut actif et la feuille fermée, **When** la liste est affichée ou défile, **Then** l'icône filtre porte un **indicateur** (pastille avec le nombre de choix actifs) et une action **« Réinitialiser »** est visible à l'écran sans action de révélation.
2. **Given** au moins un choix non défaut actif, **When** l'utilisateur touche « Réinitialiser » depuis l'écran, **Then** en **un seul tap** l'origine revient à « Tous », le tri au défaut de l'onglet (Plus récents / Pertinence), la liste repart de la première page et revient en haut.
3. **Given** aucun choix non défaut, **When** l'écran est affiché, **Then** aucune pastille ni action « Réinitialiser » n'est montrée.
4. **Given** un état vide filtré, **When** l'utilisateur touche l'action de l'état vide, **Then** la liste par défaut réapparaît (même effet que « Réinitialiser »).
5. **Given** Rechercher avec un terme et des filtres actifs, **When** l'utilisateur touche « Réinitialiser », **Then** les filtres et le tri reviennent au défaut **mais le terme saisi est conservé** et la recherche est relancée immédiatement.
6. **Given** la feuille ouverte, **When** l'utilisateur change un choix, **Then** il s'applique immédiatement (pas de bouton « Appliquer ») ; la feuille propose aussi « Réinitialiser » quand un choix non défaut est actif.

---

### User Story 4 - La vue filtrée reste fluide, hors ligne honnête, sans casser Explorer ni Rechercher (Priority: P2)

**Why this priority**: une vue filtrée qui mélangerait des pages, servirait un cache trompeur ou corromprait le cache par défaut serait pire que l'absence de filtre.

**Independent Test**: changer de filtre pendant un chargement ; faire défiler plus d'une page filtrée ; couper le réseau en vue filtrée ; revenir à la vue par défaut hors ligne.

**Acceptance Scenarios**:

1. **Given** un changement de filtre ou de tri pendant un chargement, **When** les réponses arrivent, **Then** seuls les résultats du choix courant s'affichent (requête précédente annulée, réponse périmée ignorée) ; si une liste était affichée, elle n'est pas remplacée par un écran blanc pendant le rechargement.
2. **Given** une vue filtrée de plus d'une page, **When** l'utilisateur atteint le bas, **Then** la page suivante se charge dans le même ordre, sans doublon visible.
3. **Given** le réseau indisponible en vue filtrée ou triée, **When** le chargement échoue, **Then** l'écran affiche « connexion requise » avec **« Réessayer »** et **« Voir tous les quiz »**. Sur **Explorer**, « Voir tous les quiz » réinitialise les filtres et affiche la vue par défaut (lisible hors ligne via le cache EXP-01) ; sur **Rechercher**, il **navigue vers l'onglet Explorer** (feed lisible hors ligne via le même cache) **sans réinitialiser l'état de Rechercher** — terme et filtres sont conservés (FR-014) et s'appliquent au retour en ligne ; aucun reset forcé. *(Décision lead 2026-12-02 — M1.)*
4. **Given** une vue filtrée, **When** elle se charge, **Then** le cache local de la liste par défaut n'est **ni lu ni écrit** ; la vue par défaut retrouve ensuite exactement son comportement EXP-01 (réseau, cache, repli hors ligne).
5. **Given** l'onglet Rechercher sans filtre ni tri choisi, **When** EXP-02B est livré, **Then** la recherche garde sa sémantique EXP-02A (FTS, pertinence, debounce, seuil, états) sans régression.
6. **Given** un changement de filtre ou de tri sur Rechercher avec un terme valide, **When** il est appliqué, **Then** la recherche part **immédiatement** (le debounce ne s'applique qu'à la frappe).
7. **Given** des filtres actifs, **When** l'utilisateur change d'onglet puis revient, **Then** les choix sont conservés ; **When** l'application est tuée puis relancée, **Then** l'écran revient au défaut.
8. **Given** des cartes de quiz affichées (vue par défaut ou filtrée, sur les deux onglets), **When** EXP-02B est livré, **Then** chaque carte est exactement celle d'EXP-01 (nom, nombre de plantes, image et attribution) : ni pastille d'origine, ni compteur de popularité, ni nom d'auteur (FR-016). *(Décision lead 2026-12-02 — M5 : l'invariance des cartes gagne son scénario.)*

### Edge Cases

- **Zéro partie en production** : l'application n'a aujourd'hui aucun flux de jeu ; aucune partie n'est enregistrée, « Populaires » se réduit structurellement au départage récence jusqu'aux premières parties (décision Q9 : livré quand même). Démonstration en dev via le seeder enrichi.
- **Égalités de nombre de plantes** (dev actuel : 4 ou 5 espèces par quiz) : départage par récence puis clé stable.
- **Compteurs qui bougent pendant le défilement** : un quiz peut changer de rang entre deux pages si son nombre de parties évolue ; l'application dédoublonne l'affichage, un quiz peut exceptionnellement être sauté. Assumé en v1 (pas d'instantané serveur).
- **Anonyme** : filtres et tris disponibles, sauf « Mes quiz » (masqué).
- **Session expirée / déconnexion avec « Mes quiz »** : retour à « Tous » + rechargement.
- **401 / session expirée en vue filtrée non-« Mes quiz »** *(décision lead 2026-12-02 — M10)* : la requête filtrée (officiels, communautaires, tris) reçoit 401 quand le jeton a expiré ; l'écran affiche l'erreur serveur avec « Réessayer » (comportement réseau inchangé EXP-01/02A) ; les filtres et le tri **restent actifs** — la reconnexion relance la même vue ; « Mes quiz » reste masqué tant que la session n'est pas rétablie (aucun contenu privé affiché).
- **Rechercher, terme < 2 caractères** : aucune requête (EXP-02A) ; les filtres choisis restent affichés et s'appliqueront à la prochaine recherche ; « Réinitialiser » reste disponible.
- **Changement de terme avec filtres actifs** : les filtres **persistent** (ils ne se réinitialisent qu'avec « Réinitialiser » ou à la mort du process).
- **Quiz personnels générés par le système** : jamais listés, quel que soit le filtre.
- **Hors ligne en vue par défaut** : comportement EXP-01 inchangé (cache + bannière).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Explorer et Rechercher DOIVENT offrir un filtre d'**origine** à choix unique : « Tous » (défaut), « Officiels », « Communautaires », et — pour un utilisateur connecté uniquement — « Mes quiz ». « Officiels » = quiz du catalogue Plantaludum proposés à tous ; « Communautaires » = quiz créés par des joueurs ; « Mes quiz » = quiz créés par l'utilisateur courant.
- **FR-002**: Explorer et Rechercher DOIVENT offrir un tri **Nombre de plantes** (décroissant ; à égalité, plus récents d'abord).
- **FR-003**: Explorer et Rechercher DOIVENT offrir un tri **Populaires** : nombre de **parties menées à terme** décroissant ; à égalité, plus récents d'abord. La définition est portée par le serveur (l'application n'en dépend pas).
- **FR-004**: Les tris proposés sont : Explorer — « Plus récents » (défaut), « Populaires », « Nombre de plantes » ; Rechercher — « Pertinence » (défaut), « Plus récents », « Populaires », « Nombre de plantes ». Un seul tri actif ; chaque option porte sa direction (aucun contrôle croissant/décroissant). « Plus anciens » et « A–Z » ne sont pas proposés en v1.
- **FR-005**: Les contrôles de filtre et de tri DOIVENT vivre dans une **bottom sheet** ouverte par une icône filtre (Explorer : barre supérieure ; Rechercher : l'icône filtre actuellement inerte devient ce contrôle). Les choix s'appliquent dès qu'ils sont faits. Chaque section de la feuille (origine, tri) DOIT se comporter en **groupe à choix unique** annoncé et navigable comme tel par un lecteur d'écran (rôle « bouton radio », groupe sélectionnable, un seul élément coché). *(Décision lead 2026-12-02 — M7.)*
- **FR-006**: Quand au moins un choix non défaut est actif, l'écran DOIT montrer **hors de la feuille et sans action de révélation** : (a) un indicateur sur l'icône filtre (pastille portant le nombre de choix actifs), (b) une action **« Réinitialiser »** accessible en **un seul tap**, qui reste accessible pendant le défilement.
- **FR-007**: « Réinitialiser » DOIT ramener l'origine à « Tous » et le tri au défaut de l'onglet, recharger depuis la première page et revenir en haut ; sur Rechercher, le terme saisi est conservé et la recherche relancée.
- **FR-008**: Tout changement de filtre/tri DOIT annuler la requête en cours, recharger depuis la première page, revenir en haut, ne jamais mélanger des résultats de deux états, et — si une liste est déjà affichée — ne pas la remplacer par un écran blanc pendant le rechargement. Sur Rechercher, il court-circuite le debounce.
- **FR-009**: Les vues filtrées ou triées (tout état ≠ défaut d'Explorer) DOIVENT être servies par le réseau uniquement : le cache local de la liste par défaut n'est ni lu ni écrit.
- **FR-010**: Hors ligne en vue filtrée/triée, l'écran DOIT afficher l'erreur réseau avec « Réessayer » et **« Voir tous les quiz »**. Sur **Explorer** : l'action réinitialise les filtres et affiche la vue par défaut (lisible hors ligne via le cache EXP-01). Sur **Rechercher** : l'action **ouvre l'onglet Explorer** (feed lisible hors ligne) **sans réinitialiser l'état de Rechercher** — terme et filtres conservés (FR-014) et réappliqués au retour en ligne ; aucun reset forcé. *(Décision lead 2026-12-02 — M1.)*
- **FR-011**: Un état vide **filtré** DOIT avoir son propre message et une action « Réinitialiser » : sur **Explorer**, FR « Aucun quiz ne correspond à ces filtres. » / EN « No quiz matches these filters. » ; sur **Rechercher** avec un terme **et** des filtres actifs, FR « Aucun quiz ne correspond à « %1$s » avec ces filtres. » / EN « No quiz matches “%1$s” with these filters. » (le terme est rappelé dans le message ; « Réinitialiser » conserve le terme et relance la recherche — FR-007 — sans garantir une liste non vide). L'état vide par défaut d'Explorer et l'état « aucun résultat » de Rechercher restent inchangés quand aucun filtre n'est actif. Le composant visuel d'état vide existant est réutilisé. *(Décision lead 2026-12-02 — M2 : le vide filtré de Rechercher est normé, scénario V9.)*
- **FR-012**: Les permissions DOIVENT rester celles d'EXP-01/EXP-02A ; un filtre restreint, il n'élargit jamais.
- **FR-013**: Sans aucun choix de l'utilisateur, Explorer et Rechercher NE DOIVENT montrer **aucune différence de contenu ni d'ordre** avec EXP-01/EXP-02A (seuls les nouveaux contrôles apparaissent).
- **FR-014**: L'état des filtres/tri de chaque onglet DOIT survivre au changement d'onglet et être perdu à la mort du process (aucune persistance disque).
- **FR-015**: Libellés et descriptions d'accessibilité DOIVENT exister dans les deux langues (FR, EN) et dans les trois dossiers de ressources (`values`, `values-en`, `values-fr`), avec les clés normalisées : `filters_title` (Filtres et tri / Filters and sort), `filters_section_origin` (Origine / Origin), `filters_section_sort` (Trier par / Sort by), `filters_origin_all` (Tous / All), `filters_origin_official` (Officiels / Official), `filters_origin_community` (Communautaires / Community), `filters_origin_mine` (Mes quiz / My quizzes), `filters_sort_newest` (Plus récents / Newest), `filters_sort_relevance` (Pertinence / Relevance), `filters_sort_popular` (Populaires / Popular), `filters_sort_plant_count` (Nombre de plantes / Plant count), `filters_reset` (Réinitialiser / Reset), `filters_show_all` (Voir tous les quiz / See all quizzes), `feed_filtered_empty` (Aucun quiz ne correspond à ces filtres. / No quiz matches these filters.), `search_filtered_empty` (Aucun quiz ne correspond à « %1$s » avec ces filtres. / No quiz matches “%1$s” with these filters.), `filters_cd_button` (Filtres et tri : %1$s, <compte> / Filters and sort: %1$s, <count>). La description de l'icône filtre (`filters_cd_button`) annonce le tri courant et le nombre de filtres actifs, **au pluriel correct en français** (« 1 actif », « 2 actifs » — via ressource plurielle, jamais « 1 actifs ») ; les sections de la feuille sont des groupes radio annoncés et navigables (FR-005). *(Décisions lead 2026-12-02 — M3 + M8 + M7.)*
- **FR-016**: Les cartes de quiz NE changent PAS en v1 (pas de pastille d'origine, pas de compteur de popularité, pas de nom d'auteur). Preuve exigée : scénario US4 #8 + aucun fichier de carte modifié dans la tranche + V1 sur appareil. *(Décision lead 2026-12-02 — M5.)*
- **FR-017**: Aucun autre filtre/tri (favoris, joués/jamais joués, fourchette de plantes, auteur tiers, difficulté, langue, plus anciens, A–Z) n'est implémenté en v1 (propositions consignées dans `research.md` §7).

### Key Entities

- **Origine d'un quiz** : « Officiel » (catalogue Plantaludum, visible de tous) ou « Communautaire » (créé par un joueur). Côté API, l'officiel devient une **valeur du type de quiz** (`EDITORIAL`, décision Q4).
- **Popularité** : nombre de parties menées à terme d'un quiz (décision Q2) ; calcul isolé côté serveur pour pouvoir évoluer (ex. intégrer les favoris plus tard).
- **Nombre de plantes** : nombre d'espèces distinctes d'un quiz (compteur déjà affiché sur les cartes).
- **État de filtres d'un onglet** : origine + tri ; « actif » = différent du défaut de l'onglet ; source unique de l'indicateur et de « Réinitialiser ».

## Success Criteria *(mandatory)*

- **SC-001**: 100 % des scénarios « origine » ne montrent que des quiz de l'origine demandée, sur les deux onglets.
- **SC-002**: 100 % des scénarios « tri » respectent l'ordre demandé sur une base dev enrichie à données figées (ordre total déterministe : critère, puis récence, puis clé stable) ; aucun doublon affiché.
- **SC-003**: 100 % des réinitialisations reviennent au défaut en **un seul tap depuis l'écran** (feuille fermée), y compris depuis un état vide filtré.
- **SC-004**: 0 régression : sans choix utilisateur, Explorer (contenu, ordre, cache, hors ligne, pagination) et Rechercher (FTS, pertinence, debounce, états) passent leurs tests existants sans modification d'assertion.
- **SC-005**: 0 mélange de résultats d'états différents dans les tests de concurrence (changement pendant chargement), sur les deux ViewModels.
- **SC-006**: toutes les nouvelles chaînes existent dans `values`, `values-en`, `values-fr`.
- **SC-007**: validation sur appareil des trois critères Notion + hors ligne + Rechercher (scénarios V1..V14, plan §Validation), sur l'API locale migrée, seedée avec le seeder enrichi, et le SDK **0.3.0 publié**.

## Assumptions

- **SDK 0.3.0** publié avant validation (constitution) : nouvelle valeur de type `EDITORIAL`, nouveaux tris `POPULARITY`/`PLANT_COUNT`, `sort` optionnel sans défaut. **0.3.0 est une montée coordonnée** : un client 0.2.0 ne sait pas lire un quiz de type `EDITORIAL` (désérialisation stricte) — le bump mobile accompagne le déploiement API (api `plan.md` §Versionnement).
- **« Mes quiz »** filtre par l'identifiant de l'utilisateur courant (sujet Keycloak, identique à l'id utilisateur API) et le type communautaire.
- Les données de validation viennent du **seeder dev enrichi** (tâche technique demandée par l'utilisateur) : > 20 quiz, dates distinctes, 4 à 10 plantes, parties enregistrées. Sans lui, pagination et tris ne sont pas démontrables (13 quiz en dev, dont 10 avec la même date ; page de 20).
- La maquette Figma v3 ne montre aucun contrôle de filtre sur Explorer (`469:4488`) ; elle montre l'icône filtre de Rechercher (`522:8880`) et un motif bottom sheet (`23:1327`) — retenu (Q5 = B).

## Clarifications

### Session 2026-12-02 (arbitrage utilisateur — normatif)

- Q1 → **A + « Mes quiz »** : origine, Populaires, Nombre de plantes, Réinitialiser, « Mes quiz ». « Plus anciens » et « A–Z » exclus.
- Q2 → **A** : popularité = parties menées à terme (`COMPLETED`). Note utilisateur : le calcul côté API doit être isolé pour pouvoir changer facilement (favoris = extension future documentée).
- Q3 → **A** : vue filtrée hors ligne = « connexion requise » + « Voir tous les quiz » ; vues filtrées jamais mises en cache.
- Q4 → **note utilisateur** : « Rajoute une valeur dans l'enum QuizType pour tagger les quiz officiels de plantaludum, proposés à tout le monde. » — valeur `EDITORIAL`, visibilité GLOBAL, backfill des 3 quiz éditoriaux existants ; le filtre d'origine réutilise le paramètre `type` existant.
- Q5 → **B** : icône filtre → bottom sheet M3, pas de barre fixe ; le critère Notion 3 est tenu par l'indicateur hors feuille + « Réinitialiser » en un tap.
- Q6 → **C** : origine **et** tri sur Explorer **et** Rechercher ; un tri choisi remplace la pertinence ; sans tri choisi, pertinence conservée.
- Q8 → **A** : défaut Explorer = Plus récents.
- Q9 → **A** : « Populaires » livré malgré zéro partie.
- Q7 → **fusionnée dans Q6** : la question « origine et/ou tri sur l'onglet Rechercher ? » a été tranchée avec Q6 (origine **et** tri sur les deux onglets ; tri choisi remplace la pertinence) ; aucune décision distincte à consigner. *(Trace ajoutée décision lead 2026-12-02 — M9/A10 ; consignée aussi dans `research.md` §0.)*
- Note utilisateur (tâche technique) : améliorer le seeder dev pour un plus gros jeu de données.

### Corrections de fait (phase clarify) intégrées

- « 3 locales » → **2 langues** (FR, EN) dans **3 dossiers** de ressources.
- « Popularité froide » → **zéro partie structurellement** (aucun flux de jeu dans l'application).
- « Ordre stable entre pages » → **ordre total déterministe à données figées** + dédoublonnage client ; glissement possible si les compteurs bougent (pas d'instantané serveur en v1).
- Départage des tris d'agrégat : la date suit la direction, la clé finale est toujours croissante (cohérence d'une éventuelle direction croissante — non exposée par l'application).
- La réinitialisation de l'origine au changement de terme (draft) est **supprimée**.
- FR-013 reformulée : « aucune différence de contenu ni d'ordre ».
- État vide filtré : nouvelle chaîne + action de sortie (composant réutilisé).
- Aucun **nom** d'auteur n'est exposé par l'API (l'identifiant l'est).
- Tri A–Z : correct en français sous la collation `en_US.utf8` (vérifié) — hors périmètre v1 quand même.

## Out of Scope

- Recherche d'espèce, recherche de personnes, détail de quiz (EXP-04), favoris (EXP-05), flux de jeu.
- Pastille d'origine / compteurs / nom d'auteur sur les cartes.
- Persistance des filtres sur disque ; cache des vues filtrées.
- Tout autre filtre/tri (FR-017).
- Modification des fichiers non commités de l'utilisateur (`shared/build.gradle.kts`).

## Traçabilité

- Notion : tâche **041** (epic « Explorer les Quiz », sprint S2).
- `research.md` (état des lieux, décisions, propositions P1..P10), `data-model.md`, `contracts/api-contract.md`, `plan.md`, `checklists/requirements.md`.
- Tranche API : `api/specs/EXP-02B-filtrer-trier-quiz/` (`spec.md`, `data-model.md`, `plan.md`).
- Specs antérieures : `specs/001-parcourir-quiz-disponibles/`, `specs/002-rechercher-quiz/`.
- claude-mem : observations #7080–#7083 (clarify) et notes de la phase plan.
