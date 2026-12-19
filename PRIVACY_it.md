# Informativa sulla privacy di Alarmanac

Ultimo aggiornamento: 19/12/2026 (segnalazioni di errore, altre lingue). Il testo di
riferimento è quello inglese in [PRIVACY.md](PRIVACY.md); questa è la traduzione italiana.

## In breve

Alarmanac non raccoglie, non salva su server, non condivide e non vende dati
personali. L'app non ha il permesso di accesso a internet, quindi non può inviare
dati da nessuna parte. Non ci sono pubblicità, statistiche d'uso né account.

## Dati che l'app usa sul telefono

| Dato | Perché | Salvato? | Condiviso? |
|---|---|---|---|
| Le tue sveglie (orario, giorni, etichetta, lettura impegni sì/no, suoneria scelta, volume crescente, vibrazione, colore) | Per suonare all'ora giusta, come le hai impostate | Sì, solo nella memoria privata dell'app sul telefono | No |
| Le opzioni dell'app (formato dell'ora, tema, calendari da non leggere) | Per mostrare l'app e leggere i calendari come hai scelto; i calendari sono salvati come numeri interni, non con il nome | Sì, solo sul telefono | No |
| L'elenco dei calendari del telefono (nome, account, colore) | Per farti scegliere quali calendari leggere | No: letto quando la schermata delle opzioni è aperta | No |
| Gli impegni di oggi (titolo, ora di inizio e di fine) | Per leggerli ad alta voce dopo che spegni una sveglia con la lettura impegni attiva | No: letti quando servono e tenuti solo in memoria mentre vengono pronunciati | No |

L'accesso al calendario (`READ_CALENDAR`) viene chiesto solo la prima volta che attivi
la lettura impegni o premi "Consenti accesso" nella scelta dei calendari. Puoi rifiutarlo o revocarlo in
qualsiasi momento: le sveglie funzionano anche senza.

La lettura usa il motore di sintesi vocale installato sul telefono. Il testo degli
impegni viene passato a quel motore sul dispositivo; il modo in cui il motore tratta
il testo dipende da chi lo fornisce.

## Backup

Le sveglie e le opzioni possono essere incluse nel backup Android del telefono, se lo
hai attivato nelle impostazioni di sistema. Gli impegni del calendario non ne fanno
mai parte.

## Segnalazione di bug

"Segnala un bug" nell'app apre soltanto una pagina di GitHub nel browser. Il modulo è
precompilato con versione dell'app, versione di Android, modello del telefono e
lingua dell'app, e non viene inviato nulla finché non lo invii tu su GitHub, secondo
l'informativa sulla privacy di GitHub.

Se l'app si chiude per un errore, salva sul telefono una breve segnalazione (versione
dell'app e di Android, modello del telefono, lingua dell'app e dettagli tecnici
dell'errore; nessun dato del calendario e nessuna etichetta delle sveglie). Non fa
parte dei backup. All'avvio successivo l'app chiede se inviarla: via email, con la tua
app di posta, oppure su GitHub, nel browser. Puoi leggerla e modificarla prima di
inviarla. "No grazie" la cancella, e una segnalazione più vecchia di 30 giorni viene
cancellata senza chiedere. Niente viene inviato in automatico.

## Minori

L'app non è rivolta ai bambini e non raccoglie dati di nessuno.

## Modifiche

Le modifiche a questa informativa sono visibili nella cronologia del repository e
nelle novità dell'app.

## Contatti

Scrivi a <alarmanac@gmail.com> oppure apri una segnalazione su
<https://github.com/Alarmanac/Alarmanac/issues>.
