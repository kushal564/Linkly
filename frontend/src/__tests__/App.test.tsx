import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import axios from 'axios';
import { ThemeProvider } from '../context/ThemeContext';
import { ToastProvider } from '../context/ToastContext';
import { AuthProvider } from '../context/AuthContext';
import { LandingPage } from '../pages/LandingPage';
import { LoginPage } from '../pages/LoginPage';
import { MyLinksPage } from '../pages/MyLinksPage';
import { authApi, urlApi } from '../api/endpoints';
import { apiClient, tokenStorage } from '../api/client';

vi.mock('../api/endpoints', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
    logout: vi.fn(),
    forgotPassword: vi.fn(),
    resetPassword: vi.fn(),
  },
  userApi: {
    getProfile: vi.fn(),
    updateProfile: vi.fn(),
    changePassword: vi.fn(),
  },
  urlApi: {
    shortenPublic: vi.fn(),
    create: vi.fn(),
    list: vi.fn(),
    getById: vi.fn(),
    update: vi.fn(),
    updateStatus: vi.fn(),
    remove: vi.fn(),
    fetchQrBlob: vi.fn(),
  },
  analyticsApi: {
    getOverview: vi.fn(),
    getUrlAnalytics: vi.fn(),
    getUrlTimeline: vi.fn(),
    getTopLinks: vi.fn(),
  },
  adminApi: {
    getOverview: vi.fn(),
    listUsers: vi.fn(),
    listUrls: vi.fn(),
    disableUrl: vi.fn(),
    enableUrl: vi.fn(),
    deleteUrl: vi.fn(),
  },
}));

function renderWithProviders(ui: React.ReactElement) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <ThemeProvider>
        <ToastProvider>
          <AuthProvider>
            <MemoryRouter>{ui}</MemoryRouter>
          </AuthProvider>
        </ToastProvider>
      </ThemeProvider>
    </QueryClientProvider>
  );
}

describe('Linkly Frontend', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('validates and creates a public short URL on the landing page', async () => {
    const user = userEvent.setup();
    vi.mocked(urlApi.shortenPublic).mockResolvedValue({
      id: '1',
      originalUrl: 'https://example.com/product',
      shortCode: 'abc123',
      shortUrl: 'http://localhost:8080/abc123',
      createdAt: new Date().toISOString(),
      active: true,
      expired: false,
      clickCount: 0,
    });

    renderWithProviders(<LandingPage />);

    // Submit empty URL -> validation error
    await user.click(screen.getByRole('button', { name: /shorten url/i }));
    expect(await screen.findByText(/please enter a url/i)).toBeInTheDocument();

    // Submit valid URL -> displays shortened link
    await user.type(screen.getByLabelText(/long url/i), 'https://example.com/product');
    await user.click(screen.getByRole('button', { name: /shorten url/i }));

    expect(await screen.findByText('http://localhost:8080/abc123')).toBeInTheDocument();
    expect(urlApi.shortenPublic).toHaveBeenCalledWith({
      originalUrl: 'https://example.com/product',
      customAlias: undefined,
    });
  });

  it('handles login form validation and API error states', async () => {
    const user = userEvent.setup();
    vi.mocked(authApi.login).mockRejectedValue(new Error('Invalid credentials'));

    renderWithProviders(<LoginPage />);

    await user.type(screen.getByLabelText(/email address/i), 'bad@linkly.io');
    await user.type(screen.getByLabelText(/password/i), 'wrongpass');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(authApi.login).toHaveBeenCalled());
    expect(await screen.findByText(/invalid credentials/i)).toBeInTheDocument();
  });

  it('renders link listing from backend API', async () => {
    vi.mocked(urlApi.list).mockResolvedValue({
      content: [
        {
          id: 'u-1',
          originalUrl: 'https://spring.io',
          shortCode: 'spring',
          shortUrl: 'http://localhost:8080/spring',
          title: 'Spring Framework',
          createdAt: new Date().toISOString(),
          active: true,
          expired: false,
          clickCount: 42,
        },
      ],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });

    renderWithProviders(<MyLinksPage />);

    expect(await screen.findByText('/spring')).toBeInTheDocument();
    expect(screen.getByText('Spring Framework')).toBeInTheDocument();
    expect(screen.getByText('42')).toBeInTheDocument();
  });

  it('displays and copies backend-returned production shortUrl without constructing localhost', async () => {
    const user = userEvent.setup();
    const writeText = vi.fn().mockResolvedValue(undefined);
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: { writeText },
    });

    vi.mocked(urlApi.shortenPublic).mockResolvedValue({
      id: 'prod-1',
      originalUrl: 'https://example.com/render-test',
      shortCode: 'cloud99',
      shortUrl: 'https://example.onrender.com/cloud99',
      createdAt: new Date().toISOString(),
      active: true,
      expired: false,
      clickCount: 0,
    });

    renderWithProviders(<LandingPage />);

    await user.type(screen.getByLabelText(/long url/i), 'https://example.com/render-test');
    await user.click(screen.getByRole('button', { name: /shorten url/i }));

    expect(await screen.findByText('https://example.onrender.com/cloud99')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: /copy link/i }));
    expect(writeText).toHaveBeenCalledWith('https://example.onrender.com/cloud99');
  });

  it('deduplicates concurrent 401 token refresh requests', async () => {
    tokenStorage.setSession({
      accessToken: 'expired-access',
      refreshToken: 'refresh-1',
      tokenType: 'Bearer',
      expiresInSeconds: 900,
      user: {
        id: 'u1',
        name: 'User',
        email: 'user@linkly.io',
        role: 'USER',
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      },
    });

    const postSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: {
        success: true,
        data: {
          accessToken: 'fresh-access',
          refreshToken: 'refresh-2',
          tokenType: 'Bearer',
          expiresInSeconds: 900,
          user: {
            id: 'u1',
            name: 'User',
            email: 'user@linkly.io',
            role: 'USER',
            createdAt: new Date().toISOString(),
            updatedAt: new Date().toISOString(),
          },
        },
      },
    });

    let callCount = 0;
    const origAdapter = apiClient.defaults.adapter;
    apiClient.defaults.adapter = async (config) => {
      callCount += 1;
      if (config.headers?.Authorization === 'Bearer expired-access') {
        throw new axios.AxiosError('Unauthorized', '401', config, undefined, {
          status: 401,
          statusText: 'Unauthorized',
          headers: {},
          config,
          data: {},
        });
      }
      return {
        status: 200,
        statusText: 'OK',
        headers: {},
        config,
        data: { success: true, data: 'ok' },
      };
    };

    try {
      const [r1, r2] = await Promise.all([apiClient.get('/api/urls'), apiClient.get('/api/analytics/overview')]);
      expect(r1.data.data).toBe('ok');
      expect(r2.data.data).toBe('ok');
      expect(postSpy).toHaveBeenCalledTimes(1);
      expect(callCount).toBe(4);
      expect(tokenStorage.getAccessToken()).toBe('fresh-access');
    } finally {
      apiClient.defaults.adapter = origAdapter;
      postSpy.mockRestore();
    }
  });
});
