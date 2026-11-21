/**
 * src/admin/services/contactosService.js
 *
 * Capa de servicio para la gestión de Contactos y Seguimientos.
 * Conectada a la API REST de Spring Boot (:8080) con autenticación JWT y RBAC.
 */

import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de contactos con filtros dinámicos.
 * @param {Object} params - Parámetros de consulta (search, tipo, estado, agenteId, page, size, sortBy, sortDir)
 * @returns {Promise<Object>} Page<ContactoResponseDTO>
 */
export const getContactos = async (params = {}) => {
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
  return await apiRequest(`/api/contactos${queryString}`);
};

/**
 * Obtiene el detalle completo de un contacto por su ID, incluyendo sus notas de seguimiento.
 * Garantía de consistencia Read-Your-Own-Writes vía Master.
 * @param {number|string} id
 * @returns {Promise<Object>} ContactoResponseDTO
 */
export const getContactoById = async (id) => {
  return await apiRequest(`/api/contactos/${id}`);
};

/**
 * Actualiza el estado de un contacto.
 * @param {number|string} id
 * @param {string} estado - Uno de: 'Pendiente', 'En atención', 'Atendido', 'Convertido', 'No concretado'
 * @returns {Promise<Object>} ContactoResponseDTO actualizado
 */
export const updateEstadoContacto = async (id, estado) => {
  return await apiRequest(`/api/contactos/${id}/estado`, {
    method: "PATCH",
    body: { estado },
  });
};

/**
 * Asigna o reasigna un contacto a un asesor inmobiliario.
 * Requiere rol ADMIN.
 * @param {number|string} id - ID del contacto
 * @param {number|string} agenteId - ID del nuevo asesor
 * @returns {Promise<Object>} ContactoResponseDTO actualizado
 */
export const asignarAgenteContacto = async (id, agenteId) => {
  return await apiRequest(`/api/contactos/${id}/asignar`, {
    method: "PUT",
    body: { agenteId: Number(agenteId) },
  });
};

/**
 * Agrega una nueva nota de seguimiento a un contacto.
 * El agente responsable es tomado automáticamente del token JWT en el backend.
 * @param {number|string} id - ID del contacto
 * @param {string} nota - Texto de la nota de seguimiento
 * @returns {Promise<Object>} SeguimientoResponseDTO (HTTP 201 Created)
 */
export const addSeguimientoContacto = async (id, nota) => {
  return await apiRequest(`/api/contactos/${id}/seguimientos`, {
    method: "POST",
    body: { nota },
  });
};

/**
 * Obtiene la lista cronológica de notas de seguimiento de un contacto.
 * @param {number|string} id - ID del contacto
 * @returns {Promise<Array<Object>>} Lista de SeguimientoResponseDTO
 */
export const getSeguimientosContacto = async (id) => {
  return await apiRequest(`/api/contactos/${id}/seguimientos`);
};

/**
 * Registra un contacto público desde el portal web (sin autenticación).
 * Resuelve o crea automáticamente el Cliente y asocia la Propiedad/Agente si aplica.
 * @param {Object} data - { nombre, apellido, email, telefono, mensaje, propiedadId }
 * @returns {Promise<Object>} ContactoResponseDTO (HTTP 201 Created)
 */
export const createContactoPublico = async (data) => {
  return await apiRequest("/api/public/contactos", {
    method: "POST",
    body: data,
  });
};
