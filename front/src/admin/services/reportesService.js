/**
 * reportesService.js
 * Reportes gerenciales (solo ADMIN): resumen con datos reales y exportación CSV.
 */

import { apiRequest } from "../../services/apiClient";

const API_BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

const construirQuery = (filtros = {}) => {
  const p = new URLSearchParams();
  if (filtros.desde) p.set("desde", filtros.desde);
  if (filtros.hasta) p.set("hasta", filtros.hasta);
  if (filtros.tipoOperacion) p.set("tipoOperacion", filtros.tipoOperacion);
  return p;
};

export const getResumenReportes = async (filtros) => {
  const q = construirQuery(filtros).toString();
  return await apiRequest(`/api/reportes/resumen${q ? `?${q}` : ""}`);
};

/** Descarga el CSV del reporte (sección o "completo") como archivo. */
export const exportarReporte = async (seccion, filtros) => {
  const p = construirQuery(filtros);
  p.set("seccion", seccion);
  const token = localStorage.getItem("token");
  const response = await fetch(`${API_BASE_URL}/api/reportes/exportar?${p.toString()}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!response.ok) {
    const data = await response.json().catch(() => null);
    throw new Error(data?.message || `Error ${response.status} al exportar el reporte`);
  }
  const blob = await response.blob();
  const disposicion = response.headers.get("Content-Disposition") || "";
  const nombre = /filename="?([^";]+)"?/.exec(disposicion)?.[1] || `reporte_${seccion}.csv`;
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = nombre;
  document.body.appendChild(enlace);
  enlace.click();
  enlace.remove();
  URL.revokeObjectURL(url);
};
