# 8. Diagrammi e progetti

[Indice](README.md) · Precedente: [Disposizione](07-layout.md) · Successivo:
[Esportazione e stampa](09-export-and-print.md)

## Modello e diagrammi

Un **progetto** contiene un **modello** (i classificatori e le relazioni) e più **diagrammi** di esso. Un diagramma è
una vista: mostra alcuni elementi del modello, con la propria disposizione. La stessa classe può comparire in più
diagrammi; una modifica del suo nome o dei suoi membri si vede in tutti.

Ogni diagramma ha una notazione e un tipo, mostrati come etichetta accanto al suo nome nell’albero del progetto:
`[UML 1.4 · classi]`. Il diagramma delle classi di UML 1.4 è per ora l’unico tipo.

## Gestire i diagrammi

- **Diagramma › Nuovo diagramma**: aggiunge un diagramma vuoto e lo apre in una nuova scheda.
- **Diagramma › Rinomina il diagramma…**: rinomina il diagramma aperto; anche F2 o il menu contestuale nell’albero del
  progetto, o il menu contestuale della sua scheda.
- **Diagramma › Elimina il diagramma…**: elimina il diagramma aperto dopo una conferma. I suoi elementi restano nel
  progetto e negli altri diagrammi.
- Aprite un diagramma con un doppio clic nell’albero del progetto (o Invio).

## Aggiungere un elemento esistente a un diagramma

Nell’albero del progetto, fate clic destro su un classificatore o una relazione e scegliete
**Aggiungi al diagramma corrente**, oppure trascinatelo nel diagramma. Un classificatore arriva con le sue relazioni
verso i classificatori già mostrati, e mantiene la dimensione e il colore che ha in un altro diagramma.

## Nascondere o eliminare

- **Nascondi da questo diagramma** (menu Modifica o menu contestuale) rimuove la selezione solo dal diagramma aperto:
  resta nel modello e negli altri diagrammi, e può tornare dall’albero del progetto.
- **Elimina** (⌫ su macOS, Canc altrove) rimuove la selezione dal progetto. Quando altri diagrammi la mostrano, Slyum
  chiede prima: **Elimina dal progetto** o **Annulla**.

## Proprietà del progetto

Non selezionate nulla per modificare, nel pannello delle proprietà:

- **Nome**, **Descrizione** e **Autori** del progetto;
- **Cartiglio nelle esportazioni e nella stampa** (spuntato per impostazione predefinita);
- la visualizzazione dei classificatori (vedi [Classificatori](03-classifiers.md#che-cosa-viene-mostrato));
- la **Versione** del diagramma aperto.

Il nome, la descrizione, gli autori e la versione compaiono nel cartiglio delle esportazioni e dei diagrammi stampati
(vedi [Esportazione e stampa](09-export-and-print.md)).

## Ricerca

Il campo di ricerca della barra degli strumenti (**Modifica › Trova…**, ⌘F / Ctrl+F) cerca nei testi del diagramma
aperto mentre digitate, senza distinzione di maiuscole né di accenti: nomi, stereotipi, attributi, operazioni,
letterali, ruoli, molteplicità, etichette e note. L’elemento trovato viene selezionato e il diagramma centrato su di
esso; la barra di stato indica «Risultato 2 di 5».

| Comando | macOS | Windows, Linux |
|---------|-------|----------------|
| Risultato successivo | Invio o ⌘G | Invio, F3 o Ctrl+G |
| Risultato precedente | ⇧Invio o ⇧⌘G | Shift+Invio, Shift+F3 o Ctrl+Shift+G |

## Annullare e ripetere

Ogni modifica può essere annullata: Modifica › **Annulla** (⌘Z / Ctrl+Z) e Modifica › **Ripeti** (⇧⌘Z /
Ctrl+Shift+Z, anche Ctrl+Y su Windows). Il menu indica la modifica annullata, p. es. «Annulla Spostamento».

## Il file del progetto

Un progetto di Slyum 6 è un unico file `.slyum`. I suoi elementi sono sempre salvati nello stesso ordine, il che lo
rende comodo sotto controllo di versione (Git, per esempio). Un progetto salvato da una versione più recente di Slyum
viene rifiutato, con un messaggio che chiede di aggiornare Slyum.
