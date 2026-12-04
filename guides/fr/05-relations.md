# 5. Relations

[Sommaire](README.md) · Précédent : [Membres](04-members.md) · Suivant : [Notes](06-notes.md)

## Dessiner une relation

Choisissez l’outil de la relation, puis **glissez** du premier classificateur au second, ou **cliquez** le premier,
puis le second. L’ordre compte pour les relations orientées : il est donné dans le tableau ci-dessous. Slyum revient
ensuite à l’outil **Sélection** ; Échap annule une relation commencée.

Si la relation enfreint une règle d’UML (une interface qui hérite d’une classe, par exemple), elle n’est pas créée et
Slyum explique pourquoi dans un message, ou seulement dans la barre d’état quand **Expliquer pourquoi une relation ne
peut pas être créée** est désactivé dans les [réglages](11-settings.md).

## Notation et outils

| Relation | Notation UML 1.4 | Outil | Glisser |
|----------|------------------|-------|---------|
| Association | ligne continue ; nom au milieu ; nom de rôle et multiplicité à chaque extrémité ; une flèche montre la navigabilité | Association (A) | d’une classe à l’autre |
| Agrégation | association avec un **losange vide** à l’extrémité de l’agrégat (le tout) | Agrégation (R) | du tout à la partie |
| Composition | association avec un **losange plein** à l’extrémité de l’agrégat (le tout) ; la partie vit et meurt avec lui | Composition (P) | du tout à la partie |
| Association n-aire | un **losange** relié par une ligne à chaque classe (trois ou plus) | Association n-aire (M) | cliquer chaque classe, puis Entrée |
| Généralisation | ligne continue avec un **triangle vide** vers le parent | Généralisation (G) | de l’enfant au parent |
| Réalisation | ligne **pointillée** avec un triangle vide vers l’interface | Généralisation (G) | de la classe à l’interface |
| Dépendance | ligne **pointillée** avec une **flèche ouverte** vers le fournisseur | Dépendance (D) | du client au fournisseur |
| Classe interne | ligne avec une **croix cerclée** (⊕) à l’extrémité de la classe englobante | Classe interne (T) | de la classe interne à la classe englobante |

Une réalisation est une généralisation d’une classe vers une interface : Slyum la dessine pointillée de lui-même. Une
généralisation entre deux interfaces reste continue, comme le demande UML 1.4. Une interface ne peut pas hériter
d’une classe, une énumération ne participe à aucune généralisation, et un classificateur ne peut pas hériter de
lui-même, directement ou par d’autres généralisations.

Les pointillés diffèrent : longs pour les dépendances et les réalisations, moyens pour la ligne d’une classe
d’association, courts pour les lignes des notes.

## Associations : rôles, multiplicités, navigabilité

**Multiplicité** : combien d’objets participent à cette extrémité : `inférieure..supérieure`, `*` pour aucune limite
supérieure.

| Multiplicité | Signification |
|--------------|---------------|
| `1` | exactement un |
| `0..1` | aucun ou un |
| `0..*` ou `*` | un nombre quelconque |
| `1..*` | au moins un |
| `2..5` | de deux à cinq |

La borne inférieure ne peut pas dépasser la borne supérieure.

**Modifier** : double-cliquez le nom de l’association, un rôle ou une multiplicité dans le diagramme pour le saisir ;
ou sélectionnez l’association et modifiez, dans le panneau des propriétés :

- **Nom** ;
- **Genre** : Association, Agrégation ou Composition : une association devient une agrégation ou une composition sans
  être redessinée ;
- **Navigabilité** : Dans les deux sens, De l’extrémité 1 à la 2, De l’extrémité 2 à la 1 ;
- pour chaque extrémité (« Extrémité 1 : *classe* ») : **Rôle** et **Multiplicité**.

## Association n-aire

Avec l’outil **Association n-aire** (M), cliquez chaque classe à associer, au moins trois : un second clic sur une
classe l’écarte. Appuyez sur **Entrée** pour créer l’association, sur Échap pour annuler. La barre d’état explique
chaque étape.

## Dépendance

Une dépendance a un **Libellé**, modifié par un double-clic ou dans le panneau des propriétés, par exemple un
stéréotype comme `«use»`.

## Menu contextuel d’une relation

Cliquez une relation avec le bouton droit :

- **Ajouter une cassure**, **Supprimer la cassure** : voir [Mise en page](07-layout.md#cassures) ;
- **Tracé automatique** (généralisation) : la redessine à angles droits ;
- **Inverser le sens** (relation entre deux classificateurs, pas une association n-aire) : voir ci-dessous ;
- **Redéfinitions et implémentations…** (généralisation, réalisation) : voir ci-dessous ;
- **Nouvelle note** : crée une note déjà liée à la relation ;
- **Couleur…**, **Couleurs récentes**, **Couleur par défaut** ;
- **Masquer de ce diagramme**, **Supprimer**.

## Inverser le sens

**Inverser le sens** (menu contextuel de la relation, ou menu Diagramme) échange les classificateurs de ses deux
extrémités, par exemple pour retourner une généralisation dessinée à l’envers. Les noms de rôle, les multiplicités, le
losange d’une agrégation ou d’une composition et la navigabilité restent à leur extrémité. Une généralisation dont
l’inversion ferait hériter une interface d’une classe est refusée.

## Redéfinitions et implémentations

Sur une généralisation ou une réalisation, **Redéfinitions et implémentations…** (menu contextuel, ou menu Diagramme)
ouvre une fenêtre qui liste, avec une case à cocher chacune, les opérations que l’enfant hérite de son parent et de
tous les ancêtres du parent ; les constructeurs et les opérations statiques ne sont pas listés. Chaque ligne se lit
`opération — Propriétaire` ; une opération abstraite ajoute *abstraite : à implémenter*. Les opérations que l’enfant
a déjà sont cochées.

**Appliquer** ajoute à l’enfant les opérations cochées (concrètes dans une classe concrète, abstraites dans une classe
abstraite ou une interface) et lui retire les opérations décochées. La modification peut être annulée. Quand le
parent et ses ancêtres n’ont aucune telle opération, Slyum affiche *Rien à redéfinir*.

## Sauts aux croisements

Là où deux lignes du même style se croisent, la ligne dessinée plus tard saute par-dessus l’autre par un petit
demi-cercle, à l’écran et dans les exports. Une généralisation ne saute pas par-dessus une autre généralisation. Les
sauts et leur taille se choisissent dans les [réglages](11-settings.md).
