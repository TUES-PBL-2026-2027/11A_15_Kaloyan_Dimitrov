import { get, post } from "./api.js";
import { loadPlaylists } from "./playlists.js";
import { playTrack } from "./player.js";

const trackList = document.querySelector("#library-list");
const count = document.querySelector("#library-count");
const searchForm = document.querySelector("#search-form");
const searchInput = document.querySelector("#track-search");
const navigationButtons = document.querySelectorAll("[data-view]");
const panels = document.querySelectorAll(".view-panel");
const signedInUsername = document.querySelector("#signed-in-username");
const logoutButton = document.querySelector("#logout-button");

async function initializeAuth() {
  try {
    const user = await get("/api/auth/me");
    signedInUsername.textContent = user.username;
  } catch {
    return;
  }
}

logoutButton.addEventListener("click", async () => {
  try {
    await post("/api/auth/logout");
  } catch {
    return;
  }
  window.location.assign("/login.html");
});

function formatDuration(seconds) {
  const minutes = Math.floor(seconds / 60);
  const remainingSeconds = seconds % 60;
  return `${minutes}:${String(remainingSeconds).padStart(2, "0")}`;
}

function showEmptyState(container, message) {
  const empty = document.createElement("div");
  empty.className = "empty-state";
  const text = document.createElement("p");
  text.textContent = message;
  empty.append(text);
  container.replaceChildren(empty);
}

export function renderTracks(container, tracks, { history = false } = {}) {
  if (tracks.length === 0) {
    showEmptyState(container, history ? "No listening history yet." : "No tracks found.");
    return;
  }

  const rows = tracks.map((track, index) => {
    const row = document.createElement("article");
    row.className = "track-row";

    const number = document.createElement("span");
    number.className = "track-number";
    number.textContent = String(index + 1).padStart(2, "0");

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
      meta.textContent = `${track.type} · ${formatDuration(track.durationSeconds)}`;
    }

    const action = document.createElement("button");
    action.className = "text-button";
    action.type = "button";
    action.textContent = "Play";
    action.setAttribute("aria-label", `Play ${track.title}`);
    action.addEventListener("click", () => {
      playTrack(track.id).catch(() => {});
    });

    row.append(number, details, meta, action);
    return row;
  });
  container.replaceChildren(...rows);
}

export async function loadLibrary(search = "") {
  const query = search.trim();
  const path = query
    ? `/api/tracks?search=${encodeURIComponent(query)}`
    : "/api/tracks";
  const tracks = await get(path);
  count.textContent = `${tracks.length} ${tracks.length === 1 ? "track" : "tracks"}`;
  renderTracks(trackList, tracks);
  return tracks;
}

export function showMessageState(container, message) {
  showEmptyState(container, message);
}

searchForm.addEventListener("submit", (event) => {
  event.preventDefault();
  loadLibrary(searchInput.value).catch(() => {});
});

navigationButtons.forEach((button) => {
  button.addEventListener("click", () => {
    const activeView = button.dataset.view;
    navigationButtons.forEach((item) => {
      const active = item === button;
      item.classList.toggle("is-active", active);
      if (active) {
        item.setAttribute("aria-current", "page");
      } else {
        item.removeAttribute("aria-current");
      }
    });
    panels.forEach((panel) => {
      panel.hidden = panel.id !== `${activeView}-view`;
    });

    if (activeView === "library") {
      loadLibrary(searchInput.value).catch(() => {});
    } else if (activeView === "playlists") {
      loadPlaylists().catch(() => {});
    } else {
      import("./history.js")
        .then(({ loadHistory }) => loadHistory())
        .catch(() => {});
    }
  });
});

document.querySelector("#create-playlist-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const nameInput = form.elements.name;
  try {
    await post("/api/playlists", { name: nameInput.value.trim() });
    form.reset();
    await loadPlaylists();
  } catch {}
});

initializeAuth().then(() => {
  loadLibrary().catch(() => {});
  loadPlaylists().catch(() => {});
  import("./history.js")
    .then(({ loadHistory }) => loadHistory())
    .catch(() => {});
});
