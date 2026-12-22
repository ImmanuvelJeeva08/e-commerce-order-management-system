import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, map, of, switchMap } from 'rxjs';
import { API } from './api';
import { ApiResponse, CurrentUser, RegisterPayload, UserProfile } from './models';

export interface Session {
  token: string;
  userId: string;   // customer uuid; empty for admins
  name: string;
  email: string;
  mobile: string;
  roles: string[];  // e.g. ['ROLE_CUSTOMER']
  exp: number;      // epoch seconds
}

const TOKEN_KEY = 'shopwave.token';
const PROFILE_KEY = 'shopwave.profile';

/** Reads the payload of a JWT (no signature check: the server is the authority). */
function decodeJwt(token: string): Record<string, any> | null {
  try {
    const part = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const bytes = Uint8Array.from(atob(part), c => c.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(bytes));
  } catch {
    return null;
  }
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private expiryTimer?: ReturnType<typeof setTimeout>;

  private readonly _session = signal<Session | null>(this.restore());
  readonly session = this._session.asReadonly();
  readonly isLoggedIn = computed(() => this._session() !== null);
  readonly isAdmin = computed(() => this._session()?.roles.includes('ROLE_ADMIN') ?? false);
  readonly isCustomer = computed(() => this._session()?.roles.includes('ROLE_CUSTOMER') ?? false);
  readonly userId = computed(() => this._session()?.userId ?? null);
  readonly displayName = computed(() => this._session()?.name || this._session()?.email || '');

  constructor() {
    this.scheduleExpiry();
  }

  token(): string | null {
    return this._session()?.token ?? null;
  }

  /**
   * POST /auth/login returns only a token (roles + e-mail are inside it). For customers we then call
   * GET /api/customer/me once to learn their id and name, because the order APIs need the customer id.
   */
  login(email: string, password: string): Observable<Session> {
    return this.http.post<{ accessToken: string }>(`${API}/auth/login`, { email, password }).pipe(
      switchMap(res => {
        const roles: string[] = decodeJwt(res.accessToken)?.['roles'] ?? [];
        if (!roles.includes('ROLE_CUSTOMER')) return of({ token: res.accessToken, profile: null as CurrentUser | null });
        // The token is not in the session yet, so the interceptor cannot attach it: pass it explicitly.
        return this.http
          .get<ApiResponse<CurrentUser>>(`${API}/api/customer/me`, {
            headers: new HttpHeaders({ Authorization: `Bearer ${res.accessToken}` }),
          })
          .pipe(map(r => ({ token: res.accessToken, profile: r.data as CurrentUser | null })));
      }),
      map(({ token, profile }) => this.startSession(token, profile)),
    );
  }

  register(payload: RegisterPayload) {
    return this.http.post<ApiResponse<UserProfile>>(`${API}/api/customer/create`, payload);
  }

  logout(redirect = true): void {
    clearTimeout(this.expiryTimer);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(PROFILE_KEY);
    this._session.set(null);
    if (redirect) this.router.navigate(['/login']);
  }

  /** Where each role lands after signing in. */
  homeFor(session: Session | null = this._session()): string {
    return session?.roles.includes('ROLE_ADMIN') ? '/manage' : '/';
  }

  private startSession(token: string, profile: CurrentUser | null): Session {
    const session = this.toSession(token, profile);
    if (!session) throw new Error('The server returned an invalid token.');
    localStorage.setItem(TOKEN_KEY, token);
    if (profile) localStorage.setItem(PROFILE_KEY, JSON.stringify(profile));
    else localStorage.removeItem(PROFILE_KEY);
    this._session.set(session);
    this.scheduleExpiry();
    return session;
  }

  private restore(): Session | null {
    const token = localStorage.getItem(TOKEN_KEY);
    let profile: CurrentUser | null = null;
    try { profile = JSON.parse(localStorage.getItem(PROFILE_KEY) ?? 'null'); } catch { /* ignore */ }
    const session = token ? this.toSession(token, profile) : null;
    if (!session) { localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(PROFILE_KEY); }
    return session;
  }

  private toSession(token: string, profile: CurrentUser | null): Session | null {
    const claims = decodeJwt(token);
    if (!claims || typeof claims['exp'] !== 'number' || claims['exp'] * 1000 <= Date.now()) return null;
    const roles: string[] = Array.isArray(claims['roles']) ? claims['roles'] : [];
    const email: string = claims['sub'] ?? '';
    // A customer session is only valid together with the profile that belongs to this exact token.
    if (roles.includes('ROLE_CUSTOMER') && (!profile || profile.email !== email)) return null;
    return {
      token, email, roles, exp: claims['exp'],
      userId: profile?.uuid ?? '',
      name: profile?.name ?? '',
      mobile: profile?.mobileNumber ?? '',
    };
  }

  /** Sign the user out automatically when the token expires. */
  private scheduleExpiry(): void {
    clearTimeout(this.expiryTimer);
    const s = this._session();
    if (!s) return;
    const ms = Math.min(s.exp * 1000 - Date.now(), 2_147_000_000);
    this.expiryTimer = setTimeout(() => this.logout(), Math.max(ms, 0));
  }
}
