# 3. Classificateurs

[Sommaire](README.md) · Précédent : [La fenêtre](02-window.md) · Suivant : [Membres](04-members.md)

Un *classificateur* est une classe, une interface, une énumération ou une classe d’association. Slyum les dessine
comme le demande UML 1.4 (OMG UML 1.4, « Static Structure Diagrams »).

## Classe

**Notation** : un rectangle à trois compartiments : le nom, les attributs, les opérations. Une classe **abstraite** a
son nom en *italique*.

**Créer** : outil **Classe** (C), puis cliquez dans le diagramme. La classe apparaît avec le nom « Classe », prêt à
être saisi : tapez le nom, puis Entrée (Échap garde l’ancien nom). Un nom ne contient pas d’espace : une espace tapée
devient `_`.

**La rendre abstraite** : cochez **Abstraite** dans le panneau des propriétés, ou cochez **Abstraite** dans le
menu contextuel de la classe.

## Interface

**Notation** : une classe avec le stéréotype «interface» au-dessus de son nom. Les opérations d’une interface sont
toujours abstraites.

**Créer** : outil **Interface** (I), puis cliquez dans le diagramme.

## Énumération

**Notation** : une classe avec le stéréotype «enumeration» au-dessus de son nom, et un compartiment listant ses
*littéraux* (ses valeurs), par exemple `LUNDI`, `MARDI`.

**Créer** : outil **Énumération** (E), puis cliquez dans le diagramme. Ajoutez les littéraux par son menu contextuel
(**Ajouter un littéral**) ou par le tableau **Littéraux** du panneau des propriétés.

## Classe d’association

**Notation** : une classe rattachée par une **ligne pointillée** à une association : l’association a les propriétés
d’une classe (attributs, opérations). Exemple : `Inscription` entre `Etudiant` et `Cours`, qui porte la `note`.

**Créer** : outil **Classe d’association** (X), puis glissez d’une classe à l’autre (ou cliquez chacune). Slyum dessine
l’association et la classe sous son milieu, reliées par la ligne pointillée. L’extrémité de la ligne pointillée glisse
le long de l’association : faites-la glisser pour la placer.

Une classe d’association peut être une extrémité d’une autre association, même d’une association qui a sa propre
classe d’association, mais jamais une extrémité de sa propre association, pas même indirectement (par l’association
d’une classe d’association qui lui est rattachée).

## Modifier un classificateur

- **Renommer** : double-cliquez son nom, ou sélectionnez-le et appuyez sur F2 ou Entrée ; ou modifiez **Nom** dans le
  panneau des propriétés.
- **Redimensionner** : glissez son coin inférieur droit. Un classificateur s’élargit de lui-même quand un nom ou un
  membre ne tient plus ; **Ajuster la largeur** (menu contextuel, ou menu Diagramme pour la sélection) lui donne la
  largeur de ses textes.
- **Couleur** : **Couleur…** (menu Édition, menu contextuel ou barre d’outils) choisit sa couleur ; **Couleurs
  récentes** propose à nouveau les dernières couleurs choisies ; **Couleur par défaut** lui rend la couleur des
  réglages.
- **Dupliquer** : Édition › **Dupliquer** (⌘D sur macOS, Ctrl+D ailleurs), la barre d’outils ou le menu contextuel.
  Chaque copie a le nom, les membres, la taille, la couleur et l’affichage de son original, un pas de grille plus bas
  et à droite, et est sélectionnée. Ses relations ne sont pas copiées ; une classe d’association est copiée comme une
  classe.
- **Masquer ou supprimer** : voir [Diagrammes et projets](08-diagrams-and-projects.md).

## Menu contextuel d’un classificateur

Cliquez un classificateur avec le bouton droit (Ctrl+clic avec un seul bouton sur macOS) :

- **Ajouter un attribut**, **Ajouter une opération** (classe, interface) ou **Ajouter un littéral** (énumération) ;
- **Abstraite** (classe, cochée quand elle est abstraite) ;
- **Ajuster la largeur**, **Dupliquer** ;
- **Disposition** : aligner et ordonner (voir [Mise en page](07-layout.md)) ;
- **Nouvelle note** : crée une note déjà liée au classificateur (voir [Notes](06-notes.md)) ;
- **Couleur…**, **Couleurs récentes**, **Couleur par défaut** ;
- **Masquer de ce diagramme**, **Supprimer**.

## Ce qui est affiché

Les propriétés du projet (rien de sélectionné) choisissent comment tous les classificateurs sont dessinés :

| Propriété | Choix |
|-----------|-------|
| Compartiments affichés | Attributs et opérations, Attributs seulement, Opérations seulement, Nom seulement |
| Paramètres affichés | Noms et types, Types seulement, Noms seulement, Aucun |
| Afficher les littéraux des énumérations | oui / non |
| Afficher les types | oui / non |

Ces choix ne changent que le dessin, jamais le modèle. Un nouveau projet commence avec l’affichage choisi dans les
[réglages](11-settings.md#nouveaux-projets).
