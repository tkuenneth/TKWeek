# Welcome #

**TKWeek** is a date and calendaring tool for Android. It is published under the terms of the MIT License. The app was first released in 2010. Want to help improve the app? Contributions are welcome.

<p>
<a href='https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.thomaskuenneth.tkweek%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ftkuenneth%2FTKWeek%22%2C%22author%22%3A%22tkuenneth%22%2C%22name%22%3A%22TKWeek%22%7D'><img height="80" alt='Get it on Obtainium' src='docs/assets/badge_obtainium.png'/></a>
<a href="https://f-droid.org/packages/com.thomaskuenneth.tkweek/">
    <img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">
</a>
</p>

## Gradle cheat sheet

- Run tests: `./gradlew testDebugUnitTest connectedDebugAndroidTest`
- Update store screenshots for every device class: `./gradlew :screenshots:generateStoreScreenshots` (starts `Pixel_10`, `Pixel_10_Pro_Fold` and `Pixel_Tablet` in turn, so none of them may already be running)
- Regenerate the app icons, the background shapes, the store icon and the favicon: `python3 artwork/render_app_icon.py` (needs rsvg-convert and ImageMagick)
- Regenerate the feature graphic and the GitHub social media preview: `python3 artwork/render_graphics.py` (needs rsvg-convert and ImageMagick)
- Update the baseline profile: `./gradlew :app:generateReleaseBaselineProfile` (plain `generateBaselineProfile` would also build one for the screenshots variant, which does not ship)
