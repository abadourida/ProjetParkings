# Scénarios de validation

Exécuter les commandes à la racine du projet. Les valeurs correspondent à la configuration fournie. Sur Windows, remplacer `./parking.sh` par `.\parking.cmd`.

## A. Tests automatisés hors ligne

Lancer `./parking.sh test`. Un message `OK` accompagne chaque contrôle validé. Une assertion ou une exception interrompt le test avec un code de sortie non nul.

| Cas | Manipulation réalisée par le test | Résultat attendu |
| --- | --- | --- |
| A1. Identification | Envoyer un état valide puis son doublon et un état d’une autre instance sur le même site. | Seul le premier état est accepté. |
| A2. Format | Modifier le nombre de places disponibles sans mettre à jour le plan. Essayer une ligne TCP incomplète. | Les deux trames sont rejetées. |
| A3. Concurrence | Synchroniser 32 sessions sur une barrière puis demander la place 1 de P01. | Une seule attribution, 31 refus de disponibilité. |
| A4. Message retardé | Rejouer une proposition TCP issue de l’ancien plan puis un relevé UDP antérieur à la réservation. | Réponse SYNC, place toujours réservée. |
| A5. Rôles | Tenter de régler le seuil comme utilisateur, d’annuler au nom d’un tiers et de consulter une session fermée. | Trois refus contrôlés. |
| A6. Cycle de vie | Confirmer l’entrée, essayer d’annuler, libérer puis réserver de nouveau et réutiliser l’ancienne référence. | L’entrée empêche l’annulation et la référence clôturée reste sans effet. |
| A7. Alertes | Sur quatre places, régler le seuil à 25 % et confirmer une entrée. Sur un site d’une place, simuler une entrée, une sortie et une anomalie. | Seuil atteint, saturation, réouverture et anomalie enregistrés. |
| A8. Inactivité | Avancer l’horloge du serveur jusqu’au délai configuré, demander une place puis transmettre un nouveau relevé. | Refus hors ligne, retour en ligne après réception. |
| A9. Reprise | Reconstruire le service depuis le journal temporaire et exporter le CSV. | Places, références et seuil restaurés. Une ligne par événement et un en-tête. |
| A10. Vue | Afficher les écrans Swing hors écran, inspecter une alerte, changer de site, tester les filtres et simuler une panne. | **Retour** conserve les filtres. Un relevé conserve la sélection. Le plan d’un site inactif est masqué. L’historique de 200 lignes défile. |
| A11. Boutons Swing | Cliquer sur la place 3, réserver, annuler, réserver de nouveau, confirmer puis libérer. | Le vrai service applique chaque action et le plan suit la suite L, R, L, R, C, L. |

Ces contrôles utilisent le service local et les codecs de trames. Ils ne nécessitent aucune connexion réseau.

## B. Test automatisé sur sockets locales

Lancer `./parking.sh test-reseau` sur un poste autorisant les communications locales. Le programme crée son propre serveur, deux agents et un journal temporaire. Il n’utilise aucun port de la démonstration.

1. P01 annonce quatre places libres et P02 cinq places occupées. Le client RMI doit voir les deux sites actifs.
2. La simulation envoie des anomalies TCP à chaque cycle. Le test attend une ligne de défaut simulé, ce qui prouve le passage par le traitement TCP.
3. Douze appels RMI concurrents visent la première place de P01. Une seule réservation doit réussir.
4. P02 suspend ses communications pendant 4 s. Avec un délai de 1,5 s, seul P02 doit passer hors ligne.
5. Les envois de P02 reprennent. Le test vérifie le retour du site et la réservation intacte sur P01.

Le programme doit se terminer sans exception après le message « Agent revenu et réservation intacte ». Un échec de création de socket indique que la validation réseau n’a pas pu commencer.

## C. Recette manuelle avec deux fenêtres

| Étape | Action | Observation attendue |
| --- | --- | --- |
| C1 | Démarrer `./parking.sh demo pause`, se connecter avec `admin` et ouvrir **Statistiques**. | Trois sites actifs, 76 places en service. Les numéros de trames UDP progressent dans le terminal. |
| C2 | Attendre la pause et surveiller les totaux. | Vers 27 s, P-03 devient inactif et il reste 44 places en service. Vers 38 à 41 s, les 76 places sont de nouveau suivies. |
| C3 | Dans un autre terminal, lancer `./parking.sh client`. Se connecter avec `sara`, ouvrir **Parkings**, chercher « Casa » et choisir **Places libres**. Ouvrir **Voir détail** pour le même site dans les deux fenêtres. | Les sites correspondants restent visibles. Les deux plans affichent les mêmes places. |
| C4 | Choisir la même place verte dans les deux fenêtres puis essayer de la réserver dans les deux. | Une seule réservation ouverte. Si l’affichage s’est déjà actualisé, le second bouton a disparu. Le test A3 reproduit la collision exacte. |
| C5 | Avec le titulaire, annuler puis réserver de nouveau, confirmer l’entrée et libérer. | Les statuts passent par Annulée, Réservée, En cours, Terminée. L’historique permet de distinguer les deux références. |
| C6 | Dans **Administration**, régler le seuil à 1 % et cliquer sur **Appliquer**. Consulter le tableau de bord puis rétablir 80 %. | Les sites occupés sont signalés. Les modifications apparaissent dans l’historique administrateur. |
| C7 | Exporter le CSV, noter une référence active, fermer les clients et relancer la démo. | La référence existe toujours. Le CSV contient les lignes accessibles au compte exportateur. |
| C8 | En lancement séparé, arrêter le serveur pendant que le client est ouvert puis le relancer. | Données figées signalées, nouvelle connexion requise après redémarrage du serveur. Les agents réémettent leurs états. |

Pour provoquer rapidement une anomalie dans l’interface, régler temporairement `anomalie=2` avant de démarrer les agents. Le bandeau conserve le signal pendant 20 secondes. Rétablir ensuite `anomalie=30`.
