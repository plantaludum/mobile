# Quickstart — EXP-02B Filtrer et trier les quiz

**Date**: 2026-12-02 (phase `speckit-tasks`) | Guide de validation (pas d'implémentation) | Tâche Notion **041**, epic « Explorer les Quiz »

## Prérequis

- Dépôts côte à côte : `plantaludum/api` et `plantaludum/mobile` (le mobile fait `includeBuild("../api/sdk")`).
- JDK + Maven pour l'API ; JDK + Gradle (wrapper) pour le mobile ; PostgreSQL pour l'API.
- **API EXP-02B locale sur :8081** (celle que le flavor `dev` du mobile appelle), relancée **depuis la branche `feat/exp-02b-filtrer-trier-quiz` de l'api** :
  - ⚠️ **`mvn -DskipTests install` INDISPENSABLE après checkout, avant toute relance** (leçon EXP-02A, `api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md` : l'instance 8081 servait un jar `~/.m2` du 29 novembre — cause d'un faux diagnostic V12) ;
  - puis `SERVER_PORT=8081 mvn -pl server spring-boot:run` et `curl -s -o /dev/null -w '%{http_code}\n' 'http://localhost:8081/actuator/health'` (**200 attendu avant tout scénario**) ;
  - **`mvn -N liquibase:update`** (changeSet `quiz-6-editorial-quiz-type` : les 3 quiz éditoriaux passent en `EDITORIAL`).
- **Seed** : `./seed up --type prod --only quiz:editorial-quizzes` (3 officiels) puis DEV : `./seed up --type dev` et, sur une base déjà seedée, **`./seed replay quiz:demo-quizzes`** (`replay` exige un id de seeder) **puis `./seed up --type dev`** (applique les nouveaux seeders `demo-quiz-games`/`demo-quiz-likes`) — seeder enrichi : 30 quiz démo aux dates distinctes + ~120 parties ⇒ 33 quiz ≥ 2 pages de 20 [lead 2026-12-02, analyze A2].
- **SDK 0.3.0** : développement local via `includeBuild` ; **validation finale = build depuis `api/sdk` au tag `sdk-v0.3.0`, servi par l'`includeBuild` existant** — le build mobile ne résout jamais le dépôt Maven (décision lead **M1-b**, 2026-12-02, analyze M1) ; l'artifact **publié** (packages GitHub ; tag créé par `sdk/scripts/release.sh minor` depuis `main` — analyze A3 api) sert aux consommateurs hors `includeBuild` ; la dette « includeBuild conditionnel + dépôt Maven » est consignée hors périmètre. Montée coordonnée : un client 0.2.0 ne sait pas lire `type = EDITORIAL` — ne pas valider sur 0.2.0.
- Compte Keycloak de dev connecté pour « Mes quiz » (+ création préalable d'un quiz personnel via `POST /api/v1/quizzes`) ; mode anonyme pour V3.

## Séquence de validation

### 1. API — gates et vérifications en base

```bash
cd plantaludum/api
mvn -pl quiz -am test        # EDITORIAL, tris POPULARITY/PLANT_COUNT, FTS + tri explicite, authz croisée, migration/rollback
mvn -pl feed -am test        # feed inchangé (sort = CREATED_AT explicite, items EDITORIAL possibles)
mvn clean test               # avant merge transverse — clean exigé (caches kotlin-ic, leçon EXP-02A)
```

Puis relance locale (séquence du prérequis) : `mvn -DskipTests install` → serveur 8081 → health → `mvn -N liquibase:update` → seeds PROD + DEV enrichi.

Vérifications SQL (base dev après migration + seed enrichi) :

```sql
SELECT type, COUNT(*) FROM quiz GROUP BY type;        -- EDITORIAL = 3 ; USER_REGISTERED = 30 (demo) ; SYSTEM_GENERATED jamais listé
SELECT created_at, COUNT(*) FROM quiz GROUP BY 1 ORDER BY 1 DESC LIMIT 5;   -- dates distinctes (seeder enrichi)
SELECT quiz_id, COUNT(*) AS completed FROM quiz_game WHERE status = 'COMPLETED'
  GROUP BY quiz_id ORDER BY completed DESC, quiz_id ASC LIMIT 5;           -- distribution non uniforme seedée
-- EXPLAIN consigné côté api (FR-013, tasks api T171) :
EXPLAIN ANALYZE SELECT q.id FROM quiz q
  LEFT JOIN (SELECT quiz_id, COUNT(*) AS score FROM quiz_game WHERE status = 'COMPLETED' GROUP BY quiz_id) m
    ON m.quiz_id = q.id
  ORDER BY COALESCE(m.score, 0) DESC, q.created_at DESC, q.id ASC LIMIT 20;
```

⚠️ **Fenêtre transitoire** : si l'API nouvelle est en ligne **sans** `liquibase:update`, `type=EDITORIAL` renvoie une page **vide** (pas d'erreur) — passer la migration avant de soupçonner le mobile (décision lead A11).

### 2. API — curls de vérification manuelle (instance :8081)

```bash
curl -s 'http://localhost:8081/api/v1/quizzes/search?type=EDITORIAL&size=5'            # exactement les 3 quiz officiels (anonyme compris)
curl -s 'http://localhost:8081/api/v1/quizzes/search?type=USER_REGISTERED&size=5'      # aucun quiz officiel
curl -s 'http://localhost:8081/api/v1/quizzes/search?sort=POPULARITY&size=20'         # parties COMPLETED décroissantes ; à égalité : plus récents, puis id ASC
curl -s 'http://localhost:8081/api/v1/quizzes/search?sort=PLANT_COUNT&size=20'        # espèces distinctes décroissantes (quiz entier)
curl -s 'http://localhost:8081/api/v1/quizzes/search?sort=PLANT_COUNT&direction=ASC&size=20'  # ASC : agrégat ASC, created_at ASC, id ASC
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=pres%20fleur&sort=POPULARITY&size=5'  # FTS + tri explicite (mêmes résultats que la pertinence, autre ordre)
curl -s 'http://localhost:8081/api/v1/quizzes/search?name=pres%20fleur&size=5'        # sans sort : pertinence EXP-02A inchangée
curl -s 'http://localhost:8081/api/v1/quizzes/search?direction=ASC&size=5'            # direction IGNORÉE sans sort (A9) : created_at DESC, id ASC
curl -s 'http://localhost:8081/api/v1/feed?size=5'                                    # feed inchangé (paramètres/enveloppe/ordre) ; items EDITORIAL possibles
```

### 3. Mobile — gates

```bash
cd plantaludum/mobile
./gradlew :shared:testAndroidHostTest
./gradlew :shared:iosSimulatorArm64Test      # code common touché (explore + search)
./gradlew :androidApp:assembleDebug
```

## Scénarios de validation end-to-end (spec)

| # | Scénario | Attendu |
|---|---|---|
| V1 | Ouvrir Explorer sans aucun choix | Liste EXP-01 **exacte** (contenu + ordre + hors ligne + cache) ; **aucun bouton filtre, aucune pastille, aucune feuille** ; cartes inchangées (nom, plantes, image — FR-016) |
| V2 | Rechercher : feuille → « Officiels », puis « Communautaires » (application immédiate) | Officiels ⇒ seuls les 3 quiz officiels ; Communautaires ⇒ aucun officiel ; liste repart de la page 0, retour en haut, feuille ouverte |
| V3 | Rechercher : « Mes quiz » appliqué — connecté (quiz créé au préalable), puis anonyme, puis déconnexion | Connecté ⇒ seuls ses quiz (toute visibilité) ; anonyme ⇒ option masquée ; déconnexion ⇒ origine « Tous » appliquée + relance, aucun contenu de l'ancien compte |
| V4 | Rechercher : tris « Populaires » puis « Nombre de plantes » (base enrichie), application immédiate | Populaires ⇒ ordre des parties seedées (à égalité, plus récents d'abord) ; Nombre de plantes ⇒ compteurs décroissants des cartes |
| V5 | Rechercher : Officiels + Populaires (application immédiate), fermer la feuille, défiler ; rouvrir la feuille | **Pastille comptée (2)** sur l'icône filtre, hors feuille et pendant le défilement ; la feuille s'ouvre **en pleine hauteur** (origines, tris et bouton visibles d'un coup, sans scroll interne) et montre **un unique bouton outline « Réinitialiser », pleine largeur, 48 px, toujours visible** ; un tap ⇒ défaut, page 0, haut de liste, **feuille toujours ouverte** |
| V6 | Rechercher : défiler > 20 résultats sous tri (base 33 quiz, page de 20) | Page suivante dans le même ordre, **aucun doublon**, arrêt propre en fin |
| V7 | Rechercher : choisir un autre filtre pendant un chargement | Seuls les résultats du dernier choix s'affichent (application immédiate, requête précédente annulée) ; aucune réponse périmée ne s'applique |
| V8 | Rechercher : couper le réseau en vue filtrée | « Connexion requise » + « Réessayer » + « Voir tous les quiz » ⇒ **navigation vers l'onglet Explorer**, l'état Rechercher (terme + filtres) est conservé et réappliqué au retour en ligne ; Explorer est lisible hors ligne via le cache EXP-01 |
| V9 | Rechercher : terme + filtres sans aucun résultat ; (Explorer n'a plus d'état vide filtré) | « Aucun quiz ne correspond à « … » avec ces filtres. » (terme rappelé) + « Réinitialiser » qui remet les filtres appliqués au défaut, conserve le terme et relance |
| V10 | Rechercher « pres fleur » sans tri (critère EXP-02A rejoué) | « Les fleurs des prés » ressort ; **ordre = pertinence serveur** (EXP-02A inchangé) |
| V11 | Rechercher un terme, puis tri Populaires / Nombre de plantes / Plus récents (application immédiate) | **Mêmes résultats** (le terme est respecté), **ordre remplacé** par le tri appliqué |
| V12 | Rechercher : changer de terme avec filtres appliqués ; choisir un filtre ; « Réinitialiser » | Les **filtres persistent** au changement de terme ; un choix ⇒ requête **immédiate** (hors debounce) et terme conservé ; « Réinitialiser » ⇒ défaut immédiat, terme conservé, feuille ouverte |
| V13 | Filtres actifs sur Rechercher, changer d'onglet, revenir ; puis tuer et relancer l'app | Rechercher **conserve ses filtres** ; Explorer n'en a aucun ; après relance du process ⇒ retour au défaut |
| V14 | TalkBack : bouton filtre, feuille, hors connexion | Le bouton annonce le tri courant et le nombre d'actifs **au pluriel correct** (« 1 actif », « 2 actifs ») ; la feuille expose deux **groupes radio** annoncés et navigables + le bouton outline « Réinitialiser » **toujours visible** ; « Mes quiz » masqué hors connexion |
| V15 | Barre de recherche (maquette `522:9181`, rounds 3–4) | Au repos : champ **56 dp**, rayon **28 dp**, fond `surface-container-high`, loupe en tête, texte `bodyLarge`, placeholder localisé visible à vide et **aucune croix**. Taper sur la pilule : le fond passe en douceur à `surface-container-highest` et un contour `primary` 2 dp apparaît ; le perdre (touche « Rechercher » du clavier) le fait disparaître. Saisir du texte : une **croix** apparaît en queue ; un tap vide le champ (retour à l'invitation, filtres et badge conservés, aucune requête) et la croix disparaît. TalkBack annonce le champ « Rechercher un quiz » éditable puis le bouton « Effacer la recherche » ; la saisie, le debounce et les résultats fonctionnent comme avant |

> **Révisions PLANT-47** : tous les scénarios de filtre/tri se jouent sur **Rechercher** ; Explorer n'expose plus aucun contrôle (2026-12-04). Depuis le **round 2 (2026-12-05)**, la feuille applique **en temps réel** et un **unique bouton outline « Réinitialiser »**, toujours visible, remet les filtres au défaut sans fermer la feuille. **Round 3 (2026-12-06)** : feuille ouverte en **pleine hauteur** (V5) et barre de recherche **M3** `522:9181` (V15). **Round 4 (2026-12-06)** : croix d'effacement avec texte et état de focus animé (V15).

## Points d'attention

- **SDK 0.3.0 montée coordonnée** : une app 0.2.0 échoue à désérialiser toute page contenant un quiz `EDITORIAL` (feed compris). Valider sur 0.3.0 (locale `includeBuild` pendant le dev ; **au tag `sdk-v0.3.0` via `includeBuild` pour la validation finale** — « publié », décision lead M1-b ; l'artifact packages GitHub reste la référence publiée).
- **Relance 8081 avant de valider** : `mvn -DskipTests install` puis relance + health (leçon `diagnostic-v12-unaccent.md`) — ne jamais valider sur une instance non relancée depuis le checkout de la branche.
- **Ordre de déploiement (renvoi au plan api)** : API nouvelle **avant** `liquibase:update` ; rollback inverse ; fenêtre transitoire = `type=EDITORIAL` vide jusqu'à la migration (pas un bug mobile).
- **`./seed replay quiz:demo-quizzes` en dev** : le volume change (30 quiz, **ids 1..10 stables**, seuls 11..30 sont nouveaux — analyze A6 api) ; les seeders `demo-quiz-games`/`demo-quiz-likes` s'appliquent ensuite via `./seed up --type dev` ; `demo-quiz-likes` est optionnel et sans effet v1.
- **Tri « Pertinence »** : le mobile n'envoie **pas** `sort` dans ce cas (SDK 0.3.0 sans défaut) — un validateur qui inspecte le trafic ne voit aucun paramètre `sort`, c'est attendu ; `direction` seul est ignoré par le serveur (A9).
- **i18n** : vérifier « 1 actif » / « 2 actifs » (ressource plurielle) — jamais « 1 actifs » ; toutes les clés dans `values`, `values-en`, `values-fr` (SC-006).
- **Hors ligne en vue par défaut** : inchangé (EXP-01 : cache + bannière) ; seules les vues filtrées sont réseau-only (FR-009).
- **`shared/build.gradle.kts`** : fichier non commité de l'utilisateur — jamais indexé, `git add` par chemins explicites uniquement.
- Ne pas lancer `implement` avant `/speckit.analyze` sans divergence critique/élevée + validation lead.

## État de la tranche mobile (2026-12-02, phase implement)

- **Implémenté** sur `feat/exp-02b-filtrer-trier-quiz` (non mergée) : domaine `QuizFilters`, data source de recherche généralisé, repositories filtré/recherche réseau-only, ViewModels à jeton d'annulation (reset `isLoadingMore`/`loadMoreError`, échec ⇒ liste vidée + erreur), feuille M3 avec groupes radio, pastille comptée, reset hors feuille, états vides/erreur filtrés, i18n (3 dossiers, `<plurals>`), navigation « Voir tous les quiz » Rechercher → Explorer.
- **Gates exécutées** : `:shared:testAndroidHostTest` → 111/111 ; `:androidApp:assembleDebug` → OK ; `:shared:iosSimulatorArm64Test` → 111 tests dont **1 échec pré-existant** (`SharedCommonTest.gbifOccurrenceTest`, certificat GBIF production, reproduit sur `main`) : relancer avec un simulateur/réseau sain avant de conclure.
- **SDK** : `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` → `0.3.0 -> project :sdk (by composite build)`. La version interne de `api/sdk` reste `0.2.0` jusqu'à `release.sh minor` (tag `sdk-v0.3.0`) : sans effet sur la substitution, mais c'est le tag qui fait foi pour la validation finale.
- **Restant à jouer par l'utilisateur** : V1–V14 sur appareil (aucun émulateur attaché à la tranche) et revalidation V1+V10 au tag. L'instance 8081 existante n'a **pas** été relancée (ancien code, 500 sur `EDITORIAL`) : lancer l'API de la branche sur un port scratch, puis pointer le build dev dessus.
