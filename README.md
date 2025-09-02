# Camera Session App

A native Android app for capturing images session-wise with SQLite database storage. Built with Kotlin + XML.

## 🚀 How to Run the App

### Prerequisites
- Android Studio (latest version)
- Android device with camera OR emulator with camera support
- Minimum SDK: API 24 (Android 7.0)

### Setup Steps
1. **Clone/Download** the project
2. **Open** in Android Studio
3. **Sync** project with Gradle files
4. **Connect** your Android device (enable USB debugging)
5. **Run** the app
6. **Grant camera permissions** when prompted

### First Usage
1. Tap **➕ button** to create new session
2. Fill **details** (Session ID, Name, Age)
3. **Take photos** using camera
4. **End session** to save
5. **View sessions** on main screen
6. **Search sessions** using session ID

## Project Structure

```
app/src/main/java/com/example/camerasession/
├── MainActivity.kt                # Main screen (session list + search)
├── SessionFormActivity.kt         # Create new session form
├── SessionDetailActivity.kt       # View session details + images
├── CameraActivity.kt              # Camera for taking photos
├── data/
│   ├── Session.kt                 # Database table structure
│   ├── SessionDao.kt              # Database operations
│   └── SessionDatabase.kt         # Database setup
├── repository/
│   └── SessionRepository.kt       # Data management
├── viewmodel/
│   └── SessionViewModel.kt        # UI logic
└── ui/
    ├── SessionAdapter.kt          # Display session list
    └── ImageAdapter.kt            # Display image grid

app/src/main/res/layout/
├── activity_main.xml              # Main screen layout
├── activity_session_form.xml      # Session form layout
├── activity_session_detail.xml    # Session details layout
├── activity_camera.xml            # Camera screen layout
├── item_session.xml               # Session card design
└── item_image.xml                 # Image card design
```

## 📦 Dependencies

### Core Libraries

```
// Camera
implementation "androidx.camera:camera-core:1.3.1"
implementation "androidx.camera:camera-camera2:1.3.1"
implementation "androidx.camera:camera-lifecycle:1.3.1"
implementation "androidx.camera:camera-view:1.3.1"

// Database
implementation "androidx.room:room-runtime:2.6.1"
implementation "androidx.room:room-ktx:2.6.1"
kapt "androidx.room:room-compiler:2.6.1"

// UI & Architecture
implementation "androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0"
implementation "androidx.lifecycle:lifecycle-livedata-ktx:2.7.0"
implementation "androidx.recyclerview:recyclerview:1.3.2"
implementation "com.github.bumptech.glide:glide:4.16.0"
```

## 💡 How It Works

**Flow:** Create Session → Fill Details → Take Photos → Save Session → View/Search Sessions

**Storage:**
- **Session details** saved in SQLite database
- **Images** saved in app-specific folder: `Android/data/camerasession/files/Sessions/[SessionID]/`

**Features:**
- Session-wise photo organization
- Search sessions by Session ID
- Zoom + front/back camera switch
- Auto-sync between database and files

---




    
 
