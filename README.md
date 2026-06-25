# OneScanProfile

OneScanProfile is a native Android application built using Android Studio, featuring an offline-first local database and a serverless web fallback system that allows you to instantly share your professional details (Name, Contact Info, GitHub, LinkedIn, and Resume) via a single custom QR code.

---

## Key Features

* **Offline-First Storage**: Your profile information is saved securely on your phone using a local SQLite database. No server needed to generate your QR code!
* **Decentralized & Serverless Web Fallback**: When anyone scans your QR code, it opens a beautiful, responsive, and animated profile web card hosted on GitHub Pages. The card reads details directly from the URL query parameters, so you never need to manage or pay for a backend server or database.
* **Professional Layout**: Clean and modern Material Design layout with outlined text input fields, toolbars, and section separators.
* **Offline PDF Support**: View your uploaded local PDF resume directly in the app.
* **GitHub & LinkedIn Quick Links**: Allows recruiters and contacts to open your profiles in one tap.

---

## Screenshots

| Home Screen | Edit Profile | QR Code Screen |
| :---: | :---: | :---: |
| <img src="screenshots/home_screen.png" width="250" alt="Home Screen"/> | <img src="screenshots/edit_profile.png" width="250" alt="Edit Profile"/> | <img src="screenshots/qr_code_screen.png" width="250" alt="QR Code Screen"/> |

---

## How it Works under the Hood

1. **Input Details**: Open the app and fill in your details (photo URL, name, email, GitHub/LinkedIn links, and a web URL to your resume).
2. **Generate QR**: The app generates a QR code containing your GitHub Pages URL with your details encoded as parameters:
   `https://pranav-mistry.github.io/onescanprofile/?name=YourName&email=your@email.com&github=yourusername...`
3. **Scan & View**: When scanned, the browser renders a modern, animated profile card with direct buttons to email, call, open GitHub, open LinkedIn, or view your resume.

---

## Tech Stack

* **Mobile App**: Native Android (Java), SQLite (Database Helper), Material Design Components.
* **Web Fallback**: HTML5, CSS3 (Modern Glassmorphism & Animations), JavaScript, FontAwesome.
* **Hosting**: GitHub Pages (Static website hosting).

---

## How to Setup & Run

1. Clone this repository:
   ```bash
   git clone https://github.com/Pranav-Mistry/onescanprofile.git
   ```
2. Open the project in **Android Studio**.
3. Let Gradle sync and build the project.
4. Deploy and run on your physical Android device or Emulator.
