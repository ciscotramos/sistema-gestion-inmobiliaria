import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import { getDashboardAdmin } from "../services/dashboardService";

// ─── Helpers de formateo ────────────────────────────────────────────────────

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

// ─── Spinner de carga ────────────────────────────────────────────────────────
function LoadingSpinner() {
  return (
    <div style={{ display: "flex", justifyContent: "center", alignItems: "center", padding: "60px 0", flexDirection: "column", gap: "12px", color: "#aaa" }}>
      <div className="spinner" aria-label="Cargando..." />
      <span style={{ fontSize: "14px" }}>Cargando datos del dashboard...</span>
    </div>
  );
}

// ─── Mensaje de error ────────────────────────────────────────────────────────
function ErrorMessage({ message, onRetry }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", padding: "40px 0", gap: "12px", color: "#ef4444" }}>
      <span style={{ fontSize: "32px" }}>⚠️</span>
      <p style={{ fontSize: "14px", color: "#ef4444" }}>{message}</p>
      {onRetry && (
        <button onClick={onRetry} className="btn-secondary" style={{ fontSize: "13px", padding: "6px 18px" }}>
          Reintentar
        </button>
      )}
    </div>
  );
}

// ─── KPI Card ────────────────────────────────────────────────────────────────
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

// ─── Gráfico de barras proporcionales SVG ────────────────────────────────────
function BarChart({ data, colorMap }) {
  if (!data || data.length === 0) {
    return (
      <div className="chart-placeholder">
        <span className="chart-icon">📊</span>
        <span>Sin datos disponibles</span>
      </div>
    );
  }
  const max = Math.max(...data.map((d) => d.value));
  if (max === 0) {
    return (
      <div className="chart-placeholder">
        <span className="chart-icon">📊</span>
        <span>Todos los valores son cero</span>
      </div>
    );
  }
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

// ─── Gráfico tipo donut SVG ───────────────────────────────────────────────────
function DonutChart({ segments, size = 110 }) {
  if (!segments || segments.length === 0 || segments.every((s) => s.value === 0)) {
    return (
      <div className="chart-placeholder" style={{ padding: "20px 0" }}>
        <span className="chart-icon">🍩</span>
        <span style={{ fontSize: "12px" }}>Sin datos</span>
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

// ─── Tabla de Ranking de Agentes ─────────────────────────────────────────────
function RankingTable({ agentes }) {
  const [sortKey, setSortKey] = useState("comisionesGeneradasUSD");
  const [sortDir, setSortDir] = useState("desc");

  if (!agentes || agentes.length === 0) {
    return <p style={{ color: "#6b7280", fontSize: "13px", textAlign: "center", padding: "20px 0" }}>Sin datos de agentes.</p>;
  }

  const sorted = [...agentes].sort((a, b) => {
    const va = parseFloat(a[sortKey]) || 0;
    const vb = parseFloat(b[sortKey]) || 0;
    return sortDir === "desc" ? vb - va : va - vb;
  });

  const handleSort = (key) => {
    if (sortKey === key) setSortDir((d) => (d === "desc" ? "asc" : "desc"));
    else { setSortKey(key); setSortDir("desc"); }
  };

  const th = (label, key) => (
    <th
      onClick={() => handleSort(key)}
      style={{ cursor: "pointer", userSelect: "none", whiteSpace: "nowrap" }}
      title={`Ordenar por ${label}`}
    >
      {label} {sortKey === key ? (sortDir === "desc" ? "▼" : "▲") : ""}
    </th>
  );

  return (
    <div style={{ overflowX: "auto" }}>
      <table className="admin-table" style={{ fontSize: "12px" }}>
        <thead>
          <tr>
            <th>#</th>
            <th>Agente</th>
            {th("Ventas", "ventasConcretadas")}
            {th("Monto USD", "montoVentasUSD")}
            {th("Monto PEN", "montoVentasPEN")}
            {th("Alquileres", "alquileresActivos")}
            {th("Clientes", "clientesAsignados")}
            {th("Visitas", "visitasRealizadas")}
            {th("Comis. USD", "comisionesGeneradasUSD")}
            {th("Comis. PEN", "comisionesGeneradasPEN")}
          </tr>
        </thead>
        <tbody>
          {sorted.map((ag, idx) => (
            <tr key={ag.agenteId}>
              <td style={{ color: "#9ca3af", fontWeight: 600 }}>{idx + 1}</td>
              <td>
                <div style={{ fontWeight: 600, color: "#f3f4f6" }}>{ag.nombre}</div>
                <div style={{ fontSize: "11px", color: "#6b7280" }}>{ag.cargo}</div>
              </td>
              <td style={{ textAlign: "center" }}>{ag.ventasConcretadas}</td>
              <td>{fmtCurrency(ag.montoVentasUSD, "USD")}</td>
              <td>{fmtCurrency(ag.montoVentasPEN, "PEN")}</td>
              <td style={{ textAlign: "center" }}>{ag.alquileresActivos}</td>
              <td style={{ textAlign: "center" }}>{ag.clientesAsignados}</td>
              <td style={{ textAlign: "center" }}>{ag.visitasRealizadas}</td>
              <td style={{ color: "#C5A059", fontWeight: 600 }}>{fmtCurrency(ag.comisionesGeneradasUSD, "USD")}</td>
              <td style={{ color: "#C5A059", fontWeight: 600 }}>{fmtCurrency(ag.comisionesGeneradasPEN, "PEN")}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

// ─── Tabla de Últimas Transacciones ─────────────────────────────────────────
function TransaccionesRecientes({ transacciones }) {
  if (!transacciones || transacciones.length === 0) {
    return (
      <div style={{ textAlign: "center", padding: "24px 0", color: "#6b7280", fontSize: "13px" }}>
        No existen transacciones registradas.
      </div>
    );
  }
  return (
    <table className="admin-table" style={{ fontSize: "12px" }}>
      <thead>
        <tr>
          <th>Tipo</th>
          <th>Propiedad</th>
          <th>Estado</th>
          <th>Monto</th>
          <th>Agente</th>
          <th>Fecha</th>
        </tr>
      </thead>
      <tbody>
        {transacciones.map((t, i) => (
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
            <td style={{ maxWidth: "180px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{t.descripcion}</td>
            <td><span className={`badge badge-${t.estado?.toLowerCase().replace(/ /g, "-")}`}>{t.estado}</span></td>
            <td style={{ fontWeight: 600 }}>{fmtCurrency(t.monto, t.moneda)}</td>
            <td style={{ color: "#9ca3af" }}>{t.nombreAgente}</td>
            <td style={{ color: "#6b7280" }}>{fmtDate(t.fecha)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

// ─── Tabla de Próximas Visitas ───────────────────────────────────────────────
function ProximasVisitasTable({ visitas }) {
  if (!visitas || visitas.length === 0) {
    return (
      <div style={{ textAlign: "center", padding: "24px 0", color: "#6b7280", fontSize: "13px" }}>
        No hay visitas programadas pendientes.
      </div>
    );
  }
  return (
    <table className="admin-table" style={{ fontSize: "12px" }}>
      <thead>
        <tr>
          <th>Cliente</th>
          <th>Propiedad</th>
          <th>Fecha</th>
          <th>Franja</th>
          <th>Estado</th>
          <th>Agente</th>
        </tr>
      </thead>
      <tbody>
        {visitas.map((v) => (
          <tr key={v.id}>
            <td>{v.nombreCliente}</td>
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
            <td style={{ color: "#9ca3af" }}>{v.nombreAgente || "—"}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

// ─── Bloque de Comisiones Dual USD/PEN ───────────────────────────────────────
function ComisionesBlock({ data }) {
  const filas = [
    { label: "Pagadas", usd: data?.comisionesPagadasUSD, pen: data?.comisionesPagadasPEN, color: "#22c55e" },
    { label: "Pendientes", usd: data?.comisionesPendientesUSD, pen: data?.comisionesPendientesPEN, color: "#f59e0b" },
  ];
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
      <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: "0", fontSize: "11px", color: "#6b7280", fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.08em", paddingBottom: "6px", borderBottom: "1px solid rgba(255,255,255,0.06)" }}>
        <span>Estado</span>
        <span style={{ textAlign: "right" }}>USD</span>
        <span style={{ textAlign: "right" }}>PEN</span>
      </div>
      {filas.map((f) => (
        <div key={f.label} style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: "0", alignItems: "center" }}>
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

// ─── Componente principal: Dashboard ADMIN ───────────────────────────────────
export default function Dashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [lastUpdate, setLastUpdate] = useState(null);

  const fetchData = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const result = await getDashboardAdmin();
      setData(result);
      setLastUpdate(new Date());
    } catch (err) {
      setError(err.message || "Error al cargar el dashboard.");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchData();
  }, [fetchData]);

  // ─── Datos derivados para gráficos ──────────────────────────────────────
  const estadoPropiedadesData = data
    ? [
        { label: "Disponible", value: data.propiedadDisponible ?? 0 },
        { label: "Reservada", value: data.propiedadReservada ?? 0 },
        { label: "Vendida", value: data.propiedadVendida ?? 0 },
        { label: "Alquilada", value: data.propiedadAlquilada ?? 0 },
        { label: "Inactiva", value: data.propiedadInactiva ?? 0 },
      ]
    : [];

  const estadoPropiedadesDonut = [
    { label: "Disponible", value: data?.propiedadDisponible ?? 0, color: "#22c55e" },
    { label: "Reservada", value: data?.propiedadReservada ?? 0, color: "#f59e0b" },
    { label: "Vendida", value: data?.propiedadVendida ?? 0, color: "#C5A059" },
    { label: "Alquilada", value: data?.propiedadAlquilada ?? 0, color: "#60a5fa" },
    { label: "Inactiva", value: data?.propiedadInactiva ?? 0, color: "#6b7280" },
  ].filter((s) => s.value > 0);

  const estadoColorMap = {
    Disponible: "#22c55e",
    Reservada: "#f59e0b",
    Vendida: "#C5A059",
    Alquilada: "#60a5fa",
    Inactiva: "#6b7280",
  };

  return (
    <AdminLayout title="Dashboard Gerencial">
      {/* ── Barra de estado ─────────────────────────────────────────────── */}
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px", flexWrap: "wrap", gap: "8px" }}>
        <div>
          <h2 style={{ fontSize: "16px", fontWeight: 700, color: "#f3f4f6", margin: 0 }}>
            Panel de Control · Century 21
          </h2>
          {lastUpdate && (
            <p style={{ fontSize: "11px", color: "#6b7280", margin: "2px 0 0" }}>
              Actualizado: {lastUpdate.toLocaleTimeString("es-PE")} · Datos desde réplica MySQL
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

      {/* ── Estado de carga / error ─────────────────────────────────────── */}
      {loading && !data && <LoadingSpinner />}
      {error && !loading && <ErrorMessage message={error} onRetry={fetchData} />}

      {/* ══════════════════════════════════════════════════════════════════ */}
      {/* SECCIÓN 1: KPI CARDS PRINCIPALES                                 */}
      {/* ══════════════════════════════════════════════════════════════════ */}
      {data && (
        <>
          <div className="admin-stat-grid" style={{ marginBottom: "20px" }}>
            <KpiCard
              label="Propiedades en catálogo"
              value={fmtNum(data.propiedadTotal)}
              sub={`${data.propiedadDisponible} disponibles`}
              icon="🏠"
              iconClass="stat-icon-green"
            />
            <KpiCard
              label="Ventas concretadas"
              value={fmtNum(data.ventasConcretadasCount)}
              sub={`Pipeline: ${data.ventasPipelineCount} activas`}
              icon="🤝"
              iconClass="stat-icon-gold"
              badge={data.ventasPipelineCount > 0 ? `${data.ventasPipelineCount} en curso` : undefined}
              badgeColor="warn"
            />
            <KpiCard
              label="Alquileres activos"
              value={fmtNum(data.alquileresActivosCount)}
              sub="Contratos vigentes"
              icon="📋"
              iconClass="stat-icon-blue"
            />
            <KpiCard
              label="Equipo activo"
              value={fmtNum(data.agentesActivos)}
              sub={`${data.clientesTotalActivos} clientes activos`}
              icon="👥"
              iconClass="stat-icon-purple"
            />
          </div>

          {/* ── KPI Cards secundarias: actividad operativa ─── */}
          <div className="admin-stat-grid" style={{ marginBottom: "20px", gridTemplateColumns: "repeat(4, 1fr)" }}>
            <KpiCard
              label="Contactos pendientes"
              value={fmtNum(data.contactosPendientes)}
              sub="Por atender"
              icon="✉️"
              iconClass="stat-icon-gold"
              badge={data.contactosPendientes > 0 ? "Urgente" : undefined}
              badgeColor="warn"
            />
            <KpiCard
              label="Visitas pendientes"
              value={fmtNum(data.visitasPendientes)}
              sub={`${data.visitasRealizadas} realizadas`}
              icon="📅"
              iconClass="stat-icon-green"
            />
            <KpiCard
              label="Clientes sin asignar"
              value={fmtNum(data.clientesSinAsignar)}
              sub="Bolsa corporativa"
              icon="🎯"
              iconClass="stat-icon-purple"
            />
            <KpiCard
              label="Tickets abiertos"
              value={fmtNum(data.ticketsAbiertos)}
              sub="Incidencias activas"
              icon="🎫"
              iconClass={data.ticketsAbiertos > 0 ? "stat-icon-gold" : "stat-icon-green"}
              badge={data.ticketsAbiertos > 0 ? `${data.ticketsAbiertos}` : undefined}
              badgeColor="warn"
            />
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 2: VOLUMEN FINANCIERO Y COMISIONES                   */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2" style={{ marginBottom: "20px" }}>
            {/* Panel: Volumen de Ventas */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📈 Volumen de Ventas Concretadas</p>
              </div>
              <div className="admin-card-body">
                <div style={{ display: "flex", flexDirection: "column", gap: "14px" }}>
                  <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
                    <div style={{ background: "rgba(197,160,89,0.08)", borderRadius: "8px", padding: "14px", border: "1px solid rgba(197,160,89,0.15)" }}>
                      <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 4px", fontWeight: 600, textTransform: "uppercase" }}>USD</p>
                      <p style={{ fontSize: "20px", fontWeight: 800, color: "#C5A059", margin: 0 }}>
                        {fmtCurrency(data.ventasTotalUSD, "USD")}
                      </p>
                    </div>
                    <div style={{ background: "rgba(197,160,89,0.08)", borderRadius: "8px", padding: "14px", border: "1px solid rgba(197,160,89,0.15)" }}>
                      <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 4px", fontWeight: 600, textTransform: "uppercase" }}>PEN</p>
                      <p style={{ fontSize: "20px", fontWeight: 800, color: "#C5A059", margin: 0 }}>
                        {fmtCurrency(data.ventasTotalPEN, "PEN")}
                      </p>
                    </div>
                  </div>
                  <div style={{ fontSize: "12px", color: "#6b7280", display: "flex", justifyContent: "space-between" }}>
                    <span>Valor de mercado transaccionado</span>
                    <span style={{ fontWeight: 600, color: "#9ca3af" }}>{data.ventasConcretadasCount} venta{data.ventasConcretadasCount !== 1 ? "s" : ""}</span>
                  </div>
                  <div style={{ borderTop: "1px solid rgba(255,255,255,0.06)", paddingTop: "12px" }}>
                    <p style={{ fontSize: "11px", color: "#9ca3af", margin: "0 0 10px", fontWeight: 700, textTransform: "uppercase" }}>Flujo Alquileres Activos (MRR)</p>
                    <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px" }}>
                      <div>
                        <p style={{ fontSize: "11px", color: "#6b7280", margin: "0 0 2px" }}>USD</p>
                        <p style={{ fontSize: "16px", fontWeight: 700, color: "#60a5fa", margin: 0 }}>{fmtCurrency(data.alquileresMRR_USD, "USD")}</p>
                      </div>
                      <div>
                        <p style={{ fontSize: "11px", color: "#6b7280", margin: "0 0 2px" }}>PEN</p>
                        <p style={{ fontSize: "16px", fontWeight: 700, color: "#60a5fa", margin: 0 }}>{fmtCurrency(data.alquileresMRR_PEN, "PEN")}</p>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Panel: Comisiones */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">💰 Comisiones Inmobiliarias</p>
              </div>
              <div className="admin-card-body">
                <ComisionesBlock data={data} />
                <div style={{ marginTop: "14px", fontSize: "11px", color: "#6b7280", borderTop: "1px solid rgba(255,255,255,0.06)", paddingTop: "10px" }}>
                  <div style={{ display: "flex", justifyContent: "space-between" }}>
                    <span>Tasa de liquidación USD</span>
                    <span style={{ fontWeight: 600, color: "#e5e7eb" }}>
                      {(() => {
                        const pag = parseFloat(data.comisionesPagadasUSD) || 0;
                        const pend = parseFloat(data.comisionesPendientesUSD) || 0;
                        const total = pag + pend;
                        return total > 0 ? `${Math.round((pag / total) * 100)}%` : "—";
                      })()}
                    </span>
                  </div>
                  <div style={{ display: "flex", justifyContent: "space-between", marginTop: "4px" }}>
                    <span>Tasa de liquidación PEN</span>
                    <span style={{ fontWeight: 600, color: "#e5e7eb" }}>
                      {(() => {
                        const pag = parseFloat(data.comisionesPagadasPEN) || 0;
                        const pend = parseFloat(data.comisionesPendientesPEN) || 0;
                        const total = pag + pend;
                        return total > 0 ? `${Math.round((pag / total) * 100)}%` : "—";
                      })()}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 3: DISTRIBUCIÓN DE PROPIEDADES                       */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2" style={{ marginBottom: "20px" }}>
            {/* Gráfico Donut */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">🏘️ Cartera Inmobiliaria por Estado</p>
              </div>
              <div className="admin-card-body">
                <DonutChart segments={estadoPropiedadesDonut} size={130} />
              </div>
            </div>

            {/* Barras */}
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📊 Distribución de Propiedades</p>
              </div>
              <div className="admin-card-body">
                <BarChart
                  data={estadoPropiedadesData}
                  colorMap={estadoColorMap}
                />
              </div>
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 4: RANKING DE AGENTES                                */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="admin-card" style={{ marginBottom: "20px" }}>
            <div className="admin-card-header">
              <p className="admin-card-title">🏆 Ranking de Desempeño — Equipo Comercial</p>
              <span style={{ fontSize: "12px", color: "#6b7280" }}>Haz clic en una columna para ordenar</span>
            </div>
            <div className="admin-card-body" style={{ padding: "0" }}>
              <RankingTable agentes={data.rankingAgentes} />
            </div>
          </div>

          {/* ══════════════════════════════════════════════════════════════ */}
          {/* SECCIÓN 5: ÚLTIMAS TRANSACCIONES Y PRÓXIMAS VISITAS          */}
          {/* ══════════════════════════════════════════════════════════════ */}
          <div className="dashboard-grid-2">
            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">🔄 Últimas Transacciones</p>
              </div>
              <div className="admin-card-body" style={{ padding: "0" }}>
                <TransaccionesRecientes transacciones={data.ultimasTransacciones} />
              </div>
            </div>

            <div className="admin-card">
              <div className="admin-card-header">
                <p className="admin-card-title">📅 Próximas Visitas</p>
              </div>
              <div className="admin-card-body" style={{ padding: "0" }}>
                <ProximasVisitasTable visitas={data.proximasVisitas} />
              </div>
            </div>
          </div>
        </>
      )}
    </AdminLayout>
  );
}
