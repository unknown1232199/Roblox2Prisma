# Backend deployment

## Render (Blueprint)

1. Push this repository to GitHub (the blueprint is `render.yaml`).
2. In Render, choose **New → Blueprint** and connect `unknown1232199/Roblox2Prisma`.
3. Review the service named `roblox2prisma-api` and deploy it.
4. Wait until Render reports the service as Live.
5. Open `https://YOUR-SERVICE.onrender.com/api/health`. It must return JSON with `"status":"ok"`.
6. Copy the service origin, including the trailing slash, for example `https://roblox2prisma-api.onrender.com/`.

## Connect the Android build

In GitHub, open **Settings → Secrets and variables → Actions → Variables → New repository variable**:

- Name: `ROBLOX2PRISMA_API_BASE_URL`
- Value: the public HTTPS origin ending in `/`, e.g. `https://YOUR-SERVICE.onrender.com/`

This is a public endpoint, so it belongs in a repository **Variable**, not a Secret. Do not put API credentials or private keys in this value.

Push any Android workflow-triggering change or run the **Android APK** workflow manually. The build passes the variable to Gradle as `ROBLOX2PRISMA_API_BASE_URL`. Install the newly built APK and test a Roblox username lookup.

## Local container test

```bash
docker build -t roblox2prisma-api .
docker run --rm -p 8000:8000 roblox2prisma-api
curl http://localhost:8000/api/health
```

## Operational notes

- The API currently proxies public Roblox user and avatar metadata endpoints; it does not yet download avatar geometry or convert/export models.
- The free Render instance may sleep when idle and the first request can be delayed while it wakes.
- No user data database or persistent disk is required for the current API.
- The service is public. Add rate limiting and abuse controls before exposing expensive conversion endpoints.
- Keep the Android app's URL on HTTPS. Do not use a localhost URL in a release APK.
