import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import AdminPagination from "../components/AdminPagination";
import Modal from "../components/Modal";
import { useAuth } from "../../auth/useAuth";
import {
  getContactos,
  getContactoById,
  updateEstadoContacto,
  asignarAgenteContacto,
  addSeguimientoContacto,
} from "../services/contactosService";
import { getUsuarios } from "../services/usuariosService";

const ESTADOS_CONTACTO = ["Pendiente", "En atención", "Atendido", "Convertido", "No concretado"];
const TIPOS_CONTACTO = ["Todos", "Contacto general", "Contacto desde propiedad", "Solicitud de visita"];

const getStatusBadgeClass = (estado) => {
  switch (estado) {
    case "Atendido":
    case "Convertido":
      return "status-activo";
    case "En atención":
      return "status-alquilado";
    case "Pendiente":
      return "status-pendiente";
    case "No concretado":
      return "status-inactivo";
    default:
      return "status-finalizado";
  }
};

export default function ContactosAgente() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Estado del listado y paginación
  const [contactos, setContactos] = useState([]);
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
  const [tipoFilter, setTipoFilter] = useState("Todos");
  const [agenteFilter, setAgenteFilter] = useState("Todos");

  // Catálogo de agentes (solo para ADMIN)
  const [agentesList, setAgentesList] = useState([]);

  // Estado del modal de gestión
  const [modalOpen, setModalOpen] = useState(false);
  const [modalLoading, setModalLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [selectedContact, setSelectedContact] = useState(null);
  const [formEstado, setFormEstado] = useState("Pendiente");
  const [formNota, setFormNota] = useState("");
  const [formAgenteId, setFormAgenteId] = useState("");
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
   * Carga el listado paginado de contactos desde el backend Spring Boot.
   */
  const cargarContactos = useCallback(async () => {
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
      if (tipoFilter && tipoFilter !== "Todos") {
        params.tipo = tipoFilter;
      }
      if (isAdmin && agenteFilter && agenteFilter !== "Todos") {
        params.agenteId = Number(agenteFilter);
      }

      const res = await getContactos(params);
      setContactos(res?.content || []);
      setTotalPages(Math.max(1, res?.totalPages || 1));
      setTotalItems(res?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar contactos:", err);
      setError(err.message || "Error al conectar con el servidor para obtener contactos.");
    } finally {
      setLoading(false);
    }
  }, [page, search, estadoFilter, tipoFilter, agenteFilter, isAdmin]);

  useEffect(() => {
    cargarContactos();
  }, [cargarContactos]);

  /**
   * Abre el modal y carga los datos frescos de contacto y seguimientos desde Master.
   */
  const openManage = async (contacto) => {
    setSelectedContact(contacto);
    setFormEstado(contacto.estado || "Pendiente");
    setFormNota("");
    setFormAgenteId(contacto.agenteId ? String(contacto.agenteId) : "");
    setModalFeedback("");
    setModalError("");
    setModalOpen(true);
    setModalLoading(true);

    try {
      const fresh = await getContactoById(contacto.id);
      setSelectedContact(fresh);
      setFormEstado(fresh.estado || "Pendiente");
      setFormAgenteId(fresh.agenteId ? String(fresh.agenteId) : "");
    } catch (err) {
      console.error("Error al obtener detalle del contacto:", err);
      setModalError("No se pudo cargar el detalle completo del contacto: " + (err.message || ""));
    } finally {
      setModalLoading(false);
    }
  };

  /**
   * Guarda cambios de estado, reasignación y/o nueva nota de seguimiento.
   */
  const handleSave = async () => {
    if (!selectedContact) return;

    setSaving(true);
    setModalFeedback("");
    setModalError("");

    try {
      let updated = false;

      // 1. Actualizar estado si cambió
      if (formEstado && formEstado !== selectedContact.estado) {
        await updateEstadoContacto(selectedContact.id, formEstado);
        updated = true;
      }

      // 2. Reasignar asesor si es ADMIN y cambió la selección
      if (
        isAdmin &&
        formAgenteId &&
        Number(formAgenteId) !== (selectedContact.agenteId || null)
      ) {
        await asignarAgenteContacto(selectedContact.id, formAgenteId);
        updated = true;
      }

      // 3. Registrar nueva nota de seguimiento si se ingresó texto
      if (formNota.trim()) {
        if (formNota.trim().length < 3) {
          setModalError("La nota de seguimiento debe tener al menos 3 caracteres.");
          setSaving(false);
          return;
        }
        await addSeguimientoContacto(selectedContact.id, formNota.trim());
        setFormNota("");
        updated = true;
      }

      if (updated) {
        setModalFeedback("Cambios guardados exitosamente.");
        setFeedback("Contacto #" + selectedContact.id + " actualizado con éxito.");

        // Refrescar detalle en modal
        const fresh = await getContactoById(selectedContact.id);
        setSelectedContact(fresh);
        setFormEstado(fresh.estado || "Pendiente");
        setFormAgenteId(fresh.agenteId ? String(fresh.agenteId) : "");

        // Refrescar tabla en segundo plano
        cargarContactos();
      } else {
        setModalFeedback("No se detectaron modificaciones para guardar.");
      }
    } catch (err) {
      console.error("Error al guardar seguimiento:", err);
      setModalError(err.message || "Error al guardar los cambios en el servidor.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <AdminLayout title={isAdmin ? "Gestión Global de Contactos" : "Solicitudes / Contactos"}>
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
              {isAdmin ? "Todos los Contactos" : "Mis Contactos Asignados y Libres"}
            </p>
            <span style={{ fontSize: "12px", color: "var(--color-text-muted, #64748b)" }}>
              Total: {totalItems} {totalItems === 1 ? "registro" : "registros"}
            </span>
          </div>

          <div style={{ display: "flex", gap: "10px", flexWrap: "wrap", alignItems: "center" }}>
            <SearchBar
              placeholder="Buscar por cliente, email, propiedad, mensaje..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />

            {/* Filtro por Tipo */}
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "160px" }}
              value={tipoFilter}
              onChange={(e) => {
                setTipoFilter(e.target.value);
                setPage(1);
              }}
              aria-label="Filtrar por tipo"
            >
              {TIPOS_CONTACTO.map((t) => (
                <option key={t} value={t}>
                  Tipo: {t}
                </option>
              ))}
            </select>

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
              {ESTADOS_CONTACTO.map((e) => (
                <option key={e} value={e}>
                  {e}
                </option>
              ))}
            </select>

            {/* Filtro por Agente (solo ADMIN) */}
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
          </div>
        </div>

        {/* Tabla de Resultados o Estados Especiales */}
        {loading ? (
          <div style={{ padding: "40px", textAlign: "center", color: "var(--color-text-muted, #64748b)" }}>
            <div className="spinner" style={{ margin: "0 auto 12px auto" }} />
            <p>Cargando contactos desde el servidor...</p>
          </div>
        ) : contactos.length === 0 ? (
          <EmptyState
            icon="✉️"
            title="No hay contactos"
            message={
              search || estadoFilter !== "Todos" || tipoFilter !== "Todos"
                ? "No se encontraron contactos que coincidan con los filtros seleccionados."
                : "Aún no se han registrado mensajes ni solicitudes de prospectos."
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
                    <th>Email</th>
                    <th>Teléfono</th>
                    <th>Propiedad</th>
                    <th>Tipo</th>
                    <th>Asesor Asignado</th>
                    <th>Fecha</th>
                    <th>Estado</th>
                    <th>Seguimientos</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {contactos.map((c) => (
                    <tr key={c.id}>
                      <td style={{ fontWeight: "600", color: "#64748b" }}>#{c.id}</td>
                      <td>
                        <strong>{c.clienteNombreCompleto || c.clienteNombre || "—"}</strong>
                      </td>
                      <td>{c.clienteEmail || "—"}</td>
                      <td>{c.clienteTelefono || "—"}</td>
                      <td>{c.propiedadTitulo || <span style={{ color: "#94a3b8" }}>— General —</span>}</td>
                      <td>
                        <span style={{ fontSize: "12px", color: "#475569" }}>{c.tipo}</span>
                      </td>
                      <td>
                        {c.agenteNombre ? (
                          <span style={{ fontWeight: "500", color: "#1e293b" }}>{c.agenteNombre}</span>
                        ) : (
                          <span style={{ color: "#d97706", fontWeight: "600", fontSize: "12px" }}>
                            ⚡ Sin asignar (Libre)
                          </span>
                        )}
                      </td>
                      <td style={{ whiteSpace: "nowrap", fontSize: "12px" }}>
                        {c.creadoEn ? new Date(c.creadoEn).toLocaleDateString() : "—"}
                      </td>
                      <td>
                        <span className={`status-badge ${getStatusBadgeClass(c.estado)}`}>
                          {c.estado}
                        </span>
                      </td>
                      <td style={{ textAlign: "center" }}>
                        <span
                          style={{
                            background: "#f1f5f9",
                            padding: "2px 8px",
                            borderRadius: "12px",
                            fontSize: "12px",
                            fontWeight: "600",
                            color: "#334155",
                          }}
                        >
                          💬 {c.seguimientosCount ?? (c.seguimientos ? c.seguimientos.length : 0)}
                        </span>
                      </td>
                      <td>
                        <button
                          className="btn-admin btn-admin-primary"
                          style={{ padding: "5px 10px", fontSize: "12px" }}
                          onClick={() => openManage(c)}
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

      {/* Modal de Gestión de Contacto y Seguimientos */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={selectedContact ? `Gestionar Contacto #${selectedContact.id}` : "Detalle de Contacto"}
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
        {selectedContact && (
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
                <p>Cargando información del contacto...</p>
              </div>
            ) : (
              <>
                {/* Tarjeta de Resumen del Contacto */}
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
                      {selectedContact.clienteNombreCompleto || selectedContact.clienteNombre || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Email:</strong> {selectedContact.clienteEmail || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Teléfono:</strong> {selectedContact.clienteTelefono || "—"}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Tipo:</strong> {selectedContact.tipo}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Propiedad de interés:</strong>{" "}
                      {selectedContact.propiedadTitulo ? (
                        <span>
                          {selectedContact.propiedadTitulo} (ID #{selectedContact.propiedadId})
                        </span>
                      ) : (
                        <span style={{ color: "#64748b" }}>Contacto general</span>
                      )}
                    </p>
                    <p style={{ margin: 0 }}>
                      <strong>Asesor asignado:</strong>{" "}
                      {selectedContact.agenteNombre ? (
                        <span>{selectedContact.agenteNombre}</span>
                      ) : (
                        <span style={{ color: "#d97706", fontWeight: "600" }}>
                          Sin asignar (Libre)
                        </span>
                      )}
                    </p>
                    <p style={{ margin: 0, gridColumn: "span 2" }}>
                      <strong>Fecha de registro:</strong>{" "}
                      {selectedContact.creadoEn ? new Date(selectedContact.creadoEn).toLocaleString() : "—"}
                    </p>
                  </div>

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
                      Mensaje del interesado:
                    </strong>
                    <span style={{ color: "#1e293b", whiteSpace: "pre-wrap" }}>
                      {selectedContact.mensaje}
                    </span>
                  </div>
                </div>

                {/* Formulario de Actualización */}
                <div className="admin-form-row">
                  <div className="admin-form-group" style={{ flex: 1 }}>
                    <label className="admin-form-label">Estado del Contacto</label>
                    <select
                      className="admin-form-control"
                      value={formEstado}
                      onChange={(e) => setFormEstado(e.target.value)}
                    >
                      {ESTADOS_CONTACTO.map((e) => (
                        <option key={e} value={e}>
                          {e}
                        </option>
                      ))}
                    </select>
                  </div>

                  {/* Asignación exclusiva para ADMIN */}
                  {isAdmin && agentesList.length > 0 && (
                    <div className="admin-form-group" style={{ flex: 1 }}>
                      <label className="admin-form-label">Reasignar Asesor</label>
                      <select
                        className="admin-form-control"
                        value={formAgenteId}
                        onChange={(e) => setFormAgenteId(e.target.value)}
                      >
                        <option value="">-- Seleccionar Asesor --</option>
                        {agentesList.map((a) => (
                          <option key={a.id} value={a.id}>
                            {a.nombre} ({a.cargo || "Asesor"})
                          </option>
                        ))}
                      </select>
                    </div>
                  )}
                </div>

                {/* Nota de Seguimiento */}
                <div className="admin-form-group" style={{ marginTop: "12px" }}>
                  <label className="admin-form-label">
                    Nueva nota de seguimiento (Opcional)
                  </label>
                  <textarea
                    className="admin-form-control"
                    rows="3"
                    placeholder="Escribe acuerdos, llamadas, respuestas o avances alcanzados con el prospecto..."
                    value={formNota}
                    onChange={(e) => setFormNota(e.target.value)}
                  />
                  <span style={{ fontSize: "11px", color: "#64748b" }}>
                    * El asesor autenticado se registrará automáticamente como autor de la nota en el backend.
                  </span>
                </div>

                {/* Historial de Seguimientos */}
                <div style={{ marginTop: "20px" }}>
                  <label className="admin-form-label" style={{ marginBottom: "8px" }}>
                    Historial de seguimiento (
                    {selectedContact.seguimientos ? selectedContact.seguimientos.length : 0} notas)
                  </label>

                  {!selectedContact.seguimientos || selectedContact.seguimientos.length === 0 ? (
                    <div
                      style={{
                        padding: "16px",
                        textAlign: "center",
                        background: "#f8fafc",
                        border: "1px dashed #cbd5e1",
                        borderRadius: "6px",
                        color: "#94a3b8",
                        fontSize: "13px",
                      }}
                    >
                      Aún no hay notas de seguimiento registradas para este contacto.
                    </div>
                  ) : (
                    <div
                      style={{
                        maxHeight: "220px",
                        overflowY: "auto",
                        border: "1px solid #e2e8f0",
                        borderRadius: "6px",
                        background: "#fff",
                      }}
                    >
                      {selectedContact.seguimientos.map((seg, idx) => (
                        <div
                          key={seg.id || idx}
                          style={{
                            padding: "10px 14px",
                            borderBottom:
                              idx < selectedContact.seguimientos.length - 1
                                ? "1px solid #f1f5f9"
                                : "none",
                            fontSize: "13px",
                          }}
                        >
                          <div
                            style={{
                              display: "flex",
                              justifyContent: "space-between",
                              color: "#64748b",
                              fontSize: "11px",
                              marginBottom: "4px",
                            }}
                          >
                            <span>
                              👤 <strong>{seg.agenteNombre || "Asesor Inmobiliario"}</strong>
                            </span>
                            <span>
                              🕒 {seg.creadoEn ? new Date(seg.creadoEn).toLocaleString() : "—"}
                            </span>
                          </div>
                          <div style={{ color: "#1e293b", whiteSpace: "pre-wrap" }}>
                            {seg.nota}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}
          </div>
        )}
      </Modal>
    </AdminLayout>
  );
}
