# Superpowers — Guida di funzionamento e utilizzo (Claude Code)

## 1. Cos'è

Superpowers è un insieme di **skill** per agenti di coding. Ogni skill descrive un passaggio del lavoro (progettare, pianificare, scrivere test, revisionare). Le skill si attivano da sole quando Claude riconosce il contesto, senza comandi da digitare.

Repository: https://github.com/obra/superpowers

## 2. Installazione

Installato per Claude Code con scope utente:

```bash
claude plugin install superpowers@claude-plugins-official
```

Per verificare:

```bash
claude plugin list
```

Per aggiornare:

```bash
claude plugin update superpowers
```

Dopo un aggiornamento riavvia la sessione di Claude Code.

## 3. Il flusso di lavoro

Le skill si susseguono in quest'ordine:

1. **brainstorming:** prima di costruire qualcosa, Claude chiede l'obiettivo e il perché, poi riassume la comprensione per correzione. Per modifiche piccole basta un accordo in chat; per progetti produce un documento di design.
2. **using-git-worktrees:** crea un branch e un'area di lavoro isolata, verifica che i test partano da una base pulita.
3. **writing-plans:** divide il lavoro in task da 2-5 minuti, con file, codice e verifiche.
4. **subagent-driven-development** o **executing-plans:** esegue il piano, o affidando ogni task a un subagent con revisione, oppure in linea nella sessione con una revisione finale.
5. **test-driven-development:** impone red-green-refactor: test che fallisce, codice minimo, test che passa.
6. **requesting-code-review:** revisione per task; i problemi critici bloccano il proseguimento.
7. **finishing-a-development-branch:** verifica dei test e scelta tra merge, PR, mantenimento o scarto.

Altre skill utili: **systematic-debugging** (debug per causa radice), **verification-before-completion** (nessuna dichiarazione di successo senza prova), **writing-skills** (creare nuove skill).

## 4. Come usarlo in pratica

Basta descrivere il lavoro in chat, per esempio: "voglio aggiungere il retry al worker di pratiche". Superpowers propone da solo la fase di brainstorming.

Per forzare un passaggio puoi nominarlo: "usa writing-plans su questa modifica".

## 5. Rapporto con le regole del progetto

- Il `CLAUDE.md` del progetto definisce le proprie regole di lavoro. Superpowers propone un flusso diverso. In caso di conflitto **prevalgono le regole del progetto**.
- Superpowers non sostituisce le skill del progetto, come `graphify-aggiorna`.
- Subagent e revisioni consumano più token: usalo sapendo che un lavoro può durare ore.

## 6. Verifica del funzionamento

Apri una sessione nuova e scrivi una richiesta di sviluppo, per esempio "voglio aggiungere un endpoint di healthcheck". Se Superpowers funziona, la prima risposta è una domanda di chiarimento e non codice.

## 7. Diagnosi

Se una skill si attiva dove non dovrebbe, o non si attiva quando dovrebbe, chiedi: "figure out what went wrong with superpowers in this session". Viene usata la skill `diagnosing-superpowers`.

## 8. Riferimenti

- README ufficiale: https://github.com/obra/superpowers
- Strumenti AI del team: `.claude/docs/tools/AI_DEVELOPMENT_TOOLS.md`
