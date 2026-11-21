import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import AdminPagination from "../components/AdminPagination";
import Modal from "../components/Modal";
import { useAuth } from "../../auth/useAuth";
import {
  getVisitas,
  getVisitaById,
  updateEstadoVisita,
} from "../services/visitasService";
import { getUsuarios } from "../services/usuariosService";

const ESTADOS_VISITA = ["Pendiente", "Confirmada", "Realizada", "Cancelada", "No asistió"];

const getStatusBadgeClass = (estado) => {
  switch (estado) {
    case "Realizada":
      return "status-activo";
    case "Confirmada":
      return "status-alquilado";
    case "Pendiente":
      return "status-pendiente";
    case "Cancelada":
      return "status-inactivo";
    case "No asistió":
      return "status-finalizado";
    default:
      return "status-finalizado";
  }
};

export default function Visitas() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Estado del listado y paginación
  const [visitas, setVisitas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const PER_PAGE = 10;

  // Filtros dinámicos
  const [search, setSearch] = useState("");
  const [estadoFilter, setEstadoFilter] = useState("Todos");
  const [fechaDesde, setFechaDesde] = useState("");
  const [fechaHasta, setFechaHasta] = useState("");
  const [agenteFilter, setAgenteFilter] = useState("Todos");

  // Catálogo de agentes (solo para ADMIN)
  const [agentesList, setAgentesList] = useState([]);

  // Estado del modal de gestión
  const [modalOpen, setModalOpen] = useState(false);
  const [modalLoading, setModalLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [selectedVisita, setSelectedVisita] = useState(null);
  const [formEstado, setFormEstado] = useState("Pendiente");
  const [modalFeedback, setModalFeedback] = useState("");
  const [modalError, setModalError] = useState("");

  // Cargar lista de agentes si es ADMIN
  useEffect(() => {
    if (isAdmin) {
      getUsuarios()
        .then((data) => {
          if (Array.isArray(data)) {
            setAgentesList(data.filter((a) => a.estado === "Activo"));
          }
        })
        .catch((err) => {
          console.error("Error al cargar agentes:", err);
        });
    }
  }, [isAdmin]);

  /**
   * Carga el listado paginado de solicitudes de visita desde el backend Spring Boot.
   */
  const cargarVisitas = useCallback(async () => {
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
      if (fechaDesde) {
        params.fechaDesde = fechaDesde;
      }
      if (fechaHasta) {
        params.fechaHasta = fechaHasta;
      }
      if (isAdmin && agenteFilter && agenteFilter !== "Todos") {
        params.agenteId = Number(agenteFilter);
      }

      const res = await getVisitas(params);
      setVisitas(res?.content || []);
      setTotalPages(Math.max(1, res?.totalPages || 1));
      setTotalItems(res?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar solicitudes de visita:", err);
      setError(err.message || "Error al conectar con el servidor para obtener solicitudes de visita.");
    } finally {
      setLoading(false);
    }
  }, [page, search, estadoFilter, fechaDesde, fechaHasta, agenteFilter, isAdmin]);

  useEffect(() => {
    cargarVisitas();
  }, [cargarVisitas]);

  /**
   * Abre el modal y carga los datos frescos de la visita desde Master.
   */
  const openManage = async (visita) => {
    setSelectedVisita(visita);
    setFormEstado(visita.estado || "Pendiente");
    setModalFeedback("");
    setModalError("");
    setModalOpen(true);
    setModalLoading(true);

    try {
      const fresh = await getVisitaById(visita.id);
      setSelectedVisita(fresh);
      setFormEstado(fresh.estado || "Pendiente");
    } catch (err) {
      console.error("Error al obtener detalle de la visita:", err);
      setModalError("No se pudo cargar el detalle completo de la visita: " + (err.message || ""));
    } finally {
      setModalLoading(false);
    }
  };

  /**
   * Guarda cambios de estado de la solicitud de visita.
   */
  const handleSave = async () => {
    if (!selectedVisita) return;

    setSaving(true);
    setModalFeedback("");
    setModalError("");

    try {
      if (formEstado && formEstado !== selectedVisita.estado) {
        const updated = await updateEstadoVisita(selectedVisita.id, formEstado);
        setSelectedVisita(updated);
        setFormEstado(updated.estado);
        setModalFeedback("Estado actualizado a '" + updated.estado + "' exitosamente.");
        setFeedback("Solicitud de visita #" + selectedVisita.id + " actualizada a '" + updated.estado + "'.");

        // Refrescar tabla en segundo plano
        cargarVisitas();
      } else {
        setModalFeedback("No se detectaron cambios en el estado.");
      }
    } catch (err) {
      console.error("Error al actualizar estado de la visita:", err);
      setModalError(err.message || "Error al guardar los cambios en el servidor.");
    } finally {
      setSaving(false);
    }
  };

  const handleResetFilters = () => {
    setSearch("");
    setEstadoFilter("Todos");
    setFechaDesde("");
    setFechaHasta("");
    setAgenteFilter("Todos");
    setPage(1);
  };

  return (
    <AdminLayout title={isAdmin ? "Gestión de Solicitudes de Visita" : "Mis Solicitudes de Visita"}>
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
        <div className="admin-card-header">
          <div>
            <p className="admin-card-title">
              {isAdmin ? "Todas las Visitas Agendadas" : "Visitas Asignadas y Libres"}
            </p>
            <span style={{ fontSize: "12px", color: "var(--color-text-muted, #64748b)" }}>
              Total: {totalItems} {totalItems === 1 ? "solicitud" : "solicitudes"}
            </span>
          </div>

          <div style={{ display: "flex", gap: "10px", flexWrap: "wrap", alignItems: "center" }}>
            <SearchBar
              placeholder="Buscar por cliente, propiedad, dirección..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />

            {/* Filtro por Estado */}
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "150px" }}
              value={estadoFilter}
              onChange={(e) => {
                setEstadoFilter(e.target.value);
                setPage(1);
              }}
              aria-label="Filtrar por estado"
            >
              <option value="Todos">Estado: Todos</option>
              {ESTADOS_VISITA.map((e) => (
                <option key={e} value={e}>
                  {e}
                </option>
              ))}
            </select>

            {/* Filtro por Fecha Desde */}
            <div style={{ display: "flex", alignItems: "center", gap: "4px" }}>
              <span style={{ fontSize: "11px", color: "#64748b" }}>Desde:</span>
              <input
                type="date"
                className="admin-form-control"
                style={{ width: "auto" }}
                value={fechaDesde}
                onChange={(e) => {
                  setFechaDesde(e.target.value);
                  setPage(1);
                }}
              />
            </div>

            {/* Filtro por Fecha Hasta */}
            <div style={{ display: "flex", alignItems: "center", gap: "4px" }}>
              <span style={{ fontSize: "11px", color: "#64748b" }}>Hasta:</span>
              <input
                type="date"
                className="admin-form-control"
                style={{ width: "auto" }}
                value={fechaHasta}
                onChange={(e) => {
                  setFechaHasta(e.target.value);
                  setPage(1);
                }}
              />
            </div>

            {/* Filtro por Asesor (solo ADMIN) */}
            {isAdmin && agentesList.length > 0 && (
              <select
                className="admin-form-control"
                style={{ width: "auto", minWidth: "160px" }}
                value={agenteFilter}
                onChange={(e) => {
                  setAgenteFilter(e.target.value);
                  setPage(1);
                }}
                aria-label="Filtrar por asesor"
              >
                <option value="Todos">Asesor: Todos</option>
                {agentesList.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.nombre}
                  </option>
                ))}
              </select>
            )}

            {(search || estadoFilter !== "Todos" || fechaDesde || fechaHasta || agenteFilter !== "Todos") && (
              <button
                className="btn-admin"
                style={{ padding: "6px 10px", fontSize: "12px", background: "#f1f5f9" }}
                onClick={handleResetFilters}
                title="Limpiar filtros"
              >
                Limpiar
              </button>
            )}
          </div>
        </div>

        {/* Tabla de Resultados o Estados Especiales */}
        {loading ? (
          <div style={{ padding: "40px", textAlign: "center", color: "var(--color-text-muted, #64748b)" }}>
            <div className="spinner" style={{ margin: "0 auto 12px auto" }} />
            <p>Cargando solicitudes de visita desde el servidor...</p>
          </div>
        ) : visitas.length === 0 ? (
          <EmptyState
            icon="📅"
            title="No hay solicitudes de visita"
            message={
              search || estadoFilter !== "Todos" || fechaDesde || fechaHasta
                ? "No se encontraron solicitudes de visita que coincidan con los filtros seleccionados."
                : "Aún no se han registrado solicitudes de visita para las propiedades."
            }
          />
        ) : (
          <>
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Cliente</th>
                    <th>Contacto</th>
                    <th>Propiedad</th>
                    <th>Fecha Preferida</th>
                    <th>Horario</th>
                    <th>Asesor Asignado</th>
                    <th>Estado</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {visitas.map((v) => (
                    <tr key={v.id}>
                      <td style={{ fontWeight: "600", color: "#64748b" }}>#{v.id}</td>
                      <td>
                        <strong>{v.clienteNombreCompleto || v.clienteNombre || "—"}</strong>
                      </td>
                      <td>
                        <div style={{ fontSize: "12px" }}>
                          {v.clienteEmail && <div>✉️ {v.clienteEmail}</div>}
                          {v.clienteTelefono && <div>📞 {v.clienteTelefono}</div>}
                        </div>
                      </td>
                      <td>
                        <strong>{v.propiedadTitulo || "—"}</strong>
                        {v.propiedadDireccion && (
                          <div style={{ fontSize: "11px", color: "#64748b" }}>
                            📍 {v.propiedadDireccion}
                          </div>
                        )}
                      </td>
                      <td style={{ whiteSpace: "nowrap", fontWeight: "600" }}>
                        {v.fechaPreferida}
                      </td>
                      <td>
                        <span style={{ fontSize: "12px", color: "#475569" }}>
                          {v.franjaHoraria || "No especificada"}
                        </span>
                      </td>
                      <td>
                        {v.agenteNombre ? (
                          <span style={{ fontWeight: "500", color: "#1e293b" }}>{v.agenteNombre}</span>
                        ) : (
                          <span style={{ color: "#d97706", fontWeight: "600", fontSize: "12px" }}>
                            ⚡ Sin asignar (Libre)
                          </span>
                        )}
                      </td>
                      <td>
                        <span className={`status-badge ${getStatusBadgeClass(v.estado)}`}>
                          {v.estado}
                        </span>
                      </td>
                      <td>
                        <button
                          className="btn-admin btn-admin-primary"
                          style={{ padding: "5px 10px", fontSize: "12px" }}
                          onClick={() => openManage(v)}
                        >
                          Ver / Gestionar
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

      {/* Modal de Detalle y Gestión de Visita */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={selectedVisita ? `Solicitud de Visita #${selectedVisita.id}` : "Detalle de Visita"}
        footer={
          <>
            <button
              className="btn-cancel"
              onClick={() => setModalOpen(false)}
              disabled={saving}
            >
              Cerrar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleSave}
              disabled={saving || modalLoading}
            >
              {saving ? "Guardando..." : "Guardar cambios"}
            </button>
          </>
        }
      >
        {selectedVisita && (
          <div className="admin-form">
            {modalFeedback && (
              <div
                style={{
                  background: "#d4edda",
                  color: "#155724",
                  padding: "10px 14px",
                  borderRadius: "6px",
                  marginBottom: "15px",
                  fontWeight: "600",
                  fontSize: "13px",
                  border: "1px solid #c3e6cb",
                }}
              >
                ✅ {modalFeedback}
              </div>
            )}

            {modalError && (
              <div
                style={{
                  background: "#f8d7da",
                  color: "#721c24",
                  padding: "10px 14px",
                  borderRadius: "6px",
                  marginBottom: "15px",
                  fontSize: "13px",
                  border: "1px solid #f5c6cb",
                }}
              >
                ⚠️ {modalError}
              </div>
            )}

            {modalLoading ? (
              <div style={{ padding: "30px", textAlign: "center", color: "#64748b" }}>
                <div className="spinner" style={{ margin: "0 auto 10px auto" }} />
                <p>Cargando información de la solicitud de visita...</p>
              </div>
            ) : (
              <>
                {/* Resumen de la Visita */}
                <div
                  style={{
                    background: "#f8fafc",
                    padding: "14px 16px",
                    borderRadius: "8px",
                    marginBottom: "18px",
                    fontSize: "13px",
                    border: "1px solid #e2e8f0",
                    lineHeight: "1.6",
                  }}
                >
                  <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "8px" }}>
                    <p style={{ margin: 0 }}>
                      <strong>Cliente:</strong>{" "}
                      {selectedVisita.clienteNombreCompleto || selectedVisita.clienteNombre || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Email:</strong> {selectedVisita.clienteEmail || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Teléfono:</strong> {selectedVisita.clienteTelefono || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Asesor responsable:</strong>{" "}
                      {selectedVisita.agenteNombre ? (
                        <span>{selectedVisita.agenteNombre}</span>
                      ) : (
                        <span style={{ color: "#d97706", fontWeight: "600" }}>
                          Sin asignar (Libre)
                        </span>
                      )}
                    </p>
                    <p style={{ margin: 0, gridColumn: "span 2" }}>
                      <strong>Propiedad:</strong> {selectedVisita.propiedadTitulo} (ID #{selectedVisita.propiedadId})
                    </p>
                    {selectedVisita.propiedadDireccion && (
                      <p style={{ margin: 0, gridColumn: "span 2", color: "#64748b" }}>
                        📍 {selectedVisita.propiedadDireccion}
                      </p>
                    )}
                    <p style={{ margin: 0 }}>
                      <strong>Fecha preferida:</strong> {selectedVisita.fechaPreferida}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Franja horaria:</strong> {selectedVisita.franjaHoraria || "No especificada"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Fecha de registro:</strong>{" "}
                      {selectedVisita.creadoEn ? new Date(selectedVisita.creadoEn).toLocaleString() : "—"}
                    </p>
                    {selectedVisita.actualizadoEn && (
                      <p style={{ margin: 0 }}>
                        <strong>Última actualización:</strong>{" "}
                        {new Date(selectedVisita.actualizadoEn).toLocaleString()}
                      </p>
                    )}
                  </div>

                  {selectedVisita.mensajeAdicional && (
                    <div
                      style={{
                        marginTop: "12px",
                        padding: "10px 12px",
                        background: "#ffffff",
                        border: "1px solid #cbd5e1",
                        borderRadius: "6px",
                      }}
                    >
                      <strong style={{ color: "#334155", display: "block", marginBottom: "4px" }}>
                        Mensaje adicional del solicitante:
                      </strong>
                      <span style={{ color: "#1e293b", whiteSpace: "pre-wrap" }}>
                        {selectedVisita.mensajeAdicional}
                      </span>
                    </div>
                  )}
                </div>

                {/* Formulario de Estado */}
                <div className="admin-form-group">
                  <label className="admin-form-label">Estado de la Solicitud</label>
                  <select
                    className="admin-form-control"
                    value={formEstado}
                    onChange={(e) => setFormEstado(e.target.value)}
                  >
                    {ESTADOS_VISITA.map((e) => (
                      <option key={e} value={e}>
                        {e}
                      </option>
                    ))}
                  </select>
                  <span style={{ fontSize: "11px", color: "#64748b", marginTop: "4px", display: "block" }}>
                    * Al cambiar el estado, un asesor no asignado se adjudicará la solicitud automáticamente.
                  </span>
                </div>
              </>
            )}
          </div>
        )}
      </Modal>
    </AdminLayout>
  );
}
