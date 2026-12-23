import { Result } from './result';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Api, Order, Payment, Product } from '../../core/api';
import { Preferences } from '../../core/preferences';
import { Mad } from '../../shared/amount';
import { Card, CtButton, CtField } from '../../shared/components';
import { validDate, validPan } from './validation';

@Component({
  imports:[Result,ReactiveFormsModule,RouterLink,TranslatePipe,Mad,Card,CtButton,CtField],
  templateUrl:'./checkout.html',styleUrl:'./checkout.css'
})
export class Checkout {
  api=inject(Api);
  p=inject(Preferences);
  readonly id=inject(ActivatedRoute).snapshot.paramMap.get('id')!;
  private destroy=inject(DestroyRef);
  private builder=inject(FormBuilder).nonNullable;
  order=signal<Order|null>(null);
  item=signal<Product|undefined>(undefined);
  result=signal<Payment|null>(null);
  busy=signal(false);
  error=signal('');
  form=this.builder.group({
    numero:['',validPan], expiration:['',validDate], cvv:['',Validators.pattern(/^\d{3}$/)],
    holder:['',[Validators.required,Validators.pattern(/.*\S.*/)]]
  });
  constructor(){
    this.form.controls.cvv.addValidators(Validators.required);
    this.form.controls.cvv.updateValueAndValidity();
    void this.load();
    this.destroy.onDestroy(()=>this.form.reset());
  }

  async load(){
    this.busy.set(true);
    this.error.set('');
    try{
      const order=await this.api.get<Order>('commandes/'+this.id);
      if(order.transactionId){
        this.result.set(await this.api.get<Payment>('transactions/'+order.transactionId));
      }else if(order.typePaiement==='EN_LIGNE'){
        const products=await this.api.get<Product[]>('produits');
        this.item.set(products.find(v=>v.id===order.produit));
      }
      this.order.set(order);
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }

  async pay(){
    if(this.busy()||this.result()||!this.order())return;
    this.form.markAllAsTouched();
    if(this.form.invalid){this.error.set('VALIDATION_ERROR');return}
    this.busy.set(true);
    this.error.set('');
    const {numero,expiration,cvv}=this.form.getRawValue();
    this.form.reset();
    try{
      this.result.set(await this.api.post<Payment>('commandes/'+this.id+'/paiement',{
        montant:this.order()!.montant,carte:{numero:numero.replace(/ /g,''),expiration,cvv}
      }));
    }catch(e){
      this.error.set(this.api.message(e));
      this.order.set(null);
    }finally{this.busy.set(false)}
  }
}
