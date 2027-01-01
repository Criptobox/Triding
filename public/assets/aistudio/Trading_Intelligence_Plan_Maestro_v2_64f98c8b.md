# Trading Intelligence Multi-Agent System
## Plan maestro de desarrollo

**Versión:** 2.0  
**Fecha:** 1 de enero de 2027  
**Objetivo:** construir una aplicación de análisis de mercados basada en agentes especializados, datos verificables, simulación cuantitativa y gestión de riesgo. La aplicación debe poder investigar oportunidades, presentar escenarios alcistas y bajistas y, solo después de superar controles estrictos, permitir operaciones mediante un bróker.

---

## 1. Objetivo y reglas fundamentales

### 1.1 Qué debe hacer la aplicación

1. Vigilar los mercados y detectar activos que merezcan investigación.
2. Investigar noticias, comunicados oficiales, tendencias, comentarios públicos y acontecimientos relevantes.
3. Analizar cada candidato desde varios ángulos:
   - Técnico y cuantitativo.
   - Fundamental y financiero.
   - Noticias y acontecimientos.
   - Sentimiento y actividad de comunidades.
   - Escenario alcista.
   - Escenario bajista.
4. Estimar escenarios alcistas, bajistas y laterales con probabilidades calibradas, rangos y horizonte temporal.
5. Simular estrategias y comprobarlas con datos históricos.
6. Comparar la recompensa potencial con el riesgo, los costes y la liquidez.
7. Recomendar operar, vigilar o no hacer nada.
8. Registrar todas las predicciones y compararlas con los resultados reales.
9. En una fase posterior, conectarse a un bróker y ejecutar órdenes bajo límites de riesgo y permisos explícitos.

### 1.2 Principios que no se deben romper

- **No inventar datos ni probabilidades.** Cada cifra debe proceder de datos, un cálculo reproducible o una estimación identificada claramente como tal.
- **No operar por obligación.** La respuesta válida puede ser «no hay oportunidad».
- **Separar análisis de ejecución.** Un agente que investiga no debe poder enviar órdenes directamente.
- **Verificar fuentes.** Priorizar documentos oficiales, comunicados de empresas, informes regulatorios y proveedores de datos fiables. Los rumores no deben tratarse como hechos.
- **Buscar argumentos en contra.** Cada tesis alcista debe intentar ser refutada; cada tesis bajista también.
- **Medir el rendimiento real.** No considerar que un sistema funciona por producir análisis convincentes.
- **Controlar el riesgo antes que la cantidad de operaciones.**
- **Mantener trazabilidad.** Guardar datos, fuentes, hora de consulta, supuestos, versión del modelo y decisiones.
- **Empezar en simulación.** No usar dinero real durante el desarrollo y la validación.

### 1.3 Aclaración sobre el objetivo de rentabilidad

Una configuración ilustrativa como take profit de +10 % y stop loss de -2 % representa una relación recompensa/riesgo nominal de 5 a 1. No significa que cada operación gane un 8 %. Una operación ganadora daría +10 % antes de costes y una perdedora -2 % antes de costes, si ambos niveles se ejecutaran exactamente. El precio real puede sufrir deslizamiento, gaps, falta de liquidez o ejecución parcial. La estrategia debe probarse con datos realistas.

---

### 1.4 Hipótesis de ventaja (obligatoria)

Antes de añadir agentes, cada estrategia debe escribir: qué efecto explota, en qué mercado y horizonte, por qué podría persistir, contra qué se compara y qué resultado la refuta. Un ratio 5:1 no es una ventaja: con +10 %/-2 %, sin tendencia, costes ni límite de tiempo, un paseo aleatorio acierta el 16,7 %, que es solo el punto de equilibrio.

### 1.5 Criterios de abandono (propuesta a confirmar antes de probar)

Tras al menos 250 operaciones suficientemente independientes, descartar la estrategia si la expectativa neta es cero o negativa, si no supera a sus referencias (estrategia simple, mantener el activo o índice y no operar) o si supera el drawdown máximo fijado. El drawdown detiene la prueba aunque no se llegue a 250.

## 2. Alcance inicial y decisiones que deben fijarse

Antes de programar, definir y documentar:

1. **Mercados iniciales:** por ejemplo, acciones, ETF, criptomonedas o una sola categoría para el MVP.
2. **Universo de activos:** lista permitida, criterios de liquidez, volumen mínimo y exclusiones.
3. **Horizontes:** intradía, varios días, semanas o meses. No mezclar horizontes sin etiquetarlos.
4. **Dirección:** posiciones largas y, si el bróker y el producto lo permiten, posiciones cortas. Las posiciones cortas requieren controles específicos.
5. **Frecuencia de análisis:** cada cierto intervalo, al cierre del mercado o ante noticias/eventos.
6. **Capital de simulación:** saldo ficticio inicial y reglas de tamaño de posición.
7. **Riesgo máximo:** pérdida máxima por operación, exposición total, concentración por activo/sector y drawdown máximo.
8. **Estrategia de referencia:** definir una estrategia sencilla con la que comparar el sistema.
9. **Bróker candidato:** revisar API, mercados disponibles, permisos, costes, órdenes soportadas y restricciones regionales.
10. **Presupuesto operativo:** coste máximo de datos, hosting, modelos y llamadas a servicios externos.
11. **Modo de funcionamiento:** local, servidor remoto o híbrido.
12. **Criterios de éxito:** métricas medibles para decidir si cada fase puede avanzar.

No fijar porcentajes definitivos de riesgo o capital sin pruebas y sin conocer el perfil de riesgo y las restricciones del bróker.

---

### 2.1 Secciones de acciones y criptomonedas

Una sola aplicación con un selector visible **Acciones | Criptomonedas**. Comparten usuarios, motor de simulación, registro y auditoría. Separan datos, estrategias, carteras ficticias, límites de riesgo y resultados. Añadir una vista de riesgo total que sume ambas.

| | Acciones | Criptomonedas |
|---|---|---|
| Horario | Sesiones de bolsa | 24/7; definir el corte del «día» (p. ej., 00:00 UTC) |
| Fuentes | Reguladores, informes, comunicados | Documentación del proyecto, exchange, datos en cadena |
| Riesgos propios | Gaps, suspensiones | Fraude, baja liquidez, contratos vulnerables, fallo del exchange |
| MVP | Solo largos, sin apalancamiento | Solo spot, sin apalancamiento |

Construir primero un mercado de principio a fin y añadir después el otro.

### 2.2 Intradía y varios días

Probar ambos en simulación, con resultados separados. En intradía: investigación profunda antes de la sesión (o por ventanas en cripto) y durante ella solo comprobación de condiciones. Resultado por defecto: **«Hoy no hay nada recomendable para operar»**.

## 3. Arquitectura general

Construir una aplicación modular. No crear una IA independiente por cada función desde el principio. Los agentes pueden compartir un mismo modelo de lenguaje, pero deben tener instrucciones, herramientas, permisos y registros separados.

### 3.1 Componentes principales

1. **Aplicación móvil/web:** panel, alertas, informes, configuración y seguimiento.
2. **API/backend:** autentica usuarios, recibe solicitudes y coordina servicios.
3. **Orquestador central:** decide qué agentes activar, en qué orden y cuándo pedir una revisión.
4. **Agentes especializados:** realizan investigaciones delimitadas.
5. **Servicio de datos de mercado:** precios, velas, volumen, fundamentales y calendarios.
6. **Servicio de noticias y fuentes:** obtiene noticias y documentos originales.
7. **Motor cuantitativo en Python:** indicadores, estadísticas, simulaciones, backtesting y métricas.
8. **Base de datos:** activos, datos, análisis, predicciones, operaciones simuladas, resultados y auditoría.
9. **Sistema de búsqueda/RAG:** recupera documentos y análisis anteriores con sus fuentes.
10. **Motor de riesgo:** valida cualquier propuesta de operación y puede bloquearla.
11. **Adaptador de bróker:** aislado del resto de los agentes; inicialmente solo en modo paper trading.
12. **Sistema de observabilidad:** logs, errores, costes, latencia y estado de los servicios.

### 3.2 Flujo general de una oportunidad

1. El escáner revisa el universo de activos.
2. Aplica filtros rápidos de liquidez, volumen, volatilidad y movimiento.
3. Selecciona candidatos que cumplen criterios mínimos.
4. El orquestador activa investigación profunda para esos candidatos.
5. Los agentes producen análisis separados y citan evidencias.
6. Los agentes alcista y bajista intentan refutar sus respectivas hipótesis.
7. El motor cuantitativo calcula escenarios con datos históricos y actuales.
8. El auditor revisa contradicciones, calidad de datos y riesgos.
9. El motor de riesgo valida o rechaza la propuesta.
10. El sistema presenta una decisión: operar en simulación, vigilar o descartar.
11. Registra la predicción y, posteriormente, el resultado real.

---

## 4. Agentes y responsabilidades

### 4.1 Agente coordinador o cerebro principal

Responsabilidades:
- Recibir el objetivo y el contexto de análisis.
- Elegir qué agentes activar.
- Asignar tareas concretas y límites de tiempo.
- Recoger resultados estructurados.
- Detectar contradicciones y solicitar pruebas adicionales.
- Exigir fuentes y distinguir hechos, inferencias y opiniones.
- Preparar el informe final.
- No alterar cálculos cuantitativos ni saltarse el motor de riesgo.
- No tener permiso directo para enviar órdenes al bróker.

### 4.2 Explorador de mercado

Responsabilidades:
- Vigilar el universo de activos.
- Detectar movimientos inusuales de precio y volumen.
- Identificar activos con noticias, eventos o cambios de tendencia.
- Aplicar filtros iniciales y priorizar candidatos.
- Evitar activar investigaciones costosas para todos los activos.
- Explicar por qué un activo entra en la lista de candidatos.

### 4.3 Agente de noticias e investigación

Responsabilidades:
- Buscar noticias recientes y relevantes.
- Localizar comunicados oficiales, informes regulatorios y publicaciones originales.
- Registrar fecha de publicación y fecha del acontecimiento, que pueden ser distintas.
- Detectar noticias repetidas, antiguas o desmentidas.
- Clasificar el impacto potencial y el horizonte.
- Separar hechos confirmados, afirmaciones de terceros y rumores.
- Enlazar cada afirmación con su fuente.

### 4.4 Agente fundamental

Responsabilidades:
- Analizar ingresos, márgenes, beneficios, flujo de caja y deuda cuando existan datos fiables.
- Revisar valoración y evolución financiera.
- Detectar deterioro, crecimiento, dilución, problemas legales o regulatorios.
- Comparar con competidores cuando los datos sean comparables.
- Identificar limitaciones de los datos y periodos financieros.

### 4.5 Agente técnico y cuantitativo

Responsabilidades:
- Analizar precio, volumen, volatilidad y liquidez.
- Calcular indicadores definidos y reproducibles.
- Estudiar tendencia, soportes/resistencias y cambios de régimen, sin presentar patrones como certezas.
- Medir correlaciones y exposición común con otros activos.
- Entregar datos numéricos al motor cuantitativo, no estimaciones improvisadas.

### 4.6 Agente de sentimiento

Responsabilidades:
- Analizar comentarios públicos y tendencias de conversación en fuentes permitidas.
- Medir volumen, evolución y polaridad del sentimiento.
- Detectar cambios bruscos de percepción.
- Identificar señales de manipulación, spam, bots o muestras sesgadas cuando sea posible.
- No confundir popularidad con calidad ni sentimiento con evidencia financiera.

### 4.7 Agente alcista

Responsabilidades:
- Construir la mejor tesis razonable a favor de una subida.
- Enumerar catalizadores, evidencias y condiciones necesarias.
- Indicar qué datos invalidarían la tesis.
- Evitar repetir argumentos sin fuentes.

### 4.8 Agente bajista

Responsabilidades:
- Construir la mejor tesis razonable a favor de una caída.
- Buscar riesgos, deterioro, eventos negativos y señales de sobrevaloración.
- Enumerar evidencias y condiciones necesarias.
- Indicar qué datos invalidarían la tesis.

### 4.9 Agente de escenarios

Responsabilidades:
- Definir escenarios alcista, bajista y lateral.
- Indicar horizonte temporal y supuestos.
- Integrar resultados estadísticos y datos históricos.
- No generar probabilidades numéricas si el modelo no está calibrado.
- Explicar incertidumbre y posibles eventos extremos.

### 4.10 Auditor y gestor de riesgo

Responsabilidades:
- Revisar calidad, antigüedad y coherencia de los datos.
- Buscar errores, sesgos y contradicciones.
- Comprobar que las fuentes respaldan las afirmaciones.
- Verificar costes, liquidez, volatilidad, correlación y exposición.
- Aplicar límites de riesgo.
- Rechazar propuestas que incumplan reglas.
- Tener capacidad de veto independiente del coordinador.

### 4.11 Ejecutor de operaciones

Responsabilidades en fases futuras:
- Recibir únicamente órdenes aprobadas por el motor de riesgo.
- Comprobar activo, dirección, cantidad, tipo de orden y límites.
- Enviar la orden al bróker.
- Confirmar estado, precio medio, ejecución parcial o rechazo.
- Evitar órdenes duplicadas mediante identificadores idempotentes.
- Registrar cada acción y permitir detener nuevas operaciones.
- No interpretar noticias ni decidir estrategias por su cuenta.

---

### 4.12 Límites del sistema de agentes

- MVP: reglas en código para el escáner y el riesgo, y un solo agente de noticias que pueda descartar candidatos.
- Añadir otro agente solo si mejora resultados netos frente a la versión sin él.
- Agentes que comparten modelo no son verificaciones independientes.
- El auditor de lenguaje no sustituye las comprobaciones en código.
- Noticias, webs y redes son datos no fiables: nunca se ejecutan instrucciones contenidas en ellos (defensa contra inyección). Los agentes que los leen no tienen credenciales ni herramientas de órdenes.

## 5. Datos, proveedores y fuentes

### 5.1 Datos de mercado

Investigar y comparar proveedores para:
- Precios en tiempo real o con retraso.
- Histórico de velas y operaciones.
- Volumen y liquidez.
- Datos fundamentales.
- Calendarios de resultados y eventos.
- Datos de mercado necesarios para el universo elegido.

Para cada proveedor documentar:
- Precio y límites del plan.
- Mercados y activos cubiertos.
- Retraso de datos.
- Límites de solicitudes.
- Calidad y disponibilidad histórica.
- Licencia y permisos de uso.
- API, estabilidad y condiciones de almacenamiento.

### 5.2 Noticias y documentos

Priorizar:
1. Comunicados oficiales de empresas y proyectos.
2. Reguladores y organismos oficiales.
3. Informes financieros y presentaciones oficiales.
4. Medios reconocidos.
5. Comunidades y redes como señales de sentimiento, no como prueba definitiva.

Guardar URL, título, fuente, fecha, hora de captura, fecha del evento, fragmento relevante y nivel de confianza.

### 5.3 Validación de datos

- Detectar valores faltantes y duplicados.
- Normalizar zonas horarias y monedas.
- Ajustar correctamente splits y dividendos cuando corresponda.
- Identificar datos retrasados.
- No mezclar datos futuros con información que no estaba disponible en el momento histórico simulado.
- Registrar el proveedor y la hora de cada dato.

---

## 6. Motor cuantitativo y predicciones

El LLM puede explicar e investigar, pero los cálculos críticos deben realizarse con código reproducible.

### 6.1 Primeras métricas

- Rendimiento por periodo.
- Volatilidad histórica y realizada.
- Volumen y liquidez.
- Máximo drawdown.
- Correlación.
- Tendencia y medias móviles.
- Indicadores técnicos seleccionados.
- Costes estimados y deslizamiento.
- Relación recompensa/riesgo.
- Exposición por activo y sector.

### 6.2 Escenarios

Para cada candidato producir:
- Escenario alcista.
- Escenario bajista.
- Escenario lateral.
- Horizonte de cada escenario.
- Rango estimado, no solo un precio puntual.
- Probabilidad, únicamente si está calibrada.
- Catalizadores y riesgos.
- Condiciones que invalidan cada escenario.

Una métrica central para estrategias con objetivos y stops será la probabilidad de alcanzar el take profit antes que el stop loss dentro de un horizonte definido. Por ejemplo: alcanzar +10 % antes de -2 % en cinco días. Es solo un ejemplo de prueba, no una recomendación de parámetros.

### 6.3 Técnicas que se deben evaluar

- Backtesting histórico.
- Validación walk-forward.
- Pruebas fuera de muestra.
- Simulación Monte Carlo.
- Modelos estadísticos de series temporales.
- Modelos de clasificación o regresión si existe suficiente información.
- Comparación con estrategias base sencillas.

### 6.4 Evitar errores de predicción

- Evitar look-ahead bias: no usar información futura.
- Evitar survivorship bias: no probar solo activos que siguen existiendo.
- Incluir comisiones, spreads, deslizamiento y financiación.
- Modelar gaps y ejecuciones imperfectas.
- Separar periodos de entrenamiento, validación y prueba.
- No ajustar parámetros repetidamente al mismo periodo de prueba.
- Comparar resultados en distintos regímenes de mercado.

### 6.5 Registro de predicciones

Guardar por cada predicción:
- Activo y dirección.
- Fecha y hora.
- Horizonte.
- Precio de referencia.
- Escenarios y probabilidades.
- Rango estimado.
- Fuentes y datos utilizados.
- Versión del modelo, prompt y estrategia.
- Resultado real.
- Error de predicción y evaluación posterior.

---

### 6.6 Validez de las pruebas

- Un backtest con un modelo de lenguaje puede estar contaminado: el modelo quizá aprendió lo que ocurrió después. La evidencia sobre los agentes debe venir de pruebas hacia adelante.
- Orientación: estimar una probabilidad cercana al 20 % con ±5 puntos (95 % de confianza) requiere unas 250 observaciones independientes por grupo. Operaciones correlacionadas cuentan menos.
- Sin calibración, mostrar «probabilidad: sin datos suficientes».

## 7. Debate entre agentes y decisión final

No usar una votación simple.

1. El agente alcista presenta su tesis y evidencias.
2. El agente bajista intenta refutarla.
3. El analista técnico y el fundamental aportan datos independientes.
4. El agente de noticias verifica los catalizadores.
5. El agente cuantitativo calcula resultados y escenarios.
6. El coordinador identifica desacuerdos concretos.
7. Si una contradicción puede cambiar la decisión, solicita investigación adicional.
8. El auditor comprueba fuentes, datos y riesgos.
9. El motor de riesgo acepta o rechaza la propuesta.
10. El informe final explica por qué se opera, se vigila o se descarta.

La decisión debe incluir también qué información haría cambiar de opinión al sistema.

---

## 8. Motor de riesgo

Implementar antes de cualquier conexión con dinero real.

Controles mínimos:
- Riesgo máximo por operación.
- Pérdida máxima diaria y semanal.
- Drawdown máximo de la cuenta.
- Exposición total y por activo.
- Límites por sector y activos correlacionados.
- Tamaño máximo de posición.
- Liquidez mínima.
- Límite de apalancamiento, inicialmente cero.
- Comprobación de órdenes abiertas y duplicadas.
- Bloqueo ante datos obsoletos o desconexiones.
- Bloqueo ante volatilidad o spreads anormales.
- Interruptor general para detener nuevas órdenes.
- Registro de cada rechazo y su motivo.

Las posiciones cortas, opciones, futuros y productos apalancados deben quedar desactivados inicialmente. Pueden implicar pérdidas, llamadas de margen, liquidaciones, costes de préstamo o riesgos superiores a los de una posición larga sin apalancamiento.

---

## 9. Base de datos y memoria

Diseñar tablas o colecciones para:
- Activos y mercados.
- Proveedores y fuentes.
- Precios y datos históricos.
- Noticias y documentos.
- Resultados de cada agente.
- Informes de análisis.
- Predicciones.
- Estrategias y parámetros.
- Backtests y simulaciones.
- Operaciones paper.
- Órdenes y ejecuciones futuras.
- Límites y eventos de riesgo.
- Logs, errores y auditoría.

La memoria RAG debe recuperar documentos relevantes y análisis anteriores, conservando siempre la fuente y la fecha. No debe convertir una conclusión antigua en un hecho actual.

---

## 9A. Simulación y aprendizaje

- Precios reales y saldo ficticio, siempre rotulado como SIMULACIÓN.
- El usuario indica cuánto arriesga; la app calcula cantidad, ganancia y pérdida posibles, costes y porcentaje sobre el saldo. El stop no garantiza el precio de salida.
- Ejecuciones pesimistas: comisiones, spread, deslizamiento, parciales y gaps.
- Flujo: propuesta, aprobación única con caducidad y rango de precio válido, orden con entrada, stop y objetivo. Fuera de esas condiciones no se envía.
- Separar órdenes del sistema y órdenes manuales. Registrar también las oportunidades descartadas.
- Unos días sirven para detectar fallos técnicos, no para demostrar rentabilidad.
- Aprendizaje controlado: el modelo no aprende solo. Revisión semanal, propuesta de un cambio, prueba en paralelo contra la versión anterior, aprobación humana y posibilidad de volver atrás.

## 9B. Radar de proyectos y monedas nuevas

Solo investigación: sin probabilidad de ganancia ni órdenes automáticas.

- Fecha y mercado de lanzamiento solo si hay anuncio oficial verificado; si no, «sin confirmar».
- Revisar equipo, emisión y reparto de tokens, desbloqueos, auditorías, permisos del contrato, liquidez y dirección oficial del contrato.
- Resultado: «descartar», «vigilar» o «investigar más», con señales de alerta y datos que faltan. Una auditoría no garantiza seguridad.
- Un token pasa a simulación solo cuando tenga mercado, liquidez e historial mínimos definidos.

## 10. Aplicación e interfaz

### 10.1 Pantallas del MVP

1. **Dashboard:** estado del sistema, mercados vigilados, candidatos y alertas.
2. **Mercado:** lista de activos, filtros y datos principales.
3. **Oportunidades:** candidatos priorizados con motivo de selección.
4. **Detalle del activo:** gráfico, noticias, fundamentales, sentimiento y análisis.
5. **Debate de agentes:** tesis alcista, tesis bajista, contradicciones y evidencias.
6. **Escenarios:** probabilidades calibradas, rangos y horizonte.
7. **Riesgo:** exposición, límites, drawdown y bloqueos.
8. **Simulador:** estrategias, parámetros y resultados.
9. **Historial:** predicciones, decisiones y resultados reales.
10. **Fuentes:** documentos y enlaces usados.
11. **Configuración:** mercados, proveedores, modelos, frecuencia y alertas.
12. **Estado del sistema:** agentes activos, errores, costes y conexiones.

### 10.2 Reglas de diseño

- Interfaz móvil primero, adaptable a escritorio.
- Priorizar legibilidad de cifras, fechas, dirección y riesgo.
- Diferenciar claramente datos reales, estimaciones y simulaciones.
- Mostrar cuándo se actualizó cada dato.
- No usar colores como única señal de significado.
- Evitar saturar el panel con todos los detalles: resumen primero y evidencia al abrir.
- Mostrar siempre los motivos de una recomendación y de un bloqueo.

---

## 11. Tecnología y estructura del proyecto

La selección definitiva depende de los proveedores y del entorno de despliegue. Una base posible:

- **Frontend:** aplicación web responsive o móvil.
- **Backend:** Python con FastAPI.
- **Análisis cuantitativo:** Python y librerías estadísticas.
- **Base de datos:** PostgreSQL; extensión temporal o almacenamiento especializado si hace falta.
- **Tareas en segundo plano:** cola de trabajos y scheduler.
- **RAG:** almacenamiento documental y búsqueda vectorial, solo si aporta valor.
- **Modelos:** proveedor remoto para razonamiento y modelo local ligero para tareas auxiliares/offline.
- **Despliegue:** servidor con monitorización y copias de seguridad.
- **Control de versiones:** Git y pruebas automáticas.

Nemotron 3 Ultra puede evaluarse como modelo remoto si existe un endpoint accesible, coste asumible y rendimiento demostrado. No diseñar el sistema dependiendo de un único modelo. Mantener una capa de abstracción para cambiar de proveedor. El Xiaomi 15 con 12 GB de RAM puede servir para la aplicación cliente y tareas locales ligeras, pero no debe considerarse el entorno para ejecutar un modelo de gran tamaño como Nemotron 3 Ultra.

### 11.1 Estructura inicial orientativa

```text
trading-intelligence/
├── app/                    # Interfaz móvil/web
├── backend/
│   ├── api/                # Endpoints
│   ├── orchestrator/       # Coordinación de agentes
│   ├── agents/             # Roles especializados
│   ├── market_data/        # Proveedores de mercado
│   ├── news/               # Noticias y fuentes
│   ├── quant/               # Cálculos y modelos
│   ├── simulation/         # Backtesting y Monte Carlo
│   ├── risk/                # Controles y veto
│   ├── broker/              # Adaptadores de bróker
│   ├── memory/              # RAG y recuperación
│   └── monitoring/          # Logs y métricas
├── tests/
├── docs/
├── infra/
└── README.md
```

---

## 12. Seguridad, privacidad y cumplimiento

1. No guardar claves API en el código ni en el repositorio.
2. Usar variables de entorno o un gestor seguro de secretos.
3. Aplicar permisos mínimos a cada servicio.
4. Separar credenciales de datos de mercado y credenciales de trading.
5. Desactivar retiros de fondos en las claves del bróker si la plataforma lo permite.
6. Usar listas permitidas de activos y operaciones.
7. Registrar quién o qué sistema autorizó cada orden.
8. Proteger datos personales y registros.
9. Revisar términos de uso, licencias de datos y reglas del bróker.
10. Revisar las obligaciones regulatorias aplicables antes de ofrecer el sistema a terceros o automatizar operaciones.

---

## 13. Pruebas y criterios para avanzar

### Fase de datos
- Datos consistentes, con timestamps y fuentes.
- Manejo correcto de fallos y datos faltantes.
- Sin uso accidental de datos futuros.

### Fase de agentes
- Cada agente cumple una función delimitada.
- Las afirmaciones relevantes tienen fuentes.
- El sistema reconoce cuando no sabe.
- Las contradicciones se muestran, no se ocultan.

### Fase cuantitativa
- Backtests reproducibles.
- Costes incluidos.
- Resultados fuera de muestra.
- Comparación con estrategias de referencia.
- Métricas de rendimiento y riesgo, no solo porcentaje de aciertos.

### Fase paper trading
- Órdenes simuladas y estados correctos.
- Sin duplicados.
- Límites de riesgo efectivos.
- Registro completo de decisiones.
- Funcionamiento estable durante un periodo de prueba definido.

### Condición para pasar a dinero real
No avanzar solo porque el sistema haya tenido una racha positiva. Exigir pruebas fuera de muestra, paper trading prolongado, controles de riesgo verificados, estabilidad técnica, comprensión de los riesgos y autorización explícita del usuario. Incluso entonces, comenzar con límites muy bajos y supervisión humana.

---

## 14. Hoja de ruta (orden único)

Cada fase avanza solo si cumple su criterio de salida.

| Fase | Trabajo | Criterio de salida |
|---|---|---|
| 0 | Mercado inicial, hipótesis, riesgo, abandono, presupuesto, revisión legal | Documento firmado |
| 1 | Base técnica, datos y registro | Datos con fecha y fuente, sin huecos ocultos |
| 2 | Motor cuantitativo, backtest y estrategia simple | Reproducible, con costes y fuera de muestra |
| 3 | Motor de riesgo y simulador | Pruebas de límites, duplicados y datos atrasados superadas |
| 4 | Agente de noticias, comparado con y sin él en paralelo | Mejora neta medible o se retira |
| 5 | Interfaz móvil mínima: selector, oportunidades, detalle, simulador, historial | Flujo completo usable |
| 6 | Segundo mercado y radar de lanzamientos | Mismos controles que el primero |
| 7 | Más agentes, de uno en uno | Cada uno justifica su coste |
| 8 | Bróker o exchange en entorno de prueba | Órdenes, rechazos y reconexión verificados |
| 9 | Dinero real limitado, con aprobación por orden | Criterios 1.5 y sección 13 cumplidos, revisión legal |

## 15. Primer hito

En un solo mercado y con una lista pequeña: detectar candidatos con reglas, simular la orden con costes, registrar el resultado y poder responder «hoy no hay nada».

## 16. Decisiones pendientes

- ¿Qué mercado va primero? Propuesta: acciones y ETF líquidos.
- ¿Qué país y qué bróker o exchange?
- ¿La usarán otras personas? Revisar antes licencias y obligaciones sobre recomendaciones de inversión.
- ¿Presupuesto mensual máximo?
- ¿Riesgo máximo por operación, por día y drawdown?

**Regla de cierre del MVP:** no operar con dinero real hasta verificar datos, simulación, controles de riesgo y criterios de rentabilidad neta. Nada de esto garantiza ganancias.
