# AI Development Tools — Installazione e utilizzo

Guida rapida riutilizzabile nei repository. Comandi da eseguire nel terminale, salvo dove indicato diversamente. Le installazioni di estensioni e skill sono normalmente **per utente**; la configurazione Graphify e i suoi output possono essere **per progetto**.

## 1. Gemini CLI — Extensions

Catalogo: https://geminicli.com/extensions/

| Estensione      | Scopo                                                                 | Repository                                 |
|-----------------|-----------------------------------------------------------------------|--------------------------------------------|
| **Caveman**     | Regole e workflow per ridurre complessità e output superfluo          | https://github.com/JuliusBrussee/caveman   |
| **Superpowers** | Workflow di progettazione, TDD, debugging e revisione                 | https://github.com/obra/superpowers        |
| **Ponytail**    | Preferisce soluzioni semplici, evita astrazioni non richieste (YAGNI) | https://github.com/DietrichGebert/ponytail |

### Installazione

```powershell
gemini extensions install https://github.com/JuliusBrussee/caveman
gemini extensions install https://github.com/obra/superpowers
gemini extensions install https://github.com/DietrichGebert/ponytail
```

### Gestione

```powershell
gemini extensions list
gemini extensions update superpowers
gemini extensions update ponytail
gemini extensions update caveman
```

Avvia `gemini` nella root del repository. Le estensioni forniscono istruzioni, skill o comandi secondo il rispettivo progetto; verifica i comandi disponibili con `/help`.

> Le tre estensioni possono introdurre istruzioni sovrapposte. Installarle tutte non garantisce risultati migliori: prova prima Superpowers e aggiungi le altre solo se utili.

## 2. Graphify — Grafo delle dipendenze

Repository: https://github.com/Graphify-Labs/graphify

**Prerequisiti:** Python e `uv`. Esempio Windows senza privilegi amministrativi, fuori da una virtualenv:

```powershell
python -m pip install --user uv
python -m uv tool install graphifyy
```

Se `graphify` non è nel PATH, esegui `python -m uv tool run --from graphifyy graphify ...` oppure configura il PATH utente.

### Setup con Claude Code

```powershell
graphify install --platform claude
graphify claude install
```

Il primo comando installa la skill; il secondo configura l'integrazione del repository con `CLAUDE.md` e gli hook. Controlla le modifiche prima di committarle.

### Prima indicizzazione (senza token AI)

```powershell
graphify extract . --code-only
graphify export html
```

Apri `graphify-out/graph.html` nel browser. L'estrazione `--code-only` usa analisi statica locale; non chiama un LLM.

### Aggiornamento del grafo

```powershell
graphify update .        # aggiornamento locale del codice
graphify watch .         # monitora modifiche finché il processo è attivo
graphify update . --force  # utile dopo refactoring con rimozione di nodi
```

Non è necessario rifare ogni volta l'estrazione completa. Per usare il grafo:

```powershell
graphify explain "UserService"
graphify affected "UserService"
graphify path "UserController" "UserRepository"
graphify query "Quali componenti dipendono da UserService?"
```

**Token e privacy:** `extract . --code-only`, `update`, `query`, `path` ed `explain` operano localmente sul grafo. `extract` senza `--code-only`, `label` e alcune operazioni di clustering possono usare un backend LLM. Claude Code consuma token quando legge e interpreta i risultati. Per codice aziendale verifica le policy prima di usare servizi esterni.

Aggiungi `graphify-out/` a `.gitignore` se non vuoi versionare il grafo generato.

## 3. Skills.sh — Skill riutilizzabili

Catalogo: https://www.skills.sh/

Richiede Node.js/npm. Le skill possono essere installate per singolo progetto o globalmente:

```powershell
npx skills add <owner/repository>
```

Per vedere opzioni e agent supportati:

```powershell
npx skills --help
```

Controlla sempre sorgente e istruzioni delle skill prima di installarle, specialmente nei repository aziendali.

## 4. Claude Code — Modello e advisor

Avvio proposto (verificare che la versione di Claude Code supporti `--advisor`):

```powershell
claude --model haiku --advisor opus
```

Variabili di configurazione proposte:

**Bash / Git Bash:**

```bash
export ANTHROPIC_MODEL="haiku"
export ANTHROPIC_ADVISOR_MODEL="opus"
```

**PowerShell (sessione corrente):**

```powershell
$env:ANTHROPIC_MODEL = "haiku"
$env:ANTHROPIC_ADVISOR_MODEL = "opus"
claude
```

`ANTHROPIC_MODEL` imposta il modello principale se supportato dalla versione in uso. **`--advisor` e `ANTHROPIC_ADVISOR_MODEL` non sono da considerare funzionalità ufficiali garantite**: potrebbero dipendere da una versione specifica, un wrapper o un'estensione. Verifica con `claude --help` prima di adottarle. Non assumere che l'advisor sia disponibile o che riduca i costi.

## 5. Checklist per un nuovo repository

1. Avvia Gemini CLI o Claude Code dalla root del progetto.
2. Installa le estensioni/skill necessarie (di solito basta una volta per utente).
3. Esegui `graphify extract . --code-only` per creare il grafo iniziale.
4. Usa `graphify update .` quando il codice cambia, oppure `watch` per gli aggiornamenti continui.
5. Verifica `.gitignore`, file di configurazione modificati, policy aziendali e invio di codice a LLM esterni.

> **Nota:** istruzioni basate sui repository indicati e sull'help di Graphify 0.9.86; verifica sempre i comandi della versione effettivamente installata.
