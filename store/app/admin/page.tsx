import Link from "next/link";
import { Plus } from "lucide-react";
import { canSave, listProducts, usingSupabase } from "@/lib/db";
import { CATEGORIES, formatPrice } from "@/lib/products";
import { ProductImage } from "@/components/ProductImage";
import { DeleteButton } from "@/components/admin/DeleteButton";
import { logout } from "./actions";

export const dynamic = "force-dynamic";

export default async function Admin({ searchParams }: { searchParams: Promise<{ added?: string; deleted?: string }> }) {
  const sp = await searchParams;
  const products = await listProducts();
  return (
    <>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="caps text-accent">Admin</p>
          <h1 className="mt-2 font-serif text-5xl">Products</h1>
          <p className="mt-2 text-sm text-stone">{products.length} products · Saved in {usingSupabase ? "Supabase" : "local file (data/products.json)"}</p>
        </div>
        <div className="flex gap-3">
          <form action={logout}><button className="btn btn-outline">Log out</button></form>
          <Link href="/admin/new" className="btn btn-dark"><Plus size={16} /> Add product</Link>
        </div>
      </div>

      {!canSave && (
        <p role="status" className="mt-6 border border-sale/30 bg-sale/5 px-4 py-3 text-sm text-sale">
          This site is running without a database, so adding and deleting products is turned off here.
          Connect Supabase (see store/README.md) to turn it on.
        </p>
      )}
      {sp.added && <p role="status" className="mt-6 bg-sand px-4 py-3 text-sm">Product added. It is now live in the shop.</p>}
      {sp.deleted && <p role="status" className="mt-6 bg-sand px-4 py-3 text-sm">Product deleted.</p>}

      {products.length === 0 ? (
        <div className="mt-10 border border-dashed border-line p-16 text-center">
          <p className="font-serif text-2xl">No products yet</p>
          <Link href="/admin/new" className="btn btn-dark mt-6">Add your first product</Link>
        </div>
      ) : (
        <ul className="mt-10 divide-y divide-line border-y border-line">
          {products.map((p) => (
            <li key={p.slug} className="flex items-center gap-4 py-4">
              <ProductImage product={p} className="aspect-[3/4] w-14 shrink-0" />
              <div className="min-w-0 flex-1">
                <Link href={`/product/${p.slug}`} className="block truncate hover:underline">{p.name}</Link>
                <p className="text-sm text-stone">
                  {CATEGORIES.find((c) => c.id === p.category)?.label} · {p.sizes.join(", ")}{p.badge ? ` · ${p.badge}` : ""}
                </p>
              </div>
              <div className="hidden text-right sm:block">
                <div>{formatPrice(p.price)}</div>
                {p.compareAt && <div className="text-xs text-stone line-through">{formatPrice(p.compareAt)}</div>}
              </div>
              <DeleteButton slug={p.slug} name={p.name} />
            </li>
          ))}
        </ul>
      )}
    </>
  );
}
