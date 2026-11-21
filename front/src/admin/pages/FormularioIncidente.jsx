import { useState, useEffect } from 'react';
import { crearTicket, actualizarTicket, listarPrioridades, listarEstados } from '../../services/ticketsService';

const TIPOS_INCIDENTE = ['Software', 'Base de Datos', 'Red/Conectividad', 'Seguridad', 'Operativo'];

/**
 * Formulario para crear o editar un ticket de incidencia.
 * El usuario reportante siempre viene del JWT (el backend lo extrae del token).
 */
export default function FormularioIncidente({ ticketInicial, esAdmin, onGuardado, onCancelar }) {
  const esEdicion = !!ticketInicial;

  const [form, setForm] = useState({
    titulo: ticketInicial?.titulo || '',
    descripcion: ticketInicial?.descripcion || '',
    tipoIncidente: ticketInicial?.tipoIncidente || '',
    prioridadId: ticketInicial?.prioridadId || '',
    estadoId: ticketInicial?.estadoId || '',
    usuarioAsignadoId: ticketInicial?.usuarioAsignadoId || '',
    resolucion: ticketInicial?.resolucion || '',
  });

  const [prioridades, setPrioridades] = useState([]);
  const [estados, setEstados] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [cargandoCatalogos, setCargandoCatalogos] = useState(true);

  useEffect(() => {
    const cargar = async () => {
      try {
        const [prio, est] = await Promise.all([listarPrioridades(), listarEstados()]);
        setPrioridades(prio);
        setEstados(est);
      } catch (err) {
        setError('Error al cargar catálogos.');
      } finally {
        setCargandoCatalogos(false);
      }
    };
    cargar();
  }, []);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm(prev => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);

    const payload = {
      titulo: form.titulo.trim(),
      descripcion: form.descripcion.trim(),
      tipoIncidente: form.tipoIncidente,
      prioridadId: parseInt(form.prioridadId, 10),
      ...(esAdmin && form.estadoId && { estadoId: parseInt(form.estadoId, 10) }),
      ...(esAdmin && form.usuarioAsignadoId && { usuarioAsignadoId: parseInt(form.usuarioAsignadoId, 10) }),
      ...(esAdmin && form.resolucion && { resolucion: form.resolucion.trim() }),
    };

    try {
      if (esEdicion) {
        await actualizarTicket(ticketInicial.id, payload);
      } else {
        await crearTicket(payload);
      }
      onGuardado();
    } catch (err) {
      const msg = err?.message || 'Error al guardar el ticket.';
      setError(msg);
    } finally {
      setLoading(false);
    }
  };

  if (cargandoCatalogos) return <div className="loading-state">Cargando formulario...</div>;

  return (
    <div className="formulario-incidente">
      <div className="form-header">
        <h2>{esEdicion ? `✏️ Editar Ticket ${ticketInicial.codigo}` : '🎫 Registrar Nuevo Incidente'}</h2>
        <p className="form-subtitle">
          {esEdicion
            ? 'Actualiza los datos del incidente o cambia su estado.'
            : 'Completa el formulario para abrir un nuevo ticket de soporte.'}
        </p>
      </div>

      {error && <div className="alert-error">{error}</div>}

      <form onSubmit={handleSubmit} className="form-grid">
        {/* Título */}
        <div className="form-group form-group-full">
          <label htmlFor="titulo">Título del incidente *</label>
          <input
            id="titulo"
            name="titulo"
            type="text"
            value={form.titulo}
            onChange={handleChange}
            placeholder="Describe brevemente el problema..."
            maxLength={200}
            required
          />
        </div>

        {/* Tipo de incidente */}
        <div className="form-group">
          <label htmlFor="tipoIncidente">Tipo de incidente *</label>
          <select id="tipoIncidente" name="tipoIncidente" value={form.tipoIncidente} onChange={handleChange} required>
            <option value="">-- Selecciona un tipo --</option>
            {TIPOS_INCIDENTE.map(t => (
              <option key={t} value={t}>{t}</option>
            ))}
          </select>
        </div>

        {/* Prioridad */}
        <div className="form-group">
          <label htmlFor="prioridadId">Prioridad *</label>
          <select id="prioridadId" name="prioridadId" value={form.prioridadId} onChange={handleChange} required>
            <option value="">-- Selecciona prioridad --</option>
            {prioridades.map(p => (
              <option key={p.id} value={p.id}>
                {p.nombre} — SLA: {p.slaHoras}h
              </option>
            ))}
          </select>
        </div>

        {/* Estado — solo ADMIN al editar */}
        {esAdmin && esEdicion && (
          <div className="form-group">
            <label htmlFor="estadoId">Estado del ticket</label>
            <select id="estadoId" name="estadoId" value={form.estadoId} onChange={handleChange}>
              <option value="">-- Sin cambio --</option>
              {estados.map(e => (
                <option key={e.id} value={e.id}>{e.nombre}</option>
              ))}
            </select>
          </div>
        )}

        {/* Descripción */}
        <div className="form-group form-group-full">
          <label htmlFor="descripcion">Descripción detallada *</label>
          <textarea
            id="descripcion"
            name="descripcion"
            value={form.descripcion}
            onChange={handleChange}
            placeholder="Describe el problema con todo el detalle posible: cuándo ocurre, qué impacto tiene, pasos para reproducir..."
            rows={5}
            required
          />
        </div>

        {/* Resolución — solo ADMIN al editar */}
        {esAdmin && esEdicion && (
          <div className="form-group form-group-full">
            <label htmlFor="resolucion">Notas de resolución</label>
            <textarea
              id="resolucion"
              name="resolucion"
              value={form.resolucion}
              onChange={handleChange}
              placeholder="Describe la solución aplicada al cerrar el ticket..."
              rows={3}
            />
          </div>
        )}

        {/* Botones */}
        <div className="form-actions form-group-full">
          <button type="button" className="btn-secondary" onClick={onCancelar} disabled={loading}>
            Cancelar
          </button>
          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Guardando...' : (esEdicion ? 'Actualizar Ticket' : 'Registrar Incidente')}
          </button>
        </div>
      </form>
    </div>
  );
}
