import { Component, inject } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { Preferences } from '../core/preferences';

@Component({
  selector:'ct-preferences', imports:[TranslatePipe],
  template:`
    <div class="row">
      <label class="locale">
        <img class="adaptive" src="/figma/537ed1a22267c9ee.svg" alt="">
        <select #lang [attr.aria-label]="'language'|translate" [value]="p.lang()" (change)="p.language(lang.value)">
          <option value="fr">FR</option><option value="en">EN</option><option value="ar">AR</option>
        </select>
        <img class="adaptive" src="/figma/7286abab37b53925.svg" alt="">
      </label>
      <div class="modes" role="group" [attr.aria-label]="'theme'|translate">
        @for(mode of ['light','dark','system']; track mode){
          <button [attr.title]="mode|translate" [attr.aria-label]="mode|translate"
             [attr.aria-pressed]="p.theme()===mode" (click)="p.mode(mode)">
            @if(mode==='system'){<img src="/figma/6d8ca5e162de8f24.svg" width="16" alt="">}
            @else {<img [src]="mode==='light'?'/figma/6638e1c66ed98335.svg':'/figma/d25473bca35b33bb.svg'" alt="">}
          </button>
        }
      </div>
    </div>`,
  styles:`
  .locale,.modes {display:flex;position:relative;align-items:center;border:1px solid var(--ct-border-default);border-radius:30px;background:var(--ct-bg-surface);height:38px}
  .locale {padding-inline:12px;gap:6px}
  select {appearance:none;border:0;background:transparent;padding:0;font-size:14px;min-height:36px;width:25px;text-align:center}
  option {background:var(--ct-bg-surface)}
  .modes {padding:3px;gap:2px;background:var(--ct-bg-surface-alt)}
  button {width:30px;height:30px;border-radius:50%;display:grid;place-items:center}
  button[aria-pressed=true]{background:var(--ct-bg-brand)}
  button[aria-pressed=true] img,:host-context([data-theme=dark]) button img {filter:brightness(0) invert(1)}
  button[aria-pressed=false] img {filter:brightness(.5)}
  `
})
export class PreferencesBar {p = inject(Preferences)}
