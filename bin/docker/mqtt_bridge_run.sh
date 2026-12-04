#!/usr/bin/env bash
set +x

# Clean-up /tmp directory from files which might have remained from previous container restart
# We ignore any errors which might be caused by files injected by different agents which we do not have the rights to delete
rm -rfv /tmp/* || true

MYPATH="$(dirname "$0")"

# Generate and print the bridge config file
echo "MQTT Bridge configuration:"
tee /tmp/mqtt-bridge.properties < "$STRIMZI_HOME/config/application.properties" | sed \
  -e 's/password=.*/password=[hidden]/g' \
  -e 's/sasl.jaas.config=.*/sasl.jaas.config=[hidden]/g' \
  -e 's/ssl.keystore.key=.*/ssl.keystore.key=[hidden]/g' \
  -e 's/ssl.keystore.certificate.chain=.*/ssl.keystore.certificate.chain=[hidden]/g' \
  -e 's/ssl.truststore.certificates=.*/ssl.truststore.certificates=[hidden]/g' \
  -e 's/sasl.oauthbearer.client.credentials.client.secret=.*/sasl.oauthbearer.client.credentials.client.secret=[hidden]/g' \
  -e 's/sasl.oauthbearer.assertion.private.key.passphrase=.*/sasl.oauthbearer.assertion.private.key.passphrase=[hidden]/g' \
  -e 's/mqtt.ssl.key=.*/mqtt.ssl.key=[hidden]/g' \
  -e 's/mqtt.ssl.certificate=.*/mqtt.ssl.certificate=[hidden]/g'
echo ""

# Configure Memory
. "${MYPATH}"/dynamic_resources.sh

MAX_HEAP=$(get_heap_size)
if [ -n "$MAX_HEAP" ]; then
  echo "Configuring Java heap: -Xms${MAX_HEAP}m -Xmx${MAX_HEAP}m"
  export JAVA_OPTS="-Xms${MAX_HEAP}m -Xmx${MAX_HEAP}m $JAVA_OPTS"
fi

# Disable FIPS if needed
if [ "$FIPS_MODE" = "disabled" ]; then
    export JAVA_OPTS="${JAVA_OPTS} -Dredhat.crypto-policies=false"
fi

# starting MQTT Bridge with final configuration
exec /usr/bin/tini -s -w -e 143 -- "${MYPATH}"/../mqtt_bridge_run.sh --config-file=/tmp/mqtt-bridge.properties --mapping-rules="${STRIMZI_HOME}"/config/topic-mapping-rules.json "$@"
