import { inject, Injectable, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, firstValueFrom, throwError, timeout } from 'rxjs';
import { TranslateService } from '@ngx-translate/core';

export const base = '/api/acquereur/v1/';
export interface Product {id:string; prix:number; livraison:number}
export interface Order {commandeId:string; produit:string; montant:number; typePaiement:string; expireLe:string; transactionId:string|null}
export interface Payment {
  transactionId:string; commandeId:string; montant:number; montantRembourse:number; carteMasquee:string;
  statut:string; codeRefus:string|null; numeroAutorisation:string|null; creeLe:string; majLe:string;
  typePaiement:string; otpFin:string|null; operation:string|null;
}
export interface Page {transactions:Payment[];total:number;pages:number}
export interface Detail {paiement:Payment;historique:{statut:string;dateHeure:string;centimesRembourses:number}[]}
export interface Day {date:string; totaux:{statut:string;nombre:number;montant:number}[]; net:number}
export interface Week {jours:Day[];refus:Record<string,number>;enAttente:number}

@Injectable({providedIn:'root'})
export class Session {
  token = signal('');
  temporary = signal(false);
  returnTo = '/boutique';
  private router = inject(Router);
  reset(restore=false) {
    this.returnTo = restore && this.router.url !== '/connexion' ? this.router.url : '/boutique';
    this.token.set('');
    this.temporary.set(false);
    this.router.navigateByUrl('/connexion');
  }
}

export const secure:CanActivateFn = (_,state) => {
  const session = inject(Session);
  if (session.token() && !session.temporary()) return true;
  session.returnTo = state.url;
  return inject(Router).parseUrl('/connexion');
};

export const headers:HttpInterceptorFn = (req,next) => {
  if (!req.url.startsWith('/api/')) return next(req);
  const session = inject(Session);
  const token = session.token();
  const auth = req.url !== '/api/auth/login' && token;
  const h:Record<string,string> = {'Accept-Language':document.documentElement.lang,'X-Correlation-Id':crypto.randomUUID()};
  if (auth) h['Authorization']='Bearer '+token;
  return next(req.clone({setHeaders:h})).pipe(timeout(15000),catchError(err=>{
    if(auth && err.status===401 && token === session.token()) session.reset(true);
    return throwError(()=>err);
  }));
};

@Injectable({providedIn:'root'})
export class Api {
  http = inject(HttpClient);
  private translator = inject(TranslateService);
  get<T>(path:string){return firstValueFrom(this.http.get<T>(base+path))}
  post<T>(path:string,body:unknown){return firstValueFrom(this.http.post<T>(base+path,body))}
  message(error:unknown){
    const code = error instanceof HttpErrorResponse && error.error?.code;
    return typeof code === 'string' && /^[A-Z_]+$/.test(code) && this.translator.instant(code)!==code ? code : 'technical';
  }
}
