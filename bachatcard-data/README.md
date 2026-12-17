# bachatcard-data

Zero-cost, sharded static JSON CDN for **BachatCard** across 20 countries (Tier 1–3).

## Setup Checklist
1. Push this `bachatcard-data/` folder as its own public GitHub repository.
2. Add repository secrets for the scout failover pool: `GEMINI_API_KEY_1`, `GEMINI_API_KEY_2`, `GEMINI_API_KEY_3`.
3. Enable GitHub Pages (or attach Cloudflare Pages pointing to `/data`).
4. Update `BACHATCARD_CDN_BASE_URL` in the Android app's `.env` / `BuildConfig` to point to your published `/data` URL.
5. Subscribe to your `ntfy_topic` from `config/agents.json` in the ntfy app for 3-line run alerts.
