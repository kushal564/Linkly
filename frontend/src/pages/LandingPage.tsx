import { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowRight,
  BarChart3,
  Check,
  Copy,
  Globe2,
  QrCode,
  Shield,
  Sparkles,
  Zap,
} from 'lucide-react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { PublicNavbar } from '../components/layout/PublicNavbar';
import { urlApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import type { UrlResponse } from '../types/api';
import { copyToClipboard } from '../utils/format';

const quickShortenSchema = z.object({
  originalUrl: z
    .string()
    .trim()
    .min(1, 'Please enter a URL')
    .url('Please enter a valid URL starting with http:// or https://')
    .refine((val) => /^https?:\/\//i.test(val), 'Only http:// and https:// URLs are allowed'),
  customAlias: z
    .string()
    .trim()
    .optional()
    .refine(
      (val) => !val || /^[a-zA-Z0-9_-]{3,32}$/.test(val),
      'Alias must be 3-32 characters (letters, numbers, -, _)'
    ),
});

type QuickShortenForm = z.infer<typeof quickShortenSchema>;

export function LandingPage() {
  const { isAuthenticated } = useAuth();
  const { notify } = useToast();
  const [createdUrl, setCreatedUrl] = useState<UrlResponse | null>(null);
  const [copied, setCopied] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
    reset,
  } = useForm<QuickShortenForm>({
    resolver: zodResolver(quickShortenSchema),
  });

  const onSubmit = async (values: QuickShortenForm) => {
    try {
      const payload = {
        originalUrl: values.originalUrl,
        customAlias: values.customAlias || undefined,
      };
      const res = isAuthenticated
        ? await urlApi.create(payload)
        : await urlApi.shortenPublic(payload);
      setCreatedUrl(res);
      setCopied(false);
      notify('Short link generated!', 'success');
      reset({ originalUrl: '', customAlias: '' });
    } catch (err) {
      notify(extractApiError(err, 'Failed to shorten URL'), 'error');
    }
  };

  const handleCopy = async () => {
    if (!createdUrl) return;
    const ok = await copyToClipboard(createdUrl.shortUrl);
    if (ok) {
      setCopied(true);
      notify('Copied to clipboard', 'success');
      setTimeout(() => setCopied(false), 2000);
    }
  };

  return (
    <div className="min-h-screen bg-zinc-50 dark:bg-zinc-950">
      <PublicNavbar />

      {/* Hero Section */}
      <section className="relative overflow-hidden border-b border-zinc-200/80 bg-white dark:border-zinc-800/80 dark:bg-zinc-950">
        <div className="pointer-events-none absolute inset-0 bg-[radial-gradient(ellipse_at_top,_var(--tw-gradient-stops))] from-brand-500/15 via-transparent to-transparent" />
        <div className="relative mx-auto max-w-5xl px-4 pb-20 pt-16 text-center sm:px-6 sm:pt-24">
          <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-brand-200 bg-brand-50 px-3.5 py-1 text-xs font-semibold text-brand-700 dark:border-brand-900/60 dark:bg-brand-950/60 dark:text-brand-300">
            <Sparkles className="h-3.5 w-3.5" />
            Production-grade link management & analytics
          </div>

          <h1 className="mx-auto max-w-3xl text-4xl font-extrabold tracking-tight text-zinc-900 dark:text-white sm:text-6xl">
            Shorten links.{' '}
            <span className="bg-gradient-to-r from-brand-600 to-violet-500 bg-clip-text text-transparent">
              Measure every click.
            </span>
          </h1>
          <p className="mx-auto mt-5 max-w-2xl text-base text-zinc-600 dark:text-zinc-400 sm:text-lg">
            Linkly gives developers and teams blazing-fast Redis-cached redirects, custom aliases,
            QR codes, link expiration controls, and privacy-respecting click analytics.
          </p>

          {/* Hero URL Shortening Input */}
          <form
            onSubmit={handleSubmit(onSubmit)}
            className="mx-auto mt-10 max-w-3xl rounded-2xl border border-zinc-200 bg-white p-3 shadow-xl shadow-zinc-900/5 dark:border-zinc-800 dark:bg-zinc-900/80"
          >
            <div className="flex flex-col gap-3 sm:flex-row">
              <div className="flex-1 text-left">
                <input
                  type="url"
                  placeholder="https://example.com/products/electronics/mobile/samsung-galaxy"
                  aria-label="Long URL"
                  {...register('originalUrl')}
                  className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-4 py-3 text-sm text-zinc-900 outline-none transition focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
                />
                {errors.originalUrl && (
                  <p className="mt-1.5 text-xs text-rose-500">{errors.originalUrl.message}</p>
                )}
              </div>

              <div className="sm:w-44 text-left">
                <input
                  type="text"
                  placeholder="Custom alias (opt.)"
                  aria-label="Custom alias"
                  {...register('customAlias')}
                  className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-3 text-sm text-zinc-900 outline-none transition focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
                />
                {errors.customAlias && (
                  <p className="mt-1.5 text-xs text-rose-500">{errors.customAlias.message}</p>
                )}
              </div>

              <button
                type="submit"
                disabled={isSubmitting}
                className="inline-flex shrink-0 items-center justify-center gap-2 rounded-xl bg-brand-600 px-6 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-500 disabled:opacity-60"
              >
                {isSubmitting ? 'Shortening...' : 'Shorten URL'}
                <ArrowRight className="h-4 w-4" />
              </button>
            </div>

            {createdUrl && (
              <div className="mt-4 flex flex-col items-start justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50/70 px-4 py-3 text-left dark:border-emerald-900/60 dark:bg-emerald-950/30 sm:flex-row sm:items-center">
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-medium text-emerald-700 dark:text-emerald-300">
                    Your short link is ready
                  </p>
                  <a
                    href={createdUrl.shortUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="block truncate font-mono text-sm font-semibold text-zinc-900 underline-offset-2 hover:underline dark:text-white"
                  >
                    {createdUrl.shortUrl}
                  </a>
                </div>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-white px-3 py-1.5 text-xs font-semibold text-zinc-800 shadow-sm ring-1 ring-zinc-200 transition hover:bg-zinc-50 dark:bg-zinc-800 dark:text-zinc-100 dark:ring-zinc-700"
                >
                  {copied ? <Check className="h-3.5 w-3.5 text-emerald-500" /> : <Copy className="h-3.5 w-3.5" />}
                  {copied ? 'Copied' : 'Copy link'}
                </button>
              </div>
            )}
          </form>
        </div>
      </section>

      {/* Features */}
      <section className="mx-auto max-w-6xl px-4 py-20 sm:px-6">
        <div className="text-center">
          <h2 className="text-2xl font-bold tracking-tight text-zinc-900 dark:text-white sm:text-3xl">
            Built for speed, clarity, and control
          </h2>
          <p className="mt-2 text-sm text-zinc-600 dark:text-zinc-400">
            Everything you need to launch branded links and track engagement.
          </p>
        </div>

        <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {[
            {
              icon: Zap,
              title: 'Sub-millisecond Redis Cache',
              desc: 'Hot links resolve directly from Redis with automatic TTL alignment and graceful PostgreSQL fallback.',
            },
            {
              icon: BarChart3,
              title: 'Real-Time Click Analytics',
              desc: 'Track clicks over time, unique visitors, devices, browsers, operating systems, and referrers.',
            },
            {
              icon: QrCode,
              title: 'Instant QR Codes',
              desc: 'Preview and download crisp PNG QR codes for any shortened URL directly from your dashboard.',
            },
            {
              icon: Globe2,
              title: 'Custom Aliases & Expirations',
              desc: 'Craft memorable branded slugs, schedule expiration timestamps, and toggle link status anytime.',
            },
            {
              icon: Shield,
              title: 'Security First',
              desc: 'Strict URL scheme validation, BCrypt hashing, JWT rotation, rate limiting, and ownership guards.',
            },
            {
              icon: Sparkles,
              title: 'Admin Moderation Console',
              desc: 'Platform-wide usage visibility, user oversight, and one-click disabling of suspicious links.',
            },
          ].map((feat) => {
            const Icon = feat.icon;
            return (
              <div
                key={feat.title}
                className="rounded-2xl border border-zinc-200 bg-white p-6 transition hover:border-brand-300 dark:border-zinc-800 dark:bg-zinc-900/60 dark:hover:border-brand-800"
              >
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-600 dark:bg-brand-950/60 dark:text-brand-400">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="text-base font-semibold text-zinc-900 dark:text-white">{feat.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-zinc-600 dark:text-zinc-400">
                  {feat.desc}
                </p>
              </div>
            );
          })}
        </div>
      </section>

      {/* How It Works & CTA */}
      <section className="border-t border-zinc-200/80 bg-white py-16 dark:border-zinc-800/80 dark:bg-zinc-900/30">
        <div className="mx-auto max-w-5xl px-4 sm:px-6">
          <div className="grid gap-8 md:grid-cols-3">
            {[
              { step: '01', title: 'Paste any destination URL', text: 'Validate safe http/https URLs and optionally set a custom alias or expiry.' },
              { step: '02', title: 'Share your short link or QR', text: 'Copy your Base62 short URL or download a high-resolution PNG QR code.' },
              { step: '03', title: 'Analyze traffic in real time', text: 'Monitor click velocity, unique visitors, devices, browsers, and referrers.' },
            ].map((item) => (
              <div key={item.step} className="rounded-2xl border border-zinc-200 p-6 dark:border-zinc-800">
                <span className="font-mono text-xs font-bold text-brand-600 dark:text-brand-400">
                  STEP {item.step}
                </span>
                <h4 className="mt-2 text-base font-semibold text-zinc-900 dark:text-white">
                  {item.title}
                </h4>
                <p className="mt-1.5 text-sm text-zinc-600 dark:text-zinc-400">{item.text}</p>
              </div>
            ))}
          </div>

          <div className="mt-14 flex flex-col items-center justify-between gap-4 rounded-2xl bg-brand-600 px-8 py-8 text-white sm:flex-row">
            <div>
              <h3 className="text-xl font-bold">Ready to own your links?</h3>
              <p className="mt-1 text-sm text-brand-100">
                Create a free account to manage unlimited links and unlock full analytics.
              </p>
            </div>
            <Link
              to={isAuthenticated ? '/dashboard' : '/register'}
              className="inline-flex shrink-0 items-center gap-2 rounded-xl bg-white px-5 py-2.5 text-sm font-semibold text-brand-700 transition hover:bg-brand-50"
            >
              {isAuthenticated ? 'Open Dashboard' : 'Create Free Account'}
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
