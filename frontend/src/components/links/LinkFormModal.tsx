import { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Loader2, X } from 'lucide-react';
import type { UrlResponse } from '../../types/api';
import { toLocalDateTimeInputValue } from '../../utils/format';

const urlFormSchema = z.object({
  originalUrl: z
    .string()
    .trim()
    .min(1, 'Destination URL is required')
    .url('Enter a valid URL starting with http:// or https://')
    .refine((val) => /^https?:\/\//i.test(val), 'Only http:// and https:// URLs are allowed'),
  customAlias: z
    .string()
    .trim()
    .optional()
    .refine(
      (val) => !val || /^[a-zA-Z0-9_-]{3,32}$/.test(val),
      'Alias must be 3-32 characters (letters, numbers, -, _)'
    ),
  title: z.string().trim().max(200).optional(),
  description: z.string().trim().max(500).optional(),
  expiresAt: z.string().optional(),
});

export type UrlFormValues = z.infer<typeof urlFormSchema>;

export function LinkFormModal({
  open,
  editingUrl,
  onClose,
  onSubmitForm,
}: {
  open: boolean;
  editingUrl: UrlResponse | null;
  onClose: () => void;
  onSubmitForm: (values: UrlFormValues) => Promise<void>;
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<UrlFormValues>({
    resolver: zodResolver(urlFormSchema),
  });

  useEffect(() => {
    if (!open) return;
    if (editingUrl) {
      reset({
        originalUrl: editingUrl.originalUrl,
        customAlias: editingUrl.customAlias ?? '',
        title: editingUrl.title ?? '',
        description: editingUrl.description ?? '',
        expiresAt: toLocalDateTimeInputValue(editingUrl.expiresAt),
      });
    } else {
      reset({
        originalUrl: '',
        customAlias: '',
        title: '',
        description: '',
        expiresAt: '',
      });
    }
  }, [open, editingUrl, reset]);

  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm">
      <div className="w-full max-w-lg rounded-2xl border border-zinc-200 bg-white p-6 shadow-xl dark:border-zinc-800 dark:bg-zinc-900">
        <div className="mb-5 flex items-center justify-between">
          <h2 className="text-lg font-bold text-zinc-900 dark:text-white">
            {editingUrl ? 'Edit short link' : 'Create short link'}
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-800"
            aria-label="Close modal"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit(onSubmitForm)} className="space-y-4">
          <div>
            <label htmlFor="originalUrl" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
              Destination URL *
            </label>
            <input
              id="originalUrl"
              type="url"
              placeholder="https://example.com/my-long-page"
              {...register('originalUrl')}
              className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
            />
            {errors.originalUrl && (
              <p className="mt-1 text-xs text-rose-500">{errors.originalUrl.message}</p>
            )}
          </div>

          {!editingUrl && (
            <div>
              <label htmlFor="customAlias" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Custom alias (optional)
              </label>
              <input
                id="customAlias"
                type="text"
                placeholder="spring-launch"
                {...register('customAlias')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 font-mono text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
              {errors.customAlias && (
                <p className="mt-1 text-xs text-rose-500">{errors.customAlias.message}</p>
              )}
            </div>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="title" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Title (optional)
              </label>
              <input
                id="title"
                type="text"
                placeholder="Product Launch"
                {...register('title')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
            </div>

            <div>
              <label htmlFor="expiresAt" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
                Expiration date (optional)
              </label>
              <input
                id="expiresAt"
                type="datetime-local"
                {...register('expiresAt')}
                className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2.5 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
              />
            </div>
          </div>

          <div>
            <label htmlFor="description" className="mb-1 block text-xs font-semibold text-zinc-700 dark:text-zinc-300">
              Description (optional)
            </label>
            <textarea
              id="description"
              rows={2}
              placeholder="Internal notes about this campaign link..."
              {...register('description')}
              className="w-full rounded-xl border border-zinc-200 bg-zinc-50 px-3.5 py-2 text-sm text-zinc-900 outline-none focus:border-brand-500 focus:ring-2 focus:ring-brand-500/20 dark:border-zinc-700 dark:bg-zinc-950 dark:text-white"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl border border-zinc-200 px-4 py-2 text-sm font-medium text-zinc-700 hover:bg-zinc-50 dark:border-zinc-700 dark:text-zinc-300 dark:hover:bg-zinc-800"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-500 disabled:opacity-60"
            >
              {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
              {editingUrl ? 'Save changes' : 'Create link'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
