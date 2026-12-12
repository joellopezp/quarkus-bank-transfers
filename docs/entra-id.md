# Configurar Microsoft Entra ID

En producción el servicio valida access tokens emitidos por **Microsoft Entra ID** (antes Azure AD). No guarda contraseñas ni sesiones: solo verifica la firma, el emisor, la audiencia y la vigencia del token, y lee los roles del claim `roles`.

## 1. Registrar la API

1. En el portal de Azure: **Microsoft Entra ID → App registrations → New registration**.
   Nombre: `bank-transfers-api`. Tipo de cuenta: *solo este directorio*. Sin URI de redirección.
2. En **Expose an API**, define el *Application ID URI* (por ejemplo `api://bank-transfers`) y agrega un scope `transfers.access`.
3. En **Manifest**, establece `"requestedAccessTokenVersion": 2` (en el manifiesto nuevo: `api.requestedAccessTokenVersion`). Así los tokens usan el emisor `https://login.microsoftonline.com/{tenant}/v2.0` y la audiencia es el *Application (client) ID*.

## 2. Crear los App Roles

En **App roles → Create app role** crea dos roles con *Allowed member types: Users/Groups*:

| Display name | Value | Descripción |
|---|---|---|
| Cliente | `customer` | Opera solo sus propias cuentas |
| Operador | `operator` | Abre cuentas y consulta cualquiera |

Luego, en **Enterprise applications → bank-transfers-api → Users and groups**, asigna los roles a usuarios o grupos.

## 3. Registrar un cliente

Registra la aplicación que llamará a la API (SPA, móvil o backend). En **API permissions → Add a permission → My APIs**, elige `bank-transfers-api` y el scope `transfers.access`, y otorga el consentimiento de administrador.

## 4. Configurar el servicio

| Variable | Valor |
|---|---|
| `ENTRA_TENANT_ID` | *Directory (tenant) ID* |
| `OIDC_CLIENT_ID` | *Application (client) ID* de `bank-transfers-api` |
| `OIDC_AUDIENCE` | Opcional; por defecto igual a `OIDC_CLIENT_ID` |
| `OIDC_PRINCIPAL_CLAIM` | Opcional; por defecto `oid` (identificador inmutable del usuario) |

Con eso, Quarkus construye `https://login.microsoftonline.com/${ENTRA_TENANT_ID}/v2.0`, descarga la configuración OIDC y las llaves de firma (JWKS) y las rota automáticamente.

## 5. Probar

```bash
# Con Azure CLI, iniciando sesión con un usuario que tenga el rol "customer":
TOKEN=$(az account get-access-token --scope api://bank-transfers/transfers.access --query accessToken -o tsv)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/accounts
```

> Para que Azure CLI pueda pedir el token, agrega su client ID `04b07795-8ddb-461a-bbee-02f9e1bf7b46` en **Expose an API → Authorized client applications**.

## Por qué `oid` y no `sub` ni el correo

- `oid` identifica al usuario de forma inmutable dentro del tenant y es igual para todas las aplicaciones.
- `sub` es distinto por aplicación, así que dos servicios no podrían cruzar datos del mismo cliente.
- El correo o el `preferred_username` pueden cambiar; no sirven como llave de titularidad de una cuenta.

## Equivalencia con el entorno local

| Concepto | Microsoft Entra ID | Keycloak (docker compose) |
|---|---|---|
| Emisor | `login.microsoftonline.com/{tenant}/v2.0` | `localhost:8180/realms/bank-demo` |
| Roles | App Roles → claim `roles` | Roles del realm → mapper al claim `roles` |
| Audiencia | Client ID de la API | `transfers-api` (audience mapper) |
| Identidad | `oid` | `preferred_username` |

El código del servicio es el mismo: solo cambia la configuración.
