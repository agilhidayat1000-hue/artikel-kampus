import type { VercelRequest, VercelResponse } from '@vercel/node';
import { applyCors, getSupabaseClient, sendError } from '../lib/supabase.js';

export default async function handler(
  req: VercelRequest,
  res: VercelResponse
): Promise<void> {
  if (applyCors(req, res)) return;

  if (req.method !== 'GET') {
    sendError(res, 405, 'Method tidak diizinkan. Gunakan GET.');
    return;
  }

  try {
    const supabase = getSupabaseClient();
    const { count, error } = await supabase
      .from('posts')
      .select('id', { count: 'exact' })
      .limit(1);

    if (error) {
      sendError(res, 500, `Koneksi Supabase gagal: ${error.message}`);
      return;
    }

    res.status(200).json({
      status: 'ok',
      service: 'artikel-kampus-api',
      database: 'supabase',
      total_posts: count ?? 0,
      timestamp: new Date().toISOString(),
    });
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Terjadi kesalahan pada server.';
    sendError(res, 500, message);
  }
}
