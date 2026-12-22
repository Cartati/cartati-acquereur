import { Pipe, PipeTransform } from '@angular/core';

export function cents(value: string) {
  const parts = /^(\d{1,13})(?:[.,](\d{1,2}))?$/.exec(value.trim());
  if (!parts) return 0;
  const amount = Number(parts[1]) * 100 + Number((parts[2] || '').padEnd(2,'0'));
  return Number.isSafeInteger(amount) ? amount : 0;
}

@Pipe({name:'mad'})
export class Mad implements PipeTransform {
  transform(value: number, lang: string) {
    if (!Number.isSafeInteger(value)) return '—';
    const absolute = Math.abs(value);
    const units = Math.trunc(absolute / 100).toLocaleString(lang === 'en' ? 'en-US' : 'fr-FR');
    const number = (value < 0 ? '−' : '') + units + (lang === 'en' ? '.' : ',') + String(absolute % 100).padStart(2,'0');
    return lang === 'en' ? 'MAD ' + number : number + (lang === 'ar' ? ' درهم' : ' MAD');
  }
}
