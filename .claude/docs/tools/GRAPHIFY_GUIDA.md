# Graphify — Guida di funzionamento e utilizzo (tonino-platform)

## 1. Cos'è

Graphify analizza il codice sorgente e costruisce un **grafo delle dipendenze**: classi, metodi, chiamate, import e relazioni tra componenti. Serve a rispondere a domande come "cosa si rompe se cambio `UserService`?" senza leggere tutto il codice.

Con `--code-only` l'analisi è **statica e locale**: non invia codice a servizi esterni e non consuma token di LLM.

## 2. Cosa produce

Ogni libreria e ogni servizio ha il proprio grafo, nella sua cartella:

| File | Contenuto |
|---|---|
| `graphify-out/graph.json` | Il grafo: nodi e archi. È la fonte usata da tutti i comandi. |
| `graphify-out/graph.html` | Visualizzazione interattiva da aprire nel browser. |

`graphify-out/` è in `.gitignore` e non va versionato.

## 3. Come si usa

Non serve eseguire i comandi a mano: usa la skill `graphify-aggiorna`, che sceglie tra prima generazione e aggiornamento. Se vuoi lanciarli direttamente, dalla cartella della libreria o del servizio:

### Prima generazione

```bash
graphify extract . --code-only
graphify export html
```

### Aggiornamento dopo modifiche al codice

```bash
graphify update .
graphify export html
```

Rilegge solo i file cambiati. Se hai rimosso codice e il comando rifiuta di sovrascrivere il grafo, usa `graphify update . --force` solo dopo conferma.

### Interrogazione del grafo

```bash
graphify explain "UserService"                      # descrizione del nodo e dei vicini
graphify affected "UserService"                     # chi viene impattato se lo modifichi
graphify path "UserController" "UserRepository"     # percorso tra due nodi
graphify query "Quali componenti dipendono da UserService?"
graphify god-nodes                                  # componenti più connessi (hub)
```

Codici di uscita: `0` risposta trovata, `3` nome ambiguo (vengono elencati i candidati), `4` nessun nodo corrispondente.

## 4. Quando il grafo si aggiorna

**Non si aggiorna da solo.** Dopo una modifica il grafo resta vecchio finché non lo aggiorni con `graphify update .` o con la skill.

## 5. La skill

La skill `graphify-aggiorna` (`.claude/skills/graphify-aggiorna/SKILL.md`) esegue la procedura: genera il grafo se manca, altrimenti lo aggiorna, e rigenera `graph.html`. Per usarla basta chiedere in chat, per esempio "aggiorna il grafo di common-jpa".

## 6. Limiti e attenzione

- **Grafo obsoleto:** senza `update` le risposte si riferiscono al codice di quando è stato generato.
- **Codice eliminato:** richiede `--force` dopo conferma.
- **Non usare `extract` senza `--code-only`:** il comando può inviare codice a un LLM esterno.
- **Ambiguità nei nomi:** se due classi hanno lo stesso nome, usa un percorso più specifico o il comando `query`.
- **Script `graphify.ps1` nella root:** lavora solo sulla root del repository. Per le singole librerie e per i servizi usa la skill.

## 7. Privacy

- `extract --code-only`, `update`, `query`, `path`, `explain`, `affected` lavorano in locale.
- `extract` senza `--code-only`, `label` e alcune operazioni di clustering possono chiamare un LLM: non usarli senza autorizzazione.
- Il grafo contiene nomi di classi e metodi: trattalo come materiale interno.

## 8. Riferimenti

- Documentazione ufficiale: https://github.com/Graphify-Labs/graphify
- Strumenti AI: `.claude/docs/tools/AI_DEVELOPMENT_TOOLS.md`
- Skill: `.claude/skills/graphify-aggiorna/SKILL.md`
