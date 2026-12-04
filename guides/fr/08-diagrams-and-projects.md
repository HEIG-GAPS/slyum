# 8. Diagrammes et projets

[Sommaire](README.md) · Précédent : [Mise en page](07-layout.md) · Suivant : [Exporter et imprimer](09-export-and-print.md)

## Modèle et diagrammes

Un **projet** contient un **modèle** (les classificateurs et les relations) et plusieurs **diagrammes** de ce modèle.
Un diagramme est une vue : il montre certains éléments du modèle, avec sa propre mise en page. Une même classe peut
apparaître dans plusieurs diagrammes ; une modification de son nom ou de ses membres se voit dans tous.

Chaque diagramme a une notation et un type, affichés comme une étiquette à côté de son nom dans l’arbre du projet :
`[UML 1.4 · classes]`. Le diagramme de classes d’UML 1.4 est pour l’instant le seul type.

## Gérer les diagrammes

- **Diagramme › Nouveau diagramme** : ajoute un diagramme vide et l’ouvre dans un nouvel onglet.
- **Diagramme › Renommer le diagramme…** : renomme le diagramme ouvert ; aussi par F2 ou le menu contextuel dans
  l’arbre du projet, ou par le menu contextuel de son onglet.
- **Diagramme › Supprimer le diagramme…** : supprime le diagramme ouvert après confirmation. Ses éléments restent dans
  le projet et dans les autres diagrammes.
- Ouvrez un diagramme par un double-clic dans l’arbre du projet (ou Entrée).

## Ajouter un élément existant à un diagramme

Dans l’arbre du projet, cliquez un classificateur ou une relation avec le bouton droit et choisissez **Ajouter au
diagramme courant**, ou glissez-le dans le diagramme. Un classificateur vient avec ses relations vers les
classificateurs déjà affichés, et garde la taille et la couleur qu’il a dans un autre diagramme.

## Masquer ou supprimer

- **Masquer de ce diagramme** (menu Édition ou menu contextuel) retire la sélection du diagramme ouvert seulement :
  elle reste dans le modèle et dans les autres diagrammes, et peut revenir depuis l’arbre du projet.
- **Supprimer** (⌫ sur macOS, Suppr ailleurs) retire la sélection du projet. Quand d’autres diagrammes l’affichent,
  Slyum demande d’abord : **Supprimer du projet** ou **Annuler**.

## Propriétés du projet

Ne sélectionnez rien pour modifier, dans le panneau des propriétés :

- le **Nom**, la **Description** et les **Auteurs** du projet ;
- **Cartouche dans les exports et l’impression** (coché par défaut) ;
- l’affichage des classificateurs (voir [Classificateurs](03-classifiers.md#ce-qui-est-affiché)) ;
- la **Version** du diagramme ouvert.

Le nom, la description, les auteurs et la version apparaissent dans le cartouche des exports et des diagrammes
imprimés (voir [Exporter et imprimer](09-export-and-print.md)).

## Rechercher

Le champ de recherche de la barre d’outils (**Édition › Rechercher…**, ⌘F / Ctrl+F) cherche dans les textes du
diagramme ouvert au fil de la frappe, sans tenir compte de la casse ni des accents : noms, stéréotypes, attributs,
opérations, littéraux, rôles, multiplicités, libellés et notes. L’élément trouvé est sélectionné et le diagramme est
centré sur lui ; la barre d’état affiche « Résultat 2 sur 5 ».

| Commande | macOS | Windows, Linux |
|----------|-------|----------------|
| Résultat suivant | Entrée ou ⌘G | Entrée, F3 ou Ctrl+G |
| Résultat précédent | ⇧Entrée ou ⇧⌘G | Maj+Entrée, Maj+F3 ou Ctrl+Maj+G |

## Annuler et rétablir

Chaque modification peut être annulée : Édition › **Annuler** (⌘Z / Ctrl+Z) et Édition › **Rétablir**
(⇧⌘Z / Ctrl+Maj+Z, aussi Ctrl+Y sur Windows). Le menu nomme la modification annulée, par exemple « Annuler
Déplacement ».

## Le fichier du projet

Un projet de Slyum 6 est un seul fichier `.slyum`. Ses éléments sont toujours enregistrés dans le même ordre, ce qui
le rend pratique sous gestion de versions (Git, par exemple). Un projet enregistré par une version plus récente de
Slyum est refusé, avec un message demandant de mettre Slyum à jour.
