"use client";

import { useActionState } from "react";
import { login } from "../actions";

export default function Login() {
  const [state, action, pending] = useActionState(login, undefined);
  return (
    <div className="mx-auto max-w-sm py-16">
      <h1 className="font-serif text-4xl">Admin login</h1>
      <p className="mt-2 text-sm text-stone">Manage your store products.</p>
      <form action={action} className="mt-8 space-y-4">
        <div>
          <label htmlFor="password" className="mb-1.5 block text-sm">Password</label>
          <input id="password" name="password" type="password" required autoComplete="current-password" className="field" />
        </div>
        {state?.error && <p role="alert" className="text-sm text-sale">{state.error}</p>}
        <button disabled={pending} className="btn btn-dark w-full">{pending ? "Checking…" : "Log in"}</button>
      </form>
    </div>
  );
}
