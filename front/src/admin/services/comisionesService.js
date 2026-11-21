/**
 * src/admin/services/comisionesService.js
 *
 * Capa de servicio para el módulo de Comisiones.
 * Conectada a la API REST de Spring Boot (:8080) con autenticación JWT y control RBAC.
 */
import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de comisiones con filtros dinámicos.
 * @param {Object} params - search, tipoOperacion, estado, moneda, agenteId, fechaCalculoDesde, fechaCalculoHasta, fechaPagoDesde, fechaPagoHasta, page, size, sortBy, sortDir
 * @returns {Promise<Object>} Page<ComisionResponseDTO>
 */
export const getComisiones = async (params = {}) => {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "" && value !== "Todos" && value !== "Todas") {
      if (key === "page") {
        // Frontend es 1-indexed, Spring Boot Pageable es 0-indexed
        query.append("page", Math.max(0, Number(value) - 1));
      } else {
        query.append(key, value);
      }
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return await apiRequest(`/api/comisiones${queryString}`);
};

/**
 * Obtiene el detalle de una comisión por su ID.
 * @param {number|string} id
 * @returns {Promise<Object>} ComisionResponseDTO
 */
export const getComisionById = async (id) => {
  return await apiRequest(`/api/comisiones/${id}`);
};

/**
 * Obtiene el resumen financiero de comisiones segregado por moneda (USD y PEN).
 * @returns {Promise<Object>} ComisionResumenDTO: { usd: ComisionMonedaResumenDTO, pen: ComisionMonedaResumenDTO }
 */
export const getResumenComisiones = async () => {
  return await apiRequest("/api/comisiones/resumen");
};

/**
 * Registra manualmente una comisión (exclusivo ADMIN).
 * @param {Object} data - { tipoOperacion: 'Venta'|'Alquiler', operacionId?: number, alquilerId?: number }
 * @returns {Promise<Object>} ComisionResponseDTO (HTTP 201 Created)
 */
export const createComision = async (data) => {
  const payload = {
    tipoOperacion: data.tipoOperacion,
  };
  if (data.operacionId) {
    payload.operacionId = Number(data.operacionId);
  }
  if (data.alquilerId) {
    payload.alquilerId = Number(data.alquilerId);
  }

  return await apiRequest("/api/comisiones", {
    method: "POST",
    body: payload,
  });
};

/**
 * Registra el pago de una comisión pendiente (exclusivo ADMIN).
 * @param {number|string} id
 * @param {Object} [data] - { fechaPago?: string (YYYY-MM-DD) }
 * @returns {Promise<Object>} ComisionResponseDTO
 */
export const pagarComision = async (id, data = {}) => {
  const payload = {};
  if (data?.fechaPago) {
    payload.fechaPago = data.fechaPago;
  }

  return await apiRequest(`/api/comisiones/${id}/pagar`, {
    method: "PATCH",
    body: payload,
  });
};

/**
 * Cancela una comisión pendiente (exclusivo ADMIN).
 * @param {number|string} id
 * @returns {Promise<Object>} ComisionResponseDTO
 */
export const cancelarComision = async (id) => {
  return await apiRequest(`/api/comisiones/${id}/cancelar`, {
    method: "PATCH",
    body: {},
  });
};

/**
 * Elimina una comisión en estado 'Pendiente' o 'Cancelada' (exclusivo ADMIN).
 * @param {number|string} id
 * @returns {Promise<void>}
 */
export const deleteComision = async (id) => {
  return await apiRequest(`/api/comisiones/${id}`, {
    method: "DELETE",
  });
};

export default {
  getComisiones,
  getComisionById,
  getResumenComisiones,
  createComision,
  pagarComision,
  cancelarComision,
  deleteComision,
};
