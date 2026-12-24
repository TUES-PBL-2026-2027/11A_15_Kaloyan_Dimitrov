import { get, post, put, showMessage } from "./api.js";

const audio = document.querySelector("#audio-player");
const title = document.querySelector("#now-playing-title");
const creator = document.querySelector("#now-playing-creator");
const previousButton = document.querySelector("#previous-track");
const nextButton = document.querySelector("#next-track");
const orderSelect = document.querySelector("#playback-order");

let playerState = { currentTrack: null, queue: [] };

function updatePlayer(state, shouldPlay = false) {
  playerState = { currentTrack: state.currentTrack, queue: state.queue };
  const track = state.currentTrack;
  title.textContent = track ? track.title : "Choose a track to begin";
  creator.textContent = track ? track.creator : "Your next favorite is waiting.";
  orderSelect.value = state.order;
  previousButton.disabled = state.queue.length === 0;
  nextButton.disabled = state.queue.length === 0;

  if (!track) {
    audio.pause();
    audio.removeAttribute("src");
    audio.load();
    return;
  }

  const source = `/api/tracks/${track.id}/audio`;
  if (audio.getAttribute("src") !== source) {
    audio.src = source;
    audio.load();
  }
  if (shouldPlay) {
    audio.play().catch(() => {
      showMessage("The track is ready, but playback could not start. Press Play in the audio controls.");
    });
  }
}

export async function playTrack(trackId) {
  const state = await post(`/api/player/play-track/${trackId}`);
  updatePlayer(state, true);
}

export async function playPlaylist(playlistId) {
  const state = await post(`/api/player/play-playlist/${playlistId}`);
  updatePlayer(state, true);
}

async function moveTrack(direction) {
  const state = await post(`/api/player/${direction}`);
  updatePlayer(state, true);
}

previousButton.addEventListener("click", () => {
  moveTrack("previous").catch(() => {});
});

nextButton.addEventListener("click", () => {
  moveTrack("next").catch(() => {});
});

orderSelect.addEventListener("change", () => {
  put("/api/player/order", { order: orderSelect.value })
    .then((state) => updatePlayer(state))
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
  moveTrack("next").catch(() => {});
});

get("/api/player")
  .then((state) => updatePlayer(state))
  .catch(() => {});
