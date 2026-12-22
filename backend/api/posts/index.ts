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

function getSingleQuery(value: string | string[] | undefined): string | undefined {
  if (Array.isArray(value)) return value[0];
  return value;
}

export default async function handler(
  req: VercelRequest,
  res: VercelResponse
): Promise<void> {
  if (applyCors(req, res)) return;

  try {
    const supabase = getSupabaseClient();

    if (req.method === 'GET') {
      const qRaw = getSingleQuery(req.query.q)?.trim();
      const categoryRaw = getSingleQuery(req.query.category)?.trim();
      const userIdRaw = getSingleQuery(req.query.userId)?.trim();
      const limitRaw = getSingleQuery(req.query._limit);

      const parsedLimit = Number(limitRaw);
      const limit =
        Number.isInteger(parsedLimit) && parsedLimit > 0
          ? Math.min(parsedLimit, 100)
          : 50;

      let query = supabase
        .from('posts')
        .select('id, user_id, title, body, category, author, created_at, updated_at')
        .order('id', { ascending: false })
        .limit(limit);

      if (categoryRaw && categoryRaw.toLowerCase() !== 'semua') {
        query = query.eq('category', categoryRaw);
      }

      if (userIdRaw) {
        const userId = Number(userIdRaw);
        if (Number.isInteger(userId) && userId > 0) {
          query = query.eq('user_id', userId);
        }
      }

      if (qRaw) {
        // Hilangkan karakter spesial PostgREST agar query .or() tetap aman
        const safeQ = qRaw.replace(/[,()]/g, ' ').trim();
        if (safeQ) {
          query = query.or(
            `title.ilike.%${safeQ}%,body.ilike.%${safeQ}%,author.ilike.%${safeQ}%`
          );
        }
      }

      const { data, error } = await query;

      if (error) {
        sendError(res, 500, `Gagal mengambil artikel: ${error.message}`);
        return;
      }

      res.status(200).json(data ?? []);
      return;
    }

    if (req.method === 'POST') {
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
        .insert({
          user_id: userId,
          title,
          body,
          category,
          author,
        })
        .select('id, user_id, title, body, category, author, created_at, updated_at')
        .single();

      if (error) {
        sendError(res, 500, `Gagal menambahkan artikel: ${error.message}`);
        return;
      }

      res.status(201).json(data);
      return;
    }

    sendError(res, 405, `Method ${req.method} tidak diizinkan pada /api/posts.`);
  } catch (err) {
    const message = err instanceof Error ? err.message : 'Terjadi kesalahan pada server.';
    sendError(res, 500, message);
  }
}
