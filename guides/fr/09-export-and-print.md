# 9. Exporter et imprimer

[Sommaire](README.md) · Précédent : [Diagrammes et projets](08-diagrams-and-projects.md) · Suivant :
[Projets de Slyum 5](10-old-projects.md)

## Exporter

**Fichier › Exporter** enregistre le diagramme ouvert :

| Élément | Format | Usage |
|---------|--------|-------|
| En image (PNG)… | PNG, fond transparent | présentations, pages web, documents |
| En image (JPEG)… | JPEG, fond blanc | là où la transparence n’est pas prise en charge |
| En SVG… | image vectorielle | pages web, logiciels de dessin |
| En EPS… | document vectoriel | LaTeX |
| En PDF… | document vectoriel | impression, partage |

Les exports sont dessinés exactement comme à l’écran, sans le fond gris du diagramme.

## Imprimer

- **Fichier › Imprimer…** (⌘P sur macOS, Ctrl+P ailleurs) imprime le diagramme ouvert sur une page, sur papier blanc,
  réduit pour tenir dans la page, et en paysage s’il est plus large que haut.
- **Fichier › Mise en page…** choisit le papier, son orientation et ses marges pour les impressions suivantes.

Sur macOS, « Ouvrir dans Aperçu » du menu PDF de la zone de dialogue d’impression n’est pas pris en charge et envoie la
page à l’imprimante : choisissez plutôt « Enregistrer au format PDF… », ou Fichier › Exporter › En PDF… pour un
document vectoriel.

## Cartouche

Les exports et les diagrammes imprimés ont un cadre et, en bas à droite, un **cartouche** comme sur un dessin
technique : le nom du projet, le nom de la vue (le diagramme), le type du diagramme, sa version, les auteurs et, s’il
y en a une, la description du projet.

Ces textes se modifient dans le panneau des propriétés quand rien n’est sélectionné (voir
[Diagrammes et projets](08-diagrams-and-projects.md#propriétés-du-projet)). Décochez
**Cartouche dans les exports et l’impression** pour l’omettre.
