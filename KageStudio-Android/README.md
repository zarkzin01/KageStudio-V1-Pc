# KageStudio Mobile

Projeto Android nativo em Kotlin + Jetpack Compose.

## Recursos da versão inicial
- Importar um vídeo do dispositivo.
- Pré-visualizar o vídeo.
- Definir o tempo inicial e final em segundos.
- Renderizar o trecho selecionado para MP4 usando AndroidX Media3 Transformer.

## Gerar APK
Abra a pasta `KageStudio-Android` no Android Studio e aguarde a sincronização do Gradle. Depois use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

O APK de depuração será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Observação
Esta é a base funcional inicial do editor. Ainda não inclui timeline multipista, sobreposição de texto, filtros, transições, stickers, mixagem de várias faixas ou exportação com presets avançados.
