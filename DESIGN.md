---
name: ParkSmart
description: Interface de supervision et de réservation du client Java Swing.
colors:
  bleu: "#003aaf"
  bleu-fonce: "#092765"
  bleu-clair: "#dbe0ff"
  vert: "#1c7f3f"
  vert-fonce: "#10572a"
  menthe: "#dbfce6"
  orange: "#c14314"
  ocre: "#8c310c"
  sable: "#ffecd4"
  rouge: "#b92020"
  carmin: "#971111"
  rose: "#ffd9d5"
  fond: "#f3f4f8"
  blanc: "#ffffff"
  encre: "#202128"
  gris: "#464b62"
  ligne: "#d1d4e8"
  piste: "#e7e6f3"
  pale: "#f3f2fe"
typography:
  bilan:
    fontFamily: "Lato Semibold, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "24px"
    fontWeight: 600
  nom-site:
    fontFamily: "Lato Semibold, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "17px"
    fontWeight: 600
  titre:
    fontFamily: "Lato Semibold, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "16px"
    fontWeight: 600
  section:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "13px"
    fontWeight: 700
  navigation:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "12px"
    fontWeight: 700
  saisie:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "12px"
    fontWeight: 400
  libelle:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "11px"
    fontWeight: 700
  legende:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "11px"
    fontWeight: 400
  code:
    fontFamily: "Monospaced"
    fontSize: "11px"
    fontWeight: 400
  colonne:
    fontFamily: "Lato, Segoe UI, Helvetica Neue, SansSerif"
    fontSize: "10px"
    fontWeight: 700
rounded:
  champ: "5px"
  bouton: "6px"
  carte: "9px"
spacing:
  entre-places: "9px"
  entre-cartes: "17px"
  page: "18px"
components:
  bouton-principal:
    backgroundColor: "{colors.bleu}"
    textColor: "{colors.blanc}"
    typography: "{typography.libelle}"
    rounded: "{rounded.bouton}"
    padding: "6px 10px"
  bouton-detail:
    backgroundColor: "{colors.blanc}"
    textColor: "{colors.bleu}"
    typography: "{typography.libelle}"
    rounded: "{rounded.bouton}"
    padding: "5px 9px"
  bouton-inspecter:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.blanc}"
    typography: "{typography.libelle}"
    rounded: "{rounded.bouton}"
    padding: "6px 10px"
  bouton-annuler:
    backgroundColor: "{colors.blanc}"
    textColor: "{colors.carmin}"
    typography: "{typography.libelle}"
    rounded: "{rounded.bouton}"
    padding: "9px 14px"
  champ:
    textColor: "{colors.encre}"
    typography: "{typography.saisie}"
    rounded: "{rounded.champ}"
    padding: "6px 10px"
  onglet-actif:
    backgroundColor: "{colors.bleu-clair}"
    textColor: "{colors.bleu-fonce}"
    typography: "{typography.navigation}"
    rounded: "{rounded.bouton}"
    height: "31px"
  pastille-disponible:
    backgroundColor: "{colors.menthe}"
    textColor: "{colors.vert-fonce}"
    typography: "{typography.libelle}"
    padding: "3px 8px"
  fiche:
    backgroundColor: "{colors.blanc}"
    textColor: "{colors.encre}"
    rounded: "{rounded.carte}"
    height: "195px"
    padding: "17px 18px"
  place-libre:
    backgroundColor: "{colors.menthe}"
    textColor: "{colors.vert-fonce}"
    typography: "{typography.libelle}"
    rounded: "{rounded.bouton}"
    height: "50px"
---

# Design System: ParkSmart

## Overview

**Creative North Star: "Le plan de stationnement"**

Sur le tableau de bord, la pastille donne l’état du parking et la barre indique son taux d’occupation. Sur le plan, chaque place porte un numéro, un pictogramme et un libellé. On peut ainsi repérer une place libre et vérifier son numéro avant de réserver.

Pour modifier les éléments communs, partir de `src/parking/client/Style.java`. Les pictogrammes d’`Icone.java` reprennent la couleur du texte.

**Key Characteristics:**

- Navigation blanche et contenu sur fond gris lavande.
- Chiffres alignés et identifiants à chasse fixe.
- État lisible même sans distinguer les couleurs.

## Colors

Les noms de couleur correspondent aux constantes de `Style`. Par exemple, `bleu-clair` correspond à `BLEU_CLAIR`.

- **Bleu** pour les actions et le focus clavier. Le bleu foncé sur bleu clair marque l’onglet actif et les places réservées.
- **Vert** pour les disponibilités, **orange** pour les alertes et **rouge** pour un parking complet ou une place occupée. Les pastilles associent un texte sombre à un fond menthe, sable ou rose.
- **Encre et gris** pour les titres et les précisions. Le gris sur fond piste identifie un parking inactif.

## Typography

`Style.police` choisit la première famille disponible. Avec Lato, les titres de 16 et 17 et les totaux de 24 utilisent la variante Semibold. Les autres familles passent en gras. Les en-têtes de colonnes en capitales (10) restent distincts des valeurs (11 ou 12). Les codes comme P-01 et A-03 utilisent `Font.MONOSPACED` (11).

## Layout

La fenêtre mesure au minimum 960 × 660. La barre latérale (190 px) et l’en-tête (46 px) restent fixes. Le contenu défile verticalement dans une marge de 18 px.

Le tableau de bord répartit les fiches sur deux colonnes espacées de 17 px. Le plan répartit les places sur six colonnes espacées de 9 px. Les deux grilles ajoutent des rangées selon les données du serveur.

## Elevation & Depth

Les cartes blanches se détachent du fond par un trait de 1 px, sans ombre. Un fond lavande regroupe les trois compteurs d’une fiche et distingue les en-têtes de tableau.

## Shapes

Les cartes ont un rayon de 9 px, les boutons et les places de 6 px, les champs de 5 px. Pour les pastilles, le rayon vaut la moitié de la hauteur.

## Components

- **Navigation.** Le détail conserve l’onglet « Parkings » actif. « Retour » retrouve la vue d’origine et ses filtres.
- **Fiche.** Toute la carte ouvre le parking. La barre de 8 px reprend la couleur du nombre de places disponibles. Son pourcentage mesure la part des places occupées par un véhicule.
- **Alerte.** Le bandeau sable indique le problème. Le bouton orange « Inspecter » ouvre le site concerné.
- **Recherche.** Le champ et le filtre de disponibilité ont chacun un libellé. Le compteur et la liste évoluent dès la saisie. Les noms et adresses peuvent occuper deux lignes.
- **Place.** Au survol, le contour s’épaissit. Le focus dessine deux traits bleus et la sélection en ajoute un troisième. Les actions apparaissent sous le plan. Un second clic sur la place les masque.
- **Boutons.** Au survol, les fonds blancs deviennent lavande et les fonds bleu ou orange foncent. La pression sur un bouton blanc le colore en bleu clair. Le fond gris lavande signale une commande désactivée. « Annuler » a un contour rouge.
- **Focus clavier.** Sur les boutons à texte blanc, Swing dessine un trait blanc de 2 px à 3 px du bord. Les autres boutons et les champs prennent un contour bleu.

## Do's and Don'ts

### Do:

- **Do** Associer le statut de chaque place à son pictogramme et à son libellé.
- **Do** Garder le pourcentage visible au-dessus de la barre d’occupation.

### Don't:

- **Don't** Afficher zéro pour un relevé indisponible. Utiliser un tiret et la mention « Inactif ».
- **Don't** Déduire le nombre de places libres en soustrayant les places occupées du total. Une place réservée peut encore être vide.
