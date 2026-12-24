package com.bestieconnect.preachingnuggets;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Preaching Nuggets — live church media.
 * Hear preaching/choir live, jot words, release nuggets while listening,
 * name the choir song, record/upload, post only after approval.
 */
public class MainActivity extends Activity {

    private static final int NAVY = Color.rgb(23, 37, 84);
    private static final int GOLD = Color.rgb(180, 83, 9);
    private static final int CREAM = Color.rgb(246, 244, 239);
    private static final int INK = Color.rgb(23, 32, 51);
    private static final int MUTED = Color.rgb(100, 116, 139);
    private static final int REQ_MIC = 41;
    private static final int REQ_UPLOAD = 42;

    private final Handler ui = new Handler(Looper.getMainLooper());

    // state
    private boolean choirMode = false;
    private boolean listening = false;
    private boolean paused = false;
    private long startAt = 0, pausedMs = 0, pauseAt = 0;
    private StringBuilder finalText = new StringBuilder();
    private final Set<String> releasedKeys = new HashSet<>();
    private MediaRecorder recorder;
    private File currentRecording;
    private SpeechRecognizer recognizer;
    private MediaPlayer player;
    private File uploadedFile;
    private final List<AudioDeviceInfo> inputDevices = new ArrayList<>();

    // views
    private Button modePreachBtn, modeChoirBtn, startBtn, pauseBtn, stopBtn;
    private EditText titleIn, preacherIn, churchIn, transcriptIn, lyricIn, chosenIn, captionIn;
    private Spinner deviceSpinner, langSpinner, platformSpinner, themeSpinner;
    private TextView timerTv, stateTv, statusTv, liveWordsTv, summaryTv, songResultsTv, charCountTv;
    private LinearLayout nuggetList, libraryList;
    private CheckBox approvedBox;
    private Button shareBtn, copyBtn, savePicBtn;
    private ImageView cardPreview;

    private static final String[] LANG_LABELS = {"English (Nigeria)", "English (UK)", "English (US)", "Yorùbá", "Hausa", "Igbo", "French"};
    private static final String[] LANG_CODES = {"en-NG", "en-GB", "en-US", "yo-NG", "ha-NG", "ig-NG", "fr-FR"};
    private static final String[] PLATFORMS = {"Facebook", "Instagram", "X", "WhatsApp", "LinkedIn", "TikTok"};
    private static final String[] THEMES = {"Navy and gold", "Wine", "Forest", "Cream"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        restoreDraft();
        refreshDevices();
        loadLibrary();
        makePost();
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusTv.setText("Live writing is not available on this phone. Recording, upload, nuggets and choir search still work.");
        }
    }

    @Override
    protected void onDestroy() {
        stopAll(false);
        if (player != null) { player.release(); player = null; }
        super.onDestroy();
    }

    // ---------- UI helpers ----------
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextColor(INK); t.setTextSize(15);
        t.setPadding(0, dp(12), 0, dp(4));
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }

    private TextView muted(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextColor(MUTED); t.setTextSize(14);
        return t;
    }

    private EditText input(String hint, boolean multi) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setTextSize(16); e.setTextColor(INK);
        e.setBackgroundColor(Color.WHITE);
        e.setPadding(dp(12), dp(12), dp(12), dp(12));
        if (multi) { e.setMinLines(3); e.setGravity(Gravity.TOP); }
        return e;
    }

    private Button button(String s, int bg, int fg) {
        Button b = new Button(this);
        b.setText(s); b.setTextSize(16); b.setAllCaps(false);
        b.setBackgroundColor(bg); b.setTextColor(fg);
        b.setMinHeight(dp(52));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(4), dp(8), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private LinearLayout card(LinearLayout parent, String heading) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(Color.WHITE);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(14));
        c.setLayoutParams(lp);
        TextView h = new TextView(this);
        h.setText(heading); h.setTextSize(21); h.setTextColor(INK);
        h.setTypeface(null, android.graphics.Typeface.BOLD);
        c.addView(h);
        parent.addView(c);
        return c;
    }

    private Spinner spinner(String[] items) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
        s.setMinimumHeight(dp(52));
        return s;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(CREAM);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(24));
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(NAVY);
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, 0, 0, dp(14));
        header.setLayoutParams(hlp);
        TextView title = new TextView(this);
        title.setText("Preaching Nuggets");
        title.setTextSize(30); title.setTextColor(Color.WHITE);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        TextView sub = new TextView(this);
        sub.setText("Hear the preaching live. Words jot themselves. Nuggets release while you listen. Choir mode names the song.");
        sub.setTextColor(Color.rgb(219, 234, 254)); sub.setTextSize(15);
        header.addView(title); header.addView(sub);
        root.addView(header);

        // Live card
        LinearLayout live = card(root, "● Live screen");
        LinearLayout modeRow = row();
        modePreachBtn = button("🎙 Preaching", NAVY, Color.WHITE);
        modeChoirBtn = button("🎵 Choir praise", Color.rgb(238, 242, 255), NAVY);
        modePreachBtn.setOnClickListener(v -> setMode(false));
        modeChoirBtn.setOnClickListener(v -> setMode(true));
        modeRow.addView(modePreachBtn); modeRow.addView(modeChoirBtn);
        live.addView(modeRow);

        live.addView(label("Message / song title"));
        titleIn = input("Sunday service — The power of grace", false); live.addView(titleIn);
        live.addView(label("Preacher / choir"));
        preacherIn = input("Pastor or choir name", false); live.addView(preacherIn);
        live.addView(label("Church"));
        churchIn = input("Church name", false); live.addView(churchIn);

        live.addView(label("Audio input — mic, line-in, mixer, USB"));
        LinearLayout devRow = row();
        deviceSpinner = spinner(new String[]{"Default microphone"});
        deviceSpinner.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button findBtn = button("Find inputs", Color.rgb(238, 242, 255), NAVY);
        findBtn.setOnClickListener(v -> refreshDevices());
        devRow.addView(deviceSpinner); devRow.addView(findBtn);
        live.addView(devRow);
        live.addView(muted("Plug in line-in / mixer first, tap Find inputs, pick it. Recording uses your pick. Live writing uses the phone speech service."));

        live.addView(label("Listening language"));
        langSpinner = spinner(LANG_LABELS); live.addView(langSpinner);

        LinearLayout timerRow = row();
        timerTv = new TextView(this);
        timerTv.setText("00:00"); timerTv.setTextSize(28);
        timerTv.setTypeface(null, android.graphics.Typeface.BOLD); timerTv.setTextColor(INK);
        stateTv = new TextView(this);
        stateTv.setText("  Not listening"); stateTv.setTextColor(GOLD); stateTv.setTextSize(16);
        timerRow.addView(timerTv); timerRow.addView(stateTv);
        live.addView(timerRow);

        LinearLayout btnRow = row();
        startBtn = button("▶ Start listening", GOLD, Color.WHITE);
        startBtn.setTextSize(19);
        pauseBtn = button("Pause", Color.rgb(238, 242, 255), NAVY);
        stopBtn = button("Stop", Color.rgb(254, 226, 226), Color.rgb(153, 27, 27));
        pauseBtn.setEnabled(false); stopBtn.setEnabled(false);
        startBtn.setOnClickListener(v -> startListening());
        pauseBtn.setOnClickListener(v -> togglePause());
        stopBtn.setOnClickListener(v -> stopAll(true));
        btnRow.addView(startBtn); btnRow.addView(pauseBtn); btnRow.addView(stopBtn);
        live.addView(btnRow);

        statusTv = new TextView(this);
        statusTv.setText("Tap Start listening and allow the microphone. Keep this screen open — we keep it awake while live.");
        statusTv.setTextColor(INK); statusTv.setTextSize(15);
        statusTv.setBackgroundColor(Color.rgb(255, 251, 235));
        statusTv.setPadding(dp(12), dp(12), dp(12), dp(12));
        live.addView(statusTv);

        live.addView(label("Live words"));
        liveWordsTv = new TextView(this);
        liveWordsTv.setText("Live words will appear here, big and clear.");
        liveWordsTv.setTextSize(24); liveWordsTv.setTextColor(Color.WHITE);
        liveWordsTv.setBackgroundColor(Color.rgb(15, 23, 42));
        liveWordsTv.setPadding(dp(16), dp(16), dp(16), dp(16));
        liveWordsTv.setMinHeight(dp(150));
        live.addView(liveWordsTv);

        LinearLayout sampleRow = row();
        Button sampleBtn = button("Try sample words", Color.rgb(238, 242, 255), NAVY);
        sampleBtn.setOnClickListener(v -> addFinalText(
            "Grace lifts the humble in due season. Faith trusts God even in the waiting. "
            + "Remember, prayer changes the one who prays. Jesus never leaves His own. "
            + "The Holy Spirit gives peace in every storm. As Philippians 4 verse 13 says, we can do all things through Christ."));
        Button clearBtn = button("Clear words", Color.rgb(238, 242, 255), NAVY);
        clearBtn.setOnClickListener(v -> {
            finalText.setLength(0); releasedKeys.clear();
            transcriptIn.setText(""); renderLive(""); nuggetList.removeAllViews();
            summaryTv.setText("Summary builds as words come in.");
            saveDraft();
        });
        sampleRow.addView(sampleBtn); sampleRow.addView(clearBtn);
        live.addView(sampleRow);

        live.addView(label("Transcript / notes (editable — paste here too)"));
        transcriptIn = input("Preaching words appear here. You can edit them.", true);
        transcriptIn.addTextChangedListener(new SimpleWatcher() {
            @Override public void afterTextChanged(Editable e) {
                if (!listening) { finalText = new StringBuilder(e.toString()); }
                saveDraft();
            }
        });
        live.addView(transcriptIn);

        LinearLayout upRow = row();
        Button uploadBtn = button("Upload audio / video", Color.rgb(238, 242, 255), NAVY);
        uploadBtn.setOnClickListener(v -> pickUpload());
        Button playBtn = button("Play recording / upload", Color.rgb(238, 242, 255), NAVY);
        playBtn.setOnClickListener(v -> playCurrent());
        upRow.addView(uploadBtn); upRow.addView(playBtn);
        live.addView(upRow);
        live.addView(muted("Honest limit: uploaded audio is not auto-transcribed yet — that needs a transcription service later. Live listening and paste work now."));

        // Nuggets card
        LinearLayout nug = card(root, "Nuggets — released live");
        nug.addView(muted("Strong lines appear here by themselves while preaching is going on. Tap Use for post on any one."));
        LinearLayout nugBtns = row();
        Button pickBtn = button("Pick nuggets from all words", GOLD, Color.WHITE);
        pickBtn.setOnClickListener(v -> pickNuggets());
        Button notesBtn = button("Share service notes", Color.rgb(238, 242, 255), NAVY);
        notesBtn.setOnClickListener(v -> shareNotes());
        nugBtns.addView(pickBtn); nugBtns.addView(notesBtn);
        nug.addView(nugBtns);
        nuggetList = new LinearLayout(this);
        nuggetList.setOrientation(LinearLayout.VERTICAL);
        nug.addView(nuggetList);
        nug.addView(label("Summary"));
        summaryTv = muted("Summary builds as words come in.");
        nug.addView(summaryTv);

        // Choir card
        LinearLayout choir = card(root, "Choir — name that song");
        choir.addView(muted("In Choir mode, sung lines collect here and search by themselves. Or type a lyric line."));
        choir.addView(label("Lyric line heard"));
        lyricIn = input("Example: Amazing grace how sweet the sound", false);
        choir.addView(lyricIn);
        LinearLayout choirBtns = row();
        Button findSongBtn = button("Search song online", GOLD, Color.WHITE);
        findSongBtn.setOnClickListener(v -> findSong());
        Button lastLineBtn = button("Use last line heard", Color.rgb(238, 242, 255), NAVY);
        lastLineBtn.setOnClickListener(v -> {
            List<String> lines = Nuggets.splitSentences(finalText.toString());
            if (!lines.isEmpty()) { lyricIn.setText(lines.get(lines.size() - 1)); findSong(); }
            else toast("No line heard yet.");
        });
        choirBtns.addView(findSongBtn); choirBtns.addView(lastLineBtn);
        choir.addView(choirBtns);
        songResultsTv = muted("");
        choir.addView(songResultsTv);
        choir.addView(muted("Song names, singers and links only — not full copyrighted lyrics."));

        // Post card
        LinearLayout post = card(root, "Make post and picture — approve first");
        post.addView(label("Chosen nugget"));
        chosenIn = input("Tap Use for post on a nugget, or type here", true);
        post.addView(chosenIn);
        post.addView(label("Platform"));
        platformSpinner = spinner(PLATFORMS); post.addView(platformSpinner);
        post.addView(label("Picture style"));
        themeSpinner = spinner(THEMES); post.addView(themeSpinner);
        post.addView(label("Caption"));
        captionIn = input("", true); post.addView(captionIn);
        charCountTv = muted(""); post.addView(charCountTv);
        approvedBox = new CheckBox(this);
        approvedBox.setText("I have checked this post and approve it for sharing.");
        approvedBox.setTextSize(16); approvedBox.setTextColor(INK);
        approvedBox.setOnCheckedChangeListener((b, checked) -> setPostEnabled(checked));
        post.addView(approvedBox);
        LinearLayout postBtns = row();
        Button makeBtn = button("Remake caption + picture", Color.rgb(238, 242, 255), NAVY);
        makeBtn.setOnClickListener(v -> makePost());
        shareBtn = button("Share post", GOLD, Color.WHITE);
        shareBtn.setOnClickListener(v -> sharePost());
        copyBtn = button("Copy caption", Color.rgb(238, 242, 255), NAVY);
        copyBtn.setOnClickListener(v -> copyCaption());
        savePicBtn = button("Save picture", Color.rgb(238, 242, 255), NAVY);
        savePicBtn.setOnClickListener(v -> savePicture());
        postBtns.addView(makeBtn); postBtns.addView(shareBtn);
        postBtns.addView(copyBtn); postBtns.addView(savePicBtn);
        post.addView(postBtns);
        post.addView(muted("Share, copy and picture unlock only after you tick approve. Editing locks them again. Nothing posts by itself."));
        cardPreview = new ImageView(this);
        cardPreview.setAdjustViewBounds(true);
        post.addView(cardPreview);
        SimpleWatcher lockWatcher = new SimpleWatcher() {
            @Override public void afterTextChanged(Editable e) { lockPost(); countChars(); }
        };
        chosenIn.addTextChangedListener(lockWatcher);
        captionIn.addTextChangedListener(lockWatcher);

        // Library card
        LinearLayout lib = card(root, "Message library");
        lib.addView(muted("Recordings saved on this phone only. Play, share or delete."));
        libraryList = new LinearLayout(this);
        libraryList.setOrientation(LinearLayout.VERTICAL);
        lib.addView(libraryList);

        TextView footer = muted("Preaching Nuggets — approve before posting. Nothing posts by itself. Privacy: recordings stay on this phone.");
        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
        setPostEnabled(false);
    }

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

    private void setMode(boolean choir) {
        choirMode = choir;
        modePreachBtn.setBackgroundColor(choir ? Color.rgb(238, 242, 255) : NAVY);
        modePreachBtn.setTextColor(choir ? NAVY : Color.WHITE);
        modeChoirBtn.setBackgroundColor(choir ? NAVY : Color.rgb(238, 242, 255));
        modeChoirBtn.setTextColor(choir ? Color.WHITE : NAVY);
        statusTv.setText(choir
            ? "Choir mode: sung lines collect and search the song by themselves."
            : "Preaching mode: nuggets release live while you listen.");
    }

    // ---------- devices ----------
    private void refreshDevices() {
        inputDevices.clear();
        List<String> names = new ArrayList<>();
        names.add("Default microphone");
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS)) {
                    inputDevices.add(d);
                    names.add(deviceLabel(d));
                }
            }
        } catch (Exception ignored) {}
        deviceSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, names));
        toast(names.size() > 1 ? "Found " + (names.size() - 1) + " audio input(s)." : "Only default microphone found. Plug in line-in / USB and tap Find inputs.");
    }

    private String deviceLabel(AudioDeviceInfo d) {
        String type;
        switch (d.getType()) {
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: type = "Phone microphone"; break;
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: type = "Wired headset mic"; break;
            case AudioDeviceInfo.TYPE_USB_DEVICE: type = "USB audio"; break;
            case AudioDeviceInfo.TYPE_USB_HEADSET: type = "USB headset"; break;
            case AudioDeviceInfo.TYPE_BLUETOOTH_SCO: type = "Bluetooth mic"; break;
            case AudioDeviceInfo.TYPE_LINE_ANALOG: type = "Line-in"; break;
            case AudioDeviceInfo.TYPE_LINE_DIGITAL: type = "Digital line-in"; break;
            default: type = "Audio input " + d.getType();
        }
        CharSequence name = d.getProductName();
        return name != null && name.length() > 0 ? type + " — " + name : type;
    }

    private AudioDeviceInfo pickedDevice() {
        int pos = deviceSpinner.getSelectedItemPosition();
        if (pos <= 0 || pos - 1 >= inputDevices.size()) return null;
        return inputDevices.get(pos - 1);
    }

    // ---------- live listening ----------
    private void startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            return;
        }
        listening = true; paused = false;
        startAt = System.currentTimeMillis(); pausedMs = 0;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        startBtn.setEnabled(false); pauseBtn.setEnabled(true); stopBtn.setEnabled(true);
        pauseBtn.setText("Pause");
        stateTv.setText(choirMode ? "  ● Listening — choir" : "  ● Listening — preaching");
        statusTv.setText("Listening live. Words jot below; nuggets release by themselves. Recording is saving on this phone.");
        startRecorder();
        startSpeech();
        tickTimer();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_MIC && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startListening();
        } else if (requestCode == REQ_MIC) {
            statusTv.setText("Microphone permission is needed for live listening. You can still upload, paste words, pick nuggets and search songs.");
        }
    }

    private File recordingsDir() {
        File dir = new File(getFilesDir(), "recordings");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private void startRecorder() {
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            currentRecording = new File(recordingsDir(), "preaching-" + stamp + ".m4a");
            recorder = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setAudioSamplingRate(44100);
            recorder.setOutputFile(currentRecording.getAbsolutePath());
            AudioDeviceInfo dev = pickedDevice();
            if (dev != null && Build.VERSION.SDK_INT >= 28) recorder.setPreferredDevice(dev);
            recorder.prepare();
            recorder.start();
        } catch (Exception e) {
            recorder = null;
            statusTv.setText("Live words are on, but recording could not start on this phone (" + e.getMessage() + "). Words and nuggets still work.");
        }
    }

    private void startSpeech() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle results) {
                    ArrayList<String> texts = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (texts != null && !texts.isEmpty()) addFinalText(texts.get(0));
                    restartSpeechSoon();
                }
                @Override public void onPartialResults(Bundle partial) {
                    ArrayList<String> texts = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (texts != null && !texts.isEmpty()) renderLive(texts.get(0));
                }
                @Override public void onError(int error) {
                    // No-match / timeout are normal in a service: keep listening.
                    if (listening && !paused) restartSpeechSoon();
                }
                @Override public void onReadyForSpeech(Bundle p) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rms) {}
                @Override public void onBufferReceived(byte[] b) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onEvent(int t, Bundle p) {}
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LANG_CODES[langSpinner.getSelectedItemPosition()]);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try { recognizer.startListening(intent); } catch (Exception ignored) {}
    }

    private void restartSpeechSoon() {
        ui.postDelayed(() -> { if (listening && !paused) startSpeech(); }, 350);
    }

    private void togglePause() {
        if (!listening) return;
        if (!paused) {
            paused = true; pauseAt = System.currentTimeMillis();
            pauseBtn.setText("Resume");
            stateTv.setText("  Paused");
            if (recognizer != null) recognizer.stopListening();
            if (recorder != null && Build.VERSION.SDK_INT >= 24) {
                try { recorder.pause(); } catch (Exception ignored) {}
            }
        } else {
            paused = false;
            pausedMs += System.currentTimeMillis() - pauseAt;
            pauseBtn.setText("Pause");
            stateTv.setText(choirMode ? "  ● Listening — choir" : "  ● Listening — preaching");
            if (recorder != null && Build.VERSION.SDK_INT >= 24) {
                try { recorder.resume(); } catch (Exception ignored) {}
            }
            startSpeech();
        }
    }

    private void stopAll(boolean announce) {
        boolean wasListening = listening;
        listening = false; paused = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (recognizer != null) {
            try { recognizer.stopListening(); recognizer.destroy(); } catch (Exception ignored) {}
            recognizer = null;
        }
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
        if (startBtn != null) {
            startBtn.setEnabled(true); pauseBtn.setEnabled(false); stopBtn.setEnabled(false);
            stateTv.setText("  Not listening");
            if (announce && wasListening) {
                statusTv.setText("Stopped. Recording saved in the library below. Pick nuggets, then approve a post.");
                pickNuggets();
            }
            loadLibrary();
            saveDraft();
        }
    }

    private long elapsedSec() {
        if (!listening) return 0;
        long end = paused ? pauseAt : System.currentTimeMillis();
        return Math.max(0, (end - startAt - pausedMs) / 1000);
    }

    private void tickTimer() {
        if (!listening) return;
        timerTv.setText(Nuggets.fmtTime(elapsedSec()));
        ui.postDelayed(this::tickTimer, 500);
    }

    // ---------- words & nuggets ----------
    private void addFinalText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        String t = text.trim();
        if (!t.endsWith(".") && !t.endsWith("!") && !t.endsWith("?")) t += ".";
        if (finalText.length() > 0) finalText.append(" ");
        finalText.append(t);
        transcriptIn.setText(finalText.toString());
        renderLive("");
        releaseLiveNuggets();
        updateSummary();
        if (choirMode) {
            lyricIn.setText(t.replaceAll("[.!?]$", ""));
            findSong();
        }
        saveDraft();
    }

    private void renderLive(String interim) {
        String done = finalText.toString().trim();
        String show = done.isEmpty() ? interim : (interim.isEmpty() ? done : done + " " + interim);
        liveWordsTv.setText(show.isEmpty() ? "Live words will appear here, big and clear." : show);
    }

    private void releaseLiveNuggets() {
        for (String s : Nuggets.splitSentences(finalText.toString())) {
            String key = s.toLowerCase(Locale.ROOT);
            if (releasedKeys.contains(key)) continue;
            if (Nuggets.isLiveNugget(s)) {
                releasedKeys.add(key);
                addNuggetCard(new Nuggets.Nugget(s, Nuggets.scoreSentence(s), 0), true);
            }
        }
    }

    private void addNuggetCard(Nuggets.Nugget n, boolean atTop) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setBackgroundColor(Color.rgb(252, 252, 253));
        item.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(6), 0, dp(6));
        item.setLayoutParams(lp);
        TextView score = new TextView(this);
        List<String> verses = Nuggets.versesIn(n.text);
        score.setText("Score " + n.score + (verses.isEmpty() ? "" : " · " + String.join(", ", verses)));
        score.setTextColor(GOLD); score.setTextSize(13);
        score.setTypeface(null, android.graphics.Typeface.BOLD);
        TextView body = new TextView(this);
        body.setText(n.text); body.setTextSize(17); body.setTextColor(INK);
        Button use = button("Use for post", GOLD, Color.WHITE);
        use.setOnClickListener(v -> {
            chosenIn.setText(n.text);
            makePost();
            toast("Nugget chosen. Check the caption, tick approve, then share.");
        });
        item.addView(score); item.addView(body); item.addView(use);
        if (atTop) nuggetList.addView(item, 0); else nuggetList.addView(item);
    }

    private void pickNuggets() {
        String text = transcriptIn.getText().toString();
        List<Nuggets.Nugget> list = Nuggets.rankNuggets(text, 8);
        nuggetList.removeAllViews();
        releasedKeys.clear();
        if (list.isEmpty()) {
            nuggetList.addView(muted("No words yet. Listen live, upload, paste, or try sample words."));
            return;
        }
        for (Nuggets.Nugget n : list) {
            releasedKeys.add(n.text.toLowerCase(Locale.ROOT));
            addNuggetCard(n, false);
        }
        updateSummary();
    }

    private void updateSummary() {
        List<Nuggets.Nugget> top = Nuggets.rankNuggets(finalText.toString(), 3);
        if (top.isEmpty()) { summaryTv.setText("Summary builds as words come in."); return; }
        StringBuilder sb = new StringBuilder();
        for (Nuggets.Nugget n : top) sb.append("• ").append(n.text).append("\n");
        List<String> verses = Nuggets.versesIn(finalText.toString());
        if (!verses.isEmpty()) sb.append("Verses heard: ").append(String.join(", ", verses));
        summaryTv.setText(sb.toString().trim());
    }

    // ---------- upload / play / library ----------
    private void pickUpload() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/*", "video/*"});
        startActivityForResult(intent, REQ_UPLOAD);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_UPLOAD || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            try {
                String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
                File dest = new File(recordingsDir(), "upload-" + stamp + ".media");
                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(dest)) {
                    byte[] buf = new byte[8192]; int r;
                    while (in != null && (r = in.read(buf)) > 0) out.write(buf, 0, r);
                }
                uploadedFile = dest;
                ui.post(() -> {
                    statusTv.setText("Upload saved to library. Play it, or paste its words to pick nuggets. Uploaded audio is not auto-transcribed yet.");
                    loadLibrary();
                });
            } catch (Exception e) {
                ui.post(() -> toast("Upload failed: " + e.getMessage()));
            }
        }).start();
    }

    private void playFile(File f) {
        if (f == null || !f.exists()) { toast("Nothing to play yet."); return; }
        try {
            if (player != null) { player.release(); }
            player = new MediaPlayer();
            player.setDataSource(f.getAbsolutePath());
            player.prepare();
            player.start();
            toast("Playing " + f.getName());
        } catch (Exception e) {
            // Video or unusual format: hand to a player app.
            try {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(Uri.fromFile(f), "*/*");
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(view);
            } catch (Exception ignored) { toast("Could not play this file."); }
        }
    }

    private void playCurrent() {
        if (uploadedFile != null && uploadedFile.exists()) playFile(uploadedFile);
        else playFile(currentRecording);
    }

    private void loadLibrary() {
        if (libraryList == null) return;
        libraryList.removeAllViews();
        File[] files = recordingsDir().listFiles();
        if (files == null || files.length == 0) {
            libraryList.addView(muted("No saved recordings yet. Start listening or upload."));
            return;
        }
        java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File f : files) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(10), dp(10), dp(10), dp(10));
            TextView name = new TextView(this);
            String when = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(new Date(f.lastModified()));
            name.setText(f.getName() + "\n" + when + " · " + Math.max(1, f.length() / 1024) + " KB");
            name.setTextColor(INK); name.setTextSize(15);
            LinearLayout btns = row();
            Button play = button("Play", Color.rgb(238, 242, 255), NAVY);
            play.setOnClickListener(v -> playFile(f));
            Button del = button("Delete", Color.rgb(254, 226, 226), Color.rgb(153, 27, 27));
            del.setOnClickListener(v -> { if (f.delete()) loadLibrary(); });
            btns.addView(play); btns.addView(del);
            item.addView(name); item.addView(btns);
            libraryList.addView(item);
        }
    }

    // ---------- choir song search ----------
    private void findSong() {
        String q = lyricIn.getText().toString().trim();
        if (q.isEmpty()) { toast("Type or hear a lyric line first."); return; }
        songResultsTv.setText("Searching song online…");
        new Thread(() -> {
            StringBuilder out = new StringBuilder();
            try {
                // LRCLIB: lyric-line search returns track + artist (names only shown).
                String url = "https://lrclib.net/api/search?q=" + URLEncoder.encode(q, "UTF-8");
                JSONArray arr = new JSONArray(httpGet(url));
                for (int i = 0; i < Math.min(3, arr.length()); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    out.append("🎵 ").append(o.optString("trackName"))
                       .append(" — ").append(o.optString("artistName"));
                    if (!o.optString("albumName").isEmpty()) out.append(" (").append(o.optString("albumName")).append(")");
                    out.append("\n");
                }
            } catch (Exception ignored) {}
            if (out.length() == 0) {
                try {
                    String url = "https://musicbrainz.org/ws/2/recording/?fmt=json&limit=3&query="
                            + URLEncoder.encode(q, "UTF-8");
                    JSONObject root = new JSONObject(httpGet(url));
                    JSONArray recs = root.optJSONArray("recordings");
                    if (recs != null) {
                        for (int i = 0; i < recs.length(); i++) {
                            JSONObject o = recs.getJSONObject(i);
                            String artist = "";
                            JSONArray credits = o.optJSONArray("artist-credit");
                            if (credits != null && credits.length() > 0) {
                                artist = credits.getJSONObject(0).optString("name");
                            }
                            out.append("🎵 ").append(o.optString("title"));
                            if (!artist.isEmpty()) out.append(" — ").append(artist);
                            out.append("\n");
                        }
                    }
                } catch (Exception ignored) {}
            }
            String result = out.length() == 0
                ? "No clear match yet. Try a longer lyric line, or search Google / YouTube / Genius / Hymnary / CCLI from the website."
                : out.toString().trim() + "\nCheck on Google / YouTube / Genius / Hymnary / CCLI before announcing.";
            ui.post(() -> songResultsTv.setText(result));
        }).start();
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "PreachingNuggets/1.0 (ufuoma@bestieconnect.com)");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    // ---------- post (approve first) ----------
    private void setPostEnabled(boolean enabled) {
        shareBtn.setEnabled(enabled);
        copyBtn.setEnabled(enabled);
        savePicBtn.setEnabled(enabled);
    }

    private void lockPost() {
        if (approvedBox.isChecked()) approvedBox.setChecked(false);
        setPostEnabled(false);
    }

    private void countChars() {
        int n = captionIn.getText().length();
        String platform = PLATFORMS[platformSpinner.getSelectedItemPosition()];
        charCountTv.setText(n + " characters" + ("X".equals(platform) ? " / 280 for X" : ""));
    }

    private void makePost() {
        String nug = chosenIn.getText().toString().trim();
        lockPost();
        if (!nug.isEmpty()) {
            captionIn.setText(Nuggets.captionFor(nug,
                    preacherIn.getText().toString(),
                    churchIn.getText().toString(),
                    PLATFORMS[platformSpinner.getSelectedItemPosition()]));
        }
        cardPreview.setImageBitmap(drawCard());
        countChars();
    }

    private Bitmap drawCard() {
        int size = 1080;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        int bg, fg, accent;
        switch (themeSpinner.getSelectedItemPosition()) {
            case 1: bg = Color.rgb(76, 5, 25); fg = Color.WHITE; accent = Color.rgb(251, 191, 36); break;
            case 2: bg = Color.rgb(6, 51, 35); fg = Color.WHITE; accent = Color.rgb(251, 191, 36); break;
            case 3: bg = Color.rgb(255, 251, 235); fg = NAVY; accent = GOLD; break;
            default: bg = NAVY; fg = Color.WHITE; accent = Color.rgb(251, 191, 36);
        }
        canvas.drawColor(bg);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(accent);
        canvas.drawRoundRect(new RectF(60, 60, size - 60, 76), 8, 8, paint);
        String text = chosenIn.getText().toString().trim();
        if (text.isEmpty()) text = "Your nugget will appear here.";
        paint.setColor(fg);
        paint.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD));
        float textSize = text.length() > 180 ? 52 : text.length() > 110 ? 62 : 74;
        paint.setTextSize(textSize);
        List<String> lines = wrapText(text, paint, size - 180);
        float y = 300;
        for (String line : lines) {
            canvas.drawText(line, 90, y, paint);
            y += textSize * 1.25f;
            if (y > size - 260) break;
        }
        paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        paint.setTextSize(40); paint.setColor(accent);
        String who = preacherIn.getText().toString().trim();
        String church = churchIn.getText().toString().trim();
        if (!who.isEmpty()) canvas.drawText(who, 90, size - 170, paint);
        paint.setTextSize(36); paint.setColor(fg);
        if (!church.isEmpty()) canvas.drawText(church, 90, size - 115, paint);
        paint.setTextSize(30); paint.setColor(accent);
        canvas.drawText("PREACHING NUGGETS", 90, size - 60, paint);
        return bmp;
    }

    private List<String> wrapText(String text, Paint paint, float maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (paint.measureText(trial) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(trial);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    private void sharePost() {
        if (!approvedBox.isChecked()) { toast("Tick approve first."); return; }
        try {
            File img = new File(getCacheDir(), "nugget-card.png");
            try (OutputStream out = new FileOutputStream(img)) {
                drawCard().compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            Uri uri = androidxFileUri(img);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.putExtra(Intent.EXTRA_TEXT, captionIn.getText().toString());
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Share approved post"));
        } catch (Exception e) {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, captionIn.getText().toString());
            startActivity(Intent.createChooser(send, "Share approved post"));
        }
    }

    /** FileProvider-free content URI via MediaStore insert of the cached card. */
    private Uri androidxFileUri(File img) throws Exception {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "preaching-nugget-" + System.currentTimeMillis() + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PreachingNuggets");
        }
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) throw new Exception("no media uri");
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            drawCard().compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return uri;
    }

    private void copyCaption() {
        if (!approvedBox.isChecked()) { toast("Tick approve first."); return; }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("Preaching Nuggets caption", captionIn.getText().toString()));
        toast("Caption copied.");
    }

    private void savePicture() {
        if (!approvedBox.isChecked()) { toast("Tick approve first."); return; }
        try {
            androidxFileUri(null);
            toast("Picture saved to Pictures/PreachingNuggets.");
        } catch (Exception e) {
            toast("Could not save picture: " + e.getMessage());
        }
    }

    private void shareNotes() {
        StringBuilder sb = new StringBuilder();
        sb.append(titleIn.getText().toString().isEmpty() ? "Service notes" : titleIn.getText().toString()).append("\n");
        if (!preacherIn.getText().toString().isEmpty()) sb.append(preacherIn.getText()).append("\n");
        if (!churchIn.getText().toString().isEmpty()) sb.append(churchIn.getText()).append("\n");
        sb.append("\nSummary\n").append(summaryTv.getText()).append("\n\nNuggets\n");
        for (Nuggets.Nugget n : Nuggets.rankNuggets(transcriptIn.getText().toString(), 8)) {
            sb.append("• ").append(n.text).append("\n");
        }
        sb.append("\nFull words\n").append(transcriptIn.getText());
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Preaching Nuggets service notes");
        send.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(send, "Share service notes"));
    }

    // ---------- draft ----------
    private void saveDraft() {
        if (titleIn == null) return;
        SharedPreferences prefs = getSharedPreferences("pn-draft", MODE_PRIVATE);
        prefs.edit()
            .putString("title", titleIn.getText().toString())
            .putString("preacher", preacherIn.getText().toString())
            .putString("church", churchIn.getText().toString())
            .putString("transcript", transcriptIn.getText().toString())
            .apply();
    }

    private void restoreDraft() {
        SharedPreferences prefs = getSharedPreferences("pn-draft", MODE_PRIVATE);
        titleIn.setText(prefs.getString("title", ""));
        preacherIn.setText(prefs.getString("preacher", ""));
        churchIn.setText(prefs.getString("church", ""));
        String t = prefs.getString("transcript", "");
        if (t != null && !t.isEmpty()) {
            finalText = new StringBuilder(t);
            transcriptIn.setText(t);
            renderLive("");
            updateSummary();
        }
        TextWatcher saver = new SimpleWatcher() {
            @Override public void afterTextChanged(Editable e) { saveDraft(); }
        };
        titleIn.addTextChangedListener(saver);
        preacherIn.addTextChangedListener(saver);
        churchIn.addTextChangedListener(saver);
    }
}
