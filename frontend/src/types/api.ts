export type Role = 'USER' | 'ADMIN';

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
  errors?: Record<string, string>;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface UserDto {
  id: string;
  name: string;
  email: string;
  role: Role;
  createdAt: string;
  updatedAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserDto;
}

export interface ForgotPasswordResponse {
  message: string;
  resetToken?: string;
}

export interface UrlResponse {
  id: string;
  originalUrl: string;
  shortCode: string;
  shortUrl: string;
  customAlias?: string | null;
  title?: string | null;
  description?: string | null;
  createdAt: string;
  expiresAt?: string | null;
  active: boolean;
  expired: boolean;
  clickCount: number;
  userId?: string | null;
  ownerEmail?: string | null;
}

export interface CreateUrlPayload {
  originalUrl: string;
  customAlias?: string;
  title?: string;
  description?: string;
  expiresAt?: string;
}

export interface UpdateUrlPayload {
  originalUrl?: string;
  title?: string;
  description?: string;
  expiresAt?: string;
  clearExpiration?: boolean;
  active?: boolean;
}

export interface DimensionMetric {
  label: string;
  count: number;
}

export interface TimelinePoint {
  date: string;
  clicks: number;
  uniqueVisitors: number;
}

export interface DashboardOverview {
  totalLinks: number;
  totalClicks: number;
  activeLinks: number;
  expiredLinks: number;
  uniqueVisitors: number;
  topPerformingLinks: UrlResponse[];
  recentLinks: UrlResponse[];
  clickActivity: TimelinePoint[];
  deviceDistribution: DimensionMetric[];
  browserDistribution: DimensionMetric[];
  referrerDistribution: DimensionMetric[];
}

export interface UrlAnalytics {
  url: UrlResponse;
  totalClicks: number;
  uniqueVisitors: number;
  deviceDistribution: DimensionMetric[];
  browserDistribution: DimensionMetric[];
  osDistribution: DimensionMetric[];
  referrerDistribution: DimensionMetric[];
  countryDistribution: DimensionMetric[];
}

export interface AdminOverview {
  totalUsers: number;
  totalLinks: number;
  activeLinks: number;
  disabledLinks: number;
  expiredLinks: number;
  totalClicks: number;
  clicksLast24Hours: number;
  topLinks: UrlResponse[];
}
