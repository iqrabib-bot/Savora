# Savora: Speech-Enabled Smart Recipe Assistant & Meal Planner
Video Link:https://drive.google.com/file/d/1Ml0r-n0hWJ2yWgHwKAUDu7jUNzRHwo9S/view?usp=sharing
Savora is a responsive native Android application designed to bridge the gap between production-grade Generative AI models and low-latency mobile user experience. Built with Kotlin, it delivers on-device intelligent orchestration by integrating the Google Gemini API for dynamic meal planning and the CalorieNinjas API for real-time macro-nutrition profiling.

---

## 🚀 Core Architectural Features

* **Dual Search & Evaluation Architecture:** Implements a hybrid search discovery system providing standard text-based recipe lookups alongside an advanced Google Gemini API-powered AI recipe planner. 





Includes evaluation prompt structures to compare model accuracy and generation consistency.
* **Intelligent Voice Greeting:** Programmed with a native Kotlin speech controller that queries active device profiles to cache and render a neural American English welcome greeting instantly upon application startup, completely bypassing engine initialization latency edge cases.
* **Multi-API Nutrition Orchestration:** Real-time backend pipeline that dynamically parses generated recipe components through the CalorieNinjas API, mapping raw JSON strings into precise macro-nutrition UI indicators (Proteins, Carbs, Fats, Calories).
* **Offline-First Resilience:** Integrated localized database caching using a decoupled Repository pattern to securely store favorites, custom meal plans, and preferred recipes for 100% core functionality without network dependency.

---

## 🛠️ Technical Stack & Frameworks

* **Platform:** Native Android (Kotlin, Java)
* **AI & LLM Integration:** Google Gemini API, Google AI Studio, Prompt Engineering & Structured Outputs
* **External APIs:** CalorieNinjas Analytics API
* **Data Layer & Architecture:** Repository & Service Patterns, Secure Local Bookmarking
* **Methodologies:** Git Version Control, Technical Documentation, Agile Frameworks

---

## 💻 Local Setup & Deployment

Follow these structured steps to configure and run the production environment locally:

### Prerequisites
* **Android Studio** (Latest Stable Version)
* An Android Emulator or physical testing device

### Installation Steps

1. **Clone the Repository:**
   ```bash
   git clone [https://github.com/iqrabib-bot/Savora.git](https://github.com/iqrabib-bot/Savora.git)
   cd Savora
   *Originally prototyped via Google AI Studio and scaled into a production-ready architectural showcase.*
