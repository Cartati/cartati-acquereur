#!/usr/bin/env bash
set -euo pipefail
# Depuis le répertoire approuvé du serveur. Aucun secret sur la ligne de commande.
cd "$(dirname "$0")/.."
[[ "${1:-}" =~ ^[0-9a-f]{7}$ ]] || { echo "Révision invalide" >&2; exit 2; }
install -d -m 700 .release
exec 9>.release/lock
flock -n 9 || exit 3
previous=""
if [[ -s .release/current ]]; then
  read -r previous < .release/current
  [[ "$previous" =~ ^[0-9a-f]{7}$ ]] || exit 2
fi

activate() {
  export IMAGE_TAG="$1"
  docker compose config --quiet || return 1
  docker compose pull --quiet || return 1
  docker compose up -d --no-build --wait --wait-timeout 150 || return 1
  docker compose exec -T acquereur-service wget -qO- http://127.0.0.1:8083/actuator/info |
    grep -Fq "\"version\":\"$IMAGE_TAG\"" || return 1
  curl -fsS --max-time 5 http://127.0.0.1:4200/health | grep -Fq UP || return 1
  local code
  code="$(curl -sS -o /dev/null --max-time 15 -w '%{http_code}' http://127.0.0.1:4200/api/acquereur/v1/produits)" || return 1
  [[ "$code" == "401" ]]
}

if activate "$1"; then
  printf '%s\n' "$1" > .release/current.new
  mv .release/current.new .release/current
else
  echo "Échec des contrôles pour $1" >&2
  if [[ -n "$previous" && "$previous" != "$1" ]]; then
    echo "Retour à $previous" >&2
    activate "$previous" || { echo "Intervention nécessaire" >&2; exit 4; }
  fi
  exit 1
fi
