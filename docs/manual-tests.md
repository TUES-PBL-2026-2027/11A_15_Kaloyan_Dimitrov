# Manual test checklist

## Preparation

- Start PostgreSQL and the application as described in the project README. The bundled original synthetic WAV preview clips are available by default; no demo profile is required for audio.
- To use real audio files instead, set `MEDIA_DIR` to a directory containing files at the relative paths in `sample-tracks.csv`.
- Open `http://localhost:8080/` in one browser tab. Keep the same tab for playback and history checks.

## 1. Library and search

- [ ] Open the Library view.
  - **Expected:** Tracks appear with title, creator, duration in `minutes:seconds`, and a Play button.
- [ ] Search for a distinctive part of a track title, then search for a creator.
  - **Expected:** Each search calls `/api/tracks?search=...` and shows the matching tracks returned by the server.
- [ ] Clear the search and submit again.
  - **Expected:** The complete library appears.
- [ ] Press Play on a track.
  - **Expected:** The player bar shows the track returned by the player endpoint and starts its audio.

## 2. Playlists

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

## 3. Playback with all three orders

Create a playlist with at least two tracks and start it before testing each order.

- [ ] Choose **Sequential**, then use Next and Previous and let the last track finish.
  - **Expected:** Next and Previous follow playlist order. At the end, playback stops instead of restarting.
- [ ] Choose **Shuffle**, then use Next several times.
  - **Expected:** Tracks advance in the shuffled order chosen by the server.
- [ ] Choose **Repeat**, then let the final track finish.
  - **Expected:** Playback continues and wraps to the first track.
- [ ] Pause, resume, and seek using the player controls.
  - **Expected:** Play/Pause reflects the audio state, and seeking changes the current position.
- [ ] Change the order selector.
  - **Expected:** The selection is sent to `PUT /api/player/order` and reflects the server response.

## 4. History

- [ ] Start several tracks, then open History.
  - **Expected:** Each play appears with the track title, creator, and play time; newest entries appear first.
- [ ] Compare an entry's time with the same instant in the browser's local time zone.
  - **Expected:** The displayed time is localized to the user's browser time zone.

## 5. Input checks

- [ ] Create a playlist with only spaces in its name.
  - **Expected:** The server's `Playlist name must not be blank` message appears in the dismissible message bar.
- [ ] Try to create a playlist using a name that already exists.
  - **Expected:** The server's duplicate-name message appears; no second playlist is created.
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
