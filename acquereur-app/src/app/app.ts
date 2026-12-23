import { Component, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { PreferencesBar } from './shared/preferences';
import { Session } from './core/api';

@Component({
  selector:'ct-root', imports:[TranslatePipe, PreferencesBar, RouterLink, RouterOutlet],
  template:`
  @if(!merchant()){
    <header>
      <div class="between">
        <a routerLink="/boutique" class="brand row"><img src="/figma/c6eded3c37d4bca1.svg" alt="">Atlas Informatique</a>
        <nav class="row">
          @if(session.token() && !session.temporary()){
            <a routerLink="/boutique" fragment="ATLAS_PRO">{{'computers'|translate}}</a>
            <a routerLink="/boutique" fragment="SSD">{{'parts'|translate}}</a>
            <a routerLink="/boutique" fragment="SOURIS">{{'accessories'|translate}}</a>
            <a routerLink="/commercant/dashboard">{{'merchant'|translate}}</a>
            <button (click)="session.reset()">{{'logout'|translate}}</button>
          }
        </nav>
        <ct-preferences/>
      </div>
    </header>
  }
  <main><router-outlet/></main>`,
  styles:`
  header{background:var(--ct-bg-surface);border-block-end:1px solid var(--ct-border-default)}
  header>div{width:min(89%,1280px);margin:auto;min-height:78px;gap:32px;padding-block:14px}
  .brand{font-size:18px;font-weight:600;color:inherit}
  nav{flex:1;justify-content:flex-end;gap:28px}
  nav a,nav button{color:var(--ct-text-secondary)}
  @media(max-width:980px){nav{order:3;flex-basis:100%;justify-content:start;gap:14px;font-size:12px}nav:empty{display:none}header>div{gap:12px;width:92%}}
  `
})
export class App {
  session=inject(Session);
  merchant=signal(false);
  constructor(){
    inject(Router).events.subscribe(e=>{
      if(e instanceof NavigationEnd) this.merchant.set(e.urlAfterRedirects.startsWith('/commercant/'));
    });
  }
}
