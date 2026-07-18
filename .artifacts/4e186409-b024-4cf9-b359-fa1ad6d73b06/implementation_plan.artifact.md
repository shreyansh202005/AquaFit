# Implementation Plan - Fix Dark Mode and Verify Settings

The goal is to make Dark Mode functional across the app by replacing hardcoded colors with theme-aware colors and ensuring all settings (especially the "Test Alarm") work as expected.

## User Review Required

> [!IMPORTANT]
> - I will be replacing hardcoded blue gradients with theme-aware backgrounds. In Dark Mode, the app will transition to deeper blues and darker surfaces while maintaining the "Water" aesthetic.
> - The "Test Alarm" button in Settings will now trigger an actual alarm after a 5-second delay to allow you to verify the ringing behavior.

## Proposed Changes

### [Component] Theme and Global Colors

#### [MODIFY] [Theme.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/ui/theme/Theme.kt)
- Update `AquaFitTheme` to respect the `darkMode` preference.
- Add a custom `CompositionLocal` or a helper to provide dynamic gradients (e.g., `LocalAquaFitGradients`).

### [Component] Main Activity

#### [MODIFY] [MainActivity.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/MainActivity.kt)
- Observe `darkMode` preference changes to update the theme reactively.

### [Component] Screens (Backgrounds and Components)

#### [MODIFY] [HomeScreen.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/HomeScreen.kt)
#### [MODIFY] [SettingsScreen.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/SettingsScreen.kt)
#### [MODIFY] [ReminderScreen.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/ReminderScreen.kt)
#### [MODIFY] [HistoryScreen.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/HistoryScreen.kt)
- Replace hardcoded `Brush.verticalGradient` and `Color` values with theme-aware colors.

### [Component] Settings Functionality

#### [MODIFY] [SettingsScreen.kt](file:///C:/Users/DELL/AndroidStudioProjects/AquaFit/app/src/main/java/com/shreyansh/aquafit/SettingsScreen.kt)
- Implement "Test Alarm" logic (triggers `AlarmService` after 5 seconds).
- Ensure `darkMode` toggle updates the app theme instantly.

## Verification Plan

### Automated Tests
- `gradlew :app:assembleDebug` to verify compilation.

### Manual Verification
- Toggle Dark Mode in Settings and verify the background and cards change color instantly.
- Click "Test Alarm" in Settings, wait 5 seconds, and verify the alarm rings and shows the alarm screen.
- Verify other settings (Daily Goal, Profile) are saved correctly by navigating away and back.
