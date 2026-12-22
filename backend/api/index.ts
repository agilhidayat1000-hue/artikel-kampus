import type { VercelRequest, VercelResponse } from '@vercel/node';
import { applyCors } from '../lib/supabase.js';

export default function handler(req: VercelRequest, res: VercelResponse): void {
  if (applyCors(req, res)) return;

  res.status(200).json({
    service: 'Artikel Kampus REST API',
    runtime: 'Vercel Serverless Functions',
    database: 'Supabase PostgreSQL',
    endpoints: {
      health: 'GET /api/health',
      listPosts: 'GET /api/posts?q=&category=&userId=&_limit=50',
      getPost: 'GET /api/posts/:id',
      createPost: 'POST /api/posts',
      updatePost: 'PUT /api/posts/:id',
      deletePost: 'DELETE /api/posts/:id',
    },
  });
}
