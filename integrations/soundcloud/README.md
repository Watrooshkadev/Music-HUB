# SoundCloud for Music HUB

This optional integration uses the official API. It does not depend on Echo.
Check [SoundCloud terms](https://developers.soundcloud.com/docs/api/terms-of-use)
and obtain the permissions needed for a multi-service player before enabling it.
A track license alone does not grant platform approval.

1. Register an OAuth app with https://soundcloud.com/you/apps and set the exact
   callback URL to https://your-host.example/callback.
2. On the server only, set SC_CLIENT_ID, SC_CLIENT_SECRET and SC_REDIRECT_URI
   through the hosting provider's secret manager. Run Node.js 22+ with
   `node integrations/soundcloud/server.mjs`. The process binds 127.0.0.1:8787
   by default. Override PORT if needed.
3. Reverse proxy the dedicated HTTPS origin to that listener. Disable caching,
   request URL and authorization logging. Rate-limit login and pairing. Use a
   single instance because session state is in memory.
4. In your local ~/.gradle/gradle.properties add
   `soundcloudOrigin=https://your-host.example` (no path). Rebuild the app.
   Never add the client secret to Gradle, Android resources or source control.
5. Open SoundCloud in settings, authorize in the browser and paste the one-time
   code within two minutes. Test an upload with a full HLS stream and verify
   seeking, background playback and automatic advance on a device.

Sessions expire with the access token or on process restart. Signing out clears
the app session. Revoke account access separately in SoundCloud. The server
checks up to ten pages of 100 items per tab. Uploads and likes marked
no-rights-reserved are supported. Only playable tracks with full HLS can play.
No offline downloads. No playlist import or automatic token renewal yet.

Run `node integrations/soundcloud/test.mjs` for the local mock API test.
