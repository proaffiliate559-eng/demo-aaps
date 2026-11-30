"use client";

import Link from "next/link";
import { startTransition, useActionState, useState } from "react";
import { BADGES, CATEGORIES } from "@/lib/products";
import { createProduct, type FormState } from "../actions";

export default function NewProduct() {
  const [state, action, pending] = useActionState<FormState, FormData>(createProduct, {});
  const v = state.values ?? {};
  const [preview, setPreview] = useState<string | null>(null);

  const label = "mb-1.5 block text-sm";
  return (
    <>
      <Link href="/admin" className="text-sm text-stone hover:text-ink">← Back to products</Link>
      <h1 className="mt-4 font-serif text-5xl">Add product</h1>

      {/* Submitting via onSubmit (not the action prop) stops React from clearing the form when there is an error. */}
      <form
        onSubmit={(e) => { e.preventDefault(); const data = new FormData(e.currentTarget); startTransition(() => action(data)); }}
        className="mt-10 grid gap-10 lg:grid-cols-[1fr_320px]">
        <div className="grid gap-5 md:grid-cols-2">
          <div className="md:col-span-2">
            <label htmlFor="name" className={label}>Product name *</label>
            <input id="name" name="name" required maxLength={80} defaultValue={v.name} className="field" placeholder="e.g. Linen Summer Shirt" />
          </div>
          <div>
            <label htmlFor="price" className={label}>Selling price (₹) *</label>
            <input id="price" name="price" type="number" min={1} required defaultValue={v.price} className="field" placeholder="1999" />
          </div>
          <div>
            <label htmlFor="compareAt" className={label}>Old price / MRP (₹) — optional</label>
            <input id="compareAt" name="compareAt" type="number" min={1} defaultValue={v.compareAt} className="field" placeholder="2499" />
          </div>
          <div>
            <label htmlFor="category" className={label}>Category *</label>
            <select id="category" name="category" required defaultValue={v.category ?? ""} className="field">
              <option value="" disabled>Choose…</option>
              {CATEGORIES.map((c) => <option key={c.id} value={c.id}>{c.label}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="badge" className={label}>Badge — optional</label>
            <select id="badge" name="badge" defaultValue={v.badge ?? ""} className="field">
              <option value="">None</option>
              {BADGES.map((b) => <option key={b}>{b}</option>)}
            </select>
          </div>
          <div className="md:col-span-2">
            <label htmlFor="sizes" className={label}>Sizes * <span className="text-stone">(comma separated)</span></label>
            <input id="sizes" name="sizes" required defaultValue={v.sizes ?? "S, M, L, XL"} className="field" />
          </div>
          <div className="md:col-span-2">
            <label htmlFor="colors" className={label}>Colours * <span className="text-stone">(one per line — name: hex code)</span></label>
            <textarea id="colors" name="colors" required rows={3} defaultValue={v.colors ?? "Black: #111111\nWhite: #F5F5F0"} className="field h-auto py-3" />
          </div>
          <div className="md:col-span-2">
            <label htmlFor="description" className={label}>Description *</label>
            <textarea id="description" name="description" required rows={3} defaultValue={v.description} className="field h-auto py-3" />
          </div>
          <div>
            <label htmlFor="details" className={label}>Details <span className="text-stone">(one per line)</span></label>
            <textarea id="details" name="details" rows={4} defaultValue={v.details} className="field h-auto py-3" placeholder={"Relaxed fit\nTwo side pockets"} />
          </div>
          <div>
            <label htmlFor="fabric" className={label}>Fabric & care</label>
            <textarea id="fabric" name="fabric" rows={4} defaultValue={v.fabric} className="field h-auto py-3" placeholder="100% cotton. Machine wash cold." />
          </div>
        </div>

        <aside className="space-y-4">
          <label htmlFor="image" className={label}>Product photo <span className="text-stone">(JPG / PNG / WEBP, max 5 MB)</span></label>
          <label htmlFor="image" className="flex aspect-[3/4] cursor-pointer items-center justify-center overflow-hidden border border-dashed border-taupe bg-white text-sm text-stone hover:border-ink">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            {preview ? <img src={preview} alt="Preview" className="h-full w-full object-cover" /> : "Click to choose a photo"}
          </label>
          <input id="image" name="image" type="file" accept="image/jpeg,image/png,image/webp" className="text-sm"
            onChange={(e) => { const f = e.target.files?.[0]; setPreview(f ? URL.createObjectURL(f) : null); }} />
          {state.error && <p role="alert" className="bg-sale/10 px-3 py-2 text-sm text-sale">{state.error}</p>}
          <button disabled={pending} className="btn btn-dark w-full">{pending ? "Saving…" : "Save product"}</button>
        </aside>
      </form>
    </>
  );
}
