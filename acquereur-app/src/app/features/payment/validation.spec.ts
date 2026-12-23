import { FormControl } from '@angular/forms';
import { expect, it } from 'vitest';
import { validPan, validDate } from './validation';

it('valide Luhn et la date avant transmission',()=>{
  expect(validPan(new FormControl('4000 0000 0000 0002'))).toBeNull();
  expect(validPan(new FormControl('4000 0000 0000 0001'))).toBeTruthy();
  expect(validDate(new FormControl('00/40'))).toBeTruthy();
  expect(validDate(new FormControl('01/20'))).toBeTruthy();
  expect(validDate(new FormControl('12/45'))).toBeNull();
});
