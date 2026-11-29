import { http } from '../../../shared/api/http.js';

export const buscarDashboard = (signal) =>
  http.get('/api/dashboard', { signal }).then((r) => r.data);

export const detalharAlerta = (obraId, tipo, signal) =>
  http.get(`/api/dashboard/obras/${obraId}/alertas/${tipo}`, { signal }).then((r) => r.data);
