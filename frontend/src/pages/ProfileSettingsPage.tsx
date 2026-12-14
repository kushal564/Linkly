import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Loader2, Shield, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { userApi } from '../api/endpoints';
import { extractApiError, tokenStorage } from '../api/client';
import { formatDateTime } from '../utils/format';

const profileSchema = z.object({
  name: z.string().trim().min(2, 'Name must be at least 2 characters').max(100),
});

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Current password is required'),
    newPassword: z.string().min(8, 'New password must be at least 8 characters').max(100),
    confirmNewPassword: z.string(),
  })
  .refine((d) => d.newPassword === d.confirmNewPassword, {
    message: 'Passwords do not match',
    path: ['confirmNewPassword'],
  });

type ProfileForm = z.infer<typeof profileSchema>;
type PasswordForm = z.infer<typeof passwordSchema>;

export function ProfileSettingsPage() {
  const { user, setUser } = useAuth();
  const { notify } = useToast();

  const profileForm = useForm<ProfileForm>({
    resolver: zodResolver(profileSchema),
    defaultValues: { name: user?.name ?? '' },
  });

  const passwordForm = useForm<PasswordForm>({
    resolver: zodResolver(passwordSchema),
  });

  const onSaveProfile = async (values: ProfileForm) => {
    try {
      const updated = await userApi.updateProfile(values.name);
      setUser(updated);
      tokenStorage.updateStoredUser(updated);
      notify('Profile updated', 'success');
    } catch (err) {
      notify(extractApiError(err, 'Failed to update profile'), 'error');
    }
  };

  const onChangePassword = async (values: PasswordForm) => {
    try {
      await userApi.changePassword({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      });
      passwordForm.reset();
      notify('Password updated successfully', 'success');
    } catch (err) {
      notify(extractApiError(err, 'Failed to update password'), 'error');
    }
  };

  return (
    <div className="mx-auto max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-zinc-900 dark:text-white">
          Profile &amp; Settings
        </h1>
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          Manage your account details and security credentials
        </p>
      </div>

      {/* Profile Form */}
      <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
        <div className="mb-5 flex items-center gap-3">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-50 text-brand-600 dark:bg-brand-950/60 dark:text-brand-400">
            <User className="h-4 w-4" />
          </span>
          <div>
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Account Profile</h2>
            <p className="text-xs text-zinc-500">Member since {formatDateTime(user?.createdAt)}</p>
          </div>
        </div>

        <form onSubmit={profileForm.handleSubmit(onSaveProfile)} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="profileName" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Full name
              </label>
              <input
                id="profileName"
                type="text"
                {...profileForm.register('name')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm dark:border-zinc-700 dark:bg-zinc-950"
              />
              {profileForm.formState.errors.name && (
                <p className="mt-1 text-xs text-rose-500">
                  {profileForm.formState.errors.name.message}
                </p>
              )}
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Email address
              </label>
              <input
                type="email"
                disabled
                value={user?.email ?? ''}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-100 px-3.5 py-2.5 text-sm text-zinc-500 dark:border-zinc-800 dark:bg-zinc-900"
              />
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={profileForm.formState.isSubmitting}
              className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-500 disabled:opacity-60"
            >
              {profileForm.formState.isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
              Save profile
            </button>
          </div>
        </form>
      </div>

      {/* Password Form */}
      <div className="rounded-2xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900/60">
        <div className="mb-5 flex items-center gap-3">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600 dark:bg-emerald-950/60 dark:text-emerald-400">
            <Shield className="h-4 w-4" />
          </span>
          <div>
            <h2 className="text-base font-semibold text-zinc-900 dark:text-white">Change Password</h2>
            <p className="text-xs text-zinc-500">Updating your password revokes other active sessions</p>
          </div>
        </div>

        <form onSubmit={passwordForm.handleSubmit(onChangePassword)} className="space-y-4">
          <div>
            <label htmlFor="currentPassword" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
              Current password
            </label>
            <input
              id="currentPassword"
              type="password"
              {...passwordForm.register('currentPassword')}
              className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm dark:border-zinc-700 dark:bg-zinc-950"
            />
            {passwordForm.formState.errors.currentPassword && (
              <p className="mt-1 text-xs text-rose-500">
                {passwordForm.formState.errors.currentPassword.message}
              </p>
            )}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="newPassword" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                New password
              </label>
              <input
                id="newPassword"
                type="password"
                {...passwordForm.register('newPassword')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm dark:border-zinc-700 dark:bg-zinc-950"
              />
              {passwordForm.formState.errors.newPassword && (
                <p className="mt-1 text-xs text-rose-500">
                  {passwordForm.formState.errors.newPassword.message}
                </p>
              )}
            </div>

            <div>
              <label htmlFor="confirmNewPassword" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Confirm new password
              </label>
              <input
                id="confirmNewPassword"
                type="password"
                {...passwordForm.register('confirmNewPassword')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm dark:border-zinc-700 dark:bg-zinc-950"
              />
              {passwordForm.formState.errors.confirmNewPassword && (
                <p className="mt-1 text-xs text-rose-500">
                  {passwordForm.formState.errors.confirmNewPassword.message}
                </p>
              )}
            </div>
          </div>

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={passwordForm.formState.isSubmitting}
              className="inline-flex items-center gap-2 rounded-xl bg-zinc-900 px-4 py-2 text-sm font-semibold text-white hover:bg-zinc-800 dark:bg-zinc-100 dark:text-zinc-900 dark:hover:bg-zinc-200 disabled:opacity-60"
            >
              {passwordForm.formState.isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
              Update password
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
