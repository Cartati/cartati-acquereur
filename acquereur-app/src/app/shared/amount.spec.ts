import { it, expect } from 'vitest';
import { Mad, cents } from './amount';

it('refuse les fractions et conserve le centime', () => {
  expect(cents('8,01')).toBe(801);
  expect(cents('8.001')).toBe(0);
  expect(cents('1e5')).toBe(0);
  expect(new Mad().transform(850000,'en')).toBe('MAD 8,500.00');
  expect(new Mad().transform(850000,'ar').replace(/\s/g,' ')).toBe('8 500,00 درهم');
});
