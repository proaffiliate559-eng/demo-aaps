# ABBFashion — Clothing e-commerce store

Minimal-premium storefront with an admin panel to add and delete products.
Built with Next.js 15, React 19 and Tailwind CSS v4.
UI/UX design system in Figma: https://www.figma.com/design/BIBDvfSOjHNabIxhROVUTg
(colours, spacing and text styles there match `app/globals.css`).

## Run it on your computer

```bash
cd store
npm install
cp .env.example .env.local
```

Open `.env.local` and set `ADMIN_PASSWORD` to your own long password. Then:

```bash
npm run dev
```

- Shop: http://localhost:3001
- Admin: http://localhost:3001/admin

## Admin panel (`/admin`)
- **Log in** with `ADMIN_PASSWORD`.
- **Add product:** name, price, old price/MRP (shows a strikethrough sale price), category, badge (New / Bestseller / Sale),
  sizes, colours, description, details, fabric & care, and a photo (JPG / PNG / WEBP, max 5 MB).
- **Delete product:** removes it from the shop and deletes its photo.
- New products appear in the shop straight away.

## Where products are saved
| Setup | Where | Good for |
|---|---|---|
| Default (no Supabase keys) | `data/products.json`, photos in `data/uploads/` | Your own computer or a VPS (Hostinger etc.) |
| `SUPABASE_URL` + `SUPABASE_SERVICE_ROLE_KEY` set | Supabase table `products`, bucket `product-images` | Vercel / any host |

For Supabase: create a project → SQL editor → run `supabase/schema.sql` once (creates the table, the photo
bucket and the 8 starter products) → put the project URL and **service role** key in `.env.local`
(or Vercel → Environment Variables). Never put the service role key in browser code.

> Vercel cannot save files, so on Vercel you **must** use Supabase.

## Pages
| Route | What it does |
|---|---|
| `/` | Hero, shop by category, new arrivals, editorial, brand values, newsletter |
| `/shop` | All products, category filter, sort |
| `/product/[slug]` | Gallery, colour + size picker, add to bag, details |
| `/cart`, `/checkout` | Bag, checkout (UPI / card / COD), code `WELCOME10` |
| `/admin` | Product list, add, delete (password protected) |

## Make it yours
- Brand name, tagline, shipping rules: `lib/brand.ts`
- Categories: `lib/products.ts` (also update the check in `supabase/schema.sql` if you add one)
- Colours & fonts: `app/globals.css`, `app/layout.tsx`

## Before going live
Checkout is a demo: it does not take payment or store orders. Connect a payment gateway (e.g. Razorpay)
and save orders in `app/checkout/page.tsx` → `submit()`. When you do, re-check prices and stock from the database on the server — the bag keeps a copy of the price from when the item was added.
