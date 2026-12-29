package it.gabriele.aquattrocanzoni;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Locale;

import com.spotify.android.appremote.api.ConnectionParams;
import com.spotify.android.appremote.api.Connector;
import com.spotify.android.appremote.api.SpotifyAppRemote;
import com.spotify.protocol.types.PlayerState;
import com.spotify.protocol.types.Track;

import org.json.JSONObject;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private WebView webView;
    private GeolocationPermissions.Callback geoCallback;
    private String geoOrigin;
    private String pendingCode;
    private String pendingError;
    private boolean pageLoaded = false;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private AudioManager audioManager;
    private AudioFocusRequest duckRequest;
    private SpotifyAppRemote spotifyRemote;
    private boolean remoteConnecting = false;
    private MediaSession mediaSession;
    private NotificationManager notificationManager;
    private static final String CHANNEL_ID = "songroute_live";
    private static final String MUSIC_CHANNEL_ID = "songroute_music";
    private static final int NOTIF_ID = 4711;
    private static final int MUSIC_NOTIF_ID = 4712;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        createNotificationChannel();
        setupMediaSession();
        tts = new TextToSpeech(this, this);

        webView = new WebView(this);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                deliverPendingCallback();
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(
                    String origin, GeolocationPermissions.Callback callback) {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED) {
                    callback.invoke(origin, true, false);
                } else {
                    geoCallback = callback;
                    geoOrigin = origin;
                    requestPermissions(new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION}, 42);
                }
            }
        });
        webView.addJavascriptInterface(new Bridge(), "Android");
        setContentView(webView);

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, 42);
        }

        handleIntent(getIntent());
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int r = tts.setLanguage(Locale.ITALIAN);
            ttsReady = r != TextToSpeech.LANG_MISSING_DATA
                    && r != TextToSpeech.LANG_NOT_SUPPORTED;
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { }
                @Override public void onDone(String id) { abandonDuck(); }
                @Override public void onError(String id) { abandonDuck(); }
            });
        }
    }

    /** Chiede il focus audio "duck": la musica si abbassa mentre la voce parla. */
    private void requestDuck() {
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            duckRequest = new AudioFocusRequest.Builder(
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .build();
            audioManager.requestAudioFocus(duckRequest);
        } catch (Exception ignored) {
        }
    }

    private void abandonDuck() {
        try {
            if (duckRequest != null) audioManager.abandonAudioFocusRequest(duckRequest);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
        deliverPendingCallback();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String cmd = intent.getStringExtra("cmd");
        if (cmd != null && !"open".equals(cmd)) {
            js("window.onNotificationAction && window.onNotificationAction('"
                    + cmd.replace("'", "") + "')");
        }
        Uri data = intent.getData();
        if (data != null && "aquattrocanzoni".equals(data.getScheme())) {
            pendingCode = data.getQueryParameter("code");
            pendingError = data.getQueryParameter("error");
        }
    }

    private void deliverPendingCallback() {
        if (!pageLoaded || webView == null) return;
        if (pendingCode == null && pendingError == null) return;
        String code = pendingCode == null ? "null" : "'" + pendingCode.replace("'", "") + "'";
        String error = pendingError == null ? "null" : "'" + pendingError.replace("'", "") + "'";
        pendingCode = null;
        pendingError = null;
        webView.evaluateJavascript(
                "window.onSpotifyCallback && window.onSpotifyCallback(" + code + "," + error + ")",
                null);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 77 && resultCode == RESULT_OK && data != null && webView != null) {
            ArrayList<String> results =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String text = results.get(0).replace("\\", "\\\\").replace("'", "\\'");
                webView.evaluateJavascript(
                        "window.onVoiceSearch && window.onVoiceSearch('" + text + "')", null);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (geoCallback != null) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            geoCallback.invoke(geoOrigin, granted, false);
            geoCallback = null;
            geoOrigin = null;
        }
        if (pageLoaded && webView != null) webView.reload();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26 && notificationManager != null) {
            // due canali separati: navigazione e musica, due Now Bar
            NotificationChannel nav = new NotificationChannel(CHANNEL_ID,
                    "Indicazioni navigazione", NotificationManager.IMPORTANCE_HIGH);
            nav.setDescription("Prossima svolta, minuti e canzoni mancanti");
            nav.setSound(null, null);
            nav.enableVibration(false);
            nav.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            notificationManager.createNotificationChannel(nav);
            NotificationChannel mus = new NotificationChannel(MUSIC_CHANNEL_ID,
                    "Musica in riproduzione", NotificationManager.IMPORTANCE_HIGH);
            mus.setDescription("Canzone Spotify con play, pausa e salta");
            mus.setSound(null, null);
            mus.enableVibration(false);
            mus.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            notificationManager.createNotificationChannel(mus);
        }
    }

    /** Sessione multimediale: fa comparire SongRoute nella Now Bar Samsung
        e nei controlli multimediali di Android. */
    private void setupMediaSession() {
        mediaSession = new MediaSession(this, "SongRoute");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { js("window.onNotificationAction && window.onNotificationAction('play')"); }
            @Override public void onPause() { js("window.onNotificationAction && window.onNotificationAction('pause')"); }
            @Override public void onSkipToNext() { js("window.onNotificationAction && window.onNotificationAction('next')"); }
            @Override public void onSkipToPrevious() { js("window.onNotificationAction && window.onNotificationAction('previous')"); }
            @Override public void onStop() { js("window.onNotificationAction && window.onNotificationAction('exit')"); }
        });
        mediaSession.setActive(true);
    }

    private PendingIntent actionIntent(String cmd, int code) {
        Intent i = new Intent(this, MainActivity.class);
        i.setAction("it.gabriele.songroute.ACTION");
        i.putExtra("cmd", cmd);
        i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Notifica live ongoing: indicazioni + canzone, promossa su Android 16
        e visibile nella Now Bar Samsung tramite la sessione multimediale. */
    private android.graphics.Bitmap coverBitmap;
    private String coverUrlCached;

    private void showLiveNotification(String title, String text, String sub,
                                      int progress, boolean playing,
                                      String songTitle, String artist) {
        showLiveNotification(title, text, sub, progress, playing, songTitle, artist, null);
    }

    private void showLiveNotification(String title, String text, String sub,
                                      int progress, boolean playing,
                                      String songTitle, String artist, String coverUrl) {
        if (coverUrl != null && !coverUrl.isEmpty() && !coverUrl.equals(coverUrlCached)) {
            coverUrlCached = coverUrl;
            new Thread(() -> {
                try {
                    java.net.URL u = new java.net.URL(coverUrl);
                    android.graphics.Bitmap bmp = android.graphics.BitmapFactory
                            .decodeStream(u.openStream());
                    if (bmp != null) {
                        coverBitmap = bmp;
                        runOnUiThread(() -> showLiveNotification(title, text, sub,
                                progress, playing, songTitle, artist, coverUrl));
                    }
                } catch (Exception ignored) {
                }
            }).start();
        }
        try {
            if (mediaSession != null) {
                mediaSession.setMetadata(new MediaMetadata.Builder()
                        .putString(MediaMetadata.METADATA_KEY_TITLE, songTitle)
                        .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                        .putString(MediaMetadata.METADATA_KEY_ALBUM, "SongRoute")
                        .build());
                mediaSession.setPlaybackState(new PlaybackState.Builder()
                        .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                                | PlaybackState.ACTION_SKIP_TO_NEXT
                                | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                                | PlaybackState.ACTION_STOP)
                        .setState(playing ? PlaybackState.STATE_PLAYING
                                : PlaybackState.STATE_PAUSED,
                                PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                        .build());
            }
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(this, CHANNEL_ID);
            else b = new Notification.Builder(this);
            if (coverBitmap != null) b.setLargeIcon(coverBitmap);
            b.setSmallIcon(android.R.drawable.ic_dialog_map)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setSubText(sub)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .setColor(0xFF1DB954)
                    .setCategory(Notification.CATEGORY_NAVIGATION)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(actionIntent("open", 1))
                    .setProgress(100, Math.max(0, Math.min(100, progress)), false)
                    .addAction(new Notification.Action.Builder(
                            playing ? android.R.drawable.ic_media_pause
                                    : android.R.drawable.ic_media_play,
                            playing ? "Pausa" : "Play", actionIntent("playpause", 2)).build())
                    .addAction(new Notification.Action.Builder(
                            android.R.drawable.ic_media_next, "Avanti",
                            actionIntent("next", 3)).build())
                    .addAction(new Notification.Action.Builder(
                            android.R.drawable.ic_menu_close_clear_cancel, "Esci",
                            actionIntent("exit", 4)).build());
            // niente MediaStyle qui: la musica ha la sua notifica separata
            // Android 16 live notification promossa (chip / Now Bar)
            Bundle extras = new Bundle();
            extras.putBoolean("android.requestPromotedOngoing", true);
            b.addExtras(extras);
            try {
                b.getClass().getMethod("setShortCriticalText", String.class)
                        .invoke(b, sub == null ? "" : sub);
            } catch (Exception ignored) {
            }
            // Live Update Android 16 / Now Bar Samsung: ProgressStyle
            try {
                Class<?> psClass = Class.forName("android.app.Notification$ProgressStyle");
                Object ps = psClass.getDeclaredConstructor().newInstance();
                psClass.getMethod("setProgress", int.class)
                        .invoke(ps, Math.max(0, Math.min(100, progress)));
                b.getClass().getMethod("setStyle", Notification.Style.class)
                        .invoke(b, ps);
            } catch (Exception ignored) {
            }
            if (notificationManager != null) {
                notificationManager.notify(NOTIF_ID, b.build());
            }
        } catch (Exception ignored) {
        }
    }

    /** Notifica musica separata: seconda Now Bar, con sessione multimediale. */
    private void showMusicNotification(String songTitle, String artist,
                                       int progress, boolean playing) {
        try {
            if (mediaSession != null) {
                mediaSession.setMetadata(new MediaMetadata.Builder()
                        .putString(MediaMetadata.METADATA_KEY_TITLE, songTitle)
                        .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                        .putString(MediaMetadata.METADATA_KEY_ALBUM, "SongRoute")
                        .build());
                mediaSession.setPlaybackState(new PlaybackState.Builder()
                        .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                                | PlaybackState.ACTION_SKIP_TO_NEXT
                                | PlaybackState.ACTION_SKIP_TO_PREVIOUS
                                | PlaybackState.ACTION_STOP)
                        .setState(playing ? PlaybackState.STATE_PLAYING
                                : PlaybackState.STATE_PAUSED,
                                PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                        .build());
            }
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) b = new Notification.Builder(this, MUSIC_CHANNEL_ID);
            else b = new Notification.Builder(this);
            b.setSmallIcon(android.R.drawable.ic_media_play)
                    .setContentTitle(songTitle)
                    .setContentText(artist)
                    .setSubText("SongRoute")
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setCategory(Notification.CATEGORY_TRANSPORT)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setContentIntent(actionIntent("open", 11))
                    .setProgress(100, Math.max(0, Math.min(100, progress)), false)
                    .addAction(new Notification.Action.Builder(
                            android.R.drawable.ic_media_previous, "Indietro",
                            actionIntent("previous", 12)).build())
                    .addAction(new Notification.Action.Builder(
                            playing ? android.R.drawable.ic_media_pause
                                    : android.R.drawable.ic_media_play,
                            playing ? "Pausa" : "Play", actionIntent("playpause", 13)).build())
                    .addAction(new Notification.Action.Builder(
                            android.R.drawable.ic_media_next, "Avanti",
                            actionIntent("next", 14)).build());
            if (mediaSession != null) {
                b.setStyle(new Notification.MediaStyle()
                        .setMediaSession(mediaSession.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
            }
            Bundle extras = new Bundle();
            extras.putBoolean("android.requestPromotedOngoing", true);
            b.addExtras(extras);
            if (notificationManager != null) {
                notificationManager.notify(MUSIC_NOTIF_ID, b.build());
            }
        } catch (Exception ignored) {
        }
    }

    private void hideMusicNotification() {
        try {
            if (notificationManager != null) notificationManager.cancel(MUSIC_NOTIF_ID);
        } catch (Exception ignored) {
        }
    }

    private void hideLiveNotification() {
        try {
            if (notificationManager != null) notificationManager.cancel(NOTIF_ID);
        } catch (Exception ignored) {
        }
    }

    private void js(String code) {
        runOnUiThread(() -> {
            if (webView != null) webView.evaluateJavascript(code, null);
        });
    }

    /** Collegamento diretto all'app Spotify sul telefono (App Remote):
        suona e si aggiorna senza dover aprire Spotify. */
    private void connectSpotifyRemote(String clientId) {
        if (clientId == null || clientId.isEmpty()) return;
        if (spotifyRemote != null && spotifyRemote.isConnected()) {
            js("window.onRemoteConnected && window.onRemoteConnected()");
            return;
        }
        if (remoteConnecting) return;
        if (!SpotifyAppRemote.isSpotifyInstalled(this)) {
            js("window.onRemoteError && window.onRemoteError('Spotify non è installato su questo telefono')");
            return;
        }
        remoteConnecting = true;
        ConnectionParams params = new ConnectionParams.Builder(clientId)
                .setRedirectUri("aquattrocanzoni://callback")
                .showAuthView(true)
                .build();
        SpotifyAppRemote.connect(this, params, new Connector.ConnectionListener() {
            @Override
            public void onConnected(SpotifyAppRemote remote) {
                remoteConnecting = false;
                spotifyRemote = remote;
                js("window.onRemoteConnected && window.onRemoteConnected()");
                remote.getPlayerApi().subscribeToPlayerState()
                        .setEventCallback(state -> sendRemoteState(state));
                remote.getPlayerApi().getPlayerState()
                        .setResultCallback(state -> sendRemoteState(state));
            }

            @Override
            public void onFailure(Throwable error) {
                remoteConnecting = false;
                String msg = error == null ? "collegamento non riuscito"
                        : String.valueOf(error.getMessage());
                js("window.onRemoteError && window.onRemoteError("
                        + JSONObject.quote(msg) + ")");
            }
        });
    }

    private void sendRemoteState(PlayerState state) {
        if (state == null || state.track == null) return;
        try {
            Track t = state.track;
            JSONObject o = new JSONObject();
            o.put("uri", t.uri);
            o.put("title", t.name);
            o.put("artist", t.artist == null ? "" : t.artist.name);
            o.put("durationMs", t.duration);
            o.put("positionMs", state.playbackPosition);
            o.put("isPaused", state.isPaused);
            js("window.onRemoteState && window.onRemoteState("
                    + JSONObject.quote(o.toString()) + ")");
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        if (spotifyRemote != null) SpotifyAppRemote.disconnect(spotifyRemote);
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    public class Bridge {
        @JavascriptInterface
        public void openExternal(String url) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception ignored) {
            }
        }

        @JavascriptInterface
        public String sha256Base64Url(String text) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
                return Base64.encodeToString(digest,
                        Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            } catch (Exception e) {
                return null;
            }
        }

        /** Voce guida: abbassa la musica (duck) e parla in italiano. */
        @JavascriptInterface
        public void speak(String text) {
            if (tts == null || text == null || text.isEmpty()) return;
            runOnUiThread(() -> {
                requestDuck();
                Bundle params = new Bundle();
                params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "aqc-" + System.currentTimeMillis());
            });
        }

        @JavascriptInterface
        public void setVoiceStyle(float pitch, float rate, String gender) {
            runOnUiThread(() -> {
                if (tts == null) return;
                try {
                    tts.setPitch(Math.max(0.5f, Math.min(2.0f, pitch)));
                    tts.setSpeechRate(Math.max(0.5f, Math.min(2.0f, rate)));
                    if (tts.getVoices() != null) {
                        for (android.speech.tts.Voice v : tts.getVoices()) {
                            String n = v.getName().toLowerCase();
                            boolean female = n.contains("female") || n.contains("woman")
                                    || n.contains("femmin") || n.contains("-f-")
                                    || n.contains("alice") || n.contains("elsa");
                            boolean male = n.contains("male") || n.contains("man")
                                    || n.contains("maschil") || n.contains("-m-")
                                    || n.contains("luca") || n.contains("paolo");
                            if (("female".equals(gender) && female)
                                    || ("male".equals(gender) && male)) {
                                tts.setVoice(v);
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void stopSpeaking() {
            if (tts != null) tts.stop();
            abandonDuck();
        }

        @JavascriptInterface
        public void requestNotifications() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(
                        "android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
                    if (shouldShowRequestPermissionRationale(
                            "android.permission.POST_NOTIFICATIONS")) {
                        requestPermissions(new String[]{
                                "android.permission.POST_NOTIFICATIONS"}, 43);
                    } else {
                        // permesso gia' negato: apri le impostazioni notifiche dell'app
                        try {
                            Intent i = new Intent(
                                    "android.settings.APP_NOTIFICATION_SETTINGS");
                            i.putExtra("android.provider.extra.APP_PACKAGE",
                                    getPackageName());
                            startActivity(i);
                        } catch (Exception e) {
                            requestPermissions(new String[]{
                                    "android.permission.POST_NOTIFICATIONS"}, 43);
                        }
                    }
                }
            });
        }

        @JavascriptInterface
        public void showLiveNotification(String title, String text, String sub,
                                         int progress, boolean playing,
                                         String songTitle, String artist, String coverUrl) {
            runOnUiThread(() -> MainActivity.this.showLiveNotification(
                    title, text, sub, progress, playing, songTitle, artist, coverUrl));
        }

        @JavascriptInterface
        public void showMusicNotification(String songTitle, String artist,
                                          int progress, boolean playing) {
            runOnUiThread(() -> MainActivity.this.showMusicNotification(
                    songTitle, artist, progress, playing));
        }

        @JavascriptInterface
        public void hideMusicNotification() {
            runOnUiThread(() -> MainActivity.this.hideMusicNotification());
        }

        @JavascriptInterface
        public void hideLiveNotification() {
            runOnUiThread(() -> MainActivity.this.hideLiveNotification());
        }

        @JavascriptInterface
        public void connectSpotifyRemote(String clientId) {
            runOnUiThread(() -> MainActivity.this.connectSpotifyRemote(clientId));
        }

        /** Comandi diretti a Spotify sul telefono. Ritorna true se gestiti. */
        @JavascriptInterface
        public boolean spotifyRemote(String action, String uri) {
            if (spotifyRemote == null || !spotifyRemote.isConnected()) return false;
            try {
                switch (action) {
                    case "play":
                        if (uri != null && !uri.isEmpty()) spotifyRemote.getPlayerApi().play(uri);
                        else spotifyRemote.getPlayerApi().resume();
                        break;
                    case "pause": spotifyRemote.getPlayerApi().pause(); break;
                    case "next": spotifyRemote.getPlayerApi().skipNext(); break;
                    case "previous": spotifyRemote.getPlayerApi().skipPrevious(); break;
                    default: return false;
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean spotifyRemoteQueue(String uri) {
            if (spotifyRemote == null || !spotifyRemote.isConnected()) return false;
            try {
                spotifyRemote.getPlayerApi().queue(uri);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean spotifyRemoteSeek(long positionMs) {
            if (spotifyRemote == null || !spotifyRemote.isConnected()) return false;
            try {
                spotifyRemote.getPlayerApi().seekTo(positionMs);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        /** Dettatura per cercare la destinazione a voce. */
        @JavascriptInterface
        public void startVoiceSearch() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "it-IT");
                    i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Dove vuoi andare?");
                    startActivityForResult(i, 77);
                } catch (Exception ignored) {
                }
            });
        }
    }
}
