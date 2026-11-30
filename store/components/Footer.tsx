import Link from "next/link";
import { BRAND } from "@/lib/brand";
import { Newsletter } from "./Newsletter";

export function Footer() {
  return (
    <footer className="mt-24 bg-ink text-ivory">
      <div className="mx-auto grid max-w-[1440px] gap-12 px-4 py-16 md:grid-cols-[1.4fr_1fr_1fr_1fr] md:px-10">
        <div>
          <div className="font-serif text-3xl tracking-[0.08em]">{BRAND.name}</div>
          <p className="mt-4 max-w-xs text-sm text-ivory/60">{BRAND.tagline} Considered clothing in natural fabrics, designed to be kept.</p>
          <div className="mt-8 max-w-sm"><Newsletter dark /></div>
        </div>
        {[
          { h: "Shop", l: [["All products", "/shop"], ["Women", "/shop?category=women"], ["Men", "/shop?category=men"], ["Knitwear", "/shop?category=knitwear"]] },
          { h: "Help", l: [["Shipping", "#"], ["Returns & exchanges", "#"], ["Size guide", "#"], ["Contact", `mailto:${BRAND.email}`]] },
          { h: "About", l: [["Our story", "#"], ["Fabrics & care", "#"], ["Instagram", "#"], ["Privacy", "#"]] },
        ].map((col) => (
          <div key={col.h}>
            <div className="caps text-ivory/50">{col.h}</div>
            <ul className="mt-5 space-y-3 text-sm">
              {col.l.map(([t, href]) => (
                <li key={t}><Link href={href} className="text-ivory/80 hover:text-ivory">{t}</Link></li>
              ))}
            </ul>
          </div>
        ))}
      </div>
      <div className="border-t border-ivory/10">
        <div className="mx-auto flex max-w-[1440px] flex-col justify-between gap-2 px-4 py-6 text-xs text-ivory/50 md:flex-row md:px-10">
          <span>© {new Date().getFullYear()} {BRAND.name}. All rights reserved.</span>
          <span>UPI · Cards · Net banking · Cash on delivery</span>
        </div>
      </div>
    </footer>
  );
}
