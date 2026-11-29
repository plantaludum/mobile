# Plantaludum Mobile — Constitution Spec Kit

Cette constitution est la source normative du dépôt `mobile` (application Kotlin Multiplatform). Elle est versionnée. Toute feature, plan ou tâche doit s'y conformer.

## Core Principles

### I. Sources versionnées et normatives
Les specs vivent dans le dépôt et sont versionnées : `specs/` (spec, plan, tâches, checklists) et `.specify/memory/constitution.md` sont la source normative vivante du comportement et des contrats. Les documents de `docs/archive/pre-speckit/` et les artefacts BMad/Superpowers sont non normatifs. En cas de contradiction, la priorité est : constitution → spec de la feature → plan → tâches → code. Un code qui diverge doit être réconcilié (flow-back), jamais une spec ignorée silencieusement.

### II. Chaîne Spec Kit obligatoire
Toute feature produit suit, dans l'ordre : `/speckit.specify` → `/speckit.clarify` → `/speckit.plan` → `/speckit.checklist` → `/speckit.tasks` → `/speckit.analyze` → `/speckit.implement`. Aucune implémentation ni activation « En cours » tant que `/speckit.analyze` ne passe pas sans divergence critique ou élevée.

### III. `analyze` = cohérence des artefacts, pas conformité du code
`/speckit.analyze` vérifie la cohérence entre constitution, spec, plan et tâches. Il ne prouve PAS que le code est conforme à la spec. La conformité du code est démontrée par trois moyens obligatoires et complémentaires : les tests (unitaires/intégration selon le dépôt), la revue du diff, et le flow-back. Aucun de ces trois moyens n'est remplaçable par `analyze` seul.

### IV. Flow-back obligatoire
Après implémentation, réconcilier specs et code : toute découverte qui modifie un comportement ou un contrat est réinjectée dans la spec/le plan/les tâches de la feature avant clôture, puis `/speckit.analyze` est relancé. Aucune dérive silencieuse entre la spec et le code. Une feature n'est « terminée » qu'après tests du périmètre touché, revue du diff, flow-back et `analyze` final.

### V. Mémoire et pilotage
claude-mem (projet `plantaludum`) enregistre les décisions, découvertes, blocages et passations. Notion ne porte que l'état, les liens et le sprint — jamais une copie des specs ni des critères d'acceptation. Chaque feature porte un identifiant produit stable (`EXP-01`, `JOU-02`, …) réutilisé dans les deux dépôts, Notion et claude-mem. Aucun secret, token ni configuration locale dans `specs/`, `.specify/`, Notion ou claude-mem.

### VI. Périmètre MVP validé
Le MVP validé comprend : un cache local de consultation seul (lecture best-effort, sans promesse de fonctionnement hors ligne complet), un profil privé, et une création de quiz privée par défaut. Sont HORS MVP et ne doivent pas être introduits implicitement : classement, classification d'organe, FSRS/répétition espacée, niveau global, gamification serveur, relations Amis, partage de résultat. Chacun de ces sujets requiert une nouvelle décision produit et une nouvelle spec post-MVP.

## Règles spécifiques au mobile

### Stack et modules
- Kotlin Multiplatform + Compose Multiplatform. Modules : `:androidApp`, `:shared`, `iosApp/` (Xcode). Le code partagé vit dans `shared/commonMain`, les adaptations dans `androidMain` ou `iosMain` ; pas de duplication de logique métier entre plateformes.
- `:androidApp` et `:shared` conservent leurs responsabilités ; les évolutions iOS de `iosApp/` sont vérifiées dans Xcode quand elles touchent l'intégration native.

### Dépendances et SDK
- Toute dépendance ou mise à jour passe par `gradle/libs.versions.toml` ; pas de coordonnées en dur dans les builds de modules.
- Les appels API métier passent par le SDK généré (`plantaludum-api-kotlin-sdk`) et la couche data existante, pas par des DTO/routes HTTP ad hoc dupliqués dans les features.
- `includeBuild("../api/sdk")` sert au développement local uniquement : la validation finale utilise la version publiée, déclarée dans `plan.md`. Le build mobile dépend physiquement de `../api` — en tenir compte dans la CI et les clones.

### Cache et persistance
- Room reste un cache/local store conforme aux specs existantes (réseau d'abord, TTL, fallback). Il ne devient pas un moteur de synchronisation offline sans nouvelle spec dédiée (gestion des conflits, états d'UI). Pas de promesse de « mode hors ligne complet ».

### Ressources et i18n
- Toute chaîne utilisateur est définie dans `composeResources` et synchronisée entre `values`, `values-en`, `values-fr`. Les noms scientifiques et vernaculaires ne sont pas codés en dur.

### États d'écran et attribution
- Chaque écran spécifie : loading, vide, erreur, retry, état partiel/cache, navigation retour, accessibilité minimale. Les assets distants conservent leur attribution (licence GBIF).

### Référence Figma
- La page `0:1` (Maquette) avec des node IDs précis est la référence visuelle. Un écran ne remplace pas les règles fonctionnelles écrites dans `spec.md` ; un doublon d'écran n'est pas implémenté tant que la version retenue n'est pas indiquée dans la spec.

### Tests et gates
- ViewModels et logique de cache testés dans les sourcesets adaptés. Gates minimales : `./gradlew :shared:testAndroidHostTest`, `./gradlew :shared:iosSimulatorArm64Test` quand le code iOS/common est touché, et `./gradlew :androidApp:assembleDebug` avant merge.

## Gouvernance

- Une session opencode par dépôt ; les commandes `/speckit.*` s'exécutent avec le dépôt comme cwd, jamais depuis la racine `plantaludum`.
- Cette constitution prime sur les autres pratiques du dépôt. Toute modification est documentée (version, date, raison) et ne crée pas de standard fictif absent du dépôt.
- Les commandes Spec Kit ne remplacent ni les tests ni la revue de diff : elles les complètent.

**Version**: 1.0.0 | **Ratified**: 2026-11-29 | **Last Amended**: 2026-11-29
