import { Injectable, signal, computed } from '@angular/core';

export interface UserSession {
  id: string;
  username: string;
  theme: string;
  token?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private sessionSignal = signal<UserSession | null>(null);

  session = computed(() => this.sessionSignal());
  isLoggedIn = computed(() => this.sessionSignal() !== null);
  theme = computed(() => this.sessionSignal()?.theme || 'dark');

  constructor() {
    // Load from local storage on startup
    const cached = localStorage.getItem('pokemontcg_session');
    if (cached) {
      try {
        this.sessionSignal.set(JSON.parse(cached));
      } catch (e) {
        localStorage.removeItem('pokemontcg_session');
      }
    }
  }

  async login(username: string, password: String): Promise<UserSession> {
    const res = await fetch('/api/users/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password })
    });

    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.error || 'Credenciales inválidas');
    }

    const data: { user: UserSession; token: string } = await res.json();
    this.sessionSignal.set(data.user);
    localStorage.setItem('pokemontcg_session', JSON.stringify(data.user));
    localStorage.setItem('token', data.token);
    return data.user;
  }

  async register(username: string, password: String, theme = 'dark'): Promise<UserSession> {
    const res = await fetch('/api/users/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password, theme })
    });

    if (!res.ok) {
      const err = await res.json();
      throw new Error(err.error || 'Error al registrar usuario');
    }

    const data: { user: UserSession; token: string } = await res.json();
    this.sessionSignal.set(data.user);
    localStorage.setItem('pokemontcg_session', JSON.stringify(data.user));
    localStorage.setItem('token', data.token);
    return data.user;
  }

  async updateTheme(theme: string): Promise<void> {
    const current = this.sessionSignal();
    if (!current) return;

    const token = localStorage.getItem('token');
    const headers: HeadersInit = {};
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const res = await fetch(`/api/users/${current.id}/theme?theme=${theme}`, {
      method: 'PUT',
      headers
    });

    if (res.ok) {
      const updated: UserSession = await res.json();
      this.sessionSignal.set(updated);
      localStorage.setItem('pokemontcg_session', JSON.stringify(updated));
    }
  }

  logout(): void {
    this.sessionSignal.set(null);
    localStorage.removeItem('pokemontcg_session');
    localStorage.removeItem('token');
  }
}
