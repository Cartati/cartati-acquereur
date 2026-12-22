import { TestBed } from '@angular/core/testing';
import { App } from './app';
import { it, expect } from 'vitest';

it('monte le composant racine', () => {
  const fixture = TestBed.createComponent(App);
  fixture.detectChanges();
  expect(fixture.nativeElement.querySelector('main')).toBeTruthy();
});
