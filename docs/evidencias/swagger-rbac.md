# Evidencia — Swagger/OpenAPI y RBAC del microservicio

**Fecha de verificación:** 2026-11-21 · **Base:** `http://localhost:8080` · Backend `ofta-fhir-service` en ejecución (`mvn test`: 11 tests, 0 fallos).

## 1. Endpoints verificados

| Comando exacto | Resultado observado |
|---|---|
| `curl -i http://localhost:8080/api/status` | `200 OK` (`status: UP`, `fhirVersion: R4`) |
| `curl -i http://localhost:8080/fhir/metadata` | `200 OK` (CapabilityStatement FHIR R4) |
| `curl -i http://localhost:8080/swagger-ui/index.html` | `200 OK` (Swagger UI) |
| `curl -i http://localhost:8080/v3/api-docs` | `200 OK` (OpenAPI JSON) |
| `curl -i http://localhost:8080/api/rbac/policy` | `200 OK` (`cabecera: X-User-Role`, `rolesEscritura: [TENS, OFTALMOLOGO, ADMINISTRADOR]`, `metodosProtegidos: [POST, PUT, PATCH, DELETE]`) |

## 2. RBAC sobre escrituras FHIR

Mismo cuerpo FHIR válido en las tres llamadas:

```bash
curl -i -X POST http://localhost:8080/fhir/Patient \
  -H "Content-Type: application/fhir+json" \
  -d '{"resourceType":"Patient","name":[{"family":"Demo","given":["RBAC"]}]}'
# -> 403 Forbidden  {"error":"ROL_NO_AUTORIZADO", ...}

curl -i -X POST http://localhost:8080/fhir/Patient \
  -H "Content-Type: application/fhir+json" \
  -H "X-User-Role: PACIENTE" \
  -d '{"resourceType":"Patient","name":[{"family":"Demo","given":["RBAC"]}]}'
# -> 403 Forbidden

curl -i -X POST http://localhost:8080/fhir/Patient \
  -H "Content-Type: application/fhir+json" \
  -H "X-User-Role: TENS" \
  -d '{"resourceType":"Patient","name":[{"family":"Demo","given":["RBAC"]}]}'
# -> 201 Created
```

Lecturas (`GET /fhir/*`, `GET /fhir/metadata`) son públicas en la demo; la comparación de roles se hace en mayúsculas (`tens` también funciona).

## 3. Trazabilidad del código

- `ofta-fhir-service/src/main/java/com/equipo7/oftafhir/api/RolFhirFilter.java:15-37` — cabecera, roles y `403`.
- `ofta-fhir-service/src/main/java/com/equipo7/oftafhir/api/EstadoMicroservicioController.java:20-39` — `/api/status` y `/api/rbac/policy`.
- `ofta-fhir-service/src/test/java/com/equipo7/oftafhir/api/RolFhirFilterTest.java` — pruebas unitarias de los tres casos (sin rol, `PACIENTE`, `tens`).
