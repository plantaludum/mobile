# Quickstart — EXP-01 Parcourir les quiz disponibles

**Date**: 2026-11-29 | Guide de validation (pas d'implémentation)

## Prérequis
- Dépôts côte à côte : `plantaludum/api` et `plantaludum/mobile` (le mobile fait `includeBuild("../api/sdk")`).
- JDK + Maven pour l'API ; JDK + Gradle (wrapper) pour le mobile ; PostgreSQL pour l'API (Testcontainers pour les tests).
- Cartes/seed : `./seed up --type prod --only quiz:editorial-quizzes`.

## Séquence de validation

### 1. API — contrat + vernaculaire + seed
```bash
cd plantaludum/api
mvn -pl taxon -am test        # domaine, persistance (Testcontainers), migration vernacular, web
mvn -pl quiz -am test         # search controller (enveloppe), mapper vernacularName
mvn -pl feed -am test         # feed enveloppe + vernaculaire
mvn test                      # avant merge transverse
```

### 2. API — régénération SDK
```bash
# API démarrée (springdoc exposé sur /v3/api-docs)
cd plantaludum/api/sdk
./scripts/generate.sh
git diff -- specs/api-docs.json   # doit faire apparaître QuizSearchPageDtoOut / FeedPageDtoOut + totalPages
```

### 3. API — seed des quiz GLOBAL éditoriaux
```bash
cd plantaludum/api
./seed up --type prod --only quiz:editorial-quizzes
# vérifier : GET /api/v1/quizzes/search?size=5 sans Authorization renvoie items non vide, visibility=GLOBAL
```

### 4. Mobile — build + tests
```bash
cd plantaludum/mobile
./gradlew :shared:testAndroidHostTest
./gradlew :shared:iosSimulatorArm64Test
./gradlew :androidApp:assembleDebug
```

## Scénarios de validation end-to-end (spec)

| # | Scénario | Attendu |
|---|---|---|
| V1 | Ouvrir Explorer anonyme (API seedée) | Liste non vide, quiz GLOBAL uniquement, ordre création décroissante |
| V2 | Ouvrir Explorer connecté | GLOBAL + ses quiz + FRIEND d'amis |
| V3 | Faire défiler au-delà de la 1ʳᵉ page | Page suivante chargée automatiquement ; arrêt propre en fin de liste |
| V4 | Carte avec espèce ayant un vernaculaire FR | Nom scientifique **et** vernaculaire visibles ; attribution affichée |
| V5 | Carte avec espèce sans vernaculaire FR | Repli sur le nom scientifique, carte lisible, pas de crash |
| V6 | Espèce sans image | Placeholder, pas de crash |
| V7 | Erreur réseau + cache vide | Message d'erreur + « Réessayer » fonctionnel |
| V8 | Recharger des données taxon déjà en cache | Aucune requête taxon redondante (SC-006) |
| V9 | Couper réseau après un premier chargement | Quiz en cache affichés (best-effort) |
| V10 | Déconnexion | Cache purgé |

## Points d'attention
- `MIN_SPECIES = 4` : ne pas seeder de quiz < 4 espèces (casse la page search/feed).
- Le libellé `scientificName` est le nom **complet** (`Bellis perennis L.`).
- Ne pas lancer `implement` avant `/speckit.analyze` sans divergence critique/élevée + validation lead.
