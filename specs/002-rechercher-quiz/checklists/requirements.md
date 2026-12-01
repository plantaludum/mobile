# Specification Quality Checklist: EXP-02A — Rechercher un quiz

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-01
**Updated**: 2026-12-01 (clarify Q1–Q6 résolu : Q1=B, Q2–Q6=A ; note serveur pg_trgm intégrée)
**Feature**: [spec.md](../spec.md)
**Statut**: spec validée ; `plan.md`, `research.md`, `data-model.md`, `quickstart.md`, `contracts/`, `tasks.md` écrits ; `implement` non lancé.

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers / no open product decisions remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded (Q1=B fige la frontière : titre seul, mobile-only côté contrat ; Q6=A exclut EXP-03)
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- **Q1=B** tranche : la recherche porte sur le **titre seul** via le paramètre `name` existant (SDK 0.2.0). Aucun changement de contrat, aucune republication SDK ; le draft API « paramètre `query` + taxon-api + SDK 0.3.0 » du kickoff est **obsolète et remplacé** par une tranche d'optimisation serveur (`pg_trgm` + index + échappement des jokers), sans changement de contrat, dans `api/specs/EXP-02A-rechercher-quiz/`.
- **Note utilisateur** (« Utiliser Postgres FTS… pg_trgm… index optimisé ») : intégrée comme tranche `api` avec interprétation explicite (sémantique inchangée, pas de `tsvector`) — visible dans la spec mobile (§Contexte, §Assumptions, §Clarifications) et dans le plan API (§Design A).
- Conséquences assumées de Q1=B : un terme qui ne matche que le nom d'une espèce ne retourne rien (EXP-02B) ; les accents ne sont pas normalisés (limitation documentée) ; le placeholder existant « un quiz, une plante… » est trompeur et sera corrigé dans le plan.
- Les recommandations du kickoff (Q1=A) n'ont **pas** été retenues par l'utilisateur ; la spec reflète les réponses définitives, pas la recommandation.
- Chaîne : `specify` → `clarify` (résolu) → `plan` → `tasks` → auto-`analyze` (2026-12-01) ; `implement` **non lancé**.

## Flow-back implémentation mobile (2026-12-01)

- [x] T040–T043 : chemin `searchQuizzes(name, page, size)` réseau uniquement, cache Explorer jamais lu/écrit (`SearchRepositoryNoCacheTest`).
- [x] T050–T056, T060–T062 : écran Rechercher (champ, segments Quiz actif / Espèces / Personnes inertes, icône filtre inerte), debounce 300 ms, seuil 2 caractères, annulation + garde d'obsolétisme, défilement infini 20/page, états explicites.
- [x] T070–T071 : invitation / saisie insuffisante / chargement / aucun résultat / erreur + « Réessayer » ; tous localisés dans les 3 locales.
- [x] T080–T081 : régression Explorer (20 tests feed/cache verts, assertions inchangées) ; aucun partage du chemin `getQuizzes`/`replaceFeed` avec la recherche.
- [x] T090 : libellés d'accessibilité barre / effacer / filtre / segments (`contentDescription`).
- [x] T093 : décisions consignées (`SearchBar` → repli `OutlinedTextField`, isolation du cache, token d'obsolescence) dans `tasks.md` §Flow-back.
- [ ] T092 : validation device V1–V11 (appareil + API locale) — à faire par l'utilisateur.
- [ ] Volets `api` (EXPLAIN / plans génériques / repli privilèges) : session parallèle `api`.
