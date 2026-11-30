"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";

export function SortSelect({ value }: { value: string }) {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  return (
    <label className="flex items-center gap-2 text-sm">
      <span className="text-stone">Sort</span>
      <select
        value={value}
        onChange={(e) => {
          const q = new URLSearchParams(params.toString());
          if (e.target.value === "featured") q.delete("sort"); else q.set("sort", e.target.value);
          router.push(`${pathname}${q.size ? `?${q}` : ""}`);
        }}
        className="cursor-pointer bg-transparent py-1 font-medium outline-none"
      >
        <option value="featured">Featured</option>
        <option value="new">Newest</option>
        <option value="price-asc">Price: low to high</option>
        <option value="price-desc">Price: high to low</option>
      </select>
    </label>
  );
}
