# Quickstart — EXP-04 « Quiz Detail » : validation sur appareil (V1–V12)

**Branches** : `api` et `mobile` sur `feat/exp-04-detail-quiz`. **SDK api 0.6.0** non publié : le mobile le compile depuis `../api/sdk` (`includeBuild`).

## 1. Prérequis

1. **Base de données.** La tranche api ajoute `observation-3` et `observation-4` (ce dernier **supprime** `observation.country`). Une API de la version précédente qui tourne encore contre la même base échoue dès qu'elle ingère une observation : l'arrêter d'abord.
   - Option A (base de dev) : arrêter l'API en cours, puis `cd api && mvn -N liquibase:update`.
   - Option B (copie, ce qui a servi à la mesure du 2026-12-09) : `docker exec plantaludum-postgres createdb -U plantaludum plantaludum_exp04`, `docker exec plantaludum-postgres sh -c "pg_dump -U plantaludum plantaludum | psql -q -U plantaludum -d plantaludum_exp04"`, puis `mvn -N liquibase:update -Dliquibase.url=jdbc:postgresql://localhost:5455/plantaludum_exp04` et ajouter `--spring.datasource.url=jdbc:postgresql://localhost:5455/plantaludum_exp04` au lancement de l'API.
2. **Backfill** (une fois, base migrée) : `cd api && ./enrich status && ./enrich media --force && ./enrich status` (environ 40 s ; `observations_without_detail` passe de 390 à 2).
3. **API** : `cd api && mvn clean -DskipTests install && mvn -pl server spring-boot:run` (port de `BuildKonfig.API_BASE_URL`, `:8081` en dev). Contrôle : `curl -s localhost:8081/api/v1/quizzes/<id GLOBAL>/detail | jq '.species[].observationsStatus'`.
4. **Mobile** : `cd mobile && ./gradlew :androidApp:assembleDebug` puis installer l'APK (ou lancer l'app iOS). `./gradlew :shared:dependencyInsight --dependency plantaludum-api-kotlin-sdk --configuration androidCompileClasspath` doit afficher `0.6.0 -> project :sdk`.
5. **Comptes** (V7, V9, cas `FRIEND`) : `dev-user-a` / `dev-user-b` du realm de dev (`api/dev/keycloak-dev-setup.sh`).
6. **Quiz froid pour V4** : choisir un quiz `GLOBAL` contenant *Lotus corniculatus* (`5357013`), puis vider son cache :
   `delete from observation where taxon_id = 5357013; delete from taxon_media_refresh where taxon_id = 5357013;`

## 2. Gates déjà passées (machine de dev)

| Gate | Résultat |
|---|---|
| `./gradlew :shared:testAndroidHostTest` | 191 tests, 0 échec |
| `./gradlew :shared:iosSimulatorArm64Test` | 197 tests, 1 échec : `SharedCommonTest.gbifOccurrenceTest` (certificat GBIF, préexistant et documenté depuis EXP-05) |
| `./gradlew :androidApp:assembleDebug` | succès |
| api `mvn clean test` | 525 tests, 0 échec |

## 3. Scénarios

| # | Étapes | Attendu |
|---|---|---|
| V1 | Sans compte (« Continuer sans compte »), Explorer, tap sur l'**en-tête** d'une carte (nom du quiz) ; tap sur une image du carrousel ; retour système. | Détail : titre, « Par {auteur} » ou badge officiel, « N espèces », espèces avec images, bouton « Lancer une partie ». Le carrousel n'ouvre pas le détail. Retour : même position dans la liste. Un tap sur le cœur d'une carte n'ouvre pas le détail. |
| V2 | Même chose depuis Rechercher (faire défiler les résultats avant d'ouvrir) et depuis l'écran « Quiz favoris ». | Onglet sélectionné pendant le détail : Rechercher depuis Rechercher, Explorer depuis Explorer et depuis les favoris. Au retour, la liste de Rechercher garde sa position (retour de gate 3). |
| V3 | Quiz seedé : faire défiler les images d'une espèce ; tap sur une image ; re-tap. | 1 à 3 images par espèce, crédit visible sous l'image. Tap : panneau « Informations » (pays, lieu dessous ; date avec l'heure à droite ; institution ; pas de créateur ni de licence). Re-tap : retour à l'image. |
| V4 | Quiz froid (prérequis 6) ; ouvrir le détail ; puis rouvrir et quitter l'écran pendant le chargement. | Espèce *Lotus* : « Chargement des images… » puis les images (au plus 3 relances de 3 s, sans spinner plein écran). Après sortie de l'écran, plus d'appel `…/detail` dans les logs Ktor. |
| V5 | Image d'une observation sans heure ou sans lieu (records `observation.org`, jeux institutionnels). | Rangée absente, pas de trou ni de « --:-- ». |
| V6 | Appareil en français puis en anglais. | Pays « Espagne » / « Spain » ; lieu dans la langue source (« Marroquina, 28030 Madrid, España ») ; date et heure (`HH:mm`) au format de la locale. |
| V7 | Ouvrir le détail d'un quiz **déjà liké** (cœur plein sur sa carte) ; puis cœur dans le détail (anonyme sans réseau, puis connecté) ; revenir à la liste. | Le détail d'un quiz liké affiche le cœur plein (retour de gate 3). Même état sur la carte et dans l'écran favoris ; anonyme hors ligne : bascule locale immédiate. |
| V8 | Mode avion : ouvrir le détail d'un favori, puis d'un non-favori. | Favori : bandeau hors ligne, noms et **une** image par espèce (instantané), pas de panneau. Non-favori : message d'erreur et « Réessayer ». |
| V9 | Compte B rend `PRIVATE` un quiz ; compte A (ou anonyme) ouvre son détail depuis une liste déjà chargée. | « Ce quiz n'est plus disponible. » et bouton retour. |
| V10 | Tap « Lancer une partie ». | Snackbar « Bientôt disponible », aucune navigation. |
| V11 | TalkBack / VoiceOver ; thème clair puis sombre ; changer d'onglet depuis le détail puis revenir. | Cœur annoncé « Ajouter aux / Retirer des favoris » ; image annoncée « Voir les informations » / « Revoir l'image » ; contrastes lisibles ; le détail est restauré au retour sur l'onglet. |
| V12 | Quiz de démo contenant les ids factices 1 à 4. | Ces espèces sans nom affichent leur id et « Image indisponible » ; aucune requête GBIF côté API pour elles. |

## 4. Résultats

| # | Résultat | Notes |
|---|---|---|
| V1–V12 | **à jouer par l'utilisateur** | aucun appareil n'a été piloté pendant l'implémentation |
