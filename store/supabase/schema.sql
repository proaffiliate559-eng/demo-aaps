-- ABBFashion store schema. Run once in Supabase → SQL editor.
create table if not exists public.products (
  slug text primary key,
  name text not null,
  price integer not null check (price > 0),
  compare_at integer,
  category text not null check (category in ('women','men','knitwear','outerwear')),
  colors jsonb not null default '[]',
  sizes jsonb not null default '[]',
  image text,
  tone text not null default '#E8E1D6',
  badge text check (badge in ('New','Bestseller','Sale')),
  description text not null,
  details jsonb not null default '[]',
  fabric text not null default '',
  created_at timestamptz not null default now()
);

-- Only the server (service role key) reads and writes products; the browser never talks to Supabase directly.
alter table public.products enable row level security;

-- Public bucket for product photos (uploads happen server-side with the service role key).
insert into storage.buckets (id, name, public) values ('product-images', 'product-images', true)
on conflict (id) do nothing;

-- Starter products (optional — delete from the admin panel any time).
insert into public.products (slug,name,price,compare_at,category,colors,sizes,image,tone,badge,description,details,fabric,created_at) values
('camel-wool-overcoat','Camel Wool Overcoat',14990,null,'outerwear','[{"name":"Camel","hex":"#B98B5E"},{"name":"Charcoal","hex":"#3C3B39"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#E7DCCB','Bestseller','A single-breasted overcoat cut from Italian wool blend, with a softly structured shoulder and a length that sits just below the knee.','["Notch lapel, three-button front","Fully lined in cupro","Two flap pockets, one inner pocket"]'::jsonb,'70% wool, 30% polyamide. Dry clean only.','2026-11-01T00:00:00.000Z'),
('poplin-relaxed-shirt','Relaxed Poplin Shirt',3490,null,'men','[{"name":"White","hex":"#F6F4EF"},{"name":"Sky","hex":"#C9D6E3"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#EFEBE4','New','Crisp organic cotton poplin in a relaxed, slightly dropped-shoulder fit. Wear it buttoned, open, or tucked.','["Point collar","Single chest pocket","Curved hem"]'::jsonb,'100% organic cotton. Machine wash cold.','2026-10-31T23:59:00.000Z'),
('tailored-wide-trouser','Tailored Wide Trouser',4990,null,'women','[{"name":"Black","hex":"#1B1B1B"},{"name":"Taupe","hex":"#A8998A"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#E2DDD6',null,'High-rise trousers with a pressed crease and a fluid wide leg that falls cleanly to the floor.','["Hook-and-bar closure","Side slip pockets","Pressed front crease"]'::jsonb,'64% polyester, 33% viscose, 3% elastane. Machine wash gentle.','2026-10-31T23:58:00.000Z'),
('merino-cable-knit','Merino Cable Knit',5990,7490,'knitwear','[{"name":"Oatmeal","hex":"#D8CBB6"},{"name":"Ecru","hex":"#EFE7DA"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#E9E0D2','Sale','A heritage cable knit in extra-fine merino. Warm without the bulk, soft enough to wear next to skin.','["Crew neck","Ribbed cuffs and hem","Relaxed fit"]'::jsonb,'100% extra-fine merino wool. Hand wash cold.','2026-10-31T23:57:00.000Z'),
('linen-blazer','Unstructured Linen Blazer',8990,null,'women','[{"name":"Sand","hex":"#D6C6AE"},{"name":"Ivory","hex":"#F1ECE2"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#E5DACA','New','An easy, unlined blazer in washed European linen — the one jacket that goes with everything.','["Single-breasted, two buttons","Patch pockets","Unlined for breathability"]'::jsonb,'100% European linen. Dry clean recommended.','2026-10-31T23:56:00.000Z'),
('cashmere-crew','Cashmere Crew Neck',9490,null,'knitwear','[{"name":"Grey Melange","hex":"#A9A6A1"},{"name":"Navy","hex":"#283041"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#DEDAD3',null,'Grade-A Mongolian cashmere in a timeless crew neck. Lightweight, warm and made to last for seasons.','["Fine-gauge knit","Fully fashioned","Regular fit"]'::jsonb,'100% cashmere. Hand wash cold, dry flat.','2026-10-31T23:55:00.000Z'),
('pleated-chino','Single-Pleat Chino',3990,null,'men','[{"name":"Stone","hex":"#CBBFA9"},{"name":"Olive","hex":"#6B6A4E"}]'::jsonb,'["28","30","32","34","36"]'::jsonb,null,'#E4DDD1',null,'Brushed cotton twill chino with a single front pleat and a gently tapered leg.','["Single pleat","Button-through back pockets","Tapered leg"]'::jsonb,'98% cotton, 2% elastane. Machine wash cold.','2026-10-31T23:54:00.000Z'),
('wool-car-coat','Short Wool Car Coat',11990,13990,'outerwear','[{"name":"Black","hex":"#1D1C1B"},{"name":"Chocolate","hex":"#4D3A2C"}]'::jsonb,'["XS","S","M","L","XL"]'::jsonb,null,'#D6CDBF','Sale','A clean, hip-length car coat with concealed placket — sharp over tailoring, easy over knitwear.','["Concealed button placket","Welt pockets","Half-lined"]'::jsonb,'80% wool, 20% polyamide. Dry clean only.','2026-10-31T23:53:00.000Z')
on conflict (slug) do nothing;
