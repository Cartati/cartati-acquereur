import { definePreset } from '@primeuix/themes';
import Aura from '@primeuix/themes/aura';

export const Cartati = definePreset(Aura, {
  semantic: {
    primary: {
      50: 'var(--ct-bg-brand-subtle)', 100: 'var(--ct-bg-surface-alt)',
      200: 'var(--ct-border-default)', 300: 'var(--ct-border-strong)', 400: 'var(--ct-border-focus)',
      500: 'var(--ct-bg-brand)', 600: 'var(--ct-bg-brand)', 700: 'var(--ct-bg-brand)',
      800: 'var(--ct-text-info)', 900: 'var(--ct-text-primary)', 950: 'var(--ct-text-primary)'
    },
    colorScheme: Object.fromEntries(['light','dark'].map(mode => [mode, {
      primary: {color:'var(--ct-bg-brand)', contrastColor:'var(--ct-text-on-brand)', hoverColor:'var(--ct-bg-brand)'},
      highlight: {background:'var(--ct-bg-accent)', color:'var(--ct-text-on-accent)'},
      formField: { background:'var(--ct-bg-surface)', color:'var(--ct-text-primary)',
        borderColor:'var(--ct-border-default)', focusBorderColor:'var(--ct-border-focus)' }
    }]))
  }
});
