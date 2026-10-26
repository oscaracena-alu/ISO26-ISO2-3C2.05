# Sobre este documento

El **objetivo** de cada entrada en este documento es **justificar** nuestras decisiones. Se incluyen decisiones de requisitos, análisis, diseño y arquitectura, suposiciones, cambios en el plan, herramientas y modelos de IA. También sirve para **dar contexto al agente** de IA, lo que nos permite mantener el control sobre las decisiones de la arquitectura. Además, permite a otros miembros del equipo (o externos) **entender el porqué** de estas decisiones.

**No** se deben incluir detalles de código. Se ha de crear una entrada por cada decisión tomada, enlazada al acta de la reunión en la que se tomó.

Seguimos esta plantilla para cada decisión:

> **IMPORTANTE**: ¡Recuerda actualizar el enlace al Acta (cambiar Acta-NN por el número de acta)!

```md
## D-001 · Breve descripción de la decisión

**Fecha:** DD/MM/AA · **It.** X · **Acta** [NN - DD/MM/AA](../../wiki/Acta-NN)

**Contexto**:

**Decisión**:

**Alternativas**:

**Motivo**:

**Consecuencias**:

```


# Listado de decisiones

## D-001 · Inicio del proyecto: Redacción de requisitos y casos de uso

**Fecha**: 9/10/26 · **It**. 0 · **Acta** [01 - 09/10/26](../../wiki/Acta-01)

**Contexto**: Nos encontramos al inicio de la iteración 0 y buscamos plantear el enunciado de una forma que nos resulte útil para fases posteriores del proyecto como podrían ser estimar el esfuerzo necesario y su reparto así como determinar prioridades en las funcionalidades del sistema.

**Decisión**: Hemos repartido el enunciado original proveído por el cliente entre los miembros de nuestro grupo en partes equitativas para digerir y relatar en formato de requisitos que más tarde podamos pasar al formato de esquema de casos de uso.

**Alternativas**: Podríamos dejar que un agente de IA asistiese en esta tarea en vez de realizarla completamente por nosotros mismos pero hemos visto cierto valor en leer y entender el enunciado por nosotros mismos.

**Motivo**: Hemos decidido como grupo que este reparto de la tarea nos era beneficioso y eficiente.

**Consecuencias**: Iniciaremos el desarrollo de la lista de requisitos y del esquema de casos de uso tan pronto nos sea posible.


## D-002 · Estructura Maven multimódulo
**Fecha**: 19/10 · It. 0 · Acta: 19/10 · Issue: #8 (en clase)

**Contexto**: hay dos aplicaciones, servidor y cliente, en un mismo repositorio.

**Decisión**: pom padre radiodiagnostico con dos módulos: servidor y cliente.

**Alternativas**: dos repositorios; un solo módulo.

**Motivo**: un mvn verify construye todo y las versiones se fijan una vez en el padre.

**Consecuencias**: cada módulo con su versión; al cambiar la del padre, actualizar <parent>


## D-003 · Uso de Workflow para integración continua (CI)
**Fecha**: 19/10 · It. 0 · Acta: 19/10 · Issue: #10 (en clase)

**Contexto**: hace falta utilizar integración continua para que cada pull request llegue a develop compilado y probado.

**Decisión**: automatizar el repositorio mediante un workflow descrito en un fichero YAML.

**Alternativas**: ejecutar scripts locales o hacer uso de Makefiles.

**Motivo**: sin integración continua se integra todo el último día y aparecen todos los errores juntos.

**Consecuencias**: cada miembro integra su trabajo en develop con frecuencia y cada integración se compila y se prueba automáticamente por lo que si algo falla se sabe muy rápido qué fue.


## D-004 · Definición de arquitectura base
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Necesitamos acotar la arquitectura para empezar con el primer caso de uso.

**Decisión**: Se acuerda emplear un Servidor Web/API REST en Java con base de datos centralizada y un Cliente de escritorio en Java Swing.

**Alternativas**: Buscar una implementación que sea compatible con todos los sistemas solicitados (Android/iOS/desktop/web)

**Motivo**: No tenemos recursos suficientes (de tiempo y materiales) para hacer un desarrollo completo para cada plataforma.

**Consecuencias**: El soporte para las plataformas móviles vendrá dado via web.


## D-005 · Mantenimiento de autenticación local
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Es necesario determinar cómo se van a autenticar los usuarios en el sistema.

**Decisión**: Se opta por la validación de usuario y contraseña sobre base de datos.

**Alternativas**: En los requisitos se menciona una integración con el SSO del sistema.

**Motivo**: No tenemos un sistema que integrar aún. Además, el soporte para SSO se puede implementar en una etapa posterior, dado que la autenticación estará desacoplada.

**Consecuencias**: Usuarios locales en la DB del sistema. Aún no hay soporte para SSO.


## D-006 · Uso de IA
**Fecha:** 23/10/26 · **It.** 0 · **Acta** [02 - 23/10/26](../../wiki/Acta-02)

**Contexto**: Tenemos poco tiempo para hacer el desarrollo, y necesitamos usar todas las herramientas que nos faciliten la tarea.

**Decisión**: Se acuerda utilizar la IA para agilizar la generación de código, focalizando el trabajo del equipo en las decisiones de diseño y el proceso PUD.

**Alternativas**: Implementación manual.

**Motivo**: La implementación manual requiere de una cantidad de tiempo que excede el límite impuesto en las restricciones del desarrollo.

**Consecuencias**: Usaremos una estrategia man-in-the-loop, tomando decisiones de diseño pero relegando cuestiones de implementación a los agentes.
