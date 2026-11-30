import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { PRODUCTS, getProduct, formatPrice } from "@/lib/products";
import { ProductImage } from "@/components/ProductImage";
import { ProductCard } from "@/components/ProductCard";
import { AddToCart } from "@/components/AddToCart";

type P = Promise<{ slug: string }>;

export function generateStaticParams() {
  return PRODUCTS.map((p) => ({ slug: p.slug }));
}

export async function generateMetadata({ params }: { params: P }): Promise<Metadata> {
  const p = getProduct((await params).slug);
  return p ? { title: p.name, description: p.description } : {};
}

export default async function ProductPage({ params }: { params: P }) {
  const product = getProduct((await params).slug);
  if (!product) notFound();
  const related = PRODUCTS.filter((p) => p.slug !== product.slug && p.category === product.category)
    .concat(PRODUCTS.filter((p) => p.category !== product.category))
    .slice(0, 4);

  return (
    <div className="mx-auto max-w-[1440px] px-4 md:px-10">
      <nav className="py-6 text-xs text-stone">
        <Link href="/" className="hover:text-ink">Home</Link> / <Link href={`/shop?category=${product.category}`} className="capitalize hover:text-ink">{product.category}</Link> / <span className="text-ink">{product.name}</span>
      </nav>

      <div className="grid gap-10 lg:grid-cols-[1.3fr_1fr] lg:gap-16">
        <div className="grid grid-cols-2 gap-2 md:gap-3">
          <ProductImage product={product} priority className="col-span-2 aspect-[3/4] md:col-span-1" />
          <ProductImage product={{ ...product, image: undefined, tone: product.colors[0].hex + "33" }} className="hidden aspect-[3/4] md:block" />
          <ProductImage product={{ ...product, image: undefined }} className="hidden aspect-[3/4] md:block" />
          <ProductImage product={{ ...product, image: undefined, tone: "#E8E1D6" }} className="hidden aspect-[3/4] md:block" />
        </div>

        <div className="lg:sticky lg:top-32 lg:self-start">
          {product.badge && <p className={`caps ${product.badge === "Sale" ? "text-sale" : "text-accent"}`}>{product.badge}</p>}
          <h1 className="mt-2 font-serif text-4xl md:text-5xl">{product.name}</h1>
          <div className="mt-4 flex items-baseline gap-3 text-xl">
            <span className={product.compareAt ? "text-sale" : ""}>{formatPrice(product.price)}</span>
            {product.compareAt && <span className="text-base text-stone line-through">{formatPrice(product.compareAt)}</span>}
          </div>
          <p className="mt-1 text-xs text-stone">Inclusive of all taxes</p>
          <p className="mt-6 text-[15px] leading-relaxed text-stone">{product.description}</p>

          <AddToCart product={product} />

          <div className="mt-10 divide-y divide-line border-y border-line">
            {[
              { t: "Details", body: <ul className="list-disc space-y-1 pl-5">{product.details.map((d) => <li key={d}>{d}</li>)}</ul> },
              { t: "Fabric & care", body: <p>{product.fabric}</p> },
              { t: "Shipping & returns", body: <p>Free shipping on orders above ₹2,999. Delivered in 3–6 working days. Free exchanges and returns within 15 days.</p> },
            ].map((s, i) => (
              <details key={s.t} open={i === 0} className="group py-5">
                <summary className="caps flex cursor-pointer list-none items-center justify-between">
                  {s.t}<span className="text-lg font-light transition-transform group-open:rotate-45">+</span>
                </summary>
                <div className="mt-4 text-[15px] text-stone">{s.body}</div>
              </details>
            ))}
          </div>
        </div>
      </div>

      <section className="mt-24">
        <h2 className="font-serif text-4xl">You may also like</h2>
        <div className="mt-8 grid grid-cols-2 gap-x-3 gap-y-10 md:grid-cols-4 md:gap-x-5">
          {related.map((p) => <ProductCard key={p.slug} product={p} />)}
        </div>
      </section>
    </div>
  );
}
