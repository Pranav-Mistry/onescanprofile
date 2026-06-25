# OneScan Profile - Web Fallback

This document explains how to set up the web fallback feature for the OneScan Profile app, which allows QR codes to open a web page when the app is not installed.

## Web Fallback Overview

The web fallback feature works by:

1. Generating QR codes that contain a URL pointing to a hosted web page
2. The web page displays the profile information in a mobile-friendly format
3. When the QR code is scanned:
   - If the app is installed, it will open directly with the profile data
   - If the app is not installed, the web page will be shown instead

## Setting Up GitHub Pages

1. **Create a GitHub repository** (if you haven't already)
   - Go to [GitHub](https://github.com) and create a new repository named `onescanprofile` (or your preferred name)
   - Make sure to initialize it with a README

2. **Set up GitHub Pages**
   - Go to your repository settings
   - Navigate to "Pages" in the left sidebar
   - Under "Source", select the `main` branch and `/ (root)` folder
   - Click "Save"

3. **Upload the web files**
   - Copy the `index.html` file from `app/src/main/assets/web/` to the root of your repository
   - Commit and push the changes to the `main` branch

4. **Update the app configuration**
   - In `QRGeneratorActivity.java`, update the `WEB_PAGE_BASE_URL` constant to match your GitHub Pages URL:
     ```java
     private static final String WEB_PAGE_BASE_URL = "https://yourusername.github.io/onescanprofile";
     ```
   - In `ProfileViewerActivity.java`, update the `loadDataWithBaseURL` call to use your GitHub Pages URL

## Testing the Web Fallback

1. **Test the web page directly**
   - Open a browser and navigate to your GitHub Pages URL with some test parameters:
     ```
     https://yourusername.github.io/onescanprofile?name=Test+User&github=testuser&linkedin=testuser&resume=https://example.com/resume.pdf
     ```
   - Verify that the profile information is displayed correctly

2. **Test the QR code**
   - Generate a QR code in the app
   - Scan it with a device that doesn't have the app installed
   - It should open the web page in the browser
   - On a device with the app installed, it should open the app directly

## Customizing the Web Page

You can customize the web page by editing the `index.html` file in the `app/src/main/assets/web/` directory. The page uses:

- Responsive design that works on mobile and desktop
- Modern CSS with smooth animations
- Font Awesome icons
- Custom styling that matches the app's theme

## Troubleshooting

- If the web page doesn't load, check the browser's developer console for errors
- Make sure all required files are in the correct location in your GitHub repository
- Verify that GitHub Pages is enabled and configured correctly in your repository settings
- Clear your browser cache if you've made changes to the web page but don't see them

## Security Considerations

- The web page is static and doesn't store any data
- All profile data is passed via URL parameters
- The page uses HTTPS when hosted on GitHub Pages
- Be careful not to include sensitive information in the profile data
