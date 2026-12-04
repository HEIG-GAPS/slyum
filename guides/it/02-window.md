# 2. La finestra

[Indice](README.md) · Precedente: [Primi passi](01-getting-started.md) · Successivo: [Classificatori](03-classifiers.md)

La finestra di Slyum ha cinque parti.

| Parte | Posizione | Ruolo |
|-------|-----------|-------|
| Barra dei menu | in alto nella finestra (in alto sullo schermo su macOS) | tutti i comandi |
| Barra degli strumenti | sotto i menu | gli strumenti di creazione, annulla, ripeti, elimina, colori, duplica, ricerca |
| Albero del progetto | a sinistra | i diagrammi, i classificatori e le relazioni del progetto |
| Diagramma | al centro, una scheda per diagramma aperto | il disegno, modificato con il mouse e la tastiera |
| Pannello delle proprietà | a destra, a tutta altezza | le proprietà della selezione, o del progetto quando nulla è selezionato |

Una barra di stato in basso indica il numero di elementi selezionati, lo zoom, e spiega l’azione in corso.

## Menu

| Menu | Contenuto |
|------|-----------|
| **File** | Nuovo progetto, Nuova finestra, Apri…, Progetti recenti, Salva, Salva con nome…, Mostra nel Finder (macOS) / Mostra in Esplora file (Windows) / Mostra nel gestore dei file (Linux), Esporta, Imposta pagina…, Stampa…, Converti vecchi progetti…, Chiudi finestra; Esci. Su macOS si trova qui anche **Impostazioni…**. |
| **Modifica** | Annulla, Ripeti, Seleziona tutto, Deseleziona tutto, Colore…, Colori recenti, Duplica, Nascondi da questo diagramma, Elimina, Trova…, Trova successivo, Trova precedente. Su Linux si trova qui anche **Preferenze…**. |
| **Visualizza** | Ingrandisci, Riduci, Dimensione reale, Adatta il diagramma, Zoom sulla selezione, Albero del progetto, Proprietà, Solo il diagramma, Griglia, Schermo intero. |
| **Diagramma** | Nuovo diagramma, Rinomina il diagramma…, Elimina il diagramma…, Spaziatura della griglia, Adatta la larghezza, Disponi, Inverti la direzione, Ridefinizioni e implementazioni…, poi tutti gli strumenti di creazione. |
| **Strumenti** | Solo Windows: **Opzioni…**. |
| **Aiuto** | Guida di Slyum, Novità, Cerca aggiornamenti…, Pagina del progetto, Segnala un problema…, Informazioni su Slyum. |

Le impostazioni si trovano quindi in **File › Impostazioni…** su macOS, **Strumenti › Opzioni…** su Windows e
**Modifica › Preferenze…** su Linux (vedi [Impostazioni](11-settings.md)).

## Strumenti

Uno strumento si sceglie nella barra degli strumenti, nel menu Diagramma, o premendo la sua lettera quando il
diagramma ha il focus.

| Strumento | Lettera | Uso |
|-----------|---------|-----|
| Selezione | V | selezionare, spostare, ridimensionare, modificare |
| Classe | C | fate clic dove va la classe |
| Interfaccia | I | fate clic dove va l’interfaccia |
| Enumerazione | E | fate clic dove va l’enumerazione |
| Classe di associazione | X | trascinate da una classe all’altra |
| Generalizzazione | G | trascinate dal figlio al genitore |
| Classe interna | T | trascinate dalla classe interna alla classe che la contiene |
| Associazione | A | trascinate da una classe all’altra |
| Aggregazione | R | trascinate dall’aggregato (il tutto) alla parte |
| Composizione | P | trascinate dall’aggregato (il tutto) alla parte |
| Associazione n-aria | M | fate clic su ogni classe (almeno tre), poi Invio |
| Dipendenza | D | trascinate dal client al fornitore |
| Nota | N | fate clic dove va la nota |
| Collega una nota | L | trascinate dalla nota a un elemento |

Un collegamento si può anche disegnare con due clic invece di un trascinamento: uno sul primo elemento, uno sul
secondo.

## Albero del progetto

L’albero elenca, sotto il progetto:

- **Diagrammi**: ciascuno con un’etichetta che indica la sua notazione e il suo tipo, p. es. `[UML 1.4 · classi]`.
  Fate doppio clic su un diagramma, o selezionatelo e premete Invio, per aprirlo; F2 o il suo menu contestuale lo
  rinomina.
- **Classificatori** e **Relazioni**: ogni elemento del modello, che sia mostrato in un diagramma o no. Selezionarne
  uno lo seleziona nel diagramma. Il suo menu contestuale **Aggiungi al diagramma corrente** lo mostra nel diagramma
  aperto; potete anche trascinarlo nel diagramma.

## Pannello delle proprietà

Il pannello modifica la selezione:

- **Nulla selezionato**: le proprietà del progetto (Nome, Descrizione, Autori, Cartiglio nelle esportazioni e nella
  stampa, la visualizzazione dei classificatori) e del diagramma aperto (Versione).
- **Un classificatore**: il suo Nome; per una classe o un’interfaccia, la sua Visibilità; per una classe, Astratta;
  poi le tabelle dei suoi membri (vedi [Membri](04-members.md)).
- **Un’associazione binaria**: il suo Nome, il suo Tipo, la sua Navigabilità e, per ogni estremità, il Ruolo e la
  Molteplicità (vedi [Relazioni](05-relations.md)). **Una dipendenza**: la sua Etichetta.
- **Più elementi**: «*n* elementi selezionati», sopra le proprietà del progetto.

## Pannelli

Visualizza › **Albero del progetto** (⌃⌘S su macOS, Alt+1 altrove) e Visualizza › **Proprietà** (⌥⌘I, Alt+2)
mostrano o nascondono ciascun pannello; Visualizza › **Solo il diagramma** (⌥⌘0, Alt+0) li nasconde entrambi per dare
tutta la finestra al diagramma. Trascinate il bordo di un pannello per cambiarne la larghezza. Slyum ricorda le
larghezze e quali pannelli sono mostrati.

Visualizza › **Schermo intero** (⌃⌘F, F11) riempie lo schermo.
