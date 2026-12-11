#!/usr/bin/env bash
set -euo pipefail
# Only synthetic fixture files are ever sent to the isolated scratch build.
repo=$(cd "$(dirname "$0")/.." && pwd)
workspace=$(mktemp -d)
trap 'rm -rf "$workspace"' EXIT
context="$workspace/context"
output="$workspace/output"
mkdir -p "$context"
cp "$repo/.dockerignore" "$context/.dockerignore"
public=(pom.xml src/main/java/Example.java frontend/public/icon.svg frontend/src/App.jsx src/main/codex/fixture.json)
private=(src/main/.c03-private/state.json frontend/public/.c03-private/key.txt src/main/test.http src/main/application-local.yml src/main/private.env frontend/public/.env.local src/main/root.key frontend/public/root.p12 src/main/root.pfx frontend/public/private.pem frontend/public/ROOT.PEM src/main/ROOT.KEY frontend/public/ROOT.P12 src/main/ROOT.PFX src/main/.C03-PRIVATE/state.json src/main/PRIVATE.ENV src/main/TEST.HTTP src/main/APPLICATION-LOCAL.YML frontend/public/.ENV.local src/main/.CODEX/config.json frontend/public/.codex src/main/.env.dir/fixture.json src/main/cache.PEM/fixture.json frontend/src/test.http/fixture.json frontend/src/application-local.yml/fixture.json frontend/src/cache.env/fixture.json frontend/src/.C03-PRIVATE)
for path in "${public[@]}" "${private[@]}"; do
    mkdir -p "$(dirname "$context/$path")"
    printf '%s\n' 'synthetic fixture only' > "$context/$path"
done
printf 'FROM scratch\nCOPY . /context/\n' > "$context/Dockerfile"
DOCKER_BUILDKIT=1 docker build --network=none --output "type=local,dest=$output" "$context"
for path in "${public[@]}"; do test -f "$output/context/$path"; done
for path in "${private[@]}"; do test ! -e "$output/context/$path"; done
printf 'PASS: %s public and %s private synthetic Docker context paths\n' "${#public[@]}" "${#private[@]}"
