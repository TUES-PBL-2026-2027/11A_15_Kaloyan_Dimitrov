# Manual test checklist

## Preparation

- Start PostgreSQL and the application as described in the project README. The bundled original synthetic WAV preview clips are available by default; no demo profile is required for audio.
- To use real audio files instead, set `MEDIA_DIR` to a directory containing files at the relative paths in `sample-tracks.csv`.
- Open `http://localhost:8080/` in one browser tab. Keep the same tab for playback and history checks.

## 1. Account sign-up and login

- [ ] Open `http://localhost:8080/register.html`.
  - **Expected:** The create-account form appears with username and password fields.
- [ ] Enter a valid username and a password with at least 8 characters, then submit.
  - **Expected:** The account is created, the browser logs in automatically, and the home page shows the signed-in username in the header.
- [ ] Log out using the header button.
  - **Expected:** The browser opens the login page and the signed-in username is no longer shown.
- [ ] Enter the registered username with a wrong password, then submit.
  - **Expected:** The generic `Invalid username or password` message appears and the browser stays on the login page.
- [ ] Enter the correct password, then submit.
  - **Expected:** The browser returns to the home page and the header shows the username.

## 2. Library and search

- [ ] Open the Library view.
  - **Expected:** Tracks appear with title, creator, duration in `minutes:seconds`, and a Play button.
- [ ] Search for a distinctive part of a track title, then search for a creator.
  - **Expected:** Each search calls `/api/tracks?search=...` and shows the matching tracks returned by the server.
- [ ] Clear the search and submit again.
  - **Expected:** The complete library appears.
- [ ] Press Play on a track.
  - **Expected:** The player bar shows the track returned by the player endpoint and starts its audio.

## 3. Playlists

- [ ] Create a playlist named `Manual test mix`.
  - **Expected:** The new playlist appears with zero tracks.
- [ ] Expand **Tracks in order**, add two different tracks from the library, then expand the list.
  - **Expected:** Both tracks appear in the order they were added.
- [ ] Press **Play playlist**.
  - **Expected:** Playback starts with the first track in the playlist.
- [ ] Remove the first track.
  - **Expected:** The remaining track is shown in its original relative order.
- [ ] Delete the playlist.
  - **Expected:** It disappears from the list.

## 4. Playback with all three orders

Create a playlist with at least two tracks and start it before testing each order.

- [ ] Turn off both **Shuffle** and **Repeat**, then use Next and Previous and let the last track finish.
  - **Expected:** Next and Previous follow playlist order. At the end, playback stops instead of restarting.
- [ ] Choose **Shuffle**, then use Next several times.
  - **Expected:** Tracks advance in the shuffled order chosen by the server.
- [ ] Choose **Repeat**, then let the final track finish.
  - **Expected:** Playback continues and wraps to the first track.
- [ ] Pause, resume, and seek using the player controls.
  - **Expected:** Play/Pause reflects the audio state, and seeking changes the current position.
- [ ] Toggle the Shuffle and Repeat icons, then select the active icon again.
  - **Expected:** The choice is sent to `PUT /api/player/order`; the active icon reflects the server response, and selecting it again returns to sequential order.
- [ ] Hover over the volume icon or select it using a keyboard or touch, then adjust the slider.
  - **Expected:** The slider appears, changes the audio volume, and remains usable without a mouse. Reloading the page resets the volume.

## 5. History

- [ ] Start several tracks, then open History.
  - **Expected:** Each play appears with the track title, creator, and play time; newest entries appear first.
- [ ] Compare an entry's time with the same instant in the browser's local time zone.
  - **Expected:** The displayed time is localized to the user's browser time zone.

## 6. Input checks

- [ ] Create a playlist with only spaces in its name.
  - **Expected:** The server's `Playlist name must not be blank` message appears in the dismissible message bar.
- [ ] Try to create a playlist using a name that already exists.
  - **Expected:** The server's duplicate-name message appears; no second playlist is created.
- [ ] Add a track to a playlist, then try to add the same track again.
  - **Expected:** The `This track is already in the playlist` message appears, and the playlist still contains one copy.
- [ ] In an empty playlist, press **Play playlist**.
  - **Expected:** The server's `The playlist has no tracks` message appears.
- [ ] Submit the add-track form without choosing a track.
  - **Expected:** The server's `Track id must be provided` message appears.
- [ ] To exercise an unknown track ID, open a playlist with its add-track form visible, then run this in the browser console:

  ```javascript
  const form = document.querySelector(".add-track-form");
  const select = form.querySelector("select");
  select.add(new Option("Missing test track", "999999"));
  select.value = "999999";
  form.requestSubmit();
  ```

  - **Expected:** The server's `Track with id 999999 was not found` message appears in the message bar.

## 7. Two-user isolation

- [ ] Sign out, create User A, then create a playlist and play at least one track.
  - **Expected:** User A's playlist appears in Playlists and A's play appears in History.
- [ ] Sign out, create User B, then open Playlists and History.
  - **Expected:** User B cannot see User A's playlist or history entries; each view contains only User B's data.
- [ ] In another tab, keep User A signed in and try to open or change User B's playlist ID.
  - **Expected:** The request returns 404 rather than 403, and neither user can read, change, or delete another user's playlist.
