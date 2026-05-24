import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="landing-container">
      <!-- Glow decoration behind the button -->
      <div class="button-glow-back"></div>
      
      <button class="btn-play-now" (click)="navigateToLogin()">
        JUEGA AHORA
      </button>

      <!-- Decorative copyright info aligned at bottom right -->
      <div class="bottom-credit">
        <span>Set XY1 - Phantom Forces & Base Edition</span>
      </div>
    </div>
  `,
  styles: [`
    .landing-container {
      position: relative;
      width: 100vw;
      height: 100vh;
      background-image: url('/landing-bg.jpg');
      background-size: cover;
      background-position: center;
      background-repeat: no-repeat;
      overflow: hidden;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
    }

    /* Subtle pulse glow behind the interactive button area */
    .button-glow-back {
      position: absolute;
      top: 3.5%;
      right: 4.5%;
      width: 160px;
      height: 48px;
      background: radial-gradient(circle, rgba(247, 181, 0, 0.4) 0%, rgba(247, 181, 0, 0) 70%);
      transform: translate(10px, 5px);
      filter: blur(10px);
      pointer-events: none;
      animation: pulseGlow 3s infinite ease-in-out;
      z-index: 5;
    }

    .btn-play-now {
      position: absolute;
      top: 3.5%;
      right: 4.5%;
      padding: 0.85rem 2.2rem;
      background: linear-gradient(135deg, #ffd83b 0%, #f7b500 100%);
      color: #0b1329;
      font-family: 'Outfit', sans-serif;
      font-weight: 800;
      font-size: 1.15rem;
      border: none;
      border-radius: 20px;
      box-shadow: 0 0 25px rgba(247, 181, 0, 0.6), inset 0 2px 4px rgba(255, 255, 255, 0.4);
      cursor: pointer;
      text-transform: uppercase;
      letter-spacing: 0.05em;
      transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
      z-index: 10;
    }

    .btn-play-now:hover {
      transform: translateY(-3px) scale(1.05);
      box-shadow: 0 0 40px rgba(247, 181, 0, 1), 0 8px 20px rgba(0, 0, 0, 0.5);
      background: linear-gradient(135deg, #ffe570 0%, #ffa200 100%);
    }

    .btn-play-now:active {
      transform: translateY(-1px) scale(0.98);
      box-shadow: 0 0 15px rgba(247, 181, 0, 0.7);
    }

    .bottom-credit {
      position: absolute;
      bottom: 1.5rem;
      left: 2rem;
      font-family: 'Outfit', sans-serif;
      font-size: 0.85rem;
      font-weight: 600;
      color: rgba(255, 255, 255, 0.4);
      letter-spacing: 0.1em;
      text-transform: uppercase;
      text-shadow: 0 2px 4px rgba(0,0,0,0.5);
      pointer-events: none;
    }

    @keyframes pulseGlow {
      0%, 100% {
        opacity: 0.6;
        transform: translate(10px, 5px) scale(0.9);
      }
      50% {
        opacity: 1;
        transform: translate(10px, 5px) scale(1.2);
      }
    }

    /* Responsive adjustments for smaller screens */
    @media (max-width: 1024px) {
      .btn-play-now {
        top: 3.2%;
        right: 4%;
        padding: 0.75rem 1.8rem;
        font-size: 1rem;
      }
      .button-glow-back {
        top: 3.2%;
        right: 4%;
        width: 130px;
        height: 40px;
      }
    }

    @media (max-width: 768px) {
      .btn-play-now {
        top: 2.5%;
        right: 3.5%;
        padding: 0.6rem 1.4rem;
        font-size: 0.9rem;
      }
      .button-glow-back {
        top: 2.5%;
        right: 3.5%;
        width: 100px;
        height: 32px;
      }
      .bottom-credit {
        left: 50%;
        transform: translateX(-50%);
        bottom: 1rem;
        font-size: 0.75rem;
        white-space: nowrap;
      }
    }
  `]
})
export class LandingComponent {
  private router = inject(Router);

  navigateToLogin() {
    this.router.navigate(['/login']);
  }
}
