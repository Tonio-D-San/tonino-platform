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
| Runtime | Docker Compose, in locale e sul NAS | Compose già presenti (`infra/proxy`, `services/identity-service`); sul NAS è già lo standard di nas-control | Kubernetes (k3s/k3d): con 2 core e 7,4 GB l'overhead toglie CPU e memoria alle app, e la complessità non serve per un solo host |
| Hosting | NAS di casa gestito da nas-control | Hardware già disponibile e acceso, pannello di controllo, SSO, alert e backup già presenti | Oracle Cloud Always Free: macchina da gestire a parte, carta per la verifica, istanze inattive recuperabili |
| Reverse proxy | Caddy, con un file di rotte per app | Già in produzione sul NAS (`tls internal` su `*.home.arpa`), Let's Encrypt automatico quando ci sarà un dominio, poca RAM, non richiede il socket Docker | Traefik: migrazione del NAS e accesso al socket Docker |
| Accesso privato | Tailscale (VPN) | Già attivo sul NAS, gratis, nessuna porta aperta sul router | — |
| Accesso pubblico | Tailscale Funnel (ora), Cloudflare Tunnel con dominio proprio (poi) | Gratis per la demo; un sidecar per ogni app pubblica, sostituibile da `cloudflared` senza toccare l'app | Porte aperte sul router |
| Email in sviluppo | Mailpit | Cattura in locale le email di Keycloak, senza invii reali | — |

## Ambienti

| Ambiente | Dove | Quando |
| --- | --- | --- |
| dev | PC locale, Docker Compose | ora |
| ci | runner GitHub Actions, Compose e Testcontainers | dalla 1.4.0 |
| NAS | NAS di casa (Debian 13, Pentium G3260 2 core, 7,4 GB RAM), Docker Compose, gestito da nas-control | dalla 1.6.0 |

## Hosting sul NAS

L'architettura completa è in `docs/home-platform.md` del repository [nas-control](https://github.com/Tonio-D-San/nas-control). In breve, per le app di questo repository:

- ogni servizio è un'app del catalogo di nas-control (`ops/apps/<app>/` con `compose.yml`, `Caddyfile`, `app.yaml`);
- le immagini arrivano da GHCR con tag fisso; il NAS le scarica (modello pull), la CI non si collega mai al NAS;
- un solo Keycloak sul NAS, con il realm `tonino` accanto al realm `nas`;
- `mem_limit` su ogni container e JVM con `-XX:MaxRAMPercentage`; nessuna build sul NAS (2 core): le immagini arrivano pronte da GHCR;
- esposizione `vpn` di default; le app della demo pubblica passano da un sidecar Tailscale Funnel.

## Segreti

- Mai nel repository: `.env` resta ignorato.
- In CI: GitHub Actions secrets (`GITHUB_TOKEN` per Packages e GHCR, `SONAR_TOKEN`).
- Sul NAS: `.env` non versionati accanto a ogni compose; in Git solo `.env.example`.
