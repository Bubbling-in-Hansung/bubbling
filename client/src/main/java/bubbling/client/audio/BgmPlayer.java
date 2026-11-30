package bubbling.client.audio;

/** Abstraction for chat room background music playback and local volume controls. */
public interface BgmPlayer {
    enum PlaybackState {
        IDLE,
        LOADING,
        PLAYING,
        ERROR
    }

    record PlaybackInfo(String url, String title, PlaybackState state, String notice) {
        public static PlaybackInfo idle() {
            return new PlaybackInfo(null, null, PlaybackState.IDLE, null);
        }
    }

    interface Listener {
        void onStateChanged(PlaybackInfo info);

        void onTrackEnded(String url);
    }

    void play(String url);

    void stop();

    void setVolume(int percent);

    int volume();

    void setMuted(boolean muted);

    boolean muted();

    void close();

    void setListener(Listener listener);

    static BgmPlayer noOp() {
        return new BgmPlayer() {
            private int volume = 50;
            private boolean muted;
            private Listener listener;

            @Override
            public void play(String url) {
                if (listener != null) {
                    listener.onStateChanged(url == null || url.isBlank()
                            ? PlaybackInfo.idle()
                            : new PlaybackInfo(url, BgmTitleResolver.fallbackLabel(url), PlaybackState.PLAYING, null));
                }
            }

            @Override
            public void stop() {
                if (listener != null) {
                    listener.onStateChanged(PlaybackInfo.idle());
                }
            }

            @Override
            public void setVolume(int percent) {
                volume = Math.clamp(percent, 0, 100);
            }

            @Override
            public int volume() {
                return volume;
            }

            @Override
            public void setMuted(boolean muted) {
                this.muted = muted;
            }

            @Override
            public boolean muted() {
                return muted;
            }

            @Override
            public void close() {
            }

            @Override
            public void setListener(Listener listener) {
                this.listener = listener;
            }
        };
    }
}
