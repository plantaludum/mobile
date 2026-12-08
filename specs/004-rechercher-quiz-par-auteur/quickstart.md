# Quickstart — validation sur appareil EXP-02C (V1..V9, gate 3)

> À dérouler par l'utilisateur (appareil ou émulateur + ses yeux). Motif EXP-02B
> (`specs/003-filtrer-trier-quiz/quickstart.md`). Tout ce qui est automatisable a déjà tourné
> (`tasks.md` §Implémentation).

## Prérequis

1. **API de la branche** `feat/exp-02c-rechercher-quiz-par-auteur` (dépôt `api`) :
   ```bash
   cd api
   cp -n .env.example .env                      # une seule fois ; .env est ignoré par git
   # .env : SERVER_PORT=8081 et, optionnel (fraîcheur des renommages), KEYCLOAK_SYNC_CLIENT_SECRET
   mvn -DskipTests install                      # INDISPENSABLE après checkout (leçon EXP-02A)
   mvn -N liquibase:update                      # user-profile-1..4 (déjà fait sur la base dev locale le 2026-12-07)
   ./seed up --type prod                        # 3 quiz officiels
   ./seed replay quiz:demo-quizzes              # quiz démo réattribués au pool d'auteurs
   ./seed up --type dev                         # user:demo-user-profiles (8 auteurs)
   mvn -pl server spring-boot:run               # lit api/.env : port 8081 sans rien exporter
   ```
   Le serveur lit `api/.env` quand il est lancé depuis `api/` (`spring-boot:run`, `java -jar
   server/target/server-*.jar`, `./seed`) ; plus aucune variable à exporter. Secret du client
   `plantaludum-sync` : `api/docs/keycloak-profile-sync.md` (étape 5).
2. **SDK 0.4.0** : développement via l'`includeBuild("../api/sdk")` existant (déjà le cas) ;
   **validation finale au tag `sdk-v0.4.0`** (checkout du tag dans `api/` après le go de
   publication) — refaire au minimum V1, V2, V7 au tag.
3. App mobile : `./gradlew :androidApp:installDebug` depuis la branche mobile.

Pool d'auteurs démo : `instelce`, `élodie`, `jane.doe`, `marc_dupont`, `lea-fleurs`, `botaniste75`,
`camille`, `pierre` (3 à 4 quiz chacun). Quiz officiels : « Les fleurs des prés », « Les fleurs du
jardin », « Les plantes sauvages ».

## Scénarios

| # | Étapes | Attendu |
|---|---|---|
| V1 | Ouvrir **Explorer** | Cartes communautaires : rangée `🍃 N plantes` puis, 12 dp plus loin, icône `circle-user-round` + nom brut (ex. `jane.doe`). Cartes officielles : `🍃 N plantes` puis l'icône **BadgeCheck seule** (pas de texte, pas de pastille). Rien d'autre ne change (titre, images, attribution, hauteur de carte). |
| V2 | **Rechercher** `jane` ; puis `elo` ; puis `élodie` ; puis `pres fleur` | `jane` ⇒ les 4 quiz de `jane.doe` ; `elo`/`élodie` ⇒ ceux d'`élodie` ; `pres fleur` ⇒ « Les fleurs des prés » (inchangé). Les correspondances de titre passent avant les correspondances d'auteur seul. |
| V3 | Rechercher `plantaludum` | Aucun quiz officiel retourné par le nom d'auteur (les officiels n'ont pas de nom). |
| V4 | Carte d'un quiz dont l'auteur est absent du miroir (ex. un quiz créé par un compte jamais revenu ; à défaut : `DELETE FROM user_profile WHERE username='pierre'` puis rafraîchir, et réinsérer par `./seed replay user:demo-user-profiles`) | Aucune ligne auteur, compteur de plantes seul, aucun « Inconnu ». |
| V5 | Nom long : `UPDATE user_profile SET username='botaniste75-qui-a-un-pseudonyme-vraiment-tres-long' WHERE username='botaniste75'` puis rafraîchir ; rotation ; taille de police système maximale | Le nom se tronque avec « … » ; le compteur de plantes n'est jamais tronqué. (Remettre ensuite : `./seed replay user:demo-user-profiles`.) |
| V6 | Installer d'abord l'app **main** (cache v2) et charger Explorer ; puis installer la branche (v3) | Aucune erreur au lancement ; cartes d'abord sans ligne ni badge (cache antérieur), puis enrichies au rafraîchissement ; mode avion après rafraîchissement ⇒ ligne auteur **et** badge servis du cache. |
| V7 | Thèmes clair puis sombre | Icône BadgeCheck identifiable à 14 dp, teinte `onSurfaceVariant` (contraste non textuel ≥ 3:1). **Validation visuelle par l'utilisateur** de l'interprétation « icône seule, sans pastille, sans texte ». Ligne auteur comparée à la maquette Figma `97:3036`. |
| V8 | TalkBack sur une carte communautaire puis une carte officielle | « Auteur : jane.doe » annoncé **une seule fois** ; sur l'officielle, l'icône annonce « Officiel » une seule fois ; aucun focus supplémentaire, carte toujours sans action. |
| V9 | Rechercher `jane` avec les filtres EXP-02B (origine « Communauté », tri « Populaires ») ; puis hors ligne en vue filtrée | Terme et filtres se combinent (temps réel, reset inchangés) ; hors ligne filtré inchangé (message réseau + « Voir tous les quiz »). |

Consigner les résultats (OK/KO + capture si KO) dans `tasks.md` §Implémentation (T241).
