# Feature Specification: EXP-01 — Parcourir les quiz disponibles

**Feature Branch**: `feat/exp-01-parcourir-quiz`

**Produit (ID stable)**: `EXP-01` (réutilisé dans les dépôts `api`/`mobile`, Notion et claude-mem)

**Created**: 2026-11-29

**Status**: Draft

**Input**: User description: "EXP-01 — Parcourir les quiz disponibles : un visiteur ou utilisateur connecté consulte une liste de quiz accessibles selon ses permissions et comprend leur contenu essentiel sur les cartes ; définir ordre par défaut, stratégie de chargement/pagination, loading, vide, erreur, retry, cache éventuel et permissions, sans décrire la technologie. Référence Figma 0:1, Explore 469:4488. Exclure le détail complet EXP-04, la recherche, les filtres, les favoris, le jeu et le full offline."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Consulter la liste des quiz accessibles (Priority: P1)

Un visiteur (non connecté) ou un utilisateur connecté ouvre l'onglet Explorer et voit la liste des quiz auxquels il a accès selon ses permissions. Chaque carte présente le contenu essentiel d'un quiz (nom, nombre de plantes, image de couverture, nom scientifique de l'espèce représentée), ce qui lui permet de comprendre ce que le quiz propose avant d'aller plus loin.

**Why this priority**: C'est la première brique de la boucle « explorer → détailler → jouer ». Sans elle, aucune autre fonctionnalité d'exploration n'a de point d'entrée.

**Independent Test**: Ouvrir Explorer (connecté ou non) et vérifier qu'une liste de quiz accessibles s'affiche, avec pour chaque carte le nom, le nombre de plantes, une image de couverture et un nom scientifique.

**Acceptance Scenarios**:

1. **Given** un utilisateur connecté avec au moins un quiz accessible, **When** il ouvre l'onglet Explorer, **Then** la liste des quiz accessibles s'affiche, triée selon l'ordre par défaut.
2. **Given** un visiteur non connecté, **When** il ouvre l'onglet Explorer, **Then** il voit uniquement les quiz publics (visibilité GLOBAL), jamais les quiz privés, « amis » ou par lien direct d'un autre utilisateur.
3. **Given** un utilisateur connecté, **When** il ouvre Explorer, **Then** il voit les quiz publics, ses propres quiz (toute visibilité) et les quiz « amis » de ses amis acceptés.

---

### User Story 2 - Ordre par défaut déterministe (Priority: P1)

La liste est présentée dans un ordre stable et explicite, afin que l'utilisateur retrouve la même liste d'une visite à l'autre et comprenne pourquoi tel quiz est en premier.

**Why this priority**: Un ordre implicite ou aléatoire rend l'exploration imprévisible et nuit à la confiance ; l'ordre est aussi un prérequis à une pagination cohérente (pages stables).

**Independent Test**: Ouvrir Explorer deux fois de suite et vérifier que l'ordre des quiz ne change pas à données identiques.

**Acceptance Scenarios**:

1. **Given** une liste de quiz accessibles, **When** elle est chargée, **Then** les quiz sont triés du plus récent au plus ancien (date de création), avec un critère secondaire stable en cas d'égalité.
2. **Given** deux quiz créés à des moments différents, **When** la liste est affichée, **Then** le plus récent apparaît avant le plus ancien.

---

### User Story 3 - États d'écran : chargement, vide, erreur et retry (Priority: P2)

Quel que soit l'état du réseau ou des données, l'utilisateur voit un état explicite et sait quoi faire (attendre, réessayer, ou comprendre qu'il n'y a rien).

**Why this priority**: Sans états explicites, l'écran paraît cassé en cas d'erreur réseau ou de catalogue vide, et l'utilisateur n'a aucun moyen de se rétablir.

**Independent Test**: Provoquer successivement un chargement, une erreur réseau (cache vide) et un catalogue vide, et vérifier que chaque état est clairement signalé (indicateur de chargement, message + action « Réessayer », message d'état vide).

**Acceptance Scenarios**:

1. **Given** une première ouverture d'Explorer, **When** les quiz sont en cours de chargement, **Then** un indicateur de chargement est affiché.
2. **Given** une erreur réseau et un cache local vide, **When** le chargement échoue, **Then** un message d'erreur est affiché avec une action « Réessayer » qui relance le chargement.
3. **Given** qu'aucun quiz n'est accessible pour l'utilisateur, **When** le chargement aboutit avec une liste vide, **Then** un message d'état vide explicite est affiché (et non une page blanche).

---

### User Story 4 - Charger plus de quiz (pagination) (Priority: P2)

La liste peut dépasser la première page ; l'utilisateur peut accéder aux quiz suivants sans perdre le contexte de ce qu'il a déjà vu.

**Why this priority**: Le catalogue peut dépasser la taille d'une page ; sans pagination, les quiz au-delà de la première page restent inaccessibles.

**Independent Test**: À partir d'un catalogue de plus d'une page de quiz, atteindre un quiz situé au-delà de la première page et vérifier qu'il est accessible et que l'ordre reste cohérent.

**Acceptance Scenarios**:

1. **Given** plus d'une page de quiz accessibles, **When** l'utilisateur atteint la fin de la liste chargée, **Then** les quiz de la page suivante sont chargés [NEEDS CLARIFICATION: stratégie de pagination — défilement infini, bouton « Charger plus », ou page fixe unique ?].
2. **Given** un chargement de page suivante, **When** celle-ci échoue, **Then** l'utilisateur peut relancer le chargement sans perdre les quiz déjà affichés.

---

### User Story 5 - Consulter les quiz déjà vus sans réseau (cache best-effort) (Priority: P2)

Si l'utilisateur a déjà consulté la liste et se retrouve sans réseau, les quiz déjà chargés restent consultables ; cela ne constitue pas un mode hors ligne complet.

**Why this priority**: Répond à l'usage mobile réel (zones sans réseau) sans engager la complexité d'une synchronisation hors ligne complète, hors MVP.

**Independent Test**: Charger Explorer avec réseau, couper le réseau, rouvrir Explorer et vérifier que les quiz déjà chargés restent affichés.

**Acceptance Scenarios**:

1. **Given** des quiz déjà chargés et mis en cache, **When** un nouveau chargement échoue pour cause de réseau, **Then** les quiz en cache sont affichés à la place d'une erreur.
2. **Given** un cache vide, **When** le chargement échoue pour cause de réseau, **Then** l'état d'erreur avec « Réessayer » est affiché.

---

### Edge Cases

- **Catalogue vide** : aucun quiz accessible → état vide explicite, jamais une page blanche.
- **Visiteur vs connecté** : les permissions diffèrent ; un visiteur ne voit que les quiz publics, un connecté voit en plus ses quiz et ceux de ses amis.
- **Image absente** : une carte dont l'espèce n'a pas d'image de prévisualisation (cache froid ou donnée manquante) affiche un espace réservé sans casser la liste.
- **Attribution** : toute image de couverture affiche l'attribution/la licence requise (conformité GBIF).
- **Page au-delà de la dernière** : la pagination respecte le nombre total de pages et ne provoque pas d'erreur.
- **Quiz ajouté pendant la consultation** : la liste ne se met pas à jour en temps réel ; elle reflète l'état au moment du chargement (ou du prochain rafraîchissement).
- **Quiz système (générés automatiquement)** : ils ne sont pas listables dans le contrat actuel ; ne pas les considérer comme un bug d'affichage.
- **Échec réseau avec cache non vide** : le cache est servi (best-effort), sans bannière d'erreur bloquante.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système DOIT lister les quiz accessibles à l'utilisateur selon ses permissions : pour un visiteur, les quiz publics (GLOBAL) uniquement ; pour un utilisateur connecté, les quiz publics, ses propres quiz (toute visibilité) et les quiz « amis » de ses amis acceptés.
- **FR-002**: Le système DOIT ordonner la liste par défaut du plus récent au plus ancien (date de création décroissante), avec un critère secondaire stable.
- **FR-003**: Chaque carte DOIT présenter le nom du quiz, le nombre de plantes qu'il contient, une image de couverture et le nom scientifique de l'espèce représentée [NEEDS CLARIFICATION: le nom vernaculaire est-il accepté comme absent (différé EXP-02B/ESP-03), ou requis dès EXP-01 ?].
- **FR-004**: Le système DOIT afficher un état de chargement pendant la récupération de la liste.
- **FR-005**: Le système DOIT afficher un état vide explicite lorsqu'aucun quiz n'est accessible.
- **FR-006**: Le système DOIT afficher un état d'erreur avec une action « Réessayer » en cas d'échec de chargement sans cache exploitable.
- **FR-007**: Le système DOIT permettre d'accéder aux quiz au-delà de la première page [NEEDS CLARIFICATION: stratégie de pagination — défilement infini, bouton « Charger plus », ou page fixe ?].
- **FR-008**: Le système DOIT servir le cache local en repli (best-effort) lorsque le réseau échoue, sans promettre un fonctionnement hors ligne complet.
- **FR-009**: Le système DOIT afficher l'attribution/licence des images de couverture conformément aux exigences GBIF.
- **FR-010**: Le système NE DOIT PAS inclure d'action de favori sur la carte dans EXP-01 (l'action « ajouter aux favoris » est différée à EXP-05).

### Key Entities *(include if feature involves data)*

- **Quiz** : ensemble jouable nommé, composé d'espèces ; possède une visibilité (public / lien direct / amis / privé) qui détermine à qui il est accessible.
- **Carte de quiz (QuizCard)** : présentation condensée d'un quiz dans la liste — nom, nombre de plantes, image de couverture, nom scientifique. Réutilisée à terme par d'autres écrans (détail, profil, favoris).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un utilisateur peut identifier et ouvrir un quiz cible en moins de 15 secondes à partir de l'ouverture de l'onglet Explorer.
- **SC-002**: Lorsque des quiz accessibles existent, la liste ne se présente jamais vide sans un message d'état vide explicite.
- **SC-003**: Un utilisateur ayant déjà consulté la liste voit les quiz en cache lorsqu'il n'a pas de réseau, dans tous les cas couverts par les tests.
- **SC-004**: Aucune carte ne provoque de plantage en l'absence d'image ou de nom vernaculaire.
- **SC-005**: 100 % des images de couverture affichées portent leur attribution/licence.

## Assumptions

- **Navigation anonyme dans le périmètre** : la consultation de la liste par un visiteur non connecté est retenue (le contrat le permet déjà, via des endpoints publics).
- **Ordre par défaut** : du plus récent au plus ancien (cohérent avec le flux et le comportement actuel de l'application).
- **Contenu de la carte** : nom, nombre de plantes, image de couverture, nom scientifique. Le nom vernaculaire n'est pas disponible côté contrat aujourd'hui et est différé (EXP-02B / ESP-03).
- **Favoris hors périmètre** : l'action « ajouter aux favoris » (cœur) est différée à EXP-05 ; elle n'apparaît pas dans EXP-01 (cf. FR-010).
- **Détail hors périmètre** : le tap sur une carte ne mène pas encore au détail (EXP-04) ; en EXP-01, cette navigation est sans effet ou vers un écran à définir.
- **Auteur/type/visibilité/niveau non affichés sur la carte** : ces informations relèvent du détail (EXP-04), pas de la liste.
- **Pas de changement au runtime API** : l'endpoint renvoie déjà une enveloppe paginée. En revanche, le SDK généré expose un type erroné (objet unique au lieu de l'enveloppe) ; une régénération du contrat/SDK est requise (tâche du dépôt `api`), le mobile pouvant utiliser un DTO local en attendant.
- **Quiz système non listés** : les quiz générés automatiquement ne sont pas listables dans le contrat actuel ; ne pas les attendre dans EXP-01.
- **Pas de mise à jour en temps réel** : la liste reflète l'état au chargement ; un rafraîchissement manuel ou une réouverture est nécessaire pour voir les nouveautés.

## Clarifications

### Session 2026-11-29

Questions produit en attente de réponse utilisateur (à trancher avant `/speckit.plan`) :

- **Q1 — Stratégie de pagination** : défilement infini, bouton « Charger plus », ou page fixe unique ?
- **Q2 — Nom vernaculaire sur la carte** : accepté comme absent (différé EXP-02B/ESP-03) ou requis dès EXP-01 (implique un travail API) ?
- **Q3 — Contenu jour 1 pour un visiteur anonyme** : faut-il des quiz publics (GLOBAL) de référence pour que la liste anonyme ne soit pas vide ?
