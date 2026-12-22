import { Component, Directive, input } from '@angular/core';
import { ButtonDirective } from 'primeng/button';
import { InputText } from 'primeng/inputtext';
import { TranslatePipe } from '@ngx-translate/core';

@Directive({ selector:'button[ctButton]', hostDirectives:[ButtonDirective], host:{class:'button'} })
export class CtButton {}

@Directive({ selector:'input[ctField]', hostDirectives:[InputText], host:{class:'field'} })
export class CtField {}

@Component({
  selector:'ct-status', imports:[TranslatePipe],
  template:`<span class="badge" [attr.data-status]="status()"><img [src]="icons[status()]" alt="">{{status()|translate}}</span>`
})
export class Status {
  status = input.required<string>();
  icons: Record<string,string> = {
    EN_ATTENTE:'/figma/35c1e08ce063ea85.svg', OTP_REQUIS:'/figma/35c1e08ce063ea85.svg', AUTORISEE:'/figma/2ce72997032488f1.svg', REFUSEE:'/figma/be97daefc90118e8.svg',
    CAPTUREE:'/figma/549d95bc31d2a966.svg', ANNULEE:'/figma/d942b9e1b2543c4a.svg', REMBOURSEE:'/figma/650298ce0db06664.svg'
  };
}

@Component({
  selector:'ct-card', imports:[TranslatePipe],
  template:`<div class="bank-card" dir="ltr" [attr.data-kind]="kind()" aria-hidden="true">
    <img class="pattern" src="/figma/39f52298092ebc65.svg" alt=""><img class="arch" src="/figma/37aeb34eaf2c7b37.svg" alt="">
    <strong>CARTATI</strong><small>{{kind()|translate}}</small><i></i>
    <b>{{preview()}}</b><small>{{holder()}} &nbsp; {{expiry()}}</small>
  </div>`
})
export class Card {
  kind = input<'CLASSIQUE'|'PREPAYEE'|'VIRTUELLE'>('CLASSIQUE');
  number = input('');
  holder = input('');
  expiry = input('');
  preview() {
    const pan = this.number().replace(/\D/g,'');
    const end = pan.length >= 13 ? pan.slice(-4) : '••••';
    return pan.slice(0,4).padEnd(4,'•') + ' •••• •••• ' + end;
  }
}
