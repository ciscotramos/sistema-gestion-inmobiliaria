import { useState, useEffect, useCallback } from 'react';
import AdminLayout from '../components/AdminLayout';
import { listarTickets, eliminarTicket } from '../../services/ticketsService';
import FormularioIncidente from './FormularioIncidente';
import DetalleTicket from './DetalleTicket';
import { useAuth } from '../../auth/useAuth';

/**
 * Página principal del módulo de gestión de incidencias (ITIL).
 * ADMIN: ve todos los tickets, métricas generales, puede crear, editar y eliminar.
 * AGENTE: ve solo sus tickets, puede crear.
 */
export default function Incidentes() {
  const [tickets, setTickets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [pagina, setPagina] = useState(0);
  const [totalPaginas, setTotalPaginas] = useState(0);
  const [totalElementos, setTotalElementos] = useState(0);
  const [mostrarFormulario, setMostrarFormulario] = useState(false);
  const [ticketEditando, setTicketEditando] = useState(null);
  const [ticketDetalle, setTicketDetalle] = useState(null);

  const { usuario } = useAuth();
  const esAdmin = usuario?.rol === 'ADMIN';

  const cargarTickets = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await listarTickets({ page: pagina, size: 10 });
      setTickets(data.content || []);
      setTotalPaginas(data.totalPages || 0);
      setTotalElementos(data.totalElements || 0);
    } catch (err) {
      setError('Error al cargar los tickets. Intenta de nuevo.');
      console.error(err);
    } finally {
      setLoading(false);
    }
  }, [pagina]);

  useEffect(() => { cargarTickets(); }, [cargarTickets]);

  const handleEliminar = async (id, codigo) => {
    if (!window.confirm(`¿Eliminar el ticket ${codigo}? Esta acción no se puede deshacer.`)) return;
    try {
      await eliminarTicket(id);
      await cargarTickets();
    } catch (err) {
      alert('Error al eliminar el ticket.');
    }
  };

  const getBadgeClase = (estadoNombre) => {
    const mapa = {
      'Abierto': 'badge-abierto',
      'En Proceso': 'badge-proceso',
      'En Espera': 'badge-espera',
      'Resuelto': 'badge-resuelto',
      'Cerrado': 'badge-cerrado',
    };
    return mapa[estadoNombre] || 'badge-default';
  };

  // Métricas rápidas calculadas
  const countAbiertos = tickets.filter(t => t.estadoNombre === 'Abierto').length;
  const countProceso = tickets.filter(t => t.estadoNombre === 'En Proceso' || t.estadoNombre === 'En Espera').length;
  const countResueltos = tickets.filter(t => t.estadoNombre === 'Resuelto' || t.estadoNombre === 'Cerrado').length;
  const countSlaVencidos = tickets.filter(t => t.slaVencido && !t.estadoTerminal).length;

  return (
    <AdminLayout title="Gestión de Incidencias">
      <div className="incidentes-page">
        {/* Renderizado condicional de vistas */}
        {ticketDetalle ? (
          <DetalleTicket
            ticket={ticketDetalle}
            esAdmin={esAdmin}
            onVolver={() => { setTicketDetalle(null); cargarTickets(); }}
            onActualizado={() => { setTicketDetalle(null); cargarTickets(); }}
          />
        ) : mostrarFormulario ? (
          <FormularioIncidente
            ticketInicial={ticketEditando}
            esAdmin={esAdmin}
            onGuardado={() => { setMostrarFormulario(false); setTicketEditando(null); cargarTickets(); }}
            onCancelar={() => { setMostrarFormulario(false); setTicketEditando(null); }}
          />
        ) : (
          <>
            {/* Header del módulo */}
            <div className="page-header">
              <div>
                <h1>🎫 Gestión de Incidencias y Tickets (ITIL)</h1>
                <p className="page-subtitle">
                  {esAdmin
                    ? `Consola Central de Soporte ITIL — ${totalElementos} ticket(s) en total`
                    : `Mis Incidencias Registradas — ${totalElementos} ticket(s)`}
                </p>
              </div>
              <button
                className="btn btn-primary"
                onClick={() => { setTicketEditando(null); setMostrarFormulario(true); }}
                style={{ background: '#c9a84c', color: '#1a1a1a', fontWeight: '700', border: 'none', padding: '10px 18px', borderRadius: '8px', cursor: 'pointer' }}
              >
                + Registrar Incidente
              </button>
            </div>

            {/* Tarjetas KPI de Incidencias */}
            <div className="dashboard-grid-4" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '16px' }}>
              <div className="stat-card" style={{ background: '#fff', padding: '16px 20px', borderRadius: '10px', border: '1px solid #e8e8e8', display: 'flex', alignItems: 'center', gap: '14px' }}>
                <span style={{ fontSize: '24px', background: '#eff6ff', padding: '10px', borderRadius: '8px' }}>📬</span>
                <div>
                  <div style={{ fontSize: '11px', color: '#888', textTransform: 'uppercase', fontWeight: '700' }}>Abiertos</div>
                  <strong style={{ fontSize: '20px', color: '#1d4ed8' }}>{countAbiertos}</strong>
                </div>
              </div>

              <div className="stat-card" style={{ background: '#fff', padding: '16px 20px', borderRadius: '10px', border: '1px solid #e8e8e8', display: 'flex', alignItems: 'center', gap: '14px' }}>
                <span style={{ fontSize: '24px', background: '#fef3c7', padding: '10px', borderRadius: '8px' }}>⚙️</span>
                <div>
                  <div style={{ fontSize: '11px', color: '#888', textTransform: 'uppercase', fontWeight: '700' }}>En Proceso</div>
                  <strong style={{ fontSize: '20px', color: '#b45309' }}>{countProceso}</strong>
                </div>
              </div>

              <div className="stat-card" style={{ background: '#fff', padding: '16px 20px', borderRadius: '10px', border: '1px solid #e8e8e8', display: 'flex', alignItems: 'center', gap: '14px' }}>
                <span style={{ fontSize: '24px', background: '#dcfce7', padding: '10px', borderRadius: '8px' }}>✅</span>
                <div>
                  <div style={{ fontSize: '11px', color: '#888', textTransform: 'uppercase', fontWeight: '700' }}>Resueltos / Cerrados</div>
                  <strong style={{ fontSize: '20px', color: '#15803d' }}>{countResueltos}</strong>
                </div>
              </div>

              <div className="stat-card" style={{ background: '#fff', padding: '16px 20px', borderRadius: '10px', border: '1px solid #e8e8e8', display: 'flex', alignItems: 'center', gap: '14px' }}>
                <span style={{ fontSize: '24px', background: '#fee2e2', padding: '10px', borderRadius: '8px' }}>⚠️</span>
                <div>
                  <div style={{ fontSize: '11px', color: '#888', textTransform: 'uppercase', fontWeight: '700' }}>SLA Vencidos</div>
                  <strong style={{ fontSize: '20px', color: countSlaVencidos > 0 ? '#b91c1c' : '#15803d' }}>{countSlaVencidos}</strong>
                </div>
              </div>
            </div>

            {/* Estado de carga / error */}
            {loading && <div className="loading-state" style={{ padding: '40px', textAlign: 'center', color: '#666' }}>Cargando consola de tickets...</div>}
            {error && <div className="alert-error" style={{ padding: '14px', background: '#fef2f2', border: '1px solid #fecaca', borderRadius: '8px', color: '#b91c1c' }}>{error}</div>}

            {/* Tabla de tickets */}
            {!loading && !error && (
              <>
                {tickets.length === 0 ? (
                  <div className="empty-state" style={{ background: '#fff', padding: '48px', borderRadius: '12px', textAlign: 'center', border: '1px solid #e8e8e8' }}>
                    <div style={{ fontSize: '42px', marginBottom: '12px' }}>🎫</div>
                    <h3 style={{ margin: '0 0 6px 0', color: '#1a1a1a' }}>No hay incidencias registradas</h3>
                    <p style={{ color: '#666', fontSize: '13px', marginBottom: '20px' }}>Todos los servicios inmobiliarios están funcionando con normalidad.</p>
                    <button
                      className="btn-primary"
                      onClick={() => setMostrarFormulario(true)}
                      style={{ background: '#c9a84c', color: '#1a1a1a', fontWeight: '700', border: 'none', padding: '10px 20px', borderRadius: '8px', cursor: 'pointer' }}
                    >
                      Reportar Incidente
                    </button>
                  </div>
                ) : (
                  <div className="admin-table-wrapper" style={{ background: '#fff', borderRadius: '12px', border: '1px solid #e8e8e8', overflow: 'hidden' }}>
                    <table className="admin-table">
                      <thead>
                        <tr>
                          <th>Código</th>
                          <th>Título del Incidente</th>
                          <th>Tipo</th>
                          <th>Prioridad</th>
                          <th>Estado</th>
                          {esAdmin && <th>Reportado Por</th>}
                          <th>Límite SLA</th>
                          <th style={{ textAlign: 'center' }}>Acciones</th>
                        </tr>
                      </thead>
                      <tbody>
                        {tickets.map((t) => (
                          <tr key={t.id} className={t.slaVencido && !t.estadoTerminal ? 'row-sla-vencido' : ''}>
                            <td>
                              <code style={{ background: '#f3f4f6', padding: '3px 8px', borderRadius: '4px', fontWeight: '700', fontSize: '12px' }}>
                                {t.codigo}
                              </code>
                            </td>
                            <td className="titulo-cell" title={t.titulo} style={{ fontWeight: '600' }}>
                              {t.titulo.length > 45 ? t.titulo.substring(0, 45) + '...' : t.titulo}
                            </td>
                            <td>
                              <span style={{ fontSize: '12px', color: '#4b5563' }}>{t.tipoIncidente}</span>
                            </td>
                            <td>
                              <span className="prioridad-badge" style={{ backgroundColor: t.prioridadColor }}>
                                {t.prioridadNombre}
                              </span>
                            </td>
                            <td>
                              <span className={`estado-badge ${getBadgeClase(t.estadoNombre)}`}>
                                {t.estadoNombre}
                              </span>
                            </td>
                            {esAdmin && (
                              <td style={{ fontSize: '12px', color: '#374151' }}>
                                {t.usuarioReportaNombre}
                              </td>
                            )}
                            <td className={t.slaVencido && !t.estadoTerminal ? 'sla-vencido' : ''}>
                              {t.estadoTerminal ? (
                                <span style={{ color: '#10b981', fontSize: '11px', fontWeight: '700' }}>Cumplido</span>
                              ) : t.slaVencido ? (
                                <span style={{ color: '#dc2626', fontWeight: '800', fontSize: '11px' }}>⚠️ Vencido</span>
                              ) : (
                                <span style={{ fontSize: '11px', color: '#4b5563' }}>{t.slaHoras}h máx</span>
                              )}
                            </td>
                            <td>
                              <div className="td-actions" style={{ justifyContent: 'center' }}>
                                <button
                                  className="btn-sm btn-ver"
                                  onClick={() => setTicketDetalle(t)}
                                  title="Ver detalle de ticket"
                                >
                                  👁 Ver
                                </button>
                                {esAdmin && (
                                  <>
                                    <button
                                      className="btn-sm btn-editar"
                                      onClick={() => { setTicketEditando(t); setMostrarFormulario(true); }}
                                      title="Editar / Asignar ticket"
                                    >
                                      ✏️
                                    </button>
                                    <button
                                      className="btn-sm btn-eliminar"
                                      onClick={() => handleEliminar(t.id, t.codigo)}
                                      title="Eliminar ticket"
                                    >
                                      🗑
                                    </button>
                                  </>
                                )}
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                {/* Paginación */}
                {totalPaginas > 1 && (
                  <div className="paginacion">
                    <button
                      onClick={() => setPagina(p => Math.max(0, p - 1))}
                      disabled={pagina === 0}
                      className="btn-pag"
                    >
                      ← Anterior
                    </button>
                    <span style={{ fontSize: '12px', color: '#666' }}>Página {pagina + 1} de {totalPaginas}</span>
                    <button
                      onClick={() => setPagina(p => Math.min(totalPaginas - 1, p + 1))}
                      disabled={pagina >= totalPaginas - 1}
                      className="btn-pag"
                    >
                      Siguiente →
                    </button>
                  </div>
                )}
              </>
            )}
          </>
        )}
      </div>
    </AdminLayout>
  );
}
