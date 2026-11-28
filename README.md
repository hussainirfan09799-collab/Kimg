# GMB AI (Native Android)

Native Android (Kotlin + Jetpack Compose + Material 3) rewrite of **GMB Personal AI / ULTRON**.

## Features Ported
- **Control Center (`HomeScreen`)**: Adaptive 2-column/4-column dashboard with animated glowing Orb, system status indicator, and all 10 Control Center modules.
- **Supabase Account (`AuthScreen`)**: Email/password Login, Sign Up, Sign Out, and persisted user session via DataStore.
- **Live Chat (`ChatScreen`)**: Cloud-synced conversations (`gmb_ai_conversations`, `gmb_ai_messages`), `gmb-chat` Edge Function replies with personalized preferences, voice input via Android `SpeechRecognizer`, and reply speech toggle.
- **Tasks (`TasksScreen`)**: Daily task checklist with local DataStore persistence and `gmb_ai_tasks` cloud sync (`open`/`done`).
- **Second Brain Memory (`MemoryScreen`)**: Categorized Notes (`personal_note`), Projects (`project`), Skills (`skill`), and Context (`context`) synced with `gmb_ai_memories`.
- **Voice Control (`VoiceScreen`)**: Foreground `Hey Ultron` wake-word recognition, one-time speech capture, quick voice commands (`open tasks/memory/chat/vision/jarvis`, `mute/unmute replies`, `stop listening`, web search & URL links), SonexLabs `gmb-tts` MP3 playback with Android `TextToSpeech` fallback, and speed/pitch sliders.
- **Live Vision (`VisionScreen`)**: CameraX live camera preview and Android Photo Picker (`PickVisualMedia`) to send a single still JPEG frame to `gmb-chat` for multimodal analysis.
- **Build Workspace (`BuildScreen`)**: Idea-to-plan generator routed into Live Chat.
- **Connect (`ConnectScreen`)**: Integration status overview for Supabase Auth/DB, GMB AI, SonexLabs TTS, and unconfigured third-party OAuth services.
- **JARVIS Control Center (`JarvisScreen`)**: 8 interactive panels (Abilities & Skills, Speaking, Listening, Shortcuts, Routines, Permissions with Android runtime checks/file picker/app settings deep link, General settings, and Second Brain).
- **Native Runtime (`DeployScreen`)**: Native Android runtime & sync summary.

## Known Limitations
- Wake-word listening runs in the foreground while the app is active and automatically pauses when backgrounded (no hidden background microphone service).
- Screen capture uses Android Photo Picker for screenshots alongside live CameraX capture rather than an always-on background screen-monitoring service.
- Google Calendar, Gmail, YouTube Data API, and Stock Market integrations remain marked as requiring separate OAuth/provider setup, matching the original app.
