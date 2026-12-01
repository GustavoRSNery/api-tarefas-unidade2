#!/usr/bin/env bash
# Esteira de testes local (Linux/macOS/Git Bash). Roda com ou sem Postman.
#
#   ./scripts/testes.sh                 JUnit + colecao Postman (Postman CLI se houver, senao newman)
#   ./scripts/testes.sh --so-junit      apenas os testes JUnit
#   ./scripts/testes.sh --so-postman    apenas a colecao (sobe a API sozinho)
#   ./scripts/testes.sh --newman        forca o newman mesmo com o Postman CLI instalado
#
# Login no Postman: quando o Postman CLI esta instalado e voce ainda nao fez login,
# o script chama `postman login` e VOCE digita a credencial no proprio CLI.
# O script nao le, nao recebe por parametro e nao grava nenhuma credencial.
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RAIZ"

PORTA="${PORTA:-18080}"
COLECAO="docs/api-tarefas.postman_collection.json"
RELATORIOS="target/postman"
NEWMAN_VERSAO="6.2.1"

RODAR_JUNIT=1; RODAR_POSTMAN=1; FORCAR_NEWMAN=0
for arg in "$@"; do
  case "$arg" in
    --so-junit)   RODAR_POSTMAN=0 ;;
    --so-postman) RODAR_JUNIT=0 ;;
    --newman)     FORCAR_NEWMAN=1 ;;
    -h|--help)    sed -n '2,13p' "$0"; exit 0 ;;
    *) echo "Opcao desconhecida: $arg" >&2; exit 2 ;;
  esac
done

tem() { command -v "$1" >/dev/null 2>&1; }

# ---------- 1) JUnit ----------
if [ "$RODAR_JUNIT" = 1 ]; then
  echo "==> Testes JUnit (mvnw verify)"
  ./mvnw -B verify
fi
[ "$RODAR_POSTMAN" = 1 ] || { echo "==> Concluido (somente JUnit)"; exit 0; }

# ---------- 2) Deteccao do ferramental ----------
APP="nao encontrado"
if   [ -d "/Applications/Postman.app" ]; then APP="/Applications/Postman.app"
elif [ -n "${LOCALAPPDATA:-}" ] && [ -f "$LOCALAPPDATA/Postman/Postman.exe" ]; then APP="$LOCALAPPDATA/Postman/Postman.exe"
elif tem Postman; then APP="$(command -v Postman)"
elif [ -d "/opt/Postman" ] || [ -d "/snap/postman" ]; then APP="instalado (Linux)"
fi
echo "==> Postman app: $APP"

EXECUTOR=""
if [ "$FORCAR_NEWMAN" = 0 ] && tem postman && postman --version >/dev/null 2>&1; then
  EXECUTOR="postman-cli"; echo "==> Postman CLI: $(postman --version)"
elif tem npx; then
  EXECUTOR="newman"; echo "==> Postman CLI ausente (ou --newman): usando newman@$NEWMAN_VERSAO via npx"
else
  echo "==> Nem Postman CLI nem Node/npx encontrados: colecao Postman PULADA (JUnit ja cobre a API)."
  exit 0
fi

# ---------- 3) Sobe a API ----------
# Sempre reempacota (incremental): evita testar um jar velho de outro codigo.
echo "==> Empacotando a API"
./mvnw -B -q -DskipTests package
JAR="$(ls target/api-tarefas-*.jar | head -1)"
mkdir -p "$RELATORIOS"
echo "==> Subindo a API na porta $PORTA"
java -jar "$JAR" --server.port="$PORTA" > "$RELATORIOS/api.log" 2>&1 &
PID=$!
trap 'kill $PID 2>/dev/null || true' EXIT

for _ in $(seq 1 60); do
  if curl -fs -o /dev/null "http://127.0.0.1:$PORTA/api/tarefas"; then break; fi
  kill -0 $PID 2>/dev/null || { echo "A API nao subiu. Log:"; cat "$RELATORIOS/api.log"; exit 1; }
  sleep 1
done
curl -fs -o /dev/null "http://127.0.0.1:$PORTA/api/tarefas" || { echo "Timeout esperando a API"; exit 1; }

BASE="http://127.0.0.1:$PORTA"

# ---------- 4) Executa a colecao ----------
if [ "$EXECUTOR" = "postman-cli" ]; then
  # `postman collection run` exige sessao; se nao houver, o proprio CLI pede a credencial.
  if ! postman collection run "$COLECAO" --env-var "baseUrl=$BASE" \
        --reporters cli,junit --reporter-junit-export "$RELATORIOS/junit.xml"; then
    echo "==> Falhou com o Postman CLI. Se for falta de login, faca agora (credencial digitada por voce):"
    postman login
    postman collection run "$COLECAO" --env-var "baseUrl=$BASE" \
      --reporters cli,junit --reporter-junit-export "$RELATORIOS/junit.xml"
  fi
else
  npx --yes "newman@$NEWMAN_VERSAO" run "$COLECAO" --env-var "baseUrl=$BASE" \
    --reporters cli,junit --reporter-junit-export "$RELATORIOS/junit.xml"
fi

echo "==> Esteira concluida com sucesso. Relatorios em $RELATORIOS/"
