"use client";

import { Trash2 } from "lucide-react";
import { removeProduct } from "@/app/admin/actions";

export function DeleteButton({ slug, name }: { slug: string; name: string }) {
  return (
    <form action={removeProduct} onSubmit={(e) => { if (!confirm(`Delete "${name}"? This cannot be undone.`)) e.preventDefault(); }}>
      <input type="hidden" name="slug" value={slug} />
      <button aria-label={`Delete ${name}`} className="flex h-10 items-center gap-2 border border-line px-3 text-sm text-sale hover:border-sale">
        <Trash2 size={15} /> <span className="hidden sm:inline">Delete</span>
      </button>
    </form>
  );
}
