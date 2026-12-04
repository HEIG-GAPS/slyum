# 2. La fenêtre

[Sommaire](README.md) · Précédent : [Premiers pas](01-getting-started.md) · Suivant : [Classificateurs](03-classifiers.md)

La fenêtre de Slyum a cinq parties.

| Partie | Emplacement | Rôle |
|--------|-------------|------|
| Barre des menus | en haut de la fenêtre (en haut de l’écran sur macOS) | toutes les commandes |
| Barre d’outils | sous les menus | les outils de création, annuler, rétablir, supprimer, couleurs, dupliquer, recherche |
| Arbre du projet | à gauche | les diagrammes, classificateurs et relations du projet |
| Diagramme | au centre, un onglet par diagramme ouvert | le dessin, modifié à la souris et au clavier |
| Panneau des propriétés | à droite, sur toute la hauteur | les propriétés de la sélection, ou du projet quand rien n’est sélectionné |

Une barre d’état, en bas, indique le nombre d’éléments sélectionnés et le zoom, et explique l’action en cours.

## Menus

| Menu | Contenu |
|------|---------|
| **Fichier** | Nouveau projet, Nouvelle fenêtre, Ouvrir…, Projets récents, Enregistrer, Enregistrer sous…, Afficher dans le Finder (macOS) / Afficher dans l’Explorateur (Windows) / Afficher dans le gestionnaire de fichiers (Linux), Exporter, Mise en page…, Imprimer…, Convertir d’anciens projets…, Fermer la fenêtre ; Quitter. Sur macOS, **Réglages…** s’y trouve aussi. |
| **Édition** | Annuler, Rétablir, Tout sélectionner, Ne rien sélectionner, Couleur…, Couleurs récentes, Dupliquer, Masquer de ce diagramme, Supprimer, Rechercher…, Résultat suivant, Résultat précédent. Sur Linux, **Préférences…** s’y trouve aussi. |
| **Affichage** | Zoom avant, Zoom arrière, Taille réelle, Ajuster le diagramme, Zoomer sur la sélection, Arbre du projet, Propriétés, Diagramme seul, Grille, Plein écran. |
| **Diagramme** | Nouveau diagramme, Renommer le diagramme…, Supprimer le diagramme…, Espacement de la grille, Ajuster la largeur, Disposition, Inverser le sens, Redéfinitions et implémentations…, puis chaque outil de création. |
| **Outils** | Windows seulement : **Options…**. |
| **Aide** | Aide de Slyum, Nouveautés, Rechercher des mises à jour…, Page du projet, Signaler un problème…, À propos de Slyum. |

Les réglages se trouvent donc dans **Fichier › Réglages…** sur macOS, **Outils › Options…** sur Windows et
**Édition › Préférences…** sur Linux (voir [Réglages](11-settings.md)).

## Outils

Un outil se choisit dans la barre d’outils, dans le menu Diagramme, ou en appuyant sur sa lettre quand le diagramme a
le focus.

| Outil | Lettre | Utilisation |
|-------|--------|-------------|
| Sélection | V | sélectionner, déplacer, redimensionner, modifier |
| Classe | C | cliquer à l’emplacement de la classe |
| Interface | I | cliquer à l’emplacement de l’interface |
| Énumération | E | cliquer à l’emplacement de l’énumération |
| Classe d’association | X | glisser d’une classe à l’autre |
| Généralisation | G | glisser de l’enfant au parent |
| Classe interne | T | glisser de la classe interne à la classe englobante |
| Association | A | glisser d’une classe à l’autre |
| Agrégation | R | glisser de l’agrégat (le tout) à la partie |
| Composition | P | glisser de l’agrégat (le tout) à la partie |
| Association n-aire | M | cliquer chaque classe (au moins trois), puis Entrée |
| Dépendance | D | glisser du client au fournisseur |
| Note | N | cliquer à l’emplacement de la note |
| Lier une note | L | glisser de la note à un élément |

Un lien peut aussi se dessiner par deux clics au lieu d’un glisser : l’un sur son premier élément, l’autre sur le
second.

## Arbre du projet

L’arbre liste, sous le projet :

- **Diagrammes** : chacun avec une étiquette donnant sa notation et son type, par exemple `[UML 1.4 · classes]`.
  Double-cliquez un diagramme, ou sélectionnez-le et appuyez sur Entrée, pour l’ouvrir ; F2 ou son menu contextuel le
  renomme.
- **Classificateurs** et **Relations** : chaque élément du modèle, qu’il soit affiché dans un diagramme ou non. En
  sélectionner un le sélectionne dans le diagramme. Son menu contextuel **Ajouter au diagramme courant** l’affiche dans
  le diagramme ouvert ; vous pouvez aussi le glisser dans le diagramme.

## Panneau des propriétés

Le panneau modifie la sélection :

- **Rien de sélectionné** : les propriétés du projet (Nom, Description, Auteurs, Cartouche dans les exports et
  l’impression, l’affichage des classificateurs) et du diagramme ouvert (Version).
- **Un classificateur** : son Nom ; pour une classe ou une interface, sa Visibilité ; pour une classe, Abstraite ;
  puis les tableaux de ses membres (voir [Membres](04-members.md)).
- **Une association binaire** : son Nom, son Genre, sa Navigabilité, et pour chaque extrémité son Rôle et sa
  Multiplicité (voir [Relations](05-relations.md)). **Une dépendance** : son Libellé.
- **Plusieurs éléments** : « *n* éléments sélectionnés », au-dessus des propriétés du projet.

## Panneaux

Affichage › **Arbre du projet** (⌃⌘S sur macOS, Alt+1 ailleurs) et Affichage › **Propriétés** (⌥⌘I, Alt+2)
affichent ou masquent chaque panneau ; Affichage › **Diagramme seul** (⌥⌘0, Alt+0) masque les deux pour laisser toute
la fenêtre au diagramme. Glissez le bord d’un panneau pour changer sa largeur. Slyum retient les largeurs et les
panneaux affichés.

Affichage › **Plein écran** (⌃⌘F, F11) remplit l’écran.
