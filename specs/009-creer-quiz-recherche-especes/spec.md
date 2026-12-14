# Feature Specification: 009-creer-quiz-recherche-especes — Recherche d'espèces : langue de l'appareil, images progressives, nouvel écran (mobile)

**Feature Branch**: `feat/009-creer-quiz-recherche-especes` (à créer en phase implement — **aucune branche créée**)

**Produit (ID stable)**: `009-creer-quiz-recherche-especes` (séquence mobile 001..008 → 009, même numéro côté api) — Linear **PLANT-48**, **PLANT-65**, **PLANT-69** ; miroir `api/specs/009-creer-quiz-recherche-especes/spec.md`.

**Created**: 2026-12-13 | **Updated**: 2026-12-14 | **Status**: **Approved** (décisions utilisateur Q1..Q12 du 2026-12-14 ; tableau complet dans le miroir api, effets mobiles § Questions clarify ; amendée le 2026-12-14 par la checklist : §Maquette, 1 photo) | **Plan**: [plan.md](./plan.md)

**Input**: PLANT-48 — obtenir la langue système par `expect/actual` et recevoir les noms vernaculaires dans cette langue. PLANT-65 — noms affichés pendant que les images arrivent ; pas de placeholder ; scroll remis à zéro quand la recherche change. PLANT-69 — en-tête réduit à la search bar (Figma `469:6340`), toggle d'affichage des previews, pas de navigation bar sur la création de quiz et la sélection d'espèce.

## Contexte

008 a livré la sélection d'espèces (`features/species-select`). Ce lot la modifie sans changer le flux d'ajout (sélection, « Ajouter »/« Annuler », plafond de 10, exclusion serveur du brouillon).

## Maquette (Figma VTyosuTSS8I19CmvY2nKM5, lue le 2026-12-13)

- **En-tête `469:6340`** (412×56, fond `surface`, marges 16) : une seule **Search bar M3** (380×56, rayon 28, `surfaceContainerHigh`), icône loupe en tête, texte « Nom scientifique ou vernaculaire » (`bodyLarge`), aucune icône de fin.
- **Écran `469:6166`** : barre d'état, search bar, puis un **toggle button outline « Photo »** (`999:9567`, icône image, 98×48, aligné à gauche, marges 16/8), puis les cartes, puis la barre « Ajouter » / « Annuler ». **Plus d'app bar** (titre, retour), plus d'instruction sous le champ, pas de navigation bar applicative.
- Cartes : **une seule photo pleine largeur** et une case à cocher (décision 008, Q11 confirmé). La galerie horizontale et le bouton radio dessinés dans la maquette ne sont **pas** implémentés : la galerie est hors périmètre.

## État des lieux (lecture seule, `main@5d8df7e` == origin, 2026-12-13, complété le 2026-12-14)

- `SpeciesSelectScreen` : `TopAppBar` + `OutlinedTextField` + instruction + message de places restantes + barre de progression ; `SpecieCard` affiche toujours une zone photo de 223 dp, avec « Image indisponible » sans média (les placeholders à retirer).
- `SpeciesSelectViewModel` : debounce, 2 caractères, token d'obsolescence, pages de 5 ; l'ancienne liste reste visible pendant la recherche. `rememberLazyListState()` n'est jamais remis à zéro.
- `AppShell` : `AppNavigationBar` toujours rendue ; `contentWindowInsets` limité au bas ; les écrans reçoivent sa hauteur par `contentPadding`. 007/008 avaient demandé une barre visible : PLANT-69 le renverse.
- **Langue** : aucun `Accept-Language` posé par l'app (le moteur Darwin en ajoute un par défaut, limité aux langues de l'app ; OkHttp aucun) ; `core/i18n` a déjà un `expect` (`PlatformLocaleFormatter`). Le SDK passe par `ApiClient : PlantaludumClient` (paramètre `configure`).
- **Cache** : Room v5 ; `TaxonEntity.vernacularName` (TTL 30 j) : `TaxonMetadataResolver` sert une entrée fraîche **sans la réécrire**, même si la réponse réseau porte un autre nom ; le snapshot des favoris (`speciesJson`) est reconstruit à partir de ce résolveur (`likedPage`, `rememberSnapshots`). Un changement de langue resterait donc invisible 30 jours sans correction.
- **Préférences** : aucune bibliothèque de préférences simple (seul `SecureStorage`).
- **PLANT-46** (détail) : 3 relances silencieuses espacées de 3 s tant qu'une espèce est `PENDING`.
- **i18n** : `values`, `values-en`, `values-fr`.
- **Arbre de travail** : `iosApp/Podfile.lock` et `shared/build.gradle.kts` modifiés hors de ce lot (non commités) : à préserver.

## User Scenarios & Testing

### User Story 1 — Les noms dans la langue de mon appareil (P1, PLANT-48)

**Independent Test** : appareil en allemand → noms allemands quand ils existent, sinon anglais, sinon nom scientifique seul ; passer en français, rouvrir l'app → noms français, y compris feed, recherche, détail et favoris après rafraîchissement en ligne. Hors ligne, les noms déjà en cache restent affichés.

### User Story 2 — Noms d'abord, images ensuite (P1, PLANT-65)

1. **Given** des résultats sans image, **Then** les cartes ne montrent que le nom vernaculaire (s'il existe) et le nom scientifique : ni zone réservée, ni texte, ni indicateur.
2. **Given** une image arrivée, **Then** la carte s'agrandit avec la photo et son attribution, sans déplacer la première carte visible ni perdre la sélection.
3. **Given** une nouvelle recherche, la coupure du toggle ou la sortie de l'écran, **Then** les relances en cours sont annulées.
4. **Given** une relance en échec, **Then** les cartes restent telles quelles, sans message d'erreur.
5. **Given** `q=quelicot`, **Then** « Coquelicot » fait partie des résultats (recherche combinée côté API, Q5).

### User Story 3 — Écran épuré (P1, PLANT-69)

1. **Given** l'écran de sélection, **Then** en haut : search bar puis toggle « Photo » ; retour système ou « Annuler » ramène au formulaire.
2. **Given** le toggle coupé, **Then** toutes les cartes sont réduites aux noms et aucune image n'est demandée ; le rallumer relance la première page du terme courant avec images. L'état du toggle survit à la fermeture de l'app.
3. **Given** une liste défilée, **When** un nouveau terme est appliqué et ses résultats arrivent, **Then** la liste revient en haut ; ni le chargement de page suivante, ni l'arrivée d'images, ni la coupure du toggle ne la déplacent.
4. **Given** le formulaire de création ou l'écran de sélection, **Then** aucune navigation bar ; elle revient en quittant ces écrans ; le contenu et la barre d'action respectent la barre système et le clavier.

## Requirements fonctionnels

- **FR-001** *(PLANT-48)* : `core/i18n` DOIT exposer en `expect/actual` `getSystemLanguageTag()` (BCP 47, ex. `fr-FR`) et `getSystemLanguage()` (sous-étiquette de langue, ex. `fr`) : Android `Locale.getDefault()`, iOS `NSLocale.preferredLanguages` (et **pas** `currentLocale`, limitée aux langues de l'app).
- **FR-002** : `ApiClient` DOIT poser `Accept-Language` avec le tag courant, évalué **à chaque requête**, vers l'API Plantaludum seulement (Q1). L'app envoie le tag brut ; la correspondance vers les codes stockés est faite par l'API.
- **FR-003** *(Q4)* : au changement de langue, les noms mis en cache DOIVENT être rafraîchis : une entrée `TaxonEntity` n'est fraîche que si elle a été écrite pour la langue courante (marqueur de langue, migration Room v5 → v6) ; le snapshot des favoris est reconstruit au prochain chargement en ligne. Hors ligne, les noms anciens restent affichés.
- **FR-004** : l'app n'effectue **aucun** repli de langue ; elle affiche `vernacularName` reçu, sinon le seul nom scientifique.
- **FR-005** *(PLANT-65/69)* : une `SpecieCard` sans image DOIT se réduire à ses noms et à sa case ; aucun placeholder pour `PENDING`, `UNAVAILABLE` ou échec de chargement (la zone photo disparaît).
- **FR-006** *(images progressives, Q6)* : après une page, tant que des items sont `PENDING`, le ViewModel DOIT appeler la lecture groupée des previews pour ces seuls ids : au plus 4 relances (1 s, 2 s, 3 s, 3 s), puis abandon (les restants sont traités comme sans image) ; annulation au changement de terme (token existant) et à la coupure du toggle ; une carte déjà servie n'est jamais retirée ni réordonnée.
- **FR-007** *(scroll)* : l'application de la première page d'un nouveau terme DOIT remettre la liste en haut ; pas de reset sur page suivante, relance d'images ou coupure du toggle. La réactivation du toggle relance la première page : elle suit la règle du nouveau terme.
- **FR-008** *(en-tête, Q12)* : remplacer app bar, champ outlined et instruction par la search bar de `469:6340` (composant extrait de `QuizSearchBar`, réutilisé par les deux écrans) ; indicateur de chargement fin sous la barre ; le compteur de places restantes disparaît, le message « quiz complet » s'affiche près de la barre d'action quand le plafond est atteint.
- **FR-009** *(toggle, Q10)* : toggle « Photo » (outline, icône pleine ou mise en évidence quand actif), **actif par défaut**, état mémorisé entre les sessions (DataStore) ; coupé : `includePreview=false`, aucune relance, photos masquées ; rallumé : première page relancée pour le terme courant, sélection conservée.
- **FR-010** *(navigation bar)* : masquée sur `CreateQuizRoute` et `SpeciesSelectRoute` ; les deux écrans DOIVENT alors gérer eux-mêmes les insets système (haut et bas) et le clavier.
- **FR-011** : la recherche et la lecture groupée passent par le SDK généré (consommé par `includeBuild`) ; aucune route HTTP ad hoc.
- **FR-012** : nouvelles chaînes (toggle et son état lecteur d'écran, message « quiz complet ») dans les trois dossiers ; chaînes devenues inutiles retirées.
- **FR-013** : états d'écran conservés (invitation, chargement, vide, erreur + réessayer, erreur de page suivante) ; les sélections survivent aux erreurs, au toggle et aux nouvelles recherches.
- **FR-014** *(tests)* : ViewModel (relances, abandon, annulation, toggle, reset), tag de langue et en-tête, invalidation du cache, préférence mémorisée ; gates de la constitution (`testAndroidHostTest`, `iosSimulatorArm64Test`, `assembleDebug`).

## Hors périmètre

Choix manuel de la langue dans l'app ; traduction de l'interface au-delà de EN/FR ; galerie multi-photos (Q11) ; refonte de la recherche de quiz (EXP-02A) ; autres modifications du formulaire de création ; tri ou filtres ; offline-first ; publication d'une release du SDK API.

## Risques et dépendances

- Dépend du contrat du miroir api (`Accept-Language`, `previewStatus`, lecture groupée, `includePreview`) : SDK 0.9.0 régénéré avant le lot mobile.
- Cartes de hauteur variable : saut de mise en page à l'arrivée des images sous la première carte visible.
- Sans app bar, sur iOS le retour repose sur « Annuler » et le geste de retour : à vérifier sur appareil.
- Interface en anglais mais noms dans la langue de l'appareil (ex. appareil allemand) : mélange assumé.
- Nouvelle dépendance DataStore (KMP) : version à aligner sur Kotlin 2.4 à l'implement.

## Questions clarify (effets mobiles) — **tranchées le 2026-12-14**

| Q | Décision | Effet mobile |
|---|---|---|
| Q1 | `Accept-Language`, tag brut de l'appareil | FR-001, FR-002 |
| Q2/Q3 | repli anglais aussi quand le nom manque ; noms anglais toujours cherchables | FR-004 |
| Q4 | tous les écrans ; invalidation Room (marqueur de langue) + snapshot favoris | FR-003 |
| Q5 | recherche combinée côté API (« quelicot » → « coquelicot ») | US2.5, aucun code mobile |
| Q6 | lecture groupée relancée | FR-006 |
| Q7/Q8 | remplissage serveur de la page servie | aucun code mobile au-delà de FR-006 |
| Q10 | toggle actif par défaut, **mémorisé** (DataStore) ; coupé = rien n'est chargé | FR-009 |
| Q11 | 1 photo | FR-005 |
| Q12 | search bar seule (composant de `QuizSearchBar`), indicateur fin, « quiz complet » près de la barre d'action ; retour par « Annuler » et geste système | FR-008 |

## Flow-back prévu

`specs/008-creer-quiz-selection-especes/` (FR-001 barre visible, FR-002 champ, FR-003 placeholder, FR-011/FR-014), `specs/007-creer-quiz/` (barre visible sur le formulaire), `specs/006-detail-quiz/` et `specs/005-quiz-favoris/` (noms dans la langue de l'appareil, fraîcheur du cache).

## Implémentation et flow-back (2026-12-14)

- **FR-006, précision** : les relances sont annulées quand un terme est réellement recherché ou passe sous le seuil, et à la coupure du toggle, pas à chaque frappe. Une relance en échec n'arrête pas les suivantes ; la borne de 4 reste.
- **FR-012, précision** : « compteur de places » et message de plafond de 008 remplacés par « Quiz complet ».
- **US1..US3** : couvertes par les tests automatisés pour l'état, les données et la préférence. La **validation appareil n'a pas eu lieu** (décision utilisateur du 2026-12-14 ; détail au plan §Implémentation) : rendu, insets, clavier, retour et bout en bout avec l'API restent non prouvés, sur Android comme sur iOS.
- **Flow-back appliqué** : `005`, `006`, `007`, `008` (section « Révision — flow-back 009 »).
