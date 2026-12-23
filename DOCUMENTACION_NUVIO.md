# Documentación de Nuvio

**Nuvio** es una aplicación Android de asistente de inteligencia artificial en español, construida con **Kotlin** y **Jetpack Compose (Material 3)**, inspirada en un diseño minimalista de alto contraste en blanco y negro.

---

## 1. Pantallas y funciones principales

- **Inicio / Chats (`Nuvio`)**
  - Saludo principal (`¿En qué trabajamos hoy?`) y botón **+ Nuevo chat**.
  - Tarjeta de **Fijado** para acceder rápidamente a tu conversación destacada.
  - Lista de **Conversaciones recientes** con acceso directo a **Ver todo**.
  - Ideas de inicio rápido cuando aún no tienes conversaciones guardadas.
  - Barra inferior flotante para escribir, adjuntar imágenes (`+`) o dictar por voz.

- **Conversación (`< Chats`)**
  - Respuestas de IA en tiempo real (streaming) con formato Markdown (**negritas**, títulos, viñetas y bloques de código).
  - Burbujas diferenciadas para tus mensajes y los de Nuvio con hora.
  - Botón para copiar respuestas, fijar/desfijar el chat y detener la generación.
  - Soporte para **imágenes adjuntas** mediante el selector de fotos de Android (sin permisos de almacenamiento amplio) y **dictado por voz**.
  - Soporte para **Chat temporal** cuando desactivas el guardado de historial o seleccionas modo temporal.

- **Historial (`Historial`)**
  - Buscador por título o contenido del mensaje.
  - Agrupación automática por **Hoy**, **Ayer**, **Últimos 7 días** y **Anteriores**.
  - Acciones rápidas para fijar/desfijar y eliminar conversaciones con confirmación.

- **Indicaciones (`Indicaciones`)**
  - Biblioteca de prompts reutilizables en cuadrícula de 2 columnas.
  - Filtros por categoría: **Todas**, **Escritura**, **Trabajo**, **Estudio**, **Código**, **Hogar** y **Personal**.
  - Incluye 6 plantillas iniciales y permite crear nuevas (`+`), buscarlas por texto o voz, contar usos y eliminarlas (pulsación larga).

- **Perfil (`Perfil`)**
  - Datos de usuario con avatar (foto de Google o iniciales) y botón **Editar** (nombre y `@usuario`).
  - Tarjetas de resumen: **Chats guardados** e **Indicaciones**.
  - Sección **Asistente**: **Idioma**, **Modelo** (`Nuvio Rápido` / `Nuvio Pro`) y **Tono de respuesta** (`Natural`, `Formal`, `Conciso`, `Creativo`).
  - Sección **Historial y privacidad**: **Guardar historial**, **Privacidad** (`Solo yo` / `Temporal`) y **Exportar chats** (compartir resumen en texto plano).
  - Botón **Cerrar sesión**.

- **Inicio de sesión**
  - Autenticación con **Google Sign-In** (Jetpack Credential Manager) para proteger y sincronizar tus datos de forma privada.

---

## 2. Arquitectura y archivos principales

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Punto de entrada, App Check, auth, navegación adaptativa, voz y fotos
├── data/
│   ├── AppCheckHelper.kt            # Inicialización de Firebase App Check (debug/release)
│   ├── AuthHelper.kt                # Flujos de Google Sign-In y cierre de sesión
│   ├── FirestoreErrorHandler.kt     # Registro estructurado de errores de Firestore
│   ├── Models.kt                    # Modelos: UserProfile, ChatConversation, ChatMessage, PromptTemplate
│   ├── NuvioAiService.kt            # Integración de IA en streaming (Nuvio Rápido / Pro) y respaldo
│   └── NuvioRepository.kt           # Lectura/escritura en tiempo real en Firestore
└── ui/
    ├── NuvioViewModel.kt            # Estado global de la app, navegación y lógica de chat
    ├── components/
    │   └── NuvioComponents.kt       # Barra inferior, compositor, badges, Markdown y fechas
    ├── screens/
    │   ├── AuthScreen.kt            # Pantalla de inicio de sesión
    │   ├── HomeScreen.kt            # Inicio de chats
    │   ├── ChatDetailScreen.kt      # Vista de conversación activa
    │   ├── HistoryScreen.kt         # Historial con búsqueda y filtros por fecha
    │   ├── PromptsScreen.kt         # Biblioteca de indicaciones
    │   └── ProfileScreen.kt         # Perfil y configuración
    └── theme/
        ├── Color.kt                 # Paleta monocromática y acentos pastel de categorías
        ├── Theme.kt                 # Tema Material 3 de Nuvio
        └── Type.kt                  # Tipografías locales (Plus Jakarta Sans, Inter, JetBrains Mono)
```

---

## 3. Datos en la nube (Firestore)

Cada usuario tiene sus datos estrictamente aislados bajo su propio UID:

- `/users/{userId}` — Perfil y preferencias del asistente.
- `/users/{userId}/conversations/{conversationId}` — Metadatos de chats (título, vista previa, fijado, contador).
- `/users/{userId}/conversations/{conversationId}/messages/{messageId}` — Mensajes de cada conversación.
- `/users/{userId}/prompts/{promptId}` — Biblioteca de indicaciones y contador de usos.

Las reglas de seguridad están en `/firestore.rules` y el esquema de referencia en `/firebase-blueprint.json`.

---

## 4. Permisos de Android

- `INTERNET`: Necesario para la IA y la sincronización con la nube.
- `RECORD_AUDIO`: Se solicita únicamente al pulsar el botón de micrófono para dictado por voz.
- Selección de imágenes: Utiliza el selector oficial **Android Photo Picker** (sin requerir permisos de galería).
