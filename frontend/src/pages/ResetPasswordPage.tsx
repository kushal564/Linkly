import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { KeyRound, Loader2 } from 'lucide-react';
import { authApi } from '../api/endpoints';
import { extractApiError } from '../api/client';
import { useToast } from '../context/ToastContext';
import { PublicNavbar } from '../components/layout/PublicNavbar';

const schema = z.object({
  token: z.string().trim().min(1, 'Reset token is required'),
  newPassword: z.string().min(8, 'Password must be at least 8 characters').max(100),
});

type FormValues = z.infer<typeof schema>;

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const { notify } = useToast();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      token: searchParams.get('token') ?? '',
    },
  });

  const onSubmit = async (values: FormValues) => {
    try {
      await authApi.resetPassword(values);
      notify('Password updated! Please sign in.', 'success');
      navigate('/login', { replace: true });
    } catch (err) {
      notify(extractApiError(err, 'Invalid or expired token'), 'error');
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
              <h1 className="text-lg font-bold text-zinc-900 dark:text-white">Set new password</h1>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                Paste your reset token and choose a new password
              </p>
            </div>
          </div>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            <div>
              <label htmlFor="token" className="mb-1.5 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Reset token
              </label>
              <input
                id="token"
                type="text"
                {...register('token')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 font-mono text-xs text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
              {errors.token && <p className="mt-1 text-xs text-rose-500">{errors.token.message}</p>}
            </div>

            <div>
              <label htmlFor="newPassword" className="mb-1.5 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                New password
              </label>
              <input
                id="newPassword"
                type="password"
                {...register('newPassword')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
              {errors.newPassword && (
                <p className="mt-1 text-xs text-rose-500">{errors.newPassword.message}</p>
              )}
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-500 disabled:opacity-60"
            >
              {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
              Reset password
            </button>
          </form>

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
