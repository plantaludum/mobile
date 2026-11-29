# Cache de persistance offline (quiz / taxons)

**Date :** 2026-07-13
**Statut :** approuvé (design), à planifier

## Objectif

Mettre en cache les requêtes vers l'API Plantaludum pour (a) réduire la charge
API et (b) permettre un fonctionnement offline « best effort » sur les données
déjà consultées. Modèle retenu : **cache-fallback / TTL** — réseau d'abord, la
copie locale sert de repli en l'absence de réseau.

## Périmètre

**Inclus** — le graphe quiz Plantaludum :
- `Quiz` (id, name, isFavorite)
- Les taxons référencés par un quiz (un `QuizSpecies` du domaine = une référence
  à un taxon ; nom scientifique, nom commun, url d'image sont des attributs du
  taxon)
- L'URL de média de chaque taxon (métadonnée uniquement — voir Images)

**Exclus :**
- Onboarding GBIF : renvoie des occurrences **aléatoires**, aucun intérêt à les
  persister pour l'offline. À reconsidérer si l'onboarding sert un jour des
  données stables.
- Les **octets** des images : gérés par le cache disque de Coil3, pas par Room.

## Architecture

Une **seule base Room** pour toute l'app, code centralisé dans un nouveau
package `core/database` (les features injectent le DAO dont elles ont besoin ;
dépendance core←feature naturelle). Aucun changement aux modèles de domaine
existants (`Quiz`, `QuizSpecies`).

### Schéma

Base `PlantaludumDatabase`, tables normalisées (nom/image portés par le taxon,
donc pas dupliqués par quiz) :

| Entité | Champs |
|---|---|
| `QuizEntity` | `id: String` (PK), `name: String`, `isFavorite: Boolean`, `cachedAt: Long` |
| `TaxonEntity` | `taxonId: Long` (PK), `scientificName: String`, `commonName: String?`, `imageUrl: String?`, `cachedAt: Long` |
| `QuizTaxonCrossRef` | `quizId: String`, `taxonId: Long`, `position: Int` — PK composite `(quizId, taxonId)` |

Lecture via une requête `@Transaction` renvoyant un `QuizWithTaxons`
(`@Relation` many-to-many `QuizEntity` ↔ `TaxonEntity` via `QuizTaxonCrossRef`),
mappée vers le domaine `Quiz`.

`cachedAt` est un timestamp epoch-millis (marqueur de fraîcheur, TTL indicatif
**24 h**). Le TTL n'empêche jamais de servir le stale en l'absence de réseau.

### DAO (`QuizDao`)

- `getQuizzesWithTaxons(): List<QuizWithTaxons>` — `@Transaction`, ordonné par
  `position`.
- `replaceFeed(quizzes, taxons, crossRefs)` — `@Transaction` : upsert des taxons,
  upsert des quiz, **remplacement** des cross-refs du feed (voir décision
  ci-dessous), avec `cachedAt = now`.
- Upserts via `@Upsert`.

### Flux — `DefaultQuizRepository`

```
getQuizzes(count):
  remote = remoteDataSource.searchQuizzes(count)
    succès  -> dao.replaceFeed(...)                 // persiste taxons + quiz + crossrefs
               return remote.map { it.toQuiz() }
    erreur réseau (DataError.Remote) -> local = dao.getQuizzesWithTaxons()
               return local.map { it.toQuiz() } si non vide,
               sinon l'erreur d'origine
```

Le repo dépend désormais du `QuizDao` en plus du `QuizRemoteDataSource`.

### Décisions

- **Feed remplacé, pas accumulé** : chaque fetch réussi remplace la liste de quiz
  du feed (`replaceFeed`) plutôt que d'accumuler indéfiniment. Évite une base qui
  gonfle avec des quiz jamais revus. Les taxons sont upsert (partagés entre
  quiz), les quiz hors feed courant et leurs cross-refs sont purgés.
- **`isFavorite` local** : porté par `QuizEntity`, survit au remplacement du feed
  (préserver la valeur locale au moment du upsert d'un quiz déjà présent).
- **TTL 24 h** : indicatif ; utilisé pour signaler la fraîcheur, jamais pour
  refuser de servir le stale offline.

## Images (Coil3)

Configurer l'`ImageLoader` avec un `DiskCache` explicite (~256 Mo) sur Android et
iOS. Pas de stockage binaire maison : Coil disk-cache déjà les octets ; on
augmente la taille et on s'assure que le cache disque est actif sur les deux
plateformes. Offline « best effort » (une image peu vue peut être évincée par le
LRU), cohérent avec le modèle TTL.

## Câblage

- **`databaseModule`** (nouveau module Koin dans `core/database/di`) : fournit
  `PlantaludumDatabase` et les DAO. Enregistré dans `core/di/initKoin.kt`
  `modules(...)`.
- **Construction de la base** : `expect/actual` builder Room KMP + le
  `BundledSQLiteDriver` (déjà en deps, `libs.androidx.sqlite.bundled`). Android
  utilise le `Context` fourni par `platformModule` ; iOS résout un chemin sous
  `NSDocumentDirectory`.
- **Build** : décommenter `add("kspIosArm64", libs.androidx.room.compiler)` dans
  `shared/build.gradle.kts` (sinon la génération Room échoue sur build iPhone
  réel — seuls `kspAndroid` et `kspIosSimulatorArm64` sont actifs aujourd'hui).

## Tests

Test host Android (`./gradlew :shared:testAndroidHostTest`), Room en in-memory :
- `QuizDao` : `replaceFeed` puis `getQuizzesWithTaxons` restitue la relation
  many-to-many ordonnée ; le remplacement du feed purge les quiz hors feed mais
  conserve les taxons partagés ; `isFavorite` préservé sur re-upsert.
- `DefaultQuizRepository` : succès → persiste et renvoie le remote ; erreur réseau
  + cache non vide → renvoie le local ; erreur réseau + cache vide → renvoie
  l'erreur.

## Hors périmètre / plus tard

- Offline-first complet (Room source de vérité + sync) et épinglage explicite de
  quiz : non retenus pour cette itération.
- Cache du GBIF / onboarding.
- Stockage binaire maison des images.