import { apiClient } from './client';
import type {
  AdminOverview,
  ApiResponse,
  AuthResponse,
  CreateUrlPayload,
  DashboardOverview,
  ForgotPasswordResponse,
  PageResponse,
  TimelinePoint,
  UpdateUrlPayload,
  UrlAnalytics,
  UrlResponse,
  UserDto,
} from '../types/api';

export const authApi = {
  register: async (payload: { name: string; email: string; password: string }) => {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/api/auth/register', payload);
    return res.data.data;
  },
  login: async (payload: { email: string; password: string }) => {
    const res = await apiClient.post<ApiResponse<AuthResponse>>('/api/auth/login', payload);
    return res.data.data;
  },
  logout: async (refreshToken?: string | null) => {
    await apiClient.post('/api/auth/logout', { refreshToken });
  },
  forgotPassword: async (email: string) => {
    const res = await apiClient.post<ApiResponse<ForgotPasswordResponse>>('/api/auth/forgot-password', { email });
    return res.data.data;
  },
  resetPassword: async (payload: { token: string; newPassword: string }) => {
    const res = await apiClient.post<ApiResponse<void>>('/api/auth/reset-password', payload);
    return res.data;
  },
};

export const userApi = {
  getProfile: async () => {
    const res = await apiClient.get<ApiResponse<UserDto>>('/api/users/me');
    return res.data.data;
  },
  updateProfile: async (name: string) => {
    const res = await apiClient.put<ApiResponse<UserDto>>('/api/users/me', { name });
    return res.data.data;
  },
  changePassword: async (payload: { currentPassword: string; newPassword: string }) => {
    const res = await apiClient.put<ApiResponse<void>>('/api/users/me/password', payload);
    return res.data;
  },
};

export const urlApi = {
  shortenPublic: async (payload: CreateUrlPayload) => {
    const res = await apiClient.post<ApiResponse<UrlResponse>>('/api/public/shorten', payload);
    return res.data.data;
  },
  create: async (payload: CreateUrlPayload) => {
    const res = await apiClient.post<ApiResponse<UrlResponse>>('/api/urls', payload);
    return res.data.data;
  },
  list: async (params: {
    search?: string;
    status?: string;
    page?: number;
    size?: number;
    sortBy?: string;
    sortDir?: 'asc' | 'desc';
  }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<UrlResponse>>>('/api/urls', { params });
    return res.data.data;
  },
  getById: async (id: string) => {
    const res = await apiClient.get<ApiResponse<UrlResponse>>(`/api/urls/${id}`);
    return res.data.data;
  },
  update: async (id: string, payload: UpdateUrlPayload) => {
    const res = await apiClient.put<ApiResponse<UrlResponse>>(`/api/urls/${id}`, payload);
    return res.data.data;
  },
  updateStatus: async (id: string, active: boolean) => {
    const res = await apiClient.patch<ApiResponse<UrlResponse>>(`/api/urls/${id}/status`, { active });
    return res.data.data;
  },
  remove: async (id: string) => {
    await apiClient.delete(`/api/urls/${id}`);
  },
  fetchQrBlob: async (id: string, size = 320, download = false) => {
    const res = await apiClient.get<Blob>(`/api/urls/${id}/qr`, {
      params: { size, download },
      responseType: 'blob',
    });
    return res.data;
  },
};

export const analyticsApi = {
  getOverview: async (days = 14) => {
    const res = await apiClient.get<ApiResponse<DashboardOverview>>('/api/analytics/overview', {
      params: { days },
    });
    return res.data.data;
  },
  getUrlAnalytics: async (id: string) => {
    const res = await apiClient.get<ApiResponse<UrlAnalytics>>(`/api/analytics/urls/${id}`);
    return res.data.data;
  },
  getUrlTimeline: async (id: string, days = 30) => {
    const res = await apiClient.get<ApiResponse<TimelinePoint[]>>(`/api/analytics/urls/${id}/timeline`, {
      params: { days },
    });
    return res.data.data;
  },
  getTopLinks: async (limit = 5) => {
    const res = await apiClient.get<ApiResponse<UrlResponse[]>>('/api/analytics/top-links', {
      params: { limit },
    });
    return res.data.data;
  },
};

export const adminApi = {
  getOverview: async () => {
    const res = await apiClient.get<ApiResponse<AdminOverview>>('/api/admin/overview');
    return res.data.data;
  },
  listUsers: async (params: { search?: string; page?: number; size?: number }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<UserDto>>>('/api/admin/users', { params });
    return res.data.data;
  },
  listUrls: async (params: { search?: string; status?: string; page?: number; size?: number }) => {
    const res = await apiClient.get<ApiResponse<PageResponse<UrlResponse>>>('/api/admin/urls', { params });
    return res.data.data;
  },
  disableUrl: async (id: string) => {
    const res = await apiClient.patch<ApiResponse<UrlResponse>>(`/api/admin/urls/${id}/disable`);
    return res.data.data;
  },
  enableUrl: async (id: string) => {
    const res = await apiClient.patch<ApiResponse<UrlResponse>>(`/api/admin/urls/${id}/enable`);
    return res.data.data;
  },
  deleteUrl: async (id: string) => {
    await apiClient.delete(`/api/admin/urls/${id}`);
  },
};
