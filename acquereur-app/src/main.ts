import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withInMemoryScrolling } from '@angular/router';
import { providePrimeNG } from 'primeng/config';
import { provideTranslateService } from '@ngx-translate/core';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { App } from './app/app';
import { Cartati } from './app/shared/theme';
import { headers, secure } from './app/core/api';

bootstrapApplication(App, {providers:[
  provideHttpClient(withInterceptors([headers])),
  provideRouter([
    {path:'connexion',loadComponent:()=>import('./app/features/login').then(m=>m.Login)},
    {path:'boutique',canActivate:[secure],loadComponent:()=>import('./app/features/shop').then(m=>m.Shop)},
    {path:'commercant/:section',canActivate:[secure],loadComponent:()=>import('./app/features/merchant/merchant').then(m=>m.Merchant)},
    {path:'paiement/:id',canActivate:[secure],loadComponent:()=>import('./app/features/payment/checkout').then(m=>m.Checkout)},
    {path:'**',redirectTo:'boutique'}
  ],withInMemoryScrolling({anchorScrolling:'enabled',scrollPositionRestoration:'top'})),
  provideTranslateService({fallbackLang:'fr',loader:provideTranslateHttpLoader({prefix:'/i18n/',suffix:'.json'})}),
  providePrimeNG({theme:{preset:Cartati,options:{darkModeSelector:'[data-theme=dark]',cssLayer:{name:'primeng',order:'primeng'}}}})
]});
