import { Component, inject, input, signal, OnInit, OnDestroy } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Api, Payment } from '../../core/api';
import { Preferences } from '../../core/preferences';
import { Mad } from '../../shared/amount';
import { CtButton, Status } from '../../shared/components';

@Component({
  selector:'ct-result',imports:[TranslatePipe,ReactiveFormsModule,CtButton,Status,RouterLink,Mad],
  templateUrl:'./result.html',styleUrl:'./result.css'
})
export class Result implements OnInit, OnDestroy {
  initial=input.required<Payment>();
  api=inject(Api);
  p=inject(Preferences);
  current=signal<Payment|null>(null);
  error=signal('');
  busy=signal(false);
  code=new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.pattern(/^\d{6}$/)]});
  seconds=signal(0);
  private timer?:ReturnType<typeof setInterval>;
  private tries=0;
  private next=0;
  private submitting=false;

  ngOnInit(){
    this.current.set(this.initial());
    this.tick();
    this.timer=setInterval(()=>this.tick(),1000);
  }
  ngOnDestroy(){clearInterval(this.timer);this.code.reset()}
  print(){window.print()}

  private tick(){
    const payment=this.current()!;
    const expires=payment.otpFin?Date.parse(payment.otpFin):0;
    this.seconds.set(Math.max(0,Math.ceil((expires-Date.now())/1000)));
    if(payment.statut==='OTP_REQUIS' && !this.seconds()) this.code.reset();
    if(this.pending(payment) && !this.busy() && this.tries<12 && ++this.next>=5){
      this.next=0;
      this.tries++;
      void this.update();
    }
  }

  pending(payment:Payment){
    return payment.statut==='EN_ATTENTE' || (payment.statut==='OTP_REQUIS' &&
      (!!payment.operation || !this.seconds() || this.submitting));
  }

  remaining(){
    return [Math.floor(this.seconds()/60),this.seconds()%60].map(n=>String(n).padStart(2,'0')).join(':');
  }

  async update(otp=false){
    const payment=this.current()!;
    if(this.busy() || (otp && (this.code.invalid || this.pending(payment)))) return;
    this.busy.set(true);
    this.error.set('');
    const url='transactions/'+payment.transactionId;
    const code=this.code.value;
    this.code.reset();
    if(otp)this.submitting=true;
    try{
      const result=otp ? await this.api.post<Payment>(url+'/otp',{code}) : await this.api.get<Payment>(url);
      this.current.set(result);
      if(result.operation || result.statut!=='OTP_REQUIS') this.submitting=false;
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }
}
