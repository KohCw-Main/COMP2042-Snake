package com.comp2042;

import java.net.URL;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/** Owns the looping soundtrack. Call from the JavaFX application thread. */
public final class BackgroundMusic implements AutoCloseable {
    private static final System.Logger LOGGER = System.getLogger(BackgroundMusic.class.getName());
    private static final Duration CROSSFADE_DURATION = Duration.millis(600);
    private static final double Setvolume = 1;

    private enum Track {
        MENU("/resources/audio/menu.mp3", Setvolume),
        CLASSIC_PHASE_ONE("/resources/audio/classic-phase1.mp3", Setvolume),
        CLASSIC_EASY_PHASE_TWO("/resources/audio/classic-easy-phase2.mp3", Setvolume),
        CLASSIC_NORMAL_PHASE_TWO("/resources/audio/classic-normal-phase2.mp3", Setvolume),
        CLASSIC_HARD_PHASE_TWO("/resources/audio/classic-hard-phase2.mp3", Setvolume),
        SPRING_SUMMER("/resources/audio/spring-summer.mp3", 0.25),
        AUTUMN_WINTER("/resources/audio/autumn-winter.mp3", 0.6);

        final String resource;
        final double volume;

        Track(String resource, double volume) {
            this.resource = resource;
            this.volume = volume;
        }
    }

    private record Playback(Track track, MediaPlayer player) { }

    private Playback current;
    private Playback pending;
    private Playback outgoing;
    private Timeline fade;
    private boolean closed;

    public void playMenu() {
        play(Track.MENU);
    }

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

    private void cancelPending() {
        Playback previous = pending;
        pending = null;
        dispose(previous);
    }

    private void stopPlayback() {
        finishFade();
        Playback previous = current;
        current = null;
        dispose(previous);
    }

    private static void dispose(Playback playback) {
        if (playback != null) {
            MediaPlayer player = playback.player();
            player.setOnPlaying(null);
            player.setOnError(null);
            player.getMedia().setOnError(null);
            player.dispose();
        }
    }

    private static void logFailure(Track track, Throwable error) {
        LOGGER.log(System.Logger.Level.WARNING, "Could not play " + track.resource, error);
    }

    @Override
    public void close() {
        closed = true;
        cancelPending();
        stopPlayback();
    }
}
