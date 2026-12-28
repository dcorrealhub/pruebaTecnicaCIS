# ADR-0001 — Qué fuente manda cuando el legado y el documento se contradicen

- **Estado:** aceptado; D-03 y D-04 sujetas a respuesta de negocio
- **Fecha:** 2026-12-28

## Contexto

El RPG y los 200 casos dorados coinciden por completo, pero ambos incumplen el documento funcional en cuatro puntos: embargos (D-01), festivos (D-02), redondeo (D-03) y antigüedad (D-04). Hay que elegir entre 100% de paridad, que conserva defectos, y seguir un documento de 2016 que está incompleto. Además, negocio puede responder durante la prueba o pedir un cambio en vivo.

## Decisión

**1. Fuente.** Manda el legado por defecto. Manda el documento solo cuando hay una regla explícita incumplida, evidencia en el código de que es un defecto y una corrección que no exige interpretar.

- **Se corrigen** D-01 y D-02: 9 casos dorados cambian.
- **Se conservan** D-03 y D-04 hasta que negocio responda.

**2. Políticas aisladas.** Cada una de las cuatro reglas queda detrás de una política propia, configurable por variable de entorno. Los valores por defecto son los aprobados. Se puede activar o revertir cualquiera con un reinicio, sin recompilar.

**3. Pruebas.** Los 200 casos producen 200 pruebas en verde: 191 de igualdad exacta y 9 de divergencia intencional, que verifican el resultado corregido y su motivo. Otra prueba exige 200 de 200 iguales con todas las políticas en modo legado.

**4. Explicación en el cuerpo base.** `reglasAplicadas` va siempre en la respuesta. El reto fija los endpoints y los tres datos de salida, pero no un esquema ni una validación estricta, y el campo es aditivo. Si apareciera un consumidor que rechace campos desconocidos, pasaría a ser opcional mediante el parámetro `?incluir=reglas`.

## Alternativas descartadas

- **Paridad del 100% como único comportamiento.** Seguiría aprobando retiros sobre saldos embargados y valorando en festivos.
- **Aplicar todo el documento.** Cambiaría 33 casos, incluidos rechazos a afiliados hoy aprobados, por una regla que el documento no precisa.
- **Un solo interruptor "legado / corregido".** Obliga a cambiar las cuatro reglas a la vez, y negocio puede responder cada una por separado.
- **Elegir la política en cada petición.** Permitiría a quien consulta activar un defecto conocido.

## Consecuencias

- El resultado se reporta como 191 en paridad y 9 divergencias, nunca como 200 de paridad.
- **Costo aceptado:** los defectos del legado siguen siendo alcanzables por configuración. Se mitiga con valores aprobados por defecto, registro de las políticas al arrancar y fallo de arranque ante valores desconocidos.
- Cuando negocio cierre D-03 y D-04, conviene retirar las políticas que ya no hagan falta.
