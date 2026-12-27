import { get, post, remove, reportError } from "./api.js";
import { playPlaylist, playTrack } from "./player.js";

const playlistList = document.querySelector("#playlists-list");
let availableTracks = [];

function showEmptyState(message) {
  const empty = document.createElement("div");
  empty.className = "empty-state";
  const text = document.createElement("p");
  text.textContent = message;
  empty.append(text);
  playlistList.replaceChildren(empty);
}

function makeButton(label, className, action, accessibleName = label) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = className;
  button.textContent = label;
  button.setAttribute("aria-label", accessibleName);
  button.addEventListener("click", () => {
    action().catch(reportError);
  });
  return button;
}

function renderPlaylist(playlist) {
  const card = document.createElement("article");
  card.className = "playlist-card";

  const heading = document.createElement("div");
  heading.className = "playlist-heading";
  const details = document.createElement("div");
  const name = document.createElement("h2");
  name.className = "playlist-name";
  name.textContent = playlist.name;
  const trackCount = document.createElement("p");
  trackCount.className = "playlist-count";
  trackCount.textContent = `${playlist.tracks.length} ${playlist.tracks.length === 1 ? "track" : "tracks"}`;
  details.append(name, trackCount);

  const actions = document.createElement("div");
  actions.className = "playlist-actions";
  actions.append(
    makeButton("Play playlist", "text-button", () => playPlaylist(playlist.id)),
    makeButton("Delete", "text-button danger", async () => {
      await remove(`/api/playlists/${playlist.id}`);
      await loadPlaylists();
    }, `Delete playlist ${playlist.name}`)
  );
  heading.append(details, actions);

  const trackDetails = document.createElement("details");
  trackDetails.className = "playlist-track-details";
  const trackSummary = document.createElement("summary");
  trackSummary.textContent = `Tracks in order (${playlist.tracks.length})`;
  const tracks = document.createElement("ol");
  tracks.className = "playlist-tracks";
  if (playlist.tracks.length === 0) {
    const emptyTrackList = document.createElement("li");
    emptyTrackList.className = "playlist-empty";
    emptyTrackList.textContent = "This playlist has no tracks yet.";
    tracks.append(emptyTrackList);
  }
  playlist.tracks.forEach((track, position) => {
    const item = document.createElement("li");
    item.className = "playlist-track";
    const trackName = document.createElement("span");
    trackName.textContent = `${track.title} — ${track.creator}`;
    const trackActions = document.createElement("div");
    trackActions.className = "playlist-track-actions";
    trackActions.append(
      makeButton("Play", "text-button", () => playTrack(track.id), `Play ${track.title}`),
      makeButton("Remove", "text-button danger", async () => {
        await remove(`/api/playlists/${playlist.id}/tracks/${position}`);
        await loadPlaylists();
      }, `Remove ${track.title} from ${playlist.name}`)
    );
    item.append(trackName, trackActions);
    tracks.append(item);
  });
  trackDetails.append(trackSummary, tracks);

  const addForm = document.createElement("form");
  addForm.className = "add-track-form";
  const field = document.createElement("div");
  field.className = "field";
  const label = document.createElement("label");
  label.textContent = `Add a track to ${playlist.name}`;
  const select = document.createElement("select");
  select.name = "trackId";
  select.setAttribute("aria-label", `Track to add to ${playlist.name}`);
  const placeholder = document.createElement("option");
  placeholder.value = "";
  placeholder.textContent = "Choose a track";
  select.append(placeholder);
  availableTracks.forEach((track) => {
    const option = document.createElement("option");
    option.value = track.id;
    option.textContent = `${track.title} — ${track.creator}`;
    select.append(option);
  });
  label.htmlFor = `playlist-${playlist.id}-track`;
  select.id = label.htmlFor;
  field.append(label, select);
  const addButton = document.createElement("button");
  addButton.className = "button button-dark";
  addButton.type = "submit";
  addButton.textContent = "Add track";
  addForm.append(field, addButton);
  addForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    try {
      await post(`/api/playlists/${playlist.id}/tracks`, {
        trackId: select.value === "" ? null : Number(select.value)
      });
      await loadPlaylists();
    } catch (error) {
      reportError(error);
    }
  });

  card.append(heading, trackDetails, addForm);
  return card;
}

export async function loadPlaylists() {
  const [playlists, tracks] = await Promise.all([
    get("/api/playlists"),
    get("/api/tracks")
  ]);
  availableTracks = tracks;
  if (playlists.length === 0) {
    showEmptyState("Your playlists will show up here once you create one.");
    return;
  }
  playlistList.replaceChildren(...playlists.map(renderPlaylist));
}
