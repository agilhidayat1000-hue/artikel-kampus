import type { VercelRequest, VercelResponse } from '@vercel/node';
import {
  applyCors,
  getSupabaseClient,
  normalizeAuthor,
  normalizeCategory,
  normalizeUserId,
  parseJsonBody,
  sendError,
} from '../../lib/supabase.js';

function parseId(raw: string | string[] | undefined): number | null {
  const value = Array.isArray(raw) ? raw[0] : raw;
  if (!value) return null;
  const num = Number(value);
  return Number.isInteger(num) && num > 0 ? num : null;
}

export default async function handler(
  req: VercelRequest,
  res: VercelResponse
): Promise<void> {
  if (applyCors(req, res)) return;

  const id = parseId(req.query.id);
  if (id === null) {
    sendError(res, 400, 'Parameter ID artikel tidak valid.');
    return;
  }

  try {
    const supabase = getSupabaseClient();

    if (req.method === 'GET') {
      const { data, error } = await supabase
        .from('posts')
        .select('id, user_id, title, body, category, author, created_at, updated_at')
        .eq('id', id)
        .maybeSingle();

      if (error) {
        sendError(res, 500, `Gagal mengambil detail artikel: ${error.message}`);
        return;
      }

      if (!data) {
        sendError(res, 404, `Artikel #${id} tidak ditemukan.`);
        return;
      }

      res.status(200).json(data);
      return;
    }

    if (req.method === 'PUT') {
      const payload = parseJsonBody(req);
      const title = typeof payload.title === 'string' ? payload.title.trim() : '';
      const body = typeof payload.body === 'string' ? payload.body.trim() : '';
      const category = normalizeCategory(payload.category);
      const author = normalizeAuthor(payload.author);
      const userId = normalizeUserId(payload.user_id ?? payload.userId);

      if (!title) {
        sendError(res, 400, 'Judul artikel (title) wajib diisi.');
        return;
      }

      const { data, error } = await supabase
        .from('posts')
        .update({
          user_id: userId,
          title,
          body,
          category,
          author,
        })
        .eq('id', id)
        .select('id, user_id, title, body, category, author, created_at, updated_at')
        .maybeSingle();

      if (error) {
        sendError(res, 500, `Gagal memperbarui artikel: ${error.message}`);
        return;
      }

      if (!data) {
        sendError(res, 404, `Artikel #${id} tidak ditemukan.`);
        return;
      }

      res.status(200).json(data);
      return;
    }

    if (req.method === 'DELETE') {
      const { data, error } = await supabase
        .from('posts')
        .delete()
        .eq('id', id)
        .select('id');

      if (error) {
        sendError(res, 500, `Gagal menghapus artikel: ${error.message}`);
        return;
      }

      if (!data || data.length === 0) {
        sendError(res, 404, `Artikel #${id} tidak ditemukan.`);
        return;
      }

      res.status(204).end();
      return;
    }

    sendError(res, 405, `Method ${req.method} tidak diizinkan pada /api/posts/${id}.`);
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Terjadi kesalahan pada server.';
    sendError(res, 500, message);
  }
}
