# 4. Membres

[Sommaire](README.md) · Précédent : [Classificateurs](03-classifiers.md) · Suivant : [Relations](05-relations.md)

Les membres d’un classificateur sont ses **attributs**, ses **opérations** (constructeurs compris) avec leurs
**paramètres**, et, pour une énumération, ses **littéraux**.

## Notation

| Membre | Notation UML 1.4 | Exemple |
|--------|------------------|---------|
| Attribut | `visibilité nom : type` | `- nom : String` |
| Attribut constant | suivi de `{const}` | `+ MAX : int {const}` |
| Opération | `visibilité nom(paramètres) : type de retour` | `+ aire(echelle : double) : double` |
| Membre statique (de classe) | <u>souligné</u> | <u>`+ compteur : int`</u> |
| Opération abstraite | *italique* | *`+ dessiner() : void`* |
| Littéral | son nom | `ROUGE` |

**Visibilité** :

| Symbole | Visibilité | Signification |
|---------|------------|---------------|
| `+` | Publique | visible partout |
| `#` | Protégée | visible dans la classe et ses descendantes |
| `-` | Privée | visible dans la classe seulement |
| `~` | Paquetage | visible dans le paquetage |

Seule une classe abstraite peut avoir une opération abstraite ; les opérations d’une interface sont toujours
abstraites. Un constructeur n’est ni statique ni abstrait et n’a pas de type de retour.

## Ajouter un membre

- **Menu contextuel** du classificateur : **Ajouter un attribut**, **Ajouter une opération** ou **Ajouter un
  littéral**. Le nouveau membre est prêt à être saisi.
- **Panneau des propriétés** : les tableaux **Attributs**, **Opérations** et **Littéraux** ont les boutons
  **Ajouter**, **Ajouter un constructeur** (opérations), **Dupliquer**, **Monter**, **Descendre** et **Supprimer**.

## Modifier un membre dans le diagramme

Double-cliquez le membre et tapez tout son texte, comme dans le diagramme, puis Entrée (Échap annule) :

- attribut : `[visibilité] nom [: type]`, par exemple `# solde : double` ;
- opération : `[visibilité] nom[(nom : type, …)] [: type]`, par exemple `+ deposer(montant : double) : void`.

Les parties que vous ne tapez pas gardent leur valeur ; taper les parenthèses remplace les paramètres. Un nom ou un
type ne contient pas d’espace ; les dimensions d’un tableau s’écrivent `[]` ou `[n]`, par exemple `int[]`. Un texte
refusé reste dans le champ, encadré, avec la raison dans son info-bulle.

## Modifier un membre dans le panneau des propriétés

Sélectionnez le classificateur : ses membres sont listés dans des tableaux, modifiés sur place.

- **Attributs** : nom, type, visibilité, **Constant**, **Statique**.
- **Opérations** : nom, type de retour, visibilité, **Abstraite**, **Statique**. Sélectionnez une opération pour
  lister ses paramètres dans le tableau **Paramètres de l’opération sélectionnée** (nom et type), avec le bouton
  d’ajout d’un paramètre.
- **Littéraux** : leurs noms.

Tab passe au nom ou au type suivant. Un nom ou un type refusé est expliqué sous son tableau.

## Menu contextuel d’un membre

Cliquez un membre du diagramme avec le bouton droit :

| Membre | Éléments |
|--------|----------|
| Attribut | **Statique**, **Monter**, **Descendre** |
| Opération | **Statique**, **Abstraite** (pas dans une interface, dont les opérations sont toujours abstraites), **Monter**, **Descendre** |
| Constructeur, littéral | **Monter**, **Descendre** |

**Statique** rend le membre de portée classe (souligné), ou non ; **Abstraite** rend l’opération abstraite (en
italique), ou non ; **Monter** et **Descendre** changent sa place dans son compartiment.

## Opérations héritées

Pour ajouter à une classe les opérations de ses parents, utilisez **Redéfinitions et implémentations…** sur sa
généralisation ou sa réalisation (voir [Relations](05-relations.md#redéfinitions-et-implémentations)).
