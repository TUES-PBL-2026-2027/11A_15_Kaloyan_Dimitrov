import { get, post, reportError } from "./api.js";
import { loadPlaylists } from "./playlists.js";
import { renderTracks } from "./tracks.js";

const trackList = document.querySelector("#library-list");
const count = document.querySelector("#library-count");
const searchForm = document.querySelector("#search-form");
const searchInput = document.querySelector("#track-search");
const navigationButtons = document.querySelectorAll("[data-view]");
const panels = document.querySelectorAll(".view-panel");
const signedInUsername = document.querySelector("#signed-in-username");
const logoutButton = document.querySelector("#logout-button");

async function initializeAuth() {
  const user = await get("/api/auth/me");
  signedInUsername.textContent = user.username;
}

logoutButton.addEventListener("click", async () => {
  try {
    await post("/api/auth/logout");
  } catch (error) {
    reportError(error);
    return;
  }
  window.location.assign("/login.html");
});

async function loadLibrary(search = "") {
  const query = search.trim();
  const path = query
    ? `/api/tracks?search=${encodeURIComponent(query)}`
    : "/api/tracks";
  const tracks = await get(path);
  count.textContent = `${tracks.length} ${tracks.length === 1 ? "track" : "tracks"}`;
  renderTracks(trackList, tracks);
  return tracks;
}

searchForm.addEventListener("submit", (event) => {
  event.preventDefault();
  loadLibrary(searchInput.value).catch(reportError);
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
      loadLibrary(searchInput.value).catch(reportError);
    } else if (activeView === "playlists") {
      loadPlaylists().catch(reportError);
    } else {
      import("./history.js")
        .then(({ loadHistory }) => loadHistory())
        .catch(reportError);
    }
  });
});

document.querySelector("#create-playlist-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const nameInput = form.elements.name;
  try {
    await post("/api/playlists", { name: nameInput.value });
    form.reset();
    await loadPlaylists();
  } catch (error) {
    reportError(error);
  }
});

initializeAuth().then(() => {
  loadLibrary().catch(reportError);
  loadPlaylists().catch(reportError);
  import("./history.js")
    .then(({ loadHistory }) => loadHistory())
    .catch(reportError);
}).catch(reportError);
