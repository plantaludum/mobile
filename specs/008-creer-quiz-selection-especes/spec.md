# Feature Specification: 008-creer-quiz-selection-especes — Sélectionner les espèces du quiz : recherche-sélection, Specie Card, résumé et suppression (mobile)

**Feature Branch**: `feat/008-creer-quiz-selection-especes` (à créer en phase implement — **aucune branche créée** à ce stade)

**Produit (ID stable)**: `008-creer-quiz-selection-especes` (**décidé, Q1** — remplace `008-selection-especes` ; suite de l'épic « Créer un Quiz » dont `007-creer-quiz` fut la première tranche ; identifiant commun aux deux dépôts, motif D1 de 007 ; la numérotation suit la séquence `specs/` mobile : 001..007 → 008) — Linear **PLANT-35** « Sélectionner les espèces du quiz » + sous-tâche **PLANT-63** « Specie Card » ; miroir `api/specs/008-creer-quiz-selection-especes/spec.md`. **Reprise directe de 007-creer-quiz** (PLANT-61/62/33/30 livrés) : ce lot ouvre le placeholder « Ajouter une espèce » et rend la publication essayable de bout en bout.

**Created**: 2026-12-11 | **Updated**: 2026-12-12

**Status**: **Approved** (2026-12-12) — décisions Q1..Q8 de l'utilisateur intégrées (§ Décisions clarify). **Dépendance contractuelle** : la recherche d'espèces (avec `excludeTaxonIds`) n'existe ni au code API ni au SDK 0.6.0 — le miroir api la crée (`GET /api/v1/taxons/search`) avec le plafond `MAX_SPECIES = 10` ; SDK **0.7.0** consommé via `includeBuild`, **sans publication de release** (app non déployée).

**Input**: Linear PLANT-35 — « En tant que créateur de quiz, je veux rechercher des espèces et les ajouter à mon quiz, afin de constituer un quiz avec les espèces qui m'intéressent. » Critères : (1) un champ de recherche trouve des espèces par nom ; (2) les résultats s'affichent sous forme de cartes avec 3 photos ; (3) l'utilisateur peut sélectionner ou désélectionner une plante ; (4) les plantes sélectionnées sont résumées dans le formulaire de création ; (5) l'utilisateur peut supprimer une espèce du quiz depuis la page de création. PLANT-63 — la Specie Card réutilisable affichée par les résultats (maquette node `109-4462`).

## Contexte

Trois spécificités :

1. **Le branchement existe déjà, livré par 007** : `CreateQuizState.taxonIds` et `CreateQuizAction.OnSpeciesChanged(taxonIds)` sont **gérés** par le `CreateQuizViewModel` (copie dans l'état, `canSubmit` recalculé) — mais **rien dans l'app n'émet cette action** ; `OnAddSpeciesClick` émet le snackbar placeholder « bientôt disponible ». La sélection (liste de `taxonId`), le seuil `MIN_SPECIES = 4` (compte à droite du titre, aide, bouton « Créer le quiz » désactivé) sont en place. Ce lot crée l'écran qui alimente la sélection et transforme le résumé « compte seul » en liste gérable.
2. **Le contrat de recherche d'espèces n'existe pas** : le SDK 0.6.0 consommé n'expose aucune recherche de taxons (`TaxaApi` = `getTaxon(id)` + `registerTaxon` admin) ; vérifié aussi côté api (contrôleur, ports, OpenAPI publié). La présente spec **propose** le nouveau contrat `GET /api/v1/taxons/search` (miroir api, FR-001..FR-003) ; jusqu'à sa publication, développement via `includeBuild("../api/sdk")` (constitution § Dépendances), validation finale sur la version publiée.
3. **PLANT-59 est livré** : les couches de récupération/stockage des informations des cartes d'espèce existent (cache `TaxonMetadata` Room TTL 30 j/LRU + `TaxonMetadataResolver` pour les cartes de quiz ; `GET /quizzes/{id}/detail` sert ≤ 3 observations par espèce, choisies par l'API). La **Specie Card de sélection (PLANT-63) reste à construire** : nouveau composant (noms + ≤ 3 photos + état sélectionné), qui hérite des patterns existants (attribution obligatoire, hauteur d'image fixe, placeholders).

## Maquette (Figma VTyosuTSS8I19CmvY2nKM5 « Plantaludum-v3 », guide pas interface finale — lue le 2026-12-11)

- **Écran « Search and select a specie » (`469:6166`, 412×892)** — écran plein, fond `surface` : barre d'état ; **app bar Small/Flat** titre « Ajouter une espèces » *(sic — faute de la maquette, cf. Écarts)*, icône leading `ChevronLeft` (prototype : `NAVIGATE_TO 469:6116`, retour au formulaire de création) ; **champ de recherche** : `OutlinedTextField` (label « Nom scientifique ou vernaculaire ») + texte centré sous le champ « Sélectionner l'espèce que vous souhaitez ajouter » (14, `onSurfaceVariant`) ; **« Plant selection list »** (marges 16, gap 16) de **4 Specie Cards** (380 de large, ~281-289 de haut) — la 2ᵉ rend l'état **sélectionné** ; en bas, **« Add action »** sur dégradé `surface` : bouton plein « **Ajouter** » + bouton outline « **Annuler** » (185×48) — le prototype ne définit **aucune destination** pour ces deux boutons (états hover/press seuls) ; barre de navigation système. La liste défile sous la barre d'action.
- **Composant « Specie Card » (`109:4462`, jeu à 5 variantes, 412×281 chacune)** — carte `surface`, padding top 12, colonne gap 12 : **Header « Plant Info »** : nom vernaculaire (« Petit coquelicot », 12, couleur `primary` #4c662b) puis nom scientifique en italique (« Papaver dubium. L », `onSurface`) ; **radio M3** en trailing du header (variantes `Selection=True`) ; **« Image Gallery »** : rangée gap 6 de **3 conteneurs d'images** (hauteur 223, coins 12, recadrage Crop), **chacun portant un badge « Attribution »** en bas-gauche (fond #2f312acc, texte 10 `inverseOnSurface` : « Adrian Matala · CC BY-NC », « Mina Okafor · CC BY-SA », « Jonas Bell · CC0 »). **États** : *Selected=True* → bordure `primary` + halo `primary` 16 % + radio cochée ; *Selected=False* → bordure `outlineVariant` + radio décochée (nom vernaculaire alors `onPrimaryContainer`) ; des variantes `Rounded=False` (angles droits) et `Selection=False` (ni radio ni bordure) existent pour d'autres usages. Props du composant : `commonName`, `scientificName`, `selection`, `rounded`, `selected`.
- **Section « Gestion des espèces » (`52:4099`, 380×372)** — le contenu attendu de la section « Espèces » du formulaire : **en-tête** « Espèces » (`titleSmall`, `primary`) à gauche + **compte « 5 espèces »** (12, `onSurfaceVariant`) à droite, en pilule (rayon 100, padding 16/12) ; dessous **« Species selected list »** (rayon 16, gap 2) : **5 `ListItem` M3** (64 de haut, middle-aligned) — headline = nom vernaculaire (« Petit coquelicot »), supporting text = nom scientifique (« Papaver dubium. L », « Alcea rosea »), **icône en trailing** (`101:3080` — suppression), pas de leading element. C'est le support des critères 4 (résumé) et 5 (suppression depuis la création).

Interactions du prototype (lues) : seul l'icône retour de l'app bar est câblé (→ `469:6116`) ; « Ajouter »/« Annuler » et les radios n'ont **que des états**, pas de destination — le retour au formulaire est tranché en décision technique 5.

## État des lieux (lecture seule, `mobile` `main@474f535` == origin, 2026-12-11)

Arbre propre — aucun fichier non commité.

- **Branchement 007 livré** (`features/quiz-create`) : `CreateQuizState` (`name`, `visibility`, `taxonIds: List<Long>`, `isSubmitting`, `error` ; `hasEnoughSpecies`, `canSubmit`) ; `CreateQuizViewModel` applique déjà `OnSpeciesChanged` (`copy(taxonIds = …)`) — c'est **le seul émetteur possible de la sélection** ; `OnAddSpeciesClick` → `CreateQuizEvent.ShowComingSoon` (snackbar `detail_coming_soon`) ; `CreateQuizScreen` rend `SpeciesSection(count)` : `SectionTitle` + pluriel `detail_species_count` en trailing, aide `create_species_min_hint` si < 4, `TextButton` « Ajouter une espèce » (`create_species_add`) ; **aucune liste d'espèces n'est rendue** — le résumé est le compte seul (l'écart assumé de 007, à combler ici).
- **Aucun corpus d'espèces local** : pas de liste locale ; le cache `TaxonMetadata` (Room, TTL 30 j, LRU — livré avec EXP-01/PLANT-59) n'est rempli que par les pages feed/search (`QuizSpeciesDtoOut.taxon` + `preview` → `TaxonMetadataResolver`) ; il ne peut pas servir de corpus de recherche.
- **SDK 0.6.0 consommé** (`gradle/libs.versions.toml` l. 20) : lecture taxon = `TaxaApi.getTaxon(id)` seul ; `ObservationsApi.getTaxonImages(taxonId, limit)` **publié mais jamais appelé** ; `QuizzesApi.createQuiz` (007) inchangé et déjà branché (`DefaultQuizCreateRepository`). **Aucune recherche de taxons** — le contrat est à créer (miroir api).
- **Cartes existantes à réinvestir** : `QuizSpeciesCard` (feed : noms + 1 photo + attribution, hauteur image fixe 223, `vernacularLineText` partagé) ; `SpeciesDetailCard`/`ObservationImageCard` (détail : ≤ 3 photos + attribution + panneau d'info, placeholders PENDING, « image indisponible ») ; `ImageAttribution` (obligatoire — constitution § Attribution) ; `SectionTitle` (`core/ui/components`, livré par 007). La Specie Card de sélection est **nouvelle** (PLANT-63) mais réutilise ces briques.
- **Précédent de recherche (EXP-02A)** : `SearchViewModel` — debounce (`SearchState.DEBOUNCE_MILLIS`), seuil `MIN_TERM_LENGTH` (2), **token d'obsolescence** (réponse tardive ignorée), pagination load-more, erreurs par statut HTTP, aucun filtrage local. L'écran de sélection reprend ce motif côté espèces.
- **Navigation** : `AppShell` nestedNav ; `CreateQuizRoute` poussé (bottom bar visible, Explorer sélectionné — motif `FavoritesRoute`/`CreateQuizRoute`) ; `onCreated` retire le formulaire de la pile. La route de sélection suit le même motif (poussée depuis le composable `CreateQuizRoute`, retour = formulaire préservé).
- **Session** : l'écran de sélection n'est atteignable que depuis le formulaire (utilisateur connecté) ; le client HTTP attache le Bearer automatiquement ; l'endpoint de recherche est authentifié (miroir api FR-001 — aucune écriture, aucune donnée personnelle).
- **i18n** : `composeResources` ×3 (`values` = EN par défaut, `values-en`, `values-fr`), 96 chaînes synchronisées ; les nouvelles clés suivent le préfixe du lot ( proposition `select_` / réutilisation `create_`, `detail_species_count`).
- **Gates** (constitution) : `./gradlew :shared:testAndroidHostTest`, `:shared:iosSimulatorArm64Test` si commun/iOS touché, `:androidApp:assembleDebug` avant merge.

## Décisions techniques (propositions — dépendent de Q1..Q8)

1. **Feature dédiée `features/species-select`** (data/domain/presentation, motif `quiz-create`) + **route poussée** `@Serializable data class SpeciesSelectRoute(val excludedTaxonIds: List<Long>, val remainingSlots: Int)` ; écran **plein écran** (maquette `469:6166`), bottom bar visible, Explorer sélectionné ; poussé par `CreateQuizScreenRoot` sur `OnAddSpeciesClick` (le snackbar `ShowComingSoon` disparaît de ce chemin).
2. **Écran d'ajout pur (Q8)** : la sélection locale démarre **toujours vide** ; les espèces déjà au brouillon **ne sont ni affichées ni pré-cochées** — elles sont **exclues des résultats par le serveur** (`excludeTaxonIds` = les ids du brouillon). Le toggle est immédiat ; « Ajouter » **ajoute** (concatène à la suite du brouillon, ordre de sélection) via `OnSpeciesChanged(brouillon + sélection)` puis revient ; « Annuler » et retour système reviennent **sans** émettre. Doubler une espèce est **impossible par construction**.
3. **Recherche** : `OutlinedTextField` « Nom scientifique ou vernaculaire », reprise du motif EXP-02A : debounce ~300 ms, seuil 2 caractères significatifs, annulation de la requête en vol + token d'obsolescence, résultats en **liste verticale de Specie Cards**, pagination **load-more par pages de 5** (Q5 : « Pour l'instant, pagination par 5 résultats » — constante `PAGE_SIZE = 5`, `size=5` envoyé au serveur). Aucun filtrage local.
4. **Specie Card (PLANT-63)** : composant réutilisable `SpecieCard` (dossier presentation/components de la feature, ou `core/ui` si la review préfère un composant partagé — Q1 du lot PLANT-63 : **incluse dans ce lot**) : header noms (vernaculaire `primary` + scientifique italique `onSurface`, repli `displayName` du feed) ; **galerie ≤ 3 photos** hauteur 223, coins 12, `ContentScale.Crop`, **badge d'attribution sur chaque photo** (`ImageAttribution`) ; états : sélectionné = bordure `primary` + indicateur coché, **désactivé** (non sélectionnable) quand le plafond serait dépassé, neutre = bordure `outlineVariant` ; **sémantique case à cocher multi-sélection**, carte entière tapable (`Role.Checkbox`) — écart maquette (radio) assumé, cf. Écarts ; photos manquantes → `feed_image_unavailable`, chargement → placeholders (motif `PendingImages` du détail).
5. **Barre d'action** (motif 007 `ActionBar`, toujours visible au bas, remonte avec le clavier) : « Ajouter » (bouton plein, **désactivé à 0 sélection**) confirme et retourne ; « Annuler » (outline) abandonne et retourne ; retour système ≡ Annuler ; **aucun dialogue de confirmation**. Le bouton « Ajouter » porte le compte de la sélection (« Ajouter (3) » — retour visuel léger absent de la maquette, validé comme écart).
6. **Résumé du formulaire** (critère 4) : `SpeciesSection` devient la « Gestion des espèces » (`52:4099`) : compte conservé à droite du titre, aide « 4 espèces minimum » tant que < 4 (007), puis **liste ordonnée** (ordre de sélection) de `ListItem` : headline = nom vernaculaire (repli scientifique), supporting = nom scientifique, **trailing = icône de suppression** ; le bouton « Ajouter une espèce » reste sous la liste, **désactivé avec message dédié à 10 espèces (Q6=B)**.
7. **Suppression** (critère 5) : l'icône trailing retire l'espèce de `taxonIds` (via `OnSpeciesChanged` local au ViewModel) ; compte, `hasEnoughSpecies`, `canSubmit` recalculés immédiatement ; pas de dialogue (l'espèce redevient trouvable par l'écran d'ajout, puisqu'elle n'est plus exclue).

6bis. **Plafond de 10 (Q6=B)** : `MAX_SPECIES = 10` côté mobile (constante miroir de `MIN_SPECIES`) ; l'entrée « Ajouter une espèce » est **bloquée** quand le brouillon en compte 10 (bouton désactivé + message i18n) ; dans l'écran d'ajout, `remainingSlots = 10 − brouillon` borne la sélection : au-delà, les cartes non sélectionnées sont désactivées et un message dédié s'affiche. Le serveur (400) reste le garde-fou.
8. **Erreurs/états** : réseau/timeout → message + « Réessayer » (motif search) ; le champ sous le seuil → pas d'appel, liste vide ; recherche sans résultat → état vide dédié ; les sélections faites dans l'écran survivent à une erreur de recherche (elles sont locales à l'écran).
9. **Cache inchangé** : ni lecture ni écriture Room par cet écran, pas de nouvelle table (constitution § Cache inchangée par ce lot) ; noms et photos viennent du contrat de recherche (Q3).
10. **i18n** : nouvelles chaînes dans **les trois dossiers** — liste indicative : titre de l'écran, message de plafond atteint (entrée bloquée et écran d'ajout), label du champ, instruction sous le champ, « Ajouter »/« Annuler » de la barre, état vide, suppression (libellé lecteur d'écran), états des cartes. La faute « Ajouter une espèces » de la maquette n'est pas reproduite (« Ajouter une espèce », déjà corrigée par 007 pour le bouton).
11. **SDK** : la recherche passe par la nouvelle opération SDK (`TaxaApi.searchTaxons` — miroir api FR-005) ; `plantaludum-apiSdk` passe à **0.7.0**, consommé par `includeBuild("../api/sdk")` — **jamais de release GitHub** (app non déployée, dérogation assumée à « validation finale sur la version publiée », déjà prise pour 0.6.0). Aucun appel HTTP ad hoc (constitution).

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Rechercher des espèces (Priority: P1 — PLANT-35, critères 1-2)

**Independent Test** : formulaire → « Ajouter une espèce » → écran de sélection ; taper « coquelicot » puis « Papaver » → des cartes résultats avec ≤ 3 photos ; sous 2 caractères, aucun appel ; terme sans résultat → état vide.

**Acceptance Scenarios**:

1. **Given** le formulaire (connecté), **When** « Ajouter une espèce », **Then** l'écran de sélection s'ouvre : champ vide, aucune carte, instruction visible ; retour système → formulaire inchangé.
2. **Given** ≥ 2 caractères significatifs saisis, **Then** une requête part après la pause de frappe ; pendant la recherche : indicateur de chargement ; la liste existante reste visible jusqu'à la réponse.
3. **Given** une recherche par nom vernaculaire (« coquelicot ») ou scientifique (« Papaver »), **Then** les taxons correspondants apparaissent (matching insensible casse/accents — miroir api FR-002).
4. **Given** une nouvelle frappe pendant une requête en vol, **Then** l'ancienne réponse est ignorée (token) et la nouvelle requête part.
5. **Given** un terme sans correspondant, **Then** état vide (« aucune espèce trouvée »), pas d'erreur affichée.
6. **Given** un échec réseau, **Then** message + « Réessayer » ; les sélections faites avant l'échec restent.

### User Story 2 — Sélectionner / désélectionner (Priority: P1 — PLANT-35, critère 3 + PLANT-63)

**Independent Test** : tap sur une carte → état sélectionné (bordure `primary` + coche) ; re-tap → neutre ; plusieurs espèces simultanément ; réouverture → écran **vierge** (aucune coche), les espèces du brouillon n'apparaissent plus dans les résultats.

**Acceptance Scenarios**:

1. **Given** une carte neutre, **When** tap n'importe où sur la carte, **Then** bordure `primary` + coche, le compte local augmente ; le lecteur d'écran annonce le nouvel état.
2. **Given** une carte sélectionnée, **When** re-tap, **Then** retour à l'état neutre, le compte diminue.
3. **Given** un brouillon contenant des espèces, **When** l'écran s'ouvre et que l'utilisateur cherche, **Then** aucune carte n'est pré-cochée et **les taxons du brouillon n'apparaissent pas dans les résultats** (exclus par le serveur, `totalElements` en tient compte) ; une espèce retirée du formulaire réapparaît dans les résultats à la prochaine ouverture.
4. **Given** brouillon + sélection = 10, **Then** les cartes non sélectionnées sont désactivées et un message de plafond s'affiche (Q6=B).

### User Story 3 — Valider et revenir au formulaire (Priority: P1 — PLANT-35, critère 4)

**Independent Test** : cocher 5 espèces → « Ajouter » → formulaire : 5 lignes + compte « 5 espèces » ; rouvrir, en cocher 2 → 7 ; « Créer le quiz » actif si un nom est saisi.

**Acceptance Scenarios**:

1. **Given** des toggles en cours, **When** « Ajouter », **Then** retour au formulaire : les espèces sélectionnées sont **ajoutées à la suite** du brouillon (`OnSpeciesChanged`) : liste, compte, `canSubmit` recalculés ; l'ordre = ordre de sélection.
2. **Given** des toggles en cours, **When** « Annuler » ou retour système, **Then** formulaire **sans changement** de la sélection.
3. **Given** le brouillon final compte < 4 espèces, **Then** aide « 4 espèces minimum » visible, bouton « Créer le quiz » désactivé (007 FR-005 inchangé).

### User Story 4 — Supprimer depuis la création (Priority: P1 — PLANT-35, critère 5)

**Independent Test** : formulaire à 5 espèces → icône de suppression d'une ligne → 4 lignes, compte 4, bouton actif ; en passer sous 4 → aide + bouton désactivé.

**Acceptance Scenarios**:

1. **Given** une ligne du résumé, **When** icône trailing, **Then** l'espèce disparaît de la liste et du compte, sans dialogue ; l'espèce redevient trouvable dans l'écran d'ajout.
2. **Given** le compte passe sous 4, **Then** l'aide réapparaît, `canSubmit` devient faux.

### User Story 5 — Publier de bout en bout (Priority: P1 — reprise 007 PLANT-30, validation sur appareil)

**Independent Test** (désormais possible sur appareil, impossible dans 007) : nom + visibilité + ≥ 4 espèces → « Créer le quiz » → détail du quiz créé, espèces sélectionnées visibles avec leurs photos.

**Acceptance Scenarios**:

1. **Given** un formulaire valide (4..10 espèces), **When** « Créer le quiz », **Then** `POST /quizzes` via SDK (`species` = les `taxonId` sélectionnés, `observationIds` vides par défaut — Q7), une seule requête en vol, navigation vers `QuizDetailRoute` (007 FR-007/FR-008 inchangés).
2. **Given** `400`/`401`/`403`/réseau pendant la soumission, **Then** messages 007 inchangés, aucune navigation.

## Requirements fonctionnels

- **FR-001** *(PLANT-35.1)* : le bouton « Ajouter une espèce » du formulaire DOIT pousser l'écran de sélection (plein écran, bottom bar visible, Explorer sélectionné) en passant les ids du brouillon (à exclure) et le nombre de places restantes ; le snackbar placeholder disparaît de ce chemin ; retour système = abandon sans changement.
- **FR-002** *(PLANT-35.1)* : l'écran DOIT exposer un champ de recherche « Nom scientifique ou vernaculaire » ; une requête part après une pause de frappe (debounce) dès 2 caractères significatifs ; toute frappe annule/remplace la requête en vol et rend obsolète sa réponse ; sous le seuil : aucun appel, aucune carte ; aucun filtrage local.
- **FR-003** *(PLANT-35.2)* : chaque résultat DOIT s'afficher en **Specie Card** : nom vernaculaire (repli nom scientifique, règle `displayName`) + nom scientifique italique, **jusqu'à 3 photos** recadrées avec **attribution obligatoire sur chaque photo** ; photos manquantes → placeholder « image indisponible » ; chargement → placeholders ; les espèces déjà au brouillon n'apparaissent **pas** (exclusion serveur, Q8).
- **FR-004** *(PLANT-63)* : la Specie Card DOIT être un composant **réutilisable** : multi-sélection (sémantique case à cocher, carte entière tapable), état annoncé au lecteur d'écran, état sélectionné lisible sans la couleur seule (bordure + coche), noms et attribution servis par contrat — aucun nom d'espèce codé en dur (constitution § i18n).
- **FR-005** *(PLANT-35.3)* : le toggle DOIT être immédiat (aucun mode édition, aucune confirmation) ; « Ajouter » **ajoute** la sélection au brouillon (`OnSpeciesChanged`) et revient ; « Annuler »/retour système revient sans modification ; aucune des trois actions ne demande de dialogue.
- **FR-013** *(Q6=B)* : le brouillon NE DOIT JAMAIS dépasser **10** espèces : l'entrée « Ajouter une espèce » est désactivée à 10 avec message dédié ; l'écran d'ajout borne la sélection à `10 − brouillon` ; i18n ×3.
- **FR-014** *(Q8)* : l'écran d'ajout NE DOIT PAS afficher, pré-cocher ni gérer les espèces déjà sélectionnées ; il exclut leurs ids via le paramètre `excludeTaxonIds` du contrat ; la gestion (résumé, suppression) reste au formulaire.
- **FR-015** *(Q5)* : pagination load-more, **taille de page 5** (constante), motif EXP-02A ; erreur de page suivante non destructive.
- **FR-006** *(PLANT-35.4)* : le formulaire DOIT résumer la sélection : compte à droite du titre (existant), aide « 4 espèces minimum » tant que < 4 (007), **liste ordonnée** (ordre de sélection) : headline = nom vernaculaire (repli scientifique), supporting = nom scientifique, trailing = suppression (FR-007) ; le bouton « Ajouter une espèce » reste sous la liste (désactivé à 10, FR-013).
- **FR-007** *(PLANT-35.5)* : chaque ligne du résumé DOIT permettre la suppression sans dialogue ; compte, `hasEnoughSpecies` et `canSubmit` recalculés immédiatement.
- **FR-008** *(reprise 007)* : la publication de bout en bout DOIT rester conforme à 007 (mobile FR-005/FR-007/FR-008) : bouton actif seulement si nom non blanc et ≥ 4 espèces ; une seule requête en vol ; succès → détail du quiz créé ; l'ordre des espèces du payload est l'ordre de sélection (contrat : ordre préservé, 007 api US1.1).
- **FR-009** : états d'écran obligatoires (constitution) : champ vide (invitation, instruction), chargement, vide après recherche, erreur réseau + nouvel essai, erreur serveur, retour système ; les sélections faites survivent aux erreurs de recherche (état local).
- **FR-010** : i18n complète dans **les trois dossiers** (`values`, `values-en`, `values-fr`) ; libellés lecteur d'écran pour le champ, les cartes (avec état), « Ajouter »/« Annuler », la suppression ; la faute « Ajouter une espèces » de la maquette n'est pas reproduite.
- **FR-011** : la feature NE DOIT PAS lire ni écrire le cache Room ni créer une table ; noms et photos viennent du contrat de recherche ; aucune promesse offline.
- **FR-012** *(SDK)* : la recherche DOIT passer par l'opération SDK dédiée (`TaxaApi.searchTaxons`, aucune route HTTP ad hoc — constitution) ; `plantaludum-apiSdk` passe à **0.7.0** (SDK régénéré, consommé par `includeBuild`, **aucune release GitHub**) — (Q2=A décidé).

## Hors périmètre

Épinglage d'observations (`observationIds` — Q7=A : vides à la création, médias choisis par le serveur au jeu ; à rouvrir en lot dédié) ; gestion/pré-cochage des espèces déjà sélectionnées dans l'écran d'ajout (Q8) ; pagination au-delà de 5 par page (« pour l'instant ») ; recherche live GBIF côté client et auto-enregistrement de taxons (Q2) ; recherche par classification/famille, filtres, tri des résultats ; écran « Mes quiz » (épic Profil, D5 007) ; édition/suppression d'un quiz créé ; segment « Identification » du FAB menu (D4 007) ; UI iPad/paysage ; offline-first ; toute écriture serveur au-delà du POST 007 (contrat inchangé).

## Écarts maquette proposés (à valider en review)

0. **Écran d'ajout pur (Q8)** : la maquette `469:6166` montre une carte « sélectionnée » ; dans l'implémentation, aucune carte du brouillon n'est affichée, l'état sélectionné ne reflète que l'ajout en cours.
1. **Radio → case à cocher** : la maquette utilise des radios (contrôle M3 mono-sélection) alors qu'un quiz exige ≥ 4 espèces — sémantique case à cocher, visuel conservé (bordure + coche).
2. **Compte sur « Ajouter »** (« Ajouter (3) ») : retour visuel absent de la maquette ; conservé.
3. **« Ajouter une espèces »** (app bar de la maquette) : corrigé en « Ajouter une espèce » (007 a déjà corrigé la même faute sur le bouton du formulaire).
4. **Instruction sous le champ** conservée (supporting text ou texte statique — choix de plan).
5. **« Cartes avec 3 photos »** se lit **jusqu'à 3 photos** : les cartes sans média en cache affichent le placeholder (réalité des données — miroir api FR-003) ; la maquette montre toujours 3 images pleines.
6. **Résultats de recherche** : la maquette répète la même carte 4 fois ; les vrais résultats diffèrent (noms, photos, état).
7. **Section « Gestion des espèces »** : compte « 5 espèces » sans minimum dans la maquette — l'aide « 4 espèces minimum » (007) reste tant que < 4.

## Décisions clarify (utilisateur, 2026-12-12 — toutes résolues)

- **Q1 — Identifiant produit** : **`008-creer-quiz-selection-especes`** (remplace `008-selection-especes`).
- **Q2 — Source** : **A** — recherche dans les **taxons enregistrés en base** ; catalogue enregistré uniquement, **pas de GBIF live** côté mobile ni serveur.
- **Q3 — Photos** : **A** — **incluses dans la réponse** de recherche (≤ 3, servies du cache, aucun GBIF in-request) ; la dépendance `taxon → observation-api` est justifiée côté api (miroir FR-006).
- **Q4 — UX** : **A** — **écran plein écran** poussé (motif 007).
- **Q5 — Pagination** : **A** — load-more, **page de 5**. Note utilisateur : « Pour l'instant, pagination par 5 résultats. »
- **Q6 — Plafond** : **B** — **10 espèces** par quiz. Côté api : `MAX_SPECIES = 10`, 400 (évolution du contrat 007). Côté mobile : ajout bloqué au-delà de 10 avec message i18n dédié ; l'entrée « Ajouter une espèce » est bloquée quand le brouillon a 10 espèces.
- **Q7 — Épinglage** : **A** — **exclu** ; `observationIds` vides à la création, médias choisis par le serveur au jeu.
- **Q8 — Réouverture** : **B** + note, mot pour mot : « Les espèces déjà sélectionnées ne sont pas affiché sur l'écran de sélection. L'écran de sélection (d'ajout) d'espèce est conçus pour ajouter une espèce au quiz, pas pour gérer les espèces. C'est l'écran de création de quiz qui est fait pour gérer les espèces sélectionnées. » → écran d'**ajout pur** : sélection vierge, pas de pré-coche, **résultats excluant les taxons du brouillon** (mécanisme : exclusion serveur `excludeTaxonIds`, voir miroir api FR-001 et `plan.md`), doublon impossible par construction ; le formulaire garde résumé et suppression.

## Flow-back prévu

- `specs/007-creer-quiz/` (mobile + api) : note croisée — le placeholder « Ajouter une espèce » (mobile FR-006) est résolu ; le point ouvert « validation sur appareil du parcours de publication » (007 mobile, Flow-back) est levé par l'US5 ; `CreateQuizEvent.ShowComingSoon` n'est plus émis depuis ce chemin.
- `specs/007-creer-quiz/` (api) point ouvert n°3 (observationIds non vérifiés) : confirmé inchangé (Q7=A) ; le plafond `MAX_SPECIES = 10` y est noté comme évolution du contrat.
- Épic Profil : inchangé (aucun effet).
- i18n : réutilisation du pluriel `detail_species_count` pour le compte du résumé (motif 007), nouvelles clés préfixées par l'écran.

## Améliorations proposées aux descriptions Linear (signalées, non appliquées)

1. **PLANT-35** : préciser que la recherche porte sur le **catalogue enregistré** (Q2=A) et reformuler « cartes avec 3 photos » en « jusqu'à 3 photos » ; ajouter le node de la Specie Card (déjà lié par PLANT-63).
2. **PLANT-63** : la description n'est qu'un lien ; proposer : « Carte d'espèce réutilisable des résultats de recherche (node `109:4462`) : nom vernaculaire + nom scientifique italique, jusqu'à 3 photos avec attribution obligatoire, état sélectionné (bordure `primary` + coche) togglable par tap ; 5 variantes au fichier, seules `Selection=True, Rounded=True` sont utilisées par 008. »

## Addendum — revue d'implémentation (utilisateur, 2026-12-12) — statut Approved maintenu

1. **Un seul média preview par taxon** : l'API sert `previewMedia` (un média ou `null`) au lieu de ≤ 3 médias. La Specie Card affiche **une seule photo** pleine largeur, avec son crédit posé dessus, ou « Image indisponible » sans photo. Écart maquette assumé (la maquette `109:4462` montre 3 photos). FR-003 se lit « une photo avec attribution ».
2. **Modal de confirmation avant suppression** : dans le formulaire, l'icône corbeille d'une ligne ouvre une modal (titre, nom de l'espèce, « Supprimer » destructif, « Annuler »). « Annuler » laisse le brouillon inchangé ; « Supprimer » retire l'espèce. FR-005 (« aucune des trois actions ne demande de dialogue ») et FR-007 (« sans dialogue ») sont révisées sur ce point pour la suppression seulement ; le toggle, « Ajouter » et « Annuler » de l'écran d'ajout restent sans dialogue.

## Révision — flow-back REF-01 (2026-12-13, PLANT-64)

- Les ids de taxon sont des **ids Catalogue of Life** (`String`, ex. `3W7ZK`) partout dans l'app : modèles, cache Room, navigation (`SpeciesSelectRoute.excludedTaxonIds: List<String>`). SDK api **0.8.0**, consommé par `includeBuild`, sans release.
- Room **v5** : `MIGRATION_4_5` recrée `taxon` et `quiz_taxon_cross_ref` en `TEXT`, vide le cache `quiz` et met `favorite_quiz.speciesJson` à `NULL` ; tout se recharge au prochain rafraîchissement.
- La recherche d'espèces ne renvoie plus que des **espèces** (`rank = species`) du référentiel complet.
- Détail côté api : `api/specs/REF-01-referentiel-taxonomique-ingestion/`.

## Révision — flow-back 009 (2026-12-14, PLANT-48 / PLANT-65 / PLANT-69)

- **FR-001** : la navigation bar est **masquée** sur l'écran de sélection.
- **FR-002 / FR-009** : plus d'app bar, de champ outlined ni d'instruction ; la search bar partagée, un indicateur fin et le toggle « Photo » (actif par défaut, mémorisé) les remplacent. Le compteur de places devient le message « Quiz complet » au plafond.
- **FR-003 et addendum du 2026-12-12** : plus de placeholder « Image indisponible » ; sans image chargée, la carte se réduit aux noms et à la case.
- **FR-011 / FR-012** : toujours sans cache Room ; les images manquantes sont redemandées par `ObservationsApi.getTaxaPreviews` (`getTaxonImages` reste inutilisé). SDK **0.9.0** par `includeBuild`, sans release. La préférence « Photo » est le seul état local ajouté (DataStore).
- **FR-014** : inchangée.
- Détail : `specs/009-creer-quiz-recherche-especes/`.
