# FluentQuest AI — Android App (Kotlin + Jetpack Compose + Gemini 3.8 Flash)

App nativa de Android **100% autocontenida en el teléfono** ($0 en servidores o bases de datos en la nube) para aprender a **hablar inglés** de forma gamificada e interactiva usando la **API de Google Gemini (`gemini-3.8-flash`)**.

## Características principales

1. **Login multi-usuario y progreso local (`Room` + `PBKDF2`)**:
   - Crea perfiles locales con contraseña segura (salted PBKDF2-HMAC-SHA256) y cambio rápido de perfil.
   - Guarda XP, nivel RPG, racha diaria (streak), nivel CEFR (`A1`–`C2`), dominio por habilidad y sesiones orales directamente en SQLite en el teléfono.
2. **Evaluación inicial no estática (20 preguntas)**:
   - Cada vez que la inicias, `gemini-3.8-flash` genera un examen único de 20 preguntas progresivas (`A1` → `C2`) con un tema diferente.
   - Evalúa **Listening** (reproducido con voz neuronal mediante `TextToSpeech` a velocidad normal o `0.8x`), **Comprensión lectora**, **Gramática** y **Vocabulario**, siempre con 4 alternativas.
3. **Plan de estudios detallado y adaptativo (`curriculum_master.json`)**:
   - Catálogo completo `A1` a `C2` con metas gramaticales, vocabulario y misiones orales obligatorias.
   - La IA analiza tus aciertos/errores y marca qué debes **REINFORCE** (reforzar), qué ya **MASTERED** (dominado) y qué desbloquear después.
4. **Práctica oral obligatoria y Speaking Arena IA**:
   - Cada lección termina con un reto oral obligatorio usando el micrófono.
   - La **Speaking Arena** permite conversar por voz en escenarios reales (*Cafetería*, *Check-in*, *Entrevista laboral*, *Daily Standup*, *Debate*) enviando tu transcripción + audio WAV multimodal a `gemini-3.8-flash` para recibir puntaje, corrección de pronunciación/gramática en español y respuesta hablada de la IA.

## Cómo compilar e instalar en tu Android

1. Abre la carpeta `C:\Users\flore\Desktop\Vibe Coding Projects\FluentQuest-AI` en **Android Studio** (Ladybug / Meerkat o superior con JDK 17).
2. Espera a que Gradle sincronice las dependencias (`Sync Project with Gradle Files`).
3. Conecta tu celular Android por USB con **Depuración USB** activada y presiona **Run ▶** (o genera el APK en `Build > Build Bundle(s) / APK(s) > Build APK(s)`).
4. Al abrir la app, toca **Configurar Google Gemini API Key (Gratis)** y pega tu clave gratuita de [Google AI Studio](https://aistudio.google.com/).
