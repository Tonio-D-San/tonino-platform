$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot

# Prima esecuzione: genera il grafo senza LLM
if (-not (Test-Path "graphify-out/graph.json")) {
    graphify extract . --code-only

    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}
else {
    # Esecuzioni successive: aggiornamento incrementale
    graphify update .

    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}

# Genera la visualizzazione HTML
graphify export html