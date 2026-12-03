# Vitalio staging load test

The collection holds every Vitalio backend call the patient app makes, in the order a patient meets them: login, home, then each feature (62 requests in 16 folders).

- Collection: `vitalio-staging.postman_collection.json`
- Environment: `vitalio-staging.postman_environment.json`

Import both into Postman, or run them with the Postman CLI as shown below.

## What runs by default

The default is read-only and needs no login. The environment already holds the staging patient (UHID2628500001, pid 1121, client 1285).

| Request names / folder | Runs when | Why it is off by default |
|---|---|---|
| `01 · Login` | `doLogin=true` | Sends a real SMS. `ifLoggedOutFromAllDevices=true` signs the patient out of every phone. |
| `[W] …` | `includeWrites=true` | Adds vitals, intake, output, symptoms and allergies to the staging patient on every iteration. Activity, emergency contact and family history entries are removed again in the same run. |
| `[B] …` | `includeBooking=true` | Books a real token with the doctor. |
| `[E] …` | `shareEmail` is set | Emails a share link (the link is revoked again). |
| `[C] …` | `roomName` is set | Needs a live video room that a doctor started. |

## Not in the collection

- **File uploads and the profile update:** report upload, profile photo and `UpdatePatientProfile` are multipart calls that need real files or would overwrite the profile.
- **External APIs:** Digi Doctor, the AI report reader, NutriAnalyser, Echo AI and Ultrahuman. These belong to other companies, so they are not ours to load test.

## Run it

Functional check, one pass:

```sh
postman collection run vitalio-staging.postman_collection.json -e vitalio-staging.postman_environment.json
```

Load test. Start small, then raise the load:

```sh
# 5 users for 2 minutes
postman performance run vitalio-staging.postman_collection.json -e vitalio-staging.postman_environment.json \
  --load-profile fixed --peak-vu 5 --duration 2 --pass-if "less_than(p95, 3000)" --pass-if "less_than(error_rate, 1)"

# Ramp up to 25 users over 5 minutes
postman performance run vitalio-staging.postman_collection.json -e vitalio-staging.postman_environment.json \
  --load-profile ramp-up --base-vu 1 --peak-vu 25 --duration 5
```

- Every iteration logs in as the same patient. For a test with many patients, pass a CSV with `--data-file`, with the columns `uhid,pid,clientId,mobileNo`.
- On the local runner, this machine's CPU and network can become the bottleneck before the server does.
- `maxMs` in the environment sets the per-request time limit (3000 ms by default).

## What the first staging pass found (2026-12-03)

| API | Finding |
|---|---|
| `GetManualFoodAssignList` (4096) | 15–22 s |
| `FetchIntake` (4096) | 13–19 s, then 500 "Record not found" |
| `GetPatientDashboardData` | 8 s on one run; under 1.5 s on the others |
| `GetAllDepartmentMaster` | The app calls it on 4082, where staging answers 404. It works on 4119. |
| `FetchConcent` | The app calls it on 4082 without `userId` and gets 404. It works on 4119 with `userId`. |
| `FetchShiftTypeSetting`, `FetchSchedule` | The app's parameters get 400 "userId / doctorId required". The collection adds them. |

The backend answers "no data" as 400/404/500 with `{status:0, responseValue:"No record found"}`. The collection's check counts that as handled. Any other 4xx/5xx fails the check.
