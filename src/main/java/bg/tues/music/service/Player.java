package bg.tues.music.service;

import bg.tues.music.model.Playlist;
import bg.tues.music.model.Track;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

public class Player {
    private static final int NO_POSITION = -1;
    private static final int FIRST_POSITION = 0;

    private final List<PlaybackListener> listeners = new ArrayList<>();
    private List<Track> queue = List.of();
    private PlaybackOrder playbackOrder;
    private int currentPosition = NO_POSITION;

    public Player(PlaybackOrder playbackOrder) {
        this.playbackOrder = Objects.requireNonNull(playbackOrder, "Playback order must not be null");
    }

    public void play(Track track) {
        Track checkedTrack = Objects.requireNonNull(track, "Track must not be null");
        queue = List.of(checkedTrack);
        startTrack(FIRST_POSITION);
    }

    public void playQueue(List<Track> tracks, Track selectedTrack) {
        List<Track> checkedQueue = List.copyOf(
                Objects.requireNonNull(tracks, "Queue must not be null"));
        Track checkedTrack = Objects.requireNonNull(selectedTrack, "Selected track must not be null");
        int selectedPosition = NO_POSITION;
        for (int position = FIRST_POSITION; position < checkedQueue.size(); position++) {
            Track queuedTrack = checkedQueue.get(position);
            if (queuedTrack == checkedTrack
                    || (queuedTrack.getId() != null && queuedTrack.getId().equals(checkedTrack.getId()))) {
                selectedPosition = position;
                break;
            }
        }
        if (selectedPosition == NO_POSITION) {
            throw new IllegalArgumentException("Selected track must be in the queue");
        }

        queue = checkedQueue;
        startTrack(selectedPosition);
    }

    public void playPlaylist(Playlist playlist) {
        Objects.requireNonNull(playlist, "Playlist must not be null");
        List<Track> playlistTracks = List.copyOf(playlist.getTracks());
        if (playlistTracks.isEmpty()) {
            throw new EmptyPlaylistException();
        }

        queue = playlistTracks;
        startTrack(FIRST_POSITION);
    }

    public Optional<Track> next() {
        return startNext(playbackOrder.next(queue, currentPosition));
    }

    public Optional<Track> previous() {
        return startNext(playbackOrder.previous(queue, currentPosition));
    }

    public Optional<Track> getCurrentTrack() {
        if (currentPosition == NO_POSITION) {
            return Optional.empty();
        }
        return Optional.of(queue.get(currentPosition));
    }

    public List<Track> getQueue() {
        return queue;
    }

    public PlaybackOrderType getPlaybackOrderType() {
        return playbackOrder.type();
    }

    public void setPlaybackOrder(PlaybackOrder playbackOrder) {
        this.playbackOrder = Objects.requireNonNull(playbackOrder, "Playback order must not be null");
    }

    public void setPlaybackOrderType(PlaybackOrderType type) {
        Objects.requireNonNull(type, "Playback order type must not be null");
        setPlaybackOrder(switch (type) {
            case SEQUENTIAL -> new SequentialOrder();
            case SHUFFLE -> new ShuffleOrder(new Random());
            case REPEAT -> new RepeatOrder();
        });
    }

    public void addListener(PlaybackListener listener) {
        PlaybackListener checkedListener = Objects.requireNonNull(listener, "Playback listener must not be null");
        if (!listeners.contains(checkedListener)) {
            listeners.add(checkedListener);
        }
    }

    public void removeListener(PlaybackListener listener) {
        PlaybackListener checkedListener = Objects.requireNonNull(listener, "Playback listener must not be null");
        listeners.remove(checkedListener);
    }

    private Optional<Track> startNext(Optional<Integer> nextPosition) {
        if (nextPosition.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(startTrack(nextPosition.orElseThrow()));
    }

    private Track startTrack(int position) {
        if (position < 0 || position >= queue.size()) {
            throw new IllegalStateException("Playback order returned a position outside the queue");
        }

        currentPosition = position;
        Track track = queue.get(currentPosition);
        for (PlaybackListener listener : List.copyOf(listeners)) {
            listener.onTrackStarted(track);
        }
        return track;
    }
}
