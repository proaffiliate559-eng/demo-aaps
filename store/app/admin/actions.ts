"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { revalidatePath } from "next/cache";
import { COOKIE, createSession, safeEqual, verifySession } from "@/lib/auth";
import { addProduct, deleteProduct, saveImage } from "@/lib/db";
import { BADGES, isCategory, type Badge, type Product } from "@/lib/products";

async function requireAdmin() {
  if (!(await verifySession((await cookies()).get(COOKIE)?.value))) redirect("/admin/login");
}

export async function login(_: unknown, form: FormData) {
  const expected = process.env.ADMIN_PASSWORD;
  if (!expected) return { error: "Admin is turned off. Set ADMIN_PASSWORD in .env.local and restart." };
  const given = String(form.get("password") ?? "");
  await new Promise((r) => setTimeout(r, 400)); // slows down password guessing
  if (!safeEqual(given, expected)) return { error: "Wrong password." };
  const s = await createSession();
  (await cookies()).set(COOKIE, s.value, { httpOnly: true, sameSite: "lax", secure: process.env.NODE_ENV === "production", path: "/", maxAge: s.maxAge });
  redirect("/admin");
}

export async function logout() {
  (await cookies()).delete(COOKIE);
  redirect("/admin/login");
}

export async function removeProduct(form: FormData) {
  await requireAdmin();
  const slug = String(form.get("slug") ?? "");
  try {
    await deleteProduct(slug);
  } catch {
    redirect("/admin");
  }
  revalidatePath("/", "layout");
  redirect("/admin?deleted=1");
}

const TONES = ["#E8E1D6", "#E2DDD6", "#E9E0D2", "#DEDAD3", "#E4DDD1", "#D6CDBF"];

function slugify(s: string) {
  return s.toLowerCase().normalize("NFKD").replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "").slice(0, 60) || "product";
}
const lines = (v: FormDataEntryValue | null) => String(v ?? "").split(/\r?\n/).map((s) => s.trim()).filter(Boolean);

export type FormState = { error?: string; values?: Record<string, string> };

export async function createProduct(_: FormState, form: FormData): Promise<FormState> {
  await requireAdmin();
  const values = Object.fromEntries([...form.entries()].filter(([, v]) => typeof v === "string")) as Record<string, string>;
  const fail = (error: string) => ({ error, values });

  const name = values.name?.trim();
  const price = Number(values.price);
  const compareAt = values.compareAt ? Number(values.compareAt) : undefined;
  const category = values.category;
  const badge = values.badge || undefined;
  const sizes = String(values.sizes ?? "").split(",").map((s) => s.trim()).filter(Boolean);
  const colors = lines(values.colors).map((l) => {
    const [n, hex] = l.split(/[:,]/).map((s) => s.trim());
    return { name: n, hex: /^#[0-9a-f]{6}$/i.test(hex ?? "") ? hex : "#CCCCCC" };
  });

  if (!name || name.length > 80) return fail("Please enter a product name (max 80 characters).");
  if (!Number.isFinite(price) || price <= 0) return fail("Please enter a valid price.");
  if (compareAt !== undefined && (!Number.isFinite(compareAt) || compareAt <= price)) return fail("Old price (MRP) must be higher than the selling price.");
  if (!isCategory(category)) return fail("Please choose a category.");
  if (badge && !BADGES.includes(badge as Badge)) return fail("Invalid badge.");
  if (sizes.length === 0) return fail("Add at least one size, e.g. S, M, L.");
  if (colors.length === 0) return fail("Add at least one colour, e.g. Black: #111111");
  if (!values.description?.trim()) return fail("Please add a short description.");

  const slug = `${slugify(name)}-${Math.random().toString(36).slice(2, 6)}`;
  let image: string | undefined;
  const file = form.get("image");
  if (file instanceof File && file.size > 0) {
    if (file.size > 5 * 1024 * 1024) return fail("Image is too large (max 5 MB).");
    try {
      image = await saveImage(file, slug);
    } catch (e) {
      return fail((e as Error).message);
    }
  }

  const product: Product = {
    slug, name, price: Math.round(price), compareAt: compareAt ? Math.round(compareAt) : undefined, category,
    colors, sizes, image, tone: TONES[Math.floor(Math.random() * TONES.length)], badge: badge as Badge | undefined,
    description: values.description.trim(), details: lines(values.details), fabric: values.fabric?.trim() ?? "",
    createdAt: new Date().toISOString(),
  };
  try {
    await addProduct(product);
  } catch (e) {
    return fail((e as Error).message);
  }
  revalidatePath("/", "layout");
  redirect("/admin?added=1");
}
