# 1. Premiers pas

[Sommaire](README.md) · Suivant : [La fenêtre](02-window.md)

## Installer Slyum

Téléchargez l’installateur de votre système depuis les
[versions de Slyum sur GitHub](https://github.com/HEIG-GAPS/slyum/releases/latest) :

| Système | Installateur |
|---------|--------------|
| macOS (Apple silicon ou Intel) | `.dmg` |
| Windows (x64) | `.msi` |
| Linux (x64 ou ARM) | `.deb` ou `.rpm` |

Les installateurs contiennent Java : rien d’autre n’est nécessaire. Slyum fonctionne sans accès au réseau ; il ne fait
que rechercher les nouvelles versions sur GitHub (voir [Mises à jour](13-updates.md)) et n’envoie jamais rien sur vous
ni sur vos projets.

Slyum parle français, allemand, italien et anglais, selon la langue de votre système.

## Votre premier diagramme

À son ouverture, Slyum affiche un nouveau projet avec un diagramme vide, « Diagramme principal ».

1. Appuyez sur **C** (ou choisissez l’outil **Classe** dans la barre d’outils), puis cliquez dans le diagramme : une
   classe apparaît, son nom prêt à être saisi. Tapez `Personne`, puis Entrée.
2. Cliquez la classe avec le bouton droit et choisissez **Ajouter un attribut**. Tapez `- nom : String`, puis Entrée.
3. Créez de la même façon une seconde classe, `Adresse`.
4. Appuyez sur **A** (outil **Association**), puis glissez de `Personne` à `Adresse` (ou cliquez l’une, puis
   l’autre) : l’association est dessinée.
5. Double-cliquez une multiplicité ou un rôle à une extrémité de l’association pour le saisir, par exemple `0..*`.

Après chaque création, Slyum revient à l’outil **Sélection** (V) ; Échap annule une création en cours.

Chaque modification peut être annulée par Édition › Annuler (⌘Z sur macOS, Ctrl+Z ailleurs).

## Enregistrer et ouvrir

- **Fichier › Enregistrer** (⌘S / Ctrl+S) enregistre le projet. Un projet de Slyum 6 est un seul fichier
  d’extension `.slyum`. **Fichier › Enregistrer sous…** l’enregistre sous un autre nom.
- **Fichier › Ouvrir…** (⌘O / Ctrl+O) ouvre un projet `.slyum`, ou un fichier `.sly` de Slyum 5 (voir
  [Projets de Slyum 5](10-old-projects.md)). Un fichier glissé sur une fenêtre de Slyum s’ouvre aussi.
- Sous Windows et Linux, un double-clic sur un fichier `.slyum` ou `.sly` l’ouvre dans Slyum. Sous macOS, un
  double-clic lance Slyum mais n’ouvre pas encore le fichier : glissez-le sur la fenêtre, ou utilisez
  **Fichier › Ouvrir…**.
- **Fichier › Projets récents** liste les projets ouverts dernièrement ; **Vider la liste** la vide.
- **Fichier › Nouveau projet** (⌘N / Ctrl+N) commence un projet vide ; **Fichier › Nouvelle fenêtre**
  (⇧⌘N / Ctrl+Maj+N) ouvre une autre fenêtre, pour travailler sur deux projets à la fois.
- **Fichier › Afficher dans le Finder** (macOS), **Afficher dans l’Explorateur** (Windows) ou **Afficher dans le
  gestionnaire de fichiers** (Linux) ouvre le dossier du projet ; un projet jamais enregistré n’a pas encore de
  dossier, et Slyum le signale.

Quand vous fermez une fenêtre dont les modifications ne sont pas enregistrées, Slyum demande s’il faut les enregistrer
(**Enregistrer**, **Ne pas enregistrer**, **Annuler**).

Si le fichier du projet ouvert est modifié par un autre programme (une autre instance de Slyum, un dossier
synchronisé, un outil de gestion de versions), Slyum demande, quand sa fenêtre revient au premier plan,
*Rouvrir « nom » ?* : **Rouvrir** montre les modifications. Quand la fenêtre contient des modifications non
enregistrées, Slyum avertit que rouvrir le fichier les perd.

## Obtenir de l’aide

- **Aide › Aide de Slyum** (F1 sur Windows et Linux) ouvre ce manuel dans la langue de l’interface.
- **Aide › Nouveautés** affiche les notes de la version installée sur GitHub.
- **Aide › Signaler un problème…** ouvre les tickets (issues) de Slyum sur GitHub, dans votre navigateur.
