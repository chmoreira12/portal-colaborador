#!/bin/bash

set -euo pipefail

readonly bootstrap_server='kafka:29092'
readonly topics_command='/opt/kafka/bin/kafka-topics.sh'

create_and_validate_topic() {
    local topic="$1"
    local retention_ms="$2"
    local description
    local retention_pattern="(^|[[:space:],])retention[.]ms=${retention_ms}([,[:space:]]|$)"

    "$topics_command" --bootstrap-server "$bootstrap_server" \
        --create --if-not-exists --topic "$topic" \
        --partitions 3 --replication-factor 1 \
        --config "retention.ms=${retention_ms}"

    description=$("$topics_command" --bootstrap-server "$bootstrap_server" \
        --describe --topic "$topic")
    printf '%s\n' "$description"

    # --if-not-exists does not validate the configuration of an existing topic.
    # Require explicit retention and check the replicas of every partition.
    if ! [[ "$description" =~ PartitionCount:[[:space:]]+3([[:space:]]|$) \
        && "$description" =~ ReplicationFactor:[[:space:]]+1([[:space:]]|$) \
        && "$description" =~ $retention_pattern ]] \
        || ! awk '
            /[[:space:]]Partition:/ {
                partitions++
                replicas = ""
                for (i = 1; i <= NF; i++) {
                    if ($i == "Replicas:") replicas = $(i + 1)
                }
                if (replicas !~ /^[0-9]+$/) invalid = 1
            }
            END { exit !(partitions == 3 && !invalid) }
        ' <<< "$description"; then
        printf 'Configuração incompatível em %s: esperado 3 partições, replicação 1 e retention.ms=%s explícito. Nenhuma configuração existente foi alterada.\n' \
            "$topic" "$retention_ms" >&2
        return 1
    fi

    printf 'Tópico validado: %s\n' "$topic"
}

create_and_validate_topic 'portal.pessoas.cadastro.v1' '604800000'
create_and_validate_topic 'portal.pessoas.cadastro.v1.dlt' '2592000000'

printf 'Inicialização dos tópicos concluída.\n'
