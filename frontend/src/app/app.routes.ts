import { Routes } from '@angular/router';
import { authGuard, invitadoGuard } from './core/auth/auth.guard';
import { Login } from './features/login/login';
import { TicketForm } from './features/tickets/ticket-form/ticket-form';
import { TicketList } from './features/tickets/ticket-list/ticket-list';

export const routes: Routes = [
  { path: 'login', component: Login, canActivate: [invitadoGuard], title: 'Ingresar · Parqueadero' },
  {
    path: 'tickets',
    canActivate: [authGuard],
    children: [
      { path: '', component: TicketList, title: 'Tickets · Parqueadero' },
      { path: 'nuevo', component: TicketForm, title: 'Nuevo ticket · Parqueadero' },
      { path: ':id/editar', component: TicketForm, title: 'Editar ticket · Parqueadero' },
    ],
  },
  { path: '', pathMatch: 'full', redirectTo: 'tickets' },
  { path: '**', redirectTo: 'tickets' },
];
