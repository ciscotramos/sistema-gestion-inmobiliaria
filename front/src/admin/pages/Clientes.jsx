import { useState, useEffect, useCallback } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import ConfirmDialog from "../components/ConfirmDialog";
import AdminPagination from "../components/AdminPagination";
import { useAuth } from "../../auth/useAuth";
import {
  getClientes,
  createCliente,
  updateCliente,
  deleteCliente,
} from "../services/clientesService";
import { getPropiedades } from "../services/propiedadesService";
import { getUsuarios } from "../services/usuariosService";

/**
 * Clientes — Panel Administrativo
 * Conectado a la API REST de Spring Boot (:8080) con MySQL Master/Replica y JWT.
 */

// Tipos permitidos según restricción CHECK 'chk_clientes_tipo' en MySQL
const TIPO_OPTIONS = ["Comprador", "Propietario", "Arrendatario", "Interesado"];
const ESTADO_OPTIONS = ["Activo", "Inactivo"];
const ORIGEN_OPTIONS = [
  "Registro manual",
  "Contacto desde propiedad",
  "Contacto general",
  "Solicitud de visita",
];

const INITIAL_FORM = {
  nombre: "",
  apellido: "",
  email: "",
  telefono: "",
  tipo: "",
  origen: "Registro manual",
  propiedadInteresId: "",
  agenteId: "",
  estado: "Activo",
};

const COLUMNS = [
  "ID",
  "Nombre",
  "Apellido",
  "Teléfono",
  "Email",
  "Tipo",
  "Agente Asignado",
  "Fecha Registro",
  "Estado",
  "Acciones",
];

export default function Clientes() {
  const { usuario } = useAuth();
  const isAdmin = usuario?.rol === "ADMIN";

  // Estado de listado y paginación
  const [clientes, setClientes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [successMsg, setSuccessMsg] = useState("");
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalItems, setTotalItems] = useState(0);
  const PER_PAGE = 10;

  // Filtros dinámicos
  const [search, setSearch] = useState("");
  const [tipoFilter, setTipoFilter] = useState("Todos");
  const [estadoFilter, setEstadoFilter] = useState("Activo");
  const [agenteFilter, setAgenteFilter] = useState("Todos");

  // Catálogos auxiliares reales
  const [propiedadesList, setPropiedadesList] = useState([]);
  const [agentesList, setAgentesList] = useState([]);

  // Modales y formularios
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(INITIAL_FORM);
  const [formError, setFormError] = useState("");
  const [saving, setSaving] = useState(false);

  // Modal de confirmación para desactivación lógica
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [deletingCliente, setDeletingCliente] = useState(null);

  /**
   * Carga la lista paginada de clientes desde el backend Spring Boot.
   */
  const cargarClientes = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const params = {
        page: page - 1, // Spring Boot Pageable es 0-based
        size: PER_PAGE,
        search: search.trim() || undefined,
        tipo: tipoFilter !== "Todos" ? tipoFilter : undefined,
        estado: estadoFilter !== "Todos" ? estadoFilter : undefined,
        agenteId: isAdmin && agenteFilter !== "Todos" ? agenteFilter : undefined,
        sortBy: "id",
        sortDir: "desc",
      };

      const data = await getClientes(params);
      setClientes(data?.content || []);
      setTotalPages(data?.totalPages || 1);
      setTotalItems(data?.totalElements || 0);
    } catch (err) {
      console.error("Error al cargar clientes:", err);
      setError(err.message || "Error al conectar con el servidor de clientes.");
      setClientes([]);
    } finally {
      setLoading(false);
    }
  }, [page, search, tipoFilter, estadoFilter, agenteFilter, isAdmin]);

  useEffect(() => {
    cargarClientes();
  }, [cargarClientes]);

  /**
   * Carga catálogos reales de propiedades y agentes (solo ADMIN).
   */
  useEffect(() => {
    // Propiedades reales para el selector de propiedad de interés
    getPropiedades({ size: 100 })
      .then((data) => {
        setPropiedadesList(data?.content || []);
      })
      .catch((err) => {
        console.warn("No se pudieron cargar propiedades para el selector:", err);
      });

    // Agentes reales (solo permitido para rol ADMIN)
    if (isAdmin) {
      getUsuarios()
        .then((agentes) => {
          if (Array.isArray(agentes)) {
            setAgentesList(agentes.filter((u) => u.estado === "Activo"));
          }
        })
        .catch((err) => {
          console.warn("No se pudieron cargar agentes para el selector:", err);
        });
    }
  }, [isAdmin]);

  /**
   * Apertura del modal de creación.
   */
  const openCreate = () => {
    setEditingId(null);
    setFormError("");
    setForm({
      ...INITIAL_FORM,
      agenteId: isAdmin ? "" : (usuario?.id || ""),
    });
    setModalOpen(true);
  };

  /**
   * Apertura del modal de edición.
   */
  const openEdit = (cliente) => {
    setEditingId(cliente.id);
    setFormError("");
    setForm({
      nombre: cliente.nombre || "",
      apellido: cliente.apellido || "",
      email: cliente.email || "",
      telefono: cliente.telefono || "",
      tipo: cliente.tipo || "",
      origen: cliente.origen || "Registro manual",
      propiedadInteresId: cliente.propiedadInteresId ? String(cliente.propiedadInteresId) : "",
      agenteId: cliente.agenteId ? String(cliente.agenteId) : (isAdmin ? "" : String(usuario?.id || "")),
      estado: cliente.estado || "Activo",
    });
    setModalOpen(true);
  };

  /**
   * Guarda o actualiza un cliente con validación previa en cliente y servidor.
   */
  const handleSave = async () => {
    setFormError("");

    const nombreLimpio = form.nombre.trim();
    if (!nombreLimpio) {
      setFormError("El nombre es obligatorio.");
      return;
    }
    if (nombreLimpio.length < 2) {
      setFormError("El nombre debe tener al menos 2 caracteres.");
      return;
    }

    const emailLimpio = form.email.trim();
    const telefonoLimpio = form.telefono.trim();

    // Regla de contacto: Al menos email o teléfono es obligatorio
    if (!emailLimpio && !telefonoLimpio) {
      setFormError("Debe proporcionar al menos un medio de contacto: correo electrónico o teléfono.");
      return;
    }

    if (emailLimpio && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailLimpio)) {
      setFormError("El formato del correo electrónico es inválido.");
      return;
    }

    const payload = {
      nombre: nombreLimpio,
      apellido: form.apellido?.trim() || null,
      email: emailLimpio || null,
      telefono: telefonoLimpio || null,
      tipo: form.tipo || null,
      origen: form.origen || "Registro manual",
      propiedadInteresId: form.propiedadInteresId ? Number(form.propiedadInteresId) : null,
      agenteId: isAdmin && form.agenteId ? Number(form.agenteId) : null,
      estado: form.estado || "Activo",
    };

    setSaving(true);
    try {
      if (editingId !== null) {
        await updateCliente(editingId, payload);
        setSuccessMsg("Cliente actualizado exitosamente.");
      } else {
        await createCliente(payload);
        setSuccessMsg("Cliente registrado exitosamente.");
      }
      setModalOpen(false);
      await cargarClientes();
    } catch (err) {
      console.error("Error al guardar cliente:", err);
      setFormError(err.message || "Error al procesar la solicitud en el servidor.");
    } finally {
      setSaving(false);
    }
  };

  /**
   * Abre modal de confirmación para desactivación lógica.
   */
  const askDelete = (cliente) => {
    setDeletingCliente(cliente);
    setConfirmOpen(true);
  };

  /**
   * Confirma la desactivación lógica en el backend.
   */
  const handleDelete = async () => {
    if (!deletingCliente) return;

    try {
      await deleteCliente(deletingCliente.id);
      setSuccessMsg(`Cliente #${deletingCliente.id} desactivado correctamente.`);
      setConfirmOpen(false);
      setDeletingCliente(null);
      await cargarClientes();
    } catch (err) {
      console.error("Error al desactivar cliente:", err);
      setError(err.message || "Error al desactivar cliente.");
      setConfirmOpen(false);
    }
  };

  const formatearFecha = (fechaStr) => {
    if (!fechaStr) return "—";
    try {
      const d = new Date(fechaStr);
      return isNaN(d.getTime()) ? fechaStr : d.toLocaleDateString("es-PE");
    } catch (_) {
      return fechaStr;
    }
  };

  return (
    <AdminLayout title="Clientes">
      <div className="admin-card">
        {/* Banner de Mensajes de Éxito */}
        {successMsg && (
          <div
            style={{
              padding: "10px 14px",
              marginBottom: "16px",
              borderRadius: "6px",
              background: "rgba(34, 197, 94, 0.12)",
              color: "#15803d",
              border: "1px solid rgba(34, 197, 94, 0.3)",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <span>✅ {successMsg}</span>
            <button
              onClick={() => setSuccessMsg("")}
              style={{
                border: "none",
                background: "transparent",
                cursor: "pointer",
                fontSize: "14px",
                color: "#15803d",
              }}
              title="Cerrar"
            >
              ✕
            </button>
          </div>
        )}

        {/* Banner de Mensajes de Error */}
        {error && (
          <div
            style={{
              padding: "10px 14px",
              marginBottom: "16px",
              borderRadius: "6px",
              background: "rgba(239, 68, 68, 0.1)",
              color: "#b91c1c",
              border: "1px solid rgba(239, 68, 68, 0.3)",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <span>⚠️ {error}</span>
            <button
              onClick={() => setError("")}
              style={{
                border: "none",
                background: "transparent",
                cursor: "pointer",
                fontSize: "14px",
                color: "#b91c1c",
              }}
              title="Cerrar"
            >
              ✕
            </button>
          </div>
        )}

        {/* Header con búsqueda, filtros y botón de creación */}
        <div className="admin-card-header" style={{ alignItems: "flex-start", gap: "12px", flexWrap: "wrap" }}>
          <div>
            <p className="admin-card-title">
              {isAdmin ? "Clientes" : "Mis Clientes y Prospectos"}
            </p>
            <span style={{ fontSize: "12px", color: "var(--color-text-muted, #64748b)" }}>
              {totalItems} cliente(s) encontrado(s) en la base de datos
            </span>
          </div>

          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar por nombre, email o teléfono..."
              value={search}
              onChange={(v) => {
                setSearch(v);
                setPage(1);
              }}
            />

            {/* Filtro por Tipo */}
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "140px" }}
              value={tipoFilter}
              onChange={(e) => {
                setTipoFilter(e.target.value);
                setPage(1);
              }}
              aria-label="Filtrar por tipo"
            >
              <option value="Todos">Tipo: Todos</option>
              {TIPO_OPTIONS.map((t) => (
                <option key={t} value={t}>
                  {t}
                </option>
              ))}
            </select>

            {/* Filtro por Estado */}
            <select
              className="admin-form-control"
              style={{ width: "auto", minWidth: "130px" }}
              value={estadoFilter}
              onChange={(e) => {
                setEstadoFilter(e.target.value);
                setPage(1);
              }}
              aria-label="Filtrar por estado"
            >
              <option value="Todos">Estado: Todos</option>
              <option value="Activo">Activos</option>
              <option value="Inactivo">Inactivos</option>
            </select>

            {/* Filtro por Agente (solo ADMIN) */}
            {isAdmin && agentesList.length > 0 && (
              <select
                className="admin-form-control"
                style={{ width: "auto", minWidth: "150px" }}
                value={agenteFilter}
                onChange={(e) => {
                  setAgenteFilter(e.target.value);
                  setPage(1);
                }}
                aria-label="Filtrar por agente"
              >
                <option value="Todos">Agente: Todos</option>
                {agentesList.map((a) => (
                  <option key={a.id} value={a.id}>
                    {a.nombre}
                  </option>
                ))}
              </select>
            )}

            <button className="btn-admin btn-admin-primary" onClick={openCreate}>
              + Nuevo cliente
            </button>
          </div>
        </div>

        {/* Tabla de Resultados o Estados Especiales */}
        {loading ? (
          <div style={{ padding: "40px", textAlign: "center", color: "var(--color-text-muted, #64748b)" }}>
            <div className="spinner" style={{ margin: "0 auto 12px auto" }} />
            <p>Cargando clientes desde el servidor...</p>
          </div>
        ) : clientes.length === 0 ? (
          <EmptyState
            icon="👥"
            title="No se encontraron clientes"
            message={
              search || tipoFilter !== "Todos" || estadoFilter !== "Todos"
                ? "No hay clientes que coincidan con los filtros seleccionados."
                : "Haz clic en '+ Nuevo cliente' para registrar el primer cliente."
            }
            action={
              <button className="btn-admin btn-admin-primary" onClick={openCreate}>
                + Nuevo cliente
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
                  {clientes.map((c) => (
                    <tr key={c.id}>
                      <td>#{c.id}</td>
                      <td>
                        <strong>{c.nombre}</strong>
                      </td>
                      <td>{c.apellido || "—"}</td>
                      <td>{c.telefono || "—"}</td>
                      <td>{c.email || "—"}</td>
                      <td>
                        {c.tipo ? (
                          <span className="badge-tipo">{c.tipo}</span>
                        ) : (
                          "—"
                        )}
                      </td>
                      <td>
                        {c.agenteNombre ? (
                          <span title={c.agenteEmail || ""}>
                            👤 {c.agenteNombre}
                          </span>
                        ) : (
                          <span style={{ color: "#94a3b8", fontStyle: "italic" }}>
                            Sin asignar
                          </span>
                        )}
                      </td>
                      <td>{formatearFecha(c.creadoEn)}</td>
                      <td>
                        <span className={`status-badge status-${c.estado?.toLowerCase()}`}>
                          {c.estado}
                        </span>
                      </td>
                      <td>
                        <div className="td-actions">
                          <button
                            className="btn-admin-icon btn-edit"
                            onClick={() => openEdit(c)}
                            title="Editar cliente"
                          >
                            ✏️
                          </button>

                          {/* La acción de desactivación lógica solo está permitida para ADMIN */}
                          {isAdmin && (
                            <button
                              className="btn-admin-icon btn-delete"
                              onClick={() => askDelete(c)}
                              title="Desactivar cliente (Soft-delete)"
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

      {/* Modal de Creación / Edición */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editingId ? `Editar cliente #${editingId}` : "Nuevo cliente"}
        footer={
          <>
            <button
              className="btn-cancel"
              onClick={() => setModalOpen(false)}
              disabled={saving}
            >
              Cancelar
            </button>
            <button
              className="btn-admin btn-admin-primary"
              onClick={handleSave}
              disabled={saving}
            >
              {saving
                ? "Guardando..."
                : editingId
                ? "Guardar cambios"
                : "Crear cliente"}
            </button>
          </>
        }
      >
        <div className="admin-form">
          {formError && (
            <div
              style={{
                padding: "8px 12px",
                marginBottom: "12px",
                borderRadius: "6px",
                background: "rgba(239, 68, 68, 0.1)",
                color: "#b91c1c",
                fontSize: "13px",
                border: "1px solid rgba(239, 68, 68, 0.25)",
              }}
            >
              ⚠️ {formError}
            </div>
          )}

          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Nombre *</label>
              <input
                className="admin-form-control"
                placeholder="Nombre del cliente"
                value={form.nombre}
                onChange={(e) => setForm({ ...form, nombre: e.target.value })}
                disabled={saving}
                maxLength={100}
              />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Apellido</label>
              <input
                className="admin-form-control"
                placeholder="Apellidos completos"
                value={form.apellido}
                onChange={(e) => setForm({ ...form, apellido: e.target.value })}
                disabled={saving}
                maxLength={100}
              />
            </div>
          </div>

          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">
                Email {!form.telefono?.trim() && "*"}
              </label>
              <input
                type="email"
                className="admin-form-control"
                placeholder="correo@ejemplo.com"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                disabled={saving}
                maxLength={150}
              />
              <span style={{ fontSize: "11px", color: "var(--color-text-muted, #64748b)" }}>
                Obligatorio si no ingresa teléfono
              </span>
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">
                Teléfono {!form.email?.trim() && "*"}
              </label>
              <input
                className="admin-form-control"
                placeholder="+51 999 999 999"
                value={form.telefono}
                onChange={(e) => setForm({ ...form, telefono: e.target.value })}
                disabled={saving}
                maxLength={30}
              />
              <span style={{ fontSize: "11px", color: "var(--color-text-muted, #64748b)" }}>
                Obligatorio si no ingresa correo
              </span>
            </div>
          </div>

          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Tipo de cliente</label>
              <select
                className="admin-form-control"
                value={form.tipo}
                onChange={(e) => setForm({ ...form, tipo: e.target.value })}
                disabled={saving}
              >
                <option value="">Seleccionar tipo...</option>
                {TIPO_OPTIONS.map((t) => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Estado</label>
              <select
                className="admin-form-control"
                value={form.estado}
                onChange={(e) => setForm({ ...form, estado: e.target.value })}
                disabled={saving}
              >
                {ESTADO_OPTIONS.map((e) => (
                  <option key={e} value={e}>
                    {e}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Origen del contacto</label>
              <select
                className="admin-form-control"
                value={form.origen}
                onChange={(e) => setForm({ ...form, origen: e.target.value })}
                disabled={saving}
              >
                {ORIGEN_OPTIONS.map((o) => (
                  <option key={o} value={o}>
                    {o}
                  </option>
                ))}
              </select>
            </div>

            <div className="admin-form-group">
              <label className="admin-form-label">Propiedad de interés</label>
              <select
                className="admin-form-control"
                value={form.propiedadInteresId}
                onChange={(e) => setForm({ ...form, propiedadInteresId: e.target.value })}
                disabled={saving}
              >
                <option value="">Ninguna / No especificada</option>
                {propiedadesList.map((p) => (
                  <option key={p.id} value={p.id}>
                    #{p.id} - {p.titulo}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Asignación de Agente: Control estricto de RBAC */}
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Agente responsable</label>
              {isAdmin ? (
                <select
                  className="admin-form-control"
                  value={form.agenteId}
                  onChange={(e) => setForm({ ...form, agenteId: e.target.value })}
                  disabled={saving}
                >
                  <option value="">Sin asignar (Prospecto libre)</option>
                  {agentesList.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.nombre} ({a.email})
                    </option>
                  ))}
                </select>
              ) : (
                <input
                  className="admin-form-control"
                  value={usuario?.nombre ? `${usuario.nombre} (Tú)` : "Agente actual"}
                  disabled
                  readOnly
                  title="Los agentes registran clientes asignados automáticamente a su cuenta"
                />
              )}
            </div>
          </div>
        </div>
      </Modal>

      {/* Modal de Confirmación para Desactivación Lógica (Soft-delete) */}
      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        onConfirm={handleDelete}
        title="¿Desactivar cliente?"
        message={
          deletingCliente
            ? `¿Confirmas desactivar al cliente "${deletingCliente.nombreCompleto || deletingCliente.nombre}" (ID #${deletingCliente.id})? Su estado pasará a 'Inactivo' protegiendo el historial de operaciones y alquileres asociados.`
            : "Esta acción cambiará el estado del cliente a Inactivo."
        }
      />
    </AdminLayout>
  );
}
