# Feature Specification: EXP-01 — Parcourir les quiz disponibles

**Feature Branch**: `feat/exp-01-parcourir-quiz`

**Produit (ID stable)**: `EXP-01` (réutilisé dans les dépôts `api`/`mobile`, Notion et claude-mem)

**Created**: 2026-11-29

**Status**: Draft — clarify résolu (Q1–Q5 + NQ1–NQ3)

**Input**: User description: "EXP-01 — Parcourir les quiz disponibles : un visiteur ou utilisateur connecté consulte une liste de quiz accessibles selon ses permissions et comprend leur contenu essentiel sur les cartes ; définir ordre par défaut, stratégie de chargement/pagination, loading, vide, erreur, retry, cache éventuel et permissions. Référence Figma 0:1, Explore 469:4488. Exclure le détail complet EXP-04, la recherche, les filtres, les favoris, le jeu et le full offline. Exigence ajoutée : cache local robuste des données plante (nom scientifique + vernaculaire), TTL long, pour limiter les appels GBIF et Plantaludum. Nom vernaculaire requis dès EXP-01 (source GBIF, fallback à prévoir)."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Consulter la liste des quiz accessibles (Priority: P1)

Un visiteur (non connecté) ou un utilisateur connecté ouvre l'onglet Explorer et voit la liste des quiz auxquels il a accès selon ses permissions. Chaque carte présente le contenu essentiel d'un quiz (nom, nombre de plantes, image de couverture, nom scientifique **et nom vernaculaire** de l'espèce représentée), ce qui lui permet de comprendre ce que le quiz propose avant d'aller plus loin.

**Why this priority**: C'est la première brique de la boucle « explorer → détailler → jouer ». Sans elle, aucune autre fonctionnalité d'exploration n'a de point d'entrée.

**Independent Test**: Ouvrir Explorer (connecté ou non) et vérifier qu'une liste de quiz accessibles s'affiche, avec pour chaque carte le nom, le nombre de plantes, une image de couverture, un nom scientifique et un nom vernaculaire (ou son repli).

**Acceptance Scenarios**:

1. **Given** un utilisateur connecté avec au moins un quiz accessible, **When** il ouvre l'onglet Explorer, **Then** la liste des quiz accessibles s'affiche, triée selon l'ordre par défaut.
2. **Given** un visiteur non connecté, **When** il ouvre l'onglet Explorer, **Then** il voit uniquement les quiz publics (visibilité GLOBAL), jamais les quiz privés, « amis » ou par lien direct d'un autre utilisateur.
3. **Given** un utilisateur connecté, **When** il ouvre Explorer, **Then** il voit les quiz publics, ses propres quiz (toute visibilité) et les quiz « amis » de ses amis acceptés.
4. **Given** une espèce disposant d'un nom vernaculaire français, **When** sa carte est affichée, **Then** le nom vernaculaire français est visible en plus du nom scientifique.
5. **Given** une espèce sans nom vernaculaire français, **When** sa carte est affichée, **Then** le nom scientifique est utilisé en repli et la carte reste lisible.
6. **Given** un visiteur sur l'écran d'accueil, **When** il actionne « Continuer sans compte », **Then** il entre dans l'application (onglet Explorer) sans authentification et voit les quiz GLOBAL, sans qu'aucun jeton ne soit demandé.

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

### User Story 4 - Charger plus de quiz (défilement infini) (Priority: P2)

La liste peut dépasser la première page ; l'utilisateur fait défiler et les quiz suivants se chargent automatiquement, sans perdre le contexte de ce qu'il a déjà vu.

**Why this priority**: Le catalogue peut dépasser la taille d'une page ; sans pagination, les quiz au-delà de la première page restent inaccessibles.

**Independent Test**: À partir d'un catalogue de plus d'une page de quiz, faire défiler jusqu'à atteindre un quiz situé au-delà de la première page et vérifier qu'il s'affiche et que l'ordre reste cohérent.

**Acceptance Scenarios**:

1. **Given** plus d'une page de quiz accessibles, **When** l'utilisateur atteint le bas de la liste chargée, **Then** la page suivante se charge automatiquement (défilement infini).
2. **Given** un chargement de page suivante, **When** celle-ci échoue, **Then** l'utilisateur peut relancer le chargement sans perdre les quiz déjà affichés.
3. **Given** la dernière page atteinte, **When** l'utilisateur continue à faire défiler, **Then** aucun chargement supplémentaire n'est déclenché (fin de liste).

---

### User Story 5 - Ne pas re-télécharger les noms de plantes (cache robuste) (Priority: P1)

Les informations relatives aux plantes (nom scientifique, nom vernaculaire, et métadonnées associées) sont mises en cache localement avec une durée de vie longue, car elles changent rarement. Lorsqu'une donnée a déjà été récupérée, l'application ne rappelle pas inutilement l'API Plantaludum ni GBIF.

**Why this priority**: Le fondateur a explicitement demandé un cache robuste pour ne pas surcharger l'API GBIF et l'API Plantaludum ; ces données sont stables et leur re-téléchargement répété est du gaspillage.

**Independent Test**: Charger la liste (données taxon récupérées et mises en cache), puis recharger/rouvrir l'écran et vérifier qu'aucune requête taxon redondante n'est émise tant que la donnée n'est pas périmée.

**Acceptance Scenarios**:

1. **Given** une donnée taxon déjà en cache et non périmée, **When** l'écran affiche un quiz la référençant, **Then** l'application sert la donnée en cache sans appel réseau pour ce taxon.
2. **Given** une donnée taxon absente du cache ou périmée, **When** l'écran en a besoin, **Then** l'application la récupère (best-effort) puis la met en cache pour les prochaines consultations.
3. **Given** le cache taxon rempli, **When** l'utilisateur se déconnecte, **Then** le cache est purgé conformément à la politique de session.

---

### User Story 6 - Consulter les quiz déjà vus sans réseau (cache best-effort) (Priority: P2)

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
- **Vernaculaire absent** : une espèce sans nom vernaculaire français utilise le nom scientifique en repli, sans casser la carte.
- **Attribution** : toute image de couverture affiche l'attribution/la licence requise (conformité GBIF).
- **Page au-delà de la dernière** : le défilement infini s'arrête proprement en fin de liste, sans erreur.
- **Quiz ajouté pendant la consultation** : la liste ne se met pas à jour en temps réel ; elle reflète l'état au moment du chargement (ou du prochain rafraîchissement).
- **Quiz système (générés automatiquement)** : ils ne sont pas listables dans le contrat actuel ; ne pas les considérer comme un bug d'affichage.
- **Échec réseau avec cache non vide** : le cache est servi (best-effort), sans bannière d'erreur bloquante.
- **Cache taxon volumineux / purge** : le cache est borné par une politique **LRU configurable** ; la purge au logout reste appliquée.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système DOIT lister les quiz accessibles à l'utilisateur selon ses permissions : pour un visiteur, les quiz publics (GLOBAL) uniquement ; pour un utilisateur connecté, les quiz publics, ses propres quiz (toute visibilité) et les quiz « amis » de ses amis acceptés.
- **FR-002**: Le système DOIT ordonner la liste par défaut du plus récent au plus ancien (date de création décroissante), avec un critère secondaire stable.
- **FR-003**: Chaque carte DOIT présenter le nom du quiz, le nombre de plantes qu'il contient, une image de couverture, le nom scientifique **et le nom vernaculaire** de l'espèce représentée (repli sur le nom scientifique si le vernaculaire FR manque).
- **FR-004**: Le système DOIT afficher un état de chargement pendant la récupération de la liste.
- **FR-005**: Le système DOIT afficher un état vide explicite lorsqu'aucun quiz n'est accessible.
- **FR-006**: Le système DOIT afficher un état d'erreur avec une action « Réessayer » en cas d'échec de chargement sans cache exploitable.
- **FR-007**: Le système DOIT charger automatiquement la page suivante lorsque l'utilisateur atteint le bas de la liste (défilement infini), et s'arrêter proprement en fin de liste.
- **FR-008**: Le système DOIT servir le cache local en repli (best-effort) lorsque le réseau échoue, sans promettre un fonctionnement hors ligne complet.
- **FR-009**: Le système DOIT afficher l'attribution/licence des images de couverture conformément aux exigences GBIF.
- **FR-010**: Le système NE DOIT PAS inclure d'action de favori sur la carte dans EXP-01 (l'action « ajouter aux favoris » est différée à EXP-05). *(Supersédée le 2026-12-09 par EXP-05 : la carte porte le cœur des favoris, cf. Révision en fin de document.)*
- **FR-011**: Le système DOIT mettre en cache localement **toutes les métadonnées taxon/plante utiles** (nom scientifique, nom vernaculaire, classification, URL de prévisualisation et autres métadonnées plante exposées) avec un **TTL long de 30 jours** ; le cache sert les données existantes (serve stale, jamais bloquant) et ne les rafraîchit qu'en cas d'absence/péremption, avec rafraîchissement à l'usage et purge à la déconnexion ; le cache est **borné par une politique LRU configurable**, afin de ne pas re-solliciter inutilement l'API Plantaludum ni GBIF.
- **FR-012**: Le nom vernaculaire DOIT être exposé par le contrat quiz/feed (via l'API Plantaludum, pas par un appel GBIF direct du mobile) et provenir de GBIF (filtre FR) ; **quand le vernaculaire FR manque, le repli est le nom scientifique**.
- **FR-013**: Le tap sur une carte NE DOIT PAS encore ouvrir l'écran de détail (EXP-04) ; comportement sans effet ou placeholder. *(**Supersédée** le 2026-12-09 par `specs/006-detail-quiz/` FR-001 : le tap sur le corps d'une carte ouvre le détail ; le cœur reste un contrôle séparé.)*
- **FR-014**: Depuis l'écran d'accueil, l'action « Continuer sans compte » DOIT faire entrer le visiteur dans l'application (shell, onglet Explorer) **sans authentification et sans jeton** ; la session reste non authentifiée et seuls les quiz GLOBAL sont visibles (FR-001).

### Key Entities *(include if feature involves data)*

- **Quiz** : ensemble jouable nommé, composé d'espèces ; possède une visibilité (public / lien direct / amis / privé) qui détermine à qui il est accessible.
- **Taxon / Plante (métadonnées)** : espèce référencée par un quiz ; porte au minimum un nom scientifique et un nom vernaculaire, plus les métadonnées utiles (classification, URL de prévisualisation). C'est cette entité qui est mise en cache localement avec un TTL long.
- **Carte de quiz (QuizCard)** : présentation condensée d'un quiz dans la liste — nom, nombre de plantes, image de couverture, nom scientifique + vernaculaire. Réutilisée à terme par d'autres écrans (détail, profil, favoris).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un utilisateur peut identifier et ouvrir un quiz cible en moins de 15 secondes à partir de l'ouverture de l'onglet Explorer.
- **SC-002**: Lorsque des quiz accessibles existent, la liste ne se présente jamais vide sans un message d'état vide explicite.
- **SC-003**: Un utilisateur ayant déjà consulté la liste voit les quiz en cache lorsqu'il n'a pas de réseau, dans tous les cas couverts par les tests.
- **SC-004**: Aucune carte ne provoque de plantage en l'absence d'image ou de nom vernaculaire.
- **SC-005**: 100 % des images de couverture affichées portent leur attribution/licence.
- **SC-006**: Lors d'une seconde consultation de données taxon déjà en cache et non périmées, l'application n'émet aucune requête réseau redondante pour ces taxons (vérifié par test).
- **SC-007**: Un catalogue de plus d'une page est entièrement accessible par défilement, sans action supplémentaire de l'utilisateur.

## Assumptions

- **Navigation anonyme dans le périmètre** (Q3=A) : la consultation par un visiteur non connecté est retenue et **un petit jeu de quiz GLOBAL éditoriaux sera seedé** pour que la liste anonyme ne soit pas vide.
  - L'entrée anonyme se fait depuis l'écran d'accueil (**« Continuer sans compte » → shell, onglet Explorer**) : aucun compte n'est créé, aucun jeton n'est obtenu, et la session reste non authentifiée.
  - Portée de l'entrée anonyme : **la session en cours**. Après relance de l'application, l'écran d'accueil réapparaît (aucune préférence « invité » persistée dans EXP-01).
- **Pagination = défilement infini** (Q1=A) : chargement automatique en bas de liste, arrêt propre en fin de liste.
- **Nom vernaculaire requis dès EXP-01** (Q2=B) : le contrat quiz/feed doit exposer le vernaculaire (travail API) ; source GBIF, avec repli quand le FR manque.
- **Ordre par défaut** : du plus récent au plus ancien (cohérent avec le flux et le comportement actuel).
- **Favoris hors périmètre** (Q4=A) : l'action « ajouter aux favoris » (cœur) est retirée/désactivée et différée à EXP-05.
- **Tap carte sans navigation** (Q5=A) : no-op/placeholder jusqu'à EXP-04.
- **Auteur/type/visibilité/niveau non affichés sur la carte** : ces informations relèvent du détail (EXP-04), pas de la liste.
- **Cache robuste des métadonnées taxon (NQ2=A, NQ3=C)** : **TTL 30 jours**, réseau d'abord, serve stale en repli, rafraîchissement à l'usage et purge à la déconnexion ; **toutes** les métadonnées taxon utiles mises en cache, **borne LRU configurable**. Ce n'est pas un mode hors ligne complet.
- **Vernaculaire via l'API Plantaludum** : le mobile ne tape pas GBIF en direct pour le vernaculaire ; l'API ingère/met à disposition la donnée (cohérent avec la constitution). **Repli = nom scientifique (NQ1=A)**.
- **Pas de changement du runtime de pagination** : l'endpoint renvoie déjà une enveloppe ; en revanche le **SDK/OpenAPI doit être corrigé et régénéré** pour exposer l'enveloppe paginée.
- **Quiz système non listés** : les quiz générés automatiquement ne sont pas listables dans le contrat actuel ; ne pas les attendre dans EXP-01.
- **Pas de mise à jour en temps réel** : la liste reflète l'état au chargement ; un rafraîchissement manuel ou une réouverture est nécessaire pour voir les nouveautés.

## Clarifications

### Session 2026-11-29

**Réponses utilisateur (référence : clarify EXP-01) :**

- Q: Stratégie de pagination ? → A: **Défilement infini** (chargement auto en bas de liste).
- Q: Nom vernaculaire sur la carte ? → A: **Requis dès EXP-01** (travail API pour exposer les noms vernaculaires ; source GBIF `vernacularNames`, couverture FR inégale → prévoir fallback).
- Q: Contenu jour 1 pour un visiteur anonyme ? → A: **Seeder un petit jeu de quiz GLOBAL éditoriaux** et confirmer la navigation anonyme.
- Q: Favoris (cœur) sur la carte ? → A: **Pas de favori dans EXP-01** (cœur retiré/désactivé, différé EXP-05).
- Q: Comportement au tap d'une carte ? → A: **No-op/placeholder** jusqu'à EXP-04.

**Ajout issu de la validation manuelle V1–V10 (2026-11-29) :**

- Constat : l'action « Continuer sans compte » de l'écran d'accueil ne faisait rien (no-op hérité du squelette d'onboarding), alors que Q3=A retient la navigation anonyme ; V1 (« Explorer anonyme ») était donc inatteignable dans l'app.
- Décision (sans nouvelle question ouverte) : câbler l'entrée anonyme vers le shell sans jeton (**FR-014**, scénario 6 de US1). L'entrée vaut pour la session ; aucune persistance de préférence invitée n'est ajoutée dans EXP-01.

**Décisions résiduelles — répondues (NQ1–NQ3) :**

- Q: Repli quand le vernaculaire FR manque ? → A: **nom scientifique** (NQ1=A).
- Q: Durée « longue » du TTL et invalidation du cache taxon ? → A: **30 jours**, serve stale (jamais bloquant), rafraîchissement à l'usage, purge à la déconnexion (NQ2=A).
- Q: Périmètre et borne du cache robuste ? → A: **toutes les métadonnées taxon** (noms, classification, prévisualisation, autres métadonnées plante) + **borne LRU configurable** (NQ3=C).


## Révision 2026-12-07 — flow-back EXP-02C (PLANT-50/PLANT-51)

- La carte de quiz (Explorer et Rechercher) gagne, sur sa rangée de métadonnées, **la ligne auteur** (`circle-user-round` + `username`, quiz communautaires au nom connu) **ou** **le badge « Officiel »** (icône `BadgeCheck` seule, quiz éditoriaux). Le reste de la carte est inchangé et elle reste sans action.
- Le feed est appelé avec `includeAuthor=true` (SDK 0.4.0).
- **Cache Room v3** (`MIGRATION_2_3`, additive) : `quiz.authorName` (nullable) et `quiz.isOfficial` (`NOT NULL DEFAULT 0`), persistés au rafraîchissement du feed ; une entrée antérieure n'affiche ni ligne ni badge jusqu'au prochain rafraîchissement. Le cache reste un cache de consultation.
- Détail : `specs/004-rechercher-quiz-par-auteur/`.

## Révision 2026-12-09 — flow-back EXP-05 (PLANT-18/PLANT-53)

- **FR-010 supersédée** : la carte de quiz porte désormais un **bouton cœur** en fin de rangée de titre (ajout/retrait des favoris, toggle optimiste, état partagé avec Rechercher et l'écran favoris). C'est la seule action de la carte : pas de partage, pas de « Jouer », tap sur le corps toujours sans effet (EXP-04).
- Explorer gagne la rangée raccourci **« Quiz favoris »** au-dessus des segments (visible connecté ou anonyme) ; le feed par défaut, son cache et son repli hors ligne sont inchangés.
- Détail : `specs/005-quiz-favoris/`.

## Révision — flow-back REF-01 (2026-12-13, PLANT-64)

- Les ids de taxon sont des **ids Catalogue of Life** (`String`, ex. `3W7ZK`) partout dans l'app : modèles, cache Room, navigation (`SpeciesSelectRoute.excludedTaxonIds: List<String>`). SDK api **0.8.0**, consommé par `includeBuild`, sans release.
- Room **v5** : `MIGRATION_4_5` recrée `taxon` et `quiz_taxon_cross_ref` en `TEXT`, vide le cache `quiz` et met `favorite_quiz.speciesJson` à `NULL` ; tout se recharge au prochain rafraîchissement.
- Détail côté api : `api/specs/REF-01-referentiel-taxonomique-ingestion/`.
