/**
 * src/admin/services/operacionesService.js
 *
 * Capa de servicio para el módulo de Operaciones (Ventas).
 * Conectada a la API REST de Spring Boot (:8080) con autenticación JWT y control RBAC.
 */
import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de operaciones de venta con filtros dinámicos.
 * @param {Object} params - search, estado, clienteId, propiedadId, agenteId, fechaDesde, fechaHasta, page, size, sortBy, sortDir
 * @returns {Promise<Object>} Page<OperacionResponseDTO> devuelto por Spring Boot
 */
export const getOperaciones = async (params = {}) => {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "" && value !== "Todos") {
      if (key === "page") {
        // Frontend es 1-indexed, Spring Boot es 0-indexed
        query.append("page", Math.max(0, Number(value) - 1));
      } else {
        query.append(key, value);
      }
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return await apiRequest(`/api/operaciones${queryString}`);
};

/**
 * Obtiene el detalle de una operación por su ID.
 * @param {number|string} id
 * @returns {Promise<Object>} OperacionResponseDTO
 */
export const getOperacionById = async (id) => {
  return await apiRequest(`/api/operaciones/${id}`);
};

/**
 * Registra una nueva operación de venta.
 * @param {Object} data - OperacionCreateDTO: { clienteId, propiedadId, agenteId, tipo, monto, moneda, fecha, estado, observaciones }
 * @returns {Promise<Object>} OperacionResponseDTO (HTTP 201 Created)
 */
export const createOperacion = async (data) => {
  return await apiRequest("/api/operaciones", {
    method: "POST",
    body: data,
  });
};

/**
 * Actualiza los datos generales de una operación existente.
 * @param {number|string} id
 * @param {Object} data - OperacionUpdateDTO: { clienteId, agenteId, monto, moneda, fecha, observaciones }
 * @returns {Promise<Object>} OperacionResponseDTO (HTTP 200 OK)
 */
export const updateOperacion = async (id, data) => {
  return await apiRequest(`/api/operaciones/${id}`, {
    method: "PUT",
    body: data,
  });
};

/**
 * Actualiza el estado de una operación comercial.
 * Estados permitidos: 'En negociación', 'Reservada', 'Concretada', 'Cancelada'.
 * @param {number|string} id
 * @param {string|Object} estadoOrData - Nombre del estado o payload { estado, observaciones }
 * @param {string} [observaciones]
 * @returns {Promise<Object>} OperacionResponseDTO actualizado
 */
export const updateEstadoOperacion = async (id, estadoOrData, observaciones) => {
  const payload = typeof estadoOrData === "object"
    ? estadoOrData
    : { estado: estadoOrData, observaciones: observaciones || "" };

  return await apiRequest(`/api/operaciones/${id}/estado`, {
    method: "PATCH",
    body: payload,
  });
};

/**
 * Elimina una operación comercial (solo ADMIN, si no tiene comisiones asociadas).
 * @param {number|string} id
 * @returns {Promise<void>}
 */
export const deleteOperacion = async (id) => {
  return await apiRequest(`/api/operaciones/${id}`, {
    method: "DELETE",
  });
};

export default {
  getOperaciones,
  getOperacionById,
  createOperacion,
  updateOperacion,
  updateEstadoOperacion,
  deleteOperacion,
};
