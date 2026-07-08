"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation } from "@tanstack/react-query";
import { login } from "@/lib/api/auth";
import { ApiError } from "@/lib/http";
import { useAuth } from "@/lib/auth-context";
import { AuthShell } from "@/components/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Alert } from "@/components/ui/alert";

const schema = z.object({
  email: z.string().email("Enter a valid email"),
  password: z.string().min(1, "Password is required"),
});
type FormValues = z.infer<typeof schema>;

export default function LoginPage() {
  const router = useRouter();
  const auth = useAuth();
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const mutation = useMutation({
    mutationFn: login,
    onSuccess: (tokens) => {
      auth.login(tokens);
      router.push("/dashboard");
    },
    onError: (err) => {
      setErrorMessage(err instanceof ApiError ? err.message : "Unable to sign in. Please try again.");
    },
  });

  return (
    <AuthShell>
      <h2 className="mb-1 text-2xl font-semibold text-slate-100">Welcome back</h2>
      <p className="mb-6 text-sm text-slate-400">Sign in to your Core Banking Platform account.</p>

      <form
        className="space-y-4"
        onSubmit={handleSubmit((values) => {
          setErrorMessage(null);
          mutation.mutate(values);
        })}
      >
        <div>
          <Label htmlFor="email">Email</Label>
          <Input id="email" type="email" placeholder="you@example.com" {...register("email")} />
          {errors.email && <p className="mt-1 text-xs text-red-400">{errors.email.message}</p>}
        </div>
        <div>
          <Label htmlFor="password">Password</Label>
          <Input id="password" type="password" placeholder="••••••••" {...register("password")} />
          {errors.password && <p className="mt-1 text-xs text-red-400">{errors.password.message}</p>}
        </div>

        {errorMessage && <Alert tone="error">{errorMessage}</Alert>}

        <Button type="submit" className="w-full" isLoading={mutation.isPending}>
          Sign in
        </Button>
      </form>

      <p className="mt-6 text-center text-sm text-slate-500">
        Don&apos;t have an account?{" "}
        <Link href="/register" className="font-medium text-emerald-400 hover:text-emerald-300">
          Create one
        </Link>
      </p>
    </AuthShell>
  );
}
