# Extract backend API — capacités produit disponibles pour le mobile

**Source :** `/Users/admin/Documents/lab/personal/plantaludum/api` (Kotlin / Spring Boot, monolithe modulaire hexagonal + CQRS + Arrow).
**Date d'extraction :** 2026-09-20 · dernier commit backend : `73b81ea chore(serena)` (après `39261c1 feat(feed)`).
**Portée :** modules `taxon`, `quiz`, `observation`, `user`, `feed` (+ leurs `-api`), `docs/specs`, `docs/superpowers/specs`, `README.md`, `AGENTS.md`, `sdk/specs/api-docs.json` (OpenAPI 3.1 régénéré le 2026-09-19).

> Ce document est un extrait **produit**, pas une revue de code. Il répond à : qu'est-ce que le backend sait déjà faire, qu'est-ce qu'il ne sait pas encore faire, et quelles contraintes cela impose au MVP mobile.

---

## 0. TL;DR pour le PRD

- Le backend couvre aujourd'hui : **création/recherche de quiz**, **lecture de taxons**, **galerie d'images par taxon (cache GBIF)**, **enregistrement de parties jouées + progression par quiz**, **likes de quiz**, **graphe social (amis + blocages)**, **feed chronologique public**.
- Il ne couvre **pas** : FSRS / répétition espacée (**zéro trace côté serveur**), gamification (XP, niveaux, streaks, classements, badges), profil utilisateur applicatif (hors claims Keycloak), recherche de taxons par nom, recherche d'utilisateurs, favoris d'espèces, moteur de tirage des questions, calcul de score serveur.
- Un **SDK client Kotlin Multiplatform généré** existe déjà (`sdk/`, Ktor + kotlinx.serialization, cibles jvm/iosArm64/iosSimulatorArm64/iosX64, auth Bearer intégrée) : c'est le chemin d'intégration prévu pour l'app mobile.

---

## 1. Modèle de domaine en termes produit

### 1.1 Taxon (module `taxon` / `taxon-api`)

Un **Taxon** = une espèce (ou un rang taxonomique) de référence, importée du backbone taxonomique GBIF.

**Invariant structurant :** *l'id Plantaludum d'un taxon EST sa `gbifUsageKey`*. Décision explicite (spec taxon, section « TaxonId == GBIF usage key ») : GBIF n'est pas une source de données parmi d'autres, c'est **la** taxonomie de référence. Conséquence produit : le client peut faire correspondre 1:1 un taxon Plantaludum et une fiche GBIF, sans table de correspondance.

Attributs exposés aujourd'hui (`TaxonDtoOut`) :

| Champ | Type | Remarque produit |
|---|---|---|
| `id` | Long | = GBIF usage key |
| `scientificName` | String | nom canonique (ex. `Bellis perennis`) |
| `classification` | objet | `kingdom`, `phylum`, `clazz`, `order`, `family`, `genus` — chacun nullable |
| `gbifReference` | objet | `usageKey`, `nubKey?`, `parentKey?`, `acceptedKey?` |

**Ce qui n'est PAS dans le modèle actuel** (mais est dessiné dans `docs/domains/taxon/plantaludum-taxon-context-2.puml` comme cible) :
- **`vernacularNames`** (noms vernaculaires, localisés, avec `preferred`) — explicitement **hors scope** du round d'implémentation. Or c'est un élément central de l'UX d'apprentissage (« marguerite » vs « Bellis perennis »).
- `rank` du taxon lui-même, `TaxonomicStatus` (ACCEPTED / SYNONYM / DOUBTFUL), `synonyms` (`SynonymLink`), `remarks`.
- Méthodes métier prévues et non implémentées : `isAccepted()`, `commonName(locale)`, `matches(answer)` — cette dernière est justement le comparateur de réponse d'un quiz en saisie libre.
- Aucune notion de **difficulté** nulle part (ni sur le taxon, ni sur le quiz, ni sur l'espèce d'un quiz).

En base (`TaxonEntity`) : nom scientifique complet/canonique/authorship, les 3 clés GBIF secondaires, et une collection `taxon_ancestor` (`key`, `name`, `rank`). Pas de champ image, pas de champ localisé.

### 1.2 Observation & Media (module `observation`)

Une **Observation** = un mirroir local d'une occurrence GBIF (`dwc:Occurrence` + extension Multimedia), mise en cache **uniquement pour alimenter les images du quiz**.

Raison d'être déclarée dans la spec : éviter de taper l'API GBIF à chaque requête (risque de rate-limit avec beaucoup d'utilisateurs mobiles simultanés).

Domaine interne : `taxonId`, `gbifRef` (`gbifID`, `datasetKey`), `eventDate`, `recordedBy?`, `location`, `identification` (avec `VerificationStatus`), `media: List<MediaItem>`, `remarks?`.

**Mais ce qui sort de l'API est bien plus mince** — seul `MediaDtoOut` est exposé :

| Champ | Usage produit |
|---|---|
| `url` | URL **externe** de l'image (iNaturalist / Pl@ntNet / CDN GBIF) — pas de ré-hébergement |
| `type` | ex. `StillImage` |
| `title?` | légende éventuelle |
| `attributionText` | ex. `© Jane Doe (CC BY 4.0)` — **à afficher obligatoirement** |
| `licenseType` | ex. `CC_BY_4_0` |
| `allowsReuse` | booléen ; l'app ne doit afficher que des médias réutilisables |

Règle métier importante : une observation n'est mise en cache que si elle porte **au moins une image réutilisable** (`hasUsableMedia()`). `MediaReusePolicy { ANY, REUSABLE_ONLY }` côté port.

**Décision explicite : cache de métadonnées uniquement, pas de proxy média.** Le mobile charge les images directement depuis l'URL source. Conséquence : le client doit gérer les liens cassés, la latence CDN variable, et l'absence de miniatures/redimensionnement serveur.

Aucun endpoint de consultation d'une observation complète (GPS, identification, date) — « hors scope, le module n'existe que pour la galerie média du quiz ».

### 1.3 Quiz (module `quiz` / `quiz-api`)

Un **Quiz** = une liste ordonnée d'espèces à reconnaître.

`QuizDtoOut` :

| Champ | Remarque produit |
|---|---|
| `id` | UUID string |
| `name` | nom affiché |
| `type` | `USER_REGISTERED` \| `SYSTEM_GENERATED` |
| `visibility` | `GLOBAL` \| `UNLISTED` \| `FRIEND` \| `PRIVATE` (chaîne, pas enum, dans le DTO) |
| `author?` | rempli seulement si `USER_REGISTERED` |
| `assignedTo?` | rempli seulement si `SYSTEM_GENERATED` (quiz personnel type « Discover Weekly ») |
| `species` | liste de `QuizSpeciesDtoOut` |
| `createdAt` / `updatedAt` | |

`QuizSpeciesDtoOut` : `taxonId`, `observationIds` (observations épinglées par l'auteur ; **liste vide ⇒ un média du taxon est tiré aléatoirement au moment du jeu**), plus deux décorations optionnelles activables à la recherche :
- `preview: MediaDtoOut?` — une image de prévisualisation **cache-only** (jamais d'appel GBIF), si `includeTaxonPreview=true` ;
- `taxon: QuizTaxonDtoOut?` — `id`, `scientificName`, `classification`, si `includeTaxon=true`.

Invariants domaine :
- **minimum 4 espèces** par quiz (`MIN_SPECIES = 4`) ;
- un quiz `SYSTEM_GENERATED` est **toujours** `PRIVATE` et **toujours** rattaché à un `assignedTo` (rendu non représentable autrement via le type scellé) ;
- un quiz créé via l'API publique est **toujours** `USER_REGISTERED` — la génération système n'a **pas** de workflow implémenté.

**Pas de champ difficulté, pas de tags/thèmes, pas de description, pas d'image de couverture, pas de compteur de likes/plays sur le DTO.**

### 1.4 Parties et progression (« play records », module `quiz`)

Décision d'architecture importante pour le mobile : **le serveur n'enregistre que des parties terminées**. Il n'y a pas de session de jeu vivante côté serveur (`IN_PROGRESS` a été volontairement supprimé du modèle). Le client joue, puis POSTe un résultat terminal unique.

`RecordUserQuizGameDtoIn` : `quizId`, `status` (`COMPLETED` \| `ABANDONED`), `score: Long`, `durationSeconds`, `startedAt`, `finishedAt`, `errors: [{correctTaxonId, answeredTaxonId}]`.

Corollaires produit :
- **Le score est calculé par le client et envoyé au serveur.** Aucun calcul serveur, aucune formule de scoring spécifiée. Seule validation : `score >= 0`, `durationSeconds >= 0`, `finishedAt >= startedAt`. Le plafond dérivé du nombre d'espèces est explicitement reporté « once the scoring formula is pinned down ». C'est une surface de triche assumée à ce stade.
- **Le tirage des questions est aussi côté client** (« the quiz engine draws the questions »).
- Validation serveur des erreurs : chaque `correctTaxonId` doit appartenir au quiz, et `nombre d'erreurs <= nombre d'espèces` (`UNKNOWN_QUIZ_SPECIES`, `INVALID_GAME_ERRORS`).
- Une erreur dont `correctTaxonId == answeredTaxonId` est rejetée.

**Progression** (`UserQuizProgressionDtoOut`) — agrégat par couple `(userId, quizId)` :

| Champ | |
|---|---|
| `bestScore` | max des scores |
| `timesPlayed` | nombre de parties **COMPLETED** |
| `lastPlayedAt` | |

Règle : **une partie `ABANDONED` est historisée mais ne met pas à jour la progression.**

**Like** (`UserQuizLikeDtoOut`) : `id`, `userId`, `quizId`, `likedAt`. Unicité `(user, quiz)`.

### 1.5 Profil utilisateur (module `user`)

Il n'y a **pas de table utilisateur applicative**. Keycloak est la source de vérité de l'identité. Le seul « profil » exposé est la projection du JWT :

`AuthenticatedUser` : `id` (subject Keycloak), `email`, `emailVerified`, `username`, `givenName`, `familyName`, `roles: Set<Role>`.

Pas d'avatar, pas de bio, pas de préférences, pas de langue, pas de localisation, pas de compteurs agrégés (nb de quiz créés, nb de parties, etc.). Le module `user` a été explicitement conçu comme un simple traducteur JWT → domaine ; la persistance n'y a été ajoutée que pour la **slice sociale**.

**Social** :
- `Friendship` : identité canonique `UserPair (lower, upper)` (évite les doublons A/B vs B/A), `requestedBy` (conserve l'asymétrie), `status` `PENDING` \| `ACCEPTED` \| `DECLINED`, `createdAt`, `respondedAt?`. Un `DECLINED` est ré-ouvrable par une nouvelle demande. Auto-amitié impossible par construction.
- `Block` : `blocker`, `blocked`, `createdAt`. **Directionnel et totalement indépendant de l'amitié** — bloquer quelqu'un ne rompt pas l'amitié et n'empêche pas une demande d'ami. C'est une décision assumée, pas un oubli : côté produit mobile, le blocage n'a donc quasiment aucun effet fonctionnel aujourd'hui, à part alimenter la liste des bloqués.

### 1.6 Feed (module `feed` / `feed-api`)

**v1 = flux chronologique des derniers quiz visibles**, rien de plus. Le module ne possède **aucune table ni entité** ; c'est une lecture traversante sur `QuizApi.searchQuizzes(sort=CREATED_AT, DESC)`.

`FeedItemDtoOut` : `type: FeedItemType { QUIZ, SPECIES }` + `quiz: QuizDtoOut?`. Le type `SPECIES` est **réservé mais non implémenté** — le discriminant existe dès le jour 1 pour que l'ajout d'items espèces soit additif.

Endpoint **public** (`permitAll`) : un visiteur anonyme voit les quiz `GLOBAL` uniquement.

Réservé pour plus tard (déclaré dans la spec, non construit) : algorithme de recommandation fusionnant activité quiz, observations, taxonomie, graphe social **et géolocalisation de l'utilisateur** ; ports de signaux (`UserSignalPort`, `LocationPort`) ; `FeedRankingPolicy` pure dans le domaine ; persistance de scores pré-calculés.

---

## 2. Capacités utilisateur déjà offertes par l'API (features candidates)

Surface HTTP complète (extraite de `sdk/specs/api-docs.json`, OpenAPI 3.1).

### 2.1 Découverte / contenu

| Capacité | Endpoint | Auth |
|---|---|---|
| Feed « derniers quiz » paginé | `GET /api/v1/feed` (`page`, `size`, `includeTaxon`, `includeTaxonPreview`) | **public** |
| Recherche avancée de quiz | `GET /api/v1/quizzes/search` | **public** |
| Détail d'un quiz | `GET /api/v1/quizzes/{id}` | authentifié |
| Détail d'un taxon | `GET /api/v1/taxons/{id}` | authentifié |
| Galerie d'images d'un taxon | `GET /api/v1/observations/taxa/{taxonId}/images?limit=N` | authentifié |

La **recherche de quiz** est le point le plus riche de l'API. Filtres combinables (tous optionnels, ET logique) : `name` (sous-chaîne insensible à la casse), `visibility`, `type`, `author`, `taxonId` (« les quiz qui contiennent cette espèce »), `createdAfter`, `createdBefore`. Tri whitelisté sur `NAME` ou `CREATED_AT`, direction `ASC`/`DESC`. Pagination offset (`page` 0-based, `size` défaut 20, **clampé à 100**). Enveloppe de réponse standard `PagedResult { items, page, size, totalElements, totalPages }` — c'est la convention de toutes les futures listes.

Le scoping d'autorisation est **toujours** appliqué côté serveur : `visibility = GLOBAL` OU `author = caller` OU (`visibility = FRIEND` ET `author ∈ amis du caller`). Un appelant anonyme est réduit à `GLOBAL`. Le mobile n'a donc rien à filtrer lui-même.

Décorations optionnelles utiles pour des cartes de feed riches sans surcoût GBIF : `includeTaxonPreview=true` (1 image en cache par espèce) et `includeTaxon=true` (nom scientifique + classification par espèce).

> Attention : `GET /api/v1/quizzes/{id}` est **délibérément non public** (pas de scoping de visibilité sur cette route). Un quiz découvert anonymement dans le feed n'est donc pas ouvrable sans se connecter.

### 2.2 Création de contenu

| Capacité | Endpoint | Auth |
|---|---|---|
| Créer un quiz (nom, visibilité, ≥4 espèces, observations épinglées) | `POST /api/v1/quizzes` | `USER` |
| Enregistrer un taxon depuis GBIF | `POST /api/v1/taxons` | **`ADMIN`** |
| Forcer l'ingestion d'observations d'un taxon | `POST /api/v1/observations/taxa/{taxonId}/ingest?limit=N` | **`ADMIN`** |

### 2.3 Jeu et progression

| Capacité | Endpoint |
|---|---|
| Enregistrer une partie terminée (score, durée, erreurs) | `POST /api/v1/quiz-games` |
| Historique de mes parties (filtrable par `quizId`) | `GET /api/v1/quiz-games` |
| Ma progression par quiz (`bestScore`, `timesPlayed`, `lastPlayedAt`) | `GET /api/v1/quiz-progression?quizId=` |

### 2.4 Social

| Capacité | Endpoint |
|---|---|
| Envoyer une demande d'ami | `POST /api/v1/friend-requests` (body : `targetUserId`) |
| Accepter / refuser | `POST /api/v1/friend-requests/{id}/response` (body : `accept`) |
| Annuler une demande envoyée | `DELETE /api/v1/friend-requests/{id}` |
| Lister mes amis | `GET /api/v1/friends` |
| Lister les demandes en attente (entrantes + sortantes, distinguables via `requestedBy`) | `GET /api/v1/friends/pending` |
| Retirer un ami | `DELETE /api/v1/friends/{id}` |
| Sommes-nous amis ? | `GET /api/v1/friends/{userId}/status` |
| Bloquer / débloquer / lister les bloqués | `POST` / `DELETE /api/v1/blocks/{blockedUserId}` / `GET /api/v1/blocks` |

### 2.5 Compte

| Capacité | Endpoint |
|---|---|
| Lire le profil du porteur du token | `GET /api/user/info` |

### 2.6 Likes

`POST /api/v1/quiz-likes` · `DELETE /api/v1/quiz-likes/{quizId}` · `GET /api/v1/quiz-likes` (liste des likes de l'utilisateur).

### 2.7 Intégration client

Un **SDK Kotlin Multiplatform généré** (`sdk/`) est publié sur GitHub Packages (`org.plantaludum:plantaludum-api-kotlin-sdk:0.1.0`) :
- cibles `jvm`, `iosArm64`, `iosSimulatorArm64`, `iosX64` (Android consomme la variante JVM) ;
- Ktor client (OkHttp sur JVM/Android, Darwin sur iOS) + kotlinx.serialization ;
- toutes les routes en `suspend` ;
- **auth Bearer intégrée** : on fournit un token provider, le header `Authorization` est posé automatiquement ;
- le README documente le workflow de dev local par **composite build** (`includeBuild("../api/sdk")`) pour itérer sans publier, et par `publishToMavenLocal`.
- Contrainte : la résolution depuis GitHub Packages exige un PAT `read:packages` même pour un package public.

> Note : le repo mobile a actuellement son propre `ApiClient.kt` / `HttpClientExt.kt` maison. L'arbitrage « SDK généré vs client maison » est une décision à trancher dans le PRD/architecture.

---

## 3. Ce qui est stubbé, planifié ou absent (gaps pour le MVP mobile)

### 3.1 Gaps bloquants ou quasi-bloquants

1. **Aucune recherche de taxons par nom.** `TaxonApi` n'expose que `getTaxonWithId`, `getTaxaWithIds` (batch) et `registerTaxon`. Il est donc **impossible, depuis le mobile, de chercher « marguerite » ou « Bellis » pour composer un quiz**. Le PUML cible prévoit `findByCanonicalName`, non implémenté. Options : appeler GBIF directement depuis le client pour la recherche, ou ajouter une route backend.
2. **L'enregistrement d'un taxon est réservé aux ADMIN.** Un utilisateur qui crée un quiz ne peut référencer que des taxons **déjà enregistrés** en base. Il n'y a aucun flux « je choisis une espèce inconnue du système → elle est créée à la volée ». C'est le goulot d'étranglement principal de la feature « créer un quiz » côté mobile.
3. **Aucune recherche/annuaire d'utilisateurs.** `POST /api/v1/friend-requests` exige un `targetUserId` (un subject Keycloak, un UUID). Rien ne permet de trouver cet id : pas de recherche par pseudo, pas de liste de suggestions, pas de lecture du profil public d'un autre utilisateur. **La feature « ajouter un ami » est donc inutilisable en l'état depuis une UI mobile**, sauf à passer par un partage de lien/QR code inventé côté client.
4. **Aucune lecture du profil public d'un autre utilisateur.** `GET /api/user/info` ne renvoie que soi-même. Une liste d'amis renvoie des `userId` bruts — impossible d'afficher un pseudo ou un avatar à côté.
5. **Pas de noms vernaculaires.** Un quiz de reconnaissance de plantes qui n'affiche que `Bellis perennis` a une valeur d'usage limitée pour un débutant. À arbitrer : récupération GBIF côté client, ou extension du module taxon.

### 3.2 Gaps fonctionnels notables

6. **Pas de mise à jour ni de suppression de quiz.** Seulement `create` / `get` / `search`. Un auteur ne peut ni renommer, ni modifier les espèces, ni supprimer son quiz, ni changer sa visibilité.
7. **Pas de génération de quiz système.** Le type `SYSTEM_GENERATED` / `assignedTo` existe dans le domaine et le DTO, mais **aucun workflow ne le produit** (« produced by an internal generation workflow (future) »). Le « Discover Weekly » des plantes est modélisé, pas construit.
8. **Pas de compteurs agrégés.** Aucun `likeCount`, `playCount`, `averageScore` sur un quiz. L'app ne peut afficher que « j'aime / je n'aime pas », pas « 243 personnes ont aimé ».
9. **Pas d'endpoint « mes espèces à réviser ».** Les erreurs de partie sont stockées et renvoyées avec l'historique, mais l'agrégation « révise ce que tu rates » est explicitement « a later slice ».
10. **Pas de favoris d'espèces.** `UserFavoriteSpecies` est dessiné dans le PUML `user`, non implémenté.
11. **Pas de pagination** sur : liste d'amis, demandes en attente, blocages, likes, historique de parties, progression. Uniquement `search` et `feed` sont paginés.
12. **Pas d'items espèces dans le feed** (`FeedItemType.SPECIES` réservé, vide), **pas de ranking**, **pas de géolocalisation**.
13. **Pas de consultation d'observation complète** (date, lieu, observateur, statut de vérification) — seules les URLs de médias sortent.
14. **Pas de notifications** (ni push, ni in-app) — explicitement hors scope de la slice sociale.
15. **Pas de modération** malgré l'existence d'un rôle `MODERATOR` et d'annotations `@CanModerate` : aucun endpoint de signalement/modération.
16. **Pas de miniatures / redimensionnement d'images.** Décision « metadata cache only » : le mobile télécharge des images pleine taille depuis des CDN tiers hétérogènes. Impact direct sur la perf perçue et la consommation data d'un quiz.

### 3.3 Points de fragilité techniques à connaître

- Le cache d'observations se remplit **à l'enregistrement du taxon** (eager, 5-10 occurrences, best-effort — un échec GBIF ne fait pas échouer l'enregistrement) et **à la demande** (lazy, read-through : si le cache est insuffisant, le serveur complète en synchrone depuis GBIF). Donc `GET .../images` peut avoir une latence très variable (jusqu'à 15 s de timeout requête GBIF configuré). Le mobile doit prévoir un état de chargement long et un fallback.
- `getPreviewImagesForTaxa` est **cache-only** et ne complète jamais : un taxon à cache froid n'a simplement pas de preview. Les cartes de feed doivent gérer l'absence d'image.
- Deux tests d'intégration serveur (`ApplicationTests`, `ModulithHierarchyBootTest`) sont des échecs pré-existants documentés.
- Il existe un système de **seeders** (`./seed up`, type DEV/PROD) avec un `quiz:demo-quizzes` qui enregistre de vrais taxons GBIF — utile pour un environnement de démo mobile.

---

## 4. Auth, comptes, social, gamification, progression

### 4.1 Auth (Keycloak / OIDC)

- Le backend est un **resource server OAuth2** : il ne fait que **valider** des JWT émis par Keycloak. Il n'y a **aucun endpoint d'inscription, de login, de reset de mot de passe ou de gestion de compte** côté API — tout cela se passe chez Keycloak (le mobile fait déjà du AppAuth + PKCE).
- Dev : Keycloak sur `:8095`, Postgres sur `:5455` (`README.md`, `dev/docker-compose.yaml`).
- **Claim `roles` à plat** : le client Keycloak est configuré pour émettre `"roles": ["ADMIN"]` et **non** le `realm_access.roles` imbriqué par défaut. Point de configuration à ne pas casser.
- Rôles : `USER`, `ADMIN`, `MODERATOR` (`Role` enum dans `user-api` = source de vérité, doit correspondre exactement aux noms des rôles de realm Keycloak). Une valeur inconnue dans le claim est silencieusement ignorée.
- Règle par défaut : tout `/api/**` est `authenticated()`. Exceptions `permitAll` : `GET /api/v1/quizzes/search`, `GET /api/v1/feed`, `/api/test/**`, `/error`, `/actuator/**`, swagger. Tout le reste est `denyAll`.
- Session **STATELESS**, CSRF désactivé, CORS limité à `localhost:4040/8080/8090` en dev (à ajuster pour le mobile — sans objet pour une app native, mais bloquant pour un éventuel wrapper web).
- Pas de refresh côté API : la gestion de cycle de vie du token est entièrement à la charge du client (déjà implémenté côté mobile).

### 4.2 Comptes utilisateur

Voir §1.5 : pas de table utilisateur, pas de profil applicatif, pas d'avatar, pas de préférences. Toute donnée de profil affichée par le mobile vient soit du JWT (soi-même uniquement), soit de nulle part.

### 4.3 Social

Amitiés + blocages complets et fonctionnels côté backend (§2.4), mais inexploitables faute d'annuaire utilisateur (§3.1-3). Le graphe d'amis a **une** exploitation produit réelle aujourd'hui : le scoping `QuizVisibility.FRIEND` dans la recherche de quiz (`SearchQuizzesUseCase` appelle `FriendshipApi.getFriends` à chaque requête).

### 4.4 Gamification — **absente**

Recherche exhaustive (`xp`, `experience`, `level`, `leaderboard`, `classement`, `streak`, `ranking`, `badge`) : **aucune occurrence** dans le code, les specs ou les modèles de domaine. Il n'existe :
- ni XP / points d'expérience,
- ni niveau,
- ni série (streak) de jours consécutifs,
- ni classement / leaderboard (ni global, ni entre amis),
- ni badge / succès / trophée,
- ni notion de difficulté.

Le mot « ranking » n'apparaît que pour le **futur** `FeedRankingPolicy` (tri du feed), qui n'a rien à voir avec un classement de joueurs.

**Conséquence PRD :** toute mécanique de gamification du MVP mobile devra être soit purement locale (donc non partagée entre appareils, non sociale), soit accompagnée d'un développement backend dédié.

### 4.5 Progression

La seule progression persistée est `UserQuizProgression` : `(userId, quizId) → bestScore, timesPlayed, lastPlayedAt`. C'est une progression **par quiz**, pas par espèce et pas globale.

Il n'existe **aucune notion de maîtrise par espèce/taxon**, alors que la donnée brute existe : chaque partie stocke la liste `(correctTaxonId, answeredTaxonId)` des erreurs. C'est la matière première d'un futur moteur de révision, mais elle n'est ni agrégée, ni exposée autrement que dans l'historique brut.

---

## 5. FSRS / répétition espacée côté serveur — **rien**

Recherche exhaustive sur `fsrs`, `spaced`, `repetition`, `srs`, `leitner`, `anki`, `stability`, `retrievability`, `due`, `interval` dans tout le repo backend (hors `.context/` et `target/`) : **aucune trace**.

Il n'existe côté serveur :
- aucun module, entité ou table de scheduling de révision ;
- aucun champ `dueDate`, `interval`, `easeFactor`, `stability`, `difficulty`, `lapses`, `reps` ;
- aucun endpoint « quelles cartes réviser aujourd'hui » ;
- aucune mention de FSRS dans les specs, les PUML ou `AGENTS.md`.

Les seules briques **adjacentes** existantes :
1. `UserQuizGameError` (`correctTaxonId`, `answeredTaxonId`) : le signal d'échec par espèce, horodaté via la partie qui le porte. C'est exactement l'entrée d'un algorithme de répétition espacée.
2. `SystemGeneratedQuiz` / `assignedTo` : le réceptacle prévu pour un quiz personnalisé généré par le système — le véhicule naturel d'une session de révision, mais sans workflow de génération.
3. La remarque de la spec play-records : « a dedicated "review my missed species" aggregation endpoint … is a later slice ».

**Conséquence PRD :** si le MVP mobile veut du FSRS, deux voies :
- **(a) FSRS 100 % client** — le mobile tient son propre état de scheduling en base locale, alimenté par ses parties ; le serveur ne sert que de source de contenu et d'historique. Faisable immédiatement, mais l'état ne suit pas l'utilisateur entre appareils et n'est pas synchronisable.
- **(b) FSRS serveur** — nouveau bounded context (ou slice `quiz`) à spécifier : état par `(userId, taxonId)`, endpoint « cartes dues », génération de quiz de révision via `SystemGeneratedQuiz`. Développement backend à chiffrer, non commencé.

---

## 6. Relation à GBIF : ce que le backend stocke vs. ce qu'il proxie

### 6.1 Position de principe

**GBIF est la taxonomie de référence de Plantaludum, pas une simple source d'import.** L'id interne d'un taxon *est* sa `gbifUsageKey`. Il n'y a pas de table de correspondance, pas d'id de substitution.

### 6.2 Ce que le backend stocke lui-même

| Donnée | Stockée ? | Détail |
|---|---|---|
| Taxon (nom scientifique, authorship, lignée d'ancêtres, clés GBIF) | **Oui** | tables `taxon` + `taxon_ancestor` |
| Noms vernaculaires | **Non** | non implémenté (cible PUML) |
| Synonymes, statut taxonomique | **Non** | non implémenté (cible PUML) |
| Occurrences GBIF (métadonnées : date, lieu, observateur, identification) | **Oui, en cache** | table `observation`, dédoublonnée par `gbif_id` (unique) |
| Médias (URL, type, titre, attribution, licence, réutilisabilité) | **Oui, métadonnées seulement** | table enfant `media`, cascade |
| **Fichiers images** | **Non** | pas de ré-hébergement, pas de blob storage, pas de CDN, pas de miniatures. Les URL pointent vers iNaturalist / Pl@ntNet / CDN GBIF |

### 6.3 Ce que le backend proxie / va chercher

- **Un seul appel GBIF est implémenté** : `occurrence.search.searchOccurrence(taxonKey=[taxonId], mediaType=["StillImage"], occurrenceStatus=PRESENT, limit=N)`, via le SDK Kotlin `org.plantaludum.gbif:gbif-api-kotlin-sdk` (Ktor). Un unique bean `GbifClient` singleton, timeouts externalisés (`observation.gbif.*`, défaut 5 s connect / 15 s requête). L'endpoint expérimental `/occurrence/experimental/multimedia/species/{taxonKey}` a été écarté (non typé, pas de filtre `PRESENT`).
- Les endpoints GBIF utilisés **ne requièrent aucune authentification**.
- Déclenchement : **eager** à l'enregistrement d'un taxon (best-effort, ~5-10 occurrences), **lazy** en read-through quand le cache est insuffisant pour la limite demandée. **Aucun batch planifié.**
- Le backend **ne proxie rien d'autre** : ni la recherche d'espèces GBIF (`/species/search`), ni les noms vernaculaires, ni les fiches taxon complètes, ni les cartes de répartition, ni les images en direct.

### 6.4 Ce qui reste à la charge du client

- **L'affichage des images** : requêtes HTTP directes vers des domaines tiers (donc : pas de header d'auth, mais aussi pas de contrôle sur la disponibilité, la taille ni le format).
- **L'attribution et la licence** : `attributionText` + `licenseType` sont fournis ; les afficher est une obligation légale, pas une option UI. Seuls les médias `allowsReuse = true` doivent être montrés (le backend ne met déjà en cache que ceux-là).
- **La recherche d'espèces** : si le mobile a besoin d'une autocomplétion « cherche une plante », il devra soit taper GBIF directement (`/species/suggest`, `/species/search`), soit attendre une route backend. Comme l'id Plantaludum = `usageKey` GBIF, un résultat GBIF est directement utilisable comme identifiant de quiz — **à condition que le taxon ait été enregistré côté backend** (sinon `GET /api/v1/taxons/{id}` renvoie 404 et `POST /api/v1/taxons` est réservé aux ADMIN).

---

## 7. Références fichiers

- Specs : `api/docs/specs/2026-07-03-taxon-module-design.md`, `2026-07-04-observation-module-design.md`, `2026-07-04-user-module-cleanup-design.md`, `2026-07-05-user-social-slice-design.md`, `2026-07-06-quiz-play-records-slice-design.md` ; `api/docs/superpowers/specs/2026-07-11-quiz-search-design.md`, `2026-07-14-user-feed-design.md`.
- Modèles de domaine : `api/docs/domains/plantaludum-context-map.puml`, `docs/domains/taxon/plantaludum-taxon-context-2.puml`, `docs/domains/quiz/plantaludum-quiz-context-1.puml`, `docs/domains/user/plantaludum-user-context.puml`, `docs/domains/observation/plantaludum-observation-context-3.puml`.
- Contrats : `api/{taxon,quiz,observation,user,feed}-api/src/main/kotlin/.../application/port/in/*.kt`.
- Surface HTTP : `api/sdk/specs/api-docs.json` (OpenAPI 3.1) ; `api/*/src/main/kotlin/.../adapter/in/web/V1*Paths.kt`.
- Sécurité : `api/server/src/main/kotlin/org/plantaludum/base/server/config/SecurityConfig.kt` ; `api/docs/roles-and-permissions.md`.
- SDK client KMP : `api/sdk/README.md`, `api/sdk/src/commonMain/kotlin/org/plantaludum/api/sdk/`.
- Données de démo : `api/docs/seeders.md`, `api/quiz/.../seeders/DemoQuizzesSeeder.kt`.
