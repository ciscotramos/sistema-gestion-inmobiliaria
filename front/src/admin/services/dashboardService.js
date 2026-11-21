/**
 * src/admin/services/dashboardService.js
 *
 * Capa de servicio para los módulos de Dashboard Gerencial (ADMIN) y
 * Dashboard Personal (AGENTE). Conectada al endpoint /api/dashboard de Spring Boot.
 * Autenticación JWT inyectada por apiClient.
 */
import { apiRequest } from "../../services/apiClient";

/**
 * Obtiene los datos del Dashboard Gerencial (ADMIN).
 * Solo accesible con rol ADMIN. El backend filtra con @PreAuthorize.
 * Las consultas se ejecutan en la réplica MySQL (:3307) vía @Transactional(readOnly=true).
 *
 * @returns {Promise<DashboardAdminDTO>}
 */
export const getDashboardAdmin = async () => {
  return await apiRequest("/api/dashboard/admin");
};

/**
 * Obtiene los datos del Dashboard Personal (AGENTE).
 * Solo accesible con rol AGENTE. El backend extrae el agenteId del JWT.
 *
 * @returns {Promise<DashboardAgenteDTO>}
 */
export const getDashboardAgente = async () => {
  return await apiRequest("/api/dashboard/agente");
};

export default {
  getDashboardAdmin,
  getDashboardAgente,
};
