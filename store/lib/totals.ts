import { BRAND } from "./brand";

export function totals(subtotal: number, discountCode?: string) {
  const discount = discountCode?.trim().toUpperCase() === "WELCOME10" ? Math.round(subtotal * 0.1) : 0;
  const shipping = subtotal === 0 || subtotal >= BRAND.freeShippingOver ? 0 : BRAND.shippingFee;
  return { discount, shipping, total: subtotal - discount + shipping };
}
