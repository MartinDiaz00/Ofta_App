# Configuración y prueba de Google Drive

OftaApp usa **Google Identity Services** para autorizar al usuario y **Google Drive API v3** para crear carpetas y subir los informes PDF. No necesita `google-services.json`, contraseñas de Google, client secret ni una API key pegada en el proyecto.

## Comportamiento implementado

- Al crear un examen, el paciente sigue siendo obligatorio.
- Después de generar el PDF, la app busca dentro de la carpeta principal configurada una carpeta asociada al ID interno del paciente.
- Si no existe, crea dentro de esa carpeta principal una carpeta cuyo nombre visible es el nombre completo del paciente.
- Sube `informe_<id-del-examen>.pdf` dentro de esa carpeta mediante una subida reanudable.
- Al editar el examen o cambiar su estado, reutiliza la carpeta y actualiza el mismo PDF para evitar duplicados.
- Si cambia el nombre del paciente, actualiza el nombre visible de la carpeta sin cambiar su ID.
- Los pacientes homónimos no comparten carpeta: el nombre visible puede repetirse, pero la propiedad privada `appProperties.pacienteId` distingue cada carpeta.
- La generación y subida se ejecutan en orden para evitar que dos ediciones rápidas escriban el mismo PDF a la vez; los trabajos antiguos se descartan para no sobrescribir una versión más reciente.
- Al desconectar Drive o cerrar sesión en OftaApp, se cancelan los respaldos pendientes y se impide la reconexión automática. La cuenta de Drive no queda compartida con el siguiente usuario de OftaApp.
- Si Drive no está conectado, no hay red o falla la autorización, se conserva una copia local claramente identificada como respaldo local. Una copia local **no significa** que la subida a Drive se haya realizado.

## 1. Preparar Google Cloud

1. Entra en [Google Cloud Console](https://console.cloud.google.com/) y crea o selecciona un proyecto.
2. En **APIs y servicios → Biblioteca**, habilita **Google Drive API**.
3. En **Google Auth Platform → Branding**, completa la información de la pantalla de consentimiento.
4. Si la aplicación es externa y está en modo de prueba, agrega en **Audience → Test users** el correo de la cuenta de Google que usarás en el dispositivo.
5. En **Data Access → Add or remove scopes**, declara el permiso **Drive**:

   ```text
   https://www.googleapis.com/auth/drive
   ```

   Este permiso es necesario para crear carpetas dentro de una carpeta principal que el usuario ya creó en Drive. Es un alcance restringido; si la aplicación se publica fuera de modo testing, revisa los requisitos de verificación y seguridad de Google. `drive.file` no es suficiente para esta carpeta manual sin añadir un selector Picker que comparta específicamente la carpeta con la app.

La carpeta principal se configura con `GOOGLE_DRIVE_PARENT_FOLDER_ID`. El valor predeterminado actual es el ID de `18-XYTbjaYGUR6PLpNhwXzLabYfYgeivZ`. Para usar otra carpeta, cambia la propiedad de Gradle y vuelve a generar la APK.

## 2. Registrar el cliente Android

1. En **Google Auth Platform → Clients**, selecciona **Create client → Android**.
2. Usa exactamente este nombre de paquete:

   ```text
   com.equipo7.oftaapp
   ```

3. Registra la huella **SHA-1** del certificado con el que firmas el APK. Para la variante debug puedes obtenerla ejecutando desde `OftaAppKotlin`:

   ```bat
   gradlew.bat signingReport
   ```

4. Copia el valor `SHA1` de la variante `debug` en el cliente Android de Google Cloud.
5. Si generas una versión release con otro certificado, registra también su SHA-1 en el mismo proyecto de Google Cloud. Si usas firma de Google Play, agrega la huella del certificado de firma de la app que aparece en Play Console.

No es necesario escribir el ID de cliente en Kotlin ni en Gradle: Google Identity Services identifica la aplicación Android mediante el paquete y el certificado SHA-1.

## 3. Probar en un dispositivo

Requisitos:

- dispositivo o emulador con **Google Play services** actualizado;
- conexión a Internet;
- cuenta de Google admitida como usuario de prueba mientras el proyecto OAuth esté en modo testing.

Pasos:

1. Instala y abre el APK.
2. Inicia sesión en OftaApp y ve a **Perfil → Respaldo en Google Drive**.
3. Pulsa **Conectar Google Drive**, selecciona la cuenta y acepta el permiso.
4. Comprueba que el estado sea **Conectado a Google Drive**.
5. Crea un examen nuevo y selecciona obligatoriamente un paciente.
6. Espera el aviso de respaldo. Debe indicar **Google Drive**, no “Respaldo local”.
7. Abre [Google Drive](https://drive.google.com/) con la misma cuenta y verifica:

   ```text
   Mi unidad/
   └── <Carpeta principal configurada>/
       └── <Nombre completo del paciente>/
           └── informe_<id-del-examen>.pdf
   ```

8. Abre el PDF y comprueba que corresponda al examen creado.
9. Edita el mismo examen y verifica que se actualice el PDF sin crear otro archivo duplicado.

## Privacidad y almacenamiento

- El token de acceso es de corta duración y se guarda cifrado con Android Keystore cuando el dispositivo lo permite.
- No se almacena un refresh token en el dispositivo.
- Los PDF se suben a la cuenta de Google autorizada por el usuario; no pasan por el backend FHIR.
- “Desconectar Google Drive” elimina el token local y su caché, cancela los respaldos pendientes y bloquea la autorización automática hasta una nueva conexión manual. Un HTTP 401 también invalida la conexión. Los permisos pueden revocarse desde la configuración de seguridad de la cuenta de Google.
- Para demostraciones utiliza únicamente datos ficticios. Un uso clínico real exige revisar consentimiento, política de privacidad, respaldo Android y normativa de protección de datos.

## Problemas frecuentes

- **`access_denied` o no deja continuar:** agrega el correo como usuario de prueba y declara el alcance `drive`.
- **Error de autorización asociado al paquete/certificado:** revisa que el paquete sea `com.equipo7.oftaapp` y que el SHA-1 corresponda exactamente al APK instalado.
- **La API responde que Drive está deshabilitado:** habilita Google Drive API en el mismo proyecto donde creaste el cliente Android.
- **La pantalla indica respaldo local:** revisa Internet, Google Play services y vuelve a conectar Drive desde Perfil.
- **El permiso fue revocado o el token caducó y no puede renovarse:** desconecta y vuelve a conectar la cuenta desde Perfil.

## Verificación técnica

Desde `OftaAppKotlin`:

```bat
gradlew.bat testDebugUnitTest --no-daemon
gradlew.bat assembleDebug --no-daemon
```

Las pruebas `GoogleDriveServiceTest` usan un servidor HTTP simulado para comprobar las peticiones a Drive, la estructura de carpetas, la subida reanudable, la actualización sin duplicados y los errores. La autorización y la subida a una cuenta real requieren la prueba manual anterior.
