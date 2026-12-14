import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  ArrowLeft,
  Calendar,
  Copy,
  Download,
  ExternalLink,
  MousePointerClick,
  Users,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { analyticsApi, urlApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useToast } from '../context/ToastContext';
import { ErrorState, LoadingState, StatusBadge } from '../components/ui/States';
import { copyToClipboard, formatFullDateTime, formatNumber } from '../utils/format';

export function LinkDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const { notify } = useToast();
  const [days, setDays] = useState(30);
  const [qrSrc, setQrSrc] = useState<string | null>(null);

  const analyticsQuery = useQuery({
    queryKey: ['url-analytics', id],
    queryFn: () => analyticsApi.getUrlAnalytics(id!),
    enabled: Boolean(id),
  });

  const timelineQuery = useQuery({
    queryKey: ['url-timeline', id, days],
    queryFn: () => analyticsApi.getUrlTimeline(id!, days),
    enabled: Boolean(id),
  });

  useEffect(() => {
    if (!id) return;
    let active = true;
    let objUrl: string | null = null;
    urlApi.fetchQrBlob(id, 300, false).then((blob) => {
      if (!active) return;
      objUrl = URL.createObjectURL(blob);
      setQrSrc(objUrl);
    }).catch(() => {});
    return () => {
      active = false;
      if (objUrl) URL.revokeObjectURL(objUrl);
    };
  }, [id]);

  if (analyticsQuery.isLoading) return <LoadingState label="Loading link analytics..." />;
  if (analyticsQuery.isError) {
    return (
      <ErrorState
        message={extractApiError(analyticsQuery.error)}
        onRetry={() => analyticsQuery.refetch()}
      />
    );
  }

  const data = analyticsQuery.data;
  if (!data) return null;

  const { url } = data;

  const handleDownloadQr = async () => {
    try {
      const blob = await urlApi.fetchQrBlob(url.id, 512, true);
      const downloadUrl = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = downloadUrl;
      a.download = `linkly-${url.shortCode}.png`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(downloadUrl);
      notify('QR code downloaded', 'success');
    } catch {
      notify('Failed to download QR code', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <Link
          to="/links"
          className="inline-flex items-center gap-1.5 rounded-xl border border-zinc-200 bg-white px-3 py-1.5 text-xs font-semibold text-zinc-700 hover:bg-zinc-50 dark:border-zinc-800 dark:bg-zinc-900 dark:text-zinc-300"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Links
        </Link>
      </div>

      {/* Header Card */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60 lg:col-span-2">
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="font-mono text-2xl font-bold text-zinc-900 dark:text-white">
              /{url.shortCode}
            </h1>
            <StatusBadge active={url.active} expired={url.expired} />
          </div>

          {url.title && (
            <p className="mt-1 text-base font-medium text-zinc-700 dark:text-zinc-300">{url.title}</p>
          )}
          {url.description && (
            <p className="mt-1 text-sm text-zinc-500 dark:text-zinc-400">{url.description}</p>
          )}

          <div className="mt-5 space-y-2.5 text-sm">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Short URL:</span>
              <a
                href={url.shortUrl}
                target="_blank"
                rel="noreferrer"
                className="font-mono font-semibold text-brand-600 hover:underline dark:text-brand-400"
              >
                {url.shortUrl}
              </a>
              <button
                type="button"
                onClick={async () => {
                  const ok = await copyToClipboard(url.shortUrl);
                  notify(ok ? 'Copied short URL' : 'Copy failed', ok ? 'success' : 'error');
                }}
                className="rounded-lg border border-zinc-200 px-2 py-1 text-xs font-medium text-zinc-600 hover:bg-zinc-50 dark:border-zinc-700 dark:text-zinc-300"
              >
                <Copy className="inline h-3 w-3 mr-1" />
                Copy
              </button>
            </div>

            <div className="flex items-start gap-2">
              <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Original:</span>
              <a
                href={url.originalUrl}
                target="_blank"
                rel="noreferrer"
                className="break-all text-xs text-zinc-600 hover:underline dark:text-zinc-300"
              >
                {url.originalUrl} <ExternalLink className="inline h-3 w-3" />
              </a>
            </div>

            <div className="flex flex-wrap gap-6 pt-2 text-xs text-zinc-500 dark:text-zinc-400">
              <span className="inline-flex items-center gap-1.5">
                <Calendar className="h-3.5 w-3.5" /> Created: {formatFullDateTime(url.createdAt)}
              </span>
              <span className="inline-flex items-center gap-1.5">
                <Calendar className="h-3.5 w-3.5" /> Expires: {formatFullDateTime(url.expiresAt)}
              </span>
            </div>
          </div>

          <div className="mt-6 grid grid-cols-2 gap-4 border-t border-zinc-200 pt-5 dark:border-zinc-800">
            <div className="flex items-center gap-3">
              <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-600 dark:bg-brand-950/60 dark:text-brand-400">
                <MousePointerClick className="h-5 w-5" />
              </span>
              <div>
                <p className="text-xs text-zinc-500">Total Clicks</p>
                <p className="text-xl font-bold text-zinc-900 dark:text-white">
                  {formatNumber(data.totalClicks)}
                </p>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600 dark:bg-emerald-950/60 dark:text-emerald-400">
                <Users className="h-5 w-5" />
              </span>
              <div>
                <p className="text-xs text-zinc-500">Unique Visitors</p>
                <p className="text-xl font-bold text-zinc-900 dark:text-white">
                  {formatNumber(data.uniqueVisitors)}
                </p>
              </div>
            </div>
          </div>
        </div>

        {/* QR Preview Card */}
        <div className="flex flex-col items-center justify-between rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <div className="w-full text-left">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">QR Code</h2>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">Scan or download PNG</p>
          </div>
          <div className="my-4 flex h-44 w-44 items-center justify-center rounded-xl border border-zinc-200 bg-white p-2 dark:border-zinc-800">
            {qrSrc ? (
              <img src={qrSrc} alt={`QR for ${url.shortCode}`} className="h-full w-full object-contain" />
            ) : (
              <span className="text-xs text-zinc-400">Loading QR...</span>
            )}
          </div>
          <button
            type="button"
            onClick={handleDownloadQr}
            className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-500"
          >
            <Download className="h-3.5 w-3.5" />
            Download PNG
          </button>
        </div>
      </div>

      {/* Click Timeline */}
      <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Click Timeline</h2>
          <select
            value={days}
            onChange={(e) => setDays(Number(e.target.value))}
            aria-label="Timeline window"
            className="rounded-lg border border-zinc-200 bg-zinc-50 px-3 py-1.5 text-xs font-medium dark:border-zinc-700 dark:bg-zinc-950"
          >
            <option value={7}>Last 7 days</option>
            <option value={14}>Last 14 days</option>
            <option value={30}>Last 30 days</option>
          </select>
        </div>
        <div className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={timelineQuery.data ?? []}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e4e4e7" opacity={0.4} />
              <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v) => String(v).slice(5)} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Area type="monotone" dataKey="clicks" name="Clicks" stroke="#6366f1" fill="#6366f1" fillOpacity={0.18} />
              <Area type="monotone" dataKey="uniqueVisitors" name="Unique Visitors" stroke="#10b981" fillOpacity={0} />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Distributions */}
      <div className="grid gap-6 md:grid-cols-2">
        {[
          { title: 'Devices', rows: data.deviceDistribution },
          { title: 'Browsers', rows: data.browserDistribution },
          { title: 'Operating Systems', rows: data.osDistribution },
          { title: 'Referrers', rows: data.referrerDistribution },
        ].map((section) => (
          <div
            key={section.title}
            className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60"
          >
            <h3 className="mb-4 text-base font-semibold text-zinc-900 dark:text-white">{section.title}</h3>
            {section.rows.length === 0 ? (
              <p className="py-10 text-center text-xs text-zinc-500">No click data recorded yet</p>
            ) : (
              <div className="h-52">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={section.rows.slice(0, 6)}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e4e4e7" opacity={0.4} />
                    <XAxis dataKey="label" tick={{ fontSize: 11 }} />
                    <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                    <Tooltip />
                    <Bar dataKey="count" name="Clicks" fill="#6366f1" radius={[6, 6, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
