# Demo local OftaApp — HAPI FHIR sin cable

Esta configuración deja la app y el backend funcionando en la misma red Wi-Fi,
sin cables y sin configurar nada dentro de la aplicación.

La app **autodescubre** al laptop en la red local. No importa si el hotspot del
celular cambia la IP o la subred al reiniciarse: la APK pregunta por la red y el
laptop responde con la IP que tenga en ese momento.

## Requisitos

- Docker Desktop instalado y corriendo en el laptop.
- Laptop y celular conectados a la misma red Wi-Fi / hotspot.
- APK `Ofta_App_Final.apk` instalada en el celular.

## Iniciar el backend

Desde la raíz del proyecto:

```bat
docker compose up -d
```

También se puede usar `INICIAR_DEMO.cmd`, que inicia Docker y levanta el
contenedor automáticamente.

Verificar que HAPI responda:

```text
http://localhost:8080/fhir/metadata
```

Debe devolver un JSON del servidor FHIR.

## Instalar y probar la app

1. Instalar `Ofta_App_Final.apk` en el celular.
2. Conectar el celular a la misma red Wi-Fi que el laptop.
3. Abrir la app e iniciar sesión con una cuenta demo.
4. Si Android 17 o superior pregunta por el permiso de **red local**, aceptar.
   Sin ese permiso Android bloquea la conexión con el HAPI.
5. Ir a **Perfil → Probar conexión API/HAPI FHIR**.
6. Debe aparecer `FHIR OK` con la IP del laptop.
7. Registrar o editar un paciente/examen para mostrar la sincronización.

También se puede verificar desde el navegador del celular usando la IP que se
muestre en la app:

```text
http://IP_DEL_LAPTOP:8080/fhir/metadata
```

## Si algo no conecta

1. Revisar que Docker Desktop esté corriendo y que el contenedor esté arriba:

```bat
docker compose ps
```

2. Abrir el puerto `8080` en el firewall de Windows para el HAPI. La app también
   usa UDP `9999` para el autodescubrimiento.
3. Confirmar que el celular esté en la misma red y que el hotspot no tenga
   “aislamiento de clientes”. Si el navegador del celular no abre la URL de
   `metadata`, el problema es de red, no de la app.
4. Si Android 17 bloquea la red local, revisar:
   **Ajustes → Apps → OftaApp → Permisos → Red local / Dispositivos cercanos**.
5. Como respaldo con cable USB:

```bat
adb reverse tcp:8080 tcp:8080
```

## Cuentas demo

Contraseña para todas: `1234`

| Rol | Usuario |
|---|---|
| Administrador | `admin.ofta` |
| Oftalmóloga | `dra.fernandez` |
| Oftalmólogo | `dr.silva` |
| TENS | `tens.martinez` |
| TENS | `tens.rojas` |
| Paciente | `paciente.demo` |

## Notas

- El backend usa H2 en memoria: al reiniciar el contenedor, el servidor FHIR
  arranca vacío. Los datos que se sincronicen durante la demo se ven al momento.
- La app es offline-first: si el servidor no responde, los datos locales siguen
  funcionando.
- Datos ficticios de uso académico. No emite diagnósticos.
