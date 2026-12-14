import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Copy,
  Edit3,
  ExternalLink,
  Eye,
  Plus,
  Power,
  QrCode,
  Search,
  Trash2,
} from 'lucide-react';
import { urlApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useToast } from '../context/ToastContext';
import { EmptyState, ErrorState, LoadingState, StatusBadge } from '../components/ui/States';
import { LinkFormModal, type UrlFormValues } from '../components/links/LinkFormModal';
import { QrCodeModal } from '../components/qr/QrCodeModal';
import type { UrlResponse } from '../types/api';
import { copyToClipboard, formatDateTime, formatNumber } from '../utils/format';

export function MyLinksPage() {
  const { notify } = useToast();
  const queryClient = useQueryClient();

  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingUrl, setEditingUrl] = useState<UrlResponse | null>(null);
  const [qrUrl, setQrUrl] = useState<UrlResponse | null>(null);

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['user-urls', { search, status, page }],
    queryFn: () => urlApi.list({ search: search || undefined, status, page, size: 10 }),
  });

  const invalidateAll = () => {
    queryClient.invalidateQueries({ queryKey: ['user-urls'] });
    queryClient.invalidateQueries({ queryKey: ['analytics-overview'] });
  };

  const toggleMutation = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => urlApi.updateStatus(id, active),
    onSuccess: (updated) => {
      notify(updated.active ? 'Link activated' : 'Link deactivated', 'success');
      invalidateAll();
    },
    onError: (err) => notify(extractApiError(err), 'error'),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => urlApi.remove(id),
    onSuccess: () => {
      notify('Link deleted', 'success');
      invalidateAll();
    },
    onError: (err) => notify(extractApiError(err), 'error'),
  });

  const handleFormSubmit = async (values: UrlFormValues) => {
    const expiresAtIso = values.expiresAt ? new Date(values.expiresAt).toISOString() : undefined;
    try {
      if (editingUrl) {
        await urlApi.update(editingUrl.id, {
          originalUrl: values.originalUrl,
          title: values.title,
          description: values.description,
          expiresAt: expiresAtIso,
          clearExpiration: Boolean(editingUrl.expiresAt && !values.expiresAt),
        });
        notify('Link updated', 'success');
      } else {
        await urlApi.create({
          originalUrl: values.originalUrl,
          customAlias: values.customAlias || undefined,
          title: values.title || undefined,
          description: values.description || undefined,
          expiresAt: expiresAtIso,
        });
        notify('Short URL created', 'success');
      }
      setModalOpen(false);
      setEditingUrl(null);
      invalidateAll();
    } catch (err) {
      notify(extractApiError(err, 'Failed to save link'), 'error');
    }
  };

  const handleCopy = async (shortUrl: string) => {
    const ok = await copyToClipboard(shortUrl);
    notify(ok ? 'Short URL copied' : 'Unable to copy URL', ok ? 'success' : 'error');
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-zinc-900 dark:text-white">My Links</h1>
          <p className="text-sm text-zinc-500 dark:text-zinc-400">
            Create, search, filter, and manage all your shortened URLs
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setEditingUrl(null);
            setModalOpen(true);
          }}
          className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-500"
        >
          <Plus className="h-4 w-4" />
          New Short Link
        </button>
      </div>

      {/* Filters */}
      <div className="flex flex-col gap-3 rounded-2xl border border-zinc-200 bg-white p-4 dark:border-zinc-800 dark:bg-zinc-900/60 sm:flex-row sm:items-center">
        <div className="relative flex-1">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-zinc-400" />
          <input
            type="text"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value);
              setPage(0);
            }}
            placeholder="Search by alias, title, or destination URL..."
            className="w-full rounded-xl border border-zinc-200 bg-zinc-50 py-2 pl-10 pr-4 text-sm text-zinc-900 outline-none focus:border-brand-500 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
          />
        </div>

        <select
          aria-label="Filter by status"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
            setPage(0);
          }}
          className="rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2 text-sm text-zinc-900 outline-none focus:border-brand-500 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
        >
          <option value="ALL">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
          <option value="EXPIRED">Expired</option>
        </select>
      </div>

      {/* Table */}
      {isLoading ? (
        <LoadingState label="Loading your links..." />
      ) : isError ? (
        <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          title="No links found"
          description={search || status !== 'ALL' ? 'Try adjusting your search or filter.' : 'Create your first short link to get started.'}
          action={
            <button
              type="button"
              onClick={() => {
                setEditingUrl(null);
                setModalOpen(true);
              }}
              className="rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-500"
            >
              Create Short Link
            </button>
          }
        />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900/60">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-zinc-200 bg-zinc-50 text-xs font-semibold uppercase tracking-wider text-zinc-500 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-400">
                <tr>
                  <th className="px-5 py-3.5">Short Link</th>
                  <th className="px-5 py-3.5">Destination</th>
                  <th className="px-5 py-3.5">Status</th>
                  <th className="px-5 py-3.5">Clicks</th>
                  <th className="px-5 py-3.5">Created</th>
                  <th className="px-5 py-3.5 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-200 dark:divide-zinc-800">
                {data.content.map((item) => (
                  <tr key={item.id} className="transition hover:bg-zinc-50/70 dark:hover:bg-zinc-900/80">
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-2">
                        <Link
                          to={`/links/${item.id}`}
                          className="font-mono font-semibold text-brand-600 hover:underline dark:text-brand-400"
                        >
                          /{item.shortCode}
                        </Link>
                        <button
                          type="button"
                          onClick={() => handleCopy(item.shortUrl)}
                          title="Copy short URL"
                          className="rounded p-1 text-zinc-400 hover:bg-zinc-100 hover:text-zinc-700 dark:hover:bg-zinc-800 dark:hover:text-zinc-200"
                        >
                          <Copy className="h-3.5 w-3.5" />
                        </button>
                      </div>
                      {item.title && (
                        <p className="mt-0.5 text-xs text-zinc-500 dark:text-zinc-400">{item.title}</p>
                      )}
                      <a
                        href={item.shortUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="mt-0.5 block max-w-[240px] truncate font-mono text-[11px] text-zinc-400 hover:text-brand-600 dark:hover:text-brand-400"
                      >
                        {item.shortUrl}
                      </a>
                    </td>
                    <td className="max-w-xs px-5 py-4">
                      <a
                        href={item.originalUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex max-w-xs items-center gap-1 truncate text-xs text-zinc-600 hover:text-zinc-900 dark:text-zinc-300 dark:hover:text-white"
                      >
                        <span className="truncate">{item.originalUrl}</span>
                        <ExternalLink className="h-3 w-3 shrink-0" />
                      </a>
                    </td>
                    <td className="px-5 py-4">
                      <StatusBadge active={item.active} expired={item.expired} />
                    </td>
                    <td className="px-5 py-4 font-mono text-xs font-semibold text-zinc-900 dark:text-zinc-100">
                      {formatNumber(item.clickCount)}
                    </td>
                    <td className="px-5 py-4 text-xs text-zinc-500 dark:text-zinc-400">
                      {formatDateTime(item.createdAt)}
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex items-center justify-end gap-1">
                        <Link
                          to={`/links/${item.id}`}
                          title="View analytics"
                          className="rounded-lg p-1.5 text-zinc-500 hover:bg-zinc-100 hover:text-zinc-900 dark:hover:bg-zinc-800 dark:hover:text-white"
                        >
                          <Eye className="h-4 w-4" />
                        </Link>
                        <button
                          type="button"
                          onClick={() => setQrUrl(item)}
                          title="QR Code"
                          className="rounded-lg p-1.5 text-zinc-500 hover:bg-zinc-100 hover:text-zinc-900 dark:hover:bg-zinc-800 dark:hover:text-white"
                        >
                          <QrCode className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setEditingUrl(item);
                            setModalOpen(true);
                          }}
                          title="Edit"
                          className="rounded-lg p-1.5 text-zinc-500 hover:bg-zinc-100 hover:text-zinc-900 dark:hover:bg-zinc-800 dark:hover:text-white"
                        >
                          <Edit3 className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => toggleMutation.mutate({ id: item.id, active: !item.active })}
                          title={item.active ? 'Deactivate' : 'Activate'}
                          className={`rounded-lg p-1.5 ${
                            item.active
                              ? 'text-emerald-600 hover:bg-emerald-50 dark:hover:bg-emerald-950/40'
                              : 'text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-800'
                          }`}
                        >
                          <Power className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            if (window.confirm(`Delete /${item.shortCode}?`)) {
                              deleteMutation.mutate(item.id);
                            }
                          }}
                          title="Delete"
                          className="rounded-lg p-1.5 text-zinc-500 hover:bg-rose-50 hover:text-rose-600 dark:hover:bg-rose-950/40 dark:hover:text-rose-400"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {data.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-zinc-200 px-5 py-3 text-xs text-zinc-500 dark:border-zinc-800">
              <span>
                Page {data.page + 1} of {data.totalPages} ({formatNumber(data.totalElements)} links)
              </span>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={data.first}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={data.last}
                  onClick={() => setPage((p) => p + 1)}
                  className="rounded-lg border border-zinc-200 px-3 py-1 font-medium disabled:opacity-40 dark:border-zinc-700"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      <LinkFormModal
        open={modalOpen}
        editingUrl={editingUrl}
        onClose={() => {
          setModalOpen(false);
          setEditingUrl(null);
        }}
        onSubmitForm={handleFormSubmit}
      />

      <QrCodeModal url={qrUrl} onClose={() => setQrUrl(null)} />
    </div>
  );
}
