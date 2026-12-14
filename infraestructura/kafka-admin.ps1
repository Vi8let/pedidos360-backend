# =============================================================================
# Script de Infraestructura para Administración Replicable de Kafka (Indicador 9)
# Compatible con confluentinc/cp-kafka (comandos kafka-topics, kafka-configs,
# kafka-consumer-groups en /usr/bin).
# Permite crear, listar, describir, modificar particiones/configuraciones,
# eliminar tópicos y auditar consumer groups.
# =============================================================================
param (
    [Parameter(Mandatory=$true)]
    [ValidateSet(
        "crear-topico",
        "listar-topicos",
        "describir-topico",
        "modificar-particiones",
        "modificar-config",
        "eliminar-topico",
        "listar-grupos",
        "describir-grupo"
    )]
    [string]$Accion,

    [Parameter(Mandatory=$false)]
    [string]$Topico,

    [Parameter(Mandatory=$false)]
    [int]$Particiones = 3,

    [Parameter(Mandatory=$false)]
    [int]$Replicas = 3,

    [Parameter(Mandatory=$false)]
    [string]$ConfigClave = "retention.ms",

    [Parameter(Mandatory=$false)]
    [string]$ConfigValor = "604800000",

    [Parameter(Mandatory=$false)]
    [string]$Grupo = "pedidos360-analitica-group",

    [Parameter(Mandatory=$false)]
    [string]$Contenedor = "pedidos360-kafka1",

    [Parameter(Mandatory=$false)]
    [string]$Bootstrap = "kafka1:9092,kafka2:9092,kafka3:9092"
)

Write-Host "=== GESTIÓN DE INFRAESTRUCTURA KAFKA: $Accion ===" -ForegroundColor Cyan

switch ($Accion) {
    "crear-topico" {
        if (-not $Topico) { Write-Error "Debe especificar -Topico"; exit 1 }
        Write-Host "Creando tópico '$Topico' con $Particiones particiones y replicación $Replicas..." -ForegroundColor Yellow
        docker exec $Contenedor kafka-topics `
            --bootstrap-server $Bootstrap `
            --create --if-not-exists `
            --topic $Topico `
            --partitions $Particiones `
            --replication-factor $Replicas `
            --config retention.ms=604800000 `
            --config cleanup.policy=delete
    }

    "listar-topicos" {
        Write-Host "Listando tópicos en el clúster Kafka..." -ForegroundColor Green
        docker exec $Contenedor kafka-topics `
            --bootstrap-server $Bootstrap `
            --list
    }

    "describir-topico" {
        if (-not $Topico) { Write-Error "Debe especificar -Topico"; exit 1 }
        Write-Host "Describiendo particiones, réplicas y configuraciones del tópico '$Topico'..." -ForegroundColor Green
        docker exec $Contenedor kafka-topics `
            --bootstrap-server $Bootstrap `
            --describe `
            --topic $Topico
        docker exec $Contenedor kafka-configs `
            --bootstrap-server $Bootstrap `
            --entity-type topics `
            --entity-name $Topico `
            --describe
    }

    "modificar-particiones" {
        if (-not $Topico) { Write-Error "Debe especificar -Topico"; exit 1 }
        Write-Host "Incrementando particiones del tópico '$Topico' a $Particiones..." -ForegroundColor Yellow
        docker exec $Contenedor kafka-topics `
            --bootstrap-server $Bootstrap `
            --alter `
            --topic $Topico `
            --partitions $Particiones
    }

    "modificar-config" {
        if (-not $Topico) { Write-Error "Debe especificar -Topico"; exit 1 }
        Write-Host "Actualizando configuración '$ConfigClave=$ConfigValor' del tópico '$Topico'..." -ForegroundColor Yellow
        docker exec $Contenedor kafka-configs `
            --bootstrap-server $Bootstrap `
            --entity-type topics `
            --entity-name $Topico `
            --alter `
            --add-config "$ConfigClave=$ConfigValor"
    }

    "eliminar-topico" {
        if (-not $Topico) { Write-Error "Debe especificar -Topico"; exit 1 }
        Write-Host "Eliminando tópico '$Topico'..." -ForegroundColor Red
        docker exec $Contenedor kafka-topics `
            --bootstrap-server $Bootstrap `
            --delete `
            --topic $Topico
    }

    "listar-grupos" {
        Write-Host "Listando Consumer Groups activos en Kafka..." -ForegroundColor Green
        docker exec $Contenedor kafka-consumer-groups `
            --bootstrap-server $Bootstrap `
            --list
    }

    "describir-grupo" {
        Write-Host "Describiendo estado, offsets y miembros del grupo '$Grupo'..." -ForegroundColor Green
        docker exec $Contenedor kafka-consumer-groups `
            --bootstrap-server $Bootstrap `
            --describe `
            --group $Grupo
    }
}
