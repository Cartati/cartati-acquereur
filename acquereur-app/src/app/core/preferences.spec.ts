import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { it,expect } from 'vitest';
import { Preferences } from './preferences';
import fr from '../../../public/i18n/fr.json';
import en from '../../../public/i18n/en.json';
import ar from '../../../public/i18n/ar.json';

it('garde les clés et bascule RTL sans rechargement',()=>{
  expect(Object.keys(ar)).toEqual(Object.keys(fr));
  expect(Object.keys(en)).toEqual(Object.keys(fr));
  TestBed.configureTestingModule({providers:[provideTranslateService()]});
  const p=TestBed.inject(Preferences);
  p.language('ar');
  p.mode('dark');
  expect(document.documentElement.dir).toBe('rtl');
  expect(document.documentElement.dataset['theme']).toBe('dark');
  expect(localStorage.getItem('ct-lang')).toBe('ar');
  p.language('fr');
  expect(document.documentElement.dir).toBe('ltr');
});
