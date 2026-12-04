#!/usr/bin/env bash
set -euo pipefail
export MSYS_NO_PATHCONV=1 MSYS2_ARG_CONV_EXCL="*"

BACKEND_DIR="$(cd "$(dirname "$0")/.." && (pwd -W 2>/dev/null || pwd))"
CERT_DIR="$BACKEND_DIR/certs"
PFX_PATH="$CERT_DIR/efficiency-api.pfx"
ANDROID_CERT_PATH="$BACKEND_DIR/../efficiency-ui/app/src/main/res/raw/efficiency_api.crt"
API_PROJECT="$BACKEND_DIR/src/Efficiency.Api"

SUBJECT_ALT_NAMES="DNS:localhost,IP:127.0.0.1,IP:10.0.2.2"
for ip in "$@"; do
  SUBJECT_ALT_NAMES="$SUBJECT_ALT_NAMES,IP:$ip"
done

WORK_DIR="$CERT_DIR/tmp-$$"
mkdir -p "$WORK_DIR"
trap 'rm -rf "$WORK_DIR"' EXIT

openssl req -x509 -newkey rsa:2048 -sha256 -days 365 -nodes \
  -keyout "$WORK_DIR/key.pem" -out "$WORK_DIR/cert.pem" \
  -subj "/CN=Efficiency API (dev)" \
  -addext "subjectAltName=$SUBJECT_ALT_NAMES" \
  -addext "basicConstraints=critical,CA:FALSE" \
  -addext "keyUsage=critical,digitalSignature,keyEncipherment" \
  -addext "extendedKeyUsage=serverAuth"

PASSWORD="$(openssl rand -hex 24)"
mkdir -p "$(dirname "$ANDROID_CERT_PATH")"
openssl pkcs12 -export -out "$PFX_PATH" \
  -inkey "$WORK_DIR/key.pem" -in "$WORK_DIR/cert.pem" -passout "pass:$PASSWORD"
cp "$WORK_DIR/cert.pem" "$ANDROID_CERT_PATH"

dotnet user-secrets set "Kestrel:Certificates:Default:Password" "$PASSWORD" --project "$API_PROJECT" > /dev/null

echo "Certificate valid for: $SUBJECT_ALT_NAMES"
echo "Backend key:           $PFX_PATH (not committed)"
echo "Android certificate:   $ANDROID_CERT_PATH"
echo "Rebuild the Android app so it picks up the new certificate."
