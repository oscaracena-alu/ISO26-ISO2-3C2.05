---
name: Caso de uso
about: Una iteración = un caso de uso
title: "CUxx – Nombre (módulo vX.Y.Z)"
---
## Caso de uso
CU · RF · Fase · Módulo
Acta (enlace a la wiki)
## Disciplinas RADIT

- [ ] **Requisitos:**
  - [ ] Ficha textual del CU en la Wiki (precondiciones, flujos principal y alternativo).
  - [ ] Boceto de interfaz / Mockup (`diagramas/cu-xx-yy-mockup.puml`).
- [ ] **Análisis:**
  - [ ] Identificación de clases BCE (`Boundary`, `Control`, `Entity`).
  - [ ] Diagrama de secuencia de análisis en PlantUML (`diagramas/cu-xx-yy-sequence.puml`).
- [ ] **Diseño:**
  - [ ] Diagrama de clases de diseño y especificación de DTOs (`diagramas/cu-xx-yy-classes.puml`).
  - [ ] Definición del contrato del endpoint REST (`METHOD /api/v1/...`).
- [ ] **Implementación:**
  - [ ] Rama `feature/CU-XX-YY-servidor`: Endpoints y lógica de negocio.
  - [ ] Rama `feature/CU-XX-YY-cliente-web`: Vistas y controladores web.
  - [ ] Rama `feature/CU-XX-YY-cliente-desktop`: Interfaz y controladores desktop.
- [ ] **Pruebas:**
  - [ ] **Diseño de casos de prueba (Criterio MINIMAX):**
    - [ ] Identificación de clases de equivalencia (particiones válidas e inválidas) y análisis de valores límite (variante ligera/pesada).
    - [ ] Conjetura de errores (*error-guessing*) para entradas y salidas (nulos, vacíos, límites, excepciones).
    - [ ] Estrategia combinatoria de parámetros (*Each choice* / *Pairwise*).
  - [ ] **Automatización y Niveles de Prueba:**
    - [ ] Pruebas unitarias de caja blanca (servicios, modelos, controladores) con oráculos explícitos.
    - [ ] Pruebas de integración de contratos de API REST y persistencia.
    - [ ] Pruebas negativas y gestión de excepciones/códigos HTTP (400, 401, 403, 404, 500).
  - [ ] **Cobertura y Calidad:**
    - [ ] Verificación de umbral de cobertura de sentencias y ramas/decisiones con JaCoCo (`mvn test`).

## Contratos e interfaces

## Criterios de aceptación (Patrón BDD: Given - When - Then)

* **Escenario 1 (Flujo principal / Éxito):**
  * **Given** [Estado inicial o precondición válida del sistema]
  * **When** [Acción ejecutada por el usuario o petición API recibida]
  * **Then** [Resultado observable, estado persistido y oráculo esperado]

* **Escenario 2 (Flujo alternativo / Validación o Excepción):**
  * **Given** [Estado inicial]
  * **When** [Acción con datos no válidos, límite o no autorizados]
  * **Then** [Excepción, código de error HTTP y mensaje descriptivo esperado]

- [ ] Especificación y diagramas de análisis/diseño guardados en `diagramas/` y referenciados en la Wiki.
- [ ] Ramas de características integradas en `develop` mediante Pull Request con al menos una aprobación ajena al autor.
- [ ] Tests unitarios y de integración ejecutados y superados con éxito (`mvn test`), satisfaciendo los oráculos y clases de equivalencia diseñadas.
- [ ] Actualización del número de versión final entregada (SemVer) en la cabecera del issue y en el POM justo antes de crear el Pull Request.
- [ ] Registro e imputación de horas de trabajo completado.

## Decisiones (DECISIONS.md)
