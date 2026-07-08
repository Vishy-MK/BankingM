// Client-side JWT decoding for display purposes only (who am I, what's my
// role) — this does NOT verify the signature. Real verification happens
// (or, today, doesn't yet — see README "known gaps") on the backend. Never
// treat anything decoded here as a security boundary.
export interface JwtClaims {
  sub: string;
  email: string;
  role: string;
  exp: number;
}

export function decodeJwt(token: string): JwtClaims | null {
  try {
    const [, payload] = token.split(".");
    if (!payload) return null;
    const json = atob(payload.replace(/-/g, "+").replace(/_/g, "/"));
    return JSON.parse(json) as JwtClaims;
  } catch {
    return null;
  }
}

export function isExpired(claims: JwtClaims): boolean {
  return claims.exp * 1000 < Date.now();
}
