import Link from "next/link";
import { formatPrice, type Product } from "@/lib/products";
import { ProductImage } from "./ProductImage";

export function ProductCard({ product }: { product: Product }) {
  return (
    <Link href={`/product/${product.slug}`} className="group block">
      <div className="relative">
        <ProductImage product={product} className="aspect-[3/4]" />
        {product.badge && (
          <span className={`caps absolute left-3 top-3 bg-ivory px-2.5 py-1 text-[10px] ${product.badge === "Sale" ? "text-sale" : ""}`}>
            {product.badge}
          </span>
        )}
        <span className="caps absolute inset-x-3 bottom-3 translate-y-2 bg-ivory/95 py-3 text-center text-[11px] opacity-0 transition-all duration-300 group-hover:translate-y-0 group-hover:opacity-100">
          Quick view
        </span>
      </div>
      <div className="mt-4 flex items-start justify-between gap-3">
        <div>
          <h3 className="text-[15px]">{product.name}</h3>
          <div className="mt-2 flex gap-1.5">
            {product.colors.map((c) => (
              <span key={c.name} title={c.name} className="h-3 w-3 rounded-full border border-line" style={{ background: c.hex }} />
            ))}
          </div>
        </div>
        <div className="text-right text-[15px]">
          <div className={product.compareAt ? "text-sale" : ""}>{formatPrice(product.price)}</div>
          {product.compareAt && <div className="text-xs text-stone line-through">{formatPrice(product.compareAt)}</div>}
        </div>
      </div>
    </Link>
  );
}
