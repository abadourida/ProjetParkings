# ParkSmart · Gestion intelligente de parkings

Projet de multi-threading et programmation réseaux en Java. L’option Desktop du sujet est réalisée avec Swing, MVC et Java RMI. Chaque parking a son propre agent. Trois sites sont fournis, avec 76 places simulées au total.

![Tableau de bord ParkSmart avec les données de test](docs/sources/tableau.png)

[Liste des parkings](docs/sources/parkings.png) · [Plan des places](docs/sources/detail.png) · [Réservation d’une place](docs/sources/vue0.png)

## Démarrer sur un seul ordinateur

Installer un **JDK 17 ou supérieur** avec Swing. Vérifier que `java -version` et `javac -version` indiquent une version compatible. Le projet Java ne demande aucune bibliothèque externe. Un bureau graphique est nécessaire pour ouvrir le client. Les sockets locales doivent être autorisées.

Dans le dossier `ProjetParkings`, sous Linux ou macOS, exécuter

```sh
./parking.sh demo
```

Si le fichier a perdu son droit d’exécution lors de la décompression, utiliser `sh parking.sh demo`. Sous Windows, dans PowerShell, utiliser `.\parking.cmd demo`. Remplacer de la même façon `./parking.sh` par `.\parking.cmd` pour les autres commandes.

Le lanceur compile les sources dans `build/`, démarre le serveur, son registre RMI, les agents P01, P02, P03 et le client. La fermeture de cette fenêtre arrête les processus de la démo. Pour simuler une panne automatique, lancer **à la place** `./parking.sh demo pause`. P03 se tait pendant 18 secondes après 20 secondes de fonctionnement.

| Identifiant | Mot de passe de démonstration | Accès |
| --- | --- | --- |
| `admin` | `demo-admin` | Toutes les réservations, libération manuelle et seuil |
| `sara` | `demo-sara` | Ses réservations et les événements publics |
| `amine` | `demo-amine` | Ses réservations et les événements publics |

Ces comptes fictifs figurent dans `config/comptes.properties`. Utiliser uniquement un environnement de TP isolé. Les mots de passe sont en clair et les transports ne sont pas chiffrés. Ne pas exposer l’application sur Internet.

## Utiliser l’interface

1. Se connecter avec `sara`. Dans **Tableau de bord**, cliquer sur une carte ou sur **Inspecter** pour ouvrir le plan. Pour rechercher un site, ouvrir **Parkings**, saisir « Casa » ou « P-01 », choisir **Places libres** puis **Voir détail**. **Retour** conserve la recherche et le filtre.
2. Cliquer sur une place verte puis sur **Réserver** en bas du plan. Le vert indique une place libre, le rouge une place occupée et le bleu une place réservée. Un contour bleu épais marque la sélection. Chaque case précise aussi son état par un texte et une icône.
3. Ouvrir **Réservations** et sélectionner la ligne. **Annuler** rend immédiatement la place libre. Pour suivre un stationnement, choisir **Confirmer l’entrée**, puis **Libérer**. L’administrateur peut aussi libérer un emplacement occupé par la simulation.
4. Consulter **Historique** et utiliser **Tout exporter en CSV**. L’écran affiche les 200 derniers événements visibles par le compte. L’export inclut l’ensemble de son historique. Choisir UTF-8 et le point-virgule dans le tableur.
5. Se reconnecter en tant qu’administrateur. Dans **Administration**, choisir un seuil entre 1 et 100 % puis cliquer sur **Appliquer**. Le tableau de bord signale les sites en alerte, les parkings complets, les agents inactifs et les anomalies récentes.
6. Tester un deuxième utilisateur dans une autre fenêtre avec `./parking.sh client` pendant que la démo fonctionne.

La page **Statistiques** additionne les capacités des sites en ligne, indépendamment du filtre. La disponibilité exclut les occupations et les réservations. Le taux d’occupation mesure uniquement les véhicules présents. Une réservation peut être annulée même pendant l’indisponibilité de l’agent.

Les codes affichés `P-01` et `A-04` désignent le site `P01` et la place 4 du serveur. Les lieux configurés peuvent inclure une adresse sous la forme `Nom du site — adresse`. Si le lieu ne contient que le nom, la carte indique l’heure du dernier relevé.

Pour personnaliser l’apparence du client, les couleurs, les polices et les composants communs se trouvent dans [Style.java](src/parking/client/Style.java). Les trois écrans principaux sont [TableauDeBord.java](src/parking/client/TableauDeBord.java), [ListeParkings.java](src/parking/client/ListeParkings.java) et [PlanParking.java](src/parking/client/PlanParking.java).

## Lancer chaque composant séparément

Fermer d’abord la démo. Ouvrir un terminal par ligne, toujours dans le dossier du projet. Démarrer le serveur en premier et attendre « Serveur prêt ». Le registre est intégré et ne nécessite pas de commande `rmiregistry`.

```sh
./parking.sh serveur
./parking.sh agent P01
./parking.sh agent P02
./parking.sh agent P03 20000 18000
./parking.sh client
```

Les deux nombres facultatifs indiquent le début et la durée de la pause en millisecondes. Utiliser Ctrl+C pour arrêter chaque agent et le serveur. Dans un IDE, définir la racine du projet comme répertoire de travail et `src` comme dossier de sources. Les classes principales sont `parking.Demo`, `parking.serveur.Serveur`, `parking.agent.Agent` et `parking.client.Client`. Pour un agent, indiquer l’identifiant dans les arguments du programme.

## Configuration et reprise

Le fichier `config/parking.properties` est lu au démarrage. Les valeurs par défaut correspondent à un lancement local.

| Propriété | Défaut | Usage |
| --- | --- | --- |
| `hote` | `127.0.0.1` | Adresse du serveur accessible par les agents et le client |
| `port.udp`, `port.tcp` | 5100, 5101 | États et événements des agents |
| `port.registre`, `port.rmi` | 1099, 5102 | Recherche du service puis appels distants |
| `periode.udp`, `periode.simulation` | 1000, 3500 | État et mouvement en millisecondes |
| `periode.interface`, `delai.inactivite` | 1500, 7000 | Actualisation et délai de silence en millisecondes |
| `seuil`, `anomalie` | 80, 30 | Seuil initial en pourcentage et nombre de cycles entre deux anomalies. Zéro désactive les anomalies |
| `parkings` | P01,P02,P03 | Liste des identifiants uniques |

Pour ajouter un site, ajouter `,P04` à `parkings` et une ligne `P04=Centre-ville|16|5` pour 16 places et 5 véhicules au premier lancement. Capacité admise de 1 à 500. La démo démarre tous les sites de la liste.

Sur plusieurs machines d’un réseau de TP isolé, renseigner l’adresse du serveur sur toutes les copies du fichier de configuration. Démarrer les composants séparément. Le fichier des comptes et le dossier de données appartiennent au serveur et doivent rester sur cette machine. Les quatre ports doivent être accessibles depuis les machines concernées.

Le fichier `donnees/journal.tsv` est créé par le serveur. Au redémarrage, il restaure les places, les réservations, les événements et le dernier seuil enregistré. Les agents doivent se signaler de nouveau et les utilisateurs se reconnecter. Avant de changer la capacité ou de supprimer un site déjà enregistré, arrêter le serveur et **déplacer le journal vers une sauvegarde** pour démarrer un nouveau jeu de données. Utiliser un seul serveur par journal.

## Compiler et vérifier

```sh
./parking.sh compiler
./parking.sh test
./parking.sh test-reseau
```

- `test` fonctionne sans écran ni sockets. Il vérifie notamment 32 demandes concurrentes, la cohérence des trames, les rôles, l’inactivité, la relecture du journal, l’export et le rendu Swing.
- `test-reseau` utilise de vraies sockets locales sur UDP 15100 et TCP 15099, 15101, 15102. Il appelle le serveur via le registre RMI. Aucun bureau graphique n’est nécessaire.
- Les tests utilisent des journaux temporaires et les trois comptes de démonstration par défaut. Ils ne modifient pas les données de la démo.

La compilation et les tests hors ligne ont réussi sous OpenJDK 21 avec une cible Java 17. Dans l’environnement de préparation, la création de sockets est interdite et le bureau graphique est inaccessible. Le test réseau, les fenêtres interactives et le lanceur Windows restent à valider sur un poste compatible.

| Symptôme | Vérification |
| --- | --- |
| `Address already in use` | Fermer le serveur déjà lancé ou choisir d’autres ports pour tous les processus concernés. |
| `Operation not permitted` dès l’ouverture UDP | Utiliser une session qui autorise les sockets locales. |
| Serveur inaccessible | Vérifier son lancement, l’adresse annoncée, le registre et le port RMI. |
| Agent hors ligne | Contrôler son identifiant, les pauses et le délai. Après un arrêt, attendre l’expiration de l’ancienne instance. |
| Écran indisponible | Lancer Swing depuis une session graphique avec un JDK incluant le bureau Java. |

## Livrables

- [Rapport technique de 18 pages avec UML](docs/Rapport_technique.pdf)
- [Rapport LaTeX modifiable](docs/Rapport_LaTeX.tex) · [Archive pour Overleaf avec les trois captures](docs/Rapport_LaTeX.zip) · [PDF compilé](docs/Rapport_LaTeX.pdf)
- [Scénarios de test](docs/Scenarios.md)
- [Présentation de 10 diapositives](docs/Presentation.pdf) et [déroulé sur 12 minutes](docs/Soutenance.md)
- Sources Java sous `src/parking`, tests sous `tests/parking` et paramètres sous `config`.

## Modifier le rapport LaTeX

Importer `docs/Rapport_LaTeX.zip` dans Overleaf ou ouvrir `docs/Rapport_LaTeX.tex` en local. Les champs `\Equipe`, `\Encadrant` et `\Etablissement` au début du fichier personnalisent la couverture. Le texte, les tableaux et les schémas sont directement modifiables dans le fichier LaTeX. Conserver les trois captures dans le sous-dossier `sources/`.

Depuis la racine du projet, compiler deux fois avec pdfLaTeX pour résoudre les renvois et la pagination.

```sh
cd docs
pdflatex -halt-on-error Rapport_LaTeX.tex
pdflatex -halt-on-error Rapport_LaTeX.tex
```

Depuis la racine du projet, `./parking.sh test docs/sources` renouvelle les captures. Le script `python3 docs/sources/generer.py` régénère uniquement le rapport original et la présentation avec Pycairo et les polices Lato et DejaVu Sans Mono.
