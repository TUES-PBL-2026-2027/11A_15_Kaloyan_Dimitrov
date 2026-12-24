import { get, post, put, showMessage } from "./api.js";

const audio = document.querySelector("#audio-player");
const title = document.querySelector("#now-playing-title");
const creator = document.querySelector("#now-playing-creator");
const previousButton = document.querySelector("#previous-track");
const nextButton = document.querySelector("#next-track");
const togglePlaybackButton = document.querySelector("#toggle-playback");
const orderSelect = document.querySelector("#playback-order");

let playerState = { currentTrack: null, queue: [], order: "SEQUENTIAL" };
let currentPosition = -1;

function updatePlaybackButton() {
  const isPlaying = !audio.paused;
  togglePlaybackButton.textContent = isPlaying ? "Pause" : "Play";
  togglePlaybackButton.setAttribute("aria-label", isPlaying ? "Pause playback" : "Play playback");
  togglePlaybackButton.setAttribute("aria-pressed", String(isPlaying));
}

function startPlayback() {
  audio.play().catch(() => {
    showMessage("The track is ready, but playback could not start. Press Play to retry.");
  });
}

function updatePlayer(state, shouldPlay = false, position = null) {
  playerState = {
    currentTrack: state.currentTrack,
    queue: state.queue,
    order: state.order
  };
  const track = state.currentTrack;
  currentPosition = position ?? (track
    ? state.queue.findIndex((queuedTrack) => queuedTrack.id === track.id)
    : -1);
  title.textContent = track ? track.title : "Choose a track to begin";
  creator.textContent = track ? track.creator : "Your next favorite is waiting.";
  orderSelect.value = state.order;
  previousButton.disabled = state.queue.length === 0;
  nextButton.disabled = state.queue.length === 0;
  togglePlaybackButton.disabled = !track;

  if (!track) {
    audio.pause();
    audio.removeAttribute("src");
    audio.load();
    updatePlaybackButton();
    return;
  }

  const source = `/api/tracks/${track.id}/audio`;
  if (audio.getAttribute("src") !== source) {
    audio.src = source;
    audio.load();
  } else if (shouldPlay) {
    audio.currentTime = 0;
  }
  if (shouldPlay) {
    startPlayback();
  }
}

export async function playTrack(trackId) {
  const state = await post(`/api/player/play-track/${trackId}`);
  updatePlayer(state, true, 0);
}

export async function playPlaylist(playlistId) {
  const state = await post(`/api/player/play-playlist/${playlistId}`);
  updatePlayer(state, true, 0);
}

async function moveTrack(direction, automatic = false) {
  const state = await post(`/api/player/${direction}`);
  if (!state.currentTrack) {
    updatePlayer(state);
    return;
  }

  if (state.order === "SEQUENTIAL") {
    const nextPosition = direction === "next" ? currentPosition + 1 : currentPosition - 1;
    if (nextPosition < 0 || nextPosition >= playerState.queue.length) {
      if (automatic) {
        audio.pause();
        updatePlaybackButton();
      }
      return;
    }
    updatePlayer(state, true, nextPosition);
    return;
  }

  if (state.order === "REPEAT") {
    const step = direction === "next" ? 1 : -1;
    const position = (currentPosition + step + playerState.queue.length) % playerState.queue.length;
    updatePlayer(state, true, position);
    return;
  }

  const position = state.queue.findIndex((track) => track.id === state.currentTrack.id);
  updatePlayer(state, true, position);
}

previousButton.addEventListener("click", () => {
  moveTrack("previous").catch(() => {});
});

nextButton.addEventListener("click", () => {
  moveTrack("next").catch(() => {});
});

togglePlaybackButton.addEventListener("click", () => {
  if (audio.paused) {
    startPlayback();
  } else {
    audio.pause();
  }
});

orderSelect.addEventListener("change", () => {
  put("/api/player/order", { order: orderSelect.value })
    .then((state) => updatePlayer(state, false, currentPosition))
    .catch(() => {
      orderSelect.value = playerState.order;
    });
});

audio.addEventListener("error", () => {
  if (audio.currentSrc) {
    showMessage("This audio could not be loaded. Try another track.");
  }
});

audio.addEventListener("ended", () => {
  updatePlaybackButton();
  moveTrack("next", true).catch(() => {});
});

audio.addEventListener("play", updatePlaybackButton);
audio.addEventListener("pause", updatePlaybackButton);

get("/api/player")
  .then((state) => updatePlayer(state))
  .catch(() => {});
