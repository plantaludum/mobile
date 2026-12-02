# Research — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 | Phase 0 (résolution des inconnues techniques)

## Décisions

### R1 — Périmètre de correspondance : titre seul (Q1=B)
- **Décision** : la recherche Quiz porte sur le **titre du quiz uniquement**, via le paramètre `name` de `GET /api/v1/quizzes/search` — déjà exposé par le SDK **0.2.0** (`QuizzesApi.searchQuizzes(name = …)`).
- **Rationale** : réponse utilisateur définitive (Q1=B) : aucune dépendance à un nouveau contrat, aucune régénération/publication SDK, livraison mobile non bloquée par l'API. Le filtrage client du cache est rejeté : il ne couvre que les pages chargées (faux négatifs), écraserait le cache Explorer et rendrait `totalElements` faux.
- **Alternatives** : (a) `query` multi-champs serveur (recommandation kickoff, non retenue) ; (b) filtrage local du cache (rejeté : incomplet) ; (c) `tsvector` FTS (rejeté : change la sémantique de correspondance).
- **Conséquence documentée** : un terme qui ne matche que le nom d'une espèce ne retourne **rien** ; la recherche de plante n'est pas planifiée. Les accents ne sont pas normalisés (`espèce` ≠ `espece`) : limitation assumée, état vide explicite, pas d'erreur.

### R2 — Note utilisateur « Postgres FTS / pg_trgm / index optimisé » → tranche API sans contrat
- **Décision** : interprétation retenue (avec Q1=B) : **le contrat ne change pas** ; le support serveur du filtrage `name` est optimisé — extension **`pg_trgm`** + index **GIN trigram sur `quiz.name`** (expression alignée au prédicat émis) + **échappement des jokers `%`/`_`** (dette confirmée). Pas de `tsvector` : une bascule FTS changerait la sémantique de correspondance du filtre existant.
- **Rationale** : la note demande Postgres/pg_trgm/un index ; Q1=B interdit tout changement de contrat. `pg_trgm` accélère exactement le motif actuel (`%terme%`, casse ignorée) sans en changer le résultat.
- **Statut** : tranche `api` documentée dans `api/specs/EXP-02A-rechercher-quiz/` ; **indépendante du mobile** (le mobile fonctionne avec ou sans elle ; elle n'est pas un prérequis bloquant).
- **Alternatives** : (a) `tsvector` + `to_tsquery` (rejeté : mots/stemming ≠ sous-chaîne) ; (b) index btree sur `lower(name)` (inutile pour `%terme%`) ; (c) ne rien faire côté API (ignorerait la note utilisateur).

### R3 — Point d'entrée : onglet dédié (Q2=A)
- **Décision** : l'écran Rechercher remplace le placeholder de `SearchRoute` (`AppShell.kt`), déjà présent dans la barre de navigation ; segments **Quiz / Espèces / Personnes** visibles, **Quiz seul actif**, les autres inertes (recherche d'espèce non planifiée / hors MVP).
- **Rationale** : la destination existe déjà dans le shell ; la maquette `522:8880` montre exactement cet écran (barre + segments + icône filtre). `469:4552` (ancienne version, non normative) sert uniquement à comprendre la carte de résultat.
- **Alternatives** : barre de recherche dans Explorer (mélange exploration/recherche, hors maquette) ; plein écran depuis une icône (navigation inutile).

### R4 — Déclenchement : direct serveur, debounce, annulation (Q3=A)
- **Décision** : recherche déclenchée après **300 ms** de pause de frappe, seuil de **2 caractères significatifs** (après trim), annulation de la requête précédente (job), défilement infini sur les résultats (20/page).
- **Rationale** : confort de frappe, pas de requête par caractère ; cohérent avec le défilement infini d'EXP-01. Les valeurs (300 ms, 2 caractères) sont des défauts raisonnables, testés en temps virtuel (`kotlinx-coroutines-test`).
- **Alternatives** : validation clavier (friction) ; « Voir plus » manuel (incohérent avec EXP-01).

### R5 — États : invitation initiale + « aucun résultat » (Q4=A)
- **Décision** : avant le seuil, écran d'invitation **sans aucune requête** ; après une recherche vide, message « aucun résultat » **distinct** de l'état initial ; erreur → « Réessayer ».
- **Rationale** : pré-afficher le feed puis filtrer ferait croire à une recherche complète alors qu'elle ne couvrirait que le cache (rejeté) ; l'historique/suggestions est une persistance hors périmètre.

### R6 — Hors ligne / cache : réseau uniquement (Q5=A)
- **Décision** : la recherche ne lit ni n'écrit le **cache de la liste Explorer** ; pas de cache dédié aux résultats. Hors ligne → erreur + « Réessayer ». Le cache **taxon** (métadonnées des cartes) reste lisible pour la cohérence des cartes (données de référence stables, TTL 30 j d'EXP-01), mais la recherche n'y **écrit** pas.
- **Rationale** : servir le cache feed comme résultats donnerait des résultats dépendants de l'historique de consultation (trompeur) ; un cache de recherche est une fonctionnalité distincte non demandée. Distinguer « cache feed » (interdit) et « cache taxon en lecture » (autorisé, cf. data-model) évite de casser l'US4 mobile.

### R7 — Tri et frontière EXP-02B (041) (Q6=A)
- **Décision** : tri `CREATED_AT DESC` + `id ASC` (défaut du serveur, identique à Explorer), **aucun contrôle de tri**, aucun filtre ; l'icône de filtre de la maquette reste visible mais **inerte**. *(Recherche : tri amendé le 2026-12-02 — pertinence puis récence, Addendum 2 ; le tri chronologique reste celui du feed.)*
- **Rationale** : garde l'US livrable seule ; EXP-02B (041) a livré origine + tri (pertinence par défaut sans tri).

### R8 — Placeholder existant trompeur
- **Décision** : la chaîne `feed_search_placeholder` (« Rechercher un quiz, une plante… ») promet une recherche de plante que Q1=B ne livre pas ; remplacée par un placeholder limité au quiz dans l'écran Rechercher.
- **Rationale** : ne pas promettre une fonctionnalité absente (constitution : un écran ne remplace pas les règles fonctionnelles de la spec) ; une extension future révisera si elle ajoute la plante.

## Points de vigilance (faits)

- `DefaultQuizRepository.getQuizzes` **remplace** le cache feed en page 0 et sert le cache en repli : une recherche **ne doit pas** passer par ce chemin — nouveau chemin `searchQuizzes(name, page, size)` sans écriture de cache.
- Le SDK 0.2.0 expose déjà `name` : aucun bump de version, aucun `includeBuild` spécial.
- `FeedAction.OnSearchClick` existe (no-op) mais **aucune UI ne l'émet** : l'onglet dédié est le point d'entrée, pas un bouton dans Explorer.
- La barre du bas de la maquette ancienne (`469:4552`) diffère de l'app actuelle (5 onglets Explorer/Classement/Rechercher/Espèces/Profil) : **l'app fait foi** pour la structure existante.
- Material3 en version alpha (`1.11.0-alpha07`) : la disponibilité exacte du composant `SearchBar` est à vérifier à l'implémentation ; repli documenté = `OutlinedTextField` + icônes (équivalent visuel), sans changer la spec.
- L'index trigram est une optimisation **serveur** : à petit volume le planner peut préférer le parcours séquentiel — comportement normal, pas un échec (vérifié dans la tranche API).

---

## Addendum — correctifs post-revue (2026-12-01)

La revue d'implémentation par l'utilisateur a ordonné quatre correctifs (détail : `plan.md` §« Correctifs post-revue », `tasks.md` Phase 11, livrable `exp02a-fix-plan.md`) :

1. **R1 amendé (accents)** : la conséquence « accents non normalisés (`espèce` ≠ `espece`) » est **supersédée** — l'utilisateur a demandé « Utiliser unaccent dans la recherche » : le filtre devient insensible aux accents (comportement attendu, tranche api `quiz-5..7`, T100+). Le reste de R1 (titre seul via `name`, rejet du filtrage client) est inchangé.
2. **Nouveau (endpoint Explorer)** : l'Explorer consomme `GET /api/v1/feed` (l'endpoint déjà exposé par le SDK 0.2.0) au lieu de `/api/v1/quizzes/search` sans filtre — FR-018.
3. **Nouveau (module search)** : data source + repository de recherche dédiés dans `features/search` ; le data source du feed redevient feed-only — FR-019.
4. **Nouveau (hygiène)** : retrait des références méta (specs/questions) des commentaires de code mobile ; contenu technique conservé.

R2 reste valable (`pg_trgm`, pas `tsvector`) ; son implémentation a tranché l'alignement : prédicat **`UPPER`** (pas `LOWER` comme supposé ici en phase 0), index `upper(name)` — puis `plantaludum_unaccent(upper(name))` après le correctif accents.

---

## Addendum 2 — remplacement par le FTS natif (2026-12-02, décision user)

**R2 est supersédé sur la sémantique** : l'utilisateur a tranché « Utilise le FTS natif de PostgreSQL… Ne pas choisir de langue » — l'alternative (a) de R2 (`tsvector` + `to_tsquery`) devient **la solution retenue**, avec des décisions fixées : config **`simple`** (ni stemming ni mots vides — aucune langue) ; **ET strict** tous les mots + **préfixe par mot** ; ordre **pertinence** (`ts_rank` DESC) puis récence ; **tolérance aux fautes refusée** (`pg_trgm` et l'index trigram quittent le changelog consolidé) ; **`unaccent` conservé** (V12 acquis). Critère d'acceptation : **« pres fleur » retourne « Les fleurs des prés »** — le cas d'usage exact qui motivait le rejet de R2 (« mots ≠ sous-chaîne ») est désormais **voulu** par l'utilisateur. Détail : `plan.md` §« Correctifs post-revue round 2 », `tasks.md` Phase 12 (T140+, **zéro code mobile**), `api/specs/EXP-02A-rechercher-quiz/` §Design F, livrable `exp02a-fts-plan.md`.
