import { useEffect, useState } from "react";
import AdminLayout from "../components/AdminLayout";
import { getResumenReportes, exportarReporte } from "../services/reportesService";

/**
 * src/admin/pages/Reportes.jsx
 *
 * Reportes gerenciales con datos reales de la API (GET /api/reportes/resumen).
 * Filtros por rango de fechas y tipo de operación; exportación CSV por sección o completa.
 * Los montos se muestran separados por moneda (USD y PEN no se suman).
 */

const FILTROS_INICIALES = { desde: "", hasta: "", tipoOperacion: "" };

const COLORES = ["#22c55e", "#3b82f6", "#c9a84c", "#a855f7", "#f59e0b", "#ef4444", "#14b8a6", "#888"];

const formatoMonto = (concepto, valor) => {
  const moneda = concepto.split(" ").pop();
  const simbolo = moneda === "PEN" ? "S/ " : moneda === "USD" ? "US$ " : "";
  const numero = Number(valor || 0).toLocaleString("es-PE", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  return `${simbolo}${numero}`;
};

function ReporteSection({ icon, title, onExport, exportando, children }) {
  return (
    <div className="admin-card reporte-section">
      <div className="admin-card-header">
        <p className="admin-card-title">{icon} {title}</p>
        <button
          className="btn-admin btn-admin-outline btn-admin-sm"
          onClick={onExport}
          disabled={exportando}
          title="Exportar esta sección en CSV"
        >
          {exportando ? "Exportando..." : "⬇ CSV"}
        </button>
      </div>
      <div className="admin-card-body reporte-section-body">{children}</div>
    </div>
  );
}

function ProgressBar({ label, value, total, color }) {
  const pct = total > 0 ? Math.round((value / total) * 100) : 0;
  return (
    <div className="reporte-bar-row">
      <div className="reporte-bar-labels">
        <span>{label}</span>
        <span>
          <strong>{value}</strong>{" "}
          <span style={{ color: "#aaa", fontSize: "11px" }}>({pct}%)</span>
        </span>
      </div>
      <div className="reporte-bar-track">
        <div className="reporte-bar-fill" style={{ width: `${pct}%`, background: color }} />
      </div>
    </div>
  );
}

function Desglose({ titulo, datos, total }) {
  const entradas = Object.entries(datos || {});
  if (entradas.length === 0) {
    return <p style={{ color: "#999", fontSize: "13px" }}>Sin registros para los filtros elegidos.</p>;
  }
  return (
    <>
      {titulo && <p style={{ fontSize: "12px", color: "#888", margin: "10px 0 6px" }}>{titulo}</p>}
      {entradas.map(([k, v], i) => (
        <ProgressBar key={k} label={k} value={v} total={total} color={COLORES[i % COLORES.length]} />
      ))}
    </>
  );
}

function Montos({ montos }) {
  const entradas = Object.entries(montos || {});
  if (entradas.length === 0) return null;
  return (
    <div style={{ marginTop: "12px" }}>
      {entradas.map(([concepto, valor]) => (
        <div className="reporte-comision-total" key={concepto}>
          <span>{concepto.replace(/ (USD|PEN)$/, "")} ({concepto.split(" ").pop()})</span>
          <strong>{formatoMonto(concepto, valor)}</strong>
        </div>
      ))}
    </div>
  );
}

export default function Reportes() {
  const [filtros, setFiltros] = useState(FILTROS_INICIALES);
  const [aplicados, setAplicados] = useState(FILTROS_INICIALES);
  const [datos, setDatos] = useState(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [exportando, setExportando] = useState("");

  const cargar = async (f) => {
    setCargando(true);
    setError("");
    try {
      setDatos(await getResumenReportes(f));
      setAplicados(f);
    } catch (err) {
      setError(err.message || "No se pudo cargar el reporte.");
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    cargar(FILTROS_INICIALES);
  }, []);

  const handleFiltroChange = (e) => setFiltros((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  const handleAplicar = () => cargar(filtros);
  const handleLimpiar = () => { setFiltros(FILTROS_INICIALES); cargar(FILTROS_INICIALES); };

  const handleExportar = async (seccion) => {
    setExportando(seccion);
    setError("");
    try {
      await exportarReporte(seccion, aplicados);
    } catch (err) {
      setError(err.message || "No se pudo exportar el reporte.");
    } finally {
      setExportando("");
    }
  };

  const d = datos;
  const generado = d?.generadoEn ? new Date(d.generadoEn).toLocaleString("es-PE") : "";

  return (
    <AdminLayout title="Reportes">
      <div className="admin-page-header">
        <div>
          <p className="admin-page-title">Reportes</p>
          <p className="admin-page-subtitle">
            Resumen gerencial con datos del sistema{generado ? ` — generado el ${generado}` : ""}
          </p>
        </div>
        <button
          className="btn-admin btn-admin-primary"
          onClick={() => handleExportar("completo")}
          disabled={!d || exportando === "completo"}
        >
          {exportando === "completo" ? "Exportando..." : "⬇ Exportar reporte completo (CSV)"}
        </button>
      </div>

      {error && (
        <div style={{
          margin: "0 0 16px", padding: "10px 14px", background: "#fef2f2",
          border: "1px solid #f87171", color: "#b91c1c", borderRadius: "6px", fontSize: "13px",
        }}>
          ⚠ {error}
        </div>
      )}

      <div className="admin-card reporte-filtros-card">
        <div className="admin-card-header">
          <p className="admin-card-title">🔍 Filtros</p>
          <div style={{ display: "flex", gap: "8px" }}>
            <button className="btn-admin btn-admin-sm" style={{ background: "#f4f5f7", color: "#555" }} onClick={handleLimpiar}>
              Limpiar
            </button>
            <button className="btn-admin btn-admin-primary btn-admin-sm" onClick={handleAplicar} disabled={cargando}>
              Aplicar
            </button>
          </div>
        </div>
        <div className="admin-card-body">
          <div className="reporte-filtros-grid">
            <div className="admin-form-group">
              <label className="admin-form-label">Fecha desde</label>
              <input type="date" name="desde" className="admin-form-control" value={filtros.desde} onChange={handleFiltroChange} />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Fecha hasta</label>
              <input type="date" name="hasta" className="admin-form-control" value={filtros.hasta} onChange={handleFiltroChange} />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Tipo de operación</label>
              <select name="tipoOperacion" className="admin-form-control" value={filtros.tipoOperacion} onChange={handleFiltroChange}>
                <option value="">Todos</option>
                <option value="Venta">Venta</option>
                <option value="Alquiler">Alquiler</option>
              </select>
            </div>
          </div>
          <p style={{ fontSize: "12px", color: "#888", marginTop: "8px" }}>
            Las fechas se aplican a: registro (propiedades, clientes, contactos), fecha de la operación,
            inicio del alquiler y fecha de cálculo de la comisión.
          </p>
        </div>
      </div>

      {cargando && !d ? (
        <p style={{ padding: "24px", color: "#888" }}>Cargando reporte...</p>
      ) : d ? (
        <>
          <div className="admin-stat-grid">
            <div className="admin-stat-card">
              <div className="admin-stat-info">
                <p className="admin-stat-label">Propiedades</p>
                <p className="admin-stat-value">{d.propiedades.total}</p>
                <p className="admin-stat-sub">{d.propiedades.porEstado?.Disponible || 0} disponibles</p>
              </div>
              <div className="admin-stat-icon stat-icon-green">🏠</div>
            </div>
            <div className="admin-stat-card">
              <div className="admin-stat-info">
                <p className="admin-stat-label">Operaciones de venta</p>
                <p className="admin-stat-value">{d.operaciones.total}</p>
                <p className="admin-stat-sub">{d.operaciones.porEstado?.Concretada || 0} concretadas</p>
              </div>
              <div className="admin-stat-icon stat-icon-gold">🤝</div>
            </div>
            <div className="admin-stat-card">
              <div className="admin-stat-info">
                <p className="admin-stat-label">Alquileres</p>
                <p className="admin-stat-value">{d.alquileres.total}</p>
                <p className="admin-stat-sub">{d.alquileres.porEstado?.Activo || 0} activos</p>
              </div>
              <div className="admin-stat-icon stat-icon-blue">📋</div>
            </div>
            <div className="admin-stat-card">
              <div className="admin-stat-info">
                <p className="admin-stat-label">Comisiones</p>
                <p className="admin-stat-value">{d.comisiones.total}</p>
                <p className="admin-stat-sub">{d.comisiones.porEstado?.Pendiente || 0} pendientes</p>
              </div>
              <div className="admin-stat-icon stat-icon-purple">💰</div>
            </div>
          </div>

          <div className="reporte-grid-2">
            <ReporteSection icon="🏠" title="Propiedades" onExport={() => handleExportar("propiedades")} exportando={exportando === "propiedades"}>
              <Desglose titulo="Por estado" datos={d.propiedades.porEstado} total={d.propiedades.total} />
              <Desglose titulo="Por tipo de operación" datos={d.propiedades.desglose} total={d.propiedades.total} />
            </ReporteSection>

            <ReporteSection icon="🤝" title="Operaciones de venta" onExport={() => handleExportar("operaciones")} exportando={exportando === "operaciones"}>
              <Desglose titulo="Por estado" datos={d.operaciones.porEstado} total={d.operaciones.total} />
              <Montos montos={d.operaciones.montos} />
            </ReporteSection>

            <ReporteSection icon="📋" title="Alquileres" onExport={() => handleExportar("alquileres")} exportando={exportando === "alquileres"}>
              <Desglose titulo="Por estado" datos={d.alquileres.porEstado} total={d.alquileres.total} />
              <Montos montos={d.alquileres.montos} />
            </ReporteSection>

            <ReporteSection icon="💰" title="Comisiones" onExport={() => handleExportar("comisiones")} exportando={exportando === "comisiones"}>
              <Desglose titulo="Por estado" datos={d.comisiones.porEstado} total={d.comisiones.total} />
              <Desglose titulo="Por tipo de operación" datos={d.comisiones.desglose} total={d.comisiones.total} />
              <Montos montos={d.comisiones.montos} />
            </ReporteSection>

            <ReporteSection icon="👥" title="Clientes" onExport={() => handleExportar("clientes")} exportando={exportando === "clientes"}>
              <Desglose titulo="Por tipo" datos={d.clientes.desglose} total={d.clientes.total} />
              <Desglose titulo="Por estado" datos={d.clientes.porEstado} total={d.clientes.total} />
            </ReporteSection>

            <ReporteSection icon="📨" title="Contactos (embudo comercial)" onExport={() => handleExportar("contactos")} exportando={exportando === "contactos"}>
              <Desglose titulo="Por estado" datos={d.contactos.porEstado} total={d.contactos.total} />
              <Desglose titulo="Por tipo de contacto" datos={d.contactos.desglose} total={d.contactos.total} />
            </ReporteSection>
          </div>
        </>
      ) : null}
    </AdminLayout>
  );
}
