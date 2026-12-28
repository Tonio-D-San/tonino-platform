---
name: deploy-libs
description: "Pubblica le librerie di tonino-platform su GitHub Packages con mvn-deploy.cmd, dopo verifica e conferma esplicita. Usala solo quando l'utente chiede un rilascio o una pubblicazione."
disable-model-invocation: true
---

# Pubblicazione delle librerie

Questa skill segue `RELEASING.md` e non lo duplica: se le due fonti divergono, vince `RELEASING.md` e va segnalato all'utente.

## Prerequisiti (verifica, non modificare)

1. Leggi la versione corrente dalla proprietà `<revision>` di `pom.xml` (root).
2. Controlla lo stato del repository con `git status --short`. Se ci sono modifiche non committate nelle librerie, fermati e segnalalo: non si pubblica da un albero sporco senza che l'utente lo confermi.
3. Verifica che la versione richiesta non sia già stata pubblicata. Non puoi controllare GitHub Packages da qui: chiedi all'utente di confermarlo. Un 409 durante l'upload significa che la versione esiste già (vedi `RELEASING.md`).
4. Verifica che la versione richiesta sia diversa da quella corrente e segua il formato `X.Y.Z` oppure `X.Y.Z-SNAPSHOT`.

## Procedura

1. **Anteprima della versione**: esegui `./mvn-version.ps1 -Version <versione> -WhatIf` e mostra all'utente le modifiche previste. Non applicarle ancora.
2. **Applicazione della versione**: esegui `./mvn-version.ps1 -Version <versione>` solo dopo conferma esplicita dell'utente. Poi mostra `git diff` di `pom.xml` e dei moduli toccati.
3. **Verifica**: esegui `.\mvn-deploy.cmd verify`. Lo script fa già `clean` e la build completa con i test. Non usare `-DskipTests` né `-Dmaven.test.skip=true`. Se la build fallisce, fermati e mostra l'errore.
4. **Pubblicazione**: esegui `.\mvn-deploy.cmd deploy` solo dopo una conferma esplicita e separata dell'utente, data dopo la verifica. La conferma data per la versione non vale per il deploy.
5. **Esito**: riporta il codice di uscita e, se il deploy è parzialmente riuscito, ricorda che la release remota non è atomica e che serve una nuova versione (vedi `RELEASING.md`).

## Cosa non fare

- Nessun commit, tag, push o merge: questa skill non li crea. Dopo il rilascio, il commit della nuova versione richiede una richiesta separata, con la procedura di `.claude/CLAUDE.md` §7.
- Nessun commit vuoto per innescare pipeline: in questo repo non esistono pipeline che leggano i messaggi di commit.
- Non riutilizzare una versione già pubblicata, nemmeno parzialmente.
- Non modificare le versioni delle dipendenze esterne.

## Output

Riepiloga: versione precedente e nuova, file modificati, esito di `verify` e di `deploy`, e cosa resta da fare (commit della versione, se richiesto).
