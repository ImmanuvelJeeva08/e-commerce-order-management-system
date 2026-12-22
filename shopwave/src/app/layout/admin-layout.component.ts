import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-admin-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="admin-shell">
      <aside class="sidebar">
        <a class="brand" routerLink="/manage/dashboard">
          <span class="brand-mark">S</span>
          <span><strong>Shopwave</strong><small>COMMERCE ADMIN</small></span>
        </a>

        <div class="nav-label">WORKSPACE</div>
        <nav class="nav">
          <a routerLink="/manage/dashboard" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">
            <span class="nav-icon">▦</span><span>Dashboard</span>
          </a>
          <a routerLink="/manage/products" routerLinkActive="on">
            <span class="nav-icon">□</span><span>Products</span>
          </a>
          <a routerLink="/manage/widgets" routerLinkActive="on">
            <span class="nav-icon">▤</span><span>Widget Configuration</span>
          </a>
        </nav>

        <div class="side-bottom">
          <div class="admin-profile">
            <span class="avatar">{{ initials }}</span>
            <span class="profile-copy"><strong>{{ auth.displayName() || 'Administrator' }}</strong><small>Administrator</small></span>
          </div>
          <button class="signout" (click)="auth.logout()"><span class="nav-icon">↪</span> Sign out</button>
        </div>
      </aside>

      <div class="workspace">
        <header class="topbar">
          <div class="crumb">Shopwave <span>/</span> Admin workspace</div>
          <div class="top-actions">
            <span class="secure"><i></i> Admin session</span>
            <span class="avatar top-avatar">{{ initials }}</span>
          </div>
        </header>
        <main class="content"><router-outlet /></main>
      </div>
    </div>
  `,
  styles: [`
    :host { display: block; min-height: 100vh; }
    .admin-shell { min-height: 100vh; display: grid; grid-template-columns: 246px minmax(0, 1fr); background: #f3f6fb; }
    .sidebar { background: #142e52; color: #e8f0fb; display: flex; flex-direction: column; padding: 22px 15px 16px; min-height: 100vh; position: sticky; top: 0; height: 100vh; }
    .brand { display: flex; align-items: center; gap: 11px; padding: 4px 8px 30px; color: #fff; text-decoration: none; }
    .brand-mark { display: grid; place-items: center; width: 36px; height: 36px; border-radius: 10px; background: #3478db; color: #fff; font-weight: 850; font-size: 1.1rem; box-shadow: 0 5px 14px rgba(0,0,0,.18); }
    .brand strong { display: block; font-size: 1.08rem; letter-spacing: -.02em; }
    .brand small { display: block; color: #9fb5d2; font-size: .62rem; letter-spacing: .12em; margin-top: 1px; }
    .nav-label { padding: 0 12px 10px; color: #819bbd; font-size: .68rem; font-weight: 750; letter-spacing: .12em; }
    .nav { display: grid; gap: 6px; }
    .nav a, .signout { display: flex; align-items: center; gap: 12px; padding: 11px 12px; border: 0; border-radius: 8px; color: #c6d5e9; background: transparent; text-align: left; font: inherit; font-weight: 600; text-decoration: none; cursor: pointer; transition: background .15s, color .15s; }
    .nav a:hover, .signout:hover { background: rgba(255,255,255,.08); color: #fff; text-decoration: none; }
    .nav a.on { background: #2f73d2; color: #fff; box-shadow: 0 5px 14px rgba(0,0,0,.15); }
    .nav-icon { width: 20px; text-align: center; font-size: 1.15rem; line-height: 1; }
    .side-bottom { margin-top: auto; }
    .admin-profile { border-top: 1px solid rgba(255,255,255,.12); padding: 17px 7px 13px; display: flex; align-items: center; gap: 10px; }
    .avatar { width: 34px; height: 34px; display: grid; place-items: center; border-radius: 50%; background: #dceaff; color: #245ba7; font-weight: 800; font-size: .8rem; flex: 0 0 auto; }
    .profile-copy { min-width: 0; }
    .profile-copy strong, .profile-copy small { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .profile-copy strong { font-size: .82rem; color: #fff; }
    .profile-copy small { font-size: .72rem; color: #9fb5d2; margin-top: 2px; }
    .signout { width: 100%; font-size: .88rem; }
    .workspace { min-width: 0; }
    .topbar { height: 64px; background: #fff; border-bottom: 1px solid #e3e9f1; display: flex; align-items: center; justify-content: space-between; padding: 0 30px; }
    .crumb { color: #64748b; font-size: .84rem; font-weight: 600; }
    .crumb span { padding: 0 8px; color: #b2bdcc; }
    .top-actions { display: flex; align-items: center; gap: 17px; }
    .secure { color: #64748b; font-size: .78rem; display: flex; align-items: center; gap: 7px; }
    .secure i { width: 7px; height: 7px; border-radius: 50%; background: #22a06b; display: inline-block; }
    .top-avatar { width: 32px; height: 32px; }
    .content { width: 100%; max-width: 1540px; margin: 0 auto; padding: 26px 30px 48px; }
    @media (max-width: 800px) {
      .admin-shell { grid-template-columns: 1fr; }
      .sidebar { position: static; height: auto; min-height: 0; padding: 12px; }
      .brand { padding: 4px 6px 12px; }
      .nav { display: flex; overflow-x: auto; }
      .nav a { white-space: nowrap; padding: 9px 10px; font-size: .84rem; }
      .nav-label, .side-bottom { display: none; }
      .topbar { height: 52px; padding: 0 16px; }
      .content { padding: 18px 14px 36px; }
    }
  `],
})
export class AdminLayoutComponent {
  readonly auth = inject(AuthService);
  get initials(): string {
    const name = this.auth.displayName().trim();
    return name ? name.split(/\s+/).slice(0, 2).map(x => x[0]).join('').toUpperCase() : 'AD';
  }
}
