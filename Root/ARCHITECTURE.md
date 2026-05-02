# IntentOS — Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                    IntentOS - Architecture                       │
├──────────────────────────────────────────────────────────────────┤
│                                                                  │
│  ┌─────────────── PRESENTATION (Single Tab) ──────────────────┐ │
│  │                                                             │ │
│  │  Screen 1          Screen 2          Screen 3               │ │
│  │  ┌────────┐       ┌────────┐       ┌────────┐              │ │
│  │  │ Voice  │──────▶│ Plan   │──────▶│ Plan   │              │ │
│  │  │ Home   │ done  │ Anim.  │ auto  │ Review │              │ │
│  │  └────────┘       └────────┘       └────────┘              │ │
│  │    Mic + Text       Animated         Confirm/Cancel         │ │
│  │    Input            Steps            + Execute              │ │
│  │                                                             │ │
│  │  ┌──────────────────────────────────────────┐               │ │
│  │  │ Bottom Nav: [ 🏠 Home ] (single tab)    │               │ │
│  │  └──────────────────────────────────────────┘               │ │
│  └─────────────────────────────────────────────────────────────┘ │
│                           │                                      │
│                           ▼                                      │
│  ┌────────────────── CORE LAYER ──────────────────────────────┐ │
│  │                                                             │ │
│  │  ┌──────────────┐   ┌───────────────────┐                  │ │
│  │  │ INPUT LAYER  │──▶│ INTENT ENGINE     │                  │ │
│  │  │ Voice (STT)  │   │ Groq API (LLaMA)  │                  │ │
│  │  │ Text Input   │   │ llama-3.3-70b     │                  │ │
│  │  └──────────────┘   └────────┬──────────┘                  │ │
│  │                              │                              │ │
│  │                              ▼                              │ │
│  │                    ┌───────────────────┐                    │ │
│  │                    │  TASK PLANNER     │                    │ │
│  │                    │  JSON → PlanSteps │                    │ │
│  │                    └────────┬──────────┘                    │ │
│  │                             │                               │ │
│  │               ┌─────────────┼─────────────┐                │ │
│  │               ▼             ▼             ▼                │ │
│  │  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐       │ │
│  │  │ UI PERCEPT.  │ │  SEMANTIC    │ │   ACTION     │       │ │
│  │  │ Accessibility│ │  MATCHING    │ │  EXECUTOR    │       │ │
│  │  │ Tree Reader  │ │  Engine      │ │  Click/Type  │       │ │
│  │  └──────────────┘ └──────────────┘ └──────────────┘       │ │
│  │         (Phase 2)       (Phase 2)       (Phase 2)          │ │
│  └─────────────────────────────────────────────────────────────┘ │
│                           │                                      │
│                           ▼                                      │
│  ┌────────────────── DATA LAYER ──────────────────────────────┐ │
│  │                                                             │ │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐     │ │
│  │  │ USER MEMORY  │  │  UI MEMORY   │  │ TASK MEMORY  │     │ │
│  │  │ (Phase 3)    │  │  (Phase 3)   │  │ (Phase 3)    │     │ │
│  │  └──────────────┘  └──────────────┘  └──────────────┘     │ │
│  │                                                             │ │
│  └─────────────────────────────────────────────────────────────┘ │
│                                                                  │
│  Package: com.divyanshupatel.intentos                            │
│  Model: Groq API → llama-3.3-70b-versatile                      │
│  Theme: Dark only (#0A0A0F bg, #8B5CF6 accent)                  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

## Module Structure

```
app/src/main/java/com/divyanshupatel/intentos/
├── core/                    ← Engine modules
│   ├── input/               ← Voice + Text input
│   ├── intent/              ← Groq API intent processing
│   ├── planner/             ← Step plan generation
│   └── network/             ← Retrofit + Groq client
├── feature/                 ← Feature screens
│   └── home/                ← All 3 screens (single tab)
├── ui/theme/                ← Dark theme config
├── navigation/              ← NavGraph
├── IntentOSApplication.kt
└── MainActivity.kt
```
