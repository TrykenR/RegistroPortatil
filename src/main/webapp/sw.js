'use strict';

const VERSION_CACHE = 'autogestion-v25';

const ARCHIVOS_DEL_SHELL = [
    './',
    './index.html',
    './styles.css',
    './app.js',
    './db-offline.js',
    './manifest.webmanifest',
    './fuentes/figtree-latin.woff2',
    './fuentes/figtree-latin-ext.woff2',
    './iconos/icono-192.png',
    './iconos/icono-512.png'
];

importScripts('./db-offline.js');

self.addEventListener('install', (evento) => {
    evento.waitUntil(
        caches.open(VERSION_CACHE)

            .then((cache) => cache.addAll(
                ARCHIVOS_DEL_SHELL.map((ruta) => new Request(ruta, { cache: 'reload' }))
            ))

            .then(() => self.skipWaiting())
    );
});

self.addEventListener('activate', (evento) => {
    evento.waitUntil(
        caches.keys()
            .then((claves) => Promise.all(
                claves.filter((clave) => clave !== VERSION_CACHE)
                      .map((clave) => caches.delete(clave))
            ))
            .then(() => self.clients.claim())
    );
});

const TIEMPO_MAXIMO_RED_MS = 4000;

self.addEventListener('fetch', (evento) => {
    const url = new URL(evento.request.url);

    if (url.pathname.includes('/api/')) {
        return;
    }
    if (evento.request.method !== 'GET') {
        return;
    }

    evento.respondWith(redPrimero(evento.request));
});

function conTiempoLimite(promesa, milisegundos) {
    return new Promise((resolver, rechazar) => {
        const reloj = setTimeout(() => rechazar(new Error('tiempo agotado')), milisegundos);
        promesa.then(
            (valor) => { clearTimeout(reloj); resolver(valor); },
            (error) => { clearTimeout(reloj); rechazar(error); }
        );
    });
}

async function esContenidoPropio(respuesta) {
    const tipo = respuesta.headers.get('content-type') || '';
    if (!tipo.includes('text/html')) return true;
    const texto = await respuesta.clone().text();
    return /portátiles/i.test(texto);
}

async function redPrimero(peticion) {

    const cache = await caches.open(VERSION_CACHE);

    try {

        const respuesta = await conTiempoLimite(
            fetch(peticion, { cache: 'no-cache' }), TIEMPO_MAXIMO_RED_MS);

        if (respuesta && respuesta.status === 200 && respuesta.type === 'basic'
                && await esContenidoPropio(respuesta)) {
            await cache.put(peticion, respuesta.clone());
        }
        return respuesta;

    } catch (error) {
        const guardada = await cache.match(peticion);
        if (guardada) return guardada;

        if (peticion.mode === 'navigate') {
            const inicio = await cache.match('./index.html');
            if (inicio) return inicio;
        }
        return Response.error();
    }
}

self.addEventListener('sync', (evento) => {
    if (evento.tag === 'sincronizar-accesos') {
        evento.waitUntil(sincronizarPendientes());
    }
});

self.addEventListener('message', (evento) => {
    if (evento.data && evento.data.tipo === 'SINCRONIZAR') {
        evento.waitUntil(sincronizarPendientes());
    }
});

let syncEnProgreso = false;

async function sincronizarPendientes() {
    if (syncEnProgreso) return;
    syncEnProgreso = true;
    let sincronizados = 0;
    const bloqueados = new Set();
    try {
        const pendientes = await self.BDOffline.listarPendientes();
        for (const registro of pendientes) {
            if (bloqueados.has(registro.idDispositivo)) continue;
            try {
                if (!registro.eventoId || !registro.movimiento || !registro.tokenOffline) {
                    throw new Error('Registro antiguo o sin autorización: requiere revisión de portería.');
                }
                const cuerpo = new URLSearchParams({
                    idEstudiante: registro.idEstudiante, idDispositivo: registro.idDispositivo,
                    eventoId: registro.eventoId, movimiento: registro.movimiento,
                    tokenOffline: registro.tokenOffline, fechaEventoCliente: registro.fechaEvento, idOrigen: '2'
                });
                const respuesta = await fetch('./api/accesos', {
                    method: 'POST', body: cuerpo, credentials: 'same-origin',
                    signal: AbortSignal.timeout(15000)
                });
                const datos = await respuesta.json();
                if (respuesta.ok && datos.ok && datos.eventoId === registro.eventoId) {
                    await self.BDOffline.eliminarPendiente(registro.idLocal);
                    sincronizados++;
                } else {
                    throw new Error(datos.mensaje || datos.error || 'No confirmado; requiere revisión.');
                }
            } catch (error) {
                await self.BDOffline.marcarIntentoFallido(registro, error.message);
                bloqueados.add(registro.idDispositivo);
            }
        }
        await avisarAlaApp(sincronizados);
    } finally { syncEnProgreso = false; }
}

async function avisarAlaApp(cantidad) {
    const clientes = await self.clients.matchAll({ includeUncontrolled: true });
    clientes.forEach((cliente) => {
        cliente.postMessage({ tipo: 'SINCRONIZADOS', cantidad });
    });
}
