# 🐾 PawsPin

PawsPin is a community map for stray cats and dogs. Anyone can report an animal
that needs help, a feeding spot, or a pet that is up for adoption. Rescuers,
feeders and adopters then see the reports on a shared map.

Group project for ICT602 Mobile Technology, UiTM Kelantan Branch, Machang Campus.

## Screenshots

| Map | Category filter | Report form | About |
|---|---|---|---|
| ![Map](docs/screenshots/map.png) | ![Filter](docs/screenshots/filter.png) | ![Report form](docs/screenshots/form.png) | ![About](docs/screenshots/about.png) |

**Web dashboard**

![Dashboard](docs/screenshots/dashboard.png)

## Features

**Android app**
- Google Map with the user's current location
- Markers downloaded from our own server, with one colour per category
- Info window with category, description, reporter name and date
- Category filter, refresh button, and an error message with Retry
- Report form with automatic GPS location and device information
- Input validation, and a success or failure message after submitting
- About page with the team, copyright and project link

**Web server**
- JSON API to read and add reports
- Dashboard listing username, date and time, device and user-agent, GPS,
  category and description
- Summary cards, category filter and search

## Report categories

| Category | Colour | Meaning |
|---|---|---|
| Needs Help | Red | An injured, sick or trapped animal |
| Feeding Spot | Orange | A place where strays are fed regularly |
| Up for Adoption | Green | A friendly animal looking for a home |

## How it works

```
Android app  --POST report-->  PHP API  -->  MySQL database
Android app  <--JSON list----  PHP API  <--  MySQL database
                                                  |
                                     Web dashboard (index.php)
```

| Part | Technology |
|---|---|
| App | Java, Android 7.0 (API 24) or later, Google Maps SDK |
| Server | PHP and MySQL (MariaDB) on XAMPP |

## Project structure

```
pawspin/
├── android/              Android Studio project
├── server/
│   ├── api/
│   │   ├── get_reports.php
│   │   └── add_report.php
│   ├── index.php             Web dashboard
│   ├── config.example.php    Copy this to config.php
│   └── schema.sql            Database table and sample data
└── docs/screenshots/
```

## Setup

You need XAMPP, Android Studio and a Google Maps API key
(Maps SDK for Android).

### 1. Get the code

Clone the repository into the XAMPP web folder, so that the path is
`C:\xampp\htdocs\pawspin`.

### 2. Server

1. Start **Apache** and **MySQL** in the XAMPP Control Panel.
2. Open `http://localhost/phpmyadmin`, choose **Import**, and import
   `server/schema.sql`.
3. Copy `server/config.example.php` to `server/config.php`. Enter your own
   database password. The XAMPP default is an empty password.
4. Open `http://localhost/pawspin/server/`. The dashboard should list the
   sample reports.

### 3. Android app

1. Open the `android` folder in Android Studio.
2. Add your key to `android/local.properties`:

   ```
   MAPS_API_KEY=your_key_here
   ```

   If the key is restricted, allow the package `com.edu.uitm.pawspin` with the
   SHA-1 of your computer.
3. Run the app on an emulator. It reaches the server at `10.0.2.2`.
4. In the emulator, open **⋮ > Location** and set `5.7569967, 102.2734983` to
   see the sample markers near the campus.

**Using a real phone:** connect it by USB, then run this command each time you
reconnect the cable:

```
adb reverse tcp:8080 tcp:80
```

> The server runs on the group's own laptop during the demonstration. The app
> shows markers only when it can reach that server.

## API

### `GET /server/api/get_reports.php`

Returns all reports, newest first.

```json
[
  {
    "id": 1,
    "username": "Aina",
    "category": "Needs Help",
    "description": "Orange kitten stuck in a drain",
    "latitude": 5.7582,
    "longitude": 102.2722,
    "created_at": "2026-12-24 09:15:00"
  }
]
```

### `POST /server/api/add_report.php`

| Field | Required | Rule |
|---|---|---|
| `username` | Yes | Up to 100 characters |
| `category` | Yes | `Needs Help`, `Feeding Spot` or `Up for Adoption` |
| `description` | Yes | Not empty |
| `latitude` | Yes | -90 to 90 |
| `longitude` | Yes | -180 to 180 |
| `device_info` | No | Up to 255 characters are stored |

The server adds the date and the user-agent itself.

| Status | Meaning |
|---|---|
| 201 | Report saved |
| 400 | A field is missing or invalid |
| 405 | The request is not POST |
| 500 | Database error |

## Security

- Prepared statements protect the database from SQL injection.
- The dashboard escapes user text with `htmlspecialchars()` to prevent XSS.
- The server validates every report, even though the app checks it first.
- `server/config.php` and `android/local.properties` are ignored by Git, so
  passwords and API keys are not in this repository.

## Team

| Name | Student No. | Role |
|---|---|---|
| Muhamad Afiq Danial bin Abdul Waliyy | 2024776123 | Web server, API, dashboard, GitHub lead |
| Wardina Safiah binti Faizal | 2024764917 | Map, markers, filter, refresh, APK release |
| Batrishya binti Mudzaudin | 2024202604 | App theme, report form, About page, report lead |

Each task was built in its own branch and merged through a pull request.

## Credits

- Maps by Google Maps Platform
- Title font: [Fredoka](https://fonts.google.com/specimen/Fredoka), SIL Open Font License

© 2026 PawsPin Team
