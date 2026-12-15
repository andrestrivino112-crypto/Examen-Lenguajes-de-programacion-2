import { Routes } from '@angular/router';
import { authGuard, idValidoGuard, invitadoGuard } from './core/auth/auth.guard';
import { Login } from './features/login/login';
import { TicketForm } from './features/tickets/ticket-form/ticket-form';
import { TicketList } from './features/tickets/ticket-list/ticket-list';
import { CargaMasivaSoap } from './features/carga-soap/carga-masiva';

/**
 * Todas las rutas son internas y fijas: no hay parámetros de "volver a" (returnUrl), así que
 * nadie puede armar un enlace que lleve a otro sitio después del login (redirección abierta).
 * Cualquier ruta desconocida termina en el tablero, que a su vez exige sesión.
 */
export const routes: Routes = [
  { path: 'login', component: Login, canMatch: [invitadoGuard], title: 'Ingresar · Parqueadero' },
  {
    path: 'tickets',
    canMatch: [authGuard],
    children: [
      { path: '', component: TicketList, title: 'Tickets · Parqueadero' },
      { path: 'nuevo', component: TicketForm, title: 'Nuevo ticket · Parqueadero' },
      { path: 'carga-masiva', component: CargaMasivaSoap, title: 'Carga masiva SOAP · Parqueadero' },
      { path: ':id/editar', component: TicketForm, canMatch: [idValidoGuard], title: 'Editar ticket · Parqueadero' },
    ],
  },
  { path: '', pathMatch: 'full', redirectTo: 'tickets' },
  { path: '**', redirectTo: 'tickets' },
];
