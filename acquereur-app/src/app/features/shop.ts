import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Api, Product, Order } from '../core/api';
import { Preferences } from '../core/preferences';
import { Mad } from '../shared/amount';
import { CtButton } from '../shared/components';

@Component({
  imports:[TranslatePipe,Mad,CtButton],
  template:`<section class="shop stack">
    <h1>{{'demo'|translate}}</h1>
    @if(error()){<div class="error" role="alert">{{error()|translate}}</div>}
    <div class="products">
    @for(item of products();track item.id){
      <article class="panel stack" [id]="item.id">
        <div class="symbol"><img src="/figma/6d8ca5e162de8f24.svg" alt=""></div>
        <h2>{{item.id|translate}}</h2>
        <span class="amount money">{{item.prix|mad:p.lang()}}</span>
        <button ctButton [disabled]="busy()" (click)="order(item.id)">{{'buy'|translate}}</button>
      </article>
    }@empty{ @if(!error()){<p role="status">{{'busy'|translate}}</p>} }
    </div>
  </section>`,
  styles:`.shop{max-width:1140px;margin:6vh auto;padding-inline:24px;gap:32px}
    .products{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(280px,100%),1fr));gap:20px}
    .symbol{background:var(--ct-bg-brand-subtle);width:64px;height:64px;border-radius:14px;display:grid;place-items:center}
    .amount{font-size:26px}`
})
export class Shop {
  api=inject(Api); p=inject(Preferences); router=inject(Router);
  products=signal<Product[]>([]); busy=signal(false); error=signal('');
  constructor(){this.api.get<Product[]>('produits').then(v=>this.products.set(v)).catch(e=>this.error.set(this.api.message(e)))}
  async order(produit:string){
    if(this.busy())return;
    this.busy.set(true);
    try{
      const c=await this.api.post<Order>('commandes',{produit});
      await this.router.navigate(['/paiement',c.commandeId]);
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }
}
