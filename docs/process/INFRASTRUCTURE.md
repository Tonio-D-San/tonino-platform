# Infrastruttura

Vincolo: budget zero. Si usano solo strumenti gratuiti o free tier senza scadenza.

## Scelte

| Esigenza | Scelta | Motivo | Alternative scartate |
| --- | --- | --- | --- |
| Tracking | GitHub Issues, Projects, Milestones | Gratis, collegato a branch e PR | Jira/Linear free: strumento separato, limiti del piano |
| CI/CD | GitHub Actions | Minuti illimitati sui repo pubblici, nessun server da gestire | Jenkins: richiede un host sempre acceso e manutenzione |
| Artefatti Maven | GitHub Packages | Già in uso (`distributionManagement` nel parent) | Maven Central: processo di pubblicazione più pesante |
| Immagini Docker | GHCR (`ghcr.io`) | Gratis per immagini pubbliche, stessa autenticazione di GitHub | Docker Hub: limiti di pull |
| Qualità | SonarCloud | Gratis per repo pubblici. Nessun server né compose: l'analisi parte dal plugin Maven in CI | SonarQube self-hosted, anche in compose: server e volumi da mantenere |
| Sicurezza dipendenze | OWASP dependency-check | Già nel profilo `security-scan` | — |
| Sicurezza immagini | Trivy | Open source, action ufficiale | — |
| Test di carico | k6 | Open source, script versionabili, gira in CI | JMeter: più pesante da mantenere |
| Test e2e | Newman (API), Playwright (console) | Gratis, girano in CI | — |
| Runtime attuale | Docker Compose in locale | Compose già presenti (`infr/proxy`, `services/identity-service`). `infr/` diventerà `infra/` (task E0.4) | — |
| Reverse proxy | Traefik | Routing tramite label Docker; in produzione HTTPS con Let's Encrypt | — |
| Email in sviluppo | Mailpit | Cattura in locale le email di Keycloak, senza invii reali | — |
| Kubernetes locale | k3d | k3s in Docker, leggero, identico all'hosting futuro | minikube: più risorse |

## Ambienti

| Ambiente | Dove | Quando |
| --- | --- | --- |
| dev | PC locale, Docker Compose | ora |
| ci | runner GitHub Actions, Compose e Testcontainers | dalla 1.4.0 |
| k8s locale | k3d | dalla 1.6.0 |
| hosting pubblico | da decidere | 1.6.0 |

## Hosting pubblico (decisione rinviata alla 1.6.0)

Candidato: **Oracle Cloud Always Free**. Una VM ARM fino a 4 core e 24 GB è gratuita senza scadenza, quindi può ospitare k3s con tutto lo stack. Esposizione con **Cloudflare Tunnel** (gratis, nessuna porta aperta).

Rischi da valutare: la registrazione richiede una carta (solo verifica); le istanze inattive possono essere recuperate da Oracle; la disponibilità di capacità ARM varia per regione.

## Segreti

- Mai nel repository: `.env` resta ignorato.
- In CI: GitHub Actions secrets (`GITHUB_TOKEN` per Packages e GHCR, `SONAR_TOKEN`).
- Su Kubernetes: Secret, eventualmente cifrati con Sealed Secrets (open source).
