# Soutenance de 12 minutes

Prévoir le [support à projeter](Presentation.pdf), deux terminaux dans le dossier du projet et un bureau graphique. Avant la séance, compiler le projet et exécuter les tests hors ligne et réseau. Utiliser les résultats réellement observés sur le poste de présentation.

| Temps | Diapositive | Déroulé |
| --- | --- | --- |
| 0:00–0:40 | 1. Parc | Présenter les trois sites, les capteurs simulés et le besoin de coordination. |
| 0:40–1:30 | 2. Dernière place | Demander ce qui se passe si deux clients et un capteur choisissent la même place. Distinguer la lecture du plan de la décision du serveur. |
| 1:30–2:45 | 3. Architecture | Suivre les flèches. UDP diffuse les états, TCP fait valider les mouvements et RMI relie le client Swing au service. Montrer les ports dans la configuration. |
| 2:45–3:45 | 4. Threads | Expliquer la file de propositions de l’agent, le pool TCP et le thread graphique. Montrer la méthode synchronized agir. |
| 3:45–5:45 | 5. Parcours utilisateur | Lancer `./parking.sh demo`. Se connecter avec `sara` et `demo-sara`. Dans **Parkings**, chercher P-01 puis ouvrir **Voir détail**. Réserver et annuler. Recommencer, confirmer l’entrée puis libérer. |
| 5:45–7:00 | 6. Concurrence | Dans le deuxième terminal, lancer `./parking.sh test`. Montrer la ligne des 32 tentatives, la barrière et le contrôle de version des capteurs. |
| 7:00–8:00 | 7. Alertes | Se connecter avec `admin` et `demo-admin`. Dans **Administration**, appliquer un seuil de 1 %, montrer l’alerte sur le tableau de bord puis revenir à 80 %. Expliquer le cas des trois places réservées. |
| 8:00–9:30 | 8. Interruption | Fermer la démo et la relancer avec `./parking.sh demo pause`. Pendant le démarrage, expliquer le délai. Dans **Statistiques**, observer P-03 sortir des totaux puis revenir. |
| 9:30–11:00 | 9. Historique | Retrouver les références créées avant le redémarrage et les événements INACTIF et EN_LIGNE. Exporter le journal CSV et montrer le contenu. |
| 11:00–12:00 | 10. Bilan | Résumer les garanties vérifiées, les limites du verrou global et le cadre local des comptes de démonstration. |

## Répartition possible

En trinôme, une personne présente les agents et les sockets, une deuxième le serveur et la concurrence, une troisième le client et la démonstration. En quadrinôme, confier la validation et la reprise après panne à la quatrième personne. Chaque membre doit pouvoir expliquer les trois protocoles et refaire le parcours de réservation.

## Questions à préparer

- **Pourquoi envoyer une version avec le mouvement TCP ?** Une réservation a pu modifier le plan depuis le dernier relevé. Le serveur renvoie le plan courant si la version est dépassée.
- **Pourquoi un site complet peut-il afficher 85 % ?** Le taux mesure les véhicules présents. Une place réservée est indisponible même avant l’entrée.
- **Que devient une réservation pendant la panne ?** Le journal conserve sa référence. On peut annuler une réservation active. Les autres écritures attendent le retour de l’agent.
- **Pourquoi ne pas utiliser uniquement UDP ?** Un nouveau relevé remplace le précédent. Une entrée ou une sortie demande une réponse explicite du serveur pour mettre à jour le plan local.
