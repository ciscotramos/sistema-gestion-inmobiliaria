import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import { getDashboardAgente } from "../services/dashboardService";
import { useAuth } from "../../auth/useAuth";

// ─── Helpers de formato ──────────────────────────────────────────────────────

const fmtCurrency = (value, moneda = "USD") => {
  if (value === null || value === undefined) return "—";
  const n = parseFloat(value);
  if (isNaN(n)) return "—";
  const symbol = moneda === "PEN" ? "S/" : "$";
  return `${symbol} ${n.toLocaleString("es-PE", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
};

const fmtNum = (value) => {
  if (value === null || value === undefined) return "—";
  return Number(value).toLocaleString("es-PE");
};

const fmtDate = (dateStr) => {
  if (!dateStr) return "—";
  try {
    return new Date(dateStr).toLocaleDateString("es-PE", {
      day: "2-digit", month: "short", year: "numeric",
    });
  } catch {
    return dateStr;
  }
};

// ─── Tarjeta KPI ─────────────────────────────────────────────────────────────
function KpiCard({ label, value, sub, icon, iconClass, badge, badgeColor }) {
  return (
    <div className="admin-stat-card">
      <div className="admin-stat-info">
        <p className="admin-stat-label">{label}</p>
        <p className="admin-stat-value">{value}</p>
        <p className="admin-stat-sub">
          {sub}
          {badge !== undefined && (
            <span style={{
              marginLeft: "6px",
              fontSize: "11px",
              fontWeight: 600,
              padding: "1px 7px",
              borderRadius: "10px",
              background: badgeColor === "warn" ? "rgba(234,179,8,0.15)" : "rgba(34,197,94,0.12)",
              color: badgeColor === "warn" ? "#ca8a04" : "#16a34a",
            }}>
              {badge}
            </span>
          )}
        </p>
      </div>
      <div className={`admin-stat-icon ${iconClass}`}>{icon}</div>
    </div>
  );
}

// ─── Gráfico Donut SVG ───────────────────────────────────────────────────────
function DonutChart({ segments, size = 110 }) {
  if (!segments || segments.length === 0 || segments.every((s) => s.value === 0)) {
    return (
      <div className="chart-placeholder" style={{ padding: "20px 0" }}>
        <span className="chart-icon">🍩</span>
        <span style={{ fontSize: "12px" }}>Sin propiedades asignadas</span>
      </div>
    );
  }
  const total = segments.reduce((s, d) => s + d.value, 0);
  if (total === 0) return null;

  const r = 42;
  const cx = size / 2;
  const cy = size / 2;
  const circumference = 2 * Math.PI * r;
  let cumulativePct = 0;

  const arcs = segments.map((seg) => {
    const pct = seg.value / total;
    const dash = pct * circumference;
    const gap = circumference - dash;
    const offset = circumference - cumulativePct * circumference;
    cumulativePct += pct;
    return { ...seg, dash, gap, offset };
  });

  return (
    <div style={{ display: "flex", alignItems: "center", gap: "16px", justifyContent: "center", flexWrap: "wrap" }}>
      <svg width={size} height={size} style={{ transform: "rotate(-90deg)", flexShrink: 0 }}>
        {arcs.map((arc, i) => (
          <circle
            key={i}
            cx={cx}
            cy={cy}
            r={r}
            fill="none"
            stroke={arc.color}
            strokeWidth="20"
            strokeDasharray={`${arc.dash} ${arc.gap}`}
            strokeDashoffset={arc.offset}
          />
        ))}
      </svg>
      <div style={{ display: "flex", flexDirection: "column", gap: "6px" }}>
        {segments.map((seg) => (
          <div key={seg.label} style={{ display: "flex", alignItems: "center", gap: "8px", fontSize: "12px" }}>
            <span style={{ width: "10px", height: "10px", borderRadius: "50%", background: seg.color, flexShrink: 0 }} />
            <span style={{ color: "#9ca3af" }}>{seg.label}</span>
            <span style={{ fontWeight: 600, color: "#e5e7eb", marginLeft: "auto" }}>{seg.value}</span>
          </div>
        ))}
        <div style={{ fontSize: "11px", color: "#6b7280", marginTop: "4px" }}>Total: {total}</div>
      </div>
    </div>
  );
}

// ─── Gráfico de barras SVG ───────────────────────────────────────────────────
function BarChart({ data, colorMap }) {
  if (!data || data.length === 0) {
    return (
      <div className="chart-placeholder">
        <span className="chart-icon">📊</span>
        <span>Sin datos</span>
      </div>
    );
  }
  const max = Math.max(...data.map((d) => d.value));
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "10px", padding: "4px 0" }}>
      {data.map((item) => {
        const pct = max > 0 ? Math.round((item.value / max) * 100) : 0;
        const color = colorMap?.[item.label] ?? "#C5A059";
        return (
          <div key={item.label} style={{ display: "flex", alignItems: "center", gap: "10px" }}>
            <span style={{ width: "90px", fontSize: "12px", color: "#9ca3af", flexShrink: 0, textAlign: "right" }}>
              {item.label}
            </span>
            <div style={{ flex: 1, background: "rgba(255,255,255,0.05)", borderRadius: "4px", height: "20px", overflow: "hidden", position: "relative" }}>
              <div style={{ width: `${pct}%`, height: "100%", background: color, borderRadius: "4px", transition: "width 0.6s ease", minWidth: pct > 0 ? "4px" : "0" }} />
            </div>
            <span style={{ width: "32px", fontSize: "13px", fontWeight: 600, color: "#e5e7eb", textAlign: "right", flexShrink: 0 }}>
              {item.value}
            </span>
          </div>
        );
      })}
    </div>
  );
}

// ─── Bloque de Comisiones Personales ─────────────────────────────────────────
function ComisionesPersonalesBlock({ data }) {
  const filas = [
    { label: "Generadas", usd: data?.comisionesGeneradasUSD, pen: data?.comisionesGeneradasPEN, color: "#C5A059" },
    { label: "Pagadas (Cobradas)", usd: data?.comisionesPagadasUSD, pen: data?.comisionesPagadasPEN, color: "#22c55e" },
    { label: "Pendientes por cobrar", usd: data?.comisionesPendientesUSD, pen: data?.comisionesPendientesPEN, color: "#f59e0b" },
  ];
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
      <div style={{ display: "grid", gridTemplateColumns: "1.2fr 1fr 1fr", gap: "0", fontSize: "11px", color: "#6b7280", fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.08em", paddingBottom: "6px", borderBottom: "1px solid rgba(255,255,255,0.06)" }}>
        <span>Estado</span>
        <span style={{ textAlign: "right" }}>USD</span>
        <span style={{ textAlign: "right" }}>PEN</span>
      </div>
      {filas.map((f) => (
        <div key={f.label} style={{ display: "grid", gridTemplateColumns: "1.2fr 1fr 1fr", gap: "0", alignItems: "center" }}>
          <span style={{ display: "flex", alignItems: "center", gap: "6px", fontSize: "13px", color: "#d1d5db" }}>
            <span style={{ width: "8px", height: "8px", borderRadius: "50%", background: f.color, flexShrink: 0 }} />
            {f.label}
          </span>
          <span style={{ textAlign: "right", fontWeight: 700, color: "#C5A059", fontSize: "13px" }}>
            {fmtCurrency(f.usd, "USD")}
          </span>
          <span style={{ textAlign: "right", fontWeight: 700, color: "#C5A059", fontSize: "13px" }}>
            {fmtCurrency(f.pen, "PEN")}
          </span>
        </div>
      ))}
    </div>
  );
}

// ─── Componente Principal: Dashboard Personal AGENTE ─────────────────────────
export default function DashboardAgente() {
  const { usuario } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [lastUpdate, setLastUpdate] = useState(null);

  const fetchData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await getDashboardAgente();
      setData(result);
      setLastUpdate(new Date());
    } catch (err) {
      setError(err.message || "Error al cargar tu dashboard personal.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // Donut de propiedades del agente
  const propiedadesDonut = [
    { label: "Disponible", value: data?.propiedadesDisponibles ?? 0, color: "#22c55e" },
    { label: "Reservada", value: data?.propiedadesReservadas ?? 0, color: "#f59e0b" },
    { label: "Vendida", value: data?.propiedadesVendidas ?? 0, color: "#C5A059" },
    { label: "Alquilada", value: data?.propiedadesAlquiladas ?? 0, color: "#60a5fa" },
    { label: "Inactiva", value: data?.propiedadesInactivas ?? 0, color: "#6b7280" },
  ].filter((s) => s.value > 0);

  // Barras de actividad
  const actividadData = data
    ? [
        { label: "Leads Pend.", value: data.contactosPendientes ?? 0 },
        { label: "Leads Atend.", value: data.contactosAtendidos ?? 0 },
        { label: "Visitas Pend.", value: data.visitasPendientes ?? 0 },
        { label: "Visitas Conf.", value: data.visitasConfirmadas ?? 0 },
        { label: "Visitas Real.", value: data.visitasRealizadas ?? 0 },
      ]
    : [];

  const actividadColorMap = {
    "Leads Pend.": "#f59e0b",
    "Leads Atend.": "#22c55e",
    "Visitas Pend.": "#f59e0b",
    "Visitas Conf.": "#60a5fa",
    "Visitas Real.": "#22c55e",
  };

  return (
    <AdminLayout title="Mi Dashboard Personal">
      {/* ── Encabezado personalizado ────────────────────────────────────── */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px", flexWrap: "wrap", gap: "8px" }}>
        <div>
          <h2 style={{ fontSize: "16px", fontWeight: 700, color: "#f3f4f6", margin: 0 }}>
            Hola, {usuario?.nombre || "Asesor Inmobiliario"} · Tu Rendimiento
          </h2>
          {lastUpdate && (
            <p style={{ fontSize: "11px", color: "#6b7280", margin: "2px 0 0" }}>
              Actualizado: {lastUpdate.toLocaleTimeString("es-PE")} · Métricas personales exclusivas
            </p>
          )}
        </div>
        <button
          onClick={fetchData}
          disabled={loading}
          style={{ fontSize: "12px", padding: "6px 14px", borderRadius: "6px", border: "1px solid rgba(255,255,255,0.1)", background: "rgba(255,255,255,0.05)", color: "#9ca3af", cursor: loading ? "not-allowed" : "pointer" }}
        >
          {loading ? "Actualizando…" : "↻ Actualizar"}
        </button>
      </div>

      {/* ── Estados de carga y error ────────────────────────────────────── */}
      {loading && !data && (
        <div style={{ display: "flex", justifyContent: "center", alignItems: "center", padding: "60px 0", flexDirection: "column", gap: "12px", color: "#aaa" }}>
          <div className="spinner" aria-label="Cargando..." />
          <span style={{ fontSize: "14px" }}>Cargando tus indicadores personales...</span>
        </div>
      )}

      {error && !loading && (
        <div style={{ display: "flex", flexDirection: "column", alignItems: "center", padding: "40px 0", gap: "12px", color: "#ef4444" }}>
          <span style={{ fontSize: "32px" }}>⚠️</span>
          <p style={{ fontSize: "14px", color: "#ef4444" }}>{error}</p>
          <button onClick={fetchData} className="btn-secondary" style={{ fontSize: "13px", padding: "6px 18px" }}>
            Reintentar
          </button>
        </div>
      )}

      {/* ══════════════════════════════════════════════════════════════════ */}
      {/* SECCIÓN 1: KPIS PERSONALES CLAVE                                 */}
      {/* ══════════════════════════════════════════════════════════════════ */}
      {data && (
        <>
          <div className="admin-stat-grid" style={{ marginBottom: "20px" }}>
            <KpiCard
              label="Mis propiedades"
              value={fmtNum(data.propiedadesTotal)}
              sub={`${data.propiedadesDisponibles} disponibles`}
              icon="🏠"
              iconClass="stat-icon-green"
            />
            <KpiCard
              label="Mis ventas cerradas"
              value={fmtNum(data.ventasConcretadasCount)}
              sub={`Pipeline: ${data.ventasPipelineCount} activas`}
              icon="🤝"
              iconClass="stat-icon-gold"
              badge={data.ventasPipelineCount > 0 ? `${data.ventasPipelineCount} en curso` : undefined}
              badgeColor="warn"
            />
            <KpiCard
              label="Mis clientes asignados"
              value={fmtNum(data.clientesActivos)}
              sub="En seguimiento activo"
              icon="👥"
              iconClass="stat-icon-purple"
            />
            <KpiCard
              label="Mis visitas futuras"
              value={fmtNum(data.proximasVisitas?.length || 0)}
              sub={data.visitasVencidasCount > 0 ? `${data.visitasVencidasCount} citas vencidas` : `${data.visitasRealizadas} realizadas`}
              icon="📅"
              iconClass="stat-icon-blue"
              badge={data.visitasVencidasCount > 0 ? `${data.visitasVencidasCount} vencidas` : undefined}
              badgeColor="warn"
            />
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 2: FINANZAS Y COMISIONES PERSONALES                  */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2" style={{ marginBottom: "20px" }}>
            {/* Volumen personal de ventas y alquileres */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📈 Mis Ventas y Alquileres Cerrados</p>
              </div>
              <div className="admin-card-body">
                <div style={{ display: "flex", flexDirection: "column", gap: "14px" }}>
                  <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
                    <div style={{ background: "rgba(197,160,89,0.08)", borderRadius: "8px", padding: "14px", border: "1px solid rgba(197,160,89,0.15)" }}>
                      <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 4px", fontWeight: 600, textTransform: "uppercase" }}>Ventas USD</p>
                      <p style={{ fontSize: "18px", fontWeight: 800, color: "#C5A059", margin: 0 }}>
                        {fmtCurrency(data.ventasTotalUSD, "USD")}
                      </p>
                    </div>
                    <div style={{ background: "rgba(197,160,89,0.08)", borderRadius: "8px", padding: "14px", border: "1px solid rgba(197,160,89,0.15)" }}>
                      <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 4px", fontWeight: 600, textTransform: "uppercase" }}>Ventas PEN</p>
                      <p style={{ fontSize: "18px", fontWeight: 800, color: "#C5A059", margin: 0 }}>
                        {fmtCurrency(data.ventasTotalPEN, "PEN")}
                      </p>
                    </div>
                  </div>
                  <div style={{ borderTop: "1px solid rgba(255,255,255,0.06)", paddingTop: "12px" }}>
                    <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 8px", fontWeight: 700, textTransform: "uppercase" }}>
                      Alquileres Activos ({data.alquileresActivosCount} contratos)
                    </p>
                    <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px" }}>
                      <div>
                        <p style={{ fontSize: "11px", color: "#6b7280", margin: "0 0 2px" }}>MRR USD</p>
                        <p style={{ fontSize: "15px", fontWeight: 700, color: "#60a5fa", margin: 0 }}>{fmtCurrency(data.alquileresMRR_USD, "USD")}</p>
                      </div>
                      <div>
                        <p style={{ fontSize: "11px", color: "#6b7280", margin: "0 0 2px" }}>MRR PEN</p>
                        <p style={{ fontSize: "15px", fontWeight: 700, color: "#60a5fa", margin: 0 }}>{fmtCurrency(data.alquileresMRR_PEN, "PEN")}</p>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Comisiones del Agente */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">💰 Mis Honorarios y Comisiones</p>
              </div>
              <div className="admin-card-body">
                <ComisionesPersonalesBlock data={data} />
              </div>
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 3: GRÁFICOS VISUALES                                 */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2" style={{ marginBottom: "20px" }}>
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">🏘️ Estado de Mis Captaciones</p>
              </div>
              <div className="admin-card-body">
                <DonutChart segments={propiedadesDonut} size={130} />
              </div>
            </div>

            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📊 Mi Embudo Operativo</p>
              </div>
              <div className="admin-card-body">
                <BarChart data={actividadData} colorMap={actividadColorMap} />
              </div>
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN: ALERTA DE CITAS VENCIDAS PENDIENTES DE ACCIÓN       */}
          {/* ══════════════════════════════════════════════════════════════ */}
          {data.visitasVencidas && data.visitasVencidas.length > 0 && (
            <div className="admin-card" style={{ marginBottom: "20px", border: "1px solid rgba(239, 68, 68, 0.3)", background: "rgba(239, 68, 68, 0.04)" }}>
              <div className="admin-card-header" style={{ borderBottom: "1px solid rgba(239, 68, 68, 0.15)" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                  <span style={{ fontSize: "16px" }}>⚠️</span>
                  <p className="admin-card-title" style={{ color: "#f87171" }}>
                    Citas Pendientes Vencidas ({data.visitasVencidasCount}) — Requieren Reprogramación
                  </p>
                </div>
                <span style={{ fontSize: "11px", color: "#fca5a5" }}>Fecha anterior a hoy</span>
              </div>
              <div className="admin-card-body" style={{ padding: "0" }}>
                <table className="admin-table" style={{ fontSize: "12px" }}>
                  <thead>
                    <tr>
                      <th>Cliente</th>
                      <th>Inmueble</th>
                      <th>Fecha Solicitada</th>
                      <th>Franja</th>
                      <th>Estado</th>
                      <th>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.visitasVencidas.map((v) => (
                      <tr key={v.id}>
                        <td style={{ fontWeight: 600 }}>{v.nombreCliente}</td>
                        <td style={{ maxWidth: "180px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{v.tituloPropiedad}</td>
                        <td style={{ color: "#f87171", fontWeight: 700 }}>{fmtDate(v.fechaPreferida)}</td>
                        <td style={{ color: "#9ca3af" }}>{v.franjaHoraria || "—"}</td>
                        <td>
                          <span style={{
                            padding: "2px 8px", borderRadius: "10px", fontSize: "11px", fontWeight: 600,
                            background: "rgba(239, 68, 68, 0.15)", color: "#f87171",
                          }}>
                            {v.estado} (Vencida)
                          </span>
                        </td>
                        <td style={{ color: "#fca5a5", fontSize: "11px", fontWeight: 600 }}>Requiere reprogramar</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 4: PRÓXIMAS VISITAS Y CONTACTOS POR ATENDER          */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2" style={{ marginBottom: "20px" }}>
            {/* Próximas Visitas */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📅 Mi Agenda de Próximas Visitas (Futuras)</p>
              </div>
              <div className="admin-card-body" style={{ padding: "0" }}>
                {(!data.proximasVisitas || data.proximasVisitas.length === 0) ? (
                  <div style={{ textAlign: "center", padding: "28px 0", color: "#6b7280", fontSize: "13px" }}>
                    <p style={{ margin: "0 0 4px" }}>📅 No tienes visitas futuras agendadas (a partir de hoy).</p>
                    <small style={{ color: "#9ca3af", fontSize: "11px" }}>Las citas vencidas anteriores a hoy se gestionan en el panel de alertas superior.</small>
                  </div>
                ) : (
                  <table className="admin-table" style={{ fontSize: "12px" }}>
                    <thead>
                      <tr>
                        <th>Cliente</th>
                        <th>Inmueble</th>
                        <th>Fecha</th>
                        <th>Franja</th>
                        <th>Estado</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.proximasVisitas.map((v) => (
                        <tr key={v.id}>
                          <td style={{ fontWeight: 600 }}>{v.nombreCliente}</td>
                          <td style={{ maxWidth: "160px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{v.tituloPropiedad}</td>
                          <td>{fmtDate(v.fechaPreferida)}</td>
                          <td style={{ color: "#9ca3af" }}>{v.franjaHoraria || "—"}</td>
                          <td>
                            <span style={{
                              padding: "2px 8px", borderRadius: "10px", fontSize: "11px", fontWeight: 600,
                              background: v.estado === "Confirmada" ? "rgba(34,197,94,0.1)" : "rgba(234,179,8,0.1)",
                              color: v.estado === "Confirmada" ? "#22c55e" : "#ca8a04",
                            }}>
                              {v.estado}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>

            {/* Contactos / Leads pendientes */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">✉️ Prospectos Asignados Pendientes</p>
              </div>
              <div className="admin-card-body" style={{ padding: "0" }}>
                {(!data.contactosRecientes || data.contactosRecientes.length === 0) ? (
                  <p style={{ textAlign: "center", padding: "24px 0", color: "#6b7280", fontSize: "13px" }}>
                    No tienes prospectos pendientes de atención.
                  </p>
                ) : (
                  <table className="admin-table" style={{ fontSize: "12px" }}>
                    <thead>
                      <tr>
                        <th>Interesado</th>
                        <th>Inmueble</th>
                        <th>Teléfono</th>
                        <th>Fecha</th>
                      </tr>
                    </thead>
                    <tbody>
                      {data.contactosRecientes.map((c) => (
                        <tr key={c.id}>
                          <td>
                            <div style={{ fontWeight: 600 }}>{c.nombreCliente}</div>
                            <div style={{ fontSize: "11px", color: "#6b7280" }}>{c.email || "—"}</div>
                          </td>
                          <td style={{ maxWidth: "140px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{c.tituloPropiedad}</td>
                          <td style={{ color: "#9ca3af" }}>{c.telefono || "—"}</td>
                          <td style={{ color: "#6b7280" }}>{fmtDate(c.creadoEn)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 5: MIS ÚLTIMAS OPERACIONES                           */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="admin-card">
            <div className="admin-card-header">
              <p className="admin-card-title">🔄 Mis Transacciones Recientes</p>
            </div>
            <div className="admin-card-body" style={{ padding: "0" }}>
              {(!data.ultimasOperaciones || data.ultimasOperaciones.length === 0) ? (
                <p style={{ textAlign: "center", padding: "24px 0", color: "#6b7280", fontSize: "13px" }}>
                  Aún no tienes transacciones registradas.
                </p>
              ) : (
                <table className="admin-table" style={{ fontSize: "12px" }}>
                  <thead>
                    <tr>
                      <th>Tipo</th>
                      <th>Inmueble</th>
                      <th>Estado</th>
                      <th>Monto</th>
                      <th>Fecha</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.ultimasOperaciones.map((t, i) => (
                      <tr key={i}>
                        <td>
                          <span style={{
                            padding: "2px 8px", borderRadius: "10px", fontSize: "11px", fontWeight: 600,
                            background: t.tipo === "Venta" ? "rgba(34,197,94,0.1)" : "rgba(59,130,246,0.1)",
                            color: t.tipo === "Venta" ? "#22c55e" : "#60a5fa",
                          }}>
                            {t.tipo}
                          </span>
                        </td>
                        <td style={{ maxWidth: "250px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{t.descripcion}</td>
                        <td><span className={`badge badge-${t.estado?.toLowerCase().replace(/ /g, "-")}`}>{t.estado}</span></td>
                        <td style={{ fontWeight: 600 }}>{fmtCurrency(t.monto, t.moneda)}</td>
                        <td style={{ color: "#6b7280" }}>{fmtDate(t.fecha)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        </>
      )}
    </AdminLayout>
  );
}
