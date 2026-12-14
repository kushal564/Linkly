import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { KeyRound, Loader2 } from 'lucide-react';
import { authApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useToast } from '../context/ToastContext';
import { PublicNavbar } from '../components/layout/PublicNavbar';

const schema = z.object({
  email: z.string().trim().email('Enter a valid email address'),
});

type FormValues = z.infer<typeof schema>;

export function ForgotPasswordPage() {
  const { notify } = useToast();
  const [devToken, setDevToken] = useState<string | null>(null);
  const [submitted, setSubmitted] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    try {
      const res = await authApi.forgotPassword(values.email);
      setSubmitted(true);
      setDevToken(res.resetToken ?? null);
      notify('Reset instructions generated', 'success');
    } catch (err) {
      notify(extractApiError(err, 'Unable to process request'), 'error');
    }
  };

  return (
    <div className="min-h-screen bg-zinc-50 dark:bg-zinc-950">
      <PublicNavbar />
      <div className="mx-auto max-w-md px-4 py-16">
        <div className="rounded-2xl border border-zinc-200 bg-white p-8 shadow-sm dark:border-zinc-800 dark:bg-zinc-900">
          <div className="mb-6 flex items-center gap-3">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-600 dark:bg-brand-950/60 dark:text-brand-400">
              <KeyRound className="h-5 w-5" />
            </span>
            <div>
              <h1 className="text-lg font-bold text-zinc-900 dark:text-white">Reset your password</h1>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                Enter your account email to generate a reset token
              </p>
            </div>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div>
              <label htmlFor="email" className="mb-1.5 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Email address
              </label>
              <input
                id="email"
                type="email"
                placeholder="you@company.com"
                {...register('email')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
              {errors.email && <p className="mt-1 text-xs text-rose-500">{errors.email.message}</p>}
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-500 disabled:opacity-60"
            >
              {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
              Send reset instructions
            </button>
          </form>

          {submitted && (
            <div className="mt-5 rounded-xl border border-emerald-200 bg-emerald-50/70 p-4 text-xs text-emerald-800 dark:border-emerald-900/60 dark:bg-emerald-950/30 dark:text-emerald-300">
              <p>If an account exists for that email, a reset token has been created.</p>
              {devToken && (
                <div className="mt-2">
                  <p className="font-semibold">Dev preview token:</p>
                  <code className="mt-1 block break-all rounded bg-white/80 p-2 font-mono text-[11px] text-zinc-900 dark:bg-zinc-900 dark:text-zinc-100">
                    {devToken}
                  </code>
                  <Link
                    to={`/reset-password?token=${encodeURIComponent(devToken)}`}
                    className="mt-2 inline-block font-semibold text-brand-600 underline dark:text-brand-400"
                  >
                    Continue to reset password &rarr;
                  </Link>
                </div>
              )}
            </div>
          )}

          <p className="mt-6 text-center text-xs text-zinc-500">
            <Link to="/login" className="font-semibold text-brand-600 hover:underline dark:text-brand-400">
              Back to sign in
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
