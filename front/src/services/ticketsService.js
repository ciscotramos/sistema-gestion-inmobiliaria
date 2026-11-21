import { apiRequest } from './apiClient';

/**
 * Servicio de tickets ITIL.
 * Consume los endpoints de /api/tickets usando apiClient con JWT.
 */

/** Listar tickets con paginación */
export async function listarTickets({ page = 0, size = 10, sortBy = 'creadoEn', sortDir = 'desc' } = {}) {
  return apiRequest(`/api/tickets?page=${page}&size=${size}&sortBy=${sortBy}&sortDir=${sortDir}`);
}

/** Obtener un ticket por ID */
export async function obtenerTicket(id) {
  return apiRequest(`/api/tickets/${id}`);
}

/** Crear un nuevo ticket */
export async function crearTicket(data) {
  return apiRequest('/api/tickets', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

/** Actualizar ticket (solo ADMIN) */
export async function actualizarTicket(id, data) {
  return apiRequest(`/api/tickets/${id}`, {
    method: 'PUT',
    body: JSON.stringify(data),
  });
}

/** Eliminar ticket (solo ADMIN) */
export async function eliminarTicket(id) {
  return apiRequest(`/api/tickets/${id}`, { method: 'DELETE' });
}

/** Catálogo de prioridades */
export async function listarPrioridades() {
  return apiRequest('/api/tickets/catalogos/prioridades');
}

/** Catálogo de estados */
export async function listarEstados() {
  return apiRequest('/api/tickets/catalogos/estados');
}
