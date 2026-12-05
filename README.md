# DeepWiki — Neural Expressive AI Chat

Aplikasi chatbot Android berbasis Kotlin dan Jetpack Compose. DeepWiki mendukung 10 provider AI, streaming jawaban, kontrol tingkat penalaran, pencarian web, tools bawaan, serta konfigurasi server Model Context Protocol (MCP).

## Arah desain

Antarmuka memakai Material 3 sebagai fondasi: warna berasal dari `ColorScheme`, komponen mengikuti hierarki tonal, dan theme mendukung light/dark serta dynamic color pada perangkat yang kompatibel. Lapisan Neural Expressive memberi aksen gradient lembut pada fokus input, chip model berbentuk pill, dan transisi berbasis spring. Pengaturan aksesibilitas untuk mengurangi animasi dihormati oleh token motion.

Pemilih provider berada pada chip model di app bar dan membuka bottom sheet dengan ikon vektor, deskripsi, dan status konfigurasi key. Percakapan baru dimulai dari empty state dengan saran prompt yang disediakan melalui string resources. Input multi-baris menyediakan kontrol web search dan thinking effort, serta berubah menjadi kontrol stop selama model mengirim jawaban.

## Fitur

- 10 provider AI: Ollama Cloud, Qwen, OpenRouter, Groq, xAI Grok, NVIDIA NIM, Google Gemini, OpenAI, DeepSeek, dan Anthropic.
- Streaming chat dan pencarian daftar model dari layar pengaturan.
- Thinking effort, tampilan reasoning, Markdown, tabel, blok kode, dan subset notasi LaTeX.
- Tools bawaan untuk web search, memori, dan kontrol/pemanggilan MCP.
- Tambah, aktifkan, nonaktifkan, hapus, dan periksa server MCP.
- Theme light/dark dan dynamic color, serta motion spring yang dapat disederhanakan ketika animasi sistem dimatikan.

## Struktur sumber

```text
app/src/main/java/com/deepwiki/app/
├── engine/       # AiClient, McpManager, ToolExecutor
├── model/        # Provider, settings, pesan, MCP, tool dan thinking effort
├── prompt/       # SystemPromptBuilder
├── theme/        # NeoTheme, komponen desain reusable
├── ui/
│   ├── MainActivity.kt
│   ├── components/  # Empty state, provider picker, markdown, thinking, tool, navbar
│   └── screens/     # Chat, Settings, Tools
└── viewmodel/    # ChatViewModel dan ChatUiState
```

Ikon antarmuka dan logo provider disimpan sebagai `VectorDrawable` XML; glyph aksi utama memakai Material Icons Rounded yang sudah tersedia melalui dependency proyek. Tidak ada aset PNG baru atau dependency tambahan.

## Build lokal

Gunakan JDK 17 dan Gradle Wrapper:

```bash
./gradlew assembleDebug
```

APK debug dibuat di `app/build/outputs/apk/debug/`. Workflow GitHub Actions juga menjalankan `assembleDebug` memakai JDK 17.
