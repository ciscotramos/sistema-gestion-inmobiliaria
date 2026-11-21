import { useState } from 'react';
import { actualizarTicket } from '../../services/ticketsService';

/**
 * Vista de detalle de un ticket.
 * ADMIN puede cambiar estado, asignar usuario y agregar resolución desde aquí.
 */
export default function DetalleTicket({ ticket, esAdmin, onVolver, onActualizado }) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const formatFecha = (fecha) => {
    if (!fecha) return '—';
    return new Date(fecha).toLocaleString('es-PE', {
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit'
    });
  };

  const colorEstado = {
    'Abierto': '#3B82F6',
    'En Proceso': '#F59E0B',
    'En Espera': '#8B5CF6',
    'Resuelto': '#10B981',
    'Cerrado': '#6B7280',
  };

  return (
    <div className="detalle-ticket">
      {/* Header */}
      <div className="detalle-header">
        <button className="btn-back" onClick={onVolver}>← Volver a la lista</button>
        <div className="ticket-id-block">
          <code className="ticket-codigo">{ticket.codigo}</code>
          <span
            className="estado-pill"
            style={{ backgroundColor: colorEstado[ticket.estadoNombre] || '#6B7280' }}
          >
            {ticket.estadoNombre}
          </span>
          {ticket.slaVencido && !ticket.estadoTerminal && (
            <span className="sla-vencido-pill">⚠️ SLA Vencido</span>
          )}
        </div>
      </div>

      {error && <div className="alert-error">{error}</div>}

      {/* Contenido principal */}
      <div className="detalle-grid">
        {/* Columna izquierda: Detalles del ticket */}
        <div className="detalle-main">
          <h2 className="ticket-titulo">{ticket.titulo}</h2>

          <div className="info-row">
            <span className="info-label">Tipo de incidente</span>
            <span className="info-value">{ticket.tipoIncidente}</span>
          </div>

          <div className="info-row">
            <span className="info-label">Prioridad</span>
            <span className="prioridad-badge" style={{ backgroundColor: ticket.prioridadColor }}>
              {ticket.prioridadNombre}
            </span>
          </div>

          <div className="info-row">
            <span className="info-label">SLA</span>
            <span className={`info-value ${ticket.slaVencido ? 'text-danger' : ''}`}>
              {ticket.slaHoras}h — Límite: {formatFecha(ticket.fechaLimiteSla)}
            </span>
          </div>

          <div className="descripcion-block">
            <h3>Descripción</h3>
            <p>{ticket.descripcion}</p>
          </div>

          {ticket.resolucion && (
            <div className="resolucion-block">
              <h3>✅ Resolución aplicada</h3>
              <p>{ticket.resolucion}</p>
            </div>
          )}
        </div>

        {/* Columna derecha: Metadatos */}
        <div className="detalle-sidebar">
          <div className="sidebar-card">
            <h3>Información</h3>

            <div className="meta-item">
              <span className="meta-label">Reportado por</span>
              <span className="meta-value">{ticket.usuarioReportaNombre}</span>
            </div>

            <div className="meta-item">
              <span className="meta-label">Asignado a</span>
              <span className="meta-value">{ticket.usuarioAsignadoNombre || '— Sin asignar —'}</span>
            </div>

            <div className="meta-item">
              <span className="meta-label">Fecha de creación</span>
              <span className="meta-value">{formatFecha(ticket.creadoEn)}</span>
            </div>

            <div className="meta-item">
              <span className="meta-label">Última actualización</span>
              <span className="meta-value">{formatFecha(ticket.actualizadoEn)}</span>
            </div>
          </div>

          {/* Acciones ADMIN */}
          {esAdmin && !ticket.estadoTerminal && (
            <div className="sidebar-card acciones-admin">
              <h3>🔧 Acciones de Administrador</h3>
              <p className="acciones-hint">
                Usa el botón Editar de la lista principal para actualizar el estado, asignar agente o agregar resolución.
              </p>
              <button className="btn-secondary w-full" onClick={onVolver}>
                Volver y editar
              </button>
            </div>
          )}

          {ticket.estadoTerminal && (
            <div className="sidebar-card estado-terminal-card">
              <p>✅ Este ticket está <strong>cerrado</strong> definitivamente.</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
