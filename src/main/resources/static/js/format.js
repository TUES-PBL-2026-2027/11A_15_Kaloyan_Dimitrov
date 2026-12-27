const SECONDS_PER_MINUTE = 60;
const TIME_DIGITS = 2;

export function formatTime(seconds) {
  const totalSeconds = Number.isFinite(seconds) ? Math.floor(seconds) : 0;
  const minutes = Math.floor(totalSeconds / SECONDS_PER_MINUTE);
  const remainingSeconds = String(totalSeconds % SECONDS_PER_MINUTE).padStart(TIME_DIGITS, "0");
  return `${minutes}:${remainingSeconds}`;
}
