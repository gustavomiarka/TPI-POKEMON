import { Routes } from '@angular/router';
import { LandingComponent } from './components/landing/landing.component';
import { AuthComponent } from './components/auth/auth.component';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { TutorialComponent } from './components/tutorial/tutorial.component';

export const routes: Routes = [
  { path: '', component: LandingComponent, pathMatch: 'full' },
  { path: 'login', component: AuthComponent },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'play', loadComponent: () => import('./components/play/play.component').then(m => m.PlayComponent) },
  { path: 'tutorial', component: TutorialComponent },
  { path: '**', redirectTo: '' }
];
