# Setting up Link Fetch

Link Fetch downloads audio through [cobalt](https://github.com/imputnet/cobalt). Its public server does not allow other apps without permission, so use your own server, or one whose owner has said yes.

Only download songs you have the right to use. Sites such as YouTube have their own terms about downloading.

## 1. Run cobalt

You need a computer or cloud server that stays on, with Docker, and an **https** address that points to it.

Make a folder with these two files.

`docker-compose.yml`

```yaml
services:
  cobalt:
    image: ghcr.io/imputnet/cobalt:11
    init: true
    read_only: true
    restart: unless-stopped
    ports:
      - 9000:9000/tcp
    environment:
      API_URL: "https://your-address.example/"
      API_AUTH_REQUIRED: 1
      API_KEY_URL: "file:///keys.json"
    volumes:
      - ./keys.json:/keys.json:ro
```

`keys.json` (make your own key with `uuidgen`, do not copy someone else's)

```json
{ "PUT-YOUR-UUID-HERE": { "name": "me" } }
```

Then run `docker compose up -d`. The full guide is in [cobalt's docs](https://github.com/imputnet/cobalt/blob/main/docs/run-an-instance.md).

## 2. Get a YouTube key (only for searching by name)

In Google Cloud Console, make a project, turn on **YouTube Data API v3** and create an API key. Free use has a daily limit.

## 3. Fill in Syncyy

Settings → Link Fetch: server address, server key and YouTube key. Tap **Save**.

## If a download fails

YouTube often blocks cloud servers. A home computer tends to work better. See cobalt's docs for cookie and token options.
