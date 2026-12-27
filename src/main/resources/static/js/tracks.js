import { formatTime } from "./format.js";
import { reportError } from "./api.js";
import { playTrack } from "./player.js";

const TRACK_NUMBER_DIGITS = 2;

export function showMessageState(container, message) {
  const empty = document.createElement("div");
  empty.className = "empty-state";
  const text = document.createElement("p");
  text.textContent = message;
  empty.append(text);
  container.replaceChildren(empty);
}

export function renderTracks(container, tracks, { history = false } = {}) {
  if (tracks.length === 0) {
    showMessageState(container, history ? "No listening history yet." : "No tracks found.");
    return;
  }

  const rows = tracks.map((track, index) => {
    const row = document.createElement("article");
    row.className = "track-row";

    const number = document.createElement("span");
    number.className = "track-number";
    number.textContent = String(index + 1).padStart(TRACK_NUMBER_DIGITS, "0");

    const details = document.createElement("div");
    const trackTitle = document.createElement("p");
    trackTitle.className = "track-title";
    trackTitle.textContent = track.title;
    const trackCreator = document.createElement("p");
    trackCreator.className = "track-creator";
    trackCreator.textContent = track.creator;
    details.append(trackTitle, trackCreator);

    const meta = document.createElement(history ? "time" : "span");
    meta.className = "track-meta";
    if (history) {
      meta.dateTime = track.playedAt;
      meta.textContent = new Date(track.playedAt).toLocaleString();
    } else {
      meta.textContent = `${track.type} · ${formatTime(track.durationSeconds)}`;
    }

    const action = document.createElement("button");
    action.className = "text-button";
    action.type = "button";
    action.textContent = "Play";
    action.setAttribute("aria-label", `Play ${track.title}`);
    action.addEventListener("click", () => {
      playTrack(track.id).catch(reportError);
    });

    row.append(number, details, meta, action);
    return row;
  });
  container.replaceChildren(...rows);
}
