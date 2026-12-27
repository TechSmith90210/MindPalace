![MindPalace: a calm place for your thoughts](.github/readme/banner.jpg)

# MindPalace

**Your own calm place to put your thoughts, and find them again.**

MindPalace is an Android app for two kinds of writing. **Fragments** are private notes: a line, a dream, a name you don't want to lose. **Blogs** are longer pieces that you can publish for other people to read.

**[Download the latest APK](https://github.com/TechSmith90210/MindPalace/releases/latest)** (Android 12 or newer)

## What it looks like

| Home | A fragment | Blogs | A blog |
| :---: | :---: | :---: | :---: |
| <img src=".github/readme/home.jpg" width="200" alt="Home in the evening, with the question What's on your mind and the latest fragments"> | <img src=".github/readme/fragment.jpg" width="200" alt="A fragment open on a dark page with hills at the bottom"> | <img src=".github/readme/blogs.jpg" width="200" alt="Blogs shown as books on shelves"> | <img src=".github/readme/blog.jpg" width="200" alt="An open blog with its cover across the top"> |
| **Search** | **Profile** | **Home in the morning** | **The way in** |
| <img src=".github/readme/search.jpg" width="200" alt="Search with the latest fragments below it"> | <img src=".github/readme/profile.jpg" width="200" alt="A profile with a picture, a few words and two blogs"> | <img src=".github/readme/morning.jpg" width="200" alt="Home in the morning, with a palace and a boat by the sea"> | <img src=".github/readme/welcome.jpg" width="200" alt="The welcome page, with arches leading to a glowing door"> |

The people and texts in these pictures are made up.

## What it does

- **Write a fragment** from Home by typing or speaking. It saves while you write.
- **Home follows your day.** The view goes from the sea in the morning to the stars at night.
- **Find it again.** Search looks through the titles and words of your fragments, and the titles and descriptions of blogs.
- **Blogs are books on a shelf.** A new blog is a draft that only you can read, until you publish it.
- **Keep writing offline.** What could not be saved stays on your phone and is sent later.
- **Undo** a fragment you swiped away. Anything that can't be undone asks you to hold the button.
- **Light and dark**, following your phone or your own choice.
- **Sign in** with Google or email, and reset a forgotten password from the app.

### Who can see what

Only you can read your fragments and drafts. Your published blogs, name, picture and the few words about you can be read by other people. The database enforces this, not just the app.

## Built with

- Kotlin, Jetpack Compose and Material 3
- Hilt for dependency injection
- Supabase for accounts and data, with row-level security
- Room for drafts that are not saved online yet
- [Compose Rich Editor](https://github.com/MohamedRejeb/compose-rich-editor) for writing

## Build it yourself

You need JDK 17, the Android SDK and your own [Supabase](https://supabase.com) project.

1. Create the database with the files in [`supabase/migrations`](supabase/migrations), in order.
2. In Supabase, under **Authentication → URL Configuration**, add `com.mindpalace.app://auth/**` to the redirect URLs and set the site URL to `com.mindpalace.app://auth/confirm`. Links in emails then open the app.
3. Create `local.properties` in the project folder:

   ```properties
   sdk.dir=/path/to/Android/sdk
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_KEY=your-publishable-key
   GOOGLE_CLIENT_ID=your-google-server-client-id
   ```

   Use only the publishable key. Google sign-in needs `GOOGLE_CLIENT_ID`; everything else works without it.

4. Build the app:

   ```bash
   ./gradlew :app:assembleDebug
   ```

Run the checks with:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

[`AGENTS.md`](AGENTS.md) explains how the code is organised.

## Ideas for later

- Reading blogs on the web
- Tags
- Sharing
- AI-powered features

## Contributing

Pull requests are welcome. For a big change, please open an issue first.

## License

[MIT](LICENSE)
