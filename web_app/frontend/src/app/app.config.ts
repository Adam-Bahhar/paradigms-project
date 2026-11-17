import {
  ApplicationConfig,
  provideAppInitializer,
  inject,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { routes } from './app.routes';
import { Api } from './core/api';
import { providePrimeNG } from 'primeng/config';
import { ConfirmationService } from 'primeng/api';
import AuraBase from '@primeuix/themes/aura/base';
import AuraButton from '@primeuix/themes/aura/button';
import AuraDrawer from '@primeuix/themes/aura/drawer';
import AuraDialog from '@primeuix/themes/aura/dialog';
import AuraConfirmDialog from '@primeuix/themes/aura/confirmdialog';
import { definePreset } from '@primeuix/themes';
const ExecutiveNavy = definePreset(
  {
    ...AuraBase,
    components: {
      button: AuraButton,
      drawer: AuraDrawer,
      dialog: AuraDialog,
      confirmdialog: AuraConfirmDialog,
    },
  },
  {
    semantic: {
      primary: {
        50: '#f0f5fa',
        100: '#dce7f2',
        200: '#bdcfe1',
        300: '#92afcc',
        400: '#678aac',
        500: '#365c83',
        600: '#2c4b6c',
        700: '#243e59',
        800: '#1e334b',
        900: '#172b45',
        950: '#102034',
      },
    },
  },
);
export const appConfig: ApplicationConfig = {
  providers: [
    ConfirmationService,
    providePrimeNG({ theme: { preset: ExecutiveNavy, options: { darkModeSelector: false } } }),
    provideZoneChangeDetection(),
    provideHttpClient(),
    provideRouter(routes),
    provideAppInitializer(() =>
      inject(Api)
        .init()
        .catch(() => {}),
    ),
  ],
};
