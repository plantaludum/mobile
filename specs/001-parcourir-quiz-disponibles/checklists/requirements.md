# Specification Quality Checklist: EXP-01 — Parcourir les quiz disponibles

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-11-29
**Updated**: 2026-11-29 (clarify Q1–Q5 intégrées ; exigence de cache taxon ajoutée)
**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- Q1–Q5 (clarify) sont intégrées : défilement infini, vernaculaire requis, seed GLOBAL, pas de favori, tap no-op.
- Validation manuelle (2026-11-29) : ajout de **FR-014** + scénario US1 n°6 (entrée anonyme depuis « Continuer sans compte »), qui manquait alors que Q3=A retient la navigation anonyme ; l'entrée vaut pour la session (pas de préférence invitée persistée).
- NQ1–NQ3 sont intégrées : repli = nom scientifique (NQ1=A), TTL 30 j / serve stale / refresh à l'usage / purge logout (NQ2=A), cache de toutes les métadonnées taxon + borne LRU configurable (NQ3=C). Plus aucun `[NEEDS CLARIFICATION]`.
- Le contrat de pagination (enveloppe `PagedResult`) est vérifié dans le code : le runtime renvoie une enveloppe, mais le SDK généré expose un type erroné (cf. Assumptions). Correctif SDK requis côté `api`.
- L'exigence de vernaculaire élargit EXP-01 en tranche transverse (API + SDK + mobile) : voir le plan pour les prérequis `api`.
