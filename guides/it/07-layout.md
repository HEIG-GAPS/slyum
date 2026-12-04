# 7. Disposizione

[Indice](README.md) · Precedente: [Note](06-notes.md) · Successivo: [Diagrammi e progetti](08-diagrams-and-projects.md)

La disposizione (posizioni, dimensioni, colori, percorsi delle linee) appartiene a ciascun diagramma: la stessa classe
può essere collocata diversamente in due diagrammi.

## Selezionare

Con lo strumento **Selezione** (V):

- **fate clic** su un elemento per selezionarlo; **Shift+clic** o **⌘+clic** (Ctrl+clic altrove) lo aggiunge alla
  selezione o lo rimuove;
- **trascinate** su un’area vuota per selezionare tutti gli elementi all’interno del rettangolo;
- Modifica › **Seleziona tutto** (⌘A / Ctrl+A) e Modifica › **Deseleziona tutto** (⇧⌘A / Ctrl+Shift+A);
- Esc svuota la selezione.

La barra di stato indica quanti elementi sono selezionati.

## Spostare e ridimensionare

- **Trascinate** la selezione per spostarla; gli elementi si agganciano alla griglia.
- I **tasti freccia** spostano la selezione di un passo della griglia; **Shift+freccia** di un passo grande.
- **Trascinate l’angolo in basso a destra** di un classificatore o di una nota per ridimensionarlo.

Spostare un classificatore mantiene le pieghe dei suoi collegamenti.

## Allineare

**Diagramma › Disponi** (o **Disponi** nel menu contestuale di un classificatore) allinea i classificatori e le note
selezionati, almeno due, come in Slyum 5:

- **Allinea in alto**: sul bordo superiore del più alto;
- **Allinea in basso**: sul bordo inferiore del più basso;
- **Allinea a sinistra**: sul bordo sinistro di quello più a sinistra;
- **Allinea a destra**: sul bordo destro di quello più a destra.

Gli elementi vengono anche distribuiti in modo uniforme lungo l’altro asse.

## Ordinare

Quando dei classificatori si sovrappongono, **Disponi** cambia anche quale viene disegnato sopra gli altri:

- **Porta in primo piano**: sopra tutti i classificatori;
- **Porta avanti**: un livello più su;
- **Porta indietro**: un livello più giù;
- **Porta in secondo piano**: sotto tutti i classificatori.

L’ordine vale solo per i classificatori: le note sono sempre disegnate sopra di essi.

## Griglia

Gli elementi si agganciano a una griglia di punti.

- Visualizza › **Griglia** mostra o nasconde i punti, in tutti i diagrammi.
- Diagramma › **Spaziatura della griglia** sceglie la spaziatura della griglia del diagramma aperto, da 10 a 50 px, o
  **Nessuna griglia**.

Il colore e l’opacità dei punti, e lo sfondo del diagramma, si scelgono nelle [impostazioni](11-settings.md).

## Zoom

| Comando | macOS | Windows, Linux |
|---------|-------|----------------|
| Visualizza › Ingrandisci | ⌘+ | Ctrl++ |
| Visualizza › Riduci | ⌘− | Ctrl+− |
| Visualizza › Dimensione reale (100 %) | ⌘0 | Ctrl+0 |
| Visualizza › Adatta il diagramma | ⇧⌘0 | Ctrl+Shift+0 |
| Visualizza › Zoom sulla selezione | | |
| Zoom con la rotellina | ⌘ + rotellina | Ctrl + rotellina |
| Zoom con un touchpad | pizzico | pizzico |

**Adatta il diagramma** mostra tutto il disegno, al massimo al 100 %; **Zoom sulla selezione** mostra gli elementi
selezionati. La barra di stato indica lo zoom.

## Pieghe

Le linee delle relazioni, la linea tratteggiata di una classe di associazione e le linee delle note possono essere
piegate:

- selezionate la linea, poi **trascinate** un suo punto: lì viene aggiunta una piega;
- **trascinate la maniglia** di una piega per spostarla;
- fate clic destro sulla linea: **Aggiungi una piega**, **Rimuovi la piega** (la piega più vicina al clic).

Una piega quasi allineata con le vicine viene raddrizzata, e una piega inutile viene rimossa.

L’estremità della linea tratteggiata di una classe di associazione scorre lungo la sua associazione: trascinatela per
spostarla.

## Percorso automatico

Una nuova generalizzazione viene disegnata ad angoli retti (lo si può disattivare nelle
[impostazioni](11-settings.md)). Il suo menu contestuale **Percorso automatico** la ridisegna, p. es. dopo aver
spostato le sue classi.
