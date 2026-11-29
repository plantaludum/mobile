# Architecture de persistance scalable

**Date :** 2026-07-13
**Statut :** approuvé (design), à planifier
**Contexte :** fait suite à [le cache offline](2026-07-13-offline-cache-design.md). Le
`core/database/` actuel est plat (`QuizCacheEntities.kt`, `QuizWithTaxons.kt`, `QuizDao.kt`,
`PlantaludumDatabase.kt`, `di/`). L'app va persister beaucoup plus (nombreuses entités Room,
politiques de durabilité distinctes, autres backends). On restructure avant que ça devienne un
fourre-tout.

## Décisions cadrées

1. **Une seule base Room** (pas de base séparée cache/durable) — préserve jointures et FK entre
   données durables et données de cache.
2. **Entités/DAO centralisés** dans `core/database`, organisés **par domaine** (sous-packages), pas
   par feature ni par module Gradle.
3. **Cache vs durable = politique**, exprimée par convention + purge centralisée, pas par base ni
   par dossier.
4. **Couche `LocalDataSource` par feature** conservée (symétrie avec `RemoteDataSource`).
5. **Frontière Room = `core/database`** : entités ET DAO y restent ; les features n'hébergent jamais
   de DAO.

## 1. Topologie de persistance (niveau `core/`)

Chaque backend = un package `core` dédié ; les features dépendent de ceux qu'elles utilisent.
Convention définie maintenant, implémentation au besoin (pas de code spéculatif) :

```
core/
  database/     Room : relationnel (cache + durable). Objet de cette spec.
  security/     SecureStorage existant (key-value chiffré : tokens).
  preferences/  [futur] DataStore key-value (réglages, flags) — créé quand une feature le demande.
  files/        [futur] gros médias / blobs sur disque — idem.
```

## 2. Structure interne de `core/database`

Organisation par domaine ; l'infra Room isolée à la racine. Chaque nouveau domaine = un
sous-package, jamais un fichier de plus à la racine.

```
core/database/
  PlantaludumDatabase.kt        @Database agrégateur + PlantaludumDatabaseConstructor + getRoomDatabase()
  di/DatabaseModule.kt          fournit la base + tous les DAO (dont le maintenance DAO)
  converters/                   [futur] TypeConverters partagés
  maintenance/
    CacheMaintenanceDao.kt      clearCache() : purge ciblée des tables « cache »
  quiz/
    QuizEntity.kt
    TaxonEntity.kt
    QuizTaxonCrossRef.kt
    QuizWithTaxons.kt
    QuizDao.kt
  <domaine suivant>/ ...
```

Le `@Database` agrège les entités de tous les sous-packages et expose un DAO par domaine + le
maintenance DAO.

**Invariant :** `core/database` ne dépend jamais des modèles domaine des features (aucun
`import org.plantaludum.mobileapp.features.*.domain.*`). Les DAO parlent « lignes SQL » (entités
Room uniquement).

## 3. Politique cache vs durable (une seule base)

La durabilité est une **convention documentée + une opération de purge centralisée** :

- Chaque entité porte en KDoc son statut : `cache` (TTL, purgeable, effaçable au logout) ou
  `durable` (favoris, téléchargements, brouillons — survit à tout).
- `CacheMaintenanceDao.clearCache()` est le **seul** endroit qui connaît les tables jetables ; il
  liste explicitement les `DELETE FROM <table_cache>`. Appelé au **logout** (la purge sous pression
  disque viendra avec un vrai besoin).
- Les tables durables ne sont jamais touchées par `clearCache()`.
- **Pas de FK `CASCADE` traversant la frontière cache→durable** : une donnée durable qui référence
  du cache (ex. futur favori → taxon) reste valide si le cache est purgé (re-fetch au besoin). Les
  FK/cascades existantes restent internes au groupe cache (quiz/taxon/cross-ref sont tous `cache`).

Les entités actuelles (`QuizEntity`, `TaxonEntity`, `QuizTaxonCrossRef`) sont toutes **cache**.

## 4. Consommation côté feature (symétrie avec le remote)

On introduit un `LocalDataSource` par domaine, calqué sur `RemoteDataSource` :

```
features/explore/data/
  local/
    QuizLocalDataSource.kt        interface (parle domaine)
    RoomQuizLocalDataSource.kt    impl : injecte QuizDao, mappe entity ↔ domaine
    QuizCacheMapper.kt            mappers entity ↔ domaine (déplacé depuis data/mappers)
  repository/
    DefaultQuizRepository.kt      dépend de QuizRemoteDataSource + QuizLocalDataSource
```

- `QuizLocalDataSource` expose des opérations domaine : `getCachedQuizzes(): List<Quiz>`,
  `replaceFeed(quizzes: List<Quiz>)`.
- `RoomQuizLocalDataSource` injecte `QuizDao`, applique les mappers (`toCache`, `toQuiz`) et gère le
  timestamp `cachedAt`.
- `DefaultQuizRepository` ne connaît plus le DAO : il orchestre `QuizRemoteDataSource` +
  `QuizLocalDataSource` (logique cache-fallback inchangée).

Gain : testabilité (faker le `LocalDataSource`), et un domaine peut changer de backend sans toucher
au repository.

## 5. Refactoring du code existant

- `QuizCacheEntities.kt` → éclaté en `quiz/QuizEntity.kt`, `quiz/TaxonEntity.kt`,
  `quiz/QuizTaxonCrossRef.kt`.
- `QuizWithTaxons.kt`, `QuizDao.kt` → `quiz/`.
- `PlantaludumDatabase.kt`, `di/DatabaseModule.kt` inchangés de rôle ; imports mis à jour.
- Nouveau `maintenance/CacheMaintenanceDao.kt` (`clearCache()` sur quiz/taxon/cross-ref) ; exposé par
  `PlantaludumDatabase.cacheMaintenanceDao()` et fourni par `databaseModule`.
- Nouveau `features/explore/data/local/QuizLocalDataSource` + `RoomQuizLocalDataSource` ; le
  timestamp et les appels DAO (`replaceFeed`, `getQuizzesWithTaxons`) migrent du repository vers
  l'impl.
- `QuizCacheMapper.kt` déplacé de `data/mappers/` vers `data/local/`.
- `DefaultQuizRepository` réécrit contre `QuizLocalDataSource` (plus d'`import ...core.database...`).
- `exploreModule` (Koin) : ajout `singleOf(::RoomQuizLocalDataSource).bind<QuizLocalDataSource>()`.
- Branchement `clearCache()` au logout (dans le flux de déconnexion de `SessionRepository` / auth).

## Tests

- Les tests existants (`QuizCacheTest`) sont adaptés : le `FakeQuizDao` reste pour tester
  `replaceFeed`/DAO ; on ajoute un `FakeQuizLocalDataSource` pour tester `DefaultQuizRepository` au
  niveau domaine (succès → persiste, erreur réseau + cache → sert le local, cache vide → erreur).
- `CacheMaintenanceDao.clearCache()` : test (via `FakeQuizDao` étendu ou instrumenté) vérifiant que
  les tables cache sont vidées.

## Hors périmètre / plus tard

- Backends `preferences/` (DataStore) et `files/` : convention posée, pas d'implémentation.
- Purge de cache sous pression disque / quota (seul le clear au logout est câblé).
- `converters/` : créé au premier `TypeConverter` nécessaire.
- Découpage en modules Gradle : non retenu à ce stade.