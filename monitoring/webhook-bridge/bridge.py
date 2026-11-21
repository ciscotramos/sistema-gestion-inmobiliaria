#!/usr/bin/env python3
"""
Webhook Bridge: Prometheus Alertmanager -> Sistema ITIL Century 21 + Discord Webhook.
Persistencia transaccional en SQLite (/data/incidents.db) para correlación por
fingerprint, deduplicación idempotente y cola de reintentos ante caída del backend.
"""

import datetime
import hmac
import http.server
import json
import logging
import os
import sqlite3
import sys
import threading
import time
import urllib.error
import urllib.request

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] [webhook-bridge] %(message)s",
    stream=sys.stdout,
)
log = logging.getLogger("webhook-bridge")

LISTEN_HOST = os.environ.get("BRIDGE_LISTEN_HOST", "127.0.0.1")
LISTEN_PORT = int(os.environ.get("BRIDGE_LISTEN_PORT", "9095"))
DB_PATH = os.environ.get("BRIDGE_DB_PATH", "/data/incidents.db")
OUTBOX_PATH = os.environ.get("BRIDGE_OUTBOX_PATH", "/data/discord_outbox.jsonl")

BACKEND_BASE_URL = os.environ.get("ITIL_BACKEND_URL", "http://127.0.0.1:8080").rstrip("/")
ITIL_SERVICE_EMAIL = os.environ.get("ITIL_SERVICE_EMAIL", "")
ITIL_SERVICE_PASSWORD = os.environ.get("ITIL_SERVICE_PASSWORD", "")
WEBHOOK_BRIDGE_TOKEN = os.environ.get("WEBHOOK_BRIDGE_TOKEN", "")
DISCORD_WEBHOOK_URL = os.environ.get("DISCORD_WEBHOOK_URL", "").strip()

RETRY_INTERVAL_SECONDS = int(os.environ.get("BRIDGE_RETRY_SECONDS", "4"))
DEFAULT_ADMIN_ASSIGNEE_ID = int(os.environ.get("ITIL_DEFAULT_ASSIGNEE_ID", "1"))
ESTADO_ABIERTO_ID = 1
ESTADO_RESUELTO_ID = 4

db_lock = threading.Lock()


def utc_now_iso() -> str:
    return datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def get_db_connection() -> sqlite3.Connection:
    os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)
    conn = sqlite3.connect(DB_PATH, timeout=15.0)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA journal_mode=WAL;")
    return conn


def init_db() -> None:
    with db_lock:
        conn = get_db_connection()
        try:
            conn.execute(
                """
                CREATE TABLE IF NOT EXISTS alert_incidents (
                    fingerprint TEXT PRIMARY KEY,
                    alertname TEXT NOT NULL,
                    severity TEXT NOT NULL,
                    priority_id INTEGER NOT NULL,
                    tipo_incidente TEXT NOT NULL,
                    service TEXT,
                    instance TEXT,
                    summary TEXT,
                    description TEXT,
                    alert_status TEXT NOT NULL,
                    starts_at TEXT,
                    ends_at TEXT,
                    ticket_id INTEGER,
                    ticket_codigo TEXT,
                    sync_state TEXT NOT NULL,
                    retry_count INTEGER NOT NULL DEFAULT 0,
                    last_error TEXT,
                    notified_firing INTEGER NOT NULL DEFAULT 0,
                    notified_ticket INTEGER NOT NULL DEFAULT 0,
                    notified_resolved INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                );
                """
            )
            conn.execute(
                """
                CREATE TABLE IF NOT EXISTS notification_log (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    fingerprint TEXT NOT NULL,
                    alertname TEXT NOT NULL,
                    event_type TEXT NOT NULL,
                    channel TEXT NOT NULL,
                    delivery_status TEXT NOT NULL,
                    ticket_codigo TEXT,
                    payload_json TEXT NOT NULL,
                    created_at TEXT NOT NULL
                );
                """
            )
            conn.commit()
        finally:
            conn.close()
    log.info("SQLite persistent store initialized at %s", DB_PATH)


def map_alert_title(alertname: str, summary: str) -> str:
    if alertname == "Century21BackendDown":
        return "Caída del backend Century 21"
    if summary:
        return summary[:200]
    return f"Alerta automática Prometheus: {alertname}"[:200]


def map_priority_id(labels: dict) -> int:
    raw = str(labels.get("priority_id", "")).strip()
    if raw.isdigit() and int(raw) in (1, 2, 3, 4):
        return int(raw)
    sev = str(labels.get("severity", "warning")).lower()
    return 1 if sev == "critical" else 2


def map_tipo_incidente(labels: dict) -> str:
    allowed = {"Software", "Base de Datos", "Red/Conectividad", "Seguridad", "Operativo"}
    raw = str(labels.get("tipo_incidente", "Software")).strip()
    return raw if raw in allowed else "Software"


def build_ticket_description(row: sqlite3.Row) -> str:
    return (
        "Incidente crítico registrado automáticamente por el sistema de monitoreo.\n"
        f"- Origen: Monitoreo automático (Prometheus / Alertmanager)\n"
        f"- Alerta: {row['alertname']}\n"
        f"- Severidad: {row['severity']} (Prioridad ITIL: P{row['priority_id']} - "
        f"{'Crítica' if row['priority_id'] == 1 else 'Alta'})\n"
        f"- Servicio afectado: {row['service'] or 'century21-backend'}\n"
        f"- Instancia: {row['instance'] or '127.0.0.1:8080'}\n"
        f"- Momento de detección: {row['starts_at']}\n"
        f"- Resumen técnico: {row['summary'] or row['description'] or 'Sin resumen adicional'}\n"
        f"- Detalle: {row['description'] or 'Evaluación automática de regla PromQL'}\n"
        f"- Fingerprint: {row['fingerprint']}"
    )


def send_external_notification(row: dict, event_type: str) -> None:
    """
    Construye y envía (o registra en outbox preparado si DISCORD_WEBHOOK_URL no está definido)
    la notificación externa a Discord para activación y recuperación del incidente.
    """
    alertname = row["alertname"]
    severity = row["severity"]
    priority_label = f"P{row['priority_id']} - {'Crítica' if int(row['priority_id']) == 1 else 'Alta'}"
    service_str = f"{row.get('service') or 'century21-backend'} ({row.get('instance') or '127.0.0.1:8080'})"
    ticket_codigo = row.get("ticket_codigo") or "PENDIENTE (En cola de reintento ITIL)"
    timestamp_now = utc_now_iso()

    if event_type == "RESOLVED":
        title = f"✅ [RECUPERADO / RESUELTO] {alertname} — Backend Century 21 Operativo"
        color = 0x10B981
        desc = (
            f"El backend Century 21 (**{service_str}**) volvió a funcionar con normalidad y el incidente "
            f"con ticket ITIL **{ticket_codigo}** fue actualizado automáticamente a estado **Resuelto**."
        )
        moment = row.get("ends_at") or timestamp_now
    elif event_type == "TICKET_CREATED":
        title = f"🚨 [INCIDENTE P1 / TICKET CREADO] {alertname}"
        color = 0xDC2626
        desc = (
            f"Se creó automáticamente el ticket **{ticket_codigo}** en el módulo ITIL "
            f"de Century 21 para la alerta crítica **{alertname}**."
        )
        moment = row.get("starts_at") or timestamp_now
    else:
        title = f"🔥 [ALERTA ACTIVA / CAÍDA DETECTADA] {alertname}"
        color = 0xDC2626
        desc = row.get("description") or row.get("summary") or "Incidente crítico detectado por Prometheus."
        moment = row.get("starts_at") or timestamp_now

    discord_payload = {
        "username": "Century 21 ITIL Monitor",
        "content": (
            f"**[{event_type}]** Alerta `{alertname}` | Prioridad: **{priority_label}** | "
            f"Ticket ITIL: `{ticket_codigo}`"
        ),
        "embeds": [
            {
                "title": title,
                "description": desc,
                "color": color,
                "fields": [
                    {"name": "Alerta", "value": alertname, "inline": True},
                    {"name": "Severidad", "value": severity.upper(), "inline": True},
                    {"name": "Prioridad", "value": priority_label, "inline": True},
                    {"name": "Servicio Afectado", "value": service_str, "inline": True},
                    {"name": "Código Ticket ITIL", "value": str(ticket_codigo), "inline": True},
                    {"name": "Fingerprint", "value": str(row["fingerprint"]), "inline": True},
                    {"name": "Fecha y Hora", "value": str(moment), "inline": False},
                    {
                        "name": "Descripción del Incidente",
                        "value": str(row.get("description") or row.get("summary") or "Sin descripción"),
                        "inline": False,
                    },
                ],
                "timestamp": timestamp_now,
            }
        ],
    }

    payload_str = json.dumps(discord_payload, ensure_ascii=False)
    delivery_status = "PREPARED_AWAITING_DISCORD_WEBHOOK_URL"

    if DISCORD_WEBHOOK_URL and DISCORD_WEBHOOK_URL.startswith("https://"):
        try:
            req = urllib.request.Request(
                DISCORD_WEBHOOK_URL,
                data=payload_str.encode("utf-8"),
                headers={"Content-Type": "application/json", "User-Agent": "Century21-ITIL-Bridge/1.0"},
                method="POST",
            )
            with urllib.request.urlopen(req, timeout=8) as resp:
                delivery_status = f"SENT_HTTP_{resp.status}"
                log.info(
                    "Notificación Discord enviada exitosamente (HTTP %d): event=%s alert=%s ticket=%s",
                    resp.status,
                    event_type,
                    alertname,
                    ticket_codigo,
                )
        except urllib.error.HTTPError as exc:
            delivery_status = f"FAILED_HTTP_{exc.code}"
            log.warning(
                "Error HTTP al enviar notificación Discord (%s): status=%d",
                event_type,
                exc.code,
            )
        except Exception as exc:
            delivery_status = f"FAILED: {type(exc).__name__}"
            log.warning("Error al enviar notificación Discord (%s): %s", event_type, type(exc).__name__)
    else:
        log.info(
            "Notificación Discord preparada y registrada en outbox (DISCORD_WEBHOOK_URL no configurado): "
            "event=%s alert=%s severity=%s priority=%s ticket=%s",
            event_type,
            alertname,
            severity,
            priority_label,
            ticket_codigo,
        )

    os.makedirs(os.path.dirname(OUTBOX_PATH), exist_ok=True)
    with open(OUTBOX_PATH, "a", encoding="utf-8") as f:
        f.write(
            json.dumps(
                {
                    "created_at": timestamp_now,
                    "event_type": event_type,
                    "delivery_status": delivery_status,
                    "fingerprint": row["fingerprint"],
                    "ticket_codigo": ticket_codigo,
                    "discord_payload": discord_payload,
                },
                ensure_ascii=False,
            )
            + "\n"
        )

    conn = get_db_connection()
    try:
        conn.execute(
            """
            INSERT INTO notification_log (
                fingerprint, alertname, event_type, channel,
                delivery_status, ticket_codigo, payload_json, created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                row["fingerprint"],
                alertname,
                event_type,
                "DISCORD_WEBHOOK",
                delivery_status,
                str(ticket_codigo),
                payload_str,
                timestamp_now,
            ),
        )
        conn.commit()
    finally:
        conn.close()


def backend_login() -> str:
    """Autentica contra POST /api/auth/login y devuelve el JWT sin registrarlo en logs."""
    if not ITIL_SERVICE_EMAIL or not ITIL_SERVICE_PASSWORD:
        raise RuntimeError("Credenciales ITIL_SERVICE_EMAIL / ITIL_SERVICE_PASSWORD no configuradas")

    body = json.dumps({"email": ITIL_SERVICE_EMAIL, "password": ITIL_SERVICE_PASSWORD}).encode("utf-8")
    req = urllib.request.Request(
        f"{BACKEND_BASE_URL}/api/auth/login",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        data = json.loads(resp.read().decode("utf-8"))
        token = data.get("token")
        if not token:
            raise RuntimeError("Respuesta de /api/auth/login sin token JWT")
        return token


def find_existing_open_ticket_by_fingerprint(jwt_token: str, fingerprint: str) -> dict | None:
    """
    Consulta GET /api/tickets para verificar si ya existe un ticket abierto o en proceso
    asociado al mismo fingerprint, evitando duplicados incluso tras reinicios.
    """
    req = urllib.request.Request(
        f"{BACKEND_BASE_URL}/api/tickets?page=0&size=50&sortBy=creadoEn&sortDir=desc",
        headers={"Authorization": f"Bearer {jwt_token}", "Accept": "application/json"},
        method="GET",
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        page = json.loads(resp.read().decode("utf-8"))
        for t in page.get("content", []):
            desc = t.get("descripcion") or ""
            estado = (t.get("estadoNombre") or "").strip()
            if f"Fingerprint: {fingerprint}" in desc and estado not in ("Resuelto", "Cerrado"):
                return t
    return None


def create_itil_ticket(jwt_token: str, row: sqlite3.Row) -> dict:
    """
    Crea el ticket en POST /api/tickets y asigna el responsable en PUT /api/tickets/{id}
    conservando el estado inicial 'Abierto' (estadoId=1).
    """
    existing = find_existing_open_ticket_by_fingerprint(jwt_token, row["fingerprint"])
    if existing:
        log.info(
            "Ticket existente detectado en backend para fingerprint=%s: id=%s codigo=%s",
            row["fingerprint"],
            existing["id"],
            existing["codigo"],
        )
        return existing

    create_payload = {
        "titulo": map_alert_title(row["alertname"], row["summary"]),
        "descripcion": build_ticket_description(row),
        "tipoIncidente": row["tipo_incidente"],
        "prioridadId": int(row["priority_id"]),
    }
    req = urllib.request.Request(
        f"{BACKEND_BASE_URL}/api/tickets",
        data=json.dumps(create_payload, ensure_ascii=False).encode("utf-8"),
        headers={"Authorization": f"Bearer {jwt_token}", "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        created = json.loads(resp.read().decode("utf-8"))

    ticket_id = created["id"]
    assign_payload = {
        "estadoId": ESTADO_ABIERTO_ID,
        "usuarioAsignadoId": DEFAULT_ADMIN_ASSIGNEE_ID,
    }
    req_assign = urllib.request.Request(
        f"{BACKEND_BASE_URL}/api/tickets/{ticket_id}",
        data=json.dumps(assign_payload).encode("utf-8"),
        headers={"Authorization": f"Bearer {jwt_token}", "Content-Type": "application/json"},
        method="PUT",
    )
    with urllib.request.urlopen(req_assign, timeout=5) as resp_assign:
        assigned = json.loads(resp_assign.read().decode("utf-8"))

    return assigned


def resolve_itil_ticket(jwt_token: str, ticket_id: int, row: sqlite3.Row) -> dict:
    """Actualiza el ticket a estado Resuelto (estadoId=4) mediante PUT /api/tickets/{id}."""
    ends_at = row["ends_at"] or utc_now_iso()
    resolucion_msg = (
        f"Resolución automática por recuperación confirmada en Prometheus y Alertmanager.\n"
        f"- Servicio restaurado: {row['service'] or 'century21-backend'} ({row['instance'] or '127.0.0.1:8080'})\n"
        f"- Alerta resuelta: {row['alertname']}\n"
        f"- Fingerprint: {row['fingerprint']}\n"
        f"- Fecha/hora de recuperación (UTC): {ends_at}"
    )
    update_payload = {
        "estadoId": ESTADO_RESUELTO_ID,
        "usuarioAsignadoId": DEFAULT_ADMIN_ASSIGNEE_ID,
        "resolucion": resolucion_msg,
    }
    req = urllib.request.Request(
        f"{BACKEND_BASE_URL}/api/tickets/{ticket_id}",
        data=json.dumps(update_payload, ensure_ascii=False).encode("utf-8"),
        headers={"Authorization": f"Bearer {jwt_token}", "Content-Type": "application/json"},
        method="PUT",
    )
    with urllib.request.urlopen(req, timeout=5) as resp:
        return json.loads(resp.read().decode("utf-8"))


def process_pending_incidents() -> None:
    """
    Sincroniza con el backend ITIL todos los incidentes en estado PENDING_CREATE o PENDING_RESOLVE.
    Si el backend está caído, incrementa retry_count y conserva el incidente en SQLite.
    """
    with db_lock:
        conn = get_db_connection()
        try:
            rows = conn.execute(
                """
                SELECT * FROM alert_incidents
                WHERE sync_state IN ('PENDING_CREATE', 'PENDING_RESOLVE')
                ORDER BY updated_at ASC
                """
            ).fetchall()
        finally:
            conn.close()

    if not rows:
        return

    try:
        jwt_token = backend_login()
    except Exception as exc:
        err_msg = f"Backend ITIL no disponible ({type(exc).__name__}: {exc})"
        with db_lock:
            conn = get_db_connection()
            try:
                for row in rows:
                    new_retry = int(row["retry_count"]) + 1
                    conn.execute(
                        """
                        UPDATE alert_incidents
                        SET retry_count = ?, last_error = ?, updated_at = ?
                        WHERE fingerprint = ?
                        """,
                        (new_retry, err_msg, utc_now_iso(), row["fingerprint"]),
                    )
                    log.warning(
                        "[RETRY #%d] Backend :8080 inalcanzable para fingerprint=%s (state=%s). "
                        "Incidente persistido en SQLite para reintento automático.",
                        new_retry,
                        row["fingerprint"],
                        row["sync_state"],
                    )
                conn.commit()
            finally:
                conn.close()
        return

    for row in rows:
        fp = row["fingerprint"]
        try:
            ticket_id = row["ticket_id"]
            ticket_codigo = row["ticket_codigo"]

            # Paso 1: Si aún no tiene ticket creado en ITIL, crearlo primero
            if not ticket_id:
                created_ticket = create_itil_ticket(jwt_token, row)
                ticket_id = created_ticket["id"]
                ticket_codigo = created_ticket["codigo"]
                now = utc_now_iso()

                with db_lock:
                    conn = get_db_connection()
                    try:
                        next_state = (
                            "PENDING_RESOLVE" if row["alert_status"] == "resolved" else "OPEN_CREATED"
                        )
                        conn.execute(
                            """
                            UPDATE alert_incidents
                            SET ticket_id = ?, ticket_codigo = ?, sync_state = ?,
                                last_error = NULL, notified_ticket = 1, updated_at = ?
                            WHERE fingerprint = ?
                            """,
                            (ticket_id, ticket_codigo, next_state, now, fp),
                        )
                        conn.commit()
                        updated_row = dict(
                            conn.execute(
                                "SELECT * FROM alert_incidents WHERE fingerprint = ?", (fp,)
                            ).fetchone()
                        )
                    finally:
                        conn.close()

                log.info(
                    "✅ Ticket ITIL P%d creado automáticamente: codigo=%s (id=%s) para alerta=%s fingerprint=%s",
                    row["priority_id"],
                    ticket_codigo,
                    ticket_id,
                    row["alertname"],
                    fp,
                )
                send_external_notification(updated_row, "TICKET_CREATED")

            # Paso 2: Si la alerta ya está en estado resolved, actualizar el ticket a Resuelto (estadoId=4)
            with db_lock:
                conn = get_db_connection()
                try:
                    current_row = conn.execute(
                        "SELECT * FROM alert_incidents WHERE fingerprint = ?", (fp,)
                    ).fetchone()
                finally:
                    conn.close()

            if current_row and current_row["sync_state"] == "PENDING_RESOLVE" and current_row["ticket_id"]:
                resolved_ticket = resolve_itil_ticket(jwt_token, int(current_row["ticket_id"]), current_row)
                now = utc_now_iso()
                with db_lock:
                    conn = get_db_connection()
                    try:
                        conn.execute(
                            """
                            UPDATE alert_incidents
                            SET sync_state = 'RESOLVED', last_error = NULL,
                                notified_resolved = 1, updated_at = ?
                            WHERE fingerprint = ?
                            """,
                            (now, fp),
                        )
                        conn.commit()
                        final_row = dict(
                            conn.execute(
                                "SELECT * FROM alert_incidents WHERE fingerprint = ?", (fp,)
                            ).fetchone()
                        )
                    finally:
                        conn.close()

                log.info(
                    "✅ Ticket ITIL actualizado automáticamente a '%s' (id=%s, codigo=%s) para fingerprint=%s",
                    resolved_ticket.get("estadoNombre", "Resuelto"),
                    current_row["ticket_id"],
                    current_row["ticket_codigo"],
                    fp,
                )
                send_external_notification(final_row, "RESOLVED")

        except Exception as exc:
            err_msg = f"{type(exc).__name__}: {exc}"
            with db_lock:
                conn = get_db_connection()
                try:
                    new_retry = int(row["retry_count"]) + 1
                    conn.execute(
                        """
                        UPDATE alert_incidents
                        SET retry_count = ?, last_error = ?, updated_at = ?
                        WHERE fingerprint = ?
                        """,
                        (new_retry, err_msg, utc_now_iso(), fp),
                    )
                    conn.commit()
                finally:
                    conn.close()
            log.warning(
                "Error procesando incidente fingerprint=%s (reintento #%d): %s",
                fp,
                new_retry,
                err_msg,
            )


def handle_alertmanager_payload(payload: dict) -> dict:
    alerts = payload.get("alerts", [])
    processed = []

    for alert in alerts:
        status = str(alert.get("status", "firing")).lower()
        labels = alert.get("labels", {})
        annotations = alert.get("annotations", {})
        fingerprint = str(alert.get("fingerprint", "")).strip()
        if not fingerprint:
            continue

        alertname = labels.get("alertname", "UnknownAlert")
        severity = labels.get("severity", "warning")
        priority_id = map_priority_id(labels)
        tipo_incidente = map_tipo_incidente(labels)
        service = labels.get("service") or labels.get("job") or "century21-backend"
        instance = labels.get("instance") or "127.0.0.1:8080"
        summary = annotations.get("summary") or ""
        description = annotations.get("description") or ""
        starts_at = alert.get("startsAt") or utc_now_iso()
        ends_at = alert.get("endsAt") or ""
        now = utc_now_iso()

        notify_firing_row = None

        with db_lock:
            conn = get_db_connection()
            try:
                existing = conn.execute(
                    "SELECT * FROM alert_incidents WHERE fingerprint = ?", (fingerprint,)
                ).fetchone()

                if status == "firing":
                    if existing and existing["sync_state"] in ("PENDING_CREATE", "OPEN_CREATED"):
                        log.info(
                            "[DEDUPLICACIÓN] Evento firing duplicado ignorado para fingerprint=%s "
                            "(alert=%s, sync_state=%s, ticket_codigo=%s)",
                            fingerprint,
                            alertname,
                            existing["sync_state"],
                            existing["ticket_codigo"],
                        )
                        processed.append(
                            {
                                "fingerprint": fingerprint,
                                "action": "DUPLICATE_FIRING_IGNORED",
                                "ticket_codigo": existing["ticket_codigo"],
                                "sync_state": existing["sync_state"],
                            }
                        )
                        continue

                    if existing and existing["sync_state"] == "RESOLVED" and existing["starts_at"] == starts_at:
                        log.info(
                            "[DEDUPLICACIÓN] Evento firing con mismo startsAt ya resuelto ignorado para fingerprint=%s",
                            fingerprint,
                        )
                        processed.append(
                            {
                                "fingerprint": fingerprint,
                                "action": "ALREADY_RESOLVED_IGNORED",
                                "ticket_codigo": existing["ticket_codigo"],
                            }
                        )
                        continue

                    conn.execute(
                        """
                        INSERT INTO alert_incidents (
                            fingerprint, alertname, severity, priority_id, tipo_incidente,
                            service, instance, summary, description, alert_status,
                            starts_at, ends_at, ticket_id, ticket_codigo, sync_state,
                            retry_count, last_error, notified_firing, notified_ticket,
                            notified_resolved, created_at, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'firing', ?, '', NULL, NULL,
                                  'PENDING_CREATE', 0, NULL, 1, 0, 0, ?, ?)
                        ON CONFLICT(fingerprint) DO UPDATE SET
                            alertname = excluded.alertname,
                            severity = excluded.severity,
                            priority_id = excluded.priority_id,
                            tipo_incidente = excluded.tipo_incidente,
                            service = excluded.service,
                            instance = excluded.instance,
                            summary = excluded.summary,
                            description = excluded.description,
                            alert_status = 'firing',
                            starts_at = excluded.starts_at,
                            ends_at = '',
                            ticket_id = NULL,
                            ticket_codigo = NULL,
                            sync_state = 'PENDING_CREATE',
                            retry_count = 0,
                            last_error = NULL,
                            notified_firing = 1,
                            notified_ticket = 0,
                            notified_resolved = 0,
                            updated_at = excluded.updated_at
                        """,
                        (
                            fingerprint,
                            alertname,
                            severity,
                            priority_id,
                            tipo_incidente,
                            service,
                            instance,
                            summary,
                            description,
                            starts_at,
                            now,
                            now,
                        ),
                    )
                    conn.commit()
                    notify_firing_row = dict(
                        conn.execute(
                            "SELECT * FROM alert_incidents WHERE fingerprint = ?", (fingerprint,)
                        ).fetchone()
                    )
                    log.info(
                        "📥 Alerta FIRING registrada en SQLite: alert=%s severity=%s priority=P%d fingerprint=%s",
                        alertname,
                        severity,
                        priority_id,
                        fingerprint,
                    )
                    processed.append(
                        {"fingerprint": fingerprint, "action": "QUEUED_FIRING", "alertname": alertname}
                    )

                elif status == "resolved":
                    if not existing:
                        log.info(
                            "Evento resolved recibido para fingerprint=%s sin incidente previo registrado; ignorando.",
                            fingerprint,
                        )
                        processed.append({"fingerprint": fingerprint, "action": "RESOLVED_WITHOUT_INCIDENT"})
                        continue

                    if existing["sync_state"] == "RESOLVED":
                        log.info(
                            "[DEDUPLICACIÓN] Evento resolved duplicado ignorado para fingerprint=%s (ticket=%s)",
                            fingerprint,
                            existing["ticket_codigo"],
                        )
                        processed.append(
                            {
                                "fingerprint": fingerprint,
                                "action": "DUPLICATE_RESOLVED_IGNORED",
                                "ticket_codigo": existing["ticket_codigo"],
                            }
                        )
                        continue

                    conn.execute(
                        """
                        UPDATE alert_incidents
                        SET alert_status = 'resolved',
                            ends_at = ?,
                            sync_state = 'PENDING_RESOLVE',
                            updated_at = ?
                        WHERE fingerprint = ?
                        """,
                        (ends_at or now, now, fingerprint),
                    )
                    conn.commit()
                    log.info(
                        "📥 Alerta RESOLVED recibida para fingerprint=%s (ticket_codigo=%s). "
                        "Programando actualización a estado Resuelto.",
                        fingerprint,
                        existing["ticket_codigo"],
                    )
                    processed.append(
                        {
                            "fingerprint": fingerprint,
                            "action": "QUEUED_RESOLVE",
                            "ticket_codigo": existing["ticket_codigo"],
                        }
                    )
            finally:
                conn.close()

        if notify_firing_row:
            send_external_notification(notify_firing_row, "FIRING_DETECTED")

    # Intentar sincronizar inmediatamente con el backend
    process_pending_incidents()
    return {"status": "processed", "results": processed}


class WebhookBridgeHandler(http.server.BaseHTTPRequestHandler):
    def log_message(self, fmt: str, *args) -> None:
        return

    def _send_json(self, status_code: int, data: dict) -> None:
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status_code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _is_authorized(self) -> bool:
        if not WEBHOOK_BRIDGE_TOKEN:
            return False
        auth_header = self.headers.get("Authorization", "")
        custom_header = self.headers.get("X-Webhook-Token", "")
        candidate = ""
        if auth_header.startswith("Bearer "):
            candidate = auth_header[7:].strip()
        elif custom_header:
            candidate = custom_header.strip()
        if not candidate:
            return False
        return hmac.compare_digest(candidate.encode("utf-8"), WEBHOOK_BRIDGE_TOKEN.encode("utf-8"))

    def do_GET(self) -> None:
        if self.path == "/health":
            self._send_json(200, {"status": "UP", "service": "century21-webhook-bridge"})
            return

        if self.path == "/api/v1/incidents":
            if not self._is_authorized():
                log.warning("Intento GET no autorizado a %s desde %s", self.path, self.client_address[0])
                self._send_json(401, {"error": "Unauthorized", "message": "Token de webhook inválido o ausente"})
                return
            with db_lock:
                conn = get_db_connection()
                try:
                    incidents = [
                        dict(r)
                        for r in conn.execute(
                            "SELECT * FROM alert_incidents ORDER BY updated_at DESC"
                        ).fetchall()
                    ]
                    notifications = [
                        dict(r)
                        for r in conn.execute(
                            "SELECT * FROM notification_log ORDER BY id DESC LIMIT 30"
                        ).fetchall()
                    ]
                finally:
                    conn.close()
            self._send_json(200, {"incidents": incidents, "notifications": notifications})
            return

        self._send_json(404, {"error": "Not Found"})

    def do_POST(self) -> None:
        if self.path != "/api/v1/alerts":
            self._send_json(404, {"error": "Not Found"})
            return

        if not self._is_authorized():
            log.warning(
                "⛔ Solicitud POST no autorizada rechazada en /api/v1/alerts desde %s",
                self.client_address[0],
            )
            self._send_json(401, {"error": "Unauthorized", "message": "Token de webhook inválido o ausente"})
            return

        content_length = int(self.headers.get("Content-Length", "0"))
        raw_body = self.rfile.read(content_length) if content_length > 0 else b"{}"
        try:
            payload = json.loads(raw_body.decode("utf-8"))
        except Exception:
            self._send_json(400, {"error": "Bad Request", "message": "JSON inválido"})
            return

        result = handle_alertmanager_payload(payload)
        self._send_json(200, result)


def retry_worker_loop() -> None:
    while True:
        time.sleep(RETRY_INTERVAL_SECONDS)
        try:
            process_pending_incidents()
        except Exception as exc:
            log.error("Error inesperado en retry_worker_loop: %s", exc)


def main() -> None:
    init_db()
    worker = threading.Thread(target=retry_worker_loop, daemon=True)
    worker.start()
    server = http.server.ThreadingHTTPServer((LISTEN_HOST, LISTEN_PORT), WebhookBridgeHandler)
    log.info(
        "🚀 Century 21 ITIL Webhook Bridge escuchando en http://%s:%d (retry_interval=%ds, discord_configured=%s)",
        LISTEN_HOST,
        LISTEN_PORT,
        RETRY_INTERVAL_SECONDS,
        bool(DISCORD_WEBHOOK_URL),
    )
    server.serve_forever()


if __name__ == "__main__":
    main()
