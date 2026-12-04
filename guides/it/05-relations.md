# 5. Relazioni

[Indice](README.md) · Precedente: [Membri](04-members.md) · Successivo: [Note](06-notes.md)

## Disegnare una relazione

Scegliete lo strumento della relazione, poi **trascinate** dal primo classificatore al secondo, oppure **fate clic**
sul primo, poi sul secondo. L’ordine conta per le relazioni orientate: è indicato nella tabella qui sotto. Slyum torna
poi allo strumento **Selezione**; Esc annulla una relazione iniziata.

Se la relazione viola una regola di UML (un’interfaccia che eredita da una classe, per esempio), non viene creata e
Slyum ne spiega il motivo in un messaggio, o solo nella barra di stato quando
**Spiega perché una relazione non può essere creata** è disattivato nelle [impostazioni](11-settings.md).

## Notazione e strumenti

| Relazione | Notazione UML 1.4 | Strumento | Trascinamento |
|-----------|-------------------|-----------|---------------|
| Associazione | linea continua; nome al centro; nome del ruolo e molteplicità a ogni estremità; una freccia indica la navigabilità | Associazione (A) | da una classe all’altra |
| Aggregazione | associazione con un **rombo vuoto** all’estremità dell’aggregato (il tutto) | Aggregazione (R) | dal tutto alla parte |
| Composizione | associazione con un **rombo pieno** all’estremità dell’aggregato (il tutto); la parte vive e muore con esso | Composizione (P) | dal tutto alla parte |
| Associazione n-aria | un **rombo** unito da una linea a ogni classe (tre o più) | Associazione n-aria (M) | clic su ogni classe, poi Invio |
| Generalizzazione | linea continua con un **triangolo vuoto** verso il genitore | Generalizzazione (G) | dal figlio al genitore |
| Realizzazione | linea **tratteggiata** con un triangolo vuoto verso l’interfaccia | Generalizzazione (G) | dalla classe all’interfaccia |
| Dipendenza | linea **tratteggiata** con una **freccia aperta** verso il fornitore | Dipendenza (D) | dal client al fornitore |
| Classe interna | linea con una **croce cerchiata** (⊕) all’estremità della classe che la contiene | Classe interna (T) | dalla classe interna alla classe che la contiene |

Una realizzazione è una generalizzazione da una classe a un’interfaccia: Slyum la disegna tratteggiata da sé. Una
generalizzazione tra due interfacce resta continua, come richiede UML 1.4. Un’interfaccia non può ereditare da una
classe, un’enumerazione non partecipa a una generalizzazione, e un classificatore non può ereditare da sé stesso, né
direttamente né tramite altre generalizzazioni.

I tratteggi sono diversi: lunghi per le dipendenze e le realizzazioni, medi per la linea di una classe di
associazione, corti per le linee delle note.

## Associazioni: ruoli, molteplicità, navigabilità

**Molteplicità**: quanti oggetti partecipano a questa estremità: `inferiore..superiore`, `*` per nessun limite
superiore.

| Molteplicità | Significato |
|--------------|-------------|
| `1` | esattamente uno |
| `0..1` | nessuno o uno |
| `0..*` o `*` | un numero qualsiasi |
| `1..*` | almeno uno |
| `2..5` | da due a cinque |

Il limite inferiore non può superare il limite superiore.

**Modificare**: fate doppio clic sul nome dell’associazione, su un ruolo o su una molteplicità nel diagramma per
digitarlo; oppure selezionate l’associazione e modificate, nel pannello delle proprietà:

- **Nome**;
- **Tipo**: Associazione, Aggregazione o Composizione: un’associazione diventa un’aggregazione o una composizione
  senza essere ridisegnata;
- **Navigabilità**: In entrambe le direzioni, Dall’estremità 1 alla 2, Dall’estremità 2 alla 1;
- per ogni estremità («Estremità 1: *classe*»): **Ruolo** e **Molteplicità**.

## Associazione n-aria

Con lo strumento **Associazione n-aria** (M), fate clic su ogni classe da associare, almeno tre: un secondo clic su
una classe la esclude. Premete **Invio** per creare l’associazione, Esc per annullare. La barra di stato spiega ogni
passo.

## Dipendenza

Una dipendenza ha un’**Etichetta**, modificata con un doppio clic o nel pannello delle proprietà, p. es. uno
stereotipo come `«use»`.

## Menu contestuale di una relazione

Fate clic destro su una relazione:

- **Aggiungi una piega**, **Rimuovi la piega**: vedi [Disposizione](07-layout.md#pieghe);
- **Percorso automatico** (generalizzazione): la ridisegna ad angoli retti;
- **Inverti la direzione** (relazione tra due classificatori, non un’associazione n-aria): vedi sotto;
- **Ridefinizioni e implementazioni…** (generalizzazione, realizzazione): vedi sotto;
- **Nuova nota**: crea una nota già collegata alla relazione;
- **Colore…**, **Colori recenti**, **Colore predefinito**;
- **Nascondi da questo diagramma**, **Elimina**.

## Inverti la direzione

**Inverti la direzione** (menu contestuale della relazione, o menu Diagramma) scambia i classificatori delle sue due
estremità, p. es. per raddrizzare una generalizzazione disegnata al contrario. I nomi dei ruoli, le molteplicità, il
rombo di un’aggregazione o di una composizione e la navigabilità restano alla loro estremità. Una generalizzazione la
cui inversione farebbe ereditare un’interfaccia da una classe viene rifiutata.

## Ridefinizioni e implementazioni

Su una generalizzazione o una realizzazione, **Ridefinizioni e implementazioni…** (menu contestuale, o menu
Diagramma) apre una finestra che elenca, ciascuna con una casella di controllo, le operazioni che il figlio eredita dal
suo genitore e da tutti gli antenati del genitore; i costruttori e le operazioni statiche non sono elencati. Ogni riga
si legge `operazione — Proprietario`; un’operazione astratta aggiunge *astratta: da implementare*. Le operazioni che il
figlio ha già sono spuntate.

**Applica** aggiunge al figlio le operazioni spuntate (concrete in una classe concreta, astratte in una classe
astratta o in un’interfaccia) e gli toglie le operazioni non spuntate. La modifica può essere annullata. Quando il
genitore e i suoi antenati non hanno alcuna operazione di questo tipo, Slyum indica *Niente da ridefinire*.

## Salti delle linee

Dove due linee dello stesso stile si incrociano, la linea disegnata dopo salta sopra l’altra con un piccolo
semicerchio, sullo schermo e nelle esportazioni. Una generalizzazione non salta sopra un’altra generalizzazione. I
salti e la loro dimensione si scelgono nelle [impostazioni](11-settings.md).
