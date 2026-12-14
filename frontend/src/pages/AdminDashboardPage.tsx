import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Activity,
  Ban,
  CheckCircle,
  Link2,
  MousePointerClick,
  Search,
  ShieldAlert,
  Trash2,
  Users,
} from 'lucide-react';
import { adminApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useToast } from '../context/ToastContext';
import { EmptyState, ErrorState, LoadingState, StatusBadge } from '../components/ui/States';
import { formatDateTime, formatNumber } from '../utils/format';

export function AdminDashboardPage() {
  const { notify } = useToast();
  const queryClient = useQueryClient();

  const [tab, setTab] = useState<'urls' | 'users'>('urls');
  const [urlSearch, setUrlSearch] = useState('');
  const [urlStatus, setUrlStatus] = useState('ALL');
  const [urlPage, setUrlPage] = useState(0);

  const [userSearch, setUserSearch] = useState('');
  const [userPage, setUserPage] = useState(0);

  const overviewQuery = useQuery({
    queryKey: ['admin-overview'],
    queryFn: () => adminApi.getOverview(),
  });

  const urlsQuery = useQuery({
    queryKey: ['admin-urls', { urlSearch, urlStatus, urlPage }],
    queryFn: () => adminApi.listUrls({ search: urlSearch || undefined, status: urlStatus, page: urlPage, size: 10 }),
  });

  const usersQuery = useQuery({
    queryKey: ['admin-users', { userSearch, userPage }],
    queryFn: () => adminApi.listUsers({ search: userSearch || undefined, page: userPage, size: 10 }),
  });

  const refreshAdminData = () => {
    queryClient.invalidateQueries({ queryKey: ['admin-overview'] });
    queryClient.invalidateQueries({ queryKey: ['admin-urls'] });
  };

  const disableMutation = useMutation({
    mutationFn: (id: string) => adminApi.disableUrl(id),
    onSuccess: () => {
      notify('Link disabled', 'success');
      refreshAdminData();
    },
    onError: (err) => notify(extractApiError(err), 'error'),
  });

  const enableMutation = useMutation({
    mutationFn: (id: string) => adminApi.enableUrl(id),
    onSuccess: () => {
      notify('Link enabled', 'success');
      refreshAdminData();
    },
    onError: (err) => notify(extractApiError(err), 'error'),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => adminApi.deleteUrl(id),
    onSuccess: () => {
      notify('Link deleted', 'success');
      refreshAdminData();
    },
    onError: (err) => notify(extractApiError(err), 'error'),
  });

  if (overviewQuery.isLoading) return <LoadingState label="Loading admin console..." />;
  if (overviewQuery.isError) {
    return (
      <ErrorState
        message={extractApiError(overviewQuery.error)}
        onRetry={() => overviewQuery.refetch()}
      />
    );
  }

  const overview = overviewQuery.data;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-zinc-900 dark:text-white">Admin Console</h1>
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          Platform usage monitoring, user directory, and link moderation
        </p>
      </div>

      {overview && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[
            { label: 'Registered Users', value: formatNumber(overview.totalUsers), icon: Users },
            { label: 'Total Links', value: formatNumber(overview.totalLinks), icon: Link2 },
            { label: 'Total Clicks', value: formatNumber(overview.totalClicks), icon: MousePointerClick },
            { label: 'Clicks (24h)', value: formatNumber(overview.clicksLast24Hours), icon: Activity },
          ].map((stat) => {
            const Icon = stat.icon;
            return (
              <div
                key={stat.label}
                className="rounded-2xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900/60"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500">
                    {stat.label}
                  </span>
                  <Icon className="h-4 w-4 text-brand-500" />
                </div>
                <p className="mt-3 text-3xl font-bold text-zinc-900 dark:text-white">{stat.value}</p>
              </div>
            );
          })}
        </div>
      )}

      {overview && (
        <div className="flex flex-wrap gap-3 text-xs">
          <span className="rounded-full bg-emerald-100 px-3 py-1 font-medium text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300">
            Active: {formatNumber(overview.activeLinks)}
          </span>
          <span className="rounded-full bg-zinc-200 px-3 py-1 font-medium text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300">
            Disabled: {formatNumber(overview.disabledLinks)}
          </span>
          <span className="rounded-full bg-amber-100 px-3 py-1 font-medium text-amber-800 dark:bg-amber-950/60 dark:text-amber-300">
            Expired: {formatNumber(overview.expiredLinks)}
          </span>
        </div>
      )}

      {/* Tabs */}
      <div className="flex gap-2 border-b border-zinc-200 dark:border-zinc-800">
        <button
          type="button"
          onClick={() => setTab('urls')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'urls'
              ? 'border-brand-600 text-brand-600 dark:text-brand-400'
              : 'border-transparent text-zinc-500 hover:text-zinc-900 dark:hover:text-white'
          }`}
        >
          All Shortened Links
        </button>
        <button
          type="button"
          onClick={() => setTab('users')}
          className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'users'
              ? 'border-brand-600 text-brand-600 dark:text-brand-400'
              : 'border-transparent text-zinc-500 hover:text-zinc-900 dark:hover:text-white'
          }`}
        >
          Registered Users
        </button>
      </div>

      {tab === 'urls' ? (
        <div className="space-y-4">
          <div className="flex flex-col gap-3 sm:flex-row">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-zinc-400" />
              <input
                type="text"
                value={urlSearch}
                onChange={(e) => {
                  setUrlSearch(e.target.value);
                  setUrlPage(0);
                }}
                placeholder="Search by code, URL, or owner email..."
                className="w-full rounded-xl border border-zinc-200 bg-white py-2 pl-10 pr-4 text-sm dark:border-zinc-800 dark:bg-zinc-900"
              />
            </div>
            <select
              value={urlStatus}
              onChange={(e) => {
                setUrlStatus(e.target.value);
                setUrlPage(0);
              }}
              aria-label="Filter platform URLs"
              className="rounded-xl border border-zinc-200 bg-white px-3.5 py-2 text-sm dark:border-zinc-800 dark:bg-zinc-900"
            >
              <option value="ALL">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="INACTIVE">Disabled</option>
              <option value="EXPIRED">Expired</option>
            </select>
          </div>

          {urlsQuery.isLoading ? (
            <LoadingState label="Loading platform URLs..." />
          ) : urlsQuery.isError ? (
            <ErrorState message={extractApiError(urlsQuery.error)} onRetry={() => urlsQuery.refetch()} />
          ) : !urlsQuery.data || urlsQuery.data.content.length === 0 ? (
            <EmptyState title="No URLs found" description="No platform links match the current filter." />
          ) : (
            <div className="overflow-hidden rounded-2xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900/60">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-zinc-200 bg-zinc-50 text-xs font-semibold uppercase tracking-wider text-zinc-500 dark:border-zinc-800 dark:bg-zinc-900">
                    <tr>
                      <th className="px-5 py-3.5">Code</th>
                      <th className="px-5 py-3.5">Owner</th>
                      <th className="px-5 py-3.5">Target URL</th>
                      <th className="px-5 py-3.5">Status</th>
                      <th className="px-5 py-3.5">Clicks</th>
                      <th className="px-5 py-3.5 text-right">Moderation</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
                    {urlsQuery.data.content.map((item) => (
                      <tr key={item.id}>
                        <td className="px-5 py-4 font-mono text-xs font-semibold text-zinc-900 dark:text-white">
                          /{item.shortCode}
                        </td>
                        <td className="px-5 py-4 text-xs text-zinc-600 dark:text-zinc-300">
                          {item.ownerEmail ?? 'Guest'}
                        </td>
                        <td className="max-w-xs truncate px-5 py-4 text-xs text-zinc-500">
                          {item.originalUrl}
                        </td>
                        <td className="px-5 py-4">
                          <StatusBadge active={item.active} expired={item.expired} />
                        </td>
                        <td className="px-5 py-4 font-mono text-xs font-semibold">
                          {formatNumber(item.clickCount)}
                        </td>
                        <td className="px-5 py-4">
                          <div className="flex justify-end gap-2">
                            {item.active ? (
                              <button
                                type="button"
                                onClick={() => disableMutation.mutate(item.id)}
                                className="inline-flex items-center gap-1 rounded-lg border border-amber-200 bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800 hover:bg-amber-100 dark:border-amber-900/60 dark:bg-amber-950/40 dark:text-amber-300"
                              >
                                <Ban className="h-3.5 w-3.5" />
                                Disable
                              </button>
                            ) : (
                              <button
                                type="button"
                                onClick={() => enableMutation.mutate(item.id)}
                                className="inline-flex items-center gap-1 rounded-lg border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-800 hover:bg-emerald-100 dark:border-emerald-900/60 dark:bg-emerald-950/40 dark:text-emerald-300"
                              >
                                <CheckCircle className="h-3.5 w-3.5" />
                                Enable
                              </button>
                            )}
                            <button
                              type="button"
                              onClick={() => {
                                if (window.confirm(`Permanently delete /${item.shortCode}?`)) {
                                  deleteMutation.mutate(item.id);
                                }
                              }}
                              className="inline-flex items-center gap-1 rounded-lg border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-100 dark:border-rose-900/60 dark:bg-rose-950/40 dark:text-rose-300"
                            >
                              <Trash2 className="h-3.5 w-3.5" />
                              Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {urlsQuery.data.totalPages > 1 && (
                <div className="flex items-center justify-between border-t border-zinc-200 px-5 py-3 text-xs text-zinc-500 dark:border-zinc-800">
                  <span>
                    Page {urlsQuery.data.page + 1} of {urlsQuery.data.totalPages} ({formatNumber(urlsQuery.data.totalElements)} links)
                  </span>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      disabled={urlsQuery.data.first}
                      onClick={() => setUrlPage((p) => Math.max(0, p - 1))}
                      className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                    >
                      Previous
                    </button>
                    <button
                      type="button"
                      disabled={urlsQuery.data.last}
                      onClick={() => setUrlPage((p) => p + 1)}
                      className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          <div className="relative max-w-md">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-zinc-400" />
            <input
              type="text"
              value={userSearch}
              onChange={(e) => {
                setUserSearch(e.target.value);
                setUserPage(0);
              }}
              placeholder="Search users by name or email..."
              className="w-full rounded-xl border border-zinc-200 bg-white py-2 pl-10 pr-4 text-sm dark:border-zinc-800 dark:bg-zinc-900"
            />
          </div>

          {usersQuery.isLoading ? (
            <LoadingState label="Loading registered users..." />
          ) : usersQuery.isError ? (
            <ErrorState message={extractApiError(usersQuery.error)} onRetry={() => usersQuery.refetch()} />
          ) : !usersQuery.data || usersQuery.data.content.length === 0 ? (
            <EmptyState title="No users found" description="No users match your search query." />
          ) : (
            <div className="overflow-hidden rounded-2xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900/60">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-sm">
                  <thead className="border-b border-zinc-200 bg-zinc-50 text-xs font-semibold uppercase tracking-wider text-zinc-500 dark:border-zinc-800 dark:bg-zinc-900">
                    <tr>
                      <th className="px-5 py-3.5">Name</th>
                      <th className="px-5 py-3.5">Email</th>
                      <th className="px-5 py-3.5">Role</th>
                      <th className="px-5 py-3.5">Joined</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
                    {usersQuery.data.content.map((u) => (
                      <tr key={u.id}>
                        <td className="px-5 py-4 font-semibold text-zinc-900 dark:text-white">{u.name}</td>
                        <td className="px-5 py-4 text-zinc-600 dark:text-zinc-300">{u.email}</td>
                        <td className="px-5 py-4">
                          <span
                            className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                              u.role === 'ADMIN'
                                ? 'bg-brand-100 text-brand-700 dark:bg-brand-950/60 dark:text-brand-300'
                                : 'bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300'
                            }`}
                          >
                            {u.role === 'ADMIN' && <ShieldAlert className="h-3 w-3" />}
                            {u.role}
                          </span>
                        </td>
                        <td className="px-5 py-4 text-xs text-zinc-500">{formatDateTime(u.createdAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {usersQuery.data.totalPages > 1 && (
                <div className="flex items-center justify-between border-t border-zinc-200 px-5 py-3 text-xs text-zinc-500 dark:border-zinc-800">
                  <span>
                    Page {usersQuery.data.page + 1} of {usersQuery.data.totalPages} ({formatNumber(usersQuery.data.totalElements)} users)
                  </span>
                  <div className="flex gap-2">
                    <button
                      type="button"
                      disabled={usersQuery.data.first}
                      onClick={() => setUserPage((p) => Math.max(0, p - 1))}
                      className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                    >
                      Previous
                    </button>
                    <button
                      type="button"
                      disabled={usersQuery.data.last}
                      onClick={() => setUserPage((p) => p + 1)}
                      className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
