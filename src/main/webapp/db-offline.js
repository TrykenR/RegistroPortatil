'use strict';

const BD_NOMBRE = 'autogestion-uniguajira';
const BD_VERSION = 1;

const ALMACEN_PENDIENTES = 'pendientes';
const ALMACEN_PERFIL     = 'perfil';
const ALMACEN_CATALOGOS  = 'catalogos';

function abrirBD() {
    return new Promise((resolver, rechazar) => {
        const solicitud = indexedDB.open(BD_NOMBRE, BD_VERSION);

        solicitud.onupgradeneeded = (evento) => {
            const bd = evento.target.result;

            if (!bd.objectStoreNames.contains(ALMACEN_PENDIENTES)) {
                const almacen = bd.createObjectStore(ALMACEN_PENDIENTES, {
                    keyPath: 'idLocal',
                    autoIncrement: true
                });

                almacen.createIndex('porFecha', 'fechaEvento', { unique: false });
            }

            if (!bd.objectStoreNames.contains(ALMACEN_PERFIL)) {
                bd.createObjectStore(ALMACEN_PERFIL, { keyPath: 'clave' });
            }

            if (!bd.objectStoreNames.contains(ALMACEN_CATALOGOS)) {
                bd.createObjectStore(ALMACEN_CATALOGOS, { keyPath: 'clave' });
            }
        };

        solicitud.onsuccess = () => resolver(solicitud.result);
        solicitud.onerror = () => rechazar(solicitud.error);
    });
}

function ejecutarTransaccion(almacen, modo, operacion) {
    return abrirBD().then((bd) => new Promise((resolver, rechazar) => {
        const transaccion = bd.transaction(almacen, modo);
        const objeto = transaccion.objectStore(almacen);
        const solicitud = operacion(objeto);

        transaccion.oncomplete = () => resolver(solicitud ? solicitud.result : undefined);
        transaccion.onerror = () => rechazar(transaccion.error);
        transaccion.onabort = () => rechazar(transaccion.error);
    }));
}

function encolarPendiente(registro) {
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readwrite', (almacen) =>
        almacen.add({
            eventoId: registro.eventoId || crypto.randomUUID(),
            movimiento: registro.movimiento,
            tokenOffline: registro.tokenOffline,
            idEstudiante:  registro.idEstudiante,
            idDispositivo: registro.idDispositivo,

            fechaEvento:   registro.fechaEvento,
            marca:         registro.marca,
            color:         registro.color,
            hex:           registro.hex,
            intentos:      0
        })
    );
}

function listarPendientes() {
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readonly', (almacen) =>
        almacen.getAll()
    );
}

function contarPendientes() {
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readonly', (almacen) =>
        almacen.count()
    );
}

function eliminarPendiente(idLocal) {
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readwrite', (almacen) =>
        almacen.delete(idLocal)
    );
}

function limpiarPendientes() {
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readwrite', (almacen) =>
        almacen.clear()
    );
}

function marcarIntentoFallido(registro, mensaje) {
    registro.ultimoError = mensaje || registro.ultimoError || "Sin respuesta del servidor";
    registro.intentos = (registro.intentos || 0) + 1;
    return ejecutarTransaccion(ALMACEN_PENDIENTES, 'readwrite', (almacen) =>
        almacen.put(registro)
    );
}

function guardarPerfil(identificador, datos) {
    return ejecutarTransaccion(ALMACEN_PERFIL, 'readwrite', (almacen) =>
        almacen.put({ clave: identificador, datos, guardadoEn: Date.now() })
    );
}

function leerPerfil(identificador) {
    return ejecutarTransaccion(ALMACEN_PERFIL, 'readonly', (almacen) =>
        almacen.get(identificador)
    );
}

function guardarCatalogos(catalogos) {
    return ejecutarTransaccion(ALMACEN_CATALOGOS, 'readwrite', (almacen) =>
        almacen.put({ clave: 'catalogos', datos: catalogos })
    );
}

function leerCatalogos() {
    return ejecutarTransaccion(ALMACEN_CATALOGOS, 'readonly', (almacen) =>
        almacen.get('catalogos')
    );
}

self.BDOffline = {
    encolarPendiente,
    listarPendientes,
    contarPendientes,
    eliminarPendiente,
    limpiarPendientes,
    marcarIntentoFallido,
    guardarPerfil,
    leerPerfil,
    guardarCatalogos,
    leerCatalogos
};
