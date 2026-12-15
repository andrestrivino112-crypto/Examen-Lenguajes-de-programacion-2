import { describe, expect, it } from 'vitest';
import { crearSolicitudSoap, leerTicketsCsv } from './carga-soap.utils';

describe('carga masiva SOAP', () => {
  it('lee el CSV del cliente externo e ignora líneas de comentario', () => {
    const resultado = leerTicketsCsv(
      'placa,fechaIngreso,horas,estado,tipoVehiculoId\r\n' +
        'ABC-1234,2026-12-15T09:30:00,2.5,CERRADO,1\r\n' +
        '# comentario\r\n' +
        ',2026-12-15T10:00:00,0,ABIERTO,5',
    );

    expect(resultado.errores).toEqual([]);
    expect(resultado.tickets).toHaveLength(2);
    expect(resultado.tickets[1].placa).toBe('');
    expect(resultado.tickets[1].tipoVehiculoId).toBe('5');
  });

  it('reporta filas incompletas y campos numéricos que no se pueden serializar', () => {
    const resultado = leerTicketsCsv(
      'placa,fechaIngreso,horas,estado,tipoVehiculoId\nABC-1234,ayer,dos,CERRADO,auto',
    );

    expect(resultado.tickets).toHaveLength(1);
    expect(resultado.errores).toEqual([
      'Fila 2: horas debe ser un número decimal con punto.',
      'Fila 2: tipoVehiculoId debe ser un número entero.',
    ]);
  });

  it('crea el sobre SOAP escapando datos y omitiendo la placa vacía', () => {
    const { tickets } = leerTicketsCsv(
      'placa,fechaIngreso,horas,estado,tipoVehiculoId\n' +
        'ABC&123,2026-12-15T09:30:00,2.5,CERRADO,1\n' +
        ',2026-12-15T10:00:00,0,ABIERTO,5',
    );

    const xml = crearSolicitudSoap(tickets);
    expect(xml).toContain('<placa>ABC&amp;123</placa>');
    expect(xml).toContain('<ticket><fechaIngreso>2026-12-15T10:00:00</fechaIngreso>');
    expect(xml).toContain('<soap:registrarTicketsMasivo>');
  });
});
