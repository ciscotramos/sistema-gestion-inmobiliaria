import { useState, useEffect } from "react";
import AdminLayout from "../components/AdminLayout";
import EmptyState from "../components/EmptyState";
import SearchBar from "../components/SearchBar";
import Modal from "../components/Modal";
import ConfirmDialog from "../components/ConfirmDialog";
import AdminPagination from "../components/AdminPagination";
import { getUsuarios, createUsuario, updateUsuario, cambiarEstadoUsuario } from "../services/usuariosService";
import { useAuth } from "../../auth/useAuth";

/**
 * Usuarios / Agentes — Panel Administrativo
 *
 * Módulo conectado a Spring Boot con autenticación JWT y autorización RBAC (ROLE_ADMIN).
 * Crea y edita agentes (contraseñas con BCrypt en el backend) y los activa o desactiva.
 * La desactivación es lógica: el usuario conserva su historial y no puede iniciar sesión.
 */

const COLUMNS = [
  "ID", "Nombre", "Email", "Rol", "Teléfono", "Estado", "Acciones",
];

const INITIAL_FORM = {
  nombre: "",
  email: "",
  rol: "AGENTE",
  telefono: "",
  cargo: "Asesor Inmobiliario",
  password: "",
};

export default function Usuarios() {
  const [usuarios, setUsuarios] = useState([]);
  const [search, setSearch] = useState("");
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(INITIAL_FORM);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [usuarioEstado, setUsuarioEstado] = useState(null);
  const [saveError, setSaveError] = useState("");
  const [loadError, setLoadError] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [page, setPage] = useState(1);
  const PER_PAGE = 10;
  const { usuario: sesion } = useAuth();

  const cargarUsuarios = async () => {
    setLoading(true);
    setLoadError("");
    try {
      const data = await getUsuarios();
      setUsuarios(Array.isArray(data) ? data : []);
    } catch (err) {
      setUsuarios([]);
      setLoadError(err.message || "No se pudo cargar la lista de usuarios desde el servidor.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    cargarUsuarios();
  }, []);

  const filtered = usuarios.filter((u) =>
    [u.nombre, u.email, u.rol]
      .join(" ")
      .toLowerCase()
      .includes(search.toLowerCase())
  );
  const totalPages = Math.max(1, Math.ceil(filtered.length / PER_PAGE));
  const paginated = filtered.slice((page - 1) * PER_PAGE, page * PER_PAGE);

  const openCreate = () => {
    setEditingId(null);
    setSaveError("");
    setForm(INITIAL_FORM);
    setModalOpen(true);
  };

  const openEdit = (u) => {
    setEditingId(u.id);
    setSaveError("");
    setForm({
      nombre: u.nombre,
      email: u.email,
      rol: u.rol,
      telefono: u.telefono || "",
      cargo: u.cargo || "",
      password: "",
    });
    setModalOpen(true);
  };

  const handleSave = async () => {
    if (!form.nombre.trim() || !form.email.trim()) {
      setSaveError("El nombre y el correo son obligatorios.");
      return;
    }
    if (editingId === null && form.password.length < 6) {
      setSaveError("La contraseña inicial debe tener al menos 6 caracteres.");
      return;
    }
    setSaveError("");
    setSaving(true);
    try {
      if (editingId !== null) {
        await updateUsuario(editingId, form);
      } else {
        await createUsuario(form);
      }
      await cargarUsuarios();
      setModalOpen(false);
    } catch (err) {
      setSaveError(err.message || "No se pudo guardar el usuario.");
    } finally {
      setSaving(false);
    }
  };

  const esCuentaPropia = (u) => sesion?.email && u.email?.toLowerCase() === sesion.email.toLowerCase();

  const askCambiarEstado = (u) => { setUsuarioEstado(u); setConfirmOpen(true); };
  const handleCambiarEstado = async () => {
    if (!usuarioEstado) return;
    const nuevo = usuarioEstado.estado === "Activo" ? "Inactivo" : "Activo";
    try {
      await cambiarEstadoUsuario(usuarioEstado.id, nuevo);
      await cargarUsuarios();
    } catch (err) {
      setLoadError(err.message || "No se pudo cambiar el estado del usuario.");
    } finally {
      setConfirmOpen(false);
      setUsuarioEstado(null);
    }
  };

  const rolClass = { ADMIN: "status-admin", AGENTE: "status-agente" };

  return (
    <AdminLayout title="Usuarios / Agentes">
      <div className="admin-card">
        <div className="admin-card-header">
          <p className="admin-card-title">Usuarios / Agentes</p>
          <div style={{ display: "flex", gap: "10px", alignItems: "center", flexWrap: "wrap" }}>
            <SearchBar
              placeholder="Buscar usuario..."
              value={search}
              onChange={(v) => { setSearch(v); setPage(1); }}
            />
            <button className="btn-admin btn-admin-primary" onClick={openCreate}>
              + Nuevo usuario
            </button>
          </div>
        </div>

        <div style={{
          margin: "0 24px",
          padding: "10px 14px",
          background: "rgba(201, 168, 76, 0.06)",
          border: "1px solid rgba(201, 168, 76, 0.2)",
          borderRadius: "8px",
          fontSize: "12px",
          color: "#a8872e",
          marginBottom: "4px",
          marginTop: "16px",
        }}>
          📝 Los usuarios creados aquí tienen el rol de AGENTE. Desactivar un usuario conserva su historial e impide que inicie sesión.
        </div>

        {loadError && (
          <div style={{
            margin: "12px 24px 0", padding: "10px 14px", background: "#fef2f2",
            border: "1px solid #f87171", color: "#b91c1c", borderRadius: "6px", fontSize: "13px",
          }}>
            ⚠ {loadError}
          </div>
        )}

        {loading ? (
          <p style={{ padding: "24px", color: "#888" }}>Cargando usuarios...</p>
        ) : filtered.length === 0 ? (
          <EmptyState
            icon="👤"
            title="No hay usuarios registrados"
            message="Haz clic en '+ Nuevo usuario' para agregar el primer usuario o agente."
            action={
              <button className="btn-admin btn-admin-primary" onClick={openCreate}>
                + Nuevo usuario
              </button>
            }
          />
        ) : (
          <>
            <div className="admin-table-wrapper" style={{ marginTop: "16px" }}>
              <table className="admin-table">
                <thead>
                  <tr>{COLUMNS.map((c) => <th key={c}>{c}</th>)}</tr>
                </thead>
                <tbody>
                  {paginated.map((u) => (
                    <tr key={u.id}>
                      <td>#{u.id}</td>
                      <td>
                        <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                          <div style={{
                            width: "28px", height: "28px", borderRadius: "50%",
                            background: u.rol === "ADMIN" ? "#c9a84c" : "#3b82f6",
                            display: "flex", alignItems: "center", justifyContent: "center",
                            color: "#fff", fontWeight: 700, fontSize: "11px", flexShrink: 0,
                          }}>
                            {u.nombre?.[0]?.toUpperCase()}
                          </div>
                          {u.nombre}
                        </div>
                      </td>
                      <td>{u.email}</td>
                      <td>
                        <span className={`status-badge ${rolClass[u.rol] || ""}`}>
                          {u.rol}
                        </span>
                      </td>
                      <td>{u.telefono || "—"}</td>
                      <td>
                        <span className={`status-badge status-${u.estado?.toLowerCase()}`}>
                          {u.estado}
                        </span>
                      </td>
                      <td>
                        <div className="td-actions">
                          <button className="btn-admin-icon btn-edit" onClick={() => openEdit(u)} title="Editar">✏️</button>
                          {!esCuentaPropia(u) && (
                            <button
                              className={`btn-admin-icon ${u.estado === "Activo" ? "btn-delete" : "btn-edit"}`}
                              onClick={() => askCambiarEstado(u)}
                              title={u.estado === "Activo" ? "Desactivar" : "Activar"}
                            >
                              {u.estado === "Activo" ? "⛔" : "✅"}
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
              currentPage={page} totalPages={totalPages}
              totalItems={filtered.length} perPage={PER_PAGE}
              onPageChange={setPage}
            />
          </>
        )}
      </div>

      {/* Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editingId ? "Editar usuario" : "Nuevo usuario"}
        footer={
          <>
            <button className="btn-cancel" onClick={() => setModalOpen(false)}>Cancelar</button>
            <button className="btn-admin btn-admin-primary" onClick={handleSave} disabled={saving}>
              {saving ? "Guardando..." : editingId ? "Guardar cambios" : "Crear usuario"}
            </button>
          </>
        }
      >
        <div className="admin-form">
          {saveError && (
            <div style={{
              background: "#fef2f2",
              border: "1px solid #f87171",
              color: "#b91c1c",
              padding: "10px 14px",
              borderRadius: "6px",
              marginBottom: "16px",
              fontSize: "14px"
            }}>
              ⚠ {saveError}
            </div>
          )}
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Nombre completo *</label>
              <input className="admin-form-control" placeholder="Nombre completo"
                value={form.nombre}
                onChange={(e) => setForm({ ...form, nombre: e.target.value })} />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Email *</label>
              <input type="email" className="admin-form-control" placeholder="correo@ejemplo.com"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </div>
          </div>
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Teléfono</label>
              <input className="admin-form-control" placeholder="+51 999 999 999"
                value={form.telefono}
                onChange={(e) => setForm({ ...form, telefono: e.target.value })} />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">Rol</label>
              <input className="admin-form-control" value={form.rol || "AGENTE"} disabled style={{ background: "#f5f5f5" }} />
            </div>
          </div>
          <div className="admin-form-row">
            <div className="admin-form-group">
              <label className="admin-form-label">Cargo</label>
              <input className="admin-form-control" placeholder="Asesor Inmobiliario"
                value={form.cargo}
                onChange={(e) => setForm({ ...form, cargo: e.target.value })} />
            </div>
            <div className="admin-form-group">
              <label className="admin-form-label">
                {editingId ? "Nueva contraseña (opcional)" : "Contraseña inicial *"}
              </label>
              <input type="password" className="admin-form-control" autoComplete="new-password"
                placeholder={editingId ? "Dejar vacío para no cambiarla" : "Mínimo 6 caracteres"}
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })} />
            </div>
          </div>
        </div>
      </Modal>

      <ConfirmDialog
        open={confirmOpen} onClose={() => { setConfirmOpen(false); setUsuarioEstado(null); }}
        onConfirm={handleCambiarEstado}
        confirmLabel={usuarioEstado?.estado === "Activo" ? "Desactivar" : "Activar"}
        icon={usuarioEstado?.estado === "Activo" ? "⛔" : "✅"}
        title={usuarioEstado?.estado === "Activo" ? "¿Desactivar usuario?" : "¿Activar usuario?"}
        message={usuarioEstado?.estado === "Activo"
          ? `${usuarioEstado?.nombre} no podrá iniciar sesión. Su historial de propiedades, operaciones y comisiones se conserva.`
          : `${usuarioEstado?.nombre} podrá volver a iniciar sesión.`}
      />
    </AdminLayout>
  );
}
