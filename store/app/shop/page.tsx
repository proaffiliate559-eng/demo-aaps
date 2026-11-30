import type { Metadata } from "next";
import Link from "next/link";
import { CATEGORIES, PRODUCTS, type Category } from "@/lib/products";
import { ProductCard } from "@/components/ProductCard";
import { SortSelect } from "@/components/SortSelect";

export const metadata: Metadata = { title: "Shop" };

type SP = Promise<{ category?: string; sort?: string }>;

export default async function Shop({ searchParams }: { searchParams: SP }) {
  const { category, sort = "featured" } = await searchParams;
  const active = CATEGORIES.find((c) => c.id === category);
  let items = active ? PRODUCTS.filter((p) => p.category === (active.id as Category)) : [...PRODUCTS];
  if (sort === "price-asc") items.sort((a, b) => a.price - b.price);
  if (sort === "price-desc") items.sort((a, b) => b.price - a.price);
  if (sort === "new") items = [...items.filter((p) => p.badge === "New"), ...items.filter((p) => p.badge !== "New")];

  const chip = (id: string | undefined, label: string) => {
    const on = (id ?? "") === (active?.id ?? "");
    const qs = new URLSearchParams();
    if (id) qs.set("category", id);
    if (sort !== "featured") qs.set("sort", sort);
    return (
      <Link key={label} href={`/shop${qs.size ? `?${qs}` : ""}`} aria-current={on ? "page" : undefined}
        className={`caps whitespace-nowrap border px-4 py-2.5 transition-colors ${on ? "border-ink bg-ink text-ivory" : "border-line hover:border-ink"}`}>
        {label}
      </Link>
    );
  };

  return (
    <div className="mx-auto max-w-[1440px] px-4 md:px-10">
      <div className="py-12 md:py-16">
        <nav className="text-xs text-stone"><Link href="/" className="hover:text-ink">Home</Link> / <span className="text-ink">{active?.label ?? "Shop all"}</span></nav>
        <h1 className="mt-4 font-serif text-5xl font-light md:text-7xl">{active?.label ?? "Shop all"}</h1>
        <p className="mt-3 text-stone">{active?.blurb ?? "Every piece in the collection, made in natural fabrics."}</p>
      </div>

      <div className="flex flex-col gap-4 border-y border-line py-4 md:flex-row md:items-center md:justify-between">
        <div className="-mx-4 flex gap-2 overflow-x-auto px-4 md:mx-0 md:px-0">
          {chip(undefined, "All")}
          {CATEGORIES.map((c) => chip(c.id, c.label))}
        </div>
        <div className="flex items-center justify-between gap-6 md:justify-end">
          <span className="text-sm text-stone">{items.length} products</span>
          <SortSelect value={sort} />
        </div>
      </div>

      <div className="mt-10 grid grid-cols-2 gap-x-3 gap-y-12 md:grid-cols-3 md:gap-x-5 xl:grid-cols-4">
        {items.map((p) => <ProductCard key={p.slug} product={p} />)}
      </div>
    </div>
  );
}
