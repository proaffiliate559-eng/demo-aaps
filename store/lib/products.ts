export type Category = "women" | "men" | "knitwear" | "outerwear";

export type Product = {
  slug: string;
  name: string;
  price: number;
  compareAt?: number;
  category: Category;
  colors: { name: string; hex: string }[];
  sizes: string[];
  image?: string; // path in /public/images — optional, a tonal placeholder is shown otherwise
  tone: string; // placeholder background tone
  badge?: "New" | "Bestseller" | "Sale";
  description: string;
  details: string[];
  fabric: string;
};

export const CATEGORIES: { id: Category; label: string; blurb: string; tone: string }[] = [
  { id: "women", label: "Women", blurb: "Tailoring & essentials", tone: "#E8E1D6" },
  { id: "men", label: "Men", blurb: "Shirts, trousers, layers", tone: "#D9D2C6" },
  { id: "knitwear", label: "Knitwear", blurb: "Merino & cashmere", tone: "#E3D8C8" },
  { id: "outerwear", label: "Outerwear", blurb: "Coats built to last", tone: "#CFC3B2" },
];

const SIZES = ["XS", "S", "M", "L", "XL"];

export const PRODUCTS: Product[] = [
  {
    slug: "camel-wool-overcoat",
    name: "Camel Wool Overcoat",
    price: 14990,
    category: "outerwear",
    colors: [{ name: "Camel", hex: "#B98B5E" }, { name: "Charcoal", hex: "#3C3B39" }],
    sizes: SIZES,
    image: "/images/coat.jpg",
    tone: "#E7DCCB",
    badge: "Bestseller",
    description: "A single-breasted overcoat cut from Italian wool blend, with a softly structured shoulder and a length that sits just below the knee.",
    details: ["Notch lapel, three-button front", "Fully lined in cupro", "Two flap pockets, one inner pocket"],
    fabric: "70% wool, 30% polyamide. Dry clean only.",
  },
  {
    slug: "poplin-relaxed-shirt",
    name: "Relaxed Poplin Shirt",
    price: 3490,
    category: "men",
    colors: [{ name: "White", hex: "#F6F4EF" }, { name: "Sky", hex: "#C9D6E3" }],
    sizes: SIZES,
    image: "/images/shirt.jpg",
    tone: "#EFEBE4",
    badge: "New",
    description: "Crisp organic cotton poplin in a relaxed, slightly dropped-shoulder fit. Wear it buttoned, open, or tucked.",
    details: ["Point collar", "Single chest pocket", "Curved hem"],
    fabric: "100% organic cotton. Machine wash cold.",
  },
  {
    slug: "tailored-wide-trouser",
    name: "Tailored Wide Trouser",
    price: 4990,
    category: "women",
    colors: [{ name: "Black", hex: "#1B1B1B" }, { name: "Taupe", hex: "#A8998A" }],
    sizes: SIZES,
    image: "/images/trousers.jpg",
    tone: "#E2DDD6",
    description: "High-rise trousers with a pressed crease and a fluid wide leg that falls cleanly to the floor.",
    details: ["Hook-and-bar closure", "Side slip pockets", "Pressed front crease"],
    fabric: "64% polyester, 33% viscose, 3% elastane. Machine wash gentle.",
  },
  {
    slug: "merino-cable-knit",
    name: "Merino Cable Knit",
    price: 5990,
    compareAt: 7490,
    category: "knitwear",
    colors: [{ name: "Oatmeal", hex: "#D8CBB6" }, { name: "Ecru", hex: "#EFE7DA" }],
    sizes: SIZES,
    image: "/images/sweater.jpg",
    tone: "#E9E0D2",
    badge: "Sale",
    description: "A heritage cable knit in extra-fine merino. Warm without the bulk, soft enough to wear next to skin.",
    details: ["Crew neck", "Ribbed cuffs and hem", "Relaxed fit"],
    fabric: "100% extra-fine merino wool. Hand wash cold.",
  },
  {
    slug: "linen-blazer",
    name: "Unstructured Linen Blazer",
    price: 8990,
    category: "women",
    colors: [{ name: "Sand", hex: "#D6C6AE" }, { name: "Ivory", hex: "#F1ECE2" }],
    sizes: SIZES,
    image: "/images/hero.jpg",
    tone: "#E5DACA",
    badge: "New",
    description: "An easy, unlined blazer in washed European linen — the one jacket that goes with everything.",
    details: ["Single-breasted, two buttons", "Patch pockets", "Unlined for breathability"],
    fabric: "100% European linen. Dry clean recommended.",
  },
  {
    slug: "cashmere-crew",
    name: "Cashmere Crew Neck",
    price: 9490,
    category: "knitwear",
    colors: [{ name: "Grey Melange", hex: "#A9A6A1" }, { name: "Navy", hex: "#283041" }],
    sizes: SIZES,
    tone: "#DEDAD3",
    description: "Grade-A Mongolian cashmere in a timeless crew neck. Lightweight, warm and made to last for seasons.",
    details: ["Fine-gauge knit", "Fully fashioned", "Regular fit"],
    fabric: "100% cashmere. Hand wash cold, dry flat.",
  },
  {
    slug: "pleated-chino",
    name: "Single-Pleat Chino",
    price: 3990,
    category: "men",
    colors: [{ name: "Stone", hex: "#CBBFA9" }, { name: "Olive", hex: "#6B6A4E" }],
    sizes: ["28", "30", "32", "34", "36"],
    tone: "#E4DDD1",
    description: "Brushed cotton twill chino with a single front pleat and a gently tapered leg.",
    details: ["Single pleat", "Button-through back pockets", "Tapered leg"],
    fabric: "98% cotton, 2% elastane. Machine wash cold.",
  },
  {
    slug: "wool-car-coat",
    name: "Short Wool Car Coat",
    price: 11990,
    compareAt: 13990,
    category: "outerwear",
    colors: [{ name: "Black", hex: "#1D1C1B" }, { name: "Chocolate", hex: "#4D3A2C" }],
    sizes: SIZES,
    tone: "#D6CDBF",
    badge: "Sale",
    description: "A clean, hip-length car coat with concealed placket — sharp over tailoring, easy over knitwear.",
    details: ["Concealed button placket", "Welt pockets", "Half-lined"],
    fabric: "80% wool, 20% polyamide. Dry clean only.",
  },
];

export function getProduct(slug: string) {
  return PRODUCTS.find((p) => p.slug === slug);
}

export function formatPrice(n: number) {
  return "₹" + n.toLocaleString("en-IN");
}
