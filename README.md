# Artikel Kampus — Android Compose + Vercel REST API + Supabase

Aplikasi mobile Android (**Kotlin & Jetpack Compose**) untuk mengelola artikel kampus dengan arsitektur **MVVM + Repository + Retrofit + kotlinx.serialization**, terhubung ke **REST API Serverless di Vercel (Node.js/TypeScript)** dan database **PostgreSQL di Supabase**.

Dibuat untuk memenuhi **Tugas Project Pertemuan 12 — REST API, HTTP, JSON, Serialization, & Network State** (Pemrograman Mobile, Informatika UMSIDA).

- **Live Backend API (Vercel)**: https://artikel-kampus-backend.vercel.app/api
- **Health Check Endpoint**: https://artikel-kampus-backend.vercel.app/api/health
- **Daftar Artikel Endpoint**: https://artikel-kampus-backend.vercel.app/api/posts

---

## Arsitektur Sistem

```
Android App (Jetpack Compose)
   │  UI Layer (PostScreen + Material 3)
   │  ViewModel (StateFlow: Loading / Success / Error)
   │  Repository (try-catch IOException & HttpException)
   │  Retrofit + OkHttp + kotlinx.serialization (@Serializable & @SerialName)
   ▼  HTTPS (JSON)
Vercel Serverless REST API (backend/api/*)
   │  GET /api/health
   │  GET /api/posts?q=&category=&userId=&_limit=
   │  GET /api/posts/:id
   │  POST /api/posts
   │  PUT /api/posts/:id
   │  DELETE /api/posts/:id
   ▼  @supabase/supabase-js
Supabase PostgreSQL Database (public.posts)
```

---

## Fitur Utama

- **CRUD Lengkap** (Create, Read, Update, Delete) artikel kampus secara *real-time* ke database Supabase melalui backend Vercel.
- **Pencarian & Filter Kategori via Query Parameter** (`GET /api/posts?q=...&category=...`).
- **Network State Management (`sealed interface PostUiState`)**:
  - `Loading` — indikator loading saat mengambil data dari server.
  - `Success` — daftar artikel dalam kartu Material 3 + **Empty State** ketika data kosong.
  - `Error` — tampilan pesan error yang ramah pengguna + tombol **Coba Lagi (Retry)** (termasuk saat mode pesawat / offline).
- **Pull-to-Refresh**, dialog baca detail artikel, dialog form Tambah/Ubah artikel, serta konfirmasi sebelum menghapus.

---

## Struktur Folder

```
.
├── ArtikelKampus/      # Project Android (Kotlin, Jetpack Compose, Retrofit)
├── backend/            # REST API Serverless untuk Vercel (TypeScript)
├── supabase/
│   └── schema.sql      # Script pembuatan tabel, trigger, RLS, & data seed Supabase
└── README.md
```

---

## Panduan Setup & Deployment

### 1. Setup Database Supabase
1. Buat project baru di [Supabase](https://supabase.com/).
2. Buka menu **SQL Editor** → salin dan jalankan seluruh isi file [`supabase/schema.sql`](supabase/schema.sql).
3. Buka **Project Settings → API** dan catat:
   - **Project URL** (`SUPABASE_URL`)
   - **service_role secret key** (`SUPABASE_SERVICE_ROLE_KEY`)

### 2. Deploy Backend ke Vercel
1. Deploy folder `backend/` ke [Vercel](https://vercel.com/) (bisa lewat Dashboard Import GitHub dengan **Root Directory = `backend`**, atau lewat CLI `npx vercel --prod` di folder `backend/`).
2. Tambahkan Environment Variables di Vercel Project Settings:
   - `SUPABASE_URL` = URL project Supabase Anda
   - `SUPABASE_SERVICE_ROLE_KEY` = Service Role Key Supabase Anda
3. Uji endpoint kesehatan:
   ```
   GET https://artikel-kampus-backend.vercel.app/api/health
   GET https://artikel-kampus-backend.vercel.app/api/posts
   ```

### 3. Konfigurasi & Jalankan Aplikasi Android
1. Buka folder `ArtikelKampus/` di **Android Studio**.
2. Pastikan `API_BASE_URL` di `ArtikelKampus/app/build.gradle.kts` mengarah ke URL Vercel Anda (diakhiri `/api/`):
   ```kotlin
   buildConfigField(
       "String",
       "API_BASE_URL",
       "\"https://artikel-kampus-backend.vercel.app/api/\""
   )
   ```
3. Sync Gradle dan jalankan aplikasi pada Emulator atau perangkat Android.

---

## Daftar Endpoint REST API

| Method | Endpoint | Keterangan | Status Sukses |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Cek status API & koneksi Supabase | `200 OK` |
| `GET` | `/api/posts` | Ambil daftar artikel (`?q=`, `?category=`, `?userId=`, `&_limit=`) | `200 OK` |
| `GET` | `/api/posts/:id` | Ambil detail 1 artikel berdasarkan ID | `200 OK` |
| `POST` | `/api/posts` | Tambah artikel baru | `201 Created` |
| `PUT` | `/api/posts/:id` | Perbarui artikel berdasarkan ID | `200 OK` |
| `DELETE` | `/api/posts/:id` | Hapus artikel berdasarkan ID | `204 No Content` |
