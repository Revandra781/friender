# Friender

Friender helps students at Malaysian universities make friends. Only verified student emails can sign up, profiles show no faces, and locations are rounded to about 500 m. Track 2: Campus Life & Student Services.

- **Backend:** Java (JDK 17 or newer, no libraries). All rules, data and file I/O are here: `backend/`.
- **Frontend:** Next.js + React (`src/`). It only displays data and calls the Java backend.

## Run it

You need a JDK (17+) and Node.js (20+). Use two terminals.

1. Start the Java backend:
   ```
   cd backend
   javac -d out -sourcepath src src/friender/Main.java
   java -cp out friender.Main
   ```
   It loads every file in `backend/data/`, listens on http://localhost:8080/api/, and then shows the text menu (see below) in the same terminal. Keep this terminal open while you use the web app.
2. Start the frontend:
   ```
   npm install
   npm run dev
   ```
   Open http://localhost:3000.

Sign in as `demo@siswa.um.edu.my` with code `246810`. This demo account is a moderator, so it can also open `/admin`. Any other student email on a listed domain (for example `you@siswa.um.edu.my`) creates a new ordinary student. The code is always `246810`, and the backend console prints it as well.

### AI key setup (for the evaluator)

The AI features read the key from `backend/config.txt`. That file is listed in `.gitignore`, so the real key never goes into the source code or the GitHub repository.

1. Copy `backend/config.example.txt` to `backend/config.txt`.
2. Replace `paste-your-key-here` with your Anthropic API key, so the line reads `ANTHROPIC_API_KEY=sk-ant-...`.
3. Optional: to use another server that speaks the Anthropic Messages API, add `ANTHROPIC_BASE_URL=...` and `ANTHROPIC_MODEL=...` (examples are in `config.example.txt`).
4. Restart the backend. The first lines it prints say whether a key was found, and which model and server it will use.

Without a key or without internet, the program keeps working: `AIHelper` throws `AIServiceException`, the caller catches it, and the user sees a clear message plus simple built-in suggestions.

### Open in NetBeans (or another IDE)

1. File > New Project > Java with Ant > Java Project with Existing Sources.
2. Set the project folder to `backend`, and add `backend/src` as the source package folder.
3. Project Properties > Run: main class `friender.Main`, working directory `backend` (so `data/`, `config.txt` and `reports/` are found).
4. Run. The text menu appears in the Output window. `friender.SelfTest` can be run the same way.

Tests: `npm test` compiles the backend and runs `friender.SelfTest` on a copy of the data, so the real files stay unchanged.

## Text menu (Scanner)

`friender.console.ConsoleMenu` reads input with `Scanner` and shares the same data as the web app, so a change in one shows up in the other.

- **Main menu:** sign in with a student email and code, ask for a university to be added, list universities, quit.
- **Student menu:** view your profile card, discover students (distance 1-5 km or unlimited, optional AI ranking), connect or pass, open a match to chat, get AI openers, agree to swap photos, report or block, change privacy settings. A new student creates a profile first.
- **Moderator menu** (the demo account): review open reports (mark reviewed, suspend or ban), change account status, approve or reject university requests, add an email domain, save the moderation report to a file, and use the student menu.

Wrong input (letters instead of a number, a number out of range, a too-short nickname) prints a message and asks again.

## How the frontend talks to the backend

Every screen calls `POST /api/<action>` with a JSON body (`src/lib/store/java.ts`). `next.config.ts` forwards `/api/*` to the Java server, so the browser sees one site. The session is an HttpOnly cookie set by Java. `backend/src/friender/api/ApiServer.java` reads the request, calls `FrienderService`, and sends JSON back. Errors come back as `{"error": "<code>"}` with the HTTP status of the custom exception that was thrown.

## Backend layout

| Package | What is in it |
|---|---|
| `friender.model` | `Account` (abstract), `Student` extends `Account`, `Moderator` extends `Student`. Also the records: `University`, `Interest`, `Swipe`, `Match`, `Message`, `Block`, `Report`, `Consent`, `UniRequest`, `Session`, `Photo`, `Card`. Each record has `toLine()` and `fromLine()` for its text file. |
| `friender.data` | `Database` holds every record in a plain array with its own counter (no Java Collections). `FileStore` reads and writes the `.txt` files. `ArrayUtil` grows and shrinks arrays. `Text` escapes `|`, `;` and newlines. |
| `friender.service` | `FrienderService` holds the business rules for every feature. `Rules` covers visibility, distance and discover order. `MessageRule` (abstract) has the subclasses `EmptyRule`, `HarassmentRule` and `ContactInfoRule`, which `ChatFilter` runs in order. `AIHelper` is the only class that talks to the AI service. `AiService` builds the prompts and reads the replies. |
| `friender.exception` | `FrienderException` (abstract) and its subclasses: `InvalidInputException`, `InvalidEmailException`, `InvalidCodeException`, `NotSignedInException`, `NotAllowedException`, `NotVisibleException`, `NotFoundException`, `RateLimitException`, `MessageRejectedException`, `AIServiceException`. `DataFileException` marks a damaged line in a data file. |
| `friender.api` | `ApiServer` (built-in `com.sun.net.httpserver`), `Views` (model to JSON), and a small JSON reader and writer. |
| `friender.console` | `ConsoleMenu`, the Scanner text menu for students and moderators. |

## Data files (`backend/data/`)

Fields are separated by `|` and list items by `;`. Every change is saved straight away. The backend writes a temp file first and then swaps it in, so a crash cannot leave half a file behind. A damaged line is skipped and reported at startup.

| File | Line format |
|---|---|
| `accounts.txt` | `STUDENT or MODERATOR|id|email|createdAt|status|idVerified|reverifyDue|hasProfile|uniId|nickname|faculty|year|lookingFor;...|prompt|interests;...|palette|unlimitedRange|ownUniOnly|allowPhotoReveal|hideFaculty|lat|lng` |
| `universities.txt` | `id|name|shortName|state|city|lat|lng|domain;...` |
| `interests.txt` | `id|English label|Malay label` |
| `swipes.txt` | `from|to|connect or pass|time` |
| `matches.txt` | `id|studentA|studentB|createdAt` |
| `messages.txt` | `id|matchId|sender|createdAt|body` |
| `blocks.txt` | `from|to` |
| `reports.txt` | `id|reporter|reported|reason|createdAt|status|details` |
| `consents.txt` | `matchId|userId` (photo swap agreed) |
| `requests.txt` | `id|uniName|domain|createdAt|status` |
| `sessions.txt` | `token|accountId|createdAt` |
| `photos.txt` | `userId|data:image/jpeg;base64,...` |
| `ai_log.txt` | `time|reply`, one line per AI reply shown to a user. Newlines inside the reply are written as `
`. Appended, never rewritten. |

Generated reports go to `backend/reports/friender_report_<date>_<time>.txt`. Save one from the moderator text menu or the "Save report to file" button on `/admin`. A report lists account totals by status, students per university, a table of reports by reason and status, the number of matches and the waiting university requests.

## Business rules

- Sign-up needs an exact student email domain. Staff domains are refused. A code allows 5 wrong tries and lasts 10 minutes. Students re-verify once a year.
- Discover shows only verified, active students with a profile who are not blocked in either direction. Students who chose "own uni only" are hidden from other universities. With the distance slider, the limit is 5 km. Students further away appear only when both sides turned on Unlimited range. You can also search by one interest and one "looking for" (web and text menu). Order: most shared interests first, then your own state (with Unlimited range on), then the nearest.
- Locations are snapped to a ~500 m grid before they are stored. Other students only ever see a rounded distance.
- Rate limits: in an account's first 7 days, 30 connects a day and 8 messages a minute. After that, 100 connects and 20 messages. Moderators always get the higher limits.
- Chat filter: abuse is blocked in English and Malay. Links and phone numbers are blocked until you have sent 5 messages in that chat.
- Photos are shown only after both students in a match agree, and only if each allows photo reveal.
- Reporting also blocks the person. Reports from 3 different people within 30 days suspend the account until a moderator reviews it.
- Deleting an account removes its swipes, matches, messages, consents, blocks, sessions and photo. Reports are kept for the safety history.

## AI feature

Every AI request goes through `AIHelper.ask(String prompt)`. It opens a `java.net.HttpURLConnection` to the Anthropic Messages API (`claude-opus-5-5`), builds the JSON body by joining strings, and reads the reply text with `indexOf` and `substring`. No JSON library is used. Each reply that is shown to a user is appended to `backend/data/ai_log.txt`.

When there is no key, the key is rejected, the service is busy or the internet is down, `ask` throws `AIServiceException` with a plain message. `ApiServer` and `ConsoleMenu` catch it, show that message, and fall back: chat gets three built-in openers, Discover keeps its normal order.

`AiService` sends only public card fields: the prompt, interests and "looking for". Emails, locations, messages and real names are never sent.

- **Chat openers** (`ai/icebreakers`): three opening lines based on the other student's card. Only available inside your own match.
- **Friend ranking** (`ai/rank`): scores the Discover queue from 0 to 100 and gives a one-line reason. The backend drops any id you are not allowed to see, both before and after the model call.

## Shortcuts in this demo build

- No email is sent: the code is fixed (`FrienderService.DEMO_CODE`).
- The ID check passes at once (`startIdVerification`).
- The map uses OpenStreetMap's public tiles, which are only allowed for light use.
- The AI routes have no per-user limit yet.
