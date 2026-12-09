# Feature Specification: EXP-02A — Rechercher un quiz

**Feature Branch**: `feat/exp-02a-rechercher-quiz` (existante, push **sans merge**)

**Produit (ID stable)**: `EXP-02A` (réutilisé dans les dépôts `api`/`mobile`, Notion et claude-mem)

**Created**: 2026-12-01

**Status**: **Implémentée** sur `feat/exp-02a-rechercher-quiz` (2026-12-01 : écran Rechercher, module search dédié, Explorer sur `/feed`, commentaires nettoyés ; correctifs post-revue round 1 livrés) ; **remplacement de la recherche par le FTS natif PostgreSQL côté api en plan d'exécution (décision user 2026-12-02, T140+ — aucun code mobile, seule la documentation change : quickstart, contrat, data-model, spec/plan/tasks)**. Clarify résolu (**Q1=B, Q2–Q6=A** + notes serveur successives `pg_trgm` puis FTS natif). **Flow-back EXP-02B (041) (2026-12-02)** : filtres/tri livrés sur Rechercher, pertinence par défaut sans tri — voir §Flow-back EXP-02B (041).

**Input**: User description: « EXP-02A — Rechercher un quiz : depuis l'onglet Rechercher, un visiteur ou un utilisateur connecté saisit un terme et retrouve les quiz accessibles dont le titre correspond ; gérer le terme vide, l'absence de résultat, l'erreur, l'annulation des requêtes et la pagination, avec le tri par défaut cohérent avec EXP-01/EXP-02B (041). La recherche porte sur tout le catalogue accessible, pas seulement sur les pages déjà chargées. Référence design : Figma `0:1`, écran Research `522:8880` (récent) ; `469:4552` est l'ancienne version, non normative. Exclure les filtres/tri (EXP-02B (041), livré depuis), la recherche d'espèce (non planifiée), la recherche de personnes, le détail (EXP-04) et les favoris (EXP-05). »

**Contexte**: EXP-02A est la deuxième US du sprint **S2 Explorer**, après EXP-01 (parcourir, landée sur `main`). Elle réutilise le contrat paginé, les permissions de visibilité, la carte quiz et les états d'écran d'EXP-01. L'onglet Rechercher existe déjà comme destination de la barre de navigation (`SearchRoute`) mais affiche un écran placeholder : EXP-02A est la première US qui le remplit.

**Décisions clarify (2026-12-01, définitives)** :

| # | Décision |
|---|---|
| **Q1** | **B** — recherche sur le **titre seul**, via le filtre `name` existant ; **mobile-only côté contrat** (aucun nouveau paramètre, aucune régénération/publication SDK ; 0.2.0 reste la référence). |
| **Q2** | **A** — onglet Rechercher dédié (`SearchRoute`), segments Quiz / Espèces / Personnes avec **Quiz actif**, les autres inertes en v1. |
| **Q3** | **A** — déclenchement direct serveur : debounce 300 ms, minimum 2 caractères, annulation des requêtes en vol, défilement infini sur les résultats. |
| **Q4** | **A** — état initial = invitation sans requête avant le seuil ; « aucun résultat » explicite après une recherche. |
| **Q5** | **A** — réseau uniquement + « Réessayer » ; le cache Explorer reste intact. |
| **Q6** | **A** — texte seul, aucun filtre (l'icône de filtre de la maquette reste inerte). *(Tri : amendé le 2026-12-02 — la recherche est classée par **pertinence côté serveur** puis récence ; le tri `CREATED_AT DESC` reste celui du feed Explorer. Amendé le 2026-12-02 par EXP-02B (041) : l'onglet Rechercher offre désormais origine + tri, la pertinence restant le défaut sans tri.)* |

**Note utilisateur (directive technique, tranche `api`)** : « Utiliser Postgres FTS pour mettre en place la recherche. Utilise pg_trgm. Utilise un index optimisé. » — interprétation retenue avec Q1=B : **le contrat ne change pas** ; le support serveur du filtrage `name` est optimisé (extension `pg_trgm` + index GIN trigram sur la colonne de titre, **sémantique inchangée** : sous-chaîne insensible à la casse, pas de bascule `tsvector`) + échappement des jokers `%`/`_`. Détail dans `api/specs/EXP-02A-rechercher-quiz/` (tranche sans changement de contrat, indépendante du mobile). *(Supersédée le 2026-12-02 : l'utilisateur a tranché pour le **FTS natif** — la sémantique devient par mots ; voir la session 2026-12-02 dans §Clarifications et `api/specs/EXP-02A-rechercher-quiz/` §Design F.)*

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Retrouver un quiz par son titre (Priority: P1)

Un visiteur ou un utilisateur connecté ouvre l'onglet Rechercher et saisit un mot du titre d'un quiz. Les quiz accessibles dont le titre contient ce mot s'affichent sous forme de cartes, afin qu'il puisse identifier le bon quiz sans parcourir tout Explorer.

**Why this priority**: Sans recherche, un catalogue qui grandit devient impossible à explorer ; c'est la valeur centrale d'EXP-02A et la raison d'être de l'onglet Rechercher.

**Independent Test**: Ouvrir Rechercher, saisir un terme présent dans le titre d'un quiz accessible, vérifier que le quiz apparaît ; saisir un terme absent de tous les titres accessibles, vérifier l'état « aucun résultat ».

**Acceptance Scenarios**:

1. **Given** un quiz accessible dont le titre contient le terme saisi (casse ignorée), **When** la recherche aboutit, **Then** ce quiz apparaît dans les résultats.
2. **Given** un terme qui ne correspond au titre d'aucun quiz accessible, **When** la recherche aboutit, **Then** un état « aucun résultat » explicite est affiché, jamais une page blanche.
3. **Given** un terme qui correspond au nom d'une espèce d'un quiz mais à aucun titre, **When** la recherche aboutit, **Then** aucun résultat n'est affiché (la recherche porte sur le titre seul, Q1=B ; la recherche de plante n'est pas planifiée).
4. **Given** un visiteur non connecté, **When** il recherche un terme, **Then** seuls les quiz de visibilité GLOBAL peuvent apparaître, jamais un quiz privé, « amis » ou par lien direct d'un autre utilisateur.
5. **Given** un utilisateur connecté, **When** il recherche un terme, **Then** les résultats respectent exactement les mêmes permissions que la liste Explorer d'EXP-01 (GLOBAL + ses quiz + quiz « amis » de ses amis acceptés).
6. **Given** (remplacement FTS 2026-12-02) un quiz accessible titré « Les fleurs des prés », **When** l'utilisateur saisit « pres fleur », **Then** le quiz apparaît — **critère d'acceptation user** : tous les mots du terme sont requis (ET), chacun en préfixe, casse et accents ignorés.
7. **Given** (remplacement FTS) le classement des résultats, **When** plusieurs quiz correspondent, **Then** les plus **pertinents** (`ts_rank` décroissant) apparaissent d'abord, départage par récence (création décroissante), clé finale stable.

---

### User Story 2 - Une recherche fluide, sans perdre le fil (Priority: P1)

L'utilisateur tape sa recherche et voit les résultats se mettre à jour après une courte pause, sans devoir valider. S'il continue à faire défiler, les résultats suivants se chargent automatiquement ; s'il modifie sa recherche, les anciens résultats et l'ancienne position de défilement sont remplacés proprement.

**Why this priority**: Une recherche qui exige un bouton, qui mélange les résultats de deux termes ou qui recharge tout à chaque frappe rend l'onglet inutilisable ; la fluidité est indissociable de la fonction.

**Independent Test**: Saisir un terme, attendre la pause, vérifier l'affichage ; modifier le terme pendant une requête en cours et vérifier qu'aucun résultat de l'ancien terme ne s'affiche ; faire défiler une recherche de plus d'une page et vérifier le chargement de la page suivante sans doublon.

**Acceptance Scenarios**:

1. **Given** une saisie en cours, **When** l'utilisateur s'arrête de taper, **Then** la recherche part après un court délai de frappe (debounce) sans action de validation supplémentaire.
2. **Given** une requête précédente encore en cours, **When** le terme change, **Then** la requête précédente est annulée ou ignorée et seuls les résultats du terme courant peuvent s'afficher.
3. **Given** plus d'une page de résultats, **When** l'utilisateur atteint le bas des résultats chargés, **Then** la page suivante se charge automatiquement (défilement infini) et les doublons sont écartés.
4. **Given** un échec de chargement de la page suivante, **When** l'erreur survient, **Then** les résultats déjà affichés restent visibles et une action « Réessayer » permet de reprendre sans perdre la recherche.
5. **Given** la dernière page atteinte, **When** l'utilisateur continue à faire défiler, **Then** aucun chargement supplémentaire n'est déclenché.
6. **Given** un terme modifié, **When** les nouveaux résultats arrivent, **Then** la liste et la position de défilement repartent du début pour ce terme.

---

### User Story 3 - Comprendre l'état de la recherche (Priority: P2)

À tout moment, l'utilisateur sait ce qui se passe : il n'a pas encore cherché, la recherche est en cours, aucun titre ne correspond, ou le chargement a échoué et il peut réessayer.

**Why this priority**: Sans états explicites, un écran vide après une recherche est indistinguable d'un bug ou d'une absence de résultat, et une erreur réseau laisse l'utilisateur sans recours.

**Independent Test**: Ouvrir Rechercher sans saisie (état initial), lancer une recherche (chargement), chercher un terme absent (aucun résultat), couper le réseau puis chercher (erreur + « Réessayer »), rétablir le réseau et réessayer.

**Acceptance Scenarios**:

1. **Given** l'onglet Rechercher ouvert sans terme, **When** aucun terme significatif n'est saisi, **Then** un état initial avec une indication de recherche est affiché et aucune requête n'est émise.
2. **Given** une saisie de moins de deux caractères significatifs, **When** l'utilisateur s'arrête de taper, **Then** l'invitation à saisir davantage est affichée et aucune requête n'est émise.
3. **Given** une recherche en cours sans résultat encore affiché, **When** la requête est en vol, **Then** un indicateur de chargement est affiché.
4. **Given** une recherche aboutie sans correspondance, **When** les résultats arrivent vides, **Then** un message « aucun résultat » explicite est affiché, distinct de l'état initial.
5. **Given** une erreur réseau ou serveur, **When** la recherche échoue, **Then** un message d'erreur avec une action « Réessayer » est affiché et relance la même recherche.
6. **Given** un échec de page suivante, **When** l'utilisateur réessaie, **Then** le chargement reprend à la page suivante sans réinitialiser les résultats.

---

### User Story 4 - Ne pas perturber Explorer (Priority: P2)

L'utilisateur peut revenir à Explorer après une recherche et retrouver la liste telle qu'il l'a laissée ; une recherche, un terme sans résultat ou une erreur de recherche ne modifie ni le cache local ni l'état hors ligne de la liste Explorer.

**Why this priority**: EXP-01 a établi un cache local best-effort pour les quiz et les métadonnées taxon ; une recherche ne doit pas l'écraser avec des résultats partiels et faire croire à un catalogue tronqué.

**Independent Test**: Charger Explorer, noter les quiz affichés et l'état hors ligne, effectuer plusieurs recherches (dont une sans résultat et une en erreur), revenir à Explorer et vérifier que la liste et le comportement hors ligne sont inchangés.

**Acceptance Scenarios**:

1. **Given** une liste Explorer chargée et mise en cache, **When** l'utilisateur effectue une recherche, **Then** le cache de la liste Explorer n'est ni remplacé ni tronqué par les résultats de recherche.
2. **Given** une recherche effectuée hors ligne, **When** le réseau est absent, **Then** la recherche affiche une erreur avec « Réessayer » et ne présente pas le cache Explorer comme des résultats de recherche.
3. **Given** un retour de Rechercher vers Explorer, **When** l'onglet Explorer est rouvert, **Then** la liste et la position déjà chargées restent cohérentes avec l'état d'EXP-01.

---

### Edge Cases

- **Terme vide ou composé uniquement d'espaces** : état initial, aucune requête.
- **Terme d'un seul caractère** : pas de requête ; une indication demande au moins deux caractères.
- **Terme très long** : borné côté client (100 caractères), aucun comportement imprévisible.
- **Casse** : « Flore » et « flore » donnent les mêmes résultats (le FTS normalise la casse).
- **Accents** : ignorés (décision user conservée) — « espece » trouve « espèce » et « pres » trouve « prés » (le serveur désaccentue colonne et terme via la même fonction).
- **Mots multiples** : **tous** les mots du terme sont requis (ET strict) — un titre ne contenant qu'un des mots n'est PAS retourné ; chaque mot correspond en **préfixe** (« fleur » → « fleurs », « de » → « des » ; sans stemming ni mots vides : « de » reste recherchable).
- **Caractères spéciaux** (`%`, `_`, `\`, ponctuation) : **inert** — éliminés par la tokenisation côté serveur, plus d'échappement ; un terme sans aucun mot valide renvoie l'état « aucun résultat », pas d'erreur.
- **Terme correspondant seulement à un nom d'espèce** : aucun résultat ; comportement attendu (Q1=B), pas un bug ; la recherche de plante n'est pas planifiée.
- **Ordre** : pertinence d'abord (`ts_rank` décroissant), récence en départage — pas l'ordre chronologique pur d'Explorer.
- **Frappe très rapide** : une seule requête utile par pause, pas une requête par caractère.
- **Changement de terme pendant une requête** : aucun résultat périmé ne s'affiche.
- **Erreur réseau avec cache Explorer non vide** : la recherche n'utilise pas ce cache comme résultats ; erreur + « Réessayer ».
- **Déconnexion pendant une recherche** : les résultats de la session précédente ne restent pas affichés au nom du nouvel état de session.
- **Quiz `SYSTEM_GENERATED`** : non listables dans le contrat actuel ; ne pas les attendre.
- **Retour arrière / changement d'onglet** : la recherche en cours est annulée proprement ; aucun crash ni requête orpheline.
- **Écran non connecté** : la recherche fonctionne sans jeton et reste bornée aux quiz GLOBAL.
- **Aucune espèce avec vernaculaire** : sans impact — la recherche ne porte que sur le titre ; la carte conserve son repli scientifique.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: L'onglet Rechercher DOIT proposer une barre de recherche et le segment **Quiz** actif ; les segments **Espèces** et **Personnes** restent visibles mais inertes (respectivement recherche d'espèce non planifiée et hors périmètre).
- **FR-002**: Le système DOIT lancer la recherche après un délai de frappe de **300 ms**, sans exiger de validation explicite.
- **FR-003**: Le système DOIT annuler ou ignorer toute requête devenue obsolète quand le terme change, et ne DOIT jamais afficher un résultat d'un terme qui n'est plus courant.
- **FR-004**: Un terme vide ou blanc NE DOIT PAS déclencher de requête ; l'état initial est affiché.
- **FR-005**: Un terme de moins de **deux caractères significatifs** (après suppression des espaces de bord) NE DOIT PAS déclencher de requête ; une indication invite à saisir davantage.
- **FR-006**: La recherche DOIT porter sur **tout le catalogue accessible** côté serveur, pas seulement sur les pages ou le cache déjà chargés côté mobile.
- **FR-007**: La recherche DOIT correspondre au **titre du quiz uniquement** (Q1=B), via le paramètre `name` existant de `GET /api/v1/quizzes/search` ; elle NE DOIT PAS chercher dans les noms d'espèces. *(Sémantique réécrite le 2026-12-02 : recherche **par mots** — voir FR-008b ; plus de correspondance « sous-chaîne ».)*
- **FR-008**: La correspondance DOIT être **insensible à la casse et aux accents** (« espece » DOIT trouver « espèce », « pres » DOIT trouver « prés ») — comportement attendu (décisions user 2026-12-01/02) ; aucune normalisation n'est faite côté mobile (le serveur désaccentue colonne et terme).
- **FR-008b** (remplacement FTS, 2026-12-02) : La correspondance DOIT être une **recherche par mots** : tous les mots du terme (séquences alphanumériques) DOIVENT être présents dans le titre (**ET strict**), chacun en **préfixe** (« fleur » trouve « fleurs », « de » trouve « des »), **sans stemming ni mots vides** (configuration `simple`, aucune langue choisie — décision user). **Critère d'acceptation user : « pres fleur » DOIT retourner « Les fleurs des prés ».** Un titre ne contenant qu'un des mots n'est PAS retourné ; un terme sans aucun mot valide (`%_!`) renvoie l'état « aucun résultat », pas d'erreur.
- **FR-009** *(réécrite le 2026-12-02)* : Les résultats DOIVENT être triés **par pertinence décroissante** (décision user : `ts_rank` côté serveur), **départage par récence** (création décroissante), clé finale stable ; aucun contrôle de tri n'est exposé. *(L'ancien tri « du plus récent au plus ancien comme Explorer » reste celui du feed Explorer, pas de la recherche.)*
- **FR-010**: Les résultats DOIVENT être paginés (taille par défaut 20) et chargés en défilement infini, avec arrêt propre en fin de liste et déduplication.
- **FR-011**: Chaque résultat DOIT réutiliser la carte quiz d'EXP-01 (nom, nombre de plantes, image de couverture avec attribution, nom scientifique et vernaculaire avec repli) et NE DOIT PAS introduire de navigation vers le détail (EXP-04), ni de favori/partage (EXP-05). *(Amendée le 2026-12-09 par EXP-05 : les cartes portent le cœur des favoris ; le partage reste exclu. Amendée le 2026-12-09 par EXP-04, `specs/006-detail-quiz/` : le tap sur le corps d'un résultat ouvre le détail du quiz, onglet Rechercher conservé.)*
- **FR-012**: Le système DOIT afficher les états suivants : initial (aucun terme), chargement, résultats, aucun résultat, erreur de première page avec « Réessayer », erreur de page suivante non bloquante avec reprise.
- **FR-013**: Les permissions DOIVENT être identiques à EXP-01 : anonyme = quiz GLOBAL uniquement ; connecté = GLOBAL + ses propres quiz + quiz FRIEND de ses amis acceptés ; aucun résultat ne DOIT divulguer un quiz non accessible.
- **FR-014**: La recherche NE DOIT PAS lire ni écrire le cache local de la liste Explorer ; une recherche hors ligne affiche une erreur avec « Réessayer » et ne présente jamais le cache Explorer comme résultats.
- **FR-015**: Toute chaîne utilisateur DOIT être définie dans `composeResources` et synchronisée entre `values`, `values-en` et `values-fr` ; la barre de recherche et les états DOIVENT porter des libellés d'accessibilité.
- **FR-016**: EXP-02A NE DOIT PAS inclure de filtres, de tri contrôlable, de recherche d'espèce, de recherche de personnes, de suggestions ou d'historique de recherche ; l'icône de filtre de la maquette était visible mais inerte. *(Amendé le 2026-12-02 — EXP-02B (041) : l'icône ouvre désormais la feuille de filtres/tri ; cette exclusion ne vaut que pour le périmètre d'EXP-02A.)*
- **FR-017**: EXP-02A est **mobile-only côté contrat** : le mobile consomme le paramètre `name` déjà exposé par le SDK **0.2.0** ; AUCUN changement d'OpenAPI, AUCUNE régénération/publication SDK. La tranche `api` (pg_trgm + index + échappement des jokers, `api/specs/EXP-02A-rechercher-quiz/`) est une optimisation serveur **sans changement de contrat** ; le mobile n'en dépend pas fonctionnellement.

**Correctifs post-revue (2026-12-01) — chemin de données Explorer et module search**

- **FR-018**: La liste Explorer DOIT être chargée via l'endpoint feed **dédié** `GET /api/v1/feed` (exposé par le SDK 0.2.0 : `FeedApi.getFeed(page, size, includeTaxon, includeTaxonPreview)`, enveloppe `FeedPageDtoOut`), **plus** via la recherche sans filtre ; le tri serveur (`CREATED_AT DESC`), le cache Room (accumulation + TTL + repli hors ligne) et les états d'écran restent ceux d'EXP-01, sans régression des tests Explorer.
- **FR-019**: Le chemin de données de la recherche DOIT vivre dans le **module search** : data source dédié (ex. `SearchQuizRemoteDataSource`, appelant `apiClient.quizzes.searchQuizzes(name = …)` via le SDK 0.2.0) et repository de recherche dédié (ex. `SearchQuizRepository`/`DefaultSearchQuizRepository`, réseau uniquement) ; le data source du module feed DOIT redevenir **feed-only** (plus de paramètre `name`, plus de méthode de recherche sur le repository du feed). Les résultats de recherche ne lisent ni n'écrivent le cache de la liste Explorer (FR-014 inchangé) ; le cache taxon reste lisible pour les métadonnées des cartes via un résolveur **partagé** avec le feed.

### Key Entities *(include if feature involves data)*

- **Terme de recherche** : texte saisi par l'utilisateur, normalisé (espaces de bord retirés, longueur bornée à 100 caractères, seuil de 2 caractères significatifs), envoyé comme paramètre `name`.
- **Résultat de recherche** : un quiz accessible dont le titre correspond, présenté par la carte quiz d'EXP-01 ; identifié de façon unique par l'identifiant du quiz.
- **Segment de recherche** : portée visible de l'onglet Rechercher — Quiz (EXP-02A, actif), Espèces (recherche d'espèce non planifiée, inerte), Personnes (hors MVP, inerte).
- **État de recherche** : initial, saisie insuffisante, chargement, résultats, aucun résultat, erreur première page, erreur page suivante.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un utilisateur qui connaît un mot du titre d'un quiz accessible le retrouve en moins de 15 secondes après l'ouverture de l'onglet Rechercher.
- **SC-002**: 95 % des recherches affichent leur premier jeu de résultats dans la seconde qui suit la fin de la frappe, hors réseau dégradé.
- **SC-003**: 100 % des résultats affichés respectent les permissions d'EXP-01 : aucun quiz non accessible n'apparaît, y compris en recherche anonyme.
- **SC-004**: Une recherche de plus d'une page est entièrement accessible par défilement, sans doublon et sans action supplémentaire de l'utilisateur.
- **SC-005**: Une recherche (y compris sans résultat ou en erreur) ne modifie jamais la liste Explorer ni son cache ; le retour à Explorer est cohérent avec EXP-01.
- **SC-006**: Aucun état (initial, saisie insuffisante, chargement, vide, erreur, page suivante en erreur) ne se présente comme une page blanche ou un écran figé.
- **SC-007**: 100 % des chaînes visibles existent en `values`, `values-en` et `values-fr`, et les contrôles interactifs ont un libellé d'accessibilité.
- **SC-008** (correctif post-revue round 1 + remplacement FTS 2026-12-02) : le **critère user** passe dans 100 % des validations — « **pres fleur** » retourne « Les fleurs des prés » ; « pres » seul le retourne aussi ; casse et accents sont ignorés (« pres » et « prés » donnent le même résultat sur ce titre seedé ; le cas « espece » → « Espèces » est couvert par les tests api sur fixture, le catalogue seedé ne contenant pas ce titre) — quickstart V12/V12b.

## Assumptions

- **Recherche serveur, pas filtrage du cache** : les résultats portent sur tout le catalogue accessible. Un filtrage client des pages déjà chargées est rejeté (incomplet, faux négatifs, incompatible avec la pagination).
- **Q1=B (titre seul)** : le paramètre `name` du SDK 0.2.0 suffit ; aucun changement de contrat, aucune republication SDK. La recherche par nom d'espèce est explicitement hors périmètre et n'est pas planifiée.
- **Q2=A (onglet dédié)** : la destination `SearchRoute` (placeholder dans `AppShell`) devient l'écran Rechercher ; les segments Espèces/Personnes sont visibles mais inertes, conformément à la maquette `522:8880`.
- **Q3=A (exécution)** : debounce 300 ms, seuil de 2 caractères significatifs, annulation de la requête précédente, pagination par défilement infini (20/page). Les valeurs exactes (300 ms, 2 caractères) sont des défauts raisonnables, ajustables dans le plan sans nouvelle question.
- **Q4=A (état initial)** : écran d'invitation sans requête avant le seuil ; pas de feed complet pré-affiché, pas d'historique de recherche.
- **Q5=A (hors ligne)** : la recherche est réseau uniquement ; le cache Room d'EXP-01 (quiz + métadonnées taxon) reste dédié à Explorer et aux cartes, pas aux résultats de recherche. Pas de cache de recherche dans EXP-02A.
- **Q6=A (frontière EXP-02B (041))** : texte seul, aucun filtre ; l'icône de filtre de la maquette était visible mais inerte en EXP-02A. *(Tri amendé le 2026-12-02 : la recherche est classée par pertinence puis récence ; `CREATED_AT DESC` reste le tri du feed Explorer — voir FR-009. Amendé par EXP-02B (041) : icône active, origine + tri, pertinence par défaut sans tri.)*
- **Note utilisateur (pg_trgm)** : le support serveur du filtrage `name` est optimisé en parallèle (extension `pg_trgm`, index GIN trigram sur le titre, échappement des jokers `%`/`_`), **sémantique inchangée**, sans changement de contrat — tranche `api` indépendante (`api/specs/EXP-02A-rechercher-quiz/`). Le mobile ne dépend pas de cette tranche pour fonctionner.
- **Accents non normalisés** : ~~limitation~~ **devenu un comportement attendu** par le correctif post-revue (« Utiliser unaccent dans la recherche », FR-008) : « espece » trouvera « espèce » une fois la tranche api `unaccent` déployée ; aucune normalisation n'est faite côté mobile (le serveur désaccentue colonne et terme dans le même SQL).
- **Placeholder existant trompeur** : la chaîne `feed_search_placeholder` (« Rechercher un quiz, une plante… ») promet une recherche de plante que Q1=B ne livre pas ; le plan la remplace par un placeholder limité au quiz (une extension future la révisera).
- **Carte réutilisée** : la carte quiz d'EXP-01 est réutilisée pour la cohérence visuelle ; son tap reste sans effet jusqu'à EXP-04 et aucun favori n'est ajouté.
- **Pas de temps réel** : les résultats reflètent l'état du catalogue au moment de la requête ; pas de mise à jour poussée.
- **Quiz `SYSTEM_GENERATED`** : non listables dans le contrat actuel ; ne pas les attendre côté mobile.
- **Correctifs post-revue (2026-12-01) — chemin de données** : l'Explorer passe à l'endpoint **feed dédié** (`GET /api/v1/feed`, FR-018) et la recherche obtient son **propre data source et repository dans le module search** (FR-019) ; le data source du feed redevient feed-only. Décisions de plan **contestables à la relecture** : le repository de recherche déménage dans `features/search` (alternative rejetée : garder la méthode sur le repository du feed avec le data source search injecté — dépendance croisée feed→search) ; la résolution des métadonnées taxon est extraite en **résolveur partagé** (une seule règle TTL/stale, utilisée par les deux repositories) ; l'enveloppe `QuizPageDto` existante est réutilisée pour les deux endpoints (une seule définition du miroir SDK). Le feed v1 du serveur n'émet que des items `QUIZ` : les items non-quiz éventuels sont ignorés au mapping (comportement documenté, `totalElements` relayé tel quel).
- **Remplacement FTS (2026-12-02) — décision user, tranche api SANS code mobile** : la sémantique de `name` devient **recherche par mots** (FR-008b : ET strict, préfixes, config `simple` sans stemming ni mots vides, `unaccent` conservé) et l'ordre devient **pertinence puis récence** (FR-009). Le mobile **ne change aucun code** : le paramètre HTTP est le même, seul le quickstart (docs) est réécrit (T150). Décisions de plan api **contestables** : colonne `tsvector` générée STOCKÉE (vs index d'expression), tokenisation en SQL, branche native avec authz répliquée, `ts_rank` poids par défaut — détail et alternatives rejetées dans `api/specs/EXP-02A-rechercher-quiz/` (§Design F) et le livrable `exp02a-fts-plan.md`.
- **Le faux V12 précédent était un faux positif de validation** : l'instance 8081 servait un jar `~/.m2` périmé (29 novembre) — diagnostic consigné (`api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md`) ; la procédure de relance (`mvn -DskipTests install` + curl health) est intégrée au quickstart.

## Clarifications

### Session 2026-12-01 — réponses utilisateur (définitives)

- Q: Sur quels champs la recherche Quiz doit-elle porter ? → **B : titre du quiz uniquement**, via le filtre `name` existant — mobile-only côté contrat, aucun changement API/SDK.
- Q: Où vit la recherche dans l'interface ? → **A : onglet Rechercher dédié** (`SearchRoute`), segments Quiz/Espèces/Personnes, Quiz seul actif.
- Q: Comment la recherche est-elle déclenchée et paginée ? → **A : serveur en direct**, debounce 300 ms, minimum 2 caractères, annulation, défilement infini.
- Q: Que montrer avant la première saisie et en l'absence de résultat ? → **A : état d'invitation** sans requête avant le seuil ; « aucun résultat » explicite.
- Q: Quel comportement hors ligne / cache pour les résultats ? → **A : réseau uniquement**, erreur + « Réessayer », cache Explorer intact.
- Q: Où s'arrête EXP-02A face à EXP-02B (041) (filtres/tri) ? → **A : texte seul**, tri `CREATED_AT DESC` fixe, aucun filtre. *(Tri amendé le 2026-12-02 : pertinence puis récence pour la recherche — voir la session 2026-12-02 et FR-009. Amendé par EXP-02B (041) : filtres et tri exposés sur Rechercher.)*

**Note technique associée (utilisateur)** : « Utiliser Postgres FTS… Utilise pg_trgm. Utilise un index optimisé. » — retenue comme **tranche `api` d'optimisation sans changement de contrat** : `pg_trgm` + index GIN trigram sur la colonne de titre + échappement des jokers, sémantique de filtrage inchangée (pas de `tsvector`). Interprétation explicite dans `api/specs/EXP-02A-rechercher-quiz/plan.md` (§Prérequis API) pour relecture.

### Session 2026-12-01 (post-revue d'implémentation) — quatre correctifs ordonnés par l'utilisateur

L'utilisateur a revu l'implémentation (refus de merge temporaire) et a demandé :

1. **API — « Utiliser unaccent dans la recherche »** : le filtre `name` devient insensible aux accents (« espece » doit trouver « espèce »). Encodé en **FR-008** (comportement attendu) + miroir api **FR-012..FR-018** (extension `unaccent` + wrapper IMMUTABLE + index/prédicat réalignés, changeSets additifs `quiz-5+`, contrat HTTP inchangé). Tâches **T100–T107 [api]**.
2. **Mobile — « Utiliser le /api/v1/feed au lieu de /api/v1/quizzes/search dans la page explorer »** : vérifié, l'Explorer appelle aujourd'hui `searchQuizzes` sans filtre (héritage EXP-01) ; l'endpoint feed dédié existe déjà dans le SDK 0.2.0 (`FeedApi.getFeed`). Encodé en **FR-018** ; tri serveur, cache Room/TTL/offline et tests Explorer inchangés (fakes adaptés, assertions intactes). Tâches **T120+ [mobile]**.
3. **Mobile — « Créer un data source dédié à la recherche de quiz dans le module search »** : data source + repository de recherche déménagent dans `features/search` ; le data source du feed redevient feed-only. Encodé en **FR-019** (décision de plan contestable : repository déplacé plutôt que gardé sur le repository du feed). Tâches **T120+ [mobile]**.
4. **Mobile — « Supprime dans les commentaires toutes les références au spec et aux questions »** : hygiène de commentaires dans les fichiers de **code** mobile (sources + tests) ; les dossiers `specs/` ne sont pas touchés (c'est leur place) ; périmètre mobile uniquement. Décision de plan contestable : le balayage couvre **toutes** les références méta (`EXP-0x`, `Q…=A`, `NQ`, `FR-`, `SC-`, `US`) dans le code mobile, y compris celles héritées d'EXP-01 dans des fichiers non touchés par la branche (`QuizCard`, `FeedScreen`, `DatabaseMigrations`…) — le contenu technique est conservé. Tâche dédiée. *(Ajusté par l'utilisateur : balayage **limité au périmètre de la branche** — cf. tasks.md T129.)*

### Session 2026-12-02 — REVENu de décision : remplacement par le FTS natif (user)

- **Directive (termes exacts)** : « Utilise le FTS natif de PostgreSQL pour effectuer la recherche, on aura de meilleurs résultats, même si c'est que sur le champ titre, la recherche sera plus précise. Actuellement, si je recherche "pres fleur" le quiz "Les fleurs des prés" ne ressort pas. Ne pas choisir de langue (ex : 'french', 'english') dans la création des vecteurs. » → config **`simple`**.
- **Décisions fixées** : correspondance **ET** (tous les mots, n'importe où) + **préfixe par mot** ; ordre **pertinence** (`ts_rank` DESC) puis récence ; **pas de tolérance aux fautes** (`pg_trgm`/trigram quittent le changelog api) ; **`unaccent` conservé** (V12 acquis). **Critère d'acceptation : « pres fleur » DOIT retourner « Les fleurs des prés ».**
- **Périmètre mobile : AUCUN code** — le paramètre HTTP `name` et le contrat SDK 0.2.0 sont inchangés ; seule la **documentation** (quickstart V12/V12b/V14, contrat, data-model) est mise à jour (T150 [mobile-docs]).
- La note technique du 2026-12-01 (« `pg_trgm` sans `tsvector` ») est **supersédée** pour la sémantique de recherche ; l'interprétation complète (changelog reconsolidé, branche native, tests) vit dans `api/specs/EXP-02A-rechercher-quiz/`.

## Flow-back EXP-02B (041) — filtres et tri (2026-12-02)

La tâche Notion **041** « Filtrer et trier les quiz » (EXP-02B) est livrée sur la branche mobile `feat/exp-02b-filtrer-trier-quiz` (non mergée à la date de cette note). Conséquences pour EXP-02A, sans régression :

- **La recherche accepte désormais un filtre d'origine** (Tous / Officiels / Communautaires / Mes quiz) **et un tri explicite** (Pertinence — défaut — / Plus récents / Populaires / Nombre de plantes). FR-016 et Q6=A décrivent l'état **EXP-02A** et sont amendés dans ce sens : ces exclusions ne valent plus pour l'onglet Rechercher après EXP-02B.
- **Sans choix utilisateur, rien ne change** : pertinence par défaut, donc **aucun `sort` envoyé** (SDK 0.3.0 sans défaut) ; sémantique FTS, debounce, seuil de 2 caractères, pagination et états restent ceux d'EXP-02A.
- **Barre de recherche** : depuis le 2026-12-06 (PLANT-47 round 3), le champ reprend l'état de repos de la Search bar M3 `522:9181` (56 dp, rayon 28, `surface-container-high`, loupe) ; placeholder et flux inchangés. **Round 4 (même jour)** : une croix d'effacement réapparaît en queue dès que le champ contient du texte (dérogation à la maquette) et le focus est signalé par un fond `surface-container-highest` + un indicateur `primary` 2 dp — voir `specs/003` FR-018.
- **L'icône de filtre n'est plus inerte** : elle ouvre la feuille de filtres/tri (bottom sheet M3) et porte une pastille comptée. Chaque choix s'applique **en temps réel** (relance immédiate, terme conservé) ; depuis le feedback user du 2026-12-05 (PLANT-47 round 2), la feuille se termine par un unique bouton outline « Réinitialiser », toujours visible, qui remet les filtres appliqués au défaut sans la fermer.
- **Réseau uniquement** : la vue filtrée de Rechercher ne lit ni n'écrit le cache Explorer (FR-014 inchangé).
- **Hors ligne en vue filtrée** : « Voir tous les quiz » ouvre l'onglet Explorer **sans réinitialiser** terme et filtres de Rechercher (état conservé au retour).
- **Références** : `specs/003-filtrer-trier-quiz/` (spec, plan, tasks T180–T196) ; contrat mobile SDK 0.3.0 dans `specs/003-filtrer-trier-quiz/contracts/api-contract.md`.

## Out of Scope

- Recherche d'espèce et segment Espèces (non planifiée).
- Filtres, tri contrôlable, combinaison recherche + filtres — **hors périmètre EXP-02A ; livrés par EXP-02B (041) le 2026-12-02**.
- Détail d'un quiz au tap (EXP-04) ; favoris et partage (EXP-05).
- Recherche de personnes / profils publics (hors MVP).
- Historique de recherche, suggestions, tendances, autocomplétion.
- Mode hors ligne complet et cache dédié aux résultats de recherche.
- Changement de contrat API/OpenAPI/SDK (rejeté par Q1=B) : ni nouveau paramètre `query`, ni recherche multi-champs, ni republication SDK.
- **Tolérance aux fautes / fuzzy** (trigram, Levenshtein) et **stemming/mots vides/langue** (`french`, `english`) : rejetés par décision user du 2026-12-02 (config `simple`).
- Surlignage de résultats (`ts_headline`), suggestions côté serveur.
- Classement, gamification, quiz `SYSTEM_GENERATED` listables.
- Toucher aux fichiers des dossiers `specs/` pour l'hygiène des commentaires (leurs références méta y restent volontairement).
- Tout changement de **code mobile** pour le remplacement FTS (2026-12-02) : la tranche est serveur + docs uniquement.

## Traceability

- Backlog : `~/.claude-mem/deliverables/plantaludum/plan-adoption-speckit.md` §4.2, ligne **EXP-02A — Rechercher un quiz**.
- Spec de référence EXP-01 : `specs/001-parcourir-quiz-disponibles/spec.md` (permissions, tri, pagination, carte, cache, états).
- Contrat de référence EXP-01 : `specs/001-parcourir-quiz-disponibles/contracts/api-contract.md` ; contrat EXP-02A : `contracts/api-contract.md` (paramètres **inchangés** ; sémantique de `name` mise à jour pour le FTS).
- Tranche API associée (sans contrat) : `api/specs/EXP-02A-rechercher-quiz/spec.md` (remplacement FTS : FR-019..FR-031).
- Design : Figma `0:1`, Research `522:8880` (normatif après validation du doublon) ; `469:4552` ancienne version, non normative.
- Code lu (lecture seule) : `features/explore/...` (carte, ViewModel, repository, Room), `app/shell/AppShell.kt` (`SearchRoute` placeholder), `api/quiz/.../QuizController.kt` (filtre `name`), `api/sdk` (`searchQuizzes(name=…)`).
- Constitution mobile : `.specify/memory/constitution.md` (chaîne Spec Kit, flow-back, i18n, états, Figma, gates).
- Correctifs post-revue round 1 (2026-12-01) : `~/.claude-mem/deliverables/plantaludum/exp02a-fix-plan.md` ; **remplacement FTS round 2 (2026-12-02)** : `~/.claude-mem/deliverables/plantaludum/exp02a-fts-plan.md`.
- Diagnostic V12 (instance 8081 périmée) : `api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md`.
- Flow-back EXP-01 : le passage de l'Explorer à `GET /api/v1/feed` (FR-018) est consigné dans `specs/001-parcourir-quiz-disponibles/plan.md` (section flow-back, addition datée).
- Flow-back EXP-02B (041) — filtres et tri : ce dossier, §Flow-back EXP-02B (041) (2026-12-02) ; `specs/003-filtrer-trier-quiz/`.


## Révision 2026-12-07 — flow-back EXP-02C (PLANT-50/PLANT-51)

- Q1=B « titre seul » est **élargie** par une décision produit nouvelle (Q1=A d'EXP-02C) : la boîte unique matche le titre **ou** le `username` de l'auteur (côté serveur ; aucun champ, écran ni flux mobile nouveau ; debounce, seuil 2 caractères, filtres/tri inchangés). Correspondances de titre d'abord.
- Les cartes de résultats affichent la ligne auteur (quiz communautaires) ou le badge « Officiel » (quiz éditoriaux).
- Le segment « Personnes » reste réservé (non implémenté). La recherche d'espèce reste non planifiée.
- Détail : `specs/004-rechercher-quiz-par-auteur/`.

## Révision 2026-12-09 — flow-back EXP-05 (PLANT-18/PLANT-53)

- **FR-011 amendée sur ce seul point** : les cartes des résultats portent aussi le **cœur** des favoris (même état que sur Explorer). Le partage et toute autre action restent exclus ; FTS, filtres, tris et pertinence sont inchangés.
- Détail : `specs/005-quiz-favoris/`.
