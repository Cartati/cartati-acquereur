import {TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {provideTranslateService} from '@ngx-translate/core';
import {App} from './app';
import {it,expect} from 'vitest';

it('monte la navigation de la boutique',()=>{
  TestBed.configureTestingModule({providers:[provideRouter([]),provideTranslateService()]});
  const fixture=TestBed.createComponent(App);
  fixture.detectChanges();
  expect(fixture.nativeElement.querySelector('main')).toBeTruthy();
});
