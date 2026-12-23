import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Api, base, Day, Page, Session, Week } from '../../core/api';
import { Preferences } from '../../core/preferences';
import { PreferencesBar } from '../../shared/preferences';
import { CtButton, CtField, Status } from '../../shared/components';
import { Mad } from '../../shared/amount';
import { Terminal } from './terminal';
import { Actions } from './actions';

@Component({
 imports:[TranslatePipe, FormsModule, Mad, RouterLink, PreferencesBar, CtButton, CtField, Status, Terminal, Actions],
 templateUrl:'./merchant.html',styleUrl:'./merchant.css'
})
export class Merchant {
  readonly links=[
    ['dashboard','/figma/f2b4c78fcdf8ba03.svg'],['transactions','/figma/923a4b18754e7211.svg'],['refunds','/figma/83db0eadd1d561b0.svg'],
    ['statements','/figma/cd1a633d65330cc9.svg'],['terminal','/figma/22996a034bf38755.svg'],['settings','/figma/4a488a3a97221bcd.svg']
  ];
  readonly filters=['EN_ATTENTE','OTP_REQUIS','AUTORISEE','CAPTUREE','REFUSEE','ANNULEE','REMBOURSEE'];
  readonly metrics=['CAPTUREE','REMBOURSEE','ANNULEE','net'];
  p=inject(Preferences);session=inject(Session);api=inject(Api);
  section=signal('dashboard');error=signal('');busy=signal(false);
  page=signal<Page|null>(null);week=signal<Week|null>(null);day=signal<Day|null>(null);
  query={du:'',au:'',statut:'',reference:''};
  index=0;
  date=new Date().toISOString().slice(0,10);
  private request=0;

  constructor(){
    inject(ActivatedRoute).paramMap.pipe(takeUntilDestroyed()).subscribe(params=>{
      const name=params.get('section')!;
      this.section.set(this.links.some(([key])=>key===name)?name:'dashboard');
      this.query={du:'',au:'',statut:name==='refunds'?'REMBOURSEE':'',reference:''};
      this.date=new Date().toISOString().slice(0,10);
      this.page.set(null);this.week.set(null);this.day.set(null);
      void this.load();
    });
  }

  async load(page=0){
    const current=++this.request;
    this.index=page;
    this.busy.set(true);this.error.set('');
    const section=this.section();
    try{
      if(section==='dashboard'){
        const [week,latest]=await Promise.all([this.api.get<Week>('commercant/dashboard/'+this.date),
          this.api.get<Page>('commercant/transactions?taille=4')]);
        if(current===this.request){this.week.set(week);this.day.set(week.jours.at(-1)!);this.page.set(latest)}
      }else if(section==='statements'){
        this.day.set(null);
        const day=await this.api.get<Day>('commercant/releves/'+this.date);
        if(current===this.request)this.day.set(day);
      }else if(section==='transactions'||section==='refunds'){
        const params=new URLSearchParams({page:String(page),taille:'8'});
        for(const [key,value] of Object.entries(this.query))if(value)params.set(key,value);
        this.page.set(null);
        const result=await this.api.get<Page>('commercant/transactions?'+params);
        if(current===this.request)this.page.set(result);
      }else {
        await this.api.get('commercant/transactions?taille=1');
      }
    }catch(e){if(current===this.request)this.error.set(this.api.message(e))}
    finally{if(current===this.request)this.busy.set(false)}
  }

  async csv(){
    try{
      const blob=await firstValueFrom(this.api.http.get(base+'commercant/releves/'+this.date+'/csv',{responseType:'blob'}));
      const link=document.createElement('a');
      link.href=URL.createObjectURL(blob);link.download='CARTATI-'+this.date+'.csv';link.click();
      setTimeout(()=>URL.revokeObjectURL(link.href),1000);
    }catch(e){this.error.set(this.api.message(e))}
  }

  print(){window.print()}
  count(key:string){return this.day()?.totaux.find(t=>t.statut===key)?.nombre||0}
  amount(key:string){return this.day()?.totaux.find(t=>t.statut===key)?.montant||0}
  rate(){
    const total=this.count('AUTORISEE')+this.count('REFUSEE');
    return total?Math.round(1000*this.count('AUTORISEE')/total)/10:0;
  }
  reasons(){return Object.entries(this.week()?.refus||{}).sort((a,b)=>b[1]-a[1])}
  max(){return Math.max(1,...(this.week()?.jours.map(d=>Math.abs(d.net))||[]))}
}
