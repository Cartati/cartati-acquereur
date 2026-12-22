import { Injectable, inject, signal } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';

@Injectable({providedIn:'root'})
export class Preferences {
  private translator = inject(TranslateService);
  private media = window.matchMedia?.('(prefers-color-scheme: dark)');
  lang = signal('fr');
  theme = signal('system');
  dark = signal(false);

  constructor() {
    this.language(localStorage.getItem('ct-lang') || 'fr');
    this.mode(localStorage.getItem('ct-theme') || 'system');
    this.media?.addEventListener('change', () => this.mode(this.theme()));
  }

  language(value:string) {
    const lang = ['fr','en','ar'].includes(value) ? value : 'fr';
    this.translator.use(lang);
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === 'ar' ? 'rtl' : 'ltr';
    this.lang.set(lang);
    localStorage.setItem('ct-lang',lang);
  }

  mode(value:string) {
    const mode = ['light','dark','system'].includes(value) ? value : 'system';
    this.theme.set(mode);
    this.dark.set(mode === 'dark' || mode === 'system' && !!this.media?.matches);
    document.documentElement.dataset['theme'] = this.dark() ? 'dark' : 'light';
    localStorage.setItem('ct-theme',mode);
  }

  date(value:string, kind:'short'|'day'|'long' = 'short') {
    const options:Intl.DateTimeFormatOptions = kind === 'day' ? {weekday:'short'} :
      kind === 'long' ? {dateStyle:'full'} : {dateStyle:'short',timeStyle:'short'};
    return new Intl.DateTimeFormat(this.lang(),{...options,timeZone:'UTC',numberingSystem:'latn'}).format(new Date(value));
  }
}
