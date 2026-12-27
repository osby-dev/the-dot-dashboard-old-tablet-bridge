package com.muse.dotdashboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ClipDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.ToneGenerator;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.PowerManager;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.net.URLEncoder;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Dot Dashboard | old tablet bridge | MUSE PROJECT para tablets Android viejas
 * (referencia: Motorola tablet MZ604, KitKat API 19, 1280x800, 1 GB RAM).
 * Una sola Activity, 4 páginas con swipe: Principal, Películas
 * (biblioteca local), Retro TV (canales con series propias) y Avisos.
 * El panel libre izquierdo, textos de ambiente, frase/ciudad del
 * clima, nombres y los Shortcuts PC se personalizan desde
 * config.json + panel-left.txt en el puente de la PC
 * (ver docs/CUSTOMIZE.md), sin recompilar. Los shortcuts abren
 * programas/carpetas/links en la PC: la tablet solo manda el id.
 * La voz se graba con AudioRecord y viaja como WAV al puente.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "dotdashboard";
    private static final String DEFAULT_BRIDGE = "";
    // Personalización (config.json del puente, ver CUSTOMIZE.md).
    private String assistantName = "Muse";
    private String userName = "";
    private String ambientPhrase = "";
    private String weatherCity = "Tu ciudad";
    private String weatherCityShort = "";
    private double weatherLat = 0.0;
    private double weatherLon = 0.0;
    private boolean weatherConfigured = false;
    private String weatherPhraseDefault = "";
    private final java.util.HashMap<String, String> weatherPhrases =
            new java.util.HashMap<String, String>();
    private TextView panelLeftTitleView;
    private LinearLayout shortcutsBox;
    private TextView shortcutStatusView;
    private TextView replyLabelView;
    private TextView ambientPhraseView;
    private static final int SAMPLE_RATE = 16000;
    private static final int MAX_RECORD_MS = 15000;

    private static final int STATE_IDLE = 0;
    private static final int STATE_LISTENING = 1;
    private static final int STATE_THINKING = 2;

    private ImageView fondoView;
    private Bitmap fondoBlur;
    private OrbView orb;
    private TextView clockView;
    private TextView dateView;
    private TextView statusView;
    private TextView hintView;
    private TextView saidView;
    private TextView replyView;
    private Button micButton;
    private TextView greetView;
    private TextView weatherIconView;
    private TextView weatherTempView;
    private TextView weatherTextView;
    // Panel fijo de clima: fecha, frase configurable, datos vivos,
    // detalle, alerta y sol de puntos.
    private TextView weatherDateView;
    private TextView weatherHeadlineView;
    private TextView weatherLineView;
    private TextView weatherDetailView;
    private TextView weatherAlertView;
    private WeatherSunView weatherSunView;
    // Clima local (v9.6): la tablet pide el pronóstico directo a
    // Open-Meteo, sin puente, guarda la última lectura y recalcula
    // el panel cada minuto con el reloj del dispositivo.
    private JSONObject lastWeather;
    private SSLSocketFactory localWeatherSocketFactory;
    private String lastWeatherError = "";
    private long lastWeatherFetchAttemptAt = 0;
    private int lastClockMinuteKey = -1;
    private TextView panelLeftView;
    private LinearLayout replyCard;
    private LinearLayout musicListBox;
    // Kit Monolith (v5): monocromo estricto blanco/gris/negro.
    // El rojo sobrevive solo en estados vivos y errores.
    private static final int ACCENT = Color.rgb(255, 59, 48); // rojo #FF3B30, solo vivo/error
    private static final int RED = Color.rgb(255, 30, 30);    // rojo intenso #FF1E1E, botones primarios (v6)
    private Typeface spaceMono;
    private Typeface spaceMonoBold;
    private Typeface dotFont;
    private TextView videoStatusView;
    private JSONArray lastVideos;
    private final HashMap<String, Boolean> downloading = new HashMap<String, Boolean>();
    private boolean downloadingUpdate = false;
    private final HashMap<String, ArrayList<Button>> downloadButtons =
            new HashMap<String, ArrayList<Button>>();
    private static final int BG = Color.rgb(10, 10, 10);        // #0A0A0A negro casi puro
    private static final int CARD = Color.argb(198, 17, 17, 17); // carbón translúcido sobre wallpaper (v7)
    private static final int CARD_BRIGHT = Color.argb(222, 31, 31, 31);
    private static final int CHIP = Color.argb(210, 38, 38, 38);
    private static final int DIVIDER = Color.rgb(42, 42, 42);   // #2A2A2A
    private static final int GRAY = Color.rgb(142, 142, 147);   // #8E8E93
    private LinearLayout panelLeftCard;
    private LinearLayout musicCard;
    private LinearLayout videosCard;
    private LinearLayout videoListBox;

    // Páginas con slide tipo launcher: 1 = dashboard,
    // 2 = películas biblioteca, 3 = Retro TV, 4 = avisos.
    // Películas online se eliminó en v9.9. La barrita queda
    // fija arriba.
    private PagerLayout pager;
    private LinearLayout page1;
    private LinearLayout pageMovies;
    private LinearLayout pageAvisos;
    private int currentPage = 0;
    private TextView dot1View;
    private TextView dot2View;
    private TextView dot3View;

    // Página 2 (v8.2): películas en tarjetas verticales tipo
    // Apple TV (portada a todo el fondo), para montar portadas
    // originales verticales sin hero horizontal.
    private static final int MOVIE_CARD_W_DP = 190;
    private static final int MOVIE_CARD_H_DP = 285;
    private ScrollView movieScroll;
    private LinearLayout movieRowsBox;
    private TextView movieEmptyView;
    private TextView movieCountView;
    private JSONArray lastMovies;
    private boolean moviesLoaded = false;
    private final HashMap<String, Bitmap> posterCache =
            new HashMap<String, Bitmap>();
    private LinearLayout avisosListBox;
    private TextView avisosEmptyView;
    private TextView avisosCountView;
    private boolean avisosLoaded = false;

    private TextView dot4View;

    // Reproductor de música (v2), streaming desde el puente.
    private TextView musicTrackView;
    private TextView musicErrorView;
    private int musicGeneration = 0;
    private TextView musicTimeView;
    private SeekBar musicSeek;
    private Button musicPlayButton;
    private MediaPlayer musicPlayer;
    private boolean musicSeeking = false;
    private boolean musicPreparing = false;
    private int musicIndex = -1;
    private final ArrayList<String> musicFiles = new ArrayList<String>();
    private final ArrayList<String> musicNames = new ArrayList<String>();
    // Portada de la pista (v8.3): jpg/png junto al mp3 en musica/,
    // servida por GET /cover del puente; "" = sin portada.
    private final ArrayList<String> musicCovers = new ArrayList<String>();
    private PosterView musicCoverView;
    private int musicCoverGeneration = 0;
    private final HashMap<String, Bitmap> coverCache =
            new HashMap<String, Bitmap>();

    // Reproductor de videos (v1.1), capa sobre la cara.
    private FrameLayout playerOverlay;
    private VideoView videoView;
    private TextView videoTitleView;
    private TextView videoTimeView;
    private TextView videoErrorView;
    private LinearLayout videoErrorBox;
    private SeekBar videoSeek;
    private Button playPauseButton;
    private boolean videoSeeking = false;
    private boolean playerOpen = false;
    // Seguir viendo (v8.4): posición guardada en prefs por archivo
    // de biblioteca; al reproducir se reanuda desde ahí.
    private String currentVideoFile;
    private boolean currentVideoIsMovie = false;
    private int pendingSeekMs = 0;
    private int videoSaveCounter = 0;
    private static final Pattern VIDEO_MARKER =
            Pattern.compile("\\[\\[video:([^\\]]+)\\]\\]");

    private final Handler ui = new Handler();
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private PowerManager.WakeLock wakeLock;

    // Modo ambiente + temporizador (v7.4)
    private FrameLayout ambientOverlay;
    private ImageView ambientImageA;
    private ImageView ambientImageB;
    private View ambientVeil;
    private boolean ambientFrontA = true;
    private TextView ambientGreetView;
    private TextView ambientClockView;
    private TextView ambientDateView;
    private TextView ambientWeatherView;
    private TextView ambientTimerView;
    private LinearLayout ambientMusicCard;
    private TextView ambientMusicTitleView;
    private TextView ambientMusicArtistView;
    private View ambientMusicProgressFill;
    private View ambientMusicProgressRest;
    private TextView ambientDoneView;
    private Button ambientStopButton;
    private boolean ambientActive = false;
    private Bitmap ambientBitmap;
    // Trabajos periódicos con nombre para cancelarlos de verdad
    // en ambiente y reactivarlos al tocar (v9.7).
    private Runnable clockRunnable;
    private Runnable orbRunnable;
    private Runnable musicProgressRunnable;
    private Runnable panelRefreshRunnable;
    private Runnable dashboardRefreshRunnable;
    private Runnable weatherRefreshRunnable;
    private String lastAmbientClockText = "";
    private Button timerButton;
    private long timerEndAt = 0;
    private int timerMinutes = 0;
    private boolean timerDone = false;
    private Ringtone timerRingtone;
    private TextView timerDialogStatus;
    private Button timerDialogCancel;
    private static final int AMBIENT_IDLE_DEFAULT_MINUTES = 3;

    private volatile boolean recording = false;
    private AudioRecord recorder;
    private ByteArrayOutputStream pcmBuffer;
    private volatile int pollGeneration = 0;
    private String pendingReplyId = "";

    // ---------- utilidades de UI ----------

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private int shade(int color, float factor, int alpha) {
        int r = Math.min(255, (int) (Color.red(color) * factor));
        int g = Math.min(255, (int) (Color.green(color) * factor));
        int b = Math.min(255, (int) (Color.blue(color) * factor));
        return Color.argb(alpha, r, g, b);
    }

    /**
     * Kit Monolith (v5): monocromo blanco/gris/negro. Tarjetas gris
     * muy oscuro redondeadas con borde fino #2A2A2A sobre negro casi
     * puro. tint opaco = píldora sólida (blanca primaria o roja solo
     * en vivo); tint translúcido = chip/outline gris; tint 0 = tarjeta.
     */
    private class GlassDrawable extends Drawable {
        private final boolean bright;
        private final int radiusDp;
        private final int tint;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        GlassDrawable(boolean bright, int radiusDp, int tint) {
            this.bright = bright;
            this.radiusDp = radiusDp;
            this.tint = tint;
        }

        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float r = dp(radiusDp);
            RectF rect = new RectF(b.left, b.top, b.right, b.bottom);
            paint.setStyle(Paint.Style.FILL);
            if (tint != 0 && Color.alpha(tint) >= 250) {
                paint.setColor(tint);
            } else if (tint != 0) {
                paint.setColor(CHIP);
            } else {
                paint.setColor(bright ? CARD_BRIGHT : CARD);
            }
            canvas.drawRoundRect(rect, r, r, paint);
            // v6 dot widgets: tarjetas carbón sin borde sobre negro.
        }

        public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        public int getOpacity() {
            return android.graphics.PixelFormat.OPAQUE;
        }
    }

    private Drawable glassDrawable(boolean bright) {
        return new GlassDrawable(bright, 22, 0);
    }

    /** Barrita de búsqueda (v7.6): pill carbón con borde fino. */
    private class SearchBarDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            RectF rect = new RectF(b.left + dp(1), b.top + dp(1),
                    b.right - dp(1), b.bottom - dp(1));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(232, 23, 23, 23));
            canvas.drawRoundRect(rect, dp(36), dp(36), paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(Color.rgb(58, 58, 64));
            canvas.drawRoundRect(rect, dp(36), dp(36), paint);
        }
        public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Widget dot (v6): tarjeta carbón redondeada sin borde con trama
     *  de puntos apagados detrás, estilo Nothing. */
    private class DotWidgetDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float r = dp(26);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(198, 17, 17, 17));
            canvas.drawRoundRect(new RectF(b.left, b.top, b.right, b.bottom),
                    r, r, paint);
            paint.setColor(Color.argb(70, 255, 255, 255)); // puntos apagados
            float step = dp(15);
            float dotR = Math.max(1.2f, dp(1) * 1.4f);
            canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(new RectF(b.left, b.top, b.right, b.bottom),
                    r, r, android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            for (float y = b.top + step; y < b.bottom; y += step) {
                for (float x = b.left + step; x < b.right; x += step) {
                    canvas.drawCircle(x, y, dotR, paint);
                }
            }
            canvas.restore();
        }
        public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    /** Fondo del panel de clima v9.5: negro casi puro, grano de
     *  puntos muy tenue y borde fino, como la tarjeta de domingo. */
    private class SundayWeatherDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            float r = dp(26);
            RectF rect = new RectF(b.left, b.top, b.right, b.bottom);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(238, 5, 5, 5));
            canvas.drawRoundRect(rect, r, r, paint);
            canvas.save();
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(rect, r, r, android.graphics.Path.Direction.CW);
            canvas.clipPath(clip);
            paint.setColor(Color.argb(34, 255, 255, 255));
            float step = dp(23);
            float dotR = Math.max(1f, dp(1));
            int row = 0;
            for (float y = b.top + dp(9); y < b.bottom; y += step, row++) {
                float offset = (row % 2 == 0) ? 0 : step / 2f;
                for (float x = b.left + dp(10) + offset; x < b.right; x += step) {
                    canvas.drawCircle(x, y, dotR, paint);
                }
            }
            canvas.restore();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(Color.rgb(42, 42, 42));
            canvas.drawRoundRect(rect, r, r, paint);
        }
        public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        public void setColorFilter(android.graphics.ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** Sol de anillos de puntos con centro rojo (v9.5). De noche
     *  los anillos bajan a gris; con lluvia/tormenta se apagan más. */
    private class WeatherSunView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean day = true;
        private int code = 0;

        WeatherSunView(Context c) { super(c); }

        void setWeather(boolean isDay, int weatherCode) {
            day = isDay;
            code = weatherCode;
            invalidate();
        }

        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float maxR = Math.min(getWidth(), getHeight()) / 2f - dp(4);
            if (maxR <= dp(12)) return;
            boolean wet = code >= 51;
            int ringColor = wet ? Color.rgb(105, 105, 112)
                    : day ? Color.WHITE : Color.rgb(150, 150, 158);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ringColor);
            float[] rings = {0.30f, 0.52f, 0.74f, 0.96f};
            for (int r = 0; r < rings.length; r++) {
                float radius = maxR * rings[r];
                int dots = 12 + r * 10;
                float dotR = Math.max(1.4f, dp(2));
                for (int i = 0; i < dots; i++) {
                    double a = (Math.PI * 2.0 * i) / dots;
                    canvas.drawCircle(cx + (float) Math.cos(a) * radius,
                            cy + (float) Math.sin(a) * radius, dotR, paint);
                }
            }
            paint.setColor(RED);
            canvas.drawCircle(cx, cy, Math.max(dp(5), maxR * 0.13f), paint);
        }
    }


    /** Icono DOT: puntos blancos con acento rojo, dibujado en
     *  código (sin bitmaps ni logos). Patrones 11x11 por nombre:
     *  browser, muse, download, folder, github, play, bridge, app. */
    private class DotIconView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String[] pattern;

        DotIconView(Context c, String icon) {
            super(c);
            pattern = dotPattern(icon);
        }

        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int rows = pattern.length;
            int cols = pattern[0].length();
            float cell = Math.min(getWidth() / (float) cols,
                    getHeight() / (float) rows);
            float ox = (getWidth() - cell * cols) / 2f;
            float oy = (getHeight() - cell * rows) / 2f;
            paint.setStyle(Paint.Style.FILL);
            for (int y = 0; y < rows; y++) {
                for (int x = 0; x < cols && x < pattern[y].length(); x++) {
                    char ch = pattern[y].charAt(x);
                    if (ch == ' ') continue;
                    paint.setColor(ch == 'R' ? RED : Color.WHITE);
                    canvas.drawCircle(ox + (x + 0.5f) * cell,
                            oy + (y + 0.5f) * cell,
                            Math.max(1.2f, cell * 0.30f), paint);
                }
            }
        }
    }

    private static String[] dotPattern(String icon) {
        if ("muse".equals(icon)) return new String[] {
            "   .....   ",
            " ..     .. ",
            " .  ...  . ",
            ".  .   .  .",
            ". .  R  . .",
            ". .     . .",
            ". .  R  . .",
            ".  .   .  .",
            " .  ...  . ",
            " ..     .. ",
            "   .....   ",
        };
        if ("download".equals(icon)) return new String[] {
            "     .     ",
            "     .     ",
            "     .     ",
            "     .     ",
            "  .  .  .  ",
            "   . . .   ",
            "    ...    ",
            "     R     ",
            "           ",
            ".         .",
            "...........",
        };
        if ("folder".equals(icon)) return new String[] {
            "           ",
            " ....      ",
            ".    ..... ",
            ".         .",
            ".         .",
            ".    R    .",
            ".         .",
            ".         .",
            "...........",
            "           ",
            "           ",
        };
        if ("github".equals(icon)) return new String[] {
            " .       . ",
            " ..     .. ",
            "  .......  ",
            " .       . ",
            ".  R   R  .",
            ".         .",
            " .  ...  . ",
            "  .     .  ",
            "   .. ..   ",
            "    . .    ",
            "    R R    ",
        };
        if ("play".equals(icon)) return new String[] {
            "   ....... ",
            " .         ",
            ".   .      ",
            ".   ..     ",
            ".   ... R  ",
            ".   ....   ",
            ".   ...    ",
            ".   ..     ",
            ".   .      ",
            " .         ",
            "   ....... ",
        };
        if ("bridge".equals(icon)) return new String[] {
            "           ",
            "    ...    ",
            "  ..   ..  ",
            " .       . ",
            ".         .",
            ".    R    .",
            "...........",
            ". .     . .",
            ". .     . .",
            ". .     . .",
            "...........",
        };
        if ("app".equals(icon)) return new String[] {
            "           ",
            " .... .... ",
            ".    .    .",
            ".  R .    .",
            ".    .    .",
            " .... .... ",
            " .... .... ",
            ".    .    .",
            ".    .  R .",
            ".    .    .",
            " .... .... ",
        };
        // browser (default): anillo de puntos con centro rojo
        return new String[] {
            "   .....   ",
            " ..     .. ",
            " .       . ",
            ".    .    .",
            ".    .    .",
            ". .. R .. .",
            ".    .    .",
            ".    .    .",
            " .       . ",
            " ..     .. ",
            "   .....   ",
        };
    }

    private void loadFonts() {
        try {
            spaceMono = Typeface.createFromAsset(getAssets(),
                    "fonts/SpaceMono-Regular.ttf");
        } catch (Exception e) { spaceMono = Typeface.MONOSPACE; }
        try {
            spaceMonoBold = Typeface.createFromAsset(getAssets(),
                    "fonts/SpaceMono-Bold.ttf");
        } catch (Exception e) { spaceMonoBold = spaceMono; }
        try {
            dotFont = Typeface.createFromAsset(getAssets(),
                    "fonts/DotGothic16-Regular.ttf");
        } catch (Exception e) { dotFont = spaceMonoBold; }
    }

    private Typeface dot() { return dotFont != null ? dotFont : spaceMonoBold; }

    private LinearLayout card(int color) {
        // Tarjeta Monolith: gris muy oscuro, radio 22, borde fino.
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundDrawable(glassDrawable(false));
        l.setPadding(dp(24), dp(20), dp(24), dp(20));
        return l;
    }

    private Typeface light() {
        return spaceMono != null ? spaceMono : Typeface.MONOSPACE;
    }

    private Typeface medium() {
        return spaceMonoBold != null ? spaceMonoBold : Typeface.MONOSPACE;
    }

    private String tracked(String text) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (i > 0) b.append('\u2009');
            b.append(text.charAt(i));
        }
        return b.toString();
    }

    private TextView label(String text, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTypeface(medium());
        return t;
    }

    private TextView bigText(int sp, int color) {
        TextView t = new TextView(this);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(light());
        t.setLineSpacing(0, 1.25f);
        return t;
    }

    private Button bigButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        b.setTypeface(medium());
        b.setAllCaps(false);
        b.setBackgroundDrawable(new GlassDrawable(false, 28, bg));
        b.setPadding(dp(26), dp(10), dp(26), dp(10));
        b.setMinHeight(dp(54));
        return b;
    }

    private SeekBar thinSeekBar() {
        SeekBar bar = new SeekBar(this);
        GradientDrawable track = new GradientDrawable();
        track.setColor(DIVIDER);
        track.setCornerRadius(dp(2));
        GradientDrawable fill = new GradientDrawable();
        fill.setColor(Color.WHITE);
        fill.setCornerRadius(dp(2));
        LayerDrawable layers = new LayerDrawable(new Drawable[] {
                track,
                new ClipDrawable(fill, Gravity.LEFT,
                        ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        bar.setProgressDrawable(layers);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(Color.WHITE);
        thumb.setSize(dp(16), dp(16));
        bar.setThumb(thumb);
        bar.setThumbOffset(dp(8));
        bar.setPadding(dp(8), dp(10), dp(8), dp(10));
        return bar;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(DIVIDER);
        return v;
    }

    private TextView listRow(String text) {
        TextView t = bigText(18, Color.WHITE);
        t.setText(text);
        t.setSingleLine(true);
        t.setPadding(dp(4), dp(14), dp(4), dp(14));
        t.setClickable(true);
        return t;
    }

    private LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    private LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p,
                                              int l, int t, int r, int b) {
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    // ---------- orbe monocromo Monolith ----------

    private class OrbView extends View {
        int state = STATE_IDLE;
        float level = 0f;
        float phase = 0f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        OrbView(Context c) { super(c); }

        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float base = Math.min(getWidth(), getHeight()) / 2f - dp(8);
            float breathe = 1f + 0.02f * (float) Math.sin(phase * 0.12f);
            if (state == STATE_LISTENING) breathe += 0.12f * level;
            float r = base * 0.78f * breathe;

            // Halo gris suave, crece con la voz.
            paint.setStyle(Paint.Style.FILL);
            int haloAlpha = state == STATE_LISTENING
                    ? 26 + (int) (54 * level)
                    : state == STATE_THINKING ? 30 : 16;
            paint.setColor(Color.argb(haloAlpha, 255, 255, 255));
            canvas.drawCircle(cx, cy, r * 1.28f, paint);

            // Anillo fino blanco.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(state == STATE_IDLE
                    ? Color.rgb(85, 85, 85) : Color.WHITE);
            canvas.drawCircle(cx, cy, r, paint);

            // Arco: blanco al pensar; rojo solo en vivo al escuchar.
            if (state != STATE_IDLE) {
                paint.setStrokeWidth(dp(3));
                paint.setColor(state == STATE_LISTENING
                        ? ACCENT : Color.WHITE);
                RectF oval = new RectF(cx - r, cy - r, cx + r, cy + r);
                float sweep = state == STATE_LISTENING
                        ? 40f + 260f * level : 90f;
                canvas.drawArc(oval, phase - 90f, sweep, false, paint);
            }

            // Punto central: blanco; rojo solo grabando.
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(state == STATE_LISTENING
                    ? ACCENT : Color.WHITE);
            float dot = dp(5) * (state == STATE_LISTENING
                    ? 1f + level : 1f);
            canvas.drawCircle(cx, cy, dot, paint);
        }
    }

    // ---------- ciclo de vida ----------

    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wakeLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK, "dotdashboard:dashboard");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire();
        } catch (Exception ignored) { }

        loadFonts();
        buildUi();
        initTts();
        startClock();
        startOrbAnimation();
        updateStatus();
        startDashboardRefresh();
        restoreTimer();
        resetIdleTimer();
    }

    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN && !ambientActive) {
            resetIdleTimer();
        }
        return super.dispatchTouchEvent(ev);
    }

    protected void onPause() {
        super.onPause();
        if (retroPlaying) stopRetroPlayback();
        if (playerOpen && videoView != null) {
            saveVideoPosition(true);
            if (videoView.isPlaying()) {
                videoView.pause();
                playPauseButton.setText("▶  Reproducir");
            }
        }
    }

    public void onBackPressed() {
        if (ambientActive) exitAmbient();
        else if (playerOpen) closePlayer();
        else super.onBackPressed();
    }

    protected void onDestroy() {
        playerOpen = false;
        if (retroVideo != null) retroVideo.stopPlayback();
        if (videoView != null) videoView.stopPlayback();
        stopRecording(false);
        pollGeneration++;
        stopTimerAlarm();
        ui.removeCallbacksAndMessages(null);
        if (tts != null) { tts.stop(); tts.shutdown(); }
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        super.onDestroy();
    }

    // ---------- dashboard v5 (kit Monolith monocromo) ----------

    private TextView sectionTitle(String text) {
        TextView t = bigText(15, GRAY);
        t.setText(text);
        t.setTypeface(medium());
        t.setShadowLayer(0, 0, 0, 0);
        return t;
    }

    private void flashCard(final LinearLayout cardView) {
        if (cardView == null) return;
        cardView.setBackgroundDrawable(glassDrawable(true));
        ui.postDelayed(new Runnable() {
            public void run() {
                cardView.setBackgroundDrawable(glassDrawable(false));
            }
        }, 900);
    }

    private Button ghostButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.argb(220, 255, 255, 255));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(medium());
        b.setAllCaps(false);
        b.setBackgroundDrawable(new GlassDrawable(false, 28,
                Color.argb(46, 255, 255, 255)));
        b.setPadding(dp(18), dp(6), dp(18), dp(6));
        b.setMinHeight(dp(44));
        return b;
    }

    private Button circleButton(String text, int sp) {
        Button b = ghostButton(text);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        b.setPadding(0, 0, 0, dp(2));
        b.setMinHeight(dp(58));
        b.setMinWidth(dp(58));
        return b;
    }

    /**
     * Contenedor de páginas con slide horizontal. Roba el gesto
     * cuando el arrastre es claramente horizontal, con umbral
     * bajo y swipe de borde; en Películas solo un swipe fuerte
     * cambia de página para no pelear con las filas. Al soltar
     * decide por distancia o velocidad.
     */
    private class PagerLayout extends FrameLayout {
        private float downX;
        private float downY;
        private float lastX;
        private long lastTime;
        private float velocityX;
        private boolean dragging = false;

        PagerLayout(Context context) { super(context); }

        public boolean onInterceptTouchEvent(MotionEvent e) {
            if (playerOpen || ambientActive) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    lastX = downX;
                    lastTime = e.getEventTime();
                    velocityX = 0f;
                    dragging = false;
                    break;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - downX;
                    float dy = e.getY() - downY;
                    boolean edge = downX < dp(64)
                            || downX > getWidth() - dp(64);
                    boolean moviesRow = currentPage == 1
                            && downY > dp(52) && !edge;
                    // En Películas un arrastre normal scrollea las
                    // tarjetas; un swipe fuerte o desde el borde sí
                    // cambia de página. En el resto el gesto es
                    // sensible: antes pedía 48dp y el doble que el
                    // vertical, y se sentía que no jalaba.
                    int threshold = edge ? dp(20)
                            : moviesRow ? dp(84) : dp(28);
                    float ratio = moviesRow ? 2.5f : 1.5f;
                    if (Math.abs(dx) > threshold
                            && Math.abs(dx) > Math.abs(dy) * ratio) {
                        dragging = true;
                        lastX = e.getX();
                        lastTime = e.getEventTime();
                        velocityX = 0f;
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    break;
            }
            return false;
        }

        public boolean onTouchEvent(MotionEvent e) {
            if (!dragging) return super.onTouchEvent(e);
            int w = getWidth();
            if (w <= 0) return true;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getX() - downX;
                    long dt = Math.max(1L, e.getEventTime() - lastTime);
                    float instant = (e.getX() - lastX) / (float) dt;
                    velocityX = velocityX * 0.7f + instant * 0.3f;
                    lastX = e.getX();
                    lastTime = e.getEventTime();
                    // Freno en los extremos: primera y última página.
                    if ((currentPage == 0 && dx > 0)
                            || (currentPage == 3 && dx < 0)) {
                        dx = dx / 3f;
                    }
                    positionPages(dx);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float total = e.getX() - downX;
                    dragging = false;
                    int target = currentPage;
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                        boolean next = total < -dp(56)
                                || (total < -dp(28) && velocityX < -0.35f);
                        boolean prev = total > dp(56)
                                || (total > dp(28) && velocityX > 0.35f);
                        if (next && currentPage < 3) {
                            target = currentPage + 1;
                        } else if (prev && currentPage > 0) {
                            target = currentPage - 1;
                        }
                    }
                    goToPage(target, true);
                    break;
            }
            return true;
        }

        private void positionPages(float dx) {
            int w = getWidth();
            float base = -currentPage * w;
            page1.setTranslationX(base + dx);
            pageMovies.setTranslationX(base + w + dx);
            if (pageRetro != null) {
                pageRetro.setTranslationX(base + 2 * w + dx);
            }
            pageAvisos.setTranslationX(base + 3 * w + dx);
        }
    }

    private void goToPage(int page, boolean animate) {
        currentPage = Math.max(0, Math.min(3, page));
        int w = pager != null ? pager.getWidth() : 0;
        if (w > 0) {
            float x1 = -currentPage * w;
            float x2 = (1 - currentPage) * w;
            float x3 = (2 - currentPage) * w;
            float x4 = (3 - currentPage) * w;
            if (animate) {
                page1.animate().translationX(x1).setDuration(260).start();
                pageMovies.animate().translationX(x2).setDuration(260).start();
                if (pageRetro != null) {
                    pageRetro.animate().translationX(x3)
                            .setDuration(260).start();
                }
                pageAvisos.animate().translationX(x4).setDuration(260).start();
            } else {
                page1.setTranslationX(x1);
                pageMovies.setTranslationX(x2);
                if (pageRetro != null) pageRetro.setTranslationX(x3);
                pageAvisos.setTranslationX(x4);
            }
        }
        updateDots();
        if (currentPage == 1) fetchPeliculas();
        if (currentPage != 2 && retroPlaying) stopRetroPlayback();
        if (currentPage == 2) {
            fetchRetroGuia(false);
            JSONObject canal = retroCanalAt(retroSelected);
            if (retroPower && !retroPlaying
                    && canal.optInt("capitulos", 0) > 0
                    && canal.optJSONObject("al_aire") != null) {
                tuneRetro(retroSelected);
            } else {
                updateRetroPlaceholder();
            }
        }
        if (currentPage == 3) fetchAvisos();
        resetIdleTimer();
    }

    private void updateDots() {
        if (dot1View == null) return;
        dot1View.setTextColor(currentPage == 0 ? RED : GRAY);
        dot2View.setTextColor(currentPage == 1 ? RED : GRAY);
        if (dot3View != null) {
            dot3View.setTextColor(currentPage == 2 ? RED : GRAY);
        }
        if (dot4View != null) {
            dot4View.setTextColor(currentPage == 3 ? RED : GRAY);
        }
    }

    /** Portada con esquinas redondeadas (recorte en onDraw, KitKat). */
    private class PosterView extends ImageView {
        private final int radiusDp;
        PosterView(Context c) { this(c, 28); }
        PosterView(Context c, int radiusDp) {
            super(c);
            this.radiusDp = radiusDp;
        }
        protected void onDraw(Canvas canvas) {
            Path clip = new Path();
            clip.addRoundRect(new RectF(0, 0, getWidth(), getHeight()),
                    dp(radiusDp), dp(radiusDp), Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            super.onDraw(canvas);
            canvas.restore();
        }
    }

    /**
     * Página 2: Películas (biblioteca local) con el estilo
     * catálogo que gustó de la página online (v9.2): filas
     * deslizable tipo streaming, portada protagonista
     * 190x285 con esquinas redondeadas, título y meta debajo.
     * Sin datos remotos: todo sale de peliculas/ en la PC.
     * ▶ reproduce (reanuda si quedó a medias) y ↓ descarga o
     * borra la copia local en la tablet.
     */
    private LinearLayout buildMoviesPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), 0, dp(6), 0);
        TextView title = bigText(28, Color.WHITE);
        title.setTypeface(medium());
        title.setText("Películas");
        header.addView(title);
        movieCountView = bigText(14, GRAY);
        movieCountView.setGravity(Gravity.RIGHT);
        movieCountView.setSingleLine(true);
        header.addView(movieCountView, margins(lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f), 16, 0, 12, 0));
        Button refresh = ghostButton("↻  Actualizar");
        refresh.setMinHeight(dp(44));
        refresh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        refresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { fetchPeliculas(); }
        });
        header.addView(refresh, lp(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(44), 0f));
        page.addView(header, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44), 0f),
                0, 0, 0, 8));

        FrameLayout stage = new FrameLayout(this);
        movieScroll = new ScrollView(this);
        movieScroll.setVerticalScrollBarEnabled(false);
        movieScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        movieScroll.setFillViewport(true);
        movieRowsBox = new LinearLayout(this);
        movieRowsBox.setOrientation(LinearLayout.VERTICAL);
        movieRowsBox.setPadding(dp(2), dp(2), dp(2), dp(24));
        movieScroll.addView(movieRowsBox, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        stage.addView(movieScroll, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        movieEmptyView = bigText(23, Color.argb(220, 255, 255, 255));
        movieEmptyView.setGravity(Gravity.CENTER);
        movieEmptyView.setText("Sin películas todavía · pásame una "
                + "y aparece aquí con su portada");
        FrameLayout.LayoutParams emptyLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        emptyLp.setMargins(dp(90), 0, dp(90), 0);
        stage.addView(movieEmptyView, emptyLp);
        page.addView(stage, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(dp(8), 0, dp(8), 0);
        TextView hint = bigText(14, GRAY);
        hint.setText("Desliza las tarjetas · ▶ reproduce");
        strip.addView(hint, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(strip, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(30), 0f));

        renderMovies();
        return page;
    }

    /** Título limpio: fuera prefijos [..] y sufijos [720P][HD]. */
    private String cleanMovieTitle(String raw, String file) {
        String name = raw != null && raw.trim().length() > 0
                ? raw.trim() : prettyVideoName(file);
        name = name.replaceAll("^\\[[^\\]]*\\]\\s*", "");
        name = name.replaceAll("\\s*\\[[^\\]]*\\]\\s*$", "");
        name = name.replaceAll("\\s*\\[[^\\]]*\\]\\s*$", "");
        name = name.replace('_', ' ').trim();
        return name.length() > 0 ? name : prettyVideoName(file);
    }

    private void renderMovies() {
        if (movieRowsBox == null) return;
        // Fuera botones de descarga de tarjetas viejas del registro.
        for (ArrayList<Button> list : downloadButtons.values()) {
            for (int i = list.size() - 1; i >= 0; i--) {
                if ("movie-card".equals(list.get(i).getTag())) {
                    list.remove(i);
                }
            }
        }
        movieRowsBox.removeAllViews();
        int count = lastMovies != null ? lastMovies.length() : 0;
        if (movieCountView != null) {
            movieCountView.setText(count == 0 ? ""
                    : count == 1 ? "1 película" : count + " películas");
        }
        movieEmptyView.setVisibility(count == 0
                ? View.VISIBLE : View.GONE);
        movieScroll.setVisibility(count == 0
                ? View.GONE : View.VISIBLE);
        if (count == 0) return;
        // Filas tipo streaming: primero lo que quedó a medias,
        // después toda la biblioteca.
        ArrayList<JSONObject> seguir = new ArrayList<JSONObject>();
        ArrayList<JSONObject> todas = new ArrayList<JSONObject>();
        for (int i = 0; i < count; i++) {
            JSONObject m = lastMovies.optJSONObject(i);
            if (m == null) continue;
            todas.add(m);
            if (savedMoviePosition(m.optString("file", "")) > 60000) {
                seguir.add(m);
            }
        }
        if (!seguir.isEmpty()) addMovieRow("Seguir viendo", seguir);
        addMovieRow("Tu biblioteca", todas);
    }

    private void addMovieRow(String titulo,
                             ArrayList<JSONObject> items) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        TextView label = bigText(21, Color.WHITE);
        label.setTypeface(medium());
        label.setText(titulo);
        section.addView(label, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 6, 0, 8));
        HorizontalScrollView rowScroll = new HorizontalScrollView(this);
        rowScroll.setHorizontalScrollBarEnabled(false);
        rowScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(2), dp(2), dp(2), dp(2));
        for (int i = 0; i < items.size(); i++) {
            row.addView(movieCard(items.get(i)), margins(lp(
                    dp(MOVIE_CARD_W_DP),
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                    0, 0, 16, 0));
        }
        rowScroll.addView(row, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.WRAP_CONTENT,
                HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        section.addView(rowScroll, lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
        movieRowsBox.addView(section, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 0, 14));
    }

    /** Tarjeta catálogo: portada 190x285, ▶ circular y ↓ sobre
     *  la portada, título y meta debajo (estilo online, v9.2). */
    private LinearLayout movieCard(final JSONObject m) {
        final String file = m.optString("file", "");
        final String title = cleanMovieTitle(
                m.optString("name", ""), file);
        String desc = m.optString("descripcion", "").trim();
        String genre = "Película";
        String synopsis = desc;
        int sep = desc.indexOf('·');
        if (sep > 0) {
            genre = desc.substring(0, sep).trim();
            synopsis = desc.substring(sep + 1).trim();
            int sep2 = synopsis.indexOf('·');
            if (sep2 > 0 && synopsis.substring(0, sep2).trim()
                    .matches("\\d{4}")) {
                synopsis = synopsis.substring(sep2 + 1).trim();
            }
            if (genre.length() == 0) genre = "Película";
        }
        final int savedPos = savedMoviePosition(file);

        LinearLayout cardView = new LinearLayout(this);
        cardView.setOrientation(LinearLayout.VERTICAL);
        cardView.setClickable(true);
        cardView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { playVideo(file, title, true); }
        });

        FrameLayout posterBox = new FrameLayout(this);
        posterBox.setBackgroundDrawable(new GlassDrawable(false, 18,
                Color.rgb(23, 23, 23)));
        TextView dotTitle = bigText(21, Color.WHITE);
        dotTitle.setTypeface(dot());
        dotTitle.setGravity(Gravity.CENTER);
        dotTitle.setText(title);
        FrameLayout.LayoutParams dtLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        dtLp.setMargins(dp(16), 0, dp(16), 0);
        posterBox.addView(dotTitle, dtLp);
        PosterView poster = new PosterView(this, 18);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        posterBox.addView(poster, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        String posterFile = m.optString("poster", "");
        if (posterFile.length() > 0) loadPoster(posterFile, poster);

        if (savedPos > 60000) {
            TextView chipView = bigText(12, Color.WHITE);
            chipView.setTypeface(medium());
            chipView.setSingleLine(true);
            chipView.setText("▶ Seguir viendo · " + formatTime(savedPos));
            chipView.setBackgroundDrawable(new GlassDrawable(false, 14,
                    Color.argb(205, 10, 10, 10)));
            chipView.setPadding(dp(10), dp(4), dp(10), dp(4));
            FrameLayout.LayoutParams chipLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT);
            chipLp.setMargins(dp(8), dp(8), 0, 0);
            posterBox.addView(chipView, chipLp);
        }

        final Button dl = ghostButton("");
        dl.setTag("movie-card");
        dl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dl.setSingleLine(true);
        dl.setMinHeight(dp(40));
        dl.setMinWidth(dp(52));
        dl.setPadding(dp(12), dp(4), dp(12), dp(4));
        dl.setBackgroundDrawable(new GlassDrawable(false, 16,
                Color.argb(205, 10, 10, 10)));
        if (downloading.containsKey(file)) {
            dl.setText("↓ …");
        } else if (isDownloaded(file)) {
            dl.setText("✓");
        } else {
            dl.setText("↓");
        }
        registerDownloadButton(file, dl);
        dl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (downloading.containsKey(file)) return;
                if (isDownloaded(file)) {
                    confirmDeleteDownload(file, title);
                } else {
                    downloadVideo(file, title, true);
                }
            }
        });
        FrameLayout.LayoutParams dlLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, dp(40),
                Gravity.BOTTOM | Gravity.LEFT);
        dlLp.setMargins(dp(8), 0, 0, dp(8));
        posterBox.addView(dl, dlLp);

        Button play = new Button(this);
        play.setText("▶");
        play.setTextColor(Color.BLACK);
        play.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        play.setTypeface(medium());
        play.setAllCaps(false);
        play.setPadding(dp(2), 0, 0, dp(2));
        play.setMinWidth(dp(52));
        play.setMinHeight(dp(52));
        GradientDrawable playBg = new GradientDrawable();
        playBg.setShape(GradientDrawable.OVAL);
        playBg.setColor(Color.WHITE);
        play.setBackgroundDrawable(playBg);
        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { playVideo(file, title, true); }
        });
        FrameLayout.LayoutParams playLp = new FrameLayout.LayoutParams(
                dp(52), dp(52), Gravity.BOTTOM | Gravity.RIGHT);
        playLp.setMargins(0, 0, dp(8), dp(8));
        posterBox.addView(play, playLp);

        cardView.addView(posterBox, lp(dp(MOVIE_CARD_W_DP),
                dp(MOVIE_CARD_H_DP), 0f));

        TextView titleView = bigText(15, Color.WHITE);
        titleView.setTypeface(medium());
        titleView.setMaxLines(2);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleView.setText(title);
        cardView.addView(titleView, margins(lp(dp(MOVIE_CARD_W_DP),
                dp(42), 0f), 2, 7, 2, 0));
        String meta = genre;
        if (synopsis.length() > 0 && !synopsis.equals(desc)) {
            meta = genre + " · " + synopsis;
        } else if (synopsis.length() > 0 && sep <= 0) {
            meta = synopsis;
        }
        if (meta.length() > 0) {
            TextView metaView = bigText(12, GRAY);
            metaView.setMaxLines(2);
            metaView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            metaView.setText(meta);
            cardView.addView(metaView, margins(lp(dp(MOVIE_CARD_W_DP),
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 2, 1, 2, 0));
        }
        return cardView;
    }

    private void loadPoster(final String poster,
                            final ImageView target) {
        Bitmap cached = posterCache.get(poster);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] data = getBytes("/poster?file="
                            + URLEncoder.encode(poster, "UTF-8"));
                    final Bitmap bmp = decodeBounded(data, 190, 285);
                    if (bmp == null) return;
                    ui.post(new Runnable() {
                        public void run() {
                            if (posterCache.size() > 12) {
                                posterCache.clear();
                            }
                            posterCache.put(poster, bmp);
                            target.setImageBitmap(bmp);
                        }
                    });
                } catch (Exception ignored) {
                } catch (OutOfMemoryError ignored) { }
            }
        }).start();
    }

    private void fetchPeliculas() {
        fetchPeliculas(null);
    }

    /** Igual que fetchPeliculas, con aviso en hilo UI al terminar. */
    private void fetchPeliculas(final Runnable onDone) {
        if (ambientActive) {
            if (onDone != null) ui.post(onDone);
            return;
        }
        if (token().length() == 0) {
            if (onDone != null) ui.post(onDone);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/peliculas");
                    if (resp.has("error")) throw new Exception("peliculas");
                    final JSONArray movies = resp.optJSONArray("peliculas");
                    ui.post(new Runnable() {
                        public void run() {
                            lastMovies = movies;
                            moviesLoaded = true;
                            movieEmptyView.setText("Sin películas "
                                    + "todavía · pásame una y aparece "
                                    + "aquí con su portada");
                            renderMovies();
                            if (onDone != null) onDone.run();
                        }
                    });
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            if (!moviesLoaded) {
                                movieEmptyView.setText("Películas · sin "
                                        + "conexión con el puente");
                                renderMovies();
                            }
                            if (onDone != null) onDone.run();
                        }
                    });
                }
            }
        }).start();
    }

    /** Decodifica SIEMPRE acotado a maxW x maxH en
     *  RGB_565, con reintento a mitad si hay OOM. La versión
     *  anterior dejaba posters 500x750 ARGB completos
     *  (sample=1) y 30 en caché tumbaban la app. */
    private Bitmap decodeBounded(byte[] data, int maxW, int maxH) {
        if (data == null || data.length == 0) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            int sample = 1;
            while (bounds.outWidth / (sample * 2) >= maxW
                    && bounds.outHeight / (sample * 2) >= maxH) {
                sample *= 2;
            }
            for (int tries = 0; tries < 3; tries++) {
                try {
                    BitmapFactory.Options opts =
                            new BitmapFactory.Options();
                    opts.inSampleSize = sample;
                    opts.inPreferredConfig = Bitmap.Config.RGB_565;
                    Bitmap bmp = BitmapFactory.decodeByteArray(
                            data, 0, data.length, opts);
                    if (bmp == null) return null;
                    if (bmp.getWidth() > maxW * 3 / 2
                            || bmp.getHeight() > maxH * 3 / 2) {
                        float scale = Math.min(
                                (float) maxW / bmp.getWidth(),
                                (float) maxH / bmp.getHeight());
                        int nw = Math.max(1,
                                Math.round(bmp.getWidth() * scale));
                        int nh = Math.max(1,
                                Math.round(bmp.getHeight() * scale));
                        Bitmap scaled = Bitmap.createScaledBitmap(
                                bmp, nw, nh, true);
                        if (scaled != bmp) bmp.recycle();
                        return scaled;
                    }
                    return bmp;
                } catch (OutOfMemoryError e) {
                    sample *= 2;
                    posterCache.clear();
                    coverCache.clear();
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        } catch (OutOfMemoryError e) {
            return null;
        }
    }

    // ---------- Retro TV (v9.4): página 3 de 4 ----------
    // Un canal por serie propia (carpetas retro-tv/ en la PC,
    // canales en config.json) con programación continua:
    // al sintonizar se entra en el capítulo y segundo que tocaría
    // estar al aire. Guía solo texto, marco Trinitron dibujado con
    // Canvas ligero (sin bitmaps grandes), scanlines como overlay
    // de líneas y video embebido en la pantalla CRT. Sin logos ni
    // portadas: nada que repita los reinicios de la TV anterior.

    private LinearLayout pageRetro;
    private LinearLayout retroGuideBox;
    private TextView retroStatusView;
    private VideoView retroVideo;
    private CrtPlaceholderView retroPlaceholder;
    private StaticView retroStatic;
    private TextView retroOsdCh;
    private TextView retroOsdClock;
    private TextView retroOsdBottom;
    private LinearLayout retroScreenText;
    private TextView retroScreenTitle;
    private TextView retroScreenSub;
    private TextView retroPowerLed;
    private JSONArray retroCanales;
    private int retroSelected = 0;
    private boolean retroPower = true;
    private boolean retroPlaying = false;
    private boolean retroLoaded = false;
    private String retroCurrentArchivo = "";
    private int retroPendingSeekMs = 0;
    private volatile int retroGeneration = 0;
    private final Runnable retroOsdHide = new Runnable() {
        public void run() {
            if (retroOsdBottom != null) {
                retroOsdBottom.setVisibility(View.GONE);
            }
        }
    };

    /** Fondo CRT sin señal: atardecer retro dibujado, sin bitmap. */
    private class CrtPlaceholderView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean powered = true;
        CrtPlaceholderView(Context c) { super(c); }
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;
            if (!powered) {
                canvas.drawColor(Color.BLACK);
                return;
            }
            // Cielo en bandas (degradado barato, sin shader grande).
            int[] sky = {Color.rgb(10, 18, 48), Color.rgb(16, 32, 72),
                    Color.rgb(24, 48, 96), Color.rgb(38, 64, 110)};
            for (int i = 0; i < sky.length; i++) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(sky[i]);
                canvas.drawRect(0, h * i / (sky.length + 2), w,
                        h * (i + 1) / (sky.length + 2), paint);
            }
            paint.setColor(Color.rgb(8, 10, 24));
            canvas.drawRect(0, h * 4 / 6, w, h, paint);
            // Sol retro con franjas.
            float cx = w / 2f;
            float cy = h * 0.46f;
            float r = h * 0.26f;
            paint.setColor(Color.rgb(245, 197, 66));
            canvas.drawCircle(cx, cy, r, paint);
            paint.setColor(Color.rgb(24, 48, 96));
            for (int i = 0; i < 4; i++) {
                float y = cy + r * (0.15f + i * 0.22f);
                canvas.drawRect(cx - r, y, cx + r, y + dp(3 + i * 2), paint);
            }
            // Montañas.
            paint.setColor(Color.rgb(16, 20, 44));
            Path m = new Path();
            m.moveTo(0, h * 0.72f);
            m.lineTo(w * 0.22f, h * 0.48f);
            m.lineTo(w * 0.42f, h * 0.72f);
            m.lineTo(w * 0.58f, h * 0.52f);
            m.lineTo(w * 0.78f, h * 0.72f);
            m.lineTo(w, h * 0.56f);
            m.lineTo(w, h);
            m.lineTo(0, h);
            m.close();
            canvas.drawPath(m, paint);
            // Rejilla del piso.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(Color.argb(150, 255, 60, 60));
            for (int i = 0; i <= 10; i++) {
                float x = w * i / 10f;
                canvas.drawLine(cx + (x - cx) * 0.25f, h * 0.72f, x, h, paint);
            }
            paint.setColor(Color.argb(120, 80, 180, 255));
            for (int i = 1; i <= 4; i++) {
                float y = h * 0.72f + (h * 0.28f) * i / 4f;
                canvas.drawLine(0, y, w, y, paint);
            }
        }
    }

    /** Scanlines + rejilla RGB: overlay de líneas, sin bitmap. */
    private class ScanlinesView extends View {
        private final Paint paint = new Paint();
        ScanlinesView(Context c) { super(c); }
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            paint.setStrokeWidth(Math.max(1f, dp(1)));
            paint.setColor(Color.argb(46, 0, 0, 0));
            int step = Math.max(3, dp(3));
            for (int y = 0; y < h; y += step) {
                canvas.drawLine(0, y, w, y, paint);
            }
            int vstep = Math.max(6, dp(6));
            int[] rgb = {Color.argb(16, 255, 0, 0),
                    Color.argb(16, 0, 255, 0), Color.argb(16, 0, 0, 255)};
            for (int x = 0, i = 0; x < w; x += vstep, i++) {
                paint.setColor(rgb[i % 3]);
                canvas.drawLine(x, 0, x, h, paint);
            }
        }
    }

    /** Estática breve al cambiar de canal: rectángulos al azar. */
    private class StaticView extends View {
        private final Paint paint = new Paint();
        private final java.util.Random random = new java.util.Random();
        StaticView(Context c) { super(c); }
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            canvas.drawColor(Color.rgb(24, 24, 24));
            int cell = Math.max(6, dp(7));
            for (int y = 0; y < h; y += cell) {
                for (int x = 0; x < w; x += cell) {
                    int g = random.nextInt(200) + 30;
                    paint.setColor(Color.rgb(g, g, g));
                    canvas.drawRect(x, y, x + cell - 1, y + cell - 1, paint);
                }
            }
        }
    }

    /** Bocinas de la carcasa: rejilla de puntos dibujada. */
    private class SpeakerView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        SpeakerView(Context c) { super(c); }
        protected void onDraw(Canvas canvas) {
            paint.setColor(Color.rgb(70, 70, 74));
            int step = Math.max(8, dp(9));
            float r = Math.max(1.5f, dp(2));
            for (int y = step / 2; y < getHeight(); y += step) {
                for (int x = step / 2; x < getWidth(); x += step) {
                    canvas.drawCircle(x, y, r, paint);
                }
            }
        }
    }

    private Button retroButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(medium());
        b.setAllCaps(false);
        b.setBackgroundDrawable(new GlassDrawable(false, 18,
                Color.rgb(38, 38, 42)));
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        b.setMinHeight(dp(40));
        b.setMinWidth(dp(62));
        return b;
    }

    private LinearLayout buildRetroPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.HORIZONTAL);
        page.setPadding(dp(6), dp(4), dp(6), dp(4));

        // ---- Carcasa Trinitron plateada ----
        LinearLayout tv = new LinearLayout(this);
        tv.setOrientation(LinearLayout.VERTICAL);
        tv.setBackgroundDrawable(new GlassDrawable(false, 36,
                Color.rgb(178, 178, 182)));
        tv.setPadding(dp(20), dp(16), dp(20), dp(12));

        FrameLayout bezel = new FrameLayout(this);
        bezel.setBackgroundDrawable(new GlassDrawable(false, 28,
                Color.rgb(12, 12, 14)));
        bezel.setPadding(dp(14), dp(14), dp(14), dp(14));
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        retroPlaceholder = new CrtPlaceholderView(this);
        screen.addView(retroPlaceholder, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        retroVideo = new VideoView(this);
        retroVideo.setVisibility(View.GONE);
        screen.addView(retroVideo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        retroScreenText = new LinearLayout(this);
        retroScreenText.setOrientation(LinearLayout.VERTICAL);
        retroScreenText.setGravity(Gravity.CENTER);
        retroScreenTitle = bigText(38, Color.WHITE);
        retroScreenTitle.setTypeface(dot());
        retroScreenTitle.setGravity(Gravity.CENTER);
        retroScreenTitle.setShadowLayer(dp(3), 0, dp(2), Color.BLACK);
        retroScreenTitle.setText("RETRO TV");
        retroScreenText.addView(retroScreenTitle);
        retroScreenSub = bigText(16, Color.argb(230, 255, 255, 255));
        retroScreenSub.setGravity(Gravity.CENTER);
        retroScreenSub.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        retroScreenSub.setText("Elige un canal en la guía");
        retroScreenText.addView(retroScreenSub, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 6, 0, 0));
        screen.addView(retroScreenText, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        screen.addView(new ScanlinesView(this),
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
        retroStatic = new StaticView(this);
        retroStatic.setVisibility(View.GONE);
        screen.addView(retroStatic, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        // OSD: canal arriba a la izquierda, hora a la derecha,
        // barra inferior con lo que está al aire y volumen.
        retroOsdCh = bigText(26, Color.WHITE);
        retroOsdCh.setTypeface(dot());
        retroOsdCh.setBackgroundDrawable(new GlassDrawable(false, 10,
                Color.argb(190, 0, 0, 0)));
        retroOsdCh.setPadding(dp(14), dp(4), dp(14), dp(4));
        retroOsdCh.setText("CH 02");
        FrameLayout.LayoutParams chLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.LEFT);
        chLp.setMargins(dp(16), dp(14), 0, 0);
        screen.addView(retroOsdCh, chLp);
        retroOsdClock = bigText(22, Color.WHITE);
        retroOsdClock.setTypeface(dot());
        retroOsdClock.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        FrameLayout.LayoutParams clockLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.RIGHT);
        clockLp.setMargins(0, dp(16), dp(18), 0);
        screen.addView(retroOsdClock, clockLp);
        retroOsdBottom = bigText(15, Color.WHITE);
        retroOsdBottom.setSingleLine(true);
        retroOsdBottom.setBackgroundDrawable(new GlassDrawable(false, 12,
                Color.argb(195, 0, 0, 0)));
        retroOsdBottom.setPadding(dp(16), dp(8), dp(16), dp(8));
        retroOsdBottom.setVisibility(View.GONE);
        FrameLayout.LayoutParams bottomLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        bottomLp.setMargins(dp(18), 0, dp(18), dp(14));
        screen.addView(retroOsdBottom, bottomLp);
        bezel.addView(screen, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(424)));
        tv.addView(bezel, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));

        // Bocinas + marca.
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.addView(new SpeakerView(this),
                lp(dp(170), dp(40), 0f));
        TextView brand = bigText(17, Color.rgb(52, 52, 56));
        brand.setTypeface(medium());
        brand.setGravity(Gravity.CENTER);
        brand.setText("RETRO TV");
        brandRow.addView(brand, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        brandRow.addView(new SpeakerView(this),
                lp(dp(170), dp(40), 0f));
        tv.addView(brandRow, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(44), 0f),
                0, 6, 0, 2));

        // Botones físicos funcionales.
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        retroPowerLed = bigText(13, RED);
        retroPowerLed.setText("●");
        buttons.addView(retroPowerLed, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 0, 6, 0));
        String[] labels = {"POWER", "CH −", "CH +", "VOL −", "VOL +",
                "MENU", "INPUT", "Reiniciar", "Siguiente"};
        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            Button b = retroButton(labels[i]);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { retroPhysicalButton(which); }
            });
            buttons.addView(b, margins(
                    lp(LinearLayout.LayoutParams.WRAP_CONTENT, dp(40), 0f),
                    0, 0, i < labels.length - 1 ? 6 : 0, 0));
        }
        tv.addView(buttons, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                dp(44), 0f));
        page.addView(tv, lp(0, LinearLayout.LayoutParams.MATCH_PARENT,
                2.35f));

        // ---- Guía de canales Monolith ----
        LinearLayout guide = card(0);
        guide.setPadding(dp(20), dp(16), dp(20), dp(16));
        TextView guideTitle = bigText(32, RED);
        guideTitle.setTypeface(dot());
        guideTitle.setIncludeFontPadding(false);
        guideTitle.setText("RETRO TV");
        guide.addView(guideTitle);
        TextView guideSub = bigText(14, GRAY);
        guideSub.setText("Guía de canales");
        guide.addView(guideSub, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 2, 0, 12));
        retroGuideBox = new LinearLayout(this);
        retroGuideBox.setOrientation(LinearLayout.VERTICAL);
        guide.addView(retroGuideBox, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        retroStatusView = bigText(13, GRAY);
        guide.addView(retroStatusView, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 8, 0, 8));
        Button refresh = ghostButton("↻  Actualizar guía");
        refresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { fetchRetroGuia(false); }
        });
        guide.addView(refresh, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46), 0f));
        page.addView(guide, margins(
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
                16, 0, 0, 0));

        retroVideo.setOnPreparedListener(
                new MediaPlayer.OnPreparedListener() {
                    public void onPrepared(MediaPlayer mp) {
                        if (retroPendingSeekMs > 0) {
                            retroVideo.seekTo(retroPendingSeekMs);
                            retroPendingSeekMs = 0;
                        }
                        retroVideo.start();
                        retroPlaying = true;
                        retroScreenText.setVisibility(View.GONE);
                        resetIdleTimer();
                    }
                });
        retroVideo.setOnCompletionListener(
                new MediaPlayer.OnCompletionListener() {
                    public void onCompletion(MediaPlayer mp) {
                        retroPlaying = false;
                        // Sigue el siguiente solo: guía fresca y a
                        // sintonizar lo que toque estar al aire.
                        if (currentPage == 2 && retroPower) {
                            fetchRetroGuia(true);
                        }
                    }
                });
        retroVideo.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer mp, int what, int extra) {
                retroPlaying = false;
                stopRetroPlayback();
                showRetroOsd("No pude reproducir este capítulo");
                return true;
            }
        });
        renderRetroGuide();
        return page;
    }

    private JSONObject retroCanalAt(int index) {
        if (retroCanales != null && index >= 0
                && index < retroCanales.length()) {
            JSONObject c = retroCanales.optJSONObject(index);
            if (c != null) return c;
        }
        // Sin guía todavía: los tres canales conocidos, vacíos.
        String[][] known = {{"2", "canal-02", "Canal 02"},
                {"3", "canal-03", "Canal 03"},
                {"4", "canal-04", "Canal 04"}};
        JSONObject c = new JSONObject();
        try {
            String[] k = known[Math.max(0, Math.min(2, index))];
            c.put("canal", Integer.parseInt(k[0]));
            c.put("carpeta", k[1]);
            c.put("nombre", k[2]);
            c.put("capitulos", 0);
        } catch (Exception ignored) { }
        return c;
    }

    private int retroChannelCount() {
        return retroCanales != null && retroCanales.length() > 0
                ? retroCanales.length() : 3;
    }

    private String retroCleanName(String archivo) {
        if (archivo == null) return "";
        String name = prettyVideoName(archivo).replace('-', ' ');
        return name.replaceAll("\\s+", " ").trim();
    }

    private void renderRetroGuide() {
        if (retroGuideBox == null) return;
        retroGuideBox.removeAllViews();
        int count = retroChannelCount();
        for (int i = 0; i < count; i++) {
            final int index = i;
            JSONObject canal = retroCanalAt(i);
            boolean selected = i == retroSelected;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundDrawable(new GlassDrawable(false, 18,
                    selected ? RED : Color.argb(210, 38, 38, 38)));
            row.setPadding(dp(16), dp(10), dp(16), dp(10));
            row.setClickable(true);
            LinearLayout topRow = new LinearLayout(this);
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView ch = bigText(23, Color.WHITE);
            ch.setTypeface(dot());
            ch.setIncludeFontPadding(false);
            ch.setText(String.format(Locale.US, "CH %02d",
                    canal.optInt("canal", i + 2)));
            topRow.addView(ch, margins(
                    lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                    0, 0, 12, 0));
            TextView name = bigText(17, Color.WHITE);
            name.setTypeface(medium());
            name.setSingleLine(true);
            name.setText(canal.optString("nombre", ""));
            topRow.addView(name, lp(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            if (selected) {
                TextView arrow = bigText(17, Color.WHITE);
                arrow.setText("›");
                topRow.addView(arrow);
            }
            row.addView(topRow);
            TextView status = bigText(13,
                    selected ? Color.argb(235, 255, 255, 255) : GRAY);
            status.setSingleLine(true);
            int caps = canal.optInt("capitulos", 0);
            JSONObject alAire = canal.optJSONObject("al_aire");
            if (caps <= 0 || alAire == null) {
                status.setText("sin capítulos");
            } else {
                String sigue = canal.optString("siguiente", "");
                status.setText("Ahora: "
                        + retroCleanName(alAire.optString("archivo", ""))
                        + (sigue.length() > 0
                                ? " · Sigue: " + retroCleanName(sigue)
                                : ""));
            }
            row.addView(status, margins(
                    lp(LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                    0, 4, 0, 0));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { tuneRetro(index); }
            });
            retroGuideBox.addView(row, margins(
                    lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(82), 0f),
                    0, 0, 0, 10));
        }
    }

    private void fetchRetroGuia(final boolean thenTune) {
        if (token().length() == 0) {
            if (retroStatusView != null) {
                retroStatusView.setText("Falta el token del puente (Config)");
            }
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/retro/guia");
                    final JSONArray canales = resp.optJSONArray("canales");
                    ui.post(new Runnable() {
                        public void run() {
                            if (canales != null) retroCanales = canales;
                            retroLoaded = true;
                            retroStatusView.setText(
                                    "Programación continua desde tu PC");
                            renderRetroGuide();
                            updateRetroPlaceholder();
                            if (thenTune && currentPage == 2
                                    && retroPower) {
                                tuneRetro(retroSelected);
                            }
                        }
                    });
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            if (!retroLoaded) {
                                retroStatusView.setText(
                                        "Retro TV · sin conexión con el puente");
                            }
                            renderRetroGuide();
                            updateRetroPlaceholder();
                        }
                    });
                }
            }
        }).start();
    }

    private void updateRetroPlaceholder() {
        if (retroScreenTitle == null) return;
        JSONObject canal = retroCanalAt(retroSelected);
        retroOsdCh.setText(String.format(Locale.US, "CH %02d",
                canal.optInt("canal", retroSelected + 2)));
        retroOsdClock.setText(new SimpleDateFormat("HH:mm", Locale.US)
                .format(new Date()));
        if (!retroPower) {
            retroScreenText.setVisibility(View.GONE);
            return;
        }
        if (!retroPlaying) {
            retroScreenText.setVisibility(View.VISIBLE);
            retroScreenTitle.setText(canal.optString("nombre", "RETRO TV")
                    .toUpperCase(Locale.US));
            int caps = canal.optInt("capitulos", 0);
            JSONObject alAire = canal.optJSONObject("al_aire");
            if (caps <= 0 || alAire == null) {
                retroScreenSub.setText("sin capítulos · mete archivos en "
                        + "retro-tv\\" + canal.optString("carpeta", "")
                        + "\\ de tu PC");
            } else {
                retroScreenSub.setText("Ahora: " + retroCleanName(
                        alAire.optString("archivo", "")));
            }
        }
    }

    private void showRetroOsd(String text) {
        if (retroOsdBottom == null) return;
        retroOsdClock.setText(new SimpleDateFormat("HH:mm", Locale.US)
                .format(new Date()));
        retroOsdBottom.setText(text);
        retroOsdBottom.setVisibility(View.VISIBLE);
        ui.removeCallbacks(retroOsdHide);
        ui.postDelayed(retroOsdHide, 5000);
    }

    private String retroVolumeBars() {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int vol = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            int bars = max > 0 ? Math.round(vol * 5f / max) : 0;
            StringBuilder b = new StringBuilder("VOL ");
            for (int i = 0; i < 5; i++) b.append(i < bars ? "▮" : "▯");
            return b.toString();
        } catch (Exception e) {
            return "VOL";
        }
    }

    private void stopRetroPlayback() {
        retroGeneration++;
        retroPlaying = false;
        retroPendingSeekMs = 0;
        if (retroVideo != null) {
            try { retroVideo.stopPlayback(); } catch (Exception ignored) { }
            retroVideo.setVisibility(View.GONE);
        }
        if (retroStatic != null) retroStatic.setVisibility(View.GONE);
        updateRetroPlaceholder();
    }

    /** Sintoniza un canal: estática breve y entra al aire. */
    private void tuneRetro(final int index) {
        retroSelected = Math.max(0,
                Math.min(retroChannelCount() - 1, index));
        if (!retroPower) retroPower = true;
        retroPlaceholder.powered = true;
        retroPlaceholder.invalidate();
        retroPowerLed.setTextColor(RED);
        renderRetroGuide();
        updateRetroPlaceholder();
        final JSONObject canal = retroCanalAt(retroSelected);
        final int caps = canal.optInt("capitulos", 0);
        final JSONObject alAire = canal.optJSONObject("al_aire");
        final int gen = ++retroGeneration;
        retroPlaying = false;
        if (retroVideo != null) {
            try { retroVideo.stopPlayback(); } catch (Exception ignored) { }
            retroVideo.setVisibility(View.GONE);
        }
        retroScreenText.setVisibility(View.VISIBLE);
        // Estática ~300 ms, como cambiar de canal en una CRT.
        retroStatic.setVisibility(View.VISIBLE);
        retroStatic.invalidate();
        ui.postDelayed(new Runnable() {
            public void run() {
                if (gen == retroGeneration) retroStatic.invalidate();
            }
        }, 110);
        ui.postDelayed(new Runnable() {
            public void run() {
                if (gen != retroGeneration) return;
                retroStatic.setVisibility(View.GONE);
                if (caps <= 0 || alAire == null) {
                    showRetroOsd(">  " + canal.optString("nombre", "")
                            + " · sin capítulos    " + retroVolumeBars());
                    updateRetroPlaceholder();
                    return;
                }
                playRetroArchivo(canal,
                        alAire.optString("archivo", ""),
                        alAire.optInt("segundo", 0), gen);
            }
        }, 320);
        showRetroOsd(">  CH " + String.format(Locale.US, "%02d",
                canal.optInt("canal", retroSelected + 2)) + "  "
                + canal.optString("nombre", "") + "    "
                + retroVolumeBars());
        resetIdleTimer();
    }

    private void playRetroArchivo(final JSONObject canal,
                                  final String archivo,
                                  final int segundo,
                                  final int gen) {
        if (archivo == null || archivo.length() == 0) return;
        retroCurrentArchivo = archivo;
        pauseMusic();
        if (recording) stopRecording(false);
        if (tts != null) tts.stop();
        showRetroOsd(">  Ahora: " + retroCleanName(archivo)
                + "    " + retroVolumeBars());
        final String carpeta = canal.optString("carpeta", "");
        // Primero /retro/preparar: si el capítulo no es apto para la
        // Xoom, el puente lo convierte/cachea a 480p y aquí se
        // espera con OSD, sin colgar el reproductor.
        new Thread(new Runnable() {
            public void run() {
                try {
                    for (int i = 0; i < 300; i++) {
                        if (gen != retroGeneration || currentPage != 2
                                || !retroPower) return;
                        JSONObject resp = getJson("/retro/preparar?canal="
                                + URLEncoder.encode(carpeta, "UTF-8")
                                + "&archivo="
                                + URLEncoder.encode(archivo, "UTF-8"));
                        if (resp.optBoolean("listo", false)) {
                            ui.post(new Runnable() {
                                public void run() {
                                    if (gen != retroGeneration) return;
                                    startRetroVideo(carpeta, archivo,
                                            segundo);
                                }
                            });
                            return;
                        }
                        String error = resp.optString("error", "");
                        if (error.length() > 0) {
                            final String msg = error;
                            ui.post(new Runnable() {
                                public void run() {
                                    if (gen == retroGeneration) {
                                        showRetroOsd(msg);
                                        updateRetroPlaceholder();
                                    }
                                }
                            });
                            return;
                        }
                        if (i == 0) {
                            ui.post(new Runnable() {
                                public void run() {
                                    if (gen == retroGeneration) {
                                        showRetroOsd("Preparando canal… "
                                                + "convirtiendo a 480p");
                                    }
                                }
                            });
                        }
                        Thread.sleep(2000);
                    }
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            if (gen == retroGeneration) {
                                showRetroOsd("Sin conexión con el puente");
                                updateRetroPlaceholder();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void startRetroVideo(String carpeta, String archivo,
                                 int segundo) {
        try {
            String url = bridgeUrl() + "/retro/video?canal="
                    + URLEncoder.encode(carpeta, "UTF-8")
                    + "&archivo=" + URLEncoder.encode(archivo, "UTF-8")
                    + "&token=" + URLEncoder.encode(token(), "UTF-8");
            retroPendingSeekMs = Math.max(0, segundo) * 1000;
            retroScreenText.setVisibility(View.GONE);
            retroVideo.setVisibility(View.VISIBLE);
            retroVideo.setVideoURI(Uri.parse(url));
            retroVideo.requestFocus();
        } catch (Exception e) {
            showRetroOsd("No pude abrir el canal");
            updateRetroPlaceholder();
        }
    }

    private void retroPhysicalButton(int which) {
        int count = retroChannelCount();
        switch (which) {
            case 0: // POWER
                if (retroPower) {
                    retroPower = false;
                    stopRetroPlayback();
                    retroPlaceholder.powered = false;
                    retroPlaceholder.invalidate();
                    retroScreenText.setVisibility(View.GONE);
                    retroPowerLed.setTextColor(GRAY);
                    retroOsdBottom.setVisibility(View.GONE);
                } else {
                    retroPower = true;
                    retroPlaceholder.powered = true;
                    retroPlaceholder.invalidate();
                    retroPowerLed.setTextColor(RED);
                    tuneRetro(retroSelected);
                }
                break;
            case 1: // CH −
                tuneRetro((retroSelected - 1 + count) % count);
                break;
            case 2: // CH +
                tuneRetro((retroSelected + 1) % count);
                break;
            case 3: // VOL −
            case 4: // VOL +
                try {
                    AudioManager am = (AudioManager)
                            getSystemService(AUDIO_SERVICE);
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                            which == 4 ? AudioManager.ADJUST_RAISE
                                    : AudioManager.ADJUST_LOWER,
                            0);
                } catch (Exception ignored) { }
                showRetroOsd(retroVolumeBars());
                break;
            case 5: { // MENU
                JSONObject canal = retroCanalAt(retroSelected);
                int caps = canal.optInt("capitulos", 0);
                JSONObject alAire = canal.optJSONObject("al_aire");
                showRetroOsd(canal.optString("nombre", "") + " · "
                        + caps + (caps == 1 ? " capítulo" : " capítulos")
                        + (alAire != null
                                ? " · Ahora: " + retroCleanName(
                                        alAire.optString("archivo", ""))
                                : " · sin capítulos"));
                break;
            }
            case 6: // INPUT
                showRetroOsd("Entrada: Retro TV · puente en tu PC");
                break;
            case 7: // Reiniciar capítulo
                if (retroPlaying && retroVideo != null) {
                    retroVideo.seekTo(0);
                    showRetroOsd(">  Desde el principio: "
                            + retroCleanName(retroCurrentArchivo));
                } else {
                    JSONObject canal = retroCanalAt(retroSelected);
                    JSONObject alAire = canal.optJSONObject("al_aire");
                    if (alAire != null) {
                        playRetroArchivo(canal,
                                alAire.optString("archivo", ""), 0,
                                ++retroGeneration);
                    }
                }
                break;
            case 8: { // Siguiente capítulo
                JSONObject canal = retroCanalAt(retroSelected);
                String sigue = canal.optString("siguiente", "");
                if (sigue.length() > 0) {
                    playRetroArchivo(canal, sigue, 0, ++retroGeneration);
                } else {
                    showRetroOsd("Sin capítulos en este canal");
                }
                break;
            }
        }
        resetIdleTimer();
    }


    private LinearLayout buildAvisosPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundDrawable(new DotWidgetDrawable());
        header.setPadding(dp(24), dp(14), dp(24), dp(14));
        TextView title = bigText(34, RED);
        title.setTypeface(dot());
        title.setIncludeFontPadding(false);
        title.setText("Avisos y recordatorios");
        header.addView(title, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        avisosCountView = bigText(16, GRAY);
        avisosCountView.setGravity(Gravity.RIGHT);
        header.addView(avisosCountView);
        page.addView(header, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(96), 0f),
                0, 0, 0, 12));

        LinearLayout listCard = card(0);
        listCard.setPadding(dp(28), dp(16), dp(28), dp(16));
        avisosListBox = new LinearLayout(this);
        avisosListBox.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(avisosListBox);
        listCard.addView(scroll, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        avisosEmptyView = bigText(22, Color.argb(205, 255, 255, 255));
        avisosEmptyView.setGravity(Gravity.CENTER);
        avisosEmptyView.setText("Sin avisos por ahora · pídeme un "
                + "recordatorio y aparece aquí");
        listCard.addView(avisosEmptyView, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(listCard, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private void buildUi() {
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        fondoView = new ImageView(this);
        fondoView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        applyWallpaperBitmap(loadWallpaperBitmap());
        frame.addView(fondoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        View veil = new View(this);
        veil.setBackgroundColor(Color.argb(58, 0, 0, 0));
        frame.addView(veil, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(28), dp(14), dp(28), dp(12));

        // ---- Encabezado abierto: saludo | reloj | clima ----
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout greetBox = new LinearLayout(this);
        greetBox.setOrientation(LinearLayout.VERTICAL);
        greetBox.setBackgroundDrawable(new DotWidgetDrawable());
        greetBox.setPadding(dp(20), dp(12), dp(20), dp(12));
        greetView = bigText(24, RED); // saludo en rojo intenso (v7.7)
        greetView.setTypeface(dot());
        greetView.setText("Hola");
        greetBox.addView(greetView);
        statusView = bigText(14, Color.argb(165, 255, 255, 255));
        statusView.setShadowLayer(0, 0, 0, 0);
        greetBox.addView(statusView, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 5, 0, 0));
        Button cfgButton = ghostButton("Config");
        cfgButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        cfgButton.setMinHeight(dp(38));
        cfgButton.setPadding(dp(9), dp(6), dp(9), dp(6));
        cfgButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showConfigDialog(); }
        });
        LinearLayout greetButtons = new LinearLayout(this);
        greetButtons.setOrientation(LinearLayout.HORIZONTAL);
        greetButtons.addView(cfgButton, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 6, 0));
        Button fondoButton = ghostButton("Fondo");
        fondoButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fondoButton.setMinHeight(dp(38));
        fondoButton.setPadding(dp(9), dp(6), dp(9), dp(6));
        fondoButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showWallpapersDialog(); }
        });
        greetButtons.addView(fondoButton, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 6, 0));
        Button updateButton = ghostButton("Actualizar");
        updateButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        updateButton.setMinHeight(dp(38));
        updateButton.setPadding(dp(9), dp(6), dp(9), dp(6));
        updateButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showUpdateDialog(); }
        });
        greetButtons.addView(updateButton, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 6, 0));
        Button ambientButton = ghostButton("Ambiente");
        ambientButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        ambientButton.setMinHeight(dp(38));
        ambientButton.setPadding(dp(9), dp(6), dp(9), dp(6));
        ambientButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { enterAmbient(); }
        });
        greetButtons.addView(ambientButton);
        greetBox.addView(greetButtons, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 8, 0, 0));
        top.addView(greetBox, margins(lp(dp(356),
                LinearLayout.LayoutParams.MATCH_PARENT, 0f), 0, 0, 16, 0));

        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setGravity(Gravity.CENTER);
        clockBox.setBackgroundDrawable(new DotWidgetDrawable());
        clockBox.setPadding(dp(16), dp(10), dp(16), dp(10));
        clockView = bigText(68, RED); // solo la hora en rojo (v7)
        clockView.setTypeface(dot());
        clockView.setGravity(Gravity.CENTER);
        clockView.setIncludeFontPadding(false);
        dateView = bigText(18, Color.argb(205, 255, 255, 255));
        dateView.setGravity(Gravity.CENTER);
        clockBox.addView(clockView);
        clockBox.addView(dateView, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 2, 0, 0));
        top.addView(clockBox, margins(lp(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f), 0, 0, 16, 0));

        // Panel fijo de clima: negro, mono, rojo y sol de puntos.
        // Ciudad, coordenadas y frase salen de config.json; el
        // pronóstico lo pide la tablet directo a Open-Meteo.
        LinearLayout weatherBox = new LinearLayout(this);
        weatherBox.setOrientation(LinearLayout.HORIZONTAL);
        weatherBox.setGravity(Gravity.CENTER_VERTICAL);
        weatherBox.setBackgroundDrawable(new SundayWeatherDrawable());
        weatherBox.setPadding(dp(20), dp(9), dp(16), dp(9));

        LinearLayout weatherTextBox = new LinearLayout(this);
        weatherTextBox.setOrientation(LinearLayout.VERTICAL);
        weatherTextBox.setGravity(Gravity.CENTER_VERTICAL);

        weatherDateView = bigText(12, RED);
        weatherDateView.setTypeface(medium());
        weatherDateView.setSingleLine(true);
        weatherDateView.setIncludeFontPadding(false);
        weatherDateView.setText(weatherDateLabel(
                java.util.Calendar.getInstance()));
        weatherTextBox.addView(weatherDateView);

        weatherHeadlineView = bigText(25, Color.WHITE);
        weatherHeadlineView.setTypeface(medium());
        weatherHeadlineView.setSingleLine(true);
        weatherHeadlineView.setIncludeFontPadding(false);
        weatherHeadlineView.setLineSpacing(0, 1.0f);
        weatherHeadlineView.setText(weatherHeadline(
                java.util.Calendar.getInstance(), -1, 18, -1, -1));
        weatherTextBox.addView(weatherHeadlineView, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 3, 0, 0));

        weatherLineView = bigText(14, Color.argb(238, 255, 255, 255));
        weatherLineView.setSingleLine(true);
        weatherLineView.setIncludeFontPadding(false);
        weatherLineView.setText("Cargando clima…");
        weatherTextBox.addView(weatherLineView, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 3, 0, 0));

        weatherDetailView = bigText(13, Color.argb(205, 255, 255, 255));
        weatherDetailView.setSingleLine(true);
        weatherDetailView.setIncludeFontPadding(false);
        weatherDetailView.setText(weatherCity);
        weatherTextBox.addView(weatherDetailView, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 2, 0, 0));

        View weatherRule = new View(this);
        weatherRule.setBackgroundColor(RED);
        weatherTextBox.addView(weatherRule, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(2)), 0f),
                0, 6, 0, 5));

        weatherAlertView = bigText(14, Color.argb(205, 255, 255, 255));
        weatherAlertView.setTypeface(medium());
        weatherAlertView.setSingleLine(true);
        weatherAlertView.setIncludeFontPadding(false);
        weatherAlertView.setText("");
        weatherTextBox.addView(weatherAlertView);

        weatherBox.addView(weatherTextBox, lp(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        weatherSunView = new WeatherSunView(this);
        weatherBox.addView(weatherSunView, margins(lp(dp(96), dp(96), 0f),
                12, 0, 0, 0));

        // Estado corto para el modo ambiente; ya no se dibuja como
        // panel, pero conserva grados + condición en una línea.
        weatherIconView = bigText(30, GRAY);
        weatherIconView.setText("");
        weatherTempView = bigText(52, RED);
        weatherTempView.setTypeface(dot());
        weatherTempView.setIncludeFontPadding(false);
        weatherTempView.setText("--°");
        weatherTextView = bigText(17, Color.argb(225, 255, 255, 255));
        weatherTextView.setText("Cargando clima…");

        top.addView(weatherBox, lp(dp(516),
                LinearLayout.LayoutParams.MATCH_PARENT, 0f));
        // El header dot se agrega a root DESPUÉS de la barrita (v7.7:
        // la barrita va hasta arriba, primera fila).

        // ---- Tres tarjetas: Panel libre | Música | Videos ----
        LinearLayout cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.HORIZONTAL);

        panelLeftCard = card(0);
        panelLeftTitleView = sectionTitle("Panel libre");
        panelLeftCard.addView(panelLeftTitleView);
        panelLeftView = bigText(16, Color.argb(238, 255, 255, 255));
        panelLeftView.setLineSpacing(0, 1.35f);
        panelLeftView.setText("Pídele a Muse qué poner aquí: una meta, "
                + "una frase, tu rutina, lo que quieras. "
                + "Se edita en panel-left.txt junto al puente.");
        ScrollView panelLeftScroll = new ScrollView(this);
        panelLeftScroll.setVerticalScrollBarEnabled(false);
        panelLeftScroll.addView(panelLeftView);
        panelLeftCard.addView(panelLeftScroll, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f), 0, 8, 0, 0));
        // Panel libre: columna izquierda alta, de arriba hasta abajo.

        musicCard = card(0);
        musicCard.setPadding(dp(20), dp(12), dp(20), dp(12));
        LinearLayout musicHeader = new LinearLayout(this);
        musicHeader.setOrientation(LinearLayout.HORIZONTAL);
        musicHeader.setGravity(Gravity.CENTER_VERTICAL);
        musicHeader.addView(sectionTitle("Música"),
                lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button musicListButton = ghostButton("Lista");
        musicListButton.setMinHeight(dp(38));
        musicListButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMusicList(); }
        });
        musicHeader.addView(musicListButton);
        musicCard.addView(musicHeader);
        // v8.3: fila «ahora suena»: portada cuadrada 96dp a la
        // izquierda y, a su derecha, título (2 líneas), seek y
        // controles. La lista queda debajo a todo el ancho, con
        // casi la misma altura visible que en v8.2 (el seek y los
        // controles ya no ocupan su propia franja bajo la lista).
        LinearLayout nowRow = new LinearLayout(this);
        nowRow.setOrientation(LinearLayout.HORIZONTAL);
        nowRow.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout coverFrame = new FrameLayout(this);
        coverFrame.setBackgroundDrawable(new GlassDrawable(false, 16,
                Color.rgb(34, 34, 34)));
        // Placeholder sin portada: nota roja + puntitos sobre carbón.
        TextView coverNote = bigText(40, RED);
        coverNote.setTypeface(medium());
        coverNote.setGravity(Gravity.CENTER);
        coverNote.setText("♪");
        coverFrame.addView(coverNote, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        TextView coverDots = bigText(8, GRAY);
        coverDots.setGravity(Gravity.CENTER);
        coverDots.setText("● ● ●");
        FrameLayout.LayoutParams dotsLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dotsLp.setMargins(0, 0, 0, dp(9));
        coverFrame.addView(coverDots, dotsLp);
        musicCoverView = new PosterView(this, 16);
        musicCoverView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        coverFrame.addView(musicCoverView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        nowRow.addView(coverFrame, margins(
                lp(dp(96), dp(96), 0f), 0, 0, 14, 0));
        LinearLayout nowBox = new LinearLayout(this);
        nowBox.setOrientation(LinearLayout.VERTICAL);
        musicTrackView = bigText(17, Color.WHITE);
        musicTrackView.setTypeface(medium());
        musicTrackView.setMaxLines(2);
        musicTrackView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        musicTrackView.setGravity(Gravity.CENTER_VERTICAL);
        musicTrackView.setText("Sin música todavía");
        // Alto fijo de 2 líneas: la lista no brinca al cambiar pista.
        nowBox.addView(musicTrackView, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44), 0f));
        musicErrorView = bigText(14, ACCENT);
        musicErrorView.setShadowLayer(0, 0, 0, 0);
        musicErrorView.setVisibility(View.GONE);
        nowBox.addView(musicErrorView, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 2, 0, 0));
        musicSeek = thinSeekBar();
        musicSeek.setMax(1);
        // Arrastrar el slider no debe cambiar de página (v8.0).
        musicSeek.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN
                        && v.getParent() != null) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                }
                return false;
            }
        });
        musicSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser && musicPlayer != null) {
                    musicTimeView.setText(formatTime(progress) + " / "
                            + formatTime(musicDurationMs()));
                }
            }
            public void onStartTrackingTouch(SeekBar s) { musicSeeking = true; }
            public void onStopTrackingTouch(SeekBar s) {
                musicSeeking = false;
                if (musicPlayer != null && musicDurationMs() > 0) {
                    try { musicPlayer.seekTo(s.getProgress()); }
                    catch (Exception ignored) { }
                }
            }
        });
        musicSeek.setPadding(dp(8), dp(6), dp(8), dp(6));
        nowBox.addView(musicSeek);
        LinearLayout musicControls = new LinearLayout(this);
        musicControls.setOrientation(LinearLayout.HORIZONTAL);
        musicControls.setGravity(Gravity.CENTER_VERTICAL);
        Button prevButton = circleButton("◀◀", 14);
        prevButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { stepMusic(-1); }
        });
        musicPlayButton = circleButton("▶", 19);
        musicPlayButton.setTextColor(Color.WHITE);
        musicPlayButton.setBackgroundDrawable(
                new GlassDrawable(false, 32, RED));
        musicPlayButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleMusic(); }
        });
        Button nextButton = circleButton("▶▶", 14);
        nextButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { stepMusic(1); }
        });
        musicControls.addView(prevButton, margins(
                lp(dp(42), dp(42), 0f), 0, 0, 8, 0));
        musicControls.addView(musicPlayButton, margins(
                lp(dp(46), dp(46), 0f), 0, 0, 8, 0));
        musicControls.addView(nextButton, margins(
                lp(dp(42), dp(42), 0f), 0, 0, 10, 0));
        musicTimeView = bigText(13, Color.argb(175, 255, 255, 255));
        musicTimeView.setSingleLine(true);
        musicTimeView.setText("0:00 / 0:00");
        musicControls.addView(musicTimeView);
        nowBox.addView(musicControls, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 2, 0, 0));
        nowRow.addView(nowBox, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        musicCard.addView(nowRow, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 8, 0, 0));
        musicListBox = new LinearLayout(this);
        musicListBox.setOrientation(LinearLayout.VERTICAL);
        ScrollView musicScroll = new ScrollView(this);
        musicScroll.setVerticalScrollBarEnabled(false);
        musicScroll.addView(musicListBox);
        musicCard.addView(musicScroll, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f), 0, 8, 0, 0));
        cards.addView(musicCard, margins(
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
                0, 0, 16, 0));

        videosCard = card(0);
        videosCard.setPadding(dp(20), dp(12), dp(20), dp(12));
        LinearLayout videosHeader = new LinearLayout(this);
        videosHeader.setOrientation(LinearLayout.HORIZONTAL);
        videosHeader.setGravity(Gravity.CENTER_VERTICAL);
        videosHeader.addView(sectionTitle("Videos"),
                lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button videosButton = ghostButton("Ver todos");
        videosButton.setMinHeight(dp(38));
        videosButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showVideos(); }
        });
        videosHeader.addView(videosButton);
        videosCard.addView(videosHeader);
        videoStatusView = bigText(14, GRAY);
        videoStatusView.setVisibility(View.GONE);
        videosCard.addView(videoStatusView, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 8, 0, 0));
        videoListBox = new LinearLayout(this);
        videoListBox.setOrientation(LinearLayout.VERTICAL);
        TextView videosHint = bigText(16, Color.argb(175, 255, 255, 255));
        videosHint.setText("Buscando videos en tu PC…");
        videoListBox.addView(videosHint, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 16, 0, 0));
        videosCard.addView(videoListBox, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f), 0, 6, 0, 0));
        cards.addView(videosCard,
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        // ---- SHORTCUTS PC bajo Música/Videos ----
        // Botones que abren programas/carpetas/links en la PC.
        // La lista (id/label/icon) sale del puente; los targets
        // viven solo en config.json de la PC y la tablet solo
        // manda el id. Muse pregunta qué shortcuts quiere cada
        // persona y los escribe en config.json.
        LinearLayout shortcutsCard = card(0);
        shortcutsCard.setPadding(dp(20), dp(10), dp(20), dp(10));
        LinearLayout shortcutsHeader = new LinearLayout(this);
        shortcutsHeader.setOrientation(LinearLayout.HORIZONTAL);
        shortcutsHeader.setGravity(Gravity.CENTER_VERTICAL);
        shortcutsHeader.addView(sectionTitle("SHORTCUTS PC"),
                lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        shortcutStatusView = bigText(13, GRAY);
        shortcutStatusView.setSingleLine(true);
        shortcutStatusView.setText("toca para abrir en tu PC");
        shortcutsHeader.addView(shortcutStatusView);
        shortcutsCard.addView(shortcutsHeader);
        shortcutsBox = new LinearLayout(this);
        shortcutsBox.setOrientation(LinearLayout.VERTICAL);
        shortcutsCard.addView(shortcutsBox, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
                0, 8, 0, 0));
        renderShortcuts(defaultShortcuts());

        // ---- Barrita de búsqueda/voz superior (v7.6, tipo Google) ----
        // Hasta arriba de todo, primera fila (v7.7): pill delgada con
        // orbe, estado/pregunta, temporizador, Hablar y Escribir.
        // Debajo va el header dot y la respuesta flota bajo la barrita.
        LinearLayout searchBar = new LinearLayout(this);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackgroundDrawable(new SearchBarDrawable());
        searchBar.setPadding(dp(14), dp(8), dp(14), dp(8));
        orb = new OrbView(this);
        orb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleRecording(); }
        });
        searchBar.addView(orb, margins(lp(dp(56), dp(56), 0f), 0, 0, 14, 0));
        LinearLayout barText = new LinearLayout(this);
        barText.setOrientation(LinearLayout.VERTICAL);
        barText.setGravity(Gravity.CENTER_VERTICAL);
        hintView = bigText(11, GRAY);
        hintView.setTypeface(medium());
        hintView.setShadowLayer(0, 0, 0, 0);
        hintView.setText(tracked(assistantName.toUpperCase(Locale.US)));
        barText.addView(hintView);
        saidView = bigText(19, Color.argb(205, 255, 255, 255));
        saidView.setSingleLine(true);
        saidView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        saidView.setText("Pregúntale a " + assistantName + "…");
        barText.addView(saidView, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 2, 0, 0));
        searchBar.addView(barText, margins(
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f), 0, 0, 16, 0));
        timerButton = ghostButton("⏱  Temporizador");
        timerButton.setMinHeight(dp(50));
        timerButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        timerButton.setPadding(dp(14), dp(6), dp(14), dp(6));
        timerButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showTimerDialog(); }
        });
        searchBar.addView(timerButton, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT, dp(50), 0f), 0, 0, 10, 0));
        micButton = bigButton("Hablar", RED, Color.WHITE);
        micButton.setMinHeight(dp(50));
        micButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        micButton.setPadding(dp(20), dp(6), dp(20), dp(6));
        micButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { toggleRecording(); }
        });
        searchBar.addView(micButton, margins(
                lp(dp(128), dp(50), 0f), 0, 0, 10, 0));
        Button writeButton = ghostButton("Escribir");
        writeButton.setMinHeight(dp(50));
        writeButton.setPadding(dp(16), dp(6), dp(16), dp(6));
        writeButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showWriteDialog(); }
        });
        searchBar.addView(writeButton, lp(dp(128), dp(50), 0f));
        root.addView(searchBar, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(72), 0f),
                0, 0, 0, 10));
        // v8.0: el header dot y las tarjetas viven en la página 1
        // del pager; la barrita queda fija arriba en ambas páginas.

        // v7.9: barrita arriba, header dot debajo, tarjetas al final.
        // Panel libre columna alta (488dp); Música/Videos en su
        // tamaño (300dp) y SHORTCUTS PC ocupa el espacio
        // bajo ellas (178dp + 10 de aire).
        // (14+72+10+140+8+488+12 = 744dp).
        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.HORIZONTAL);
        panelLeftCard.setPadding(dp(20), dp(12), dp(20), dp(12));
        main.addView(panelLeftCard, margins(
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
                0, 0, 16, 0));
        LinearLayout rightColumn = new LinearLayout(this);
        rightColumn.setOrientation(LinearLayout.VERTICAL);
        rightColumn.addView(cards, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(300), 0f),
                0, 0, 0, 10));
        rightColumn.addView(shortcutsCard,
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(178), 0f));
        main.addView(rightColumn, lp(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 2f));

        page1 = new LinearLayout(this);
        page1.setOrientation(LinearLayout.VERTICAL);
        page1.addView(top, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(140), 0f),
                0, 0, 0, 8));
        page1.addView(main, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(488), 0f));
        pageMovies = buildMoviesPage();
        pageRetro = buildRetroPage();
        pageAvisos = buildAvisosPage();

        pager = new PagerLayout(this);
        pager.addView(page1, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        pager.addView(pageMovies, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        pager.addView(pageRetro, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        pager.addView(pageAvisos, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        // Las demás páginas arrancan fuera de pantalla a la
        // derecha; al primer layout se colocan según el ancho real.
        pageMovies.setVisibility(View.INVISIBLE);
        pageRetro.setVisibility(View.INVISIBLE);
        pageAvisos.setVisibility(View.INVISIBLE);
        pager.post(new Runnable() {
            public void run() {
                goToPage(currentPage, false);
                pageMovies.setVisibility(View.VISIBLE);
                pageRetro.setVisibility(View.VISIBLE);
                pageAvisos.setVisibility(View.VISIBLE);
            }
        });
        root.addView(pager, lp(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // Puntitos de página + flechas discretas (v8.0), abajo al
        // centro sobre el dashboard, por si el gesto falla.
        LinearLayout pageNav = new LinearLayout(this);
        pageNav.setOrientation(LinearLayout.HORIZONTAL);
        pageNav.setGravity(Gravity.CENTER_VERTICAL);
        pageNav.setBackgroundDrawable(new GlassDrawable(false, 20,
                Color.argb(150, 10, 10, 10)));
        pageNav.setPadding(dp(8), dp(2), dp(8), dp(2));
        Button prevPage = ghostButton("‹");
        prevPage.setMinHeight(dp(32));
        prevPage.setMinWidth(dp(44));
        prevPage.setPadding(dp(8), dp(2), dp(8), dp(4));
        prevPage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { goToPage(currentPage - 1, true); }
        });
        pageNav.addView(prevPage);
        dot1View = bigText(15, RED);
        dot1View.setText("●");
        dot1View.setPadding(dp(6), 0, dp(3), dp(2));
        pageNav.addView(dot1View);
        dot2View = bigText(15, GRAY);
        dot2View.setText("●");
        dot2View.setPadding(dp(3), 0, dp(3), dp(2));
        pageNav.addView(dot2View);
        dot3View = bigText(15, GRAY);
        dot3View.setText("●");
        dot3View.setPadding(dp(3), 0, dp(3), dp(2));
        pageNav.addView(dot3View);
        dot4View = bigText(15, GRAY);
        dot4View.setText("●");
        dot4View.setPadding(dp(3), 0, dp(6), dp(2));
        pageNav.addView(dot4View);
        Button nextPage = ghostButton("›");
        nextPage.setMinHeight(dp(32));
        nextPage.setMinWidth(dp(44));
        nextPage.setPadding(dp(8), dp(2), dp(8), dp(4));
        nextPage.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { goToPage(currentPage + 1, true); }
        });
        pageNav.addView(nextPage);
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        navLp.setMargins(0, 0, 0, dp(8));
        frame.addView(pageNav, navLp);

        // Respuesta flotante bajo la barrita (v7.7: tapa parte del
        // header dot mientras está abierta, sin tapar la barrita):
        // solo aparece con pregunta/respuesta y se cierra con ✕.
        replyCard = new LinearLayout(this);
        replyCard.setOrientation(LinearLayout.HORIZONTAL);
        replyCard.setBackgroundDrawable(glassDrawable(true));
        replyCard.setPadding(dp(22), dp(14), dp(16), dp(14));
        replyCard.setVisibility(View.GONE);
        LinearLayout replyBox = new LinearLayout(this);
        replyBox.setOrientation(LinearLayout.VERTICAL);
        replyLabelView = bigText(11, GRAY);
        replyLabelView.setTypeface(medium());
        replyLabelView.setText(tracked(assistantName.toUpperCase(Locale.US)));
        replyBox.addView(replyLabelView);
        replyView = bigText(18, Color.WHITE);
        replyView.setLineSpacing(0, 1.3f);
        ScrollView replyScroll = new ScrollView(this);
        replyScroll.setVerticalScrollBarEnabled(false);
        replyScroll.addView(replyView);
        replyBox.addView(replyScroll, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f), 0, 4, 0, 0));
        replyCard.addView(replyBox, margins(
                lp(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f), 0, 0, 12, 0));
        Button replyClose = ghostButton("✕");
        replyClose.setMinHeight(dp(44));
        replyClose.setMinWidth(dp(44));
        replyClose.setPadding(dp(8), dp(4), dp(8), dp(4));
        replyClose.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { replyCard.setVisibility(View.GONE); }
        });
        replyCard.addView(replyClose, lp(dp(44), dp(44), 0f));
        FrameLayout.LayoutParams replyLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(158),
                Gravity.TOP | Gravity.LEFT);
        // 14 padding + 72 barrita + 6 de aire = 92dp desde arriba.
        replyLp.setMargins(dp(28), dp(92), dp(28), 0);
        frame.addView(replyCard, replyLp);

        buildPlayerOverlay(frame);
        buildAmbientOverlay(frame);
        setContentView(frame);
    }


    // ---------- videos (v1.1) ----------

    private void buildPlayerOverlay(FrameLayout frame) {
        playerOverlay = new FrameLayout(this);
        playerOverlay.setBackgroundColor(Color.BLACK);
        playerOverlay.setVisibility(View.GONE);

        videoView = new VideoView(this);
        videoView.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { togglePlayPause(); }
        });
        videoView.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            public void onPrepared(MediaPlayer mp) {
                int duration = videoView.getDuration();
                if (duration > 0) videoSeek.setMax(duration);
                hideVideoError();
                videoSeek.setVisibility(View.VISIBLE);
                videoTimeView.setTextColor(Color.WHITE);
                // Seguir viendo (v8.4): reanuda donde quedó, salvo
                // que falten menos de 15 s para el final.
                if (pendingSeekMs > 0 && duration > 0
                        && pendingSeekMs < duration - 15000) {
                    videoView.seekTo(pendingSeekMs);
                }
                pendingSeekMs = 0;
                videoView.start();
                playPauseButton.setText("❚❚  Pausar");
                updateVideoProgress();
            }
        });
        videoView.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            public void onCompletion(MediaPlayer mp) {
                String name = videoTitleView.getText().toString();
                String finishedFile = currentVideoFile;
                closePlayer();
                if (finishedFile != null) {
                    prefs().edit()
                            .remove("movie_pos_" + finishedFile)
                            .commit();
                    renderMovies();
                }
                showReply("Terminó el video: " + name, false);
            }
        });
        videoView.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            public boolean onError(MediaPlayer mp, int what, int extra) {
                showVideoError("No pude reproducir este video. "
                        + "Puede ser el formato: la tablet quiere "
                        + "MP4 H.264 hasta 720p.");
                videoTimeView.setText("Error de reproducción");
                playPauseButton.setText("▶  Reproducir");
                return true;
            }
        });
        playerOverlay.addView(videoView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        // Barra superior: título + cerrar.
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(Color.argb(215, 10, 10, 10));
        top.setPadding(dp(22), dp(12), dp(16), dp(12));
        videoTitleView = bigText(23, Color.WHITE);
        videoTitleView.setTypeface(medium());
        videoTitleView.setSingleLine(true);
        top.addView(videoTitleView, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button closeButton = ghostButton("✕  Cerrar");
        closeButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closePlayer(); }
        });
        top.addView(closeButton);
        playerOverlay.addView(top, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        videoErrorView = bigText(22, ACCENT);
        videoErrorView.setGravity(Gravity.CENTER);
        videoErrorView.setPadding(dp(40), dp(20), dp(40), dp(20));
        videoErrorBox = new LinearLayout(this);
        videoErrorBox.setOrientation(LinearLayout.VERTICAL);
        videoErrorBox.setGravity(Gravity.CENTER_HORIZONTAL);
        videoErrorBox.setVisibility(View.GONE);
        videoErrorBox.addView(videoErrorView, lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
        playerOverlay.addView(videoErrorBox, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        // Barra inferior: reproducir/pausar, progreso y tiempos.
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(Color.argb(215, 10, 10, 10));
        bottom.setPadding(dp(18), dp(12), dp(22), dp(12));
        playPauseButton = bigButton("❚❚  Pausar", RED, Color.WHITE);
        playPauseButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { togglePlayPause(); }
        });
        bottom.addView(playPauseButton, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 18, 0));
        videoSeek = thinSeekBar();
        videoSeek.setMax(1);
        videoSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if (fromUser) {
                    videoTimeView.setText(formatTime(progress) + " / "
                            + formatTime(videoView.getDuration()));
                }
            }
            public void onStartTrackingTouch(SeekBar s) { videoSeeking = true; }
            public void onStopTrackingTouch(SeekBar s) {
                videoSeeking = false;
                if (videoView.getDuration() > 0) {
                    videoView.seekTo(s.getProgress());
                }
            }
        });
        bottom.addView(videoSeek, lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        videoTimeView = bigText(21, Color.WHITE);
        videoTimeView.setText("Cargando…");
        bottom.addView(videoTimeView, margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 18, 0, 0, 0));
        playerOverlay.addView(bottom, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        frame.addView(playerOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private String formatTime(int ms) {
        if (ms < 0) ms = 0;
        int totalSec = ms / 1000;
        int h = totalSec / 3600;
        int m = (totalSec % 3600) / 60;
        int s = totalSec % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    private void showVideoError(String msg) {
        videoErrorView.setText(msg);
        videoErrorView.setVisibility(View.VISIBLE);
        videoErrorBox.setVisibility(View.VISIBLE);
    }

    private void hideVideoError() {
        videoErrorView.setVisibility(View.GONE);
        videoErrorBox.setVisibility(View.GONE);
    }

    private void updateVideoProgress() {
        if (!playerOpen) return;
        if (!videoSeeking && videoView.getDuration() > 0) {
            videoSeek.setProgress(videoView.getCurrentPosition());
            videoTimeView.setText(formatTime(videoView.getCurrentPosition())
                    + " / " + formatTime(videoView.getDuration()));
            // Guarda la posición cada ~5 s (seguir viendo, v8.4).
            if (videoView.isPlaying()
                    && (++videoSaveCounter % 10) == 0) {
                saveVideoPosition(false);
            }
        }
        ui.postDelayed(new Runnable() {
            public void run() { updateVideoProgress(); }
        }, 500);
    }

    private void togglePlayPause() {
        if (!playerOpen) return;
        if (videoView.isPlaying()) {
            saveVideoPosition(true);
            videoView.pause();
            playPauseButton.setText("▶  Reproducir");
        } else {
            videoView.start();
            playPauseButton.setText("❚❚  Pausar");
        }
    }

    private String prettyVideoName(String file) {
        String name = file;
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        return name.replace('_', ' ');
    }


    private void playVideo(final String file, String displayName) {
        playVideo(file, displayName, false);
    }

    private void playVideo(final String file, String displayName,
                           boolean movie) {
        pauseMusic();
        if (recording) stopRecording(false);
        if (tts != null) tts.stop();
        try {
            File local = localVideoFile(file);
            String url = (local != null && local.exists() && local.length() > 0)
                    ? Uri.fromFile(local).toString()
                    : bridgeUrl() + (movie ? "/pelicula?file=" : "/video?file=")
                    + URLEncoder.encode(file, "UTF-8")
                    + "&token=" + URLEncoder.encode(token(), "UTF-8");
            videoView.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            playerOpen = true;
            currentVideoFile = file;
            currentVideoIsMovie = movie;
            pendingSeekMs = movie ? savedMoviePosition(file) : 0;
            if (pendingSeekMs < 10000) pendingSeekMs = 0;
            videoSaveCounter = 0;
            videoTitleView.setText(displayName != null && displayName.length() > 0
                    ? displayName : prettyVideoName(file));
            hideVideoError();
            videoSeek.setVisibility(View.VISIBLE);
            videoTimeView.setTextColor(Color.WHITE);
            videoTimeView.setText("Cargando…");
            videoSeek.setProgress(0);
            playPauseButton.setText("❚❚  Pausar");
            playerOverlay.setVisibility(View.VISIBLE);
            videoView.setVideoURI(Uri.parse(url));
            videoView.requestFocus();
            updateVideoProgress();
        } catch (Exception e) {
            playerOpen = false;
            playerOverlay.setVisibility(View.GONE);
            showReply("No pude abrir el video " + prettyVideoName(file) + ".", false);
        }
    }


    /** Reproduce una URL del puente (clásico) en el reproductor. */
    private void playBridgeUrl(String path, String displayName) {
        pauseMusic();
        if (recording) stopRecording(false);
        if (tts != null) tts.stop();
        try {
            String sep = path.contains("?") ? "&" : "?";
            String url = bridgeUrl() + path + sep + "token="
                    + URLEncoder.encode(token(), "UTF-8");
            videoView.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            playerOpen = true;
            currentVideoFile = null;
            currentVideoIsMovie = false;
            pendingSeekMs = 0;
            videoSaveCounter = 0;
            videoTitleView.setText(displayName);
            hideVideoError();
            videoSeek.setVisibility(View.VISIBLE);
            videoTimeView.setTextColor(Color.WHITE);
            videoTimeView.setText("Cargando…");
            videoSeek.setProgress(0);
            playPauseButton.setText("❚❚  Pausar");
            playerOverlay.setVisibility(View.VISIBLE);
            playerOverlay.bringToFront();
            videoView.setVideoURI(Uri.parse(url));
            videoView.requestFocus();
            updateVideoProgress();
        } catch (Exception e) {
            playerOpen = false;
            playerOverlay.setVisibility(View.GONE);
            showReply("No pude abrir el clásico.", false);
        }
    }

    private void closePlayer() {
        saveVideoPosition(true);
        playerOpen = false;
        pendingSeekMs = 0;
        if (videoView != null) videoView.stopPlayback();
        if (playerOverlay != null) playerOverlay.setVisibility(View.GONE);
        // Al salir se re-pinta la biblioteca (seguir viendo).
        renderMovies();
        setState(STATE_IDLE, "Tócame y háblame");
    }

    /** Posición guardada de una película de la biblioteca (ms). */
    private int savedMoviePosition(String file) {
        if (file == null || file.length() == 0) return 0;
        try {
            return prefs().getInt("movie_pos_" + file, 0);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Guarda dónde va la película para seguir viendo; cerca del
     *  final (últimos 20 s) se limpia y la próxima vez empieza
     *  de cero. Solo películas de biblioteca, no videos sueltos. */
    private void saveVideoPosition(boolean commit) {
        if (!playerOpen || !currentVideoIsMovie
                || currentVideoFile == null || videoView == null) {
            return;
        }
        try {
            int pos = videoView.getCurrentPosition();
            int duration = videoView.getDuration();
            if (pos <= 5000 || duration <= 0) return;
            SharedPreferences.Editor editor = prefs().edit();
            if (duration - pos <= 20000) {
                editor.remove("movie_pos_" + currentVideoFile);
            } else {
                editor.putInt("movie_pos_" + currentVideoFile, pos);
            }
            if (commit) editor.commit();
            else editor.apply();
        } catch (Exception ignored) { }
    }

    private void showVideos() {
        fetchVideos(true);
    }

    private void fetchVideos(final boolean showDialog) {
        if (ambientActive && !showDialog) return;
        if (token().length() == 0) {
            if (showDialog) {
                showReply("Falta el token del puente. Revisa Config.", false);
            }
            return;
        }
        if (showDialog) showReply("Buscando videos en tu PC…", false);
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/videos");
                    final JSONArray videos = resp.optJSONArray("videos");
                    ui.post(new Runnable() {
                        public void run() {
                            lastVideos = videos;
                            populateVideoCard(videos);
                            if (showDialog) showVideoList(videos);
                        }
                    });
                } catch (AuthException e) {
                    if (showDialog) {
                        bridgeError("El puente no aceptó el token. Revisa Config.");
                    }
                } catch (Exception e) {
                    if (showDialog) {
                        bridgeError("No pude pedir los videos al puente en tu PC. "
                                + "Revisa que esté encendida y en la misma red.");
                    }
                }
            }
        }).start();
    }


    // ---------- descarga de videos a la tablet (v6) ----------

    private File localVideoFile(String file) {
        String base = new File(file).getName();
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_MOVIES), "TheDotDashboard");
            if (!dir.exists()) dir.mkdirs();
            if (dir.exists() && dir.canWrite()) return new File(dir, base);
        } catch (Exception ignored) { }
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
            if (dir != null) {
                if (!dir.exists()) dir.mkdirs();
                return new File(dir, base);
            }
        } catch (Exception ignored) { }
        return new File(getFilesDir(), base);
    }

    private boolean isDownloaded(String file) {
        File f = localVideoFile(file);
        return f != null && f.exists() && f.length() > 0;
    }

    private void videoStatus(String msg, boolean error) {
        if (videoStatusView == null) return;
        videoStatusView.setText(msg);
        videoStatusView.setTextColor(error ? ACCENT : GRAY);
        videoStatusView.setVisibility(msg.length() > 0
                ? View.VISIBLE : View.GONE);
    }

    private void registerDownloadButton(String file, Button b) {
        ArrayList<Button> list = downloadButtons.get(file);
        if (list == null) {
            list = new ArrayList<Button>();
            downloadButtons.put(file, list);
        }
        list.add(b);
    }

    private void setDownloadButtonsText(String file, String text) {
        ArrayList<Button> list = downloadButtons.get(file);
        if (list == null) return;
        for (Button b : list) {
            try { b.setText(text); } catch (Exception ignored) { }
        }
    }

    private Button downloadButton(final String file, final String name,
                                  final boolean compact) {
        Button b = ghostButton("");
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 15 : 15);
        b.setMinHeight(dp(compact ? 42 : 46));
        b.setPadding(dp(compact ? 12 : 16), dp(4), dp(compact ? 12 : 16), dp(4));
        refreshDownloadButton(b, file, compact);
        registerDownloadButton(file, b);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (downloading.containsKey(file)) return;
                if (isDownloaded(file)) confirmDeleteDownload(file, name);
                else downloadVideo(file, name, false);
            }
        });
        return b;
    }

    private void refreshDownloadButton(Button b, String file, boolean compact) {
        if (downloading.containsKey(file)) {
            b.setText("↓ …");
        } else if (isDownloaded(file)) {
            b.setText(compact ? "✓" : "✓ Descargado");
            b.setTextColor(Color.WHITE);
        } else {
            b.setText(compact ? "↓" : "↓ Descargar");
        }
    }

    private void refreshVideoRows() {
        if (lastVideos != null) populateVideoCard(lastVideos);
    }

    private void confirmDeleteDownload(final String file, String name) {
        new AlertDialog.Builder(this)
                .setTitle("Borrar descarga")
                .setMessage("¿Borrar «" + name + "» de la tablet? "
                        + "Podrás verlo desde tu PC o descargarlo otra vez.")
                .setPositiveButton("Borrar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        File f = localVideoFile(file);
                        boolean ok = f != null && (!f.exists() || f.delete());
                        videoStatus(ok ? "Descarga borrada."
                                : "No pude borrar la descarga.", !ok);
                        setDownloadButtonsText(file, "↓ Descargar");
                        refreshVideoRows();
                        renderMovies();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void downloadVideo(final String file, final String name,
                               final boolean movie) {
        if (token().length() == 0) {
            videoStatus("Falta el token del puente. Revisa Config.", true);
            return;
        }
        downloading.put(file, Boolean.TRUE);
        setDownloadButtonsText(file, "↓ 0%");
        videoStatus("Descargando «" + name + "»…", false);
        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection conn = null;
                File dest = localVideoFile(file);
                File part = new File(dest.getParentFile(), dest.getName() + ".part");
                try {
                    String url = bridgeUrl()
                            + (movie ? "/pelicula?file=" : "/video?file=")
                            + URLEncoder.encode(file, "UTF-8")
                            + "&token=" + URLEncoder.encode(token(), "UTF-8");
                    conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(30000);
                    int code = conn.getResponseCode();
                    if (code != 200) throw new Exception("HTTP " + code);
                    long total = conn.getContentLength();
                    InputStream in = new BufferedInputStream(conn.getInputStream());
                    FileOutputStream out = new FileOutputStream(part);
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int lastPct = -1;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            final int pct = (int) (done * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                ui.post(new Runnable() {
                                    public void run() {
                                        setDownloadButtonsText(file, "↓ " + pct + "%");
                                    }
                                });
                            }
                        }
                    }
                    out.flush();
                    out.close();
                    in.close();
                    if (dest.exists()) dest.delete();
                    if (!part.renameTo(dest)) throw new Exception("rename");
                    ui.post(new Runnable() {
                        public void run() {
                            downloading.remove(file);
                            setDownloadButtonsText(file, "✓ Descargado");
                            videoStatus("✓ «" + name + "» descargado en la tablet.", false);
                            refreshVideoRows();
                            if (movie) renderMovies();
                        }
                    });
                } catch (final Exception e) {
                    try { if (part.exists()) part.delete(); } catch (Exception ignored) { }
                    ui.post(new Runnable() {
                        public void run() {
                            downloading.remove(file);
                            setDownloadButtonsText(file, "↓ Reintentar");
                            videoStatus("No pude descargar «" + name
                                    + "». Revisa que tu PC y el puente estén encendidos.", true);
                            refreshVideoRows();
                        }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private LinearLayout videoRow(final String file, final String name,
                                  String sizeText, boolean compact) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView item = listRow("▶   " + name + sizeText
                + (isDownloaded(file) ? "   ✓" : ""));
        item.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 16 : 18);
        if (compact) item.setPadding(dp(4), dp(8), dp(4), dp(8));
        item.setEllipsize(android.text.TextUtils.TruncateAt.END);
        item.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) { playVideo(file, name); }
        });
        row.addView(item, lp(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(downloadButton(file, name, compact), margins(
                lp(LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 10, 0, 0, 0));
        return row;
    }

    private void showVideoList(JSONArray videos) {
        if (videos == null || videos.length() == 0) {
            showReply("No hay videos todavía. Pon archivos MP4 en la carpeta "
                    + "videos de tu PC, junto al puente, y vuelve a tocar Videos.",
                    false);
            return;
        }
        statusView.setText("●  Puente conectado");
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(BG);
        list.setPadding(dp(20), dp(16), dp(20), dp(16));
        TextView header = bigText(30, Color.WHITE);
        header.setText("Videos");
        header.setTypeface(light());
        list.addView(header, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 14));

        final AlertDialog[] dialogRef = new AlertDialog[1];
        for (int i = 0; i < videos.length(); i++) {
            JSONObject v = videos.optJSONObject(i);
            if (v == null) continue;
            final String file = v.optString("file", "");
            final String name = v.optString("name", prettyVideoName(file));
            long size = v.optLong("size", 0);
            String sizeText = size >= 1024 * 1024
                    ? "   ·   " + (size / (1024 * 1024)) + " MB" : "";
            LinearLayout row = videoRow(file, name, sizeText, false);
            // Tocar el título cierra el diálogo; el botón descarga no.
            row.getChildAt(0).setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                    playVideo(file, name);
                }
            });
            list.addView(row, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
            list.addView(divider(), lp(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)), 0f));
        }
        Button close = ghostButton("Cerrar");
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            }
        });
        list.addView(close, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 16, 0, 0));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(list);
        dialogRef[0] = new AlertDialog.Builder(this)
                .setView(scroll)
                .create();
        dialogRef[0].show();
    }

    /**
     * Muestra una respuesta quitando el marcador [[video:archivo.mp4]]
     * del texto y del TTS; si viene marcador, reproduce ese video.
     */
    private void showClaudeReply(String raw, boolean speakIt) {
        String text = raw == null ? "" : raw;
        String videoFile = null;
        Matcher m = VIDEO_MARKER.matcher(text);
        if (m.find()) videoFile = m.group(1).trim();
        String clean = VIDEO_MARKER.matcher(text).replaceAll("")
                .replaceAll("\\s+", " ").trim();
        if (clean.length() == 0) clean = "Te pongo el video.";
        replyView.setText(clean);
        showReplyCard();
        if (speakIt) speak(clean);
        if (videoFile != null && videoFile.length() > 0) {
            final String file = videoFile;
            // Pequeña espera para que el TTS no se encime con el video.
            ui.postDelayed(new Runnable() {
                public void run() { playVideo(file, prettyVideoName(file)); }
            }, speakIt ? 2500 : 0);
        }
    }

    // ---------- dashboard: panel libre, shortcuts, clima y música ----------

    private void startDashboardRefresh() {
        loadCachedWeather();
        fetchPanels();
        fetchConfig();
        fetchPeliculas();
        fetchAvisos();
        fetchClima();
        fetchMusicList(false);
        fetchVideos(false);
        scheduleDashboardRefresh();
        startMusicProgress();
    }

    private void scheduleDashboardRefresh() {
        if (panelRefreshRunnable == null) {
            panelRefreshRunnable = new Runnable() {
                public void run() {
                    if (ambientActive) return;
                    fetchPanels();
                    ui.postDelayed(this, 10 * 60 * 1000);
                }
            };
        }
        if (dashboardRefreshRunnable == null) {
            dashboardRefreshRunnable = new Runnable() {
                public void run() {
                    if (ambientActive) return;
                    fetchConfig();
                    fetchPeliculas();
                    fetchAvisos();
                    ui.postDelayed(this, 5 * 60 * 1000);
                }
            };
        }
        if (weatherRefreshRunnable == null) {
            weatherRefreshRunnable = new Runnable() {
                public void run() {
                    if (ambientActive) return;
                    fetchClima();
                    ui.postDelayed(this, 30 * 60 * 1000);
                }
            };
        }
        ui.removeCallbacks(panelRefreshRunnable);
        ui.removeCallbacks(dashboardRefreshRunnable);
        ui.removeCallbacks(weatherRefreshRunnable);
        ui.postDelayed(panelRefreshRunnable, 10 * 60 * 1000);
        ui.postDelayed(dashboardRefreshRunnable, 5 * 60 * 1000);
        ui.postDelayed(weatherRefreshRunnable, 30 * 60 * 1000);
    }

    private void pauseBackgroundWorkForAmbient() {
        // Ambiente = foto + hora/fecha + clima guardado +
        // temporizador/música si ya sonaban. Todo lo demás se
        // cancela: refrescos, orbe y barra de música. Al tocar,
        // resumeBackgroundWork() lo
        // vuelve a pedir todo.
        if (panelRefreshRunnable != null) {
            ui.removeCallbacks(panelRefreshRunnable);
        }
        if (dashboardRefreshRunnable != null) {
            ui.removeCallbacks(dashboardRefreshRunnable);
        }
        if (weatherRefreshRunnable != null) {
            ui.removeCallbacks(weatherRefreshRunnable);
        }
        stopOrbAnimation();
        stopMusicProgress();
        pollGeneration++;
    }

    private void resumeBackgroundWork() {
        lastClockMinuteKey = -1;
        startClock();
        startOrbAnimation();
        startMusicProgress();
        if (lastWeather != null) renderWeather(lastWeather);
        fetchPanels();
        fetchConfig();
        fetchPeliculas();
        fetchAvisos();
        fetchClima();
        fetchMusicList(false);
        fetchVideos(false);
        scheduleDashboardRefresh();
        if (pendingReplyId.length() > 0) pollReply(pendingReplyId);
    }

    private JSONObject getJson(String path) throws Exception {
        String sep = path.contains("?") ? "&" : "?";
        String url = bridgeUrl() + path + sep + "token="
                + URLEncoder.encode(token(), "UTF-8");
        HttpURLConnection conn = open(url);
        conn.setRequestProperty("X-Tablet-Token", token());
        return readJsonResponse(conn);
    }

    /** Panel libre izquierdo: texto plano en la PC
     * (panel-left.txt). Primera línea «# Título» opcional. */
    private void fetchPanels() {
        fetchPanel("left", panelLeftTitleView, panelLeftView);
        fetchShortcuts();
    }

    private JSONArray defaultShortcuts() {
        JSONArray arr = new JSONArray();
        String[][] defs = {
            {"navegador", "Navegador", "browser"},
            {"muse", "Muse", "muse"},
            {"descargas", "Descargas", "download"},
            {"documentos", "Documentos", "folder"},
            {"youtube", "YouTube", "play"},
            {"carpeta-puente", "Carpeta puente", "bridge"},
        };
        try {
            for (String[] d : defs) {
                JSONObject o = new JSONObject();
                o.put("id", d[0]);
                o.put("label", d[1]);
                o.put("icon", d[2]);
                arr.put(o);
            }
        } catch (Exception ignored) { }
        return arr;
    }

    /** Rejilla 3x2 de botones grandes con icono DOT + etiqueta. */
    private void renderShortcuts(JSONArray items) {
        if (shortcutsBox == null) return;
        shortcutsBox.removeAllViews();
        if (items == null || items.length() == 0) {
            TextView empty = bigText(15, GRAY);
            empty.setText("Sin shortcuts: pídele a Muse que agregue "
                    + "programas, carpetas o links en config.json.");
            shortcutsBox.addView(empty);
            return;
        }
        int count = Math.min(6, items.length());
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 3; col++) {
                int i = row * 3 + col;
                if (i >= count) {
                    line.addView(new View(this),
                            lp(0, dp(56), 1f));
                    continue;
                }
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                final String id = item.optString("id", "");
                final String label = item.optString("label", id);
                String icon = item.optString("icon", "app");
                LinearLayout btn = new LinearLayout(this);
                btn.setOrientation(LinearLayout.HORIZONTAL);
                btn.setGravity(Gravity.CENTER_VERTICAL);
                btn.setBackgroundDrawable(new GlassDrawable(false, 28,
                        Color.argb(46, 255, 255, 255)));
                btn.setPadding(dp(14), dp(6), dp(10), dp(6));
                btn.setClickable(true);
                btn.addView(new DotIconView(this, icon),
                        margins(lp(dp(40), dp(40), 0f), 0, 0, 10, 0));
                TextView tv = bigText(16, Color.WHITE);
                tv.setTypeface(medium());
                tv.setSingleLine(true);
                tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                tv.setText(label);
                btn.addView(tv, lp(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                btn.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        openShortcut(id, label);
                    }
                });
                line.addView(btn, margins(lp(0, dp(56), 1f),
                        col == 0 ? 0 : 10, 0, 0, 0));
            }
            shortcutsBox.addView(line, margins(
                    lp(LinearLayout.LayoutParams.MATCH_PARENT,
                            dp(56), 0f),
                    0, row == 0 ? 0 : 10, 0, 0));
        }
    }

    private void fetchShortcuts() {
        if (ambientActive || token().length() == 0) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/shortcuts");
                    final JSONArray items = resp.optJSONArray("shortcuts");
                    if (items == null) return;
                    ui.post(new Runnable() {
                        public void run() { renderShortcuts(items); }
                    });
                } catch (Exception e) {
                    // Puente viejo sin /shortcuts: quedan los
                    // defaults y al tocar se avisa claro.
                    ui.post(new Runnable() {
                        public void run() {
                            if (shortcutStatusView != null) {
                                shortcutStatusView.setText(
                                        "actualiza el puente para shortcuts");
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void openShortcut(final String id, final String label) {
        if (token().length() == 0) {
            Toast.makeText(this,
                    "Configura la dirección y token del puente primero.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (shortcutStatusView != null) {
            shortcutStatusView.setText("Abriendo en tu PC…");
        }
        Toast.makeText(this, "Abriendo en tu PC…",
                Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try {
                    JSONObject body = new JSONObject();
                    body.put("id", id);
                    body.put("token", token());
                    JSONObject resp = postJson(bridgeUrl() + "/shortcut",
                            body);
                    msg = resp.optBoolean("ok", false)
                            ? "abierto en tu PC: " + label
                            : resp.optString("error",
                                    "no pude abrirlo en tu PC");
                } catch (AuthException e) {
                    msg = "el puente no aceptó el token; revisa Config";
                } catch (Exception e) {
                    msg = "sin respuesta del puente; ¿está actualizado "
                            + "y abierto en tu PC?";
                }
                final String out = msg;
                ui.post(new Runnable() {
                    public void run() {
                        if (shortcutStatusView != null) {
                            shortcutStatusView.setText(out);
                        }
                        Toast.makeText(MainActivity.this, out,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void fetchPanel(final String which, final TextView titleView,
                            final TextView bodyView) {
        if (ambientActive || token().length() == 0) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/panel?which=" + which);
                    final String title = resp.optString("title", "").trim();
                    final String text = resp.optString("text", "").trim();
                    ui.post(new Runnable() {
                        public void run() {
                            if (title.length() > 0 && titleView != null) {
                                titleView.setText(title);
                            }
                            if (text.length() > 0 && bodyView != null) {
                                bodyView.setText(text);
                            }
                        }
                    });
                } catch (Exception e) {
                    // Sin puente o sin archivo: queda el texto de ayuda.
                }
            }
        }).start();
    }

    /** Personalización desde config.json del puente: nombres,
     * frase de ambiente, ciudad/coordenadas y frases del clima. */
    private void fetchConfig() {
        if (ambientActive || token().length() == 0) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONObject cfg = getJson("/config");
                    ui.post(new Runnable() {
                        public void run() { applyConfig(cfg); }
                    });
                } catch (Exception e) {
                    // Sin config: defaults genéricos, nada se rompe.
                }
            }
        }).start();
    }

    private void applyConfig(JSONObject cfg) {
        String name = cfg.optString("assistant_name", "").trim();
        if (name.length() > 0) assistantName = name;
        userName = cfg.optString("user_name", "").trim();
        ambientPhrase = cfg.optString("ambient_phrase", "").trim();
        JSONObject weather = cfg.optJSONObject("weather");
        if (weather != null) {
            String city = weather.optString("city", "").trim();
            if (city.length() > 0) weatherCity = city;
            weatherCityShort = weather.optString("city_short", "").trim();
            if (weather.has("latitude") && weather.has("longitude")) {
                weatherLat = weather.optDouble("latitude", 0);
                weatherLon = weather.optDouble("longitude", 0);
                weatherConfigured = true;
            }
            weatherPhraseDefault = weather.optString("phrase", "").trim();
            JSONObject phrases = weather.optJSONObject("phrases");
            if (phrases != null) {
                java.util.Iterator<String> keys = phrases.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    weatherPhrases.put(key.toLowerCase(Locale.US),
                            phrases.optString(key, "").trim());
                }
            }
        }
        if (hintView != null) {
            hintView.setText(tracked(assistantName.toUpperCase(Locale.US)));
        }
        if (replyLabelView != null) {
            replyLabelView.setText(tracked(
                    assistantName.toUpperCase(Locale.US)));
        }
        if (saidView != null && saidView.getText().toString()
                .startsWith("Pregúntale")) {
            saidView.setText("Pregúntale a " + assistantName + "…");
        }
        if (ambientPhraseView != null) {
            ambientPhraseView.setText(ambientPhrase);
            ambientPhraseView.setVisibility(ambientPhrase.length() > 0
                    ? View.VISIBLE : View.GONE);
        }
        lastClockMinuteKey = -1;
        startClock();
        if (lastWeather != null) renderWeather(lastWeather);
        fetchClima();
    }

    private void fetchAvisos() {
        if (ambientActive || token().length() == 0) return;
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONObject resp = getJson("/avisos");
                    if (resp.has("error")) throw new Exception("avisos");
                    ui.post(new Runnable() {
                        public void run() { showAvisos(resp); }
                    });
                } catch (Exception e) {
                    // Sin puente: aviso discreto, sin borrar lo mostrado.
                    ui.post(new Runnable() {
                        public void run() {
                            if (!avisosLoaded) {
                                avisosEmptyView.setText("Avisos · sin "
                                        + "conexión con el puente");
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void showAvisos(JSONObject resp) {
        avisosLoaded = true;
        JSONArray avisos = resp.optJSONArray("avisos");
        int count = avisos != null ? avisos.length() : 0;
        avisosListBox.removeAllViews();
        avisosCountView.setText(count == 1 ? "1 aviso"
                : count > 1 ? count + " avisos" : "");
        if (count == 0) {
            avisosEmptyView.setText("Sin avisos por ahora · pídeme un "
                    + "recordatorio y aparece aquí");
            avisosEmptyView.setVisibility(View.VISIBLE);
            return;
        }
        avisosEmptyView.setVisibility(View.GONE);
        for (int i = 0; i < count; i++) {
            JSONObject aviso = avisos.optJSONObject(i);
            if (aviso == null) continue;
            String hora = aviso.optString("hora", "").trim();
            String texto = aviso.optString("texto", "").trim();
            if (texto.length() == 0) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(16), 0, dp(16));
            TextView horaView = bigText(34, RED);
            horaView.setTypeface(dot());
            horaView.setIncludeFontPadding(false);
            horaView.setSingleLine(true);
            horaView.setText(hora.length() > 0 ? hora : "··:··");
            row.addView(horaView, margins(
                    lp(dp(170), LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                    0, 0, 24, 0));
            TextView textoView = bigText(25, Color.WHITE);
            textoView.setLineSpacing(0, 1.3f);
            textoView.setText(texto);
            row.addView(textoView, lp(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            avisosListBox.addView(row, lp(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
            if (i < count - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(DIVIDER);
                avisosListBox.addView(divider, lp(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(1), 0f));
            }
        }
    }

    private String weatherDateLabel(java.util.Calendar c) {
        String[] dias = {"DOMINGO", "LUNES", "MARTES", "MIERCOLES",
                "JUEVES", "VIERNES", "SABADO"};
        String[] meses = {"ENE", "FEB", "MAR", "ABR", "MAY", "JUN",
                "JUL", "AGO", "SEP", "OCT", "NOV", "DIC"};
        return dias[c.get(java.util.Calendar.DAY_OF_WEEK) - 1] + " "
                + c.get(java.util.Calendar.DAY_OF_MONTH) + " "
                + meses[c.get(java.util.Calendar.MONTH)]
                + (weatherCityShort.length() > 0
                        ? " · " + weatherCityShort : "");
    }

    private String weatherHeadline(java.util.Calendar c, int code, int temp,
                                   int rain, int wind) {
        String[] keys = {"sunday", "monday", "tuesday", "wednesday",
                "thursday", "friday", "saturday"};
        String byDay = weatherPhrases.get(
                keys[c.get(java.util.Calendar.DAY_OF_WEEK) - 1]);
        if (byDay != null && byDay.length() > 0) return byDay;
        if (weatherPhraseDefault.length() > 0) return weatherPhraseDefault;
        if (code >= 95) return "storm mode: stay in";
        if (code >= 71 && code <= 86 && code != 80 && code != 81 && code != 82) {
            return "snow day, stay warm";
        }
        if (code >= 51 || rain >= 70) return "rain check, stay cozy";
        if (code == 45 || code == 48) return "fog mode: slow down";
        if (temp >= 32) return "too hot, seek shade";
        if (temp <= 5) return "cold out, warm in";
        if (wind >= 35) return "windy out there";
        switch (c.get(java.util.Calendar.DAY_OF_WEEK)) {
            case java.util.Calendar.SUNDAY:
                return "sunday mood: do not move";
            case java.util.Calendar.MONDAY:
                return "monday, let's go";
            case java.util.Calendar.TUESDAY:
                return "tuesday in soft focus";
            case java.util.Calendar.WEDNESDAY:
                return "wednesday, halfway there";
            case java.util.Calendar.THURSDAY:
                return "thursday, almost there";
            case java.util.Calendar.FRIDAY:
                return "friday mood: outside";
            default:
                return code <= 2 ? "saturday, sun's out"
                        : "saturday, slow start";
        }
    }

    private String shortWeatherText(String resumen, String texto) {
        String s = (resumen != null && resumen.length() > 0
                ? resumen : texto).toLowerCase(Locale.US);
        if (s.indexOf("soleado") >= 0) return "soleado";
        if (s.indexOf("despejado") >= 0) return "despejado";
        if (s.indexOf("tormenta") >= 0) return "tormenta";
        if (s.indexOf("lluvia") >= 0) return "lluvia";
        if (s.indexOf("llovizna") >= 0) return "llovizna";
        if (s.indexOf("nieve") >= 0) return "nieve";
        if (s.indexOf("niebla") >= 0) return "niebla";
        if (s.indexOf("nublado") >= 0) return "nublado";
        return s.length() > 0 ? s : "clima variable";
    }

    private int hourOf(String hhmm) {
        if (hhmm == null || hhmm.length() < 2) return -1;
        try { return Integer.parseInt(hhmm.substring(0, 2)); }
        catch (Exception e) { return -1; }
    }

    private String deviceDateKey(java.util.Calendar c) {
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(java.util.Calendar.YEAR),
                c.get(java.util.Calendar.MONTH) + 1,
                c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    private String deviceTimeParam() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return deviceDateKey(c) + String.format(Locale.US,
                "T%02d:%02d:%02d",
                c.get(java.util.Calendar.HOUR_OF_DAY),
                c.get(java.util.Calendar.MINUTE),
                c.get(java.util.Calendar.SECOND));
    }

    private void loadCachedWeather() {
        try {
            String raw = prefs().getString("weather_json", "");
            if (raw != null && raw.length() > 0) {
                JSONObject cached = new JSONObject(raw);
                if (cached.has("temp")) {
                    lastWeather = cached;
                    renderWeather(cached);
                }
            }
        } catch (Exception ignored) { }
    }

    private void saveWeather(JSONObject resp) {
        lastWeather = resp;
        try {
            prefs().edit()
                    .putString("weather_json", resp.toString())
                    .putLong("weather_saved_at", System.currentTimeMillis())
                    .commit();
        } catch (Exception ignored) { }
    }

    private int minutesOf(String hhmm) {
        if (hhmm == null || hhmm.length() < 5) return -1;
        try {
            return Integer.parseInt(hhmm.substring(0, 2)) * 60
                    + Integer.parseInt(hhmm.substring(3, 5));
        } catch (Exception e) { return -1; }
    }

    private boolean localIsDay(java.util.Calendar now, String sunrise,
                               String sunset, boolean fallback) {
        int minute = now.get(java.util.Calendar.HOUR_OF_DAY) * 60
                + now.get(java.util.Calendar.MINUTE);
        int rise = minutesOf(sunrise);
        int set = minutesOf(sunset);
        if (rise >= 0 && set > rise) return minute >= rise && minute < set;
        if (set >= 0) return minute < set;
        return fallback;
    }

    private void renderWeather(JSONObject resp) {
        final int missing = -999;
        int temp = resp.optInt("temp", 0);
        int code = resp.optInt("codigo", -1);
        boolean respDia = resp.optBoolean("dia", true);
        String texto = resp.optString("texto", "");
        String resumen = resp.optString("resumen", "");
        int max = resp.optInt("max", missing);
        int min = resp.optInt("min", missing);
        int rain = resp.optInt("lluvia", missing);
        int wind = resp.optInt("viento", missing);
        int windMax = resp.optInt("viento_max", missing);
        int tomorrowMax = resp.optInt("manana_max", missing);
        int tomorrowMin = resp.optInt("manana_min", missing);
        String sunset = resp.optString("atardecer", "");
        String sunriseToday = resp.optString("amanecer_hoy", "");
        String sunriseTomorrow = resp.optString("amanecer", "");
        String windowStart = resp.optString("ventana_inicio", "");
        String windowEnd = resp.optString("ventana_fin", "");
        int windowMin = resp.optInt("ventana_min", missing);
        int windowMax = resp.optInt("ventana_max", missing);

        java.util.Calendar now = java.util.Calendar.getInstance();
        int hour = now.get(java.util.Calendar.HOUR_OF_DAY);
        boolean dia = localIsDay(now, sunriseToday, sunset, respDia);
        weatherTempView.setText(temp + "°");
        weatherTextView.setText(texto);
        weatherIconView.setText(dia ? "☀" : "☾");
        if (weatherDateView != null) {
            weatherDateView.setText(weatherDateLabel(now));
        }
        if (weatherHeadlineView != null) {
            weatherHeadlineView.setText(weatherHeadline(
                    now, code, temp, rain, wind));
        }
        if (weatherSunView != null) weatherSunView.setWeather(dia, code);

        String line = temp + "°C ahora · "
                + shortWeatherText(resumen, texto);
        if (max != missing && min != missing) {
            String range = " · máx " + max + "° mín " + min + "°";
            if ((line + range).length() <= 44) line += range;
        }
        if (weatherLineView != null) weatherLineView.setText(line);

        String detail;
        int windowEndHour = hourOf(windowEnd);
        if (windowStart.length() > 0 && windowEndHour > hour
                && windowMin != missing && windowMax != missing) {
            detail = "mejor " + windowStart + "–" + windowEnd
                    + " · " + windowMin + "–" + windowMax + "°C";
            if (sunset.length() > 0
                    && (detail + " · atardecer " + sunset).length() <= 47) {
                detail += " · atardecer " + sunset;
            }
        } else if (sunset.length() > 0 && hour < hourOf(sunset)) {
            detail = "atardecer " + sunset;
            if (min != missing) detail += " · mín " + min + "°C";
            if (rain != missing) detail += " · lluvia " + rain + "%";
        } else if (hour < 12 && sunriseToday.length() > 0) {
            detail = "amanecer " + sunriseToday;
            if (max != missing) detail += " · máx " + max + "°C";
            if (rain != missing) detail += " · lluvia " + rain + "%";
        } else if (sunriseTomorrow.length() > 0) {
            detail = "mañana amanece " + sunriseTomorrow;
            if (tomorrowMax != missing) {
                detail += " · máx " + tomorrowMax + "°C";
            }
        } else if (max != missing && min != missing) {
            detail = "máx " + max + "°C · mín " + min + "°C";
            if (rain != missing) detail += " · lluvia " + rain + "%";
        } else {
            detail = weatherCity;
        }
        if (weatherDetailView != null) weatherDetailView.setText(detail);

        String alert;
        boolean alertRed = false;
        String[] tomorrowNames = {"domingo", "lunes", "martes", "miércoles",
                "jueves", "viernes", "sábado"};
        String tomorrow = tomorrowNames[
                now.get(java.util.Calendar.DAY_OF_WEEK) % 7];
        if (min != missing && min <= 2) {
            alert = "pero en la noche cae a " + min + "°C";
            alertRed = true;
        } else if (rain != missing && rain >= 60) {
            alert = "lluvia probable hoy: " + rain + "%";
            alertRed = true;
        } else if (max != missing && max >= 34) {
            alert = "calor fuerte hoy: máx " + max + "°C";
            alertRed = true;
        } else if (windMax != missing && windMax >= 40) {
            alert = "viento fuerte hoy: " + windMax + " km/h";
            alertRed = true;
        } else if (tomorrowMax != missing && max != missing
                && tomorrowMax > max + 1) {
            alert = "mañana " + tomorrow + " repunta: máx "
                    + tomorrowMax + "°C";
        } else if (tomorrowMax != missing && max != missing
                && tomorrowMax < max - 1) {
            alert = "mañana " + tomorrow + " baja: máx "
                    + tomorrowMax + "°C";
        } else if (tomorrowMax != missing && tomorrowMin != missing) {
            alert = "mañana " + tomorrow + ": máx " + tomorrowMax
                    + "°C · mín " + tomorrowMin + "°C";
        } else if (min != missing && min <= 6) {
            alert = "chamarra gruesa si sales tarde.";
        } else {
            alert = "";
        }
        if (weatherAlertView != null) {
            weatherAlertView.setText(alert);
            weatherAlertView.setTextColor(alertRed ? RED
                    : Color.argb(190, 255, 255, 255));
        }
    }

    private void renderWeatherUnavailable() {
        weatherTextView.setText("clima no disponible");
        java.util.Calendar now = java.util.Calendar.getInstance();
        if (weatherDateView != null) {
            weatherDateView.setText(weatherDateLabel(now));
        }
        if (weatherHeadlineView != null) {
            weatherHeadlineView.setText(weatherHeadline(
                    now, -1, 18, -1, -1));
        }
        if (weatherLineView != null) {
            weatherLineView.setText("clima no disponible");
        }
        if (weatherDetailView != null) {
            weatherDetailView.setText(lastWeatherError.length() > 0
                    ? "clima local: " + lastWeatherError
                    : "revisa internet de la tablet");
        }
        if (weatherAlertView != null) weatherAlertView.setText("");
    }

    // ---------- clima 100% local en la tablet ----------
    // El puente no manda el clima. La tablet pide directo a
    // Open-Meteo, elige el día con su reloj local y guarda la
    // última lectura. KitKat no trae ISRG Root X1/X2 ni activa
    // TLS 1.2 por defecto: se incluyen las raíces públicas y se
    // fuerza TLS 1.2 solo en esta conexión, con validación normal
    // de certificado y hostname.

    private static class Tls12SocketFactory extends SSLSocketFactory {
        private final SSLSocketFactory delegate;

        Tls12SocketFactory(SSLSocketFactory delegate) {
            this.delegate = delegate;
        }

        private Socket enableTls12(Socket socket) {
            if (socket instanceof SSLSocket) {
                SSLSocket ssl = (SSLSocket) socket;
                String[] supported = ssl.getSupportedProtocols();
                for (int i = 0; i < supported.length; i++) {
                    if ("TLSv1.2".equals(supported[i])) {
                        ssl.setEnabledProtocols(
                                new String[] {"TLSv1.2"});
                        break;
                    }
                }
            }
            return socket;
        }

        public String[] getDefaultCipherSuites() {
            return delegate.getDefaultCipherSuites();
        }

        public String[] getSupportedCipherSuites() {
            return delegate.getSupportedCipherSuites();
        }

        public Socket createSocket(Socket s, String host, int port,
                                   boolean autoClose)
                throws java.io.IOException {
            return enableTls12(delegate.createSocket(
                    s, host, port, autoClose));
        }

        public Socket createSocket(String host, int port)
                throws java.io.IOException {
            return enableTls12(delegate.createSocket(host, port));
        }

        public Socket createSocket(String host, int port,
                                   InetAddress localHost, int localPort)
                throws java.io.IOException {
            return enableTls12(delegate.createSocket(
                    host, port, localHost, localPort));
        }

        public Socket createSocket(InetAddress host, int port)
                throws java.io.IOException {
            return enableTls12(delegate.createSocket(host, port));
        }

        public Socket createSocket(InetAddress address, int port,
                                   InetAddress localAddress, int localPort)
                throws java.io.IOException {
            return enableTls12(delegate.createSocket(
                    address, port, localAddress, localPort));
        }
    }

    private SSLSocketFactory localWeatherSocketFactory() throws Exception {
        if (localWeatherSocketFactory != null) {
            return localWeatherSocketFactory;
        }
        KeyStore keyStore = KeyStore.getInstance(KeyStore.getDefaultType());
        keyStore.load(null, null);
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        String[] roots = {"certs/isrg_root_x1.pem",
                "certs/isrg_root_x2.pem"};
        for (int i = 0; i < roots.length; i++) {
            InputStream in = getAssets().open(roots[i]);
            try {
                Certificate cert = cf.generateCertificate(in);
                keyStore.setCertificateEntry("isrg" + i, cert);
            } finally {
                in.close();
            }
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(keyStore);
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, tmf.getTrustManagers(), new SecureRandom());
        localWeatherSocketFactory = new Tls12SocketFactory(
                context.getSocketFactory());
        return localWeatherSocketFactory;
    }

    private String localWeatherText(int code) {
        if (code == 0) return "Despejado";
        if (code == 1 || code == 2) return "Mayormente despejado";
        if (code == 3) return "Nublado";
        if (code == 45 || code == 48) return "Niebla";
        if (code == 51 || code == 53 || code == 55
                || code == 56 || code == 57) return "Llovizna";
        if (code == 61 || code == 63 || code == 65 || code == 66
                || code == 67 || code == 80 || code == 81
                || code == 82) return "Lluvia";
        if (code == 71 || code == 73 || code == 75 || code == 77
                || code == 85 || code == 86) return "Nieve";
        if (code == 95 || code == 96 || code == 99) return "Tormenta";
        return "Clima variable";
    }

    private Integer jsonIntAt(JSONArray values, int index) {
        if (values == null || index < 0 || index >= values.length()
                || values.isNull(index)) return null;
        try { return Integer.valueOf((int) Math.round(
                values.getDouble(index))); }
        catch (Exception e) { return null; }
    }

    private void putWeatherNum(JSONObject data, String key, Integer value)
            throws Exception {
        if (value != null) data.put(key, value.intValue());
    }

    private String weatherHhmm(String value) {
        if (value != null && value.length() >= 16
                && value.charAt(10) == 'T') {
            return value.substring(11, 16);
        }
        return "";
    }

    private void addLocalBestWindow(JSONObject payload, String today,
                                    JSONObject data) throws Exception {
        JSONObject hourly = payload.optJSONObject("hourly");
        if (hourly == null) return;
        JSONArray times = hourly.optJSONArray("time");
        JSONArray temps = hourly.optJSONArray("temperature_2m");
        JSONArray rains = hourly.optJSONArray("precipitation_probability");
        JSONArray codes = hourly.optJSONArray("weather_code");
        if (times == null || temps == null) return;
        double[] tempByHour = new double[24];
        int[] rainByHour = new int[24];
        int[] codeByHour = new int[24];
        boolean[] hasHour = new boolean[24];
        for (int i = 0; i < times.length(); i++) {
            String stamp = times.optString(i, "");
            if (!stamp.startsWith(today + "T") || stamp.length() < 13
                    || temps.isNull(i)) continue;
            try {
                int hour = Integer.parseInt(stamp.substring(11, 13));
                if (hour < 0 || hour > 23) continue;
                tempByHour[hour] = temps.getDouble(i);
                Integer rain = jsonIntAt(rains, i);
                Integer code = jsonIntAt(codes, i);
                rainByHour[hour] = rain == null ? 0 : rain.intValue();
                codeByHour[hour] = code == null ? -1 : code.intValue();
                hasHour[hour] = true;
            } catch (Exception ignored) { }
        }
        int bestStart = -1;
        double bestScore = -9999;
        double bestMin = 0;
        double bestMax = 0;
        for (int start = 7; start < 17; start++) {
            boolean complete = true;
            double sumTemp = 0;
            double sumRain = 0;
            int bad = 0;
            double min = 999;
            double max = -999;
            for (int h = start; h < start + 4; h++) {
                if (!hasHour[h]) { complete = false; break; }
                sumTemp += tempByHour[h];
                sumRain += rainByHour[h];
                if (codeByHour[h] >= 51) bad++;
                min = Math.min(min, tempByHour[h]);
                max = Math.max(max, tempByHour[h]);
            }
            if (!complete) continue;
            double score = (sumTemp / 4.0) - (sumRain / 4.0 * 0.08)
                    - bad * 2.0;
            if (score > bestScore) {
                bestScore = score;
                bestStart = start;
                bestMin = min;
                bestMax = max;
            }
        }
        if (bestStart >= 0) {
            data.put("ventana_inicio",
                    String.format(Locale.US, "%02d:00", bestStart));
            data.put("ventana_fin",
                    String.format(Locale.US, "%02d:00", bestStart + 4));
            data.put("ventana_min", (int) Math.round(bestMin));
            data.put("ventana_max", (int) Math.round(bestMax));
        }
    }

    private JSONObject parseLocalWeather(JSONObject payload)
            throws Exception {
        java.util.Calendar now = java.util.Calendar.getInstance();
        String deviceDate = deviceDateKey(now);
        String deviceHour = String.format(Locale.US, "%02d:%02d",
                now.get(java.util.Calendar.HOUR_OF_DAY),
                now.get(java.util.Calendar.MINUTE));
        JSONObject current = payload.optJSONObject("current");
        JSONObject daily = payload.optJSONObject("daily");
        if (current == null || daily == null) {
            throw new Exception("clima incompleto");
        }
        JSONArray dates = daily.optJSONArray("time");
        int dayIndex = 0;
        if (dates != null) {
            for (int i = 0; i < dates.length(); i++) {
                if (deviceDate.equals(dates.optString(i, ""))) {
                    dayIndex = i;
                    break;
                }
            }
        }
        String today = dates == null ? deviceDate
                : dates.optString(dayIndex, deviceDate);
        int code = current.optInt("weather_code", -1);
        boolean isDay = current.optInt("is_day", 1) != 0;
        Integer rain = jsonIntAt(daily.optJSONArray(
                "precipitation_probability_max"), dayIndex);
        String resumen;
        if (code == 0 && (rain == null || rain.intValue() <= 20)) {
            resumen = isDay ? "soleado todo el día"
                    : "despejado esta noche";
        } else if (rain != null && rain.intValue() >= 60 && code < 51) {
            resumen = "lluvia probable hoy";
        } else {
            resumen = localWeatherText(code).toLowerCase(Locale.US);
        }
        JSONObject data = new JSONObject();
        data.put("temp", (int) Math.round(
                current.getDouble("temperature_2m")));
        data.put("codigo", code);
        data.put("dia", isDay);
        data.put("texto", localWeatherText(code));
        data.put("resumen", resumen);
        data.put("ciudad", weatherCity);
        data.put("fecha_dispositivo", deviceDate);
        data.put("hora_dispositivo", deviceHour);
        data.put("fecha_clima", today);
        data.put("atardecer", weatherHhmm(daily.optJSONArray("sunset")
                == null ? "" : daily.optJSONArray("sunset")
                        .optString(dayIndex, "")));
        data.put("amanecer_hoy", weatherHhmm(daily.optJSONArray("sunrise")
                == null ? "" : daily.optJSONArray("sunrise")
                        .optString(dayIndex, "")));
        data.put("amanecer", weatherHhmm(daily.optJSONArray("sunrise")
                == null ? "" : daily.optJSONArray("sunrise")
                        .optString(dayIndex + 1, "")));
        if (!current.isNull("wind_speed_10m")) {
            data.put("viento", (int) Math.round(
                    current.optDouble("wind_speed_10m", 0)));
        }
        putWeatherNum(data, "max", jsonIntAt(daily.optJSONArray(
                "temperature_2m_max"), dayIndex));
        putWeatherNum(data, "min", jsonIntAt(daily.optJSONArray(
                "temperature_2m_min"), dayIndex));
        putWeatherNum(data, "lluvia", rain);
        putWeatherNum(data, "viento_max", jsonIntAt(daily.optJSONArray(
                "wind_speed_10m_max"), dayIndex));
        putWeatherNum(data, "manana_max", jsonIntAt(daily.optJSONArray(
                "temperature_2m_max"), dayIndex + 1));
        putWeatherNum(data, "manana_min", jsonIntAt(daily.optJSONArray(
                "temperature_2m_min"), dayIndex + 1));
        putWeatherNum(data, "manana_lluvia", jsonIntAt(daily.optJSONArray(
                "precipitation_probability_max"), dayIndex + 1));
        putWeatherNum(data, "manana_codigo", jsonIntAt(daily.optJSONArray(
                "weather_code"), dayIndex + 1));
        addLocalBestWindow(payload, today, data);
        return data;
    }

    private JSONObject fetchLocalWeatherFrom(String scheme)
            throws Exception {
        String tz = java.util.TimeZone.getDefault().getID();
        if (tz == null || tz.length() == 0) tz = "America/Mexico_City";
        String url = scheme + "://api.open-meteo.com/v1/forecast"
                + "?latitude=" + weatherLat + "&longitude=" + weatherLon
                + "&current=temperature_2m,weather_code,is_day,wind_speed_10m"
                + "&hourly=temperature_2m,weather_code,"
                + "precipitation_probability"
                + "&daily=weather_code,temperature_2m_max,"
                + "temperature_2m_min,sunrise,sunset,"
                + "precipitation_probability_max,wind_speed_10m_max"
                + "&timezone=" + URLEncoder.encode(tz, "UTF-8")
                + "&forecast_days=3";
        HttpURLConnection conn = (HttpURLConnection)
                new URL(url).openConnection();
        if (conn instanceof HttpsURLConnection) {
            ((HttpsURLConnection) conn).setSSLSocketFactory(
                    localWeatherSocketFactory());
        }
        conn.setConnectTimeout("https".equals(scheme) ? 7000 : 9000);
        conn.setReadTimeout("https".equals(scheme) ? 7000 : 9000);
        conn.setRequestProperty("User-Agent", "the-dot-dashboard/1.0");
        try {
            int code = conn.getResponseCode();
            if (code != 200) throw new Exception("HTTP " + code);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            reader.close();
            return parseLocalWeather(new JSONObject(body.toString()));
        } finally {
            conn.disconnect();
        }
    }

    private JSONObject fetchLocalWeather() throws Exception {
        try {
            return fetchLocalWeatherFrom("https");
        } catch (Exception httpsError) {
            // KitKat puede no negociar los cifrados modernos de
            // Open-Meteo aunque TLS 1.2 y las raíces estén bien.
            // El pronóstico es público y sin credenciales: respaldo
            // HTTP directo al mismo host, todavía sin puente.
            try {
                return fetchLocalWeatherFrom("http");
            } catch (Exception httpError) {
                throw new Exception("HTTPS "
                        + httpsError.getClass().getSimpleName()
                        + " / HTTP "
                        + httpError.getClass().getSimpleName());
            }
        }
    }

    private void fetchClima() {
        if (ambientActive) return;
        if (!weatherConfigured) {
            // Sin coordenadas en config.json no se adivina una ciudad.
            if (weatherLineView != null) {
                weatherLineView.setText("clima: falta tu ciudad");
            }
            if (weatherDetailView != null) {
                weatherDetailView.setText(
                        "pídele a Muse ponerla en config.json");
            }
            return;
        }
        lastWeatherFetchAttemptAt = System.currentTimeMillis();
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONObject resp = fetchLocalWeather();
                    ui.post(new Runnable() {
                        public void run() {
                            lastWeatherError = "";
                            saveWeather(resp);
                            renderWeather(resp);
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            String msg = e.getMessage();
                            lastWeatherError = msg == null
                                    ? e.getClass().getSimpleName() : msg;
                            if (lastWeatherError.length() > 42) {
                                lastWeatherError = lastWeatherError
                                        .substring(0, 42);
                            }
                            if (lastWeather != null) {
                                renderWeather(lastWeather);
                            } else {
                                renderWeatherUnavailable();
                            }
                        }
                    });
                }
            }
        }).start();
    }

    private void fetchMusicList(final boolean showDialog) {
        if (ambientActive && !showDialog) return;
        if (token().length() == 0) {
            if (showDialog) {
                showReply("Falta el token del puente. Revisa Config.", false);
            }
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/musica");
                    final JSONArray tracks = resp.optJSONArray("musica");
                    ui.post(new Runnable() {
                        public void run() {
                            musicFiles.clear();
                            musicNames.clear();
                            musicCovers.clear();
                            if (tracks != null) {
                                for (int i = 0; i < tracks.length(); i++) {
                                    JSONObject t = tracks.optJSONObject(i);
                                    if (t == null) continue;
                                    musicFiles.add(t.optString("file", ""));
                                    musicNames.add(t.optString("name",
                                            prettyVideoName(
                                                    t.optString("file", ""))));
                                    // Puente viejo sin cover: "" y
                                    // placeholder, sin romper nada.
                                    musicCovers.add(t.optString("cover", ""));
                                }
                            }
                            if (musicFiles.isEmpty()) {
                                musicTrackView.setText("Sin música todavía");
                            } else if (musicIndex < 0) {
                                musicTrackView.setText(musicNames.get(0));
                            }
                            updateMusicCover();
                            statusView.setText("●  Puente conectado");
                            populateMusicCard();
                            if (showDialog) showMusicDialog();
                        }
                    });
                } catch (AuthException e) {
                    if (showDialog) {
                        bridgeError("El puente no aceptó el token. Revisa Config.");
                    }
                } catch (Exception e) {
                    if (showDialog) {
                        bridgeError("No pude pedir la música al puente en tu PC. "
                                + "Revisa que esté encendida y en la misma red.");
                    }
                }
            }
        }).start();
    }

    /** Lista de pistas dentro de la tarjeta (v7.6, tarjeta alta).
     *  v8.3: miniatura 30dp por pista (o placeholder ♪) sin
     *  cambiar el alto de fila de forma apreciable. */
    private void populateMusicCard() {
        if (musicListBox == null) return;
        musicListBox.removeAllViews();
        for (int i = 0; i < musicFiles.size(); i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(5), dp(4), dp(5));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { playMusic(index); }
            });
            FrameLayout thumbFrame = new FrameLayout(this);
            thumbFrame.setBackgroundDrawable(new GlassDrawable(false, 8,
                    Color.rgb(34, 34, 34)));
            TextView thumbNote = bigText(15,
                    i == musicIndex ? RED : GRAY);
            thumbNote.setTypeface(medium());
            thumbNote.setGravity(Gravity.CENTER);
            thumbNote.setText("♪");
            thumbFrame.addView(thumbNote, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            PosterView thumb = new PosterView(this, 8);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumbFrame.addView(thumb, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            row.addView(thumbFrame, margins(
                    lp(dp(30), dp(30), 0f), 0, 0, 10, 0));
            loadCoverInto(i < musicCovers.size()
                    ? musicCovers.get(i) : "", thumb, false);
            TextView item = bigText(15, i == musicIndex
                    ? RED : Color.argb(220, 255, 255, 255));
            item.setSingleLine(true);
            item.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.setText(musicNames.get(i));
            row.addView(item, lp(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            musicListBox.addView(row, lp(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
            if (i < musicFiles.size() - 1) {
                musicListBox.addView(divider(), lp(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        Math.max(1, dp(1)), 0f));
            }
        }
    }

    /** Portada de la pista mostrada (la que suena o, antes de
     *  reproducir, la primera, igual que el título). Sin portada
     *  o sin pistas: se limpia y se ve el placeholder. */
    private void updateMusicCover() {
        if (musicCoverView == null) return;
        int idx = musicIndex >= 0 ? musicIndex
                : (musicFiles.isEmpty() ? -1 : 0);
        String cover = idx >= 0 && idx < musicCovers.size()
                ? musicCovers.get(idx) : "";
        loadCoverInto(cover, musicCoverView, true);
    }

    /** Carga una portada desde /cover con caché en memoria.
     *  main=true protege contra respuestas viejas al cambiar de
     *  pista rápido (generación); las miniaturas no lo necesitan
     *  porque cada fila tiene su propia vista. Mientras carga (o
     *  si no hay portada) se ve el placeholder de atrás. */
    private void loadCoverInto(final String cover,
                               final ImageView target,
                               final boolean main) {
        final int generation = main ? ++musicCoverGeneration : 0;
        if (cover == null || cover.length() == 0) {
            target.setImageBitmap(null);
            return;
        }
        Bitmap cached = coverCache.get(cover);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        target.setImageBitmap(null);
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] data = getBytes("/cover?file="
                            + URLEncoder.encode(cover, "UTF-8"));
                    final Bitmap bmp = decodeBounded(data, 256, 256);
                    if (bmp == null) return;
                    ui.post(new Runnable() {
                        public void run() {
                            if (coverCache.size() > 16) {
                                coverCache.clear();
                            }
                            coverCache.put(cover, bmp);
                            if (!main
                                    || generation == musicCoverGeneration) {
                                target.setImageBitmap(bmp);
                            }
                        }
                    });
                } catch (Exception ignored) { }
            }
        }).start();
    }

    /** Como decodeSampled, pero para imágenes chicas (portadas):
     *  no decodificar un jpg enorme a tamaño wallpaper. */
    private Bitmap decodeSampledTo(byte[] data, int maxDim) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxDim
                && bounds.outHeight / (sample * 2) >= maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
    }

    private void showMusicList() {
        if (musicFiles.isEmpty()) fetchMusicList(true);
        else showMusicDialog();
    }

    private void showMusicDialog() {
        if (musicFiles.isEmpty()) {
            showReply("No hay música todavía. Pon archivos MP3 o M4A en la "
                    + "carpeta musica de tu PC, junto al puente, y vuelve a "
                    + "tocar Música.", false);
            return;
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(BG);
        list.setPadding(dp(20), dp(16), dp(20), dp(16));
        TextView header = bigText(30, Color.WHITE);
        header.setText("Música");
        header.setTypeface(light());
        list.addView(header, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 14));
        final AlertDialog[] dialogRef = new AlertDialog[1];
        for (int i = 0; i < musicFiles.size(); i++) {
            final int index = i;
            TextView item = listRow("♪    " + musicNames.get(i));
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                    playMusic(index);
                }
            });
            list.addView(item, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
            list.addView(divider(), lp(
                    LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)), 0f));
        }
        Button close = ghostButton("Cerrar");
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            }
        });
        list.addView(close, margins(
                lp(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 16, 0, 0));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(list);
        dialogRef[0] = new AlertDialog.Builder(this).setView(scroll).create();
        dialogRef[0].show();
    }

    private int musicDurationMs() {
        if (musicPlayer == null) return 0;
        try {
            int d = musicPlayer.getDuration();
            return d > 0 ? d : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private void playMusic(final int index) {
        if (index < 0 || index >= musicFiles.size()) return;
        if (tts != null) tts.stop();
        musicIndex = index;
        final int generation = ++musicGeneration;
        musicErrorView.setVisibility(View.GONE);
        musicTrackView.setText(musicNames.get(index));
        updateMusicCover();
        populateMusicCard();
        musicTimeView.setText("Cargando…");
        musicSeek.setProgress(0);
        musicPreparing = true;
        try {
            if (musicPlayer != null) {
                musicPlayer.reset();
            } else {
                musicPlayer = new MediaPlayer();
            }
            musicPlayer.setAudioStreamType(AudioManager.STREAM_MUSIC);
            String url = bridgeUrl() + "/audio?file="
                    + URLEncoder.encode(musicFiles.get(index), "UTF-8")
                    + "&token=" + URLEncoder.encode(token(), "UTF-8");
            musicPlayer.setDataSource(url);
            musicPlayer.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer mp) {
                    if (generation != musicGeneration) return;
                    musicPreparing = false;
                    musicErrorView.setVisibility(View.GONE);
                    int duration = musicDurationMs();
                    if (duration > 0) musicSeek.setMax(duration);
                    mp.start();
                    musicPlayButton.setText("❚❚");
                    updateAmbientMusic();
                }
            });
            musicPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer mp) {
                    // Avanza sola a la siguiente pista.
                    if (musicIndex + 1 < musicFiles.size()) {
                        playMusic(musicIndex + 1);
                    } else {
                        musicPlayButton.setText("▶");
                        musicTimeView.setText(formatTime(musicDurationMs())
                                + " / " + formatTime(musicDurationMs()));
                        updateAmbientMusic();
                    }
                }
            });
            musicPlayer.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    // Error transitorio de streaming: si la pista ya suena
                    // o empieza a sonar, no se marca fallo. Solo se avisa
                    // en la tarjeta de música si tras esperar no reproduce.
                    if (generation != musicGeneration) return true;
                    try {
                        if (mp.isPlaying()) {
                            musicErrorView.setVisibility(View.GONE);
                            return true;
                        }
                    } catch (Exception ignored) { }
                    ui.postDelayed(new Runnable() {
                        public void run() {
                            if (generation != musicGeneration
                                    || musicPlayer == null) return;
                            boolean playing = false;
                            try { playing = musicPlayer.isPlaying(); }
                            catch (Exception ignored) { }
                            if (playing) {
                                musicErrorView.setVisibility(View.GONE);
                                musicPlayButton.setText("❚❚");
                            } else if (!musicPreparing) {
                                musicPlayButton.setText("▶");
                                musicErrorView.setText("No pude reproducir "
                                        + "esta pista (MP3 o M4A).");
                                musicErrorView.setVisibility(View.VISIBLE);
                            }
                        }
                    }, 1800);
                    return true;
                }
            });
            musicPlayer.prepareAsync();
        } catch (Exception e) {
            musicPreparing = false;
            musicPlayButton.setText("▶");
            musicErrorView.setText("No pude reproducir esta pista (MP3 o M4A).");
            musicErrorView.setVisibility(View.VISIBLE);
        }
    }

    private void toggleMusic() {
        if (musicFiles.isEmpty()) {
            showMusicList();
            return;
        }
        if (musicPlayer == null || musicIndex < 0) {
            playMusic(0);
            return;
        }
        try {
            if (musicPlayer.isPlaying()) {
                musicPlayer.pause();
                musicPlayButton.setText("▶");
            } else if (!musicPreparing) {
                musicPlayer.start();
                musicPlayButton.setText("❚❚");
            }
            updateAmbientMusic();
        } catch (Exception e) {
            playMusic(Math.max(0, musicIndex));
        }
    }

    private void stepMusic(int delta) {
        if (musicFiles.isEmpty()) {
            showMusicList();
            return;
        }
        int next = musicIndex + delta;
        if (next < 0) next = musicFiles.size() - 1;
        if (next >= musicFiles.size()) next = 0;
        playMusic(next);
    }

    private void pauseMusic() {
        if (musicPlayer == null) return;
        try {
            if (musicPlayer.isPlaying()) {
                musicPlayer.pause();
                musicPlayButton.setText("▶");
            }
            updateAmbientMusic();
        } catch (Exception ignored) { }
    }

    private void startMusicProgress() {
        if (musicProgressRunnable == null) {
            musicProgressRunnable = new Runnable() {
                public void run() {
                    if (ambientActive) return;
                    updateMusicProgressOnce();
                    ui.postDelayed(this, 500);
                }
            };
        }
        ui.removeCallbacks(musicProgressRunnable);
        if (!ambientActive) ui.post(musicProgressRunnable);
    }

    private void stopMusicProgress() {
        if (musicProgressRunnable != null) {
            ui.removeCallbacks(musicProgressRunnable);
        }
    }

    private void updateMusicProgressOnce() {
        if (musicPlayer != null && !musicSeeking) {
            try {
                int duration = musicDurationMs();
                if (duration > 0 && musicPlayer.isPlaying()
                        && musicErrorView.getVisibility() == View.VISIBLE) {
                    musicErrorView.setVisibility(View.GONE);
                }
                if (duration > 0) {
                    musicSeek.setMax(duration);
                    musicSeek.setProgress(musicPlayer.getCurrentPosition());
                    musicTimeView.setText(
                            formatTime(musicPlayer.getCurrentPosition())
                                    + " / " + formatTime(duration));
                }
            } catch (Exception ignored) { }
        }
    }

    private void populateVideoCard(JSONArray videos) {
        videoListBox.removeAllViews();
        if (videos == null || videos.length() == 0) {
            TextView hint = bigText(16, Color.argb(175, 255, 255, 255));
            hint.setText("Sin videos todavía. Pon MP4 en la carpeta "
                    + "videos de tu PC.");
            videoListBox.addView(hint, margins(
                    lp(LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 8, 0, 0));
            return;
        }
        int shown = Math.min(4, videos.length());
        for (int i = 0; i < shown; i++) {
            JSONObject v = videos.optJSONObject(i);
            if (v == null) continue;
            final String file = v.optString("file", "");
            final String name = v.optString("name", prettyVideoName(file));
            videoListBox.addView(videoRow(file, name, "", true), lp(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
            if (i < shown - 1) {
                videoListBox.addView(divider(), lp(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        Math.max(1, dp(1)), 0f));
            }
        }
    }

    // ---------- reloj y animación ----------

    private void startClock() {
        if (clockRunnable == null) {
            clockRunnable = new Runnable() {
                public void run() {
                    java.util.Calendar c =
                            java.util.Calendar.getInstance();
                    int minuteKey = c.get(java.util.Calendar.DAY_OF_YEAR)
                            * 1440
                            + c.get(java.util.Calendar.HOUR_OF_DAY) * 60
                            + c.get(java.util.Calendar.MINUTE);
                    if (minuteKey != lastClockMinuteKey) {
                        lastClockMinuteKey = minuteKey;
                        String time = String.format(Locale.US,
                                "%02d:%02d",
                                c.get(java.util.Calendar.HOUR_OF_DAY),
                                c.get(java.util.Calendar.MINUTE));
                        clockView.setText(time);
                        int hour = c.get(
                                java.util.Calendar.HOUR_OF_DAY);
                        String greet = hour < 6 ? "Buenas noches"
                                : hour < 12 ? "Buenos días"
                                : hour < 19 ? "Buenas tardes"
                                : "Buenas noches";
                        greetView.setText(userName.length() > 0
                                ? greet + ", " + userName : greet);
                        String[] dias = {"Domingo", "Lunes", "Martes",
                                "Miércoles", "Jueves", "Viernes",
                                "Sábado"};
                        String[] diasMayus = {"DOMINGO", "LUNES",
                                "MARTES", "MIÉRCOLES", "JUEVES",
                                "VIERNES", "SÁBADO"};
                        String[] meses = {"enero", "febrero", "marzo",
                                "abril", "mayo", "junio", "julio",
                                "agosto", "septiembre", "octubre",
                                "noviembre", "diciembre"};
                        dateView.setText(dias[c.get(
                                java.util.Calendar.DAY_OF_WEEK) - 1]
                                + " " + c.get(
                                        java.util.Calendar.DAY_OF_MONTH)
                                + " de " + meses[c.get(
                                        java.util.Calendar.MONTH)]);
                        if (weatherDateView != null) {
                            weatherDateView.setText(weatherDateLabel(c));
                        }
                        if (lastWeather != null) {
                            renderWeather(lastWeather);
                        }
                        long nowMs = System.currentTimeMillis();
                        boolean weatherDateStale = lastWeather == null
                                || !deviceDateKey(c).equals(lastWeather
                                        .optString("fecha_dispositivo",
                                                ""));
                        if (!ambientActive && weatherDateStale
                                && nowMs - lastWeatherFetchAttemptAt
                                        > 5 * 60 * 1000) {
                            fetchClima();
                        }
                        if (ambientClockView != null) {
                            ambientClockView.setText(time);
                            lastAmbientClockText = time;
                            ambientGreetView.setText(greetView.getText());
                            // Fecha viva de abajo.
                            ambientDateView.setText(String.format(
                                    Locale.US, "%02d · %02d · %s",
                                    c.get(java.util.Calendar
                                            .DAY_OF_MONTH),
                                    c.get(java.util.Calendar.MONTH) + 1,
                                    diasMayus[c.get(java.util.Calendar
                                            .DAY_OF_WEEK) - 1]));
                            ambientWeatherView.setText(
                                    weatherTempView.getText()
                                            + "  "
                                            + weatherTextView.getText()
                                            + " · " + weatherCity);
                            updateAmbientMusic();
                        }
                        if (ambientActive && ambientOverlay != null) {
                            getWindow().addFlags(WindowManager
                                    .LayoutParams.FLAG_KEEP_SCREEN_ON);
                            try {
                                if (wakeLock != null
                                        && !wakeLock.isHeld()) {
                                    wakeLock.acquire();
                                }
                            } catch (Exception ignored) { }
                            ambientOverlay.invalidate();
                        }
                    }
                    // Dormir hasta el siguiente minuto: en ambiente
                    // no hay chequeo cada segundo.
                    long delay = 60000L
                            - (c.get(java.util.Calendar.SECOND) * 1000L
                                    + c.get(java.util.Calendar
                                            .MILLISECOND)) + 75L;
                    if (delay < 250L) delay += 60000L;
                    ui.postDelayed(this, delay);
                }
            };
        }
        ui.removeCallbacks(clockRunnable);
        ui.post(clockRunnable);
    }

    private void startOrbAnimation() {
        if (orbRunnable == null) {
            orbRunnable = new Runnable() {
                public void run() {
                    if (ambientActive || playerOpen) return;
                    if (orb.state == STATE_LISTENING) orb.phase += 6f;
                    else if (orb.state == STATE_THINKING) orb.phase += 3f;
                    else orb.phase += 0.6f;
                    if (orb.phase >= 360f) orb.phase -= 360f;
                    orb.invalidate();
                    ui.postDelayed(this, 80);
                }
            };
        }
        ui.removeCallbacks(orbRunnable);
        if (!ambientActive && !playerOpen) ui.post(orbRunnable);
    }

    private void stopOrbAnimation() {
        if (orbRunnable != null) ui.removeCallbacks(orbRunnable);
    }

    private void setState(final int state, final String hint) {
        ui.post(new Runnable() {
            public void run() {
                orb.state = state;
                if (state != STATE_LISTENING) orb.level = 0f;
                hintView.setText(tracked(state == STATE_LISTENING
                        ? "TE ESCUCHO"
                        : state == STATE_THINKING ? "PENSANDO"
                                : assistantName.toUpperCase(Locale.US)));
                hintView.setTextColor(state == STATE_LISTENING
                        ? ACCENT
                        : state == STATE_THINKING ? Color.WHITE : GRAY);
                if (state == STATE_IDLE && saidView != null
                        && saidView.getText().toString().startsWith("(")) {
                    saidView.setText("Pregúntale a " + assistantName + "…");
                }
                micButton.setText(state == STATE_LISTENING
                        ? "Detener" : "Hablar");
                // Primario rojo intenso (v6); en vivo un tono más vivo.
                micButton.setBackgroundDrawable(new GlassDrawable(false, 28,
                        state == STATE_LISTENING ? ACCENT : RED));
                micButton.setTextColor(Color.WHITE);
            }
        });
    }

    // ---------- configuración ----------

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String bridgeUrl() {
        String u = prefs().getString("bridge", DEFAULT_BRIDGE);
        if (u == null) u = DEFAULT_BRIDGE;
        u = u.trim();
        while (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u;
    }

    private String token() {
        String t = prefs().getString("token", "");
        return t == null ? "" : t.trim().toLowerCase(Locale.US);
    }

    private void updateStatus() {
        statusView.setText(token().length() > 0
                ? "●  Puente configurado" : "○  Falta el token (Config)");
    }

    private int ambientIdleMinutes() {
        int minutes = prefs().getInt("ambient_idle_minutes",
                AMBIENT_IDLE_DEFAULT_MINUTES);
        if (minutes == 0 || minutes == 1 || minutes == 3
                || minutes == 5 || minutes == 10 || minutes == 15) {
            return minutes;
        }
        return AMBIENT_IDLE_DEFAULT_MINUTES;
    }

    private void showConfigDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(12), dp(24), dp(4));
        final EditText urlIn = new EditText(this);
        urlIn.setText(bridgeUrl());
        urlIn.setHint("http://IP-DE-TU-PC:8765");
        urlIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        urlIn.setTypeface(light());
        urlIn.setSingleLine(true);
        final EditText tokenIn = new EditText(this);
        tokenIn.setText(token());
        tokenIn.setHint("Token de la ventana del puente");
        tokenIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        tokenIn.setTypeface(light());
        tokenIn.setSingleLine(true);
        box.addView(label("DIRECCIÓN DEL PUENTE", GRAY));
        box.addView(urlIn);
        box.addView(label("TOKEN", GRAY));
        box.addView(tokenIn);
        box.addView(label("AMBIENTE AUTOMÁTICO SIN USO", GRAY));
        final String[] idleLabels = {"1 minuto", "3 minutos",
                "5 minutos", "10 minutos", "15 minutos", "Nunca"};
        final int[] idleValues = {1, 3, 5, 10, 15, 0};
        final Spinner idleSpinner = new Spinner(this);
        ArrayAdapter<String> idleAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, idleLabels);
        idleAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        idleSpinner.setAdapter(idleAdapter);
        int currentIdle = ambientIdleMinutes();
        for (int i = 0; i < idleValues.length; i++) {
            if (idleValues[i] == currentIdle) idleSpinner.setSelection(i);
        }
        box.addView(idleSpinner);
        new AlertDialog.Builder(this)
                .setTitle("Configuración")
                .setView(box)
                .setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        int idleMinutes = idleValues[
                                idleSpinner.getSelectedItemPosition()];
                        prefs().edit()
                                .putString("bridge", urlIn.getText().toString().trim())
                                .putString("token", tokenIn.getText().toString()
                                        .trim().toLowerCase(Locale.US))
                                .putInt("ambient_idle_minutes", idleMinutes)
                                .commit();
                        updateStatus();
                        resetIdleTimer();
                        showReply(idleMinutes == 0
                                ? "Guardado. El ambiente automático quedó apagado."
                                : "Guardado. El ambiente entrará tras "
                                        + idleMinutes
                                        + (idleMinutes == 1
                                                ? " minuto" : " minutos")
                                        + " sin uso.", false);
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }


    // ---------- wallpapers alojados en el puente (v7) ----------

    private static final int REQ_PICK_WALLPAPER = 77;

    private File wallpaperCacheFile() {
        return new File(getFilesDir(), "wallpaper-cache.jpg");
    }

    private Bitmap decodeSampled(byte[] data) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= 1280
                && bounds.outHeight / (sample * 2) >= 800) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
    }

    private Bitmap loadWallpaperBitmap() {
        try {
            File cache = wallpaperCacheFile();
            if (cache.exists() && cache.length() > 0) {
                java.io.FileInputStream in = new java.io.FileInputStream(cache);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[32768];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
                Bitmap bmp = decodeSampled(out.toByteArray());
                if (bmp != null) return bmp;
            }
        } catch (Exception ignored) { }
        try {
            return BitmapFactory.decodeResource(getResources(), R.drawable.fondo);
        } catch (Exception e) { return null; }
    }

    private void applyWallpaperBitmap(final Bitmap bmp) {
        if (fondoView == null || bmp == null) return;
        ui.post(new Runnable() {
            public void run() { fondoView.setImageBitmap(bmp); }
        });
    }

    private void saveAndApplyWallpaper(byte[] data, String name) throws Exception {
        Bitmap bmp = decodeSampled(data);
        if (bmp == null) throw new Exception("imagen no válida");
        FileOutputStream out = new FileOutputStream(wallpaperCacheFile());
        out.write(data);
        out.close();
        prefs().edit().putString("wallpaper", name).commit();
        applyWallpaperBitmap(bmp);
    }

    /** Como getBytes pero corta si la imagen pasa el tope
     *  (un poster gigante no debe llenar el heap KitKat). */
    private byte[] getBytesCapped(String path, int maxBytes)
            throws Exception {
        String sep = path.contains("?") ? "&" : "?";
        HttpURLConnection conn = open(bridgeUrl() + path + sep
                + "token=" + URLEncoder.encode(token(), "UTF-8"));
        conn.setRequestProperty("X-Tablet-Token", token());
        int code = conn.getResponseCode();
        if (code == 401) throw new AuthException();
        if (code != 200) throw new Exception("HTTP " + code);
        InputStream in = new BufferedInputStream(conn.getInputStream());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            if (out.size() + n > maxBytes) {
                in.close();
                conn.disconnect();
                throw new Exception("imagen demasiado grande");
            }
            out.write(buf, 0, n);
        }
        in.close();
        conn.disconnect();
        return out.toByteArray();
    }

    private byte[] getBytes(String path) throws Exception {
        String sep = path.contains("?") ? "&" : "?";
        HttpURLConnection conn = open(bridgeUrl() + path + sep + "token="
                + URLEncoder.encode(token(), "UTF-8"));
        conn.setRequestProperty("X-Tablet-Token", token());
        int code = conn.getResponseCode();
        if (code == 401) throw new AuthException();
        if (code != 200) throw new Exception("HTTP " + code);
        InputStream in = new BufferedInputStream(conn.getInputStream());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[32768];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        conn.disconnect();
        return out.toByteArray();
    }

    // ---------- actualizaciones dentro de la app (v7.2) ----------
    // Ventanita estilo videos: el puente aloja la app nueva (/app.apk) y
    // dice su versión en /version (version.txt); aquí se compara con la
    // instalada, se descarga con % y se abre el instalador de Android.

    private int installedVersionCode() {
        try {
            PackageInfo info = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            return info.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    private String installedVersionName() {
        try {
            PackageInfo info = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            return info.versionName != null ? info.versionName : "?";
        } catch (Exception e) {
            return "?";
        }
    }

    private File updateApkFile() {
        String base = "mr-coffee-xoom-v1.apk";
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS), "TheDotDashboard");
            if (!dir.exists()) dir.mkdirs();
            if (dir.exists() && dir.canWrite()) return new File(dir, base);
        } catch (Exception ignored) { }
        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir != null) {
                if (!dir.exists()) dir.mkdirs();
                return new File(dir, base);
            }
        } catch (Exception ignored) { }
        return new File(getFilesDir(), base);
    }

    private void installUpdate(final File apk, final TextView note) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.fromFile(apk),
                    "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            note.setText("Descargué la actualización pero no pude abrir el "
                    + "instalador. Quedó guardada en " + apk.getAbsolutePath()
                    + "; ábrela desde un explorador de archivos.");
            note.setTextColor(ACCENT);
        }
    }

    private void showUpdateDialog() {
        final int myCode = installedVersionCode();
        final String myName = installedVersionName();
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG);
        box.setPadding(dp(24), dp(20), dp(24), dp(20));
        TextView header = bigText(28, Color.WHITE);
        header.setText("Actualización");
        box.addView(header, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 8));
        final TextView note = bigText(16, GRAY);
        note.setText("Versión instalada: " + myName + " (" + myCode + ").\n"
                + "Buscando la versión alojada en tu PC…");
        box.addView(note, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 14));
        final Button action = bigButton("Descargar actualización",
                RED, Color.WHITE);
        action.setVisibility(View.GONE);
        box.addView(action, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 0, 0, 10));
        final AlertDialog[] dialogRef = new AlertDialog[1];
        Button close = ghostButton("Cerrar");
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            }
        });
        box.addView(close, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
        dialogRef[0] = new AlertDialog.Builder(this).setView(box).create();
        dialogRef[0].show();
        checkUpdate(myCode, myName, note, action, dialogRef);
    }

    private void checkUpdate(final int myCode, final String myName,
                             final TextView note, final Button action,
                             final AlertDialog[] dialogRef) {
        if (token().length() == 0) {
            note.setText("Versión instalada: " + myName + " (" + myCode + ").\n"
                    + "Falta el token del puente. Revisa Config y vuelve "
                    + "a tocar Actualizar.");
            note.setTextColor(ACCENT);
            action.setVisibility(View.GONE);
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/version");
                    if (resp.has("error")) {
                        ui.post(new Runnable() {
                            public void run() {
                                note.setText("Versión instalada: " + myName
                                        + " (" + myCode + ").\n"
                                        + "Tu PC no anuncia ninguna versión "
                                        + "todavía (falta version.txt junto "
                                        + "al puente). Reinicia el puente "
                                        + "cuando haya actualización.");
                                note.setTextColor(ACCENT);
                                action.setVisibility(View.GONE);
                            }
                        });
                        return;
                    }
                    final int availCode = resp.optInt("versionCode", 0);
                    final String availName = resp.optString("versionName",
                            String.valueOf(availCode));
                    ui.post(new Runnable() {
                        public void run() {
                            if (availCode <= myCode) {
                                note.setText("Ya tienes la última versión: "
                                        + myName + " (" + myCode + ").");
                                note.setTextColor(GRAY);
                                action.setVisibility(View.GONE);
                                return;
                            }
                            File apk = updateApkFile();
                            boolean already = apk.exists() && apk.length() > 0
                                    && prefs().getInt("updateCode", 0)
                                            == availCode;
                            if (already) {
                                note.setText("Hay una versión nueva: "
                                        + availName + " (" + availCode
                                        + "). Tú tienes " + myName + " ("
                                        + myCode + ").\nYa está descargada "
                                        + "en la tablet.");
                                note.setTextColor(GRAY);
                                action.setText("Instalar");
                                action.setEnabled(true);
                                action.setVisibility(View.VISIBLE);
                                final File ready = apk;
                                action.setOnClickListener(
                                        new View.OnClickListener() {
                                    public void onClick(View v) {
                                        installUpdate(ready, note);
                                    }
                                });
                                return;
                            }
                            note.setText("Hay una versión nueva: " + availName
                                    + " (" + availCode + "). Tú tienes "
                                    + myName + " (" + myCode + ").");
                            note.setTextColor(GRAY);
                            action.setText("Descargar actualización");
                            action.setEnabled(!downloadingUpdate);
                            action.setVisibility(View.VISIBLE);
                            action.setOnClickListener(
                                    new View.OnClickListener() {
                                public void onClick(View v) {
                                    downloadUpdate(availCode, availName,
                                            note, action, dialogRef);
                                }
                            });
                        }
                    });
                } catch (AuthException e) {
                    ui.post(new Runnable() {
                        public void run() {
                            note.setText("Versión instalada: " + myName
                                    + " (" + myCode + ").\n"
                                    + "El puente no aceptó el token. "
                                    + "Revisa Config.");
                            note.setTextColor(ACCENT);
                            action.setVisibility(View.GONE);
                        }
                    });
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            note.setText("Versión instalada: " + myName
                                    + " (" + myCode + ").\n"
                                    + "No pude hablar con el puente en tu "
                                    + "PC. Revisa que esté encendida y la "
                                    + "ventana del puente abierta.");
                            note.setTextColor(ACCENT);
                            action.setText("Volver a revisar");
                            action.setEnabled(true);
                            action.setVisibility(View.VISIBLE);
                            action.setOnClickListener(
                                    new View.OnClickListener() {
                                public void onClick(View v) {
                                    note.setText("Versión instalada: "
                                            + myName + " (" + myCode + ").\n"
                                            + "Buscando otra vez…");
                                    note.setTextColor(GRAY);
                                    action.setVisibility(View.GONE);
                                    checkUpdate(myCode, myName, note,
                                            action, dialogRef);
                                }
                            });
                        }
                    });
                }
            }
        }).start();
    }

    private void downloadUpdate(final int availCode, final String availName,
                                final TextView note, final Button action,
                                final AlertDialog[] dialogRef) {
        if (downloadingUpdate) return;
        downloadingUpdate = true;
        action.setEnabled(false);
        action.setText("↓ 0%");
        note.setText("Descargando la versión " + availName + " desde tu PC…");
        note.setTextColor(GRAY);
        new Thread(new Runnable() {
            public void run() {
                HttpURLConnection conn = null;
                File dest = updateApkFile();
                File part = new File(dest.getParentFile(),
                        dest.getName() + ".part");
                try {
                    conn = (HttpURLConnection) new URL(
                            bridgeUrl() + "/app.apk").openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(30000);
                    int code = conn.getResponseCode();
                    if (code != 200) throw new Exception("HTTP " + code);
                    long total = conn.getContentLength();
                    InputStream in = new BufferedInputStream(
                            conn.getInputStream());
                    FileOutputStream out = new FileOutputStream(part);
                    byte[] buf = new byte[65536];
                    long done = 0;
                    int lastPct = -1;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            final int pct = (int) (done * 100 / total);
                            if (pct != lastPct) {
                                lastPct = pct;
                                ui.post(new Runnable() {
                                    public void run() {
                                        action.setText("↓ " + pct + "%");
                                    }
                                });
                            }
                        }
                    }
                    out.flush();
                    out.close();
                    in.close();
                    if (done <= 0 || (total > 0 && done != total)) {
                        throw new Exception("descarga incompleta");
                    }
                    if (dest.exists()) dest.delete();
                    if (!part.renameTo(dest)) throw new Exception("rename");
                    prefs().edit().putInt("updateCode", availCode).commit();
                    final File ready = dest;
                    ui.post(new Runnable() {
                        public void run() {
                            downloadingUpdate = false;
                            note.setText("✓ Versión " + availName
                                    + " descargada. Toca Instalar y acepta "
                                    + "en la pantalla de Android; tu "
                                    + "configuración se conserva.");
                            note.setTextColor(GRAY);
                            action.setText("Instalar");
                            action.setEnabled(true);
                            action.setVisibility(View.VISIBLE);
                            action.setOnClickListener(
                                    new View.OnClickListener() {
                                public void onClick(View v) {
                                    installUpdate(ready, note);
                                }
                            });
                            if (dialogRef[0] == null
                                    || !dialogRef[0].isShowing()) {
                                showReply("Actualización " + availName
                                        + " descargada. Toca Actualizar "
                                        + "para instalarla.", false);
                            }
                        }
                    });
                } catch (Exception e) {
                    try { if (part.exists()) part.delete(); }
                    catch (Exception ignored) { }
                    ui.post(new Runnable() {
                        public void run() {
                            downloadingUpdate = false;
                            note.setText("No pude descargar la "
                                    + "actualización. Revisa que tu PC y "
                                    + "el puente estén encendidos e "
                                    + "inténtalo otra vez.");
                            note.setTextColor(ACCENT);
                            action.setText("↓ Reintentar");
                            action.setEnabled(true);
                            action.setVisibility(View.VISIBLE);
                            action.setOnClickListener(
                                    new View.OnClickListener() {
                                public void onClick(View v) {
                                    downloadUpdate(availCode, availName,
                                            note, action, dialogRef);
                                }
                            });
                        }
                    });
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        }).start();
    }

    private void showWallpapersDialog() {
        if (token().length() == 0) {
            showReply("Falta el token del puente. Revisa Config.", false);
            return;
        }
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(BG);
        list.setPadding(dp(20), dp(16), dp(20), dp(16));
        TextView header = bigText(28, Color.WHITE);
        header.setText("Fondo");
        list.addView(header, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 6));
        final TextView note = bigText(15, GRAY);
        note.setText("Buscando wallpapers en tu PC…");
        list.addView(note, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 4, 0, 4, 12));
        final LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        list.addView(rows);
        final AlertDialog[] dialogRef = new AlertDialog[1];
        Button upload = bigButton("Subir wallpaper", RED, Color.WHITE);
        upload.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (dialogRef[0] != null) dialogRef[0].dismiss();
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                try {
                    startActivityForResult(
                            Intent.createChooser(pick, "Elige una imagen"),
                            REQ_PICK_WALLPAPER);
                } catch (Exception e) {
                    showReply("No encontré una app para elegir imágenes en la tablet.", false);
                }
            }
        });
        list.addView(upload, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 14, 0, 10));
        Button def = ghostButton("Fondo por defecto");
        def.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { wallpaperCacheFile().delete(); } catch (Exception ignored) { }
                prefs().edit().remove("wallpaper").commit();
                applyWallpaperBitmap(BitmapFactory.decodeResource(
                        getResources(), R.drawable.fondo));
                if (dialogRef[0] != null) dialogRef[0].dismiss();
                showReply("Fondo por defecto puesto.", false);
            }
        });
        list.addView(def, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(list);
        dialogRef[0] = new AlertDialog.Builder(this).setView(scroll).create();
        dialogRef[0].show();

        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject resp = getJson("/wallpapers");
                    final JSONArray items = resp.optJSONArray("wallpapers");
                    ui.post(new Runnable() {
                        public void run() {
                            if (items == null || items.length() == 0) {
                                note.setText("No hay wallpapers alojados todavía. "
                                        + "Sube uno desde la tablet o pon JPG/PNG en "
                                        + "la carpeta wallpapers de tu PC.");
                                return;
                            }
                            note.setText("Toca uno para ponerlo de fondo:");
                            for (int i = 0; i < items.length(); i++) {
                                JSONObject w = items.optJSONObject(i);
                                if (w == null) continue;
                                final String file = w.optString("file", "");
                                final String name = w.optString("name",
                                        prettyVideoName(file));
                                LinearLayout row = new LinearLayout(MainActivity.this);
                                row.setOrientation(LinearLayout.HORIZONTAL);
                                row.setGravity(Gravity.CENTER_VERTICAL);
                                row.setPadding(dp(4), dp(8), dp(4), dp(8));
                                final ImageView thumb = new ImageView(MainActivity.this);
                                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                thumb.setBackgroundColor(CHIP);
                                row.addView(thumb, margins(lp(dp(160), dp(100), 0f),
                                        0, 0, 16, 0));
                                TextView label = bigText(18, Color.WHITE);
                                label.setText(name + (file.equals(prefs()
                                        .getString("wallpaper", "")) ? "   ✓" : ""));
                                row.addView(label, lp(0,
                                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                                row.setClickable(true);
                                row.setOnClickListener(new View.OnClickListener() {
                                    public void onClick(View v) {
                                        if (dialogRef[0] != null) dialogRef[0].dismiss();
                                        applyHostedWallpaper(file, name);
                                    }
                                });
                                rows.addView(row);
                                rows.addView(divider(), lp(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        Math.max(1, dp(1)), 0f));
                                loadThumb(thumb, file);
                            }
                        }
                    });
                } catch (AuthException e) {
                    ui.post(new Runnable() {
                        public void run() {
                            note.setText("El puente no aceptó el token. Revisa Config.");
                        }
                    });
                } catch (Exception e) {
                    ui.post(new Runnable() {
                        public void run() {
                            note.setText("No pude hablar con el puente en tu PC. "
                                    + "Revisa que esté encendida, con la ventana "
                                    + "del puente abierta y en la misma red.");
                        }
                    });
                }
            }
        }).start();
    }

    private void loadThumb(final ImageView thumb, final String file) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] data = getBytes("/wallpaper?file="
                            + URLEncoder.encode(file, "UTF-8"));
                    final Bitmap bmp = decodeSampled(data);
                    if (bmp != null) {
                        ui.post(new Runnable() {
                            public void run() { thumb.setImageBitmap(bmp); }
                        });
                    }
                } catch (Exception ignored) { }
            }
        }).start();
    }

    private void applyHostedWallpaper(final String file, final String name) {
        showReply("Poniendo el fondo «" + name + "»…", false);
        new Thread(new Runnable() {
            public void run() {
                try {
                    byte[] data = getBytes("/wallpaper?file="
                            + URLEncoder.encode(file, "UTF-8"));
                    saveAndApplyWallpaper(data, file);
                    showReply("Fondo puesto: " + name + ".", false);
                } catch (Exception e) {
                    showReply("No pude bajar ese wallpaper del puente. "
                            + "Revisa tu PC y vuelve a intentarlo.", false);
                }
            }
        }).start();
    }

    protected void onActivityResult(int requestCode, int resultCode,
                                    Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PICK_WALLPAPER
                || resultCode != RESULT_OK || data == null
                || data.getData() == null) return;
        final Uri uri = data.getData();
        showReply("Subiendo tu wallpaper al puente…", false);
        new Thread(new Runnable() {
            public void run() {
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new Exception("sin imagen");
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    in.close();
                    byte[] bytes = out.toByteArray();
                    String type = getContentResolver().getType(uri);
                    String ext = type != null && type.contains("png")
                            ? ".png" : ".jpg";
                    String name = "wallpaper-" + System.currentTimeMillis() + ext;
                    HttpURLConnection conn = open(bridgeUrl()
                            + "/wallpaper?token="
                            + URLEncoder.encode(token(), "UTF-8")
                            + "&name=" + URLEncoder.encode(name, "UTF-8"));
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setRequestProperty("X-Tablet-Token", token());
                    conn.setRequestProperty("Content-Type",
                            ext.equals(".png") ? "image/png" : "image/jpeg");
                    OutputStream os = conn.getOutputStream();
                    os.write(bytes);
                    os.close();
                    int code = conn.getResponseCode();
                    conn.disconnect();
                    if (code == 401) throw new AuthException();
                    if (code != 200) throw new Exception("HTTP " + code);
                    saveAndApplyWallpaper(bytes, name);
                    showReply("Wallpaper subido a tu PC y puesto de fondo.", false);
                } catch (AuthException e) {
                    showReply("El puente no aceptó el token. Revisa Config.", false);
                } catch (Exception e) {
                    showReply("No pude subir el wallpaper. Revisa que tu PC "
                            + "y el puente estén encendidos.", false);
                }
            }
        }).start();
    }

    private void showWriteDialog() {
        final EditText in = new EditText(this);
        in.setHint("Escribe tu pregunta…");
        in.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        in.setTypeface(light());
        in.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(24), dp(12), dp(24), dp(4));
        box.addView(in, lp(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f));
        new AlertDialog.Builder(this)
                .setTitle("Escribir a " + assistantName)
                .setView(box)
                .setPositiveButton("Enviar", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        String text = in.getText().toString().trim();
                        if (text.length() > 0 && !tryTimerTextCommand(text)) {
                            askText(text);
                        }
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ---------- voz: grabar ----------

    private void toggleRecording() {
        if (recording) stopRecording(true);
        else startRecording();
    }

    private void startRecording() {
        pauseMusic();
        int minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) minBuf = 4096;
        try {
            recorder = new AudioRecord(MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, Math.max(minBuf, 8192));
            if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
                showReply("No pude abrir el micrófono de la tablet.", false);
                recorder.release();
                recorder = null;
                return;
            }
        } catch (Exception e) {
            showReply("No pude abrir el micrófono: " + e.getMessage(), false);
            return;
        }
        pcmBuffer = new ByteArrayOutputStream();
        recording = true;
        setState(STATE_LISTENING, "Te escucho… toca otra vez para enviar");
        saidView.setText("(grabando…)");
        final AudioRecord rec = recorder;
        new Thread(new Runnable() {
            public void run() {
                byte[] buf = new byte[4096];
                long started = System.currentTimeMillis();
                long lastVoiceAt = 0;
                boolean heardVoice = false;
                try {
                    rec.startRecording();
                    while (recording) {
                        int n = rec.read(buf, 0, buf.length);
                        if (n > 0) {
                            synchronized (pcmBuffer) {
                                pcmBuffer.write(buf, 0, n);
                            }
                            // Nivel de volumen para el orbe (RMS aprox.).
                            long sum = 0;
                            for (int i = 0; i + 1 < n; i += 2) {
                                int sample = (buf[i] & 0xff) | (buf[i + 1] << 8);
                                sum += (long) sample * sample;
                            }
                            double rms = Math.sqrt(sum / (n / 2.0));
                            if (rms > 700) {
                                heardVoice = true;
                                lastVoiceAt = System.currentTimeMillis();
                            }
                            final float lvl = (float) Math.min(1.0, rms / 9000.0);
                            ui.post(new Runnable() {
                                public void run() { orb.level = lvl; }
                            });
                        }
                        long nowMs = System.currentTimeMillis();
                        if (nowMs - started > MAX_RECORD_MS) {
                            ui.post(new Runnable() {
                                public void run() { stopRecording(true); }
                            });
                            break;
                        }
                    }
                } catch (Exception ignored) { }
            }
        }).start();
    }

    private synchronized void stopRecording(boolean send) {
        if (!recording && recorder == null) return;
        recording = false;
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) { }
            recorder.release();
            recorder = null;
        }
        if (!send) {
            setState(STATE_IDLE, "Tócame y háblame");
            return;
        }
        byte[] pcm;
        synchronized (pcmBuffer) {
            pcm = pcmBuffer.toByteArray();
        }
        if (pcm.length < SAMPLE_RATE / 2) { // menos de ~0.25 s
            setState(STATE_IDLE, "Tócame y háblame");
            showReply("No te oí. Tócame, habla y toca otra vez para enviar.", false);
            return;
        }
        saidView.setText("(mensaje de voz)");
        setState(STATE_THINKING, "Enviando tu voz…");
        final byte[] wav = encodeWav(pcm);
        new Thread(new Runnable() {
            public void run() { sendVoice(wav); }
        }).start();
    }

    private byte[] encodeWav(byte[] pcm) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(44 + pcm.length);
        int byteRate = SAMPLE_RATE * 2;
        writeAscii(out, "RIFF");
        writeIntLE(out, 36 + pcm.length);
        writeAscii(out, "WAVEfmt ");
        writeIntLE(out, 16);
        writeShortLE(out, 1);            // PCM
        writeShortLE(out, 1);            // mono
        writeIntLE(out, SAMPLE_RATE);
        writeIntLE(out, byteRate);
        writeShortLE(out, 2);            // block align
        writeShortLE(out, 16);           // bits
        writeAscii(out, "data");
        writeIntLE(out, pcm.length);
        out.write(pcm, 0, pcm.length);
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String s) {
        for (int i = 0; i < s.length(); i++) out.write((byte) s.charAt(i));
    }

    private void writeIntLE(ByteArrayOutputStream out, int v) {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
        out.write((v >> 16) & 0xff);
        out.write((v >> 24) & 0xff);
    }

    private void writeShortLE(ByteArrayOutputStream out, int v) {
        out.write(v & 0xff);
        out.write((v >> 8) & 0xff);
    }

    // ---------- red ----------

    private void askText(final String text) {
        saidView.setText("“" + text + "”");
        setState(STATE_THINKING, "Pensando…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject body = new JSONObject();
                    body.put("text", text);
                    body.put("device", "old-tablet-app");
                    body.put("token", token());
                    JSONObject resp = postJson(bridgeUrl() + "/ask", body);
                    handleBridgeResponse(resp);
                } catch (AuthException e) {
                    bridgeError("El puente no aceptó el token. Revisa Config.");
                } catch (Exception e) {
                    bridgeError("No pude hablar con el puente en tu PC. "
                            + "Revisa que esté encendida y en la misma red.");
                }
            }
        }).start();
    }

    private void sendVoice(byte[] wav) {
        try {
            HttpURLConnection conn = open(bridgeUrl() + "/voice");
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "audio/wav");
            conn.setRequestProperty("X-Tablet-Token", token());
            conn.setFixedLengthStreamingMode(wav.length);
            OutputStream os = conn.getOutputStream();
            os.write(wav);
            os.close();
            JSONObject resp = readJsonResponse(conn);
            handleBridgeResponse(resp);
        } catch (AuthException e) {
            bridgeError("El puente no aceptó el token. Revisa Config.");
        } catch (Exception e) {
            bridgeError("No pude mandar tu voz al puente en tu PC. "
                    + "Revisa que esté encendida y en la misma red.");
        }
    }

    private void handleBridgeResponse(JSONObject resp) {
        final String reply = resp.optString("reply", "Listo.");
        final String id = resp.optString("id", "");
        ui.post(new Runnable() {
            public void run() {
                statusView.setText("●  Puente conectado");
                if (id.length() == 0) {
                    setState(STATE_IDLE, "Tócame y háblame");
                    showClaudeReply(reply, true);
                } else {
                    replyView.setText(reply);
                    showReplyCard();
                    setState(STATE_THINKING, "Muse está pensando…");
                }
            }
        });
        if (id.length() > 0) pollReply(id);
    }

    private void pollReply(final String id) {
        pendingReplyId = id;
        final int generation = ++pollGeneration;
        new Thread(new Runnable() {
            public void run() {
                for (int i = 0; i < 150; i++) { // ~10 minutos
                    if (generation != pollGeneration) return;
                    try {
                        Thread.sleep(4000);
                        String url = bridgeUrl() + "/reply?id="
                                + URLEncoder.encode(id, "UTF-8")
                                + "&token=" + URLEncoder.encode(token(), "UTF-8");
                        HttpURLConnection conn = open(url);
                        conn.setRequestProperty("X-Tablet-Token", token());
                        JSONObject resp = readJsonResponse(conn);
                        if (!resp.isNull("reply")) {
                            final String reply = resp.optString("reply", "");
                            if (reply.length() > 0) {
                                pendingReplyId = "";
                                ui.post(new Runnable() {
                                    public void run() {
                                        setState(STATE_IDLE, "Tócame y háblame");
                                        showClaudeReply(reply, true);
                                    }
                                });
                                return;
                            }
                        }
                    } catch (Exception ignored) {
                        // Reintentar: el puente puede tardar o parpadear.
                    }
                }
                if (generation == pollGeneration) pendingReplyId = "";
                ui.post(new Runnable() {
                    public void run() {
                        if (!ambientActive) {
                            setState(STATE_IDLE, "Tócame y háblame");
                        }
                    }
                });
            }
        }).start();
    }

    private static class AuthException extends Exception { }

    private HttpURLConnection open(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(20000);
        return conn;
    }

    private JSONObject postJson(String url, JSONObject body) throws Exception {
        HttpURLConnection conn = open(url);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("X-Tablet-Token", token());
        byte[] bytes = body.toString().getBytes("UTF-8");
        OutputStream os = conn.getOutputStream();
        os.write(bytes);
        os.close();
        return readJsonResponse(conn);
    }

    private JSONObject readJsonResponse(HttpURLConnection conn) throws Exception {
        int code = conn.getResponseCode();
        if (code == 401) throw new AuthException();
        InputStream is = code >= 200 && code < 300
                ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            BufferedReader r = new BufferedReader(
                    new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
        }
        conn.disconnect();
        return new JSONObject(sb.toString());
    }

    private void bridgeError(final String msg) {
        ui.post(new Runnable() {
            public void run() {
                setState(STATE_IDLE, "Tócame y háblame");
                statusView.setText("○  Sin conexión con el puente");
                if (replyView != null) replyView.setText(msg);
                showReplyCard();
            }
        });
    }

    /** Muestra la tarjeta flotante de respuesta (hilo UI). */
    private void showReplyCard() {
        if (replyCard == null) return;
        replyCard.setVisibility(View.VISIBLE);
        if (!ambientActive && !playerOpen) {
            replyCard.bringToFront();
        }
    }

    private void showReply(final String msg, final boolean speakIt) {
        ui.post(new Runnable() {
            public void run() {
                if (replyView != null) replyView.setText(msg);
                showReplyCard();
                if (speakIt) speak(msg);
            }
        });
    }


    // ---------- TTS ----------

    private void initTts() {
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) return;
                int r = tts.setLanguage(new Locale("es", "MX"));
                if (r == TextToSpeech.LANG_MISSING_DATA
                        || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    r = tts.setLanguage(new Locale("es"));
                }
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA
                        && r != TextToSpeech.LANG_NOT_SUPPORTED;
            }
        });
    }

    private void speak(String text) {
        if (!ttsReady || tts == null || text == null || text.length() == 0) return;
        HashMap<String, String> params = new HashMap<String, String>();
        params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "dotdashboard");
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params);
    }

    // ---------- modo ambiente (v7.4; fondo fijo v9.5) ----------
    // Sin tocar el tiempo elegido en Config (sin video ni
    // grabación): fondo de ambiente
    // Monolith con la hora dot roja a la izquierda, sin tapar el
    // lado derecho. Tocar regresa. Botón «Ambiente» entra al
    // instante. El fondo del dashboard no cambia.

    private final Runnable idleRunnable = new Runnable() {
        public void run() {
            if (ambientActive || ambientIdleMinutes() == 0) return;
            boolean videoPlaying = (playerOpen && videoView != null
                    && videoView.isPlaying()) || retroPlaying;
            if (recording || videoPlaying || playerOpen || !hasWindowFocus()) {
                ui.postDelayed(this, 30000);
                return;
            }
            enterAmbient();
        }
    };

    private void resetIdleTimer() {
        ui.removeCallbacks(idleRunnable);
        int minutes = ambientIdleMinutes();
        if (!ambientActive && minutes > 0) {
            ui.postDelayed(idleRunnable, minutes * 60L * 1000L);
        }
    }

    private void buildAmbientOverlay(FrameLayout frame) {
        ambientOverlay = new FrameLayout(this);
        ambientOverlay.setBackgroundColor(Color.BLACK);
        ambientOverlay.setVisibility(View.GONE);
        ambientOverlay.setClickable(true);
        ambientOverlay.setFocusable(true);
        ambientImageA = new ImageView(this);
        ambientImageA.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ambientImageB = new ImageView(this);
        ambientImageB.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ambientImageB.setAlpha(0f);
        FrameLayout.LayoutParams full = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        ambientOverlay.addView(ambientImageA, full);
        ambientOverlay.addView(ambientImageB, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        ambientVeil = new View(this);
        // Velo mínimo sobre el fondo de ambiente.
        ambientVeil.setBackgroundColor(Color.argb(18, 0, 0, 0));
        ambientOverlay.addView(ambientVeil, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setClickable(false);
        center.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
        // Columna izquierda sobre el espacio oscuro del fondo.
        center.setPadding(dp(72), dp(24), dp(430), dp(112));
        ambientGreetView = bigText(28, Color.WHITE);
        ambientGreetView.setTypeface(dot());
        ambientGreetView.setGravity(Gravity.LEFT);
        center.addView(ambientGreetView);
        ambientPhraseView = bigText(24, RED);
        ambientPhraseView.setTypeface(medium());
        ambientPhraseView.setGravity(Gravity.LEFT);
        ambientPhraseView.setText(ambientPhrase);
        ambientPhraseView.setVisibility(ambientPhrase.length() > 0
                ? View.VISIBLE : View.GONE);
        center.addView(ambientPhraseView, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 6, 0, 0));
        ambientClockView = bigText(158, RED);
        ambientClockView.setTypeface(dot());
        ambientClockView.setGravity(Gravity.LEFT);
        ambientClockView.setIncludeFontPadding(false);
        ambientClockView.setText("--:--");
        center.addView(ambientClockView);
        ambientWeatherView = bigText(27, RED);
        ambientWeatherView.setTypeface(dot());
        ambientWeatherView.setGravity(Gravity.LEFT);
        center.addView(ambientWeatherView, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 10, 0, 0));
        ambientTimerView = bigText(34, Color.WHITE);
        ambientTimerView.setTypeface(dot());
        ambientTimerView.setGravity(Gravity.LEFT);
        ambientTimerView.setVisibility(View.GONE);
        center.addView(ambientTimerView, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 14, 0, 0));
        ambientDoneView = bigText(26, RED);
        ambientDoneView.setTypeface(medium());
        ambientDoneView.setGravity(Gravity.LEFT);
        ambientDoneView.setVisibility(View.GONE);
        center.addView(ambientDoneView, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 12, 0, 0));
        ambientStopButton = bigButton("Detener", RED, Color.WHITE);
        ambientStopButton.setVisibility(View.GONE);
        ambientStopButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dismissTimerDone(); }
        });
        center.addView(ambientStopButton, margins(lp(dp(220), dp(56), 0f),
                0, 14, 0, 0));
        ambientOverlay.addView(center, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER_VERTICAL | Gravity.LEFT));
        // Fecha viva abajo a la izquierda.
        LinearLayout bottomDate = new LinearLayout(this);
        bottomDate.setOrientation(LinearLayout.HORIZONTAL);
        bottomDate.setGravity(Gravity.CENTER_VERTICAL);
        bottomDate.setClickable(false);
        TextView bottomDot = bigText(18, RED);
        bottomDot.setTypeface(medium());
        bottomDot.setText("●");
        bottomDate.addView(bottomDot);
        ambientDateView = bigText(18, Color.argb(225, 255, 255, 255));
        ambientDateView.setTypeface(medium());
        ambientDateView.setGravity(Gravity.LEFT);
        ambientDateView.setText("-- · -- · ----");
        bottomDate.addView(ambientDateView, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                10, 0, 0, 0));
        FrameLayout.LayoutParams bottomParams =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM | Gravity.LEFT);
        bottomParams.setMargins(dp(64), 0, 0, dp(34));
        ambientOverlay.addView(bottomDate, bottomParams);
        // Tarjeta de música en ambiente: solo si algo está sonando.
        ambientMusicCard = new LinearLayout(this);
        ambientMusicCard.setOrientation(LinearLayout.VERTICAL);
        ambientMusicCard.setClickable(false);
        ambientMusicCard.setPadding(dp(26), dp(20), dp(26), dp(20));
        ambientMusicCard.setBackgroundDrawable(
                new GlassDrawable(false, 24, 0));
        ambientMusicCard.setVisibility(View.GONE);
        LinearLayout musicHeader = new LinearLayout(this);
        musicHeader.setOrientation(LinearLayout.HORIZONTAL);
        musicHeader.setGravity(Gravity.BOTTOM);
        int[] eqHeights = {10, 20, 14, 26, 16};
        for (int i = 0; i < eqHeights.length; i++) {
            View bar = new View(this);
            bar.setBackgroundColor(i % 2 == 0 ? RED : Color.WHITE);
            musicHeader.addView(bar, margins(lp(dp(5),
                    dp(eqHeights[i]), 0f), i == 0 ? 0 : 5, 0, 0, 2));
        }
        TextView sonando = bigText(15, RED);
        sonando.setTypeface(medium());
        sonando.setText("SONANDO");
        musicHeader.addView(sonando, margins(lp(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                18, 0, 0, 0));
        ambientMusicCard.addView(musicHeader);
        ambientMusicTitleView = bigText(23, Color.WHITE);
        ambientMusicTitleView.setTypeface(medium());
        ambientMusicTitleView.setSingleLine(true);
        ambientMusicTitleView.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        ambientMusicCard.addView(ambientMusicTitleView, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 12, 0, 0));
        ambientMusicArtistView = bigText(18,
                Color.argb(200, 255, 255, 255));
        ambientMusicArtistView.setSingleLine(true);
        ambientMusicArtistView.setEllipsize(
                android.text.TextUtils.TruncateAt.END);
        ambientMusicCard.addView(ambientMusicArtistView, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                0, 2, 0, 0));
        LinearLayout progress = new LinearLayout(this);
        progress.setOrientation(LinearLayout.HORIZONTAL);
        progress.setBackgroundColor(Color.argb(55, 255, 255, 255));
        ambientMusicProgressFill = new View(this);
        ambientMusicProgressFill.setBackgroundColor(RED);
        ambientMusicProgressRest = new View(this);
        ambientMusicProgressRest.setBackgroundColor(Color.TRANSPARENT);
        progress.addView(ambientMusicProgressFill,
                lp(0, dp(6), 0.01f));
        progress.addView(ambientMusicProgressRest,
                lp(0, dp(6), 0.99f));
        ambientMusicCard.addView(progress, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(6), 0f),
                0, 14, 0, 0));
        FrameLayout.LayoutParams musicParams =
                new FrameLayout.LayoutParams(dp(424), dp(152),
                        Gravity.BOTTOM | Gravity.RIGHT);
        musicParams.setMargins(0, 0, dp(64), dp(52));
        ambientOverlay.addView(ambientMusicCard, musicParams);
        ambientOverlay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (timerDone) dismissTimerDone();
                exitAmbient();
            }
        });
        frame.addView(ambientOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private Bitmap loadAmbientBitmap() {
        if (ambientBitmap != null && !ambientBitmap.isRecycled()) {
            return ambientBitmap;
        }
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            // RGB_565: mitad de memoria que ARGB_8888.
            // Se decodifica una sola vez y se reutiliza; antes cada
            // entrada a ambiente creaba otro bitmap 1280x800.
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            opts.inPurgeable = true;
            ambientBitmap = BitmapFactory.decodeResource(getResources(),
                    R.drawable.ambiente, opts);
        } catch (Exception ignored) { }
        if (ambientBitmap == null) ambientBitmap = loadWallpaperBitmap();
        return ambientBitmap;
    }

    private void enterAmbient() {
        if (ambientActive || ambientOverlay == null) return;
        if (recording || playerOpen) return;
        if (retroPlaying) stopRetroPlayback();
        ambientActive = true;
        ui.removeCallbacks(idleRunnable);
        pauseBackgroundWorkForAmbient();
        Bitmap bmp = loadAmbientBitmap();
        if (bmp != null) {
            ambientImageA.setImageBitmap(bmp);
            ambientImageA.setAlpha(1f);
            ambientImageB.setImageBitmap(null);
            ambientImageB.setAlpha(0f);
            ambientFrontA = true;
        }
        ambientOverlay.setVisibility(View.VISIBLE);
        ambientOverlay.bringToFront();
        ambientOverlay.requestFocus();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try {
            if (wakeLock != null && !wakeLock.isHeld()) wakeLock.acquire();
        } catch (Exception ignored) { }
        try {
            WindowManager.LayoutParams lpw = getWindow().getAttributes();
            lpw.screenBrightness = 0.45f;
            getWindow().setAttributes(lpw);
        } catch (Exception ignored) { }
        // Fuerza refresco inmediato con la hora local al entrar;
        // después el reloj duerme hasta el siguiente minuto.
        lastClockMinuteKey = -1;
        startClock();
        if (lastWeather != null) renderWeather(lastWeather);
        updateTimerUi();
        updateAmbientMusic();
        // Ambiente fijo con trabajo de fondo
        // cancelado; al tocar, todo se vuelve a actualizar.
    }

    private void exitAmbient() {
        if (!ambientActive) return;
        ambientActive = false;
        ambientOverlay.setVisibility(View.GONE);
        try {
            WindowManager.LayoutParams lpw = getWindow().getAttributes();
            lpw.screenBrightness = -1f; // brillo del sistema
            getWindow().setAttributes(lpw);
        } catch (Exception ignored) { }
        // Al tocar: reloj, orbe, música y todos los paneles se
        // reactivan y se actualizan en ese momento.
        resumeBackgroundWork();
        resetIdleTimer();
    }

    private void updateAmbientMusic() {
        if (ambientMusicCard == null) return;
        boolean playing = false;
        try {
            playing = musicPlayer != null && musicPlayer.isPlaying()
                    && musicIndex >= 0 && musicIndex < musicNames.size();
        } catch (Exception ignored) { }
        if (!playing) {
            ambientMusicCard.setVisibility(View.GONE);
            return;
        }
        String name = musicNames.get(musicIndex);
        String title = name;
        String artist = "";
        int dash = name.indexOf(" - ");
        int emDash = name.indexOf(" \u2014 ");
        if (dash > 0) {
            artist = name.substring(0, dash).trim();
            title = name.substring(dash + 3).trim();
        } else if (emDash > 0) {
            title = name.substring(0, emDash).trim();
            artist = name.substring(emDash + 3).trim();
        }
        ambientMusicTitleView.setText(title);
        ambientMusicArtistView.setText(artist);
        ambientMusicArtistView.setVisibility(artist.length() > 0
                ? View.VISIBLE : View.GONE);
        float frac = 0.01f;
        try {
            int duration = musicDurationMs();
            int pos = musicPlayer.getCurrentPosition();
            if (duration > 0) {
                frac = Math.max(0.01f, Math.min(0.99f,
                        (float) pos / (float) duration));
            }
        } catch (Exception ignored) { }
        ambientMusicProgressFill.setLayoutParams(
                lp(0, dp(6), frac));
        ambientMusicProgressRest.setLayoutParams(
                lp(0, dp(6), 1f - frac));
        ambientMusicCard.setVisibility(View.VISIBLE);
    }

    // ---------- temporizador (v7.4) ----------

    private String formatCountdown(long ms) {
        if (ms < 0) ms = 0;
        long totalSec = (ms + 999) / 1000;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long sec = totalSec % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(Locale.US, "%02d:%02d", m, sec);
    }

    private void restoreTimer() {
        timerEndAt = prefs().getLong("timer_end", 0);
        timerMinutes = prefs().getInt("timer_minutes", 0);
        if (timerEndAt > System.currentTimeMillis()) {
            ui.removeCallbacks(timerTickRunnable);
            ui.post(timerTickRunnable);
        } else {
            timerEndAt = 0;
            prefs().edit().remove("timer_end").remove("timer_minutes").commit();
        }
        updateTimerUi();
    }

    private void startTimer(int minutes) {
        if (minutes < 1) minutes = 1;
        if (minutes > 180) minutes = 180;
        boolean replaced = timerEndAt > System.currentTimeMillis();
        dismissTimerDoneQuiet();
        timerMinutes = minutes;
        timerEndAt = System.currentTimeMillis() + minutes * 60000L;
        prefs().edit().putLong("timer_end", timerEndAt)
                .putInt("timer_minutes", timerMinutes).commit();
        ui.removeCallbacks(timerTickRunnable);
        ui.post(timerTickRunnable);
        updateTimerUi();
        showReply((replaced ? "Temporizador reemplazado: " : "Temporizador de ")
                + minutes + (minutes == 1 ? " minuto" : " minutos")
                + " iniciado.", false);
    }

    private void cancelTimer(boolean announce) {
        timerEndAt = 0;
        prefs().edit().remove("timer_end").remove("timer_minutes").commit();
        ui.removeCallbacks(timerTickRunnable);
        updateTimerUi();
        if (announce) showReply("Temporizador cancelado.", false);
    }

    private final Runnable timerTickRunnable = new Runnable() {
        public void run() {
            if (timerEndAt <= 0) return;
            long left = timerEndAt - System.currentTimeMillis();
            if (left <= 0) {
                finishTimer();
                return;
            }
            updateTimerUi();
            ui.postDelayed(this, 250);
        }
    };

    private void updateTimerUi() {
        long left = timerEndAt - System.currentTimeMillis();
        boolean running = timerEndAt > 0 && left > 0;
        if (timerButton != null) {
            timerButton.setText(timerDone ? "⏱  ¡Terminó!"
                    : running ? "⏱  " + formatCountdown(left)
                    : "⏱  Temporizador");
            timerButton.setTextColor(timerDone ? RED
                    : Color.argb(220, 255, 255, 255));
        }
        if (ambientTimerView != null) {
            if (running) {
                ambientTimerView.setText("⏱  " + formatCountdown(left));
                ambientTimerView.setVisibility(View.VISIBLE);
            } else {
                ambientTimerView.setVisibility(View.GONE);
            }
        }
        if (timerDialogStatus != null) {
            timerDialogStatus.setText(timerDone
                    ? "¡Terminó tu temporizador de " + timerMinutes
                            + (timerMinutes == 1 ? " minuto!" : " minutos!")
                    : running
                            ? "Quedan " + formatCountdown(left) + " de "
                                    + timerMinutes
                                    + (timerMinutes == 1 ? " minuto." : " minutos.")
                            : "Elige cuánto tiempo:");
        }
        if (timerDialogCancel != null) {
            timerDialogCancel.setText(timerDone ? "Detener" : "Cancelar temporizador");
            timerDialogCancel.setVisibility(running || timerDone
                    ? View.VISIBLE : View.GONE);
        }
    }

    private void finishTimer() {
        timerEndAt = 0;
        timerDone = true;
        prefs().edit().remove("timer_end").remove("timer_minutes").commit();
        updateTimerUi();
        if (ambientDoneView != null) {
            ambientDoneView.setText("¡Terminó tu temporizador de "
                    + timerMinutes
                    + (timerMinutes == 1 ? " minuto!" : " minutos!"));
            ambientDoneView.setVisibility(View.VISIBLE);
            ambientStopButton.setVisibility(View.VISIBLE);
        }
        showReply("Terminó tu temporizador de " + timerMinutes
                + (timerMinutes == 1 ? " minuto." : " minutos."), false);
        speak("Terminó tu temporizador de " + timerMinutes
                + (timerMinutes == 1 ? " minuto." : " minutos."));
        playTimerAlarm();
        ui.removeCallbacks(timerFlashRunnable);
        ui.post(timerFlashRunnable);
        ui.postDelayed(new Runnable() {
            public void run() { stopTimerAlarm(); }
        }, 8000);
    }

    private final Runnable timerFlashRunnable = new Runnable() {
        public void run() {
            if (!timerDone) return;
            if (ambientActive && ambientClockView != null) {
                ambientClockView.setAlpha(
                        ambientClockView.getAlpha() > 0.5f ? 0.25f : 1f);
            } else if (timerButton != null) {
                timerButton.setAlpha(timerButton.getAlpha() > 0.5f ? 0.3f : 1f);
            }
            ui.postDelayed(this, 450);
        }
    };

    private void playTimerAlarm() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(
                    RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(
                    RingtoneManager.TYPE_NOTIFICATION);
            if (uri == null) return;
            timerRingtone = RingtoneManager.getRingtone(this, uri);
            if (timerRingtone != null) timerRingtone.play();
        } catch (Exception ignored) { }
    }

    private void stopTimerAlarm() {
        try {
            if (timerRingtone != null && timerRingtone.isPlaying()) {
                timerRingtone.stop();
            }
        } catch (Exception ignored) { }
        timerRingtone = null;
    }

    private void dismissTimerDoneQuiet() {
        timerDone = false;
        stopTimerAlarm();
        ui.removeCallbacks(timerFlashRunnable);
        if (ambientClockView != null) ambientClockView.setAlpha(1f);
        if (timerButton != null) timerButton.setAlpha(1f);
        if (ambientDoneView != null) ambientDoneView.setVisibility(View.GONE);
        if (ambientStopButton != null) {
            ambientStopButton.setVisibility(View.GONE);
        }
    }

    private void dismissTimerDone() {
        dismissTimerDoneQuiet();
        updateTimerUi();
    }

    private void showTimerDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(BG);
        box.setPadding(dp(24), dp(16), dp(24), dp(16));
        TextView header = bigText(28, Color.WHITE);
        header.setTypeface(medium());
        header.setText("Temporizador");
        box.addView(header);
        timerDialogStatus = bigText(17, GRAY);
        box.addView(timerDialogStatus, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 8, 0, 14));
        final AlertDialog[] dialogRef = new AlertDialog[1];
        int[] presets = {1, 3, 5, 10, 15, 30};
        for (int row = 0; row < 2; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 3; col++) {
                final int mins = presets[row * 3 + col];
                Button b = ghostButton(mins + " min");
                b.setMinHeight(dp(52));
                b.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        startTimer(mins);
                        updateTimerUi();
                    }
                });
                line.addView(b, margins(lp(0, dp(52), 1f),
                        col == 0 ? 0 : 6, 0, col == 2 ? 0 : 6, 0));
            }
            box.addView(line, margins(lp(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 0f),
                    0, row == 0 ? 0 : 10, 0, 0));
        }
        LinearLayout custom = new LinearLayout(this);
        custom.setOrientation(LinearLayout.HORIZONTAL);
        custom.setGravity(Gravity.CENTER_VERTICAL);
        final EditText minsIn = new EditText(this);
        minsIn.setHint("Minutos");
        minsIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        minsIn.setTypeface(light());
        minsIn.setTextColor(Color.WHITE);
        minsIn.setHintTextColor(GRAY);
        minsIn.setInputType(InputType.TYPE_CLASS_NUMBER);
        minsIn.setSingleLine(true);
        custom.addView(minsIn, margins(lp(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f), 0, 0, 10, 0));
        Button startCustom = bigButton("Iniciar", RED, Color.WHITE);
        startCustom.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    int mins = Integer.parseInt(
                            minsIn.getText().toString().trim());
                    if (mins < 1 || mins > 180) {
                        timerDialogStatus.setText(
                                "Pon entre 1 y 180 minutos.");
                        return;
                    }
                    startTimer(mins);
                    updateTimerUi();
                } catch (Exception e) {
                    timerDialogStatus.setText("Escribe los minutos, ej. 12.");
                }
            }
        });
        custom.addView(startCustom, lp(dp(150), dp(54), 0f));
        box.addView(custom, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT, 0f), 0, 16, 0, 0));
        timerDialogCancel = ghostButton("Cancelar temporizador");
        timerDialogCancel.setTextColor(RED);
        timerDialogCancel.setMinHeight(dp(50));
        timerDialogCancel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (timerDone) dismissTimerDone();
                else cancelTimer(true);
                updateTimerUi();
            }
        });
        box.addView(timerDialogCancel, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50), 0f),
                0, 14, 0, 0));
        Button close = ghostButton("Cerrar");
        close.setMinHeight(dp(50));
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            }
        });
        box.addView(close, margins(lp(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50), 0f),
                0, 10, 0, 0));
        dialogRef[0] = new AlertDialog.Builder(this).setView(box).create();
        dialogRef[0].setOnDismissListener(
                new DialogInterface.OnDismissListener() {
                    public void onDismiss(DialogInterface d) {
                        timerDialogStatus = null;
                        timerDialogCancel = null;
                        resetIdleTimer();
                    }
                });
        dialogRef[0].show();
        updateTimerUi();
    }

    /** Comando local en Escribir: «temporizador 10 minutos», «pon 5
     *  minutos», «timer 3 min», «cancela el temporizador». */
    private boolean tryTimerTextCommand(String text) {
        String t = text.toLowerCase(Locale.US)
                .replace("á", "a").replace("é", "e").replace("í", "i")
                .replace("ó", "o").replace("ú", "u");
        boolean mentions = t.contains("temporizador") || t.contains("timer")
                || t.contains("cuenta regresiva")
                || Pattern.compile("pon(me)?\\s+(un\\s+)?\\d+\\s*(minutos|minuto|min|m)\\b")
                        .matcher(t).find()
                || Pattern.compile("activa\\s+(un\\s+)?(temporizador\\s+de\\s+)?\\d+")
                        .matcher(t).find();
        if (!mentions) return false;
        if ((t.contains("cancela") || t.contains("deten")
                || t.contains("para")) && t.contains("temporizador")) {
            saidView.setText("“" + text + "”");
            if (timerDone) dismissTimerDone();
            else cancelTimer(true);
            return true;
        }
        Matcher m = Pattern.compile(
                "(\\d+)\\s*(minutos|minuto|min|m)\\b").matcher(t);
        if (!m.find()) return false;
        int mins;
        try { mins = Integer.parseInt(m.group(1)); }
        catch (Exception e) { return false; }
        if (mins < 1 || mins > 180) {
            saidView.setText("“" + text + "”");
            showReply("El temporizador va de 1 a 180 minutos.", false);
            return true;
        }
        saidView.setText("“" + text + "”");
        startTimer(mins);
        return true;
    }
}
