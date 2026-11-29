# Extract — Surface de données disponible pour l'app mobile Plantaludum

Sources analysées :

- **A.** `/Users/admin/Documents/lab/personal/plantaludum/api/sdk` — SDK Kotlin Multiplatform de l'API Plantaludum
  (`specs/api-docs.json`, `README.md`, `src/commonMain/.../{api,model}`)
- **B.** `/Users/admin/Documents/lab/personal/plantaludum/gbif-api-kotlin-sdk` — SDK Kotlin Multiplatform de l'API GBIF
  (`specs/{checklistbank,occurrence,registry,literature,validator,vocabulary}.json`, `README.md`, `scripts/`)

Date d'extraction : 2026-09-20. Version SDK API Plantaludum : `0.1.0`. Version SDK GBIF : `0.1.1`.

---

## 0. Synthèse en une page (pour le PRD)

| Question | Réponse courte |
|---|---|
| Sur quoi l'app s'appuie pour le **contenu pédagogique** ? | Le backend Plantaludum (taxons enregistrés + images ingérées depuis GBIF, déjà filtrées licence). GBIF en direct est un **complément**, pas le socle. |
| Noms vernaculaires (FR) ? | **Absents de l'API Plantaludum.** Disponibles côté GBIF (`/species/{key}/vernacularNames`) mais **sans filtre serveur par langue** et de **couverture inégale** en français. |
| Images fiables et redistribuables ? | Oui via `GET /api/v1/observations/taxa/{id}/images` : le backend renvoie `attributionText`, `licenseType`, `allowsReuse`. **C'est le chemin à privilégier.** |
| Moteur FSRS / révision espacée ? | **Rien côté API aujourd'hui.** Seulement score/temps/erreurs par partie (`quiz-games`) et un best-score agrégé (`quiz-progression`). À spécifier. |
| Extension au-delà des plantes ? | **Oui, sans changement de modèle** : GBIF et le backbone taxonomique couvrent tout le vivant ; aucun champ n'est spécifique aux plantes. |
| Offline ? | Pas d'appui côté API (aucun endpoint de sync/delta, aucun ETag documenté). Tout cache doit être conçu côté client. |

---

# A. SDK API Plantaludum

## A.1 Cadre technique

- **KMP** : cibles `jvm`, `iosArm64`, `iosSimulatorArm64`, `iosX64`. Android consomme la variante **jvm**.
  Déclaration **unique dans `commonMain`** ; les moteurs Ktor (OkHttp / Darwin) sont embarqués par le SDK.
- Point d'entrée unique : `PlantaludumClient(baseUrl, tokenProvider, engine, configure)`.
  `tokenProvider: suspend () -> String?` → plugin Ktor `Auth`/`bearer` installé automatiquement (jeton Keycloak,
  rafraîchi à la volée). `tokenProvider = null` → aucun header `Authorization`.
- Chaque endpoint est une `suspend fun` renvoyant `HttpResponse<T>` ; il faut appeler `.body()`.
- JSON tolérant : `ignoreUnknownKeys = true`, `isLenient = true`.
- Distribution : **GitHub Packages** (`maven.pkg.github.com/plantaludum/api`) → **exige un PAT `read:packages`
  même pour un package public**. En dev, `includeBuild("../api/sdk")` (composite build) évite la publication.
  → **Impact CI / contributeurs externes / F-Droid** : voir §C.3.
- Base URL par défaut : `http://localhost:8080` (le spec committé ne déclare aucun serveur de production).

## A.2 Entités et endpoints, en termes produit

### Utilisateur
| Endpoint | Produit |
|---|---|
| `GET /api/user/info` → `AuthenticatedUser` | Profil du porteur du jeton : `id` (sujet Keycloak), `email`, `emailVerified`, `username`, `givenName`, `familyName`, `roles[]`. |

Pas d'endpoint de mise à jour de profil, pas d'avatar, pas de préférences utilisateur, pas de langue. Toute
personnalisation (avatar, thème, langue d'apprentissage) est aujourd'hui **hors API**.

### Taxons
| Endpoint | Produit |
|---|---|
| `POST /api/v1/taxons` → `RegisterTaxonResponse` | Enregistre un taxon **à partir de ses données GBIF** : `scientificName{full, canonical, authorship}`, `lineage[]` (règne → taxon, chaque rang = `{key, name, rank}`), `gbifReference{usageKey, nubKey, parentKey, acceptedKey}`. L'`id` attribué **est la clé GBIF (usageKey)**. |
| `GET /api/v1/taxons/{id}` → `TaxonDtoOut` | `id`, `scientificName` (canonique), `classification` (kingdom, phylum, `clazz`, order, family, genus), `gbifReference`. |

**Points structurants :**

- L'identité d'un taxon dans Plantaludum **est** son `usageKey` GBIF → jointure directe client ↔ GBIF, pas de mapping.
- Le client mobile est **responsable de la résolution GBIF** : c'est lui (ou un autre client) qui appelle
  `/v2/species/match` puis poste le `TaxonDtoIn`. Il n'y a **pas** de recherche de taxons côté Plantaludum
  (pas d'autocomplete, pas de `GET /taxons?q=`). La recherche d'espèces passe obligatoirement par GBIF.
- `classification` s'arrête au **genre** : pas de sous-espèce, pas de rang libre.
- **Aucun nom vernaculaire, aucune description, aucun statut de conservation** dans le modèle Plantaludum.
- `409` documenté sur `POST /taxons` (taxon déjà enregistré) via `ApplicationError{code, message, metadata}`.

### Observations & images (le cœur média)
| Endpoint | Produit |
|---|---|
| `POST /api/v1/observations/taxa/{taxonId}/ingest?limit=10` → `IngestObservationsDtoOut{taxonId, ingestedCount}` | Déclenche l'ingestion serveur d'observations GBIF pour un taxon. |
| `GET /api/v1/observations/taxa/{taxonId}/images?limit=12` → `List<MediaDtoOut>` | Images d'un taxon, **déjà passées par le filtre licence du backend**. |

`MediaDtoOut` : `url*`, `type*`, `title`, **`attributionText*`**, **`licenseType*`**, **`allowsReuse*`**.

C'est **l'élément le plus important de l'extract** : le backend assume la médiation licence/attribution.
Le client mobile n'a donc qu'à **afficher** `attributionText` et respecter `allowsReuse`, sans réimplémenter
la logique de licence GBIF. → cf. §B.6 pour ce que ça implique côté UI.

Limites : `limit` par défaut 12 (pas de pagination, pas d'offset), pas de filtre par qualité, pas de
dimensions/thumbnail, pas de `blurhash`/placeholder, pas de dimensions d'image (→ layout shift à gérer côté UI).

### Quiz
| Endpoint | Produit |
|---|---|
| `POST /api/v1/quizzes` | Crée un quiz : `name`, `visibility`, `species[]` = liste ordonnée de `{taxonId, observationIds[]}`. `observationIds` vide ⇒ média tiré au hasard côté serveur. |
| `GET /api/v1/quizzes/{id}` | Détail d'un quiz. |
| `GET /api/v1/quizzes/search` | Recherche paginée, riche en filtres (voir ci-dessous). |

`QuizDtoOut` : `id`, `name`, `type` (`USER_REGISTERED` \| `SYSTEM_GENERATED`), `visibility`
(`GLOBAL`/`UNLISTED`/`FRIEND`/`PRIVATE`), `author` (uniquement USER_REGISTERED), `assignedTo` (uniquement
SYSTEM_GENERATED), `species[]`, `createdAt`, `updatedAt`.

`QuizSpeciesDtoOut` : `taxonId`, `observationIds[]`, `preview` (`MediaDtoOut`), `taxon` (`QuizTaxonDtoOut` =
`id`, `scientificName`, `classification`).

Filtres de `searchQuizzes` : `name` (substring insensible à la casse), `visibility`, `type`, `author`,
`taxonId`, `createdAfter`, `createdBefore`, `sort` (`NAME`\|`CREATED_AT`), `direction` (`ASC`\|`DESC`),
`page` (0-based), `size` (max 100), **`includeTaxonPreview`**, **`includeTaxon`**.

> `includeTaxonPreview` est documenté **cache-only, best-effort, sans fetch GBIF** : la vignette peut être
> absente. L'UI doit prévoir un état « pas d'image » sur les cartes de quiz. `includeTaxon` est également
> best-effort (les taxons non enregistrés sont ignorés).

La présence de `SYSTEM_GENERATED` + `assignedTo` est le **point d'ancrage naturel du futur moteur FSRS**
(quiz de révision généré et assigné à un utilisateur) — le modèle l'anticipe, l'API ne l'expose pas encore.

### Parties jouées et progression
| Endpoint | Produit |
|---|---|
| `POST /api/v1/quiz-games` | Enregistre une partie : `quizId`, `status`, `score`, `durationSeconds`, `startedAt`, `finishedAt`, `errors[]`. |
| `GET /api/v1/quiz-games?quizId=` | Historique des parties (liste non paginée). |
| `GET /api/v1/quiz-progression?quizId=` | `bestScore`, `timesPlayed`, `lastPlayedAt` par quiz. |

`UserQuizGameErrorDtoIn/Out` : `correctTaxonId` + `answeredTaxonId` → **la matrice de confusion par espèce est
déjà capturée**. C'est une base exploitable pour un futur algorithme de révision (quelles espèces sont
confondues avec lesquelles).

**Manque pour FSRS** : aucune notion de *card*, *due date*, *stability*, *difficulty*, *review log par item*.
La progression est agrégée **par quiz**, pas **par espèce**. Un moteur FSRS a besoin d'un état par
(utilisateur, taxon) — à créer côté API, ou à tenir localement sur le device (et alors : quid de la synchro
multi-appareils ?). **Décision produit à trancher dans le PRD.**

### Social
| Endpoint | Produit |
|---|---|
| `POST /api/v1/friend-requests`, `POST /{id}/response`, `DELETE /{id}` | Demandes d'ami (envoyer, accepter/refuser, annuler). |
| `GET /api/v1/friends`, `GET /friends/pending`, `DELETE /friends/{id}` | Liste d'amis, demandes en attente, suppression. |
| `GET /api/v1/friends/{userId}/status` → `AreFriendsDtoOut` | Test booléen d'amitié. |
| `GET`/`POST /api/v1/blocks`, `DELETE /blocks/{id}` | Blocage / déblocage d'utilisateurs. |
| `GET`/`POST /api/v1/quiz-likes`, `DELETE /quiz-likes/{quizId}` | Likes de quiz. |
| `GET /api/v1/feed?page&size&includeTaxon&includeTaxonPreview` | Fil d'actualité : `FeedItemDtoOut{type, quiz}` — un seul type de contenu aujourd'hui (`QUIZ`). |

**Absent** : recherche d'utilisateurs (aucun `GET /users?q=`). Envoyer une demande d'ami suppose de **déjà
connaître le `targetUserId` Keycloak** → un écran « ajouter un ami » n'est pas réalisable en l'état.
Pas de notifications, pas de commentaires, pas de classement/leaderboard.

## A.3 Défauts et angles morts à porter au PRD

1. **Bug de contrat sur les endpoints paginés.** `searchQuizzes` et `getFeed` déclarent `page`/`size` mais leur
   schéma de réponse 200 est un **objet unique**, pas une enveloppe de page. Le SDK généré reflète le bug :
   ```kotlin
   suspend fun searchQuizzes(..., page: Int? = 0, size: Int? = 20, ...): HttpResponse<QuizDtoOut>
   suspend fun getFeed(page: Int? = 0, size: Int? = 20, ...): HttpResponse<FeedItemDtoOut>
   ```
   → **Le feed et la recherche de quiz ne sont pas consommables tels quels.** Correction côté API nécessaire
   (un `Page<T>` typé, cf. règle n°7 du README du SDK), puis régénération. **Bloquant P0.**
2. **Pas de noms vernaculaires** : une app d'apprentissage grand public en français ne peut pas n'afficher que
   *Quercus robur*. Deux options : (a) le backend enrichit les taxons avec les vernaculaires GBIF à
   l'enregistrement, (b) le client appelle GBIF à la volée et cache. (a) est très supérieur (cohérence,
   offline, une seule politique de sélection de langue). **Décision à trancher.**
3. **Pas de recherche d'espèces côté Plantaludum** → dépendance réseau GBIF dure pour la création de quiz.
4. **Pas de recherche d'utilisateurs** → le parcours social est incomplet.
5. **Pas de suppression/édition de quiz** (`PUT`/`DELETE /quizzes/{id}` absents).
6. **`ApplicationError`** est le format d'erreur unique (`code`, `message`, `metadata`) → prévoir un mapping
   `code` → message localisé côté client plutôt que d'afficher `message` tel quel.
7. **`metadata: object`** générique → arrive en `JsonElement`/`Map` opaque dans le SDK.
8. Le spec committé ne contient **aucune URL de production** → à injecter via BuildKonfig (déjà en place
   dans le repo mobile).
9. Résidus de bac à sable dans le SDK généré (`PostCarotteDto`, `TestControllerApi`, doublons
   `*ControllerApi` vs `*Api`) → bruit d'API publique, à nettoyer côté annotations `@Tag`/`operationId`.

---

# B. SDK GBIF

## B.1 Cadre technique et périmètre

- Même approche KMP / Ktor / kotlinx.serialization, même distribution GitHub Packages
  (`maven.pkg.github.com/plantaludum/gbif-api-kotlin-sdk`), mêmes cibles.
- Point d'entrée : `GbifClient(engine, baseUrl, configure)`.
  Prod `https://api.gbif.org`, UAT `https://api.gbif-uat.org`.
  Subtilité gérée par le client : la **Species API** s'appelle sur la racine (ses chemins incluent déjà `/v1`),
  toutes les autres sur `/v1`.
- Groupes exposés : `gbif.species.{species, search, nameParser}`, `gbif.occurrence.{search, records,
  inventories, metrics, downloads}`, `gbif.registry.{datasets, organizations, networks, nodes, institutions,
  collections}`, `gbif.literature`, `gbif.vocabulary.{vocabularies, concepts}`, `gbif.validator`.
- **Tous les champs des modèles sont nullables** (post-traitement volontaire : GBIF omet souvent des champs
  « requis » et renvoie des valeurs d'enum hors référentiel). `coerceInputValues = true`.
  → **Conséquence produit directe : aucun champ GBIF n'est garanti présent.** Toute UI qui affiche une donnée
  GBIF doit avoir un état vide.
- SDK **non officiel**, non affilié à GBIF. Licence Apache 2.0.
- Quelques endpoints volontairement omis (uploads batch GRSciColl, statistiques de téléchargement / énumérations
  renvoyant des maps de maps) — sans impact pour une app d'apprentissage.

## B.2 Species API (Checklistbank) — le socle taxonomique

### Recherche et résolution de noms

| Endpoint | Usage produit |
|---|---|
| `GET /v2/species/match` (`matchNames`) | **Résolution floue d'un nom scientifique** vers le backbone. Accepte un nom complet ou des parties atomisées (`genericName`, `specificEpithet`, `infraspecificEpithet`), la classification de contexte (kingdom → genus), `taxonRank`, `strict`, `verbose`, `exclude`. Ou lookup direct par `usageKey`/`taxonID`/`taxonConceptID`/`scientificNameID`. |
| `GET /v1/species/match` (`matchNames_1`) | Version 1 legacy, format plat. |
| `GET /v1/species/suggest` | **Autocomplete** : préfixe sur le nom scientifique, jusqu'à 20 résultats, triés par pertinence. Filtres : `datasetKey`, `rank`, `higherTaxonKey`, `status`, `isExtinct`, `habitat`, `threat`, `nameType`, `origin`. |
| `GET /v1/species/search` | **Recherche plein texte** sur noms scientifiques **et vernaculaires**, descriptions, distribution et classification. Facettes disponibles (`facet`, `facetMincount`, `facetMultiselect`, `facetLimit`, `facetOffset`), surlignage (`hl=true` → balises `<em class="gbifHl">`). |
| `GET /v1/species/{usageKey}` | Fiche `NameUsage` complète. |

`NameUsageMatch` (v2) : `usage` (`Usage`), `acceptedUsage`, `classification[]` (`RankedName{key, name, rank,
code}`), `diagnostics{matchType, confidence, issues[], alternatives[]}`, `synonym`, `additionalStatus[]`
(statuts externes, ex. liste rouge IUCN).

> **Friction d'intégration à noter** : dans le match **v2**, `Usage.key` et `RankedName.key` sont des
> **String**, alors que `GbifReferenceDtoIn.usageKey` / `TaxonRefDtoIn.key` de l'API Plantaludum sont des
> **integer**. Une conversion explicite (et sa gestion d'échec) est nécessaire dans le client mobile.
> Le legacy v1 renvoie bien des entiers.

`suggest` reste le bon choix pour un champ de recherche mobile : réponse compacte
(`NameUsageSuggestResult` : `key`, `scientificName`, `canonicalName`, `rank`, `status`, `synonym`, + la
hiérarchie dénormalisée `kingdom`…`species` et les clés associées) et latence faible. **Attention : `suggest`
ne matche que le nom scientifique, pas les noms communs.** Pour une recherche « chêne », il faut
`/v1/species/search?q=chêne`, plus lourd et bruité.

### Fiche taxon — ce qui est réellement disponible

| Sous-ressource | Contenu | Fiabilité réelle |
|---|---|---|
| `/{key}` `NameUsage` | Nom scientifique + auteur, canonique, rang, statut taxonomique, synonymie (`acceptedKey`, `basionymKey`), hiérarchie dénormalisée (`kingdom`…`speciesKey`), `numDescendants`, `remarks`, `publishedIn`, `issues[]`, **`vernacularName`** (un seul, sans langue garantie) | **Fiable.** Socle solide. |
| `/{key}/vernacularNames` | `VernacularName{vernacularName, language (ISO 639-1), country, area, source, sourceTaxonKey, preferred, plural, lifeStage, sex}` | **Variable.** Voir §B.3. |
| `/{key}/media` | `NameUsageMediaObject{identifier (URL), type, format, title, description, creator, contributor, publisher, **license**, **rightsHolder**, created, references, source, audience}` | **Très sparse.** Voir §B.4. |
| `/{key}/descriptions` + `/toc` | `Description{type, language, description (texte libre / HTML restreint), source, creator, contributor, **license**}` ; `/toc` = table des matières | **Très inégal.** Voir §B.5. |
| `/{key}/distributions` | `Distribution{country, locality, locationId, status, threatStatus, establishmentMeans, appendixCites, lifeStage, temporal, startDayOfYear, endDayOfYear, source, remarks}` | Inégal, dépend des checklists régionales. |
| `/{key}/speciesProfiles` | `SpeciesProfile{habitat, lifeForm, marine, freshwater, terrestrial, extinct, hybrid, livingPeriod, ageInDays, sizeInMillimeter, massInGram}` | Partiel mais utile pour des « faits ». |
| `/{key}/iucnRedListCategory` | `IucnRedListCategory{category, code, scientificName, iucnTaxonID, acceptedName}` | Bonne couverture sur les taxons évalués ; absent sinon. |
| `/{key}/parents`, `/children`, `/childrenAll`, `/synonyms`, `/related`, `/combinations` | **Navigation de l'arbre taxonomique.** | **Fiable** sur le backbone. |
| `/{key}/references`, `/typeSpecimens`, `/verbatim`, `/name`, `/metrics`, `/identifier` | Nomenclature, sources, données brutes. | Usage expert, peu pertinent pour l'app. |
| `/v1/parser/name` (GET et POST batch) | Parseur de noms scientifiques. | Fiable ; utile pour un affichage typographique correct (italiques sur l'épithète, auteur en romain). |

Toutes les sous-ressources sont **paginées** (`limit`/`offset`) et renvoient une `PagingResponse<T>`
(`results[]`, `endOfRecords`, `count`, `offset`, `limit`).

## B.3 Noms vernaculaires — analyse détaillée (critique pour l'app)

**Ce qui est garanti par le contrat :**
- `language` est un code **ISO 639-1** — mais le champ **peut être nul** (comme tous les champs du SDK).
- `preferred: boolean` signale que la source considère cet usage comme « quelque peu privilégié ».
- `country`/`area` permettent de distinguer un usage régional.
- Un même taxon peut porter **des dizaines de noms** pour une même langue, provenant de checklists différentes
  (`sourceTaxonKey`, `source`).

**Ce qui n'existe PAS :**
- **Aucun paramètre `language` sur `/vernacularNames`.** Les seuls paramètres sont `usageKey`, `limit`,
  `offset`. → **Le filtrage FR/EN doit être fait côté client, après avoir paginé l'ensemble des noms.**
  Pour un taxon très documenté, cela peut représenter plusieurs pages.
- Aucune notion de « nom officiel/normalisé » : `preferred` est déclaratif, pas arbitré.
- Aucune garantie d'unicité, aucune casse normalisée.

**Couverture réelle (à vérifier empiriquement avant de s'engager) :**
- **Anglais** : la meilleure couverture, de loin.
- **Français** : correcte sur la **flore et la faune européennes** (les checklists nationales — type INPN/TAXREF
  pour la France — alimentent GBIF), **faible à nulle** sur les taxons exotiques, les invertébrés et les
  champignons. C'est exactement l'axe d'extension visé (§B.8) → **le risque est concentré là.**
- Beaucoup de taxons n'ont **aucun** nom vernaculaire dans aucune langue (typique des rangs infra-spécifiques,
  des insectes, des champignons).

**Recommandation PRD :** définir une **stratégie de repli explicite**
`préféré(fr) → premier(fr) → préféré(en) → premier(en) → nom scientifique`, et **assumer l'affichage du nom
scientifique seul** comme état normal, pas comme erreur. Idéalement, faire porter cette résolution par le
**backend Plantaludum** au moment de `POST /taxons` (un nom vernaculaire résolu, figé et cachable, par langue).

## B.4 Images — analyse détaillée (le point le plus sensible)

Il existe **trois sources d'images** dans GBIF, de qualité très différente :

### (1) `/v1/species/{key}/media` — médias attachés au taxon
- Modèle riche en métadonnées de droits : `license`, `rightsHolder`, `creator`, `publisher`, `contributor`,
  `references` (page web du média).
- **Couverture faible et irrégulière.** Ne provient que des checklists qui publient une extension multimédia.
  Beaucoup de taxons renvoient une liste vide. **Ne pas en faire la source principale.**

### (2) `/v1/occurrence/search?mediaType=StillImage` — images portées par les observations
- **C'est la vraie mine.** Volume massif (iNaturalist, Observation.org, herbiers numérisés…).
- Chaque `Occurrence` porte `media[]` (`MediaObject`), plus **son propre champ `license`** au niveau de
  l'enregistrement, avec un enum **fermé et exploitable** :
  **`CC0_1_0` | `CC_BY_4_0` | `CC_BY_NC_4_0` | `UNSPECIFIED` | `UNSUPPORTED`**.
- `license` est **un paramètre de recherche** (répétable) → on peut demander directement
  `license=CC0_1_0&license=CC_BY_4_0` et ne jamais voir passer d'image non redistribuable.
- **Piège majeur** : le `license` de l'**occurrence** (métadonnée du *record*) et le `license` du
  **`MediaObject`** (droits de l'*image*) sont **deux champs distincts** et peuvent diverger. Le champ du
  `MediaObject` est un **texte libre** (pas d'enum), souvent une URL
  (`http://creativecommons.org/licenses/by-nc/4.0/`), parfois vide, parfois une valeur non normalisée.
  → **Un client qui filtre uniquement sur le `license` de l'occurrence peut afficher une image sous une
  licence plus restrictive.** C'est précisément le travail que le backend Plantaludum doit assumer (et
  matérialise via `MediaDtoOut.allowsReuse`).
- `shuffle` (paramètre expérimental, graine de tri aléatoire) est **directement utile pour un quiz** :
  varier les images d'une espèce sans paginer toute la collection.

### (3) `/v1/occurrence/experimental/multimedia/species/{taxonKey}` — raccourci multimédia par espèce
- Existe (`listMultimediaBySpecies`, variante `/{checklistKey}/{taxonKey}`), paramètres `mediaType`, `limit`,
  `offset`.
- **Marqué expérimental**, et son schéma de réponse `TaxonMultimediaSearchResponse` a des `results` typés
  `array of free-form object` → **arrive non typé dans le SDK**. Pratique pour du prototypage, **à ne pas
  mettre sur le chemin critique** d'une release.

### Qualité et dimensions
- **Aucune métadonnée de qualité** : ni largeur/hauteur, ni poids, ni score, ni détection de doublon, ni
  indication « photo de l'organisme vivant » vs « planche d'herbier » vs « étiquette de spécimen ».
- Une recherche brute mélange photos de terrain, scans d'herbier, photos d'étiquettes et de tiroirs de musée —
  **inexploitable tel quel pour un quiz de reconnaissance.**
- Levier de filtrage disponible : `basisOfRecord=HUMAN_OBSERVATION` (écarte l'essentiel des
  `PRESERVED_SPECIMEN` / `FOSSIL_SPECIMEN`), éventuellement `datasetKey` d'iNaturalist pour du contenu
  homogène et bien photographié.
- Les URLs pointent vers les **serveurs des éditeurs**, pas vers un CDN GBIF : disponibilité, latence et
  tailles hétérogènes, **liens morts fréquents**. GBIF opère bien un service de vignettes
  (`api.gbif.org/v1/image/unsafe/…`, type Thumbor) mais il **n'est pas dans les specs OpenAPI** et donc
  **pas dans le SDK** — usage à assumer comme non contractuel.

**Conclusion pour le PRD :** la curation d'images est un **travail serveur**, pas client. L'app mobile doit
consommer `GET /api/v1/observations/taxa/{id}/images`. Tout appel GBIF direct pour des images depuis le mobile
doit être considéré comme un mode dégradé / outil d'auteur, pas comme le chemin nominal.

## B.5 Descriptions

- `Description{type, language, description, source, creator, contributor, license}`.
- `type` suit le vocabulaire *Description Type* de GBIF (habitat, morphologie, distribution, usages…),
  `/toc` donne la table des matières.
- **Couverture très inégale** : riche pour certains groupes (Wikipédia et quelques flores sont indexées),
  **vide pour la majorité des taxons**. La langue suit la source ; le **français est minoritaire**.
- Le `description` est du **texte libre, potentiellement HTML** → nécessite un rendu sécurisé (sanitisation)
  côté mobile si affiché.
- **Chaque description porte sa propre `license`** → même obligation d'attribution que pour les images si
  affichée dans l'app.

**Recommandation :** ne pas bâtir de fonctionnalité produit sur les descriptions GBIF. Comme contenu
« bonus » opportuniste (affiché si présent), oui. Comme socle pédagogique, non.

## B.6 Licences et attribution — obligations concrètes

### Licences rencontrées
| Valeur | Redistribution | Attribution | Usage commercial |
|---|---|---|---|
| `CC0_1_0` | libre | non requise (recommandée) | oui |
| `CC_BY_4_0` | libre | **requise** (auteur + licence + lien) | oui |
| `CC_BY_NC_4_0` | libre | **requise** | **non** |
| `UNSPECIFIED` / `UNSUPPORTED` | **à exclure** | — | — |

### Ce que ça impose à l'app

1. **NC = risque contractuel réel.** Une app gratuite avec publicité, abonnement, achats in-app ou financement
   commercial peut sortir du champ « non commercial ». Plantaludum étant open-source et non commercial,
   `CC_BY_NC_4_0` reste utilisable — **mais cela doit être une décision écrite**, pas un effet de bord, car
   elle contraint durablement le modèle économique. **À trancher explicitement dans le PRD.**
2. **Attribution visible au point d'usage.** Pour `CC-BY*`, l'attribution doit accompagner l'œuvre, pas être
   reléguée dans un écran « À propos ». Concrètement : une ligne de crédit sur (ou sous) chaque image.
   Dans un quiz, cela **entre en conflit avec le gameplay** (le crédit peut divulguer l'espèce via le titre
   du média ou l'URL). → **Exigence UX à spécifier** : crédit masqué pendant la question, révélé avec la
   réponse ; **jamais supprimé**. `MediaDtoOut.attributionText` est prévu pour ça.
3. **`allowsReuse`** (booléen fourni par le backend) doit être traité comme **bloquant** côté client :
   `false` ⇒ ne pas afficher, ne pas mettre en cache, ne pas partager.
4. **Partage social / export d'écran** : partager une capture d'un quiz redistribue les images. Le crédit doit
   être incrusté dans l'image partagée, sinon la fonctionnalité est non conforme.
5. **Données GBIF elles-mêmes** : `termsOfService: https://www.gbif.org/terms` dans les deux specs. Usage
   sérieux ⇒ citer GBIF et les jeux de données. Le `registry` expose `datasets` (titre, éditeur, licence, DOI)
   et l'API `literature` sert à référencer les publications — matière pour un écran « Sources & crédits ».
6. **F-Droid / stores** : voir §C.3.

## B.7 Occurrences et géolocalisation

`GET /v1/occurrence/search` expose **149 paramètres**. Ceux qui comptent pour l'app :

- **Taxonomie** : `taxonKey` (inclut enfants + synonymes), `acceptedTaxonKey`, `speciesKey`, `genusKey`,
  `familyKey`, `orderKey`, `classKey`, `phylumKey`, `kingdomKey`, `scientificName`, `taxonomicStatus`.
- **Géographie** : `country` (ISO-3166-1 alpha-2), `continent`, `stateProvince`, `gadmGid` +
  `gadmLevel0..3Gid` (découpage administratif GADM, **navigable** via `/geocode/gadm/browse/...` et
  `/geocode/gadm/search`), `geometry` (WKT `POLYGON`/`MULTIPOLYGON`), **`geoDistance`** (rayon autour d'un
  point — l'outil pour un « quiz autour de moi »), `decimalLatitude`/`decimalLongitude` (requêtes par plage),
  `hasCoordinate`, `hasGeospatialIssue`, `coordinateUncertaintyInMeters`, `distanceFromCentroidInMeters`,
  `islandGroup`, `waterBody`.
- **Temps** : `eventDate` (ISO 8601, plage), `year`, `month`, `day`, `startDayOfYear`/`endDayOfYear`
  (→ **quiz saisonnier** : « qu'est-ce qui fleurit en avril près de chez moi »).
- **Qualité / nature du record** : `basisOfRecord`, `occurrenceStatus`, `issue`, `datasetKey`,
  `publishingCountry`, `isInCluster`.
- **Média & droits** : `mediaType`, `license`.
- **Écologie / conservation** : `iucnRedListCategory`, `establishmentMeans`, `degreeOfEstablishment`,
  `pathway`, `lifeStage`, `sex`, `habitat` (via species profiles).
- **Divers utiles** : `q` (plein texte), `hl`, `shuffle`, **facettes sur presque tous les paramètres**
  (sauf `geometry` et `geoDistance`) → un `limit=0&facet=X` donne des comptages sans ramener de résultats,
  parfait pour alimenter des écrans de filtres ou des statistiques.

**Contraintes de pagination** : `limit` **max 300**, `offset` **max 100 000** sur ce service.
→ Impossible de parcourir exhaustivement de grands jeux via l'API de recherche ; au-delà, GBIF impose
les **downloads asynchrones** (`POST /occurrence/download/request`), qui **exigent une authentification GBIF**
et produisent des archives (DwC-A, CSV, Avro, Parquet). **Hors de portée d'un client mobile** — c'est un outil
d'ingestion backend.

`Occurrence` porte aussi `gadm{level0..3}`, `countryCode`, `country`, `gbifRegion`, `elevation`, `depth`,
`recordedBy`, `identifiedBy`, `basisOfRecord`, `issues[]`, `references`, et `media[]`.

## B.8 Couverture au-delà des plantes

**Oui, intégralement, sans adaptation du modèle.**

- Le **backbone GBIF est un arbre du vivant complet** : `kingdom` couvre Plantae, Animalia, Fungi, Bacteria,
  Archaea, Protozoa, Chromista, Viruses. Les rangs vont de `DOMAIN` à l'infra-spécifique (enum `Rank` très
  large : `SUPERDOMAIN`, `EMPIRE`, `REALM`, `LEGION`, `TRIBE`, `SUBTRIBE`…).
- Aucun champ des deux SDK n'est spécifique aux plantes. `TaxonDtoIn.lineage` accepte n'importe quels rangs.
- `SpeciesProfile` (marine / freshwater / terrestrial, `lifeForm`, `ageInDays`, `sizeInMillimeter`,
  `massInGram`) et `Distribution` (`lifeStage`, migration via `startDayOfYear`/`endDayOfYear`) sont **conçus
  pour l'animal autant que le végétal**.
- Les filtres d'occurrence pertinents pour la faune existent déjà : `lifeStage`, `sex`, `individualCount`,
  `organismQuantity`, `samplingProtocol`.

**Nuances de couverture par groupe :**
| Groupe | Taxonomie | Photos d'observation | Noms FR |
|---|---|---|---|
| Plantes (Europe) | excellente | très bonne | bonne |
| Oiseaux | excellente | très bonne (eBird, iNat) | bonne |
| Mammifères | excellente | bonne | bonne |
| Insectes / arthropodes | bonne mais **énorme** (identification difficile au-delà du genre) | correcte | **faible** |
| Champignons | bonne | correcte | **faible**, nomenclature instable |
| Flore tropicale / exotique | bonne | irrégulière | **quasi nulle** |

→ L'extension au-delà des plantes est **un problème de curation et de noms vernaculaires, pas un problème
d'API**. Le modèle de données actuel (taxon = `usageKey` GBIF) tient sans modification.

## B.9 Limites, quotas, robustesse

- **Aucune limite de débit documentée dans les specs OpenAPI.** GBIF applique en pratique une politique de
  *fair use* plutôt qu'un quota strict, avec throttling possible sur volume anormal.
  → **À traiter comme une inconnue.** Mesures à spécifier : `User-Agent` identifiant (le SDK en pose un :
  `gbif-api-kotlin-sdk/0.1.1 (+https://github.com/plantaludum)`), retry avec backoff exponentiel, timeouts
  explicites (`install(HttpTimeout)` via le `configure` de `GbifClient` — **non configuré par défaut**),
  et surtout **ne pas laisser N appareils marteler GBIF** : centraliser les appels lourds côté backend.
- **Pas d'ETag / `If-None-Match` documentés** → pas de revalidation conditionnelle contractuelle.
- **Authentification** requise pour les écritures registry et les downloads ; tout le reste est public et
  anonyme (le `GbifClient` n'installe donc aucun plugin `Auth`).
- **Données tolérantes mais sales** : c'est pourquoi tout est nullable. Prévoir des états vides partout.
- **Endpoints expérimentaux** (`experimental/multimedia`, `shuffle`, `isInCluster`, `checklistKey`,
  `taxonomicIssue`, `matchCase`) : **pas de garantie de stabilité**. À isoler derrière un feature flag.
- Le spec GBIF a des **défauts connus** corrigés par `scripts/fix_specs.py` (paramètres sans schéma, `$ref`
  pendants, sous-types de `Predicate` absents du discriminateur, params query free-form). Chaque
  rafraîchissement des specs peut en réintroduire → **régénérer et relire le diff** avant de publier.
- Reliquat visible dans le SDK généré : des paramètres nommés `arg0`/`arg1` (objets de requête agrégés du
  spec) sur `search`/`suggest`/`vernacularNames`/`media`/`descriptions`.

## B.10 Vocabulaires (i18n)

`gbif.vocabulary` expose les vocabulaires contrôlés et leurs concepts, avec **`Label` et `Definition`
multilingues** (enum `language` très large : `fr`, `fr-FR`, `en-GB`, `de-DE`, `es-ES`…), y compris
`alternativeLabels` et `hiddenLabels`. Endpoints `latestRelease` pour figer une version.

→ **Utilisable pour traduire les libellés d'énumérations** (habitat, life stage, establishment means,
basis of record, degree of establishment, pathway) sans les recoder en dur dans l'app. Vocabulaires petits et
stables ⇒ **excellents candidats à un mirroring local** (cf. §C.1).

---

# C. Implications transverses

## C.1 Offline et cache — ce qu'il faut miroiter localement

Ni l'API Plantaludum ni l'API GBIF n'offrent de mécanisme de synchronisation (pas de delta, pas de curseur
de modification, pas d'ETag). **Toute stratégie offline est à construire côté client.**

**Tailles d'ordre de grandeur :**
| Objet | Taille approx. JSON | Verdict |
|---|---|---|
| `NameUsage` complet | ~2–4 Ko | miroitable massivement |
| `NameUsageSuggestResult` | ~0,5–1 Ko | idéal pour un index local |
| `VernacularName` | ~0,2 Ko | négligeable |
| `MediaDtoOut` (Plantaludum) | ~0,3 Ko | négligeable |
| `Occurrence` **complet** | **~5–15 Ko** (~150 champs, `extensions`, `facts`, `relations`, stratigraphie) | **ne jamais stocker brut** |
| Une image JPEG | 100 Ko – 2 Mo | **le vrai poids** |
| Vocabulaire GBIF (labels) | quelques dizaines de Ko | miroitable intégralement |

**Conséquences concrètes :**

1. **Les images dominent le budget disque, d'un ordre de grandeur.** Un quiz de 20 espèces × 3 images
   ≈ 20–100 Mo. → quota de cache configurable, éviction LRU, préchargement **explicite par quiz**
   (« télécharger ce quiz »), jamais de préchargement global silencieux.
2. **Ne jamais persister l'`Occurrence` GBIF brute.** Réduire à (`key`, `url` média, `attributionText`,
   `licenseType`, `allowsReuse`, `lat`, `lon`, `eventDate`). C'est exactement ce que fait déjà
   `MediaDtoOut` → **une raison de plus de passer par le backend**.
3. **Ce qui mérite un miroir local** : taxons du référentiel utilisé par les quiz de l'utilisateur
   (nom scientifique + classification + vernaculaire résolu), index de suggestion pour la recherche hors ligne,
   vocabulaires GBIF traduits, quiz de l'utilisateur et sa progression.
4. **Écriture offline** : `POST /quiz-games` est le seul cas vraiment critique (jouer dans le métro, sans
   réseau). L'endpoint prend `startedAt`/`finishedAt` fournis par le client ⇒ **rejouable en différé**.
   → prévoir une **file d'envoi persistante** avec idempotence. `recordQuizGame` **n'est pas idempotent**
   aujourd'hui (pas de clé client) → risque de doublons sur retry. **À demander côté API.**
5. **La licence voyage avec l'image.** Une image en cache sans son `attributionText` devient non conforme.
   → attribution et licence **stockées dans la même ligne** que le chemin du fichier caché ; `allowsReuse=false`
   ⇒ **ne pas cacher du tout**.
6. **Invalidation** : sans ETag, se rabattre sur un TTL par type de donnée (taxonomie : très long, semaines ;
   médias : long ; quiz et progression : court ; feed : très court).

## C.2 Dépendances réseau par parcours utilisateur

| Parcours | Plantaludum | GBIF direct | Fonctionne offline ? |
|---|---|---|---|
| Se connecter | Keycloak | — | non |
| Parcourir le feed | oui (⚠ bug pagination) | — | avec cache |
| Jouer un quiz déjà téléchargé | non (sauf envoi du résultat) | non | **oui, si images cachées** |
| Enregistrer une partie | oui | — | différable |
| Chercher une espèce (création de quiz) | — | **oui, obligatoire** | **non** |
| Créer un quiz | oui (+ `POST /taxons`) | oui (match) | non |
| Voir les images d'un taxon | oui | — | avec cache |
| Afficher un nom vernaculaire | **non disponible** | oui (si implémenté client) | selon cache |

## C.3 Distribution — GitHub Packages, F-Droid et build reproductible

Les **deux** SDK sont publiés sur **GitHub Packages**, qui **exige un token d'authentification même pour un
package public**. Cela a trois conséquences qu'un projet open-source doit regarder en face :

1. **Un contributeur externe ne peut pas construire l'app sans créer un PAT GitHub.** Barrière à l'entrée
   significative pour un projet communautaire.
2. **F-Droid construit depuis les sources, dans un environnement sans secrets.** Une dépendance nécessitant
   des credentials est **incompatible avec le build F-Droid standard**. Options : (a) publier les deux SDK sur
   **Maven Central** (le README du SDK GBIF note déjà que `org.gbif` est réservé, d'où `org.plantaludum.gbif` —
   le namespace est donc disponible), (b) vendorer les sources générées dans le repo mobile, (c) `includeBuild`
   sur des sous-modules git. **(a) est la seule option durable. À trancher dans le PRD — délai non trivial
   (OSSRH/Central Portal, signature GPG).**
3. Le SDK Plantaludum embarque encore des artefacts de bac à sable (`PostCarotteDto`, `TestControllerApi`) ;
   à nettoyer avant toute publication publique.

## C.4 Ce qui manque des deux côtés pour construire l'app visée

| Besoin produit | État | Où le résoudre |
|---|---|---|
| Noms vernaculaires FR fiables | absent de l'API ; inégal chez GBIF | **backend** : résoudre et figer à l'enregistrement du taxon |
| Moteur FSRS (état par espèce, due date) | **totalement absent** | à spécifier ; backend de préférence (multi-appareils) |
| Recherche d'espèces sans dépendance GBIF live | absent | backend : proxy/cache de `suggest` |
| Recherche d'utilisateurs | absent | backend |
| Pagination correcte feed + recherche de quiz | **cassée** (P0) | backend + régénération SDK |
| Idempotence de `recordQuizGame` | absent | backend (clé d'idempotence client) |
| Édition / suppression de quiz | absent | backend |
| Notifications | absent | backend + push |
| Vignettes / images redimensionnées | absent | backend (ou Thumbor GBIF, non contractuel) |
| Distribution sans credentials (F-Droid) | **bloquant** | Maven Central |

---

## Annexe — inventaire des endpoints

### API Plantaludum (26 opérations)
```
POST   /api/v1/taxons                                 registerTaxon
GET    /api/v1/taxons/{id}                            getTaxon
POST   /api/v1/quizzes                                createQuiz
GET    /api/v1/quizzes/{id}                           getQuiz
GET    /api/v1/quizzes/search                         searchQuizzes        ⚠ pagination cassée
GET    /api/v1/quiz-likes                             getLikedQuizzes
POST   /api/v1/quiz-likes                             likeQuiz
DELETE /api/v1/quiz-likes/{quizId}                    unlikeQuiz
GET    /api/v1/quiz-games                             getQuizGameHistory
POST   /api/v1/quiz-games                             recordQuizGame
GET    /api/v1/quiz-progression                       getQuizProgression
POST   /api/v1/observations/taxa/{taxonId}/ingest     ingestTaxonObservations
GET    /api/v1/observations/taxa/{taxonId}/images     getTaxonImages
POST   /api/v1/friend-requests                        sendFriendRequest
POST   /api/v1/friend-requests/{id}/response          respondToFriendRequest
DELETE /api/v1/friend-requests/{id}                   cancelFriendRequest
GET    /api/v1/friends                                getFriends
GET    /api/v1/friends/pending                        getPendingFriendRequests
GET    /api/v1/friends/{userId}/status                getFriendshipStatus
DELETE /api/v1/friends/{id}                           removeFriend
GET    /api/v1/blocks                                 getBlockedUsers
POST   /api/v1/blocks                                 blockUser
DELETE /api/v1/blocks/{blockedUserId}                 unblockUser
GET    /api/v1/feed                                   getFeed              ⚠ pagination cassée
GET    /api/user/info                                 getUserInfo
```

### GBIF Species / Checklistbank (32 opérations) — pertinentes pour l'app
```
GET /v2/species/match                       matchNames         ← résolution de nom (v2, keys String)
GET /v1/species/match                       matchNames_1       ← legacy, keys Int
GET /v1/species/suggest                     suggestNames       ← autocomplete (nom scientifique seul)
GET /v1/species/search                      searchNames        ← plein texte (inclut vernaculaires) + facettes
GET /v1/species/{key}                       getNameUsage
GET /v1/species/{key}/vernacularNames       ← pas de filtre langue serveur
GET /v1/species/{key}/media                 ← sparse
GET /v1/species/{key}/descriptions + /toc   ← très sparse
GET /v1/species/{key}/distributions
GET /v1/species/{key}/speciesProfiles
GET /v1/species/{key}/iucnRedListCategory
GET /v1/species/{key}/{parents,children,childrenAll,synonyms,related,combinations}
GET /v1/species/{key}/{references,typeSpecimens,verbatim,name,metrics,identifier}
GET /v1/parser/name  (GET + POST batch)
GET /v2/species/match/id/{identifier}, /id/{datasetId}/{identifier}, /joins/{identifier}, /metadata
GET /v1/species, /v1/species/root/{datasetKey}
```

### GBIF Occurrence — pertinentes
```
GET  /occurrence/search                                    ← 149 params, limit≤300, offset≤100 000
POST /occurrence/search/predicate                          ← recherche par prédicat
GET  /occurrence/{gbifId}, /{datasetKey}/{occurrenceId}    (+ /verbatim, /fragment, /related)
GET  /occurrence/experimental/multimedia/species/{taxonKey} ← ⚠ expérimental, non typé
GET  /occurrence/count, /counts/{basisOfRecord,countries,datasets,publishingCountries,year}
GET  /occurrence/search/{recordedBy,locality,institutionCode,…}   ← suggests sur termes
GET  /geocode/gadm/{browse,search,{gid},{gid}/subdivisions}       ← régions administratives
POST /occurrence/download/request + /request/{key}         ← ⚠ auth GBIF requise, backend uniquement
```

### Autres groupes GBIF
- **Registry** (163 modèles) : `datasets`, `organizations`, `networks`, `nodes`, `institutions`, `collections`
  → utile pour l'écran « sources & crédits » (titre, éditeur, licence, DOI d'un jeu de données).
- **Vocabulary** (23 modèles) : vocabulaires contrôlés, concepts, **labels/définitions multilingues** → i18n
  des énumérations.
- **Literature** (1 modèle) : publications citant des données GBIF → hors périmètre app.
- **Validator** : validation d'archives DwC-A → hors périmètre app.
