import { get, post, put, reportError, showMessage } from "./api.js";
import { formatTime } from "./format.js";

const PERCENT_MULTIPLIER = 100;

const audio = document.querySelector("#audio-player");
const title = document.querySelector("#now-playing-title");
const creator = document.querySelector("#now-playing-creator");
const previousButton = document.querySelector("#previous-track");
const nextButton = document.querySelector("#next-track");
const togglePlaybackButton = document.querySelector("#toggle-playback");
const orderButtons = document.querySelectorAll("[data-order]");
const seekBar = document.querySelector("#seek-bar");
const volumeControl = document.querySelector(".volume-control");
const volumeButton = document.querySelector("#volume-button");
const volumeSlider = document.querySelector("#volume-slider");
const currentTimeDisplay = document.querySelector("#current-time");
const durationDisplay = document.querySelector("#duration-time");
const playIcon = document.querySelector("#play-icon");
const pauseIcon = document.querySelector("#pause-icon");

let playerState = { currentTrack: null, queue: [], order: "SEQUENTIAL" };
let isSeeking = false;

function updatePlaybackButton() {
  const isPlaying = !audio.paused;
  togglePlaybackButton.setAttribute("aria-label", isPlaying ? "Pause playback" : "Play playback");
  togglePlaybackButton.setAttribute("aria-pressed", String(isPlaying));
  playIcon.toggleAttribute("hidden", isPlaying);
  pauseIcon.toggleAttribute("hidden", !isPlaying);
}

function updateProgress() {
  const duration = Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration : 0;
  const currentTime = duration > 0 && Number.isFinite(audio.currentTime) ? audio.currentTime : 0;
  const progress = duration > 0 ? Math.min(currentTime / duration, 1) : 0;

  currentTimeDisplay.textContent = formatTime(currentTime);
  durationDisplay.textContent = formatTime(duration);
  if (!isSeeking) {
    seekBar.value = String(Math.round(progress * Number(seekBar.max)));
  }
  seekBar.style.setProperty("--seek-progress", `${progress * PERCENT_MULTIPLIER}%`);
  seekBar.disabled = !playerState.currentTrack || duration === 0;
  seekBar.setAttribute("aria-valuetext", `${formatTime(currentTime)} of ${formatTime(duration)}`);
}

function startPlayback() {
  audio.play().catch(() => {
    showMessage("The track is ready, but playback could not start. Press Play to retry.");
  });
}

function updatePlayer(state, shouldPlay = false) {
  playerState = {
    currentTrack: state.currentTrack,
    queue: state.queue,
    order: state.order
  };
  const track = state.currentTrack;
  title.textContent = track ? track.title : "Choose a track to begin";
  creator.textContent = track ? track.creator : "Your next favorite is waiting.";
  orderButtons.forEach((button) => {
    button.setAttribute("aria-pressed", String(button.dataset.order === state.order));
  });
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
  updatePlayer(state, true);
}

async function moveTrack(direction, automatic = false) {
  const state = await post(`/api/player/${direction}`);
  if (!state.trackStarted) {
    if (automatic) {
      audio.pause();
      updatePlaybackButton();
    }
    return;
  }
  updatePlayer(state, true);
}

previousButton.addEventListener("click", () => {
  moveTrack("previous").catch(reportError);
});

nextButton.addEventListener("click", () => {
  moveTrack("next").catch(reportError);
});

togglePlaybackButton.addEventListener("click", () => {
  if (audio.paused) {
    startPlayback();
  } else {
    audio.pause();
  }
});

volumeButton.addEventListener("click", () => {
  volumeControl.classList.add("is-open");
  volumeSlider.focus();
});

volumeControl.addEventListener("focusout", (event) => {
  if (!volumeControl.contains(event.relatedTarget)) {
    volumeControl.classList.remove("is-open");
  }
});

document.addEventListener("pointerdown", (event) => {
  if (!volumeControl.contains(event.target)) {
    volumeControl.classList.remove("is-open");
  }
});

volumeSlider.addEventListener("input", () => {
  audio.volume = Number(volumeSlider.value) / Number(volumeSlider.max);
});

audio.addEventListener("volumechange", () => {
  volumeSlider.value = String(Math.round(audio.volume * Number(volumeSlider.max)));
});

seekBar.addEventListener("input", () => {
  const duration = Number.isFinite(audio.duration) ? audio.duration : 0;
  const progress = Number(seekBar.value) / Number(seekBar.max);
  if (duration > 0) {
    audio.currentTime = duration * progress;
  }
  seekBar.style.setProperty("--seek-progress", `${progress * PERCENT_MULTIPLIER}%`);
  currentTimeDisplay.textContent = formatTime(duration * progress);
  seekBar.setAttribute("aria-valuetext", `${formatTime(duration * progress)} of ${formatTime(duration)}`);
});

seekBar.addEventListener("pointerdown", () => {
  isSeeking = true;
});

seekBar.addEventListener("pointerup", () => {
  isSeeking = false;
});

seekBar.addEventListener("pointercancel", () => {
  isSeeking = false;
});

orderButtons.forEach((button) => {
  button.addEventListener("click", async () => {
    const order = playerState.order === button.dataset.order ? "SEQUENTIAL" : button.dataset.order;
    orderButtons.forEach((item) => { item.disabled = true; });
    try {
      const state = await put("/api/player/order", { order });
      updatePlayer(state);
    } catch (error) {
      reportError(error);
    } finally {
      orderButtons.forEach((item) => { item.disabled = false; });
    }
  });
});

audio.addEventListener("error", () => {
  if (audio.currentSrc) {
    showMessage("This audio could not be loaded. Try another track.");
  }
});

audio.addEventListener("ended", () => {
  updatePlaybackButton();
  moveTrack("next", true).catch(reportError);
});

audio.addEventListener("loadedmetadata", updateProgress);
audio.addEventListener("durationchange", updateProgress);
audio.addEventListener("timeupdate", updateProgress);
audio.addEventListener("emptied", updateProgress);
audio.addEventListener("play", updatePlaybackButton);
audio.addEventListener("pause", updatePlaybackButton);

get("/api/player")
  .then((state) => updatePlayer(state))
  .catch(reportError);
