# Pruebas de rendimiento con k6

Script: `carga_catalogo.js`. Mide los flujos públicos de lectura del sistema
(catálogo paginado, detalle de propiedad, distritos y características). No
escribe en la base de datos, por lo que puede ejecutarse contra producción.

## Requisitos

Instalar k6: https://grafana.com/docs/k6/latest/set-up/install-k6/

- Windows: `winget install k6 --source winget`
- macOS: `brew install k6`

## Ejecución

Desde la raíz del repositorio:

```bash
# 1. Verificación rápida (1 usuario, 1 minuto)
k6 run -e PERFIL=humo pruebas/k6/carga_catalogo.js

# 2. Carga gradual hasta 30 usuarios virtuales (9 minutos)
k6 run --summary-export=pruebas/k6/resumen_carga.json pruebas/k6/carga_catalogo.js

# 3. Estrés hasta 100 usuarios virtuales (8 minutos)
k6 run -e PERFIL=estres --summary-export=pruebas/k6/resumen_estres.json pruebas/k6/carga_catalogo.js
```

Por defecto apunta a `https://sistema-gestion-inmobiliaria.onrender.com`.
Para un entorno local: `-e BASE_URL=http://localhost:8080`.

## Cómo leer el resultado

| Métrica de k6 | Indicador del SLA | Meta |
|---|---|---|
| `http_req_duration{medido:si}` p(95) | Tiempo de respuesta P95 | ≤ 600 ms |
| `http_req_failed{medido:si}` | Tasa de errores | ≤ 0.5 % |
| `checks{medido:si}` | Respuestas correctas | ≥ 99 % |
| `http_reqs{medido:si}` | Peticiones medidas (debe ser > 0) y solicitudes por segundo | Referencia |

Las métricas con la etiqueta `medido:si` excluyen el calentamiento de `setup()`.

Si un umbral no se cumple, k6 lo marca con ✗ y termina con código de salida 99.

Mientras corre la prueba, el tablero de Grafana («UTP - Observabilidad Proyecto
Final») muestra la CPU y el heap de la JVM, el tráfico y el P95 del lado del
servidor. Guardar capturas del tablero y del resumen de k6 como evidencia.

## Consideraciones

- Render (plan gratuito) suspende el servicio por inactividad. El script hace
  hasta 5 peticiones de calentamiento en `setup()` (límite total de 5 minutos)
  para no medir el arranque en frío; esas peticiones no cuentan en los umbrales.
- El umbral `http_reqs{medido:si}: count>0` hace fallar la prueba si no se
  ejecutó ninguna petición, para no dar por buena una corrida sin datos.
- La latencia medida incluye la red entre la máquina que ejecuta k6 y Render.
  Indicar en el informe desde dónde se ejecutó la prueba.
