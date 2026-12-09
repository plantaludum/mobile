# Quickstart — EXP-05 Quiz favoris (validation du chantier)

**Date**: 2026-12-09 (phase `speckit-tasks`) | Guide de validation, pas d'implémentation | Linear **PLANT-18** + **PLANT-53**, epic « Explorer les Quiz » | **Spec**: [spec.md](./spec.md) | **Plan**: [plan.md](./plan.md) | **Tranche api**: `api/specs/EXP-05-quiz-favoris/` | **Tâches**: [tasks.md](./tasks.md)

Ce guide couvre la validation **sur appareil/émulateur** (V1–V12) et les vérifications serveur qui la rendent démontrable. Les gates automatisées sont dans `tasks.md` (T301) ; ce document les rappelle pour un validateur qui part de zéro.

## 0. Ce que la validation démontre

| Scénario | Critère | Preuve principale |
|---|---|---|
| V1 | SC-004 (migration additive sans perte) | mise à jour sur place, `4.json`, feed hors ligne |
| V2 | SC-001 (cœur persistant), PLANT-18.1/.3/.4 | relance app, cohérence entre écrans |
| V3 | SC-002 (écran, états), PLANT-53 | liste locale + retrait immédiat + hors ligne |
| V4 | SC-003 (merge sans doublon) | `quiz_like` = favoris anonymes, `GET /quiz-likes` |
| V5 | SC-002 (ordre serveur, pagination) | ordre `liked_at DESC`, > 20 favoris |
| V6 | SC-001/SC-003 (hors ligne connecté) | file rejouée, SQL à jour |
| V7 | **SC-007** (session hors ligne, FR-014) | relance en avion, jeton expiré, pas de reconnexion |
| V7bis | SC-007 + C-M4 | refus explicite ⇒ déconnexion, file rejouée |
| V8 | SC-003 + C-M3 | comptes A/B, aucun favori croisé |
| V9 | SC-003 (serveur fait foi) | retrait distant appliqué |
| V10 | SC-006 (navigation/recherche inchangées) | retour sans rechargement |
| V11 | SC-006 (accessibilité, thèmes) | TalkBack, clair/sombre |
| V12 | SC-006 (auth inchangée) | login, logout, refresh révoqué |

## Prérequis

- Dépôts côte à côte : `plantaludum/api` et `plantaludum/mobile` (le mobile fait `includeBuild("../api/sdk")`).
- JDK + Maven (API), JDK + Gradle wrapper (mobile), PostgreSQL + Keycloak de dev (`api/dev/docker-compose.yaml`, PostgreSQL 17, Keycloak 26.0.1).
- **API EXP-05 locale sur `:8081`** (port par défaut du flavor `dev`), relancée **depuis la branche `feat/exp-05-quiz-favoris` de l'api** :
  - ⚠️ **`mvn -DskipTests install` indispensable après checkout, avant toute relance** (leçon EXP-02A, `api/specs/EXP-02A-rechercher-quiz/diagnostic-v12-unaccent.md` : une instance servait un jar `~/.m2` périmé — cause d'un faux diagnostic) ;
  - `SERVER_PORT=8081 mvn -pl server spring-boot:run` puis health **200** avant tout scénario ;
  - `mvn -N liquibase:update` : **EXP-05 n'ajoute aucun changeSet** (aucun DDL) ; la commande ne sert qu'à garantir la base à jour.
- **Seed** : `./seed up --type dev` (quiz démo) ; sur une base déjà seedée, `./seed replay quiz:demo-quizzes` puis `./seed up --type dev`. Des favoris préalables ne sont **pas** requis (les scénarios en créent) sauf pour la fixture de volumétrie de V5.
- **SDK** : **`includeBuild("../api/sdk")` obligatoire** — le SDK n'est **pas publié** (aucun tag `sdk-v0.5.0`, aucun artefact GitHub Packages) tant que l'app n'est pas en production. Le checkout `api/` doit être sur un `main` contenant `412a14a` (SDK local en `0.5.0`), catalogue `plantaludum-apiSdk = "0.5.0"`. **Ne pas valider sur 0.4.0** : `liked` y est absent et `LIKED_AT` inconnu. *(amendé 2026-12-09 — décision utilisateur : publication du SDK différée tant que l'app n'est pas en production)*
- **Ordre de déploiement** : API EXP-05 **avant** l'app (une app 0.5.0 contre une API ancienne verrait `liked` ignoré et `LIKED_AT` en 400).
- **Realm Keycloak de dev configuré (obligatoire, sinon 403)** : les endpoints like (et parties, amitiés) exigent le rôle API `USER`, lu dans un claim **plat `roles`** du jeton. Un realm neuf n'a ni ce rôle ni ce claim : le jeton est valide (pas de 401) mais tous ces appels répondent **403** (cause du retour de validation du 2026-12-09). Configuration idempotente, depuis `plantaludum/api` :
  ```bash
  # PWD_A / PWD_B : mots de passe de votre choix pour les comptes de test, jamais commités
  DEV_ACCOUNTS=1 PWD_A='<mot de passe A>' PWD_B='<mot de passe B>' dev/keycloak-dev-setup.sh
  # attendu en fin de sortie : token check OK: roles=[..., 'USER']
  ```
  Le script crée le rôle `USER`, l'ajoute à `default-roles-plantaludum` (comptes existants compris), ajoute le mapper « flat realm roles » au scope `roles`, puis, avec `DEV_ACCOUNTS=1`, les comptes **`dev-user-a`** / **`dev-user-b`** et le client **`plantaludum-dev-cli`** (grant password pour curl ; le client mobile garde le seul flux navigateur). Détail : `api/docs/roles-and-permissions.md`.
- **Session de l'app après la configuration** : un jeton émis avant reste sans `roles` jusqu'à son expiration (300 s) ; se déconnecter puis se reconnecter dans l'app (ou attendre le rafraîchissement) avant V4.
- **Comptes de l'app** : **A** = `dev-user-a` (ou votre compte), **B** = `dev-user-b` pour V8, connectés via le parcours normal de l'app. Keycloak de dev : `http://localhost:8095`, realm `plantaludum`, client `plantaludum-mobile` (valeurs de `shared/build.gradle.kts`) ; sur émulateur Android, `adb reverse tcp:8095 tcp:8095` si le navigateur système doit joindre Keycloak.
- **Jeton `$TOKEN` pour les curls authentifiés** (V4/V5/V6/V9) :
  ```bash
  TOKEN=$(curl -s -X POST 'http://localhost:8095/realms/plantaludum/protocol/openid-connect/token' \
    -d grant_type=password -d client_id=plantaludum-dev-cli \
    -d username=dev-user-a -d password='<mot de passe A>' | jq -r .access_token)
  # contrôle : le claim roles doit contenir USER
  python3 -c 'import sys,json,base64;p=sys.argv[1].split(".")[1];print(json.loads(base64.urlsafe_b64decode(p+"="*(-len(p)%4)))["roles"])' "$TOKEN"
  ```
  Les vérifications **SQL sont la preuve de référence** (elles ne dépendent d'aucun jeton) ; les curls servent à prouver le contrat HTTP.
- **V1** exige un build de `main` (Room **v3**) installé **avant** le build de la branche (v4), sans désinstaller entre les deux.
- **V9** exige un second appareil/émulateur (ou un `DELETE` curl avec le jeton de A, cf. étape 2).

**Base URL** : `BASE=http://localhost:8081` (hôte) ou `BASE=http://10.0.2.2:8081` (émulateur Android).

## 1. API — gates et préparation de la base

```bash
cd plantaludum/api
mvn -pl quiz -am test                              # like borné, liked/LIKED_AT, contrat/anti-dérive
mvn -pl server -am test -Dtest=QuizLikeTest        # premier test web du contrôleur like
mvn -pl feed -am test                              # feed inchangé
mvn clean test                                     # avant merge — clean exigé (caches kotlin-ic)
mvn -DskipTests install
SERVER_PORT=8081 mvn -pl server spring-boot:run &
curl -s -o /dev/null -w '%{http_code}\n' 'http://localhost:8081/actuator/health'   # 200 attendu
mvn -N liquibase:update
./seed up --type dev
```

Vérifications SQL (base dev) :

```sql
-- Table du like : aucune migration EXP-05, la colonne liked_at suffit au tri.
SELECT column_name, data_type, is_nullable FROM information_schema.columns
 WHERE table_name = 'quiz_like' ORDER BY ordinal_position;
-- attendu : id, user_id, quiz_id, liked_at

-- Unicité (garde-fou du toggle)
SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'quiz_like';

-- État des favoris du compte A (remplacer :userIdA par le sub Keycloak de A)
SELECT user_id, quiz_id, liked_at FROM quiz_like
 WHERE user_id = :userIdA ORDER BY liked_at DESC, quiz_id ASC;
SELECT COUNT(*) AS total, COUNT(DISTINCT quiz_id) AS distincts
 FROM quiz_like WHERE user_id = :userIdA;            -- total = distincts (aucun doublon)

-- Le cœur ne vit PAS dans le cache : isFavorite reste inerte à 0
SELECT COUNT(*) FROM quiz WHERE isFavorite <> 0;      -- 0 attendu, toujours
```

**Fixture de volumétrie V5** (facultative — remplace 25 clics ; à supprimer après validation) :

```sql
-- 25 favoris du compte A, liked_at distincts (le plus récent = now() - 1 min)
INSERT INTO quiz_like (id, user_id, quiz_id, liked_at)
SELECT gen_random_uuid()::text, :userIdA, q.id, now() - (row_number() OVER (ORDER BY q.id) || ' minutes')::interval
  FROM (SELECT id FROM quiz LIMIT 25) q;
```

## 2. API — curls de vérification (contrat)

```bash
# Anonyme : le filtre et le tri exigent une identité
curl -s -o /dev/null -w '%{http_code}\n' "$BASE/api/v1/quizzes/search?liked=true"                 # 401
curl -s -o /dev/null -w '%{http_code}\n' "$BASE/api/v1/quizzes/search?sort=LIKED_AT"              # 401 (précédence 401 > 400)
curl -s -o /dev/null -w '%{http_code}\n' "$BASE/api/v1/quizzes/search?liked=true&sort=LIKED_AT"   # 401

# Authentifié (compte A)
curl -s -H "Authorization: Bearer $TOKEN" \
  "$BASE/api/v1/quizzes/search?liked=true&sort=LIKED_AT&size=20&includeTaxon=true&includeTaxonPreview=true&includeAuthor=true" \
  | jq '{total: .totalElements, ids: [.items[].id]}'                                              # 200, ordre liked_at DESC
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $TOKEN" \
  "$BASE/api/v1/quizzes/search?sort=LIKED_AT"                                                      # 400 (LIKED_AT sans liked)

# Like borné par la visibilité : PRIVATE d'un tiers ⇒ 404 (id à récupérer en base)
curl -s -o /dev/null -w '%{http_code}\n' -X POST -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"quizId":"<quiz PRIVATE d’un autre auteur>"}' \
  "$BASE/api/v1/quiz-likes"                                                                        # 404, aucune ligne créée

# Liste brute : contrat inchangé (non paginée, sans payload quiz, ordre non garanti)
curl -s -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/quiz-likes" | jq '.[0]'

# Invariance : feed et recherche sans liked
curl -s "$BASE/api/v1/feed?size=5" | jq '.items | length'
curl -s "$BASE/api/v1/quizzes/search?size=5" | jq '.totalElements'
```

Préparer les fixtures de visibilité (une fois) : un quiz **`PRIVATE`** appartenant à **B** et un quiz **`FRIEND`** de A, pour rejouer le 404 et le 201 dans V4/V9 si besoin.

## 3. Mobile — gates

```bash
cd plantaludum/mobile
./gradlew :shared:testAndroidHostTest
./gradlew :shared:iosSimulatorArm64Test        # obligatoire : migration + store réels
./gradlew :androidApp:assembleDebug
./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk \
  --configuration androidCompileClasspath      # 0.5.0 -> project :sdk (by composite build)
```

Échec toléré : `SharedCommonTest.gbifOccurrenceTest` (certificat GBIF production) **s'il se reproduit à l'identique sur `main`** — sinon, environnement à corriger avant de conclure.

## 4. Scénarios de validation sur appareil

> Convention : chaque étape a un **attendu** explicite. Une étape non conforme arrête le scénario et se consigne dans `tasks.md` (§Implémentation → Validation).

### V1 — Mise à jour depuis une app v3 avec cache

**But** : la migration Room 3 → 4 est additive, sans perte de cache ni faux favoris (SC-004, FR-009).

1. Depuis `plantaludum/mobile` sur `main` (`018cd41`), construire et installer le build **dev** : `./gradlew :androidApp:installDebug` (ou `assembleDebug` + `adb install`).
   **Attendu** : app installée, base Room **v3**.
2. Lancer l'app (connecté ou anonyme), laisser le feed se charger, défiler jusqu'à remplir le cache, puis activer le **mode avion** et relancer l'app.
   **Attendu** : le feed s'affiche depuis le cache, bannière hors ligne ; preuve que le cache v3 existe.
3. Installer **par-dessus** le build de la branche (`feat/exp-05-quiz-favoris`) **sans désinstaller** : `./gradlew :androidApp:installDebug`.
   **Attendu** : mise à jour sur place (même `applicationId`), pas de « app not installed ».
4. Lancer l'app.
   **Attendu** : aucun crash au démarrage ; le schéma passe en v4 (`shared/schemas/…/4.json` est la référence) ; le feed hors ligne est intact.
5. Vérifier qu'aucun cœur n'est rempli et qu'aucun favori n'existe.
   **Attendu** : cœurs vides partout ; SQL `SELECT COUNT(*) FROM quiz WHERE isFavorite <> 0` = **0** (colonne inerte, C-M1) ; l'écran favoris est vide (état vide, pas une erreur).

### V2 — Anonyme : cœur sur Explorer et Rechercher, relance, cohérence

**But** : critère PLANT-18.4, persistance locale, une seule source de vérité (SC-001, FR-002/FR-003).

1. Lancer l'app et choisir **« Continuer sans compte »** ; noter le `totalElements` de `quiz_like` pour le compte A (SQL).
   **Attendu** : session anonyme, aucun appel réseau de like à venir.
2. Toquer le cœur d'une carte Explorer.
   **Attendu** : cœur **rempli immédiatement** (jamais d'attente réseau) ; aucune erreur ; le compteur SQL de `quiz_like` **ne bouge pas** (aucun appel pour un anonyme).
3. Aller sur **Rechercher**, retrouver le même quiz.
   **Attendu** : cœur **rempli** (état partagé entre écrans).
4. Tuer l'app (swipe) et la relancer, toujours anonyme.
   **Attendu** : cœur toujours rempli (store durable, survit à la purge/au redémarrage).
5. Toquer à nouveau le cœur.
   **Attendu** : cœur vide immédiatement ; relance ⇒ toujours vide.

### V3 — Anonyme : écran favoris par le raccourci, hors ligne, retrait immédiat

**But** : PLANT-53 côté local, raccourci, états (SC-002, FR-004/FR-005).

1. En anonyme, mettre **3 quiz** en favori depuis Explorer/Rechercher (dont au moins un dont la carte a été vue pour avoir son instantané).
   **Attendu** : 3 cœurs remplis.
2. Revenir sur **Explorer**.
   **Attendu** : la rangée raccourci `cœur 18 dp + « Quiz favoris » + chevron` est visible **au-dessus des segments**, fond `surface-container`, hauteur ~44 dp, **connecté ou anonyme** ; la rangée « Quiz récemment consultés » est **absente**.
3. Toquer le raccourci.
   **Attendu** : route **poussée** ; app bar small « Quiz favoris » avec retour ; bottom bar 5 onglets présente ; **aucun** filtre, tri ou champ de recherche ; cartes pleines avec auteur/badge.
4. Toquer le cœur d'une carte de la liste.
   **Attendu** : la carte **quitte la liste immédiatement**, sans rechargement complet ni spinner ; les autres restent.
5. Activer le **mode avion**, revenir sur Explorer, rouvrir « Quiz favoris ».
   **Attendu** : la liste se rend **depuis le store local** (instantanés + cache taxon), aucune erreur, **aucune note « favoris locaux »** (C-M6).
6. Faire retour.
   **Attendu** : Explorer retrouve son état (position, contenu), **sans rechargement** (pas de spinner, pas de nouvel appel `/feed`).

### V4 — Connexion : les favoris anonymes arrivent côté serveur, sans doublon

**But** : merge au login (SC-003, FR-006/FR-007).

1. Anonyme, mettre **3 quiz** en favori (noter leurs ids).
2. Se **connecter** avec le compte **A**.
   **Attendu** : les 3 cœurs restent remplis ; l'écran favoris liste les 3 (ordre = like le plus récent d'abord).
3. Vérifier côté serveur :
   ```sql
   SELECT quiz_id, liked_at FROM quiz_like WHERE user_id = :userIdA ORDER BY liked_at DESC;
   ```
   **Attendu** : exactement les 3 ids, **un seul enregistrement par quiz** (`COUNT(*) = COUNT(DISTINCT quiz_id)`).
4. `curl -H "Authorization: Bearer $TOKEN" "$BASE/api/v1/quiz-likes"`.
   **Attendu** : 3 lignes brutes (`id, userId, quizId, likedAt`), contrat inchangé, aucun payload quiz.
5. Tuer/relancer l'app.
   **Attendu** : toujours connecté, les 3 cœurs présents, **aucun doublon** créé au second démarrage (le merge ne rejoue pas un push déjà fait).

### V5 — Connecté : ordre du like, plus de 20 favoris, retrait en cours de pagination

**But** : liste serveur ordonnée et paginée (SC-002, FR-004).

1. Compte A avec **≥ 25 favoris** (clics ou fixture SQL du §1).
   **Attendu** : SQL = 25 lignes, `liked_at` distincts.
2. Ouvrir « Quiz favoris ».
   **Attendu** : première page (20) ; le premier élément est le **like le plus récent** (comparer avec `ORDER BY liked_at DESC` en SQL) ; `totalElements` = 25.
3. Défiler jusqu'en bas.
   **Attendu** : page suivante chargée au seuil de 3 items, **aucun doublon**, arrêt propre en fin de liste.
4. Retirer un cœur au milieu de la liste, puis continuer à défiler.
   **Attendu** : la carte disparaît **immédiatement** ; la pagination continue sans saut ni carte manquante (l'offset compense le retrait).
5. Tuer/relancer et rouvrir l'écran.
   **Attendu** : même ordre serveur, 24 favoris, aucun doublon.

### V6 — Connecté hors ligne : toggles, retour réseau, premier plan

**But** : file durable, 409/404 tolérés, flush (SC-001/SC-003, FR-003/FR-006).

1. Connecté en ligne : charger le feed et l'écran favoris.
2. Activer le **mode avion** ; ajouter un favori et en retirer un autre.
   **Attendu** : les deux changements sont **immédiats** localement, aucun message bloquant ; SQL : le serveur **ne change pas** pendant le hors ligne.
3. Désactiver le mode avion, puis **revenir au premier plan** (ou toquer un autre cœur).
   **Attendu** : la file se vide ; SQL : le like ajouté est présent, le retiré a disparu ; `liked_at` du like ajouté = heure du POST (le serveur horodate).
4. Provoquer un doublon : toquer deux fois très vite le même cœur, réseau rétabli.
   **Attendu** : la file ne conserve que la **dernière** action ; un 409/404 éventuel est traité en succès ; le résultat final est cohérent (un seul like ou aucun).

### V7 — Mode avion, relance avec jeton d'accès expiré (FR-014, SC-007)

**But** : une session à jetons en cache reste utilisable hors ligne ; seul un refus explicite déconnecte. *Scénario réécrit pour FR-014.*

1. Se connecter avec le compte **A**, attendre que le profil s'affiche (avatar/nom dans Explorer) ; vérifier que `quiz_like` contient au moins un favori.
   **Attendu** : session `Authenticated`.
2. Activer le **mode avion**.
3. Laisser l'app ouverte ou en arrière-plan **plus de 5 min 30 s** (jeton d'accès de dev = 300 s + marge de 30 s), **sans se déconnecter**.
   **Attendu** : aucune déconnexion pendant l'attente.
4. **Tuer** l'app, puis la **relancer** toujours en mode avion.
   **Attendu** : l'utilisateur reste **connecté** (avatar, pas d'écran d'accueil) ; **aucune** redirection vers Welcome ; le feed s'affiche depuis le cache ; les cœurs sont remplis depuis le store.
5. Toquer un cœur (ajout puis retrait d'un autre).
   **Attendu** : changement local immédiat ; l'action est **mise en file** ; SQL : le serveur ne change pas ; aucun jeton expiré n'est présenté à l'API (une éventuelle requête part sans jeton ou échoue faute de réseau).
6. Rétablir le réseau, revenir au premier plan, attendre quelques secondes puis ouvrir « Quiz favoris » (ou toquer un cœur).
   **Attendu** : la file est **rejouée** ; le jeton est rafraîchi **silencieusement** (aucune reconnexion demandée) ; SQL : les actions en file sont appliquées ; le feed se rafraîchit.
7. Vérifier la lecture : ouvrir Rechercher et lancer une requête.
   **Attendu** : résultats serveur normaux (session toujours valide).

> Si l'appareil ne permet pas d'attendre 5 min, un jeton court peut être utilisé en dev ; **ne pas** modifier la durée côté Keycloak pour la validation finale.

### V7bis — Hors ligne > 30 min puis retour réseau : déconnexion attendue

**But** : conséquence assumée de FR-014 (session SSO de 1800 s) et rejeu d'un retrait fait hors ligne (C-M4).

1. Connecté (compte A), mode avion, retirer un favori.
   **Attendu** : retrait local immédiat, opération en file liée au compte.
2. Attendre **plus de 30 min** hors ligne **ou**, raccourci, révoquer la session de l'utilisateur dans la console Keycloak (admin → sessions → logout).
   **Attendu** : l'app reste utilisable hors ligne en attendant.
3. Rétablir le réseau et revenir au premier plan.
   **Attendu** : le refresh reçoit **400/401** ⇒ déconnexion (`Unauthenticated`, retour à l'accueil), jetons effacés — comportement **attendu**, pas un bug.
4. Se reconnecter avec le compte **A**.
   **Attendu** : le retrait fait hors ligne est **rejoué** (SQL : le like a disparu) ; les autres favoris sont intacts.

### V8 — Logout, comptes A/B : aucun favori croisé

**But** : le store survit au logout, les favoris d'un autre compte ne sont jamais poussés (SC-003, C-M3, FR-013).

1. Compte A avec plusieurs favoris ; se **déconnecter**.
   **Attendu** : les cœurs **restent visibles** localement ; le cache feed est purgé (le feed exige le réseau pour se recharger) ; les favoris restent listables en anonyme.
2. Se connecter avec le compte **B** (sans favori).
   **Attendu** : les favoris de A **disparaissent** du store ; `quiz_like` de B reste **vide** (aucun push de A vers B) ; la liste favorite de B est vide ou ne contient que ses propres favoris.
3. Mettre un quiz en favori en tant que **B**.
   **Attendu** : SQL : une seule ligne, `user_id = B`.
4. Se déconnecter, se reconnecter avec **A**.
   **Attendu** : la liste de A est restaurée depuis le serveur ; aucun favori de B ; aucun doublon.

### V9 — Retrait depuis un autre appareil : le serveur fait foi

**But** : réconciliation au changement de session (SC-003).

1. Appareil 1, compte A : noter un favori `X`.
2. Depuis l'appareil 2 (même compte), retirer `X` — **ou** avec un jeton de A :
   ```bash
   curl -s -o /dev/null -w '%{http_code}\n' -X DELETE -H "Authorization: Bearer $TOKEN" \
     "$BASE/api/v1/quiz-likes/<quizId X>"     # 204
   ```
   **Attendu** : le like disparaît côté serveur.
3. Sur l'appareil 1, forcer une nouvelle session (tuer/relancer, ou logout/login).
4. Ouvrir « Quiz favoris ».
   **Attendu** : `X` **n'apparaît plus** (le serveur fait foi) ; aucun message d'erreur ; les autres favoris sont intacts.

### V10 — Navigation : retour et onglets

**But** : route poussée, état d'Explorer préservé, bottom bar inchangée (SC-006, FR-012).

1. Explorer : défiler jusqu'à une position visible, noter le premier item visible.
2. Ouvrir « Quiz favoris » depuis le raccourci, puis **retour** (flèche ou geste).
   **Attendu** : Explorer est à la **même position**, **sans rechargement** (pas de spinner, pas de nouvel appel `/feed`) ; la bottom bar sélectionne **Explore** tout du long.
3. Depuis l'écran favoris, toquer l'onglet **Rechercher** puis revenir à **Explorer**.
   **Attendu** : chaque onglet garde son état ; les 5 onglets sont inchangés.
4. Rouvrir les favoris et vérifier la top bar.
   **Attendu** : icône retour fonctionnelle ; avatar présent si connecté (élément de maquette hors FR, M-4) ; ni « Jouer », ni partage.

### V11 — TalkBack et thèmes clair/sombre

**But** : accessibilité du cœur et des écrans (SC-006, FR-002).

1. Activer **TalkBack** ; parcourir une carte non favorite.
   **Attendu** : le cœur annonce **« Ajouter aux favoris »**, rôle bouton, état compris ; **une seule** annonce (pas de doublon).
2. Toquer le cœur ; re-parcourir.
   **Attendu** : l'annonce devient **« Retirer des favoris »**.
3. Écran favoris : parcourir l'app bar, le raccourci et l'état vide.
   **Attendu** : retour annoncé « Retour », raccourci « Quiz favoris », état vide lu et distinct d'une erreur.
4. Basculer **clair → sombre → clair**.
   **Attendu** : cœur rempli (`primary`) lisible sur `surface`, cœur vide (`onSurfaceVariant`) contrasté ; aucun texte tronqué.

### V12 — Non-régression de l'authentification

**But** : FR-014 ne reclasse que l'échec transitoire ; login/register/logout inchangés (SC-006).

1. Depuis l'accueil, **se connecter** avec A.
   **Attendu** : session établie, profil affiché.
2. (Si activé en dev) **Créer un compte** via l'inscription.
   **Attendu** : compte créé, session établie, comportement inchangé.
3. **Déconnexion volontaire** depuis le Profil.
   **Attendu** : retour à l'accueil ; cache feed purgé (aucun contenu périmé) ; **favoris conservés** localement ; jetons effacés.
4. Révoquer le **refresh token** dans Keycloak (admin → sessions → logout de l'utilisateur), puis provoquer un appel protégé (ouvrir un écran qui interroge l'API, ou attendre l'expiration du jeton d'accès).
   **Attendu** : refus **explicite 400/401** ⇒ déconnexion vers l'accueil, jetons effacés ; **jamais** de session silencieusement conservée.
5. Se reconnecter avec A.
   **Attendu** : les favoris du compte sont toujours côté serveur ; la liste se recharge.

## Logs

**API (Spring Boot)** : aucun fichier de log n'est configuré (pas de `logback.xml` en production) ; tout part sur la **sortie standard du terminal qui a lancé le serveur**, `org.plantaludum` au niveau DEBUG (`server/src/main/resources/application.yml`).

```bash
cd plantaludum/api
SERVER_PORT=8081 mvn -pl server spring-boot:run                         # logs dans ce terminal
# ou en gardant une copie dans un fichier (Spring Boot écrit aussi dans LOGGING_FILE_NAME) :
SERVER_PORT=8081 LOGGING_FILE_NAME=/tmp/plantaludum-api.log mvn -pl server spring-boot:run
tail -f /tmp/plantaludum-api.log
# instance lancée en jar :
SERVER_PORT=8081 java -jar server/target/server-1.0-SNAPSHOT.jar 2>&1 | tee /tmp/plantaludum-api.log
```

Un 403 sur `/quiz-likes` ne produit pas de pile d'erreur : c'est un refus d'autorisation. Vérifier d'abord le claim `roles` du jeton (Prérequis).

**Keycloak et PostgreSQL (docker compose)** :

```bash
cd plantaludum/api/dev
docker compose logs -f keycloak          # ou : docker logs -f plantaludum-keycloak
docker compose logs -f postgres          # ou : docker logs -f plantaludum-postgres
docker compose logs --since 10m keycloak # fenêtre récente
```

**App Android** : `adb logcat | grep -E "Favorite|Session|HTTP"` (les logs Kermit des favoris et le statut HTTP de chaque appel).

## 5. Points d'attention

- **SDK 0.5.0 additif, non publié** : l'app envoie `liked`/`LIKED_AT` ; une API **ancienne** les ignore (`liked` absent = tout le catalogue) et répond 400 sur `LIKED_AT` ⇒ **déployer l'API avant l'app**. Le mobile compile contre `api/sdk` via `includeBuild` (pas de dépôt Maven) ; `0.4.0` interdit. *(amendé 2026-12-09 — décision utilisateur : publication du SDK différée tant que l'app n'est pas en production)*
- **Aucun changeSet EXP-05** : si `quiz_like` n'a pas `liked_at` ou l'unicité `(user_id, quiz_id)`, la base ou la branche n'est pas la bonne — ne pas créer de migration « pour réparer ».
- **Cœur = store Room** : `quiz.isFavorite` doit rester **0** partout (C-M1). Un cœur rempli qui met `isFavorite = 1` signale une régression.
- **Ordre de la liste connectée** : `liked_at DESC, created_at DESC, id ASC` (départage serveur). Un ordre local différent après merge est attendu si deux likes ont la même seconde (M-2, plan §B.3).
- **Hors ligne / droits** : un 401 ou un **403** sur une écriture favori = « à réessayer » (le favori reste, l'opération reste en file), jamais une déconnexion ; seule une réponse **400/401 du point de refresh** déconnecte (FR-014).
- **Retrait fantôme** : un favori rattaché à un compte, retiré pendant une session anonyme, est rejoué à la reconnexion (C-M4) ; c'est le comportement attendu, pas une perte.
- **V1** : ne pas désinstaller entre le build v3 et le build v4 — sinon la migration n'est pas testée (le test automatisé `RoomMigration3To4Test` reste la preuve de référence).
- **Attentes longues (V7/V7bis)** : utiliser la révocation Keycloak plutôt qu'attendre 30 min quand c'est possible ; consigner la méthode employée.
- **Aucun appareil attaché** : marquer V1–V12 **bloqués** (ne pas cocher), comme EXP-02B l'a fait ; ne pas conclure depuis les seuls tests.
- **`shared/build.gradle.kts`** : fichier utilisateur non commité — jamais indexé ; `git add` par chemins explicites.

## 6. État de la tranche

**Clôturée le 2026-12-09.** **Validée par l'utilisateur le 2026-12-09, scénarios partiellement rejoués, accord explicite** (« Je n'ai pas tout testé, mais je valide »). Les scénarios V1–V12 restent utilisables pour une revalidation complète ; aucun résultat V par V n'a été consigné. Code mergé sur `main` (api et mobile) ; SDK `0.5.0` **non publié** (décision utilisateur du 2026-12-09 : publication différée jusqu'à la mise en production) et consommé via `includeBuild("../api/sdk")`. Le prérequis Keycloak (`api/dev/keycloak-dev-setup.sh`) reste nécessaire sur tout nouveau realm.
