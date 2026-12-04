# 10. Projets de Slyum 5

[Sommaire](README.md) · Précédent : [Exporter et imprimer](09-export-and-print.md) · Suivant : [Réglages](11-settings.md)

Slyum 6 ouvre chaque fichier `.sly` enregistré par Slyum 1.x à 5.x et le convertit dans son nouveau format, `.slyum`.

> **Attention** : un projet converti ne peut **plus être ouvert par Slyum 5**. Gardez la copie du fichier original si
> vous, ou vos étudiants, avez encore besoin de Slyum 5.

## Ouvrir un fichier de Slyum 5

1. **Fichier › Ouvrir…** et choisissez le fichier `.sly`.
2. Slyum demande : *Convertir « nom » au nouveau format ?* et vous rappelle qu’une fois converti et enregistré, le
   projet ne peut plus être ouvert par Slyum 5. Choisissez **Convertir**, ou **Annuler**.
3. Avant d’écrire quoi que ce soit, Slyum fait une **copie du fichier original** à côté de lui, nommée
   `<nom> (Slyum 5).sly`. Quand son dossier n’est pas accessible en écriture, la copie va dans les sauvegardes du
   dossier de données de Slyum.
4. Le projet s’ouvre, comme un projet contenant un diagramme de classes UML 1.4. La barre d’état nomme la copie.
5. **Enregistrez** le projet pour le garder au nouveau format, comme fichier `.slyum`.

Le fichier `.sly` original n’est **jamais modifié ni supprimé**. Tant que le projet n’est pas enregistré, le fermer
vous rappelle qu’il n’est pas encore enregistré au nouveau format.

## Corrections

Les anciens fichiers peuvent contenir ce que Slyum 6 refuse. Slyum corrige alors le projet et liste les corrections
dans la fenêtre *Certains éléments ont été corrigés* :

- **Nom corrigé**, **Type corrigé** : un nom ou un type qui enfreignait une règle (une espace, par exemple) est
  corrigé ;
- **Élément ignoré** : un élément qui désigne un élément absent, ou qui enfreint une règle d’UML, est écarté ;
- un projet sans vue reçoit un diagramme montrant tous les classificateurs.

## Convertir tout un dossier

**Fichier › Convertir d’anciens projets…** convertit d’un coup tous les fichiers `.sly` d’un dossier :

1. Choisissez le dossier.
2. Slyum vous rappelle que les projets convertis ne peuvent plus être ouverts par Slyum 5. Choisissez
   **Convertir le dossier**.
3. Chaque fichier `.sly` est converti au nouveau format à côté de lui, après une copie de l’original.
4. À la fin, Slyum indique combien de fichiers ont été convertis, étaient déjà convertis ou ont échoué.
