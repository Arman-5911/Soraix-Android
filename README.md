# SoraiX — Discover Beyond Reality 🌌

<p align="center">
  <strong>Your Ultimate Anime Discovery Experience.</strong>
</p>

<p align="center">
  Discover anime, explore manga and manhwa, track your collection, and stay updated with the latest releases — all in one place.
</p>

<p align="center">
  <a href="https://soraix.vercel.app">Website</a> •
  <a href="https://github.com/Arman-5911/Soraix-Android">Android Repository</a>
</p>

---

## ✨ About SoraiX

**SoraiX** is a modern anime discovery and entertainment platform designed to bring the anime experience into one unified ecosystem.

The Android application aims to provide a native mobile experience for discovering anime, exploring manga and manhwa, following airing schedules, and managing a personal entertainment library.

Built with a focus on modern Android development, smooth interactions, thoughtful UI/UX, and a consistent visual identity.

## 🚀 Core Features

- **Anime Discovery** — Explore and discover anime content.
- **Manga & Manhwa** — Discover manga and manhwa titles.
- **Airing Schedule** — Keep track of ongoing and upcoming anime releases.
- **Personal Library** — Organize and track your saved content.
- **Modern UI/UX** — A mobile-first interface with a polished visual experience.
- **Native Android Experience** — Built for Android rather than simply wrapping the website.

*Feature availability may evolve as development progresses.*

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Primary programming language |
| Jetpack Compose | Native UI development |
| Material 3 | UI components and design system |
| Android Jetpack | Android architecture components |
| Navigation Compose | App navigation |
| Kotlin Coroutines | Asynchronous operations |
| Retrofit & OkHttp | Network communication |
| Room Database | Local data persistence |
| DataStore | Preferences and settings |
| Coil | Image loading |
| Media3 | Media playback support |
| Gradle Kotlin DSL | Build configuration |

## 📂 Project Structure

```text
Soraix-Android/
│
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   ├── res/
│   │   │   └── AndroidManifest.xml
│   │   │
│   │   ├── test/
│   │   └── androidTest/
│   │
│   └── build.gradle.kts
│
├── gradle/
│   └── libs.versions.toml
│
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
├── .env.example
├── .gitignore
└── README.md
```

## ⚙️ Getting Started

### Prerequisites

- Android Studio
- JDK 11 or compatible configured Gradle toolchain
- Android SDK
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/Arman-5911/Soraix-Android.git
```

### 2. Open the Project

Open the cloned project in Android Studio and allow Gradle to synchronize.

### 3. Configure Environment Variables

If your local build requires environment variables, create a `.env` file using `.env.example` as a reference.

Never commit API keys, private credentials, or signing secrets.

### 4. Build the Application

On Windows:

```bash
gradlew.bat assembleDebug
```

On macOS/Linux:

```bash
./gradlew assembleDebug
```

### 5. Run the App

Connect an Android device or start an emulator, then run the application through Android Studio.

## 🌐 SoraiX Ecosystem

SoraiX is being developed as a multi-platform experience.

| Platform | Project |
|---|---|
| Web | [Soraix Website](https://soraix.vercel.app) |
| Android | [Soraix-Android](https://github.com/Arman-5911/Soraix-Android) |

Both platforms share the same overall vision while providing experiences optimized for their respective environments.

## 🔐 Security

- Keep API keys and credentials out of source control.
- Use environment-based configuration for sensitive values.
- Never expose private backend credentials in the client application.
- Protect release signing credentials.

## 🗺️ Roadmap

- [ ] Refine native Android UI/UX.
- [ ] Improve application startup performance.
- [ ] Optimize scrolling and screen transitions.
- [ ] Improve image loading and caching.
- [ ] Enhance anime and manga discovery.
- [ ] Improve personal library management.
- [ ] Strengthen error handling and network reliability.
- [ ] Prepare production-ready release builds.
- [ ] Publish the application through Google Play.

## 🤝 Contributing

Contributions, ideas, and suggestions are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Commit your changes.
4. Open a Pull Request.

## 📜 License

A license has not yet been specified. All rights remain with their respective owners until a license is added.

---

<p align="center">
  <strong>SoraiX</strong>
  <br/>
  Discover Beyond Reality.
  <br/><br/>
  Made with ❤️ by <a href="https://github.com/Arman-5911">Arman</a>
</p>
