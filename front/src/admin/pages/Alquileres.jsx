import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import ConfirmDialog from "../components/ConfirmDialog";
import AdminPagination from "../components/AdminPagination";
import { useAuth } from "../../auth/useAuth";
import {
  getAlquileres,
  getAlquilerById,
  createAlquiler,
  updateAlquiler,
  updateEstadoAlquiler,
  deleteAlquiler,
} from "../services/alquileresService";
import { getClientes } from "../services/clientesService";
import { getPropiedades } from "../services/propiedadesService";

const ESTADOS_ALQUILER = ["Activo", "Pendiente", "Finalizado"];
const MONEDAS = ["PEN", "USD"];
const COLUMNS = ["ID", "Cliente", "Inmueble Alquilado", "Asesor", "Vigencia", "Monto Mensual", "Estado", "Acciones"];

const INITIAL_FORM = {
  clienteId: "",
  propiedadId: "",
  fechaInicio: new Date().toISOString().split("T")[0],
  fechaFin: "",
  montoMensual: "",
  moneda: "PEN",
  estado: "Activo",
  condiciones: "",
};

export default function Alquileres() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Listado y paginación
  const [alquileres, setAlquileres] = useState([]);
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

  // Catálogos auxiliares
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
  const [selectedAlquiler, setSelectedAlquiler] = useState(null);
  const [nuevoEstado, setNuevoEstado] = useState("Activo");
  const [estadoCondiciones, setEstadoCondiciones] = useState("");
  const [savingEstado, setSavingEstado] = useState(false);
  const [estadoModalError, setEstadoModalError] = useState("");

  // Modal Ver Detalle
  const [detailModalOpen, setDetailModalOpen] = useState(false);
  const [detailAlquiler, setDetailAlquiler] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  // Modal Confirmar Eliminación
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [deletingId, setDeletingId] = useState(null);

  /**
   * Carga catálogos de clientes y propiedades en alquiler para los formularios.
   */
  const cargarCatalogosFormulario = useCallback(async () => {
    try {
      const [resClientes, resPropiedades] = await Promise.all([
        getClientes({ estado: "Activo", size: 100 }),
        getPropiedades({ operacion: "Alquiler", estado: "Disponible", activo: true, size: 100 }),
      ]);

      setClientesList(resClientes?.content || []);
      // Si es agente, prefiltrar propiedades de su cartera
      const props = resPropiedades?.content || [];
      const propsFiltradas = isAdmin
        ? props
        : props.filter((p) => p.agenteId === usuario?.id);

      setPropiedadesList(propsFiltradas);
      setCatalogosCargados(true);
    } catch (err) {
      console.error("Error al cargar catálogos para formulario:", err);
    }
  }, [isAdmin, usuario]);

  /**
   * Carga el listado paginado de alquileres desde el backend Spring Boot.
   */
  const cargarAlquileres = useCallback(async () => {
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

      const res = await getAlquileres(params);
      setAlquileres(res?.content || []);
      setTotalPages(Math.max(1, res?.totalPages || 1));
      setTotalItems(res?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar alquileres:", err);
      setError(err.message || "Error al conectar con el servidor para obtener los contratos de alquiler.");
    } finally {
      setLoading(false);
    }
  }, [page, search, estadoFilter, monedaFilter, fechaDesde, fechaHasta]);

  useEffect(() => {
    cargarAlquileres();
  }, [cargarAlquileres]);

  /**
   * Limpia los filtros aplicados.
   */
  const handleLimpiarFiltros = () => {
    setSearch("");
    setEstadoFilter("Todos");
    setMonedaFilter("Todas");
    setFechaDesde("");
    setFechaHasta("");
    setPage(1);
  };

  /**
   * Abre modal para registrar un nuevo contrato de alquiler.
   */
  const openCreate = async () => {
    setEditingId(null);
    setFormError("");

    // Calcular fecha fin sugerida a 1 año vista
    const hoy = new Date();
    const hoyIso = hoy.toISOString().split("T")[0];
    const unAno = new Date(hoy);
    unAno.setFullYear(unAno.getFullYear() + 1);
    const unAnoIso = unAno.toISOString().split("T")[0];

    setForm({
      ...INITIAL_FORM,
      fechaInicio: hoyIso,
      fechaFin: unAnoIso,
    });

    if (!catalogosCargados) {
      await cargarCatalogosFormulario();
    }
    setModalOpen(true);
  };

  /**
   * Abre modal para editar un contrato existente.
   */
  const openEdit = async (a) => {
    setEditingId(a.id);
    setFormError("");
    try {
      const detalle = await getAlquilerById(a.id);
      if (!catalogosCargados) {
        await cargarCatalogosFormulario();
      }

      // Asegurar que la propiedad y el cliente actuales estén en las opciones aunque la propiedad esté 'Alquilado'
      setPropiedadesList((prev) => {
        if (!prev.some((p) => p.id === detalle.propiedadId)) {
          return [
            {
              id: detalle.propiedadId,
              titulo: detalle.propiedadTitulo || `Propiedad #${detalle.propiedadId}`,
              precio: detalle.propiedadPrecio,
              moneda: detalle.propiedadMoneda,
              agenteId: detalle.agenteId,
              agenteNombre: detalle.agenteNombre,
              operacion: "Alquiler",
              estado: detalle.propiedadEstado,
            },
            ...prev,
          ];
        }
        return prev;
      });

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
        fechaInicio: detalle.fechaInicio || "",
        fechaFin: detalle.fechaFin || "",
        montoMensual: detalle.montoMensual ? String(detalle.montoMensual) : "",
        moneda: detalle.moneda || "PEN",
        estado: detalle.estado || "Activo",
        condiciones: detalle.condiciones || "",
      });

      setModalOpen(true);
    } catch (err) {
      console.error("Error al obtener detalle para edición:", err);
      setError(err.message || "No se pudo cargar el alquiler para editar.");
    }
  };

  /**
   * Al seleccionar una propiedad en el formulario, sugiere el precio mensual y moneda.
   */
  const handlePropiedadChange = (e) => {
    const propId = e.target.value;
    const prop = propiedadesList.find((p) => String(p.id) === String(propId));

    setForm((prev) => ({
      ...prev,
      propiedadId: propId,
      montoMensual: prop?.precio ? String(prop.precio) : prev.montoMensual,
      moneda: prop?.moneda || prev.moneda,
    }));
  };

  /**
   * Guarda o actualiza el contrato de alquiler validando reglas en el cliente.
   */
  const handleSave = async (e) => {
    e?.preventDefault();
    setFormError("");

    if (!form.clienteId) {
      setFormError("Debes seleccionar un cliente.");
      return;
    }
    if (!form.propiedadId) {
      setFormError("Debes seleccionar una propiedad en alquiler.");
      return;
    }
    if (!form.fechaInicio || !form.fechaFin) {
      setFormError("Las fechas de inicio y finalización del contrato son obligatorias.");
      return;
    }
    if (new Date(form.fechaFin) <= new Date(form.fechaInicio)) {
      setFormError("La fecha de finalización debe ser estrictamente posterior a la fecha de inicio.");
      return;
    }
    if (!form.montoMensual || isNaN(Number(form.montoMensual)) || Number(form.montoMensual) <= 0) {
      setFormError("El monto mensual debe ser un número válido mayor a 0.");
      return;
    }

    setSaving(true);
    try {
      if (editingId) {
        const updatePayload = {
          clienteId: Number(form.clienteId),
          fechaInicio: form.fechaInicio,
          fechaFin: form.fechaFin,
          montoMensual: Number(form.montoMensual),
          moneda: form.moneda,
          condiciones: form.condiciones ? form.condiciones.trim() : "",
        };
        await updateAlquiler(editingId, updatePayload);
        setFeedback(`Contrato de alquiler #${editingId} actualizado exitosamente.`);
      } else {
        const createPayload = {
          clienteId: Number(form.clienteId),
          propiedadId: Number(form.propiedadId),
          fechaInicio: form.fechaInicio,
          fechaFin: form.fechaFin,
          montoMensual: Number(form.montoMensual),
          moneda: form.moneda,
          estado: form.estado || "Activo",
          condiciones: form.condiciones ? form.condiciones.trim() : "",
        };
        const creado = await createAlquiler(createPayload);
        setFeedback(`Contrato de alquiler #${creado.id} registrado exitosamente.`);
      }

      setModalOpen(false);
      cargarAlquileres();
    } catch (err) {
      console.error("Error al guardar alquiler:", err);
      setFormError(err.message || "Error al procesar la solicitud en el servidor.");
    } finally {
      setSaving(false);
    }
  };

  /**
   * Abre modal para cambiar el estado del contrato.
   */
  const openEstadoModal = (a) => {
    setSelectedAlquiler(a);
    setNuevoEstado(a.estado);
    setEstadoCondiciones(a.condiciones || "");
    setEstadoModalError("");
    setEstadoModalOpen(true);
  };

  /**
   * Confirma la transición de estado (PATCH /api/alquileres/{id}/estado).
   */
  const handleGuardarEstado = async () => {
    if (!selectedAlquiler) return;
    setSavingEstado(true);
    setEstadoModalError("");

    try {
      await updateEstadoAlquiler(selectedAlquiler.id, nuevoEstado, estadoCondiciones.trim());
      setFeedback(`Estado del alquiler #${selectedAlquiler.id} actualizado a '${nuevoEstado}'.`);
      setEstadoModalOpen(false);
      cargarAlquileres();
    } catch (err) {
      console.error("Error al cambiar estado:", err);
      setEstadoModalError(err.message || "Error al actualizar el estado del contrato.");
    } finally {
      setSavingEstado(false);
    }
  };

  /**
   * Abre modal de ficha técnica para consultar el detalle de un contrato.
   */
  const handleViewDetail = async (a) => {
    setLoadingDetail(true);
    setDetailAlquiler(null);
    setDetailModalOpen(true);
    try {
      const detalle = await getAlquilerById(a.id);
      setDetailAlquiler(detalle);
    } catch (err) {
      console.error("Error al obtener detalle:", err);
      setError(err.message || "No se pudo cargar el detalle del alquiler.");
      setDetailModalOpen(false);
    } finally {
      setLoadingDetail(false);
    }
  };

  /**
   * Pide confirmación para eliminar un contrato de alquiler.
   */
  const askDelete = (id) => {
    setDeletingId(id);
    setConfirmOpen(true);
  };

  /**
   * Ejecuta la eliminación física (DELETE /api/alquileres/{id}).
   */
  const handleDelete = async () => {
    if (!deletingId) return;
    try {
      await deleteAlquiler(deletingId);
      setFeedback(`Contrato de alquiler #${deletingId} eliminado exitosamente.`);
      setConfirmOpen(false);
      cargarAlquileres();
    } catch (err) {
      console.error("Error al eliminar alquiler:", err);
      setError(err.message || "No se pudo eliminar el contrato de alquiler. Verifica si tiene comisiones asociadas.");
      setConfirmOpen(false);
    }
  };

  /**
   * Clase visual según el estado del alquiler.
   */
  const getEstadoBadgeClass = (estado) => {
    switch (estado) {
      case "Activo":
        return "status-activo";
      case "Finalizado":
        return "status-finalizado";
      case "Pendiente":
        return "status-pendiente";
      default:
        return "status-finalizado";
    }
  };

  /**
   * Mensaje explicativo para el modal de cambio de estado.
   */
  const getMensajeExplicativoEstado = (estado) => {
    switch (estado) {
      case "Activo":
        return "ℹ️ Al activar el contrato, el inmueble pasará automáticamente a estado 'Alquilado' en el catálogo general.";
      case "Finalizado":
        return "ℹ️ Al finalizar el contrato de mutuo acuerdo o término, el inmueble volverá automáticamente a estado 'Disponible'.";
      case "Pendiente":
        return "ℹ️ El contrato queda en trámite de firma o garantía sin ocupar el inmueble.";
      default:
        return "";
    }
  };

  // Obtener propiedad actualmente seleccionada en el formulario
  const propiedadSeleccionada = propiedadesList.find((p) => String(p.id) === String(form.propiedadId));

  return (
    <AdminLayout title={isAdmin ? "Gestión de Contratos de Alquiler" : "Mis Contratos de Alquiler"}>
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
        {/* Encabezado y barra de búsqueda */}
        <div className="admin-card-header">
          <p className="admin-card-title">{isAdmin ? "Contratos de Alquiler" : "Mis Alquileres"}</p>
          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar por cliente, inmueble o condiciones..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />
            <button className="btn-admin btn-admin-primary" onClick={openCreate}>
              + Nuevo alquiler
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
              {ESTADOS_ALQUILER.map((est) => (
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

          {/* Rango de Fechas */}
          <div style={{ display: "flex", alignItems: "center", gap: "6px" }}>
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Inicio desde:</span>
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
            <span style={{ fontSize: "12px", fontWeight: "600", color: "#666" }}>Fin hasta:</span>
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

          {(search || estadoFilter !== "Todos" || monedaFilter !== "Todas" || fechaDesde || fechaHasta) && (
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

        {/* Tabla de Alquileres */}
        {loading ? (
          <div style={{ padding: "40px", textAlign: "center", color: "#888" }}>
            <div className="spinner" style={{ margin: "0 auto 16px" }} />
            <p>Cargando contratos de alquiler desde MySQL...</p>
          </div>
        ) : alquileres.length === 0 ? (
          <EmptyState
            icon="📋"
            title="No se encontraron contratos de alquiler"
            message="No hay registros que coincidan con los filtros aplicados o aún no se han registrado contratos."
            action={
              <button className="btn-admin btn-admin-primary" onClick={openCreate}>
                + Nuevo alquiler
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
                  {alquileres.map((a) => (
                    <tr key={a.id}>
                      <td>
                        <strong>#{a.id}</strong>
                      </td>
                      <td>
                        <div>
                          <strong>{a.clienteNombreCompleto || `${a.clienteNombre} ${a.clienteApellido}`}</strong>
                          <div style={{ fontSize: "11px", color: "#777" }}>
                            {a.clienteTelefono || a.clienteEmail || "—"}
                          </div>
                        </div>
                      </td>
                      <td>
                        <div style={{ maxWidth: "260px" }}>
                          <span
                            title={a.propiedadTitulo}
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
                            #{a.propiedadId} - {a.propiedadTitulo}
                          </span>
                          <div style={{ fontSize: "11px", color: "#888" }}>
                            {a.propiedadDireccion || "Dirección no especificada"}
                          </div>
                        </div>
                      </td>
                      <td>{a.agenteNombre || `Asesor #${a.agenteId || "—"}`}</td>
                      <td>
                        <div style={{ fontSize: "12px" }}>
                          <span>{a.fechaInicio || "—"}</span>
                          <span style={{ color: "#999", margin: "0 4px" }}>al</span>
                          <span>{a.fechaFin || "—"}</span>
                        </div>
                      </td>
                      <td>
                        <strong>
                          {a.moneda === "USD" ? "US$ " : "S/ "}
                          {Number(a.montoMensual).toLocaleString("es-PE", { minimumFractionDigits: 2 })}
                        </strong>
                      </td>
                      <td>
                        <span className={`status-badge ${getEstadoBadgeClass(a.estado)}`}>
                          {a.estado}
                        </span>
                      </td>
                      <td>
                        <div className="td-actions">
                          <button
                            className="btn-admin-icon"
                            onClick={() => handleViewDetail(a)}
                            title="Ver ficha técnica"
                            style={{ background: "#edf2f7" }}
                          >
                            👁️
                          </button>
                          <button
                            className="btn-admin-icon"
                            onClick={() => openEstadoModal(a)}
                            title="Cambiar estado"
                            style={{ background: "#fef3c7" }}
                          >
                            🔄
                          </button>
                          <button
                            className="btn-admin-icon btn-edit"
                            onClick={() => openEdit(a)}
                            title="Editar contrato"
                          >
                            ✏️
                          </button>
                          {isAdmin && (
                            <button
                              className="btn-admin-icon btn-delete"
                              onClick={() => askDelete(a.id)}
                              title="Eliminar contrato"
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

      {/* ─── MODAL CREAR / EDITAR ALQUILER ─────────────────────────────────── */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? `Editar Contrato de Alquiler #${editingId}` : "Nuevo Contrato de Alquiler"}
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
              {saving ? "Guardando..." : editingId ? "Guardar cambios" : "Registrar contrato"}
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
              <label className="admin-form-label">Cliente arrendatario *</label>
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
              <label className="admin-form-label">Propiedad en alquiler *</label>
              <select
                className="admin-form-control"
                value={form.propiedadId}
                onChange={handlePropiedadChange}
                disabled={Boolean(editingId)}
                required
              >
                <option value="">Seleccionar propiedad ▼</option>
                {propiedadesList.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} - {p.titulo} ({p.moneda} {Number(p.precio).toLocaleString()}/mes)
                  </option>
                ))}
              </select>
              {propiedadSeleccionada?.agenteNombre && (
                <small style={{ color: "#2563eb", fontWeight: "500" }}>
                  Asesor asignado: {propiedadSeleccionada.agenteNombre}
                </small>
              )}
            </div>
          </div>

          {/* Fila Fechas de Inicio y Fin */}
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Fecha de inicio *</label>
              <input
                type="date"
                className="admin-form-control"
                value={form.fechaInicio}
                onChange={(e) => setForm({ ...form, fechaInicio: e.target.value })}
                required
              />
            </div>

            <div className="admin-form-group">
              <label className="admin-form-label">Fecha de finalización *</label>
              <input
                type="date"
                className="admin-form-control"
                value={form.fechaFin}
                onChange={(e) => setForm({ ...form, fechaFin: e.target.value })}
                required
              />
            </div>
          </div>

          {/* Fila Monto Mensual, Moneda y Estado Inicial */}
          <div className="admin-form-row">
            <div className="admin-form-group" style={{ flex: 2 }}>
              <label className="admin-form-label">Monto mensual pactado *</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                className="admin-form-control"
                placeholder="0.00"
                value={form.montoMensual}
                onChange={(e) => setForm({ ...form, montoMensual: e.target.value })}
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
                <option value="PEN">PEN (S/)</option>
                <option value="USD">USD ($)</option>
              </select>
            </div>

            {!editingId && (
              <div className="admin-form-group" style={{ flex: 2 }}>
                <label className="admin-form-label">Estado inicial</label>
                <select
                  className="admin-form-control"
                  value={form.estado}
                  onChange={(e) => setForm({ ...form, estado: e.target.value })}
                >
                  {ESTADOS_ALQUILER.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>

          {!editingId && (
            <div
              style={{
                background: "#eff6ff",
                border: "1px solid #bfdbfe",
                padding: "8px 12px",
                borderRadius: "6px",
                fontSize: "12px",
                color: "#1e40af",
                marginBottom: "14px",
              }}
            >
              {getMensajeExplicativoEstado(form.estado)}
            </div>
          )}

          {/* Condiciones y Cláusulas */}
          <div className="admin-form-group">
            <label className="admin-form-label">Condiciones y cláusulas del contrato</label>
            <textarea
              className="admin-form-control"
              rows={3}
              placeholder="Garantía, adelanto, penalidades, política de mascotas o servicios incluidos..."
              value={form.condiciones}
              onChange={(e) => setForm({ ...form, condiciones: e.target.value })}
            />
          </div>
        </form>
      </Modal>

      {/* ─── MODAL CAMBIO DE ESTADO ────────────────────────────────────────── */}
      <Modal
        open={estadoModalOpen}
        onClose={() => setEstadoModalOpen(false)}
        title={`Cambiar Estado – Alquiler #${selectedAlquiler?.id}`}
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
              <strong>Propiedad:</strong> #{selectedAlquiler?.propiedadId} - {selectedAlquiler?.propiedadTitulo}
            </p>
            <p style={{ margin: "0 0 4px" }}>
              <strong>Cliente:</strong> {selectedAlquiler?.clienteNombreCompleto}
            </p>
            <p style={{ margin: "0" }}>
              <strong>Estado actual:</strong>{" "}
              <span className={`status-badge ${getEstadoBadgeClass(selectedAlquiler?.estado)}`}>
                {selectedAlquiler?.estado}
              </span>
            </p>
          </div>

          <div className="admin-form-group">
            <label className="admin-form-label">Nuevo estado del contrato</label>
            <select
              className="admin-form-control"
              value={nuevoEstado}
              onChange={(e) => setNuevoEstado(e.target.value)}
            >
              {ESTADOS_ALQUILER.map((s) => (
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
            <label className="admin-form-label">Condiciones o motivo de la transición</label>
            <textarea
              className="admin-form-control"
              rows={3}
              placeholder="Ej: Término regular cumplido, entrega de llaves conforme, etc."
              value={estadoCondiciones}
              onChange={(e) => setEstadoCondiciones(e.target.value)}
            />
          </div>
        </div>
      </Modal>

      {/* ─── MODAL DETALLE DEL ALQUILER ───────────────────────────────────── */}
      <Modal
        open={detailModalOpen}
        onClose={() => setDetailModalOpen(false)}
        title={detailAlquiler ? `Ficha Técnica – Alquiler #${detailAlquiler.id}` : "Detalle de Contrato"}
        size="md"
        footer={
          <button className="btn-admin btn-admin-primary" onClick={() => setDetailModalOpen(false)}>
            Cerrar ficha
          </button>
        }
      >
        {loadingDetail || !detailAlquiler ? (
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
                  Contrato de Arrendamiento
                </span>
                <h4 style={{ margin: "2px 0 0", fontSize: "16px", color: "#111" }}>
                  Contrato #{detailAlquiler.id}
                </h4>
              </div>
              <div>
                <span className={`status-badge ${getEstadoBadgeClass(detailAlquiler.estado)}`}>
                  {detailAlquiler.estado}
                </span>
              </div>
            </div>

            {/* Datos Inmueble */}
            <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
              <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                🏠 Inmueble Arrendado
              </span>
              <p style={{ margin: "6px 0 2px", fontWeight: "600", fontSize: "14px", color: "#111" }}>
                #{detailAlquiler.propiedadId} - {detailAlquiler.propiedadTitulo}
              </p>
              <p style={{ margin: "0 0 6px", color: "#666" }}>{detailAlquiler.propiedadDireccion}</p>
              <div style={{ display: "flex", gap: "16px", fontSize: "12px", color: "#444" }}>
                <span>
                  Precio de lista:{" "}
                  <strong>
                    {detailAlquiler.propiedadMoneda} {Number(detailAlquiler.propiedadPrecio).toLocaleString()}
                  </strong>
                </span>
                <span>
                  Estado actual del inmueble: <strong>{detailAlquiler.propiedadEstado}</strong>
                </span>
              </div>
            </div>

            {/* Datos Cliente y Asesor */}
            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "14px" }}>
              <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
                <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                  👤 Cliente Arrendatario
                </span>
                <p style={{ margin: "6px 0 2px", fontWeight: "600", color: "#111" }}>
                  {detailAlquiler.clienteNombreCompleto}
                </p>
                <p style={{ margin: "0 0 2px", color: "#555" }}>📧 {detailAlquiler.clienteEmail || "—"}</p>
                <p style={{ margin: "0", color: "#555" }}>📞 {detailAlquiler.clienteTelefono || "—"}</p>
              </div>

              <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
                <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                  💼 Asesor Inmobiliario
                </span>
                <p style={{ margin: "6px 0 2px", fontWeight: "600", color: "#111" }}>
                  {detailAlquiler.agenteNombre || `Asesor #${detailAlquiler.agenteId || "—"}`}
                </p>
                <p style={{ margin: "0", color: "#555" }}>📧 {detailAlquiler.agenteEmail || "—"}</p>
              </div>
            </div>

            {/* Vigencia y Términos Económicos */}
            <div style={{ background: "#f9fafb", padding: "12px 14px", borderRadius: "8px", border: "1px solid #eee" }}>
              <span style={{ fontSize: "11px", fontWeight: "700", textTransform: "uppercase", color: "#666" }}>
                💰 Vigencia y Condiciones Contractuales
              </span>
              <div style={{ display: "flex", gap: "24px", marginTop: "8px", marginBottom: "8px" }}>
                <div>
                  <span style={{ fontSize: "11px", color: "#777" }}>Renta Mensual</span>
                  <div style={{ fontSize: "16px", fontWeight: "700", color: "#15803d" }}>
                    {detailAlquiler.moneda === "USD" ? "US$ " : "S/ "}
                    {Number(detailAlquiler.montoMensual).toLocaleString("es-PE", { minimumFractionDigits: 2 })}
                  </div>
                </div>
                <div>
                  <span style={{ fontSize: "11px", color: "#777" }}>Vigencia del Contrato</span>
                  <div style={{ fontSize: "14px", fontWeight: "600", color: "#333" }}>
                    {detailAlquiler.fechaInicio} al {detailAlquiler.fechaFin}
                  </div>
                </div>
              </div>

              {detailAlquiler.condiciones && (
                <div style={{ borderTop: "1px solid #e5e7eb", paddingTop: "8px", marginTop: "8px" }}>
                  <span style={{ fontSize: "11px", color: "#777" }}>Condiciones y Cláusulas:</span>
                  <p style={{ margin: "4px 0 0", color: "#333", whiteSpace: "pre-wrap" }}>
                    {detailAlquiler.condiciones}
                  </p>
                </div>
              )}
            </div>

            {/* Auditoría */}
            <div style={{ fontSize: "11px", color: "#999", display: "flex", justifyContent: "space-between" }}>
              <span>Registrado: {detailAlquiler.creadoEn ? new Date(detailAlquiler.creadoEn).toLocaleString() : "—"}</span>
              <span>Última actualización: {detailAlquiler.actualizadoEn ? new Date(detailAlquiler.actualizadoEn).toLocaleString() : "—"}</span>
            </div>
          </div>
        )}
      </Modal>

      {/* ─── MODAL CONFIRMAR ELIMINACIÓN ──────────────────────────────────── */}
      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleDelete}
        title="¿Eliminar contrato de alquiler?"
        message={`Esta acción eliminará permanentemente el contrato de alquiler #${deletingId}. Si el contrato cuenta con comisiones registradas, el sistema rechazará la eliminación.`}
      />
    </AdminLayout>
  );
}
