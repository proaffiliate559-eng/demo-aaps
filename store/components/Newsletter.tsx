"use client";

import { useState } from "react";

export function Newsletter({ dark = false }: { dark?: boolean }) {
  const [done, setDone] = useState(false);
  if (done) return <p className={`text-sm ${dark ? "text-ivory/80" : "text-stone"}`}>Thank you — welcome to the list. 10% off code: <b>WELCOME10</b></p>;
  return (
    <form
      onSubmit={(e) => { e.preventDefault(); setDone(true); }}
      className={`flex border-b ${dark ? "border-ivory/40" : "border-ink"}`}
    >
      <label htmlFor={dark ? "nl-f" : "nl"} className="sr-only">Email address</label>
      <input id={dark ? "nl-f" : "nl"} type="email" required placeholder="Your email address"
        className={`h-12 flex-1 bg-transparent text-sm outline-none ${dark ? "placeholder:text-ivory/40" : "placeholder:text-stone"}`} />
      <button className="caps">Subscribe</button>
    </form>
  );
}
