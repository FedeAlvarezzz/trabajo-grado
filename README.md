# Sistema Inteligente para Parqueaderos: Automatización de Ocupación en Tiempo Real y Procesos de Pago Electrónico

## Información General del Proyecto
* **Institución:** Universidad del Quindío — Facultad de Ingeniería
* **Programa:** Ingeniería de Sistemas y Computación
* **Modalidad:** Trabajo de Grado (Proyecto de Desarrollo Tecnológico)
* **Organización Usuaria:** Parqueadero El Lobo (Armenia, Quindío)
* **Autores:** 
  * Anderson Fonseca López
  * Federico Álvarez Muñoz
* **Directora:** Ing. Ana María Tamayo Ocampo, M.Sc.
* **Asesores:** Fernando Jaime Escobar Botero, Melissa Johanna Aldana

---

## Alcance y Componentes del Ecosistema
1. **Módulo Local de Visión Artificial (LPR):** Pipeline en Python con detección de ROI vehicular mediante **YOLOv8** y motor **OCR** adaptado al estándar de placas colombianas.
2. **Núcleo de Servicios Backend:** API REST modular y desacoplada desarrollada en **Java con Spring Boot** y **Spring Security (JWT)**, encargada de la lógica transaccional de ocupación, cálculo tarifario y auditoría.
3. **Persistencia Transaccional:** Base de datos relacional **PostgreSQL**, garantizando atomicidad y consistencia ACID en la asignación concurrente de celdas.
4. **Dashboard Administrativo:** Interfaz SPA en **Angular** con sincronización en tiempo real vía **WebSockets (STOMP/SockJS)** para el monitoreo de celdas y contingencias operativas.
5. **Aplicación Web Progresiva (PWA):** Interfaz para conductores accesible sin descarga previa, con consulta por placa e integración a pasarela de pagos en ambiente **Sandbox**.

---

## Estructura del Repositorio

```text
├── Diagramas/                                 # Diagramas UML en formato Draw.io (.drawio)
│   ├── Diagrama Entidad Relacion (DER).drawio # Modelo Entidad-Relación normalizado (3NF / ACID)
│   ├── schema_postgresql.sql                  # Script DDL oficial para PostgreSQL 15+
│   ├── Arquitectura del Sistema (Fisica y Logica).drawio
│   ├── Arquitectura Logica de Componentes.drawio
│   ├── Arquitectura Fisica de Despliegue.drawio
│   ├── Modelo de Dominio.drawio
│   ├── Diagrama General de Casos de Uso.drawio
│   ├── Todos los casos de uso.drawio
│   ├── Todos los diagramas de secuencia.drawio
│   ├── Casos de uso/ (12 diagramas individuales)
│   └── Diagramas de secuencia/ (12 diagramas individuales)
├── Solicitud anteproyecto/                   # Documentación y formatos institucionales
├── Cronograma Parqueadero El Lobo.xlsx       # Cronograma de trabajo y matriz Gantt
├── Plan de entregables.xlsx                  # Matriz de entregables y catálogo de actores
├── .gitignore
└── README.md
```

---

## Herramientas y Modelado
Los diagramas están estandarizados en formato **Draw.io / diagrams.net** siguiendo la notación visual formal de **Enterprise Architect (UML 2.5)**.
