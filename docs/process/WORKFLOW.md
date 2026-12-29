# Flusso di lavoro

Processo di sviluppo di `tonino-platform` e dei servizi collegati (`identity-service`). Tutto è gestito su GitHub, a costo zero.

## Strumenti

| Cosa | Dove |
| --- | --- |
| Task, epiche, bug | GitHub Issues |
| Board | GitHub Projects (colonne: `Backlog`, `Ready`, `In progress`, `Blocked`, `In review`, `Done`) |
| Versioni pianificate | GitHub Milestones, una per versione minor (vedi [ROADMAP.md](ROADMAP.md)) |
| Codice | un branch per issue, PR collegata con `Closes #n` |
| CI | GitHub Actions (milestone 1.4.0) |

## Tipi di issue

| Tipo | Label | Note |
| --- | --- | --- |
| Epica | `type:epic` | Raccoglie i task come **sub-issue**. Ha il suo branch `epic/*` |
| Task | `type:task` | Unità di lavoro di una PR. Di norma è sub-issue di un'epica |
| Bug di libreria | `type:bug` + `blocker` | Blocca gli sviluppi finché non viene risolto |
| Hotfix | `type:bug` + `hotfix` | Difetto in una versione già pubblicata |

Altre label: `area:<modulo>` (es. `area:common-keycloak`, `area:identity-service`, `area:infra`, `area:console`), `test:<tipo>` per i task di test.

## Branch

| Branch | Nasce da | Confluisce in | Scopo |
| --- | --- | --- | --- |
| `main` | — | — | Solo codice testato. Da qui si pubblicano SNAPSHOT e release |
| `develop` | `main` | `main` | Integrazione delle epiche concluse |
| `epic/<n>-<slug>` | `develop` | `develop` | Una per epica |
| `task/<n>-<slug>` | il suo `epic/*` (o `develop` se isolato) | il suo `epic/*` (o `develop`) | Un branch per task |
| `fix/<n>-<slug>` | `develop` | `develop` | Difetto di libreria non ancora rilasciato |
| `hotfix/<n>-<slug>` | `main` | `main`, poi `develop` | Difetto in una versione pubblicata |

Il **branch predefinito** del repository è `develop`: GitHub legge da lì i template di issue e PR, e le PR propongono `develop` come destinazione.

`<n>` è il numero della issue, `<slug>` è una descrizione breve in kebab-case. Esempio: `epic/12-identity-group-crud`, `task/15-group-component-tests`.

```text
main ───────────────●──────────────────●───────  (SNAPSHOT / tag vX.Y.Z)
                   /                  /
develop ──●───────●────────●─────────●─────────
           \              / \       /
epic/12     ●──●─────●───●   fix/20 (blocker)
             \  \   /
task/13       ●──●─●
task/14          ●─●
```

## Regole

- Ogni modifica parte da una issue. Niente lavoro senza issue.
- Una PR chiude esattamente una issue (`Closes #n`).
- GitHub chiude in automatico la issue citata con `Closes #n` solo quando la PR entra nel branch predefinito (`develop`). Per gli altri merge (**task → epica**, **hotfix → `main`**) la chiude il workflow `.github/workflows/close-linked-issues.yml`, con un commento che rimanda alla PR. Se la PR non cita la issue, il workflow lo segnala con un warning e la issue va chiusa a mano.
- Merge con **merge commit**, niente squash. Niente rebase né force push su branch condivisi.
- Commit nel formato `[#<issue>] Short descriptive message` (es. `[#58] Plan deployment on home NAS`), piccoli e atomici. Il `#` collega il commit alla issue; niente `Closes`/`Fixes` nei commit, la issue si chiude con la PR.
- `git pull` (merge) prima di ogni commit e di ogni push.
- Commit, push, merge e tag solo con approvazione esplicita.

## Ciclo di vita

1. **Epica**: crea la issue `type:epic`, assegnala alla milestone, crea `epic/<n>-<slug>` da `develop`.
2. **Task**: crea la sub-issue `type:task`, poi `task/<n>-<slug>` dall'epica.
3. **Sviluppo**: TDD (RED, GREEN, REFACTOR), `mvn clean verify` sul modulo toccato.
4. **PR task → epica**: CI verde, Definition of Done rispettata, merge, chiusura a mano della issue del task.
5. **Epica conclusa**: tutte le sub-issue chiuse. Merge di `develop` nell'epica, verifica, PR epica → `develop`.
6. **Release PR `develop` → `main`**: superati i gate di test (sotto), merge e pubblicazione SNAPSHOT.
7. **Fine milestone**: release della versione (vedi [Release](#release)).

## Bug di libreria: stop agli sviluppi

Un difetto in una libreria blocca tutto il lavoro che ne dipende.

1. Apri una issue `type:bug` + `blocker` + `area:<libreria>`, con i passi per riprodurla.
2. Sposta in `Blocked` (sulla board) le epiche e i task che dipendono dalla libreria.
3. Crea `fix/<n>-<slug>` da `develop`. Prima il test di regressione che riproduce il difetto, poi la correzione.
4. PR `fix/*` → `develop`, merge, pubblicazione SNAPSHOT.
5. Ogni epica aperta fa merge di `develop` e riparte.

Se il difetto è in una versione già pubblicata, usa `hotfix/<n>-<slug>` da `main`: patch `X.Y.(Z+1)`, merge su `main`, poi su `develop`. Una versione pubblicata, anche solo in parte, non si ripubblica mai.

## Definition of Done

- [ ] Test scritti prima del codice (TDD) e verdi.
- [ ] `mvn clean verify` passa sul modulo toccato.
- [ ] Il diff contiene solo i file della issue.
- [ ] Nessun segreto (`.env`, credenziali) nel diff.
- [ ] Documentazione aggiornata se cambia un contratto o un comportamento.
- [ ] La PR contiene `Closes #n`.

## Gate di test

| Quando | Cosa | Strumento |
| --- | --- | --- |
| Ogni PR | build + unit test | `mvn clean verify`, JUnit 5, Mockito, AssertJ |
| Ogni PR e push in `develop`/`main` | analisi statica e copertura | SonarCloud con JaCoCo (job `verify` di `build.yml`); in locale `mvn-sonar.cmd` con `SONAR_TOKEN` |
| PR epica → `develop` | integrazione | Testcontainers (PostgreSQL, Keycloak) |
| Release PR | smoke | `docker compose up` + health check (actuator), Postman/Newman |
| Release PR | e2e | Postman collection con Newman (API), Playwright (console) |
| Release PR | carico | k6, con soglie su p95 ed error rate |
| Release PR | sicurezza | OWASP dependency-check (profilo `security-scan`), Trivy sulle immagini |

Finché la CI non esiste (milestone 1.4.0), i gate si eseguono in locale e l'esito va riportato nella PR.

## Release

`main` e `develop` sono protetti da un ruleset: ogni modifica passa da una PR con i check `verify` e `issue-link` verdi, solo merge commit, niente force push né cancellazione, nessuna eccezione. Anche i commit di versione passano quindi da una PR.

1. Release PR `develop` → `main`, gate superati, merge. Il workflow `snapshot.yml` pubblica `X.Y.0-SNAPSHOT` da solo.
2. A milestone conclusa (tutte le issue chiuse):
   - branch `release/X.Y.0` da `main` con `./mvn-version.ps1 -Version X.Y.0`, commit `Set version X.Y.0`, PR verso `main` e merge (la SNAPSHOT non parte: la versione non è `-SNAPSHOT`);
   - tag `vX.Y.0` su `main`, creato e pushato da una persona: il workflow `release.yml` controlla tag e versione, pubblica e crea la GitHub Release con le note generate (si possono riscrivere dopo);
   - chiusura della milestone;
   - branch da `develop` con il merge di `main` e `./mvn-version.ps1 -Version X.(Y+1).0-SNAPSHOT`, PR verso `develop` e merge.
3. Se un workflow di pubblicazione fallisce, il piano B è la skill `deploy-libs` (vedi [RELEASING.md](../../RELEASING.md)).

## Servizi

Ogni servizio (es. `identity-service`) è un repository a sé e segue lo stesso flusso, con milestone proprie. Consuma le librerie come dipendenze pubblicate, con `platform.version` fissata. Un servizio non si rilascia su una versione SNAPSHOT della platform.
