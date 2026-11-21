import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import ConfirmDialog from "../components/ConfirmDialog";
import AdminPagination from "../components/AdminPagination";
import { useAuth } from "../../auth/useAuth";
import {
  getComisiones,
  getComisionById,
  getResumenComisiones,
  createComision,
  pagarComision,
  cancelarComision,
  deleteComision,
} from "../services/comisionesService";
import { getOperaciones } from "../services/operacionesService";
import { getAlquileres } from "../services/alquileresService";
import { getUsuarios } from "../services/usuariosService";

const COLUMNS = [
  "ID",
  "Tipo",
  "Referencia",
  "Cliente",
  "Propiedad",
  "Asesor",
  "Monto Base",
  "%",
  "Comisión",
  "Estado",
  "F. Cálculo",
  "F. Pago",
  "Acciones",
];

export default function Comisiones() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Listado y paginación
  const [comisiones, setComisiones] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const PER_PAGE = 10;

  // Resumen financiero
  const [resumen, setResumen] = useState(null);
  const [loadingResumen, setLoadingResumen] = useState(false);

  // Filtros
  const [search, setSearch] = useState("");
  const [tipoOperacionFilter, setTipoOperacionFilter] = useState("Todos");
  const [estadoFilter, setEstadoFilter] = useState("Todos");
  const [monedaFilter, setMonedaFilter] = useState("Todas");
  const [agenteFilter, setAgenteFilter] = useState("Todos");
  const [fechaCalculoDesde, setFechaCalculoDesde] = useState("");
  const [fechaCalculoHasta, setFechaCalculoHasta] = useState("");
  const [fechaPagoDesde, setFechaPagoDesde] = useState("");
  const [fechaPagoHasta, setFechaPagoHasta] = useState("");

  // Catálogos
  const [agentesList, setAgentesList] = useState([]);
  const [ventasConcretadas, setVentasConcretadas] = useState([]);
  const [alquileresActivos, setAlquileresActivos] = useState([]);

  // Modal Registrar Comisión (Manual)
  const [modalOpen, setModalOpen] = useState(false);
  const [formTipo, setFormTipo] = useState("Venta");
  const [formOperacionId, setFormOperacionId] = useState("");
  const [formAlquilerId, setFormAlquilerId] = useState("");
  const [savingManual, setSavingManual] = useState(false);
  const [formError, setFormError] = useState("");

  // Modal Ver Detalle
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [detailComision, setDetailComision] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // Modal Registrar Pago
  const [pagarModalOpen, setPagarModalOpen] = useState(false);
  const [comisionAPagar, setComisionAPagar] = useState(null);
  const [fechaPagoInput, setFechaPagoInput] = useState(new Date().toISOString().split("T")[0]);
  const [savingPago, setSavingPago] = useState(false);
  const [pagarModalError, setPagarModalError] = useState("");

  // Modal Cancelar Comisión
  const [cancelarDialogOpen, setCancelarDialogOpen] = useState(false);
  const [comisionACancelar, setComisionACancelar] = useState(null);

  // Modal Eliminar Comisión
  const [eliminarDialogOpen, setEliminarDialogOpen] = useState(false);
  const [comisionAEliminar, setComisionAEliminar] = useState(null);

  /**
   * Carga el resumen financiero segregado por moneda (USD y PEN)
   */
  const cargarResumen = useCallback(async () => {
    setLoadingResumen(true);
    try {
      const data = await getResumenComisiones();
      setResumen(data);
    } catch (err) {
      console.error("Error al cargar resumen de comisiones:", err);
    } finally {
      setLoadingResumen(false);
    }
  }, []);

  /**
   * Carga la lista de agentes para el filtro de asesores (solo ADMIN)
   */
  const cargarAgentes = useCallback(async () => {
    if (!isAdmin) return;
    try {
      const agentes = await getUsuarios();
      setAgentesList(Array.isArray(agentes) ? agentes : []);
    } catch (err) {
      console.error("Error al cargar agentes:", err);
    }
  }, [isAdmin]);

  /**
   * Carga listado paginado de comisiones con filtros dinámicos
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
      if (agenteFilter !== "Todos") params.agenteId = agenteFilter;
      if (fechaCalculoDesde) params.fechaCalculoDesde = fechaCalculoDesde;
      if (fechaCalculoHasta) params.fechaCalculoHasta = fechaCalculoHasta;
      if (fechaPagoDesde) params.fechaPagoDesde = fechaPagoDesde;
      if (fechaPagoHasta) params.fechaPagoHasta = fechaPagoHasta;

      const data = await getComisiones(params);

      setComisiones(data?.content || []);
      setTotalPages(data?.totalPages || 1);
      setTotalItems(data?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar comisiones:", err);
      setError(err.message || "No se pudieron obtener las comisiones del servidor.");
      setComisiones([]);
      setTotalPages(1);
      setTotalItems(0);
    } finally {
      setLoading(false);
    }
  }, [
    page,
    search,
    tipoOperacionFilter,
    estadoFilter,
    monedaFilter,
    agenteFilter,
    fechaCalculoDesde,
    fechaCalculoHasta,
    fechaPagoDesde,
    fechaPagoHasta,
  ]);

  // Carga inicial y recarga al cambiar filtros o página
  useEffect(() => {
    cargarComisiones();
  }, [cargarComisiones]);

  useEffect(() => {
    cargarResumen();
    cargarAgentes();
  }, [cargarResumen, cargarAgentes]);

  /**
   * Restablece todos los filtros de búsqueda
   */
  const handleResetFilters = () => {
    setSearch("");
    setTipoOperacionFilter("Todos");
    setEstadoFilter("Todos");
    setMonedaFilter("Todas");
    setAgenteFilter("Todos");
    setFechaCalculoDesde("");
    setFechaCalculoHasta("");
    setFechaPagoDesde("");
    setFechaPagoHasta("");
    setPage(1);
  };

  /**
   * Abre modal para registrar manualmente una comisión
   */
  const openCreateModal = async () => {
    setFormTipo("Venta");
    setFormOperacionId("");
    setFormAlquilerId("");
    setFormError("");
    setModalOpen(true);

    try {
      const [resOps, resAlqs] = await Promise.all([
        getOperaciones({ estado: "Concretada", size: 100 }),
        getAlquileres({ estado: "Activo", size: 100 }),
      ]);
      setVentasConcretadas(resOps?.content || []);
      setAlquileresActivos(resAlqs?.content || []);
    } catch (err) {
      console.error("Error al cargar opciones para registrar comisión:", err);
      setFormError("No se pudieron cargar operaciones y alquileres elegibles.");
    }
  };

  /**
   * Guarda la nueva comisión manual enviando únicamente tipo y origen
   */
  const handleSaveManual = async () => {
    setFormError("");

    if (formTipo === "Venta" && !formOperacionId) {
      setFormError("Debes seleccionar una operación de venta concretada.");
      return;
    }
    if (formTipo === "Alquiler" && !formAlquilerId) {
      setFormError("Debes seleccionar un contrato de alquiler activo.");
      return;
    }

    setSavingManual(true);
    try {
      const payload = {
        tipoOperacion: formTipo,
        operacionId: formTipo === "Venta" ? Number(formOperacionId) : undefined,
        alquilerId: formTipo === "Alquiler" ? Number(formAlquilerId) : undefined,
      };

      const creada = await createComision(payload);
      setFeedback(`Comisión #${creada.id} generada con éxito.`);
      setModalOpen(false);
      cargarComisiones();
      cargarResumen();
    } catch (err) {
      console.error("Error al registrar comisión manual:", err);
      setFormError(err.message || "Error al registrar la comisión en el servidor.");
    } finally {
      setSavingManual(false);
    }
  };

  /**
   * Abre modal de ficha técnica para consultar el detalle completo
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
   * Abre modal para registrar el pago de una comisión
   */
  const openPagarModal = (c) => {
    setComisionAPagar(c);
    setFechaPagoInput(new Date().toISOString().split("T")[0]);
    setPagarModalError("");
    setPagarModalOpen(true);
  };

  /**
   * Confirma y registra el pago de la comisión
   */
  const handleConfirmarPago = async () => {
    if (!comisionAPagar) return;
    setSavingPago(true);
    setPagarModalError("");
    try {
      await pagarComision(comisionAPagar.id, { fechaPago: fechaPagoInput });
      setFeedback(`Pago de la comisión #${comisionAPagar.id} registrado exitosamente.`);
      setPagarModalOpen(false);
      cargarComisiones();
      cargarResumen();
    } catch (err) {
      console.error("Error al pagar comisión:", err);
      setPagarModalError(err.message || "No se pudo registrar el pago de la comisión.");
    } finally {
      setSavingPago(false);
    }
  };

  /**
   * Abre diálogo de confirmación para cancelar una comisión
   */
  const askCancelar = (c) => {
    setComisionACancelar(c);
    setCancelarDialogOpen(true);
  };

  /**
   * Ejecuta la cancelación de la comisión
   */
  const handleConfirmarCancelar = async () => {
    if (!comisionACancelar) return;
    try {
      await cancelarComision(comisionACancelar.id);
      setFeedback(`Comisión #${comisionACancelar.id} cancelada exitosamente.`);
      setCancelarDialogOpen(false);
      cargarComisiones();
      cargarResumen();
    } catch (err) {
      console.error("Error al cancelar comisión:", err);
      setError(err.message || "No se pudo cancelar la comisión.");
      setCancelarDialogOpen(false);
    }
  };

  /**
   * Abre diálogo de confirmación para eliminar una comisión
   */
  const askDelete = (c) => {
    setComisionAEliminar(c);
    setEliminarDialogOpen(true);
  };

  /**
   * Ejecuta la eliminación física de la comisión
   */
  const handleConfirmarEliminar = async () => {
    if (!comisionAEliminar) return;
    try {
      await deleteComision(comisionAEliminar.id);
      setFeedback(`Comisión #${comisionAEliminar.id} eliminada permanentemente.`);
      setEliminarDialogOpen(false);
      cargarComisiones();
      cargarResumen();
    } catch (err) {
      console.error("Error al eliminar comisión:", err);
      setError(err.message || "No se pudo eliminar la comisión.");
      setEliminarDialogOpen(false);
    }
  };

  /**
   * Formatea un monto con su prefijo de moneda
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

  // Ítem seleccionado en el modal de registro manual
  const opSeleccionada =
    formTipo === "Venta"
      ? ventasConcretadas.find((o) => String(o.id) === String(formOperacionId))
      : null;

  const alqSeleccionado =
    formTipo === "Alquiler"
      ? alquileresActivos.find((a) => String(a.id) === String(formAlquilerId))
      : null;

  return (
    <AdminLayout title="Gestión de Comisiones">
      {/* Alerta de Feedback */}
      {feedback && (
        <div
          style={{
            background: "#d4edda",
            color: "#155724",
            padding: "12px 16px",
            borderRadius: "8px",
            marginBottom: "16px",
            fontWeight: "500",
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            border: "1px solid #c3e6cb",
          }}
        >
          <span>✅ {feedback}</span>
          <button
            onClick={() => setFeedback("")}
            style={{
              background: "none",
              border: "none",
              cursor: "pointer",
              fontSize: "14px",
              color: "#155724",
            }}
          >
            ✕
          </button>
        </div>
      )}

      {/* Alerta de Error Global */}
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

      {/* Resumen Financiero Segregado por Moneda */}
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
                Comisiones en Dólares Americanos (USD)
              </h3>
            </div>
            <div className="admin-stat-grid">
              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Generado</p>
                  <p className="admin-stat-value" style={{ color: "#1a1a1a" }}>
                    US$ {Number(resumen.usd?.totalGenerado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadTotal || 0} comisiones registradas</p>
                </div>
                <div className="admin-stat-icon stat-icon-blue">📈</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Pagado</p>
                  <p className="admin-stat-value" style={{ color: "#15803d" }}>
                    US$ {Number(resumen.usd?.totalPagado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadPagada || 0} liquidadas</p>
                </div>
                <div className="admin-stat-icon stat-icon-green">✅</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Pendiente</p>
                  <p className="admin-stat-value" style={{ color: "#b45309" }}>
                    US$ {Number(resumen.usd?.totalPendiente || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.usd?.cantidadPendiente || 0} por liquidar</p>
                </div>
                <div className="admin-stat-icon stat-icon-gold">⏳</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Cancelado</p>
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
                Comisiones en Soles Peruanos (PEN)
              </h3>
            </div>
            <div className="admin-stat-grid">
              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Generado</p>
                  <p className="admin-stat-value" style={{ color: "#1a1a1a" }}>
                    S/ {Number(resumen.pen?.totalGenerado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadTotal || 0} comisiones registradas</p>
                </div>
                <div className="admin-stat-icon stat-icon-blue">📈</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Pagado</p>
                  <p className="admin-stat-value" style={{ color: "#15803d" }}>
                    S/ {Number(resumen.pen?.totalPagado || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadPagada || 0} liquidadas</p>
                </div>
                <div className="admin-stat-icon stat-icon-green">✅</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Pendiente</p>
                  <p className="admin-stat-value" style={{ color: "#b45309" }}>
                    S/ {Number(resumen.pen?.totalPendiente || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                  </p>
                  <p className="admin-stat-sub">{resumen.pen?.cantidadPendiente || 0} por liquidar</p>
                </div>
                <div className="admin-stat-icon stat-icon-gold">⏳</div>
              </div>

              <div className="admin-stat-card">
                <div className="admin-stat-info">
                  <p className="admin-stat-label">Total Cancelado</p>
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

      {/* Tarjeta Principal de Listado */}
      <div className="admin-card">
        {/* Encabezado y búsqueda */}
        <div className="admin-card-header">
          <p className="admin-card-title">Listado de Comisiones</p>
          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar por asesor, cliente o inmueble..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />
            {isAdmin && (
              <button className="btn-admin btn-admin-primary" onClick={openCreateModal}>
                + Registrar comisión
              </button>
            )}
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

          {/* Asesor (solo ADMIN) */}
          {isAdmin && (
            <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
              <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Asesor:</span>
              <select
                className="admin-form-control"
                style={{ width: "auto", minWidth: "160px", padding: "6px 10px", fontSize: "13px" }}
                value={agenteFilter}
                onChange={(e) => {
                  setAgenteFilter(e.target.value);
                  setPage(1);
                }}
              >
                <option value="Todos">Todos los asesores</option>
                {agentesList.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.nombre} {a.cargo ? `(${a.cargo})` : ""}
                  </option>
                ))}
              </select>
            </div>
          )}

          {/* Fechas Cálculo */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Cálculo desde:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaCalculoDesde}
              onChange={(e) => {
                setFechaCalculoDesde(e.target.value);
                setPage(1);
              }}
            />
            <span style={{ fontSize: "12px", color: "#888" }}>hasta:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaCalculoHasta}
              onChange={(e) => {
                setFechaCalculoHasta(e.target.value);
                setPage(1);
              }}
            />
          </div>

          {/* Fechas Pago */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Pago desde:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaPagoDesde}
              onChange={(e) => {
                setFechaPagoDesde(e.target.value);
                setPage(1);
              }}
            />
            <span style={{ fontSize: "12px", color: "#888" }}>hasta:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaPagoHasta}
              onChange={(e) => {
                setFechaPagoHasta(e.target.value);
                setPage(1);
              }}
            />
          </div>

          {/* Botón Limpiar Filtros */}
          {(search ||
            tipoOperacionFilter !== "Todos" ||
            estadoFilter !== "Todos" ||
            monedaFilter !== "Todas" ||
            agenteFilter !== "Todos" ||
            fechaCalculoDesde ||
            fechaCalculoHasta ||
            fechaPagoDesde ||
            fechaPagoHasta) && (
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

        {/* Contenido de la Tabla */}
        {loading ? (
          <div style={{ padding: "48px 0", textAlign: "center", color: "#666" }}>
            <p style={{ fontSize: "16px", fontWeight: "600" }}>Cargando comisiones...</p>
          </div>
        ) : comisiones.length === 0 ? (
          <EmptyState
            icon="💰"
            title="No se encontraron comisiones"
            message="No hay comisiones que coincidan con los criterios de búsqueda o filtros seleccionados."
            action={
              isAdmin && (
                <button className="btn-admin btn-admin-primary" onClick={openCreateModal}>
                  + Registrar comisión
                </button>
              )
            }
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
                  {comisiones.map((c) => {
                    const refLabel = c.operacionId
                      ? `Venta #${c.operacionId}`
                      : c.alquilerId
                      ? `Alquiler #${c.alquilerId}`
                      : "—";

                    return (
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
                              background: c.tipoOperacion === "Venta" ? "rgba(59, 130, 246, 0.1)" : "rgba(168, 85, 247, 0.1)",
                              color: c.tipoOperacion === "Venta" ? "#1d4ed8" : "#7e22ce",
                            }}
                          >
                            {c.tipoOperacion}
                          </span>
                        </td>
                        <td>
                          <span style={{ fontSize: "13px", fontWeight: "500", color: "#4b5563" }}>
                            {refLabel}
                          </span>
                        </td>
                        <td>{c.clienteNombre || "—"}</td>
                        <td>
                          <span title={c.propiedadTitulo} style={{ display: "inline-block", maxWidth: "160px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                            {c.propiedadTitulo || (c.propiedadId ? `Prop. #${c.propiedadId}` : "—")}
                          </span>
                        </td>
                        <td>
                          <strong>{c.agenteNombre || (c.agenteId ? `Asesor #${c.agenteId}` : "—")}</strong>
                        </td>
                        <td>{formatMonto(c.montoBase, c.moneda)}</td>
                        <td>{c.porcentaje ? `${Number(c.porcentaje).toFixed(0)}%` : "—"}</td>
                        <td>
                          <strong style={{ color: "#c9a84c", fontSize: "14px" }}>
                            {formatMonto(c.montoComision, c.moneda)}
                          </strong>
                        </td>
                        <td>
                          <span className={`status-badge ${getEstadoBadgeClass(c.estado)}`}>
                            {c.estado}
                          </span>
                        </td>
                        <td>{c.fechaCalculo || "—"}</td>
                        <td>{c.fechaPago || "—"}</td>
                        <td>
                          <div className="td-actions" style={{ display: "flex", gap: "6px", alignItems: "center" }}>
                            {/* Ver Detalle */}
                            <button
                              className="btn-admin-icon btn-view"
                              onClick={() => handleViewDetail(c)}
                              title="Ver detalle de comisión"
                            >
                              👁️
                            </button>

                            {/* Pagar (solo ADMIN y si Pendiente) */}
                            {isAdmin && c.estado === "Pendiente" && (
                              <button
                                className="btn-admin-icon"
                                onClick={() => openPagarModal(c)}
                                title="Registrar liquidación / pago"
                                style={{ background: "rgba(16, 185, 129, 0.15)", color: "#059669" }}
                              >
                                💳
                              </button>
                            )}

                            {/* Cancelar (solo ADMIN y si Pendiente) */}
                            {isAdmin && c.estado === "Pendiente" && (
                              <button
                                className="btn-admin-icon"
                                onClick={() => askCancelar(c)}
                                title="Cancelar comisión"
                                style={{ background: "rgba(245, 158, 11, 0.15)", color: "#d97706" }}
                              >
                                🚫
                              </button>
                            )}

                            {/* Eliminar (solo ADMIN, deshabilitado si Pagada) */}
                            {isAdmin && (
                              <button
                                className="btn-admin-icon btn-delete"
                                onClick={() => askDelete(c)}
                                title={c.estado === "Pagada" ? "No se puede eliminar una comisión pagada" : "Eliminar comisión"}
                                disabled={c.estado === "Pagada"}
                                style={c.estado === "Pagada" ? { opacity: 0.35, cursor: "not-allowed" } : {}}
                              >
                                🗑️
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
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

      {/* MODAL 1: REGISTRAR COMISIÓN MANUAL */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Registrar Comisión Manual"
        footer={
          <>
            <button className="btn-cancel" onClick={() => setModalOpen(false)} disabled={savingManual}>
              Cancelar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleSaveManual}
              disabled={savingManual || (formTipo === "Venta" ? !formOperacionId : !formAlquilerId)}
            >
              {savingManual ? "Generando comisión..." : "Generar Comisión"}
            </button>
          </>
        }
      >
        <div className="admin-form">
          {formError && (
            <div
              style={{
                background: "#fee2e2",
                color: "#991b1b",
                padding: "10px 14px",
                borderRadius: "6px",
                marginBottom: "14px",
                fontSize: "13px",
                border: "1px solid #fecaca",
              }}
            >
              ⚠️ {formError}
            </div>
          )}

          <div className="admin-form-group" style={{ marginBottom: "16px" }}>
            <label className="admin-form-label">Tipo de Operación Comercial *</label>
            <select
              className="admin-form-control"
              value={formTipo}
              onChange={(e) => {
                setFormTipo(e.target.value);
                setFormOperacionId("");
                setFormAlquilerId("");
                setFormError("");
              }}
            >
              <option value="Venta">Venta (Comisión fija 3%)</option>
              <option value="Alquiler">Alquiler (Comisión fija 100% de 1 mes)</option>
            </select>
            <span style={{ fontSize: "11px", color: "#666", marginTop: "4px", display: "block" }}>
              {formTipo === "Venta"
                ? "Solo pueden comisionarse operaciones de venta en estado 'Concretada'."
                : "Solo pueden comisionarse contratos de alquiler en estado 'Activo'."}
            </span>
          </div>

          {formTipo === "Venta" ? (
            <div className="admin-form-group" style={{ marginBottom: "16px" }}>
              <label className="admin-form-label">Operación de Venta Concretada *</label>
              <select
                className="admin-form-control"
                value={formOperacionId}
                onChange={(e) => setFormOperacionId(e.target.value)}
              >
                <option value="">Seleccionar venta concretada ▼</option>
                {ventasConcretadas.map((op) => (
                  <option key={op.id} value={op.id}>
                    Op. #{op.id} — {op.propiedadTitulo || `Prop #${op.propiedadId}`} — {op.moneda}{" "}
                    {Number(op.monto).toLocaleString("en-US")} ({op.agenteNombre || `Asesor #${op.agenteId}`})
                  </option>
                ))}
              </select>
            </div>
          ) : (
            <div className="admin-form-group" style={{ marginBottom: "16px" }}>
              <label className="admin-form-label">Contrato de Alquiler Activo *</label>
              <select
                className="admin-form-control"
                value={formAlquilerId}
                onChange={(e) => setFormAlquilerId(e.target.value)}
              >
                <option value="">Seleccionar alquiler activo ▼</option>
                {alquileresActivos.map((alq) => (
                  <option key={alq.id} value={alq.id}>
                    Alq. #{alq.id} — {alq.propiedadTitulo || `Prop #${alq.propiedadId}`} — {alq.moneda}{" "}
                    {Number(alq.montoMensual).toLocaleString("en-US")}/mes ({alq.agenteNombre || `Asesor #${alq.agenteId}`})
                  </option>
                ))}
              </select>
            </div>
          )}

          {/* Previsualización del cálculo generado por el backend */}
          {opSeleccionada && (
            <div
              style={{
                background: "rgba(201, 168, 76, 0.08)",
                border: "1px solid rgba(201, 168, 76, 0.25)",
                borderRadius: "8px",
                padding: "16px",
                fontSize: "13px",
              }}
            >
              <p style={{ fontWeight: "700", color: "#1a1a1a", marginBottom: "8px" }}>
                📋 Resumen del cálculo para Venta #{opSeleccionada.id}
              </p>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px", color: "#444" }}>
                <div>
                  <strong>Cliente:</strong> {opSeleccionada.clienteNombreCompleto || opSeleccionada.clienteNombre || "—"}
                </div>
                <div>
                  <strong>Asesor asignado:</strong> {opSeleccionada.agenteNombre || `Asesor #${opSeleccionada.agenteId}`}
                </div>
                <div>
                  <strong>Inmueble:</strong> {opSeleccionada.propiedadTitulo || `Propiedad #${opSeleccionada.propiedadId}`}
                </div>
                <div>
                  <strong>Monto base:</strong> {formatMonto(opSeleccionada.monto, opSeleccionada.moneda)}
                </div>
                <div>
                  <strong>Porcentaje:</strong> 3.00%
                </div>
                <div>
                  <strong>Moneda:</strong> {opSeleccionada.moneda}
                </div>
              </div>
              <div
                style={{
                  marginTop: "12px",
                  paddingTop: "10px",
                  borderTop: "1px solid rgba(201, 168, 76, 0.3)",
                  fontSize: "14px",
                  color: "#1a1a1a",
                }}
              >
                💰 Comisión a generar:{" "}
                <strong style={{ color: "#c9a84c" }}>
                  {formatMonto(Number(opSeleccionada.monto) * 0.03, opSeleccionada.moneda)}
                </strong>
              </div>
            </div>
          )}

          {alqSeleccionado && (
            <div
              style={{
                background: "rgba(201, 168, 76, 0.08)",
                border: "1px solid rgba(201, 168, 76, 0.25)",
                borderRadius: "8px",
                padding: "16px",
                fontSize: "13px",
              }}
            >
              <p style={{ fontWeight: "700", color: "#1a1a1a", marginBottom: "8px" }}>
                📋 Resumen del cálculo para Alquiler #{alqSeleccionado.id}
              </p>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px", color: "#444" }}>
                <div>
                  <strong>Cliente:</strong> {alqSeleccionado.clienteNombreCompleto || alqSeleccionado.clienteNombre || "—"}
                </div>
                <div>
                  <strong>Asesor asignado:</strong> {alqSeleccionado.agenteNombre || `Asesor #${alqSeleccionado.agenteId}`}
                </div>
                <div>
                  <strong>Inmueble:</strong> {alqSeleccionado.propiedadTitulo || `Propiedad #${alqSeleccionado.propiedadId}`}
                </div>
                <div>
                  <strong>Monto mensual:</strong> {formatMonto(alqSeleccionado.montoMensual, alqSeleccionado.moneda)}
                </div>
                <div>
                  <strong>Porcentaje:</strong> 100.00% (1 mes)
                </div>
                <div>
                  <strong>Moneda:</strong> {alqSeleccionado.moneda}
                </div>
              </div>
              <div
                style={{
                  marginTop: "12px",
                  paddingTop: "10px",
                  borderTop: "1px solid rgba(201, 168, 76, 0.3)",
                  fontSize: "14px",
                  color: "#1a1a1a",
                }}
              >
                💰 Comisión a generar:{" "}
                <strong style={{ color: "#c9a84c" }}>
                  {formatMonto(alqSeleccionado.montoMensual, alqSeleccionado.moneda)}
                </strong>
              </div>
            </div>
          )}
        </div>
      </Modal>

      {/* MODAL 2: REGISTRAR PAGO */}
      <Modal
        open={pagarModalOpen}
        onClose={() => setPagarModalOpen(false)}
        title={`Registrar Pago de Comisión #${comisionAPagar?.id || ""}`}
        footer={
          <>
            <button className="btn-cancel" onClick={() => setPagarModalOpen(false)} disabled={savingPago}>
              Cancelar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleConfirmarPago}
              disabled={savingPago || !fechaPagoInput}
            >
              {savingPago ? "Registrando pago..." : "Confirmar Pago"}
            </button>
          </>
        }
      >
        <div className="admin-form">
          {pagarModalError && (
            <div
              style={{
                background: "#fee2e2",
                color: "#991b1b",
                padding: "10px 14px",
                borderRadius: "6px",
                marginBottom: "14px",
                fontSize: "13px",
                border: "1px solid #fecaca",
              }}
            >
              ⚠️ {pagarModalError}
            </div>
          )}

          {comisionAPagar && (
            <div
              style={{
                background: "#f9fafb",
                border: "1px solid #e5e7eb",
                borderRadius: "8px",
                padding: "16px",
                marginBottom: "16px",
                fontSize: "13px",
              }}
            >
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px" }}>
                <div>
                  <span style={{ color: "#6b7280" }}>Asesor beneficiario:</span>
                  <p style={{ fontWeight: "700", margin: "2px 0 0 0" }}>{comisionAPagar.agenteNombre}</p>
                </div>
                <div>
                  <span style={{ color: "#6b7280" }}>Tipo de Operación:</span>
                  <p style={{ fontWeight: "700", margin: "2px 0 0 0" }}>{comisionAPagar.tipoOperacion}</p>
                </div>
                <div>
                  <span style={{ color: "#6b7280" }}>Monto base:</span>
                  <p style={{ margin: "2px 0 0 0" }}>{formatMonto(comisionAPagar.montoBase, comisionAPagar.moneda)}</p>
                </div>
                <div>
                  <span style={{ color: "#6b7280" }}>Monto a liquidar:</span>
                  <p style={{ fontWeight: "800", color: "#15803d", fontSize: "16px", margin: "2px 0 0 0" }}>
                    {formatMonto(comisionAPagar.montoComision, comisionAPagar.moneda)}
                  </p>
                </div>
              </div>
            </div>
          )}

          <div className="admin-form-group">
            <label className="admin-form-label">Fecha efectiva de pago *</label>
            <input
              type="date"
              className="admin-form-control"
              value={fechaPagoInput}
              max={new Date().toISOString().split("T")[0]}
              onChange={(e) => setFechaPagoInput(e.target.value)}
            />
            <span style={{ fontSize: "11px", color: "#666", marginTop: "4px", display: "block" }}>
              ℹ️ Al liquidar la comisión, su estado pasará a 'Pagada' y quedará protegida contra eliminación.
            </span>
          </div>
        </div>
      </Modal>

      {/* MODAL 3: FICHA TÉCNICA DETALLE */}
      <Modal
        open={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        title={detailComision ? `Ficha de Comisión #${detailComision.id}` : "Detalle de Comisión"}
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
                <span style={{ fontSize: "11px", color: "#6b7280", textTransform: "uppercase" }}>Estado de la Comisión</span>
                <div style={{ marginTop: "4px" }}>
                  <span className={`status-badge ${getEstadoBadgeClass(detailComision.estado)}`}>
                    {detailComision.estado}
                  </span>
                </div>
              </div>
              <div style={{ textAlign: "right" }}>
                <span style={{ fontSize: "11px", color: "#6b7280", textTransform: "uppercase" }}>Monto de Comisión</span>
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
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Asesor Responsable</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.agenteNombre || `Asesor #${detailComision.agenteId}`}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Cliente Vinculado</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.clienteNombre || `Cliente #${detailComision.clienteId}`}
                </p>
              </div>

              <div style={{ gridColumn: "1 / -1", background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Inmueble / Propiedad</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.propiedadTitulo || `Propiedad #${detailComision.propiedadId}`}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Monto Base</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {formatMonto(detailComision.montoBase, detailComision.moneda)}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Porcentaje de Comisión</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>
                  {detailComision.porcentaje ? `${Number(detailComision.porcentaje).toFixed(2)}%` : "—"}
                </p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Fecha de Cálculo</span>
                <p style={{ fontWeight: "600", margin: "4px 0 0 0" }}>{detailComision.fechaCalculo || "—"}</p>
              </div>

              <div style={{ background: "#fff", padding: "12px", border: "1px solid #f0f0f0", borderRadius: "8px" }}>
                <span style={{ color: "#6b7280", fontSize: "11px", textTransform: "uppercase" }}>Fecha de Pago</span>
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

      {/* DIÁLOGO CANCELAR */}
      <ConfirmDialog
        open={cancelarDialogOpen}
        onClose={() => setCancelarDialogOpen(false)}
        onConfirm={handleConfirmarCancelar}
        title="¿Cancelar comisión comercial?"
        message={`¿Estás seguro de cancelar la comisión #${comisionACancelar?.id} (${comisionACancelar?.tipoOperacion}) del asesor ${comisionACancelar?.agenteNombre}? La comisión pasará a estado 'Cancelada'.`}
      />

      {/* DIÁLOGO ELIMINAR */}
      <ConfirmDialog
        open={eliminarDialogOpen}
        onClose={() => setEliminarDialogOpen(false)}
        onConfirm={handleConfirmarEliminar}
        title="¿Eliminar registro de comisión?"
        message={`Esta acción eliminará permanentemente la comisión #${comisionAEliminar?.id}. Esta operación solo es válida para comisiones en estado 'Pendiente' o 'Cancelada'.`}
      />
    </AdminLayout>
  );
}
