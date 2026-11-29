# Parcours utilisateurs — brouillon à valider

Boucle produit validée : **rencontrer → identifier → collectionner → mémoriser → partager → rencontrer**

---

## UJ-1 — Camille, 34 ans, graphiste, marche le dimanche
*Persona : le curieux du dimanche. Aucune formation botanique. Ne sait pas ce qu'est une Apiacée et s'en fiche.*

**Déclencheur.** Camille a installé l'app après être restée bête devant une fleur jaune au bord d'un chemin de halage, sans personne à qui demander.

- **Rencontrer** — Dimanche 10h, même chemin. Elle ouvre l'app. L'écran d'accueil lui montre *« Autour de toi »* : les espèces fréquemment observées dans un rayon de quelques kilomètres, en photos. Elle reconnaît la jaune avant même de la photographier — premier petit shot de compétence.
- **Identifier** — Elle la photographie quand même. L'app interroge PlantNet, renvoie 3 candidats avec un indice de confiance. Elle choisit la Tanaisie commune.
- **Collectionner** — *« Nouvelle espèce ! »* La tanaisie entre dans son herbier. Compteur : 1. Fiche d'espèce avec le nom vernaculaire en gros, le nom scientifique en petit, quelques photos.
- **Mémoriser** — L'app lui propose un mini-quiz. Elle n'a qu'une espèce. **⚠️ Le parcours casse ici au jour 1.**
- **Partager** — Elle poste sa trouvaille, ou pas. À ce stade elle ne connaît personne sur la plateforme.
- **Revenir** — Le lendemain : *« 3 espèces à revoir »*. Le week-end suivant : *« 5 nouvelles espèces sont visibles près de chez toi en ce moment »*.

**Ce qui la fait revenir :** le compteur qui monte, et la notification de révision qui ne demande que 2 minutes.

**Frictions / décisions ouvertes**
- **Démarrage à froid.** Avec 1 espèce, pas de quiz possible. Amorcer avec des espèces locales qu'elle n'a pas encore rencontrées ? Attendre 5 espèces ? À trancher.
- La permission de géolocalisation est demandée **avant** qu'elle ait compris ce que l'app lui apporte.
- Si PlantNet se trompe, une fausse espèce entre dans son herbier — et FSRS lui fera mémoriser une erreur.

---

## UJ-2 — Yanis, 19 ans, BTS GPN, examen dans 6 semaines
*Persona : l'étudiant avec une liste imposée. 80 espèces à connaître, données par son prof.*

**Inversion de la boucle : Yanis entre par « mémoriser », pas par « rencontrer ».** Il ne découvre pas, il bachote.

- **Collectionner d'abord** — Il a une liste papier. Il veut la retrouver dans l'app : chercher chaque espèce par son nom, cocher, obtenir un jeu de révision. **⚠️ L'API ne sait pas chercher un taxon par son nom** — ce parcours est bloqué en l'état.
- **Mémoriser** — C'est son usage principal. 15 minutes par jour dans le bus. **Hors ligne obligatoire** : pas de réseau dans les transports.
- **Rencontrer** — Sortie terrain avec sa promo. Il vérifie sur le vivant ce qu'il a révisé sur écran. Le quiz géolocalisé devient un outil de révision de terrain.
- **Partager** — Peu, mais un partage précis : il envoie son jeu de révision à toute sa promo.
- **Revenir** — L'échéance de l'examen. **⚠️ Après l'examen, il décroche.**

**Ce qui le fait revenir :** l'échéance, et la courbe de progression qui lui dit s'il sera prêt à temps.

**Frictions / décisions ouvertes**
- Sans recherche de taxon par nom ni import de liste, il ne peut littéralement pas démarrer.
- À l'examen on lui montre un échantillon sec ou une planche, pas une photo iNaturalist prise au soleil. Un QCM photo ne prépare qu'une partie de l'épreuve.
- Rétention post-examen : est-ce un persona qu'on assume comme jetable, ou qu'on essaie de convertir en Martine ?

---

## UJ-3 — Martine, 58 ans, naturaliste amateur, 6 ans de terrain
*Persona : le passionné qui monte en compétence sur un groupe. Objectif : maîtriser les Apiacées.*

- **Collectionner** — Elle ne part pas d'une rencontre ni d'une liste de prof, mais d'un **groupe taxonomique** : « Apiacées de France métropolitaine ». Elle veut un jeu de révision construit sur un critère botanique.
- **Mémoriser** — Un QCM photo ne lui suffit pas. Les Apiacées se déterminent à l'ombelle, aux bractées, aux fruits. **C'est son parcours qui justifie la classification par organe** : elle veut réviser sur des gros plans d'organes, pas sur des plantes entières.
- **Rencontrer** — Sur le terrain, elle vérifie les critères qu'elle a appris. Elle photographie les cas douteux.
- **Partager** — Elle a un statut à défendre. Une espèce rare postée, c'est une reconnaissance par ses pairs. **Le réseau social marche pour elle**, beaucoup plus que pour Camille.
- **Contribuer** — Elle voit une photo mal identifiée ou inutilisable et veut le signaler. Elle votera volontiers sur des paires de photos.

**Ce qui la fait revenir :** la progression mesurable sur un groupe difficile, et sa place dans la communauté.

**Frictions / décisions ouvertes**
- **Elle est le juge de crédibilité de la plateforme.** Si l'app lui sert des photos fausses ou des planches d'herbier illisibles, elle part — et elle le dit autour d'elle.
- Sans classification par organe, son parcours est très affaibli. Est-ce que ça remonte la feature dans le MVP ?

---

## UJ-4 — Tom, contributeur
*Rôle distinct : Tom n'apprend pas, il améliore le commun.*

Sessions de vote par paires (« laquelle de ces deux photos est la meilleure ? »), classification par organe, recadrage. Motivation : la qualité du corpus, pas sa propre progression.

**À noter : ce n'est pas un parcours d'apprentissage.** Il a sa propre boucle, sa propre motivation, et il alimente le pipeline de données plutôt que l'expérience de l'utilisateur final. Candidat naturel au post-MVP — sauf si la qualité des photos GBIF s'avère bloquante dès le départ, auquel cas il devient une dépendance de UJ-3.

---

## Où vivent les autres idées

| Idée | Parcours porteur | Note |
|---|---|---|
| Import de trace GPX | Camille et Martine, avant une grande rando | Extension de « rencontrer », pas un parcours autonome |
| Notifications de balade | Camille surtout | Dépend de la géoloc en arrière-plan |
| Quiz géolocalisé | Camille (découverte) et Yanis (révision terrain) | Deux usages différents de la même brique |
| Réseau social | Martine >> Camille >> Yanis | Valeur très inégale selon le persona |
| Classification par organe | Martine (usage), Tom (production) | Feature à deux faces |
| Curation par vote | Tom (production), tous (bénéfice) | Invisible pour l'apprenant |
