import { Component, ElementRef, inject, output, signal, viewChild } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Api, Detail, Payment } from '../../core/api';
import { Preferences } from '../../core/preferences';
import { CtButton, CtField, Status } from '../../shared/components';
import { cents, Mad } from '../../shared/amount';

@Component({
  selector:'ct-actions', imports:[TranslatePipe,ReactiveFormsModule,Status,Mad,CtButton,CtField],
  templateUrl:'./actions.html',
  styles:`
  dialog {width:min(94%,520px);padding:32px;max-height:92dvh}
  dialog::backdrop {background:var(--ct-overlay)}
  .summary{background:var(--ct-bg-surface-alt);border-radius:12px;padding:16px;gap:8px}
  .summary bdi{overflow-wrap:anywhere}
  .choices button{padding:12px;font-size:13px}
  .choices button:not(.secondary){background:var(--ct-bg-brand-subtle);color:var(--ct-text-brand);border-color:var(--ct-border-brand)}
  .foot{justify-content:end}
  @media(max-width:560px){dialog{padding:18px}.choices{grid-template-columns:1fr}}
  `
})
export class Actions {
  dialog=viewChild.required<ElementRef<HTMLDialogElement>>('modal');
  api=inject(Api);p=inject(Preferences);
  target=signal<Payment|null>(null);
  history=signal<Detail['historique']>([]);
  changed=output<void>();
  mode=signal<'refund'|'confirmCancel'|'detail'>('detail');
  partial=signal(false);busy=signal(false);error=signal('');
  amount=new FormControl('',{nonNullable:true});
  private key='';

  async open(payment:Payment, mode:'refund'|'confirmCancel'|'detail'){
    if(this.busy())return;
    this.mode.set(mode);
    this.key=crypto.randomUUID();
    this.amount.reset();this.partial.set(false);this.error.set('');
    this.history.set([]);this.target.set(payment);
    this.dialog().nativeElement.showModal();
    if(mode==='detail') await this.detail();
  }

  balance(){const t=this.target()!;return t.montant-t.montantRembourse}
  value(){return this.partial()?cents(this.amount.value):this.balance()}
  close(){if(!this.busy())this.dialog().nativeElement.close()}

  private async detail(){
    this.busy.set(true);
    try{
      const d=await this.api.get<Detail>('commercant/transactions/'+this.target()!.transactionId);
      this.target.set(d.paiement);this.history.set(d.historique);
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }

  async confirm(){
    if(this.busy())return;
    const id=this.target()!.transactionId;
    const refund=this.mode()==='refund';
    if(refund && (this.value()<=0||this.value()>this.balance())){this.error.set('MONTANT_DEPASSE');return}
    this.busy.set(true);this.error.set('');
    const path=refund?'remboursements':this.mode()==='detail'?'actualisation':'annulation';
    try{
      const updated=await this.api.post<Payment>('commercant/transactions/'+id+'/'+path,
        refund?{cle:this.key,montant:this.value()}:null);
      this.target.set(updated);
      this.changed.emit();
      this.mode.set('detail');
      await this.detail();
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }
}
