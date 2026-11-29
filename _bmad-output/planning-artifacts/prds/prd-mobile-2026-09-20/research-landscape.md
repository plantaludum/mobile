# Plantaludum — Étude du paysage concurrentiel et technique (2025-2026)

> Document de recherche produit pour le PRD mobile.
> Date de collecte : **20 septembre 2026**. Toutes les sources sont datées ou vérifiables aux URL indiquées.
> ⚠️ Les règles des app stores et les versions d'algorithmes évoluent vite : les points marqués **[À REVÉRIFIER]** doivent être reconfirmés avant tout engagement produit ou juridique.

**Rappel de positionnement :** Plantaludum est une app d'**apprentissage / entraînement** à la reconnaissance du vivant (plantes d'abord, puis oiseaux, insectes, champignons, animaux), pas une app d'**identification**. Cette distinction structure toute l'analyse ci-dessous.

---

## 1. Les apps d'identification existantes — et où est le trou

### 1.1 Tableau de synthèse

| App | Éditeur / statut | Modèle économique | Mode apprentissage ? | Open source ? |
|---|---|---|---|---|
| **Pl@ntNet** | Consortium public français (CIRAD, Inria, INRAE, IRD, Fondation Agropolis) | Gratuit, financement public + API payante au-delà du non-lucratif | ❌ Aucun | 🟡 Partiel : code serveur/données sous BSD/MIT/GPL sur GitHub, **apps mobiles non open source** |
| **iNaturalist** | Association 501(c)(3) US (indépendante depuis 2023) | Gratuit, philanthropie/subventions (11,5 M$ levés, dernier grant 1,5 M$ en juin 2025) | ❌ Aucun (identification collaborative, pas d'entraînement) | ✅ « Presque tout » le code est open source |
| **Seek by iNaturalist** | Même équipe + CalAcademy, NatGeo, WWF, Visipedia | Gratuit, philanthropie | 🟡 Gamification (badges, défis, listes d'espèces proches) mais **pas de mémorisation ni de quiz** | 🟡 Partiellement |
| **Merlin Bird ID** | Cornell Lab of Ornithology | Gratuit, financé par l'université + dons | 🟡 Voir §2 — pratique via eBird quiz et événements Bird Academy, pas dans l'app | ❌ Propriétaire |
| **PictureThis** | Glority (société commerciale, CN/US) | Abonnement ~30-40 $/an après essai 7 j ; version gratuite à crédits + pubs | ❌ Aucun | ❌ Propriétaire |
| **Flora Incognita** | TU Ilmenau + Max-Planck (recherche publique DE) | Gratuit, financement public | ❌ Aucun | ❌ Propriétaire (gratuit ≠ libre) |
| **ObsIdentify** | Observation International Foundation + Naturalis + Natuurpunt (non-lucratif NL/BE) | Gratuit, non-lucratif | 🟡 Badges, défis, tips — même logique que Seek | ❌ Propriétaire |

### 1.2 Détails utiles

- **Pl@ntNet** : ~85 000 espèces couvertes sur ~400 000 estimées, 54 langues, 100 000 à 700 000 nouveaux utilisateurs/jour selon les périodes. Une étude d'impact montre que **12 % seulement** des usages sont professionnels (recherche, gestion, agriculture, **enseignement**) — l'immense majorité est curiosité personnelle. C'est le signal que la demande d'apprentissage structuré n'est pas servie par l'outil.
  - https://en.wikipedia.org/wiki/Pl@ntNet
  - https://opensource.com/article/21/7/open-source-plantnet
- **Pl@ntNet API** : gratuite pour usage limité et non lucratif ; tarification commerciale ~2 €/1000 requêtes au-delà de très gros volumes ; quotas par plan, 20 requêtes simultanées max.
  - https://my.plantnet.org/terms_of_use
  - https://my.plantnet.org/doc/api/identify
- **ObsIdentify** : base de 314 M d'observations, 145 595 espèces, 138 M de photos, 584 000 utilisateurs (chiffres 2026). Couverture Europe + Caraïbes néerlandaises uniquement.
  - https://en.wikipedia.org/wiki/Observation.org
  - https://apps.apple.com/us/app/obsidentify/id1464543488
- **Benchmarks de précision** (revues indépendantes 2025-2026) : ObsIdentify et Leafsnap en tête, Pl@ntNet proche derrière, PictureThis légèrement en retrait.
  - https://commonbynature.com/2025/05/15/the-best-plant-app-comprehensive/
  - https://academic.oup.com/bioscience/article/74/9/601/7815612 (revue scientifique du paysage des apps d'identification automatisée)

### 1.3 Le trou à combler

Aucune des six apps ne fait de l'**apprentissage durable**. Elles répondent toutes à « qu'est-ce que c'est ? » (question ponctuelle, réponse jetable), jamais à « comment est-ce que je saurai le reconnaître dans six mois sans mon téléphone ? ».

Le vide se situe précisément à l'intersection de quatre propriétés, où **aucun acteur** ne se trouve aujourd'hui :

1. **Entraînement** (pas identification) — avec rétention mesurée dans le temps
2. **Multi-taxons** (plantes → oiseaux, insectes, champignons, animaux) — les rares outils d'entraînement sérieux sont mono-taxon (oiseaux, cf. §2)
3. **Open source + sans tracker + F-Droid** — aucune app d'identification grand public n'est distribuée sur F-Droid
4. **Gratuit sans abonnement ni pub** — seul PictureThis monétise agressivement, mais les alternatives gratuites n'apprennent rien

Point d'attention stratégique : ces apps ne sont **pas des concurrentes mais des complémentaires**. Le discours produit devrait être « Pl@ntNet vous dit ce que c'est, Plantaludum vous apprend à le savoir » — ce qui ouvre aussi la porte à des partenariats (Pl@ntNet, iNaturalist, GBIF sont des institutions publiques ou non-lucratives, pas des rivaux commerciaux).

---

## 2. Les apps qui entraînent réellement la reconnaissance d'espèces

### 2.1 Le segment oiseaux : mature, payant, mono-taxon, fermé

C'est le **seul segment sérieux** du marché de l'entraînement. Il valide la demande et montre le prix que les gens acceptent de payer.

| Outil | Nature | Prix | Open source |
|---|---|---|---|
| **Larkwire** | Système d'apprentissage par le jeu, cours audio (chants) + cours visuels (plumage) ; « l'app utilisée par les professionnels pour maîtriser le birding à l'oreille » | Payant (achat/abonnement) | ❌ |
| **Chirp! Bird Songs & Calls** | Quiz personnalisables sur 250+ chants nord-américains | Payant, moins cher que Larkwire | ❌ |
| **ChirpQuiz** | Quiz de chants, base mondiale 8 000+ espèces | Freemium | ❌ |
| **eBird Quiz** (Cornell) | Quiz web photo/son, 20 questions par session, répétable à l'infini ; barre de réussite recommandée : 15/20 | Gratuit | ❌ |
| **Cornell Bird Academy** | Cours en ligne structurés (« Be a Better Birder 1/2 », « Bird Song Basics ») | **29,99 $/cours**, bundle 3 cours 59,99 $ | ❌ |

Sources :
- https://www.larkwire.com/
- https://play.google.com/store/apps/details?id=com.birdapp.quiz
- https://birdcount.in/practice-bird-id-digital-tools/
- https://academy.allaboutbirds.org/product/be-a-better-birder-size-and-shape/
- https://www.birdwatchingdaily.com/birds/field-guides-and-apps/best-birdsong-apps/

**Merlin lui-même** : le quiz n'est pas *dans* Merlin. Le workflow recommandé par la communauté est « Merlin pour explorer les espèces attendues → eBird Quiz pour se tester ». Cornell organise aussi des événements de trivia live (« Merlin Bird ID Trivia », « Bird ID Trivia: Merlin vs Birders »). Il n'existe **pas de moteur de répétition espacée** dans cet écosystème.
- https://support.ebird.org/en/support/solutions/articles/48000966225-merlin-tips-and-tricks
- https://academy.allaboutbirds.org/live-event/bird-id-trivia-merlin-vs-birders/

### 2.2 Le segment plantes : amateur, fragmenté, sans moteur mémoire

- **PlantaLearn** (fr, web) — flashcards + quiz botaniques, ~400 plantes, 4 modes (traits, moyens mnémotechniques, confusions, familles). Gratuit. Le concurrent français le plus proche conceptuellement, mais web-only et catalogue restreint. ⚠️ Nom très proche de « Plantaludum » — **[À REVÉRIFIER : risque de confusion de marque]**. https://plantalearn.fr/
- **Fleurs : Identifier les plantes** (Asmolgam) — 110 fleurs, modes quiz facile/difficile, QCM 4 ou 6 options, mode chronométré, flashcards noms communs + latins. Jouet, pas outil. https://play.google.com/store/apps/details?id=com.asmolgam.flowers
- **Quiz web génériques** (quizz-gratuit.eu, quizz.biz, mesexercices.com) — culture générale, sans progression ni mémoire.

### 2.3 Anki / Quizlet : l'infrastructure existe, le contenu biodiversité est artisanal

- **AnkiDroid** : plus de 6 000 decks partagés toutes thématiques confondues. Des decks botanique/ornithologie existent mais sont faits main, de qualité et de couverture très inégales, sans photos de terrain géolocalisées, sans multi-taxon cohérent. https://f-droid.org/packages/com.ichi2.anki/
- **Quizlet** : decks utilisateurs, modèle freemium, orienté révision scolaire. https://en.wikipedia.org/wiki/Quizlet

**C'est la validation la plus forte du concept Plantaludum** : des gens font déjà ce travail à la main dans Anki. Plantaludum = ce qu'ils bricolent, mais automatisé depuis GBIF, avec des photos réelles, multi-taxon et un moteur moderne.

### 2.4 État de l'open source dans ce segment

- Sur **F-Droid**, catégorie Science & Éducation : on trouve des moteurs génériques (AnkiDroid, FlashCards, Flash Deck, Really Basic Vocab, QuizFlow sur IzzyOnDroid) et une app de suivi des papillons — **aucune app d'entraînement à la reconnaissance d'espèces**.
  - https://f-droid.org/categories/science-education/
- Projets de niche sur GitHub : `bbergerud/merlin` (quiz d'identification d'oiseaux + webscraping), sans distribution mobile.

➡️ **Conclusion §2 :** la demande est prouvée et solvable (Cornell vend des cours 30 $, Larkwire est un business viable), mais l'offre est mono-taxon, propriétaire, anglophone/nord-américaine, et sans répétition espacée. Le créneau multi-taxon + FSRS + libre + F-Droid est **vide**.

---

## 3. FSRS : état de l'art, implémentations, faisabilité KMP

### 3.1 Où en est l'algorithme (septembre 2026)

| Version | Statut | Nb de paramètres | Note |
|---|---|---|---|
| FSRS-4 / 4.5 | Obsolète | 17 / 19 | — |
| FSRS-5 | Stable, largement porté | 19 | Base de la plupart des ports |
| **FSRS-6** | Version officielle stable majoritaire | **21** | Cible réaliste pour un v1 |
| **FSRS-7** | Dernière version, en cours de déploiement Anki | **34** | Intervalles **fractionnaires**, pondération par récence, pénalités de planification |

**FSRS-7** est la nouveauté 2026. Contrairement à toutes les versions précédentes conçues pour des intervalles en jours entiers, **FSRS-7 travaille en intervalles fractionnaires**. Il ajoute une pondération par récence (les révisions récentes comptent plus), des pénalités de planification qui corrigent deux défauts (intervalles ultra-courts pour les révisions du même jour à haute rétention désirée, et sauts d'intervalle massifs à basse rétention désirée), et un paramètre optimisable contrôlant la platitude de la courbe d'oubli par utilisateur. Dans Anki, FSRS-7 est livré avec pondération par récence *et* pénalités activées. Au 19 septembre 2026, l'optimisation FSRS-7 est devenue rapide, avec réoptimisation automatique par preset tous les 7 jours par défaut.

Benchmark officiel (~1,7 milliard de révisions, 20 000 utilisateurs Anki) :
- Sans révisions same-day : FSRS-7 recency **0,3370** vs FSRS-6 **0,3460** (log loss, plus bas = mieux)
- Avec révisions same-day : FSRS-7 recency **0,3178** vs FSRS-6 **0,3842** — écart très net

Sources :
- https://github.com/open-spaced-repetition/srs-benchmark
- https://open-spaced-repetition.github.io/awesome-fsrs/
- https://github.com/Expertium/Clanki/pull/184
- https://en.wikipedia.org/wiki/Anki_(software)

⚠️ **[À REVÉRIFIER]** Le statut exact « beta vs stable » de FSRS-6/7 dans Anki bouge de mois en mois. À reconfirmer avant de figer une version cible.

### 3.2 Implémentations disponibles et licences

**Ports Kotlin (les trois options réelles) :**

| Projet | Version FSRS | Licence | Plateforme | État |
|---|---|---|---|---|
| **`open-spaced-repetition/FSRS-Kotlin`** | **v6** | **MIT** | **JVM / Android uniquement** | Officiel OSR, ~17 commits, pas d'optimiseur (21 params pré-réglés) |
| **`LordDarthArt/fsrs-kotlin`** (`ru.lorddarthart.fsrs`) | **v5** | **Apache-2.0** | **Kotlin Multiplatform** (targets incl. iosX64), zéro dépendance hors stdlib Kotlin 2.1.21 | Publié sur Maven Central, **v0.1.0**, très jeune (2026) |
| `michalperlak/fsrs.kt` | ancienne | — | JVM | Peu actif |

- https://github.com/open-spaced-repetition/FSRS-Kotlin
- https://central.sonatype.com/artifact/ru.lorddarthart.fsrs/fsrs-iosx64
- https://github.com/michalperlak/fsrs.kt

**Le cœur avec optimiseur — `fsrs-rs` (Rust) :**
- Licence **BSD-3-Clause**, supporte **FSRS-6 et FSRS-7** (sélection par nombre de paramètres)
- Inclut **l'optimiseur/entraîneur** et des capacités de simulation
- Noyaux scalaires + SIMD pour l'inférence, gradients analytiques pour l'entraînement, **sans dépendance tensorielle lourde** → portable
- Bindings officiels : C, Python, Node.js, Dart, PHP — **pas de binding Kotlin/JNI officiel**
- Entrée de l'optimiseur : des `FSRSItem` contenant un vecteur de `FSRSReview { rating: 1..4, delta_t: jours écoulés }`
- https://github.com/open-spaced-repetition/fsrs-rs

**Référence d'API la plus lisible — `py-fsrs`** (licence **MIT**) :
- `Rating` : `Again`(1), `Hard`(2), `Good`(3), `Easy`(4)
- `Card` : sérialisable JSON, porte `due`, stabilité, difficulté, état, étape
- `ReviewLog` : au minimum `rating` + `review_datetime`, sérialisable
- `Scheduler(parameters: 21 poids, desired_retention=0.9, learning_steps=(1min, 10min), relearning_steps=(10min,), maximum_interval=36500, enable_fuzzing=True)`
- https://github.com/open-spaced-repetition/py-fsrs

### 3.3 Adoption hors Anki

Plus de 30 applications ont intégré FSRS : Mochi Cards, RemNote, Obsidian (plugins), Logseq, SiYuan, Chessbook, WordVault, Read Frog, Rember, Avorio, Discito, Mochi, True Recall, SpacedCards, LinGoat, BrioVocab, Quanta (FSRS-6 natif via `ts-fsrs`), Org-fc, etc.
➡️ FSRS est devenu **le standard de fait** de la répétition espacée moderne. Aucune de ces apps n'est dans le domaine de la biodiversité. https://open-spaced-repetition.github.io/awesome-fsrs/

### 3.4 Ce que l'implémentation exige concrètement

**Modèle de données minimal (par carte) :**
- `stability` (S) — jours avant que la probabilité de rappel tombe à 90 %
- `difficulty` (D) — 1..10
- `due`, `state` (New / Learning / Review / Relearning), `step`
- `last_review`
- `retrievability` (R) — **calculé** à la volée depuis S et le temps écoulé, pas stocké

**Journal de révision (`review_log`) — obligatoire et non négociable :**
- `card_id`, `rating` (1-4), `review_datetime` (UTC), `elapsed_days` / `delta_t`, `state` avant révision, idéalement `review_duration`
- ⚠️ **C'est la donnée la plus précieuse de l'app.** Sans historique complet, pas d'optimisation personnalisée, pas de migration vers FSRS-7, pas de diagnostic. Elle doit être append-only, sauvegardable/exportable et survivre aux migrations de schéma. À poser **dès le v1**, même si l'optimiseur n'arrive que plus tard.

**Paramètres globaux :** les 21 poids (FSRS-6) ou 34 (FSRS-7), `desired_retention` (défaut 0,9, à exposer à l'utilisateur), `learning_steps`, `relearning_steps`, `maximum_interval`, `enable_fuzzing`.

**Optimiseur (phase 2, pas v1) :** entraînement sur l'historique personnel de l'utilisateur. Trois voies possibles :
1. **Paramètres par défaut** (v1) — FSRS-6 avec les 21 poids publiés fonctionne très bien pour la plupart des utilisateurs et suffit largement au lancement
2. **Optimisation côté serveur** — envoyer l'historique (anonymisé) à un service, renvoyer les paramètres. Simple à coder, mais coûte un backend et pose une question de vie privée + compatibilité F-Droid (dépendance à un service réseau)
3. **Optimisation embarquée** — binding Kotlin/JNI vers `fsrs-rs` (Android) + cinterop Kotlin/Native (iOS). Faisable techniquement (`fsrs-rs` est sans dépendance lourde) mais **c'est le chantier le plus coûteux du projet** et il faut vérifier la compatibilité F-Droid des toolchains Rust

### 3.5 Verdict de faisabilité pour Plantaludum (Kotlin Multiplatform)

- ✅ **FSRS est faisable en KMP sans travail de recherche.** L'algorithme de scheduling est ~200 lignes de maths pures, sans I/O.
- ⚠️ **Aucune option n'est parfaite telle quelle :** l'implémentation officielle est MIT mais JVM-only et v6 ; l'implémentation KMP est Apache-2.0 mais v5 et en v0.1.0 (jeune, peu de garanties).
- 💡 **Option la plus lazy et la plus robuste : porter `FSRS-Kotlin` (MIT, v6) en `commonMain`.** Le code est du calcul pur, la seule adhérence JVM à remplacer est `java.time.LocalDateTime` → `kotlinx-datetime`. Une poignée d'heures de travail, licence MIT compatible, contrôle total, pas de dépendance v0.x d'un tiers inconnu. Le port est d'ailleurs contribuable en amont à OSR.
- 🎯 **Cibler FSRS-6** pour le v1 (paramètres par défaut, pas d'optimiseur). FSRS-7 est meilleur mais les ports n'existent qu'en Rust — à garder comme évolution, en s'assurant que le `review_log` permettra la migration.
- ✅ **Licences compatibles avec tout, y compris F-Droid :** MIT, Apache-2.0, BSD-3-Clause. Pas de contamination AGPL (Anki lui-même est AGPLv3 — **ne pas réutiliser de code Anki**). https://en.wikipedia.org/wiki/Anki

---

## 4. Financement par dons + contraintes des stores

### 4.1 Ce qui marche réellement pour un projet FOSS solo

**Ordre de grandeur réaliste, à assumer dans le PRD :** les dons couvrent des *coûts*, très rarement un *salaire*.

- **Organic Maps** (6 M+ d'utilisateurs, app très visible) : ~**82 €/semaine** sur Liberapay pour un objectif affiché de 3 000 €/semaine. Le projet reconnaît publiquement que « la majorité des dépenses ont été financées par les fondateurs depuis le début » et qu'il est « loin d'une quelconque viabilité financière ». Le vrai financement est venu de **subventions ciblées (NGI Zero / NLnet)**.
  - https://liberapay.com/OrganicMaps/donate
  - https://github.com/sponsors/organicmaps
- **AntennaPod** : « n'a pas besoin de beaucoup d'argent », les coûts annuels sont couverts par les dons existants. Construit par des bénévoles sans intérêt commercial.
  - https://antennapod.org/contribute/
  - https://forum.antennapod.org/t/should-antennapod-begin-accepting-donations/249

**Leçon pour Plantaludum :** viser les dons pour couvrir l'infrastructure (hébergement, comptes développeur Apple 99 $/an, CDN d'images), et chercher **les subventions** pour financer le temps de développement (§5).

**Canaux :**

| Canal | Frais | Notes |
|---|---|---|
| **Liberapay** | Non lucratif, frais les plus bas du marché ; récurrence native | Le choix de référence dans le monde F-Droid |
| **GitHub Sponsors** | 0 % de commission GitHub (frais de traitement Stripe seulement) | Meilleure visibilité auprès des développeurs, mais pas du grand public |
| **Open Collective** | ~5-10 % (fiscal host inclus) | Utile si besoin d'une structure juridique/transparence comptable sans créer d'association |
| **Ko-fi** | 0 % sur le plan gratuit | Bon pour les dons ponctuels du grand public, moins « militant » |

- https://en.wikipedia.org/wiki/Liberapay
- https://forum.f-droid.org/t/donation-platform-with-lowest-fees/29422

### 4.2 Apple App Store — règles 2026

**Texte en vigueur (guidelines consultées le 20/09/2026) :**

- **3.2.2(iv) — interdit :** « Sauf si vous êtes un *approved nonprofit* ou autrement autorisé par 3.2.1(vi), **collecter des fonds dans l'app** pour des œuvres caritatives et des levées de fonds. Les apps qui cherchent à lever des fonds pour de telles causes **doivent être gratuites sur l'App Store et ne peuvent collecter des fonds qu'en dehors de l'app, par exemple via Safari ou SMS.** »
- **3.2.1(vi) — autorisé :** les *approved nonprofits* peuvent lever des fonds directement dans leur app, à condition de proposer **Apple Pay**, de divulguer l'usage des fonds, de respecter les lois locales et de fournir des reçus fiscaux.
- **3.1.1 — tipping :** « Les apps peuvent utiliser des monnaies d'achat intégré pour permettre aux clients de *tipper* le développeur ou les fournisseurs de contenu. » (via IAP, donc commission Apple)
- https://developer.apple.com/app-store/review/guidelines/

**Traduction pour un développeur solo sans association :**
- ❌ Pas de bouton « Faire un don » qui collecte dans l'app.
- ✅ **Un lien vers une page externe (Liberapay / GitHub Sponsors) ouvrant dans le navigateur est explicitement la voie prévue** par 3.2.2(iv).
- ✅ Alternative : passer par un IAP « pourboire au développeur » (tipping) — mais Apple prend sa commission et cela ne s'appelle pas un don.
- 💡 **Créer une association loi 1901 française et obtenir le statut *approved nonprofit* Apple** débloquerait les dons in-app avec Apple Pay sans commission. À arbitrer dans le PRD : coût administratif vs gain. **[À REVÉRIFIER : conditions exactes d'éligibilité pour une association française]**

**Contexte liens externes (US) :** depuis mai 2025, suite à la décision Epic v. Apple, **3.1.1(a)** stipule qu'« aucun *entitlement* n'est requis pour inclure des boutons, liens externes ou appels à l'action dans les apps du storefront États-Unis ». La commission de 0 % sur ces liens sortants est en vigueur le temps que le tribunal de district fixe un taux « raisonnablement lié aux coûts réels d'Apple » (Neuvième Circuit, 11 décembre 2025). La Cour suprême a accordé le certiorari le 30 juin 2026 sur une question de procédure ; décision attendue en 2027.
➡️ Pour du **don** (pas de la vente de contenu numérique), ces évolutions sont secondaires : la voie « lien externe » était déjà autorisée. Mais elles réduisent le risque réglementaire général. **[À REVÉRIFIER : situation très mouvante]**
- https://www.macobserver.com/news/apple-app-store-link-out-injunction-live-what-changed-developers/
- https://www.revenuecat.com/blog/growth/apple-anti-steering-ruling-monetization-strategy
- https://www.courthousenews.com/apples-fight-over-commissions-for-linked-out-app-store-purchases-continues-in-federal-court/

### 4.3 Google Play — règles 2026

- **Politique Paiements, section 3(b) :** Google Play Billing **n'est pas requis** pour certains types de paiements, la liste incluant explicitement les « **tax exempt donations** » (dons exonérés d'impôt), à côté des paiements pair-à-pair et enchères en ligne.
  - https://support.google.com/googleplay/android-developer/answer/9858738
- Google Play est donc **nettement plus permissif qu'Apple** sur les dons. ⚠️ La nuance « tax exempt » suppose une structure reconnue ; pour un développeur individuel, **le lien externe reste la voie la plus sûre**. **[À REVÉRIFIER : interprétation de « tax exempt » pour un particulier européen]**
- **Contexte Epic v. Google :** injonction permanente d'octobre 2024, stays et appels épuisés le 29 octobre 2025 ; nouvel accord transactionnel Google/Epic le 4 mars 2026 ; déploiement des liens sortants et facturations alternatives à partir du **30 juin 2026** aux US, UK et UE, puis Australie (sept.), Japon/Corée (déc.), reste du monde en 2027. Frais de service de 20 % sur les transactions conclues dans les 24 h d'un lien sortant — **mais cela concerne la vente de contenu, pas les dons**. Audience décisive à l'été 2026.
  - https://support.google.com/googleplay/android-developer/answer/15582165
  - https://www.coda.co/blog/epic-v-google-policy-update-2026/
  - https://technologylaw.fkks.com/post/102lroc/google-allows-external-payments-following-upheld-injunction

### 4.4 F-Droid — exigences

- **Licence :** l'app **et toutes ses dépendances** doivent être FLOSS (référentiels DFSG / FSF / GNU / OSI). Toute dépendance binaire doit être compilée depuis les sources ou provenir d'un dépôt de confiance (type Debian).
- **Dépendances propriétaires interdites :** « l'implémentation de bibliothèques propriétaires de tracking ou de publicité et d'outils d'analytics tels que **Google Play Services, Firebase et Crashlytics** ». Il faut soit une alternative FLOSS, soit une **variante de build** sans ces dépendances.
- **Builds reproductibles :** compilation depuis des sources publiquement accessibles avec une **toolchain entièrement FLOSS**. Les outils de build propriétaires (JDK d'Oracle) sont interdits. F-Droid vérifie que le binaire distribué correspond aux sources.
- **Anti-Features :** étiquettes d'avertissement (tracking, dépendance à un service non libre, etc.) — elles ne disqualifient pas automatiquement mais nuisent à l'image.
- **Liens de don :** doivent être **vérifiés** via `funding.json`, `FUNDING.yml`, le README ou un message authentifié depuis un compte de code source vérifié, pour empêcher toute altération frauduleuse.
- **Qualité :** app activement maintenue, fonctionnelle, apportant une valeur réelle (pas un simple rebranding).
- https://f-droid.org/en/docs/Inclusion_Policy/

**Impacts directs sur l'architecture Plantaludum :**
- ❌ Pas de Firebase (Analytics, Crashlytics, FCM), pas de Google Play Services → il faut une variante de build ou des alternatives libres (ex. UnifiedPush au lieu de FCM, pas d'analytics ou un backend self-hosted type Matomo/Plausible en opt-in).
- ⚠️ La chaîne **Kotlin Multiplatform + Gradle** est compatible F-Droid, mais **toute dépendance Rust/JNI** (cf. optimiseur FSRS §3.4) complique sérieusement la reproductibilité du build. Argument supplémentaire pour le port Kotlin pur.
- ⚠️ L'authentification OIDC via **AppAuth** est FLOSS (Apache-2.0) → OK. Mais un serveur Keycloak obligatoire est une **dépendance à un service réseau** qui peut valoir une Anti-Feature « NonFreeNet » si le serveur n'est pas libre/self-hostable — Keycloak étant Apache-2.0, c'est défendable. **Prévoir impérativement un mode hors-ligne / sans compte** pour le public F-Droid, qui est très allergique aux comptes obligatoires.
- 💡 Ajouter `funding.json` au dépôt dès le départ.

---

## 5. Projets et financements de l'éducation à la biodiversité en open source

### 5.1 GBIF — au-delà des données

- **CESP (Capacity Enhancement Support Programme)** : jusqu'à **20 000 € par projet**, obligation de collaboration entre pays. Activités soutenues : mentorat entre nœuds, événements de formation régionaux, **développement ou traduction de ressources d'apprentissage**. Appel 2026 : notes de concept avant le **19 janvier 2026** (échéance passée), propositions complètes en mars, décisions fin juin 2026.
  - ⚠️ **Contrainte bloquante :** seules les candidatures soumises par un *Head of Delegation* ou un *node manager* représentant un Participant GBIF sont recevables, avec engagement de cofinancement. **Un développeur solo ne peut pas candidater directement** — il faut passer par **GBIF France** (hébergé par le MNHN / UMS PatriNat) comme porteur.
  - https://www.gbif.org/programme/82219/capacity-enhancement-support-programme
  - https://www.gbif.org/news/6eA91QZWaO8aGl0Si5Rglr/call-for-proposals-for-2026-capacity-enhancement-support-programme
  - https://docs.gbif.org/2026-work-programme/en/

### 5.2 ⚠️ Licences des médias GBIF — point critique pour le PRD

**C'est le risque juridique n°1 du projet.** Contrairement aux données d'occurrence, qui portent toutes une licence Creative Commons explicite (CC0, CC BY ou CC BY-NC), **GBIF ne donne aucune recommandation officielle sur la licence des fichiers médias**. Le champ `license` de l'extension multimédia est **du texte libre rempli par le fournisseur de données**, sans garantie de format lisible par machine.

Conséquences opérationnelles :
- Il faut **filtrer explicitement** sur le champ licence et rejeter tout média dont la licence n'est pas identifiable de façon fiable.
- Les images d'occurrence peuvent être sous des termes **plus restrictifs** que les données d'occurrence associées (CC BY-NC est fréquent).
- L'attribution (photographe, dataset, licence) doit être **affichée dans l'app** pour chaque image.
- Une app financée par dons reste plausiblement « non commerciale », mais **[À REVÉRIFIER avec un juriste]** — et un futur modèle payant casserait cette hypothèse. Prudence : privilégier CC0 / CC BY dès le départ.
- API image : `https://api.gbif.org/v1/image/cache/occurrence/{gbifId}/media/{md5sum(identifier)}`

Sources :
- https://data-blog.gbif.org/post/gbif-multimedia/
- https://techdocs.gbif.org/en/data-publishing/multimedia-publishing
- https://techdocs.gbif.org/en/openapi/images
- https://www.gbif.org/terms
- https://github.com/gbif/occurrence/issues/78

💡 **Outil existant à réutiliser : `plantnet/gbif-dl`** — dataloaders de classification depuis GBIF, écrit par l'équipe Pl@ntNet. La doc précise explicitement qu'« il est de la responsabilité des utilisateurs de gbif-dl de mettre en place les filtres appropriés sur le champ licence et de respecter les conditions d'utilisation ». Bonne base pour un pipeline de constitution de decks. https://github.com/plantnet/gbif-dl

### 5.3 Financements européens

| Source | Montant / cadre | Pertinence | Échéance |
|---|---|---|---|
| **NLnet / NGI Zero** | A financé 1 215 projets sur ~8 500 candidatures ; engagement 21,6 M€ 2026-2027. **A financé Organic Maps.** Subventions typiques 5-50 k€, sans prise de participation | ⭐ **La plus pertinente** pour du FOSS solo | ⚠️ **Appels temporairement suspendus** : le 13ᵉ et dernier appel du NGI Zero Commons Fund a fermé le 1er juin 2026 ; transition vers l'« Open Internet Stack » du paquet Tech Sovereignty de la Commission (annoncé le 3 juin 2026). **Prochaine échéance annoncée : 3 novembre 2026** sur d'autres programmes NLnet |
| **Biodiversa+** | Partenariat européen biodiversité. 6ᵉ appel « Novel ecosystems / BiodivFuture » | Recherche académique — nécessite un consortium | Pré-propositions jusqu'au **10 novembre 2026**, propositions complètes **16 avril 2027** |
| **Programme LIFE** | Nature & biodiversité, gouvernance environnementale, **digitalisation**. Volet petits projets ≤ **60 k€** | Possible via une association porteuse | Échéance repérée : **22 septembre 2026** |
| **Erasmus+** | « Environnement et lutte contre le changement climatique » est une priorité transversale ; la durabilité doit intégrer les curricula | Angle éducatif fort, nécessite un partenaire éducatif | Appels annuels |

- https://nlnet.nl/funding.html
- https://nlnet.nl/commonsfund/
- https://nlnet.nl/news/2026/20260612-NGIZero-stocktaking.html
- https://www.biodiversa.eu/
- https://knowledge4policy.ec.europa.eu/biodiversity/eu-supported-projects-initiatives-biodiversity-education_en
- https://www.terravivagrants.org/life/

⚠️ **[À REVÉRIFIER]** Le calendrier NLnet post-transition est le point le plus incertain de cette section — c'est aussi la source de financement la plus adaptée. À surveiller activement.

### 5.4 Autres acteurs à connaître

- **Naturalis Biodiversity Center** (NL) et **Natuurpunt** (BE) — partenaires d'ObsIdentify, ouverts aux collaborations non lucratives
- **Cornell Lab of Ornithology** — modèle de référence pour l'éducation à la biodiversité (Bird Academy), mais fermé
- **Visipedia** — projet de recherche en vision par ordinateur derrière iNaturalist/Merlin
- **Observation International Foundation** — petite structure non lucrative, mission proche

---

## 6. Synthèse : ce que cette recherche implique pour le PRD

### 6.1 Positionnement

1. **Se déclarer complémentaire, pas concurrent.** « Pl@ntNet vous dit ce que c'est. Plantaludum vous apprend à le savoir. » Cela ouvre la porte aux partenariats institutionnels (Pl@ntNet, GBIF France, MNHN) et évite un combat perdu d'avance sur la qualité de l'identification.
2. **Le créneau est vide et défendable :** entraînement × multi-taxon × libre × F-Droid × gratuit sans pub. Aucun des sept acteurs analysés ne coche plus de deux cases.
3. **La demande est prouvée par le segment oiseaux** (Larkwire, Cornell à 30 $/cours) et par les decks Anki botaniques faits main. Le risque n'est pas « personne n'en veut », c'est « personne ne le trouve ».
4. ⚠️ **Vérifier le nom :** PlantaLearn (plantalearn.fr) est un acteur français existant au positionnement quasi identique et au nom très proche.

### 6.2 Technique

5. **FSRS est un risque faible.** Cibler **FSRS-6**, porter `open-spaced-repetition/FSRS-Kotlin` (MIT) en `commonMain` en remplaçant `java.time` par `kotlinx-datetime`. Quelques heures de travail, aucune recherche nécessaire.
6. **Pas d'optimiseur au v1.** Les paramètres par défaut suffisent. Mais **concevoir le `review_log` dès maintenant** (append-only, exportable, `card_id` + `rating` + `review_datetime` + `delta_t` + `state`) : c'est ce qui rendra possibles l'optimisation personnalisée et la migration vers FSRS-7 plus tard.
7. **Le vrai risque technique est ailleurs : les licences des médias GBIF.** Le champ licence est du texte libre. Un pipeline de filtrage strict + affichage systématique de l'attribution sont des exigences **bloquantes**, pas des nice-to-have.

### 6.3 Distribution et financement

8. **F-Droid impose l'architecture, pas l'inverse.** Zéro Firebase / Play Services (ou variante de build), toolchain 100 % FLOSS, builds reproductibles. Corollaire : **un mode sans compte / hors-ligne est indispensable** — le public F-Droid rejette les comptes obligatoires, et une dépendance Keycloak obligatoire vaudrait une Anti-Feature.
9. **Apple interdit le don in-app pour un développeur individuel ; le lien externe est la voie officiellement prévue** (3.2.2 iv). Google Play est plus souple mais la mention « tax exempt » pousse à la même prudence. ➡️ **Liberapay + GitHub Sponsors en lien externe** pour le v1. À arbitrer plus tard : créer une association loi 1901 pour viser le statut *approved nonprofit* Apple et débloquer les dons in-app via Apple Pay.
10. **Ne pas compter sur les dons pour financer le développement.** Organic Maps, avec 6 M d'utilisateurs, plafonne à ~82 €/semaine et a été réellement financé par NLnet/NGI Zero. ➡️ **Les dons couvrent l'infrastructure ; les subventions financent le temps.** Cibler NLnet en priorité (⚠️ appels suspendus, prochaine échéance annoncée au 3 novembre 2026) et GBIF CESP via GBIF France comme porteur, puisqu'un individu ne peut pas candidater seul.
