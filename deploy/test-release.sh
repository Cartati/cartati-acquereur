#!/usr/bin/env bash
set -euo pipefail
workspace=$(mktemp -d)
trap 'rm -rf -- "$workspace"' EXIT
mkdir -p "$workspace/deploy" "$workspace/bin"
cp "$(dirname "$0")/release.sh" "$workspace/deploy"
cd "$workspace"
export PATH="$workspace/bin:$PATH"
cat > bin/docker <<'EOF'
#!/usr/bin/env bash
case "$2" in
  up) echo "$IMAGE_TAG" >> versions ;;
  exec) printf '{"version":"%s"}\n' "$IMAGE_TAG" ;;
esac
EOF
cat > bin/curl <<'EOF'
#!/usr/bin/env bash
if [[ "$IMAGE_TAG" == 2222222 ]]; then exit 1; fi
case "$*" in *health*) echo UP ;; *) printf 401 ;; esac
EOF
chmod +x bin/*
if deploy/release.sh latest; then exit 1; fi
deploy/release.sh 1111111
if deploy/release.sh 2222222; then exit 1; fi
[[ "$(cat .release/current)" == 1111111 ]]
[[ "$(paste -sd, versions)" == 1111111,2222222,1111111 ]]
echo 'Contrôle du retour arrière réussi.'
