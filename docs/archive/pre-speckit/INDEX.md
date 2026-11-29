# Archive pré-Spec Kit — `mobile`

Ces documents sont **non normatifs** depuis l'adoption de Spec Kit (2026-11-29).
La matière normative vit dans `specs/NNN-*/` et `.specify/memory/constitution.md`.

En cas de contradiction : la constitution puis la spec courante priment. Ce dossier
sert de contexte historique et de source de récolte ; il ne doit pas être cité comme
règle par un agent qui implémente une feature.

| Fichier | Date | Statut d'origine | Devenir dans Spec Kit |
|---|---|---|---|
| `2026-07-13-app-shell-navigation-design.md` | 2026-07-13 | approuvé, à implémenter | shell + navigation de premier niveau ; à réinjecter dans la spec de la première feature qui touche `app/shell/` |
| `2026-07-13-offline-cache-design.md` | 2026-07-13 | approuvé, à planifier | cache Room TTL 24 h, `replaceFeed`, `clearCache` ; contraint `EXP-01` et l'état « cache » de chaque écran |
| `2026-07-13-persistence-architecture-design.md` | 2026-07-13 | approuvé | frontière `core/database`, cache vs durable, `LocalDataSource` ; règle candidate pour la constitution |
| `2026-07-14-scope-a-screens-gbif-design.md` | 2026-07-14 | **proposition**, en attente | constats maquette/GBIF, écarts (FRIEND, feedback de jeu, écran résultat) ; ne pas traiter comme décidé |

Synthèse des décisions extraites : `~/.claude-mem/deliverables/plantaludum/harvest-bmad-superpowers.md`.
