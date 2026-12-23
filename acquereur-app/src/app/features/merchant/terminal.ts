import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Api, Order } from '../../core/api';
import { Preferences } from '../../core/preferences';
import { CtButton, CtField } from '../../shared/components';
import { cents, Mad } from '../../shared/amount';

@Component({
  selector:'ct-terminal',imports:[Mad,ReactiveFormsModule,TranslatePipe,CtButton,CtField],
  template:`
  <section class="pos">
    <form class="stack" (submit)="$event.preventDefault(); create()">
      <span>Atlas Informatique · TPE-01</span>
      <div class="panel stack">
        <label>{{'amount'|translate}}<input ctField [formControl]="amount" inputmode="decimal" dir="ltr" placeholder="0,00"></label>
        <bdi class="amount money">{{cents(amount.value)|mad:p.lang()}}</bdi>
        <div class="two">
          <button type="button" ctButton (click)="qr.set(false)" [class.secondary]="qr()">{{'card'|translate}}</button>
          <button type="button" ctButton (click)="qr.set(true)" [class.secondary]="!qr()">{{'qr'|translate}}</button>
        </div>
        @if(qr()){<div class="warning" role="status"><img src="/figma/352bfcf8c2f83756.svg" alt="">{{'qrUnavailable'|translate}}</div>}
      </div>
      @if(error()){<div class="error" role="alert">{{error()|translate}}</div>}
      <div class="two">
        <button type="button" ctButton class="danger" (click)="clear()" [disabled]="busy()">{{'cancel'|translate}}</button>
        <button ctButton class="accent" [disabled]="busy()||qr()||!cents(amount.value)">{{'confirm'|translate}}</button>
      </div>
    </form>
    <div class="stack"><h1>{{'pos'|translate}}</h1><p>{{'posInfo'|translate}}</p>
      <div class="row"><img class="adaptive" src="/figma/1042b1a9d7f3d2cf.svg" alt="">{{'privacy'|translate}}</div>
      <div class="row"><img class="adaptive" src="/figma/0f7242674889e406.svg" alt="">{{'waiting'|translate}}</div>
    </div>
  </section>`,
  styles:`.pos{display:grid;grid-template-columns:minmax(320px,400px) minmax(0,480px);align-items:center;gap:52px;justify-content:center;margin-block:6vh}
  form{background:var(--ct-bg-brand);border-radius:36px;padding:24px;color:var(--ct-text-on-brand)}
  .panel{color:var(--ct-text-primary);text-align:center;gap:24px;min-height:340px;justify-content:center}
  @media(max-width:950px){.pos{grid-template-columns:1fr;gap:24px;margin-block:20px}form{padding:16px}.button{padding:8px}}`
})
export class Terminal {
  amount=new FormControl('',{nonNullable:true});
  api=inject(Api);router=inject(Router);p=inject(Preferences);
  qr=signal(false);busy=signal(false);error=signal('');cents=cents;
  clear(){this.amount.reset();this.qr.set(false);this.error.set('')}
  async create(){
    const montant=cents(this.amount.value);
    if(!montant||this.qr()||this.busy())return;
    this.busy.set(true);
    try{
      const order=await this.api.post<Order>('commercant/terminal',{montant});
      await this.router.navigate(['/paiement',order.commandeId]);
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }
}
