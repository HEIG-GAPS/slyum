# 4. Membri

[Indice](README.md) · Precedente: [Classificatori](03-classifiers.md) · Successivo: [Relazioni](05-relations.md)

I membri di un classificatore sono i suoi **attributi**, le sue **operazioni** (costruttori compresi) con i loro
**parametri** e, per un’enumerazione, i suoi **letterali**.

## Notazione

| Membro | Notazione UML 1.4 | Esempio |
|--------|-------------------|---------|
| Attributo | `visibilità nome : tipo` | `- nome : String` |
| Attributo costante | seguito da `{const}` | `+ MAX : int {const}` |
| Operazione | `visibilità nome(parametri) : tipo di ritorno` | `+ area(scala : double) : double` |
| Membro statico (di classe) | <u>sottolineato</u> | <u>`+ conteggio : int`</u> |
| Operazione astratta | *corsivo* | *`+ disegna() : void`* |
| Letterale | il suo nome | `ROSSO` |

**Visibilità**:

| Simbolo | Visibilità | Significato |
|---------|------------|-------------|
| `+` | Pubblica | visibile ovunque |
| `#` | Protetta | visibile nella classe e nelle sue discendenti |
| `-` | Privata | visibile solo nella classe |
| `~` | Pacchetto | visibile nel pacchetto |

Solo una classe astratta può avere un’operazione astratta; le operazioni di un’interfaccia sono sempre astratte.
Un costruttore non è né statico né astratto e non ha tipo di ritorno.

## Aggiungere un membro

- **Menu contestuale** del classificatore: **Aggiungi un attributo**, **Aggiungi un’operazione** o
  **Aggiungi un letterale**. Il nuovo membro è pronto da digitare.
- **Pannello delle proprietà**: le tabelle **Attributi**, **Operazioni** e **Letterali** hanno i pulsanti
  **Aggiungi**, **Aggiungi un costruttore** (operazioni), **Duplica**, **Su**, **Giù** e **Rimuovi**.

## Modificare un membro nel diagramma

Fate doppio clic sul membro e digitate tutto il suo testo, come nel diagramma, poi Invio (Esc annulla):

- attributo: `[visibilità] nome [: tipo]`, p. es. `# saldo : double`;
- operazione: `[visibilità] nome[(nome : tipo, …)] [: tipo]`, p. es. `+ deposita(importo : double) : void`.

Le parti che non digitate mantengono il loro valore; digitare le parentesi sostituisce i parametri. Un nome o un tipo
non contiene spazi; le dimensioni di un array si scrivono `[]` o `[n]`, p. es. `int[]`. Un testo rifiutato resta nel
campo, evidenziato, con il motivo nel suo suggerimento.

## Modificare un membro nel pannello delle proprietà

Selezionate il classificatore: i suoi membri sono elencati in tabelle, modificabili sul posto.

- **Attributi**: nome, tipo, visibilità, **Costante**, **Statico**.
- **Operazioni**: nome, tipo di ritorno, visibilità, **Astratta**, **Statico**. Selezionate un’operazione per elencarne
  i parametri nella tabella **Parametri dell’operazione selezionata** (nome e tipo), con il pulsante per aggiungere un
  parametro.
- **Letterali**: i loro nomi.

Tab passa al nome o al tipo successivo. Un nome o un tipo rifiutato è spiegato sotto la sua tabella.

## Menu contestuale di un membro

Fate clic destro su un membro nel diagramma:

| Membro | Voci |
|--------|------|
| Attributo | **Statico**, **Sposta su**, **Sposta giù** |
| Operazione | **Statico**, **Astratta** (non in un’interfaccia, le cui operazioni sono sempre astratte), **Sposta su**, **Sposta giù** |
| Costruttore, letterale | **Sposta su**, **Sposta giù** |

**Statico** rende il membro di classe (sottolineato), o no; **Astratta** rende l’operazione astratta (in corsivo), o
no; **Sposta su** e **Sposta giù** cambiano la sua posizione nel suo compartimento.

## Operazioni ereditate

Per aggiungere a una classe le operazioni dei suoi genitori, usate **Ridefinizioni e implementazioni…** sulla sua
generalizzazione o realizzazione (vedi [Relazioni](05-relations.md#ridefinizioni-e-implementazioni)).
