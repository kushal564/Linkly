import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  Activity,
  BarChart3,
  Clock,
  ExternalLink,
  Link2,
  MousePointerClick,
  Plus,
  Users,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { analyticsApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { EmptyState, ErrorState, LoadingState, StatusBadge } from '../components/ui/States';
import { formatDateTime, formatNumber } from '../utils/format';

const CHART_COLORS = ['#6366f1', '#10b981', '#f59e0b', '#ec4899', '#06b6d4', '#8b5cf6'];

export function DashboardPage() {
  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['analytics-overview', 14],
    queryFn: () => analyticsApi.getOverview(14),
  });

  if (isLoading) return <LoadingState label="Loading your analytics dashboard..." />;
  if (isError) return <ErrorState message={extractApiError(error)} onRetry={() => refetch()} />;
  if (!data) return null;

  const cards = [
    { label: 'Total Links', value: formatNumber(data.totalLinks), icon: Link2, color: 'text-brand-600 bg-brand-50 dark:bg-brand-950/60 dark:text-brand-400' },
    { label: 'Total Clicks', value: formatNumber(data.totalClicks), icon: MousePointerClick, color: 'text-emerald-600 bg-emerald-50 dark:bg-emerald-950/60 dark:text-emerald-400' },
    { label: 'Active Links', value: formatNumber(data.activeLinks), icon: Activity, color: 'text-sky-600 bg-sky-50 dark:bg-sky-950/60 dark:text-sky-400' },
    { label: 'Expired Links', value: formatNumber(data.expiredLinks), icon: Clock, color: 'text-amber-600 bg-amber-50 dark:bg-amber-950/60 dark:text-amber-400' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-zinc-900 dark:text-white">Dashboard</h1>
          <p className="text-sm text-zinc-500 dark:text-zinc-400">
            Overview of your link performance and visitor activity ({formatNumber(data.uniqueVisitors)} unique visitors)
          </p>
        </div>
        <Link
          to="/links"
          className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-500"
        >
          <Plus className="h-4 w-4" />
          Manage Links
        </Link>
      </div>

      {/* Summary Cards */}
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {cards.map((card) => {
          const Icon = card.icon;
          return (
            <div
              key={card.label}
              className="rounded-2xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900/60"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wider text-zinc-500 dark:text-zinc-400">
                  {card.label}
                </span>
                <span className={`flex h-9 w-9 items-center justify-center rounded-xl ${card.color}`}>
                  <Icon className="h-4 w-4" />
                </span>
              </div>
              <p className="mt-3 text-3xl font-bold tracking-tight text-zinc-900 dark:text-white">
                {card.value}
              </p>
            </div>
          );
        })}
      </div>

      {/* Click Activity Graph + Device Distribution */}
      <div className="grid gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60 lg:col-span-2">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Click Activity (14 days)</h2>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">Daily total clicks and unique visitors</p>
            </div>
            <Users className="h-4 w-4 text-zinc-400" />
          </div>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={data.clickActivity}>
                <defs>
                  <linearGradient id="clicksGradient" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#6366f1" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#6366f1" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e4e4e7" opacity={0.4} />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v) => String(v).slice(5)} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey="clicks" name="Clicks" stroke="#6366f1" strokeWidth={2} fill="url(#clicksGradient)" />
                <Area type="monotone" dataKey="uniqueVisitors" name="Unique Visitors" stroke="#10b981" strokeWidth={2} fillOpacity={0} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Devices</h2>
          <p className="mb-4 text-xs text-zinc-500 dark:text-zinc-400">Visitor device breakdown</p>
          {data.deviceDistribution.length === 0 ? (
            <p className="py-20 text-center text-xs text-zinc-500">No click data yet</p>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={data.deviceDistribution}
                    dataKey="count"
                    nameKey="label"
                    innerRadius={50}
                    outerRadius={80}
                    paddingAngle={4}
                  >
                    {data.deviceDistribution.map((entry, idx) => (
                      <Cell key={entry.label} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip />
                </PieChart>
              </ResponsiveContainer>
              <div className="mt-2 flex flex-wrap justify-center gap-3 text-xs">
                {data.deviceDistribution.map((d, idx) => (
                  <span key={d.label} className="inline-flex items-center gap-1.5 text-zinc-600 dark:text-zinc-300">
                    <span className="h-2 w-2 rounded-full" style={{ backgroundColor: CHART_COLORS[idx % CHART_COLORS.length] }} />
                    {d.label}: {d.count}
                  </span>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Browsers & Referrers */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <h2 className="mb-4 text-base font-semibold text-zinc-900 dark:text-white">Browser Distribution</h2>
          {data.browserDistribution.length === 0 ? (
            <p className="py-12 text-center text-xs text-zinc-500">No browser metrics yet</p>
          ) : (
            <div className="h-56">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.browserDistribution}>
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

        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <h2 className="mb-4 text-base font-semibold text-zinc-900 dark:text-white">Top Referrers</h2>
          {data.referrerDistribution.length === 0 ? (
            <p className="py-12 text-center text-xs text-zinc-500">No referrer data yet</p>
          ) : (
            <div className="space-y-3">
              {data.referrerDistribution.slice(0, 6).map((ref) => (
                <div key={ref.label} className="flex items-center justify-between text-sm">
                  <span className="truncate font-medium text-zinc-700 dark:text-zinc-300">{ref.label}</span>
                  <span className="rounded-lg bg-zinc-100 px-2.5 py-0.5 font-mono text-xs font-semibold text-zinc-800 dark:bg-zinc-800 dark:text-zinc-200">
                    {formatNumber(ref.count)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Top Performing Links & Recent Links */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Top Performing Links</h2>
            <BarChart3 className="h-4 w-4 text-zinc-400" />
          </div>
          {data.topPerformingLinks.length === 0 ? (
            <EmptyState
              title="No links yet"
              description="Create your first shortened link to see top performers here."
            />
          ) : (
            <div className="space-y-3">
              {data.topPerformingLinks.map((link) => (
                <Link
                  key={link.id}
                  to={`/links/${link.id}`}
                  className="flex items-center justify-between rounded-xl border border-zinc-100 p-3 transition hover:border-brand-300 dark:border-zinc-800 dark:hover:border-brand-800"
                >
                  <div className="min-w-0 flex-1 pr-3">
                    <p className="truncate text-sm font-semibold text-zinc-900 dark:text-white">
                      {link.title || link.shortCode}
                    </p>
                    <p className="truncate font-mono text-xs text-zinc-500">{link.shortUrl}</p>
                  </div>
                  <div className="text-right">
                    <p className="text-sm font-bold text-brand-600 dark:text-brand-400">
                      {formatNumber(link.clickCount)}
                    </p>
                    <p className="text-[11px] text-zinc-400">clicks</p>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Recent Links</h2>
            <Link to="/links" className="text-xs font-semibold text-brand-600 hover:underline dark:text-brand-400">
              View all
            </Link>
          </div>
          {data.recentLinks.length === 0 ? (
            <EmptyState
              title="No recent links"
              description="Shortened URLs you create will appear here immediately."
            />
          ) : (
            <div className="space-y-3">
              {data.recentLinks.map((link) => (
                <div
                  key={link.id}
                  className="flex items-center justify-between rounded-xl border border-zinc-100 p-3 dark:border-zinc-800"
                >
                  <div className="min-w-0 flex-1 pr-3">
                    <div className="flex items-center gap-2">
                      <Link
                        to={`/links/${link.id}`}
                        className="truncate font-mono text-sm font-semibold text-zinc-900 hover:text-brand-600 dark:text-white"
                      >
                        /{link.shortCode}
                      </Link>
                      <StatusBadge active={link.active} expired={link.expired} />
                    </div>
                    <p className="mt-0.5 truncate text-xs text-zinc-500">{link.originalUrl}</p>
                  </div>
                  <div className="flex items-center gap-2 text-xs text-zinc-400">
                    <span>{formatDateTime(link.createdAt)}</span>
                    <a
                      href={link.shortUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="rounded p-1 hover:bg-zinc-100 dark:hover:bg-zinc-800"
                      aria-label="Open short link"
                    >
                      <ExternalLink className="h-3.5 w-3.5" />
                    </a>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
