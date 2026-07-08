"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation } from "@tanstack/react-query";
import { register as registerUser } from "@/lib/api/auth";
import { ApiError } from "@/lib/http";
import { AuthShell } from "@/components/auth-shell";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select } from "@/components/ui/select";
import { Alert } from "@/components/ui/alert";

const schema = z.object({
  email: z.string().email("Enter a valid email"),
  password: z.string().min(8, "Password must be at least 8 characters"),
  role: z.enum(["CUSTOMER", "EMPLOYEE", "MANAGER", "AUDITOR", "ADMIN"]),
});
type FormValues = z.infer<typeof schema>;

export default function RegisterPage() {
  const router = useRouter();
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { role: "CUSTOMER" } });

  const mutation = useMutation({
    mutationFn: registerUser,
    onSuccess: () => {
      setSuccess(true);
      setTimeout(() => router.push("/login"), 1200);
    },
    onError: (err) => {
      setErrorMessage(err instanceof ApiError ? err.message : "Unable to register. Please try again.");
    },
  });

  return (
    <AuthShell>
      <h2 className="mb-1 text-2xl font-semibold text-slate-100">Create your account</h2>
      <p className="mb-6 text-sm text-slate-400">Register for the Core Banking Platform.</p>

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
          <Input id="password" type="password" placeholder="At least 8 characters" {...register("password")} />
          {errors.password && <p className="mt-1 text-xs text-red-400">{errors.password.message}</p>}
        </div>
        <div>
          <Label htmlFor="role">Role</Label>
          <Select id="role" {...register("role")}>
            <option value="CUSTOMER">Customer</option>
            <option value="EMPLOYEE">Employee</option>
            <option value="MANAGER">Manager</option>
            <option value="AUDITOR">Auditor</option>
            <option value="ADMIN">Admin</option>
          </Select>
        </div>

        {errorMessage && <Alert tone="error">{errorMessage}</Alert>}
        {success && <Alert tone="success">Account created — redirecting to sign in…</Alert>}

        <Button type="submit" className="w-full" isLoading={mutation.isPending}>
          Create account
        </Button>
      </form>

      <p className="mt-6 text-center text-sm text-slate-500">
        Already have an account?{" "}
        <Link href="/login" className="font-medium text-emerald-400 hover:text-emerald-300">
          Sign in
        </Link>
      </p>
    </AuthShell>
  );
}
