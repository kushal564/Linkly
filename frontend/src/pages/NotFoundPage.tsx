import { Link } from 'react-router-dom';
import { PublicNavbar } from '../components/layout/PublicNavbar';

export function NotFoundPage() {
  return (
    <div className="min-h-screen bg-zinc-50 dark:bg-zinc-950">
      <PublicNavbar />
      <div className="mx-auto flex max-w-lg flex-col items-center px-4 py-24 text-center">
        <span className="rounded-full bg-brand-100 px-3 py-1 text-xs font-bold text-brand-700 dark:bg-brand-950/60 dark:text-brand-300">
          404
        </span>
        <h1 className="mt-4 text-3xl font-bold text-zinc-900 dark:text-white">Page not found</h1>
        <p className="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          The page you requested does not exist or may have moved.
        </p>
        <Link
          to="/"
          className="mt-6 rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-brand-500"
        >
          Return home
        </Link>
      </div>
    </div>
  );
}
