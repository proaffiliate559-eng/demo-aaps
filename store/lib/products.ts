// Client-safe product types and helpers. Product data lives in lib/db.ts (server only).
export type Category = "women" | "men" | "knitwear" | "outerwear";
export const BADGES = ["New", "Bestseller", "Sale"] as const;
export type Badge = (typeof BADGES)[number];

export type Product = {
  slug: string;
  name: string;
  price: number;
  compareAt?: number;
  category: Category;
  colors: { name: string; hex: string }[];
  sizes: string[];
  image?: string; // URL or /path — a tonal placeholder is shown when missing
  tone: string; // placeholder background tone
  badge?: Badge;
  description: string;
  details: string[];
  fabric: string;
  createdAt: string;
};

export const CATEGORIES: { id: Category; label: string; blurb: string; tone: string }[] = [
  { id: "women", label: "Women", blurb: "Tailoring & essentials", tone: "#E8E1D6" },
  { id: "men", label: "Men", blurb: "Shirts, trousers, layers", tone: "#D9D2C6" },
  { id: "knitwear", label: "Knitwear", blurb: "Merino & cashmere", tone: "#E3D8C8" },
  { id: "outerwear", label: "Outerwear", blurb: "Coats built to last", tone: "#CFC3B2" },
];

export function isCategory(v: unknown): v is Category {
  return CATEGORIES.some((c) => c.id === v);
}

export function formatPrice(n: number) {
  return "₹" + n.toLocaleString("en-IN");
}
