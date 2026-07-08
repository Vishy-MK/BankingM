"use client";

import { useRouter } from "next/navigation";
import { LogOut } from "lucide-react";
import { useAuth } from "@/lib/auth-context";
import { Button } from "@/components/ui/button";

export function Topbar() {
  const { user, logout } = useAuth();
  const router = useRouter();

  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-800 bg-slate-950/60 px-6">
      <div>
        <p className="text-sm text-slate-500">Signed in as</p>
        <p className="text-sm font-medium text-slate-200">{user?.email ?? "—"}</p>
      </div>
      <div className="flex items-center gap-3">
        {user && (
          <span className="rounded-full bg-slate-800 px-3 py-1 text-xs font-medium text-slate-300">
            {user.role}
          </span>
        )}
        <Button
          variant="ghost"
          size="sm"
          onClick={() => {
            logout();
            router.push("/login");
          }}
        >
          <LogOut className="h-4 w-4" />
          Sign out
        </Button>
      </div>
    </header>
  );
}
