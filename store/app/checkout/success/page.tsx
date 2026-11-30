import Link from "next/link";
import { CheckCircle2 } from "lucide-react";

export const metadata = { title: "Order confirmed" };

export default async function Success({ searchParams }: { searchParams: Promise<{ order?: string }> }) {
  const { order } = await searchParams;
  return (
    <div className="mx-auto flex max-w-xl flex-col items-center px-4 py-32 text-center">
      <CheckCircle2 size={44} strokeWidth={1} />
      <h1 className="mt-6 font-serif text-5xl">Thank you</h1>
      <p className="mt-4 text-stone">Your order {order && <b className="text-ink">#{order.replace(/[^A-Z0-9]/gi, "")}</b>} is confirmed. A confirmation will be sent to your email shortly.</p>
      <Link href="/shop" className="btn btn-dark mt-10">Continue shopping</Link>
    </div>
  );
}
