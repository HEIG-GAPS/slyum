# 1. Primi passi

[Indice](README.md) · Successivo: [La finestra](02-window.md)

## Installare Slyum

Scaricate il programma d’installazione del vostro sistema dalle
[release di Slyum su GitHub](https://github.com/HEIG-GAPS/slyum/releases/latest):

| Sistema | Programma d’installazione |
|---------|---------------------------|
| macOS (Apple silicon o Intel) | `.dmg` |
| Windows (x64) | `.msi` |
| Linux (x64 o ARM) | `.deb` o `.rpm` |

I programmi d’installazione includono Java: non serve nient’altro. Slyum funziona senza accesso alla rete; cerca
soltanto le nuove versioni su GitHub (vedi [Aggiornamenti](13-updates.md)) e non invia mai nulla su di voi o sui
vostri progetti.

Slyum parla italiano, francese, tedesco e inglese, scelto in base alla lingua del vostro sistema.

## Il vostro primo diagramma

All’apertura, Slyum mostra un nuovo progetto con un diagramma vuoto, «Diagramma principale».

1. Premete **C** (o scegliete lo strumento **Classe** nella barra degli strumenti), poi fate clic nel diagramma:
   appare una classe, con il nome pronto da digitare. Digitate `Persona`, poi Invio.
2. Fate clic destro sulla classe e scegliete **Aggiungi un attributo**. Digitate `- nome : String`, poi Invio.
3. Create allo stesso modo una seconda classe, `Indirizzo`.
4. Premete **A** (strumento **Associazione**), poi trascinate da `Persona` a `Indirizzo` (o fate clic sull’una, poi
   sull’altra): l’associazione viene disegnata.
5. Fate doppio clic su una molteplicità o su un ruolo a un’estremità dell’associazione per digitarlo, p. es. `0..*`.

Dopo ogni creazione, Slyum torna allo strumento **Selezione** (V); Esc annulla una creazione in corso.

Ogni modifica può essere annullata con Modifica › Annulla (⌘Z su macOS, Ctrl+Z altrove).

## Salvare e aprire

- **File › Salva** (⌘S / Ctrl+S) salva il progetto. Un progetto di Slyum 6 è un unico file con l’estensione
  `.slyum`. **File › Salva con nome…** lo salva con un altro nome.
- **File › Apri…** (⌘O / Ctrl+O) apre un progetto, `.slyum`, o un file `.sly` di Slyum 5 (vedi
  [Progetti di Slyum 5](10-old-projects.md)). Anche un file trascinato su una finestra di Slyum si apre.
- Su Windows e Linux, un doppio clic su un file `.slyum` o `.sly` lo apre in Slyum. Su macOS, un doppio clic avvia
  Slyum ma non apre ancora il file: trascinatelo sulla finestra, o usate **File › Apri…**.
- **File › Progetti recenti** elenca i progetti aperti di recente; **Svuota l’elenco** lo svuota.
- **File › Nuovo progetto** (⌘N / Ctrl+N) inizia un progetto vuoto; **File › Nuova finestra** (⇧⌘N / Ctrl+Shift+N)
  apre un’altra finestra, per lavorare su due progetti alla volta.
- **File › Mostra nel Finder** (macOS), **Mostra in Esplora file** (Windows) o **Mostra nel gestore dei file**
  (Linux) apre la cartella del progetto; un progetto mai salvato non ha ancora una cartella, e Slyum lo segnala.

Quando chiudete una finestra con modifiche non salvate, Slyum chiede se salvarle (**Salva**, **Non salvare**,
**Annulla**).

Se il file del progetto aperto viene modificato da un altro programma (un’altra copia di Slyum, una cartella
sincronizzata, uno strumento di controllo delle versioni), Slyum chiede, quando la sua finestra torna in primo
piano, *Riaprire «nome»?*: **Riapri** mostra le modifiche. Quando la finestra contiene modifiche non salvate, Slyum
avverte che riaprire il file le fa perdere.

## Ottenere aiuto

- **Aiuto › Guida di Slyum** (F1 su Windows e Linux) apre questo manuale nella lingua dell’interfaccia.
- **Aiuto › Novità** mostra le note della versione installata su GitHub.
- **Aiuto › Segnala un problema…** apre le segnalazioni di Slyum su GitHub, nel vostro browser.
