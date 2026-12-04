CSE 489 Lab Exam - Smart Geo-Tagged Landmarks (v5)
====================================================

1. PROJECT OVERVIEW
-------------------
An Android app (Kotlin, Jetpack Compose) that works with the faculty-provided
REST API (https://labs.anontech.info/cse489/exm3/api.php) to view, visit,
filter, add, delete and restore geo-tagged landmarks in Bangladesh. Each
landmark has a title, latitude/longitude, an image and a server-computed,
activity-based score. The app keeps working offline: data is cached locally
and visits made offline are queued and synced later in the background.

Setup: open the project folder in Android Studio and put your student key in
local.properties:

    API_KEY=your_key_here

(local.properties is machine-specific and is not committed.) Then run the
"app" configuration on a device/emulator with Google Play services.

2. FEATURES IMPLEMENTED
-----------------------
Bottom navigation with 4 tabs: Map, Landmarks, Activity, Add/View.

- Landmarks display: fetched from get_landmarks; title, image and score shown.
- Map view (OpenStreetMap via osmdroid): all landmarks as markers, map
  centred on Bangladesh, marker colour goes red -> yellow -> green from the
  lowest to the highest score (by rank among the current landmarks, because
  the scoring formula and scale differ per student key). Tapping a marker opens a bottom
  sheet with details and a Visit button. A legend explains the colours.
- Visit feature: gets the current GPS fix (Fused Location), sends
  visit_landmark, receives a job_id, then a WorkManager worker polls
  get_job_status in the background until the job is done/failed. The returned
  distance is shown in a Snackbar and in the Activity tab. The UI thread is
  never blocked and the distance is never expected in the visit response.
- Landmarks list: cards with image, title and score; sort by score
  (high->low / low->high) and filter by a minimum-score slider. Tapping a card
  opens the same detail sheet as the map.
- Activity screen: recent visits with landmark name, visit time and distance,
  plus live status (Queued (offline) / Processing / Failed + reason).
- Add landmark: title, latitude, longitude (auto-filled from GPS when the tab
  opens, or with "Use my current location"), image from the Android Photo
  Picker. The image is scaled/compressed to a JPEG under 2 MB and uploaded as
  multipart/form-data.
- Soft delete: delete from the list (with confirmation) calls delete_landmark;
  the item disappears, a Snackbar offers Undo (restore_landmark), and the
  Add/View tab lists deleted landmarks with a Restore button.
- Error handling: success/info via Snackbar; errors via dialogs (invalid key
  403, not found, no location, upload problems, etc.). All DTO fields are
  nullable and invalid rows are skipped, so changing server data cannot
  crash the app.

3. API USAGE
------------
Base URL: https://labs.anontech.info/cse489/exm3/api.php, the `key` query
parameter is added to every request by an OkHttp interceptor.

  get_landmarks     GET   -> list of active landmarks (cached in Room)
  visit_landmark    POST  JSON {landmark_id, user_lat, user_lon} -> {job_id, status:"pending"}
  get_job_status    GET   &job_id=N -> pending | done (+distance) | failed (+error)
  create_landmark   POST  multipart/form-data: title, lat, lon, image
                          (built with OkHttp MultipartBody.Builder)
  delete_landmark   POST  form-urlencoded: id
  restore_landmark  POST  form-urlencoded: id

Image paths returned by the server ("uploads/...") are prefixed with
https://labs.anontech.info/cse489/exm3/ before loading with Coil.
HTTP 403 {"error":"invalid_or_expired_key"} is shown as a dialog telling the
user to check API_KEY.

4. OFFLINE STRATEGY
-------------------
- Room is the single source of truth. The UI only observes Room (Flow);
  network results are written into Room.
- get_landmarks replaces the cached landmark table in one transaction, so
  landmarks soft-deleted on the server also disappear locally. If the request
  fails because there is no network, the cached data stays on screen and an
  "Offline" indicator is shown. The app also listens for connectivity
  changes: the indicator appears as soon as the connection drops, and the
  list refreshes automatically when it comes back.
- Images are cached by Coil's disk cache, so previously seen images still
  show offline.
- Every visit is first saved in Room as QUEUED (online or offline), then the
  visit-sync WorkManager job is enqueued with a CONNECTED network constraint.
  Offline visits therefore wait until connectivity returns and are then sent
  automatically.

5. ARCHITECTURE USED
--------------------
Repository pattern + single source of truth (Room), MVVM with Compose.

  data/remote   Retrofit API interface, DTOs, ApiClient (key interceptor),
                error-message mapping
  data/local    Room database, entities (landmarks, deleted_landmarks,
                visits), DAOs exposing Flow
  data          LandmarkRepository, VisitRepository
  work          VisitSyncWorker (CoroutineWorker) + WorkScheduler
  location      LocationProvider (FusedLocationProviderClient)
  ui            AppViewModel (shared by the tabs), AppRoot (Scaffold, bottom
                navigation, Snackbar host, error dialog), screens: map,
                landmarks, activity, add
  AppContainer  manual dependency injection

Background job queue (Requirement 10): ONE WorkManager mechanism serves both
needs. VisitSyncWorker
  1. sends every QUEUED visit to visit_landmark and stores the job_id
     (state PENDING),
  2. polls get_job_status for every PENDING visit (several rounds, 2 s apart),
     storing the distance (DONE) or the error (FAILED), then refreshes the
     landmark list because scores change.
If work is still unfinished or the network dropped, it returns retry() and
WorkManager re-runs it with exponential backoff (10 s base). It is enqueued as
unique work ("visit-sync", APPEND_OR_REPLACE) whenever a visit is made and on
app start, and WorkManager persists it across app restarts. Jobs that never
finish are marked failed after 10 attempts so they do not retry forever.

Visit states: QUEUED -> PENDING -> DONE | FAILED.

Libraries: Jetpack Compose (Material 3), Navigation Compose, Lifecycle
ViewModel, Retrofit + Gson, OkHttp, Room (KSP), WorkManager, Play Services
Location, osmdroid, Coil.

6. CHALLENGES FACED
-------------------
- Asynchronous visits: the distance is not in the visit response, so a visit
  had to become a small state machine stored in Room and driven by
  WorkManager instead of a single request/response.
- Combining the offline queue and job polling in one worker that survives
  app restarts and flaky connectivity, without retrying forever.
- Multipart upload: create_landmark reads the image from PHP $_FILES, so the
  request must be multipart/form-data; images also had to be compressed under
  the 2 MB limit. Retrofit's @Multipart/@Part adds a
  "Content-Transfer-Encoding: binary" header to every part, and the server's
  nginx rejects that with an HTML 403 page (looks like a bad key, but isn't).
  Found by comparing the app's request with curl; fixed by building the body
  with OkHttp's MultipartBody.Builder.
- Scores: with my key, scores range from about -2.48 million to 0. A filter
  starting at 0 hid most landmarks and a linear colour scale was dominated by
  outliers, so the minimum-score slider spans the real min..max, colours are
  based on rank (lowest red, highest green), and large scores are shown
  compactly (e.g. -2.48M).
- Keeping the UI correct when server data changes (soft deletes, changing
  scores): handled by replacing the cache on every refresh and null-safe DTOs.
