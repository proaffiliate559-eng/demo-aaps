import Link from "next/link";

export default function NotFound() {
  return (
    <div className="mx-auto flex max-w-xl flex-col items-center px-4 py-32 text-center">
      <h1 className="font-serif text-6xl">Page not found</h1>
      <Link href="/shop" className="btn btn-dark mt-10">Back to the shop</Link>
    </div>
  );
}
