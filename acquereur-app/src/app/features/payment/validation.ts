import { AbstractControl } from '@angular/forms';

export function validPan(control: AbstractControl) {
  const pan = String(control.value).replace(/ /g,'');
  if (!/^[0-9]{13,19}$/.test(pan) || /^0+$/.test(pan)) return {pan:true};
  const sum = Array.from(pan).reverse().reduce((sum,digit,i)=>{
    const n = Number(digit) * (i % 2 ? 2 : 1);
    return sum + (n>9 ? n-9 : n);
  },0);
  return sum % 10 === 0 ? null : {pan:true};
}

export function validDate(control: AbstractControl) {
  const match = /^(0[1-9]|1[0-2])\/(\d{2})$/.exec(control.value);
  return match && Date.UTC(2000+Number(match[2]),Number(match[1]),1)>Date.now() ? null : {expiry:true};
}
