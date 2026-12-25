import { get, post, put, showMessage } from "./api.js";

const audio = document.querySelector("#audio-player");
const title = document.querySelector("#now-playing-title");
const creator = document.querySelector("#now-playing-creator");
const previousButton = document.querySelector("#previous-track");
const nextButton = document.querySelector("#next-track");
const togglePlaybackButton = document.querySelector("#toggle-playback");
const orderSelect = document.querySelector("#playback-order");
const seekBar = document.querySelector("#seek-bar");
const currentTimeDisplay = document.querySelector("#current-time");
const durationDisplay = document.querySelector("#duration-time");
const playIcon = document.querySelector("#play-icon");
const pauseIcon = document.querySelector("#pause-icon");

let playerState = { currentTrack: null, queue: [], order: "SEQUENTIAL" };
let currentPosition = -1;

function updatePlaybackButton() {
  const isPlaying = !audio.paused;
  togglePlaybackButton.setAttribute("aria-label", isPlaying ? "Pause playback" : "Play playback");
  togglePlaybackButton.setAttribute("aria-pressed", String(isPlaying));
  playIcon.toggleAttribute("hidden", isPlaying);
  pauseIcon.toggleAttribute("hidden", !isPlaying);
}

function formatTime(seconds) {
  const totalSeconds = Number.isFinite(seconds) ? Math.floor(seconds) : 0;
  const minutes = Math.floor(totalSeconds / 60);
  const remainingSeconds = String(totalSeconds % 60).padStart(2, "0");
  return `${minutes}:${remainingSeconds}`;
}

function updateProgress() {
  const duration = Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration : 0;
  const currentTime = duration > 0 && Number.isFinite(audio.currentTime) ? audio.currentTime : 0;
  const progress = duration > 0 ? Math.min(currentTime / duration, 1) : 0;

  currentTimeDisplay.textContent = formatTime(currentTime);
  durationDisplay.textContent = formatTime(duration);
  seekBar.value = String(Math.round(progress * Number(seekBar.max)));
  seekBar.style.setProperty("--seek-progress", `${progress * 100}%`);
  seekBar.disabled = !playerState.currentTrack || duration === 0;
  seekBar.setAttribute("aria-valuetext", `${formatTime(currentTime)} of ${formatTime(duration)}`);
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
    updateProgress();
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
  updateProgress();
}

export async function playTrack(trackId) {
  const state = await post(`/api/player/play-track/${trackId}`);
  updatePlayer(state, true);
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

seekBar.addEventListener("input", () => {
  const duration = Number.isFinite(audio.duration) ? audio.duration : 0;
  const progress = Number(seekBar.value) / Number(seekBar.max);
  seekBar.style.setProperty("--seek-progress", `${progress * 100}%`);
  currentTimeDisplay.textContent = formatTime(duration * progress);
  seekBar.setAttribute("aria-valuetext", `${formatTime(duration * progress)} of ${formatTime(duration)}`);
});

seekBar.addEventListener("change", () => {
  if (Number.isFinite(audio.duration) && audio.duration > 0) {
    audio.currentTime = Number(seekBar.value) / Number(seekBar.max) * audio.duration;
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

audio.addEventListener("loadedmetadata", updateProgress);
audio.addEventListener("durationchange", updateProgress);
audio.addEventListener("timeupdate", updateProgress);
audio.addEventListener("emptied", updateProgress);
audio.addEventListener("play", updatePlaybackButton);
audio.addEventListener("pause", updatePlaybackButton);

get("/api/player")
  .then((state) => updatePlayer(state))
  .catch(() => {});
