import { useEffect, useState } from 'react';
import { Download, Loader2, X } from 'lucide-react';
import { urlApi } from '../../api/endpoints';
import { useToast } from '../../context/ToastContext';
import type { UrlResponse } from '../../types/api';

export function QrCodeModal({
  url,
  onClose,
}: {
  url: UrlResponse | null;
  onClose: () => void;
}) {
  const { notify } = useToast();
  const [imageUrl, setImageUrl] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!url) return;
    let active = true;
    let objectUrl: string | null = null;
    setLoading(true);
    urlApi
      .fetchQrBlob(url.id, 360, false)
      .then((blob) => {
        if (!active) return;
        objectUrl = URL.createObjectURL(blob);
        setImageUrl(objectUrl);
      })
      .catch(() => {
        if (active) notify('Failed to load QR code', 'error');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
      setImageUrl(null);
    };
  }, [url, notify]);

  if (!url) return null;

  const handleDownload = async () => {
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
      notify('Download failed', 'error');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm">
      <div className="w-full max-w-sm rounded-2xl border border-zinc-200 bg-white p-6 shadow-xl dark:border-zinc-800 dark:bg-zinc-900">
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h2 className="text-base font-bold text-zinc-900 dark:text-white">QR Code</h2>
            <p className="font-mono text-xs text-zinc-500">{url.shortUrl}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-800"
            aria-label="Close modal"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex aspect-square items-center justify-center rounded-xl border border-zinc-200 bg-white p-4 dark:border-zinc-800">
          {loading ? (
            <Loader2 className="h-7 w-7 animate-spin text-brand-500" />
          ) : imageUrl ? (
            <img src={imageUrl} alt={`QR code for ${url.shortCode}`} className="h-full w-full object-contain" />
          ) : (
            <p className="text-xs text-zinc-500">QR unavailable</p>
          )}
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="rounded-xl border border-zinc-200 px-4 py-2 text-xs font-semibold text-zinc-700 hover:bg-zinc-50 dark:border-zinc-700 dark:text-zinc-300 dark:hover:bg-zinc-800"
          >
            Close
          </button>
          <button
            type="button"
            onClick={handleDownload}
            className="inline-flex items-center gap-1.5 rounded-xl bg-brand-600 px-4 py-2 text-xs font-semibold text-white hover:bg-brand-500"
          >
            <Download className="h-3.5 w-3.5" />
            Download PNG
          </button>
        </div>
      </div>
    </div>
  );
}
