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
- [x] Scope is clearly bounded (Q1=B fige la frontière : titre seul, mobile-only côté contrat ; Q6=A exclut EXP-02B (041), livré depuis)
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- **Q1=B** tranche : la recherche porte sur le **titre seul** via le paramètre `name` existant (SDK 0.2.0). Aucun changement de contrat, aucune republication SDK ; le draft API « paramètre `query` + taxon-api + SDK 0.3.0 » du kickoff est **obsolète et remplacé** par une tranche d'optimisation serveur (`pg_trgm` + index + échappement des jokers), sans changement de contrat, dans `api/specs/EXP-02A-rechercher-quiz/`.
- **Note utilisateur** (« Utiliser Postgres FTS… pg_trgm… index optimisé ») : intégrée comme tranche `api` avec interprétation explicite (sémantique inchangée, pas de `tsvector`) — visible dans la spec mobile (§Contexte, §Assumptions, §Clarifications) et dans le plan API (§Design A).
- Conséquences assumées de Q1=B : un terme qui ne matche que le nom d'une espèce ne retourne rien (recherche d'espèce non planifiée) ; ~~les accents ne sont pas normalisés (limitation)~~ **corrigé par la revue** : le filtre devient insensible aux accents via la tranche api `unaccent` (T100+, FR-008) ; le placeholder existant « un quiz, une plante… » a été remplacé par un placeholder limité au quiz (fait).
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

## Correctifs post-revue utilisateur (2026-12-01 — volet mobile implémenté)

L'utilisateur a revu l'implémentation et refusé le merge temporairement ; quatre correctifs sont planifiés (tâches T100+ dans `tasks.md`, détail dans `plan.md` §« Correctifs post-revue » et `~/.claude-mem/deliverables/plantaludum/exp02a-fix-plan.md`) :

- [ ] **Item 1 (api)** — « Utiliser unaccent dans la recherche » : filtre `name` insensible aux accents — **FR-008 réécrite** (comportement attendu, plus une limitation) ; miroir api FR-012..FR-018 ; changeSets additifs `quiz-5..7` ; contrat HTTP inchangé ; T100–T107 [api].
- [x] **Item 2 (mobile)** — « Utiliser le /api/v1/feed » pour l'Explorer : `QuizRemoteDataSource.getFeed` (feed-only) + mapping `FeedPageDtoOut` (`mapNotNull { it.quiz }`) ; cache/TTL/offline et tests Explorer intacts (fakes adaptés, assertions inchangées) — 72 tests shared verts ; T120–T124.
- [x] **Item 3 (mobile)** — data source + repository de recherche dédiés dans le module search : `SearchQuizRemoteDataSource` + `DefaultSearchQuizRepository`, `TaxonMetadataResolver` partagé, `QuizRepository.searchQuizzes` retiré ; T125–T128.
- [x] **Item 4 (mobile)** — hygiène des commentaires : références méta retirées du code **périmètre branche** (contenu technique conservé, dossiers `specs/` intouchés, marqueurs hérités d'EXP-01 dans les fichiers non touchés laissés en place) ; grep de périmètre → 0 match ; T129.
- [x] T130 (mobile) : 72 tests `:shared:testAndroidHostTest`, 48 tests iOS filtrés, `:androidApp:assembleDebug` — après `clean` + `--rerun-tasks --no-build-cache`.
- [ ] T131 : validation device **V12** (« espece » → « Espèces », exige l'api `unaccent`) et **V13** (Explorer via `/feed`) — à faire par l'utilisateur.
- [x] T132 (mobile) : flow-back consigné dans `tasks.md` §Flow-back correctifs post-revue ; volets api (SQL final, `EXPLAIN`, `mvn clean test`) laissés à la session parallèle.

Décisions de plan **contestables à la relecture** : repository de recherche déplacé dans `features/search` (vs méthode gardée sur le repository du feed) ; résolveur taxon extrait et partagé (vs duplication) ; réutilisation de `QuizPageDto` pour les deux endpoints ; balayage des commentaires **limité au périmètre de la branche (décision user du 2026-12-01, appliquée)** ; wrapper IMMUTABLE + dictionnaire qualifié côté api ; pré-requête `id IN` pour le prédicat `name` (round 1).

## Remplacement par le FTS natif (2026-12-02 — décision user : docs mobiles alignées, implémentation api à faire)

- **Directive** : « Utilise le FTS natif de PostgreSQL… on aura de meilleurs résultats… Ne pas choisir de langue. » → config **`simple`** (ni stemming ni mots vides). **Critère d'acceptation : « pres fleur » DOIT retourner « Les fleurs des prés ».** Encodé côté mobile : **FR-008b** (recherche par mots, ET strict, préfixes), **FR-009 réécrite** (pertinence puis récence), edge cases et SC-008 mis à jour ; miroir api : FR-019..FR-031, SC-009..SC-011.
- **Zéro code mobile** : le paramètre `name` et le SDK 0.2.0 sont inchangés ; seules les docs changent (quickstart V12/V12b/V14 — **T150 [mobile-docs]**, fait ; contrat et data-model mis à jour). Vérifié contre le code : l'écran envoie `name` + pagination/décorations (et les défauts `sort`/`direction` du SDK, ignorés par le serveur quand `name` est présent) et affiche l'ordre serveur sans tri client.
- Décisions de plan api **contestables à la relecture** : colonne générée STOCKÉE (vs index d'expression) ; tokenisation en SQL (vs applicative) ; branche SQL native avec authz répliquée quand `name` est présent (vs pré-requête d'ids + Criteria sans pagination) ; COUNT+page en deux instructions (vs fenêtre) ; `ts_rank` poids par défaut ; `sort`/`direction` ignorés quand `name` est présent.
- Tâches **T140–T151** (miroir api Phase 7 + T150 [mobile-docs] + flow-back). L'ancien faux V12 était un **faux positif de validation** (instance 8081 périmée — diagnostic consigné) ; procédure de relance intégrée au quickstart.

## Flow-back EXP-02B (041) — filtres et tri (2026-12-02)

- [x] La recherche accepte un filtre d'origine et un tri explicite ; **pertinence = défaut sans tri** (aucun `sort` envoyé) ; application en temps réel et reset toujours visible dans la feuille (révision 2026-12-05) — `specs/003-filtrer-trier-quiz/` T185/T186/R8.
- [x] « EXP-03 » → « EXP-02B (041) » dans ce dossier ; « recherche d'espèce (EXP-02B) » → « recherche d'espèce non planifiée ».
- [x] L'icône de filtre est active (feuille M3, pastille, reset) ; l'état EXP-02A sans choix utilisateur est inchangé.
- [x] Les deux items de périmètre de cette checklist sont réalignés (`EXP-02B (041)`, recherche d'espèce non planifiée).
- [x] Références : `specs/003-filtrer-trier-quiz/` ; volet api/EXP-02A (tri explicite honoré par la branche FTS) laissé au dépôt `api/` (hors périmètre de cette tranche).
- [x] Barre de recherche alignée sur la Search bar M3 `522:9181` (round 3, 2026-12-06) : 56 dp, rayon 28, `surface-container-high`, loupe, sans trailing ; flux et placeholder inchangés.
- [x] Round 4 (2026-12-06) : croix d'effacement réintroduite **quand le champ contient du texte** (dérogation à `522:9181`, `search_cd_clear`) et état de focus animé ; voir `specs/003` FR-018.
