# Quickstart — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 | Guide de validation (pas d'implémentation)

## Prérequis

- Dépôts côte à côte : `plantaludum/api` et `plantaludum/mobile` (le mobile fait `includeBuild("../api/sdk")`).
- JDK + Maven pour l'API ; JDK + Gradle (wrapper) pour le mobile ; PostgreSQL pour l'API (Testcontainers pour les tests).
- SDK **0.2.0** déjà publié et déclaré (`gradle/libs.versions.toml`) : **aucun** changement de SDK requis par EXP-02A.
- Catalogue : seed existant (`./seed up --type prod --only quiz:editorial-quizzes`) — au moins 2 quiz GLOBAL avec des titres distincts ; idéalement > 20 quiz pour valider le défilement infini (seed DEV `quiz:demo-quizzes` en complément).

## Séquence de validation

### 1. API — tranche pg_trgm (indépendante, sans contrat)

```bash
cd plantaludum/api
mvn -pl quiz -am test        # échappement jokers + sémantique titre inchangée + extension/index via Testcontainers
mvn -N liquibase:update      # applique quiz-3 (pg_trgm) + quiz-4 (index trigram) sur la base dev (5455)
mvn test                     # avant merge transverse
git status --porcelain sdk/  # doit être vide : aucun changement de contrat
```

Vérification de l'index sur la base dev (après migration) :
```sql
SELECT extname FROM pg_extension WHERE extname = 'pg_trgm';                 -- 1 ligne
SELECT indexname FROM pg_indexes WHERE tablename = 'quiz'
  AND indexname = 'idx_quiz_name_trgm';                                     -- 1 ligne
EXPLAIN SELECT id FROM quiz WHERE lower(name) LIKE lower('%flore%');        -- plan documenté
```

### 2. API — vérification manuelle du filtre titre

```bash
curl -s 'http://localhost:8080/api/v1/quizzes/search?name=flore&size=5'       # sous-chaîne, casse ignorée
curl -s 'http://localhost:8080/api/v1/quizzes/search?name=100%25&size=5'     # '%' littéral, pas un joker
```

### 3. Mobile — gates

```bash
cd plantaludum/mobile
./gradlew :shared:testAndroidHostTest
./gradlew :shared:iosSimulatorArm64Test      # code commun touché
./gradlew :androidApp:assembleDebug
```

## Scénarios de validation end-to-end (spec)

| # | Scénario | Attendu |
|---|---|---|
| V1 | Ouvrir l'onglet Rechercher sans saisie (anonyme ou connecté) | Écran d'invitation, **aucune requête** réseau émise |
| V2 | Saisir 1 caractère puis s'arrêter | Invitation « au moins 2 caractères », aucune requête |
| V3 | Saisir un mot d'un titre de quiz accessible (casse différente) | Résultats après ~300 ms ; carte quiz complète (nom, plantes, image + attribution, scientifique + vernaculaire) |
| V4 | Saisir un terme sans correspondance | « Aucun résultat » explicite, distinct de l'état initial |
| V5 | Saisir un terme qui matche un nom d'espèce mais aucun titre | Aucun résultat (Q1=B : titre seul ; comportement attendu, pas un bug) |
| V6 | Saisir puis corriger le terme pendant une requête en vol | Aucun résultat du terme précédent ne s'affiche ; liste repart du début |
| V7 | Catalogue > 1 page de résultats : faire défiler | Page suivante automatique, sans doublon ; arrêt propre en fin de liste |
| V8 | Couper le réseau, chercher | Erreur + « Réessayer » ; **jamais** le cache Explorer comme résultats |
| V9 | Rechercher, puis revenir à Explorer | Liste Explorer inchangée (position, contenu, bannière hors ligne) — cache intact |
| V10 | Anonyme : chercher un titre d'un quiz privé/amis connu | Aucun quiz non GLOBAL n'apparaît ; connecté : mêmes permissions que Explorer |
| V11 | Segments Espèces / Personnes | Visibles mais inertes (pas d'action, pas de crash) ; icône filtre visible mais inerte |

## Points d'attention

- **Implémentation retenue (mobile)** : barre de recherche = repli `OutlinedTextField` + icônes (le `SearchBar` Material3 de `1.11.0-alpha07` est un conteneur dépliant inadapté au champ persistant + segments + liste) ; aucun écart fonctionnel, spec inchangée.
- **Gate iOS filtrée** : `./gradlew :shared:iosSimulatorArm64Test --tests "org.plantaludum.mobileapp.features.search.*"` exécute les deux classes EXP-02A (24 tests) sans rejouer toute la suite native.
- **Port de l'hôte** : avant de soupçonner le code, vérifier le conflit de port loopback (cf. procédure EXP-01 dans `specs/001-parcourir-quiz-disponibles/quickstart.md` — le flavor `dev` vise `:8081`).
- **Accents** : « espece » ne trouve pas « espèce » (sémantique inchangée du filtre) — limitation documentée, état vide, pas une erreur.
- **Jokers** : `%` et `_` saisis dans la barre sont littéraux (après la tranche API) ; avant la déployer, ils reviendraient en résultats élargis — déployer la tranche API avec ou avant la validation mobile.
- **Volume** : sans tranche API, la recherche reste correcte (parcours séquentiel) ; l'index est une optimisation, pas un prérequis fonctionnel.
- **Material3 alpha** : si `SearchBar` n'est pas disponible dans `1.11.0-alpha07`, le repli visuel est `OutlinedTextField` + icônes — équivalent fonctionnel, spec inchangée (décision d'implémentation consignée).
- Ne pas lancer `implement` avant `/speckit.analyze` sans divergence critique/élevée + validation lead.
