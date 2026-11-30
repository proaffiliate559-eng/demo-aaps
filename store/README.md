# AURELLE — Clothing e-commerce store

Minimal-premium storefront for a clothing brand. Built with Next.js 15, React 19 and Tailwind CSS v4.
UI/UX design system lives in Figma: **AURELLE — Clothing E-commerce UI**
(https://www.figma.com/design/BIBDvfSOjHNabIxhROVUTg) — colours, spacing and text styles there match `app/globals.css`.

## Run it

```bash
cd store
npm install
npm run dev
```

Open http://localhost:3001

## Pages
| Route | What it does |
|---|---|
| `/` | Hero, shop by category, new arrivals, editorial, brand values, newsletter |
| `/shop` | All products, category filter (`?category=women`), sort |
| `/product/[slug]` | Gallery, colour + size picker, add to bag, details/fabric/returns |
| `/cart` | Full bag with quantity edit and order summary |
| `/checkout` | Contact, address, payment choice (UPI / card / COD), discount code `WELCOME10` |
| `/checkout/success` | Order confirmation |

A slide-in bag drawer opens on "Add to bag". The cart is saved in the browser (localStorage).

## Make it yours
- **Brand name, tagline, shipping rules:** `lib/brand.ts`
- **Products, prices, sizes, colours:** `lib/products.ts`
- **Colours & fonts:** `app/globals.css` and `app/layout.tsx`
- **Photos:** put JPGs in `public/images/` (`hero.jpg`, `coat.jpg`, `shirt.jpg`, `trousers.jpg`, `sweater.jpg`) and set `image` on each product.
  The AI-generated photos are on the "🎨 Design System" page of the Figma file — select one → Export → JPG.
  Until a photo exists, a soft tonal placeholder is shown.

## Before going live
Checkout is a demo: it does not take payment or store orders. Connect a payment gateway (e.g. Razorpay)
and an order database (e.g. Supabase) in `app/checkout/page.tsx` → `submit()`.
