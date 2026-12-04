# 3. Classificatori

[Indice](README.md) · Precedente: [La finestra](02-window.md) · Successivo: [Membri](04-members.md)

Un *classificatore* è una classe, un’interfaccia, un’enumerazione o una classe di associazione. Slyum li disegna come
richiede UML 1.4 (OMG UML 1.4, «Static Structure Diagrams»).

## Classe

**Notazione**: un rettangolo con tre compartimenti: il nome, gli attributi, le operazioni. Una classe **astratta** ha
il nome in *corsivo*.

**Creare**: strumento **Classe** (C), poi fate clic nel diagramma. La classe appare con il nome «Classe», pronto da
digitare: digitate il nome, poi Invio (Esc mantiene il nome precedente). Un nome non contiene spazi: uno spazio
digitato diventa `_`.

**Renderla astratta**: spuntate **Astratta** nel pannello delle proprietà, o spuntate **Astratta** nel menu
contestuale della classe.

## Interfaccia

**Notazione**: una classe con lo stereotipo «interface» sopra il nome. Le operazioni di un’interfaccia sono sempre astratte.

**Creare**: strumento **Interfaccia** (I), poi fate clic nel diagramma.

## Enumerazione

**Notazione**: una classe con lo stereotipo «enumeration» sopra il nome, e un compartimento che elenca i suoi
*letterali* (i suoi valori), p. es. `LUNEDI`, `MARTEDI`.

**Creare**: strumento **Enumerazione** (E), poi fate clic nel diagramma. Aggiungete i letterali dal suo menu
contestuale (**Aggiungi un letterale**) o dalla tabella **Letterali** del pannello delle proprietà.

## Classe di associazione

**Notazione**: una classe collegata da una **linea tratteggiata** a un’associazione: l’associazione ha le proprietà di
una classe (attributi, operazioni). Esempio: `Iscrizione` tra `Studente` e `Corso`, che contiene il `voto`.

**Creare**: strumento **Classe di associazione** (X), poi trascinate da una classe all’altra (o fate clic su
ciascuna). Slyum disegna l’associazione e la classe sotto il suo centro, unite dalla linea tratteggiata. L’estremità
della linea tratteggiata scorre lungo l’associazione: trascinatela per posizionarla.

Una classe di associazione può essere un’estremità di un’altra associazione, anche di una che ha la propria classe di
associazione, ma mai un’estremità della propria associazione, nemmeno indirettamente (tramite l’associazione di una
classe di associazione a essa collegata).

## Modificare un classificatore

- **Rinominare**: fate doppio clic sul nome, o selezionatelo e premete F2 o Invio; oppure modificate **Nome** nel
  pannello delle proprietà.
- **Ridimensionare**: trascinate il suo angolo in basso a destra. Un classificatore si allarga da solo quando un nome
  o un membro non ci sta più; **Adatta la larghezza** (menu contestuale, o menu Diagramma per la selezione) gli dà la
  larghezza dei suoi testi.
- **Colore**: **Colore…** (menu Modifica, menu contestuale o barra degli strumenti) sceglie il suo colore;
  **Colori recenti** propone di nuovo gli ultimi colori scelti; **Colore predefinito** gli ridà il colore delle
  impostazioni.
- **Duplicare**: Modifica › **Duplica** (⌘D su macOS, Ctrl+D altrove), la barra degli strumenti o il menu
  contestuale. Ogni copia ha il nome, i membri, la dimensione, il colore e la visualizzazione del suo originale, un
  passo della griglia più in basso e a destra, ed è selezionata. Le sue relazioni non sono copiate; una classe di
  associazione è copiata come classe.
- **Nascondere o eliminare**: vedi [Diagrammi e progetti](08-diagrams-and-projects.md).

## Menu contestuale di un classificatore

Fate clic destro su un classificatore (Ctrl+clic con un solo tasto su macOS):

- **Aggiungi un attributo**, **Aggiungi un’operazione** (classe, interfaccia) o **Aggiungi un letterale**
  (enumerazione);
- **Astratta** (classe, spuntata quando è astratta);
- **Adatta la larghezza**, **Duplica**;
- **Disponi**: allineare e ordinare (vedi [Disposizione](07-layout.md));
- **Nuova nota**: crea una nota già collegata al classificatore (vedi [Note](06-notes.md));
- **Colore…**, **Colori recenti**, **Colore predefinito**;
- **Nascondi da questo diagramma**, **Elimina**.

## Che cosa viene mostrato

Le proprietà del progetto (nulla selezionato) scelgono come sono disegnati tutti i classificatori:

| Proprietà | Scelte |
|-----------|--------|
| Compartimenti mostrati | Attributi e operazioni, Solo attributi, Solo operazioni, Solo nome |
| Parametri mostrati | Nomi e tipi, Solo tipi, Solo nomi, Nessuno |
| Mostra i letterali delle enumerazioni | sì / no |
| Mostra i tipi | sì / no |

Queste scelte cambiano solo il disegno, mai il modello. Un nuovo progetto inizia con la visualizzazione scelta nelle
[impostazioni](11-settings.md#nuovi-progetti).
