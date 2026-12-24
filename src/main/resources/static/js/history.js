import { get } from "./api.js";
import { renderTracks, showMessageState } from "./library.js";

const historyList = document.querySelector("#history-list");

export async function loadHistory() {
  const entries = await get("/api/history");
  if (entries.length === 0) {
    showMessageState(historyList, "No listening history yet.");
    return;
  }
  renderTracks(
    historyList,
    entries.map((entry) => ({ ...entry.track, playedAt: entry.playedAt })),
    { history: true }
  );
}
