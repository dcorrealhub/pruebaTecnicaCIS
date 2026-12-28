---
name: rpg-java-parity
description: Flujo reusable para caracterizar un programa RPG y verificar su migración Java contra casos dorados
---

# Migración RPG → Java con paridad

Usa este procedimiento antes de implementar o revisar una migración:

1. Identifica el programa RPG, DDS, documentación funcional, casos dorados y calendarios de referencia. Separa hechos observados de intención de negocio.
2. Lee la especificación aprobada. No resuelvas contradicciones por intuición: confirma qué fuente prevalece y qué decisiones siguen pendientes.
3. Registra campos y tipos, orden de validación, códigos, límites, precisión/truncamiento, fechas, persistencia y efectos secundarios.
4. Conserva los casos límite del legado. En RETCES01 son especialmente importantes: precedencia de monto inválido, diferencia año-mes, `abs(saldo - embargos)`, truncamiento del 90%, y calendario de festivos embebido.
5. Propón pruebas unitarias para cada regla y bordes, además de una prueba de paridad que lea todas las filas doradas y compare código, monto y fecha con la representación acordada.
6. Ejecuta las pruebas disponibles. Reporta número de casos comparados, coincidencias, diferencias y limitaciones del verificador.
7. No fuerces coincidencias ni cambies el oráculo. Cada diferencia debe tener explicación verificable y quedar registrada en el reporte de paridad.
8. Revisa arquitectura, seguridad y mantenibilidad por separado de la paridad. El dominio debe permanecer independiente del framework.

## Formato de salida

- Fuentes y decisiones de prevalencia.
- Reglas/casos borde cubiertos y evidencia de pruebas.
- Conteo de filas doradas: total, coincidencias y diferencias identificadas.
- Diferencias con entrada/caso, esperado, actual, causa y decisión pendiente o aprobada.
- Comandos realmente ejecutados y verificaciones no realizadas.

Limita el análisis a datos sintéticos del repositorio. No agregues secretos ni alteres fuentes de referencia aprobadas.
