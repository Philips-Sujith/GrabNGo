#!/bin/sh
set -e

TRUSTSTORE_ARGS=""
CA_FILE=""

if [ -n "${TIDB_CA_CERT:-}" ]; then
  CA_FILE="/tmp/tidb-ca-env.pem"
  printf '%s\n' "$TIDB_CA_CERT" > "$CA_FILE"
elif [ -n "${TIDB_CA_CERT_FILE:-}" ] && [ -f "$TIDB_CA_CERT_FILE" ]; then
  CA_FILE="$TIDB_CA_CERT_FILE"
fi

if [ -n "$CA_FILE" ] && [ -s "$CA_FILE" ]; then
  TRUSTSTORE_PATH="/tmp/tidb-truststore.jks"
  DEFAULT_CACERTS="${JAVA_HOME}/lib/security/cacerts"
  cp "$DEFAULT_CACERTS" "$TRUSTSTORE_PATH"
  chmod 600 "$TRUSTSTORE_PATH"
  keytool -importcert -noprompt -trustcacerts \
    -alias tidb-cloud-ca \
    -file "$CA_FILE" \
    -keystore "$TRUSTSTORE_PATH" \
    -storepass changeit >/dev/null 2>&1 || {
      echo "ERROR: Failed to import TiDB CA certificate from ${CA_FILE}" >&2
      exit 1
    }
  TRUSTSTORE_ARGS="-Djavax.net.ssl.trustStore=${TRUSTSTORE_PATH} -Djavax.net.ssl.trustStorePassword=changeit"
  echo "Loaded custom TiDB CA certificate into JVM truststore."
fi

echo "Starting GrabNGo backend on port ${PORT:-8080} (profile=${SPRING_PROFILES_ACTIVE:-default})"
exec java -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom $TRUSTSTORE_ARGS -jar /app/app.jar
