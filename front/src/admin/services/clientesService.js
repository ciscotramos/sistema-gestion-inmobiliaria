/**
 * src/admin/services/clientesService.js
 * Capa de servicio para el módulo de Clientes.
 * Conectada directamente a la API REST de Spring Boot (:8080) con autenticación JWT.
 */

import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de clientes con filtros opcionales.
 * @param {Object} params - Parámetros de consulta (search, tipo, estado, agenteId, page, size, sortBy, sortDir)
 * @returns {Promise<Object>} Page<ClienteResponseDTO> devuelto por Spring Boot
 */
export const getClientes = async (params = {}) => {
  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "" && value !== "Todos") {
      query.append(key, value);
    }
  });

  const queryString = query.toString() ? `?${query.toString()}` : "";
  return await apiRequest(`/api/clientes${queryString}`);
};

/**
 * Obtiene el detalle de un cliente por su ID.
 * Garantía de consistencia Read-Your-Own-Writes directamente desde Master en el backend.
 * @param {number|string} id
 * @returns {Promise<Object>} ClienteResponseDTO
 */
export const getClienteById = async (id) => {
  return await apiRequest(`/api/clientes/${id}`);
};

/**
 * Registra un nuevo cliente en el sistema.
 * @param {Object} data - Objeto compatible con ClienteCreateDTO
 * @returns {Promise<Object>} ClienteResponseDTO (HTTP 201 Created)
 */
export const createCliente = async (data) => {
  return await apiRequest("/api/clientes", {
    method: "POST",
    body: data,
  });
};

/**
 * Actualiza la información de un cliente existente.
 * @param {number|string} id
 * @param {Object} data - Objeto compatible con ClienteUpdateDTO
 * @returns {Promise<Object>} ClienteResponseDTO (HTTP 200 OK)
 */
export const updateCliente = async (id, data) => {
  return await apiRequest(`/api/clientes/${id}`, {
    method: "PUT",
    body: data,
  });
};

/**
 * Desactiva lógicamente un cliente (cambia estado a 'Inactivo').
 * Requiere rol ADMIN.
 * @param {number|string} id
 * @returns {Promise<void>} HTTP 204 No Content
 */
export const deleteCliente = async (id) => {
  return await apiRequest(`/api/clientes/${id}`, {
    method: "DELETE",
  });
};
