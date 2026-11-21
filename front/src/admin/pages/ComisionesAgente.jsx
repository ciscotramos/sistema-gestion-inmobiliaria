import { useState, useEffect, useCallback, useMemo } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import AdminPagination from "../components/AdminPagination";
import { useAuth } from "../../auth/useAuth";
import {
  getComisiones,
  getComisionById,
  getResumenComisiones,
} from "../services/comisionesService";

const COLUMNS = [
  "Código",
  "Tipo",
  "Cliente",
  "Propiedad",
  "Monto Base",
  "%",
  "Comisión",
  "Moneda",
  "Estado",
  "F. Cálculo",
  "F. Pago",
  "Detalle",
];

const MESES = [
  "Enero",
  "Febrero",
  "Marzo",
  "Abril",
  "Mayo",
  "Junio",
  "Julio",
  "Agosto",
  "Septiembre",
  "Octubre",
  "Noviembre",
  "Diciembre",
];

export default function ComisionesAgente() {
  const { usuario } = useAuth();

  // Listado y paginación
  const [comisiones, setComisiones] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const PER_PAGE = 10;

  // Filtros
  const [search, setSearch] = useState("");
  const [tipoOperacionFilter, setTipoOperacionFilter] = useState("Todos");
  const [estadoFilter, setEstadoFilter] = useState("Todos");
  const [monedaFilter, setMonedaFilter] = useState("Todas");

  // Resumen financiero global del agente
  const [resumen, setResumen] = useState(null);
  const [loadingResumen, setLoadingResumen] = useState(false);

  // Desglose del mes actual
  const [desgloseMes, setDesgloseMes] = useState({
    usd: { pendiente: 0, cobrado: 0, cantidad: 0 },
    pen: { pendiente: 0, cobrado: 0, cantidad: 0 },
  });
  const [loadingMes, setLoadingMes] = useState(false);

  // Modal Ver Detalle
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [detailComision, setDetailComision] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // Cálculo del mes actual
  const hoy = useMemo(() => new Date(), []);
  const mesActualNombre = useMemo(
    () => `${MESES[hoy.getMonth()]} ${hoy.getFullYear()}`,
    [hoy]
  );

  /**
   * Carga el resumen financiero global exclusivo del agente autenticado
   */
  const cargarResumen = useCallback(async () => {
    setLoadingResumen(true);
    try {
      const data = await getResumenComisiones();
      setResumen(data);
    } catch (err) {
      console.error("Error al cargar resumen financiero del agente:", err);
    } finally {
      setLoadingResumen(false);
    }
  }, []);

  /**
   * Carga las comisiones del mes actual para calcular el desglose mensual
   */
  const cargarDesgloseMesActual = useCallback(async () => {
    setLoadingMes(true);
    try {
      const y = hoy.getFullYear();
      const m = hoy.getMonth();
      const primerDia = new Date(y, m, 1).toISOString().split("T")[0];
      const ultimoDia = new Date(y, m + 1, 0).toISOString().split("T")[0];

      const res = await getComisiones({
        fechaCalculoDesde: primerDia,
        fechaCalculoHasta: ultimoDia,
        size: 100,
      });

      const items = res?.content || [];
      const acumulado = {
        usd: { pendiente: 0, cobrado: 0, cantidad: 0 },
        pen: { pendiente: 0, cobrado: 0, cantidad: 0 },
      };

      items.forEach((c) => {
        const mon = c.moneda === "PEN" ? "pen" : "usd";
        const monto = Number(c.montoComision || 0);
        acumulado[mon].cantidad += 1;

        if (c.estado === "Pendiente") {
          acumulado[mon].pendiente += monto;
        } else if (c.estado === "Pagada") {
          acumulado[mon].cobrado += monto;
        }
      });

      setDesgloseMes(acumulado);
    } catch (err) {
      console.error("Error al cargar desglose mensual del agente:", err);
    } finally {
      setLoadingMes(false);
    }
  }, [hoy]);

  /**
   * Carga listado paginado de comisiones del agente con filtros dinámicos
   */
  const cargarComisiones = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = {
        page,
        size: PER_PAGE,
        sortBy: "id",
        sortDir: "desc",
      };

      if (search.trim()) params.search = search.trim();
      if (tipoOperacionFilter !== "Todos") params.tipoOperacion = tipoOperacionFilter;
      if (estadoFilter !== "Todos") params.estado = estadoFilter;
      if (monedaFilter !== "Todas") params.moneda = monedaFilter;

      const data = await getComisiones(params);

      setComisiones(data?.content || []);
      setTotalPages(data?.totalPages || 1);
      setTotalItems(data?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar comisiones del agente:", err);
      setError(err.message || "No se pudieron obtener las comisiones del servidor.");
      setComisiones([]);
      setTotalPages(1);
      setTotalItems(0);
    } finally {
      setLoading(false);
    }
  }, [page, search, tipoOperacionFilter, estadoFilter, monedaFilter]);

  // Carga inicial y recargas
  useEffect(() => {
    cargarComisiones();
  }, [cargarComisiones]);

  useEffect(() => {
    cargarResumen();
    cargarDesgloseMesActual();
  }, [cargarResumen, cargarDesgloseMesActual]);

  /**
   * Restablece los filtros de búsqueda
   */
  const handleResetFilters = () => {
    setSearch("");
    setTipoOperacionFilter("Todos");
    setEstadoFilter("Todos");
    setMonedaFilter("Todas");
    setPage(1);
  };

  /**
   * Abre modal de ficha técnica para consultar el detalle de una comisión
   */
  const handleViewDetail = async (c) => {
    setLoadingDetail(true);
    setDetailComision(null);
    setDetailModalOpen(true);
    try {
      const detalle = await getComisionById(c.id);
      setDetailComision(detalle);
    } catch (err) {
      console.error("Error al consultar detalle de comisión:", err);
      setError(err.message || "No se pudo obtener el detalle de la comisión.");
      setDetailModalOpen(false);
    } finally {
      setLoadingDetail(false);
    }
  };

  /**
   * Formatea un monto con su prefijo de divisa
   */
  const formatMonto = (monto, moneda) => {
    if (monto === null || monto === undefined) return "—";
    const prefix = moneda === "PEN" ? "S/" : "US$";
    return `${prefix} ${Number(monto).toLocaleString("en-US", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}`;
  };

  /**
   * Obtiene la clase CSS para el badge de estado
   */
  const getEstadoBadgeClass = (estado) => {
    switch (estado) {
      case "Pagada":
        return "status-activo";
      case "Pendiente":
        return "status-pendiente";
      case "Cancelada":
        return "status-finalizado";
      default:
        return "status-finalizado";
    }
  };

  return (
    <AdminLayout title="Mis Comisiones">
      {/* Alerta de Error */}
      {error && (
        <div
          style={{
            background: "#f8d7da",
            color: "#721c24",
            padding: "12px 16px",
            borderRadius: "8px",
            marginBottom: "16px",
            border: "1px solid #f5c6cb",
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
          }}
        >
          <span>⚠️ {error}</span>
          <button
            onClick={() => setError("")}
            style={{
              background: "none",
              border: "none",
              cursor: "pointer",
              fontSize: "14px",
              color: "#721c24",
            }}
          >
            ✕
          </button>
        </div>
      )}

      {/* SECCIÓN 1: RESUMEN FINANCIERO GLOBAL SEGREGADO POR MONEDA */}
      {resumen && (
        <div style={{ marginBottom: "24px" }}>
          {/* Bloque USD */}
          <div style={{ marginBottom: "16px" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "8px", marginBottom: "10px" }}>
              <span style={{ fontSize: "16px" }}>💵</span>
              <h3
                style={{
                  fontSize: "13px",
                  fontWeight: "700",
                  color: "#333",
                  textTransform: "uppercase",
                  letterSpacing: "0.5px",
                  margin: 0,
                }}
              >
                Mis Comisiones en Dólares Americanos (USD)
              </h3>
            </div>
            <div className="admin-stat-grid">
              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Generado</p>
                  <p className="admin-stat-value" style={{ color: "#1a1a1a" }}>
                    US$ {Number(resumen.usd?.totalGenerado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadTotal || 0} operaciones registradas</p>
                </div>
                <div className="admin-stat-icon stat-icon-blue">📈</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Cobrado</p>
                  <p className="admin-stat-value" style={{ color: "#15803d" }}>
                    US$ {Number(resumen.usd?.totalPagado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadPagada || 0} liquidadas</p>
                </div>
                <div className="admin-stat-icon stat-icon-green">✅</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Pendiente de Cobro</p>
                  <p className="admin-stat-value" style={{ color: "#b45309" }}>
                    US$ {Number(resumen.usd?.totalPendiente || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadPendiente || 0} por liquidar</p>
                </div>
                <div className="admin-stat-icon stat-icon-gold">⏳</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Cancelado</p>
                  <p className="admin-stat-value" style={{ color: "#6b7280" }}>
                    US$ {Number(resumen.usd?.totalCancelado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadCancelada || 0} anuladas</p>
                </div>
                <div className="admin-stat-icon stat-icon-purple">🚫</div>
              </div>
            </div>
          </div>

          {/* Bloque PEN */}
          <div>
            <div style={{ display: "flex", alignItems: "center", gap: "8px", marginBottom: "10px" }}>
              <span style={{ fontSize: "16px" }}>🪙</span>
              <h3
                style={{
                  fontSize: "13px",
                  fontWeight: "700",
                  color: "#333",
                  textTransform: "uppercase",
                  letterSpacing: "0.5px",
                  margin: 0,
                }}
              >
                Mis Comisiones en Soles Peruanos (PEN)
              </h3>
            </div>
            <div className="admin-stat-grid">
              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Generado</p>
                  <p className="admin-stat-value" style={{ color: "#1a1a1a" }}>
                    S/ {Number(resumen.pen?.totalGenerado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadTotal || 0} operaciones registradas</p>
                </div>
                <div className="admin-stat-icon stat-icon-blue">📈</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Cobrado</p>
                  <p className="admin-stat-value" style={{ color: "#15803d" }}>
                    S/ {Number(resumen.pen?.totalPagado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadPagada || 0} liquidadas</p>
                </div>
                <div className="admin-stat-icon stat-icon-green">✅</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Pendiente de Cobro</p>
                  <p className="admin-stat-value" style={{ color: "#b45309" }}>
                    S/ {Number(resumen.pen?.totalPendiente || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadPendiente || 0} por liquidar</p>
                </div>
                <div className="admin-stat-icon stat-icon-gold">⏳</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Cancelado</p>
                  <p className="admin-stat-value" style={{ color: "#6b7280" }}>
                    S/ {Number(resumen.pen?.totalCancelado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadCancelada || 0} anuladas</p>
                </div>
                <div className="admin-stat-icon stat-icon-purple">🚫</div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* SECCIÓN 2: DESGLOSE DEL MES ACTUAL */}
      <div style={{ marginBottom: "24px" }}>
        <div style={{ display: "flex", alignItems: "center", gap: "8px", marginBottom: "12px" }}>
          <span style={{ fontSize: "16px" }}>📅</span>
          <h3
            style={{
              fontSize: "13px",
              fontWeight: "700",
              color: "#1a1a1a",
              textTransform: "uppercase",
              letterSpacing: "0.5px",
              margin: 0,
            }}
          >
            Rendimiento del Mes en Curso ({mesActualNombre})
          </h3>
        </div>

        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(320px, 1fr))", gap: "16px" }}>
          {/* Tarjeta Mes Actual USD */}
          <div
            className="admin-card"
            style={{
              padding: "18px 20px",
              background: "#ffffff",
              border: "1px solid #e2e8f0",
              borderRadius: "10px",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "12px" }}>
              <span style={{ fontSize: "13px", fontWeight: "700", color: "#1e293b" }}>
                💵 Mes Actual en Dólares (USD)
              </span>
              <span
                style={{
                  fontSize: "11px",
                  fontWeight: "600",
                  padding: "2px 8px",
                  borderRadius: "4px",
                  background: "rgba(59, 130, 246, 0.1)",
                  color: "#1d4ed8",
                }}
              >
                {desgloseMes.usd.cantidad} {desgloseMes.usd.cantidad === 1 ? "operación" : "operaciones"}
              </span>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px", borderTop: "1px solid #f1f5f9", paddingTop: "12px" }}>
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", textTransform: "uppercase", fontWeight: "600" }}>
                  Pendiente de Cobro
                </span>
                <p style={{ margin: "4px 0 0 0", fontSize: "18px", fontWeight: "800", color: "#b45309" }}>
                  US$ {desgloseMes.usd.pendiente.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </p>
              </div>
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", textTransform: "uppercase", fontWeight: "600" }}>
                  Total Cobrado
                </span>
                <p style={{ margin: "4px 0 0 0", fontSize: "18px", fontWeight: "800", color: "#15803d" }}>
                  US$ {desgloseMes.usd.cobrado.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </p>
              </div>
            </div>
          </div>

          {/* Tarjeta Mes Actual PEN */}
          <div
            className="admin-card"
            style={{
              padding: "18px 20px",
              background: "#ffffff",
              border: "1px solid #e2e8f0",
              borderRadius: "10px",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "12px" }}>
              <span style={{ fontSize: "13px", fontWeight: "700", color: "#1e293b" }}>
                🪙 Mes Actual en Soles (PEN)
              </span>
              <span
                style={{
                  fontSize: "11px",
                  fontWeight: "600",
                  padding: "2px 8px",
                  borderRadius: "4px",
                  background: "rgba(168, 85, 247, 0.1)",
                  color: "#7e22ce",
                }}
              >
                {desgloseMes.pen.cantidad} {desgloseMes.pen.cantidad === 1 ? "operación" : "operaciones"}
              </span>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px", borderTop: "1px solid #f1f5f9", paddingTop: "12px" }}>
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", textTransform: "uppercase", fontWeight: "600" }}>
                  Pendiente de Cobro
                </span>
                <p style={{ margin: "4px 0 0 0", fontSize: "18px", fontWeight: "800", color: "#b45309" }}>
                  S/ {desgloseMes.pen.pendiente.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </p>
              </div>
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", textTransform: "uppercase", fontWeight: "600" }}>
                  Total Cobrado
                </span>
                <p style={{ margin: "4px 0 0 0", fontSize: "18px", fontWeight: "800", color: "#15803d" }}>
                  S/ {desgloseMes.pen.cobrado.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* SECCIÓN 3: LISTADO DE COMISIONES (SOLO LECTURA) */}
      <div className="admin-card">
        {/* Encabezado y búsqueda */}
        <div className="admin-card-header">
          <p className="admin-card-title">Mis Comisiones Devengadas</p>
          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar por cliente o inmueble..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />
          </div>
        </div>

        {/* Barra de Filtros */}
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: "12px",
            alignItems: "center",
            padding: "14px 20px",
            borderBottom: "1px solid #edf2f7",
            background: "#fafafa",
          }}
        >
          {/* Tipo Operación */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Tipo:</span>
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "120px", padding: "6px 10px", fontSize: "13px" }}
              value={tipoOperacionFilter}
              onChange={(e) => {
                setTipoOperacionFilter(e.target.value);
                setPage(1);
              }}
            >
              <option value="Todos">Todos los tipos</option>
              <option value="Venta">Venta</option>
              <option value="Alquiler">Alquiler</option>
            </select>
          </div>

          {/* Estado */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Estado:</span>
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "130px", padding: "6px 10px", fontSize: "13px" }}
              value={estadoFilter}
              onChange={(e) => {
                setEstadoFilter(e.target.value);
                setPage(1);
              }}
            >
              <option value="Todos">Todos los estados</option>
              <option value="Pendiente">Pendiente</option>
              <option value="Pagada">Pagada</option>
              <option value="Cancelada">Cancelada</option>
            </select>
          </div>

          {/* Moneda */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Moneda:</span>
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "100px", padding: "6px 10px", fontSize: "13px" }}
              value={monedaFilter}
              onChange={(e) => {
                setMonedaFilter(e.target.value);
                setPage(1);
              }}
            >
              <option value="Todas">Todas</option>
              <option value="USD">USD ($)</option>
              <option value="PEN">PEN (S/)</option>
            </select>
          </div>

          {/* Botón Limpiar Filtros */}
          {(search ||
            tipoOperacionFilter !== "Todos" ||
            estadoFilter !== "Todos" ||
            monedaFilter !== "Todas") && (
            <button
              className="btn-admin"
              style={{
                background: "#e2e8f0",
                color: "#4a5568",
                padding: "6px 12px",
                fontSize: "12px",
                fontWeight: "600",
                borderRadius: "6px",
                border: "none",
                cursor: "pointer",
                display: "flex",
                alignItems: "center",
                gap: "4px",
              }}
              onClick={handleResetFilters}
            >
              ✕ Limpiar filtros
            </button>
          )}
        </div>

        {/* Tabla */}
        {loading ? (
          <div style={{ padding: "48px 0", textAlign: "center", color: "#666" }}>
            <p style={{ fontSize: "16px", fontWeight: "600" }}>Cargando comisiones...</p>
          </div>
        ) : comisiones.length === 0 ? (
          <EmptyState
            icon="💰"
            title="No tienes comisiones registradas con los criterios seleccionados"
            message="Las comisiones aparecen automáticamente cuando tus operaciones de venta se concretan o tus contratos de alquiler entran en vigencia."
          />
        ) : (
          <>
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    {COLUMNS.map((col) => (
                      <th key={col}>{col}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {comisiones.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <strong>#{c.id}</strong>
                      </td>
                      <td>
                        <span
                          style={{
                            display: "inline-block",
                            padding: "2px 8px",
                            borderRadius: "4px",
                            fontSize: "12px",
                            fontWeight: "600",
                            background:
                              c.tipoOperacion === "Venta"
                                ? "rgba(59, 130, 246, 0.1)"
                                : "rgba(168, 85, 247, 0.1)",
                            color: c.tipoOperacion === "Venta" ? "#1d4ed8" : "#7e22ce",
                          }}
                        >
                          {c.tipoOperacion}
                        </span>
                      </td>
                      <td>{c.clienteNombre || "—"}</td>
                      <td>
                        <span
                          title={c.propiedadTitulo}
                          style={{
                            display: "inline-block",
                            maxWidth: "180px",
                            overflow: "hidden",
                            textOverflow: "ellipsis",
                            whiteSpace: "nowrap",
                          }}
                        >
                          {c.propiedadTitulo || (c.propiedadId ? `Prop. #${c.propiedadId}` : "—")}
                        </span>
                      </td>
                      <td>{formatMonto(c.montoBase, c.moneda)}</td>
                      <td>{c.porcentaje ? `${Number(c.porcentaje).toFixed(0)}%` : "—"}</td>
                      <td>
                        <strong style={{ color: "#c9a84c", fontSize: "14px" }}>
                          {formatMonto(c.montoComision, c.moneda)}
                        </strong>
                      </td>
                      <td>
                        <span style={{ fontWeight: "700", color: "#475569" }}>{c.moneda}</span>
                      </td>
                      <td>
                        <span className={`status-badge ${getEstadoBadgeClass(c.estado)}`}>
                          {c.estado}
                        </span>
                      </td>
                      <td>{c.fechaCalculo || "—"}</td>
                      <td>{c.fechaPago || "—"}</td>
                      <td>
                        {/* Exclusivamente acción de lectura: Ver Detalle */}
                        <button
                          className="btn-admin-icon btn-view"
                          onClick={() => handleViewDetail(c)}
                          title="Ver detalle completo de mi comisión"
                        >
                          👁️
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <AdminPagination
              currentPage={page}
              totalPages={totalPages}
              totalItems={totalItems}
              perPage={PER_PAGE}
              onPageChange={setPage}
            />
          </>
        )}
      </div>

      {/* MODAL: FICHA TÉCNICA DETALLE (SOLO LECTURA) */}
      <Modal
        open={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        title={detailComision ? `Detalle de Comisión #${detailComision.id}` : "Detalle de Comisión"}
        footer={
          <button className="btn-admin btn-admin-primary" onClick={() => setDetailModalOpen(false)}>
            Cerrar
          </button>
        }
      >
        {loadingDetail ? (
          <div style={{ padding: "32px 0", textAlign: "center", color: "#666" }}>
            <p>Cargando información del servidor...</p>
          </div>
        ) : detailComision ? (
          <div style={{ display: "flex", flexDirection: "column", gap: "16px", fontSize: "13px" }}>
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                background: "#f9fafb",
                padding: "12px 16px",
                borderRadius: "8px",
                border: "1px solid #e5e7eb",
              }}
            >
              <div>
                <span style={{ fontSize: "11px", color: "#6b7280", textTransform: "uppercase" }}>
                  Estado de Liquidación
                </span>
                <div style={{ marginTop: "4px" }}>
                  <span className={`status-badge ${getEstadoBadgeClass(detailComision.estado)}`}>
                    {detailComision.estado}
                  </span>
                </div>
              </div>
              <div style={{ textAlign: "right" }}>
                <span style={{ fontSize: "11px", color: "#6b7280", textTransform: "uppercase" }}>
                  Monto de Mi Comisión
                </span>
                <p style={{ margin: "2px 0 0 0", fontSize: "18px", fontWeight: "800", color: "#c9a84c" }}>
                  {formatMonto(detailComision.montoComision, detailComision.moneda)}
                </p>
              </div>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Tipo de Operación</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>{detailComision.tipoOperacion}</p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Referencia de Origen</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.operacionId
                    ? `Operación de Venta #${detailComision.operacionId}`
                    : `Contrato de Alquiler #${detailComision.alquilerId}`}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Cliente Vinculado</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.clienteNombre || `Cliente #${detailComision.clienteId}`}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Moneda</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>{detailComision.moneda}</p>
              </div>

              <div style={{ gridColumn: "1 / -1", background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Inmueble / Propiedad</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.propiedadTitulo || `Propiedad #${detailComision.propiedadId}`}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Monto Base de Operación</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {formatMonto(detailComision.montoBase, detailComision.moneda)}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Porcentaje Aplicado</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.porcentaje ? `${Number(detailComision.porcentaje).toFixed(2)}%` : "—"}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Fecha de Cálculo</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>{detailComision.fechaCalculo || "—"}</p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Fecha de Liquidación / Pago</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.fechaPago || "Pendiente de liquidación"}
                </p>
              </div>
            </div>

            {detailComision.creadoEn && (
              <p style={{ fontSize: "11px", color: "#9ca3af", margin: "4px 0 0 0", textAlign: "right" }}>
                Registrado en sistema: {new Date(detailComision.creadoEn).toLocaleString()}
              </p>
            )}
          </div>
        ) : null}
      </Modal>
    </AdminLayout>
  );
}
