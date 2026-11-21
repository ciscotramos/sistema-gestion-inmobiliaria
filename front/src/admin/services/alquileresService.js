/**
 * src/admin/services/alquileresService.js
 *
 * Capa de servicio para el módulo de Alquileres.
 * Conectada a la API REST de Spring Boot (:8080) con autenticación JWT y RBAC.
 */
import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de contratos de alquiler con filtros dinámicos.
 * @param {Object} params - search, estado, clienteId, propiedadId, fechaDesde, fechaHasta, page, size, sortBy, sortDir
 * @returns {Promise<Object>} Page<AlquilerResponseDTO> devuelto por Spring Boot
 */
export const getAlquileres = async (params = {}) => {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "" && value !== "Todos") {
      if (key === "page") {
        // En frontend las páginas son 1-indexed, en Spring Boot son 0-indexed
        query.append("page", Math.max(0, Number(value) - 1));
      } else {
        query.append(key, value);
      }
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return await apiRequest(`/api/alquileres${queryString}`);
};

/**
 * Obtiene el detalle de un contrato de alquiler por su ID.
 * @param {number|string} id
 * @returns {Promise<Object>} AlquilerResponseDTO
 */
export const getAlquilerById = async (id) => {
  return await apiRequest(`/api/alquileres/${id}`);
};

/**
 * Registra un nuevo contrato de alquiler.
 * @param {Object} data - AlquilerCreateDTO: { clienteId, propiedadId, fechaInicio, fechaFin, montoMensual, moneda, estado, condiciones }
 * @returns {Promise<Object>} AlquilerResponseDTO (HTTP 201 Created)
 */
export const createAlquiler = async (data) => {
  return await apiRequest("/api/alquileres", {
    method: "POST",
    body: data,
  });
};

/**
 * Actualiza términos generales de un contrato de alquiler.
 * @param {number|string} id
 * @param {Object} data - AlquilerUpdateDTO: { clienteId, fechaInicio, fechaFin, montoMensual, moneda, condiciones }
 * @returns {Promise<Object>} AlquilerResponseDTO (HTTP 200 OK)
 */
export const updateAlquiler = async (id, data) => {
  return await apiRequest(`/api/alquileres/${id}`, {
    method: "PUT",
    body: data,
  });
};

/**
 * Actualiza el estado de un contrato de alquiler.
 * Estados permitidos: 'Activo', 'Finalizado', 'Pendiente'.
 * @param {number|string} id
 * @param {string|Object} estadoOrData - Nombre del estado ('Activo', 'Finalizado', 'Pendiente') o { estado, condiciones }
 * @param {string} [condiciones]
 * @returns {Promise<Object>} AlquilerResponseDTO actualizado
 */
export const updateEstadoAlquiler = async (id, estadoOrData, condiciones) => {
  const payload = typeof estadoOrData === "object"
    ? estadoOrData
    : { estado: estadoOrData, condiciones: condiciones || "" };

  return await apiRequest(`/api/alquileres/${id}/estado`, {
    method: "PATCH",
    body: payload,
  });
};

/**
 * Elimina un contrato de alquiler (solo ADMIN, protegido contra comisiones).
 * @param {number|string} id
 * @returns {Promise<void>}
 */
export const deleteAlquiler = async (id) => {
  return await apiRequest(`/api/alquileres/${id}`, {
    method: "DELETE",
  });
};

export default {
  getAlquileres,
  getAlquilerById,
  createAlquiler,
  updateAlquiler,
  updateEstadoAlquiler,
  deleteAlquiler,
};
