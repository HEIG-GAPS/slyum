# 10. Progetti di Slyum 5

[Indice](README.md) · Precedente: [Esportazione e stampa](09-export-and-print.md) · Successivo:
[Impostazioni](11-settings.md)

Slyum 6 apre ogni file `.sly` salvato da Slyum 1.x a 5.x e lo converte nel suo nuovo formato, `.slyum`.

> **Attenzione**: un progetto convertito **non può più essere aperto da Slyum 5**. Conservate la copia del file
> originale se voi, o i vostri studenti, avete ancora bisogno di Slyum 5.

## Aprire un file di Slyum 5

1. **File › Apri…** e scegliete il file `.sly`.
2. Slyum chiede: *Convertire «nome» nel nuovo formato?* e ricorda che, una volta convertito e salvato, il progetto non
   potrà più essere aperto da Slyum 5. Scegliete **Converti** o **Annulla**.
3. Prima di scrivere qualsiasi cosa, Slyum fa una **copia del file originale** accanto ad esso, con il nome
   `<nome> (Slyum 5).sly`. Quando nella sua cartella non si può scrivere, la copia va nei backup della cartella dei
   dati di Slyum.
4. Il progetto si apre, come un progetto che contiene un diagramma delle classi UML 1.4. La barra di stato indica la
   copia.
5. **Salvate** il progetto per mantenerlo nel nuovo formato, come file `.slyum`.

Il file `.sly` originale **non viene mai modificato né eliminato**. Finché il progetto non è salvato, chiudendolo vi
viene ricordato che non è ancora salvato nel nuovo formato.

## Correzioni

I vecchi file possono contenere ciò che Slyum 6 rifiuta. Slyum allora corregge il progetto ed elenca le correzioni
nella finestra *Alcuni elementi sono stati corretti*:

- **Nome corretto**, **Tipo corretto**: un nome o un tipo che violava una regola (uno spazio, per esempio) viene
  corretto;
- **Elemento tralasciato**: un elemento che fa riferimento a un elemento mancante, o che viola una regola di UML,
  viene tralasciato;
- un progetto senza viste riceve un diagramma con tutti i classificatori.

## Convertire un’intera cartella

**File › Converti vecchi progetti…** converte in una volta ogni file `.sly` di una cartella:

1. Scegliete la cartella.
2. Slyum ricorda che i progetti convertiti non potranno più essere aperti da Slyum 5. Scegliete
   **Converti la cartella**.
3. Ogni file `.sly` viene convertito nel nuovo formato accanto ad esso, dopo una copia dell’originale.
4. Alla fine, Slyum indica quanti file sono stati convertiti, erano già convertiti o non sono riusciti.
