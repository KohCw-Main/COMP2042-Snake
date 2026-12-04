package com.comp2042;

import java.net.URL;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/** Manages looping menu and gameplay music on the JavaFX application thread. */
public final class BackgroundMusic implements AutoCloseable {
    /** Reports missing or unplayable resources. */
    private static final System.Logger LOGGER = System.getLogger(BackgroundMusic.class.getName());
    /** Length of the overlap between gameplay tracks. */
    private static final Duration CROSSFADE_DURATION = Duration.millis(600);
    /** Shared target volume for menu and Classic tracks. */
    private static final double Setvolume = 1;

    /** Bundled tracks and their target playback levels. */
    private enum Track {
        /** Shared track for the menu screens. */
        MENU("/resources/audio/menu.mp3", Setvolume),
        /** Opening track shared across Classic difficulties. */
        CLASSIC_PHASE_ONE("/resources/audio/classic-phase1.mp3", Setvolume),
        /** Track for Easy after the points milestone. */
        CLASSIC_EASY_PHASE_TWO("/resources/audio/classic-easy-phase2.mp3", Setvolume),
        /** Track for Normal after the silver coin is collected. */
        CLASSIC_NORMAL_PHASE_TWO("/resources/audio/classic-normal-phase2.mp3", Setvolume),
        /** Track for Hard after the silver coin is collected. */
        CLASSIC_HARD_PHASE_TWO("/resources/audio/classic-hard-phase2.mp3", Setvolume),
        /** Shared track for Spring and Summer. */
        SPRING_SUMMER("/resources/audio/spring-summer.mp3", 0.25),
        /** Shared track for Autumn and Winter. */
        AUTUMN_WINTER("/resources/audio/autumn-winter.mp3", 0.6);

        /** Absolute classpath resource for the audio file. */
        final String resource;
        /** Target JavaFX playback volume between zero and one. */
        final double volume;

        /**
         * Configures a bundled track.
         *
         * @param resource absolute classpath location of the audio
         * @param volume target playback volume
         */
        Track(String resource, double volume) {
            this.resource = resource;
            this.volume = volume;
        }
    }

    /**
     * Associates a requested track with its JavaFX playback instance.
     *
     * @param track track and target volume
     * @param player JavaFX player for the track
     */
    private record Playback(Track track, MediaPlayer player) { }

    /** Playback that has started and is intended to stay active. */
    private Playback current;
    /** Newly created playback awaiting confirmation that it has started. */
    private Playback pending;
    /** Previous playback fading out during a gameplay transition. */
    private Playback outgoing;
    /** Timeline animating the volume of overlapping tracks. */
    private Timeline fade;
    /** Whether this music service has been closed. */
    private boolean closed;

    /** Creates a music service with no track loaded. */
    public BackgroundMusic() { }

    /** Selects the looping menu track and preserves it if already selected. */
    public void playMenu() {
        play(Track.MENU);
    }

    /**
     * Selects the soundtrack for the current round without restarting a shared track.
     *
     * @param game active round supplying the mode, difficulty, and phase
     */
    public void playGame(Game game) {
        Track track = switch (game.getMode()) {
            case CLASSIC -> classicTrack(game);
            case UNLIMITED -> switch (game.getSeason()) {
                case SPRING, SUMMER -> Track.SPRING_SUMMER;
                case AUTUMN, WINTER -> Track.AUTUMN_WINTER;
            };
        };
        play(track);
    }

    /**
     * Selects a Classic track from the active phase and difficulty.
     *
     * @param game Classic round supplying the track selection rules
     * @return the shared opening track or the difficulty's phase-two track
     */
    private static Track classicTrack(Game game) {
        if (!game.isClassicPhaseTwo()) {
            return Track.CLASSIC_PHASE_ONE;
        }
        return switch (game.getDifficulty()) {
            case 'E' -> Track.CLASSIC_EASY_PHASE_TWO;
            case 'H' -> Track.CLASSIC_HARD_PHASE_TWO;
            default -> Track.CLASSIC_NORMAL_PHASE_TWO;
        };
    }

    /**
     * Requests a track change and stops active gameplay audio when entering the menu.
     *
     * @param track requested soundtrack
     */
    private void play(Track track) {
        if (closed || (pending != null && pending.track() == track)) {
            return;
        }
        cancelPending();
        if (current != null && current.track() == track) {
            return;
        }
        if (current != null && (current.track() == Track.MENU || track == Track.MENU)) {
            stopPlayback();
        }
        load(track);
    }

    /**
     * Opens a silent looping player and installs its start and error handlers.
     *
     * @param track soundtrack resource and target volume
     */
    private void load(Track track) {
        URL source = BackgroundMusic.class.getResource(track.resource);
        if (source == null) {
            LOGGER.log(System.Logger.Level.WARNING, "Missing music resource " + track.resource);
            return;
        }

        Playback opened = null;
        try {
            Media media = new Media(source.toExternalForm());
            MediaPlayer player = new MediaPlayer(media);
            Playback playback = new Playback(track, player);
            opened = playback;
            pending = playback;
            player.setVolume(0);
            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setOnPlaying(() -> startPlayback(playback));
            player.setOnError(() -> handleFailure(playback, player.getError()));
            media.setOnError(() -> handleFailure(playback, media.getError()));

            MediaException error = player.getError() == null ? media.getError() : player.getError();
            if (error == null) {
                player.play();
            } else {
                handleFailure(playback, error);
            }
        } catch (RuntimeException | LinkageError error) {
            if (opened == null) {
                logFailure(track, error);
            } else {
                handleFailure(opened, error);
            }
        }
    }

    /**
     * Promotes the pending player and crossfades when both tracks are gameplay tracks.
     *
     * @param playback player that just began playing
     */
    private void startPlayback(Playback playback) {
        if (pending != playback) {
            return;
        }
        pending = null;
        finishFade();
        Playback previous = current;
        current = playback;

        if (previous != null && previous.track() != Track.MENU && playback.track() != Track.MENU) {
            outgoing = previous;
            fade = new Timeline(new KeyFrame(CROSSFADE_DURATION,
                    new KeyValue(outgoing.player().volumeProperty(), 0),
                    new KeyValue(current.player().volumeProperty(), current.track().volume)));
            fade.setOnFinished(event -> finishFade());
            fade.play();
        } else {
            dispose(previous);
            current.player().setVolume(current.track().volume);
        }
    }

    /**
     * Cleans up a failed player and restores another active player when available.
     *
     * @param playback player that encountered the failure
     * @param error failure to log
     */
    private void handleFailure(Playback playback, Throwable error) {
        if (playback == pending) {
            pending = null;
        } else if (playback == current) {
            current = outgoing;
            outgoing = null;
            finishFade();
        } else if (playback == outgoing) {
            outgoing = null;
            finishFade();
        } else {
            return;
        }
        dispose(playback);
        logFailure(playback.track(), error);
    }

    /** Disposes the outgoing player and settles the current player at its target volume. */
    private void finishFade() {
        if (fade != null) {
            fade.stop();
            fade = null;
        }
        dispose(outgoing);
        outgoing = null;
        if (current != null) {
            current.player().setVolume(current.track().volume);
        }
    }

    /** Discards playback that has been requested but has yet to start. */
    private void cancelPending() {
        Playback previous = pending;
        pending = null;
        dispose(previous);
    }

    /** Stops the fade and releases the currently playing track. */
    private void stopPlayback() {
        finishFade();
        Playback previous = current;
        current = null;
        dispose(previous);
    }

    /**
     * Detaches handlers before releasing a player's media resources.
     *
     * @param playback player to dispose, or {@code null} to skip disposal
     */
    private static void dispose(Playback playback) {
        if (playback != null) {
            MediaPlayer player = playback.player();
            player.setOnPlaying(null);
            player.setOnError(null);
            player.getMedia().setOnError(null);
            player.dispose();
        }
    }

    /**
     * Logs a playback failure with the corresponding resource path.
     *
     * @param track track whose playback failed
     * @param error failure reported by the media system
     */
    private static void logFailure(Track track, Throwable error) {
        LOGGER.log(System.Logger.Level.WARNING, "Could not play " + track.resource, error);
    }

    /** Releases active and pending players and prevents subsequent playback. */
    @Override
    public void close() {
        closed = true;
        cancelPending();
        stopPlayback();
    }
}
