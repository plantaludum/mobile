# Quickstart — EXP-02A Rechercher un quiz

**Date**: 2026-12-01 (amendé le 2026-12-02 pour le remplacement FTS natif : V12/V12b/V14 réécrits, procédure de relance 8081) | Guide de validation (pas d'implémentation)

## Prérequis

- Dépôts côte à côte : `plantaludum/api` et `plantaludum/mobile` (le mobile fait `includeBuild("../api/sdk")`).
- JDK + Maven pour l'API ; JDK + Gradle (wrapper) pour le mobile ; PostgreSQL pour l'API (Testcontainers pour les tests).
- SDK **0.2.0** déjà publié et déclaré (`gradle/libs.versions.toml`) : **aucun** changement de SDK requis par EXP-02A.
- Catalogue : seed existant (`./seed up --type prod --only quiz:editorial-quizzes`) — au moins 2 quiz GLOBAL avec des titres distincts ; idéalement > 20 quiz pour valider le défilement infini (seed DEV `quiz:demo-quizzes` en complément).

## Séquence de validation

### 1. API — recherche par titre : FTS natif (remplacement 2026-12-02, sans contrat)

```bash
cd plantaludum/api
mvn -pl quiz -am test        # FTS : critère user « pres fleur », ET + préfixes, ordre pertinence
mvn -N liquibase:update      # changelog reconsolidé : quiz-3 (unaccent seul) + quiz-4 (fonction) + quiz-5 (colonne générée + GIN)
mvn clean test               # avant merge transverse — clean exigé (caches kotlin-ic)
git status --porcelain sdk/  # doit être vide : aucun changement de contrat
```

⚠️ **Réconciliation dev** (reconsolidation) : rollback des changeSets actuels puis update — `mvn -N liquibase:rollback -Dliquibase.rollbackCount=3` puis `mvn -N liquibase:update` (l'index trigram et `pg_trgm` quittent le schéma). Les trois changeSets concernés sont `quiz-3..5`, dans l'ancienne version comme dans la version reconsolidée du changelog — vérifier `DATABASECHANGELOG` si la base a divergé.

⚠️ **Relance de l'instance 8081 avant toute validation** (cause du faux V12 précédent — `specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md`) : l'instance servait un jar `~/.m2` du 29 novembre. Procédure : **`mvn -DskipTests install`**, puis relance avec `SERVER_PORT=8081 mvn -pl server spring-boot:run`, et `curl -s -o /dev/null -w '%{http_code}\n' 'http://localhost:8081/actuator/health'` (200 attendu) avant tout scénario.

Vérification sur la base dev (après migration reconsolidée) :
```sql
SELECT extname FROM pg_extension WHERE extname IN ('pg_trgm', 'unaccent');  -- 'unaccent' SEUL
SELECT indexname FROM pg_indexes WHERE tablename = 'quiz';                 -- idx_quiz_name_search (GIN) ; idx_quiz_name_trgm ABSENT
SELECT to_tsvector('simple', plantaludum_unaccent('Les fleurs des prés'));
-- lexèmes attendus : 'les', 'fleurs', 'des', 'pres' — config `simple` : casse normalisée et accents retirés,
-- mais AUCUN stemming ni mot vide (donc 'fleurs' reste 'fleurs', et 'les'/'des' restent indexés)
EXPLAIN SELECT id FROM quiz
  WHERE name_search @@ to_tsquery('simple', 'pres:* & fleur:*');          -- Bitmap Index Scan sur idx_quiz_name_search
```

### 2. API — vérification manuelle du filtre titre

Instance visée : celle relancée ci-dessus sur **:8081** (celle que le mobile `dev` appelle).

```bash
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=pres%20fleur&size=5'  # CRITÈRE USER : « Les fleurs des prés » DOIT ressortir
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=pres&size=5'           # « pres » seul : toujours trouvé (préfixe + unaccent)
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=fleur&size=5'          # préfixe : « fleur » trouve « fleurs »
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=pres%25_%21&size=5'   # aucun mot valide → page vide documentée (jokers inert)
curl -s 'http://localhost:8081/api/v1/feed?size=5'                              # endpoint feed (Explorer) : mêmes quiz, tri CREATED_AT DESC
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
| V12 | **FTS natif déployé** : saisir « pres fleur », puis « pres » seul | **Critère user** : « pres fleur » retourne « Les fleurs des prés » (ET tous les mots + préfixes, casse et accents ignorés) ; « pres » seul le retourne aussi ; sur le seed éditorial seul, « pres jardin » ne retourne **rien** (chaque titre n'a qu'un des deux mots — ET strict) |
| V12b | FTS : préfixes, accents, casse, jokers inert | « fleur » trouve « Les fleurs des prés » **et** « Les fleurs du jardin » (préfixe) ; « pres » et « prés » trouvent le même quiz (accent ignoré — le seed éditorial ne contient pas de titre « Espèces » : ce cas est couvert par les tests api, pas par le catalogue seedé) ; « PRES FLEUR » en majuscules trouve le quiz ; « %_! » (aucun mot valide) → page vide documentée, pas d'erreur |
| V13 | **Correctif endpoint feed** : ouvrir Explorer (V1–V3 d'EXP-01) | UI inchangée ; le trafic réseau passe par `GET /api/v1/feed` (tri serveur, cache/offline intacts, aucune régression des états d'EXP-01) |
| V14 | Ordre des résultats FTS | « fleur » remonte les deux quiz du seed éditorial ; le classement vient du **serveur** (pertinence `ts_rank`, puis récence en départage) et l'écran n'applique aucun tri : à pertinence égale, le plus récent d'abord. Pour voir la pertinence **dominer** la récence, utiliser un titre où le mot apparaît plusieurs fois (quiz de démo ou créé à la main) — l'ordre strict `ts_rank DESC, created_at DESC, id ASC` est couvert par les tests api T144 |

## Points d'attention

- **Implémentation retenue (mobile)** : barre de recherche = repli `OutlinedTextField` + icônes (le `SearchBar` Material3 de `1.11.0-alpha07` est un conteneur dépliant inadapté au champ persistant + segments + liste) ; aucun écart fonctionnel, spec inchangée.
- **Gate iOS filtrée** : `./gradlew :shared:iosSimulatorArm64Test --tests "org.plantaludum.mobileapp.features.search.*" --tests "org.plantaludum.mobileapp.features.explore.Feed*" --tests "org.plantaludum.mobileapp.features.explore.QuizCacheTest"` exécute les classes recherche + feed (48 tests) sans rejouer toute la suite native.
- **Port de l'hôte** : avant de soupçonner le code, vérifier le conflit de port loopback (cf. procédure EXP-01 dans `specs/001-parcourir-quiz-disponibles/quickstart.md` — le flavor `dev` vise `:8081`).
- **Relance 8081 avant de valider** (cause du faux V12 précédent — `api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md`) : l'instance servait un jar `~/.m2` du 29 novembre ; **`mvn -DskipTests install`** puis relance + `curl /actuator/health` (200 attendu). Ne jamais valider V12+ sur une instance non relancée.
- **Sémantique de `name` (remplacement FTS 2026-12-02)** : recherche **par mots** — tous les mots du terme doivent être présents dans le titre (**ET**), chacun en **préfixe** (« fleur » trouve « fleurs », « de » trouve « des »), casse et accents ignorés (`unaccent` conservé), **sans stemming ni mots vides** (config `simple`, aucune langue choisie). Plus de correspondance « sous-chaîne » : un mot absent du titre = pas de résultat, même si un autre mot matche.
- **Jokers** : `%` et `_` saisis dans la barre sont **inert** (éliminés par la tokenisation, plus d'échappement) ; un terme sans aucun mot valide (« %_! ») renvoie l'état « aucun résultat », pas d'erreur.
- **Ordre** : pertinence d'abord (`ts_rank` décroissant), récence en départage ; les paramètres `sort`/`direction` de l'API sont ignorés pour la recherche par titre (l'ordre de pertinence prime). **Côté mobile, rien à changer ni à vérifier dans l'UI** : l'écran n'expose aucun tri et affiche l'ordre renvoyé par le serveur ; le client envoie simplement `name`, `page`, `size`, `includeTaxon`, `includeTaxonPreview` — plus les valeurs par défaut du SDK `sort=CREATED_AT`/`direction=DESC`, que le serveur ignore dès que `name` est présent. Un validateur qui inspecte le trafic voit donc ces deux paramètres : c'est normal, ils n'influencent pas le résultat.
- **Volume** : sans la tranche API déployée, la recherche reste correcte (parcours séquentiel) ; l'index GIN est une optimisation, pas un prérequis fonctionnel.
- **Explorer** : l'onglet Explorer consomme `GET /api/v1/feed` — l'UI, le cache et les états d'EXP-01 ne changent pas (V13) ; la recherche, elle, reste sur `GET /api/v1/quizzes/search?name=…` via son data source dédié. **Aucun code mobile à toucher pour le remplacement FTS : seule cette documentation change** (T150).
- Ne pas lancer `implement` avant `/speckit.analyze` sans divergence critique/élevée + validation lead.
