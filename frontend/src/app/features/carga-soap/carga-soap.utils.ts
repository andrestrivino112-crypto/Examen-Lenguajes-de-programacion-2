import { CargaSoapResultado, TicketSoapEntrada, TicketSoapResultado } from './carga-soap.models';

const COLUMNAS = ['placa', 'fechaIngreso', 'horas', 'estado', 'tipoVehiculoId'] as const;
const MAXIMO_POR_LOTE = 1000;

export interface ResultadoLecturaCsv {
  tickets: TicketSoapEntrada[];
  errores: string[];
}

function separarFila(linea: string): string[] {
  const campos: string[] = [];
  let campo = '';
  let entreComillas = false;

  for (let i = 0; i < linea.length; i++) {
    const caracter = linea[i];
    if (caracter === '"') {
      if (entreComillas && linea[i + 1] === '"') {
        campo += '"';
        i++;
      } else {
        entreComillas = !entreComillas;
      }
    } else if (caracter === ',' && !entreComillas) {
      campos.push(campo.trim());
      campo = '';
    } else {
      campo += caracter;
    }
  }

  if (entreComillas) throw new Error('comillas sin cerrar');
  campos.push(campo.trim());
  return campos;
}

export function leerTicketsCsv(contenido: string): ResultadoLecturaCsv {
  const lineas = contenido.replace(/^\uFEFF/, '').split(/\r?\n/);
  const filas = lineas
    .map((texto, indice) => ({ texto: texto.trim(), numero: indice + 1 }))
    .filter(({ texto }) => texto.length > 0 && !texto.startsWith('#'));

  if (filas.length === 0) return { tickets: [], errores: [] };

  let cabecera: string[];
  try {
    cabecera = separarFila(filas[0].texto).map((campo) => campo.toLowerCase());
  } catch {
    return { tickets: [], errores: [`Fila ${filas[0].numero}: la cabecera CSV tiene comillas sin cerrar.`] };
  }

  const errores: string[] = [];
  const duplicadas = cabecera.filter((campo, indice) => cabecera.indexOf(campo) !== indice);
  if (duplicadas.length) errores.push(`La cabecera tiene columnas repetidas: ${[...new Set(duplicadas)].join(', ')}.`);

  const faltantes = COLUMNAS.filter((columna) => !cabecera.includes(columna.toLowerCase()));
  if (faltantes.length) {
    errores.push(`Faltan columnas en la cabecera: ${faltantes.join(', ')}.`);
    return { tickets: [], errores };
  }

  if (filas.length - 1 > MAXIMO_POR_LOTE) {
    errores.push(`El servicio acepta máximo ${MAXIMO_POR_LOTE} tickets por envío.`);
    return { tickets: [], errores };
  }

  const posiciones = Object.fromEntries(COLUMNAS.map((columna) => [columna, cabecera.indexOf(columna.toLowerCase())])) as Record<
    (typeof COLUMNAS)[number],
    number
  >;
  const tickets: TicketSoapEntrada[] = [];

  for (const fila of filas.slice(1)) {
    let campos: string[];
    try {
      campos = separarFila(fila.texto);
    } catch {
      errores.push(`Fila ${fila.numero}: hay comillas sin cerrar.`);
      continue;
    }

    if (campos.length !== cabecera.length) {
      errores.push(`Fila ${fila.numero}: se esperaban ${cabecera.length} columnas y llegaron ${campos.length}.`);
      continue;
    }

    const ticket: TicketSoapEntrada = {
      placa: campos[posiciones.placa],
      fechaIngreso: campos[posiciones.fechaIngreso],
      horas: campos[posiciones.horas],
      estado: campos[posiciones.estado],
      tipoVehiculoId: campos[posiciones.tipoVehiculoId],
    };

    if (!ticket.fechaIngreso) errores.push(`Fila ${fila.numero}: falta fechaIngreso.`);
    if (!/^[+-]?\d+(?:\.\d+)?$/.test(ticket.horas) || !Number.isFinite(Number(ticket.horas))) {
      errores.push(`Fila ${fila.numero}: horas debe ser un número decimal con punto.`);
    }
    if (!/^[+-]?\d+$/.test(ticket.tipoVehiculoId)) {
      errores.push(`Fila ${fila.numero}: tipoVehiculoId debe ser un número entero.`);
    }
    tickets.push(ticket);
  }

  return { tickets, errores };
}

export function escaparXml(valor: string): string {
  return valor
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}

export function crearSolicitudSoap(tickets: TicketSoapEntrada[]): string {
  const lista = tickets
    .map(
      (ticket) => `<ticket>${ticket.placa ? `<placa>${escaparXml(ticket.placa)}</placa>` : ''}` +
        `<fechaIngreso>${escaparXml(ticket.fechaIngreso)}</fechaIngreso>` +
        `<horas>${escaparXml(ticket.horas)}</horas>` +
        `<estado>${escaparXml(ticket.estado)}</estado>` +
        `<tipoVehiculoId>${escaparXml(ticket.tipoVehiculoId)}</tipoVehiculoId></ticket>`,
    )
    .join('');

  return `<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" ` +
    `xmlns:soap="http://parqueadero.itq.edu.ec/soap"><soapenv:Header/><soapenv:Body>` +
    `<soap:registrarTicketsMasivo>${lista}</soap:registrarTicketsMasivo>` +
    `</soapenv:Body></soapenv:Envelope>`;
}

function textoHijo(elemento: Element, nombre: string): string | null {
  const hijo = elemento.getElementsByTagNameNS('*', nombre).item(0);
  return hijo?.textContent?.trim() || null;
}

function numeroRequerido(elemento: Element, nombre: string): number {
  const texto = textoHijo(elemento, nombre);
  const numero = texto === null ? Number.NaN : Number(texto);
  if (!Number.isFinite(numero)) throw new Error(`La respuesta SOAP no contiene un ${nombre} válido.`);
  return numero;
}

export function leerRespuestaSoap(xml: string): CargaSoapResultado {
  const documento = new DOMParser().parseFromString(xml, 'application/xml');
  if (documento.getElementsByTagName('parsererror').length > 0) {
    throw new Error('El servicio SOAP devolvió una respuesta XML inválida.');
  }

  const falla = textoHijo(documento.documentElement, 'faultstring');
  if (falla) throw new Error(falla);

  const resultado = documento.getElementsByTagNameNS('*', 'resultado').item(0);
  if (!resultado) throw new Error('La respuesta SOAP no incluye el resultado de la carga.');

  const detalle = Array.from(resultado.getElementsByTagNameNS('*', 'item')).map((item): TicketSoapResultado => {
    const registradoTexto = textoHijo(item, 'registrado');
    if (registradoTexto !== 'true' && registradoTexto !== 'false') {
      throw new Error('La respuesta SOAP contiene un resultado de ticket inválido.');
    }

    const idTexto = textoHijo(item, 'id');
    const id = idTexto === null ? null : Number(idTexto);
    if (id !== null && !Number.isFinite(id)) throw new Error('La respuesta SOAP contiene un id inválido.');

    return {
      indice: numeroRequerido(item, 'indice'),
      codigo: textoHijo(item, 'codigo'),
      placa: textoHijo(item, 'placa'),
      registrado: registradoTexto === 'true',
      id,
      error: textoHijo(item, 'error'),
    };
  });

  return {
    usuario: textoHijo(resultado, 'usuario') ?? '',
    recibidos: numeroRequerido(resultado, 'recibidos'),
    registrados: numeroRequerido(resultado, 'registrados'),
    rechazados: numeroRequerido(resultado, 'rechazados'),
    milisegundos: numeroRequerido(resultado, 'milisegundos'),
    detalle,
  };
}
