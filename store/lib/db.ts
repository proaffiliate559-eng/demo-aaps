import "server-only";
import { promises as fs } from "node:fs";
import path from "node:path";
import type { Product } from "./products";

/**
 * Product storage.
 * - If SUPABASE_URL and SUPABASE_SERVICE_ROLE_KEY are set, products and images live in Supabase
 *   (works on Vercel). Run supabase/schema.sql once in the Supabase SQL editor.
 * - Otherwise they are stored in data/products.json and data/uploads/ (good for your own computer or a VPS).
 */
const SB_URL = process.env.SUPABASE_URL?.replace(/\/$/, "");
const SB_KEY = process.env.SUPABASE_SERVICE_ROLE_KEY;
export const usingSupabase = Boolean(SB_URL && SB_KEY);
// Vercel's file system is read-only, so without Supabase the admin can view but not change products there.
export const canSave = usingSupabase || !process.env.VERCEL;
const READ_ONLY_MSG = "Saving is not available on this hosting yet. Connect Supabase (see README) to add or delete products.";
const BUCKET = "product-images";

const DATA_DIR = path.join(process.cwd(), "data");
const FILE = path.join(DATA_DIR, "products.json");
export const UPLOAD_DIR = path.join(DATA_DIR, "uploads");

// ---------- Supabase (REST, no extra dependency) ----------
type Row = {
  slug: string; name: string; price: number; compare_at: number | null; category: string;
  colors: Product["colors"]; sizes: string[]; image: string | null; tone: string; badge: string | null;
  description: string; details: string[]; fabric: string; created_at: string;
};
const toProduct = (r: Row): Product => ({
  slug: r.slug, name: r.name, price: r.price, compareAt: r.compare_at ?? undefined, category: r.category as Product["category"],
  colors: r.colors, sizes: r.sizes, image: r.image ?? undefined, tone: r.tone, badge: (r.badge ?? undefined) as Product["badge"],
  description: r.description, details: r.details, fabric: r.fabric, createdAt: r.created_at,
});
const toRow = (p: Product): Row => ({
  slug: p.slug, name: p.name, price: p.price, compare_at: p.compareAt ?? null, category: p.category, colors: p.colors,
  sizes: p.sizes, image: p.image ?? null, tone: p.tone, badge: p.badge ?? null, description: p.description,
  details: p.details, fabric: p.fabric, created_at: p.createdAt,
});

async function sb(pathname: string, init: RequestInit = {}) {
  const res = await fetch(`${SB_URL}${pathname}`, {
    ...init,
    cache: "no-store",
    headers: { apikey: SB_KEY!, Authorization: `Bearer ${SB_KEY}`, ...(init.headers ?? {}) },
  });
  if (!res.ok) throw new Error(`Supabase ${res.status}: ${await res.text()}`);
  return res;
}

// ---------- Local JSON file ----------
async function readFile(): Promise<Product[]> {
  try {
    return JSON.parse(await fs.readFile(FILE, "utf8"));
  } catch (e) {
    if ((e as NodeJS.ErrnoException).code === "ENOENT") return [];
    throw e;
  }
}
let writeQueue: Promise<unknown> = Promise.resolve();
function writeFile(list: Product[]) {
  // Serialise writes so two admin actions at once cannot corrupt the file.
  const job = writeQueue.then(async () => {
    await fs.mkdir(DATA_DIR, { recursive: true });
    const tmp = FILE + ".tmp";
    await fs.writeFile(tmp, JSON.stringify(list, null, 2) + "\n");
    await fs.rename(tmp, FILE);
  });
  writeQueue = job.catch(() => {});
  return job;
}

// ---------- Public API ----------
export async function listProducts(): Promise<Product[]> {
  const list = usingSupabase
    ? ((await (await sb("/rest/v1/products?select=*")).json()) as Row[]).map(toProduct)
    : await readFile();
  return list.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
}

export async function getProduct(slug: string): Promise<Product | undefined> {
  if (usingSupabase) {
    const rows = (await (await sb(`/rest/v1/products?select=*&slug=eq.${encodeURIComponent(slug)}`)).json()) as Row[];
    return rows[0] ? toProduct(rows[0]) : undefined;
  }
  return (await readFile()).find((p) => p.slug === slug);
}

export async function addProduct(p: Product) {
  if (!canSave) throw new Error(READ_ONLY_MSG);
  if (usingSupabase) {
    await sb("/rest/v1/products", { method: "POST", headers: { "Content-Type": "application/json", Prefer: "return=minimal" }, body: JSON.stringify(toRow(p)) });
    return;
  }
  const list = await readFile();
  if (list.some((x) => x.slug === p.slug)) throw new Error("A product with this URL already exists");
  await writeFile([p, ...list]);
}

export async function deleteProduct(slug: string) {
  if (!canSave) throw new Error(READ_ONLY_MSG);
  const existing = await getProduct(slug);
  if (!existing) return;
  if (usingSupabase) {
    await sb(`/rest/v1/products?slug=eq.${encodeURIComponent(slug)}`, { method: "DELETE" });
  } else {
    await writeFile((await readFile()).filter((p) => p.slug !== slug));
  }
  await removeImage(existing.image);
}

// ---------- Images ----------
export async function saveImage(file: File, baseName: string): Promise<string> {
  if (!canSave) throw new Error(READ_ONLY_MSG);
  const ext = { "image/jpeg": "jpg", "image/png": "png", "image/webp": "webp" }[file.type];
  if (!ext) throw new Error("Image must be JPG, PNG or WEBP");
  const name = `${baseName}-${Date.now()}.${ext}`;
  const bytes = Buffer.from(await file.arrayBuffer());
  if (usingSupabase) {
    await sb(`/storage/v1/object/${BUCKET}/${name}`, { method: "POST", headers: { "Content-Type": file.type, "x-upsert": "true" }, body: bytes });
    return `${SB_URL}/storage/v1/object/public/${BUCKET}/${name}`;
  }
  await fs.mkdir(UPLOAD_DIR, { recursive: true });
  await fs.writeFile(path.join(UPLOAD_DIR, name), bytes);
  return `/api/uploads/${name}`;
}

async function removeImage(url?: string) {
  if (!url) return;
  try {
    if (usingSupabase && url.startsWith(`${SB_URL}/storage/v1/object/public/${BUCKET}/`)) {
      const name = url.split("/").pop()!;
      await sb(`/storage/v1/object/${BUCKET}/${name}`, { method: "DELETE" });
    } else if (url.startsWith("/api/uploads/")) {
      await fs.unlink(path.join(UPLOAD_DIR, path.basename(url)));
    }
  } catch {
    // Image already gone — nothing to do.
  }
}
