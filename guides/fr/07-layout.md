# 7. Mise en page

[Sommaire](README.md) · Précédent : [Notes](06-notes.md) · Suivant : [Diagrammes et projets](08-diagrams-and-projects.md)

La mise en page (positions, tailles, couleurs, tracés des lignes) appartient à chaque diagramme : une même classe peut
être placée différemment dans deux diagrammes.

## Sélectionner

Avec l’outil **Sélection** (V) :

- **cliquez** un élément pour le sélectionner ; **Maj+clic** ou **⌘+clic** (Ctrl+clic ailleurs) l’ajoute à la
  sélection ou l’en retire ;
- **glissez** sur une zone vide pour sélectionner tous les éléments du rectangle ;
- Édition › **Tout sélectionner** (⌘A / Ctrl+A) et Édition › **Ne rien sélectionner** (⇧⌘A / Ctrl+Maj+A) ;
- Échap vide la sélection.

La barre d’état indique combien d’éléments sont sélectionnés.

## Déplacer et redimensionner

- **Glissez** la sélection pour la déplacer ; les éléments s’alignent sur la grille.
- Les **flèches** déplacent la sélection d’un pas de la grille ; **Maj+flèche**, d’un grand pas.
- **Glissez le coin inférieur droit** d’un classificateur ou d’une note pour le redimensionner.

Déplacer un classificateur garde les cassures de ses liens.

## Aligner

**Diagramme › Disposition** (ou **Disposition** dans le menu contextuel d’un classificateur) aligne les
classificateurs et les notes sélectionnés, deux au moins, comme dans Slyum 5 :

- **Aligner en haut** : sur le bord supérieur du plus haut ;
- **Aligner en bas** : sur le bord inférieur du plus bas ;
- **Aligner à gauche** : sur le bord gauche du plus à gauche ;
- **Aligner à droite** : sur le bord droit du plus à droite.

Les éléments sont aussi répartis régulièrement le long de l’autre axe.

## Ordonner

Quand des classificateurs se chevauchent, **Disposition** change aussi celui qui est dessiné au-dessus des autres :

- **Mettre au premier plan** : au-dessus de tous les classificateurs ;
- **Avancer** : d’un niveau vers le haut ;
- **Reculer** : d’un niveau vers le bas ;
- **Mettre à l’arrière-plan** : sous tous les classificateurs.

L’ordre ne s’applique qu’aux classificateurs : les notes sont toujours dessinées au-dessus d’eux.

## Grille

Les éléments s’alignent sur une grille de points.

- Affichage › **Grille** affiche ou masque les points, dans tous les diagrammes.
- Diagramme › **Espacement de la grille** choisit l’espacement de la grille du diagramme ouvert, de 10 à 50 px, ou
  **Sans grille**.

La couleur et l’opacité des points, ainsi que le fond du diagramme, se choisissent dans les [réglages](11-settings.md).

## Zoom

| Commande | macOS | Windows, Linux |
|----------|-------|----------------|
| Affichage › Zoom avant | ⌘+ | Ctrl++ |
| Affichage › Zoom arrière | ⌘− | Ctrl+− |
| Affichage › Taille réelle (100 %) | ⌘0 | Ctrl+0 |
| Affichage › Ajuster le diagramme | ⇧⌘0 | Ctrl+Maj+0 |
| Affichage › Zoomer sur la sélection | | |
| Zoom à la molette | ⌘ + molette | Ctrl + molette |
| Zoom au pavé tactile | pincement | pincement |

**Ajuster le diagramme** montre tout le dessin, au plus à 100 % ; **Zoomer sur la sélection** montre les éléments
sélectionnés. La barre d’état affiche le zoom.

## Cassures

Les lignes des relations, la ligne pointillée d’une classe d’association et les lignes des notes peuvent être
cassées :

- sélectionnez la ligne, puis **glissez** l’un de ses points : une cassure y est ajoutée ;
- **glissez la poignée** d’une cassure pour la déplacer ;
- cliquez la ligne avec le bouton droit : **Ajouter une cassure**, **Supprimer la cassure** (la cassure la plus proche
  du clic).

Une cassure presque alignée avec ses voisines est redressée, et une cassure inutile est supprimée.

L’extrémité de la ligne pointillée d’une classe d’association glisse le long de son association : faites-la glisser
pour la déplacer.

## Tracé automatique

Une nouvelle généralisation est dessinée à angles droits (cela peut être désactivé dans les
[réglages](11-settings.md)). Son menu contextuel **Tracé automatique** la retrace, par exemple après le déplacement
de ses classes.
