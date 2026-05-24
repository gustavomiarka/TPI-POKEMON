import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="auth-container">
      <div class="logo-area">
        <h1>POKÉMON</h1>
        <h2>TCG DIGITAL</h2>
        <p class="subtitle">Set XY1 - Phantom Forces & Base</p>
      </div>

      <div class="glass-panel auth-panel">
        <h3 class="panel-title">{{ isRegistering() ? 'CREAR CUENTA' : 'INICIAR SESIÓN' }}</h3>
        
        <form (submit)="onSubmit($event)">
          <div class="input-group">
            <label class="input-label">Nombre de Usuario</label>
            <input type="text" class="input-field" [(ngModel)]="username" name="username" required minlength="3">
          </div>

          <div class="input-group">
            <label class="input-label">Contraseña</label>
            <input type="password" class="input-field" [(ngModel)]="password" name="password" required>
            <span class="password-hint" *ngIf="isRegistering()">
              Mínimo 8 caracteres, 1 mayúscula y 1 número
            </span>
          </div>

          <div class="error-msg" *ngIf="errorMessage()">
            <span class="error-icon">⚠</span> {{ errorMessage() }}
          </div>

          <button type="submit" class="btn btn-primary w-full" [disabled]="loading()">
            {{ loading() ? 'PROCESANDO...' : (isRegistering() ? 'REGISTRARSE' : 'ENTRAR') }}
          </button>
        </form>

        <div class="toggle-link">
          <a (click)="toggleMode()">
            {{ isRegistering() ? '¿Ya tienes cuenta? Inicia sesión' : '¿No tienes cuenta? Regístrate aquí' }}
          </a>
        </div>

        <div class="back-link">
          <a (click)="goBack()">
            ← Volver al inicio
          </a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-container {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      width: 100vw;
      padding: 2rem;
      gap: 2rem;
      background-image: radial-gradient(circle at center, rgba(11, 19, 41, 0.45) 0%, rgba(11, 19, 41, 0.9) 100%), url('/auth-bg.png');
      background-size: cover;
      background-position: center;
      background-repeat: no-repeat;
      overflow-x: hidden;
    }
    
    .logo-area {
      text-align: center;
      text-shadow: 0 4px 10px rgba(0, 0, 0, 0.7);
    }

    .logo-area h1 {
      font-size: 3.5rem;
      font-weight: 800;
      color: var(--text-main);
      background: linear-gradient(135deg, #ffd83b 0%, #f7b500 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
      letter-spacing: 0.12em;
      line-height: 1;
      filter: drop-shadow(0 0 10px rgba(247, 181, 0, 0.3));
    }

    .logo-area h2 {
      font-size: 1.5rem;
      font-weight: 600;
      color: var(--color-accent);
      letter-spacing: 0.25em;
      text-shadow: 0 0 8px rgba(6, 182, 212, 0.5);
    }

    .subtitle {
      font-size: 0.9rem;
      color: var(--text-muted);
      margin-top: 0.5rem;
      font-weight: 500;
    }

    .auth-panel {
      width: 100%;
      max-width: 420px;
      box-shadow: 0 8px 32px 0 rgba(0, 0, 0, 0.6);
      border: 1px solid rgba(255, 255, 255, 0.12);
    }

    .panel-title {
      font-size: 1.25rem;
      color: var(--text-main);
      text-align: center;
      margin-bottom: 1.5rem;
      letter-spacing: 0.05em;
    }

    .password-hint {
      font-size: 0.75rem;
      color: var(--text-muted);
      margin-top: 0.25rem;
    }

    .error-msg {
      background: rgba(239, 68, 68, 0.15);
      border: 1px solid var(--color-danger);
      border-radius: 8px;
      color: var(--color-danger);
      padding: 0.75rem;
      font-size: 0.85rem;
      margin-bottom: 1.25rem;
      display: flex;
      align-items: center;
      gap: 0.5rem;
    }

    .w-full {
      width: 100%;
    }

    .toggle-link {
      text-align: center;
      margin-top: 1.5rem;
    }

    .toggle-link a {
      color: var(--color-accent);
      cursor: pointer;
      font-size: 0.9rem;
      text-decoration: underline;
      transition: color 0.2s ease;
    }

    .toggle-link a:hover {
      color: var(--color-primary);
    }

    .back-link {
      text-align: center;
      margin-top: 1rem;
    }

    .back-link a {
      color: var(--text-muted);
      cursor: pointer;
      font-size: 0.85rem;
      text-decoration: none;
      transition: color 0.2s ease;
    }

    .back-link a:hover {
      color: var(--color-accent);
      text-decoration: underline;
    }
  `]
})
export class AuthComponent {
  private authService = inject(AuthService);
  private router = inject(Router);

  isRegistering = signal(false);
  errorMessage = signal<string | null>(null);
  loading = signal(false);

  username = '';
  password = '';

  toggleMode() {
    this.isRegistering.update(val => !val);
    this.errorMessage.set(null);
  }

  goBack() {
    this.router.navigate(['/']);
  }

  async onSubmit(event: Event) {
    event.preventDefault();
    if (!this.username || !this.password) return;

    this.loading.set(true);
    this.errorMessage.set(null);

    try {
      if (this.isRegistering()) {
        // Enforce password complexity check in UI as well
        if (this.password.length < 8) {
          throw new Error('La contraseña debe tener un mínimo de 8 caracteres');
        }
        if (!/[A-Z]/.test(this.password) || !/\d/.test(this.password)) {
          throw new Error('La contraseña debe contener al menos una letra mayúscula y al menos un número');
        }
        await this.authService.register(this.username, this.password);
      } else {
        await this.authService.login(this.username, this.password);
      }
      this.router.navigate(['/dashboard']);
    } catch (e) {
      this.errorMessage.set((e as Error).message);
    } finally {
      this.loading.set(false);
    }
  }
}

