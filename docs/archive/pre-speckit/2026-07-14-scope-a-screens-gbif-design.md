# Analyse maquette & propositions — onglets + flux quiz, avec données GBIF

**Date :** 2026-07-14
**Statut :** proposition (design), en attente de discussion
**Périmètre :** les 4 onglets non finis (Classement, Recherche, Espèces, Profil)
et les flux quiz (créer / jouer / résultat). Hors périmètre : Explore (fini),
Welcome, Keycloak, Paramètres, À propos.
**Sources :** maquette Figma « Plantaludum-v3 » page *Maquette*
(`node 0:1`) ; specs `api/docs/specs/*` (taxon, observation, quiz, user) ;
API GBIF Occurrence + Species (données réelles échantillonnées le 2026-07-14).

---

## 1. Intégration GBIF

### 1.1 Constat

La maquette utilise partout la **même photo placeholder** (une verveine
mauve) et des libellés génériques (« Nom du quiz », « Papaver dubium. L /
Petit coquelicot »). Tout l'intérêt du produit — reconnaître des plantes à
partir de vraies photos — dépend de données réelles. GBIF les fournit
gratuitement, avec photos, localisations, dates et distribution.

Le module `observation` de l'API est déjà conçu pour **cacher les occurrences
GBIF** (`dwc:Occurrence` + extension Multimedia) afin que le mobile ne tape
pas GBIF à chaque requête (risque de rate-limit). Les propositions ci-dessous
consomment donc GBIF **via `observation`/`taxon`**, pas en direct depuis le
mobile — sauf l'autocomplétion de recherche d'espèce, tolérable en direct.

### 1.2 Endpoints utilisés (vérifiés le 2026-07-14)

| Besoin | Endpoint | Note |
|---|---|---|
| Résoudre un nom → clé taxon | `GET /v1/species/match?name=` | renvoie `usageKey`, `family`, `status` |
| Autocomplétion recherche | `GET /v1/species/suggest?q=&rank=SPECIES` | `scientificName` + `key` + `rank` |
| Noms vernaculaires FR | `GET /v1/species/{key}/vernacularNames` | filtrer `language=fra` |
| Photos + métadonnées d'une espèce | `GET /v1/occurrence/search?taxonKey=&mediaType=StillImage&country=FR` | `media[].identifier` = URL photo |
| Nombre d'occurrences | `…&limit=0` → `count` | pour badges / stats |
| Distribution par pays | `…&facet=country&facetLimit=N&limit=0` | podium de pays |
| Carte de distribution (tuiles) | `GET /v2/map/occurrence/density/{z}/{x}/{y}@1x.png?taxonKey=&style=classic.point` | tuile PNG, superposable sur un fond de carte |

### 1.3 Mapping champ GBIF → zone d'écran

| Champ occurrence GBIF | Zone d'écran |
|---|---|
| `media[].identifier` | photo(s) — carousel de jeu, cartes, galerie détail (jusqu'à **6** photos par occurrence observées) |
| `media[].creator` / `rightsHolder` / `license` | **attribution obligatoire** sous la photo |
| `scientificName` | libellé secondaire (italique) |
| *(vernacular FR)* | libellé principal (ex. « Coquelicot ») |
| `family` / `genus` | onglets Espèces, fil d'ariane, section « Classification » |
| `eventDate` / `month` / `year` | « observé le … », section « Où l'observer » |
| `stateProvince` / `country` / `locality` | lieu d'observation |
| `decimalLatitude` / `decimalLongitude` | épingle sur mini-carte |
| `recordedBy` | « observé par … » |
| `count` (global / FR) | badges, stats détail espèce |
| facettes `country` | mini-podium de distribution |

### 1.4 Attribution — non négociable

Les photos GBIF viennent surtout d'iNaturalist / Pl@ntnet sous licences
**CC BY** ou **CC BY-NC**. Chaque photo affichée **doit** créditer
`creator` (et idéalement la licence). Cela vaut pour le carousel de jeu, les
cartes de quiz et la galerie du détail espèce. À prévoir comme composant
`PhotoAttribution` réutilisable (petit texte en surimpression bas-gauche).

### 1.5 Échantillon réel (sert d'exemple dans tout le document)

Quatre espèces communes francophones, données réelles GBIF :

| Nom FR | Nom scientifique | `taxonKey` | Famille | Occ. (image) | Occ. FR |
|---|---|---|---|---|---|
| Coquelicot | *Papaver rhoeas* L. | 2888443 | Papaveraceae | 65 878 | 180 237 |
| Pâquerette | *Bellis perennis* L. | 3117424 | Asteraceae | 163 440 | — |
| Pissenlit | *Taraxacum officinale* | 5394163 | Asteraceae | 199 495 | — |
| Bleuet | *Centaurea cyanus* L. | 3089561 | Asteraceae | 56 137 | — |

Exemple d'occurrence (Coquelicot, France) :
`media[0].identifier =
https://inaturalist-open-data.s3.amazonaws.com/photos/617907499/original.jpg`
· `recordedBy = Adrian Matala` · `eventDate = 2026-02-21` · `stateProvince =
Provence-Alpes-Côte d'Azur` · `decimalLatitude/Longitude = 43.12, 6.20` ·
`license = CC BY 4.0`.

Distribution mondiale du Coquelicot (facettes `country`, total 473 770) :
FR 180 237 · GB 105 384 · NL 44 548 · DE 35 292 · ES 19 717 · BE 19 180.

---

## 2. Écrans — état & propositions

Notation : ✅ fini · ⚠️ partiel · ❌ vide/manquant.
Format par écran : *objectif · état · wireframe · GBIF · améliorations*.

### 2.1 Classement (onglet) — ✅

**Objectif.** Motiver par la comparaison sociale : classement des joueurs par
points.

**État.** Fini et riche : onglets *Général / Mois*, podium top-3 (couronnes,
avatars, points), liste rangée, ligne « moi » collante en bas (rang 4089).

**Wireframe (existant).**
```
[≡]        Classement        (avatar)
  Général            Mois
        (1) hs83
   (2) dehdt   4035869302 pts   (3) bon_scott
   ─────────────────────────────
   4  dehdt              335869302 pts  (o)
   5  dehdt              335869302 pts  (o)
   …
 ┌───────────────────────────────────┐
 │ 4089  instelce   5869302 pts  (🌱) │  ← moi, collant
 └───────────────────────────────────┘
[Explorer][Classement][Recherche][Espèces][Profil]
```

**GBIF.** Marginal. L'avatar de la ligne « moi » utilise déjà une photo de
plante — cohérent avec l'identité visuelle. On peut afficher, à côté d'un
joueur, sa **famille la plus maîtrisée** (dérivée de la progression), avec la
photo GBIF de cette famille.

**Améliorations.**
- **Onglet « Amis »** (3ᵉ onglet) : classement filtré aux `friendships`
  acceptées (l'API `FriendshipApi.listFriends` existe déjà). Fort levier
  d'engagement, coût faible.
- **Avatars réels** (aujourd'hui placeholders gris) + **formats de points
  réalistes** (les `335869302 pts` ne sont pas crédibles ; viser des ordres
  de grandeur cohérents avec le scoring réel, formatés `12 480 pts`).
- **Badge de rang perso** dans l'app bar (« #4089 ») pour situer d'un coup
  d'œil.
- *(plus tard)* ligues / paliers hebdomadaires (montée/descente).

### 2.2 Recherche (onglet) — ❌ vide + redondance IA

**Objectif.** Point d'entrée unique pour trouver quiz, plantes et joueurs.

**État.** **Vide** (app bar + nav seulement). Or la recherche **existe déjà**
dans Explore (écran *Research* : barre remplie « Coquelicot », segment
Quiz/Plantes, résultats en Quiz Cards). Deux entrées, la dédiée non
construite → **décision d'architecture à trancher**.

> **Proposition (recommandée).** Faire de l'onglet Recherche **la** recherche
> complète (quiz · plantes · joueurs). La barre d'Explore devient un
> raccourci qui **navigue vers l'onglet Recherche** avec la requête pré-
> remplie, au lieu de dupliquer la logique. Une seule surface à maintenir.

**Wireframe (proposé).**
```
[≡]        Recherche         (avatar)
 ┌─ 🔍 Rechercher… ───────────────────┐
 [ Quiz ] [ Plantes ] [ Joueurs ]        ← segments
 (état vide)
   Récent :  Coquelicot   Pâquerette  ✕
   Suggestions :  Plantes médicinales · Astéracées
 (état saisie « papav ») — autocomplétion GBIF :
   • Papaver rhoeas L.        (espèce)
   • Papaver L.               (genre)
   • Papaveraceae             (famille)
 (résultats « Plantes »)
   [photo] Coquelicot · Papaver rhoeas · 473 770 obs  ›
   [photo] Pavot …
```

**GBIF.** Segment *Plantes* = **autocomplétion** `species/suggest?q=` (renvoie
`scientificName`, `key`, `rank`) ; chaque résultat porte une vignette
(`media[0]`) et le `count` d'occurrences. Segment *Quiz* = recherche interne.
Segment *Joueurs* = module `user`.

**Améliorations / à finir.**
- Construire l'écran (aujourd'hui blanc) avec **3 segments**, **historique**
  (récent), **suggestions**, **filtres** (famille, difficulté).
- Résoudre la redondance (cf. proposition ci-dessus).
- États vides et de chargement explicites.

### 2.3 Espèces (onglet) — ⚠️ partiel

**Objectif.** Explorer le catalogue botanique (« dex ») et suivre sa
progression de reconnaissance par rang taxonomique.

**État.** Navigateur hiérarchique **Famille → Genre → Espèce** avec fil
d'ariane (« Brassicaceae › Cupressaceae ») et compteurs d'onglets
(Famille 138 · Genre 812 · Espèce 2211). **Problèmes :**
- Famille et Genre : grilles OK **mais toutes les cartes ont la même photo
  placeholder** et un **badge numérique cryptique** (1, 2, 3… — signification
  non lisible : compte d'espèces ? progression ?).
- Niveau **Espèce : vide** (liste non construite).
- **Aucune page de détail d'une espèce** — le plus gros manque GBIF.

**Wireframe Famille/Genre (existant, corrigé).**
```
[≡]         Espèces          (avatar)
  Famille 138   Genre 812   Espèce 2211
  ┌─────────────┐ ┌─────────────┐
  │ [photo réelle famille]        │
  │ Asteraceae                    │
  │ 3/58 espèces ✓  (badge clair) │  ← au lieu d'un "3" nu
  └─────────────┘ └─────────────┘
```

**GBIF.**
- **Photo par carte** : `occurrence/search?taxonKey={familyKey}&mediaType=
  StillImage&limit=1` → une vraie photo représentative, cachée via
  `observation`.
- **Badge lisible** : `x/y espèces reconnues` où `y` vient du catalogue et `x`
  de la progression du joueur.

**Améliorations / à finir.**
1. **Photos réelles** par famille/genre/espèce (fin du placeholder unique).
2. **Badge explicite** (`x/y ✓`) + libellé au survol.
3. **Construire le niveau Espèce** (grille d'espèces : vignette GBIF + nom FR
   + nom scientifique + coche « reconnue »).
4. **Créer la page Détail Espèce** → §3.A.

### 2.4 Profil (onglet) — ✅ base

**Objectif.** Espace personnel : identité, contenus créés/favoris, stats.

**État.** En-tête (avatar photo de plante, pseudo « instelce », points),
onglets *Quiz créés / Quiz favoris / Plantes favorites*, liste de Quiz Cards.

**Wireframe (existant + ajouts proposés en `+`).**
```
[≡]          Profil          [⚙ +]      ← + accès Paramètres
 (🌱)  instelce      5869302 pts
       + 128 quiz joués · 87 % · série 12 j   ← + bandeau stats
       + [ Amis 24 ]  [ Modifier ]            ← + social + édition
  Quiz créés | Quiz favoris | Plantes favorites
   … Quiz Cards …
```

**GBIF.** L'onglet **Plantes favorites** mappe le futur
`UserFavoriteSpecies` (taxon-keyé) : chaque favori = vignette GBIF + nom FR,
lien vers Détail Espèce.

**Améliorations.**
- **Bandeau de stats** de jeu : parties jouées, précision moyenne, meilleure
  série, meilleur rang — le module `quiz` (progression + game history) fournit
  la donnée.
- **Accès social** : bouton « Amis » → liste (`FriendshipApi`), demandes en
  attente, blocages.
- **Réglages** (⚙) et **Modifier le profil** (aujourd'hui seulement le menu ≡).
- *(plus tard)* **badges / achievements** (« 10 astéracées maîtrisées »).

### 2.5 Quiz Detail — ✅

**Objectif.** Fiche d'un quiz avant de jouer : contenu, progression, lancer.

**État.** Titre + auteur, « Espèces › » (vers la liste), carousel de photos,
nom scientifique + vernaculaire, section **Progression** (« Plantes
rencontrées » barre, « Nombres de parties : 3 », « Sans fautes : 4 »), CTA
Jouer, actions partager + favori.

**Wireframe (existant + `+`).**
```
[‹]                         [↗] [♥ +12]   ← + compteur de likes
 Nom du quiz
 Auteur · Intermédiaire ★★★☆☆  + 340 parties   ← + difficulté + popularité
 Espèces  ›
 [────── carousel photos GBIF ──────]  • • • •
 Papaver rhoeas L. / Petit coquelicot
 Progression
   Plantes rencontrées  [██████░░]
   Parties : 3        Sans fautes : 4
   + Meilleur score : 820      + Ton rang : #12
 [           Jouer            ]
```

**GBIF.** Carousel = `media[]` des espèces du quiz (via `observation`).

**Améliorations.** Compteur de **likes** (`QuizLike` existe), **parties
globales**, **difficulté** (cf. bottom sheet Niveaux), **meilleur score
perso** + **mini-classement du quiz** (top joueurs sur ce quiz).

### 2.6 Jouer + Bottom sheet Niveaux — ✅

**État.** *Jouer* : listes « Quiz favoris » (cœur rouge) et « Quiz joué
récemment ». *Niveaux* (bottom sheet) : Facile (3 premières plantes,
★★★☆☆) / Intermédiaire (6 premières) / Expert (toutes) + CTA Jouer.

**Améliorations (mineures).** Sur *Jouer*, ajouter une entrée « Reprendre »
et exposer le **meilleur score** par ligne. Le mapping niveau → nombre de
plantes doit être cohérent avec `Quiz.species` (N plantes).

### 2.7 Playing Quiz (le jeu) — ✅ riche

**Objectif.** Boucle de jeu : reconnaître l'espèce montrée en photo.

**État.** Header (« Nom du deck », timer `02:10`, `12 sur 25` + barre),
**carousel multi-photos** (4 points), liste de **5 choix** (vernaculaire +
scientifique), aide « Double clique pour valider ta réponse », bouton
« Passer ».

**Wireframe (existant + états de feedback proposés).**
```
 Nom du deck              02:10        12 sur 25
 [██████████░░░░░░░░░░░░░░░░░░]
 [────── photo GBIF (carousel • • • •) ──────]
   + (attribution) © Adrian Matala · CC BY      ← + crédit obligatoire
 ┌───────────────────────────────────────────┐
 │ Petit coquelicot   Papaver dubium. L        │
 │ Cerfeuil           Chaerophyllum eriopodum  │
 │ …                                           │
 └───────────────────────────────────────────┘
   + [✔ bonne réponse]  ou  [✘ + bonne rép. surlignée en vert]
 [ Passer ]
```

**GBIF.** Le carousel = plusieurs `media[].identifier` de **la même espèce**
(jusqu'à 6 par occurrence) → variabilité visuelle, cœur du gameplay. Les
distracteurs (mauvais choix) peuvent être tirés du **même genre/famille** (via
`taxon`) pour ajuster la difficulté.

**Améliorations.**
- **États de feedback** manquants : bonne réponse (vert), mauvaise (rouge +
  surlignage de la bonne) — indispensable et non maquetté.
- **Attribution photo** en surimpression (cf. §1.4).
- **Score / vies en direct** dans le header.
- **UX de validation** : « double clique pour valider » est peu découvrable ;
  préférer *tap = sélection, bouton Valider* (ou tap simple direct selon le
  parti-pris). À trancher, mais l'actuel est fragile.
- **Indices** (bonus) : silhouette, famille, ou mini-carte « observé près de
  chez toi » à partir des coordonnées GBIF.

### 2.8 Créer un quiz — ✅

**Objectif.** Composer un quiz : nom, visibilité, liste de plantes.

**État.** Champ *Nom*, *Visibilité* **Public / Privée**, liste de plantes
(vernaculaire + scientifique + ✕), « Ajouter une plante », CTA « Créer le
quiz ».

**Écart domaine ⚠️.** Le domaine `quiz` définit **`QuizVisibility` =
PUBLIC / FRIEND / PRIVATE**, mais l'UI n'expose que **2** options. **Ajouter
« Amis »** (segment à 3) — sinon la visibilité FRIEND est inatteignable.

**Wireframe (existant + `+`).**
```
[≡]        Créer un quiz       (avatar)
 ┌ Nom ───────────────────────────────┐
 + ┌ Description (option) ────────────┐
 Visibilité   [Public][Amis +][Privée]   ← + Amis
 + Difficulté  [Facile][Interm.][Expert]
 Plantes
   Petit coquelicot  Papaver dubium. L   ✕
   …
 [ + Ajouter une plante ]
 [        Créer le quiz         ]
```

**GBIF.** « Ajouter une plante » → écran *Ajouter une plante* (§2.9).

**Améliorations.** Visibilité **FRIEND**, **image de couverture** (choisie
parmi les photos GBIF des espèces), **description**, **difficulté** (aligne
avec le bottom sheet Niveaux).

### 2.9 Ajouter une plante — ✅

**État.** Recherche par *Nom scientifique*, « Sélectionne la plante… »,
cartes à **radio-select** (nom scientifique + vernaculaire + photo), CTA
« Ajouter ».

**GBIF.** Recherche = `species/suggest` ; chaque résultat = vignette
`media[0]` + `count`. **Améliorations :** permettre la recherche par **nom
vernaculaire FR** (pas seulement scientifique), et un aperçu multi-photos.

---

## 3. Nouvelles pages

### 3.A Détail Espèce — **page GBIF phare** (nouveau)

**Pourquoi.** L'onglet Espèces s'arrête à la grille ; il n'existe aucune fiche
d'espèce. C'est là que GBIF apporte le plus : galerie, distribution,
observations réelles. Cible du lien depuis Espèces, Recherche, Profil
(favoris), Quiz Detail.

**Wireframe (proposé).**
```
[‹]                                   [♥ favori]
 [──── galerie photos GBIF (swipe) ────]  • • • • •
   © Martin Spaeth · CC BY-NC
 Coquelicot                         473 770 obs
 Papaver rhoeas L.  ·  Papaveraceae
 ─────────────────────────────────────────────
 Carte de distribution
 [  tuile GBIF /v2/map/... (épingles)   ]
   Top pays : 🇫🇷 180 237 · 🇬🇧 105 384 · 🇳🇱 44 548
 Où l'observer récemment
   • PACA, France — 21 févr. 2026 — Adrian Matala
   • Marseille — 08 mars 2026 — Martin Spaeth
 Classification
   Règne Plantae › Papaveraceae › Papaver › P. rhoeas
 Quiz contenant cette plante
   [Quiz Card] [Quiz Card] ›
 [   S'entraîner sur cette espèce   ]
```

**GBIF.** Galerie = `occurrence/search?taxonKey=&mediaType=StillImage` ;
compteur = `count` ; carte = tuiles `/v2/map/occurrence/density/...` ; « Où
l'observer » = derniers `eventDate` + `stateProvince` + `recordedBy` ;
classification = `family/genus` + lineage `taxon` ; noms FR =
`vernacularNames?language=fra`. Tout caché via `observation`.

**Note produit.** « S'entraîner sur cette espèce » relie le dex au jeu
(génère/ouvre un quiz ciblé) — boucle d'apprentissage.

### 3.B Résultat de quiz — **trou du flux principal** (nouveau)

**Pourquoi.** Le module `quiz` enregistre `score`, `durationSeconds`,
`status` et `errors[] = {correctTaxonId, answeredTaxonId}`, mais **aucun
écran de résultat n'existe** dans la maquette. C'est l'écran qui ferme la
boucle de jeu (§2.7) et déclenche le POST du résultat.

**Wireframe (proposé).**
```
            Résultat
        🎉  820 points
   18/25 correctes · 02:41 · 4 sans-fautes
   + 45 pts de progression · rang #12
 ─────────────────────────────────────────
 À revoir (7 erreurs)
   [photo] Tu as répondu : Cerfeuil
           C'était : Coquelicot · Papaver rhoeas   ›
   [photo] …
 [ Réviser mes erreurs ]      → §3.D
 [ Rejouer ]     [ Partager ]
```

**GBIF.** Chaque ligne d'erreur affiche la **photo de la bonne espèce**
(`media[0]` du `correctTaxonId`) + nom FR/scientifique → apprentissage par
correction immédiate.

### 3.C Recherche unifiée

Couverte en §2.2 (finir l'onglet vide + résoudre la redondance Explore).

### 3.D Réviser mes plantes ratées — bonus léger (nouveau)

**Pourquoi.** Les `errors[]` de l'historique sont déjà stockées ; les agréger
donne une session de révision ciblée « faible coût, forte valeur pédago ».

**Wireframe (proposé).**
```
[‹]     Réviser mes erreurs
   7 espèces souvent ratées
   [photo] Coquelicot · Papaver rhoeas · raté 4×  ›
   [photo] Pissenlit  · Taraxacum off. · raté 2×  ›
 [ Lancer une session de révision ]
```

**GBIF.** Photos des espèces via `observation`. Réutilise entièrement la
boucle de jeu §2.7, alimentée par les erreurs plutôt qu'un quiz.

---

## 4. Synthèse priorisée

### Quick wins (faible coût, fort impact)
1. **Photos GBIF réelles** partout (Espèces, cartes, carousels) + composant
   **`PhotoAttribution`** (§1.4) — condition sine qua non de crédibilité.
2. **Visibilité FRIEND** dans Créer un quiz (§2.8) — écart domaine/UI.
3. **États de feedback** dans Playing Quiz (§2.7) — la boucle de jeu est
   incomplète sans.
4. **Badge lisible** + libellés espèces sur l'onglet Espèces (§2.3).
5. **Onglet Amis** dans Classement (§2.1) — l'API existe déjà.

### Écrans à finir (déjà maquettés/vides)
6. **Recherche unifiée** (§2.2) — construire l'onglet vide + trancher la
   redondance.
7. **Niveau Espèce** de l'onglet Espèces (§2.3) — liste vide à construire.

### Gros chantiers (nouvelles pages, forte valeur)
8. **Détail Espèce** (§3.A) — la page GBIF phare, débloque le « dex ».
9. **Résultat de quiz** (§3.B) — ferme la boucle de jeu, POST du résultat.
10. **Réviser mes erreurs** (§3.D) — bonus pédago à faible coût.

### Décisions à trancher avec le porteur
- Recherche : onglet dédié **vs** recherche d'Explore (recommandé : unifier).
- Validation d'une réponse : « double clique » **vs** tap + Valider.
- Signification exacte des badges numériques de l'onglet Espèces.
- Formule de scoring (impacte Classement, Résultat, Progression).
