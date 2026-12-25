# NoteNest — Folder Structure Guide

Here is the complete folder structure we will build across the next phases.  
Every folder has **one clear job**, so the project stays neat and easy to understand.

```text
NoteNest/
│
├── pom.xml                                  # Maven config: lists Spring Boot, MySQL, Security libraries
├── mvnw / mvnw.cmd                          # Maven Wrapper: runs Maven without installing it globally
├── .gitignore                               # Tells GitHub which files NOT to upload (secrets, target/, uploads/)
├── .env.example                             # Example environment variables for deployment
├── Dockerfile                               # Used later in Phase 6 to deploy to Render / Railway
├── README.md                                # Main project guide & setup instructions
│
├── docs/                                    # Phase 1 planning & beginner documentation
│   ├── 01-ARCHITECTURE.md                   # System design, security, duplicate detection, roadmap
│   ├── 02-FOLDER-STRUCTURE.md               # This file
│   └── 03-DATABASE-DESIGN.md                # ER diagram, tables, columns, relationships, SQL examples
│
├── database/                                # Ready-to-run MySQL scripts
│   ├── schema.sql                           # Creates notenest_db and all 6 tables
│   └── seed.sql                             # Sample subjects (semesters 1–8)
│
├── uploads/                                 # Created automatically at runtime (ignored by Git!)
│   └── notes/                               # Stores uploaded PDFs & images using safe UUID filenames
│
└── src/
    ├── main/
    │   ├── java/com/notenest/
    │   │   ├── NoteNestApplication.java     # Main entry point (starts Spring Boot)
    │   │   │
    │   │   ├── config/                      # App configuration & startup setup
    │   │   │   ├── SecurityConfig.java      # Spring Security rules (who can access which URL)
    │   │   │   ├── DataInitializer.java     # Seeds default ADMIN & sample STUDENT + subjects on first run
    │   │   │   └── UploadProperties.java    # Reads upload folder & max file size from config
    │   │   │
    │   │   ├── entity/                      # Java classes matching each MySQL table
    │   │   │   ├── User.java                # -> users table
    │   │   │   ├── Subject.java             # -> subjects table
    │   │   │   ├── Note.java                # -> notes table
    │   │   │   ├── Rating.java              # -> ratings table
    │   │   │   ├── NoteRequest.java         # -> note_requests table
    │   │   │   ├── Download.java            # -> downloads table
    │   │   │   └── enums/
    │   │   │       ├── Role.java            # STUDENT, ADMIN
    │   │   │       ├── NoteType.java        # PDF, HANDWRITTEN
    │   │   │       ├── NoteStatus.java      # ACTIVE, HIDDEN
    │   │   │       └── RequestStatus.java   # OPEN, FULFILLED, CLOSED
    │   │   │
    │   │   ├── repository/                  # Database talkers (Spring Data JPA generates SQL automatically)
    │   │   │   ├── UserRepository.java
    │   │   │   ├── SubjectRepository.java
    │   │   │   ├── NoteRepository.java
    │   │   │   ├── RatingRepository.java
    │   │   │   ├── NoteRequestRepository.java
    │   │   │   └── DownloadRepository.java
    │   │   │
    │   │   ├── dto/                         # Clean data shapes sent to/from the frontend
    │   │   │   ├── auth/                    # LoginRequest, RegisterRequest, UserResponse
    │   │   │   ├── note/                    # NoteResponse, NoteDetailResponse, DuplicateNoteResponse
    │   │   │   ├── rating/                  # RatingRequest, RatingResponse
    │   │   │   ├── request/                 # NoteRequestCreateDto, NoteRequestResponse
    │   │   │   ├── subject/                 # SubjectDto
    │   │   │   └── admin/                   # AdminStatsResponse, UserAdminResponse
    │   │   │
    │   │   ├── security/                    # Login user bridge for Spring Security
    │   │   │   ├── CustomUserDetails.java
    │   │   │   └── CustomUserDetailsService.java
    │   │   │
    │   │   ├── service/                     # Brain of the app (business rules)
    │   │   │   ├── AuthService.java         # Register, login check, password hashing
    │   │   │   ├── FileStorageService.java  # Validate file type/size, SHA-256 hash, save/load/delete
    │   │   │   ├── SubjectService.java      # Subject CRUD
    │   │   │   ├── NoteService.java         # Upload + duplicate check, search, preview, download, delete
    │   │   │   ├── RatingService.java       # Add/update star rating, recalculate note average
    │   │   │   ├── NoteRequestService.java  # Create, list, fulfill requests
    │   │   │   ├── UserService.java         # Profile updates, contribution score, leaderboard
    │   │   │   └── AdminService.java        # Stats, toggle user active status, moderate notes
    │   │   │
    │   │   ├── controller/                  # REST API endpoints called by JavaScript
    │   │   │   ├── AuthController.java      # /api/auth/**
    │   │   │   ├── SubjectController.java   # /api/subjects/**
    │   │   │   ├── NoteController.java      # /api/notes/**
    │   │   │   ├── RatingController.java    # /api/notes/{id}/ratings/**
    │   │   │   ├── NoteRequestController.java # /api/requests/**
    │   │   │   ├── UserController.java      # /api/users/**
    │   │   │   └── AdminController.java     # /api/admin/**
    │   │   │
    │   │   └── exception/                   # Friendly error handling
    │   │       ├── ApiError.java
    │   │       ├── DuplicateFileException.java
    │   │       ├── ResourceNotFoundException.java
    │   │       ├── InvalidFileException.java
    │   │       └── GlobalExceptionHandler.java
    │   │
    │   └── resources/
    │       ├── application.properties       # Spring Boot, MySQL, file upload settings
    │       │
    │       └── static/                      # Complete Frontend (served directly at http://localhost:8080)
    │           ├── index.html               # Welcome / Landing page (or redirect to dashboard)
    │           ├── login.html               # Login page (purple & white theme)
    │           ├── register.html            # Student registration page
    │           ├── dashboard.html           # Main dashboard with recent notes, stats & search
    │           ├── upload.html              # Drag-and-drop upload form + duplicate alert UI
    │           ├── note-detail.html         # Live PDF/Image preview, download, ratings & reviews
    │           ├── requests.html            # Browse & post missing study material requests
    │           ├── profile.html             # My uploads, contribution score, badges & leaderboard
    │           ├── admin.html               # Admin dashboard (users, notes, subjects, stats)
    │           │
    │           ├── css/
    │           │   ├── variables.css        # Purple & white color palette, shadows, fonts
    │           │   ├── style.css            # Global layout, navbar, cards, buttons, modals, forms
    │           │   └── responsive.css       # Mobile & tablet adjustments
    │           │
    │           └── js/
    │               ├── api.js               # Helper around fetch() with error handling & auth check
    │               ├── ui.js                # Navbar builder, toast notifications, star renderer
    │               ├── auth.js              # Login & Register form logic
    │               ├── dashboard.js         # Recent notes, search & filters
    │               ├── upload.js            # Upload validation, drag-drop, duplicate warning
    │               ├── note-detail.js       # Preview, download button, reviews submission
    │               ├── requests.js          # Request creation & fulfillment
    │               ├── profile.js           # User profile, my notes, leaderboard
    │               └── admin.js             # Admin tables, moderation & stats
    │
    └── test/
        └── java/com/notenest/
            ├── FileHashAndValidationTests.java  # Tests SHA-256 duplicate detection & file validation
            └── NoteNestApplicationTests.java    # Basic app & context test
```

---

## Simple Beginner Mental Model: The "Controller → Service → Repository" Pattern

Whenever a user clicks a button (for example, **"Upload Note"**), the request walks through 3 clean steps:

1. **Controller** (`NoteController.java`) — Receives the HTTP request from the browser and checks the input format.
2. **Service** (`NoteService.java`) — Runs the actual logic (validates PDF/image, computes SHA-256 hash, checks if duplicate exists, saves file, adds +10 points).
3. **Repository** (`NoteRepository.java`) — Saves or reads rows in MySQL.

Then the result travels back to JavaScript, which updates the beautiful purple-and-white webpage!

### Why use DTOs?
If we returned the raw `User` entity to the browser, it could accidentally expose `passwordHash`!  
**DTOs (Data Transfer Objects)** act like a safe postcard: we only put safe fields on it (`fullName`, `email`, `semester`, `contributionScore`) and **never** `passwordHash`.
