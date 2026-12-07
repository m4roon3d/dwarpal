# Dwarpal friends' list server

A tiny Cloudflare Worker that holds the spam numbers you and your friends report from Dwarpal.
A number goes on everyone's list once `MIN_REPORTS` different phones (default 2, in `wrangler.toml`) have reported it.
Only numbers and categories are stored, plus a random per-phone id so each phone counts once.

## One-time setup

1. Create a free Cloudflare account. Open **Workers & Pages** once so your `*.workers.dev` subdomain gets created.
2. Create an API token: **My Profile → API Tokens → Create Token → "Edit Cloudflare Workers" template**.
3. Copy your **Account ID** (Workers & Pages overview, right side).
4. Add three repository secrets:

   ```
   gh secret set CLOUDFLARE_API_TOKEN -R m4roon3d/dwarpal
   gh secret set CLOUDFLARE_ACCOUNT_ID -R m4roon3d/dwarpal
   gh secret set GROUP_KEY -R m4roon3d/dwarpal
   ```

   `GROUP_KEY` is the password your friends type into Dwarpal. Share it privately.
5. Run **Actions → Deploy friends' list server → Run workflow**.
   The server URL is `https://dwarpal-friends.<your-subdomain>.workers.dev`.

## In Dwarpal

Settings → Advanced → Online lookups → Report API → New → **Friends' list**, then enter the URL and group key.
That adds reporting, an instant lookup for incoming calls, and a nightly download of the shared list.

## Endpoints

All need the header `X-Group-Key`.

| | |
|---|---|
| `POST /report` | `{"number":"919876543210","category":"spam"}` (+ `X-Device` header); category `valid` withdraws your report |
| `GET /check?number=…` | `{"reports":2,"spam":true,"category":"fraud"}` |
| `GET /list.csv` | `pattern` column, one number per line |
| `GET /stats` | totals |
