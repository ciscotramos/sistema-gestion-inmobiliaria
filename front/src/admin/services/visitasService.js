/**
 * src/admin/services/visitasService.js
 *
 * Capa de servicio para la gestión de Solicitudes de Visita a propiedades.
 * Conectada a la API REST de Spring Boot (:8080) con autenticación JWT y RBAC.
 */

import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene el listado paginado de solicitudes de visita con filtros opcionales.
 * @param {Object} params - Parámetros de consulta (search, estado, propiedadId, agenteId, fechaDesde, fechaHasta, page, size, sortBy, sortDir)
 * @returns {Promise<Object>} Page<SolicitudVisitaResponseDTO> devuelto por Spring Boot
 */
export const getVisitas = async (params = {}) => {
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
  return await apiRequest(`/api/visitas${queryString}`);
};

/**
 * Obtiene el detalle completo de una solicitud de visita por su ID.
 * Garantía de consistencia Read-Your-Own-Writes directamente desde Master.
 * @param {number|string} id
 * @returns {Promise<Object>} SolicitudVisitaResponseDTO
 */
export const getVisitaById = async (id) => {
  return await apiRequest(`/api/visitas/${id}`);
};

/**
 * Actualiza el estado de una solicitud de visita.
 * Estados permitidos según check constraint: 'Pendiente', 'Confirmada', 'Realizada', 'Cancelada', 'No asistió'.
 * @param {number|string} id
 * @param {string} estado
 * @returns {Promise<Object>} SolicitudVisitaResponseDTO actualizado
 */
export const updateEstadoVisita = async (id, estado) => {
  return await apiRequest(`/api/visitas/${id}/estado`, {
    method: "PATCH",
    body: { estado },
  });
};

/**
 * Registra una solicitud de visita pública desde el portal web (sin autenticación).
 * Resuelve o crea automáticamente el Cliente y hereda el Asesor de la propiedad.
 * @param {Object} data - { nombre, apellido, email, telefono, propiedadId, fechaPreferida, franjaHoraria, mensajeAdicional }
 * @returns {Promise<Object>} SolicitudVisitaResponseDTO (HTTP 201 Created)
 */
export const createVisitaPublica = async (data) => {
  return await apiRequest("/api/public/visitas", {
    method: "POST",
    body: data,
  });
};
