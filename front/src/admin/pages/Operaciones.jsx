import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import ConfirmDialog from "../components/ConfirmDialog";
import AdminPagination from "../components/AdminPagination";
import { useAuth } from "../../auth/useAuth";
import {
  getOperaciones,
  getOperacionById,
  createOperacion,
  updateOperacion,
  updateEstadoOperacion,
  deleteOperacion,
} from "../services/operacionesService";
import { getClientes } from "../services/clientesService";
import { getPropiedades } from "../services/propiedadesService";
import { getUsuarios } from "../services/usuariosService";

const ESTADOS_OPERACION = ["En negociación", "Reservada", "Concretada", "Cancelada"];
const MONEDAS = ["USD", "PEN"];
const COLUMNS = ["ID", "Cliente", "Propiedad", "Asesor", "Monto", "Fecha", "Estado", "Acciones"];

const INITIAL_FORM = {
  clienteId: "",
  propiedadId: "",
  agenteId: "",
  tipo: "Venta",
  monto: "",
  moneda: "USD",
  fecha: new Date().toISOString().split("T")[0],
  estado: "En negociación",
  observaciones: "",
};

export default function Operaciones() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Listado y paginación
  const [operaciones, setOperaciones] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const PER_PAGE = 10;

  // Filtros de búsqueda
  const [search, setSearch] = useState("");
  const [estadoFilter, setEstadoFilter] = useState("Todos");
  const [monedaFilter, setMonedaFilter] = useState("Todas");
  const [fechaDesde, setFechaDesde] = useState("");
  const [fechaHasta, setFechaHasta] = useState("");
  const [agenteFilter, setAgenteFilter] = useState("Todos");

  // Catálogos auxiliares
  const [agentesList, setAgentesList] = useState([]);
  const [clientesList, setClientesList] = useState([]);
  const [propiedadesList, setPropiedadesList] = useState([]);
  const [catalogosCargados, setCatalogosCargados] = useState(false);

  // Modal Crear / Editar
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(INITIAL_FORM);
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  // Modal Cambio de Estado
  const [estadoModalOpen, setEstadoModalOpen] = useState(false);
  const [selectedOperacion, setSelectedOperacion] = useState(null);
  const [nuevoEstado, setNuevoEstado] = useState("En negociación");
  const [estadoObservaciones, setEstadoObservaciones] = useState("");
  const [savingEstado, setSavingEstado] = useState(false);
  const [estadoModalError, setEstadoModalError] = useState("");

  // Modal Ver Detalle
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [detailOperacion, setDetailOperacion] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // Modal Confirmar Eliminación
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [deletingId, setDeletingId] = useState(null);

  /**
   * Carga la lista de agentes si el usuario es ADMIN.
   */
  useEffect(() => {
    if (isAdmin) {
      getUsuarios()
        .then((data) => {
          if (Array.isArray(data)) {
            setAgentesList(data.filter((a) => a.estado === "Activo" || a.rol === "AGENTE"));
          }
        })
        .catch((err) => console.error("Error al cargar agentes:", err));
    }
  }, [isAdmin]);

  /**
   * Carga catálogos de clientes y propiedades para los formularios.
   */
  const cargarCatalogosFormulario = useCallback(async () => {
    try {
      const [resClientes, resPropiedades] = await Promise.all([
        getClientes({ estado: "Activo", size: 100 }),
        getPropiedades({ operacion: "Venta", estado: "Disponible", activo: true, size: 100 }),
      ]);

      setClientesList(resClientes?.content || []);
      setPropiedadesList(resPropiedades?.content || []);
      setCatalogosCargados(true);
    } catch (err) {
      console.error("Error al cargar catálogos para formulario:", err);
    }
  }, []);

  /**
   * Carga el listado paginado de operaciones desde el backend.
   */
  const cargarOperaciones = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = {
        page,
        size: PER_PAGE,
        sortBy: "id",
        sortDir: "desc",
      };

      if (search && search.trim()) {
        params.search = search.trim();
      }
      if (estadoFilter && estadoFilter !== "Todos") {
        params.estado = estadoFilter;
      }
      if (monedaFilter && monedaFilter !== "Todas") {
        params.moneda = monedaFilter;
      }
      if (fechaDesde) {
        params.fechaDesde = fechaDesde;
      }
      if (fechaHasta) {
        params.fechaHasta = fechaHasta;
      }
      if (isAdmin && agenteFilter && agenteFilter !== "Todos") {
        params.agenteId = Number(agenteFilter);
      }

      const res = await getOperaciones(params);
      setOperaciones(res?.content || []);
      setTotalPages(Math.max(1, res?.totalPages || 1));
      setTotalItems(res?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar operaciones:", err);
      setError(err.message || "Error al conectar con el servidor para obtener las operaciones.");
    } finally {
      setLoading(false);
    }
  }, [page, search, estadoFilter, monedaFilter, fechaDesde, fechaHasta, agenteFilter, isAdmin]);

  useEffect(() => {
    cargarOperaciones();
  }, [cargarOperaciones]);

  /**
   * Resetea todos los filtros de búsqueda.
   */
  const handleLimpiarFiltros = () => {
    setSearch("");
    setEstadoFilter("Todos");
    setMonedaFilter("Todas");
    setFechaDesde("");
    setFechaHasta("");
    setAgenteFilter("Todos");
    setPage(1);
  };

  /**
   * Abre modal para registrar una nueva operación.
   */
  const openCreate = async () => {
    setEditingId(null);
    setFormError("");
    setForm({
      ...INITIAL_FORM,
      agenteId: isAdmin ? "" : (usuario?.id ? String(usuario.id) : ""),
      fecha: new Date().toISOString().split("T")[0],
    });
    if (!catalogosCargados) {
      await cargarCatalogosFormulario();
    }
    setModalOpen(true);
  };

  /**
   * Abre modal para editar una operación existente.
   */
  const openEdit = async (o) => {
    setEditingId(o.id);
    setFormError("");
    try {
      const detalle = await getOperacionById(o.id);
      if (!catalogosCargados) {
        await cargarCatalogosFormulario();
      }

      // Si la propiedad de la operación no está en la lista (por ej. si está Reservada o Vendida), agregarla
      setPropiedadesList((prev) => {
        if (!prev.some((p) => p.id === detalle.propiedadId)) {
          return [
            {
              id: detalle.propiedadId,
              titulo: detalle.propiedadTitulo || `Propiedad #${detalle.propiedadId}`,
              precio: detalle.propiedadPrecio,
              moneda: detalle.propiedadMoneda,
              operacion: "Venta",
              estado: detalle.propiedadEstado,
            },
            ...prev,
          ];
        }
        return prev;
      });

      // Si el cliente no está en la lista, agregarlo
      setClientesList((prev) => {
        if (!prev.some((c) => c.id === detalle.clienteId)) {
          return [
            {
              id: detalle.clienteId,
              nombre: detalle.clienteNombre,
              apellido: detalle.clienteApellido,
              email: detalle.clienteEmail,
            },
            ...prev,
          ];
        }
        return prev;
      });

      setForm({
        clienteId: String(detalle.clienteId || ""),
        propiedadId: String(detalle.propiedadId || ""),
        agenteId: String(detalle.agenteId || ""),
        tipo: detalle.tipo || "Venta",
        monto: detalle.monto ? String(detalle.monto) : "",
        moneda: detalle.moneda || "USD",
        fecha: detalle.fecha || "",
        estado: detalle.estado || "En negociación",
        observaciones: detalle.observaciones || "",
      });

      setModalOpen(true);
    } catch (err) {
      console.error("Error al obtener detalle de la operación para edición:", err);
      setError(err.message || "No se pudo cargar la operación para editar.");
    }
  };

  /**
   * Al seleccionar una propiedad en el formulario, sugiere el precio, moneda y agente.
   */
  const handlePropiedadChange = (e) => {
    const propId = e.target.value;
    const prop = propiedadesList.find((p) => String(p.id) === String(propId));

    setForm((prev) => ({
      ...prev,
      propiedadId: propId,
      monto: prop?.precio ? String(prop.precio) : prev.monto,
      moneda: prop?.moneda || prev.moneda,
      agenteId: isAdmin && prop?.agenteId ? String(prop.agenteId) : prev.agenteId,
    }));
  };

  /**
   * Guarda o actualiza la operación validando datos en el cliente.
   */
  const handleSave = async (e) => {
    e?.preventDefault();
    setFormError("");

    if (!form.clienteId) {
      setFormError("Debes seleccionar un cliente.");
      return;
    }
    if (!form.propiedadId) {
      setFormError("Debes seleccionar una propiedad.");
      return;
    }
    if (!form.monto || isNaN(Number(form.monto)) || Number(form.monto) <= 0) {
      setFormError("El monto debe ser un número válido mayor a 0.");
      return;
    }
    if (!form.fecha) {
      setFormError("Debes especificar la fecha de la operación.");
      return;
    }

    setSaving(true);
    try {
      if (editingId) {
        // Actualización general (PUT)
        const updatePayload = {
          clienteId: Number(form.clienteId),
          agenteId: form.agenteId ? Number(form.agenteId) : null,
          monto: Number(form.monto),
          moneda: form.moneda,
          fecha: form.fecha,
          observaciones: form.observaciones ? form.observaciones.trim() : "",
        };
        await updateOperacion(editingId, updatePayload);
        setFeedback(`Operación #${editingId} actualizada exitosamente.`);
      } else {
        // Creación (POST)
        const createPayload = {
          clienteId: Number(form.clienteId),
          propiedadId: Number(form.propiedadId),
          agenteId: form.agenteId ? Number(form.agenteId) : (isAdmin ? null : (usuario?.id || null)),
          tipo: "Venta",
          monto: Number(form.monto),
          moneda: form.moneda,
          fecha: form.fecha,
          estado: form.estado || "En negociación",
          observaciones: form.observaciones ? form.observaciones.trim() : "",
        };
        const creada = await createOperacion(createPayload);
        setFeedback(`Operación #${creada.id} registrada exitosamente.`);
      }

      setModalOpen(false);
      cargarOperaciones();
    } catch (err) {
      console.error("Error al guardar operación:", err);
      setFormError(err.message || "Error al procesar la solicitud en el servidor.");
    } finally {
      setSaving(false);
    }
  };

  /**
   * Abre modal para cambiar de estado rápidamente.
   */
  const openEstadoModal = (o) => {
    setSelectedOperacion(o);
    setNuevoEstado(o.estado);
    setEstadoObservaciones(o.observaciones || "");
    setEstadoModalError("");
    setEstadoModalOpen(true);
  };

  /**
   * Confirma la transición de estado (PATCH /api/operaciones/{id}/estado).
   */
  const handleGuardarEstado = async () => {
    if (!selectedOperacion) return;
    setSavingEstado(true);
    setEstadoModalError("");

    try {
      await updateEstadoOperacion(selectedOperacion.id, nuevoEstado, estadoObservaciones.trim());
      setFeedback(`Estado de la operación #${selectedOperacion.id} actualizado a '${nuevoEstado}'.`);
      setEstadoModalOpen(false);
      cargarOperaciones();
    } catch (err) {
      console.error("Error al cambiar estado:", err);
      setEstadoModalError(err.message || "Error al actualizar el estado de la operación.");
    } finally {
      setSavingEstado(false);
    }
  };

  /**
   * Abre el modal de detalle para consultar toda la ficha de la operación.
   */
  const handleViewDetail = async (o) => {
    setLoadingDetail(true);
    setDetailOperacion(null);
    setDetailModalOpen(true);
    try {
      const detalle = await getOperacionById(o.id);
      setDetailOperacion(detalle);
    } catch (err) {
      console.error("Error al obtener detalle:", err);
      setError(err.message || "No se pudo cargar el detalle de la operación.");
      setDetailModalOpen(false);
    } finally {
      setLoadingDetail(false);
    }
  };

  /**
   * Pide confirmación para eliminar operación.
   */
  const askDelete = (id) => {
    setDeletingId(id);
    setConfirmOpen(true);
  };

  /**
   * Ejecuta la eliminación física (DELETE /api/operaciones/{id}).
   */
  const handleDelete = async () => {
    if (!deletingId) return;
    try {
      await deleteOperacion(deletingId);
      setFeedback(`Operación #${deletingId} eliminada exitosamente.`);
      setConfirmOpen(false);
      cargarOperaciones();
    } catch (err) {
      console.error("Error al eliminar operación:", err);
      setError(err.message || "No se pudo eliminar la operación. Verifica si tiene comisiones asociadas.");
      setConfirmOpen(false);
    }
  };

  /**
   * Asigna clase visual según el estado de la operación.
   */
  const getEstadoBadgeClass = (estado) => {
    switch (estado) {
      case "Concretada":
        return "status-activo";
      case "Reservada":
        return "status-reservado";
      case "En negociación":
        return "status-pendiente";
      case "Cancelada":
        return "status-inactivo";
      default:
        return "status-finalizado";
    }
  };

  /**
   * Mensaje explicativo para el modal de cambio de estado.
   */
  const getMensajeExplicativoEstado = (estado) => {
    switch (estado) {
      case "Reservada":
        return "ℹ️ Al pasar a 'Reservada', la propiedad pasará automáticamente a estado 'Reservado', protegiéndola de ofertas concurrentes.";
      case "Concretada":
        return "ℹ️ Al pasar a 'Concretada', la venta se formaliza y la propiedad pasará permanentemente a estado 'Vendido'.";
      case "Cancelada":
        return "ℹ️ Al pasar a 'Cancelada', si la propiedad estaba reservada volverá automáticamente a estado 'Disponible'.";
      case "En negociación":
        return "ℹ️ La operación permanece activa en etapa de evaluación comercial o crediticia.";
      default:
        return "";
    }
  };

  return (
    <AdminLayout title={isAdmin ? "Gestión de Operaciones Comerciales" : "Mis Operaciones (Ventas)"}>
      {/* Alerta de Feedback global */}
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

      {/* Alerta de Error global */}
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

      <div className="admin-card">
        {/* Encabezado y búsqueda */}
        <div className="admin-card-header">
          <p className="admin-card-title">Operaciones de Venta</p>
          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar por cliente, propiedad u observaciones..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />
            <button className="btn-admin btn-admin-primary" onClick={openCreate}>
              + Nueva operación
            </button>
          </div>
        </div>

        {/* Barra de Filtros */}
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: "12px",
            alignItems: "center",
            padding: "12px 20px",
            borderBottom: "1px solid #edf2f7",
            background: "#fafafa",
          }}
        >
          {/* Filtro Estado */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Estado:</span>
            <select
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={estadoFilter}
              onChange={(e) => {
                setEstadoFilter(e.target.value);
                setPage(1);
              }}
            >
              <option value="Todos">Todos los estados</option>
              {ESTADOS_OPERACION.map((est) => (
                <option key={est} value={est}>
                  {est}
                </option>
              ))}
            </select>
          </div>

          {/* Filtro Moneda */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Moneda:</span>
            <select
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={monedaFilter}
              onChange={(e) => {
                setMonedaFilter(e.target.value);
                setPage(1);
              }}
            >
              <option value="Todas">Todas</option>
              {MONEDAS.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
          </div>

          {/* Filtro Asesor (Solo ADMIN) */}
          {isAdmin && (
            <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
              <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Asesor:</span>
              <select
                className="admin-form-control"
                style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
                value={agenteFilter}
                onChange={(e) => {
                  setAgenteFilter(e.target.value);
                  setPage(1);
                }}
              >
                <option value="Todos">Todos los asesores</option>
                {agentesList.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.nombre}
                  </option>
                ))}
              </select>
            </div>
          )}

          {/* Rango de Fechas */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Desde:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaDesde}
              onChange={(e) => {
                setFechaDesde(e.target.value);
                setPage(1);
              }}
            />
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Hasta:</span>
            <input
              type="date"
              className="admin-form-control"
              style={{ width: "auto", padding: "6px 10px", fontSize: "13px" }}
              value={fechaHasta}
              onChange={(e) => {
                setFechaHasta(e.target.value);
                setPage(1);
              }}
            />
          </div>

          {(search || estadoFilter !== "Todos" || monedaFilter !== "Todas" || fechaDesde || fechaHasta || (isAdmin && agenteFilter !== "Todos")) && (
            <button
              onClick={handleLimpiarFiltros}
              style={{
                background: "none",
                border: "1px solid #ccc",
                borderRadius: "4px",
                padding: "6px 10px",
                cursor: "pointer",
                fontSize: "12px",
                color: "#666",
              }}
            >
              ✕ Limpiar filtros
            </button>
          )}
        </div>

        {/* Contenido / Tabla */}
        {loading ? (
          <div style={{ padding: "40px", textAlign: "center", color: "#888" }}>
            <div className="spinner" style={{ margin: "0 auto 16px" }} />
            <p>Cargando operaciones desde MySQL...</p>
          </div>
        ) : operaciones.length === 0 ? (
          <EmptyState
            icon="🤝"
            title="No se encontraron operaciones"
            message="No hay registros que coincidan con los filtros aplicados o aún no se han registrado operaciones."
            action={
              <button className="btn-admin btn-admin-primary" onClick={openCreate}>
                + Nueva operación
              </button>
            }
          />
        ) : (
          <>
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    {COLUMNS.map((c) => (
                      <th key={c}>{c}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {operaciones.map((o) => (
                    <tr key={o.id}>
                      <td>
                        <strong>#{o.id}</strong>
                      </td>
                      <td>
                        <div>
                          <strong>{o.clienteNombreCompleto || `${o.clienteNombre} ${o.clienteApellido}`}</strong>
                          <div style={{ fontSize: "11px", color: "#777" }}>
                            {o.clienteTelefono || o.clienteEmail || "—"}
                          </div>
                        </div>
                      </td>
                      <td>
                        <div style={{ maxWidth: "260px" }}>
                          <span
                            title={o.propiedadTitulo}
                            style={{
                              display: "inline-block",
                              fontWeight: "600",
                              color: "#2b2b2b",
                              whiteSpace: "nowrap",
                              overflow: "hidden",
                              textOverflow: "ellipsis",
                              maxWidth: "100%",
                            }}
                          >
                            #{o.propiedadId} - {o.propiedadTitulo}
                          </span>
                          <div style={{ fontSize: "11px", color: "#888" }}>
                            {o.propiedadDireccion || "Dirección no especificada"}
                          </div>
                        </div>
                      </td>
                      <td>{o.agenteNombre || `Asesor #${o.agenteId}`}</td>
                      <td>
                        <strong>
                          {o.moneda === "PEN" ? "S/ " : "US$ "}
                          {Number(o.monto).toLocaleString("es-PE", { minimumFractionDigits: 2 })}
                        </strong>
                      </td>
                      <td>{o.fecha || "—"}</td>
                      <td>
                        <span className={`status-badge ${getEstadoBadgeClass(o.estado)}`}>
                          {o.estado}
                        </span>
                      </td>
                      <td>
                        <div className="td-actions">
                          <button
                            className="btn-admin-icon"
                            onClick={() => handleViewDetail(o)}
                            title="Ver ficha completa"
                            style={{ background: "#edf2f7" }}
                          >
                            👁️
                          </button>
                          <button
                            className="btn-admin-icon"
                            onClick={() => openEstadoModal(o)}
                            title="Cambiar estado"
                            style={{ background: "#fef3c7" }}
                          >
                            🔄
                          </button>
                          <button
                            className="btn-admin-icon btn-edit"
                            onClick={() => openEdit(o)}
                            title="Editar operación"
                          >
                            ✏️
                          </button>
                          {isAdmin && (
                            <button
                              className="btn-admin-icon btn-delete"
                              onClick={() => askDelete(o.id)}
                              title="Eliminar operación"
                            >
                              🗑️
                            </button>
                          )}
                        </div>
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

      {/* ─── MODAL CREAR / EDITAR OPERACIÓN ───────────────────────────────── */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? `Editar Operación #${editingId}` : "Nueva Operación de Venta"}
        size="md"
        footer={
          <>
            <button className="btn-cancel" onClick={() => setModalOpen(false)} disabled={saving}>
              Cancelar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleSave}
              disabled={saving}
            >
              {saving ? "Guardando..." : editingId ? "Guardar cambios" : "Registrar operación"}
            </button>
          </>
        }
      >
        <form onSubmit={handleSave} className="admin-form">
          {formError && (
            <div
              style={{
                background: "#f8d7da",
                color: "#721c24",
                padding: "10px 14px",
                borderRadius: "6px",
                marginBottom: "14px",
                fontSize: "13px",
                border: "1px solid #f5c6cb",
              }}
            >
              ⚠️ {formError}
            </div>
          )}

          {/* Fila Cliente y Propiedad */}
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Cliente comprador *</label>
              <select
                className="admin-form-control"
                value={form.clienteId}
                onChange={(e) => setForm({ ...form, clienteId: e.target.value })}
                required
              >
                <option value="">Seleccionar cliente ▼</option>
                {clientesList.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre} {c.apellido} ({c.email || c.telefono || `#${c.id}`})
                  </option>
                ))}
              </select>
            </div>

            <div className="admin-form-group">
              <label className="admin-form-label">Propiedad en venta *</label>
              <select
                className="admin-form-control"
                value={form.propiedadId}
                onChange={handlePropiedadChange}
                disabled={Boolean(editingId)} // No se altera el inmueble en edición
                required
              >
                <option value="">Seleccionar propiedad ▼</option>
                {propiedadesList.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} - {p.titulo} ({p.moneda} {Number(p.precio).toLocaleString()})
                  </option>
                ))}
              </select>
              {editingId && (
                <small style={{ color: "#777" }}>El inmueble no se puede modificar una vez registrado.</small>
              )}
            </div>
          </div>

          {/* Fila Asesor y Tipo */}
          <div className="admin-form-row">
            {isAdmin ? (
              <div className="admin-form-group">
                <label className="admin-form-label">Asesor responsable *</label>
                <select
                  className="admin-form-control"
                  value={form.agenteId}
                  onChange={(e) => setForm({ ...form, agenteId: e.target.value })}
                >
                  <option value="">Seleccionar asesor ▼</option>
                  {agentesList.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.nombre} ({a.cargo || "Asesor Inmobiliario"})
                    </option>
                  ))}
                </select>
                <small style={{ color: "#888" }}>Se autocompleta con el asesor asignado al inmueble</small>
              </div>
            ) : (
              <div className="admin-form-group">
                <label className="admin-form-label">Asesor responsable</label>
                <input
                  type="text"
                  className="admin-form-control"
                  value={`${usuario?.nombre || "Tú"} (Asignado automáticamente)`}
                  disabled
                />
              </div>
            )}

            <div className="admin-form-group">
              <label className="admin-form-label">Tipo de operación</label>
              <input
                type="text"
                className="admin-form-control"
                value="Venta"
                disabled
              />
            </div>
          </div>

          {/* Fila Monto, Moneda y Fecha */}
          <div className="admin-form-row">
            <div className="admin-form-group" style={{ flex: 2 }}>
              <label className="admin-form-label">Monto acordado *</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                className="admin-form-control"
                placeholder="0.00"
                value={form.monto}
                onChange={(e) => setForm({ ...form, monto: e.target.value })}
                required
              />
            </div>

            <div className="admin-form-group" style={{ flex: 1 }}>
              <label className="admin-form-label">Moneda *</label>
              <select
                className="admin-form-control"
                value={form.moneda}
                onChange={(e) => setForm({ ...form, moneda: e.target.value })}
                required
              >
                <option value="USD">USD ($)</option>
                <option value="PEN">PEN (S/)</option>
              </select>
            </div>

            <div className="admin-form-group" style={{ flex: 2 }}>
              <label className="admin-form-label">Fecha de operación *</label>
              <input
                type="date"
                className="admin-form-control"
                value={form.fecha}
                onChange={(e) => setForm({ ...form, fecha: e.target.value })}
                required
              />
            </div>
          </div>

          {/* Estado inicial (Solo visible al crear) */}
          {!editingId && (
            <div className="admin-form-group">
              <label className="admin-form-label">Estado inicial</label>
              <select
                className="admin-form-control"
                value={form.estado}
                onChange={(e) => setForm({ ...form, estado: e.target.value })}
              >
                {ESTADOS_OPERACION.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
              <small style={{ color: "#888" }}>
                {getMensajeExplicativoEstado(form.estado)}
              </small>
            </div>
          )}

          {/* Observaciones */}
          <div className="admin-form-group">
            <label className="admin-form-label">Observaciones y acuerdos comerciales</label>
            <textarea
              className="admin-form-control"
              rows={3}
              placeholder="Detalles de pago, entidad bancaria, minuta notarial o contingencias..."
              value={form.observaciones}
              onChange={(e) => setForm({ ...form, observaciones: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* ─── MODAL CAMBIO DE ESTADO ────────────────────────────────────────── */}
      <Modal
        open={estadoModalOpen}
        onClose={() => setEstadoModalOpen(false)}
        title={`Cambiar Estado – Operación #${selectedOperacion?.id}`}
        size="sm"
        footer={
          <>
            <button className="btn-cancel" onClick={() => setEstadoModalOpen(false)} disabled={savingEstado}>
              Cancelar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleGuardarEstado}
              disabled={savingEstado}
            >
              {savingEstado ? "Actualizando..." : "Confirmar cambio de estado"}
            </button>
          </>
        }
      >
        <div>
          {estadoModalError && (
            <div
              style={{
                background: "#f8d7da",
                color: "#721c24",
                padding: "8px 12px",
                borderRadius: "6px",
                marginBottom: "12px",
                fontSize: "13px",
              }}
            >
              ⚠️ {estadoModalError}
            </div>
          )}

          <div style={{ marginBottom: "14px", fontSize: "13px", color: "#555" }}>
            <p style={{ margin: "0 0 4px" }}>
              <strong>Propiedad:</strong> #{selectedOperacion?.propiedadId} - {selectedOperacion?.propiedadTitulo}
            </p>
            <p style={{ margin: "0 0 4px" }}>
              <strong>Cliente:</strong> {selectedOperacion?.clienteNombreCompleto}
            </p>
            <p style={{ margin: "0" }}>
              <strong>Estado actual:</strong>{" "}
              <span className={`status-badge ${getEstadoBadgeClass(selectedOperacion?.estado)}`}>
                {selectedOperacion?.estado}
              </span>
            </p>
          </div>

          <div className="admin-form-group">
            <label className="admin-form-label">Nuevo estado de la operación</label>
            <select
              className="admin-form-control"
              value={nuevoEstado}
              onChange={(e) => setNuevoEstado(e.target.value)}
            >
              {ESTADOS_OPERACION.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </div>

          <div
            style={{
              background: "#eff6ff",
              border: "1px solid #bfdbfe",
              padding: "10px 12px",
              borderRadius: "6px",
              fontSize: "12px",
              color: "#1e40af",
              marginBottom: "14px",
            }}
          >
            {getMensajeExplicativoEstado(nuevoEstado)}
          </div>

          <div className="admin-form-group">
            <label className="admin-form-label">Motivo u observaciones del cambio</label>
            <textarea
              className="admin-form-control"
              rows={3}
              placeholder="Ej: Depósito de arras confirmado, crédito aprobado, etc."
              value={estadoObservaciones}
              onChange={(e) => setEstadoObservaciones(e.target.value)}
            />
          </div>
        </div>
      </Modal>

      {/* ─── MODAL DETALLE DE LA OPERACIÓN ─────────────────────────────────── */}
      <Modal
        open={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        title={detailOperacion ? `Ficha Técnica – Operación #${detailOperacion.id}` : "Detalle de Operación"}
        size="md"
        footer={
          <button className="btn-admin btn-admin-primary" onClick={() => setDetailModalOpen(false)}>
            Cerrar ficha
          </button>
        }
      >
        {loadingDetail || !detailOperacion ? (
          <div style={{ padding: "30px", textAlign: "center" }}>
            <div className="spinner" style={{ margin: "0 auto 12px" }} />
            <p>Cargando detalle...</p>
          </div>
        ) : (
          <div style={{ display: "flex", flexDirection: "column", gap: "16px", fontSize: "13px" }}>
            {/* Header ficha */}
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                paddingBottom: "12px",
                borderBottom: "1px solid #eee",
              }}
            >
              <div>
                <span style={{ fontSize: "11px", textTransform: "uppercase", color: "#888", fontWeight: "700" }}>
                  Tipo de operación
                </span>
                <h4 style={{ margin: "2px 0 0", fontSize: "16px", color: "#111" }}>{detailOperacion.tipo}</h4>
              </div>
              <div>
                <span className={`status-badge ${getEstadoBadgeClass(detailOperacion.estado)}`}>
                  {detailOperacion.estado}
                </span>
              </div>
            </div>

            {/* Datos Inmueble */}
            <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
              <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                🏠 Inmueble Objeto de la Operación
              </span>
              <p style={{ margin: "6px 0 2px", fontWeight: "600", fontSize: "14px", color: "#111" }}>
                #{detailOperacion.propiedadId} - {detailOperacion.propiedadTitulo}
              </p>
              <p style={{ margin: "0 0 6px", color: "#666" }}>{detailOperacion.propiedadDireccion}</p>
              <div style={{ display: "flex", gap: "16px", fontSize: "12px", color: "#444" }}>
                <span>
                  Precio de lista:{" "}
                  <strong>
                    {detailOperacion.propiedadMoneda} {Number(detailOperacion.propiedadPrecio).toLocaleString()}
                  </strong>
                </span>
                <span>
                  Estado actual del inmueble: <strong>{detailOperacion.propiedadEstado}</strong>
                </span>
              </div>
            </div>

            {/* Datos Cliente y Asesor */}
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "14px" }}>
              <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
                <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                  👤 Cliente Comprador
                </span>
                <p style={{ margin: "6px 0 2px", fontWeight: "600", color: "#111" }}>
                  {detailOperacion.clienteNombreCompleto}
                </p>
                <p style={{ margin: "0 0 2px", color: "#555" }}>📧 {detailOperacion.clienteEmail || "—"}</p>
                <p style={{ margin: "0", color: "#555" }}>📞 {detailOperacion.clienteTelefono || "—"}</p>
              </div>

              <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
                <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                  💼 Asesor Inmobiliario
                </span>
                <p style={{ margin: "6px 0 2px", fontWeight: "600", color: "#111" }}>
                  {detailOperacion.agenteNombre || `Asesor #${detailOperacion.agenteId}`}
                </p>
                <p style={{ margin: "0", color: "#555" }}>📧 {detailOperacion.agenteEmail || "—"}</p>
              </div>
            </div>

            {/* Condiciones Comerciales */}
            <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
              <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                💰 Condiciones Comerciales y Cierre
              </span>
              <div style={{ display: "flex", gap: "24px", marginTop: "8px", marginBottom: "8px" }}>
                <div>
                  <span style={{ fontSize: "11px", color: "#777" }}>Monto Acordado</span>
                  <div style={{ fontSize: "16px", fontWeight: "700", color: "#15803d" }}>
                    {detailOperacion.moneda === "PEN" ? "S/ " : "US$ "}
                    {Number(detailOperacion.monto).toLocaleString("es-PE", { minimumFractionDigits: 2 })}
                  </div>
                </div>
                <div>
                  <span style={{ fontSize: "11px", color: "#777" }}>Fecha de Operación</span>
                  <div style={{ fontSize: "14px", fontWeight: "600", color: "#333" }}>
                    {detailOperacion.fecha || "—"}
                  </div>
                </div>
              </div>

              {detailOperacion.observaciones && (
                <div style={{ borderTop: "1px solid #e5e7eb", paddingTop: "8px", marginTop: "8px" }}>
                  <span style={{ fontSize: "11px", color: "#777" }}>Observaciones / Acuerdos:</span>
                  <p style={{ margin: "4px 0 0", color: "#333", whiteSpace: "pre-wrap" }}>
                    {detailOperacion.observaciones}
                  </p>
                </div>
              )}
            </div>

            {/* Auditoría */}
            <div style={{ fontSize: "11px", color: "#999", display: "flex", justifyContent: "space-between" }}>
              <span>Registrado: {detailOperacion.creadoEn ? new Date(detailOperacion.creadoEn).toLocaleString() : "—"}</span>
              <span>Última actualización: {detailOperacion.actualizadoEn ? new Date(detailOperacion.actualizadoEn).toLocaleString() : "—"}</span>
            </div>
          </div>
        )}
      </Modal>

      {/* ─── MODAL CONFIRMAR ELIMINACIÓN ──────────────────────────────────── */}
      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleDelete}
        title="¿Eliminar operación?"
        message={`Esta acción eliminará permanentemente la operación #${deletingId}. Si la operación cuenta con comisiones registradas, el sistema rechazará la eliminación.`}
      />
    </AdminLayout>
  );
}
