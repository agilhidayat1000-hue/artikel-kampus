import { createClient, type SupabaseClient } from '@supabase/supabase-js';
import type { VercelRequest, VercelResponse } from '@vercel/node';

export interface PostRecord {
  id: number;
  user_id: number;
  title: string;
  body: string;
  category: string;
  author: string;
  created_at: string;
  updated_at: string;
}

export const ALLOWED_CATEGORIES = [
  'Umum',
  'Akademik',
  'Teknologi',
  'Organisasi',
  'Event',
] as const;

let cachedClient: SupabaseClient | null = null;

export function getSupabaseClient(): SupabaseClient {
  if (cachedClient) {
    return cachedClient;
  }

  const rawSupabaseUrl = process.env.SUPABASE_URL?.trim();
  const supabaseKey =
    process.env.SUPABASE_SERVICE_ROLE_KEY?.trim() ||
    process.env.SUPABASE_ANON_KEY?.trim();

  if (!rawSupabaseUrl || !supabaseKey) {
    throw new Error(
      'Konfigurasi server belum lengkap: pastikan SUPABASE_URL dan SUPABASE_SERVICE_ROLE_KEY (atau SUPABASE_ANON_KEY) sudah diset di Environment Variables Vercel.'
    );
  }

  let supabaseUrl = rawSupabaseUrl;
  try {
    const parsed = new URL(rawSupabaseUrl);
    if (parsed.hostname.endsWith('.supabase.co')) {
      supabaseUrl = parsed.origin;
    } else if (parsed.hostname === 'supabase.com') {
      throw new Error(
        'SUPABASE_URL tidak valid: kamu memasukkan URL dashboard supabase.com, seharusnya Project URL berbentuk https://<project-ref>.supabase.co.'
      );
    }
  } catch (err) {
    if (err instanceof Error && err.message.startsWith('SUPABASE_URL tidak valid')) {
      throw err;
    }
    throw new Error(
      'Format SUPABASE_URL tidak valid. Pastikan berbentuk https://<project-ref>.supabase.co.'
    );
  }

  cachedClient = createClient(supabaseUrl, supabaseKey, {
    auth: {
      persistSession: false,
      autoRefreshToken: false,
    },
  });

  return cachedClient;
}

export function applyCors(req: VercelRequest, res: VercelResponse): boolean {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, DELETE, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');

  if (req.method === 'OPTIONS') {
    res.status(204).end();
    return true;
  }
  return false;
}

export function parseJsonBody(req: VercelRequest): Record<string, unknown> {
  if (!req.body) return {};
  if (typeof req.body === 'string') {
    try {
      const parsed = JSON.parse(req.body);
      return typeof parsed === 'object' && parsed !== null
        ? (parsed as Record<string, unknown>)
        : {};
    } catch {
      return {};
    }
  }
  if (typeof req.body === 'object') {
    return req.body as Record<string, unknown>;
  }
  return {};
}

export function normalizeCategory(value: unknown): string {
  if (typeof value !== 'string') return 'Umum';
  const trimmed = value.trim();
  if (!trimmed) return 'Umum';
  return trimmed.slice(0, 40);
}

export function normalizeAuthor(value: unknown): string {
  if (typeof value !== 'string') return 'Mahasiswa';
  const trimmed = value.trim();
  if (!trimmed) return 'Mahasiswa';
  return trimmed.slice(0, 60);
}

export function normalizeUserId(value: unknown): number {
  const num = Number(value);
  if (Number.isInteger(num) && num > 0) {
    return num;
  }
  return 1;
}

export function sendError(res: VercelResponse, status: number, message: string): void {
  res.status(status).json({ error: message });
}
