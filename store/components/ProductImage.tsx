"use client";

import { useEffect, useRef, useState } from "react";
import type { Product } from "@/lib/products";

type ImageProduct = Pick<Product, "name" | "image" | "tone" | "colors">;

export function ProductImage({ product, className = "", priority = false }: { product: ImageProduct; className?: string; priority?: boolean }) {
  const [failed, setFailed] = useState(false);
  const ref = useRef<HTMLImageElement>(null);
  // onError can fire before hydration, so also check the element once mounted.
  useEffect(() => {
    const img = ref.current;
    if (img && img.complete && img.naturalWidth === 0) setFailed(true);
  }, []);
  const showImg = product.image && !failed;
  return (
    <div className={`@container relative overflow-hidden ${className}`} style={{ background: product.tone }}>
      {showImg ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img
          ref={ref}
          src={product.image}
          alt={product.name}
          loading={priority ? "eager" : "lazy"}
          onError={() => setFailed(true)}
          className="absolute inset-0 h-full w-full object-cover text-[0px] transition-transform duration-700 group-hover:scale-[1.03]"
        />
      ) : (
        <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 text-center">
          <span className="font-serif text-3xl font-light text-ink/25 @[10rem]:text-5xl">{product.name.charAt(0)}</span>
          <span className="caps hidden text-[10px] text-ink/35 @[10rem]:block">{product.colors[0]?.name}</span>
        </div>
      )}
    </div>
  );
}
