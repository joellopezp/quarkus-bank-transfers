# Códigos de error

Todas las respuestas de error siguen el formato **Problem Details** ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)) con `Content-Type: application/problem+json` y un campo `code` estable para que los clientes no dependan del texto.

```json
{
  "type": "https://github.com/joellopezp/quarkus-bank-transfers/blob/main/docs/errors.md#insufficient-funds",
  "title": "Unprocessable Content",
  "status": 422,
  "detail": "La cuenta … tiene PEN 100.00 y se intentó transferir PEN 150.00",
  "code": "INSUFFICIENT_FUNDS"
}
```

| HTTP | `code` | Cuándo ocurre |
|---|---|---|
| 400 | `INVALID_AMOUNT` | Importe cero, negativo o con más de dos decimales |
| 400 | `SAME_ACCOUNT` | Origen y destino son la misma cuenta |
| 403 | `ACCESS_DENIED` | La cuenta no pertenece al usuario autenticado, o un cliente intenta registrar un depósito inicial |
| 404 | `ACCOUNT_NOT_FOUND` | La cuenta no existe |
| 409 | `IDEMPOTENCY_CONFLICT` | Se reutilizó una `Idempotency-Key` con datos distintos |
| 409 | `CONCURRENT_REQUEST` | Dos solicitudes con la misma clave llegaron a la vez; reintentar con la misma clave |
| 422 | `INSUFFICIENT_FUNDS` | El saldo no alcanza |
| 422 | `DAILY_LIMIT_EXCEEDED` | La transferencia supera el límite diario de la cuenta (el día se cuenta en hora de Lima) |
| 422 | `CURRENCY_MISMATCH` | Las cuentas o el importe están en monedas distintas |
| 422 | `ACCOUNT_BLOCKED` | Alguna de las cuentas está bloqueada |

Los errores de autenticación (401) y de rol (403 sin cuerpo) los resuelve Quarkus OIDC antes de llegar al servicio.

<a id="invalid-amount"></a><a id="same-account"></a><a id="access-denied"></a><a id="account-not-found"></a><a id="idempotency-conflict"></a><a id="concurrent-request"></a><a id="insufficient-funds"></a><a id="daily-limit-exceeded"></a><a id="currency-mismatch"></a><a id="account-blocked"></a>
