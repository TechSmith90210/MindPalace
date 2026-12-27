# AGENTS.md

Guidance for coding agents working in this repository.

## Project

MindPalace is an Android app for personal notes ("fragments") and blog posts ("blogs"). It is a single Gradle module (`:app`) written in Kotlin with Jetpack Compose, Hilt, and Supabase (Auth and Postgrest).

- Package and application ID: `com.mindpalace.app`
- `minSdk` 31, `compileSdk` and `targetSdk` 35
- JDK 17 for Gradle, Java 11 bytecode target

## Setup

`local.properties` (ignored by Git) must define:

```properties
sdk.dir=<path to Android SDK>
SUPABASE_URL=<project URL>
SUPABASE_KEY=<publishable key>
GOOGLE_CLIENT_ID=<Google OAuth server client ID>
```

The build fails when `SUPABASE_URL` or `SUPABASE_KEY` is missing. It succeeds without `GOOGLE_CLIENT_ID`, but Google sign-in then does not work.

Use only the publishable key. Administrative keys must never appear in the app or in Git.

## Commands

```bash
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:lintDebug
```

```bash
./gradlew :app:testDebugUnitTest
```

Unit tests cover the editor save pipeline, blog field mapping, the order of blogs, search, dates, and auth routing and messages only. Add unit tests under `app/src/test/java` and instrumented tests under `app/src/androidTest/java`.

## Layout

All paths are under `app/src/main/java/com/mindpalace/app/`.

| Path | Contents |
| --- | --- |
| `core/` | Supabase client, time formatting, search highlighting |
| `data/local/` | Room storage for unsaved editor drafts |
| `data/repository/` | Repository implementations (all Supabase table access) |
| `data/model/` | `MindFragmentJson`, the stored document format |
| `domain/auth/` | Sign-up outcome, onboarding destination rule, error messages, links from emails, rules for names and passwords |
| `domain/search/` | Matching for the Search tab: titles and words of fragments, titles and descriptions of blogs |
| `domain/blog/` | Which blog comes first on the Blogs tab, and the order of the others |
| `domain/editor/` | Save pipeline (`DocumentSaver`), draft reconciliation, content encoding |
| `domain/model/` | Serializable models mapped to table columns |
| `domain/repository/` | Repository interfaces |
| `domain/usecase/` | Use cases, grouped by `auth`, `user`, `mind_blog`, `mind_fragment` |
| `di/` | Hilt modules for the client, repositories, and use cases |
| `presentation/` | `MainActivity`, navigation, screens, view models, components, theme |

The intended flow is screen, view model, use case, repository interface, repository implementation. A new use case or repository must be registered in `di/`. Some screens and view models read `SupabaseClient.client.auth` directly; do not add more such calls.

## Architecture notes

- **Two navigation hosts.** `presentation/navigation/MindNavigator.kt` handles splash, onboarding, and authentication. `presentation/screens/root/RootScreen.kt` owns the signed-in navigation and bottom bar. Register signed-in screens in `RootScreen`. The similar routes in `MindNavigator`'s `rootGraph` are not used by the bottom-bar controller.
- **Bottom bar.** Tab screens draw behind the bar, which blurs a recording of the screen made in `RootScreen`. Add `LocalBottomBarSpace` at the end of scrolling content and below centred content.
- **Theme.** All colours are in `theme/Theme.kt` and text styles in `theme/Type.kt`. Set a new colour role in both the light and dark schemes, because an unset role falls back to a Material default. Use `MaterialTheme` in screens, not literal colours. The view on Home is the exception: `theme/SkyColors.kt` holds its colours and positions for each hour, the same in both schemes.
- **Home.** Home draws behind the status bar and sets its icon colour. When scrolled, the view and the question move at half speed and the page slides over them, until the title sits on the page itself. It shows fragments only, no blogs. `EntryRow` is the one row for fragments, on Home and in All fragments. Home shows at most three fragments per day. Its microphone uses Android's speech screen, and the words start a new fragment through `newDocumentId(text)`.
- **Blogs and Profile.** Both use `GroundPage` (`components/GroundPage.kt`): a plum top with a hill, whose bar takes the colour of the page when it scrolls away. Its colours are `MaterialTheme.colorScheme.ground`. Blogs shows one blog on the ground and the others as books on shelves (`components/Book.kt`). The picture and cover of a book come from the blog's ID, so they never change. In Yours the draft written in last comes first.
- **Blog page.** A blog opens as a book: `BookCover` draws the same picture as on the shelf across the top, and the bar takes the colour of the page when the cover scrolls away. The cover folds away while writing.
- **Writing.** `editor/WritingPage.kt` holds what the fragment page and the blog page share: the paragraphs, the cursor, the keyboard and `WritingTools`. Each page passes its own bar, header and footer.
- **Search.** Its question and box stand on the same plum ground. The box stays at the top and takes the colour of the page with it (`SearchHeader`). `SearchIndex` holds the plain text of every fragment and is built off the main thread. A fragment found by its words shows the words around the match.
- **Status bar space.** `RootScreen` gives the space of the status bar only to screens inside `Box(belowStatusBar)`. Home, Search, Blogs, Profile, the fragment page and the blog page draw behind it and set its icon colour with `StatusBarIcons`.
- **Pages behind a tab.** Edit profile and Settings use `PlainPage`, without the plum ground. Settings opens from the gear on the own profile. Sign out asks with `PalaceDialog(hold = true)`, whose button has to be held (`components/HoldButton.kt`). Its light or dark choice is `theme/Look.kt`: Android keeps it for the app, so `isSystemInDarkTheme()` already follows it.
- **Opening and loading.** `components/Arrival.kt` has the shared movement: `rememberArrival` and `arriving` for a page that rises into place the first time, `FadeIn` to replace placeholders with content, and `loading` for the placeholders, which have the shape of what is coming.
- **Fragment page.** It is dark in both themes: `FragmentPageTheme` gives it the dark scheme, so use `MaterialTheme` colours in it as usual. It draws behind both system bars. The hills and the date come after the last paragraph and are replaced by `WritingTools` while the keyboard is open. Text colours are stored as the dark shades in `theme/TextColors.kt` and shown in lighter ones on a dark page, through `EditorFields(darkPage = true)`. Blogs do the same in the dark theme. `BlockComponent` keeps the cursor in view, because the rich text library does not.
- **Sheets, popups and messages.** Use `PalaceSheet` and `PalaceDialog` (`components/Popups.kt`), and `LocalMessages` (`components/Messages.kt`) instead of toasts and snackbars. `show(text, problem)` is a short message and `offer(text, action)` has a button such as Undo. A screen with something at its bottom edge reports it with `MessageSpace`. Anything that cannot be undone asks with `PalaceDialog(danger = true)`, whose button has to be held; what has an Undo does not ask. Keep them plain: no balloon and no logo.
- **Splash.** Android's splash screen shows `splash_logo` until the first screen is known. After two seconds `SplashScreen` takes over with the same logo and a loader, so keep the two looking the same.
- **The way in.** Welcome, account, sign in, new password, name and picture, and first fragment are the `EntranceStep`s in `MindNavigator`. One `EntranceHall` stays behind all of them, so the door comes nearer from page to page; the pages use `EntrancePage`, `EntranceButton` and `EntranceField` (`screens/onboarding/`) and are transparent. The hall gets lower while the keyboard is open. `walkIn()` goes through the door to Home; use it whenever someone gets in. The colours are in `theme/HallColors.kt`, the same in both themes. The first fragment is kept as an unsent draft, which Home sends.
- **Links from emails.** Confirming an address and choosing a new password open `com.mindpalace.app://auth/confirm` and `/reset` (`domain/auth/AuthLink.kt`). Both must be allowed under Authentication, URL Configuration, Redirect URLs in Supabase; otherwise the links open the site URL instead. A confirmation that is sent again always opens the site URL, so that should be the confirm address; it confirms the address without signing in. Sign-in uses PKCE, so a link works only on the phone that asked for it. `AuthLinkViewModel` opens it after the stored session is loaded.
- **Accounts.** A database trigger creates the `users` row for each new account. `users.onboarding_completed` alone decides between onboarding and home, through `User.destination()`. Show errors through `authErrorMessage`; raw Supabase messages include request details.
- **Failures.** A failed request is shown with `ErrorState`, never as an empty list. It says when the phone is offline and tries again by itself once it is back online; each page passes its own `Missing`, which has its words and its picture (`components/OfflinePicture.kt`). When older content is still on the screen, keep it and show a message instead. One-off outcomes (created, saved, signed out, failed) are events or actions, separate from screen content.
- **Tables.** The app uses `users`, `mind_blogs`, and `mind_fragments`. Column names are set with `@SerialName` on the domain models.
- **Database definitions.** `supabase/migrations/` holds the schema, grants, and row-level security policies, with rollbacks in `supabase/rollback/` and access tests in `supabase/tests/`. Check the live project before assuming a migration has been applied. Client-side filters are not access control.
- **Document format.** Fragments and blogs store `content` as JSON: `{"title": ..., "blocks": [{"id": ..., "text": <HTML>}]}`. Changes must stay able to read existing documents. `MindFragmentJson.kt` has no package declaration.
- **Editors.** `DocumentSaver` is the only writer for a fragment or blog. Editor view models load documents and `EditorSessions` keeps one saver per account and document. Screens report edits through `AutoSave` and must not call update use cases themselves. Read-only documents get no saver.
- **New documents.** Opening a new fragment or blog saves nothing. `EditorSessions.newDocumentId()` supplies the ID and `DocumentSaver` creates the row on the first text. If that fails, the draft is kept with `NEW_FRAGMENT` or `NEW_BLOG` as its base version. Call `UnsentDocuments.send()` before loading a list, because no list shows those drafts.
- **Blog drafts.** A new blog is created with `published = false`, and row-level security lets only its author read it. Always set `published` when creating one, because the column defaults to true for older app versions. Only `PublishBlogUseCase` publishes. The app needs migration `20261226205956_blog_drafts`; without it the Blogs tab cannot load.
- **Deleting from a list.** `NoteDeletion` hides a note and deletes it when the time to undo is over. Call its `commit()` before loading a list of notes.
- **Writes.** Updates and deletes select the affected row and treat zero rows as a failure. Document updates also match `last_updated` against the version the edits started from, and fail with `DocumentChangedException` when it differs. `DocumentSaver` then reports `SaveStatus.Conflict` and the user chooses a copy.
- **Backup.** `res/xml/` excludes the sign-in session and the editor drafts from backup and device transfer.

## Known defects

Do not copy these patterns. The planned fixes are in `docs/IMPLEMENTATION_PLAN.md`.

- Some existing blogs have title and description swapped by an earlier bug. Always construct `MindBlog` with named arguments.
- Search loads every fragment and blog to do its work, and does not match the words inside blogs.

## Working rules

- Follow `docs/IMPLEMENTATION_PLAN.md` for planned work. Implement one phase at a time and complete its acceptance checks before starting the next.
- The `users` table holds private fields (email, sign-in metadata). Read it only for the signed-in owner. Use the `public_profiles` view and the `PublicProfile` model for anyone else.
- Do not log document content, email addresses, profile objects, or tokens.
- Report repository failures to the user. Do not turn a failed request into an empty or successful state.
- Use dedicated test accounts and records. The configured Supabase project is a live service.
- Library versions belong in `gradle/libs.versions.toml`. Supabase, Ktor, and credential libraries are still declared inline in `app/build.gradle.kts`.
- Kotlin code style is `official`.

## Before committing

- `mindpalace_keystore.jks` is the signing keystore in the repository root. It is listed in `.gitignore`; never force-add it. Stage files by name rather than with `git add -A` or `git add .`.
- Do not commit build outputs under `app/release/`.
- `gradle.properties` may contain a machine-specific `org.gradle.java.home` line. Do not commit that line.
