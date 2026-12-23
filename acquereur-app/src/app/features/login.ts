import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';
import { Api, Session } from '../core/api';
import { CtButton, CtField } from '../shared/components';

@Component({
  imports:[ReactiveFormsModule,TranslatePipe,CtButton,CtField],
  template:`
  <form class="panel stack" [formGroup]="form" (ngSubmit)="submit()">
    <img width="42" src="/figma/c6eded3c37d4bca1.svg" alt="">
    <h1>{{(session.temporary()?'change':'auth')|translate}}</h1>
    <p>{{(session.temporary()?'passwordRule':'loginHelp')|translate}}</p>
    @if (!session.temporary()){
      <label>{{'phone'|translate}}<input ctField dir="ltr" formControlName="phone" autocomplete="username" inputmode="tel"></label>
    }
    <label>{{'password'|translate}}<input ctField type="password" formControlName="password" autocomplete="current-password"></label>
    @if(session.temporary()){
      <label>{{'newPassword'|translate}}<input ctField type="password" formControlName="next" autocomplete="new-password"></label>
    }
    @if(error()){<div role="alert" class="error">{{error()|translate}}</div>}
    <button ctButton [disabled]="busy()">{{(busy()?'busy':session.temporary()?'change':'auth')|translate}}</button>
  </form>`,
  styles:'form {width:min(92%,460px);margin:6vh auto;padding:42px;align-items:stretch} img {align-self:center}'
})
export class Login {
  session=inject(Session);
  api=inject(Api);
  router=inject(Router);
  error=signal('');
  busy=signal(false);
  form=inject(FormBuilder).nonNullable.group({phone:['',[Validators.pattern(/^0[567]\d{8}$/),Validators.required]],password:['',Validators.required],next:['']});
  async submit(){
    if(this.busy())return;
    if(this.form.invalid){this.error.set('VALIDATION_ERROR');return}
    this.busy.set(true);
    this.error.set('');
    const {phone,password,next}=this.form.getRawValue();
    this.form.patchValue({password:'',next:''});
    try {
      const change = this.session.temporary();
      if(change) await firstValueFrom(this.api.http.post('/api/auth/change-password',{currentPassword:password,newPassword:next}));
      const response=await firstValueFrom(this.api.http.post<{token:string;passwordChangeRequired:boolean}>('/api/auth/login',
        {phoneNumber:phone,password:change?next:password}));
      if(!response.token) throw new Error();
      this.session.token.set(response.token);
      this.session.temporary.set(response.passwordChangeRequired);
      if(!response.passwordChangeRequired) await this.router.navigateByUrl(this.session.returnTo);
    }catch(e){this.error.set(this.api.message(e))}
    finally{this.busy.set(false)}
  }
}
