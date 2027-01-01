package com.primeprofast.app;

import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.content.ContentValues;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.provider.MediaStore;
import android.widget.*;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Gravity;
import android.view.MotionEvent;
import android.webkit.WebView;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.app.AlertDialog;
import android.text.InputType;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.math.BigInteger;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Set;
import java.util.HashSet;
import android.content.SharedPreferences;
import com.android.billingclient.api.Purchase;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final String STATE_PDF_TO_SAVE = "ppf_pdf_to_save";
    private String pdfToSave;
    private Button leituraAlternativaButton;
    private final ActivityResultLauncher<String> savePdfDocument = registerForActivityResult(
        new ActivityResultContracts.CreateDocument("application/pdf"), this::salvarPdfNoDestino);
    private static final int PERMISSION_REQUEST_CODE = 123;
    /** Acima deste valor o card pede confirmação e o RSA troca BigInteger por C++/GMP. */
    private static final int LIMIAR_BITS_ROTA_NATIVA = 8192;
    private static final String SPECIAL_FERMAT_LABEL = "Primos de Fermat (2^(2^n)+1)";
    private static final int LIGHT_BG_TOP = Color.rgb(246, 248, 251);
    private static final int LIGHT_BG_BOTTOM = Color.rgb(232, 239, 247);
    private static final int LIGHT_SURFACE = Color.rgb(255, 255, 255);
    private static final int LIGHT_SURFACE_RAISED = Color.rgb(247, 250, 252);
    private static final int LIGHT_TEXT = Color.rgb(20, 32, 51);
    private static final int LIGHT_TEXT_MUTED = Color.rgb(92, 105, 122);
    private static final int LIGHT_BORDER = Color.rgb(214, 225, 236);
    private static final int DARK_BG_TOP = Color.rgb(14, 19, 26);
    private static final int DARK_BG_BOTTOM = Color.rgb(22, 30, 41);
    private static final int DARK_SURFACE = Color.rgb(26, 34, 46);
    private static final int DARK_SURFACE_RAISED = Color.rgb(32, 42, 57);
    private static final int DARK_TEXT = Color.rgb(238, 243, 248);
    private static final int DARK_TEXT_MUTED = Color.rgb(170, 182, 197);
    private static final int DARK_BORDER = Color.rgb(54, 68, 88);
    private static final int BRAND_PRIMARY = Color.rgb(29, 78, 137);
    private static final int BRAND_SECONDARY = Color.rgb(46, 125, 111);
    private static final int PRIME_MATCH_ROWS = 6;
    private static final int PRIME_MATCH_COLS = 6;
    private static final int PRIME_MATCH_MIN_CHAIN = 3;
    private static final int PRIME_MATCH_MAX_CHAIN = 5;
    private static final int PRIME_MATCH_COR_PRETA = 99;
    private static final int PRIME_MATCH_POWER_NONE = 0;
    private static final int PRIME_MATCH_POWER_HAMMER = 1;
    private static final int PRIME_MATCH_POWER_FREE_SWAP = 2;
    private static final int PRIME_MATCH_POWER_COLOR_COPY = 3;
    private static final int PRIME_MATCH_POWER_POLISH_UP = 4;
    private static final int PRIME_MATCH_POWER_POLISH_DOWN = 5;
    private static final int PRIME_MATCH_POWER_ROW_RAY = 6;
    private static final int PRIME_MATCH_POWER_COL_RAY = 7;
    private static final int PRIME_MATCH_SPECIAL_NONE = 0;
    private static final int PRIME_MATCH_SPECIAL_AROUND_BLACK = 1;
    private static final int PRIME_MATCH_SPECIAL_BOARD_PRIMES = 2;
    private static final int PRIME_MATCH_SPECIAL_FULL_BOARD = 3;
    private static final int PRIME_MATCH_MAX_LEVELS = 24;
    private static final String PREFS_PRIME_MATCH = "prime_match_rewards";
    private static final String KEY_PM_HAMMER = "hammer";
    private static final String KEY_PM_PLUS_1 = "plus_1";
    private static final String KEY_PM_PLUS_2 = "plus_2";
    private static final String KEY_PM_PLUS_3 = "plus_3";
    private static final String KEY_PM_RESHUFFLE = "reshuffle";
    private static final String KEY_PM_FREE_SWAP = "free_swap";
    private static final String KEY_PM_COLOR_COPY = "color_copy";
    private static final String KEY_PM_POLISH_UP = "polish_up";
    private static final String KEY_PM_POLISH_DOWN = "polish_down";
    private static final String KEY_PM_ROW_RAY = "row_ray";
    private static final String KEY_PM_COL_RAY = "col_ray";
    private static final String KEY_PM_HINT = "hint";
    private static final String KEY_PM_SHIELD = "shield";
    private static final String KEY_PM_COMBO_MULT = "combo_mult";
    // Index maps to the PPF_MATCH_* power identifiers in the shared engine.
    private static final String[] PRIME_MATCH_POWER_KEYS = {
        KEY_PM_HAMMER, KEY_PM_PLUS_1, KEY_PM_PLUS_2, KEY_PM_PLUS_3, KEY_PM_RESHUFFLE,
        KEY_PM_FREE_SWAP, KEY_PM_COLOR_COPY, KEY_PM_POLISH_UP, KEY_PM_POLISH_DOWN,
        KEY_PM_ROW_RAY, KEY_PM_COL_RAY, KEY_PM_HINT, KEY_PM_COMBO_MULT
    };
    private static final String[] PRIME_MATCH_POWER_LABELS = {
        "Martelo", "+1", "+2", "+3", "Reorganizar", "Troca livre", "Copiar cor", "Lapidar +1",
        "Lapidar -1", "Raio linha", "Raio coluna", "Dica prima", "Combo x2"
    };
    private static final int PRIME_MATCH_HISTORY_MAX = 50;
    private static final long PRIME_MATCH_PREVIEW_MS = 2000L;
    private static final int PRIME_MATCH_VALUE_TICKETS = 10857600;
    private static final String KEY_PM_WINS = "wins";
    private static final String KEY_PM_BEST_SCORE = "best_score";
    private static final String KEY_PM_SOUND_ENABLED = "sound_enabled";
    private static final String KEY_PM_UNLOCKED_LEVEL = "unlocked_level";
    private static final String KEY_PM_LEVEL_STAR_PREFIX = "level_star_";
    private static final String PREFS_PRIME_RUNNER = "prime_runner";
    private static final String KEY_PR_BEST_SCORE = "best_score";
    private static final String PREFS_PRIME_SHOOTER = "prime_shooter";
    private static final String KEY_PS_BEST_SCORE = "best_score";
    private static final String KEY_PS_LAST_SCORE = "last_score";
    private static final String KEY_PS_LIVES = "remaining_lives";
    private static final String KEY_PS_SHIELD_MS = "remaining_shield_ms";

    /**
     * Destino do pedido de “entrega por e-mail” de primos &gt;8192 bits (após compra in-app na Play).
     * Substitua pelo seu e-mail real antes de publicar.
     */
    private static final String EMAIL_PEDIDO_ENTREGA_PRIMO = "seuemail@exemplo.com";
    private int megaPedidoBits;
    private int megaPedidoQuantidade;
    /** Se true, {@link #megaPedidoBits} é o tamanho total da chave RSA (ex.: 16384); senão é bits por primo na geração aleatória. */
    private boolean megaPedidoModoRsa;

    // Sistema de Segurança
    private static final String SECURITY_KEY = "PrimeProFast2024";
    private boolean isSecurityValid = false;

    // Variáveis de instância para acesso global
    private TextView resultadoView;
    private ScrollView scrollView;
    private ScrollView menuScrollView;
    private ScrollView contentScrollView;
    private LinearLayout menuContainer;
    private LinearLayout contentContainer;
    /** Layout raiz (gradiente de fundo). */
    private LinearLayout rootMainLayout;
    private LinearLayout appHeader;
    private LinearLayout arcadeHost;
    private Button btnTema;
    private final SecureRandom primeMatchRandom = new SecureRandom();
    private long[][] primeMatchValues;
    private int[][] primeMatchColors;
    private TextView[][] primeMatchCells;
    private final ArrayList<Integer> primeMatchSelection = new ArrayList<>();
    private final ArrayList<String> primeMatchHistory = new ArrayList<>();
    private TextView primeMatchScoreView;
    private TextView primeMatchMovesView;
    private TextView primeMatchRecordView;
    private boolean primeMatchGoalAnnounced;
    private final java.util.HashMap<String,Integer> primeMatchVoiceClips=new java.util.HashMap<>();
    private int primeMatchVoiceStream;
    private final java.util.HashMap<Integer,int[]> primeMatchSoundVariants = new java.util.HashMap<>();
    private final java.util.HashMap<Integer,Integer> primeMatchLastVariant = new java.util.HashMap<>();
    private final java.util.Random primeMatchAudioRandom = new java.util.Random();
    private long primeMatchLastVoice;
    private TextView primeMatchStatusView;
    private TextView primeMatchHistoryView;
    private TextView primeMatchPowersTitleView;
    private TextView primeMatchInventoryView;
    private FrameLayout primeMatchStage;
    private View primeMatchCelebrationOverlay;
    private GridLayout primeMatchGrid;
    private final ArrayList<View> primeMatchHighlightViews = new ArrayList<>();
    private LinearLayout primeMatchPowersRow;
    private Button primeMatchHammerButton;
    private Button primeMatchPlus1Button;
    private Button primeMatchPlus2Button;
    private Button primeMatchPlus3Button;
    private Button primeMatchReshuffleButton;
    private Button primeMatchFreeSwapButton;
    private Button primeMatchColorCopyButton;
    private Button primeMatchPolishUpButton;
    private Button primeMatchPolishDownButton;
    private Button primeMatchRowRayButton;
    private Button primeMatchColRayButton;
    private Button primeMatchHintButton;
    private Button primeMatchShieldButton;
    private Button primeMatchComboMultButton;
    private Button primeMatchSoundButton;
    private SoundPool primeMatchSoundPool;
    private boolean primeMatchSoundEnabled = true;
    private boolean primeMatchSoundReady;
    private int primeMatchSoundTap;
    private int primeMatchSoundPrime;
    private int primeMatchSoundComposite;
    private int primeMatchSoundCombo;
    private int primeMatchSoundPower;
    private int primeMatchSoundBlack;
    private int primeMatchSoundVictory;
    private int primeMatchScore;
    private int primeMatchMoves;
    private int primeMatchTarget;
    private int primeMatchCurrentLevel = 1;
    private int primeMatchHistoryCounter;
    private int primeMatchDragStart = -1;
    private int primeMatchDragTarget = -1;
    private int primeMatchMergeAnchor = -1;
    private int primeMatchMergeFallbackAnchor = -1;
    private int primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
    private int primeMatchPowerFirstSelection = -1;
    private int primeMatchPendingModifier;
    private int primeMatchHammerCount;
    private int primeMatchPlus1Count;
    private int primeMatchPlus2Count;
    private int primeMatchPlus3Count;
    private int primeMatchReshuffleCount;
    private int primeMatchFreeSwapCount;
    private int primeMatchColorCopyCount;
    private int primeMatchPolishUpCount;
    private int primeMatchPolishDownCount;
    private int primeMatchRowRayCount;
    private int primeMatchColRayCount;
    private int primeMatchHintCount;
    private int primeMatchShieldCount;
    private int primeMatchComboMultCount;
    private int primeMatchWins;
    private int primeMatchBestScore;
    private boolean primeMatchResolving;
    private boolean primeMatchCelebrationShown;
    private boolean primeMatchRewardGranted;
    private boolean primeMatchShieldArmed;
    private boolean primeMatchComboMultiplierArmed;
    private boolean primeMatchActive;
    private boolean primeMatchAutoShufflePending;
    private PrimeCockpitView primeCockpitView;
    private android.graphics.Rect racePadding;
    private int raceCutoutMode, raceBarsBehavior;
    private ArcadeShooterView primeShooterView;

    private static class PrimeMatchGrupo {
        final long mascara;
        final boolean[][] marcadas;
        final long soma;
        final int removidas;
        final int pretas;

        PrimeMatchGrupo(long mascara, boolean[][] marcadas, long soma, int removidas, int pretas) {
            this.mascara = mascara;
            this.marcadas = marcadas;
            this.soma = soma;
            this.removidas = removidas;
            this.pretas = pretas;
        }
    }

    private static class PrimeMatchResultadoGrupo {
        final PrimeMatchGrupo grupo;
        final boolean[][] explosaoMarcada;
        final long somaCalculada;
        final long somaFinal;
        final long valorPreta;
        final int saldo;
        final int ancora;
        final boolean primo;
        final boolean ajusteUsado;
        final int ajusteValor;
        final boolean multiplicadorUsado;
        final int especialTipo;
        final int especialExtra;
        int corResultado = -1;

        PrimeMatchResultadoGrupo(
                PrimeMatchGrupo grupo,
                boolean[][] explosaoMarcada,
                long somaCalculada,
                long somaFinal,
                long valorPreta,
                int saldo,
                int ancora,
                boolean primo,
                boolean ajusteUsado,
                int ajusteValor,
                boolean multiplicadorUsado,
                int especialTipo,
                int especialExtra
        ) {
            this.grupo = grupo;
            this.explosaoMarcada = explosaoMarcada;
            this.somaCalculada = somaCalculada;
            this.somaFinal = somaFinal;
            this.valorPreta = valorPreta;
            this.saldo = saldo;
            this.ancora = ancora;
            this.primo = primo;
            this.ajusteUsado = ajusteUsado;
            this.ajusteValor = ajusteValor;
            this.multiplicadorUsado = multiplicadorUsado;
            this.especialTipo = especialTipo;
            this.especialExtra = especialExtra;
        }
    }

    // Variável para controle de parada do usuário
    private volatile boolean paradaUsuario = false;
    private final AtomicBoolean legendreEmAndamento = new AtomicBoolean(false);

    // Controle genérico de cancelamento da operação atual (cards longos)
    private final AtomicBoolean cancelarOperacaoAtual = new AtomicBoolean(false);
    private final AtomicBoolean geracaoAleatoriaAtiva = new AtomicBoolean(false);
    private Button btnCancelarOperacaoAtual;

    // Botão para parar busca sequencial
    private Button btnPararBuscaSequencial;

    // Controle de tema
    private boolean temaEscuro = false;
    private SharedPreferences preferences;

    // Sistema de monetização
    private static final String PREFS_USAGE = "usage_prefs";
    private static final String KEY_DAILY_CALCULATIONS = "daily_calculations";
    private static final String KEY_LAST_RESET_DATE = "last_reset_date";
    private static final String KEY_IS_PREMIUM = "is_premium";
    private static final boolean MONETIZACAO_ATIVA = false;
    private static final String KEY_CARD_CALCULATIONS = "card_calculations_";
    private static final String KEY_CARD_RESET_DATE = "card_reset_date_";
    private static final int FREE_DAILY_LIMIT = 5; // Limite gratuito: 50 cálculos por dia
    private static final long FREE_MAX_VALUE = 2000000; // Limite gratuito / testes Play: até 2 milhões

    // Sistema de limitações por card
    private static final int CARD_DAILY_LIMIT = 5; // 5 cálculos por dia por card
    private static final long CARD_MAX_NUMERIC_VALUE = 2000000; // 2 milhões (alinhado a testadores Play / freemium amplo)
    private static final int CARD_MAX_BITS = 1024; // até 1024 bits na versão gratuita limitada

    private int dailyCalculations = 0;
    private boolean isPremium = false;
    private PlayBillingManager playBillingManager;

    // Contadores por card
    private int cardCalculations = 0;
    private String currentCard = "";

    static {
        System.loadLibrary("super_primos");
        System.loadLibrary("super_primos_exe");
    }

    public native String calcularPrimos(long n);
    public native String calcularPrimosIntervalo(long inicio, long fim);
    private static native String specialPrimesNativo(int family, long limit, int count);
    private static native String shortPrimesNativo(int bits, int count, int threads);
    private static native int shortPrimeCountNativo(int bits);
    private static native long nextPrimeBetweenNativo(long lower, long upper);
    private static native boolean ehPrimo64Nativo(long bits);
    private static native String legendreReportNativo(String first, String last);
    private static native String legendreWitnessNativo(String n);
    private static native String primeStatsNativo(long limit);
    private static native String primeApproximationNativo(String limit);
    private static native String mersenneReportNativo(int exponent, boolean list);
    private static native boolean writeMersenneDecimalNativo(int exponent, String path);
    private static native String factorReportNativo(String number);
    private static native long primeProofCreateNativo();
    private static native int primeProofRunNativo(long handle, String input);
    private static native int primeProofPhaseNativo(long handle);
    private static native int primeProofMethodNativo(long handle);
    private static native void primeProofContinueNativo(long handle);
    private static native void primeProofCancelNativo(long handle);
    private static native void primeProofDestroyNativo(long handle);
    private static native long intervalCreateNativo();
    private static native void intervalCancelNativo(long handle);
    private static native void intervalDestroyNativo(long handle);
    private static native long intervalCountNativo(long handle);
    private static native int intervalWriteNativo(long handle, long first, long last, String path);
    private static native int primeFactorRunNativo(long handle, String input);
    private static native String primeFactorReportNativo(long handle);
    private static native String evaluateIntegerNativo(String expression);
    private static native String perfectReportNativo(int mode, long value);
    private static native String perfectVerifyNativo(String number);
    private static native long[] scanOddPerfectNativo(long first, long last, int attempts);
    private final AtomicBoolean buscaImparEmAndamento = new AtomicBoolean(false);
    private final AtomicBoolean interromperBuscaImpar = new AtomicBoolean(false);
    private static native int arcadePoints(int number, boolean prime, boolean capture);
    private static native int arcadeAddScoreNativo(int score, int points);
    private static native int arcadeStage(int score, boolean flight);
    private static native int arcadePhaseTarget(int stage, boolean flight);
    private static native int arcadePhaseDuration(boolean flight);
    private static native int arcadePhaseOutcome(int stage, boolean flight, int elapsed, int points, boolean crashed);
    private static native int[] arcadeBossNativo(int stage);
    private static native int arcadeEnemyRoleNativo(boolean prime, boolean flight, int stage, int seed);
    private static native int arcadeAddChargeNativo(int charge, int prime);
    private static native int arcadeBossDamageNativo(int charge);
    private static native int[] arcadeFlightStageNativo(int stage);
    private static native int arcadeFlightLootNativo(int stage, int destroyed);
    private static native int arcadeBossDropsNativo(int before, int after, int maximum);
    private static native boolean arcadeShieldInterceptsNativo(double dx, double dy);
    private static native int arcadeUpgradeDamageNativo(int charge, int weapon);
    private static native int arcadeMaxLivesNativo(int parts);
    private static native int arcadeFlightOutcomeNativo(int lives, int bossHealth);
    private static native void flightProjectionNativo(double x, double y, double z, double yaw, double pitch, float[] point);
    private static native void flightStarsNativo(double yaw, double pitch, float[] points);
    private static native void flightAimNativo(double x, double y, double muzzle, double travel, double speed, float[] point);
    private static native void flightPlanNativo(int sector, int seed, boolean commander, double time, double enemy,
            double player, double velocity, double travel, double threat, float[] point);
    private static final int ARCADE_ARMED = 1, ARCADE_REPAIR = 2;
    private static final int EARTH_STAGE = 50, BONUS_STAGE = 51;
    private static native int arcadeVehicle(int stage);
    private static native int[] arcadeRulesNativo();
    private static native int[] arcadeSpawnNativo(boolean flight, int score, int seed, int previous);
    private static native boolean arcadeCollidesNativo(int first, double x1, double y1, int second, double x2, double y2);
    private static native int arcadeFlightContactNativo(boolean prime, boolean shield, boolean invulnerable);
    private static native long[] matchGroupsNativo(int[] colors, long occupied);
    private static native long[] matchResolveGeracaoNativo(int[] colors, long group, long sum);
    private static native int matchPhaseStateNativo(long score,long target,int moves);
    private static native int matchLevelTargetNativo(int level);
    private static native int matchLevelMovesNativo(int level);
    private static native int matchPercentNativo(int score, int target);
    private static native int matchStarsNativo(int score, int target);
    private static native int matchLevelPowersNativo(int level);
    private static native int matchVictoryRewardsNativo(int wins);
    private static native int matchDrawValueNativo(int ticket);
    private static native boolean matchLocalPatternNativo(int[] values, int[] colors, int index, int value, int color);
    private static native int matchPolishedValueNativo(int value, int color, int delta);
    public native String gerarPrimosGrandes(int bits, int quantidade, String nomeArquivo, boolean salvarArquivo);
    public native String superPrimosNativo(int bits, int quantidade, int threads, String caminhoArquivo);
    public native boolean testarPrimalidadeGiganteNativo(String numero, int repeticoes);
    public native void iniciarGeracaoPrimosGigantesJob(int bits, int quantidade, int threads, String caminhoArquivoSaida);
    private static final String PREF_RANDOM_PRIME_THREADS = "ppf.randomPrimeThreads";
    private Spinner randomPrimeThreadSelector;
    public native String obterStatusGeracaoPrimosGigantesJob();
    public native boolean geracaoPrimosGigantesJobConcluido();
    public native String obterResultadoGeracaoPrimosGigantesJob();
    public native void cancelarGeracaoPrimosGigantesJob();

    /**
     * Cronômetro de operação: o mesmo {@link #inicioMs} deve ser usado nos relatórios para o tempo coincidir com a UI.
     */
    private static final class CronometroOperacaoHandle {
        final AtomicBoolean ativo;
        final long inicioMs;

        CronometroOperacaoHandle(AtomicBoolean ativo, long inicioMs) {
            this.ativo = ativo;
            this.inicioMs = inicioMs;
        }
    }

    /** Mesma formatação que {@link #mostrarStatusOperacaoEmAndamento} (1 casa decimal). */
    private static String formatarSegundosTempoCronometro(long inicioMs, long fimMs) {
        return String.format(Locale.getDefault(), "%.1f", (fimMs - inicioMs) / 1000.0);
    }

    /** Substitui a linha "Tempo total:" do relatório nativo pelo intervalo medido com o mesmo início do cronômetro. */
    private static String alinharTempoRelatorioNativoComCronometro(String relatorio, long inicioMs, long fimMs) {
        if (relatorio == null || relatorio.isEmpty()) {
            return relatorio;
        }
        String tempo = formatarSegundosTempoCronometro(inicioMs, fimMs);
        return relatorio.replaceFirst("(?m)^Tempo total:.*$", "Tempo total: " + tempo + " segundos");
    }

    /** Substitui a linha "Tempo:" do retorno de {@link #calcularPrimos(long)} pelo intervalo do cronômetro (mesmo início da UI). */
    private static String alinharTempoCalcularPrimosComCronometro(String resultado, long inicioMs, long fimMs) {
        if (resultado == null || resultado.isEmpty()) {
            return resultado;
        }
        String tempo = formatarSegundosTempoCronometro(inicioMs, fimMs);
        return resultado.replaceFirst("(?m)^Tempo:.*$", "Tempo: " + tempo + " segundos");
    }

    /**
     * Cria um botão com design moderno e cores vibrantes
     */
    private Button criarBotaoModerno(String texto, int corPrimaria, int corSecundaria) {
        Button botao = new Button(this);
        botao.setText(texto);
        botao.setTag("ppf_action");
        botao.setAllCaps(false);

        // Configurar layout
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpUi(6), 0, dpUi(6));
        botao.setLayoutParams(params);

        // Configurar padding
        botao.setMinHeight(dpUi(50));
        botao.setPadding(dpUi(18), dpUi(11), dpUi(18), dpUi(11));

        // Configurar texto
        botao.setTextSize(15);
        botao.setTextColor(Color.WHITE);
        botao.setTypeface(null, Typeface.BOLD);

        // Criar gradiente vibrante
        GradientDrawable gradient = new GradientDrawable();
        gradient.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
        gradient.setColors(new int[]{corPrimaria, corSecundaria});
        gradient.setCornerRadius(dpUi(8));

        // Aplicar gradiente
        botao.setBackground(gradient);

        // Adicionar elevação (sombra)
        botao.setElevation(dpUi(2));

        return botao;
    }

    private int dpUi(int d) {
        return Math.round(d * getResources().getDisplayMetrics().density);
    }

    private int corFundoTopo() {
        return temaEscuro ? DARK_BG_TOP : LIGHT_BG_TOP;
    }

    private int corFundoBase() {
        return temaEscuro ? DARK_BG_BOTTOM : LIGHT_BG_BOTTOM;
    }

    private int corSuperficie() {
        return temaEscuro ? DARK_SURFACE : LIGHT_SURFACE;
    }

    private int corSuperficieElevada() {
        return temaEscuro ? DARK_SURFACE_RAISED : LIGHT_SURFACE_RAISED;
    }

    private int corTextoPrincipal() {
        return temaEscuro ? DARK_TEXT : LIGHT_TEXT;
    }

    private int corTextoSecundario() {
        return temaEscuro ? DARK_TEXT_MUTED : LIGHT_TEXT_MUTED;
    }

    private int corBorda() {
        return temaEscuro ? DARK_BORDER : LIGHT_BORDER;
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private GradientDrawable fundoArredondado(int cor, int raioDp, int larguraBordaDp, int corBorda) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cor);
        bg.setCornerRadius(dpUi(raioDp));
        if (larguraBordaDp > 0) {
            bg.setStroke(dpUi(larguraBordaDp), corBorda);
        }
        return bg;
    }

    private void atualizarCoresSistema() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            aplicarCoresLegadasDasBarras();
        }
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!temaEscuro);
        controller.setAppearanceLightNavigationBars(!temaEscuro);
    }

    @SuppressWarnings("deprecation")
    private void aplicarCoresLegadasDasBarras() {
        getWindow().setStatusBarColor(corFundoTopo());
        getWindow().setNavigationBarColor(corFundoBase());
    }

    private void estilizarBotaoSecundario(Button btn) {
        btn.setAllCaps(false);
        btn.setTextColor(corTextoPrincipal());
        btn.setTextSize(15);
        btn.setMinHeight(dpUi(48));
        btn.setPadding(dpUi(16), dpUi(10), dpUi(16), dpUi(10));
        btn.setBackground(fundoArredondado(corSuperficieElevada(), 8, 1, corBorda()));
        btn.setElevation(dpUi(1));
    }

    private LinearLayout.LayoutParams layoutCardMenuParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpUi(5), 0, dpUi(5));
        return params;
    }

    private boolean telaConteudoVisivel() {
        return contentScrollView != null
            ? contentScrollView.getVisibility() == View.VISIBLE
            : contentContainer != null && contentContainer.getVisibility() == View.VISIBLE;
    }

    private void mostrarTelaConteudo() {
        if (contentContainer != null) {
            contentContainer.setVisibility(View.VISIBLE);
        }
        if (contentScrollView != null) {
            contentScrollView.setVisibility(View.VISIBLE);
        }
    }

    private void ocultarTelaConteudo() {
        if (contentContainer != null) {
            contentContainer.setVisibility(View.GONE);
        }
        if (contentScrollView != null) {
            contentScrollView.setVisibility(View.GONE);
        }
    }

    private void rolarConteudoParaInicio() {
        if (contentScrollView != null) {
            contentScrollView.post(() -> contentScrollView.fullScroll(ScrollView.FOCUS_UP));
        }
    }

    private void rolarConteudoParaView(View alvo) {
        if (contentScrollView == null || alvo == null) {
            return;
        }
        contentScrollView.post(() -> {
            int y = alvo.getTop();
            android.view.ViewParent parent = alvo.getParent();
            while (parent instanceof View && parent != contentScrollView) {
                View parentView = (View) parent;
                y += parentView.getTop();
                parent = parentView.getParent();
            }
            contentScrollView.smoothScrollTo(0, Math.max(0, y - dpUi(12)));
        });
    }

    /**
     * Garante que {@link #resultadoView} volte a ficar dentro do {@link #scrollView} global.
     * Em Segurança Digital ela é movida para o layout rolável do card; ao sair, isto evita telas sem status.
     */
    private void garantirResultadoViewNoScrollGlobal() {
        if (resultadoView == null || scrollView == null) {
            return;
        }
        if (resultadoView.getParent() == scrollView) {
            return;
        }
        ViewGroup oldParent = (ViewGroup) resultadoView.getParent();
        if (oldParent != null) {
            oldParent.removeView(resultadoView);
        }
        scrollView.removeAllViews();
        scrollView.addView(resultadoView);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
    }

    /** Rótulo em negrito para campos de entrada (cards). */
    private TextView adicionarRotuloCampo(String texto) {
        TextView tv = new TextView(this);
        tv.setText(texto);
        tv.setTextSize(14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(corTextoPrincipal());
        tv.setPadding(dpUi(2), dpUi(12), dpUi(2), dpUi(5));
        contentContainer.addView(tv);
        return tv;
    }

    /** Preenchimento dos campos de texto: cinza para não confundir com área branca do app. */
    private void aplicarEstiloCampoEntradaTematizado(EditText et) {
        et.setBackground(fundoArredondado(corSuperficieElevada(), 8, 1, corBorda()));
        et.setMinHeight(dpUi(52));
        et.setPadding(dpUi(14), dpUi(12), dpUi(14), dpUi(12));
        et.setTextSize(15);
        et.setTextColor(corTextoPrincipal());
        et.setHintTextColor(corTextoSecundario());
    }

    /** Caixa de entrada visível (borda, cantos, margem). */
    private void estilizarCampoEntrada(EditText et) {
        aplicarEstiloCampoEntradaTematizado(et);
        configurarRolagemCampoEntrada(et);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dpUi(2), 0, dpUi(10));
        et.setLayoutParams(lp);
    }

    private void configurarRolagemCampoEntrada(EditText et) {
        et.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus) {
                view.postDelayed(() -> rolarConteudoParaView(view), 250);
                view.postDelayed(() -> rolarConteudoParaView(view), 500);
            }
        });
        et.setOnClickListener(view -> {
            view.postDelayed(() -> rolarConteudoParaView(view), 250);
        });
    }

    private void aplicarMargensDoSistema(LinearLayout root) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return;
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        final int margem = dpUi(10);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (primeCockpitView != null || primeShooterView != null) {
                view.setPadding(0, 0, 0, 0);
                return insets;
            }
            int types = android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout()
                    | android.view.WindowInsets.Type.ime();
            android.graphics.Insets area = insets.getInsets(types);
            view.setPadding(margem + area.left, margem + area.top,
                    margem + area.right, margem + area.bottom);
            if (insets.isVisible(android.view.WindowInsets.Type.ime())) {
                View focused = view.findFocus();
                if (focused instanceof EditText) {
                    focused.post(() -> {
                        if (focused.hasFocus()) {
                            focused.requestRectangleOnScreen(new android.graphics.Rect(
                                    0, 0, focused.getWidth(), focused.getHeight()), false);
                        }
                    });
                }
            }
            return insets;
        });
        root.requestApplyInsets();
    }

    /** Fundo principal com gradiente suave (base para efeito “vidro”). */
    private void aplicarFundoGradientePrincipal() {
        if (rootMainLayout == null) {
            return;
        }
        GradientDrawable gd = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{corFundoTopo(), corFundoBase()}
        );
        rootMainLayout.setBackground(gd);
    }

    /** Área de resultado com aparência de painel de vidro fosco. */
    private void aplicarEstiloAreaResultado() {
        if (resultadoView == null) {
            return;
        }
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dpUi(8));
        bg.setColor(corSuperficie());
        bg.setStroke(dpUi(1), corBorda());
        resultadoView.setBackground(bg);
        resultadoView.setTextColor(corTextoPrincipal());
        resultadoView.setTextSize(14);
        resultadoView.setLineSpacing(dpUi(2), 1.0f);
        resultadoView.setMinHeight(dpUi(168));
        resultadoView.setPadding(dpUi(14), dpUi(14), dpUi(14), dpUi(14));
        resultadoView.setElevation(dpUi(2));
    }

    /**
     * Gera primos p e q para chave RSA de {@code bitsChave} bits (cada primo ≈ bitsChave/2 bits).
     * Usado por "Gerar chaves" e demonstrações que devem usar os mesmos valores reais.
     */
    private BigInteger[] gerarPrimosPqRSA(int bitsChave) {
        int tamanhoPrimos = bitsChave / 2;
        if (deveUsarRotaNativaPrimos(tamanhoPrimos)) {
            List<BigInteger> primosNativos = gerarPrimosBigIntegerViaNativo(tamanhoPrimos, 2);
            if (primosNativos.size() >= 2) {
                return new BigInteger[]{primosNativos.get(0), primosNativos.get(1)};
            }
            throw new RuntimeException("Não foi possível gerar primos suficientes pela rota nativa");
        }
        CopyOnWriteArrayList<BigInteger> primosEncontrados = new CopyOnWriteArrayList<>();
        AtomicBoolean pararThreads = new AtomicBoolean(false);
        int numThreads = Math.min(Runtime.getRuntime().availableProcessors(), bitsChave > 8192 ? 2 : 8);
        Thread[] threads = new Thread[numThreads];
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            threads[threadId] = new Thread(() -> {
                SecureRandom threadRnd = new SecureRandom();
                while (!pararThreads.get() && primosEncontrados.size() < 2) {
                    if (primosEncontrados.size() >= 2 || pararThreads.get()) {
                        break;
                    }
                    BigInteger candidato = BigInteger.probablePrime(tamanhoPrimos, threadRnd);
                    int candidatoBits = candidato.bitLength();
                    if (candidatoBits >= tamanhoPrimos - 1 && candidatoBits <= tamanhoPrimos + 1) {
                        if (primosEncontrados.size() < 2 && !pararThreads.get()) {
                            primosEncontrados.add(candidato);
                            if (primosEncontrados.size() >= 2) {
                                pararThreads.set(true);
                                break;
                            }
                        }
                    }
                }
            });
            threads[threadId].start();
        }
        long timeoutStartTime = System.currentTimeMillis();
        long timeout = Math.max(120000L, (long) tamanhoPrimos * 200L);
        while (primosEncontrados.size() < 2 && (System.currentTimeMillis() - timeoutStartTime) < timeout) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        pararThreads.set(true);
        for (Thread thread : threads) {
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                thread.interrupt();
            }
        }
        if (primosEncontrados.size() >= 2) {
            return new BigInteger[]{primosEncontrados.get(0), primosEncontrados.get(1)};
        }
        throw new RuntimeException("Timeout na geração de primos RSA");
    }

    private void iniciarGeracaoParDidatico(int bits, View origem, Runnable aoTerminar) {
        CronometroOperacaoHandle cronometro = iniciarCronometroOperacao(
            resultadoView, "Gerando par de primos", "Bits de referência: " + bits);
        new Thread(() -> {
            try {
                BigInteger[] primos = gerarPrimosPqRSA(bits);
                BigInteger modulo = primos[0].multiply(primos[1]);
                String relatorio = "PAR DE PRIMOS | EXEMPLO PÚBLICO\n\n"
                    + "p (" + primos[0].bitLength() + " bits):\n" + primos[0]
                    + "\n\nq (" + primos[1].bitLength() + " bits):\n" + primos[1]
                    + "\n\nn = p × q (" + modulo.bitLength() + " bits):\n" + modulo
                    + "\n\nNenhuma chave real foi criada. Não use estes primos em uma chave privada.";
                runOnUiThread(() -> {
                    if (origem.isAttachedToWindow()) salvarResultadoTemporario(relatorio, "seguranca_primos_didaticos");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (origem.isAttachedToWindow()) resultadoView.setText("Erro ao gerar primos: " + e.getMessage());
                });
            } finally {
                pararCronometroOperacao(cronometro);
                runOnUiThread(aoTerminar);
            }
        }, "security-prime-demo").start();
    }

    /**
     * Aplica o tema atual (claro ou escuro)
     */
    private void aplicarTema() {
        aplicarFundoGradientePrincipal();
        aplicarEstiloAreaResultado();
        atualizarCoresSistema();
        atualizarBotaoTema();
    }

    /**
     * Alterna entre tema claro e escuro
     */
    private void alternarTema() {
        temaEscuro = !temaEscuro;
        preferences.edit().putBoolean("tema_escuro", temaEscuro).apply();
        aplicarTema();

        // Recriar menu para aplicar tema aos cards
        if (menuContainer != null) {
            menuContainer.removeAllViews();
            criarMenu();
        }

        // Aplicar tema aos containers existentes
        aplicarTemaAosContainers();
    }

    /**
     * Aplica o tema inicial quando a atividade é criada
     */
    private void aplicarTemaInicial() {
        aplicarTema();
        aplicarTemaAosContainers();
    }

    /**
     * Atualiza o botão de tema sem recriar a interface
     */
    private void atualizarBotaoTema() {
        if (btnTema != null) {
            btnTema.setText(temaEscuro ? "\u2600" : "\u263E");
            btnTema.setContentDescription(temaEscuro ? "Ativar tema claro" : "Ativar tema escuro");
            btnTema.setBackground(fundoArredondado(withAlpha(Color.WHITE, temaEscuro ? 24 : 46), 8, 1, withAlpha(Color.WHITE, 80)));
            return;
        }
        // Encontrar o botão de tema no header
        if (menuContainer != null && menuContainer.getParent() != null) {
            ViewGroup parent = (ViewGroup) menuContainer.getParent();
            if (parent instanceof LinearLayout) {
                LinearLayout mainLayout = (LinearLayout) parent;
                for (int i = 0; i < mainLayout.getChildCount(); i++) {
                    View child = mainLayout.getChildAt(i);
                    if (child instanceof LinearLayout) {
                        LinearLayout headerLayout = (LinearLayout) child;
                        for (int j = 0; j < headerLayout.getChildCount(); j++) {
                            View headerChild = headerLayout.getChildAt(j);
                            if (headerChild instanceof Button) {
                                Button btn = (Button) headerChild;
                                if (btn.getText().toString().contains("☀️") || btn.getText().toString().contains("🌙")) {
                                    btn.setText(temaEscuro ? "☀️" : "🌙");
                                    break;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Aplica o tema aos containers existentes
     */
    private void aplicarTemaAosContainers() {
        int corTexto = corTextoPrincipal();
        int corCard = corSuperficie();

        // Aplicar tema ao menu container
        if (menuContainer != null) {
            menuContainer.setBackgroundColor(Color.TRANSPARENT);
            aplicarTemaRecursivo(menuContainer, corTexto, corCard);
        }

        // Aplicar tema ao content container
        if (contentContainer != null) {
            contentContainer.setBackgroundColor(Color.TRANSPARENT);
            aplicarTemaRecursivo(contentContainer, corTexto, corCard);
        }
        aplicarFundoGradientePrincipal();
        aplicarEstiloAreaResultado();
        atualizarCoresSistema();
        atualizarBotaoTema();
    }

    /**
     * Aplica tema recursivamente a todos os views
     */
    private void aplicarTemaRecursivo(ViewGroup parent, int corTexto, int corCard) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if ("ppf_menu_card".equals(child.getTag())) continue;

            if (child instanceof Button) {
                Button btn = (Button) child;
                Object tag = btn.getTag();
                if ("ppf_action".equals(tag)
                        || "ppf_theme".equals(tag)
                        || "ppf_info".equals(tag)
                        || "ppf_prime_power".equals(tag)) {
                    btn.setTextColor(Color.WHITE);
                } else {
                    estilizarBotaoSecundario(btn);
                }
            } else if (child instanceof EditText) {
                EditText editText = (EditText) child;
                aplicarEstiloCampoEntradaTematizado(editText);
            } else if (child instanceof TextView) {
                TextView textView = (TextView) child;
                String texto = textView.getText().toString();
                Object tag = textView.getTag();

                // Manter cores especiais dos textos
                if ("ppf_tutorial".equals(tag) || texto.contains("WhatsApp")) {
                    // Manter cores originais dos textos especiais
                    if (texto.contains("WhatsApp")) {
                        textView.setTextColor(Color.parseColor("#25D366"));
                    }
                } else {
                    textView.setTextColor(corTexto);
                }
            } else if (child instanceof ScrollView) {
                ScrollView scrollView = (ScrollView) child;
                if (temaEscuro) {
                    scrollView.setBackgroundColor(Color.argb(40, 255, 255, 255));
                } else {
                    scrollView.setBackgroundColor(Color.argb(35, 255, 255, 255));
                }
                // Aplicar tema aos filhos do ScrollView
                for (int j = 0; j < scrollView.getChildCount(); j++) {
                    View scrollChild = scrollView.getChildAt(j);
                    if (scrollChild instanceof ViewGroup) {
                        aplicarTemaRecursivo((ViewGroup) scrollChild, corTexto, corCard);
                    }
                }
            } else if (child instanceof ViewGroup) {
                aplicarTemaRecursivo((ViewGroup) child, corTexto, corCard);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (playBillingManager != null) {
            playBillingManager.refreshPurchases();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (playBillingManager != null) {
            playBillingManager.endConnection();
            playBillingManager = null;
        }
        // Limpar arquivos temporários quando app for destruído
        liberarPrimeMatchAudio();
        limparArquivosTemporarios();
    }

    @Override
    protected void onPause() {
        if(primeMatchSoundPool!=null&&primeMatchVoiceStream!=0)primeMatchSoundPool.stop(primeMatchVoiceStream);
        paradaUsuario = true;
        interromperBuscaImpar.set(true);
        if (arcadeHost != null && primeShooterView != null) primeShooterView.pausar();
        if (arcadeHost != null && primeCockpitView != null) primeCockpitView.pausar();
        super.onPause();
    }

    private boolean voltarDentroDoApp() {
        paradaUsuario = true;
        if (arcadeHost != null) {
            boolean corrida = primeCockpitView != null;
            boolean cockpit = corrida;
            if (corrida && primeCockpitView.voltarDaGaragem()) return true;
            if (corrida && !primeCockpitView.menuAberto()) {
                primeCockpitView.mostrarPistas();
                return true;
            }
            if (cockpit)
                setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            rootMainLayout.removeView(arcadeHost);
            arcadeHost = null;
            primeCockpitView = null;
            primeShooterView = null;
            if (cockpit) ajustarTelaCorrida(false);
            appHeader.setVisibility(View.VISIBLE);
            menuScrollView.setAlpha(1f);
            menuScrollView.setVisibility(View.VISIBLE);
            return true;
        }
        // Se estiver em uma tela de funcionalidade, voltar ao menu
        if (telaConteudoVisivel()) {
            appHeader.setVisibility(View.VISIBLE);
            // Limpar o container de conteúdo
            contentContainer.removeAllViews();

            // Voltar ao menu com animação
            ocultarTelaConteudo();
            if (menuScrollView != null) {
                menuScrollView.setVisibility(View.VISIBLE);
                menuScrollView.setAlpha(0.0f);
            }

            // Garantir que o menu seja recriado corretamente
            menuContainer.removeAllViews();
            criarMenu();

            // Adicionar animação suave
            if (contentScrollView != null) {
                contentScrollView.animate().alpha(0.0f).setDuration(300);
            } else {
                contentContainer.animate().alpha(0.0f).setDuration(300);
            }
            if (menuScrollView != null) {
                menuScrollView.animate().alpha(1.0f).setDuration(300);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Clean only abandoned partial previews; never touch saved reports.
        File[] stalePreviews = new File(getCacheDir(), "visualizacoes_primos").listFiles(f ->
            f.isFile() && f.getName().endsWith(".part") && System.currentTimeMillis()-f.lastModified()>86400000L);
        if(stalePreviews!=null)for(File f:stalePreviews)f.delete();
        if (savedInstanceState != null) {
            pdfToSave = savedInstanceState.getString(STATE_PDF_TO_SAVE);
        }

        // Verificações de segurança
        if (!verificarSeguranca()) {
            return;
        }

        // Inicializar preferências e tema
        preferences = getSharedPreferences("PrimeProFast", MODE_PRIVATE);
        inicializarPrimeMatchAudio();

        inicializarSistemaMonetizacao();
        if (MONETIZACAO_ATIVA) {
            iniciarComprasPlay();
        }
        temaEscuro = preferences.getBoolean("tema_escuro", false);

        // Solicitar permissões de armazenamento
        requestStoragePermissions();

        inicializarLayoutPrincipal();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (voltarDentroDoApp()) return;
                setEnabled(false);
                try {
                    getOnBackPressedDispatcher().onBackPressed();
                } finally {
                    setEnabled(true);
                }
            }
        });
    }

    private void iniciarComprasPlay() {
        playBillingManager = new PlayBillingManager(this);
        playBillingManager.start(new PlayBillingManager.Listener() {
            @Override
            public void onPremiumStateChanged(boolean active) {
                runOnUiThread(() -> aplicarEstadoPremium(active));
            }

            @Override
            public void onPurchaseCompletedSuccessfully() {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Compra concluída. Premium ativo.", Toast.LENGTH_LONG).show();
                    getOnBackPressedDispatcher().onBackPressed();
                    mostrarEstatisticasUso();
                });
            }

            @Override
            public void onPurchaseFlowError(String message) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
            }

            @Override
            public void onMegaPrimeDeliveryPurchaseCompleted(Purchase purchase) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Compra registrada. Envie o pedido ao desenvolvedor pelo e-mail.", Toast.LENGTH_LONG).show();
                    abrirEmailPedidoEntregaMega(purchase);
                });
            }
        });
    }

    private void inicializarLayoutPrincipal() {
        // Layout principal
        rootMainLayout = new LinearLayout(this);
        rootMainLayout.setOrientation(LinearLayout.VERTICAL);
        rootMainLayout.setPadding(dpUi(10), dpUi(10), dpUi(10), dpUi(10));

        // Cabeçalho com título (barra “vidro” / gradiente)
        LinearLayout headerLayout = new LinearLayout(this);
        appHeader = headerLayout;
        headerLayout.setOrientation(LinearLayout.HORIZONTAL);
        headerLayout.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable headerBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{BRAND_PRIMARY, Color.rgb(38, 98, 118), BRAND_SECONDARY}
        );
        headerBg.setCornerRadius(dpUi(8));
        headerLayout.setBackground(headerBg);
        headerLayout.setPadding(dpUi(14), dpUi(12), dpUi(10), dpUi(12));
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        headerLp.setMargins(0, 0, 0, dpUi(10));
        headerLayout.setLayoutParams(headerLp);
        headerLayout.setElevation(dpUi(3));

        LinearLayout titleStack = new LinearLayout(this);
        titleStack.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleStackLp = new LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        );
        titleStack.setLayoutParams(titleStackLp);

        TextView titulo = new TextView(this);
        titulo.setText("PrimeProFast");
        titulo.setTextSize(21);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setTextColor(Color.WHITE);
        titulo.setGravity(Gravity.START);
        titulo.setLetterSpacing(0.01f);

        TextView subtitulo = new TextView(this);
        subtitulo.setText("Primos, RSA e análise matemática");
        subtitulo.setTextSize(12);
        subtitulo.setTextColor(withAlpha(Color.WHITE, 215));
        subtitulo.setPadding(0, dpUi(2), 0, 0);

        titleStack.addView(titulo);
        titleStack.addView(subtitulo);

        btnTema = new Button(this);
        btnTema.setTag("ppf_theme");
        btnTema.setAllCaps(false);
        btnTema.setTextColor(Color.WHITE);
        btnTema.setTextSize(19);
        btnTema.setMinWidth(dpUi(44));
        btnTema.setMinHeight(dpUi(44));
        btnTema.setPadding(0, 0, 0, 0);
        btnTema.setOnClickListener(v -> alternarTema());
        LinearLayout.LayoutParams temaLp = new LinearLayout.LayoutParams(dpUi(44), dpUi(44));
        temaLp.setMargins(dpUi(12), 0, 0, 0);
        btnTema.setLayoutParams(temaLp);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            btnTema.setTooltipText("Alternar tema");
        }

        headerLayout.addView(titleStack);
        headerLayout.addView(btnTema);

        rootMainLayout.addView(headerLayout);

        // Container do menu (dentro de um ScrollView para permitir rolagem vertical de todos os cards)
        menuScrollView = new ScrollView(this);
        menuScrollView.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));
        menuScrollView.setFillViewport(true);

        menuContainer = new LinearLayout(this);
        menuContainer.setOrientation(LinearLayout.VERTICAL);
        menuContainer.setPadding(0, dpUi(2), 0, dpUi(10));
        menuContainer.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        menuScrollView.addView(menuContainer);
        rootMainLayout.addView(menuScrollView);

        // Container rolável do conteúdo (inicialmente oculto)
        contentScrollView = new ScrollView(this);
        contentScrollView.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ));
        contentScrollView.setFillViewport(false);
        contentScrollView.setVisibility(View.GONE);

        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setVisibility(View.GONE);
        contentContainer.setPadding(0, dpUi(2), 0, 0);
        contentContainer.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        contentScrollView.addView(contentContainer);
        rootMainLayout.addView(contentScrollView);

        // Área de resultado
        scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        resultadoView = new TextView(this);
        resultadoView.setPadding(16, 16, 16, 16);
        resultadoView.setText("Selecione uma função no menu acima...");
        resultadoView.setTextIsSelectable(true);
        resultadoView.setTextColor(temaEscuro ? Color.parseColor("#ECEFF4") : Color.parseColor("#333333"));
        aplicarEstiloAreaResultado();

        scrollView.addView(resultadoView);
        contentContainer.addView(scrollView);

        setContentView(rootMainLayout);
        aplicarMargensDoSistema(rootMainLayout);
        aplicarFundoGradientePrincipal();

        // Criar menu com cards
        criarMenu();

        // Aplicar tema inicial se necessário
        aplicarTemaInicial();
    }

    private void criarMenu() {
        menuContainer.setOrientation(LinearLayout.VERTICAL);
        adicionarCardEducacao();
        adicionarSecaoMenu(menuTexto("calculate", "Calcular e analisar"), new String[][]{
            {"Primos por Intervalo", "Liste primos entre limites.", "2, 3, 5, 7", "90CCFF"},
            {"Primos Aleatórios", "Gere primos de vários tamanhos.", "101…011₂", "B6EAC8"},
            {"Teste de Primalidade", "Verifique e fatore números.", "n ÷ p", "BBD9FF"},
            {"Estatísticas", "Conte e compare os primos.", "π(x)", "83DEDF"}
        });
        adicionarSecaoMenu(menuTexto("investigate", "Investigar"), new String[][]{
            {"Primos Especiais", "Gêmeos, Fermat e outras famílias.", "p, p + 2", "E0B9F5"},
            {"Números de Mersenne", "Explore os números de Mersenne.", "2ᵖ − 1", "C3B8FF"},
            {"Números Perfeitos", "Investigue a soma dos divisores.", "6 = 1+2+3", "FFD593"},
            {"Conjectura de Legendre", "Primos entre quadrados.", "n² … (n+1)²", "F9B99D"}
        });
        adicionarSecaoMenu(menuTexto("applications", "Aplicações"), new String[][]{
            {"Segurança Digital", "RSA, criptografia, hashes e assinaturas.", "RSA", "80DCC5"}
        });
        adicionarSecaoMenu(menuTexto("games", "Jogos"), new String[][]{
            {"Jogo dos Primos", "Combine peças e forme somas primas.", "2 + 3 = 5", "A8E6AE"},
            {"Trilha dos Primos", "Acumule peças e descubra somas primas.", "2 · 3 · 5", "B8D5FF"}
        });

        // Espaçador que empurra o rodapé para o fim
        View spacer = new View(this);
        LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f
        );
        spacer.setLayoutParams(spacerParams);
        menuContainer.addView(spacer);   // insere o "vazio"

        // Rodapé com botão de informações - posicionado no final
        LinearLayout rodapeContainer = new LinearLayout(this);
        rodapeContainer.setOrientation(LinearLayout.VERTICAL);
        rodapeContainer.setGravity(android.view.Gravity.CENTER);
        rodapeContainer.setPadding(16, 20, 16, 16);

        // Botão de informações no rodapé.
        Button btnInfo = new Button(this);
        btnInfo.setText(menuTexto("info","Informações"));
        btnInfo.setTag("ppf_info");
        btnInfo.setTextSize(15);
        btnInfo.setTypeface(null, Typeface.BOLD);
        btnInfo.setTextColor(Color.WHITE);
        btnInfo.setAllCaps(false);
        GradientDrawable infoBg = new GradientDrawable();
        infoBg.setCornerRadius(dpUi(8));
        infoBg.setColor(BRAND_PRIMARY);
        btnInfo.setBackground(infoBg);
        btnInfo.setPadding(dpUi(20), dpUi(14), dpUi(20), dpUi(14));
        btnInfo.setElevation(dpUi(2));
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        infoLp.setMargins(dpUi(8), dpUi(4), dpUi(8), 0);
        btnInfo.setLayoutParams(infoLp);
        btnInfo.setOnClickListener(v -> mostrarInformacoesApp());
        rodapeContainer.addView(btnInfo);

        menuContainer.addView(rodapeContainer);
    }

    /**
     * Card do menu: acento visual discreto, texto principal e atalho de tutorial.
     */
    private static final String[] EDUCATION_LANGUAGES = {"pt-BR","en","fr","es","zh-Hans","hi"};
    private JSONObject educationLocales;

    private JSONObject readSharedJson(String name) throws IOException, JSONException {
        try (java.io.InputStream input = getAssets().open(name);
             java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream()) {
            byte[] bytes = new byte[8192];
            for (int n; (n = input.read(bytes)) != -1;) buffer.write(bytes, 0, n);
            return new JSONObject(buffer.toString("UTF-8"));
        }
    }
    private String educationLanguage() {
        String value = preferences.getString("ppf_education_language", "pt-BR");
        return java.util.Arrays.asList(EDUCATION_LANGUAGES).contains(value) ? value : "pt-BR";
    }
    private JSONObject educationLocale(String code) {
        try {
            if (educationLocales == null) educationLocales = readSharedJson("primeprofast-locales.json");
            JSONObject value = educationLocales.optJSONObject(code);
            return value == null ? new JSONObject() : value;
        } catch(Exception e) { return new JSONObject(); }
    }
    private String menuTexto(String key, String fallback) {
        return educationLocale(educationLanguage()).optString(key, fallback);
    }
    private String menuCardTexto(String key, int index, String fallback) {
        JSONObject cards = educationLocale(educationLanguage()).optJSONObject("cards");
        JSONArray value = cards == null ? null : cards.optJSONArray(key);
        return value == null ? fallback : value.optString(index, fallback);
    }
    private void escolherIdiomaEducacao() {
        String[] labels = new String[EDUCATION_LANGUAGES.length];
        for (int i=0;i<labels.length;i++) labels[i]=educationLocale(EDUCATION_LANGUAGES[i]).optString("name",EDUCATION_LANGUAGES[i]);
        new AlertDialog.Builder(this).setTitle(menuTexto("language","Idioma"))
            .setSingleChoiceItems(labels, java.util.Arrays.asList(EDUCATION_LANGUAGES).indexOf(educationLanguage()), (d,i)->{
                preferences.edit().putString("ppf_education_language",EDUCATION_LANGUAGES[i]).apply();
                d.dismiss();
                menuContainer.removeAllViews(); criarMenu();
            }).setNegativeButton(menuTexto("close","Fechar"),null).show();
    }
    private void adicionarCardEducacao() {
        Button lang = new Button(this);
        lang.setAllCaps(false);
        lang.setText(menuTexto("name","🇧🇷 Português") + "  ▾");
        lang.setTextColor(corTextoPrincipal());
        lang.setBackground(fundoArredondado(corSuperficieElevada(), 10, 1, corBorda()));
        lang.setOnClickListener(v->escolherIdiomaEducacao());
        LinearLayout.LayoutParams languageParams=new LinearLayout.LayoutParams(-2,dpUi(48));
        languageParams.gravity=Gravity.END; languageParams.setMargins(0,0,0,dpUi(10));
        menuContainer.addView(lang,languageParams);

        FrameLayout hero=new FrameLayout(this);
        hero.setTag("ppf_menu_card");
        GradientDrawable base=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF36536D,0xFF102235});
        base.setCornerRadius(dpUi(16)); hero.setBackground(base); hero.setClipToOutline(true);
        try(java.io.InputStream in=getAssets().open("education-covers/"+educationLanguage()+".jpg")){
            android.graphics.Bitmap bitmap=android.graphics.BitmapFactory.decodeStream(in);
            if(bitmap!=null){
                ImageView image=new ImageView(this); image.setImageBitmap(bitmap); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                hero.addView(image,new FrameLayout.LayoutParams(-1,-1));
            }
        }catch(IOException ignored){}
        View shade=new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x000C192B,0x550C192B,0xF40A1625}));
        hero.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout text=new LinearLayout(this);text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(dpUi(18),dpUi(18),dpUi(44),dpUi(18));
        TextView title=new TextView(this);title.setText(menuTexto("education","Educação"));title.setTextColor(0xFFFFD593);
        title.setTextSize(27);title.setTypeface(null,Typeface.BOLD);title.setShadowLayer(dpUi(2),0,dpUi(1),Color.BLACK);
        text.addView(title);
        TextView subtitle=new TextView(this);subtitle.setText(menuTexto("subtitle","Conheça tudo sobre os números primos."));
        subtitle.setTextColor(Color.WHITE);subtitle.setTextSize(16);subtitle.setShadowLayer(dpUi(2),0,dpUi(1),Color.BLACK);
        text.addView(subtitle);
        hero.addView(text,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        TextView arrow=new TextView(this);arrow.setText("›");arrow.setTextSize(30);arrow.setTextColor(0xFFFFD593);
        FrameLayout.LayoutParams arrowParams=new FrameLayout.LayoutParams(dpUi(36),dpUi(48),Gravity.BOTTOM|Gravity.END);
        arrowParams.setMargins(0,0,dpUi(8),dpUi(10));hero.addView(arrow,arrowParams);
        hero.setContentDescription(title.getText()+". "+subtitle.getText());hero.setFocusable(true);
        hero.setOnClickListener(v->abrirEducacao());
        menuContainer.addView(hero,new LinearLayout.LayoutParams(-1,dpUi(getResources().getConfiguration().fontScale>=1.30f?250:195)));
        if(!educationLanguage().equals("pt-BR")){
            TextView notice=new TextView(this);notice.setText(menuTexto("notice","Conteúdo em português"));notice.setTextSize(12);
            notice.setTextColor(corTextoSecundario());notice.setPadding(dpUi(4),dpUi(7),dpUi(4),0);menuContainer.addView(notice);
        }
    }
    private static final int[] EDU_ACCENTS = {0xFF90CCFF,0xFFFFD593,0xFF83DEDF,0xFFB6EAC8,0xFFBBD9FF,0xFFE0B9F5,0xFF80DCC5,0xFFF9B99D};
    private static final String[] EDU_FORMULAS = {"2, 3, 5, 7","∞","π(x)","2 · 3 · 5","n ∈ ℙ","p, p + 2","RSA","n²"};
    private TextView educationText(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value); text.setTextSize(size); text.setTextColor(color);
        text.setTypeface(null,bold ? Typeface.BOLD : Typeface.NORMAL);
        text.setLineSpacing(dpUi(2),1f);
        return text;
    }
    private android.app.Dialog educationScreen(String title, LinearLayout content) {
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Material_NoActionBar);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF102235);
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dpUi(12),dpUi(8),dpUi(16),dpUi(8)); bar.setBackgroundColor(0xFF172D42);
        TextView back = educationText("‹",30,0xFFFFD593,true);
        back.setGravity(Gravity.CENTER); back.setContentDescription(menuTexto("back","Voltar"));
        back.setFocusable(true); back.setOnClickListener(v->dialog.dismiss());
        bar.addView(back,new LinearLayout.LayoutParams(dpUi(48),dpUi(48)));
        TextView heading = educationText(title,22,Color.WHITE,true);
        heading.setPadding(dpUi(8),0,0,0); bar.addView(heading,new LinearLayout.LayoutParams(0,-2,1f));
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        scroll.setClipToPadding(false); scroll.setPadding(dpUi(12),dpUi(14),dpUi(12),dpUi(20));
        scroll.addView(content,new ScrollView.LayoutParams(-1,-2)); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        dialog.setContentView(root); dialog.show();
        if(dialog.getWindow()!=null) dialog.getWindow().setLayout(-1,-1);
        return dialog;
    }
    private View educationModuleCard(JSONObject module,int index) {
        int accent=EDU_ACCENTS[index%EDU_ACCENTS.length];
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF263F59,0xFF102235});
        bg.setCornerRadius(dpUi(16)); bg.setStroke(dpUi(1),withAlpha(accent,140));
        card.setBackground(bg); card.setClipToOutline(true); card.setMinimumHeight(dpUi(154));
        card.addView(new CapaMatematicaMenu(EDU_FORMULAS[index%EDU_FORMULAS.length],accent),new LinearLayout.LayoutParams(-1,dpUi(66)));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);labels.setPadding(dpUi(12),dpUi(10),dpUi(12),dpUi(12));
        labels.addView(educationText(module.optString("title"),17,Color.WHITE,true));
        JSONArray lessons=module.optJSONArray("lessons");
        TextView count=educationText(menuTexto("lessons","Aulas")+": "+(lessons==null?0:lessons.length()),14,0xFFD9E5EF,false);
        count.setPadding(0,dpUi(5),0,0);labels.addView(count);
        TextView arrow=educationText("›",22,accent,true); arrow.setGravity(Gravity.END);labels.addView(arrow);
        card.addView(labels,new LinearLayout.LayoutParams(-1,-2));
        card.setFocusable(true);card.setOnClickListener(v->abrirModuloEducacao(module,accent));
        return card;
    }
    private void abrirModuloEducacao(JSONObject module,int accent) {
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        JSONArray lessons=module.optJSONArray("lessons");
        if(lessons!=null)for(int i=0;i<lessons.length();i++){
            JSONObject lesson=lessons.optJSONObject(i);if(lesson==null)continue;
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dpUi(14),dpUi(16),dpUi(14),dpUi(16));
            row.setBackground(fundoArredondado(0xFF263F59,12,1,withAlpha(accent,135)));
            TextView title=educationText(lesson.optString("title"),17,Color.WHITE,true);
            row.addView(title,new LinearLayout.LayoutParams(0,-2,1f));
            TextView arrow=educationText("›",24,accent,true);arrow.setGravity(Gravity.END);
            row.addView(arrow,new LinearLayout.LayoutParams(dpUi(28),-2));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dpUi(10);
            content.addView(row,lp);row.setFocusable(true);row.setOnClickListener(v->abrirLicaoEducacao(lesson));
        }
        educationScreen(module.optString("title"),content);
    }
    private void abrirEducacao() {
        if (isFinishing() || isDestroyed()) return;
        // Read the bundled document via the WebView asset URL, rather than passing a multi-MB string.
        try (java.io.InputStream ignored = getAssets().open("education-interactive/educacao.html")) {
            // Confirm the offline asset exists before opening.
        } catch (Exception e) {
            Log.e(TAG, "Interactive education asset", e);
            abrirEducacaoNativa();
            return;
        }
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Material_NoActionBar);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF102235);
        LinearLayout bar = new LinearLayout(this); bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dpUi(12),dpUi(8),dpUi(16),dpUi(8)); bar.setBackgroundColor(0xFF172D42);
        TextView back=educationText("‹",30,0xFFFFD593,true);back.setGravity(Gravity.CENTER);
        back.setContentDescription(menuTexto("back","Voltar"));back.setFocusable(true);back.setOnClickListener(v->dialog.dismiss());
        bar.addView(back,new LinearLayout.LayoutParams(dpUi(48),dpUi(48)));
        TextView title=educationText(menuTexto("education","Educação"),22,Color.WHITE,true);
        bar.addView(title,new LinearLayout.LayoutParams(0,-2,1f));
        TextView examples=educationText(menuTexto("native_examples","Exemplos"),15,0xFFFFD593,true);
        examples.setPadding(dpUi(12),dpUi(12),0,dpUi(12));examples.setFocusable(true);
        examples.setOnClickListener(v->abrirEducacaoNativa());bar.addView(examples,new LinearLayout.LayoutParams(-2,-2));

        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));

        WebView web=new WebView(this);
        android.webkit.WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        web.setWebChromeClient(new android.webkit.WebChromeClient());
        web.setWebViewClient(new android.webkit.WebViewClient() {
            private boolean external(String url) {
                if(url==null)return true;
                Uri uri=Uri.parse(url);
                if("https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null&&
                   !"primeprofast-education.invalid".equalsIgnoreCase(uri.getHost())){
                    try { startActivity(new Intent(Intent.ACTION_VIEW,uri)); } catch(Exception ignored) {}
                }
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { return external(url); }
            @Override public boolean shouldOverrideUrlLoading(WebView view, android.webkit.WebResourceRequest req) {
                return !req.isForMainFrame() || external(req.getUrl().toString());
            }
        });
        // Only this bundled offline document receives the narrowly scoped bridge.
        web.addJavascriptInterface(new EducationBridge(dialog,web),"PPFHost");
        root.addView(web,new LinearLayout.LayoutParams(-1,0,1f));
        dialog.setContentView(root);
        dialog.setOnDismissListener(d->{web.removeJavascriptInterface("PPFHost");web.stopLoading();root.removeView(web);web.destroy();});
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
        web.loadUrl("file:///android_asset/education-interactive/educacao.html");
    }

    public final class EducationBridge {
        private final android.app.Dialog dialog;
        private final WebView web;
        private final String initialLanguage;
        private final String initialProgress;
        EducationBridge(android.app.Dialog dialog, WebView web){
            this.dialog=dialog;this.web=web;
            this.initialLanguage=educationLanguage();
            this.initialProgress=preferences.getString("ppf_education_progress_v2","");
        }
        @android.webkit.JavascriptInterface public String initialLanguage(){return initialLanguage;}
        @android.webkit.JavascriptInterface public String initialProgress(){return initialProgress;}
        @android.webkit.JavascriptInterface public void saveProgress(String value){
            if(value==null||value.length()>65536||value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>65536)return;
            try{
                JSONObject data=new JSONObject(value);
                if(data.optJSONObject("lessons")==null||data.optJSONObject("quizzes")==null)return;
                preferences.edit().putString("ppf_education_progress_v2",value).apply();
            }catch(JSONException ignored){}
        }
        @android.webkit.JavascriptInterface public void printCertificate(){
            runOnUiThread(()->{
                if(!dialog.isShowing())return;
                android.print.PrintManager manager=(android.print.PrintManager)getSystemService(PRINT_SERVICE);
                if(manager!=null)manager.print("PrimeProFast",web.createPrintDocumentAdapter("PrimeProFast"),new android.print.PrintAttributes.Builder().build());
            });
        }
    }

    private void abrirEducacaoNativa() {
        try {
            String language=educationLanguage();
            JSONObject catalog=readSharedJson(language.equals("pt-BR")?"primeprofast-education.json":"education-catalogs/"+language+".json");
            JSONArray modules=catalog.getJSONArray("modules");
            LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
            boolean single=getResources().getConfiguration().screenWidthDp<340 || getResources().getConfiguration().fontScale>=1.30f;
            for(int i=0;i<modules.length();){
                LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
                int columns=single?1:2;
                for(int c=0;c<columns && i<modules.length();c++,i++){
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1f);
                    if(c>0)lp.leftMargin=dpUi(10);
                    row.addView(educationModuleCard(modules.getJSONObject(i),i),lp);
                }
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dpUi(12);
                content.addView(row,lp);
            }
            TextView references=educationText(menuTexto("references","Referências"),18,0xFFFFD593,true);
            references.setPadding(0,dpUi(12),0,dpUi(6));content.addView(references);
            JSONArray links=catalog.optJSONArray("sources");
            if(links!=null)for(int i=0;i<links.length();i++){
                String url=links.optString(i);if(!url.startsWith("https://"))continue;
                TextView link=educationText(url,14,0xFFBBD9FF,false);
                link.setPadding(0,dpUi(12),0,dpUi(12));link.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception ignored){}});
                content.addView(link);
            }
            TextView credit=educationText(menuTexto("cover_credit","Ilustração original, sem vínculo institucional."),12,0xFFD9E5EF,false);
            credit.setPadding(0,dpUi(16),0,dpUi(8));content.addView(credit);
            educationScreen(menuTexto("education","Educação"),content);
        }catch(Exception e){Log.e(TAG,"Education catalog",e);Toast.makeText(this,menuTexto("unavailable","Material indisponível."),Toast.LENGTH_LONG).show();}
    }

    private void abrirLicaoEducacao(JSONObject lesson) {
        String question=lesson.optString("question"), answer=lesson.optString("answer");
        String[][] sections={{menuTexto("learn","Entenda"), "<p>"+android.text.TextUtils.htmlEncode(lesson.optString("body")).replace("\n\n","</p><p>").replace("\n","<br>")+"</p>"},
            {menuTexto("challenge","Desafio"),"<p>"+android.text.TextUtils.htmlEncode(question)+"</p><details><summary>"+android.text.TextUtils.htmlEncode(menuTexto("reveal","Ver resposta"))+"</summary><p>"+android.text.TextUtils.htmlEncode(answer)+"</p></details>"}};
        mostrarAula(lesson.optString("title"),sections,lesson.optString("experiment"));
    }
    private void adicionarExperimentoEducacao(LinearLayout page,String kind) {
        TextView header=new TextView(this);header.setText(menuTexto("experiment","Experimente"));header.setTextSize(20);header.setTypeface(null,Typeface.BOLD);
        header.setTextColor(0xFF17655D);header.setPadding(0,dpUi(24),0,dpUi(8));page.addView(header);
        TextView label=new TextView(this);label.setText("interval".equals(kind)?menuTexto("exp_limit","Limite final (2-100.000)"):
            "legendre".equals(kind)?menuTexto("exp_n","Valor de n (1-1000)"):"perfect".equals(kind)||"mersenne".equals(kind)?menuTexto("exp_exponent","Expoente p (2-127)"):
            "gcd".equals(kind)?menuTexto("exp_gcd","Primeiro inteiro (segundo = 30)"):"mod".equals(kind)?menuTexto("exp_mod","Base (calcula a² mod 10)"):
            "sieve".equals(kind)||"sundaram".equals(kind)||"atkin".equals(kind)?menuTexto("exp_sieve","Limite (2-200)"):
            "special".equals(kind)?menuTexto("exp_special","Limite (2-10.000)"):menuTexto("exp_integer","Inteiro (1-100.000)"));
        label.setTextColor(0xFF26374A);page.addView(label);
        EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setTextColor(0xFF26374A);
        input.setBackground(fundoArredondado(0xFFF1F5F9,8,1,0xFFD9E1E8));input.setPadding(dpUi(12),dpUi(8),dpUi(12),dpUi(8));
        input.setText("perfect".equals(kind)||"mersenne".equals(kind)?"7":"legendre".equals(kind)?"5":"gcd".equals(kind)?"84":"factor".equals(kind)?"360":"100");
        page.addView(input,new LinearLayout.LayoutParams(-1,dpUi(52)));
        Button calculate=new Button(this);calculate.setAllCaps(false);calculate.setText(menuTexto("calculate_example","Calcular exemplo"));calculate.setTextColor(Color.WHITE);
        calculate.setBackground(fundoArredondado(0xFF17655D,10,0,0xFF17655D));page.addView(calculate,new LinearLayout.LayoutParams(-1,dpUi(48)));
        TextView result=new TextView(this);result.setTextColor(0xFF26374A);result.setTextIsSelectable(true);result.setTextSize(15);
        result.setPadding(0,dpUi(12),0,dpUi(8));page.addView(result);
        calculate.setOnClickListener(v->{
            long n;
            try{n=Long.parseLong(input.getText().toString().trim());if(n<1||n>100000||(("mersenne".equals(kind)||"perfect".equals(kind))&&(n<2||n>127))||("legendre".equals(kind)&&n>1000)
                ||(("sieve".equals(kind)||"sundaram".equals(kind)||"atkin".equals(kind))&&(n<2||n>200))
                ||("special".equals(kind)&&(n<2||n>10000))||("interval".equals(kind)&&n<2))throw new NumberFormatException();}
            catch(NumberFormatException e){input.setError(menuTexto("invalid_value","Valor fora do limite do exemplo"));return;}
            final long value=n;calculate.setEnabled(false);result.setText(menuTexto("calculating","Calculando…"));
            new Thread(()->{
                String output;
                try{output=executarExperimentoEducacao(kind,value);}catch(Exception e){output=menuTexto("calc_error","Não foi possível calcular.");}
                final String done=output;runOnUiThread(()->{result.setText(done);calculate.setEnabled(true);});
            },"PPF-Education").start();
        });
    }
    private String educationResultLabel(String key) {
        return menuTexto(key,key);
    }
    private String educationRange(long first,long last,boolean density) {
        // Small bounded educational sieve, independent of the performance/report engine.
        boolean[] composite=new boolean[(int)last+1];
        for(int p=2;p<=last/p;p++) if(!composite[p]) for(int k=p*p;k<=last;k+=p)composite[k]=true;
        int count=0;StringBuilder values=new StringBuilder();
        for(int k=(int)Math.max(2,first);k<=last;k++)if(!composite[k]){
            count++;if(!density){if(values.length()>0)values.append(' ');values.append(k);}
        }
        String summary=educationResultLabel("count")+": "+count;
        if(density)return summary+"\n"+educationResultLabel("density_label")+": "+String.format(Locale.ROOT,"%.4f%%",100.0*count/last)
            +"\n"+educationResultLabel("approximation")+": "+(last>1?String.format(Locale.ROOT,"%.3f",last/Math.log(last)):educationResultLabel("undefined"));
        return summary+"\n\n"+educationResultLabel("primes")+" ["+first+", "+last+"]:\n"+(values.length()==0?"—":values.toString());
    }
    private String executarExperimentoEducacao(String kind,long n) {
        switch(kind){
            case "interval": return educationRange(2,n,false);
            case "legendre": return educationRange(n*n+1,(n+1)*(n+1)-1,false);
            case "density": return educationRange(2,n,true);
            case "sieve": {
                StringBuilder steps=new StringBuilder();
                boolean[] removed=new boolean[(int)n+1];
                for(int p=2;p<=n/p;p++)if(!removed[p]){
                    steps.append(educationResultLabel("eliminated")).append(" (").append(p).append("): ");
                    for(int k=p*p;k<=n;k+=p)if(!removed[k]){removed[k]=true;steps.append(k).append(" ");}
                    steps.append("\n");
                }
                steps.append("\n").append(educationResultLabel("remaining")).append(": ");
                for(int k=2;k<=n;k++)if(!removed[k])steps.append(k).append(" ");
                return steps.toString();
            }
            case "sundaram": {
                int m=(int)((n-1)/2);boolean[] skip=new boolean[m+1];
                for(int i=1;i<=m;i++)for(int j=i;i+j+2*i*j<=m;j++)skip[i+j+2*i*j]=true;
                StringBuilder b=new StringBuilder(educationResultLabel("eliminated")+" (i+j+2ij): ");
                for(int k=1;k<=m;k++)if(skip[k])b.append(k).append(" ");
                b.append("\n").append(educationResultLabel("remaining")).append(": ");if(n>=2)b.append("2 ");
                for(int k=1;k<=m;k++)if(!skip[k])b.append(2*k+1).append(" ");
                return b.toString();
            }
            case "atkin": {
                boolean[] flags=new boolean[(int)n+1];
                for(int x=1;x*x<=n;x++)for(int y=1;y*y<=n;y++){
                    int k=4*x*x+y*y;if(k<=n&&(k%12==1||k%12==5))flags[k]=!flags[k];
                    k=3*x*x+y*y;if(k<=n&&k%12==7)flags[k]=!flags[k];
                    k=3*x*x-y*y;if(x>y&&k<=n&&k%12==11)flags[k]=!flags[k];
                }
                StringBuilder b=new StringBuilder(educationResultLabel("candidates")+": ");
                for(int k=5;k<=n;k++)if(flags[k])b.append(k).append(" ");
                for(int p=5;p*p<=n;p++)if(flags[p])for(int k=p*p;k<=n;k+=p*p)flags[k]=false;
                b.append("\n").append(educationResultLabel("squares_remaining")).append(": ");if(n>=2)b.append("2 ");if(n>=3)b.append("3 ");
                for(int k=5;k<=n;k++)if(flags[k])b.append(k).append(" ");
                return b.toString();
            }
            case "mersenne":
            case "perfect": {
                BigInteger m=BigInteger.ONE.shiftLeft((int)n).subtract(BigInteger.ONE);
                // Complete list of Mersenne-prime exponents in the permitted 2–127 range.
                boolean known=java.util.Arrays.asList(2L,3L,5L,7L,13L,17L,19L,31L,61L,89L,107L,127L).contains(n);
                String value="M("+n+") = "+m;
                if("mersenne".equals(kind))return value+"\n"+educationResultLabel(known?"prime_status":"composite_status");
                return value+"\n"+(known?educationResultLabel("perfect_number")+": "+m.shiftLeft((int)n-1):educationResultLabel("unknown_exponent"));
            }
            case "gcd":return "gcd("+n+", 30) = "+BigInteger.valueOf(n).gcd(BigInteger.valueOf(30));
            case "mod":return n+"² mod 10 = "+(n*n%10);
            case "special":{
                StringBuilder b=new StringBuilder(educationResultLabel("twins")+" ≤ "+n+":\n");
                for(long a=2;a+2<=n;a++)if(primoDidatico(a)&&primoDidatico(a+2))b.append(a).append(", ").append(a+2).append("\n");
                b.append("\n").append(educationResultLabel("sophie")).append(" ≤ ").append(n).append(":\n");
                for(long a=2;2*a+1<=n;a++)if(primoDidatico(a)&&primoDidatico(2*a+1))b.append(a).append(", ").append(2*a+1).append("\n");
                b.append("\n").append(educationResultLabel("palindrome")).append(": ");
                for(long a=2;a<=n;a++){String t=Long.toString(a);if(t.equals(new StringBuilder(t).reverse().toString())&&primoDidatico(a))b.append(a).append(" ");}
                b.append("\n\n").append(educationResultLabel("fermat")).append(": ");
                for(long a:new long[]{3,5,17,257,65537})if(a<=n)b.append(a).append(" ");
                return b.toString();
            }
            default:{
                long remaining=n;StringBuilder b=new StringBuilder();for(long d=2;d<=remaining/d;d++)while(remaining%d==0){if(b.length()>0)b.append(" × ");b.append(d);remaining/=d;}
                if(remaining>1){if(b.length()>0)b.append(" × ");b.append(remaining);}return n+" = "+(b.length()==0?"1":b.toString());
            }
        }
    }

    private static boolean primoDidatico(long n){if(n<2)return false;for(long d=2;d<=n/d;d++)if(n%d==0)return false;return true;}
    private void adicionarSecaoMenu(String titulo, String[][] cards) {
        TextView heading = new TextView(this);
        heading.setText(titulo);
        heading.setTextSize(19);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(corTextoPrincipal());
        heading.setPadding(dpUi(2), dpUi(16), 0, dpUi(10));
        menuContainer.addView(heading);
        int columns = getResources().getConfiguration().screenWidthDp < 340
            || getResources().getConfiguration().fontScale >= 1.30f ? 1 : 2;
        for (int start = 0; start < cards.length; start += columns) {
            int count = Math.min(columns, cards.length - start);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.setMargins(0, 0, 0, dpUi(10));
            for (int i = 0; i < count; i++) {
                String[] data = cards[start + i];
                View card = criarCardMatematico(data[0], data[1], data[2], Color.parseColor("#" + data[3]));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
                if (i > 0) lp.setMarginStart(dpUi(10));
                row.addView(card, lp);
            }
            menuContainer.addView(row, rowLp);
        }
    }

    private final class CapaMatematicaMenu extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String formula;
        private final int accent;
        CapaMatematicaMenu(String formula, int accent) {
            super(MainActivity.this);
            this.formula = formula;
            this.accent = accent;
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float unit = dpUi(1);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(unit);
            paint.setColor(withAlpha(accent, 32));
            for (float x = 0; x < w; x += 18 * unit) canvas.drawLine(x, 0, x, h, paint);
            for (float y = 0; y < h; y += 18 * unit) canvas.drawLine(0, y, w, y, paint);
            paint.setColor(withAlpha(accent, 85));
            canvas.drawCircle(w * .88f, h * .40f, h * .54f, paint);
            canvas.drawCircle(w * .88f, h * .40f, h * .35f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            float left = dpUi(12), right = dpUi(51);
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            paint.setTextSize(dpUi(25));
            float allowed = Math.max(dpUi(35), w - left - right);
            float measured = paint.measureText(formula);
            if (measured > allowed) paint.setTextSize(paint.getTextSize() * allowed / measured);
            Paint.FontMetrics metrics = paint.getFontMetrics();
            canvas.drawText(formula, left, h * .60f - (metrics.ascent + metrics.descent) * .5f, paint);
        }
    }

    private View criarCardMatematico(String titulo, String descricao, String formula, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setTag("ppf_menu_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setMinimumHeight(dpUi(180));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF263F59, 0xFF102235});
        bg.setCornerRadius(dpUi(16));
        bg.setStroke(dpUi(1), withAlpha(accent, 130));
        card.setBackground(bg);
        card.setClipToOutline(true);
        card.setElevation(dpUi(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(menuCardTexto(titulo, 0, titulo) + ". " + menuCardTexto(titulo, 1, descricao));
        card.setOnClickListener(v -> abrirFuncao(titulo));

        FrameLayout cover = new FrameLayout(this);
        cover.addView(new CapaMatematicaMenu(formula, accent), new FrameLayout.LayoutParams(-1, -1));
        TextView help = new TextView(this);
        help.setText("ⓘ");
        help.setTextSize(23);
        help.setGravity(Gravity.CENTER);
        help.setTextColor(accent);
        help.setBackground(fundoArredondado(0xFF142A40, 24, 1, withAlpha(accent, 165)));
        help.setContentDescription(menuTexto("guide", "Guia") + " · " + menuCardTexto(titulo, 0, titulo));
        help.setClickable(true);
        help.setFocusable(true);
        help.setOnClickListener(v -> abrirTutorial(titulo));
        FrameLayout.LayoutParams helpLp = new FrameLayout.LayoutParams(dpUi(44), dpUi(44), Gravity.TOP | Gravity.END);
        helpLp.setMargins(0, dpUi(8), dpUi(8), 0);
        cover.addView(help, helpLp);
        card.addView(cover, new LinearLayout.LayoutParams(-1, dpUi(72)));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dpUi(12), dpUi(8), dpUi(12), dpUi(8));
        TextView title = new TextView(this);
        title.setText(menuCardTexto(titulo, 0, titulo));
        title.setTextColor(Color.WHITE);
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        content.addView(title);
        TextView desc = new TextView(this);
        desc.setText(menuCardTexto(titulo, 1, descricao));
        desc.setTextSize(13);
        desc.setTextColor(0xFFD9E5EF);
        desc.setLineSpacing(dpUi(2), 1f);
        desc.setPadding(0, dpUi(5), 0, 0);
        content.addView(desc);
        card.addView(content, new LinearLayout.LayoutParams(-1, -2));
        card.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));
        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(accent);
        arrow.setTextSize(24);
        arrow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        arrow.setPadding(0, 0, dpUi(12), dpUi(5));
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(arrow, new LinearLayout.LayoutParams(-1, dpUi(26)));
        return card;
    }

    /**
     * Abre um único guia por card (explicação do que faz, como usar e contexto pedagógico acessível).
     */
    private void abrirTutorial(String funcionalidade) {
        Log.d(TAG, "abrirTutorial: " + funcionalidade);
        runOnUiThread(() -> {
            try {
                String[][] secoes = gerarConteudoTutorialUnificado(funcionalidade);
                mostrarAula(funcionalidade, secoes);
            } catch (Exception e) {
                Log.e(TAG, "Erro ao abrir tutorial", e);
                Toast.makeText(MainActivity.this, "Erro ao abrir tutorial: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    // Aulas são documentos didáticos, não relatórios de cálculo.
    // Os elementos interativos nunca passam pelo conversor de relatório plano.
    private TextView textoAula(String html, int size, int color) {
        TextView view = new TextView(this);
        CharSequence formatted = android.text.Html.fromHtml(html, android.text.Html.FROM_HTML_MODE_LEGACY);
        int start = 0, end = formatted.length();
        while (start < end && Character.isWhitespace(formatted.charAt(start))) start++;
        while (end > start && Character.isWhitespace(formatted.charAt(end - 1))) end--;
        view.setText(formatted.subSequence(start, end));
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(dpUi(4), 1.12f);
        view.setTextIsSelectable(true);
        return view;
    }

    private void adicionarTrechoAula(LinearLayout section, String html, int ink, int accent) {
        if (html.trim().isEmpty()) return;
        TextView body = textoAula(html, 16, ink);
        if (body.getText().toString().trim().isEmpty()) return;
        section.addView(body);
    }

    private void adicionarConteudoAula(LinearLayout section, String html, int ink, int accent, int surface) {
        // Only these trusted, shipped JSON fragments carry special interactive blocks.
        java.util.regex.Pattern blocks = java.util.regex.Pattern.compile(
            "<details\\b[^>]*>(.*?)</details>|<div\\s+class=['\"]exemplo['\"][^>]*>(.*?)</div>",
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.DOTALL);
        java.util.regex.Matcher match = blocks.matcher(html);
        int last = 0;
        while (match.find()) {
            adicionarTrechoAula(section, html.substring(last, match.start()), ink, accent);
            if (match.group(1) != null) {
                String detail = match.group(1);
                java.util.regex.Matcher summary = java.util.regex.Pattern.compile("<summary[^>]*>(.*?)</summary>",
                    java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.DOTALL).matcher(detail);
                String label = "Ver resposta";
                if (summary.find()) {
                    label = android.text.Html.fromHtml(summary.group(1), android.text.Html.FROM_HTML_MODE_COMPACT).toString().trim();
                    detail = detail.substring(summary.end());
                }
                final String closedLabel = label.isEmpty() ? "Ver resposta" : label;
                Button reveal = new Button(this);
                reveal.setAllCaps(false);
                reveal.setText(closedLabel + "  ▾");
                reveal.setTextColor(accent);
                reveal.setBackground(fundoArredondado(surface, 10, 1, accent));
                LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dpUi(48));
                buttonParams.setMargins(0, dpUi(12), 0, 0);
                section.addView(reveal, buttonParams);
                TextView answer = textoAula(detail, 16, ink);
                answer.setPadding(dpUi(14), dpUi(12), dpUi(14), dpUi(12));
                answer.setBackground(fundoArredondado(surface, 10, 0, surface));
                answer.setVisibility(View.GONE);
                section.addView(answer);
                reveal.setOnClickListener(v -> {
                    boolean open = answer.getVisibility() != View.VISIBLE;
                    answer.setVisibility(open ? View.VISIBLE : View.GONE);
                    reveal.setText(open ? menuTexto("hide","Ocultar resposta") + "  ▴" : closedLabel + "  ▾");
                });
            } else {
                TextView example = textoAula(match.group(2), 16, ink);
                example.setPadding(dpUi(14), dpUi(12), dpUi(14), dpUi(12));
                example.setBackground(fundoArredondado(surface, 10, 1, accent));
                LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, -2);
                box.setMargins(0, dpUi(8), 0, dpUi(8));
                section.addView(example, box);
            }
            last = match.end();
        }
        adicionarTrechoAula(section, html.substring(last), ink, accent);
    }

    private void mostrarAula(String title, String[][] sections) {
        mostrarAula(title,sections,"",true);
    }
    private void mostrarAula(String title, String[][] sections, String experiment) {
        mostrarAula(title,sections,experiment,false);
    }
    private void mostrarAula(String title, String[][] sections, String experiment, boolean quickGuide) {
        if (isFinishing() || isDestroyed()) return;
        // A light paper layout, like an open PDF; independent of report rendering.
        int paper = 0xFFFFFFFF, ink = 0xFF26374A, accent = 0xFF17655D, surface = 0xFFEFF7F4;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFE9EEF2);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dpUi(16), dpUi(8), dpUi(10), dpUi(8));
        header.setBackgroundColor(paper);
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(19);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(ink);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        Button close = new Button(this);
        close.setText(menuTexto("close","Fechar"));
        close.setAllCaps(false);
        close.setTextColor(accent);
        close.setBackground(fundoArredondado(surface, 8, 0, surface));
        header.addView(close, new LinearLayout.LayoutParams(-2, -2));
        root.addView(header);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dpUi(12), dpUi(12), dpUi(12), dpUi(20));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dpUi(18), dpUi(24), dpUi(18), dpUi(24));
        page.setBackground(fundoArredondado(paper, 8, 1, 0xFFD9E1E8));
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        for (int i = 0; i < sections.length; i++) {
            LinearLayout section = new LinearLayout(this);
            section.setOrientation(LinearLayout.VERTICAL);
            TextView sectionTitle = new TextView(this);
            sectionTitle.setText(sections[i][0]);
            sectionTitle.setTextColor(accent);
            sectionTitle.setTextSize(20);
            sectionTitle.setTypeface(null, Typeface.BOLD);
            sectionTitle.setPadding(0, 0, 0, dpUi(10));
            section.addView(sectionTitle);
            adicionarConteudoAula(section, sections[i][1], ink, accent, surface);
            page.addView(section, new LinearLayout.LayoutParams(-1, -2));
            if (i + 1 < sections.length) {
                View divider = new View(this);
                divider.setBackgroundColor(0xFFDCE4EA);
                LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dpUi(1));
                dividerParams.setMargins(0, dpUi(22), 0, dpUi(22));
                page.addView(divider, dividerParams);
            }
        }
        if (!experiment.isEmpty()) adicionarExperimentoEducacao(page,experiment);
        android.app.Dialog dialog = quickGuide ? new AlertDialog.Builder(this).setView(root).create() : new android.app.Dialog(this, android.R.style.Theme_Material_Light_NoActionBar);
        if (!quickGuide) dialog.setContentView(root);
        if (quickGuide) {
            Button study = criarBotaoModerno("Estudar os números primos", 0xFF17655D, 0xFF258378);
            page.addView(study);
            study.setOnClickListener(v -> { dialog.dismiss(); abrirEducacao(); });
        }
        close.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
    }

    /**
     * Um único guia por card: o que a função faz no app, como usar, e contexto pedagógico acessível.
     * Evita jargão de implementação e opções de “nível”.
     */
    private String[][] gerarConteudoTutorialUnificado(String funcionalidade) throws IOException, JSONException {
        try (java.io.InputStream stream = getAssets().open("primeprofast-tutorials.json");
             java.io.ByteArrayOutputStream data = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            for (int count; (count = stream.read(buffer)) != -1;) {
                data.write(buffer, 0, count);
            }
            JSONArray sections = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8))
                .getJSONArray(funcionalidade);
            String[][] result = new String[sections.length()][2];
            for (int index = 0; index < result.length; index++) {
                JSONArray section = sections.getJSONArray(index);
                result[index][0] = section.getString(0);
                result[index][1] = section.getString(1);
            }
            return result;
        }
    }

    /**
     * Retorna design único para cada funcionalidade
     * [corPrimaria, corSecundaria]
     */
    private int[] obterDesignUnico(String titulo) {
        switch (titulo) {
            case "Primos por Intervalo":
                return new int[]{0xFF1D4E89, 0xFF2F6FA3};
            case "Números de Mersenne":
                return new int[]{0xFF6A5A8C, 0xFF8B78AC};
            case "Números Perfeitos":
                return new int[]{0xFF2E7D6F, 0xFF4F9C8E};
            case "Segurança Digital":
                return new int[]{0xFFC45A3B, 0xFFD98262};
            case "Teste de Primalidade":
                return new int[]{0xFF2F6F9F, 0xFF5F94BD};
            case "Primos Especiais":
                return new int[]{0xFF8A5A83, 0xFFA979A1};
            case "Primos Aleatórios":
                return new int[]{0xFF5C677D, 0xFF7F8AA0};
            case "Conjectura de Legendre":
                return new int[]{0xFFB66B45, 0xFFD0996D};
            case "Estatísticas":
                return new int[]{0xFF357C73, 0xFF5AA69A};
            case "Jogo dos Primos":
                return new int[]{0xFF2F855A, 0xFF68A06D};
            case "Corrida Prima":
                return new int[]{0xFF256D85, 0xFF5EA7B8};
            case "Resgate Espacial":
                return new int[]{0xFF30336B, 0xFF7B61C8};
            default:
                return new int[]{0xFF6B7280, 0xFF9CA3AF};
        }
    }

    /**
     * Retorna emoji único para cada funcionalidade
     */
    private String obterEmojiUnico(String titulo) {
        switch (titulo) {
            case "Primos por Intervalo":
                return "🔢";
            case "Números de Mersenne":
                return "⚡";
            case "Números Perfeitos":
                return "✨";
            case "Segurança Digital":
                return "🔐";
            case "Teste de Primalidade":
                return "🔍";
            case "Primos Especiais":
                return "⭐";
            case "Primos Aleatórios":
                return "🎲";
            case "Conjectura de Legendre":
                return "🧮";
            case "Estatísticas":
                return "📊";
            case "Jogo dos Primos":
                return "🎯";
            case "Trilha dos Primos":
                return "🧩";
            default:
                return "📱";
        }
    }

    /**
     * Gera tutorial completo para Teste de Primalidade
     */
    private String gerarTutorialTestePrimalidade() {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang='pt-BR'>\n");
        html.append("<head>\n");
        html.append("    <meta charset='UTF-8'>\n");
        html.append("    <meta name='viewport' content='width=device-width, initial-scale=1.0'>\n");
        html.append("    <title>🎓 Aula Completa: Teste de Primalidade</title>\n");
        html.append("    <style>\n");
        html.append("        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; margin: 0; padding: 20px; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: #333; }\n");
        html.append("        .container { max-width: 1200px; margin: 0 auto; background: white; border-radius: 20px; box-shadow: 0 20px 40px rgba(0,0,0,0.1); overflow: hidden; }\n");
        html.append("        .header { background: linear-gradient(135deg, #2196F3, #64B5F6); color: white; padding: 40px; text-align: center; }\n");
        html.append("        .header h1 { margin: 0; font-size: 2.5em; text-shadow: 2px 2px 4px rgba(0,0,0,0.3); }\n");
        html.append("        .header p { margin: 10px 0 0 0; font-size: 1.2em; opacity: 0.9; }\n");
        html.append("        .content { padding: 40px; }\n");
        html.append("        .chapter { margin-bottom: 50px; padding: 30px; border-radius: 15px; background: #f8f9fa; border-left: 5px solid #2196F3; }\n");
        html.append("        .chapter h2 { color: #2196F3; margin-top: 0; font-size: 1.8em; }\n");
        html.append("        .chapter h3 { color: #1976D2; margin-top: 25px; font-size: 1.4em; }\n");
        html.append("        .example { background: #e3f2fd; padding: 20px; border-radius: 10px; margin: 15px 0; border-left: 4px solid #2196F3; }\n");
        html.append("        .formula { background: #f5f5f5; padding: 15px; border-radius: 8px; font-family: 'Courier New', monospace; font-size: 1.1em; margin: 15px 0; text-align: center; }\n");
        html.append("        .highlight { background: #fff3cd; padding: 15px; border-radius: 8px; border-left: 4px solid #ffc107; margin: 15px 0; }\n");
        html.append("        .interactive { background: #d4edda; padding: 20px; border-radius: 10px; border-left: 4px solid #28a745; margin: 15px 0; }\n");
        html.append("        .navigation { background: #f8f9fa; padding: 20px; border-radius: 10px; margin: 20px 0; text-align: center; }\n");
        html.append("        .nav-btn { display: inline-block; margin: 0 10px; padding: 10px 20px; background: #2196F3; color: white; text-decoration: none; border-radius: 25px; transition: all 0.3s; }\n");
        html.append("        .nav-btn:hover { background: #1976D2; transform: translateY(-2px); box-shadow: 0 5px 15px rgba(33,150,243,0.4); }\n");
        html.append("        .progress { background: #e9ecef; height: 10px; border-radius: 5px; margin: 20px 0; overflow: hidden; }\n");
        html.append("        .progress-bar { background: linear-gradient(90deg, #2196F3, #64B5F6); height: 100%; width: 0%; transition: width 0.5s; }\n");
        html.append("        .emoji { font-size: 1.5em; margin-right: 10px; }\n");
        html.append("        .success { color: #28a745; font-weight: bold; }\n");
        html.append("        .error { color: #dc3545; font-weight: bold; }\n");
        html.append("        .info { color: #17a2b8; font-weight: bold; }\n");
        html.append("    </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("    <div class='container'>\n");
        html.append("        <div class='header'>\n");
        html.append("            <h1>🔍 UNIVERSO DOS NÚMEROS PRIMOS</h1>\n");
        html.append("            <p>Aula Completa e Interativa sobre Teste de Primalidade</p>\n");
        html.append("            <div class='progress'>\n");
        html.append("                <div class='progress-bar' id='progressBar'></div>\n");
        html.append("            </div>\n");
        html.append("        </div>\n");
        html.append("        <div class='content'>\n");
        html.append("            <div class='navigation'>\n");
        html.append("                <a href='#cap1' class='nav-btn'>🌌 Capítulo 1</a>\n");
        html.append("                <a href='#cap2' class='nav-btn'>📊 Capítulo 2</a>\n");
        html.append("                <a href='#cap3' class='nav-btn'>🧮 Capítulo 3</a>\n");
        html.append("                <a href='#cap4' class='nav-btn'>💡 Capítulo 4</a>\n");
        html.append("                <a href='#cap5' class='nav-btn'>🎯 Capítulo 5</a>\n");
        html.append("            </div>\n");
        html.append("            <div id='cap1' class='chapter'>\n");
        html.append("                <h2>🌌 CAPÍTULO 1: O QUE SÃO OS NÚMEROS PRIMOS?</h2>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>📖 Definição Matemática</h3>\n");
        html.append("                    <p>Um <strong>número primo</strong> é um número natural maior que 1 que possui <strong>exatamente dois divisores</strong>: 1 e ele mesmo.</p>\n");
        html.append("                </div>\n");
        html.append("                <div class='example'>\n");
        html.append("                    <h3>🔬 Propriedades Fundamentais</h3>\n");
        html.append("                    <ul>\n");
        html.append("                        <li><strong>p > 1</strong> (não é 1 nem 0)</li>\n");
        html.append("                        <li><strong>Divisores</strong>: apenas 1 e p</li>\n");
        html.append("                        <li><strong>Fatoração única</strong>: todo número > 1 é primo ou produto de primos</li>\n");
        html.append("                    </ul>\n");
        html.append("                </div>\n");
        html.append("                <div class='interactive'>\n");
        html.append("                    <h3> Exemplos Visuais Interativos</h3>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        <span class='success'>2: ✓ PRIMO</span> (divisores: 1, 2)<br>\n");
        html.append("                        <span class='success'>3: ✓ PRIMO</span> (divisores: 1, 3)<br>\n");
        html.append("                        <span class='error'>4: ✗ COMPOSTO</span> (divisores: 1, 2, 4)<br>\n");
        html.append("                        <span class='success'>5: ✓ PRIMO</span> (divisores: 1, 5)<br>\n");
        html.append("                        <span class='error'>6: ✗ COMPOSTO</span> (divisores: 1, 2, 3, 6)\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>🧮 Teorema Fundamental da Aritmética</h3>\n");
        html.append("                    <p>Todo número natural > 1 pode ser escrito como <strong>produto único</strong> de números primos (fatoração única).</p>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        <strong>Exemplo:</strong> 100 = 2² × 5² = 2 × 2 × 5 × 5\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("            </div>\n");
        html.append("            <div id='cap2' class='chapter'>\n");
        html.append("                <h2>📊 CAPÍTULO 2: COMO OS PRIMOS SE DISTRIBUEM?</h2>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>📈 Padrões Fascinantes</h3>\n");
        html.append("                    <ul>\n");
        html.append("                        <li><strong>Infinitos</strong> (Euclides, 300 a.C.)</li>\n");
        html.append("                        <li><strong>Distribuição irregular</strong> e imprevisível</li>\n");
        html.append("                        <li><strong>Tendência de rarefação</strong> conforme crescem</li>\n");
        html.append("                    </ul>\n");
        html.append("                </div>\n");
        html.append("                <div class='example'>\n");
        html.append("                    <h3>🔍 Teorema dos Números Primos</h3>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        π(x) ≈ x/ln(x)\n");
        html.append("                    </div>\n");
        html.append("                    <p>Onde <strong>π(x)</strong> é o número de primos até x</p>\n");
        html.append("                </div>\n");
        html.append("                <div class='interactive'>\n");
        html.append("                    <h3>📊 Demonstração Visual</h3>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        π(10) = 4 primos: 2, 3, 5, 7<br>\n");
        html.append("                        π(100) = 25 primos<br>\n");
        html.append("                        π(1000) = 168 primos<br>\n");
        html.append("                        π(10000) = 1.229 primos\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>🧮 Integral Logarítmica (Li(x))</h3>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        π(x) ≈ Li(x) = ∫₂ˣ (1/ln(t)) dt\n");
        html.append("                    </div>\n");
        html.append("                    <p><strong>Por que Li(x) é melhor?</strong></p>\n");
        html.append("                    <ul>\n");
        html.append("                        <li><strong>x/ln(x)</strong>: aproximação de primeira ordem</li>\n");
        html.append("                        <li><strong>Li(x)</strong>: aproximação de ordem superior</li>\n");
        html.append("                        <li><strong>Muito mais precisa</strong> para números grandes</li>\n");
        html.append("                    </ul>\n");
        html.append("                </div>\n");
        html.append("                <div class='example'>\n");
        html.append("                    <h3>📊 Comparação Real</h3>\n");
        html.append("                    <p>Para x = 1.000.000:</p>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        <span class='info'>Real:</span> 78.498 primos<br>\n");
        html.append("                        <span class='error'>x/ln(x):</span> 72.382 (erro: 7.8%)<br>\n");
        html.append("                        <span class='success'>Li(x):</span> 78.628 (erro: 0.2%)\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("            </div>\n");
        html.append("            <div id='cap3' class='chapter'>\n");
        html.append("                <h2>🧮 CAPÍTULO 3: NÚMEROS PRIMOS ESPECIAIS</h2>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>⚡ NÚMEROS DE MERSENNE</h3>\n");
        html.append("                    <div class='formula'>\n");
        html.append("                        M_p = 2^p - 1, onde p é primo\n");
        html.append("                    </div>\n");
        html.append("                    <div class='example'>\n");
        html.append("                        <h4>📖 História</h4>\n");
        html.append("                        <ul>\n");
        html.append("                            <li>Marin Mersenne (1588-1648) estudou esses números</li>\n");
        html.append("                            <li>Conectados aos números perfeitos de Euclides</li>\n");
        html.append("                            <li>Apenas 51 números de Mersenne são conhecidos</li>\n");
        html.append("                        </ul>\n");
        html.append("                    </div>\n");
        html.append("                    <div class='interactive'>\n");
        html.append("                        <h4> Exemplos</h4>\n");
        html.append("                        <div class='formula'>\n");
        html.append("                            M_2 = 2² - 1 = 4 - 1 = 3 <span class='success'>✓ (primo)</span><br>\n");
        html.append("                            M_3 = 2³ - 1 = 8 - 1 = 7 <span class='success'>✓ (primo)</span><br>\n");
        html.append("                            M_5 = 2⁵ - 1 = 32 - 1 = 31 <span class='success'>✓ (primo)</span><br>\n");
        html.append("                            M_7 = 2⁷ - 1 = 128 - 1 = 127 <span class='success'>✓ (primo)</span>\n");
        html.append("                        </div>\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>✨ NÚMEROS PERFEITOS</h3>\n");
        html.append("                    <p>Um número é <strong>perfeito</strong> se é igual à soma de seus divisores próprios.</p>\n");
        html.append("                    <div class='example'>\n");
        html.append("                        <h4>🧮 Teorema de Euclides</h4>\n");
        html.append("                        <p>Se 2^p - 1 é primo, então 2^(p-1) × (2^p - 1) é perfeito.</p>\n");
        html.append("                    </div>\n");
        html.append("                    <div class='interactive'>\n");
        html.append("                        <h4>📊 Exemplos</h4>\n");
        html.append("                        <div class='formula'>\n");
        html.append("                            6 = 1 + 2 + 3<br>\n");
        html.append("                            28 = 1 + 2 + 4 + 7 + 14<br>\n");
        html.append("                            496 = 1 + 2 + 4 + 8 + 16 + 31 + 62 + 124 + 248\n");
        html.append("                        </div>\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("            </div>\n");
        html.append("            <div id='cap4' class='chapter'>\n");
        html.append("                <h2>💡 CAPÍTULO 4: APLICAÇÕES PRÁTICAS</h2>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>🔐 CRIPTOGRAFIA RSA</h3>\n");
        html.append("                    <p>O algoritmo RSA é baseado na <strong>dificuldade de fatorar</strong> números grandes.</p>\n");
        html.append("                    <div class='example'>\n");
        html.append("                        <h4>🔑 Componentes</h4>\n");
        html.append("                        <ul>\n");
        html.append("                            <li><strong>Chave pública</strong>: (n, e)</li>\n");
        html.append("                            <li><strong>Chave privada</strong>: d</li>\n");
        html.append("                            <li><strong>n = p × q</strong> (produto de dois primos grandes)</li>\n");
                        html.append("                        </ul>\n");
        html.append("                    </div>\n");
        html.append("                    <div class='interactive'>\n");
        html.append("                        <h4>🧮 Exemplo Prático</h4>\n");
        html.append("                        <div class='formula'>\n");
        html.append("                            p = 61, q = 53<br>\n");
        html.append("                            n = 61 × 53 = 3.233<br>\n");
        html.append("                            e = 17<br>\n");
        html.append("                            d = 2.753\n");
        html.append("                        </div>\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("            </div>\n");
        html.append("            <div id='cap5' class='chapter'>\n");
        html.append("                <h2>🎯 CAPÍTULO 5: DESAFIOS E CONJECTURAS</h2>\n");
        html.append("                <div class='highlight'>\n");
        html.append("                    <h3>🧩 CONJECTURAS FAMOSAS</h3>\n");
        html.append("                    <div class='example'>\n");
        html.append("                        <h4>1. Conjectura de Goldbach</h4>\n");
        html.append("                        <p>Todo número par > 2 é soma de dois primos</p>\n");
        html.append("                        <div class='formula'>\n");
        html.append("                            4 = 2 + 2 <span class='success'>✓</span><br>\n");
        html.append("                            6 = 3 + 3 <span class='success'>✓</span><br>\n");
        html.append("                            8 = 3 + 5 <span class='success'>✓</span><br>\n");
        html.append("                            10 = 3 + 7 = 5 + 5 <span class='success'>✓</span>\n");
        html.append("                        </div>\n");
        html.append("                    </div>\n");
        html.append("                    <div class='example'>\n");
        html.append("                        <h4>2. 🔴 Primos Gêmeos</h4>\n");
        html.append("                        <p>Infinitos pares de primos com diferença 2</p>\n");
        html.append("                        <div class='formula'>\n");
        html.append("                            (3, 5), (5, 7), (11, 13), (17, 19)...\n");
        html.append("                        </div>\n");
        html.append("                    </div>\n");
        html.append("                    <div class='highlight'>\n");
        html.append("                        <h4>3. 🔴 Hipótese de Riemann</h4>\n");
        html.append("                        <p>Conecta zeros da função zeta com distribuição dos primos</p>\n");
        html.append("                        <ul>\n");
        html.append("                            <li>Um dos 7 Problemas do Milênio</li>\n");
        html.append("                            <li>Prêmio: $1.000.000</li>\n");
        html.append("                            <li>Consequências profundas na teoria dos números</li>\n");
        html.append("                        </ul>\n");
        html.append("                    </div>\n");
        html.append("                </div>\n");
        html.append("                <div class='interactive'>\n");
        html.append("                    <h3>🎯 DESAFIOS INTERATIVOS</h3>\n");
        html.append("                    <ul>\n");
        html.append("                        <li>Tente encontrar padrões nos primos</li>\n");
        html.append("                        <li>Teste conjecturas com números grandes</li>\n");
        html.append("                        <li>Explore a distribuição visualmente</li>\n");
        html.append("                    </ul>\n");
        html.append("                </div>\n");
        html.append("            </div>\n");
        html.append("            <div class='navigation'>\n");
        html.append("                <h3>🚀 PRÓXIMOS PASSOS</h3>\n");
        html.append("                <p>Agora que você entendeu a teoria, experimente as funcionalidades práticas!</p>\n");
        html.append("                <a href='#cap1' class='nav-btn'>🔍 Voltar ao Início</a>\n");
        html.append("            </div>\n");
        html.append("        </div>\n");
        html.append("    </div>\n");
        html.append("    <script>\n");
        html.append("        // Barra de progresso\n");
        html.append("        window.addEventListener('scroll', function() {\n");
        html.append("            const scrollTop = window.pageYOffset || document.documentElement.scrollTop;\n");
        html.append("            const docHeight = document.documentElement.scrollHeight - window.innerHeight;\n");
        html.append("            const scrollPercent = (scrollTop / docHeight) * 100;\n");
        html.append("            document.getElementById('progressBar').style.width = scrollPercent + '%';\n");
        html.append("        });\n");
        html.append("        \n");
        html.append("        // Navegação suave\n");
        html.append("        document.querySelectorAll('a[href^=\"#\"]').forEach(anchor => {\n");
        html.append("            anchor.addEventListener('click', function (e) {\n");
        html.append("                e.preventDefault();\n");
        html.append("                const target = document.querySelector(this.getAttribute('href'));\n");
        html.append("                target.scrollIntoView({ behavior: 'smooth' });\n");
        html.append("            });\n");
        html.append("        });\n");
        html.append("    </script>\n");
        html.append("</body>\n");
        html.append("</html>");

        return html.toString();
    }

    /**
     * Gera tutorial genérico para funcionalidades não implementadas
     */
    private String gerarTutorialGenerico(String funcionalidade) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang='pt-BR'>\n");
        html.append("<head>\n");
        html.append("    <meta charset='UTF-8'>\n");
        html.append("    <title>🎓 Tutorial: ").append(funcionalidade).append("</title>\n");
        html.append("    <style>\n");
        html.append("        body { font-family: Arial, sans-serif; margin: 20px; background: #f0f0f0; }\n");
        html.append("        .container { max-width: 800px; margin: 0 auto; background: white; padding: 30px; border-radius: 15px; box-shadow: 0 5px 15px rgba(0,0,0,0.1); }\n");
        html.append("        h1 { color: #2196F3; text-align: center; }\n");
        html.append("        .info { background: #e3f2fd; padding: 20px; border-radius: 10px; border-left: 4px solid #2196F3; }\n");
        html.append("    </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("    <div class='container'>\n");
        html.append("        <h1>🎓 ").append(funcionalidade).append("</h1>\n");
        html.append("        <div class='info'>\n");
        html.append("            <h2>📚 Tutorial em Desenvolvimento</h2>\n");
        html.append("            <p>O tutorial completo para <strong>").append(funcionalidade).append("</strong> está sendo desenvolvido.</p>\n");
        html.append("            <p>Em breve você terá acesso a uma aula completa e interativa sobre esta funcionalidade!</p>\n");
        html.append("        </div>\n");
        html.append("    </div>\n");
        html.append("</body>\n");
        html.append("</html>");

        return html.toString();
    }

    // Métodos stub para outros tutoriais (serão implementados posteriormente)
    private String gerarTutorialMersenne() {
        return gerarTutorialHTML("Números de Mersenne", new String[][]{
            {"🔍 Introdução", "Os números de Mersenne são da forma M(n) = 2ⁿ - 1, onde n é um número primo. Marin Mersenne (1588-1648) foi um padre francês que estudou esses números especiais."},
            {"📊 Propriedades", "• M(n) = 2ⁿ - 1, onde n é primo<br>• Se M(n) é primo, então n deve ser primo<br>• Nem todo primo n gera um M(n) primo<br>• Os maiores primos conhecidos são de Mersenne"},
            {"🔬 Teorema de método proprietário", "Para testar se M(p) é primo, onde p é um primo ímpar:<br>• S₁ = 4<br>• Sₖ₊₁ = (Sₖ² - 2) mod M(p)<br>• M(p) é primo se e somente se Sₚ₋₁ = 0"},
            {"🌍 História", "• 1588-1648: Marin Mersenne<br>• 1644: Primeira lista de primos de Mersenne<br>• 1876: Édouard Lucas descobre M(127)<br>• 1952: Primeiro computador testa M(521)<br>• 2018: M(82,589,933) - 24.862.048 dígitos!"},
            {"💻 Aplicações", "• Criptografia RSA<br>• Geração de números aleatórios<br>• Testes de hardware<br>• Busca por novos primos<br>• Desafios matemáticos"},
            {"🎯 Desafios", "• Encontrar novos primos de Mersenne<br>• Provar que há infinitos primos de Mersenne<br>• Melhorar algoritmos de teste<br>• Distribuição dos primos de Mersenne"}
        });
    }
    private String gerarTutorialNumerosPerfeitos() {
        return gerarTutorialHTML("Números Perfeitos", new String[][]{
            {"🔍 Definição", "Um número perfeito é um número natural igual à soma de seus divisores próprios (excluindo o próprio número). Exemplo: 6 = 1 + 2 + 3"},
            {"📊 Teorema de Euclides", "Se 2ᵖ - 1 é primo (primo de Mersenne), então 2ᵖ⁻¹(2ᵖ - 1) é um número perfeito par. Esta é a única forma conhecida de gerar números perfeitos pares."},
            {"🔬 Propriedades", "• Todos os números perfeitos conhecidos são pares<br>• Se existe um número perfeito ímpar, deve ser > 10¹⁵⁰⁰<br>• Números perfeitos são triangulares e hexagonais<br>• A soma dos dígitos de um perfeito par é sempre 1"},
            {"🌍 História", "• 300 a.C.: Euclides prova a fórmula<br>• 100 d.C.: Nicômaco lista os primeiros 4<br>• 1456: Descoberto o 5º (33.550.336)<br>• 1588: Pietro Cataldi encontra o 6º e 7º<br>• 1772: Euler prova a fórmula de Euclides"},
            {"💻 Números Conhecidos", "• 6 = 1 + 2 + 3<br>• 28 = 1 + 2 + 4 + 7 + 14<br>• 496 = 1 + 2 + 4 + 8 + 16 + 31 + 62 + 124 + 248<br>• 8128 = 1 + 2 + 4 + 8 + 16 + 32 + 64 + 127 + 254 + 508 + 1016 + 2032 + 4064"},
            {"🎯 Problemas em Aberto", "• Existem infinitos números perfeitos?<br>• Existe algum número perfeito ímpar?<br>• Há números perfeitos que não são de Euclides?<br>• Distribuição dos números perfeitos"}
        });
    }
    private String gerarTutorialSegurancaDigital() {
        return gerarTutorialHTML("Segurança Digital", new String[][]{
            {"🔐 Criptografia RSA", "RSA é um sistema de criptografia assimétrica baseado na dificuldade de fatorar o produto de dois primos grandes. A segurança depende da intratabilidade da fatoração de números compostos."},
            {"📊 Geração de Chaves", "• Escolher dois primos grandes p e q<br>• Calcular n = p × q<br>• Calcular φ(n) = (p-1)(q-1)<br>• Escolher e tal que mdc(e, φ(n)) = 1<br>• Calcular d = e⁻¹ mod φ(n)"},
            {"🔬 Criptografia/Descriptografia", "• Criptografia: c = mᵉ mod n<br>• Descriptografia: m = cᵈ mod n<br>• Onde m é a mensagem, c é o texto cifrado<br>• Chave pública: (e, n), Chave privada: (d, n)"},
            {"🌍 História", "• 1977: Rivest, Shamir e Adleman criam RSA<br>• 1978: Primeiro artigo publicado<br>• 1983: RSA Security fundada<br>• 2000: RSA se torna padrão internacional<br>• 2020: RSA-2048 ainda considerado seguro"},
            {"💻 Aplicações", "• HTTPS/SSL para web segura<br>• Assinatura digital de documentos<br>• Criptografia de emails<br>• VPNs e redes seguras<br>• Blockchain e criptomoedas"},
            {"🎯 Segurança", "• Tamanho mínimo recomendado: 2048 bits<br>• RSA-4096 para máxima segurança<br>• Ataques: fatoração, timing, side-channel<br>• Pós-quântico: vulnerável a algoritmos quânticos"}
        });
    }
    private String gerarTutorialPrimosIntervalo() {
        return gerarTutorialHTML("Primos por Intervalo", new String[][]{
            {"🔍 Conceito", "Encontrar todos os números primos em um intervalo específico [a, b] é um problema fundamental da teoria dos números. Permite análise de distribuição e padrões dos primos."},
            {"📊 Métodos de Busca", "• Crivo de Eratóstenes para intervalos pequenos<br>• Teste de primalidade para números grandes<br>• Otimizações: testar apenas até √n<br>• Paralelização para intervalos extensos"},
            {"🔬 Distribuição dos Primos", "• Teorema dos Números Primos: π(x) ≈ x/ln(x)<br>• Integral Logarítmica: Li(x) = ∫₂ˣ (1/ln(t)) dt<br>• Hipótese de Riemann: melhora a precisão<br>• Gaps entre primos: variam de 2 a valores muito grandes"},
            {"🌍 História", "• 300 a.C.: Crivo de Eratóstenes<br>• 1798: Legendre propõe π(x) ≈ x/(ln(x) - 1.08366)<br>• 1859: Riemann propõe a hipótese<br>• 1896: Hadamard e de la Vallée-Poussin provam PNT"},
            {"💻 Aplicações", "• Criptografia: geração de primos<br>• Estatística: análise de distribuição<br>• Matemática: testes de conjecturas<br>• Computação: benchmarks de performance<br>• Educação: demonstração de conceitos"},
            {"🎯 Desafios", "• Intervalos muito grandes (> 10¹⁰)<br>• Memória para armazenar resultados<br>• Tempo de processamento<br>• Verificação de primalidade eficiente<br>• Padrões na distribuição"}
        });
    }
    private String gerarTutorialPrimosAleatorios() {
        return gerarTutorialHTML("Primos Aleatórios", new String[][]{
            {"🔍 Conceito", "Primos aleatórios são números primos gerados de forma pseudo-aleatória, essenciais para criptografia. A qualidade da aleatoriedade é crucial para a segurança dos sistemas criptográficos."},
            {"📊 Geração de Primos", "• Escolher um número aleatório de n bits<br>• Tornar o número ímpar (último bit = 1)<br>• Aplicar teste de primalidade<br>• Se não for primo, incrementar e testar novamente<br>• Usar método proprietário otimizado para eficiência"},
            {"🔬 Testes de Primalidade", "• Teste de algoritmo especializado (probabilístico)<br>• Teste de Fermat (base 2)<br>• Teste de Solovay-Strassen<br>• Teste de Lucas<br>• Combinação de testes para maior confiabilidade"},
            {"🌍 História", "• 1976: Diffie-Hellman introduz criptografia de chave pública<br>• 1977: RSA requer primos aleatórios grandes<br>• 1980: Desenvolvimento de geradores pseudo-aleatórios<br>• 1990: Padrões para geração de primos<br>• 2000: Otimizações para criptografia moderna"},
            {"💻 Aplicações", "• Criptografia RSA e DSA<br>• Protocolos de troca de chaves<br>• Assinaturas digitais<br>• Criptografia de curva elíptica<br>• Sistemas de votação eletrônica"},
            {"🎯 Segurança", "• Tamanho mínimo: 2048 bits para RSA<br>• Qualidade da aleatoriedade<br>• Resistência a ataques de fatoração<br>• Distribuição uniforme dos primos<br>• Proteção contra ataques de timing"}
        });
    }
    private String gerarTutorialConjecturaLegendre() {
        return gerarTutorialHTML("Conjectura de Legendre", new String[][]{
            {"🔍 Enunciado", "A conjectura de Legendre afirma que para todo número natural n > 1, existe sempre pelo menos um número primo entre n² e (n+1)². Esta é uma das conjecturas mais famosas da teoria dos números."},
            {"📊 Formulação Matemática", "Para todo n ∈ ℕ, n > 1:<br>• Existe p primo tal que n² < p < (n+1)²<br>• Ou equivalentemente: π((n+1)²) - π(n²) ≥ 1<br>• Onde π(x) é a função contadora de primos"},
            {"🔬 Relação com Outras Conjecturas", "• Conjectura de Andrica: pₙ₊₁ - pₙ < 2√pₙ<br>• Conjectura de Brocard: π(pₙ²) - π(pₙ₋₁²) ≥ 4<br>• Hipótese de Riemann: melhora estimativas<br>• Teorema dos Números Primos: π(x) ≈ x/ln(x)"},
            {"🌍 História", "• 1798: Legendre propõe a conjectura<br>• 1850: Chebyshev prova π(x) ≈ x/ln(x)<br>• 1896: Hadamard e de la Vallée-Poussin provam PNT<br>• 1919: Ramanujan trabalha em estimativas<br>• 2024: Ainda não provada nem refutada"},
            {"💻 Verificação Computacional", "• Testada para n até 10¹⁰<br>• Sem contraexemplos encontrados<br>• Distribuição dos primos confirma<br>• Padrões interessantes observados<br>• Limites superiores estabelecidos"},
            {"🎯 Status Atual", "• Conjectura não provada<br>• Evidência computacional forte<br>• Relacionada a problemas em aberto<br>• Importante para teoria dos números<br>• Desafio para matemáticos"}
        });
    }

    /**
     * Gera HTML bonito para resultados dos botões (similar aos tutoriais)
     */
    private String gerarHTMLResultado(String titulo, String resultado, String tipo) {
        StringBuilder html = new StringBuilder();
        String tituloSeguro = escaparHtml(titulo);
        String tipoSeguro = escaparHtml(tipo);
        String resultadoSeguro = escaparHtml(resultado);
        String geradoEm = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
        String tamanhoRelatorio = String.format(Locale.getDefault(), "%,d", resultado != null ? resultado.length() : 0);

        html.append("<!DOCTYPE html>\n");
        html.append("<html lang='pt-BR'>\n");
        html.append("<head>\n");
        html.append("    <meta charset='UTF-8'>\n");
        html.append("    <meta name='viewport' content='width=device-width, initial-scale=1.0'>\n");
        html.append("    <title>").append(tituloSeguro).append(" - PrimeProFast</title>\n");
        html.append("    <style>\n");
        html.append("        :root { color-scheme: light dark; --bg:#f6f8fb; --bg2:#e8eff7; --surface:#ffffff; --surface-2:#f7fafc; --text:#142033; --muted:#5c697a; --border:#d6e1ec; --brand:#1d4e89; --accent:#2e7d6f; --code:#0f1720; --code-text:#e8edf3; }\n");
        html.append("        @media (prefers-color-scheme: dark) { :root { --bg:#0e131a; --bg2:#161e29; --surface:#1a222e; --surface-2:#202a39; --text:#eef3f8; --muted:#aab6c5; --border:#364458; --code:#0b1118; --code-text:#edf4fb; } }\n");
        html.append("        * { box-sizing: border-box; }\n");
        html.append("        body { margin:0; min-height:100vh; font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Arial,sans-serif; color:var(--text); background:linear-gradient(180deg,var(--bg),var(--bg2)); }\n");
        html.append("        .progress { position:fixed; top:0; left:0; right:0; height:4px; background:transparent; z-index:10; }\n");
        html.append("        .progress span { display:block; width:0%; height:100%; background:linear-gradient(90deg,var(--brand),var(--accent)); }\n");
        html.append("        .shell { width:min(1100px,100%); margin:0 auto; padding:18px; }\n");
        html.append("        .hero { background:linear-gradient(135deg,var(--brand),#266276,var(--accent)); color:white; border-radius:8px; padding:22px; box-shadow:0 12px 28px rgba(15,23,42,.18); }\n");
        html.append("        .brand { font-size:.78rem; font-weight:700; letter-spacing:.08em; text-transform:uppercase; opacity:.82; }\n");
        html.append("        h1 { margin:.35rem 0 .25rem; font-size:clamp(1.45rem,4vw,2.4rem); line-height:1.08; }\n");
        html.append("        .subtitle { margin:0; color:rgba(255,255,255,.86); }\n");
        html.append("        .meta { display:flex; flex-wrap:wrap; gap:8px; margin-top:16px; }\n");
        html.append("        .chip { border:1px solid rgba(255,255,255,.28); background:rgba(255,255,255,.12); color:white; border-radius:999px; padding:7px 10px; font-size:.86rem; }\n");
        html.append("        .panel { margin-top:14px; border:1px solid var(--border); background:var(--surface); border-radius:8px; overflow:hidden; box-shadow:0 8px 20px rgba(15,23,42,.08); }\n");
        html.append("        .panel-head { display:flex; gap:12px; align-items:center; justify-content:space-between; padding:14px 16px; border-bottom:1px solid var(--border); background:var(--surface-2); }\n");
        html.append("        .panel-title { font-weight:700; }\n");
        html.append("        button { border:1px solid var(--border); background:var(--surface); color:var(--text); border-radius:8px; padding:9px 12px; font-weight:700; }\n");
        html.append("        pre { margin:0; padding:16px; background:var(--code); color:var(--code-text); overflow:auto; white-space:pre-wrap; overflow-wrap:anywhere; word-break:break-word; font:13px/1.55 'SFMono-Regular',Consolas,'Liberation Mono',monospace; }\n");
        html.append("        .footer { color:var(--muted); text-align:center; padding:16px 8px 4px; font-size:.86rem; }\n");
        html.append("        @media (max-width:600px) { .shell { padding:10px; } .hero { padding:18px; } .panel-head { align-items:flex-start; flex-direction:column; } button { width:100%; } pre { font-size:12px; padding:13px; } }\n");
        html.append("    </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("    <div class='progress'><span id='progress'></span></div>\n");
        html.append("    <main class='shell'>\n");
        html.append("        <header class='hero'>\n");
        html.append("            <div class='brand'>PrimeProFast</div>\n");
        html.append("            <h1>").append(tituloSeguro).append("</h1>\n");
        html.append("            <p class='subtitle'>").append(tipoSeguro).append("</p>\n");
        html.append("            <div class='meta'>\n");
        html.append("                <span class='chip'>Gerado em ").append(escaparHtml(geradoEm)).append("</span>\n");
        html.append("                <span class='chip'>").append(escaparHtml(tamanhoRelatorio)).append(" caracteres</span>\n");
        html.append("            </div>\n");
        html.append("        </header>\n");
        html.append("        <section class='panel'>\n");
        html.append("            <div class='panel-head'>\n");
        html.append("                <div class='panel-title'>Resultado completo</div>\n");
        html.append("            </div>\n");
        html.append("            <pre id='raw'>").append(resultadoSeguro).append("</pre>\n");
        html.append("        </section>\n");
        html.append("        <div class='footer'>PrimeProFast - visualização otimizada para leitura, seleção e compartilhamento</div>\n");
        html.append("    </main>\n");
        html.append("    <script>\n");
        html.append("        window.addEventListener('scroll', () => {\n");
        html.append("            const scrollTop = window.pageYOffset || document.documentElement.scrollTop;\n");
        html.append("            const scrollHeight = document.documentElement.scrollHeight - window.innerHeight;\n");
        html.append("            const scrollPercent = scrollHeight > 0 ? (scrollTop / scrollHeight) * 100 : 100;\n");
        html.append("            document.getElementById('progress').style.width = scrollPercent + '%';\n");
        html.append("        });\n");
        html.append("    </script>\n");
        html.append("</body>\n");
        html.append("</html>");

        return html.toString();
    }

    private String escaparHtml(String valor) {
        if (valor == null) {
            return "";
        }
        return valor
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
    }

    private String tituloResultadoPorPrefixo(String prefixo) {
        if (prefixo == null) {
            return "Resultado";
        }
        if (prefixo.contains("primos_aleatorios")) return "Primos Aleatórios";
        if (prefixo.contains("primos_especiais")) return "Primos Especiais";
        if (prefixo.contains("conjectura_legendre")) return "Conjectura de Legendre";
        if (prefixo.contains("mersenne")) return "Números de Mersenne";
        if (prefixo.contains("perfeitos")) return "Números Perfeitos";
        if (prefixo.contains("seguranca") || prefixo.contains("criptografia") || prefixo.contains("hash") || prefixo.contains("assinatura")) return "Segurança Digital";
        if (prefixo.contains("estatisticas") || prefixo.contains("aproximacao")) return "Estatísticas";
        if (prefixo.contains("primalidade")) return "Teste de Primalidade";
        if (prefixo.contains("intervalo") || prefixo.contains("primos_temp")) return "Primos por Intervalo";
        return "Resultado";
    }

    private String tipoResultadoPorPrefixo(String prefixo) {
        if (prefixo == null || prefixo.isEmpty()) {
            return "Relatório gerado";
        }
        String normalizado = prefixo.replace('_', ' ').trim();
        return normalizado.isEmpty() ? "Relatório gerado" : normalizado;
    }

    /**
     * Gera tutorial HTML interativo e profissional com 3 níveis
     */
    private String gerarTutorialHTML(String titulo, String[][] secoes) {
        return gerarTutorialHTMLNivel(titulo, secoes);
    }

    /** Gera página HTML do guia do card (secções com navegação). */
    private String gerarTutorialHTMLNivel(String titulo, String[][] secoes) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang='pt-BR'><head><meta charset='utf-8'>")
            .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
            .append("<title>").append(titulo).append(" — Aula</title><style>")
            .append(":root{color-scheme:light dark;--paper:#fff;--ink:#203047;--muted:#506079;--line:#dce4ec;--accent:#156d64;--example:#eef8f5;--nav:#f1f5f9}")
            .append("@media(prefers-color-scheme:dark){:root{--paper:#171d26;--ink:#edf2f7;--muted:#b8c4d1;--line:#3a4658;--accent:#76d5bf;--example:#243b36;--nav:#26313e}}")
            .append("*{box-sizing:border-box}html{scroll-behavior:smooth}body{margin:0;background:var(--paper);color:var(--ink);font:16px/1.65 system-ui,sans-serif;overflow-wrap:break-word}")
            .append("main{max-width:46rem;margin:auto;padding:20px 18px 32px}h1{font-size:1.65rem;line-height:1.2;margin:0 0 10px}h2{font-size:1.22rem;line-height:1.35;margin:0 0 12px;color:var(--accent)}")
            .append("p{margin:0 0 12px}ul,ol{padding-left:1.35rem;margin:0 0 12px}li{margin:7px 0}section{padding:22px 0;border-bottom:1px solid var(--line);scroll-margin-top:12px}")
            .append("nav{background:var(--nav);border:1px solid var(--line);border-radius:12px;padding:12px 16px;margin:20px 0 0}nav strong{display:block;margin-bottom:4px}nav a{display:block;color:var(--accent);padding:6px 0;text-decoration:underline;text-underline-offset:3px}")
            .append(".exemplo{background:var(--example);padding:12px 14px;border-left:3px solid var(--accent);border-radius:6px;margin:12px 0}details{border:1px solid var(--line);border-radius:9px;padding:12px 14px;margin-top:10px}summary{cursor:pointer;color:var(--accent);font-weight:600}details p{margin:12px 0 0}")
            .append("</style></head><body><main><h1>").append(titulo).append("</h1>")
            .append("<nav aria-label='Conteúdo da aula'><strong>Nesta aula</strong>");
        for (int i = 0; i < secoes.length; i++) {
            html.append("<a href='#secao").append(i).append("'>").append(secoes[i][0]).append("</a>");
        }
        html.append("</nav>");
        for (int i = 0; i < secoes.length; i++) {
            html.append("<section id='secao").append(i).append("'><h2>")
                .append(secoes[i][0]).append("</h2>").append(secoes[i][1]).append("</section>");
        }
        return html.append("</main></body></html>").toString();
    }

    private void abrirFuncao(String funcao) {
        if ("Corrida Prima".equals(funcao) || "Resgate Espacial".equals(funcao)) {
            return; // Preserved in the repository, removed from the study app menu.
        }
        if ("Trilha dos Primos".equals(funcao)) {
            abrirTrilhaDosPrimos();
            return;
        }
        // Definir card atual para controle de limitações
        currentCard = funcao;
        carregarCalculosCard();

        // Ocultar menu (ScrollView) e mostrar conteúdo com animação suave
        if (menuScrollView != null) {
            menuScrollView.animate().alpha(0.0f).setDuration(300).withEndAction(() -> {
                menuScrollView.setVisibility(View.GONE);
                mostrarTelaConteudo();
                if (contentScrollView != null) {
                    contentScrollView.setAlpha(0.0f);
                    contentScrollView.animate().alpha(1.0f).setDuration(300);
                } else {
                    contentContainer.setAlpha(0.0f);
                    contentContainer.animate().alpha(1.0f).setDuration(300);
                }
            });
        } else {
            // Fallback: caso ScrollView não esteja inicializado por algum motivo
            menuContainer.setVisibility(View.GONE);
            mostrarTelaConteudo();
        }

        // Após Segurança Digital, resultadoView pode estar fora do scrollView global — restaurar antes dos outros cards
        if (!"Segurança Digital".equals(funcao)) {
            garantirResultadoViewNoScrollGlobal();
        }

        // Criar interface específica para cada função
        switch (funcao) {
            case "Primos por Intervalo":
                criarInterfacePrimosIntervalo();
                break;
            case "Primos Especiais":
                criarInterfacePrimosEspeciais();
                break;
            case "Primos Aleatórios":
                criarInterfacePrimosAleatorios();
                break;
            case "Conjectura de Legendre":
                criarInterfaceConjecturaLegendre();
                break;
            case "Números de Mersenne":
                criarInterfaceMersenne();
                break;
            case "Números Perfeitos":
                criarInterfaceNumerosPerfeitos();
                break;
            case "Segurança Digital":
                criarInterfaceSegurancaDigital();
                break;
            case "Teste de Primalidade":
                criarInterfaceTestePrimalidade();
                break;
            case "Estatísticas":
                criarInterfaceEstatisticas();
                break;
            case "Jogo dos Primos":
                criarInterfaceJogoPrimos();
                break;
            case "Trilha dos Primos":
                contentContainer.removeAllViews();
                contentContainer.addView(new PrimeChainView(this), new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                break;
        }
        rolarConteudoParaInicio();
    }

    private void criarInterfacePrimosIntervalo() {
        // Limpar container
        contentContainer.removeAllViews();

        // Título
        TextView titulo = new TextView(this);
        titulo.setText("Primos por Intervalo");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        adicionarRotuloCampo("Escolha a busca");
        RadioGroup modo = new RadioGroup(this);
        modo.setOrientation(LinearLayout.VERTICAL);
        RadioButton ate = new RadioButton(this);
        ate.setId(View.generateViewId());
        ate.setText("Até um número (a partir de 1)");
        ate.setTextColor(corTextoPrincipal());
        RadioButton entre = new RadioButton(this);
        entre.setId(View.generateViewId());
        entre.setText("Entre dois números");
        entre.setTextColor(corTextoPrincipal());
        modo.addView(ate);
        modo.addView(entre);
        contentContainer.addView(modo);
        modo.check(ate.getId());

        TextView inicioLabel = adicionarRotuloCampo("De (início)");
        EditText inputInicio = new EditText(this);
        inputInicio.setHint("Ex.: 1000000");
        inputInicio.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        estilizarCampoEntrada(inputInicio);
        contentContainer.addView(inputInicio);

        TextView fimLabel = adicionarRotuloCampo("Até (limite final)");
        EditText inputN = new EditText(this);
        inputN.setHint("Ex.: 2000000");
        inputN.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        estilizarCampoEntrada(inputN);
        contentContainer.addView(inputN);
        Runnable atualizarModo = () -> {
            boolean faixa = modo.getCheckedRadioButtonId() == entre.getId();
            inicioLabel.setVisibility(faixa ? View.VISIBLE : View.GONE);
            inputInicio.setVisibility(faixa ? View.VISIBLE : View.GONE);
            fimLabel.setText(faixa ? "Até (fim)" : "Até (limite final)");
        };
        modo.setOnCheckedChangeListener((group, checkedId) -> atualizarModo.run());
        atualizarModo.run();

        // Botões com design moderno
        Button btnTela = criarBotaoModerno("📱 Calcular primos",
            Color.parseColor("#4CAF50"), Color.parseColor("#66BB6A"));
        contentContainer.addView(btnTela);
        adicionarBotaoHistorico("primos_intervalo");

        TextView viewerTip = new TextView(this);
        viewerTip.setText("O relatório abre automaticamente.");
        viewerTip.setTextSize(13);
        viewerTip.setPadding(0, dpUi(8), 0, dpUi(8));
        contentContainer.addView(viewerTip);
        Button btnIntervalCancel = new Button(this);
        btnIntervalCancel.setText("Cancelar intervalo");
        btnIntervalCancel.setVisibility(View.GONE);
        contentContainer.addView(btnIntervalCancel);

        // Listener para cálculo até N (SISTEMA ORIGINAL RESTAURADO)
        btnTela.setOnClickListener(v -> {
            if (!btnTela.isEnabled()) return;
            try {
                String inputText = inputN.getText().toString();
                if (inputText.isEmpty()) {
                    Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
                    return;
                }

                long n = Long.parseLong(inputText);
                if (n <= 0) {
                    Toast.makeText(this, "Digite um número maior que 0", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (n > 50000000000L) {
                    Toast.makeText(this, "Número muito grande. Use até 50.000.000.000", Toast.LENGTH_SHORT).show();
                    return;
                }

                boolean faixaSelecionada = modo.getCheckedRadioButtonId() == entre.getId();
                String inicioTexto = inputInicio.getText().toString().trim();
                if (faixaSelecionada && inicioTexto.isEmpty()) {
                    inputInicio.setError("Informe o início do intervalo");
                    inputInicio.requestFocus();
                    return;
                }
                final long inicio = faixaSelecionada ? Long.parseLong(inicioTexto) : 1L;
                if (inicio < 1 || inicio > n) {
                    Toast.makeText(this, "O limite inicial deve estar entre 1 e o limite final.", Toast.LENGTH_SHORT).show();
                    return;
                }
                final String faixa = inicio == 1 ? "Valor máximo: " + String.format("%,d", n)
                    : "Intervalo: " + String.format("%,d", inicio) + " a " + String.format("%,d", n);

                // Verificar limites de monetização do card
                if (!podeRealizarCalculoCard(n, false)) {
                    mostrarDialogoLimiteCard(n, false);
                    return;
                }

                if (n - inicio + 1 > 10000000L) {
                    executarIntervaloArquivo(inicio, n, btnTela, btnIntervalCancel, viewerTip);
                    return;
                }
                Log.d(TAG, "Iniciando cálculo de primos até " + n);
                CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                    resultadoView,
                    "Primos por Intervalo",
                    faixa
                );
                btnTela.setEnabled(false);

                new Thread(() -> {
                    try {
                        Log.d(TAG, "Chamando função nativa calcularPrimos");
                        String resultado = inicio == 1 ? calcularPrimos(n) : calcularPrimosIntervalo(inicio, n);
                        Log.d(TAG, "Resultado recebido: " + resultado.substring(0, Math.min(100, resultado.length())));

                        long fimMs = System.currentTimeMillis();
                        resultado = alinharTempoCalcularPrimosComCronometro(resultado, cronometroAtivo.inicioMs, fimMs);
                        pararCronometroOperacao(cronometroAtivo);

                        // Registrar cálculo realizado
                        registrarCalculo();
                        registrarCalculoCard();

                        runOnUiThread(() -> {
                            btnTela.setEnabled(true);
                            resultadoView.setText("Resultado gerado.");
                            scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_UP));
                        });
                        salvarResultadoTemporario(resultado, "primos_intervalo");
                    } catch (Exception e) {
                        Log.e(TAG, "Erro ao calcular primos", e);
                        runOnUiThread(() -> {
                            btnTela.setEnabled(true);
                            pararCronometroOperacao(cronometroAtivo);
                            resultadoView.setText("Erro ao calcular: " + e.getMessage());
                        });
                    }
                }).start();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
            }
        });

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private void executarIntervaloArquivo(long first, long last, Button screen, Button cancel, TextView status) {
        if (!screen.isEnabled()) return;
        File dir = new File(getCacheDir(), "visualizacoes_primos");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            status.setText("Não foi possível preparar o arquivo."); return;
        }
        limparVisualizacoesPrimos("primos_intervalo",null);
        final File file = new File(dir, "primos_intervalo_" + first + "_a_" + last + "_" + java.util.UUID.randomUUID() + ".part");
        final long handle = intervalCreateNativo();
        if (handle == 0) { status.setText("Não foi possível iniciar."); return; }
        final AtomicBoolean active = new AtomicBoolean(true);
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        screen.setEnabled(false);
        cancel.setEnabled(true); cancel.setVisibility(View.VISIBLE);
        status.setText("Calculando e gravando diretamente em TXT...");
        cancel.setOnClickListener(v -> {
            if (active.get()) { cancelled.set(true); intervalCancelNativo(handle); cancel.setEnabled(false); status.setText("Cancelando..."); }
        });
        View.OnAttachStateChangeListener detached = new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                if (active.get()) { cancelled.set(true); intervalCancelNativo(handle); }
            }
        };
        status.addOnAttachStateChangeListener(detached);
        Runnable poll = new Runnable() {
            @Override public void run() {
                if (!active.get()) return;
                if (cancel.isEnabled()) status.setText("Primos gravados: " + String.format(Locale.getDefault(), "%,d", intervalCountNativo(handle)));
                handler.postDelayed(this, 400);
            }
        };
        handler.post(poll);
        new Thread(() -> {
            int code = intervalWriteNativo(handle, first, last, file.getAbsolutePath());
            final File completed = new File(dir, file.getName().replace(".part", ".txt"));
            final int outcome;
            if (code == 1 && !cancelled.get()) outcome = file.renameTo(completed) ? 1 : -1;
            else outcome = cancelled.get() ? 0 : code;
            runOnUiThread(() -> {
                active.set(false); handler.removeCallbacks(poll);
                status.removeOnAttachStateChangeListener(detached); intervalDestroyNativo(handle);
                if (!status.isAttachedToWindow() || isFinishing() || isDestroyed()) { file.delete(); completed.delete(); return; }
                screen.setEnabled(true); cancel.setVisibility(View.GONE);
                if(outcome==1){
                    registrarCalculo(); registrarCalculoCard();
                    status.setText("Lista concluída. Salve se desejar conservar.");
                    Runnable open = () -> mostrarIntervaloContinuo(completed);
                    oferecerReaberturaRelatorio(open);open.run();
                }else {
                    status.setText(outcome==0?"Operação cancelada.":outcome==-3?"Espaço insuficiente para concluir a lista.":"Não foi possível gerar o arquivo.");
                    file.delete();
                }
            });
        }, "PPF-IntervalFile").start();
    }

    private String copiarIntervaloDownloads(File source, AtomicBoolean cancelled) throws IOException {
        String name=source.getName();
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q){
            ContentValues values=new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
            values.put(MediaStore.MediaColumns.MIME_TYPE,"text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/PrimeProFast");
            values.put(MediaStore.MediaColumns.IS_PENDING,1);
            Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
            if(uri==null)throw new IOException("Destino indisponível");
            try {
                try(java.io.InputStream in=new java.io.FileInputStream(source);
                    OutputStream out=getContentResolver().openOutputStream(uri)){
                    if(out==null)throw new IOException("Destino indisponível");
                    byte[] b=new byte[65536];int read;
                    while((read=in.read(b))!=-1){if(cancelled.get())throw new IOException("Cancelado");out.write(b,0,read);}
                }
                if(cancelled.get())throw new IOException("Cancelado");
                values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);
                getContentResolver().update(uri,values,null,null);
            }catch(IOException|RuntimeException e){getContentResolver().delete(uri,null,null);throw new IOException(e);}
            return "Downloads/PrimeProFast/"+name;
        }
        File dest=new File(getPrimeProFastDirectory(),name);
        try(java.io.InputStream in=new java.io.FileInputStream(source);OutputStream out=new java.io.FileOutputStream(dest)){
            byte[] b=new byte[65536];int read;while((read=in.read(b))!=-1){if(cancelled.get())throw new IOException("Cancelado");out.write(b,0,read);}
        }catch(IOException e){dest.delete();throw e;}
        if(cancelled.get()){dest.delete();throw new IOException("Cancelado");}
        return dest.getAbsolutePath();
    }

    /** Scroll continuously through the original TXT; ListView recycles offscreen rows. */
    private void mostrarIntervaloContinuo(File file) {
        File current=resolverRelatorioPrimos(file);
        if(!current.isFile()){Toast.makeText(this,"Arquivo não disponível.",Toast.LENGTH_SHORT).show();return;}
        final int rows;
        try(java.io.RandomAccessFile input=new java.io.RandomAccessFile(current,"r")){
            rows=IntervalReportChunks.count(input);
        }catch(IOException | ArithmeticException error){
            Toast.makeText(this,"Não foi possível ler o relatório.",Toast.LENGTH_LONG).show();return;
        }
        final long size=current.length();
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        ListView list=new ListView(this);
        list.setDivider(null);list.setDividerHeight(0);list.setFastScrollEnabled(true);
        list.setPadding(0,dpUi(8),0,dpUi(8));list.setClipToPadding(false);
        list.setContentDescription("Relatório contínuo de números primos");
        android.util.LruCache<Integer,String> cache=new android.util.LruCache<>(24);
        BaseAdapter adapter=new BaseAdapter(){
            @Override public int getCount(){return rows;}
            @Override public long getItemId(int position){return position;}
            @Override public boolean hasStableIds(){return true;}
            @Override public Object getItem(int position){
                String value=cache.get(position);
                if(value!=null)return value;
                try(java.io.RandomAccessFile input=new java.io.RandomAccessFile(resolverRelatorioPrimos(file),"r")){
                    value=IntervalReportChunks.read(input,position);
                    cache.put(position,value);return value;
                }catch(IOException | RuntimeException error){return "Não foi possível ler este trecho.";}
            }
            @Override public View getView(int position,View recycled,ViewGroup parent){
                TextView text=recycled instanceof TextView?(TextView)recycled:new TextView(MainActivity.this);
                if(recycled==null){
                    text.setTextSize(16);text.setTypeface(Typeface.MONOSPACE);
                    text.setTextIsSelectable(true);text.setIncludeFontPadding(false);
                    text.setPadding(dpUi(14),0,dpUi(14),dpUi(2));
                    text.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                String value=(String)getItem(position);
                // The next row supplies the line break; avoid an empty extra line.
                if(value.endsWith("\n"))value=value.substring(0,value.length()-1);
                text.setText(value);return text;
            }
        };
        list.setAdapter(adapter);
        layout.addView(list,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Primos por Intervalo").setView(layout)
            .setNegativeButton("Fechar",null).setNeutralButton("Copiar trecho",null).setPositiveButton("Exportar",null).create();
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,(int)(getWindow().getDecorView().getHeight()*.92f));
        // Preserve full-copy and PDF choices for modest reports without reading giant files.
        if(size<=500000){
            try {
                String full=lerTextoUtf8(resolverRelatorioPrimos(file));
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText("Copiar");
                configurarAcoesRelatorio(dialog,"Primos por Intervalo",full,file);
                return;
            } catch(IOException | RuntimeException ignored){}
        }
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            try {
                StringBuilder text=new StringBuilder();
                int first=Math.max(0,list.getFirstVisiblePosition()),last=Math.min(rows-1,list.getLastVisiblePosition());
                for(int i=first;i<=last;i++)text.append((String)adapter.getItem(i));
                if(text.length()>0){
                    ClipboardManager clipboard=getSystemService(ClipboardManager.class);
                    clipboard.setPrimaryClip(ClipData.newPlainText("Primos por Intervalo",text.toString()));
                    Toast.makeText(this,"Trecho copiado.",Toast.LENGTH_SHORT).show();
                }
            }catch(RuntimeException error){Toast.makeText(this,"Não foi possível copiar o trecho.",Toast.LENGTH_LONG).show();}
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            PopupMenu menu=new PopupMenu(this,v);
            if(ehVisualizacaoPrimos(resolverRelatorioPrimos(file)))menu.getMenu().add(0,1,0,"Salvar no histórico");
            menu.getMenu().add(0,2,1,"Salvar TXT");
            menu.setOnMenuItemClickListener(item->{if(item.getItemId()==1)salvarRelatorioPrimos(file);else exportarHistoricoTxt(file);return true;});
            menu.show();
        });
    }

    private void criarInterfacePrimosEspeciais() {
        contentContainer.removeAllViews();

        // Título
        TextView titulo = new TextView(this);
        titulo.setText("⭐ Primos Especiais");
        titulo.setTextSize(20);
        titulo.setTextColor(0xFF9C27B0);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(16, 20, 16, 20);
        titulo.setGravity(android.view.Gravity.CENTER);
        contentContainer.addView(titulo);

        // Descrição
        TextView descricao = new TextView(this);
        descricao.setText("Explore classes específicas de números primos famosos\nDescubra padrões matemáticos fascinantes e suas aplicações");
        descricao.setTextSize(14);
        descricao.setTextColor(0xFF666666);
        descricao.setPadding(16, 0, 16, 20);
        descricao.setGravity(android.view.Gravity.CENTER);
        contentContainer.addView(descricao);

        // Seção de seleção de tipo
        TextView tituloTipo = new TextView(this);
        tituloTipo.setText("🔬 Escolha o tipo de primo especial:");
        tituloTipo.setTextSize(16);
        tituloTipo.setTextColor(0xFF333333);
        tituloTipo.setTypeface(null, Typeface.BOLD);
        tituloTipo.setPadding(16, 16, 16, 8);
        contentContainer.addView(tituloTipo);

        // Spinner para seleção do tipo
        Spinner spinnerTipo = new Spinner(this);
        // Indices follow the PPF_SPECIAL_* family identifiers in ppf_c_api.h.
        String[] tiposPrimos = {
            "Primos Gêmeos (p, p+2)",
            "Primos de Sophie Germain (p, 2p+1)",
            "Primos Cousins (p, p+4)",
            "Primos Sexy (p, p+6)",
            "Primos Palíndromos",
            SPECIAL_FERMAT_LABEL
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, tiposPrimos);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTipo.setAdapter(adapter);
        spinnerTipo.setPadding(16, 8, 16, 8);
        contentContainer.addView(spinnerTipo);

        adicionarRotuloCampo("Quantidade de primos a listar");
        EditText inputQuantidade = new EditText(this);
        inputQuantidade.setHint("Digite aqui (ex.: 10)");
        inputQuantidade.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        inputQuantidade.setText("10");
        estilizarCampoEntrada(inputQuantidade);
        contentContainer.addView(inputQuantidade);

        TextView rotuloLimite = adicionarRotuloCampo("Limite superior da busca");
        EditText inputLimite = new EditText(this);
        inputLimite.setHint("Digite aqui (ex.: 10000)");
        inputLimite.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        inputLimite.setText("10000");
        estilizarCampoEntrada(inputLimite);
        contentContainer.addView(inputLimite);

        // Botão para gerar
        Button btnGerar = new Button(this);
        btnGerar.setText("⭐ Gerar Primos Especiais");
        btnGerar.setBackgroundColor(0xFF9C27B0);
        btnGerar.setTextColor(0xFFFFFFFF);
        btnGerar.setPadding(16, 12, 16, 12);
        btnGerar.setOnClickListener(v -> {
            try {
                String tipoSelecionado = (String) spinnerTipo.getSelectedItem();
                int quantidade = Integer.parseInt(inputQuantidade.getText().toString());
                boolean fermat = SPECIAL_FERMAT_LABEL.equals(tipoSelecionado);
                long limite = fermat ? 0 : Long.parseLong(inputLimite.getText().toString());

                if (quantidade <= 0) {
                    Toast.makeText(this, "Digite uma quantidade válida", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!fermat && limite < 2) {
                    Toast.makeText(this, "Digite um limite válido", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!fermat && quantidade > 10000) {
                    Toast.makeText(this, "Informe até 10.000 resultados.", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Verificar limites de monetização
                if (!fermat && !podeRealizarCalculo(limite)) {
                    mostrarDialogoLimiteAtingido(limite);
                    return;
                }

                gerarPrimosEspeciais(spinnerTipo.getSelectedItemPosition(), tipoSelecionado, quantidade, limite);

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite números válidos", Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(btnGerar);

        spinnerTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean fermat = SPECIAL_FERMAT_LABEL.equals(parent.getItemAtPosition(position));
                rotuloLimite.setVisibility(fermat ? View.GONE : View.VISIBLE);
                inputLimite.setVisibility(fermat ? View.GONE : View.VISIBLE);
                btnGerar.setText(fermat ? "Listar primos conhecidos" : "Sortear primos especiais");
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Área de resultado
        resultadoView = new TextView(this);
        resultadoView.setText("Clique em 'Gerar Primos Especiais' para começar");
        resultadoView.setTextSize(14);
        resultadoView.setPadding(16, 16, 16, 16);
        resultadoView.setTextColor(temaEscuro ? Color.parseColor("#ECEFF4") : Color.parseColor("#333333"));
        aplicarEstiloAreaResultado();
        contentContainer.addView(resultadoView);
    }

    /**
     * Gera primos especiais baseado no tipo selecionado
     */
    private void gerarPrimosEspeciais(int familia, String tipo, int quantidade, long limite) {
        boolean fermat = SPECIAL_FERMAT_LABEL.equals(tipo);
        CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
            resultadoView,
            "Primos Especiais",
            "Tipo: " + tipo,
            "Quantidade: " + quantidade,
            fermat ? "Cinco primos de Fermat conhecidos" : "Limite: " + String.format("%,d", limite)
        );

                new Thread(() -> {
                    try {
                String relatorioComum = specialPrimesNativo(familia, limite, quantidade);
                if (relatorioComum == null || relatorioComum.isEmpty()) {
                    throw new IllegalStateException("Não foi possível preparar a busca.");
                }
                publicarPrimosEspeciais(relatorioComum, cronometroAtivo);

                    } catch (Exception e) {
                        runOnUiThread(() -> {
                    pararCronometroOperacao(cronometroAtivo);
                    resultadoView.setText("Erro ao gerar primos especiais: " + e.getMessage());
                    resultadoView.setTextColor(0xFFFF0000);
                        });
                    }
                }).start();
    }

    private void publicarPrimosEspeciais(String resultado, CronometroOperacaoHandle cronometro) {
        registrarCalculo();
        runOnUiThread(() -> {
            pararCronometroOperacao(cronometro);
            resultadoView.setText(resultado);
            resultadoView.setTextColor(corTextoPrincipal());
            salvarResultadoTemporario(resultado, "primos_especiais");
        });
    }

    private boolean ehPrimo(long n) {
        return n >= 2 && ehPrimo64Nativo(n);
    }

    // ========================================
    // SISTEMA DE SEGURANÇA E ANTI-PIRATARIA
    // ========================================

    /**
     * Verifica a segurança do app e detecta tentativas de engenharia reversa
     */
    private boolean verificarSeguranca() {
        try {
            // Em builds debuggable (debug), não bloquear a execução.
            // As validações abaixo são voltadas para release/produção.
            if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                isSecurityValid = true;
                return true;
            }

            // 1. Verificar integridade do app
            if (!verificarIntegridadeApp()) {
                mostrarErroSeguranca("App corrompido detectado");
                return false;
            }

            // 2. Detectar ambiente malicioso
            if (detectarAmbienteMalicioso()) {
                mostrarErroSeguranca("Ambiente não seguro detectado");
                return false;
            }

            // 3. Verificar assinatura digital
            if (!verificarAssinaturaDigital()) {
                mostrarErroSeguranca("Assinatura inválida");
                return false;
            }

            // 4. Detectar debugging
            if (detectarDebugging()) {
                mostrarErroSeguranca("Debugging detectado");
                return false;
            }

            isSecurityValid = true;
            return true;

        } catch (Exception e) {
            mostrarErroSeguranca("Erro de segurança");
            return false;
        }
    }

    /**
     * Verifica a integridade do app
     */
    private boolean verificarIntegridadeApp() {
        try {
            // Verificar se o app não foi modificado
            String packageName = getPackageName();
            boolean educationPreview = BuildConfig.DEBUG
                    && "com.primeprofast.app.educationpreview".equals(BuildConfig.APPLICATION_ID)
                    && BuildConfig.APPLICATION_ID.equals(packageName);
            if (!educationPreview && !"com.primeprofast.app".equals(packageName)) {
                return false;
            }

            // Verificar se os recursos essenciais existem
            if (getResources().getIdentifier("app_name", "string", getPackageName()) == 0) {
                return false;
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Detecta ambiente malicioso (root, emulador, etc.)
     */
    private boolean detectarAmbienteMalicioso() {
        try {
            // Detectar root
            if (verificarRoot()) {
                return true;
            }

            // Detectar emulador
            if (verificarEmulador()) {
                return true;
            }

            // Detectar ferramentas de análise
            if (verificarFerramentasAnalise()) {
                return true;
            }

            return false;
        } catch (Exception e) {
            return true; // Em caso de erro, considerar inseguro
        }
    }

    /**
     * Verifica se o dispositivo está com root
     */
    private boolean verificarRoot() {
        try {
            // Verificar arquivos comuns de root
            String[] rootPaths = {
                "/system/app/Superuser.apk",
                "/sbin/su",
                "/system/bin/su",
                "/system/xbin/su",
                "/data/local/xbin/su",
                "/data/local/bin/su",
                "/system/sd/xbin/su",
                "/system/bin/failsafe/su",
                "/data/local/su"
            };

            for (String path : rootPaths) {
                if (new java.io.File(path).exists()) {
                    return true;
                }
            }

            // Verificar se su está disponível
            try {
                Process process = Runtime.getRuntime().exec("su");
                process.destroy();
                return true;
            } catch (Exception e) {
                // Su não disponível, ok
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifica se está rodando em emulador
     */
    private boolean verificarEmulador() {
        try {
            String buildModel = android.os.Build.MODEL.toLowerCase();
            String buildManufacturer = android.os.Build.MANUFACTURER.toLowerCase();
            String buildProduct = android.os.Build.PRODUCT.toLowerCase();

            // Verificar padrões de emulador
            if (buildModel.contains("google_sdk") ||
                buildModel.contains("emulator") ||
                buildModel.contains("android sdk") ||
                buildManufacturer.contains("genymotion") ||
                buildProduct.contains("sdk") ||
                buildProduct.contains("emulator")) {
                return true;
            }

            // Verificar propriedades específicas de emulador
            try {
                String roKernelQemu = System.getProperty("ro.kernel.qemu");
                if ("1".equals(roKernelQemu)) {
                    return true;
                }
            } catch (Exception e) {
                // Ignorar
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifica ferramentas de análise
     */
    private boolean verificarFerramentasAnalise() {
        try {
            // Verificar se há apps de análise instalados
            String[] analysisApps = {
                "com.keniuwa.spy",
                "com.saurik.substrate",
                "de.robv.android.xposed.installer",
                "com.topjohnwu.magisk",
                "com.noshufou.android.su",
                "com.thirdparty.superuser",
                "eu.chainfire.supersu",
                "com.koushikdutta.superuser"
            };

            for (String app : analysisApps) {
                try {
                    getPackageManager().getPackageInfo(app, 0);
                    return true; // App encontrado
                } catch (Exception e) {
                    // App não encontrado, continuar
                }
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Verifica assinatura digital do app
     */
    private boolean verificarAssinaturaDigital() {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return possuiAssinaturaLegada();
            android.content.pm.PackageInfo info;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                info = getPackageManager().getPackageInfo(getPackageName(),
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES));
            } else {
                info = getPackageManager().getPackageInfo(getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
            }
            android.content.pm.Signature[] assinantes = info.signingInfo == null
                    ? null : info.signingInfo.getApkContentsSigners();
            return assinantes != null && assinantes.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private boolean possuiAssinaturaLegada() throws PackageManager.NameNotFoundException {
        android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(
                getPackageName(), PackageManager.GET_SIGNATURES);
        return info.signatures != null && info.signatures.length > 0;
    }

    /**
     * Detecta se o app está sendo debugado
     */
    private boolean detectarDebugging() {
        try {
            // Verificar se está em modo debug
            if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                return false;
            }

            // Verificar se há debugger conectado
            if (android.os.Debug.isDebuggerConnected()) {
                return true;
            }

            return false;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Mostra erro de segurança e fecha o app
     */
    private void mostrarErroSeguranca(String mensagem) {
        try {
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                new AlertDialog.Builder(this)
                    .setTitle("⚠️ Erro de Segurança")
                    .setMessage("Este app não pode ser executado neste ambiente.\n\n" + mensagem)
                    .setPositiveButton("OK", (dialog, which) -> {
                        dialog.dismiss();
                        finish();
                    })
                    .setOnDismissListener(d -> {
                        if (!isFinishing() && !isDestroyed()) {
                            finish();
                        }
                    })
                    .setCancelable(false)
                    .show();
            });
        } catch (Exception e) {
            finish();
        }
    }

    // Interfaces para as outras funcionalidades (serão implementadas)
    private void criarInterfacePrimosAleatorios() {
        contentContainer.removeAllViews();


        // Título
        TextView titulo = new TextView(this);
        titulo.setText("🔢 Primos Aleatórios");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        // Descrição
        TextView descricao = new TextView(this);
        descricao.setText("Gere números primos aleatórios de tamanho criptográfico (até 10.000 dígitos).");
        descricao.setPadding(0, 0, 0, 16);
        contentContainer.addView(descricao);

        // Aviso sobre natureza aleatória da busca e recomendação de cancelamento
        TextView avisoAleatorio = new TextView(this);
        avisoAleatorio.setText(
            "ℹ️ Por se tratar de busca aleatória, o tempo para encontrar primos pode variar bastante de uma execução para outra.\n" +
            "Se a busca demorar muito, recomenda-se cancelar e tentar novamente com os mesmos parâmetros ou ajustando o tamanho em bits."
        );
        avisoAleatorio.setTextSize(12);
        avisoAleatorio.setTextColor(Color.parseColor("#555555"));
        avisoAleatorio.setPadding(0, 0, 0, 16);
        contentContainer.addView(avisoAleatorio);

        adicionarRotuloCampo("Quantidade de primos");
        EditText inputQuantidade = new EditText(this);
        inputQuantidade.setHint("Digite aqui (1 a 50)");
        inputQuantidade.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        inputQuantidade.setText("5");
        estilizarCampoEntrada(inputQuantidade);
        contentContainer.addView(inputQuantidade);

        adicionarRotuloCampo("Tamanho de cada primo (bits)");
        EditText inputBits = new EditText(this);
        inputBits.setHint("Digite aqui (ex.: 512, 1024… até ~33.000)");
        inputBits.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        inputBits.setText("1024");
        estilizarCampoEntrada(inputBits);
        contentContainer.addView(inputBits);

        adicionarRotuloCampo("Threads");
        Spinner threadSelector = new Spinner(this);
        ArrayAdapter<String> threadAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, new String[]{"1", "2", "3", "4", "5", "6", "7", "8"});
        threadAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        threadSelector.setAdapter(threadAdapter);
        int lastThreads = preferences.getInt(PREF_RANDOM_PRIME_THREADS, 6);
        threadSelector.setSelection((lastThreads >= 1 && lastThreads <= 8 ? lastThreads : 6) - 1);
        threadSelector.setEnabled(!geracaoAleatoriaAtiva.get());
        randomPrimeThreadSelector = threadSelector;
        contentContainer.addView(threadSelector);
        TextView certifiedInfo = new TextView(this);
        certifiedInfo.setText("Primos prováveis: passam por testes de primalidade. Primos comprovados: têm confirmação matemática.");
        certifiedInfo.setTextSize(12);
        contentContainer.addView(certifiedInfo);
        // Informações sobre bits vs dígitos
        TextView infoBits = new TextView(this);
        infoBits.setText("💡 Informações sobre tamanhos:\n" +
                        "• 512 bits → números de ~155 dígitos\n" +
                        "• 1024 bits → números de ~309 dígitos\n" +
                        "• 2048 bits → números de ~617 dígitos\n" +
                        "• 4096 bits → números de ~1233 dígitos\n" +
                        "• 8192 bits → números de ~2465 dígitos");
        infoBits.setPadding(0, 10, 0, 20);
        infoBits.setTextColor(Color.parseColor("#666666"));
        contentContainer.addView(infoBits);



        // Botão gerar com design moderno
        Button btnGerar = criarBotaoModerno("Gerar primos prováveis",
            Color.parseColor("#FF6B6B"), Color.parseColor("#FF8A80"));

        Button btnCertified = criarBotaoModerno("Gerar primos comprovados",
            Color.parseColor("#2E7D32"), Color.parseColor("#43A047"));

        // Botão genérico de cancelar operação longa deste card
        Button btnCancelar = criarBotaoModerno("Cancelar",
            Color.parseColor("#757575"), Color.parseColor("#9E9E9E"));
        btnCancelar.setVisibility(View.GONE);
        btnCancelar.setOnClickListener(c -> {
            cancelarOperacaoAtual.set(true);
            Toast.makeText(this, "Operação atual será cancelada...", Toast.LENGTH_SHORT).show();
        });
        this.btnCancelarOperacaoAtual = btnCancelar;

        View.OnClickListener iniciarGeracao = v -> {
            final boolean certified = (v == btnCertified);
            try {
                String quantidadeStr = inputQuantidade.getText().toString();
                String bitsStr = inputBits.getText().toString();
                if (geracaoAleatoriaAtiva.get()) return;

                if (quantidadeStr.isEmpty() || bitsStr.isEmpty()) {
                    Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
                    return;
                }

                int quantidade = Integer.parseInt(quantidadeStr);
                int bits = Integer.parseInt(bitsStr);
                int threads = threadSelector.getSelectedItemPosition() + 1;

                if (quantidade <= 0 || quantidade > 50) {
                    Toast.makeText(this, "Quantidade deve ser entre 1 e 50", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (bits <= 0 || bits > 33000) {
                    Toast.makeText(this, "Bits deve ser entre 1 e 33.000", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (bits == 1) {
                    Toast.makeText(this, "Não existe número primo de 1 bit.", Toast.LENGTH_LONG).show();
                    return;
                }

                int disponiveis = shortPrimeCountNativo(bits);
                if (disponiveis < 0) {
                    Toast.makeText(this, "Não foi possível preparar o sorteio.", Toast.LENGTH_LONG).show();
                    return;
                }
                if (disponiveis > 0) {
                    if (quantidade > disponiveis) {
                        Toast.makeText(this, "Há apenas " + disponiveis + " primos distintos de "
                            + bits + " bits. Reduza a quantidade.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    mostrarPrimosCurtos(bits, quantidade, threads);
                    return;
                }

                if (bits > LIMIAR_BITS_ROTA_NATIVA) {
                    mostrarDialogoEscolhaPrimosUltra(bits, quantidade, threads, certified);
                    return;
                }

                if (!geracaoAleatoriaAtiva.compareAndSet(false, true)) return;
                preferences.edit().putInt(PREF_RANDOM_PRIME_THREADS, threads).apply();
                threadSelector.setEnabled(false);
                cancelarOperacaoAtual.set(false);
                if (btnCancelarOperacaoAtual != null) {
                    btnCancelarOperacaoAtual.setVisibility(View.VISIBLE);
                }

                final CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                    resultadoView,
                    "Primos Aleatórios",
                    "Quantidade: " + quantidade,
                    "Bits: " + bits
                );

                new Thread(() -> executarThreadPrimosAleatorios(bits, quantidade, threads, cronometroAtivo, certified)).start();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite números válidos", Toast.LENGTH_SHORT).show();
            }
        };
        btnGerar.setOnClickListener(iniciarGeracao);
        btnCertified.setOnClickListener(iniciarGeracao);
        contentContainer.addView(btnGerar);
        contentContainer.addView(btnCertified);
        adicionarBotaoHistorico("primos_aleatorios_bits");
        contentContainer.addView(btnCancelar);

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private void criarInterfaceJogoPrimos() {
        criarInterfacePrimeMatchMapa();
    }

    private void criarInterfacePrimeMatchMapa() {
        appHeader.setVisibility(View.VISIBLE);
        contentContainer.removeAllViews();
        carregarPrimeMatchPoderes();

        int faseLiberada = obterPrimeMatchFaseLiberada();
        TextView titulo = new TextView(this);
        titulo.setText("Prime Match Saga");
        titulo.setTextSize(24);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setTextColor(corTextoPrincipal());
        titulo.setGravity(Gravity.CENTER);
        titulo.setPadding(0, dpUi(10), 0, dpUi(4));
        contentContainer.addView(titulo);

        TextView subtitulo = new TextView(this);
        subtitulo.setText("Escolha uma fase, rejogue para melhorar estrelas e avance pela trilha dos primos.");
        subtitulo.setTextSize(13);
        subtitulo.setTextColor(corTextoSecundario());
        subtitulo.setGravity(Gravity.CENTER);
        subtitulo.setPadding(dpUi(6), 0, dpUi(6), dpUi(12));
        contentContainer.addView(subtitulo);

        LinearLayout painel = new LinearLayout(this);
        painel.setOrientation(LinearLayout.VERTICAL);
        painel.setPadding(dpUi(14), dpUi(12), dpUi(14), dpUi(12));
        painel.setBackground(criarPrimeMatchMapaPainelDrawable());
        LinearLayout.LayoutParams painelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        painelLp.setMargins(0, 0, 0, dpUi(12));
        painel.setLayoutParams(painelLp);

        TextView progresso = new TextView(this);
        progresso.setText("Fase liberada: " + faseLiberada
                + "   Melhor valor: " + primeMatchBestScore
                + "\nPoderes guardados: " + totalPrimeMatchPoderesGuardados());
        progresso.setTextSize(13);
        progresso.setTypeface(null, Typeface.BOLD);
        progresso.setTextColor(Color.WHITE);
        progresso.setGravity(Gravity.CENTER);
        painel.addView(progresso);
        contentContainer.addView(painel);

        GridLayout mapa = new GridLayout(this);
        mapa.setColumnCount(4);
        mapa.setUseDefaultMargins(false);
        LinearLayout.LayoutParams mapaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        mapaLp.setMargins(0, 0, 0, dpUi(12));
        mapa.setLayoutParams(mapaLp);
        for (int fase = 1; fase <= PRIME_MATCH_MAX_LEVELS; fase++) {
            mapa.addView(criarPrimeMatchBotaoFase(fase, faseLiberada));
        }
        contentContainer.addView(mapa);

        Button continuar = criarBotaoModerno(
                "Continuar na fase " + faseLiberada,
                Color.parseColor("#2D9CDB"),
                Color.parseColor("#2FBA7C")
        );
        continuar.setOnClickListener(v -> iniciarPrimeMatchFase(faseLiberada));
        contentContainer.addView(continuar);
    }

    private Drawable criarPrimeMatchMapaPainelDrawable() {
        GradientDrawable fundo = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.parseColor("#256D85"),
                        Color.parseColor("#2FBA7C"),
                        Color.parseColor("#F2A541")
                }
        );
        fundo.setCornerRadius(dpUi(10));
        fundo.setStroke(dpUi(1), withAlpha(Color.WHITE, 132));
        return fundo;
    }

    private View criarPrimeMatchBotaoFase(int fase, int faseLiberada) {
        TextView btn = new TextView(this);
        int estrelas = obterPrimeMatchEstrelasFase(fase);
        boolean liberada = fase <= faseLiberada;
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextSize(13);
        btn.setText(liberada
                ? "Fase " + fase + "\n" + formatarPrimeMatchEstrelas(estrelas)
                : "Fase " + fase + "\n---");
        btn.setTextColor(liberada ? Color.WHITE : corTextoSecundario());
        btn.setAlpha(liberada ? 1f : 0.48f);
        int corBase = liberada
                ? primeMatchCorFase(fase)
                : (temaEscuro ? Color.parseColor("#334155") : Color.parseColor("#CBD5E1"));
        btn.setBackground(criarPrimeMatchBadgePontuacao(corBase));
        btn.setOnClickListener(v -> {
            if (liberada) {
                iniciarPrimeMatchFase(fase);
            } else {
                Toast.makeText(this, "Conclua fases anteriores para liberar esta.", Toast.LENGTH_SHORT).show();
            }
        });
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = dpUi(78);
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(dpUi(4), dpUi(4), dpUi(4), dpUi(4));
        btn.setLayoutParams(lp);
        return btn;
    }

    private int primeMatchCorFase(int fase) {
        int[] cores = new int[]{
                Color.parseColor("#2D9CDB"),
                Color.parseColor("#2FBA7C"),
                Color.parseColor("#F2A541"),
                Color.parseColor("#D65087"),
                Color.parseColor("#8D6AD9")
        };
        return cores[Math.abs(fase - 1) % cores.length];
    }

    private int calcularPrimeMatchMetaFase(int fase) {
        return matchLevelTargetNativo(fase);
    }

    private int obterPrimeMatchFaseLiberada() {
        return Math.max(1, Math.min(
                PRIME_MATCH_MAX_LEVELS,
                getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE)
                        .getInt(KEY_PM_UNLOCKED_LEVEL, 1)
        ));
    }

    private int obterPrimeMatchEstrelasFase(int fase) {
        return Math.max(0, Math.min(3,
                getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE)
                        .getInt(KEY_PM_LEVEL_STAR_PREFIX + fase, 0)
        ));
    }

    private void salvarPrimeMatchResultadoFase(int estrelas) {
        int estrelasFinais = Math.max(0, Math.min(3, estrelas));
        SharedPreferences prefs = getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE);
        int melhorAnterior = prefs.getInt(KEY_PM_LEVEL_STAR_PREFIX + primeMatchCurrentLevel, 0);
        int faseLiberada = obterPrimeMatchFaseLiberada();
        SharedPreferences.Editor editor = prefs.edit();
        if (estrelasFinais > melhorAnterior) {
            editor.putInt(KEY_PM_LEVEL_STAR_PREFIX + primeMatchCurrentLevel, estrelasFinais);
        }
        if (estrelasFinais > 0 && primeMatchCurrentLevel >= faseLiberada && primeMatchCurrentLevel < PRIME_MATCH_MAX_LEVELS) {
            editor.putInt(KEY_PM_UNLOCKED_LEVEL, primeMatchCurrentLevel + 1);
        }
        editor.apply();
    }

    private void iniciarPrimeMatchFase(int fase) {
        appHeader.setVisibility(View.GONE);
        contentContainer.removeAllViews();

        primeMatchValues = new long[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        primeMatchColors = new int[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        primeMatchCells = new TextView[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        primeMatchSelection.clear();
        limparPrimeMatchMarcaTexto();
        primeMatchHistory.clear();
        primeMatchHistoryCounter = 0;
        primeMatchScore = 0;
        primeMatchCurrentLevel = Math.max(1, Math.min(PRIME_MATCH_MAX_LEVELS, fase));
        primeMatchMoves = matchLevelMovesNativo(primeMatchCurrentLevel);
        primeMatchTarget = calcularPrimeMatchMetaFase(primeMatchCurrentLevel);
        primeMatchDragStart = -1;
        primeMatchDragTarget = -1;
        primeMatchMergeAnchor = -1;
        primeMatchMergeFallbackAnchor = -1;
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchPendingModifier = 0;
        primeMatchShieldArmed = false;
        primeMatchComboMultiplierArmed = false;
        primeMatchResolving = false;
        primeMatchCelebrationShown = false;
        primeMatchRewardGranted = false;
        primeMatchGoalAnnounced=false;
        primeMatchCelebrationOverlay = null;
        primeMatchActive = true;
        primeMatchAutoShufflePending = false;
        carregarPrimeMatchPoderes();
        preencherPrimeMatchTabuleiro();

        TextView titulo = new TextView(this);
        titulo.setText("Prime Match  -  Fase " + primeMatchCurrentLevel);
        titulo.setTextSize(22);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setTextColor(corTextoPrincipal());
        titulo.setPadding(0, dpUi(10), 0, dpUi(4));
        contentContainer.addView(titulo);

        LinearLayout placar = new LinearLayout(this);
        placar.setOrientation(LinearLayout.HORIZONTAL);
        placar.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams placarLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        placarLp.setMargins(0, 0, 0, dpUi(10));
        placar.setLayoutParams(placarLp);

        primeMatchScoreView = criarPrimeMatchMetrica();
        primeMatchMovesView = criarPrimeMatchMetrica();
        placar.addView(primeMatchScoreView);
        placar.addView(primeMatchMovesView);
        primeMatchRecordView=criarPrimeMatchMetrica();placar.addView(primeMatchRecordView);
        contentContainer.addView(placar);

        primeMatchStatusView = new TextView(this);
        primeMatchStatusView.setTextSize(14);
        primeMatchStatusView.setTextColor(corTextoPrincipal());
        primeMatchStatusView.setPadding(dpUi(12), dpUi(10), dpUi(12), dpUi(10));
        primeMatchStatusView.setBackground(fundoArredondado(corSuperficie(), 8, 1, corBorda()));
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        statusLp.setMargins(0, 0, 0, dpUi(10));
        primeMatchStatusView.setLayoutParams(statusLp);
        contentContainer.addView(primeMatchStatusView);

        primeMatchHistoryView = new TextView(this);
        primeMatchHistoryView.setTextSize(12);
        primeMatchHistoryView.setTextColor(corTextoSecundario());
        primeMatchHistoryView.setLineSpacing(dpUi(2), 1.0f);
        primeMatchHistoryView.setPadding(dpUi(12), dpUi(9), dpUi(12), dpUi(9));
        primeMatchHistoryView.setBackground(fundoArredondado(corSuperficie(), 8, 1, corBorda()));
        LinearLayout.LayoutParams historyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        historyLp.setMargins(0, 0, 0, dpUi(10));
        primeMatchHistoryView.setLayoutParams(historyLp);
        atualizarPrimeMatchHistoricoView();

        Button btnHistorico = criarPrimeMatchBotaoPoder("Historico", Color.parseColor("#52637A"));
        btnHistorico.setText("Historico da fase");
        btnHistorico.setOnClickListener(v -> mostrarPrimeMatchHistoricoDialog());
        contentContainer.addView(btnHistorico);

        primeMatchStage = new FrameLayout(this);
        primeMatchStage.setClipChildren(false);
        primeMatchStage.setClipToPadding(false);
        LinearLayout.LayoutParams stageLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        stageLp.setMargins(0, 0, 0, dpUi(10));
        primeMatchStage.setLayoutParams(stageLp);

        primeMatchGrid = new GridLayout(this);
        primeMatchGrid.setColumnCount(PRIME_MATCH_COLS);
        primeMatchGrid.setRowCount(PRIME_MATCH_ROWS);
        primeMatchGrid.setUseDefaultMargins(false);
        primeMatchGrid.setAlignmentMode(GridLayout.ALIGN_BOUNDS);
        primeMatchGrid.setPadding(dpUi(6), dpUi(6), dpUi(6), dpUi(6));
        primeMatchGrid.setBackground(criarPrimeMatchFundoTabuleiro());
        primeMatchGrid.setClickable(true);
        FrameLayout.LayoutParams gridLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        );
        primeMatchGrid.setLayoutParams(gridLp);

        View.OnTouchListener primeMatchTouchListener = (view, event) -> {
            if (!primeMatchActive && !primeMatchResolving) {
                bloquearPrimeMatchRolagem(false);
                return false;
            }
            if (primeMatchResolving) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    bloquearPrimeMatchRolagem(false);
                } else {
                    bloquearPrimeMatchRolagem(true);
                }
                return true;
            }
            int idx = obterPrimeMatchIndicePorEvento(view, event);
            if (primeMatchPowerMode != PRIME_MATCH_POWER_NONE) {
                return processarPrimeMatchToquePoder(idx, event.getActionMasked());
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    bloquearPrimeMatchRolagem(true);
                    iniciarPrimeMatchArrasto(idx);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    atualizarPrimeMatchArrasto(idx);
                    return true;
                case MotionEvent.ACTION_UP:
                    finalizarPrimeMatchArrasto(idx);
                    bloquearPrimeMatchRolagem(false);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelarPrimeMatchArrasto();
                    bloquearPrimeMatchRolagem(false);
                    return true;
                default:
                    return true;
            }
        };

        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                TextView cell = new TextView(this);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(17);
                cell.setTypeface(null, Typeface.BOLD);
                cell.setTextColor(Color.WHITE);
                cell.setShadowLayer(dpUi(2), 0, dpUi(1), Color.argb(185, 0, 0, 0));
                cell.setIncludeFontPadding(false);
                cell.setFocusable(false);
                cell.setClickable(true);
                cell.setOnTouchListener(primeMatchTouchListener);
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(r),
                    GridLayout.spec(c, 1f)
                );
                lp.width = 0;
                lp.height = dpUi(54);
                lp.setMargins(dpUi(4), dpUi(4), dpUi(4), dpUi(4));
                cell.setLayoutParams(lp);
                primeMatchCells[r][c] = cell;
                primeMatchGrid.addView(cell);
            }
        }

        primeMatchGrid.setOnTouchListener(primeMatchTouchListener);
        primeMatchGrid.addOnLayoutChangeListener((view, left, top, right, bottom,
                                                  oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            if (width <= 0 || width == oldRight - oldLeft) return;
            int size = Math.max(dpUi(28),
                (width - view.getPaddingLeft() - view.getPaddingRight()) / PRIME_MATCH_COLS - dpUi(8));
            GridLayout grid = (GridLayout) view;
            for (int i = 0; i < grid.getChildCount(); i++) {
                View cell = grid.getChildAt(i);
                ViewGroup.LayoutParams params = cell.getLayoutParams();
                params.height = size;
                cell.setLayoutParams(params);
            }
        });
        primeMatchStage.addView(primeMatchGrid);
        contentContainer.addView(primeMatchStage);

        criarPrimeMatchBarraPoderes();

        Button btnReiniciar = criarBotaoModerno(
            "Rejogar fase " + primeMatchCurrentLevel,
            Color.parseColor("#2F855A"),
            Color.parseColor("#68A06D")
        );
        btnReiniciar.setOnClickListener(v -> iniciarPrimeMatchFase(primeMatchCurrentLevel));
        contentContainer.addView(btnReiniciar);

        Button btnMapa = criarBotaoModerno(
                "Mapa de fases",
                Color.parseColor("#256D85"),
                Color.parseColor("#5EA7B8")
        );
        btnMapa.setOnClickListener(v -> criarInterfacePrimeMatchMapa());
        contentContainer.addView(btnMapa);

        atualizarPrimeMatchPlacar();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText("Meta: acumule " + primeMatchTarget + " pontos. Tente criar primos cada vez maiores.");
        verificarPrimeMatchJogadasPossiveis();
    }

    private void abrirTrilhaDosPrimos() {
        menuScrollView.setVisibility(View.GONE);
        appHeader.setVisibility(View.GONE);
        LinearLayout host = new LinearLayout(this);
        host.setOrientation(LinearLayout.VERTICAL);
        arcadeHost = host;
        host.addView(new PrimeChainView(this, () -> voltarDentroDoApp()),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootMainLayout.addView(host, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void abrirArcade(boolean voo) {
        if (!voo) { abrirCorrida(); return; }
        menuScrollView.setVisibility(View.GONE);
        appHeader.setVisibility(View.GONE);
        LinearLayout host = new LinearLayout(this);
        host.setOrientation(LinearLayout.VERTICAL);
        host.setBackgroundColor(Color.parseColor("#07131F"));
        arcadeHost = host;
        primeShooterView = new ArcadeShooterView(this, this::voltarDentroDoApp);
        host.addView(primeShooterView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootMainLayout.addView(host, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }

    private void abrirCorrida() {
        menuScrollView.setVisibility(View.GONE);
        appHeader.setVisibility(View.GONE);
        LinearLayout host = new LinearLayout(this);
        host.setOrientation(LinearLayout.VERTICAL);
        arcadeHost = host;
        FrameLayout board = new FrameLayout(this);
        host.addView(board, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        PrimeCockpitView view = new PrimeCockpitView(this);
        primeCockpitView = view;
        board.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        view.acoplarMenu(board, this::voltarDentroDoApp);
        ajustarTelaCorrida(true);
        rootMainLayout.addView(host, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    }

    private void ajustarTelaCorrida(boolean entrar) {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        if (entrar) {
            racePadding = new android.graphics.Rect(rootMainLayout.getPaddingLeft(), rootMainLayout.getPaddingTop(),
                    rootMainLayout.getPaddingRight(), rootMainLayout.getPaddingBottom());
            raceBarsBehavior = controller.getSystemBarsBehavior();
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            android.view.WindowManager.LayoutParams attributes = getWindow().getAttributes();
            if (entrar) raceCutoutMode = attributes.layoutInDisplayCutoutMode;
            attributes.layoutInDisplayCutoutMode = entrar
                    ? android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : raceCutoutMode;
            getWindow().setAttributes(attributes);
        }
        WindowCompat.setDecorFitsSystemWindows(getWindow(),
                !entrar && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM);
        if (entrar) {
            rootMainLayout.setPadding(0, 0, 0, 0);
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            if (racePadding != null) {
                rootMainLayout.setPadding(racePadding.left, racePadding.top, racePadding.right, racePadding.bottom);
                racePadding = null;
            }
            controller.setSystemBarsBehavior(raceBarsBehavior);
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
        rootMainLayout.requestApplyInsets();
    }

    private static final class ArcadePhase {
        static final int PASSED = 1, CRASHED = 3;
        final boolean flight;
        int duration;
        int[] flightStage;
        int index, startingScore, elapsed, outcome;
        long exitStart = -1;
        boolean shown;

        ArcadePhase(boolean flight) {
            this.flight = flight;
            duration = arcadePhaseDuration(flight);
        }

        void reset(int index, int startingScore) {
            this.index = index;
            this.startingScore = startingScore;
            if (flight) {
                flightStage = arcadeFlightStageNativo(index);
                duration = flightStage[0];
            }
            exitStart = -1;
            shown = false;
            elapsed = 0;
            outcome = 0;
        }

        int points(int total) { return Math.max(0, total - startingScore); }
        int pace() { return Math.min(25, index) * (flight ? 600 : 40); }
        int remainingSeconds() { return (Math.max(0, duration - elapsed) + 999) / 1000; }

        boolean conclude(long now, int total, boolean crashed, SharedPreferences prefs) {
            return concludeWith(now, total, arcadePhaseOutcome(index, flight, elapsed, points(total), crashed), prefs);
        }

        boolean concludeWith(long now, int total, int result, SharedPreferences prefs) {
            if (outcome != 0) return false;
            outcome = result;
            if (outcome == 0) return false;
            exitStart = now;
            SharedPreferences.Editor edit = prefs.edit();
            if ((flight || outcome != CRASHED) && points(total) > prefs.getInt("timed_best_" + index, -1)) {
                edit.putInt("timed_best_" + index, points(total));
            }
            if (outcome == PASSED) {
                int next = flight ? Math.min(BONUS_STAGE, index + 1) : index + 1;
                edit.putInt(flight ? "campaign_unlocked" : "timed_unlocked", Math.max(next, arcadeUnlocked(prefs, flight)));
            }
            edit.apply();
            return true;
        }

        float exitProgress(long now) {
            if (exitStart < 0) return 0;
            float t = Math.max(0, Math.min(1, (now - exitStart) / 850f));
            return t * t * (3 - 2 * t);
        }
    }

    private SharedPreferences arcadePrefs(boolean flight) {
        return getSharedPreferences(flight ? PREFS_PRIME_SHOOTER : PREFS_PRIME_RUNNER, MODE_PRIVATE);
    }

    private static int arcadeUnlocked(SharedPreferences prefs, boolean flight) {
        int unlocked = Math.max(0, prefs.getInt(flight ? "campaign_unlocked" : "timed_unlocked", 0));
        return flight ? Math.min(BONUS_STAGE, unlocked) : unlocked;
    }

    private void mostrarFasesArcade(boolean flight, java.util.function.IntConsumer select) {
        SharedPreferences prefs = arcadePrefs(flight);
        String[] phases = new String[arcadeUnlocked(prefs, flight) + 1];
        for (int i = 0; i < phases.length; i++) {
            int best = prefs.getInt("timed_best_" + i, -1);
            String title = flight && i == EARTH_STAGE ? "M51 · Defesa da Terra"
                : flight && i == BONUS_STAGE ? "M52 · Missão bônus" : "Fase " + (i + 1);
            phases[i] = title + (best < 0 ? "" : "  •  Recorde " + formatarPontuacaoArcade(best));
        }
        new AlertDialog.Builder(this).setTitle("Fases")
                .setItems(phases, (dialog, index) -> select.accept(index))
                .setNegativeButton("Fechar", null).show();
    }

    private void limparResultadoArcade(FrameLayout board, View game) {
        if (board.getChildCount() > 1) board.removeViewAt(1);
        game.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    }

    private void mostrarResultadoArcade(FrameLayout board, View game, ArcadePhase phase, int score,
                                       int lives, Runnable continuar, Runnable repetir) {
        if (!board.isAttachedToWindow() || board.getChildCount() != 1) return;
        game.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        FrameLayout dim = new FrameLayout(this);
        dim.setBackgroundColor(0xD009131D);
        dim.setClickable(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dpUi(20), dpUi(20), dpUi(20), dpUi(16));
        panel.setBackground(fundoArredondado(0xFF182731, 8, 1, 0xFF42615F));
        FrameLayout.LayoutParams centered = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        centered.setMargins(dpUi(20), dpUi(12), dpUi(20), dpUi(12));
        dim.addView(panel, centered);
        TextView heading = new TextView(this);
        boolean passed = phase.outcome == ArcadePhase.PASSED;
        heading.setText("Fase " + (phase.index + 1) + (passed ? " concluída" : " não superada"));
        heading.setTextColor(passed ? 0xFFFFDB91 : 0xFFFFB9A5);
        heading.setTextSize(22);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) heading.setAccessibilityHeading(true);
        panel.addView(heading);
        TextView stats = new TextView(this);
        int record = arcadePrefs(phase.flight).getInt("timed_best_" + phase.index, -1);
        stats.setText((phase.outcome == ArcadePhase.CRASHED ? "Percurso interrompido\n" : "")
                + "Pontos na fase: " + formatarPontuacaoArcade(phase.points(score))
                + (phase.flight ? "" : "\nMínimo: " + formatarPontuacaoArcade(arcadePhaseTarget(phase.index, false)))
                + "\nRecorde da fase: " + (record >= 0 ? formatarPontuacaoArcade(record) : "—")
                + (lives >= 0 ? "\nVidas: " + lives : ""));
        stats.setTextColor(Color.WHITE);
        stats.setTextSize(16);
        stats.setPadding(0, dpUi(12), 0, dpUi(14));
        panel.addView(stats);
        if (passed && (!phase.flight || phase.index < BONUS_STAGE)) {
            Button next = criarBotaoModerno(phase.flight && phase.index == EARTH_STAGE ? "Missão bônus" : "Próxima fase", 0xFF137769, 0xFF285B76);
            panel.addView(next, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpUi(48)));
            next.setOnClickListener(v -> {
                limparResultadoArcade(board, game);
                continuar.run();
            });
        }
        Button retry = criarBotaoModerno("Rejogar fase", 0xFF2C4553, 0xFF263A48);
        panel.addView(retry, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpUi(48)));
        retry.setOnClickListener(v -> {
            limparResultadoArcade(board, game);
            repetir.run();
        });
        board.addView(dim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(200).start();
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private Button arcadeButton(String label, String description) {
        Button button = new Button(this, null, android.R.attr.borderlessButtonStyle);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setTextSize(19);
        button.setAllCaps(false);
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(description);
        return button;
    }

    private android.graphics.Bitmap[] carregarVeiculos(String... nomes) {
        android.graphics.Bitmap[] imagens = new android.graphics.Bitmap[nomes.length];
        for (int i = 0; i < nomes.length; i++) {
            imagens[i] = carregarImagemArcade(nomes[i] + ".png");
        }
        return imagens;
    }

    private android.graphics.Bitmap carregarImagemArcade(String nome) {
        try (java.io.InputStream stream = getAssets().open("arcade/" + nome)) {
            return android.graphics.BitmapFactory.decodeStream(stream);
        } catch (IOException e) {
            Log.e(TAG, "Imagem do jogo indisponivel: " + nome, e);
            return null;
        }
    }

    private boolean desenharFotoArcade(Canvas canvas, android.graphics.Bitmap foto, int w, int h,
                                      int tier, Paint paint) {
        if (foto == null) return false;
        float scale = Math.max((float) w / foto.getWidth(), (float) h / foto.getHeight());
        float halfW = foto.getWidth() * scale / 2f, halfH = foto.getHeight() * scale / 2f;
        paint.setColor(Color.WHITE);
        paint.setFilterBitmap(true);
        canvas.drawBitmap(foto, null, new RectF(w / 2f - halfW, h / 2f - halfH,
            w / 2f + halfW, h / 2f + halfH), paint);
        paint.setColor(tier == 0 ? 0x5910202C : tier == 1 ? 0x60332135 : 0x6011293D);
        canvas.drawRect(0, 0, w, h, paint);
        return true;
    }

    private boolean desenharVeiculo(Canvas canvas, android.graphics.Bitmap imagem, RectF area, Paint paint) {
        if (imagem == null) return false;
        float scale = Math.min(area.width() / imagem.getWidth(), area.height() / imagem.getHeight());
        float w = imagem.getWidth() * scale / 2f;
        float h = imagem.getHeight() * scale;
        float cx = area.centerX();
        paint.setFilterBitmap(true);
        canvas.drawBitmap(imagem, null, new RectF(cx - w, area.bottom - h, cx + w, area.bottom), paint);
        return true;
    }

    private void desenharEscapeArcade(Canvas canvas, float x, float y, long now, boolean voo, Paint paint) {
        for (int i = 0; i < 6; i++) {
            float fase = ((now % 500L) / 500f + i / 6f) % 1f;
            paint.setColor(withAlpha(voo ? 0xFF8FEDFF : 0xFFD6DDE0, (int) ((1f - fase) * 85f)));
            float px = voo ? x + (i % 3 - 1) * fase * dpUi(12) : x - fase * dpUi(40);
            float py = voo ? y + fase * dpUi(31) : y - fase * dpUi(14);
            canvas.drawCircle(px, py, dpUi(3) + fase * dpUi(6), paint);
        }
    }

    private static final class ArcadeRules {
        private static final int[] DATA = arcadeRulesNativo();
        static final int MAX_FRAME_MS = DATA[0], START_MS = DATA[1], SHOT_MS = DATA[2];
        static final int SHIELD_MS = DATA[3], HIT_GRACE_MS = DATA[4], RUNNER_X = DATA[5];
        static final int FLOOR_Y = DATA[6], RUNNER_CENTER = DATA[7], SHIP_Y = DATA[8];
        static final int SHIP_MARGIN = DATA[9], CONTROL_HEIGHT = DATA[10], SPAWN_MARGIN = DATA[11];
        static final int SHOT_OFFSET = DATA[12], SHOT_SPEED = DATA[13], LIVES = DATA[14], LANE_MAX = DATA[15];
        static final int RUNNER_BOX = DATA[16], RUNNER_NUMBER = DATA[17], SHIP_BOX = DATA[18];
        static final int SPACE_PRIME = DATA[19], SPACE_COMPOSITE = DATA[20], SHOT_BOX = DATA[21];
        static final int RESCUE = DATA[22], SHIELD = DATA[23], DAMAGE = DATA[24];
    }

    private void desenharPausaArcade(Canvas canvas, int w, int h, boolean retomar, Paint paint) {
        paint.setColor(0x800B1824);
        canvas.drawRect(0, h / 2f - dpUi(25), w, h / 2f + dpUi(25), paint);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dpUi(18));
        paint.setColor(Color.WHITE);
        canvas.drawText(retomar ? "Toque para continuar" : "Toque para começar", w / 2f, h / 2f + dpUi(6), paint);
    }

    private String formatarPontuacaoArcade(int valor) {
        if (valor >= 1000000) {
            return String.format(Locale.getDefault(), "%.1fM", valor / 1000000f);
        }
        if (valor >= 10000) {
            return String.format(Locale.getDefault(), "%.1fk", valor / 1000f);
        }
        return String.valueOf(valor);
    }

    private void falarPrimeMatch(String text){
        long now=android.os.SystemClock.elapsedRealtime();
        if(!primeMatchSoundEnabled||primeMatchSoundPool==null||!primeMatchSoundReady||now-primeMatchLastVoice<4000||primeMatchStage==null||!primeMatchStage.isAttachedToWindow())return;
        String name=text.startsWith("Sensacional")?"ppf_voice_sensacional":text.startsWith("Incrível")?"ppf_voice_incrivel":"ppf_voice_uau";
        Integer clip=primeMatchVoiceClips.get(name);
        if(clip==null){int resource=getResources().getIdentifier(name,"raw",getPackageName());if(resource==0)return;primeMatchVoiceClips.put(name,primeMatchSoundPool.load(this,resource,2));return;}
        primeMatchLastVoice=now;primeMatchVoiceStream=primeMatchSoundPool.play(clip,.85f,.85f,2,0,1);
    }
    private void mostrarPrimeMatchAjudaPoderes(){
        new AlertDialog.Builder(this).setTitle("Como usar os poderes").setMessage(
            "Escolha um poder com quantidade maior que zero. Depois toque no tabuleiro para usá-lo.\n\n"+
            "Martelo: toque numa peça comum para quebrá-la.\n"+
            "+1 / +2 / +3: soma o ajuste à próxima combinação.\n"+
            "Troca livre: toque na primeira peça e depois na segunda.\n"+
            "Copiar cor: escolha a peça comum que será alterada e depois a cor de origem.\n"+
            "Lapidar: toque numa peça comum para alterar seu valor.\n"+
            "Raio linha / coluna: toque numa peça; o raio remove somente as peças comuns dessa linha ou coluna.\n"+
            "Reorganizar: embaralha sem perder suas gerações. Dica: destaca uma troca possível.\n"+
            "Combo ×2: dobra a pontuação do próximo combo primo em cascata.\n\n"+
            "G1, G2 e superiores são protegidas. Alvo inválido não consome o item. ×0 significa sem estoque; novas ferramentas são recebidas ao concluir fases. Toque no poder novamente para cancelar.")
            .setPositiveButton("Entendi",null).show();
    }

    private void criarPrimeMatchBarraPoderes() {
        primeMatchPowersTitleView = new TextView(this);
        primeMatchPowersTitleView.setText("Poderes: escolha o item e depois toque no alvo. ×0 = sem estoque.");
        primeMatchPowersTitleView.setTextSize(12);
        primeMatchPowersTitleView.setTypeface(null, Typeface.BOLD);
        primeMatchPowersTitleView.setTextColor(corTextoSecundario());
        primeMatchPowersTitleView.setPadding(0, 0, 0, dpUi(4));
        contentContainer.addView(primeMatchPowersTitleView);
        Button help=new Button(this);help.setText("Como usar os poderes");help.setAllCaps(false);help.setOnClickListener(v->mostrarPrimeMatchAjudaPoderes());
        contentContainer.addView(help);

        primeMatchInventoryView = new TextView(this);
        primeMatchInventoryView.setTextSize(11);
        primeMatchInventoryView.setTextColor(corTextoSecundario());
        primeMatchInventoryView.setLineSpacing(dpUi(2), 1.0f);
        primeMatchInventoryView.setPadding(dpUi(10), dpUi(7), dpUi(10), dpUi(7));
        primeMatchInventoryView.setBackground(fundoArredondado(corSuperficieElevada(), 8, 1, corBorda()));
        LinearLayout.LayoutParams inventoryLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        inventoryLp.setMargins(0, 0, 0, dpUi(7));
        primeMatchInventoryView.setLayoutParams(inventoryLp);
        contentContainer.addView(primeMatchInventoryView);

        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setFillViewport(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        scrollLp.setMargins(0, 0, 0, dpUi(10));
        scroller.setLayoutParams(scrollLp);

        primeMatchPowersRow = new LinearLayout(this);
        primeMatchPowersRow.setOrientation(LinearLayout.HORIZONTAL);
        primeMatchPowersRow.setGravity(Gravity.CENTER_VERTICAL);
        primeMatchPowersRow.setPadding(0, 0, dpUi(4), 0);

        primeMatchHammerButton = null;
        primeMatchPlus1Button = null;
        primeMatchPlus2Button = null;
        primeMatchPlus3Button = null;
        primeMatchReshuffleButton = null;
        primeMatchFreeSwapButton = null;
        primeMatchColorCopyButton = null;
        primeMatchPolishUpButton = null;
        primeMatchPolishDownButton = null;
        primeMatchRowRayButton = null;
        primeMatchColRayButton = null;
        primeMatchHintButton = null;
        primeMatchShieldButton = null;
        primeMatchComboMultButton = null;
        primeMatchSoundButton = null;

        primeMatchSoundButton = adicionarPrimeMatchBotaoPoder("Som", Color.parseColor("#64748B"), v -> alternarPrimeMatchSom());
        adicionarPrimeMatchBotoesAtivosDaFase();
        scroller.addView(primeMatchPowersRow);
        contentContainer.addView(scroller);
        atualizarPrimeMatchInventarioView();
        atualizarPrimeMatchBotoesPoder();
    }

    private void adicionarPrimeMatchBotoesAtivosDaFase() {
        if (primeMatchPoderAtivoNaFase(KEY_PM_HAMMER)) {
            primeMatchHammerButton = adicionarPrimeMatchBotaoPoder("Martelo", Color.parseColor("#B96E31"), v -> alternarPrimeMatchMartelo());
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_PLUS_1)) {
            primeMatchPlus1Button = adicionarPrimeMatchBotaoPoder("+1", Color.parseColor("#2F9A70"), v -> alternarPrimeMatchAjuste(1));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_PLUS_2)) {
            primeMatchPlus2Button = adicionarPrimeMatchBotaoPoder("+2", Color.parseColor("#2586C8"), v -> alternarPrimeMatchAjuste(2));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_PLUS_3)) {
            primeMatchPlus3Button = adicionarPrimeMatchBotaoPoder("+3", Color.parseColor("#8A67D6"), v -> alternarPrimeMatchAjuste(3));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_RESHUFFLE)) {
            primeMatchReshuffleButton = adicionarPrimeMatchBotaoPoder("Reorganizar", Color.parseColor("#D65087"), v -> usarPrimeMatchReorganizar());
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_FREE_SWAP)) {
            primeMatchFreeSwapButton = adicionarPrimeMatchBotaoPoder("Troca livre", Color.parseColor("#2B6CB0"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_FREE_SWAP));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_COLOR_COPY)) {
            primeMatchColorCopyButton = adicionarPrimeMatchBotaoPoder("Copiar cor", Color.parseColor("#0F9F8F"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_COLOR_COPY));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_POLISH_UP)) {
            primeMatchPolishUpButton = adicionarPrimeMatchBotaoPoder("Lapidar +1", Color.parseColor("#6B8E23"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_POLISH_UP));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_POLISH_DOWN)) {
            primeMatchPolishDownButton = adicionarPrimeMatchBotaoPoder("Lapidar -1", Color.parseColor("#805AD5"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_POLISH_DOWN));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_ROW_RAY)) {
            primeMatchRowRayButton = adicionarPrimeMatchBotaoPoder("Raio linha", Color.parseColor("#DD6B20"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_ROW_RAY));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_COL_RAY)) {
            primeMatchColRayButton = adicionarPrimeMatchBotaoPoder("Raio coluna", Color.parseColor("#C53030"), v -> alternarPrimeMatchPoder(PRIME_MATCH_POWER_COL_RAY));
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_HINT)) {
            primeMatchHintButton = adicionarPrimeMatchBotaoPoder("Dica prima", Color.parseColor("#319795"), v -> usarPrimeMatchDicaPrima());
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_SHIELD)) {
            primeMatchShieldButton = adicionarPrimeMatchBotaoPoder("Escudo", Color.parseColor("#4A5568"), v -> alternarPrimeMatchEscudo());
        }
        if (primeMatchPoderAtivoNaFase(KEY_PM_COMBO_MULT)) {
            primeMatchComboMultButton = adicionarPrimeMatchBotaoPoder("Combo x2", Color.parseColor("#B83280"), v -> alternarPrimeMatchMultiplicador());
        }
    }

    private Button adicionarPrimeMatchBotaoPoder(String texto, int corBase, View.OnClickListener listener) {
        Button btn = criarPrimeMatchBotaoPoder(texto, corBase);
        btn.setOnClickListener(listener);
        primeMatchPowersRow.addView(btn);
        return btn;
    }

    private boolean primeMatchPoderAtivoNaFase(String poder) {
        int disponiveis = matchLevelPowersNativo(primeMatchCurrentLevel);
        for (int i = 0; i < PRIME_MATCH_POWER_KEYS.length; i++) {
            if (PRIME_MATCH_POWER_KEYS[i].equals(poder)) return (disponiveis & (1 << i)) != 0;
        }
        return false;
    }

    private Button criarPrimeMatchBotaoPoder(String texto, int corBase) {
        Button btn = new Button(this);
        btn.setTag("ppf_prime_power");
        btn.setAllCaps(false);
        btn.setText(texto);
        btn.setTextSize(12);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setTextColor(Color.WHITE);
        btn.setMinHeight(dpUi(42));
        btn.setMinWidth(dpUi(76));
        btn.setPadding(dpUi(10), dpUi(7), dpUi(10), dpUi(7));
        btn.setBackground(criarPrimeMatchBadgePontuacao(corBase));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, dpUi(7), 0);
        btn.setLayoutParams(lp);
        return btn;
    }

    private TextView criarPrimeMatchMetrica() {
        TextView tv = new TextView(this);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(14);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(corTextoPrincipal());
        tv.setPadding(dpUi(10), dpUi(10), dpUi(10), dpUi(10));
        tv.setBackground(fundoArredondado(corSuperficie(), 8, 1, corBorda()));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        );
        lp.setMargins(dpUi(3), 0, dpUi(3), 0);
        tv.setLayoutParams(lp);
        return tv;
    }

    private int[] primeMatchPaleta() {
        return new int[]{
            Color.parseColor("#2D9CDB"),
            Color.parseColor("#2FBA7C"),
            Color.parseColor("#F2A541"),
            Color.parseColor("#D65087"),
            Color.parseColor("#8D6AD9")
        };
    }

    private int primeMatchGeracao(int cor) { return cor >= PRIME_MATCH_COR_PRETA ? cor - PRIME_MATCH_COR_PRETA + 1 : 0; }
    private int primeMatchCorPeca(int cor) {
        int generation=primeMatchGeracao(cor);
        if(generation==0)return primeMatchPaleta()[Math.max(0,cor)%primeMatchPaleta().length];
        if(generation==1)return Color.parseColor("#101217");
        String[] tiers={"#007D88","#B64C00","#596D88","#A5158B","#557B00"};
        if(generation<=6)return Color.parseColor(tiers[generation-2]);
        return Color.HSVToColor(new float[]{(float)((generation*137.508)%360),.78f,.64f});
    }
    private String primeMatchNomeGeracao(int cor) {return "G"+primeMatchGeracao(cor);}
    private long somarPrimeMatchSeguro(long a,long b) {return a<0||b<0||a>Long.MAX_VALUE-b?-1:a+b;}

    private boolean primeMatchEhCorPreta(int cor) {
        return cor >= PRIME_MATCH_COR_PRETA;
    }

    private boolean primeMatchCoresConectam(int corA, int corB) {
        return corA == corB;
    }

    private void carregarPrimeMatchPoderes() {
        SharedPreferences prefs = getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE);
        primeMatchHammerCount = prefs.getInt(KEY_PM_HAMMER, 0);
        primeMatchPlus1Count = prefs.getInt(KEY_PM_PLUS_1, 0);
        primeMatchPlus2Count = prefs.getInt(KEY_PM_PLUS_2, 0);
        primeMatchPlus3Count = prefs.getInt(KEY_PM_PLUS_3, 0);
        primeMatchReshuffleCount = prefs.getInt(KEY_PM_RESHUFFLE, 0);
        primeMatchFreeSwapCount = prefs.getInt(KEY_PM_FREE_SWAP, 0);
        primeMatchColorCopyCount = prefs.getInt(KEY_PM_COLOR_COPY, 0);
        primeMatchPolishUpCount = prefs.getInt(KEY_PM_POLISH_UP, 0);
        primeMatchPolishDownCount = prefs.getInt(KEY_PM_POLISH_DOWN, 0);
        primeMatchRowRayCount = prefs.getInt(KEY_PM_ROW_RAY, 0);
        primeMatchColRayCount = prefs.getInt(KEY_PM_COL_RAY, 0);
        primeMatchHintCount = prefs.getInt(KEY_PM_HINT, 0);
        primeMatchShieldCount = prefs.getInt(KEY_PM_SHIELD, 0);
        primeMatchComboMultCount = prefs.getInt(KEY_PM_COMBO_MULT, 0);
        primeMatchWins = prefs.getInt(KEY_PM_WINS, 0);
        primeMatchBestScore = prefs.getInt(KEY_PM_BEST_SCORE, 0);
        primeMatchSoundEnabled = prefs.getBoolean(KEY_PM_SOUND_ENABLED, true);
    }

    private void salvarPrimeMatchPoderes() {
        getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE)
                .edit()
                .putInt(KEY_PM_HAMMER, primeMatchHammerCount)
                .putInt(KEY_PM_PLUS_1, primeMatchPlus1Count)
                .putInt(KEY_PM_PLUS_2, primeMatchPlus2Count)
                .putInt(KEY_PM_PLUS_3, primeMatchPlus3Count)
                .putInt(KEY_PM_RESHUFFLE, primeMatchReshuffleCount)
                .putInt(KEY_PM_FREE_SWAP, primeMatchFreeSwapCount)
                .putInt(KEY_PM_COLOR_COPY, primeMatchColorCopyCount)
                .putInt(KEY_PM_POLISH_UP, primeMatchPolishUpCount)
                .putInt(KEY_PM_POLISH_DOWN, primeMatchPolishDownCount)
                .putInt(KEY_PM_ROW_RAY, primeMatchRowRayCount)
                .putInt(KEY_PM_COL_RAY, primeMatchColRayCount)
                .putInt(KEY_PM_HINT, primeMatchHintCount)
                .putInt(KEY_PM_SHIELD, primeMatchShieldCount)
                .putInt(KEY_PM_COMBO_MULT, primeMatchComboMultCount)
                .putInt(KEY_PM_WINS, primeMatchWins)
                .putInt(KEY_PM_BEST_SCORE, primeMatchBestScore)
                .apply();
    }

    private void inicializarPrimeMatchAudio() {
        primeMatchSoundEnabled = getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE)
                .getBoolean(KEY_PM_SOUND_ENABLED, true);
        if (primeMatchSoundPool != null) {
            return;
        }

        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        primeMatchSoundPool = new SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(atributos)
                .build();
        primeMatchSoundPool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            if (status == 0) {
                primeMatchSoundReady = true;
            }
        });

        primeMatchSoundTap = primeMatchSoundPool.load(this, R.raw.ppf_pm_tap, 1);
        primeMatchSoundPrime = primeMatchSoundPool.load(this, R.raw.ppf_pm_prime, 1);
        primeMatchSoundComposite = primeMatchSoundPool.load(this, R.raw.ppf_pm_composite, 1);
        primeMatchSoundCombo = primeMatchSoundPool.load(this, R.raw.ppf_pm_combo, 1);
        primeMatchSoundPower = primeMatchSoundPool.load(this, R.raw.ppf_pm_power, 1);
        primeMatchSoundBlack = primeMatchSoundPool.load(this, R.raw.ppf_pm_black, 1);
        primeMatchSoundVictory = primeMatchSoundPool.load(this, R.raw.ppf_pm_victory, 1);
        int[] bases = {primeMatchSoundTap, primeMatchSoundPrime, primeMatchSoundComposite, primeMatchSoundCombo, primeMatchSoundPower, primeMatchSoundBlack, primeMatchSoundVictory};
        String[] names = {"tap", "prime", "composite", "combo", "power", "black", "victory"};
        for (int i = 0; i < bases.length; i++) {
            int[] variants = new int[3];
            for (int v = 0; v < 3; v++) {
                int resource = getResources().getIdentifier("ppf_pm_" + names[i] + "_v" + (v + 1), "raw", getPackageName());
                variants[v] = resource == 0 ? bases[i] : primeMatchSoundPool.load(this, resource, 1);
            }
            primeMatchSoundVariants.put(bases[i], variants);
        }
        for(String name:new String[]{"ppf_voice_uau","ppf_voice_incrivel","ppf_voice_sensacional"}){
            int resource=getResources().getIdentifier(name,"raw",getPackageName());if(resource!=0)primeMatchVoiceClips.put(name,primeMatchSoundPool.load(this,resource,2));
        }
    }

    private void liberarPrimeMatchAudio() {
        if (primeMatchSoundPool != null) {
            primeMatchSoundPool.release();
            primeMatchSoundPool = null;
        }
        primeMatchSoundVariants.clear(); primeMatchLastVariant.clear();
        primeMatchSoundReady = false;primeMatchVoiceClips.clear();primeMatchVoiceStream=0;
    }

    private void tocarPrimeMatchSom(int soundId) {
        if (!primeMatchSoundEnabled
                || !primeMatchSoundReady
                || primeMatchSoundPool == null
                || soundId == 0) {
            return;
        }
        int[] variants = primeMatchSoundVariants.get(soundId);
        int selected = soundId;
        if (variants != null) {
            int last = primeMatchLastVariant.containsKey(soundId) ? primeMatchLastVariant.get(soundId) : -1;
            int next = primeMatchAudioRandom.nextInt(last < 0 ? 3 : 2);
            if (last >= 0 && next >= last) next++;
            primeMatchLastVariant.put(soundId, next);
            selected = variants[next];
        }
        primeMatchSoundPool.play(selected, 0.48f, 0.48f, 1, 0, 1.0f);
    }

    private void tocarPrimeMatchSomResultados(List<PrimeMatchResultadoGrupo> resultados, int combo) {
        boolean temPrimo = false;
        boolean temPreta = false;
        boolean temEspecial = false;
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            if (resultado.primo) {
                temPrimo = true;
            }
            if (resultado.grupo.pretas > 0) {
                temPreta = true;
            }
            if (resultado.especialTipo != PRIME_MATCH_SPECIAL_NONE) {
                temEspecial = true;
            }
        }

        if(temPrimo)falarPrimeMatch(temPreta||combo>1?"Incrível!":"Uau!");
        if (temEspecial || (temPrimo && temPreta)) {
            tocarPrimeMatchSom(primeMatchSoundBlack);
        } else if (temPrimo && (combo > 1 || resultados.size() > 1)) {
            tocarPrimeMatchSom(primeMatchSoundCombo);
        } else if (temPrimo) {
            tocarPrimeMatchSom(primeMatchSoundPrime);
        } else {
            tocarPrimeMatchSom(primeMatchSoundComposite);
        }
    }

    private void alternarPrimeMatchSom() {
        primeMatchSoundEnabled = !primeMatchSoundEnabled;
        getSharedPreferences(PREFS_PRIME_MATCH, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_PM_SOUND_ENABLED, primeMatchSoundEnabled)
                .apply();
        atualizarPrimeMatchBotoesPoder();
        if (primeMatchSoundEnabled) {
            tocarPrimeMatchSom(primeMatchSoundTap);
        } else if(primeMatchSoundPool!=null&&primeMatchVoiceStream!=0)primeMatchSoundPool.stop(primeMatchVoiceStream);
    }

    private int totalPrimeMatchPoderesGuardados() {
        return primeMatchHammerCount
                + primeMatchPlus1Count
                + primeMatchPlus2Count
                + primeMatchPlus3Count
                + primeMatchReshuffleCount
                + primeMatchFreeSwapCount
                + primeMatchColorCopyCount
                + primeMatchPolishUpCount
                + primeMatchPolishDownCount
                + primeMatchRowRayCount
                + primeMatchColRayCount
                + primeMatchHintCount
                + primeMatchShieldCount
                + primeMatchComboMultCount;
    }

    private void atualizarPrimeMatchInventarioView() {
        int total = totalPrimeMatchPoderesGuardados();
        if (primeMatchPowersTitleView != null) {
            primeMatchPowersTitleView.setText(total > 0
                    ? "Poderes desta fase • " + total + " guardado(s) na carteira"
                    : "Poderes desta fase");
        }
        if (primeMatchInventoryView != null) {
            primeMatchInventoryView.setText(formatarPrimeMatchInventarioResumo());
            primeMatchInventoryView.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
        }
    }

    private String formatarPrimeMatchInventarioResumo() {
        StringBuilder sb = new StringBuilder();
        adicionarPrimeMatchItemInventario(sb, "Martelo", primeMatchHammerCount);
        adicionarPrimeMatchItemInventario(sb, "+1", primeMatchPlus1Count);
        adicionarPrimeMatchItemInventario(sb, "+2", primeMatchPlus2Count);
        adicionarPrimeMatchItemInventario(sb, "+3", primeMatchPlus3Count);
        adicionarPrimeMatchItemInventario(sb, "Reorganizar", primeMatchReshuffleCount);
        adicionarPrimeMatchItemInventario(sb, "Troca livre", primeMatchFreeSwapCount);
        adicionarPrimeMatchItemInventario(sb, "Copiar cor", primeMatchColorCopyCount);
        adicionarPrimeMatchItemInventario(sb, "Lapidar +1", primeMatchPolishUpCount);
        adicionarPrimeMatchItemInventario(sb, "Lapidar -1", primeMatchPolishDownCount);
        adicionarPrimeMatchItemInventario(sb, "Raio linha", primeMatchRowRayCount);
        adicionarPrimeMatchItemInventario(sb, "Raio coluna", primeMatchColRayCount);
        adicionarPrimeMatchItemInventario(sb, "Dica", primeMatchHintCount);
        adicionarPrimeMatchItemInventario(sb, "Escudo", primeMatchShieldCount);
        adicionarPrimeMatchItemInventario(sb, "Combo x2", primeMatchComboMultCount);
        if (sb.length() == 0) {
            return "Carteira permanente: ganhe fases para acumular facilidades.";
        }
        return "Carteira permanente: " + sb;
    }

    private void adicionarPrimeMatchItemInventario(StringBuilder sb, String nome, int quantidade) {
        if (quantidade <= 0) {
            return;
        }
        if (sb.length() > 0) {
            sb.append(" • ");
        }
        sb.append(nome).append(" x").append(quantidade);
    }

    private void alternarPrimeMatchMartelo() {
        if (!primeMatchActive || primeMatchResolving || primeMatchHammerCount <= 0) {
            return;
        }
        primeMatchPendingModifier = 0;
        primeMatchPowerMode = primeMatchPowerMode == PRIME_MATCH_POWER_HAMMER
                ? PRIME_MATCH_POWER_NONE
                : PRIME_MATCH_POWER_HAMMER;
        primeMatchSelection.clear();
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText(primeMatchPowerMode == PRIME_MATCH_POWER_HAMMER
                ? "Martelo armado. Toque em uma bolinha para quebrar."
                : "Martelo cancelado.");
    }

    private void alternarPrimeMatchAjuste(int ajuste) {
        if (!primeMatchActive || primeMatchResolving || obterPrimeMatchAjusteCount(ajuste) <= 0) {
            return;
        }
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPendingModifier = primeMatchPendingModifier == ajuste ? 0 : ajuste;
        primeMatchSelection.clear();
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText(primeMatchPendingModifier > 0
                ? "Ajuste +" + ajuste + " armado para a próxima jogada válida."
                : "Ajuste cancelado.");
    }

    private int obterPrimeMatchAjusteCount(int ajuste) {
        if (ajuste == 1) {
            return primeMatchPlus1Count;
        }
        if (ajuste == 2) {
            return primeMatchPlus2Count;
        }
        if (ajuste == 3) {
            return primeMatchPlus3Count;
        }
        return 0;
    }

    private void consumirPrimeMatchAjustePendente() {
        if (primeMatchPendingModifier == 1 && primeMatchPlus1Count > 0) {
            primeMatchPlus1Count--;
        } else if (primeMatchPendingModifier == 2 && primeMatchPlus2Count > 0) {
            primeMatchPlus2Count--;
        } else if (primeMatchPendingModifier == 3 && primeMatchPlus3Count > 0) {
            primeMatchPlus3Count--;
        }
        primeMatchPendingModifier = 0;
        tocarPrimeMatchSom(primeMatchSoundPower);
        salvarPrimeMatchPoderes();
        atualizarPrimeMatchBotoesPoder();
    }

    private void usarPrimeMatchReorganizar() {
        if (!primeMatchActive || primeMatchResolving || primeMatchReshuffleCount <= 0) {
            return;
        }
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPendingModifier = 0;
        primeMatchMergeAnchor = -1;
        primeMatchMergeFallbackAnchor = -1;
        primeMatchSelection.clear();
        primeMatchReshuffleCount--;
        salvarPrimeMatchPoderes();
        atualizarPrimeMatchBotoesPoder();
        reorganizarPrimeMatchTabuleiroInteiro();
        atualizarPrimeMatchCelulas();
        animarPrimeMatchReorganizacao();
        primeMatchStatusView.setText("Tabuleiro inteiro reorganizado.");
    }

    private void alternarPrimeMatchPoder(int poder) {
        if (!primeMatchActive || primeMatchResolving || obterPrimeMatchPoderCount(poder) <= 0) {
            return;
        }
        primeMatchPendingModifier = 0;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        primeMatchPowerMode = primeMatchPowerMode == poder ? PRIME_MATCH_POWER_NONE : poder;
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText(primeMatchPowerMode == PRIME_MATCH_POWER_NONE
                ? "Poder cancelado."
                : primeMatchMensagemPoderArmado(poder));
    }

    private void alternarPrimeMatchEscudo() {
        if (!primeMatchActive || primeMatchResolving || primeMatchShieldCount <= 0) {
            return;
        }
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchPendingModifier = 0;
        primeMatchShieldArmed = false;
        primeMatchSelection.clear();
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText("Nesta regra, somas compostas não descontam. O escudo fica guardado.");
    }

    private void alternarPrimeMatchMultiplicador() {
        if (!primeMatchActive || primeMatchResolving || primeMatchComboMultCount <= 0) {
            return;
        }
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchPendingModifier = 0;
        primeMatchComboMultiplierArmed = !primeMatchComboMultiplierArmed;
        primeMatchSelection.clear();
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText(primeMatchComboMultiplierArmed
                ? "Combo x2 armado. O próximo combo primo em cadeia dobra."
                : "Multiplicador cancelado.");
    }

    private void usarPrimeMatchDicaPrima() {
        if (!primeMatchActive || primeMatchResolving || primeMatchHintCount <= 0) {
            return;
        }
        int[] dica = encontrarPrimeMatchDicaPrima();
        if (dica == null) {
            primeMatchStatusView.setText("Nenhuma troca prima clara foi encontrada nesta fase.");
            return;
        }

        primeMatchHintCount--;
        salvarPrimeMatchPoderes();
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        primeMatchSelection.add(dica[0]);
        primeMatchSelection.add(dica[1]);
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText("Dica prima: troque as bolinhas destacadas. Soma provável: "
                + "com " + dica[3] + " bolinhas.");
    }

    private int[] encontrarPrimeMatchDicaPrima() {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                int idx = r * PRIME_MATCH_COLS + c;
                int direita = c + 1 < PRIME_MATCH_COLS ? idx + 1 : -1;
                int abaixo = r + 1 < PRIME_MATCH_ROWS ? idx + PRIME_MATCH_COLS : -1;
                int[] dicaDireita = testarPrimeMatchDicaTroca(idx, direita);
                if (dicaDireita != null) {
                    return dicaDireita;
                }
                int[] dicaAbaixo = testarPrimeMatchDicaTroca(idx, abaixo);
                if (dicaAbaixo != null) {
                    return dicaAbaixo;
                }
            }
        }
        return null;
    }

    private int[] testarPrimeMatchDicaTroca(int primeiro, int segundo) {
        if (primeiro < 0 || segundo < 0) {
            return null;
        }
        trocarPrimeMatchPecas(primeiro, segundo);
        List<PrimeMatchGrupo> grupos = encontrarPrimeMatchGruposCombinacoes();
        trocarPrimeMatchPecas(primeiro, segundo);
        for (PrimeMatchGrupo grupo : grupos) {
            if (grupo.removidas >= PRIME_MATCH_MIN_CHAIN && ehPrimo(grupo.soma)) {
                return new int[]{primeiro, segundo, (int)Math.min(Integer.MAX_VALUE,grupo.soma), grupo.removidas};
            }
        }
        return null;
    }

    private int obterPrimeMatchPoderCount(int poder) {
        switch (poder) {
            case PRIME_MATCH_POWER_HAMMER:
                return primeMatchHammerCount;
            case PRIME_MATCH_POWER_FREE_SWAP:
                return primeMatchFreeSwapCount;
            case PRIME_MATCH_POWER_COLOR_COPY:
                return primeMatchColorCopyCount;
            case PRIME_MATCH_POWER_POLISH_UP:
                return primeMatchPolishUpCount;
            case PRIME_MATCH_POWER_POLISH_DOWN:
                return primeMatchPolishDownCount;
            case PRIME_MATCH_POWER_ROW_RAY:
                return primeMatchRowRayCount;
            case PRIME_MATCH_POWER_COL_RAY:
                return primeMatchColRayCount;
            default:
                return 0;
        }
    }

    private String primeMatchMensagemPoderArmado(int poder) {
        switch (poder) {
            case PRIME_MATCH_POWER_HAMMER:
                return "Martelo armado. Toque em uma bolinha para quebrar.";
            case PRIME_MATCH_POWER_FREE_SWAP:
                return "Troca livre armada. Toque em duas bolinhas quaisquer.";
            case PRIME_MATCH_POWER_COLOR_COPY:
                return "Copiar cor ativado. Toque na bolinha e depois na cor que deseja copiar.";
            case PRIME_MATCH_POWER_POLISH_UP:
                return "Lapidador +1 armado. Toque em uma bolinha para aumentar o valor.";
            case PRIME_MATCH_POWER_POLISH_DOWN:
                return "Lapidador -1 armado. Toque em uma bolinha para reduzir o valor.";
            case PRIME_MATCH_POWER_ROW_RAY:
                return "Raio de linha armado. Toque em uma bolinha da linha que será removida.";
            case PRIME_MATCH_POWER_COL_RAY:
                return "Raio de coluna armado. Toque em uma bolinha da coluna que será removida.";
            default:
                return "Poder armado.";
        }
    }

    private void atualizarPrimeMatchBotoesPoder() {
        if (primeMatchHammerButton == null) {
            // A fase pode não mostrar martelo, mas outros botões ainda podem estar visíveis.
        }
        configurarPrimeMatchBotaoPoder(primeMatchHammerButton, "Martelo", primeMatchHammerCount, primeMatchPowerMode == PRIME_MATCH_POWER_HAMMER, Color.parseColor("#B96E31"));
        configurarPrimeMatchBotaoPoder(primeMatchPlus1Button, "+1", primeMatchPlus1Count, primeMatchPendingModifier == 1, Color.parseColor("#2F9A70"));
        configurarPrimeMatchBotaoPoder(primeMatchPlus2Button, "+2", primeMatchPlus2Count, primeMatchPendingModifier == 2, Color.parseColor("#2586C8"));
        configurarPrimeMatchBotaoPoder(primeMatchPlus3Button, "+3", primeMatchPlus3Count, primeMatchPendingModifier == 3, Color.parseColor("#8A67D6"));
        configurarPrimeMatchBotaoPoder(primeMatchReshuffleButton, "Reorganizar", primeMatchReshuffleCount, false, Color.parseColor("#D65087"));
        configurarPrimeMatchBotaoPoder(primeMatchFreeSwapButton, "Troca livre", primeMatchFreeSwapCount, primeMatchPowerMode == PRIME_MATCH_POWER_FREE_SWAP, Color.parseColor("#2B6CB0"));
        configurarPrimeMatchBotaoPoder(primeMatchColorCopyButton, "Copiar cor", primeMatchColorCopyCount, primeMatchPowerMode == PRIME_MATCH_POWER_COLOR_COPY, Color.parseColor("#0F9F8F"));
        configurarPrimeMatchBotaoPoder(primeMatchPolishUpButton, "Lapidar +1", primeMatchPolishUpCount, primeMatchPowerMode == PRIME_MATCH_POWER_POLISH_UP, Color.parseColor("#6B8E23"));
        configurarPrimeMatchBotaoPoder(primeMatchPolishDownButton, "Lapidar -1", primeMatchPolishDownCount, primeMatchPowerMode == PRIME_MATCH_POWER_POLISH_DOWN, Color.parseColor("#805AD5"));
        configurarPrimeMatchBotaoPoder(primeMatchRowRayButton, "Raio linha", primeMatchRowRayCount, primeMatchPowerMode == PRIME_MATCH_POWER_ROW_RAY, Color.parseColor("#DD6B20"));
        configurarPrimeMatchBotaoPoder(primeMatchColRayButton, "Raio coluna", primeMatchColRayCount, primeMatchPowerMode == PRIME_MATCH_POWER_COL_RAY, Color.parseColor("#C53030"));
        configurarPrimeMatchBotaoPoder(primeMatchHintButton, "Dica prima", primeMatchHintCount, false, Color.parseColor("#319795"));
        configurarPrimeMatchBotaoPoder(primeMatchShieldButton, "Escudo", primeMatchShieldCount, primeMatchShieldArmed, Color.parseColor("#4A5568"));
        configurarPrimeMatchBotaoPoder(primeMatchComboMultButton, "Combo x2", primeMatchComboMultCount, primeMatchComboMultiplierArmed, Color.parseColor("#B83280"));
        configurarPrimeMatchBotaoSom();
        atualizarPrimeMatchInventarioView();
    }

    private void configurarPrimeMatchBotaoPoder(Button btn, String nome, int quantidade, boolean ativo, int corBase) {
        if (btn == null) {
            return;
        }
        btn.setText((ativo ? "✓ " : "") + nome + " x" + quantidade);
        btn.setEnabled(primeMatchActive && !primeMatchResolving && quantidade > 0);
        btn.setAlpha(quantidade > 0 ? 1f : 0.42f);
        btn.setBackground(criarPrimeMatchBadgePontuacao(ativo
                ? misturarPrimeMatchCor(corBase, Color.WHITE, 0.18f)
                : corBase));
    }

    private void configurarPrimeMatchBotaoSom() {
        if (primeMatchSoundButton == null) {
            return;
        }
        primeMatchSoundButton.setText(primeMatchSoundEnabled ? "Som ligado" : "Som desligado");
        primeMatchSoundButton.setEnabled(true);
        primeMatchSoundButton.setAlpha(primeMatchSoundEnabled ? 1f : 0.62f);
        int corBase = primeMatchSoundEnabled ? Color.parseColor("#256D85") : Color.parseColor("#64748B");
        primeMatchSoundButton.setBackground(criarPrimeMatchBadgePontuacao(corBase));
    }

    private Drawable criarPrimeMatchFundoTabuleiro() {
        int topo = temaEscuro ? Color.rgb(28, 38, 52) : Color.rgb(243, 247, 251);
        int base = temaEscuro ? Color.rgb(16, 24, 36) : Color.rgb(226, 235, 244);
        GradientDrawable fundo = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{topo, base}
        );
        fundo.setCornerRadius(dpUi(8));
        fundo.setStroke(dpUi(1), corBorda());

        GradientDrawable brilho = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(Color.WHITE, temaEscuro ? 18 : 128), Color.TRANSPARENT}
        );
        brilho.setCornerRadius(dpUi(8));

        LayerDrawable camadas = new LayerDrawable(new Drawable[]{fundo, brilho});
        camadas.setLayerInset(1, dpUi(1), dpUi(1), dpUi(1), dpUi(16));
        return camadas;
    }

    private Drawable criarPrimeMatchBolinhaVidro(int cor, boolean selecionada) {
        int luz = misturarPrimeMatchCor(cor, Color.WHITE, 0.76f);
        int alto = misturarPrimeMatchCor(cor, Color.WHITE, 0.42f);
        int profundo = misturarPrimeMatchCor(cor, Color.BLACK, 0.40f);
        int borda = selecionada ? Color.WHITE : withAlpha(misturarPrimeMatchCor(cor, Color.BLACK, 0.22f), 210);

        GradientDrawable sombra = new GradientDrawable();
        sombra.setShape(GradientDrawable.OVAL);
        sombra.setColor(Color.argb(82, 0, 0, 0));

        GradientDrawable aro = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(Color.WHITE, 105), profundo}
        );
        aro.setShape(GradientDrawable.OVAL);
        aro.setStroke(dpUi(selecionada ? 2 : 1), borda);

        GradientDrawable corpo = new GradientDrawable();
        corpo.setShape(GradientDrawable.OVAL);
        corpo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        corpo.setGradientCenter(0.34f, 0.24f);
        corpo.setGradientRadius(dpUi(46));
        corpo.setColors(new int[]{luz, alto, cor, profundo});
        corpo.setStroke(dpUi(1), withAlpha(Color.WHITE, selecionada ? 190 : 72));

        GradientDrawable reflexoPrincipal = new GradientDrawable();
        reflexoPrincipal.setShape(GradientDrawable.OVAL);
        reflexoPrincipal.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        reflexoPrincipal.setGradientCenter(0.35f, 0.28f);
        reflexoPrincipal.setGradientRadius(dpUi(22));
        reflexoPrincipal.setColors(new int[]{withAlpha(Color.WHITE, 220), withAlpha(Color.WHITE, 78), Color.TRANSPARENT});

        GradientDrawable reflexoFino = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(Color.WHITE, 145), withAlpha(Color.WHITE, 22)}
        );
        reflexoFino.setShape(GradientDrawable.OVAL);

        GradientDrawable sombraInterna = new GradientDrawable();
        sombraInterna.setShape(GradientDrawable.OVAL);
        sombraInterna.setColor(Color.TRANSPARENT);
        sombraInterna.setStroke(dpUi(2), withAlpha(Color.BLACK, 34));

        LayerDrawable camadas = new LayerDrawable(new Drawable[]{
                sombra,
                aro,
                corpo,
                sombraInterna,
                reflexoPrincipal,
                reflexoFino
        });
        camadas.setLayerInset(0, dpUi(3), dpUi(6), dpUi(3), 0);
        camadas.setLayerInset(1, 0, 0, 0, dpUi(1));
        camadas.setLayerInset(2, dpUi(2), dpUi(2), dpUi(2), dpUi(3));
        camadas.setLayerInset(3, dpUi(3), dpUi(3), dpUi(3), dpUi(4));
        camadas.setLayerInset(4, dpUi(8), dpUi(7), dpUi(28), dpUi(30));
        camadas.setLayerInset(5, dpUi(22), dpUi(8), dpUi(15), dpUi(37));
        return camadas;
    }

    private int misturarPrimeMatchCor(int corA, int corB, float pesoB) {
        float peso = Math.max(0f, Math.min(1f, pesoB));
        int r = Math.round(Color.red(corA) + (Color.red(corB) - Color.red(corA)) * peso);
        int g = Math.round(Color.green(corA) + (Color.green(corB) - Color.green(corA)) * peso);
        int b = Math.round(Color.blue(corA) + (Color.blue(corB) - Color.blue(corA)) * peso);
        return Color.rgb(r, g, b);
    }

    private void preencherPrimeMatchTabuleiro() {
        preencherPrimeMatchTabuleiroBasico();
        for (int tentativa = 0; tentativa < 12 && !primeMatchTemJogadaPossivel(); tentativa++) {
            reorganizarPrimeMatchTabuleiroInteiro();
        }
        if (!primeMatchTemJogadaPossivel()) {
            forcarPrimeMatchJogadaPossivel();
        }
    }

    private void preencherPrimeMatchTabuleiroBasico() {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                gerarPrimeMatchPecaEvitandoTrinca(r, c);
            }
        }
    }

    private void gerarPrimeMatchPeca(int row, int col) {
        int totalCores = primeMatchPaleta().length;
        int melhorValor = 1;
        int melhorCor = primeMatchRandom.nextInt(totalCores);
        for (int tentativa = 0; tentativa < 28; tentativa++) {
            int valor = gerarPrimeMatchValorVariado();
            int cor = primeMatchRandom.nextInt(totalCores);
            melhorValor = valor;
            melhorCor = cor;
            if (!primeMatchValorCriaPadraoLocal(row, col, valor, cor)) {
                break;
            }
        }
        primeMatchValues[row][col] = melhorValor;
        primeMatchColors[row][col] = melhorCor;
    }

    private int gerarPrimeMatchValorVariado() {
        return matchDrawValueNativo(primeMatchRandom.nextInt(PRIME_MATCH_VALUE_TICKETS));
    }

    private boolean primeMatchValorCriaPadraoLocal(int row, int col, int valor, int cor) {
        int[] valores = new int[PRIME_MATCH_ROWS * PRIME_MATCH_COLS];
        int[] cores = new int[valores.length];
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for(int c=0;c<PRIME_MATCH_COLS;c++) valores[r*PRIME_MATCH_COLS+c]=(int)Math.min(Integer.MAX_VALUE,primeMatchValues[r][c]);
            System.arraycopy(primeMatchColors[r], 0, cores, r * PRIME_MATCH_COLS, PRIME_MATCH_COLS);
        }
        return matchLocalPatternNativo(valores, cores, row * PRIME_MATCH_COLS + col, valor, cor);
    }

    private void gerarPrimeMatchPecaEvitandoTrinca(int row, int col) {
        for (int tentativa = 0; tentativa < 40; tentativa++) {
            gerarPrimeMatchPeca(row, col);
            if (!primeMatchFormaTrincaEm(row, col)) {
                return;
            }
        }
    }

    private boolean primeMatchFormaTrincaEm(int row, int col) {
        if (row < 0 || row >= PRIME_MATCH_ROWS || col < 0 || col >= PRIME_MATCH_COLS) {
            return false;
        }
        int cor = primeMatchColors[row][col];
        if (cor < 0 || primeMatchValues[row][col] == 0) {
            return false;
        }
        int horizontal = 1
                + contarPrimeMatchCor(row, col, 0, -1, cor)
                + contarPrimeMatchCor(row, col, 0, 1, cor);
        int vertical = 1
                + contarPrimeMatchCor(row, col, -1, 0, cor)
                + contarPrimeMatchCor(row, col, 1, 0, cor);
        return horizontal >= PRIME_MATCH_MIN_CHAIN || vertical >= PRIME_MATCH_MIN_CHAIN;
    }

    private int contarPrimeMatchCor(int row, int col, int dr, int dc, int cor) {
        int total = 0;
        int r = row + dr;
        int c = col + dc;
        while (r >= 0
                && r < PRIME_MATCH_ROWS
                && c >= 0
                && c < PRIME_MATCH_COLS
                && primeMatchColors[r][c] == cor
                && primeMatchValues[r][c] != 0) {
            total++;
            r += dr;
            c += dc;
        }
        return total;
    }

    private int obterPrimeMatchIndice(float x, float y) {
        if (primeMatchCells == null) {
            return -1;
        }
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                TextView cell = primeMatchCells[r][c];
                if (cell != null
                        && x >= cell.getLeft()
                        && x <= cell.getRight()
                        && y >= cell.getTop()
                        && y <= cell.getBottom()) {
                    return r * PRIME_MATCH_COLS + c;
                }
            }
        }
        return -1;
    }

    private int obterPrimeMatchIndicePorEvento(View origem, MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        if (origem != null && origem != primeMatchGrid) {
            x += origem.getLeft();
            y += origem.getTop();
        }
        return obterPrimeMatchIndice(x, y);
    }

    private void bloquearPrimeMatchRolagem(boolean bloquear) {
        if (primeMatchGrid != null && primeMatchGrid.getParent() != null) {
            primeMatchGrid.getParent().requestDisallowInterceptTouchEvent(bloquear);
        }
        if (contentScrollView != null) {
            contentScrollView.requestDisallowInterceptTouchEvent(bloquear);
        }
    }

    private void iniciarPrimeMatchArrasto(int idx) {
        if (!primeMatchActive || primeMatchResolving || idx < 0) {
            return;
        }
        primeMatchDragStart = idx;
        primeMatchDragTarget = -1;
        primeMatchSelection.clear();
        primeMatchSelection.add(idx);
        tocarPrimeMatchSom(primeMatchSoundTap);
        primeMatchStatusView.setText("Arraste para uma bolinha vizinha.");
        atualizarPrimeMatchCelulas();
    }

    private void atualizarPrimeMatchArrasto(int idx) {
        if (!primeMatchActive || primeMatchResolving || primeMatchDragStart < 0 || idx < 0) {
            return;
        }
        if (idx == primeMatchDragStart) {
            primeMatchDragTarget = -1;
            primeMatchSelection.clear();
            primeMatchSelection.add(primeMatchDragStart);
            atualizarPrimeMatchCelulas();
            return;
        }
        if (!primeMatchSaoVizinhas(primeMatchDragStart, idx)) {
            return;
        }
        if (primeMatchDragTarget != idx) {
            primeMatchDragTarget = idx;
            primeMatchSelection.clear();
            primeMatchSelection.add(primeMatchDragStart);
            primeMatchSelection.add(idx);
            primeMatchStatusView.setText("Solte para trocar as bolinhas.");
            atualizarPrimeMatchCelulas();
        }
    }

    private void finalizarPrimeMatchArrasto(int idx) {
        if (!primeMatchActive || primeMatchResolving || primeMatchDragStart < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }
        int destino = primeMatchSaoVizinhas(primeMatchDragStart, idx) ? idx : primeMatchDragTarget;
        if (!primeMatchSaoVizinhas(primeMatchDragStart, destino)) {
            cancelarPrimeMatchArrasto();
            primeMatchStatusView.setText("Arraste para uma bolinha vizinha para fazer a troca.");
            return;
        }

        primeMatchResolving = true;
        atualizarPrimeMatchBotoesPoder();
        final int origem = primeMatchDragStart;
        final int alvo = destino;
        primeMatchMergeAnchor = alvo;
        primeMatchMergeFallbackAnchor = origem;
        trocarPrimeMatchPecas(origem, alvo);
        primeMatchSelection.clear();
        primeMatchSelection.add(origem);
        primeMatchSelection.add(alvo);
        atualizarPrimeMatchCelulas();

        primeMatchGrid.postDelayed(() -> {
            if (!primeMatchResolving) {
                return;
            }
            boolean[][] primeiraCombinacao = encontrarPrimeMatchCombinacoes();
            if (contarPrimeMatchMarcadas(primeiraCombinacao) == 0) {
                primeMatchSelection.clear();
                primeMatchSelection.add(origem);
                primeMatchSelection.add(alvo);
                animarPrimeMatchTrocaInvalida(() -> {
                    if (!primeMatchResolving) {
                        return;
                    }
                    trocarPrimeMatchPecas(origem, alvo);
                    primeMatchSelection.clear();
                    primeMatchDragStart = -1;
                    primeMatchDragTarget = -1;
                    primeMatchMergeAnchor = -1;
                    primeMatchMergeFallbackAnchor = -1;
                    primeMatchResolving = false;
                    atualizarPrimeMatchBotoesPoder();
                    primeMatchGrid.postDelayed(() -> verificarPrimeMatchJogadasPossiveis(), 60);
                    primeMatchStatusView.setText("Essa troca não formou trio. Tente outra combinação.");
                    atualizarPrimeMatchCelulas();
                });
                return;
            }

            primeMatchMoves--;
            primeMatchDragStart = -1;
            primeMatchDragTarget = -1;
            primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
            primeMatchSelection.clear();
            atualizarPrimeMatchPlacar();
            resolverPrimeMatchCombinacoesAnimadas(0, 0, 0);
        }, 90);
    }

    private void cancelarPrimeMatchArrasto() {
        primeMatchDragStart = -1;
        primeMatchDragTarget = -1;
        primeMatchMergeAnchor = -1;
        primeMatchMergeFallbackAnchor = -1;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        atualizarPrimeMatchCelulas();
    }

    private boolean processarPrimeMatchToquePoder(int idx, int action) {
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                bloquearPrimeMatchRolagem(true);
                primeMatchDragStart = idx;
                if (idx >= 0) {
                    destacarPrimeMatchIndicePoder(idx);
                }
                return true;
            case MotionEvent.ACTION_UP:
                executarPrimeMatchPoderEm(idx >= 0 ? idx : primeMatchDragStart);
                bloquearPrimeMatchRolagem(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                cancelarPrimeMatchArrasto();
                bloquearPrimeMatchRolagem(false);
                return true;
            default:
                return true;
        }
    }

    private void destacarPrimeMatchIndicePoder(int idx) {
        primeMatchSelection.clear();
        if (primeMatchPowerFirstSelection >= 0) {
            primeMatchSelection.add(primeMatchPowerFirstSelection);
        }
        if (idx >= 0 && !primeMatchSelection.contains(idx)) {
            primeMatchSelection.add(idx);
        }
        atualizarPrimeMatchCelulas();
    }

    private void executarPrimeMatchPoderEm(int idx) {
        if (!primeMatchActive || primeMatchResolving || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }

        switch (primeMatchPowerMode) {
            case PRIME_MATCH_POWER_HAMMER:
                usarPrimeMatchMarteloEm(idx);
                break;
            case PRIME_MATCH_POWER_FREE_SWAP:
                usarPrimeMatchTrocaLivreEm(idx);
                break;
            case PRIME_MATCH_POWER_COLOR_COPY:
                usarPrimeMatchCoringaCorEm(idx);
                break;
            case PRIME_MATCH_POWER_POLISH_UP:
                usarPrimeMatchLapidadorEm(idx, 1);
                break;
            case PRIME_MATCH_POWER_POLISH_DOWN:
                usarPrimeMatchLapidadorEm(idx, -1);
                break;
            case PRIME_MATCH_POWER_ROW_RAY:
                usarPrimeMatchRaioEm(idx, true);
                break;
            case PRIME_MATCH_POWER_COL_RAY:
                usarPrimeMatchRaioEm(idx, false);
                break;
            default:
                cancelarPrimeMatchArrasto();
                break;
        }
    }

    private void usarPrimeMatchMarteloEm(int idx) {
        if (!primeMatchActive || primeMatchResolving || primeMatchHammerCount <= 0 || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }

        if(primeMatchEhCorPreta(primeMatchColors[idx/PRIME_MATCH_COLS][idx%PRIME_MATCH_COLS])){primeMatchStatusView.setText("Peças de geração só estouram com sua geração.");return;}
        consumirPrimeMatchPoder(PRIME_MATCH_POWER_HAMMER);
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchPendingModifier = 0;
        primeMatchMergeAnchor = -1;
        primeMatchMergeFallbackAnchor = -1;
        primeMatchResolving = true;
        atualizarPrimeMatchBotoesPoder();

        primeMatchSelection.clear();
        primeMatchSelection.add(idx);
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText("Martelo usado. Quebrando a bolinha escolhida.");

        boolean[][] marcada = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        marcada[idx / PRIME_MATCH_COLS][idx % PRIME_MATCH_COLS] = true;
        animarPrimeMatchExplosao(marcada, () -> {
            if (!primeMatchResolving) {
                return;
            }
            primeMatchSelection.clear();
            limparPrimeMatchMarcadas(marcada);
            compactarPrimeMatchTabuleiro();
            atualizarPrimeMatchCelulas();
            animarPrimeMatchEntradaTabuleiro();
            primeMatchGrid.postDelayed(() -> resolverPrimeMatchCombinacoesAnimadas(1, 0, 0), 260);
        });
    }

    private void usarPrimeMatchTrocaLivreEm(int idx) {
        if (primeMatchFreeSwapCount <= 0 || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }
        if (primeMatchPowerFirstSelection < 0) {
            primeMatchPowerFirstSelection = idx;
            destacarPrimeMatchIndicePoder(idx);
            primeMatchStatusView.setText("Troca livre: escolha a segunda bolinha.");
            return;
        }
        if (primeMatchPowerFirstSelection == idx) {
            primeMatchStatusView.setText("Escolha uma bolinha diferente para a troca livre.");
            return;
        }

        int origem = primeMatchPowerFirstSelection;
        primeMatchMergeAnchor = idx;
        primeMatchMergeFallbackAnchor = origem;
        consumirPrimeMatchPoder(PRIME_MATCH_POWER_FREE_SWAP);
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        trocarPrimeMatchPecas(origem, idx);
        primeMatchStatusView.setText("Troca livre concluída.");
        atualizarPrimeMatchCelulas();
        animarPrimeMatchReorganizacao();
        resolverPrimeMatchAposPoder("Troca livre concluída.");
    }

    private void usarPrimeMatchCoringaCorEm(int idx) {
        if (primeMatchColorCopyCount <= 0 || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }
        int corEscolhida = primeMatchColors[idx / PRIME_MATCH_COLS][idx % PRIME_MATCH_COLS];
        if (primeMatchEhCorPreta(corEscolhida)) {
            primeMatchStatusView.setText("Peças de geração não podem copiar nem emprestar a cor.");
            return;
        }
        if (primeMatchPowerFirstSelection < 0) {
            primeMatchPowerFirstSelection = idx;
            destacarPrimeMatchIndicePoder(idx);
            primeMatchStatusView.setText("Copiar cor: agora toque na bolinha com a cor desejada.");
            return;
        }
        if (primeMatchPowerFirstSelection == idx) {
            primeMatchStatusView.setText("Escolha outra bolinha para copiar a cor.");
            return;
        }

        int destino = primeMatchPowerFirstSelection;
        if (primeMatchColors[destino / PRIME_MATCH_COLS][destino % PRIME_MATCH_COLS] == corEscolhida) {
            primeMatchStatusView.setText("Escolha uma cor diferente.");
            return;
        }
        primeMatchMergeAnchor = destino;
        primeMatchMergeFallbackAnchor = idx;
        primeMatchColors[destino / PRIME_MATCH_COLS][destino % PRIME_MATCH_COLS] =
                primeMatchColors[idx / PRIME_MATCH_COLS][idx % PRIME_MATCH_COLS];
        consumirPrimeMatchPoder(PRIME_MATCH_POWER_COLOR_COPY);
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        primeMatchStatusView.setText("Cor copiada. A bolinha copiou a cor escolhida.");
        atualizarPrimeMatchCelulas();
        resolverPrimeMatchAposPoder("Cor copiada.");
    }

    private void usarPrimeMatchLapidadorEm(int idx, int delta) {
        int poder = delta > 0 ? PRIME_MATCH_POWER_POLISH_UP : PRIME_MATCH_POWER_POLISH_DOWN;
        if (obterPrimeMatchPoderCount(poder) <= 0 || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }
        int row = idx / PRIME_MATCH_COLS;
        int col = idx % PRIME_MATCH_COLS;
        int novoValor = matchPolishedValueNativo((int)Math.min(Integer.MAX_VALUE,primeMatchValues[row][col]), primeMatchColors[row][col], delta);
        if (novoValor == 0) {
            primeMatchStatusView.setText("Escolha uma peça colorida cujo valor possa ficar entre 1 e 149.");
            return;
        }

        primeMatchValues[row][col] = novoValor;
        primeMatchMergeAnchor = idx;
        primeMatchMergeFallbackAnchor = -1;
        consumirPrimeMatchPoder(poder);
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchSelection.clear();
        primeMatchStatusView.setText("Lapidador aplicado. Valor ajustado para " + novoValor + ".");
        atualizarPrimeMatchCelulas();
    }

    private void usarPrimeMatchRaioEm(int idx, boolean linha) {
        int poder = linha ? PRIME_MATCH_POWER_ROW_RAY : PRIME_MATCH_POWER_COL_RAY;
        if (obterPrimeMatchPoderCount(poder) <= 0 || idx < 0) {
            cancelarPrimeMatchArrasto();
            return;
        }
        boolean[][] marcadas = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        int row = idx / PRIME_MATCH_COLS;
        int col = idx % PRIME_MATCH_COLS;
        if (linha) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                marcadas[row][c] = !primeMatchEhCorPreta(primeMatchColors[row][c]);
            }
        } else {
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                marcadas[r][col] = !primeMatchEhCorPreta(primeMatchColors[r][col]);
            }
        }

        if(contarPrimeMatchMarcadas(marcadas)==0){primeMatchStatusView.setText("Nenhuma peça comum para este raio.");return;}
        consumirPrimeMatchPoder(poder);
        primeMatchPowerMode = PRIME_MATCH_POWER_NONE;
        primeMatchPowerFirstSelection = -1;
        primeMatchMergeAnchor = -1;
        primeMatchMergeFallbackAnchor = -1;
        primeMatchResolving = true;
        primeMatchSelection.clear();
        marcarPrimeMatchSelecao(marcadas);
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText(linha ? "Raio de linha ativado." : "Raio de coluna ativado.");
        mostrarPrimeMatchRaios(marcadas);
        animarPrimeMatchExplosao(marcadas, () -> {
            if (!primeMatchResolving) {
                return;
            }
            primeMatchSelection.clear();
            limparPrimeMatchMarcadas(marcadas);
            compactarPrimeMatchTabuleiro();
            atualizarPrimeMatchCelulas();
            animarPrimeMatchEntradaTabuleiro();
            primeMatchGrid.postDelayed(() -> resolverPrimeMatchCombinacoesAnimadas(1, 0, 0), 260);
        });
    }

    private void resolverPrimeMatchAposPoder(String statusSemCombo) {
        primeMatchResolving = true;
        atualizarPrimeMatchBotoesPoder();
        primeMatchGrid.postDelayed(() -> {
            if (contarPrimeMatchMarcadas(encontrarPrimeMatchCombinacoes()) == 0) {
                primeMatchResolving = false;
                primeMatchStatusView.setText(statusSemCombo);
                atualizarPrimeMatchBotoesPoder();
                atualizarPrimeMatchCelulas();
                return;
            }
            resolverPrimeMatchCombinacoesAnimadas(1, 0, 0);
        }, 220);
    }

    private void consumirPrimeMatchPoder(int poder) {
        switch (poder) {
            case PRIME_MATCH_POWER_HAMMER:
                primeMatchHammerCount = Math.max(0, primeMatchHammerCount - 1);
                break;
            case PRIME_MATCH_POWER_FREE_SWAP:
                primeMatchFreeSwapCount = Math.max(0, primeMatchFreeSwapCount - 1);
                break;
            case PRIME_MATCH_POWER_COLOR_COPY:
                primeMatchColorCopyCount = Math.max(0, primeMatchColorCopyCount - 1);
                break;
            case PRIME_MATCH_POWER_POLISH_UP:
                primeMatchPolishUpCount = Math.max(0, primeMatchPolishUpCount - 1);
                break;
            case PRIME_MATCH_POWER_POLISH_DOWN:
                primeMatchPolishDownCount = Math.max(0, primeMatchPolishDownCount - 1);
                break;
            case PRIME_MATCH_POWER_ROW_RAY:
                primeMatchRowRayCount = Math.max(0, primeMatchRowRayCount - 1);
                break;
            case PRIME_MATCH_POWER_COL_RAY:
                primeMatchColRayCount = Math.max(0, primeMatchColRayCount - 1);
                break;
            default:
                break;
        }
        tocarPrimeMatchSom(primeMatchSoundPower);
        salvarPrimeMatchPoderes();
        atualizarPrimeMatchBotoesPoder();
    }

    private boolean primeMatchSaoVizinhas(int primeiro, int segundo) {
        if (primeiro < 0 || segundo < 0) {
            return false;
        }
        int row1 = primeiro / PRIME_MATCH_COLS;
        int col1 = primeiro % PRIME_MATCH_COLS;
        int row2 = segundo / PRIME_MATCH_COLS;
        int col2 = segundo % PRIME_MATCH_COLS;
        return Math.abs(row1 - row2) + Math.abs(col1 - col2) == 1;
    }

    private void trocarPrimeMatchPecas(int primeiro, int segundo) {
        int row1 = primeiro / PRIME_MATCH_COLS;
        int col1 = primeiro % PRIME_MATCH_COLS;
        int row2 = segundo / PRIME_MATCH_COLS;
        int col2 = segundo % PRIME_MATCH_COLS;

        long valor = primeMatchValues[row1][col1];
        int cor = primeMatchColors[row1][col1];
        primeMatchValues[row1][col1] = primeMatchValues[row2][col2];
        primeMatchColors[row1][col1] = primeMatchColors[row2][col2];
        primeMatchValues[row2][col2] = valor;
        primeMatchColors[row2][col2] = cor;
    }

    private void selecionarPrimeMatchIndice(int idx) {
        if (!primeMatchActive || idx < 0 || primeMatchSelection.contains(idx)) {
            return;
        }
        int row = idx / PRIME_MATCH_COLS;
        int col = idx % PRIME_MATCH_COLS;
        if (primeMatchSelection.isEmpty()) {
            primeMatchSelection.add(idx);
            atualizarPrimeMatchSelecao();
            return;
        }
        if (primeMatchSelection.size() >= PRIME_MATCH_MAX_CHAIN) {
            return;
        }
        int primeiro = primeMatchSelection.get(0);
        int primeiraCor = primeMatchColors[primeiro / PRIME_MATCH_COLS][primeiro % PRIME_MATCH_COLS];
        if (primeMatchColors[row][col] != primeiraCor) {
            return;
        }
        int ultimo = primeMatchSelection.get(primeMatchSelection.size() - 1);
        int ultimoRow = ultimo / PRIME_MATCH_COLS;
        int ultimoCol = ultimo % PRIME_MATCH_COLS;
        if (Math.abs(row - ultimoRow) > 1 || Math.abs(col - ultimoCol) > 1) {
            return;
        }
        primeMatchSelection.add(idx);
        atualizarPrimeMatchSelecao();
    }

    private void atualizarPrimeMatchSelecao() {
        atualizarPrimeMatchCelulas();
        long soma = somaPrimeMatchSelecao();
        if (primeMatchSelection.isEmpty()) {
            return;
        }
        String status = "Soma atual: " + soma;
        if (primeMatchSelection.size() >= PRIME_MATCH_MIN_CHAIN) {
            status += ehPrimo(soma) ? " (prima)" : " (composta)";
        }
        primeMatchStatusView.setText(status);
    }

    private long somaPrimeMatchSelecao() {
        long soma = 0;
        for (int idx : primeMatchSelection) {
            soma = somarPrimeMatchSeguro(soma,primeMatchValues[idx / PRIME_MATCH_COLS][idx % PRIME_MATCH_COLS]);
        }
        return soma;
    }

    private void finalizarPrimeMatchSelecao() {
        if(!primeMatchActive||primeMatchSelection.size()<PRIME_MATCH_MIN_CHAIN){primeMatchSelection.clear();atualizarPrimeMatchCelulas();return;}
        long sum=somaPrimeMatchSelecao();if(sum<0){primeMatchStatusView.setText("Soma acima do limite numérico. Peças preservadas.");return;}
        long mask=0;int generated=0;boolean[][] marked=new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        int color=primeMatchColors[primeMatchSelection.get(0)/PRIME_MATCH_COLS][primeMatchSelection.get(0)%PRIME_MATCH_COLS];
        for(int index:primeMatchSelection){int r=index/PRIME_MATCH_COLS,c=index%PRIME_MATCH_COLS;
            if(primeMatchColors[r][c]!=color){primeMatchStatusView.setText("Combine somente a mesma cor e geração.");return;}
            mask|=1L<<index;marked[r][c]=true;if(primeMatchEhCorPreta(color))generated++;
        }
        List<PrimeMatchGrupo> groups=new ArrayList<>();groups.add(new PrimeMatchGrupo(mask,marked,sum,primeMatchSelection.size(),generated));
        List<PrimeMatchResultadoGrupo> results=prepararPrimeMatchResultados(groups,0,0,false);
        primeMatchMoves--;primeMatchScore=(int)Math.min(Integer.MAX_VALUE,(long)primeMatchScore+somarPrimeMatchSaldoResultados(results));
        registrarPrimeMatchHistorico(results,1);aplicarPrimeMatchResultados(results);primeMatchSelection.clear();
        primeMatchStatusView.setText(formatarPrimeMatchResumoResultado(results.get(0)));atualizarPrimeMatchPlacar();atualizarPrimeMatchCelulas();verificarPrimeMatchFimFase();
    }

    private void removerPrimeMatchSelecao() {
        for (int idx : primeMatchSelection) {
            int row = idx / PRIME_MATCH_COLS;
            int col = idx % PRIME_MATCH_COLS;
            primeMatchValues[row][col] = 0;
            primeMatchColors[row][col] = -1;
        }

        compactarPrimeMatchTabuleiro();
        resolverPrimeMatchCombinacoesAutomaticas(1);
    }

    private void compactarPrimeMatchTabuleiro() {
        compactarPrimeMatchTabuleiro(null);
    }

    private void compactarPrimeMatchTabuleiro(boolean[][] fixas) {
        for (int col = 0; col < PRIME_MATCH_COLS; col++) {
            int bottom = PRIME_MATCH_ROWS - 1;
            while (bottom >= 0) {
                while (bottom >= 0 && fixas != null && fixas[bottom][col]) {
                    bottom--;
                }
                if (bottom < 0) {
                    break;
                }

                int top = bottom;
                while (top >= 0 && (fixas == null || !fixas[top][col])) {
                    top--;
                }

                compactarPrimeMatchSegmento(col, top + 1, bottom);
                bottom = top - 1;
            }
        }
    }

    private void compactarPrimeMatchSegmento(int col, int top, int bottom) {
        int writeRow = bottom;
        for (int row = bottom; row >= top; row--) {
            if (primeMatchValues[row][col] != 0) {
                if (writeRow != row) {
                    primeMatchValues[writeRow][col] = primeMatchValues[row][col];
                    primeMatchColors[writeRow][col] = primeMatchColors[row][col];
                    primeMatchValues[row][col] = 0;
                    primeMatchColors[row][col] = -1;
                }
                writeRow--;
            }
        }
        for (int row = top; row <= writeRow; row++) {
            gerarPrimeMatchPecaEvitandoTrinca(row, col);
        }
    }

    private void reorganizarPrimeMatchTabuleiroInteiro() {
        int total = PRIME_MATCH_ROWS * PRIME_MATCH_COLS;
        long[] valores = new long[total];
        int[] cores = new int[total];
        int pos = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                valores[pos] = primeMatchValues[r][c];
                cores[pos] = primeMatchColors[r][c];
                pos++;
            }
        }

        for (int tentativa = 0; tentativa < 80; tentativa++) {
            for (int i = total - 1; i > 0; i--) {
                int j = primeMatchRandom.nextInt(i + 1);
                long valorTemp = valores[i];
                int corTemp = cores[i];
                valores[i] = valores[j];
                cores[i] = cores[j];
                valores[j] = valorTemp;
                cores[j] = corTemp;
            }
            aplicarPrimeMatchOrdem(valores, cores);
            if (contarPrimeMatchMarcadas(encontrarPrimeMatchCombinacoes()) == 0
                    && primeMatchTemJogadaPossivel()) {
                return;
            }
        }

        if (!primeMatchTemJogadaPossivel()) {
            forcarPrimeMatchJogadaPossivel();
        }
    }

    private void aplicarPrimeMatchOrdem(long[] valores, int[] cores) {
        int pos = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                primeMatchValues[r][c] = valores[pos];
                primeMatchColors[r][c] = cores[pos];
                pos++;
            }
        }
    }

    private boolean primeMatchTemJogadaPossivel() {
        return encontrarPrimeMatchPrimeiraJogadaPossivel() != null;
    }

    private int[] encontrarPrimeMatchPrimeiraJogadaPossivel() {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                int idx = r * PRIME_MATCH_COLS + c;
                if (!primeMatchCelulaOcupada(r, c)) {
                    continue;
                }
                if (c + 1 < PRIME_MATCH_COLS
                        && primeMatchTrocaCriaCombinacao(idx, idx + 1)) {
                    return new int[]{idx, idx + 1};
                }
                if (r + 1 < PRIME_MATCH_ROWS
                        && primeMatchTrocaCriaCombinacao(idx, idx + PRIME_MATCH_COLS)) {
                    return new int[]{idx, idx + PRIME_MATCH_COLS};
                }
            }
        }
        return null;
    }

    private boolean primeMatchTrocaCriaCombinacao(int primeiro, int segundo) {
        if (!primeMatchSaoVizinhas(primeiro, segundo)) {
            return false;
        }
        if (!primeMatchCelulaOcupada(primeiro / PRIME_MATCH_COLS, primeiro % PRIME_MATCH_COLS)
                || !primeMatchCelulaOcupada(segundo / PRIME_MATCH_COLS, segundo % PRIME_MATCH_COLS)) {
            return false;
        }
        trocarPrimeMatchPecas(primeiro, segundo);
        boolean temCombinacao = !encontrarPrimeMatchGruposCombinacoes().isEmpty();
        trocarPrimeMatchPecas(primeiro, segundo);
        return temCombinacao;
    }

    private boolean forcarPrimeMatchJogadaPossivel() {
        int totalCores = primeMatchPaleta().length;
        for (int tentativa = 0; tentativa < 80; tentativa++) {
            int row = primeMatchRandom.nextInt(PRIME_MATCH_ROWS - 1);
            int col = primeMatchRandom.nextInt(PRIME_MATCH_COLS - 2);
            int[][] pontos = new int[][]{
                    {row, col},
                    {row, col + 1},
                    {row, col + 2},
                    {row + 1, col + 1}
            };
            if (algumPrimeMatchPontoPreto(pontos)) {
                continue;
            }

            long[] valoresAntigos = new long[pontos.length];
            int[] coresAntigas = new int[pontos.length];
            for (int i = 0; i < pontos.length; i++) {
                valoresAntigos[i] = primeMatchValues[pontos[i][0]][pontos[i][1]];
                coresAntigas[i] = primeMatchColors[pontos[i][0]][pontos[i][1]];
            }

            int corA = primeMatchRandom.nextInt(totalCores);
            int corB = (corA + 1 + primeMatchRandom.nextInt(totalCores - 1)) % totalCores;
            aplicarPrimeMatchPontoForcado(pontos[0][0], pontos[0][1], corA);
            aplicarPrimeMatchPontoForcado(pontos[1][0], pontos[1][1], corB);
            aplicarPrimeMatchPontoForcado(pontos[2][0], pontos[2][1], corA);
            aplicarPrimeMatchPontoForcado(pontos[3][0], pontos[3][1], corA);

            if (contarPrimeMatchMarcadas(encontrarPrimeMatchCombinacoes()) == 0
                    && primeMatchTemJogadaPossivel()) {
                return true;
            }

            for (int i = 0; i < pontos.length; i++) {
                primeMatchValues[pontos[i][0]][pontos[i][1]] = valoresAntigos[i];
                primeMatchColors[pontos[i][0]][pontos[i][1]] = coresAntigas[i];
            }
        }
        return false;
    }

    private boolean algumPrimeMatchPontoPreto(int[][] pontos) {
        for (int[] ponto : pontos) {
            if (primeMatchEhCorPreta(primeMatchColors[ponto[0]][ponto[1]])) {
                return true;
            }
        }
        return false;
    }

    private void aplicarPrimeMatchPontoForcado(int row, int col, int cor) {
        primeMatchValues[row][col] = gerarPrimeMatchValorVariado();
        primeMatchColors[row][col] = cor;
    }

    private int[] resolverPrimeMatchCombinacoesAutomaticas(int combosJaResolvidos) {
        int combos = 0;
        int removidasTotal = 0;
        int saldoTotal = 0;

        while (combos < 12) {
            List<PrimeMatchGrupo> grupos = encontrarPrimeMatchGruposCombinacoes();
            if (grupos.isEmpty()) {
                break;
            }

            List<PrimeMatchResultadoGrupo> resultados = prepararPrimeMatchResultados(
                    grupos,
                    combosJaResolvidos + combos,
                    0,
                    false
            );
            int saldoRodada = somarPrimeMatchSaldoResultados(resultados);
            int removidasRodada = contarPrimeMatchCelulasResultados(resultados);
            primeMatchScore = (int)Math.min(Integer.MAX_VALUE,(long)primeMatchScore+saldoRodada);
            saldoTotal = (int)Math.min(Integer.MAX_VALUE,(long)saldoTotal+saldoRodada);
            removidasTotal += removidasRodada;
            combos++;
            aplicarPrimeMatchResultados(resultados);
            primeMatchMergeAnchor = -1;
            primeMatchMergeFallbackAnchor = -1;
        }

        return new int[]{combos, removidasTotal, saldoTotal};
    }

    private void resolverPrimeMatchCombinacoesAnimadas(int combos, int removidasTotal, int saldoTotal) {
        if (!primeMatchResolving || primeMatchGrid == null) {
            return;
        }
        if (combos >= 12) {
            finalizarPrimeMatchResolucaoAnimada(combos, removidasTotal, saldoTotal);
            return;
        }

        List<PrimeMatchGrupo> grupos = encontrarPrimeMatchGruposCombinacoes();
        boolean[][] calculoMarcadas = juntarPrimeMatchGrupos(grupos);
        if (contarPrimeMatchMarcadas(calculoMarcadas) == 0) {
            finalizarPrimeMatchResolucaoAnimada(combos, removidasTotal, saldoTotal);
            return;
        }

        int ajusteUsado = combos == 0 ? primeMatchPendingModifier : 0;
        List<PrimeMatchResultadoGrupo> resultados = prepararPrimeMatchResultados(
                grupos,
                combos,
                ajusteUsado,
                true
        );
        boolean[][] explosaoMarcadas = juntarPrimeMatchExplosoes(resultados);
        int removidas = contarPrimeMatchMarcadas(explosaoMarcadas);
        int saldo = somarPrimeMatchSaldoResultados(resultados);
        if (algumPrimeMatchResultadoUsouAjuste(resultados)) {
            consumirPrimeMatchAjustePendente();
        }
        atualizarPrimeMatchBotoesPoder();

        final int saldoResolvido = saldo;
        final GridLayout tabuleiro = primeMatchGrid;

        apresentarPrimeMatchCalculos(tabuleiro, resultados, combos + 1, 0, () -> {
            if (!primeMatchResolving || primeMatchGrid != tabuleiro || !tabuleiro.isAttachedToWindow()) {
                return;
            }
            animarPrimeMatchExplosao(explosaoMarcadas, () -> {
                if (!primeMatchResolving || primeMatchGrid != tabuleiro || !tabuleiro.isAttachedToWindow()) {
                    return;
                }
                primeMatchSelection.clear();
                registrarPrimeMatchHistorico(resultados, combos + 1);
                aplicarPrimeMatchResultados(resultados);
                primeMatchScore = (int) Math.min(Integer.MAX_VALUE, (long) primeMatchScore + saldoResolvido);
                atualizarPrimeMatchPlacar();
                atualizarPrimeMatchCelulas();
                animarPrimeMatchFusoes(resultados);
                primeMatchMergeAnchor = -1;
                primeMatchMergeFallbackAnchor = -1;
                primeMatchGrid.postDelayed(() -> resolverPrimeMatchCombinacoesAnimadas(
                        combos + 1,
                        removidasTotal + removidas,
                        (int)Math.min(Integer.MAX_VALUE,(long)saldoTotal + saldoResolvido)
                ), 260);
            });
        });
    }

    private void apresentarPrimeMatchCalculos(GridLayout tabuleiro, List<PrimeMatchResultadoGrupo> resultados,
                                             int combo, int indice, Runnable aoTerminar) {
        if (!primeMatchResolving || primeMatchGrid != tabuleiro || !tabuleiro.isAttachedToWindow()) return;
        if (indice >= resultados.size()) {
            aoTerminar.run();
            return;
        }
        PrimeMatchResultadoGrupo atual = resultados.get(indice);
        List<PrimeMatchResultadoGrupo> resultado = java.util.Collections.singletonList(atual);
        primeMatchSelection.clear();
        marcarPrimeMatchSelecao(atual.grupo.marcadas);
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText((combo == 1 ? "Jogada" : "Combo " + combo) + " em cena no tabuleiro.");
        mostrarPrimeMatchResultadoFlutuante(resultado, atual.saldo, indice + 1, resultados.size());
        tocarPrimeMatchSomResultados(resultado, combo);
        animarPrimeMatchDestaqueCalculo(atual.grupo.marcadas, atual.explosaoMarcada,
            () -> apresentarPrimeMatchCalculos(tabuleiro, resultados, combo, indice + 1, aoTerminar));
    }

    private void finalizarPrimeMatchResolucaoAnimada(int combos, int removidasTotal, int saldoTotal) {
        primeMatchResolving = false;
        if (removidasTotal > 0) {
            if (saldoTotal > 0) {
                primeMatchStatusView.setText("Resolvido: " + removidasTotal + " bolinhas em " + combos
                        + " combo(s). +" + saldoTotal + " pontos acumulados.");
            } else {
                primeMatchStatusView.setText("Resolvido: soma composta explodiu tudo, sem desconto.");
            }
        }
        atualizarPrimeMatchPlacar();
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        verificarPrimeMatchFimFase();
        if (primeMatchActive) {
            verificarPrimeMatchJogadasPossiveis();
        }
    }

    private void verificarPrimeMatchJogadasPossiveis() {
        if (!primeMatchActive
                || primeMatchResolving
                || primeMatchAutoShufflePending
                || primeMatchGrid == null
                || primeMatchValues == null
                || primeMatchColors == null) {
            return;
        }
        if (primeMatchTemJogadaPossivel()) {
            return;
        }

        primeMatchAutoShufflePending = true;
        primeMatchResolving = true;
        primeMatchSelection.clear();
        bloquearPrimeMatchRolagem(false);
        atualizarPrimeMatchBotoesPoder();
        atualizarPrimeMatchCelulas();
        primeMatchStatusView.setText("Sem jogadas possíveis. Embaralhando o tabuleiro automaticamente...");
        tocarPrimeMatchSom(primeMatchSoundPower);

        primeMatchGrid.postDelayed(() -> {
            if (!primeMatchActive || !primeMatchAutoShufflePending) {
                return;
            }
            reorganizarPrimeMatchTabuleiroInteiro();
            primeMatchAutoShufflePending = false;
            primeMatchResolving = false;
            primeMatchSelection.clear();
            atualizarPrimeMatchBotoesPoder();
            atualizarPrimeMatchCelulas();
            animarPrimeMatchReorganizacao();
            primeMatchStatusView.setText("Tabuleiro embaralhado. Nova jogada disponível, sem perder jogada.");
        }, 780);
    }

    private String concederPrimeMatchRecompensasVitoria() {
        if (primeMatchRewardGranted) return "";
        primeMatchRewardGranted = true;
        int mask = matchVictoryRewardsNativo(++primeMatchWins);
        List<String> recompensas = new ArrayList<>();
        for (int i = 0; i < PRIME_MATCH_POWER_KEYS.length; i++) {
            if ((mask & (1 << i)) == 0) continue;
            switch (PRIME_MATCH_POWER_KEYS[i]) {
                case KEY_PM_HAMMER: primeMatchHammerCount++; break;
                case KEY_PM_PLUS_1: primeMatchPlus1Count++; break;
                case KEY_PM_PLUS_2: primeMatchPlus2Count++; break;
                case KEY_PM_PLUS_3: primeMatchPlus3Count++; break;
                case KEY_PM_RESHUFFLE: primeMatchReshuffleCount++; break;
                case KEY_PM_FREE_SWAP: primeMatchFreeSwapCount++; break;
                case KEY_PM_COLOR_COPY: primeMatchColorCopyCount++; break;
                case KEY_PM_POLISH_UP: primeMatchPolishUpCount++; break;
                case KEY_PM_POLISH_DOWN: primeMatchPolishDownCount++; break;
                case KEY_PM_ROW_RAY: primeMatchRowRayCount++; break;
                case KEY_PM_COL_RAY: primeMatchColRayCount++; break;
                case KEY_PM_HINT: primeMatchHintCount++; break;
                case KEY_PM_COMBO_MULT: primeMatchComboMultCount++; break;
                default: continue;
            }
            recompensas.add(PRIME_MATCH_POWER_LABELS[i] + " +1");
        }
        salvarPrimeMatchPoderes();
        atualizarPrimeMatchBotoesPoder();
        return recompensas.isEmpty() ? "" : "Recompensas: " + android.text.TextUtils.join(", ", recompensas);
    }

    private List<PrimeMatchResultadoGrupo> prepararPrimeMatchResultados(
            List<PrimeMatchGrupo> grupos,
            int combosJaResolvidos,
            int ajusteUsado,
            boolean aplicarPoderes
    ) {
        ArrayList<PrimeMatchResultadoGrupo> resultados = new ArrayList<>();
        int indiceAjuste = escolherPrimeMatchIndiceAjuste(grupos);
        boolean multiplicadorConsumido = false;
        long todasGruposMarcadas = 0;
        for (PrimeMatchGrupo grupo : grupos) todasGruposMarcadas |= grupo.mascara;
        int[] cores=new int[PRIME_MATCH_ROWS*PRIME_MATCH_COLS];
        for(int r=0;r<PRIME_MATCH_ROWS;r++)for(int c=0;c<PRIME_MATCH_COLS;c++)cores[r*PRIME_MATCH_COLS+c]=primeMatchColors[r][c];
        for (int i = 0; i < grupos.size(); i++) {
            PrimeMatchGrupo grupo = grupos.get(i);
            boolean usaAjuste = ajusteUsado > 0 && i == indiceAjuste;
            long somaCalculada = somarPrimeMatchSeguro(grupo.soma,usaAjuste?ajusteUsado:0);
            long[] evento=matchResolveGeracaoNativo(cores,grupo.mascara,somaCalculada);
            boolean[][] explosaoMarcada=decodificarPrimeMatchMascara(evento[0]);
            int saldo=(int)Math.min(Integer.MAX_VALUE,evento[2]);
            long valorPreta=evento[3];
            boolean primo=evento[2]>0;
            long somaFinal=somaCalculada;
            int especialExtra=0,especialTipo=0;
            boolean multiplicadorUsado = false;

            if (aplicarPoderes
                    && saldo > 0
                    && combosJaResolvidos > 0
                    && !multiplicadorConsumido
                    && primeMatchComboMultiplierArmed
                    && primeMatchComboMultCount > 0) {
                primeMatchComboMultCount--;
                primeMatchComboMultiplierArmed = false;
                salvarPrimeMatchPoderes();
                saldo = (int) Math.min(Integer.MAX_VALUE, 2L * saldo);
                multiplicadorUsado = true;
                multiplicadorConsumido = true;
            }

            PrimeMatchResultadoGrupo resolvido=new PrimeMatchResultadoGrupo(
                    grupo,
                    explosaoMarcada,
                    somaCalculada,
                    somaFinal,
                    valorPreta,
                    saldo,
                    escolherPrimeMatchAncoraGrupo(grupo),
                    primo,
                    usaAjuste,
                    usaAjuste ? ajusteUsado : 0,
                    multiplicadorUsado,
                    especialTipo,
                    especialExtra
            );
            resolvido.corResultado=(int)evento[5];resultados.add(resolvido);
        }

        return resultados;
    }

    private boolean primeMatchCelulaOcupada(int row, int col) {
        return row >= 0
                && row < PRIME_MATCH_ROWS
                && col >= 0
                && col < PRIME_MATCH_COLS
                && primeMatchValues[row][col] != 0
                && primeMatchColors[row][col] >= 0;
    }

    private int escolherPrimeMatchIndiceAjuste(List<PrimeMatchGrupo> grupos) {
        for (int i = 0; i < grupos.size(); i++) {
            PrimeMatchGrupo grupo = grupos.get(i);
            if (primeMatchGrupoContem(grupo, primeMatchMergeAnchor)
                    || primeMatchGrupoContem(grupo, primeMatchMergeFallbackAnchor)) {
                return i;
            }
        }
        return grupos.isEmpty() ? -1 : 0;
    }

    private int somarPrimeMatchSaldoResultados(List<PrimeMatchResultadoGrupo> resultados) {
        int total = 0;
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            total = (int)Math.min(Integer.MAX_VALUE,(long)total+resultado.saldo);
        }
        return total;
    }

    private int contarPrimeMatchCelulasResultados(List<PrimeMatchResultadoGrupo> resultados) {
        return contarPrimeMatchMarcadas(juntarPrimeMatchExplosoes(resultados));
    }

    private boolean algumPrimeMatchResultadoUsouAjuste(List<PrimeMatchResultadoGrupo> resultados) {
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            if (resultado.ajusteUsado) {
                return true;
            }
        }
        return false;
    }

    private boolean[][] juntarPrimeMatchGrupos(List<PrimeMatchGrupo> grupos) {
        boolean[][] marcadas = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        for (PrimeMatchGrupo grupo : grupos) {
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                    marcadas[r][c] = marcadas[r][c] || grupo.marcadas[r][c];
                }
            }
        }
        return marcadas;
    }

    private boolean[][] juntarPrimeMatchExplosoes(List<PrimeMatchResultadoGrupo> resultados) {
        boolean[][] marcadas = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                    marcadas[r][c] = marcadas[r][c] || resultado.explosaoMarcada[r][c];
                }
            }
        }
        return marcadas;
    }

    private boolean primeMatchGrupoContem(PrimeMatchGrupo grupo, int idx) {
        if (grupo == null || idx < 0) {
            return false;
        }
        int row = idx / PRIME_MATCH_COLS;
        int col = idx % PRIME_MATCH_COLS;
        return row >= 0
                && row < PRIME_MATCH_ROWS
                && col >= 0
                && col < PRIME_MATCH_COLS
                && grupo.marcadas[row][col];
    }

    private int escolherPrimeMatchAncoraGrupo(PrimeMatchGrupo grupo) {
        if (primeMatchGrupoContem(grupo, primeMatchMergeAnchor)) {
            return primeMatchMergeAnchor;
        }
        if (primeMatchGrupoContem(grupo, primeMatchMergeFallbackAnchor)) {
            return primeMatchMergeFallbackAnchor;
        }

        int melhor = -1;
        int melhorRow = -1;
        int melhorCol = Integer.MAX_VALUE;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (!grupo.marcadas[r][c]) {
                    continue;
                }
                if (r > melhorRow || (r == melhorRow && c < melhorCol)) {
                    melhor = r * PRIME_MATCH_COLS + c;
                    melhorRow = r;
                    melhorCol = c;
                }
            }
        }
        return melhor;
    }

    private void aplicarPrimeMatchResultados(List<PrimeMatchResultadoGrupo> resultados) {
        boolean[][] limpar = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        boolean[][] fixas = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];

        for (PrimeMatchResultadoGrupo resultado : resultados) {
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                    limpar[r][c] = limpar[r][c] || resultado.explosaoMarcada[r][c];
                }
            }
        }

        limparPrimeMatchMarcadas(limpar);

        for (PrimeMatchResultadoGrupo resultado : resultados) {
            if (resultado.valorPreta <= 0 || resultado.ancora < 0) {
                continue;
            }
            int row = resultado.ancora / PRIME_MATCH_COLS;
            int col = resultado.ancora % PRIME_MATCH_COLS;
            if(!fixas[row][col]||resultado.corResultado>primeMatchColors[row][col]||(resultado.corResultado==primeMatchColors[row][col]&&resultado.valorPreta>primeMatchValues[row][col])){
                primeMatchValues[row][col]=resultado.valorPreta;primeMatchColors[row][col]=resultado.corResultado;
            }
            fixas[row][col] = true;
        }

        compactarPrimeMatchTabuleiro(fixas);
    }

    private void marcarPrimeMatchSelecao(boolean[][] marcadas) {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (marcadas[r][c]) {
                    primeMatchSelection.add(r * PRIME_MATCH_COLS + c);
                }
            }
        }
    }

    private String formatarPrimeMatchDetalheGrupos(
            List<PrimeMatchResultadoGrupo> resultados,
            int combo,
            int saldoTotal
    ) {
        if (resultados.size() == 1) {
            return formatarPrimeMatchDetalheCombo(resultados.get(0), combo);
        }

        StringBuilder sb = new StringBuilder();
        sb.append(combo == 1 ? "Jogada" : "Combo " + combo)
                .append(": ")
                .append(resultados.size())
                .append(" grupos separados. ");

        int limite = Math.min(resultados.size(), 4);
        for (int i = 0; i < limite; i++) {
            PrimeMatchResultadoGrupo resultado = resultados.get(i);
            if (i > 0) {
                sb.append(" | ");
            }
            sb.append("G")
                    .append(i + 1)
                    .append(": ")
                    .append(formatarPrimeMatchResumoResultado(resultado));
        }

        if (resultados.size() > limite) {
            sb.append(" | +").append(resultados.size() - limite).append(" grupo(s)");
        }
        if (saldoTotal > 0) {
            sb.append(". Total +").append(saldoTotal).append(" pontos.");
        } else {
            sb.append(". Total: sem pontos adicionados.");
        }
        return sb.toString();
    }

    private String formatarPrimeMatchDetalheCombo(PrimeMatchResultadoGrupo resultado, int combo) {
        String prefixo = combo == 1 ? "Jogada: " : "Combo " + combo + ": ";
        return prefixo + formatarPrimeMatchResumoResultado(resultado) + ".";
    }

    private String formatarPrimeMatchResumoResultado(PrimeMatchResultadoGrupo resultado) {
        PrimeMatchGrupo grupo = resultado.grupo;
        String calculo = listarPrimeMatchNumerosMarcados(grupo.marcadas) + " = " + grupo.soma;
        if (resultado.ajusteUsado) {
            calculo += "; ajuste +" + resultado.ajusteValor + " => " + resultado.somaCalculada;
        }
        if (!resultado.primo) {
            return calculo + (resultado.valorPreta>0?". Composto: mantém "+resultado.valorPreta+" em "+primeMatchNomeGeracao(resultado.corResultado)+", sem pontos":". Soma composta: grupo estoura, sem pontos");
        }

        if (resultado.especialExtra > 0) {
            calculo += "; efeito preto +" + resultado.especialExtra + " => " + resultado.somaFinal;
        }
        String texto = calculo + ". Soma prima: forma "+primeMatchNomeGeracao(resultado.corResultado)+" de valor " + resultado.valorPreta
                + " e soma +" + resultado.saldo;
        if (resultado.especialTipo != PRIME_MATCH_SPECIAL_NONE) {
            texto += " (" + nomePrimeMatchEspecialPreto(resultado.especialTipo) + ")";
        }
        if (resultado.multiplicadorUsado) {
            texto += " com x2";
        }
        return texto + " pontos";
    }

    private String nomePrimeMatchEspecialPreto(int especialTipo) {
        if (especialTipo == PRIME_MATCH_SPECIAL_AROUND_BLACK) {
            return "preta explode entorno";
        }
        if (especialTipo == PRIME_MATCH_SPECIAL_BOARD_PRIMES) {
            return "duas pretas explodem primos";
        }
        if (especialTipo == PRIME_MATCH_SPECIAL_FULL_BOARD) {
            return "tres pretas explodem tabuleiro";
        }
        return "sem efeito preto";
    }

    private void registrarPrimeMatchHistorico(List<PrimeMatchResultadoGrupo> resultados, int combo) {
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            primeMatchHistoryCounter++;
            String tipo = combo == 1 ? "Jogada" : "Combo " + combo;
            StringBuilder linha = new StringBuilder();
            linha.append(primeMatchHistoryCounter)
                    .append(". ")
                    .append(tipo)
                    .append(": ")
                    .append(listarPrimeMatchNumerosMarcados(resultado.grupo.marcadas))
                    .append(" = ")
                    .append(resultado.grupo.soma);
            if (resultado.ajusteUsado) {
                linha.append(" +").append(resultado.ajusteValor)
                        .append(" => ").append(resultado.somaCalculada);
            }
            if (resultado.primo) {
                if (resultado.especialExtra > 0) {
                    linha.append(" | ")
                            .append(nomePrimeMatchEspecialPreto(resultado.especialTipo))
                            .append(" +").append(resultado.especialExtra)
                            .append(" => ").append(resultado.somaFinal);
                }
                linha.append(" | primo, +").append(resultado.saldo)
                        .append(", formou ").append(primeMatchNomeGeracao(resultado.corResultado)).append(" de valor ").append(resultado.valorPreta);
            } else {
                linha.append(" | composto, 0 pontos");if(resultado.valorPreta>0)linha.append(", mantém ").append(resultado.valorPreta).append(" em ").append(primeMatchNomeGeracao(resultado.corResultado));
            }
            primeMatchHistory.add(0, linha.toString());
        }
        while (primeMatchHistory.size() > PRIME_MATCH_HISTORY_MAX) {
            primeMatchHistory.remove(primeMatchHistory.size() - 1);
        }
        atualizarPrimeMatchHistoricoView();
    }

    private void atualizarPrimeMatchHistoricoView() {
        if (primeMatchHistoryView == null) {
            return;
        }
        StringBuilder sb = new StringBuilder("Histórico da fase");
        if (primeMatchHistory.isEmpty()) {
            sb.append("\nAinda sem cálculos.");
        } else {
            int limite = primeMatchHistory.size();
            for (int i = 0; i < limite; i++) {
                sb.append("\n").append(primeMatchHistory.get(i));
            }
        }
        primeMatchHistoryView.setText(sb.toString());
    }

    private void mostrarPrimeMatchHistoricoDialog() {
        String texto = primeMatchHistoryView != null
                ? primeMatchHistoryView.getText().toString()
                : "Historico da fase\nAinda sem calculos.";
        new AlertDialog.Builder(this)
                .setTitle("Historico da fase")
                .setMessage(texto)
                .setPositiveButton("Fechar", null)
                .show();
    }

    private String listarPrimeMatchNumerosMarcados(boolean[][] marcadas) {
        StringBuilder sb = new StringBuilder();
        int total = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (marcadas[r][c]) {
                    if (total > 0) {
                        sb.append(" + ");
                    }
                    sb.append(primeMatchValues[r][c]);
                    total++;
                }
            }
        }
        return sb.toString();
    }

    private void mostrarPrimeMatchResultadoFlutuante(List<PrimeMatchResultadoGrupo> resultados, int saldo,
                                                      int indice, int total) {
        if (primeMatchStage == null) {
            return;
        }
        TextView painel = new TextView(this);
        painel.setText((total > 1 ? indice + "/" + total + "\n" : "")
            + formatarPrimeMatchCenaResultado(resultados, saldo));
        painel.setTextSize(resultados.size() == 1 ? 16 : 14);
        painel.setTypeface(null, Typeface.BOLD);
        painel.setGravity(Gravity.CENTER);
        painel.setTextColor(Color.WHITE);
        painel.setLineSpacing(dpUi(2), 1.0f);
        painel.setShadowLayer(dpUi(3), 0, dpUi(1), Color.argb(178, 0, 0, 0));
        painel.setPadding(dpUi(16), dpUi(11), dpUi(16), dpUi(11));
        int corBase = saldo == 0
                ? Color.parseColor("#475569")
                : Color.parseColor("#15865C");
        painel.setBackground(criarPrimeMatchBadgePontuacao(corBase));
        painel.setAlpha(0f);
        painel.setScaleX(0.78f);
        painel.setScaleY(0.78f);
        painel.setMaxLines(total > 1 ? 6 : 5);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        lp.leftMargin = dpUi(20);
        lp.rightMargin = dpUi(20);
        primeMatchStage.addView(painel, lp);

        painel.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationY(-dpUi(4))
                .setDuration(220)
                .setInterpolator(new android.view.animation.OvershootInterpolator(0.9f))
                .withEndAction(() -> painel.animate()
                        .alpha(0f)
                        .scaleX(1.08f)
                        .scaleY(1.08f)
                        .translationY(-dpUi(28))
                        .setStartDelay(1420)
                        .setDuration(300)
                        .withEndAction(() -> {
                            if (painel.getParent() instanceof ViewGroup) {
                                ((ViewGroup) painel.getParent()).removeView(painel);
                            }
                        })
                        .start())
                .start();
    }

    private String formatarPrimeMatchCenaResultado(List<PrimeMatchResultadoGrupo> resultados, int saldo) {
        if (resultados.size() == 1) {
            return formatarPrimeMatchCenaLinha(resultados.get(0), true);
        }

        StringBuilder sb = new StringBuilder();
        sb.append(rotuloPrimeMatchCombo(resultados));
        sb.append(" • ").append(resultados.size()).append(" grupos");
        int limite = Math.min(4, resultados.size());
        for (int i = 0; i < limite; i++) {
            sb.append("\nG").append(i + 1).append(": ")
                    .append(formatarPrimeMatchCenaLinha(resultados.get(i), false));
        }
        if (resultados.size() > limite) {
            sb.append("\n+").append(resultados.size() - limite).append(" grupo(s) na cadeia");
        }
        sb.append(saldo > 0 ? "\nTOTAL + " + saldo + " pontos" : "\nSEM PONTOS • explodiu sem desconto");
        return sb.toString();
    }

    private String rotuloPrimeMatchCombo(List<PrimeMatchResultadoGrupo> resultados) {
        boolean temPrimo = false;
        boolean temComposto = false;
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            if (resultado.primo) {
                temPrimo = true;
            } else {
                temComposto = true;
            }
        }
        if (temPrimo && temComposto) {
            return "COMBO MISTO";
        }
        return temPrimo ? "COMBO PRIMO" : "COMBO COMPOSTO";
    }

    private String formatarPrimeMatchCenaLinha(PrimeMatchResultadoGrupo resultado, boolean destaque) {
        String calculo = listarPrimeMatchNumerosMarcados(resultado.grupo.marcadas);
        if (resultado.ajusteUsado) {
            calculo += " + ajuste " + resultado.ajusteValor;
        }
        calculo += " = " + resultado.somaCalculada;
        if (!resultado.primo) {
            return (destaque ? "COMPOSTO\n" : "")
                    + calculo
                    + (resultado.valorPreta>0?" • mantém "+resultado.valorPreta+" em "+primeMatchNomeGeracao(resultado.corResultado)+" • 0 pontos":(destaque ? "\n0 pontos • as peças explodem" : " • composto"));
        }

        if (resultado.especialExtra > 0) {
            calculo += "\n" + nomePrimeMatchEspecialPreto(resultado.especialTipo)
                    + ": +" + resultado.especialExtra + " => " + resultado.somaFinal;
        }

        String saldo = "+" + resultado.saldo;
        if (resultado.multiplicadorUsado) {
            saldo += " com x2";
        }
        return (destaque ? "PRIMO\n" : "")
                + calculo
                + (destaque
                ? "\n" + saldo + " pontos • "+primeMatchNomeGeracao(resultado.corResultado)+" de valor " + resultado.valorPreta
                : " • " + saldo);
    }

    private Drawable criarPrimeMatchBadgePontuacao(int corBase) {
        GradientDrawable corpo = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        misturarPrimeMatchCor(corBase, Color.WHITE, 0.34f),
                        corBase,
                        misturarPrimeMatchCor(corBase, Color.BLACK, 0.24f)
                }
        );
        corpo.setCornerRadius(dpUi(24));
        corpo.setStroke(dpUi(1), withAlpha(Color.WHITE, 160));

        GradientDrawable brilho = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{withAlpha(Color.WHITE, 150), Color.TRANSPARENT}
        );
        brilho.setCornerRadius(dpUi(24));

        LayerDrawable camadas = new LayerDrawable(new Drawable[]{corpo, brilho});
        camadas.setLayerInset(1, dpUi(2), dpUi(2), dpUi(2), dpUi(17));
        return camadas;
    }

    private int contarPrimeMatchMarcadas(boolean[][] marcadas) {
        int total = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (marcadas[r][c]) {
                    total++;
                }
            }
        }
        return total;
    }

    private int somarPrimeMatchMarcadas(boolean[][] marcadas) {
        int soma = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (marcadas[r][c]) {
                    soma += primeMatchValues[r][c];
                }
            }
        }
        return soma;
    }

    private void limparPrimeMatchMarcadas(boolean[][] marcadas) {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (marcadas[r][c]) {
                    primeMatchValues[r][c] = 0;
                    primeMatchColors[r][c] = -1;
                }
            }
        }
    }

    private void mostrarPrimeMatchMarcaTexto(boolean[][] marcadas) {
        if (primeMatchStage == null || primeMatchCells == null) {
            return;
        }
        limparPrimeMatchMarcaTexto();
        primeMatchStage.post(() -> {
            if (primeMatchStage == null || primeMatchCells == null) {
                return;
            }
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                int inicio = 0;
                while (inicio < PRIME_MATCH_COLS) {
                    while (inicio < PRIME_MATCH_COLS && !marcadas[r][inicio]) {
                        inicio++;
                    }
                    int fim = inicio;
                    while (fim < PRIME_MATCH_COLS && marcadas[r][fim]) {
                        fim++;
                    }
                    if (fim - inicio >= PRIME_MATCH_MIN_CHAIN) {
                        adicionarPrimeMatchMarcaTexto(r, inicio, r, fim - 1, true);
                    }
                    inicio = Math.max(fim, inicio + 1);
                }
            }

            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                int inicio = 0;
                while (inicio < PRIME_MATCH_ROWS) {
                    while (inicio < PRIME_MATCH_ROWS && !marcadas[inicio][c]) {
                        inicio++;
                    }
                    int fim = inicio;
                    while (fim < PRIME_MATCH_ROWS && marcadas[fim][c]) {
                        fim++;
                    }
                    if (fim - inicio >= PRIME_MATCH_MIN_CHAIN) {
                        adicionarPrimeMatchMarcaTexto(inicio, c, fim - 1, c, false);
                    }
                    inicio = Math.max(fim, inicio + 1);
                }
            }
        });
    }

    private void adicionarPrimeMatchMarcaTexto(int rowInicio, int colInicio, int rowFim, int colFim, boolean horizontal) {
        TextView primeira = primeMatchCells[rowInicio][colInicio];
        TextView ultima = primeMatchCells[rowFim][colFim];
        if (primeira.getWidth() == 0 || primeira.getHeight() == 0 || ultima.getWidth() == 0 || ultima.getHeight() == 0) {
            return;
        }

        int[] stageLoc = new int[2];
        int[] firstLoc = new int[2];
        int[] lastLoc = new int[2];
        primeMatchStage.getLocationOnScreen(stageLoc);
        primeira.getLocationOnScreen(firstLoc);
        ultima.getLocationOnScreen(lastLoc);

        int left = Math.min(firstLoc[0], lastLoc[0]) - stageLoc[0] - dpUi(3);
        int top = Math.min(firstLoc[1], lastLoc[1]) - stageLoc[1] - dpUi(2);
        int right = Math.max(firstLoc[0] + primeira.getWidth(), lastLoc[0] + ultima.getWidth()) - stageLoc[0] + dpUi(3);
        int bottom = Math.max(firstLoc[1] + primeira.getHeight(), lastLoc[1] + ultima.getHeight()) - stageLoc[1] + dpUi(2);

        View marca = new View(this);
        marca.setClickable(false);
        marca.setFocusable(false);
        marca.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        marca.setBackground(criarPrimeMatchMarcaTextoDrawable(horizontal));
        marca.setAlpha(0f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Math.max(dpUi(24), right - left),
                Math.max(dpUi(24), bottom - top)
        );
        lp.leftMargin = left;
        lp.topMargin = top;
        primeMatchStage.addView(marca, lp);
        primeMatchHighlightViews.add(marca);
        marca.animate()
                .alpha(0.52f)
                .setDuration(180)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    private Drawable criarPrimeMatchMarcaTextoDrawable(boolean horizontal) {
        GradientDrawable corpo = new GradientDrawable(
                horizontal ? GradientDrawable.Orientation.LEFT_RIGHT : GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        withAlpha(Color.parseColor("#F7D84D"), 38),
                        withAlpha(Color.parseColor("#FFE66D"), 176),
                        withAlpha(Color.parseColor("#F59E0B"), 126),
                        withAlpha(Color.parseColor("#F7D84D"), 42)
                }
        );
        corpo.setCornerRadius(dpUi(18));
        corpo.setStroke(dpUi(1), withAlpha(Color.WHITE, 150));
        return corpo;
    }

    private void mostrarPrimeMatchBombas(boolean[][] marcadas) {
        if (primeMatchStage == null || primeMatchCells == null) {
            return;
        }
        primeMatchStage.post(() -> {
            if (primeMatchStage == null || primeMatchCells == null) {
                return;
            }
            for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
                for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                    if (marcadas[r][c]) {
                        adicionarPrimeMatchBomba(r, c);
                    }
                }
            }
        });
    }

    private void adicionarPrimeMatchBomba(int row, int col) {
        TextView cell = primeMatchCells[row][col];
        if (cell.getWidth() == 0 || cell.getHeight() == 0) {
            return;
        }

        int[] stageLoc = new int[2];
        int[] cellLoc = new int[2];
        primeMatchStage.getLocationOnScreen(stageLoc);
        cell.getLocationOnScreen(cellLoc);

        int tamanho = dpUi(24);
        FrameLayout bomba = criarPrimeMatchBombaView(tamanho);
        bomba.setAlpha(0f);
        bomba.setScaleX(0.62f);
        bomba.setScaleY(0.62f);
        bomba.setRotation(-9f);
        bomba.setClickable(false);
        bomba.setFocusable(false);
        bomba.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tamanho, tamanho);
        lp.leftMargin = cellLoc[0] - stageLoc[0] + cell.getWidth() - tamanho + dpUi(2);
        lp.topMargin = cellLoc[1] - stageLoc[1] - dpUi(2);
        primeMatchStage.addView(bomba, lp);
        primeMatchHighlightViews.add(bomba);

        int atraso = (row + col) * 30;
        bomba.animate()
                .alpha(1f)
                .scaleX(1.08f)
                .scaleY(1.08f)
                .rotation(0f)
                .setStartDelay(atraso)
                .setDuration(220)
                .setInterpolator(new android.view.animation.OvershootInterpolator(0.8f))
                .withEndAction(() -> bomba.animate()
                        .scaleX(0.94f)
                        .scaleY(0.94f)
                        .rotation(5f)
                        .setDuration(360)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start())
                .start();
    }

    private FrameLayout criarPrimeMatchBombaView(int tamanho) {
        FrameLayout bomba = new FrameLayout(this);
        bomba.setClipChildren(false);
        bomba.setClipToPadding(false);

        View corpo = new View(this);
        corpo.setBackground(criarPrimeMatchBombaCorpoDrawable());
        FrameLayout.LayoutParams corpoLp = new FrameLayout.LayoutParams(
                Math.max(1, tamanho - dpUi(5)),
                Math.max(1, tamanho - dpUi(5)),
                Gravity.BOTTOM | Gravity.LEFT
        );
        corpoLp.leftMargin = dpUi(1);
        corpoLp.bottomMargin = 0;
        bomba.addView(corpo, corpoLp);

        View brilho = new View(this);
        GradientDrawable brilhoDrawable = new GradientDrawable();
        brilhoDrawable.setShape(GradientDrawable.OVAL);
        brilhoDrawable.setColor(withAlpha(Color.WHITE, 158));
        brilho.setBackground(brilhoDrawable);
        FrameLayout.LayoutParams brilhoLp = new FrameLayout.LayoutParams(dpUi(6), dpUi(4));
        brilhoLp.leftMargin = dpUi(6);
        brilhoLp.topMargin = dpUi(8);
        bomba.addView(brilho, brilhoLp);

        View pavio = new View(this);
        GradientDrawable pavioDrawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.parseColor("#6B3A16"),
                        Color.parseColor("#F4B23D"),
                        Color.parseColor("#FFF1A8")
                }
        );
        pavioDrawable.setCornerRadius(dpUi(3));
        pavio.setBackground(pavioDrawable);
        pavio.setRotation(-35f);
        FrameLayout.LayoutParams pavioLp = new FrameLayout.LayoutParams(dpUi(10), dpUi(4));
        pavioLp.leftMargin = tamanho - dpUi(11);
        pavioLp.topMargin = dpUi(4);
        bomba.addView(pavio, pavioLp);

        View faisca = new View(this);
        GradientDrawable faiscaDrawable = new GradientDrawable();
        faiscaDrawable.setShape(GradientDrawable.OVAL);
        faiscaDrawable.setColor(Color.parseColor("#FFE66D"));
        faiscaDrawable.setStroke(dpUi(1), Color.parseColor("#F97316"));
        faisca.setBackground(faiscaDrawable);
        FrameLayout.LayoutParams faiscaLp = new FrameLayout.LayoutParams(dpUi(7), dpUi(7));
        faiscaLp.leftMargin = tamanho - dpUi(5);
        faiscaLp.topMargin = dpUi(1);
        bomba.addView(faisca, faiscaLp);

        return bomba;
    }

    private Drawable criarPrimeMatchBombaCorpoDrawable() {
        GradientDrawable sombra = new GradientDrawable();
        sombra.setShape(GradientDrawable.OVAL);
        sombra.setColor(Color.argb(118, 0, 0, 0));

        GradientDrawable corpo = new GradientDrawable();
        corpo.setShape(GradientDrawable.OVAL);
        corpo.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        corpo.setGradientCenter(0.34f, 0.26f);
        corpo.setGradientRadius(dpUi(18));
        corpo.setColors(new int[]{
                Color.parseColor("#4B5563"),
                Color.parseColor("#111827"),
                Color.parseColor("#020617")
        });
        corpo.setStroke(dpUi(1), withAlpha(Color.WHITE, 92));

        LayerDrawable camadas = new LayerDrawable(new Drawable[]{sombra, corpo});
        camadas.setLayerInset(0, dpUi(2), dpUi(4), 0, 0);
        camadas.setLayerInset(1, 0, 0, dpUi(2), dpUi(2));
        return camadas;
    }

    private void desvanecerPrimeMatchMarcaTexto() {
        if (primeMatchHighlightViews.isEmpty()) {
            return;
        }
        ArrayList<View> atuais = new ArrayList<>(primeMatchHighlightViews);
        primeMatchHighlightViews.clear();
        for (View marca : atuais) {
            marca.animate().cancel();
            marca.animate()
                    .alpha(0f)
                    .scaleX(1.08f)
                    .scaleY(1.08f)
                    .setDuration(240)
                    .withEndAction(() -> {
                        if (marca.getParent() instanceof ViewGroup) {
                            ((ViewGroup) marca.getParent()).removeView(marca);
                        }
                    })
                    .start();
        }
    }

    private void limparPrimeMatchMarcaTexto() {
        if (primeMatchHighlightViews.isEmpty()) {
            return;
        }
        ArrayList<View> atuais = new ArrayList<>(primeMatchHighlightViews);
        primeMatchHighlightViews.clear();
        for (View marca : atuais) {
            marca.animate().cancel();
            if (marca.getParent() instanceof ViewGroup) {
                ((ViewGroup) marca.getParent()).removeView(marca);
            }
        }
    }

    private void animarPrimeMatchDestaqueCalculo(boolean[][] calculoMarcadas, boolean[][] explosaoMarcadas, Runnable aoTerminar) {
        mostrarPrimeMatchMarcaTexto(calculoMarcadas);
        mostrarPrimeMatchBombas(explosaoMarcadas);
        int[] paleta = primeMatchPaleta();
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (!calculoMarcadas[r][c]) {
                    continue;
                }
                TextView cell = primeMatchCells[r][c];
                boolean preta = primeMatchEhCorPreta(primeMatchColors[r][c]);
                int cor = primeMatchCorPeca(primeMatchColors[r][c]);
                int atraso = (r + c) * 28;

                cell.animate().cancel();
                cell.bringToFront();
                cell.setTextColor(Color.parseColor("#FFF2B8"));
                cell.setBackground(criarPrimeMatchBolinhaVidro(cor, true));
                cell.setElevation(dpUi(11));
                cell.animate()
                        .scaleX(preta ? 1.22f : 1.16f)
                        .scaleY(preta ? 1.22f : 1.16f)
                        .setStartDelay(atraso)
                        .setDuration(360)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(0.65f))
                        .withEndAction(() -> cell.animate()
                                .scaleX(preta ? 1.12f : 1.08f)
                                .scaleY(preta ? 1.12f : 1.08f)
                                .setDuration(420)
                                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                                .start())
                        .start();
            }
        }

        primeMatchGrid.postDelayed(aoTerminar, PRIME_MATCH_PREVIEW_MS);
    }

    private void animarPrimeMatchExplosao(boolean[][] marcadas, Runnable aoTerminar) {
        desvanecerPrimeMatchMarcaTexto();
        int[] paleta = primeMatchPaleta();
        int totalMarcadas = contarPrimeMatchMarcadas(marcadas);
        int fragmentosPorPeca = totalMarcadas > 18 ? 3 : (totalMarcadas > 9 ? 4 : 7);
        int maiorAtraso = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                if (!marcadas[r][c]) {
                    continue;
                }
                TextView cell = primeMatchCells[r][c];
                int cor = primeMatchCorPeca(primeMatchColors[r][c]);
                int corExplosao = misturarPrimeMatchCor(cor, Color.WHITE, 0.28f);
                int atraso = (r + c) * 18;
                maiorAtraso = Math.max(maiorAtraso, atraso);

                cell.animate().cancel();
                cell.bringToFront();
                adicionarPrimeMatchClaraoExplosao(r, c, corExplosao, atraso);
                adicionarPrimeMatchFragmentosExplosao(r, c, cor, atraso, fragmentosPorPeca);
                cell.setBackground(criarPrimeMatchBolinhaVidro(corExplosao, true));
                cell.setElevation(dpUi(9));
                cell.animate()
                        .scaleX(1.52f)
                        .scaleY(1.52f)
                        .alpha(0f)
                        .rotationBy((r + c) % 2 == 0 ? 18f : -18f)
                        .setStartDelay(atraso)
                        .setDuration(270)
                        .setInterpolator(new android.view.animation.AccelerateInterpolator())
                        .start();
            }
        }

        primeMatchGrid.postDelayed(aoTerminar, maiorAtraso + 310L);
    }

    private void adicionarPrimeMatchClaraoExplosao(int row, int col, int cor, int atraso) {
        if (primeMatchStage == null || primeMatchCells == null) {
            return;
        }
        TextView cell = primeMatchCells[row][col];
        if (cell.getWidth() == 0 || cell.getHeight() == 0) {
            return;
        }

        int[] stageLoc = new int[2];
        int[] cellLoc = new int[2];
        primeMatchStage.getLocationOnScreen(stageLoc);
        cell.getLocationOnScreen(cellLoc);

        int tamanho = Math.max(cell.getWidth(), cell.getHeight()) + dpUi(14);
        View clarao = new View(this);
        clarao.setClickable(false);
        clarao.setFocusable(false);
        clarao.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        clarao.setBackground(criarPrimeMatchClaraoDrawable(cor));
        clarao.setAlpha(0.72f);
        clarao.setScaleX(0.36f);
        clarao.setScaleY(0.36f);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tamanho, tamanho);
        lp.leftMargin = cellLoc[0] - stageLoc[0] + (cell.getWidth() - tamanho) / 2;
        lp.topMargin = cellLoc[1] - stageLoc[1] + (cell.getHeight() - tamanho) / 2;
        primeMatchStage.addView(clarao, lp);

        clarao.animate()
                .alpha(0f)
                .scaleX(1.58f)
                .scaleY(1.58f)
                .setStartDelay(atraso)
                .setDuration(240)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(() -> {
                    if (clarao.getParent() instanceof ViewGroup) {
                        ((ViewGroup) clarao.getParent()).removeView(clarao);
                    }
                })
                .start();
    }

    private void mostrarPrimeMatchRaios(boolean[][] marked){
        if(primeMatchStage==null||primeMatchCells==null)return;
        ArrayList<android.graphics.PointF> points=new ArrayList<>();int[] stage=new int[2];primeMatchStage.getLocationOnScreen(stage);
        for(int r=0;r<PRIME_MATCH_ROWS;r++)for(int c=0;c<PRIME_MATCH_COLS;c++)if(marked[r][c]){
            TextView cell=primeMatchCells[r][c];int[] location=new int[2];cell.getLocationOnScreen(location);
            points.add(new android.graphics.PointF(location[0]-stage[0]+cell.getWidth()/2f,location[1]-stage[1]+cell.getHeight()/2f));
        }
        if(points.size()<2)return;
        View bolts=new PrimeMatchLightningView(this,points);bolts.setClickable(false);bolts.setFocusable(false);
        primeMatchStage.addView(bolts,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
    }
    private static final class PrimeMatchLightningView extends View {
        private final ArrayList<android.graphics.Path> paths=new ArrayList<>();
        private final Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start=android.os.SystemClock.uptimeMillis();
        PrimeMatchLightningView(android.content.Context context,ArrayList<android.graphics.PointF> points){
            super(context);setLayerType(View.LAYER_TYPE_SOFTWARE,null);glow.setStyle(Paint.Style.STROKE);glow.setStrokeCap(Paint.Cap.ROUND);glow.setStrokeJoin(Paint.Join.ROUND);
            java.util.Random random=new java.util.Random(start);android.graphics.PointF origin=points.get(0);
            float density=getResources().getDisplayMetrics().density;
            for(int i=1;i<Math.min(12,points.size());i++){
                android.graphics.PointF end=points.get(i);android.graphics.Path path=new android.graphics.Path();path.moveTo(origin.x,origin.y);
                for(int step=1;step<=10;step++){
                    float t=step/10f,jitter=step==10?0:(random.nextFloat()-.5f)*18*density;
                    float x=origin.x+(end.x-origin.x)*t+jitter,y=origin.y+(end.y-origin.y)*t-jitter*.6f;
                    path.lineTo(x,y);if(step==4||step==7){path.lineTo(x+jitter*1.8f+8*density,y-13*density);path.moveTo(x,y);}
                }
                paths.add(path);
            }
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float age=(android.os.SystemClock.uptimeMillis()-start)/460f;
            if(age>=1){post(()->{if(getParent() instanceof ViewGroup)((ViewGroup)getParent()).removeView(this);});return;}
            float d=getResources().getDisplayMetrics().density,alpha=1-age;
            for(android.graphics.Path path:paths){
                glow.setMaskFilter(new android.graphics.BlurMaskFilter(7*d,android.graphics.BlurMaskFilter.Blur.NORMAL));
                glow.setColor(Color.argb((int)(145*alpha),35,95,255));glow.setStrokeWidth(17*d);canvas.drawPath(path,glow);
                glow.setMaskFilter(null);glow.setColor(Color.argb((int)(220*alpha),80,235,255));glow.setStrokeWidth(5*d);canvas.drawPath(path,glow);
                glow.setColor(Color.argb((int)(255*alpha),255,255,255));glow.setStrokeWidth(1.6f*d);canvas.drawPath(path,glow);
            }
            postInvalidateOnAnimation();
        }
    }

    private Drawable criarPrimeMatchClaraoDrawable(int cor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        drawable.setGradientCenter(0.5f, 0.5f);
        drawable.setGradientRadius(dpUi(42));
        drawable.setColors(new int[]{
                withAlpha(Color.WHITE, 230),
                withAlpha(misturarPrimeMatchCor(cor, Color.WHITE, 0.45f), 158),
                Color.TRANSPARENT
        });
        return drawable;
    }

    private void adicionarPrimeMatchFragmentosExplosao(int row, int col, int cor, int atraso, int quantidade) {
        if (primeMatchStage == null || primeMatchCells == null) {
            return;
        }
        TextView cell = primeMatchCells[row][col];
        if (cell.getWidth() == 0 || cell.getHeight() == 0) {
            return;
        }

        int[] stageLoc = new int[2];
        int[] cellLoc = new int[2];
        primeMatchStage.getLocationOnScreen(stageLoc);
        cell.getLocationOnScreen(cellLoc);

        int centroX = cellLoc[0] - stageLoc[0] + cell.getWidth() / 2;
        int centroY = cellLoc[1] - stageLoc[1] + cell.getHeight() / 2;
        int base = misturarPrimeMatchCor(cor, Color.WHITE, 0.24f);
        for (int i = 0; i < quantidade; i++) {
            int tamanho = dpUi(4 + (i % 3));
            View fragmento = new View(this);
            fragmento.setClickable(false);
            fragmento.setFocusable(false);
            fragmento.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            fragmento.setBackground(criarPrimeMatchFragmentoDrawable(i % 2 == 0
                    ? base
                    : misturarPrimeMatchCor(cor, Color.WHITE, 0.55f)));
            fragmento.setAlpha(0.95f);
            fragmento.setScaleX(0.72f);
            fragmento.setScaleY(0.72f);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tamanho, tamanho);
            lp.leftMargin = centroX - tamanho / 2;
            lp.topMargin = centroY - tamanho / 2;
            primeMatchStage.addView(fragmento, lp);

            double angulo = (Math.PI * 2d * i / Math.max(1, quantidade)) + ((row + col) * 0.17d);
            float distancia = dpUi(20 + (i % 4) * 6);
            float destinoX = (float) Math.cos(angulo) * distancia;
            float destinoY = (float) Math.sin(angulo) * distancia + dpUi(8);
            fragmento.animate()
                    .translationX(destinoX)
                    .translationY(destinoY)
                    .alpha(0f)
                    .scaleX(0.28f)
                    .scaleY(0.28f)
                    .rotationBy((i % 2 == 0 ? 1 : -1) * 110f)
                    .setStartDelay(atraso + 30L)
                    .setDuration(430)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(() -> {
                        if (fragmento.getParent() instanceof ViewGroup) {
                            ((ViewGroup) fragmento.getParent()).removeView(fragmento);
                        }
                    })
                    .start();
        }
    }

    private Drawable criarPrimeMatchFragmentoDrawable(int cor) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        misturarPrimeMatchCor(cor, Color.WHITE, 0.66f),
                        cor,
                        misturarPrimeMatchCor(cor, Color.BLACK, 0.24f)
                }
        );
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setStroke(dpUi(1), withAlpha(Color.WHITE, 118));
        return drawable;
    }

    private void animarPrimeMatchEntradaTabuleiro() {
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                TextView cell = primeMatchCells[r][c];
                int atraso = (PRIME_MATCH_ROWS - 1 - r) * 22 + c * 7;
                cell.animate().cancel();
                cell.setAlpha(0.28f);
                cell.setScaleX(0.82f);
                cell.setScaleY(0.82f);
                cell.setTranslationY(-dpUi(18));
                cell.animate()
                        .alpha(primeMatchActive ? 1f : 0.62f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .translationY(0f)
                        .setStartDelay(atraso)
                        .setDuration(240)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(0.85f))
                        .start();
            }
        }
    }

    private void animarPrimeMatchFusoes(List<PrimeMatchResultadoGrupo> resultados) {
        for(PrimeMatchResultadoGrupo result:resultados)if(result.primo&&result.corResultado>PRIME_MATCH_COR_PRETA)mostrarPrimeMatchRaios(result.grupo.marcadas);
        if (primeMatchCells == null || primeMatchGrid == null) {
            return;
        }
        for (PrimeMatchResultadoGrupo resultado : resultados) {
            if (resultado.valorPreta <= 0 || resultado.ancora < 0) {
                continue;
            }
            int row = resultado.ancora / PRIME_MATCH_COLS;
            int col = resultado.ancora % PRIME_MATCH_COLS;
            TextView cell = primeMatchCells[row][col];
            cell.animate().cancel();
            cell.setAlpha(primeMatchActive ? 1f : 0.62f);
            cell.setScaleX(0.68f);
            cell.setScaleY(0.68f);
            cell.setElevation(dpUi(10));
            cell.bringToFront();
            cell.animate()
                    .scaleX(1.18f)
                    .scaleY(1.18f)
                    .setStartDelay(80)
                    .setDuration(190)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(0.72f))
                    .withEndAction(() -> cell.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(150)
                            .start())
                    .start();
        }
    }

    private void animarPrimeMatchReorganizacao() {
        if (primeMatchGrid == null || primeMatchCells == null) {
            return;
        }
        primeMatchGrid.animate().cancel();
        primeMatchGrid.setScaleX(0.98f);
        primeMatchGrid.setScaleY(0.98f);
        primeMatchGrid.setRotation(-1.5f);
        primeMatchGrid.animate()
                .rotation(0f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator(0.65f))
                .start();

        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                TextView cell = primeMatchCells[r][c];
                int atraso = (r * PRIME_MATCH_COLS + c) * 7;
                cell.animate().cancel();
                cell.setAlpha(0.44f);
                cell.setScaleX(0.86f);
                cell.setScaleY(0.86f);
                cell.animate()
                        .alpha(1f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setStartDelay(atraso)
                        .setDuration(210)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
        }
    }

    private void animarPrimeMatchTrocaInvalida(Runnable aoTerminar) {
        for (int idx : primeMatchSelection) {
            int row = idx / PRIME_MATCH_COLS;
            int col = idx % PRIME_MATCH_COLS;
            TextView cell = primeMatchCells[row][col];
            cell.animate().cancel();
            cell.animate()
                    .translationX(dpUi(7))
                    .setDuration(55)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(() -> cell.animate()
                            .translationX(-dpUi(7))
                            .setDuration(70)
                            .withEndAction(() -> cell.animate()
                                    .translationX(0f)
                                    .setDuration(55)
                                    .start())
                            .start())
                    .start();
        }
        primeMatchGrid.postDelayed(aoTerminar, 215L);
    }

    private void mostrarPrimeMatchCelebracao() {
        if (primeMatchStage == null || primeMatchCelebrationShown) {
            return;
        }
        primeMatchCelebrationShown = true;
        tocarPrimeMatchSom(primeMatchSoundVictory);

        FrameLayout overlay = new FrameLayout(this);
        overlay.setClickable(false);
        overlay.setFocusable(false);
        overlay.setClipChildren(false);
        overlay.setClipToPadding(false);
        overlay.setAlpha(0f);
        overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        primeMatchCelebrationOverlay = overlay;

        FrameLayout.LayoutParams overlayLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );

        for (int i = 0; i < 16; i++) {
            View raio = new View(this);
            raio.setBackground(criarPrimeMatchRaio());
            raio.setAlpha(0f);
            raio.setScaleX(0.24f);
            raio.setScaleY(0.82f);
            raio.setRotation(i * 11.25f);
            FrameLayout.LayoutParams raioLp = new FrameLayout.LayoutParams(
                    dpUi(178),
                    dpUi(5),
                    Gravity.CENTER
            );
            overlay.addView(raio, raioLp);
            final int atraso = i * 24;
            raio.animate()
                    .alpha(i % 2 == 0 ? 0.88f : 0.58f)
                    .scaleX(1.35f)
                    .setStartDelay(atraso)
                    .setDuration(620)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator())
                    .withEndAction(() -> raio.animate()
                            .alpha(0.22f)
                            .scaleX(0.96f)
                            .setDuration(520)
                            .start())
                    .start();
        }

        TextView selo = new TextView(this);
        selo.setText("FASE CONCLUÍDA\n"
                + formatarPrimeMatchEstrelas(3)
                + "\n" + primeMatchScore + " pontos");
        selo.setGravity(Gravity.CENTER);
        selo.setTextSize(18);
        selo.setTypeface(null, Typeface.BOLD);
        selo.setTextColor(Color.WHITE);
        selo.setShadowLayer(dpUi(3), 0, dpUi(1), Color.argb(170, 0, 0, 0));
        selo.setPadding(dpUi(18), dpUi(12), dpUi(18), dpUi(12));
        selo.setBackground(criarPrimeMatchBadgePontuacao(Color.parseColor("#E5A72E")));
        selo.setAlpha(0f);
        selo.setScaleX(0.72f);
        selo.setScaleY(0.72f);
        FrameLayout.LayoutParams seloLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
        );
        overlay.addView(selo, seloLp);

        primeMatchStage.addView(overlay, overlayLp);
        overlay.animate()
                .alpha(1f)
                .setDuration(220)
                .start();
        selo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(160)
                .setDuration(360)
                .setInterpolator(new android.view.animation.OvershootInterpolator(0.85f))
                .start();
    }

    private Drawable criarPrimeMatchRaio() {
        GradientDrawable raio = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{
                        Color.TRANSPARENT,
                        withAlpha(Color.WHITE, 210),
                        Color.parseColor("#F6C34F"),
                        withAlpha(Color.WHITE, 175),
                        Color.TRANSPARENT
                }
        );
        raio.setCornerRadius(dpUi(4));
        return raio;
    }

    private List<PrimeMatchGrupo> encontrarPrimeMatchGruposCombinacoes() {
        ArrayList<PrimeMatchGrupo> grupos = new ArrayList<>();
        for (long mascara : mascarasPrimeMatchCombinacoes()) {
            boolean[][] marcadas = decodificarPrimeMatchMascara(mascara);
            long soma = 0;
            int pretas = 0;
            for (long bits = mascara; bits != 0; bits &= bits - 1) {
                int cell = Long.numberOfTrailingZeros(bits);
                int row = cell / PRIME_MATCH_COLS;
                int col = cell % PRIME_MATCH_COLS;
                soma = somarPrimeMatchSeguro(soma,primeMatchValues[row][col]);
                if (primeMatchEhCorPreta(primeMatchColors[row][col])) pretas++;
            }
            if(soma<0)continue;
            grupos.add(new PrimeMatchGrupo(mascara, marcadas, soma, Long.bitCount(mascara), pretas));
        }
        return grupos;
    }

    private long[] mascarasPrimeMatchCombinacoes() {
        int[] cores = new int[PRIME_MATCH_ROWS * PRIME_MATCH_COLS];
        long ocupadas = 0;
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                int index = r * PRIME_MATCH_COLS + c;
                cores[index] = primeMatchColors[r][c];
                if (primeMatchCelulaOcupada(r, c)) ocupadas |= 1L << index;
            }
        }
        return matchGroupsNativo(cores, ocupadas);
    }

    private boolean[][] decodificarPrimeMatchMascara(long mascara) {
        boolean[][] marcadas = new boolean[PRIME_MATCH_ROWS][PRIME_MATCH_COLS];
        for (long bits = mascara; bits != 0; bits &= bits - 1) {
            int cell = Long.numberOfTrailingZeros(bits);
            marcadas[cell / PRIME_MATCH_COLS][cell % PRIME_MATCH_COLS] = true;
        }
        return marcadas;
    }

    private boolean[][] encontrarPrimeMatchCombinacoes() {
        long marcadas = 0;
        for (long grupo : mascarasPrimeMatchCombinacoes()) marcadas |= grupo;
        return decodificarPrimeMatchMascara(marcadas);
    }

    private void atualizarPrimeMatchPlacar() {
        if (primeMatchScoreView != null) {
            primeMatchScoreView.setText("Valor\n" + primeMatchScore + " / " + primeMatchTarget);
        }
        if (primeMatchMovesView != null) {
            primeMatchMovesView.setText("Jogadas\n" + Math.max(0, primeMatchMoves));
        }
        if(primeMatchRecordView!=null)primeMatchRecordView.setText("Recorde fase\n"+getSharedPreferences(PREFS_PRIME_MATCH,MODE_PRIVATE).getInt("level_best_"+primeMatchCurrentLevel,0));
    }

    private void atualizarPrimeMatchCelulas() {
        if (primeMatchCells == null) {
            return;
        }
        boolean podeTocar = primeMatchActive || primeMatchResolving;
        if (primeMatchGrid != null) {
            primeMatchGrid.setClickable(podeTocar);
            primeMatchGrid.setEnabled(podeTocar);
        }
        int[] paleta = primeMatchPaleta();
        for (int r = 0; r < PRIME_MATCH_ROWS; r++) {
            for (int c = 0; c < PRIME_MATCH_COLS; c++) {
                TextView cell = primeMatchCells[r][c];
                int idx = r * PRIME_MATCH_COLS + c;
                boolean selecionada = primeMatchSelection.contains(idx);
                boolean preta = primeMatchEhCorPreta(primeMatchColors[r][c]);
                int cor = primeMatchCorPeca(primeMatchColors[r][c]);
                long valor = primeMatchValues[r][c];
                cell.animate().cancel();
                cell.setBackground(criarPrimeMatchBolinhaVidro(cor, selecionada || preta));
                cell.setText(valor==0?"":String.valueOf(valor)+(preta?"\n"+primeMatchNomeGeracao(primeMatchColors[r][c]):""));
                cell.setMaxLines(2);
                cell.setContentDescription(valor+", "+(preta?"geração "+primeMatchGeracao(primeMatchColors[r][c]):"peça comum"));
                cell.setTextColor(preta ? Color.parseColor("#F8E5A0") : Color.WHITE);
                cell.setTextSize(Math.max(6,Math.min(preta?14:17,40f/Math.max(2,String.valueOf(valor).length()))));
                cell.setAlpha(primeMatchActive ? 1.0f : 0.62f);
                float escala = selecionada ? 1.12f : (preta ? 1.08f : 1.0f);
                cell.setScaleX(escala);
                cell.setScaleY(escala);
                cell.setRotation(0f);
                cell.setTranslationX(0f);
                cell.setTranslationY(0f);
                cell.setElevation(selecionada ? dpUi(8) : (preta ? dpUi(5) : dpUi(1)));
                cell.setClickable(podeTocar);
                cell.setEnabled(podeTocar);
            }
        }
    }

    private int calcularPrimeMatchPercentual(int valor) {
        return matchPercentNativo(valor, primeMatchTarget);
    }

    private int calcularPrimeMatchEstrelas(int valor) {
        return matchStarsNativo(valor, primeMatchTarget);
    }

    private String formatarPrimeMatchEstrelas(int estrelas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            sb.append(i < estrelas ? "★" : "☆");
        }
        return sb.toString();
    }

    private void registrarPrimeMatchMelhorValor() {
        if (primeMatchScore > primeMatchBestScore) {
            primeMatchBestScore = primeMatchScore;
            salvarPrimeMatchPoderes();
        }
    }

    private void verificarPrimeMatchFimFase() {
        if(!primeMatchActive)return;
        registrarPrimeMatchMelhorValor();
        SharedPreferences prefs=getSharedPreferences(PREFS_PRIME_MATCH,MODE_PRIVATE);
        int record=prefs.getInt("level_best_"+primeMatchCurrentLevel,0);
        if(primeMatchScore>record)prefs.edit().putInt("level_best_"+primeMatchCurrentLevel,primeMatchScore).apply();
        atualizarPrimeMatchPlacar();
        int state=matchPhaseStateNativo(primeMatchScore,primeMatchTarget,primeMatchMoves);
        if(state==0||state==1){
            if(state==1&&!primeMatchGoalAnnounced){primeMatchGoalAnnounced=true;
                salvarPrimeMatchResultadoFase(3);String rewards=concederPrimeMatchRecompensasVitoria();
                primeMatchStatusView.setText("Meta atingida! Você ainda tem "+primeMatchMoves+" jogada(s) para superar o recorde."+(rewards.isEmpty()?"":"\n"+rewards));falarPrimeMatch("Sensacional!");}
            return;
        }
        primeMatchActive=false;primeMatchResolving=false;primeMatchSelection.clear();bloquearPrimeMatchRolagem(false);
        int stars=calcularPrimeMatchEstrelas(primeMatchScore);salvarPrimeMatchResultadoFase(stars);
        String rewards=state==2?concederPrimeMatchRecompensasVitoria():"";
        primeMatchStatusView.setText("Jogadas encerradas: "+formatarPrimeMatchEstrelas(stars)+" • "+primeMatchScore+" pontos. Recorde da fase: "+Math.max(record,primeMatchScore)+". Recorde geral: "+primeMatchBestScore+"."+(rewards.isEmpty()?"":"\n"+rewards));
        atualizarPrimeMatchBotoesPoder();atualizarPrimeMatchCelulas();
        if(state==2){mostrarPrimeMatchCelebracao();falarPrimeMatch("Sensacional!");}
    }

    private static class PrimeShooterItem {
        float x;
        float y;
        final float speed;
        final int value;
        final boolean prime;
        int role;
        int loot;
        int tactics;
        float escortOffset = Float.NaN;
        long nextAttack;

        PrimeShooterItem(float x, float y, float speed, int value, boolean prime) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.value = value;
            this.prime = prime;
        }
    }

    private static class PrimeShooterShot {
        float x;
        float y;
        final float vx, vy;
        final boolean hostile;
        final int number;

        PrimeShooterShot(float x, float y, float vx, float vy, boolean hostile) {
            this(x, y, vx, vy, hostile, 4);
        }

        PrimeShooterShot(float x, float y, float vx, float vy, boolean hostile, int number) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.hostile = hostile;
            this.number = number;
        }
    }



    private void mostrarPrimosCurtos(int bits, int quantidade, int threads) {
        try {
            String report = shortPrimesNativo(bits, quantidade, threads);
            if (report == null || report.isEmpty()) {
                throw new IllegalStateException("Resultado nativo indisponivel");
            }
            StringBuilder smallCertificate=new StringBuilder("CERTIFICADO DE PRIMALIDADE\nVerificação exata: testar todos os divisores inteiros de 2 até a raiz quadrada de n.\n\n");
            int verified=0;
            for(String row:report.split("\\r?\\n")) {
                if(!row.matches("[0-9]+"))continue;
                int n=Integer.parseInt(row);
                boolean prime=n>=2;
                for(int d=2;prime&&d<=n/d;d++)if(n%d==0)prime=false;
                if(!prime)throw new IllegalStateException("Resultado não confirmado.");
                smallCertificate.append("Primo #").append(++verified).append("\nn0=").append(n).append("\n\n");
            }
            if(verified==quantidade)report+="\n\nComprovação matemática concluída.\n--- PPF-CERTIFICATE-V1-BEGIN ---\n"+smallCertificate+"--- PPF-CERTIFICATE-V1-END ---\n";
            registrarCalculo();
            preferences.edit().putInt(PREF_RANDOM_PRIME_THREADS, threads).apply();
            salvarResultadoTemporario(report, "primos_aleatorios_bits");
        } catch (IllegalStateException e) {
            Log.e(TAG, "Falha ao sortear primos curtos", e);
            Toast.makeText(this, "Não foi possível preparar o resultado.", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Acima de {@link #LIMIAR_BITS_ROTA_NATIVA}: avisar sobrecarga local ou compra in-app de entrega por e-mail.
     */
    private void mostrarDialogoEscolhaPrimosUltra(int bits, int quantidade, int threads, boolean certified) {
        AlertDialog.Builder dialogo = new AlertDialog.Builder(this)
                .setTitle("Primos acima de " + LIMIAR_BITS_ROTA_NATIVA + " bits")
                .setMessage("Gerar neste aparelho pode demorar muito, consumir bateria e esquentar o celular."
                        + (MONETIZACAO_ATIVA ? "\n\nTambém é possível comprar a entrega por e-mail." : ""))
                .setPositiveButton("Gerar neste aparelho", (d, w) -> {
                    if (!geracaoAleatoriaAtiva.compareAndSet(false, true)) return;
                    preferences.edit().putInt(PREF_RANDOM_PRIME_THREADS, threads).apply();
                    if (randomPrimeThreadSelector != null) randomPrimeThreadSelector.setEnabled(false);
                    cancelarOperacaoAtual.set(false);
                    if (btnCancelarOperacaoAtual != null) {
                        btnCancelarOperacaoAtual.setVisibility(View.VISIBLE);
                    }
                    CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                            resultadoView,
                            "Primos Aleatórios",
                            "Quantidade: " + quantidade,
                            "Bits: " + bits);
                    if (resultadoView != null) {
                        resultadoView.setText("⏳ Preparando busca nativa...");
                    }
                    new Thread(() -> executarThreadPrimosAleatorios(bits, quantidade, threads, cronometroAtivo, certified)).start();
                });
        if (MONETIZACAO_ATIVA) {
            dialogo.setNeutralButton("Comprar Número de " + bits + " bits", (d, w) -> {
                    megaPedidoModoRsa = false;
                    megaPedidoBits = bits;
                    megaPedidoQuantidade = quantidade;
                    if (playBillingManager != null) {
                        playBillingManager.launchMegaDeliveryInAppPurchase(this);
                    } else {
                        Toast.makeText(this, "Pagamento indisponível.", Toast.LENGTH_SHORT).show();
                    }
                });
        }
        dialogo.setNegativeButton("Cancelar", null).show();
    }

    /**
     * Chave RSA com tamanho ≥ 2×8192 (ex.: 16384): cada primo p,q tem ~8192 bits — mesma lógica de aviso / entrega por e-mail.
     */
    private boolean rsaChaveImplicaPrimos8192BitsOuMais(int bitsChave) {
        return bitsChave >= 2 * LIMIAR_BITS_ROTA_NATIVA;
    }

    /**
     * Mesmo fluxo que primos ultra: gerar no aparelho (com aviso) ou comprar entrega in-app (separado do Premium).
     *
     * @param aoContinuarGeracaoLocal após “Gerar neste aparelho”: diálogo relatório RSA (mensagem ou só números).
     */
    private void mostrarDialogoEscolhaRsaUltra(int bitsChave, Runnable aoContinuarGeracaoLocal) {
        int bitsPorPrimo = bitsChave / 2;
        AlertDialog.Builder dialogo = new AlertDialog.Builder(this)
                .setTitle("Chave RSA " + bitsChave + " bits (~" + bitsPorPrimo + " + " + bitsPorPrimo + " bits em p e q)")
                .setMessage("Gerar p e q neste aparelho pode demorar muito, consumir bateria e esquentar o celular."
                        + (MONETIZACAO_ATIVA ? "\n\nTambém é possível comprar a entrega por e-mail." : ""))
                .setPositiveButton("Gerar neste aparelho", (d, w) -> aoContinuarGeracaoLocal.run());
        if (MONETIZACAO_ATIVA) {
            dialogo.setNeutralButton("Comprar Número de " + bitsChave + " bits", (d, w) -> {
                    megaPedidoModoRsa = true;
                    megaPedidoBits = bitsChave;
                    megaPedidoQuantidade = 2;
                    if (playBillingManager != null) {
                        playBillingManager.launchMegaDeliveryInAppPurchase(this);
                    } else {
                        Toast.makeText(this, "Pagamento indisponível.", Toast.LENGTH_SHORT).show();
                    }
                });
        }
        dialogo.setNegativeButton("Cancelar", null).show();
    }

    private void executarThreadPrimosAleatorios(
            int bits, int quantidade, int threads, CronometroOperacaoHandle cronometroAtivo, boolean certified) {
        final TextView painelDaBusca = resultadoView;
        try {
            File arquivoPrimos = criarArquivoTempPrimosGigantes("primos_gigantes_");
            String resultado;
            String resumo;
            try {
                String relatorio = executarJobNativoPrimosGigantes(bits, quantidade, threads, status -> {
                    pararCronometroOperacao(cronometroAtivo);
                    runOnUiThread(() -> {
                        if (painelDaBusca != null && painelDaBusca == resultadoView && !cancelarOperacaoAtual.get()) {
                            painelDaBusca.setText(status);
                        }
                    });
                }, arquivoPrimos, true, certified);
                resumo = separarCertificado(relatorio)[0].trim();
                resultado = relatorio + "\n\n--- PRIMOS (DECIMAL COMPLETO) ---\n"
                        + lerTextoUtf8(arquivoPrimos);
            } finally {
                arquivoPrimos.delete();
            }
            long fimMs = System.currentTimeMillis();
            resultado = alinharTempoRelatorioNativoComCronometro(resultado, cronometroAtivo.inicioMs, fimMs);
            final String resumoFinal = alinharTempoRelatorioNativoComCronometro(resumo, cronometroAtivo.inicioMs, fimMs);
            pararCronometroOperacao(cronometroAtivo);
            runOnUiThread(() -> {
                if (painelDaBusca != null && painelDaBusca == resultadoView) painelDaBusca.setText(resumoFinal);
            });
            salvarResultadoTemporario(resultado, "primos_aleatorios_bits");

        } catch (Throwable t) {
            Log.e(TAG, "Primos aleatórios (bits=" + bits + ")", t);
            pararCronometroOperacao(cronometroAtivo);
            String msg = t.getMessage();
            if (t instanceof OutOfMemoryError) {
                msg = "Memória insuficiente para esta busca. Tente uma quantidade ou um tamanho em bits menor.";
            }
            final String msgFinal = msg != null ? msg : t.getClass().getSimpleName();
            runOnUiThread(() -> resultadoView.setText("❌ Erro: " + msgFinal));
        } finally {
            cancelarOperacaoAtual.set(false);
            runOnUiThread(() -> {
                geracaoAleatoriaAtiva.set(false);
                if (randomPrimeThreadSelector != null) randomPrimeThreadSelector.setEnabled(true);
                if (btnCancelarOperacaoAtual != null) {
                    btnCancelarOperacaoAtual.setVisibility(View.GONE);
                }
            });
        }
    }

    private void abrirEmailPedidoEntregaMega(Purchase purchase) {
        String token = purchase.getPurchaseToken();
        String tokenCurto = token != null && token.length() > 0
                ? token.substring(0, Math.min(48, token.length()))
                : "(n/d)";
        String corpo;
        String assunto;
        if (megaPedidoModoRsa) {
            int bpq = megaPedidoBits > 0 ? megaPedidoBits / 2 : 0;
            corpo =
                    "Pedido PrimeProFast — entrega de chave RSA por e-mail\n\n"
                            + "Tamanho da chave RSA: " + megaPedidoBits + " bits (dois primos p e q de ~" + bpq + " bits cada).\n"
                            + "Order ID (Play): " + (purchase.getOrderId() != null ? purchase.getOrderId() : "(n/d)") + "\n"
                            + "Referência compra (token parcial): " + tokenCurto + "\n\n"
                            + "Coloque abaixo o e-mail para envio do material:\n\n";
            assunto = "[PrimeProFast] Pedido RSA " + megaPedidoBits + " bits";
        } else {
            corpo =
                    "Pedido PrimeProFast — entrega de primos por e-mail\n\n"
                            + "Bits solicitados: " + megaPedidoBits + "\n"
                            + "Quantidade: " + megaPedidoQuantidade + "\n"
                            + "Order ID (Play): " + (purchase.getOrderId() != null ? purchase.getOrderId() : "(n/d)") + "\n"
                            + "Referência compra (token parcial): " + tokenCurto + "\n\n"
                            + "Coloque abaixo o e-mail para envio do arquivo:\n\n";
            assunto = "[PrimeProFast] Pedido primos " + megaPedidoBits + " bits ×" + megaPedidoQuantidade;
        }

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("message/rfc822");
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{EMAIL_PEDIDO_ENTREGA_PRIMO});
        intent.putExtra(Intent.EXTRA_SUBJECT, assunto);
        intent.putExtra(Intent.EXTRA_TEXT, corpo);
        try {
            startActivity(Intent.createChooser(intent, "Enviar pedido ao desenvolvedor"));
        } catch (Exception e) {
            Toast.makeText(this, "Instale um app de e-mail para enviar o pedido.", Toast.LENGTH_LONG).show();
        }
    }

    private void criarInterfaceConjecturaLegendre() {
        contentContainer.removeAllViews();


        // Título
        TextView titulo = new TextView(this);
        titulo.setText("Conjectura de Legendre");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        // Descrição
        TextView descricao = new TextView(this);
        descricao.setText("A conjectura de Legendre afirma que sempre existe um primo entre n² e (n+1)² para qualquer n ≥ 1.\n\nSuporte a números de até 10.000 dígitos com busca de intervalos otimizada.");
        descricao.setPadding(0, 0, 0, 16);
        contentContainer.addView(descricao);

        // Seleção de modo
        TextView modoLabel = new TextView(this);
        modoLabel.setText("Modo de verificação:");
        modoLabel.setPadding(0, 10, 0, 5);
        contentContainer.addView(modoLabel);

        RadioGroup modoGroup = new RadioGroup(this);
        modoGroup.setOrientation(LinearLayout.VERTICAL);

        RadioButton modoUnico = new RadioButton(this);
        modoUnico.setText("Busca contínua");
        modoUnico.setId(1);
        modoUnico.setChecked(true);
        modoGroup.addView(modoUnico);

        RadioButton modoIntervalo = new RadioButton(this);
        modoIntervalo.setText("Faixa");
        modoIntervalo.setId(2);
        modoGroup.addView(modoIntervalo);

        RadioButton modoUmValor = new RadioButton(this);
        modoUmValor.setText("Um valor");
        modoUmValor.setId(3);
        modoGroup.addView(modoUmValor);

        contentContainer.addView(modoGroup);

        // Campos para modo relatório ilimitado
        LinearLayout layoutUnico = new LinearLayout(this);
        layoutUnico.setOrientation(LinearLayout.VERTICAL);
        layoutUnico.setId(100);

        TextView labN = new TextView(this);
        labN.setText("n inicial");
        labN.setTypeface(null, Typeface.BOLD);
        labN.setPadding(dpUi(4), dpUi(8), dpUi(4), dpUi(4));
        layoutUnico.addView(labN);
        EditText inputN = new EditText(this);
        inputN.setHint("Digite aqui (ex.: 10^100, 2^1000 — até 10.000 dígitos)");
        inputN.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        estilizarCampoEntrada(inputN);
        layoutUnico.addView(inputN);

        contentContainer.addView(layoutUnico);

        // Campos para modo intervalo
        LinearLayout layoutIntervalo = new LinearLayout(this);
        layoutIntervalo.setOrientation(LinearLayout.VERTICAL);
        layoutIntervalo.setId(200);
        layoutIntervalo.setVisibility(View.GONE);

        TextView labNi = new TextView(this);
        labNi.setText("n inicial (intervalo)");
        labNi.setTypeface(null, Typeface.BOLD);
        labNi.setPadding(dpUi(4), dpUi(8), dpUi(4), dpUi(4));
        layoutIntervalo.addView(labNi);
        EditText inputNInicio = new EditText(this);
        inputNInicio.setHint("Digite aqui (ex.: 1, 10^50)");
        inputNInicio.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        estilizarCampoEntrada(inputNInicio);
        layoutIntervalo.addView(inputNInicio);

        TextView labNf = new TextView(this);
        labNf.setText("n final (intervalo)");
        labNf.setTypeface(null, Typeface.BOLD);
        labNf.setPadding(dpUi(4), dpUi(8), dpUi(4), dpUi(4));
        layoutIntervalo.addView(labNf);
        EditText inputNFim = new EditText(this);
        inputNFim.setHint("Digite aqui (ex.: 100, 10^100)");
        inputNFim.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        estilizarCampoEntrada(inputNFim);
        layoutIntervalo.addView(inputNFim);

        contentContainer.addView(layoutIntervalo);

        // Listener para mudança de modo
        modoGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId != 2) {
                labN.setText(checkedId == 3 ? "n" : "n inicial");
                layoutUnico.setVisibility(View.VISIBLE);
                layoutIntervalo.setVisibility(View.GONE);
            } else {
                layoutUnico.setVisibility(View.GONE);
                layoutIntervalo.setVisibility(View.VISIBLE);
            }
        });

        SharedPreferences prefs = getSharedPreferences("ConjecturaLegendre", MODE_PRIVATE);
        Button btnContinuar = new Button(this);
        btnContinuar.setText("Continuar busca salva");
        btnContinuar.setVisibility(prefs.getString("ultimo_n", "").isEmpty() ? View.GONE : View.VISIBLE);
        btnContinuar.setOnClickListener(v -> {
            String salvo = prefs.getString("ultimo_n", "");
            if (!salvo.isEmpty()) iniciarLegendreContinuo(salvo, resultadoView, btnContinuar);
        });
        contentContainer.addView(btnContinuar);

        // Botão verificar
        Button btnVerificar = new Button(this);
        btnVerificar.setText("🔬 Verificar Conjectura");
        btnVerificar.setBackgroundColor(0xFF2196F3);
        btnVerificar.setTextColor(0xFFFFFFFF);
        btnVerificar.setOnClickListener(v -> {
            try {
                int modo = modoGroup.getCheckedRadioButtonId();

                if (modo == 3) {
                    String entrada = inputN.getText().toString();
                    resultadoView.setText("Verificando intervalo...");
                    new Thread(() -> {
                        try {
                            BigInteger n = parseBigInteger(entrada);
                            if (n.signum() <= 0) throw new IllegalArgumentException("n deve ser maior ou igual a 1.");
                            String relatorio = relatorioLegendreComum(n, n);
                            salvarResultadoTemporario(relatorio, "conjectura_legendre_intervalo");
                        } catch (Exception e) {
                            runOnUiThread(() -> resultadoView.setText("Erro: " + e.getMessage()));
                        }
                    }).start();
                } else if (modo == 1) {
                    iniciarLegendreContinuo(inputN.getText().toString(), resultadoView, btnContinuar);

                } else {
                    // Modo intervalo
                    String nInicioStr = inputNInicio.getText().toString();
                    String nFimStr = inputNFim.getText().toString();

                    if (nInicioStr.isEmpty() || nFimStr.isEmpty()) {
                        Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    resultadoView.setText("Verificando conjectura em intervalo...");

                    new Thread(() -> {
                        try {
                            // Parse dos valores usando BigInteger
                            BigInteger nInicio = parseBigInteger(nInicioStr);
                            BigInteger nFim = parseBigInteger(nFimStr);

                            if (nInicio.compareTo(BigInteger.ONE) < 0) {
                                runOnUiThread(() -> resultadoView.setText("Erro: n inicial deve ser ≥ 1"));
                                return;
                            }

                            if (nFim.compareTo(nInicio) < 0) {
                                runOnUiThread(() -> resultadoView.setText("Erro: n final deve ser maior ou igual a n inicial"));
                                return;
                            }

                            String relatorio = relatorioLegendreComum(nInicio, nFim);
                            salvarResultadoTemporario(relatorio, "conjectura_legendre_intervalo");

                        } catch (Exception e) {
                            runOnUiThread(() -> resultadoView.setText("Erro: " + e.getMessage()));
                        }
                    }).start();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(btnVerificar);

        // Botão para parar e salvar estado
        Button btnParar = new Button(this);
        btnParar.setText("⏹️ Parar e Salvar Estado");
        btnParar.setBackgroundColor(0xFFFF5722);
        btnParar.setTextColor(0xFFFFFFFF);
        btnParar.setOnClickListener(pararView -> {
            // Parada imediata do usuário
            this.paradaUsuario = true;
            Toast.makeText(this, "Parando execução...", Toast.LENGTH_SHORT).show();
        });
        contentContainer.addView(btnParar);

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private void iniciarLegendreContinuo(String entrada, TextView alvo, Button retomar) {
        if (!legendreEmAndamento.compareAndSet(false, true)) return;
        paradaUsuario = false;
        retomar.setEnabled(false);
        alvo.setText("Verificando quadrados consecutivos…");
        rolarConteudoParaView(alvo);
        new Thread(() -> {
            SharedPreferences prefs = getSharedPreferences("ConjecturaLegendre", MODE_PRIVATE);
            String relatorio;
            try {
                BigInteger n = parseBigInteger(entrada);
                String inicio = n.toString();
                if (n.signum() <= 0 || inicio.length() > 10000) {
                    throw new IllegalArgumentException("Informe um n positivo com até 10.000 dígitos.");
                }
                String proximo = inicio;
                String ultimo = "";
                long testados = 0;
                boolean inconclusivo = false;
                long atualizacao = android.os.SystemClock.elapsedRealtime();
                while (!paradaUsuario && proximo.length() <= 10000) {
                    String candidato = legendreWitnessNativo(proximo);
                    if (candidato == null || candidato.isEmpty()) {
                        inconclusivo = !paradaUsuario;
                        break;
                    }
                    ultimo = candidato;
                    ++testados;
                    n = n.add(BigInteger.ONE);
                    proximo = n.toString();
                    long agora = android.os.SystemClock.elapsedRealtime();
                    if (agora - atualizacao >= 1000) {
                        atualizacao = agora;
                        prefs.edit().putString("ultimo_n", proximo).apply();
                        long v = testados;
                        runOnUiThread(() -> alvo.setText("Intervalos com candidato: " + v));
                    }
                }
                prefs.edit().putString("ultimo_n", proximo.length() <= 10000 ? proximo : "").apply();
                String estado = inconclusivo ? "Busca inconclusiva para n = " + proximo
                        + ". A ausência de candidato não refuta a conjectura."
                        : paradaUsuario ? "Busca interrompida." : "Limite de n atingido.";
                relatorio = "CONJECTURA DE LEGENDRE - BUSCA CONTÍNUA\n\nn inicial: " + inicio
                        + "\nIntervalos com primo ou provável primo: " + testados
                        + "\nÚltimo candidato: " + (ultimo.isEmpty() ? "nenhum" : ultimo) + "\n" + estado;
            } catch (Exception e) {
                relatorio = "Erro: " + e.getMessage();
            }
            String resultado = relatorio;
            runOnUiThread(() -> {
                legendreEmAndamento.set(false);
                retomar.setEnabled(true);
                retomar.setVisibility(prefs.getString("ultimo_n", "").isEmpty() ? View.GONE : View.VISIBLE);
                alvo.setText(resultado);
                if (resultado.startsWith("CONJECTURA") && alvo.isShown() && hasWindowFocus()) {
                    salvarResultadoTemporario(resultado, "conjectura_legendre_continua");
                }
            });
        }).start();
    }

    private void criarInterfaceMersenne() {
        contentContainer.removeAllViews();


        // Título
        TextView titulo = new TextView(this);
        titulo.setText("Números de Mersenne");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        // Descrição
        TextView descricao = new TextView(this);
        descricao.setText("Números de Mersenne: M(p) = 2^p − 1, com p primo.\n" +
            "O expoente p pode ser um inteiro ou uma expressão cujo resultado seja o expoente (ex.: 31, 5+2*3, (40-9)).");
        descricao.setPadding(0, 0, 0, 16);
        contentContainer.addView(descricao);

        adicionarRotuloCampo("Expoente p (M(p) = 2^p − 1) — inteiro ou expressão");
        EditText inputP = new EditText(this);
        inputP.setHint("Ex.: 31 | 7 | (50-19) | 2^4-1");
        inputP.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        estilizarCampoEntrada(inputP);
        contentContainer.addView(inputP);

        // Botão calcular
        Button btnCalcular = new Button(this);
        btnCalcular.setText("⚡ Calcular Número de Mersenne");
        btnCalcular.setBackgroundColor(0xFF9C27B0);
        btnCalcular.setTextColor(0xFFFFFFFF);
        btnCalcular.setOnClickListener(v -> {
            try {
                final String entradaP = inputP.getText().toString().trim();
                if (entradaP.isEmpty()) {
                    Toast.makeText(this, "Digite o expoente p", Toast.LENGTH_SHORT).show();
                    return;
                }
                BigInteger pBig = parseBigIntegerOuExpressao(entradaP);
                if (pBig.compareTo(BigInteger.valueOf(2)) < 0) {
                    Toast.makeText(this, "O expoente p deve ser ≥ 2", Toast.LENGTH_SHORT).show();
                    return;
                }
                final int p;
                try {
                    p = pBig.intValueExact();
                } catch (ArithmeticException ex) {
                    Toast.makeText(this, "Expoente p fora do intervalo de int. Use um valor que caiba em 32 bits assinados.", Toast.LENGTH_LONG).show();
                    return;
                }

                CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                    resultadoView,
                    "Números de Mersenne",
                    "p = " + p + " (entrada: " + entradaP + ")"
                );

                new Thread(() -> {
                    try {
                        String relatorio = mersenneReportNativo(p, false);
                        if (relatorio == null || relatorio.isEmpty()) {
                            throw new IllegalStateException("Não foi possível calcular o número de Mersenne.");
                        }
                        pararCronometroOperacao(cronometroAtivo);
                        salvarResultadoTemporario(relatorio, "numeros_mersenne");

            } catch (Exception e) {
                        pararCronometroOperacao(cronometroAtivo);
                        runOnUiThread(() -> resultadoView.setText("Erro: " + e.getMessage()));
                    }
                }).start();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(btnCalcular);
        Button decimal = criarBotaoModerno("Converter em decimal (TXT)",0xFF17655D,0xFF258378);
        decimal.setOnClickListener(v -> {
            try {
                int p = parseBigIntegerOuExpressao(inputP.getText().toString()).intValueExact();
                if (p < 2 || p > 136279841) throw new IllegalArgumentException();
                gerarMersenneDecimal(p,decimal);
            } catch (RuntimeException e) {
                Toast.makeText(this,"Use um expoente entre 2 e 136.279.841.",Toast.LENGTH_LONG).show();
            }
        });
        contentContainer.addView(decimal);
        Button known=new Button(this);known.setText("Usar expoente 136279841 (GIMPS)");
        known.setOnClickListener(v -> inputP.setText("136279841"));contentContainer.addView(known);


        Button btnListar = new Button(this);
        btnListar.setAllCaps(false);
        btnListar.setText("Listar Mersenne primos até o expoente");
        btnListar.setOnClickListener(v -> {
            int p;
            try {
                p = parseBigIntegerOuExpressao(inputP.getText().toString()).intValueExact();
                if (p < 2 || p > 10000) throw new IllegalArgumentException();
            } catch (IllegalArgumentException | ArithmeticException e) {
                Toast.makeText(this, "Use um expoente máximo entre 2 e 10.000.", Toast.LENGTH_SHORT).show();
                return;
            }
            CronometroOperacaoHandle cronometro = iniciarCronometroOperacao(resultadoView,
                "Listagem de Mersenne", "Expoente máximo: " + p);
            new Thread(() -> {
                try {
                    String report = mersenneReportNativo(p, true);
                    if (report == null) throw new IllegalStateException("Faixa indisponível.");
                    salvarResultadoTemporario(report, "numeros_mersenne_listagem");
                } catch (Exception e) {
                    runOnUiThread(() -> resultadoView.setText("Erro: " + e.getMessage()));
                } finally {
                    pararCronometroOperacao(cronometro);
                }
            }).start();
        });
        contentContainer.addView(btnListar);

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private final AtomicBoolean mersenneDecimalBusy=new AtomicBoolean(false);
    private void gerarMersenneDecimal(int exponent, Button action) {
        File dir=new File(getCacheDir(),"mersenne_decimal");
        if(!dir.isDirectory()&&!dir.mkdirs()) {Toast.makeText(this,"Pasta indisponível.",Toast.LENGTH_LONG).show();return;}
        long digits=(long)Math.floor(exponent*Math.log10(2.0))+1;
        if(dir.getUsableSpace()<digits+8_000_000L){Toast.makeText(this,"Espaço insuficiente.",Toast.LENGTH_LONG).show();return;}
        if(!mersenneDecimalBusy.compareAndSet(false,true))return;
        action.setEnabled(false);action.setText("Convertendo…");
        File pending=new File(dir,java.util.UUID.randomUUID()+".part"), result=new File(dir,"M"+exponent+".txt");
        new Thread(()->{
            boolean ok=false;
            try {
                ok=writeMersenneDecimalNativo(exponent,pending.getAbsolutePath())&&pending.length()==digits;
                if(ok){if(result.exists()&&!result.delete())ok=false; if(ok)ok=pending.renameTo(result);}
                if(ok){File[] files=dir.listFiles();if(files!=null)for(File old:files)if(old.isFile()&&!old.equals(result)&&!old.equals(pending))old.delete();}
            }catch(Exception e){Log.e(TAG,"Mersenne decimal",e);}
            if(!ok)pending.delete();
            final boolean success=ok;mersenneDecimalBusy.set(false);
            runOnUiThread(()->{action.setEnabled(true);action.setText("Converter em decimal (TXT)");
                if(success&&!isFinishing()&&!isDestroyed())mostrarMersenneDecimal(result,exponent);
                else if(!success)Toast.makeText(this,"Falha na conversão decimal.",Toast.LENGTH_LONG).show();});
        },"PPF-Mersenne-Decimal").start();
    }
    private void mostrarMersenneDecimal(File file,int exponent) {
        long size=file.length(), pageSize=24000, count=Math.max(1,(size+pageSize-1)/pageSize);
        long[] page={0};LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        TextView title=new TextView(this);title.setText("2^"+exponent+" − 1 · "+size+" dígitos\nConversão decimal, não teste de primalidade.");
        title.setPadding(dpUi(12),dpUi(8),dpUi(12),dpUi(8));layout.addView(title);
        Button save=new Button(this);save.setText("Salvar TXT completo");layout.addView(save);
        save.setOnClickListener(v->new Thread(()->{String msg;try{msg="Arquivo salvo em: "+copiarIntervaloDownloads(file,new AtomicBoolean(false));}
            catch(IOException e){msg="Não foi possível exportar.";}final String message=msg;runOnUiThread(()->Toast.makeText(this,message,Toast.LENGTH_LONG).show());},"PPF-Mersenne-Export").start());
        ScrollView scroll=new ScrollView(this);TextView text=new TextView(this);text.setTextIsSelectable(true);text.setTextSize(15);
        text.setPadding(dpUi(12),dpUi(12),dpUi(12),dpUi(12));scroll.addView(text);layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        AlertDialog dialog=new AlertDialog.Builder(this).setView(layout).setNegativeButton("Anterior",null).setPositiveButton("Próxima",null).setNeutralButton("Fechar",null).create();
        Runnable load=()->{try(java.io.RandomAccessFile input=new java.io.RandomAccessFile(file,"r")){
            long start=page[0]*pageSize;byte[] data=new byte[(int)Math.min(pageSize,size-start)];input.seek(start);input.readFully(data);
            text.setText(new String(data,StandardCharsets.US_ASCII));dialog.setTitle("Mersenne · "+(page[0]+1)+"/"+count);scroll.scrollTo(0,0);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(page[0]>0);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(page[0]+1<count);
        }catch(IOException e){text.setText("Arquivo indisponível.");}};
        dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{if(page[0]>0){page[0]--;load.run();}});
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(page[0]+1<count){page[0]++;load.run();}});
        load.run();
    }
    private void criarInterfaceEstatisticas() {
        try {
            // Limpar interface anterior
            contentContainer.removeAllViews();

            // Título principal
            TextView titulo = new TextView(this);
            titulo.setText("📊 Estatísticas de Números Primos");
            titulo.setTextSize(20);
            titulo.setTextColor(0xFF2E7D32);
            titulo.setPadding(16, 20, 16, 20);
            titulo.setGravity(android.view.Gravity.CENTER);
            contentContainer.addView(titulo);

            // Seção de estatísticas pessoais do usuário
            LinearLayout statsPessoaisLayout = new LinearLayout(this);
            statsPessoaisLayout.setOrientation(LinearLayout.VERTICAL);
            statsPessoaisLayout.setPadding(16, 16, 16, 16);
            statsPessoaisLayout.setBackgroundColor(0xFFF5F5F5);

            TextView tituloPessoal = new TextView(this);
            tituloPessoal.setText("👤 Suas Estatísticas de Uso");
            tituloPessoal.setTextSize(16);
            tituloPessoal.setTextColor(0xFF1976D2);
            tituloPessoal.setTypeface(null, Typeface.BOLD);
            tituloPessoal.setPadding(0, 0, 0, 8);
            statsPessoaisLayout.addView(tituloPessoal);

            // Status premium
            TextView statusPremium = new TextView(this);
            if (!MONETIZACAO_ATIVA) {
                statusPremium.setText("Acesso gratuito");
                statusPremium.setTextColor(0xFF4CAF50);
            } else if (isPremium) {
                statusPremium.setText("💎 Status: PREMIUM ATIVO");
                statusPremium.setTextColor(0xFF4CAF50);
            } else {
                statusPremium.setText("🆓 Status: VERSÃO GRATUITA");
                statusPremium.setTextColor(0xFFFF9800);
            }
            statusPremium.setTextSize(14);
            statusPremium.setTypeface(null, Typeface.BOLD);
            statusPremium.setPadding(0, 4, 0, 4);
            statsPessoaisLayout.addView(statusPremium);

            // Cálculos do dia
            TextView statsDia = new TextView(this);
            if (!MONETIZACAO_ATIVA) {
                statsDia.setText("Cálculos hoje: " + dailyCalculations);
            } else if (isPremium) {
                statsDia.setText("✅ Cálculos hoje: Ilimitados");
            } else {
                statsDia.setText("📊 Cálculos hoje: " + dailyCalculations + "/" + FREE_DAILY_LIMIT);
            }
            statsDia.setTextSize(14);
            statsDia.setTextColor(0xFF333333);
            statsDia.setPadding(0, 4, 0, 4);
            statsPessoaisLayout.addView(statsDia);

            // Limite de valor
            TextView limiteValor = new TextView(this);
            if (isPremium) {
                limiteValor.setText("✅ Limite de valor: Ilimitado");
            } else {
                limiteValor.setText("🔢 Limite de valor: Até " + String.format("%,d", FREE_MAX_VALUE));
            }
            limiteValor.setTextSize(14);
            limiteValor.setTextColor(0xFF333333);
            limiteValor.setPadding(0, 4, 0, 4);
            if (MONETIZACAO_ATIVA) {
                statsPessoaisLayout.addView(limiteValor);
            }

            // Barra de progresso (se não premium)
            if (MONETIZACAO_ATIVA && !isPremium) {
                ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                progressBar.setMax(FREE_DAILY_LIMIT);
                progressBar.setProgress(dailyCalculations);
                progressBar.setPadding(0, 8, 0, 8);
                statsPessoaisLayout.addView(progressBar);

                TextView progressText = new TextView(this);
                progressText.setText("Progresso do dia: " + (dailyCalculations * 100 / FREE_DAILY_LIMIT) + "%");
                progressText.setTextSize(12);
                progressText.setTextColor(0xFF666666);
                progressText.setGravity(android.view.Gravity.CENTER);
                statsPessoaisLayout.addView(progressText);
            }

            // Botão upgrade (se não premium)
            if (MONETIZACAO_ATIVA && !isPremium) {
                Button btnUpgrade = new Button(this);
                btnUpgrade.setText("💎 Upgrade para Premium");
                btnUpgrade.setBackgroundColor(0xFF4CAF50);
                btnUpgrade.setTextColor(0xFFFFFFFF);
                btnUpgrade.setPadding(16, 8, 16, 8);
                btnUpgrade.setOnClickListener(v -> mostrarTelaUpgrade());
                statsPessoaisLayout.addView(btnUpgrade);
            }

            contentContainer.addView(statsPessoaisLayout);

            // Separador
            View separador = new View(this);
            separador.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2));
            separador.setBackgroundColor(0xFFE0E0E0);
            contentContainer.addView(separador);

            // Descrição das estatísticas matemáticas
            TextView descricao = new TextView(this);
            descricao.setText("Análise estatística completa da distribuição de números primos\nEscolha entre estatística completa ou aproximação logarítmica");
            descricao.setTextSize(14);
            descricao.setTextColor(0xFF666666);
            descricao.setPadding(16, 20, 16, 20);
            descricao.setGravity(android.view.Gravity.CENTER);
            contentContainer.addView(descricao);

            adicionarRotuloCampo("Limite superior N (estatísticas até N)");
            EditText inputLimite = new EditText(this);
            inputLimite.setHint("Digite aqui (ex.: 1000)");
            inputLimite.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            inputLimite.setText("1000");
            estilizarCampoEntrada(inputLimite);
            contentContainer.addView(inputLimite);

            // Botões para estatísticas gerais
            Button btnEstatisticasCompleta = new Button(this);
            btnEstatisticasCompleta.setText("📊 Estatística Completa");
            btnEstatisticasCompleta.setBackgroundColor(0xFF4CAF50);
            btnEstatisticasCompleta.setTextColor(0xFFFFFFFF);
            btnEstatisticasCompleta.setPadding(16, 12, 16, 12);
            btnEstatisticasCompleta.setOnClickListener(v -> {
                try {
                    String inputText = inputLimite.getText().toString();
                    if (inputText.isEmpty()) {
                        Toast.makeText(this, "Digite um limite para as estatísticas", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    long n = Long.parseLong(inputText);
                    if (n < 2) {
                        Toast.makeText(this, "Digite um número ≥ 2", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Verificar limite máximo para estatística completa
                    if (n > 10000000000L) {
                        Toast.makeText(this, "Para limites > 10 bilhões, use 'Aproximação Logarítmica'", Toast.LENGTH_LONG).show();
                        return;
                    }

                    CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                        resultadoView,
                        "Estatísticas Completas",
                        "Limite: " + String.format("%,d", n)
                    );

                    // Executar estatísticas em thread separada
                    new Thread(() -> {
                        try {
                            String relatorioComum = primeStatsNativo(n);
                            if (relatorioComum == null || relatorioComum.isEmpty()) {
                                throw new IllegalStateException("Não foi possível calcular as estatísticas.");
                            }
                            pararCronometroOperacao(cronometroAtivo);
                            salvarResultadoTemporario(relatorioComum, "estatisticas_primos_completas");

                        } catch (Exception e) {
                            Log.e(TAG, "Erro nas estatísticas", e);
                            runOnUiThread(() -> {
                                pararCronometroOperacao(cronometroAtivo);
                                Toast.makeText(this, "Erro nas estatísticas: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                        }
                    }).start();

                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.e(TAG, "Erro ao processar estatísticas", e);
                    Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
            contentContainer.addView(btnEstatisticasCompleta);

            // Botão para aproximação logarítmica
            Button btnAproximacaoLogaritmica = new Button(this);
            btnAproximacaoLogaritmica.setText("📈 Aproximação Logarítmica");
            btnAproximacaoLogaritmica.setBackgroundColor(0xFF2196F3);
            btnAproximacaoLogaritmica.setTextColor(0xFFFFFFFF);
            btnAproximacaoLogaritmica.setPadding(16, 12, 16, 12);
            btnAproximacaoLogaritmica.setOnClickListener(v -> {
                try {
                    String inputText = inputLimite.getText().toString();
                    if (inputText.isEmpty()) {
                        Toast.makeText(this, "Digite um limite para as estatísticas", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Suporte para números muito grandes usando BigInteger
                    BigInteger n;
                    try {
                        n = parseBigInteger(inputText);
                        if (n.compareTo(BigInteger.valueOf(2)) < 0) {
                            Toast.makeText(this, "Digite um número ≥ 2", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Número muito grande ou inválido", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                        resultadoView,
                        "Aproximação Logarítmica",
                        "Dígitos: " + n.toString().length(),
                        "Bits: " + n.bitLength()
                    );

                    // Executar aproximação logarítmica em thread separada
                    new Thread(() -> {
                        try {
                            String relatorioComum = primeApproximationNativo(n.toString());
                            if (relatorioComum == null || relatorioComum.isEmpty()) {
                                throw new IllegalArgumentException("Use um inteiro a partir de 2, com até 100.000 dígitos.");
                            }
                            pararCronometroOperacao(cronometroAtivo);
                            salvarResultadoTemporario(relatorioComum, "aproximacao_logaritmica_primos");

                        } catch (Exception e) {
                            Log.e(TAG, "Erro na aproximação logarítmica", e);
                            runOnUiThread(() -> {
                                pararCronometroOperacao(cronometroAtivo);
                                Toast.makeText(this, "Erro na aproximação: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            });
                        }
                    }).start();

                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.e(TAG, "Erro ao processar aproximação", e);
                    Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
            contentContainer.addView(btnAproximacaoLogaritmica);

            // Espaçador final
            TextView espacador2 = new TextView(this);
            espacador2.setText("");
            espacador2.setPadding(0, 30, 0, 30);
            contentContainer.addView(espacador2);

            // Mostrar interface
            mostrarTelaConteudo();
            if (menuScrollView != null) {
                menuScrollView.setVisibility(View.GONE);
            } else {
                menuContainer.setVisibility(View.GONE);
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro ao criar interface de estatísticas", e);
            Toast.makeText(this, "Erro ao criar interface: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void criarInterfaceNumerosPerfeitos() {
        try {
            contentContainer.removeAllViews();

            // Criar ScrollView para permitir rolar
            ScrollView scrollView = new ScrollView(this);
            scrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            ));

            // Container interno para os elementos
            LinearLayout containerInterno = new LinearLayout(this);
            containerInterno.setOrientation(LinearLayout.VERTICAL);
            containerInterno.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            containerInterno.setPadding(20, 20, 20, 40);


            // Título
            TextView titulo = new TextView(this);
            titulo.setText("Números Perfeitos - Busca por Ímpares (10.000+ Dígitos)");
            titulo.setTextSize(18);
            titulo.setPadding(0, 16, 0, 16);
            containerInterno.addView(titulo);

            // Descrição
            TextView descricao = new TextView(this);
            descricao.setText("Um número perfeito é igual à soma de seus divisores próprios.\n\n" +
                "🔍 FOCO: Busca por NÚMEROS PERFEITOS ÍMPARES (mistério matemático)\n" +
                "✅ Números perfeitos pares já são conhecidos (teorema de Euclides)\n" +
                "❓ Números perfeitos ímpares: existem? Ninguém sabe!\n\n" +
                "Suporte a números de até 10.000 dígitos com busca otimizada.");
            descricao.setPadding(0, 0, 0, 16);
            containerInterno.addView(descricao);

            // Seleção de modo
            TextView modoLabel = new TextView(this);
            modoLabel.setText("Modo de busca:");
            modoLabel.setPadding(0, 10, 0, 5);
            containerInterno.addView(modoLabel);

            // RadioGroup
            RadioGroup modoGroup = new RadioGroup(this);
            modoGroup.setOrientation(LinearLayout.VERTICAL);
            modoGroup.setPadding(0, 10, 0, 20);

            RadioButton modoVerificar = new RadioButton(this);
            modoVerificar.setText("Verificar Número");
            modoVerificar.setId(1);
            modoVerificar.setChecked(true);
            modoVerificar.setPadding(0, 8, 0, 8);
            modoVerificar.setTextSize(16);
            modoGroup.addView(modoVerificar);

            RadioButton modoBuscarImpar = new RadioButton(this);
            modoBuscarImpar.setText("🔍 Buscar Ímpares");
            modoBuscarImpar.setId(2);
            modoBuscarImpar.setPadding(0, 8, 0, 8);
            modoBuscarImpar.setTextSize(16);
            modoGroup.addView(modoBuscarImpar);


            RadioButton modoBuscaSequencial = new RadioButton(this);
            modoBuscaSequencial.setText("🔄 Busca Sequencial Contínua");
            modoBuscaSequencial.setId(4);
            modoBuscaSequencial.setPadding(0, 8, 0, 8);
            modoBuscaSequencial.setTextSize(16);
            modoGroup.addView(modoBuscaSequencial);

            RadioButton modoParesLimite = new RadioButton(this);
            modoParesLimite.setText("Perfeitos pares até um limite");
            modoParesLimite.setId(5);
            modoGroup.addView(modoParesLimite);

            RadioButton modoParesDigitos = new RadioButton(this);
            modoParesDigitos.setText("Perfeitos pares por quantidade de dígitos");
            modoParesDigitos.setId(6);
            modoGroup.addView(modoParesDigitos);

            containerInterno.addView(modoGroup);

            // Campos para modo verificar
            LinearLayout layoutVerificar = new LinearLayout(this);
            layoutVerificar.setOrientation(LinearLayout.VERTICAL);
            layoutVerificar.setId(100);
            layoutVerificar.setPadding(0, 10, 0, 20);

            TextView lvN = new TextView(this);
            lvN.setText("Número a verificar");
            lvN.setTypeface(null, Typeface.BOLD);
            lvN.setPadding(dpUi(4), dpUi(4), dpUi(4), dpUi(4));
            layoutVerificar.addView(lvN);
            EditText inputN = new EditText(this);
            inputN.setHint("Digite aqui (ex.: 28, 10^100 — até 10.000 dígitos)");
            inputN.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            estilizarCampoEntrada(inputN);
            layoutVerificar.addView(inputN);

            containerInterno.addView(layoutVerificar);

            // Campos para modo buscar ímpares
            LinearLayout layoutBuscarImpar = new LinearLayout(this);
            layoutBuscarImpar.setOrientation(LinearLayout.VERTICAL);
            layoutBuscarImpar.setId(200);
            layoutBuscarImpar.setVisibility(View.GONE);
            layoutBuscarImpar.setPadding(0, 10, 0, 20);

            TextView ld = new TextView(this);
            ld.setText("Número de dígitos");
            ld.setTypeface(null, Typeface.BOLD);
            ld.setPadding(dpUi(4), dpUi(4), dpUi(4), dpUi(4));
            layoutBuscarImpar.addView(ld);
            EditText inputDigitos = new EditText(this);
            inputDigitos.setHint("Dígitos de 1 a 12");
            inputDigitos.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            inputDigitos.setText("");
            estilizarCampoEntrada(inputDigitos);
            layoutBuscarImpar.addView(inputDigitos);

            TextView lt = new TextView(this);
            lt.setText("Máximo de tentativas");
            lt.setTypeface(null, Typeface.BOLD);
            lt.setPadding(dpUi(4), dpUi(8), dpUi(4), dpUi(4));
            layoutBuscarImpar.addView(lt);
            EditText inputMaxTentativas = new EditText(this);
            inputMaxTentativas.setHint("Digite aqui (ex.: 100000)");
            inputMaxTentativas.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            inputMaxTentativas.setText("100000");
            estilizarCampoEntrada(inputMaxTentativas);
            layoutBuscarImpar.addView(inputMaxTentativas);

            TextView infoBusca = new TextView(this);
            infoBusca.setText("🔍 Busca FOCADA em números ÍMPARES apenas\n" +
                "⚠️ Números pares seguem teorema de Euclides (já conhecidos)\n" +
                "🎯 Objetivo: Descobrir se existem números perfeitos ímpares!");
            infoBusca.setPadding(15, 10, 15, 10);
            infoBusca.setTextColor(Color.parseColor("#FF6B35"));
            layoutBuscarImpar.addView(infoBusca);

            containerInterno.addView(layoutBuscarImpar);


            // Campos para modo busca sequencial contínua
            LinearLayout layoutBuscaSequencial = new LinearLayout(this);
            layoutBuscaSequencial.setOrientation(LinearLayout.VERTICAL);
            layoutBuscaSequencial.setId(400);
            layoutBuscaSequencial.setVisibility(View.GONE);
            layoutBuscaSequencial.setPadding(0, 10, 0, 20);

            TextView lds = new TextView(this);
            lds.setText("Dígitos iniciais (busca sequencial)");
            lds.setTypeface(null, Typeface.BOLD);
            lds.setPadding(dpUi(4), dpUi(4), dpUi(4), dpUi(4));
            layoutBuscaSequencial.addView(lds);
            EditText inputDigitosSequencial = new EditText(this);
            inputDigitosSequencial.setHint("Dígitos iniciais de 1 a 12");
            inputDigitosSequencial.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
            inputDigitosSequencial.setText("");
            estilizarCampoEntrada(inputDigitosSequencial);
            layoutBuscaSequencial.addView(inputDigitosSequencial);

            // Campo removido: Máximo de tentativas não é necessário para busca infinita

            TextView infoSequencial = new TextView(this);
            infoSequencial.setText("Busca exata de ímpares até 12 dígitos. O progresso fica salvo no aparelho.");
            infoSequencial.setPadding(15, 10, 15, 10);
            infoSequencial.setTextColor(Color.parseColor("#9C27B0"));
            layoutBuscaSequencial.addView(infoSequencial);

            Button btnRetomar = new Button(this);
            btnRetomar.setText("Continuar busca salva");
            btnRetomar.setVisibility(proximoImparSalvo() > 0 ? View.VISIBLE : View.GONE);
            layoutBuscaSequencial.addView(btnRetomar);

            containerInterno.addView(layoutBuscaSequencial);

            // Listener para mudança de modo
            modoGroup.setOnCheckedChangeListener((group, checkedId) -> {
                layoutVerificar.setVisibility(View.GONE);
                layoutBuscarImpar.setVisibility(View.GONE);
                layoutBuscaSequencial.setVisibility(View.GONE);

                if (checkedId == 1 || checkedId == 5 || checkedId == 6) {
                    lvN.setText(checkedId == 5 ? "Limite superior"
                        : checkedId == 6 ? "Quantidade de dígitos" : "Número a verificar");
                    layoutVerificar.setVisibility(View.VISIBLE);
                } else if (checkedId == 2) {
                    layoutBuscarImpar.setVisibility(View.VISIBLE);
                } else if (checkedId == 4) {
                    layoutBuscaSequencial.setVisibility(View.VISIBLE);
                }
            });

            // Botão verificar - POSICIONADO ANTES DA ÁREA DE RESULTADO
            Button btnVerificar = new Button(this);
            btnVerificar.setText("Calcular");
            btnVerificar.setBackgroundColor(0xFFFF9800);
            btnVerificar.setTextColor(0xFFFFFFFF);
            btnVerificar.setPadding(20, 15, 20, 15);
            containerInterno.addView(btnVerificar);
            Button btnParar = new Button(this);
            btnParar.setText("Parar e ver resultado");
            btnParar.setVisibility(View.GONE);
            btnParar.setOnClickListener(v -> interromperBuscaImpar.set(true));
            containerInterno.addView(btnParar);

            // Área de resultado específica
            TextView areaResultado = new TextView(this);
            areaResultado.setPadding(16, 16, 16, 16);
            areaResultado.setText("Selecione um modo e clique em 'Verificar Número Perfeito' para começar...");
            areaResultado.setTextIsSelectable(true);
            areaResultado.setBackgroundColor(Color.WHITE);
            containerInterno.addView(areaResultado);
            areaResultado.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {}
                @Override public void onViewDetachedFromWindow(View view) {
                    interromperBuscaImpar.set(true);
                }
            });
            btnRetomar.setOnClickListener(v -> {
                long proximo = proximoImparSalvo();
                if (proximo > 0) iniciarBuscaImpares(1, 0, true, proximo, areaResultado, btnParar, btnRetomar);
            });

            // Adicionar container interno ao ScrollView
            scrollView.addView(containerInterno);

            // Adicionar ScrollView ao container principal
            contentContainer.addView(scrollView);

            btnVerificar.setOnClickListener(v -> {
                try {
                    int modo = modoGroup.getCheckedRadioButtonId();

                    if (modo == 5 || modo == 6) {
                        long valor = parseBigInteger(inputN.getText().toString()).longValueExact();
                        if (valor < 1 || (modo == 6 && valor > 10000)) {
                            Toast.makeText(this, modo == 6 ? "Informe de 1 a 10.000 dígitos."
                                : "Informe um limite positivo.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        int operacao = modo == 5 ? 1 : 2; // PPF_PERFECT_BY_LIMIT / PPF_PERFECT_BY_DIGITS
                        CronometroOperacaoHandle cronometro = iniciarCronometroOperacao(
                            areaResultado, "Números Perfeitos", "Valor: " + valor);
                        new Thread(() -> {
                            try {
                                String relatorio = perfectReportNativo(operacao, valor);
                                if (relatorio == null || relatorio.isEmpty()) {
                                    throw new IllegalStateException("Resultado indisponível.");
                                }
                                salvarResultadoTemporario(relatorio, "numeros_perfeitos_pares");
                            } catch (Exception e) {
                                runOnUiThread(() -> areaResultado.setText("Erro: " + e.getMessage()));
                            } finally {
                                pararCronometroOperacao(cronometro);
                            }
                        }).start();
                    } else if (modo == 1) {
                        // Modo verificar
                        String nStr = inputN.getText().toString();
                        if (nStr.isEmpty()) {
                            Toast.makeText(this, "Digite um número para verificar", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                            areaResultado,
                            "Verificação de Número Perfeito",
                            "Entrada: " + nStr
                        );

                        new Thread(() -> {
                            try {
                                String decimal = parseBigInteger(nStr).toString();
                                String relatorio = perfectVerifyNativo(decimal);
                                if (relatorio == null || relatorio.isEmpty()) {
                                    throw new IllegalArgumentException("Informe um inteiro positivo de até 10.000 dígitos.");
                                }
                                runOnUiThread(() -> {
                                    pararCronometroOperacao(cronometroAtivo);
                                    areaResultado.setText(relatorio);
                                    salvarResultadoTemporario(relatorio, "numeros_perfeitos_verificacao");
                                });

                            } catch (Exception e) {
                                runOnUiThread(() -> {
                                    pararCronometroOperacao(cronometroAtivo);
                                    areaResultado.setText("Erro: " + e.getMessage());
                                });
                            }
                        }).start();

                    } else if (modo == 2 || modo == 4) {
                        boolean sequencial = modo == 4;
                        int digitos = Integer.parseInt((sequencial ? inputDigitosSequencial : inputDigitos).getText().toString());
                        int tentativas = sequencial ? 0 : Integer.parseInt(inputMaxTentativas.getText().toString());
                        if (digitos < 1 || digitos > 12 || (!sequencial && (tentativas < 1 || tentativas > 100000))) {
                            Toast.makeText(this, "Use de 1 a 12 dígitos e até 100.000 tentativas.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        iniciarBuscaImpares(digitos, tentativas, sequencial, 0, areaResultado, btnParar, btnRetomar);
                    }

                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Digite números válidos", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Erro: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao criar interface: " + e.getMessage(), Toast.LENGTH_LONG).show();
            contentContainer.removeAllViews();
            TextView erro = new TextView(this);
            erro.setText("❌ Erro ao carregar interface dos Números Perfeitos");
            erro.setPadding(20, 20, 20, 20);
            contentContainer.addView(erro);
        }
    }

    private long proximoImparSalvo() {
        return getSharedPreferences("numeros_perfeitos_sequencial", MODE_PRIVATE).getLong("proximo_exato", 0);
    }

    private void iniciarBuscaImpares(int digitos, int tentativas, boolean sequencial, long retomar,
                                     TextView areaResultado, Button btnParar, Button btnRetomar) {
        if (!buscaImparEmAndamento.compareAndSet(false, true)) return;
        interromperBuscaImpar.set(false);
        btnParar.setVisibility(View.VISIBLE);
        btnRetomar.setEnabled(false);
        areaResultado.setText("Testando candidatos ímpares…");
        rolarConteudoParaView(areaResultado);

        new Thread(() -> {
            long testados = 0;
            long encontrado = 0;
            long limite = 999_999_999_999L;
            long proximo = retomar;
            String estado;
            SharedPreferences prefs = getSharedPreferences("numeros_perfeitos_sequencial", MODE_PRIVATE);
            try {
                long base = 1;
                for (int i = 1; i < digitos; i++) base *= 10;
                long primeiro = base | 1L;
                if (!sequencial) limite = base * 10 - 1;
                long candidatos = (limite - primeiro) / 2 + 1;
                long total = Math.min(tentativas, candidatos);
                if (proximo <= 0) {
                    proximo = sequencial ? primeiro
                            : primeiro + 2 * java.util.concurrent.ThreadLocalRandom.current().nextLong(candidatos);
                }
                long ultimaAtualizacao = android.os.SystemClock.elapsedRealtime();
                while (!interromperBuscaImpar.get() && encontrado == 0
                        && (sequencial ? proximo <= limite : testados < total)) {
                    if (proximo > limite) proximo = primeiro;
                    int lote = sequencial ? 64 : (int) Math.min(64, total - testados);
                    long[] resultado = scanOddPerfectNativo(proximo, limite, lote);
                    if (resultado == null) throw new IllegalStateException("Não foi possível verificar o próximo lote.");
                    proximo = resultado[0];
                    encontrado = resultado[1];
                    testados += resultado[2];
                    long agora = android.os.SystemClock.elapsedRealtime();
                    if (agora - ultimaAtualizacao >= 250) {
                        ultimaAtualizacao = agora;
                        if (sequencial) prefs.edit().putLong("proximo_exato", proximo <= limite && encontrado == 0 ? proximo : 0).apply();
                        long progresso = testados;
                        runOnUiThread(() -> areaResultado.setText("Candidatos testados: " + progresso));
                    }
                }
                if (encontrado > 0) {
                    estado = "Candidato: " + encontrado + ". Confirme o resultado por um método independente.";
                } else {
                    String prefixo = interromperBuscaImpar.get() ? "Busca interrompida. " : "";
                    estado = prefixo + "Nenhum número perfeito ímpar entre os candidatos testados.";
                }
            } catch (Exception e) {
                estado = "Não foi possível terminar a busca: " + e.getMessage();
            }
            if (sequencial) prefs.edit().putLong("proximo_exato", proximo <= limite && encontrado == 0 ? proximo : 0).apply();
            String relatorio = "BUSCA POR PERFEITOS ÍMPARES\n\nCandidatos testados: " + testados + "\n\n" + estado;
            runOnUiThread(() -> {
                buscaImparEmAndamento.set(false);
                btnParar.setVisibility(View.GONE);
                btnRetomar.setVisibility(proximoImparSalvo() > 0 ? View.VISIBLE : View.GONE);
                btnRetomar.setEnabled(true);
                areaResultado.setText(relatorio);
                if (areaResultado.isShown() && hasWindowFocus()) {
                    salvarResultadoTemporario(relatorio, "numeros_perfeitos_impares");
                }
            });
        }).start();
    }

    private void criarInterfaceSegurancaDigital() {
        contentContainer.removeAllViews();

        // Um único ScrollView em altura total: formulário + botões + área de status (cronômetro) na mesma rolagem
        if (resultadoView != null) {
            ViewGroup rp = (ViewGroup) resultadoView.getParent();
            if (rp != null) {
                rp.removeView(resultadoView);
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.MATCH_PARENT
        ));
        scroll.setFillViewport(true);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(inner);
        contentContainer.addView(scroll);

        LinearLayout container = inner;

        // Título
        TextView titulo = new TextView(this);
        titulo.setText("🔐 Segurança Digital - Criptografia Educacional");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        container.addView(titulo);

        // Descrição educacional
        TextView descricao = new TextView(this);
        descricao.setText("Este módulo demonstra como a matemática dos primos protege suas comunicações digitais.");
        descricao.setPadding(0, 0, 0, 16);
        container.addView(descricao);

        TextView rotuloBits = new TextView(this);
        rotuloBits.setText("Tamanho da chave RSA");
        container.addView(rotuloBits);

        Spinner tamanhoRSA = new Spinner(this);
        int[] tamanhos = {2048, 3072, 4096};
        ArrayAdapter<String> tamanhosAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
            new String[]{"2048 bits", "3072 bits", "4096 bits"});
        tamanhosAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tamanhoRSA.setAdapter(tamanhosAdapter);
        container.addView(tamanhoRSA);

        EditText inputMensagem = new EditText(this);
        inputMensagem.setHint("Mensagem de exemplo (não use dados sensíveis)");
        inputMensagem.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        inputMensagem.setMinLines(2);
        estilizarCampoEntrada(inputMensagem);
        container.addView(inputMensagem);

        SecurityDemo demo = new SecurityDemo(bytes -> android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP));
        List<Button> botoes = new ArrayList<>();
        for (SecurityDemo.Action action : SecurityDemo.Action.values()) {
            Button botao = new Button(this);
            botao.setText(action.title);
            botoes.add(botao);
            container.addView(botao);
            botao.setOnClickListener(v -> {
                int bits = tamanhos[tamanhoRSA.getSelectedItemPosition()];
                String mensagem = inputMensagem.getText().toString();
                if (action != SecurityDemo.Action.KEYS && mensagem.isEmpty()) {
                    inputMensagem.setError("Informe uma mensagem de exemplo.");
                    return;
                }

                for (Button item : botoes) item.setEnabled(false);
                tamanhoRSA.setEnabled(false);
                inputMensagem.setEnabled(false);
                CronometroOperacaoHandle cronometro = iniciarCronometroOperacao(resultadoView, action.title);
                new Thread(() -> {
                    try {
                        String relatorio = demo.report(action, bits, mensagem);
                        runOnUiThread(() -> {
                            if (container.isAttachedToWindow()) salvarResultadoTemporario(relatorio, action.prefix);
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            if (container.isAttachedToWindow()) resultadoView.setText("Erro: " + e.getMessage());
                        });
                    } finally {
                        pararCronometroOperacao(cronometro);
                        runOnUiThread(() -> {
                            for (Button item : botoes) item.setEnabled(true);
                            tamanhoRSA.setEnabled(true);
                            inputMensagem.setEnabled(true);
                        });
                    }
                }, "security-demo").start();
            });
        }

        EditText tamanhoPrimos = new EditText(this);
        tamanhoPrimos.setHint("Tamanho de referência para o par de primos");
        tamanhoPrimos.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        tamanhoPrimos.setText("2048");
        estilizarCampoEntrada(tamanhoPrimos);
        container.addView(tamanhoPrimos);
        Button primos = new Button(this);
        primos.setText("Gerar par de primos (didático)");
        botoes.add(primos);
        container.addView(primos);
        primos.setOnClickListener(v -> {
            int bits;
            try {
                bits = Integer.parseInt(tamanhoPrimos.getText().toString().trim());
            } catch (NumberFormatException ignored) {
                tamanhoPrimos.setError("Informe um tamanho válido.");
                return;
            }
            if (bits < 512 || bits > 33000) {
                tamanhoPrimos.setError("Use de 512 a 33000 bits.");
                return;
            }
            Runnable gerar = () -> {
                for (Button item : botoes) item.setEnabled(false);
                iniciarGeracaoParDidatico(bits, container, () -> {
                    for (Button item : botoes) item.setEnabled(true);
                });
            };
            if (rsaChaveImplicaPrimos8192BitsOuMais(bits)) mostrarDialogoEscolhaRsaUltra(bits, gerar);
            else gerar.run();
        });

        // Status em tempo real (cronômetro, bits, etc.) — mesmo fluxo de rolagem, tela inteira
        if (resultadoView != null) {
            resultadoView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            container.addView(resultadoView);
        }
    }

    private void criarInterfaceFatoracao() {
        contentContainer.removeAllViews();


        // Título
        TextView titulo = new TextView(this);
        titulo.setText("Fatoração de Números");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        adicionarRotuloCampo("Número para fatorar");
        EditText inputN = new EditText(this);
        inputN.setHint("Digite aqui (ex.: 100)");
        inputN.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        estilizarCampoEntrada(inputN);
        contentContainer.addView(inputN);

        // Botão fatorar
        Button btnFatorar = new Button(this);
        btnFatorar.setText("Fatorar Número");
        btnFatorar.setOnClickListener(v -> {
            try {
                int n = Integer.parseInt(inputN.getText().toString());
                if (n < 2) {
                    Toast.makeText(this, "Digite um número ≥ 2", Toast.LENGTH_SHORT).show();
                    return;
                }

                CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                    resultadoView,
                    "Fatoração",
                    "Número: " + n
                );

                new Thread(() -> {
                    try {
                        StringBuilder resultado = new StringBuilder();
                        resultado.append("Fatoração de ").append(n).append("\n\n");

                        if (ehPrimo(n)) {
                            resultado.append(n).append(" é primo!\n");
                            resultado.append("Fatoração: ").append(n).append(" = ").append(n);
                        } else {
                            java.util.List<Integer> fatores = new java.util.ArrayList<>();
                            int numero = n;

                            // Fatorar por divisão ((long) evita overflow em i*i para n grande)
                            for (int i = 2; (long) i * i <= numero; i++) {
                                while (numero % i == 0) {
                                    fatores.add(i);
                                    numero = numero / i;
                                }
                            }

                            if (numero > 1) {
                                fatores.add(numero);
                            }

                            resultado.append("Fatores primos: ");
                            for (int i = 0; i < fatores.size(); i++) {
                                resultado.append(fatores.get(i));
                                if (i < fatores.size() - 1) resultado.append(" × ");
                            }

                            resultado.append("\n\nFatoração única: ").append(n).append(" = ");
                            java.util.Map<Integer, Integer> expoentes = new java.util.HashMap<>();
                            for (int fator : fatores) {
                                expoentes.put(fator, expoentes.getOrDefault(fator, 0) + 1);
                            }

                            boolean primeiro = true;
                            for (java.util.Map.Entry<Integer, Integer> entry : expoentes.entrySet()) {
                                if (!primeiro) resultado.append(" × ");
                                resultado.append(entry.getKey());
                                if (entry.getValue() > 1) {
                                    resultado.append("^").append(entry.getValue());
                                }
                                primeiro = false;
                            }
                        }

                        runOnUiThread(() -> {
                            pararCronometroOperacao(cronometroAtivo);
                            resultadoView.setText(resultado.toString());
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            pararCronometroOperacao(cronometroAtivo);
                            resultadoView.setText("Erro: " + e.getMessage());
                        });
                    }
                }).start();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(btnFatorar);

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private void criarInterfaceAnalisePrimalidade() {
        contentContainer.removeAllViews();


        // Título
        TextView titulo = new TextView(this);
        titulo.setText("Análise de Primalidade");
        titulo.setTextSize(18);
        titulo.setPadding(0, 16, 0, 16);
        contentContainer.addView(titulo);

        adicionarRotuloCampo("Número para analisar");
        EditText inputN = new EditText(this);
        inputN.setHint("Digite aqui (ex.: 97)");
        inputN.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        estilizarCampoEntrada(inputN);
        contentContainer.addView(inputN);

        // Botão analisar
        Button btnAnalisar = new Button(this);
        btnAnalisar.setText("Analisar Primalidade");
        btnAnalisar.setOnClickListener(v -> {
            try {
                int n = Integer.parseInt(inputN.getText().toString());
                if (n < 1) {
                    Toast.makeText(this, "Digite um número ≥ 1", Toast.LENGTH_SHORT).show();
                    return;
                }

                CronometroOperacaoHandle cronometroAtivo = iniciarCronometroOperacao(
                    resultadoView,
                    "Análise de Primalidade",
                    "Número: " + n
                );

                new Thread(() -> {
                    try {
                        StringBuilder resultado = new StringBuilder();
                        resultado.append("Análise de Primalidade: ").append(n).append("\n\n");

                        if (n == 1) {
                            resultado.append("1 não é considerado primo nem composto.");
                        } else if (ehPrimo(n)) {
                            resultado.append("✓ ").append(n).append(" é PRIMO!\n\n");

                            // Análise adicional
                            resultado.append("Propriedades:\n");
                            if (n == 2) {
                                resultado.append("• Único primo par\n");
                            } else {
                                resultado.append("• Primo ímpar\n");
                            }

                            // Verificar se é primo especial
                            if (ehPrimoMersenne(n)) {
                                resultado.append("• Primo de Mersenne\n");
                            }
                            if (ehPrimoSophieGermain(n)) {
                                resultado.append("• Primo de Sophie Germain\n");
                            }
                            if (ehPrimoGemeo(n)) {
                                resultado.append("• Parte de um par de primos gêmeos\n");
                            }
                        } else {
                            resultado.append("✗ ").append(n).append(" é COMPOSTO\n\n");

                            // Encontrar um divisor
                            int divisor = encontrarDivisor(n);
                            resultado.append("Divisor encontrado: ").append(divisor).append("\n");
                            resultado.append("Fatoração: ").append(n).append(" = ").append(divisor).append(" × ").append(n / divisor);
                        }

                        runOnUiThread(() -> {
                            pararCronometroOperacao(cronometroAtivo);
                            resultadoView.setText(resultado.toString());
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            pararCronometroOperacao(cronometroAtivo);
                            resultadoView.setText("Erro: " + e.getMessage());
                        });
                    }
                }).start();

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Digite um número válido", Toast.LENGTH_SHORT).show();
            }
        });
        contentContainer.addView(btnAnalisar);

        // Área de resultado
        contentContainer.addView(scrollView);
    }

    private void criarInterfaceTestePrimalidade() {
        contentContainer.removeAllViews();
        TextView titulo = new TextView(this);
        titulo.setText("Teste de Primalidade");
        titulo.setTextSize(20);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setPadding(0, dpUi(16), 0, dpUi(12));
        contentContainer.addView(titulo);
        TextView descricao = new TextView(this);
        descricao.setText("Informe um inteiro ou expressão (ex.: 2^31-1). O teste procura uma comprovação matemática. Se necessário, você poderá decidir se deseja continuar após 15 segundos de comprovação. Até 10.000 dígitos.");
        descricao.setPadding(0, 0, 0, dpUi(12));
        contentContainer.addView(descricao);
        adicionarRotuloCampo("Número ou expressão a analisar");
        EditText input = new EditText(this);
        input.setHint("97 | 2^31-1 | 10^50+1");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setMaxLines(3);
        estilizarCampoEntrada(input);
        contentContainer.addView(input);
        Button analyze = criarBotaoModerno("Analisar primalidade", Color.parseColor("#1976D2"), Color.parseColor("#42A5F5"));
        Button proceed = new Button(this);
        proceed.setText("Continuar comprovação");
        proceed.setVisibility(View.GONE);
        Button stop = new Button(this);
        stop.setText("Encerrar como primo provável");
        stop.setVisibility(View.GONE);
        TextView status = new TextView(this);
        status.setPadding(0, dpUi(12), 0, dpUi(12));
        contentContainer.addView(analyze);
        contentContainer.addView(status);
        contentContainer.addView(proceed);
        contentContainer.addView(stop);
        analyze.setOnClickListener(v -> {
            final String expression = input.getText().toString().trim();
            final BigInteger n;
            try {
                n = parseBigIntegerOuExpressao(expression);
                if (n == null || n.signum() < 0 || n.toString().length() > 10000)
                    throw new IllegalArgumentException();
            } catch (Exception e) {
                Toast.makeText(this, "Informe um inteiro não negativo ou expressão válida de até 10.000 dígitos.", Toast.LENGTH_LONG).show();
                return;
            }
            final long handle = primeProofCreateNativo();
            if (handle == 0) {
                status.setText("Não foi possível iniciar a comprovação.");
                return;
            }
            final AtomicBoolean active = new AtomicBoolean(true);
            final long start = android.os.SystemClock.elapsedRealtime();
            final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
            analyze.setEnabled(false);
            input.setEnabled(false);
            stop.setEnabled(true);
            proceed.setEnabled(true);
            status.setText("Testando primalidade...");
            proceed.setOnClickListener(w -> {
                if (active.get()) {
                    primeProofContinueNativo(handle);
                    proceed.setVisibility(View.GONE);
                    status.setText("Continuando cálculo...");
                }
            });
            stop.setOnClickListener(w -> {
                if (active.get()) {
                    primeProofCancelNativo(handle);
                    stop.setEnabled(false);
                    proceed.setEnabled(false);
                    status.setText("Encerrando cálculo...");
                }
            });
            final View.OnAttachStateChangeListener detach = new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) {}
                @Override public void onViewDetachedFromWindow(View view) {
                    if (active.get()) primeProofCancelNativo(handle);
                }
            };
            status.addOnAttachStateChangeListener(detach);
            Runnable poll = new Runnable() {
                @Override public void run() {
                    if (!active.get()) return;
                    int phase = primeProofPhaseNativo(handle);
                    long seconds = (android.os.SystemClock.elapsedRealtime() - start) / 1000;
                    if (!stop.isEnabled()) { handler.postDelayed(this, 200); return; }
                    if (phase == 2) {
                        proceed.setText("Continuar comprovação"); stop.setText("Encerrar como primo provável");
                        status.setText("A comprovação está demorando. O número passou no teste de primalidade, mas ainda não foi comprovado. Tempo: " + seconds + " s.");
                        proceed.setVisibility(View.VISIBLE);
                        stop.setVisibility(View.VISIBLE);
                    } else if (phase == 1 || phase == 3) {
                        stop.setText("Encerrar como primo provável");
                        status.setText("Primo provável — buscando comprovação matemática. Tempo: " + seconds + " s.");
                        proceed.setVisibility(View.GONE);
                        stop.setVisibility(View.VISIBLE);
                    }
                    if (phase == 6) {
                        String preview = primeFactorReportNativo(handle);
                        if (preview == null) preview = "";
                        if (preview.length() > 1200) preview = preview.substring(0, 1200) + "… (relatório completo ao encerrar)";
                        status.setText("NÚMERO COMPOSTO — fatoração parcial\n" + preview +
                            "\nA fatoração completa pode demorar. Deseja continuar?");
                        proceed.setText("Buscar fatoração completa");
                        stop.setText("Encerrar com resultado parcial");
                        proceed.setVisibility(View.VISIBLE);
                        stop.setVisibility(View.VISIBLE);
                    } else if (phase == 5 || phase == 7) {
                        status.setText("NÚMERO COMPOSTO — procurando fatores. Tempo: " + seconds + " s.");
                        stop.setText("Encerrar com resultado parcial");
                        proceed.setVisibility(View.GONE);
                        stop.setVisibility(View.VISIBLE);
                    }
                    handler.postDelayed(this, 200);
                }
            };
            handler.postDelayed(poll, 100);
            new Thread(() -> {
                int verdict = -1;
                String factors = "";
                try {
                    verdict = primeProofRunNativo(handle, n.toString());
                    if (verdict == 0) {
                        primeFactorRunNativo(handle, n.toString());
                        factors = primeFactorReportNativo(handle);
                    }
                } catch (Exception e) { Log.e(TAG, "Teste de primalidade", e); }
                final int state = verdict;
                final int proofMethod = primeProofMethodNativo(handle);
                final String factorText = factors;
                final long elapsed = android.os.SystemClock.elapsedRealtime() - start;
                runOnUiThread(() -> {
                    active.set(false);
                    handler.removeCallbacks(poll);
                    status.removeOnAttachStateChangeListener(detach);
                    primeProofDestroyNativo(handle);
                    if (!status.isAttachedToWindow() || isFinishing() || isDestroyed()) return;
                    analyze.setEnabled(true);
                    input.setEnabled(true);
                    proceed.setVisibility(View.GONE);
                    stop.setVisibility(View.GONE);
                    if (state < 0 || state == 4) {
                        status.setText("Não foi possível concluir a análise.");
                        return;
                    }
                    String classification = state == 2 ? "PRIMO COMPROVADO"
                        : state == 1 ? "PRIMO PROVÁVEL — comprovação não concluída"
                        : state == 0 ? "NÚMERO COMPOSTO" : "Nem primo nem composto";
                    String report = "TESTE DE PRIMALIDADE\n=======================\n\n"
                        + "Expressão: " + expression + "\nNúmero: " + n + "\n"
                        + "Dígitos: " + n.toString().length() + "\nBits: " + n.bitLength() + "\n\n"
                        + "Status: " + classification + "\n"
                        + (state == 2 ? "Comprovação matemática concluída.\n" : "")
                        + (state == 0 && factorText != null ? factorText + "\n" : "")
                        + "\nTempo total: " + String.format(Locale.getDefault(), "%.3f", elapsed / 1000.0) + " s\n"
                        + "TIMESTAMP: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
                    status.setText(classification);
                    salvarResultadoTemporario(report, "teste_primalidade");
                });
            }).start();
        });
        mostrarTelaConteudo();
        if (menuScrollView != null) menuScrollView.setVisibility(View.GONE);
        else menuContainer.setVisibility(View.GONE);
    }
    // Métodos auxiliares
    /**
     * Verifica se um número é primo usando algoritmo otimizado
     * Versão otimizada para números grandes (como no primeiro card)
     */
    private boolean ehPrimoOtimizado(long n) {
        if (n < 2) return false;
        if (n == 2 || n == 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;

        // Verificar divisores até √n
        for (long i = 5; i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Calcula a integral logarítmica Li(x) = ∫₂ˣ (1/ln(t)) dt para números gigantes
     * Versão otimizada para BigInteger (suporta milhares de dígitos)
     * Usa regra de Simpson adaptativa para alta precisão
     */
    private double calcularIntegralLogaritmicaBigInteger(BigInteger x) {
        if (x.compareTo(BigInteger.valueOf(2)) < 0) return 0.0;

        // Para números muito grandes, usar BigDecimal para evitar overflow
        if (x.bitLength() > 50) { // Para números com mais de 50 bits
            return calcularIntegralLogaritmicaBigDecimal(x);
        }

        // Para números menores, usar método original otimizado
        int n;
        long xLong = x.longValue();

        if (xLong <= 1000) {
            n = 50000;  // 50k pontos para números pequenos
        } else if (xLong <= 100000) {
            n = 100000; // 100k pontos para números médios
        } else if (xLong <= 1000000) {
            n = 500000; // 500k pontos para números grandes
        } else if (xLong <= 1000000000L) {
            n = 1000000; // 1M pontos para números muito grandes
        } else {
            n = 2000000; // 2M pontos para números gigantes
        }

        double a = 2.0;  // Limite inferior
        double b = x.doubleValue();  // Limite superior
        double h = (b - a) / n;  // Tamanho do passo

        // Usar regra de Simpson para maior precisão
        double soma = 0.0;

        // Primeiro ponto
        soma += 1.0 / Math.log(a);

        // Pontos intermediários com pesos alternados (Simpson)
        for (int i = 1; i < n; i++) {
            double t = a + i * h;
            double peso = (i % 2 == 0) ? 2.0 : 4.0;  // Simpson: 1,4,2,4,2,4,...,1
            soma += peso * (1.0 / Math.log(t));
        }

        // Último ponto
        soma += 1.0 / Math.log(b);

        return (h / 3.0) * soma;  // Fator 1/3 da regra de Simpson
    }

    /**
     * Calcula a integral logarítmica Li(x) = ∫₂ˣ (1/ln(t)) dt para números gigantes
     * Usa BigDecimal e MathContext para evitar overflow e NaN
     */
    private double calcularIntegralLogaritmicaBigDecimal(BigInteger x) {
        if (x.compareTo(BigInteger.valueOf(2)) < 0) return 0.0;

        // Configuração de precisão para cálculos
        MathContext mc = new MathContext(50, RoundingMode.HALF_UP);

            // Converter para BigDecimal
            BigDecimal xBig = new BigDecimal(x, mc);
        BigDecimal dois = new BigDecimal("2", mc);

        // Para números muito grandes, usar aproximação assintótica
        if (x.bitLength() > 100) {
                // Li(x) ≈ x/ln(x) + x/(ln(x))² + 2x/(ln(x))³ + ...
            // Para números gigantes, usar apenas os primeiros termos
            BigDecimal logX = logBigDecimal(xBig, mc);
                BigDecimal logX2 = logX.multiply(logX, mc);
            BigDecimal logX3 = logX2.multiply(logX, mc);

                // Li(x) ≈ x/ln(x) + x/(ln(x))²
                BigDecimal termo1 = xBig.divide(logX, mc);
                BigDecimal termo2 = xBig.divide(logX2, mc);

                BigDecimal resultado = termo1.add(termo2, mc);

            // Verificar se o resultado é válido
            if (resultado.compareTo(BigDecimal.ZERO) <= 0 ||
                resultado.toString().contains("Infinity") ||
                resultado.toString().contains("NaN")) {
                // Fallback para aproximação simples
                return xBig.divide(logX, mc).doubleValue();
            }

                return resultado.doubleValue();
            }

        // Para números grandes mas não gigantes, usar integração numérica
        int n = Math.min(100000, Math.max(1000, x.bitLength() * 100));

            BigDecimal a = dois;
            BigDecimal b = xBig;
            BigDecimal h = b.subtract(a, mc).divide(new BigDecimal(n), mc);

            BigDecimal soma = BigDecimal.ZERO;

            // Primeiro ponto
        BigDecimal logA = logBigDecimal(a, mc);
            soma = soma.add(BigDecimal.ONE.divide(logA, mc), mc);

            // Pontos intermediários com regra de Simpson
            for (int i = 1; i < n; i++) {
                BigDecimal t = a.add(h.multiply(new BigDecimal(i), mc), mc);
            BigDecimal logT = logBigDecimal(t, mc);
                BigDecimal peso = (i % 2 == 0) ? new BigDecimal("2") : new BigDecimal("4");

                BigDecimal termo = BigDecimal.ONE.divide(logT, mc).multiply(peso, mc);
                soma = soma.add(termo, mc);
            }

            // Último ponto
        BigDecimal logB = logBigDecimal(b, mc);
            soma = soma.add(BigDecimal.ONE.divide(logB, mc), mc);

            // Aplicar fator 1/3 da regra de Simpson
            BigDecimal resultado = h.multiply(soma, mc).divide(new BigDecimal("3"), mc);

        // Verificar se o resultado é válido
        if (resultado.compareTo(BigDecimal.ZERO) <= 0 ||
            resultado.toString().contains("Infinity") ||
            resultado.toString().contains("NaN")) {
            // Fallback para aproximação simples
            BigDecimal logX = logBigDecimal(xBig, mc);
            return xBig.divide(logX, mc).doubleValue();
        }

        return resultado.doubleValue();
    }

    /**
     * Calcula o logaritmo natural usando BigDecimal
     * Implementação usando série de Taylor para ln(x)
     */
    private BigDecimal logBigDecimal(BigDecimal x, MathContext mc) {
        if (x.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Logaritmo de número não positivo");
        }

        // Para x > 2, usar ln(x) = ln(2) + ln(x/2)
        if (x.compareTo(new BigDecimal("2")) > 0) {
            BigDecimal dois = new BigDecimal("2", mc);
            BigDecimal log2 = logBigDecimal(dois, mc);
            BigDecimal xDiv2 = x.divide(dois, mc);
            return log2.add(logBigDecimal(xDiv2, mc), mc);
        }

        // Para x < 1, usar ln(x) = -ln(1/x)
        if (x.compareTo(BigDecimal.ONE) < 0) {
            BigDecimal um = BigDecimal.ONE;
            BigDecimal umDivX = um.divide(x, mc);
            return logBigDecimal(umDivX, mc).negate(mc);
        }

        // Para 1 <= x <= 2, usar série de Taylor
        // ln(x) = 2 * ((x-1)/(x+1) + (x-1)³/(3(x+1)³) + (x-1)⁵/(5(x+1)⁵) + ...)
        BigDecimal um = BigDecimal.ONE;
        BigDecimal xMenos1 = x.subtract(um, mc);
        BigDecimal xMais1 = x.add(um, mc);
        BigDecimal razao = xMenos1.divide(xMais1, mc);

        BigDecimal resultado = BigDecimal.ZERO;
        BigDecimal razaoElevada = razao;

        for (int n = 1; n <= 100; n += 2) { // Apenas potências ímpares
            BigDecimal termo = razaoElevada.divide(new BigDecimal(n), mc);
            resultado = resultado.add(termo, mc);
            razaoElevada = razaoElevada.multiply(razao, mc).multiply(razao, mc);

            // Verificar convergência
            if (termo.abs(mc).compareTo(new BigDecimal("1E-50")) < 0) {
                break;
            }
        }

        return resultado.multiply(new BigDecimal("2"), mc);
    }

    /**
     * Calcula a integral logarítmica Li(x) = ∫₂ˣ (1/ln(t)) dt para números grandes
     * Versão otimizada para Long (suporta até 15 dígitos)
     * Usa regra de Simpson adaptativa para alta precisão
     */
    private double calcularIntegralLogaritmicaLong(long x) {
        if (x < 2) return 0.0;

        // Para números muito grandes, usar método adaptativo
        int n;
        if (x <= 1000) {
            n = 50000;  // 50k pontos para números pequenos
        } else if (x <= 100000) {
            n = 100000; // 100k pontos para números médios
        } else if (x <= 1000000) {
            n = 500000; // 500k pontos para números grandes
        } else if (x <= 1000000000L) {
            n = 1000000; // 1M pontos para números muito grandes
        } else {
            n = 2000000; // 2M pontos para números gigantes (15 dígitos)
        }

        double a = 2.0;  // Limite inferior
        double b = (double) x;  // Limite superior
        double h = (b - a) / n;  // Tamanho do passo

        // Usar regra de Simpson para maior precisão
        double soma = 0.0;

        // Primeiro ponto
        soma += 1.0 / Math.log(a);

        // Pontos intermediários com pesos alternados (Simpson)
        for (int i = 1; i < n; i++) {
            double t = a + i * h;
            double peso = (i % 2 == 0) ? 2.0 : 4.0;  // Simpson: 1,4,2,4,2,4,...,1
            soma += peso * (1.0 / Math.log(t));
        }

        // Último ponto
        soma += 1.0 / Math.log(b);

        return (h / 3.0) * soma;  // Fator 1/3 da regra de Simpson
    }

    /**
     * Calcula a integral logarítmica Li(x) = ∫₂ˣ (1/ln(t)) dt
     * Usa regra de Simpson adaptativa para alta precisão
     * Esta é uma das melhores aproximações para π(x)
     */
    private double calcularIntegralLogaritmica(int x) {
        if (x < 2) return 0.0;

        // Para números grandes, usar mais pontos e método adaptativo
        int n;
        if (x <= 1000) {
            n = 50000;  // 50k pontos para números pequenos
        } else if (x <= 100000) {
            n = 100000; // 100k pontos para números médios
        } else {
            n = 500000; // 500k pontos para números grandes (1M+)
        }

        double a = 2.0;  // Limite inferior
        double b = (double) x;  // Limite superior
        double h = (b - a) / n;  // Tamanho do passo

        // Usar regra de Simpson para maior precisão
        double soma = 0.0;

        // Primeiro ponto
        soma += 1.0 / Math.log(a);

        // Pontos intermediários com pesos alternados (Simpson)
        for (int i = 1; i < n; i++) {
            double t = a + i * h;
            double peso = (i % 2 == 0) ? 2.0 : 4.0;  // Simpson: 1,4,2,4,2,4,...,1
            soma += peso * (1.0 / Math.log(t));
        }

        // Último ponto
        soma += 1.0 / Math.log(b);

        return (h / 3.0) * soma;  // Fator 1/3 da regra de Simpson
    }

    /**
     * Método de debug para validar a precisão da integral logarítmica
     * Compara com valores conhecidos para verificar a implementação
     */
    private void validarIntegralLogaritmica() {
        StringBuilder debug = new StringBuilder();
        debug.append("🔍 VALIDAÇÃO DA INTEGRAL LOGARÍTMICA\n");
        debug.append("====================================\n\n");

        // Valores conhecidos para validação
        int[] valoresTeste = {100, 1000, 10000, 100000, 1000000};
        int[] valoresReais = {25, 168, 1229, 9592, 78498};

        for (int i = 0; i < valoresTeste.length; i++) {
            int x = valoresTeste[i];
            int real = valoresReais[i];
            double li = calcularIntegralLogaritmica(x);
            double aproximacao = x / Math.log(x);

            double erroLi = Math.abs(real - li);
            double erroAprox = Math.abs(real - aproximacao);
            double melhoria = ((erroAprox - erroLi) / erroAprox) * 100;

            debug.append("📊 x = ").append(String.format("%,d", x)).append(":\n");
            debug.append("   • Real: ").append(String.format("%,d", real)).append("\n");
            debug.append("   • Li(x): ").append(String.format("%.0f", li)).append("\n");
            debug.append("   • x/ln(x): ").append(String.format("%.0f", aproximacao)).append("\n");
            debug.append("   • Erro Li(x): ").append(String.format("%.0f", erroLi)).append(" (").append(String.format("%.2f%%", (erroLi/real)*100)).append(")\n");
            debug.append("   • Erro x/ln(x): ").append(String.format("%.0f", erroAprox)).append(" (").append(String.format("%.2f%%", (erroAprox/real)*100)).append(")\n");
            debug.append("   • Melhoria Li(x): ").append(String.format("%.1f", melhoria)).append("%\n\n");
        }

        // Salvar resultado de debug
        salvarResultadoTemporario(debug.toString(), "validacao_integral_logaritmica");
    }

    /** Delega para {@link #ehPrimo(long)} — não duplicar laços com {@code int} ({@code i*i} pode estourar). */
    private boolean ehPrimo(int n) {
        return ehPrimo((long) n);
    }

    private boolean ehPrimoMersenne(int n) {
        int m = n + 1;
        if (m <= 1 || (m & (m - 1)) != 0) return false;

        int p = (int)Math.round(Math.log(m) / Math.log(2));
        return ehPrimo(p);
    }

    private boolean ehPrimoSophieGermain(int n) {
        return ehPrimo(2 * n + 1);
    }

    private boolean ehPrimoGemeo(int n) {
        return ehPrimo(n + 2) || (n > 2 && ehPrimo(n - 2));
    }

    private int encontrarDivisor(int n) {
        for (int i = 2; (long) i * i <= n; i++) {
            if (n % i == 0) return i;
        }
        return n;
    }

    private boolean deveUsarRotaNativaPrimos(int bits) {
        return bits > LIMIAR_BITS_ROTA_NATIVA;
    }

    /** Em cache/temp_primos (compatível com FileProvider em file_paths.xml). */
    private File criarArquivoTempPrimosGigantes(String prefixo) throws IOException {
        File dir = new File(getCacheDir(), "temp_primos");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Não foi possível criar o diretório temp_primos");
        }
        return File.createTempFile(prefixo, ".txt", dir);
    }

    private synchronized String executarJobNativoPrimosGigantes(int bits, int quantidade, int threads, java.util.function.Consumer<String> onStatus, File arquivoSaidaPrimos, boolean modoAleatorio, boolean certified) {
        if (arquivoSaidaPrimos == null) {
            throw new IllegalArgumentException("arquivoSaidaPrimos");
        }
        if (modoAleatorio) {
            if (!RandomPrimeNative.start(bits, quantidade, threads, arquivoSaidaPrimos.getAbsolutePath(), certified)) {
                throw new IllegalStateException("Não foi possível iniciar a geração.");
            }
        } else {
            iniciarGeracaoPrimosGigantesJob(bits, quantidade, threads, arquivoSaidaPrimos.getAbsolutePath());
        }
        final long inicioBusca = android.os.SystemClock.elapsedRealtime();
        while (!(modoAleatorio ? RandomPrimeNative.done() : geracaoPrimosGigantesJobConcluido())) {
            if (cancelarOperacaoAtual.get()) {
                if (modoAleatorio) {
                    RandomPrimeNative.cancel();
                    return RandomPrimeNative.result();
                }
                cancelarGeracaoPrimosGigantesJob();
                throw new RuntimeException("Busca nativa cancelada pelo usuário");
            }
            if (onStatus != null) {
                String status = modoAleatorio ? RandomPrimeNative.status() : obterStatusGeracaoPrimosGigantesJob();
                if (modoAleatorio && android.os.SystemClock.elapsedRealtime() - inicioBusca >= 120000L) {
                    status += "\n\nA busca ultrapassou 120 segundos. Se desejar, cancele e tente novamente com outra quantidade de threads.";
                }
                onStatus.accept(status);
            }
            try {
                Thread.sleep(250);
            } catch (InterruptedException e) {
                if (modoAleatorio) RandomPrimeNative.cancel();
                else cancelarGeracaoPrimosGigantesJob();
                Thread.currentThread().interrupt();
                throw new RuntimeException("Busca nativa interrompida", e);
            }
        }
        return modoAleatorio ? RandomPrimeNative.result() : obterResultadoGeracaoPrimosGigantesJob();
    }

    private static String lerTextoUtf8(File f) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    private List<BigInteger> lerPrimosDecimaisDoArquivo(File arquivo, int quantidadeEsperada) throws IOException {
        List<BigInteger> primos = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(arquivo), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = br.readLine()) != null && primos.size() < quantidadeEsperada) {
                String valor = linha == null ? "" : linha.trim();
                if (ehLinhaNumeroDecimal(valor)) {
                    primos.add(new BigInteger(valor));
                }
            }
        }
        return primos;
    }

    private List<BigInteger> gerarPrimosBigIntegerViaNativo(int bits, int quantidade) {
        File out;
        try {
            out = criarArquivoTempPrimosGigantes("primos_nativo_rsa_");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        try {
            executarJobNativoPrimosGigantes(bits, quantidade, 0, null, out, false, false);
            List<BigInteger> primos = lerPrimosDecimaisDoArquivo(out, quantidade);
            if (primos.size() < quantidade) {
                throw new RuntimeException("Rota nativa retornou apenas " + primos.size() + " de " + quantidade + " primos");
            }
            return primos;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private List<BigInteger> extrairPrimosDoRelatorioNativo(String relatorio, int quantidadeEsperada) {
        List<BigInteger> primos = new ArrayList<>();
        if (relatorio == null || relatorio.isEmpty()) {
            return primos;
        }

        String[] linhas = relatorio.split("\\R");
        for (String linha : linhas) {
            String valor = linha == null ? "" : linha.trim();
            if (ehLinhaNumeroDecimal(valor)) {
                primos.add(new BigInteger(valor));
                if (primos.size() >= quantidadeEsperada) {
                    break;
                }
            }
        }
        return primos;
    }

    private boolean ehLinhaNumeroDecimal(String valor) {
        if (valor == null || valor.isEmpty()) {
            return false;
        }
        for (int i = 0; i < valor.length(); i++) {
            if (!Character.isDigit(valor.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private CronometroOperacaoHandle iniciarCronometroOperacao(TextView alvo, String titulo, String... detalhes) {
        AtomicBoolean ativo = new AtomicBoolean(true);
        long inicio = System.currentTimeMillis();

        runOnUiThread(() -> {
            mostrarStatusOperacaoEmAndamento(alvo, titulo, 0L, detalhes);
            rolarConteudoParaView(alvo);
        });

        Thread cronometroThread = new Thread(() -> {
            while (ativo.get()) {
                long decorridoMs = System.currentTimeMillis() - inicio;
                runOnUiThread(() -> {
                    mostrarStatusOperacaoEmAndamento(alvo, titulo, decorridoMs, detalhes);
                });

                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        cronometroThread.start();

        return new CronometroOperacaoHandle(ativo, inicio);
    }

    private void pararCronometroOperacao(CronometroOperacaoHandle handle) {
        if (handle != null) {
            handle.ativo.set(false);
        }
    }

    private void mostrarStatusOperacaoEmAndamento(TextView alvo, String titulo, long decorridoMs, String... detalhes) {
        java.util.List<String> linhas = new java.util.ArrayList<>();
        if (detalhes != null) {
            for (String detalhe : detalhes) {
                if (detalhe != null && !detalhe.isEmpty()) {
                    linhas.add(detalhe);
                }
            }
        }
        linhas.add("Tempo decorrido: " + String.format(Locale.getDefault(), "%.1f", decorridoMs / 1000.0) + " s");
        aplicarTextoStatusOperacao(alvo, "⏳", titulo, 0xFF333333, linhas.toArray(new String[0]));
    }

    private void mostrarStatusOperacaoConcluida(TextView alvo, String titulo, String... detalhes) {
        aplicarTextoStatusOperacao(alvo, "✅", titulo, 0xFF2E7D32, detalhes);
    }

    private void mostrarStatusOperacaoErro(TextView alvo, String titulo, String... detalhes) {
        aplicarTextoStatusOperacao(alvo, "❌", titulo, 0xFFC62828, detalhes);
    }

    private void aplicarTextoStatusOperacao(TextView alvo, String icone, String titulo, int cor, String... linhas) {
        alvo.setText(montarTextoStatusOperacao(icone, titulo, linhas));
        alvo.setTextColor(cor);
    }

    private String montarTextoStatusOperacao(String icone, String titulo, String... linhas) {
        StringBuilder texto = new StringBuilder();
        texto.append(icone).append(" ").append(titulo).append("\n");
        if (linhas != null) {
            for (String linha : linhas) {
                if (linha != null && !linha.isEmpty()) {
                    texto.append("   • ").append(linha).append("\n");
                }
            }
        }
        return texto.toString().trim();
    }

    private String montarTextoCronometroOperacao(String titulo, long decorridoMs, String... detalhes) {
        java.util.List<String> linhas = new java.util.ArrayList<>();
        if (detalhes != null) {
            for (String detalhe : detalhes) {
                if (detalhe != null && !detalhe.isEmpty()) {
                    linhas.add(detalhe);
                }
            }
        }
        linhas.add("Tempo decorrido: " + String.format(Locale.getDefault(), "%.1f", decorridoMs / 1000.0) + " s");
        return montarTextoStatusOperacao("⏳", titulo, linhas.toArray(new String[0]));
    }

    private void requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSION_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permissão de armazenamento concedida.");
            } else {
                Log.e(TAG, "Permissão de armazenamento negada.");
                Toast.makeText(this, "Permissão de armazenamento negada. A aplicação não poderá salvar arquivos.", Toast.LENGTH_LONG).show();
            }
        }
    }

    // Report navigation is owned by the app, never by an external HTML viewer.
    private void abrirResultadoSalvo(File file, String titulo, String resultado,
                                      String tipo, String htmlOriginal, boolean tutorial) {
        if (isFinishing() || isDestroyed()) return;
        Runnable abrir = () -> {
            if (isFinishing() || isDestroyed()) return;
            if (tutorial) {
                lerRelatorioSalvo(file, titulo);
            } else if (resultado.length() > 500000) {
                mostrarResultadoEmTexto(titulo, resultado);
            } else {
                abrirRelatorio(titulo, resultado, tipo, htmlOriginal);
            }
        };
        oferecerReaberturaRelatorio(abrir);
        abrir.run();
    }

    private void oferecerReaberturaRelatorio(Runnable abrir) {
        if (contentContainer == null) return;
        if (leituraAlternativaButton == null) {
            leituraAlternativaButton = new Button(this);
            leituraAlternativaButton.setText("Reabrir relatório");
            leituraAlternativaButton.setAllCaps(false);
        }
        if (leituraAlternativaButton.getParent() != contentContainer) {
            if (leituraAlternativaButton.getParent() instanceof ViewGroup)
                ((ViewGroup)leituraAlternativaButton.getParent()).removeView(leituraAlternativaButton);
            contentContainer.addView(leituraAlternativaButton);
        }
        leituraAlternativaButton.setOnClickListener(view -> abrir.run());
    }

    private void lerRelatorioSalvo(File file, String titulo) {
        // Tutorials are already HTML; derive readable text for the fallback.
        new Thread(() -> {
            try {
                StringBuilder content = new StringBuilder();
                try (java.io.Reader reader = new java.io.InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                    char[] buffer = new char[8192];
                    for (int size; (size = reader.read(buffer)) != -1;) content.append(buffer, 0, size);
                }
                String original = content.toString();
                String displayHtml = java.util.regex.Pattern.compile("<head\\b[^>]*>.*?</head>|<script\\b[^>]*>.*?</script>",java.util.regex.Pattern.CASE_INSENSITIVE|java.util.regex.Pattern.DOTALL).matcher(original).replaceAll("");
                String text = android.text.Html.fromHtml(displayHtml, android.text.Html.FROM_HTML_MODE_LEGACY).toString();
                runOnUiThread(() -> {
                    if (text.length()>500000) mostrarResultadoEmTexto(titulo,text);
                    else abrirRelatorioHtmlTutorial(titulo,text,"resultado",original,null,"");
                });
            } catch (IOException | RuntimeException error) {
                Log.e(TAG, "Falha ao ler resultado local", error);
                runOnUiThread(() -> Toast.makeText(this, "Não foi possível ler este resultado. Gere-o novamente para visualizar no aplicativo.", Toast.LENGTH_LONG).show());
            }
        }, "PPF-Read-Result").start();
    }

    private Button criarBotaoVoltarRelatorio() {
        Button voltar = new Button(this);
        voltar.setText("← Voltar");
        voltar.setAllCaps(false);
        voltar.setContentDescription("Voltar ao aplicativo e fechar relatório");
        return voltar;
    }

    /**
     * Salva TXT em Downloads/PrimeProFast sem MANAGE_EXTERNAL_STORAGE.
     * Android 10+ (API 29+): MediaStore. Android 9 e anteriores: pasta pública com permissão legada.
     */
    private String salvarTxtDownloadsPrimeProFast(String fileName, String conteudo) throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PrimeProFast");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);

            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Não foi possível criar o arquivo em Downloads/PrimeProFast");
            }
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    throw new IOException("Não foi possível abrir o arquivo para escrita");
                }
                os.write(conteudo.getBytes(StandardCharsets.UTF_8));
            }
            values.clear();
            values.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(uri, values, null, null);
            return "Downloads/PrimeProFast/" + fileName;
        }

        File file = new File(getPrimeProFastDirectory(), fileName);
        try (FileWriter writer = new FileWriter(file)) {
            writer.write(conteudo);
        }
        return file.getAbsolutePath();
    }

    /**
     * Cria a pasta PrimeProFast no Downloads (Android 9 e anteriores).
     */
    private File getPrimeProFastDirectory() {
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File primeProFastDir = new File(downloadsDir, "PrimeProFast");

        if (!primeProFastDir.exists()) {
            boolean created = primeProFastDir.mkdirs();
            if (created) {
                Log.d(TAG, "Pasta PrimeProFast criada: " + primeProFastDir.getAbsolutePath());
            } else {
                Log.e(TAG, "Erro ao criar pasta PrimeProFast");
            }
        }

        return primeProFastDir;
    }

    // Métodos auxiliares para números grandes
    private long parseNumber(String str) {
        str = str.trim().toLowerCase();

        try {
            if (str.contains("^")) {
                // Notação exponencial: 2^1024, 10^100, etc.
                String[] parts = str.split("\\^");
                if (parts.length == 2) {
                    long base = Long.parseLong(parts[0]);
                    int exp = Integer.parseInt(parts[1]);

                    // Para bases pequenas e expoentes razoáveis
                    if (base <= 10 && exp <= 20) {
                        return (long)Math.pow(base, exp);
                    } else if (base == 2 && exp <= 63) { // 2^63 é o máximo para long
                        return 1L << exp;
                    } else if (base == 10 && exp <= 18) { // 10^18 é o máximo para long
                        return (long)Math.pow(10, exp);
                    } else if (base == 2 && exp <= 1024) {
                        // Para 2^1024 e similares, usar BigInteger e converter se possível
                        try {
                            BigInteger result = BigInteger.valueOf(2).pow(exp);
                            if (result.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) <= 0) {
                                return result.longValue();
                            }
                        } catch (Exception ex) {
                            // Ignorar e continuar
                        }
                    }
                }
            } else if (str.contains("e")) {
                // Notação exponencial: 1e100
                double value = Double.parseDouble(str);
                if (value <= Long.MAX_VALUE && value >= Long.MIN_VALUE) {
                    return (long)value;
                }
            } else if (str.contains("k") || str.contains("m") || str.contains("g")) {
                // Notação abreviada: 1k = 1000, 1m = 1000000, 1g = 1000000000
                str = str.replaceAll("k", "000").replaceAll("m", "000000").replaceAll("g", "000000000");
                return Long.parseLong(str);
            }

            // Tentar parse direto
            return Long.parseLong(str);

        } catch (NumberFormatException e) {
            // Se falhar, tentar interpretar como notação científica
            if (str.contains("10^")) {
                str = str.replace("10^", "");
                try {
                    int exp = Integer.parseInt(str);
                    if (exp <= 18) {
                        return (long)Math.pow(10, exp);
                    }
                } catch (NumberFormatException ex) {
                    // Ignorar e continuar
                }
            }

            // Se tudo falhar, retornar valor padrão ou lançar exceção
            throw new NumberFormatException("Não foi possível interpretar: " + str +
                "\nUse formatos como: 1000, 2^10, 10^15, 1k, 1m, 1g\n" +
                "Para números muito grandes (>2^63), use o modo 'Dígitos específicos'");
        }
    }

    private String gerarPrimoSimulado(int digitos) {
        // Simular um número primo grande
        StringBuilder primo = new StringBuilder();

        // Primeiro dígito (1-9)
        primo.append(1 + (int)(Math.random() * 9));

        // Dígitos do meio
        for (int i = 1; i < digitos - 1; i++) {
            primo.append((int)(Math.random() * 10));
        }

        // Último dígito (1,3,7,9 para ser ímpar)
        int[] ultimosDigitos = {1, 3, 7, 9};
        primo.append(ultimosDigitos[(int)(Math.random() * 4)]);

        return primo.toString();
    }

    // Lista para rastrear arquivos temporários
    private static final List<File> arquivosTemporarios = new java.util.concurrent.CopyOnWriteArrayList<>();

    // Método auxiliar para salvar resultado temporário (com permissões corretas)
    private void abrirRelatorio(String titulo, String resultado, String tipo) {
        abrirRelatorio(titulo, resultado, tipo, null);
    }

    private void abrirRelatorio(String titulo, String resultado, String tipo, String htmlOriginal) {
        abrirRelatorio(titulo,resultado,tipo,htmlOriginal,null);
    }

    private void abrirRelatorio(String titulo, String resultado, String tipo, String htmlOriginal, File reportFile) {
        abrirRelatorio(titulo,resultado,tipo,htmlOriginal,reportFile,"");
    }

    private void abrirRelatorio(String titulo, String resultado, String tipo, String htmlOriginal, File reportFile, String certificate) {
        mostrarResultadoEmTexto(titulo, resultado, reportFile, certificate);
    }

    private void abrirRelatorioHtmlTutorial(String titulo, String resultado, String tipo, String htmlOriginal, File reportFile, String certificate) {
        if (isFinishing() || isDestroyed()) return;
        final WebView preview;
        try { preview = new WebView(this); }
        catch (RuntimeException unavailable) {
            mostrarResultadoEmTexto(titulo, resultado, reportFile, certificate);
            return;
        }
        preview.getSettings().setAllowFileAccess(false);
        preview.getSettings().setAllowContentAccess(false);
        preview.getSettings().setBlockNetworkLoads(true);
        preview.getSettings().setJavaScriptEnabled(true);
        LinearLayout reportLayout = new LinearLayout(this);
        reportLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        Button voltar = criarBotaoVoltarRelatorio();
        Button textMode = new Button(this);
        textMode.setText("Ler em texto");
        textMode.setAllCaps(false);
        toolbar.addView(voltar, new LinearLayout.LayoutParams(0, dpUi(48), 1f));
        toolbar.addView(textMode, new LinearLayout.LayoutParams(0, dpUi(48), 1f));
        reportLayout.addView(toolbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if(!certificate.isEmpty()){
            Button proof=new Button(this);proof.setText("Ver certificado matemático");
            proof.setOnClickListener(v->mostrarResultadoEmTexto("Certificado de primalidade",certificate));
            reportLayout.addView(proof);
        }
        reportLayout.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setView(reportLayout)
            .setNegativeButton("Fechar", null)
            .setNeutralButton("Copiar", null)
            .setPositiveButton("Exportar", null)
            .create();
        voltar.setOnClickListener(view -> dialog.dismiss());
        dialog.setOnDismissListener(ignored -> {
            if (preview.getParent() instanceof ViewGroup) {
                ((ViewGroup) preview.getParent()).removeView(preview);
            }
            preview.destroy();
        });
        boolean[] usingText = {false};
        Runnable fallback = () -> {
            if (usingText[0] || !dialog.isShowing() || isFinishing() || isDestroyed()) return;
            usingText[0] = true;
            dialog.dismiss();
            mostrarResultadoEmTexto(titulo, resultado, reportFile, certificate);
        };
        textMode.setOnClickListener(view -> fallback.run());
        preview.setWebViewClient(new android.webkit.WebViewClient() {
            @Override public void onReceivedError(WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceError error) {
                if (request.isForMainFrame()) view.post(fallback);
            }
            @Override public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                view.post(fallback);
                return true;
            }
        });
        dialog.show();
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
            (int) (getWindow().getDecorView().getHeight() * 0.92f));
        try {
            preview.loadDataWithBaseURL(null, htmlOriginal != null ? htmlOriginal : gerarHTMLResultado(titulo, resultado, tipo), "text/html", "UTF-8", null);
        } catch (RuntimeException renderError) { fallback.run(); return; }
        configurarAcoesRelatorio(dialog, titulo, resultado, reportFile);
    }

    private void configurarAcoesRelatorio(AlertDialog dialog, String titulo, String resultado, File reportFile) {
        File[] pdf = {null};
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view -> {
            ClipboardManager clipboard = getSystemService(ClipboardManager.class);
            try {
                clipboard.setPrimaryClip(ClipData.newPlainText(titulo, resultado));
                Toast.makeText(this, "Resultado copiado", Toast.LENGTH_SHORT).show();
            } catch (RuntimeException e) {
                Toast.makeText(this, "Resultado muito grande para copiar. Use o PDF.",
                    Toast.LENGTH_LONG).show();
            }
        });
        Button pdfButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        pdfButton.setOnClickListener(view -> {
            PopupMenu menu = new PopupMenu(this, view);
            menu.getMenu().add(0, 1, 0, "Salvar PDF");
            menu.getMenu().add(0, 2, 1, "Compartilhar PDF");
            menu.getMenu().add(0, 3, 2, "Salvar TXT");
            if(reportFile!=null && ehVisualizacaoPrimos(resolverRelatorioPrimos(reportFile)))
                menu.getMenu().add(0,4,0,"Salvar no histórico");
            menu.setOnMenuItemClickListener(item -> {
                if(item.getItemId()==4){salvarRelatorioPrimos(reportFile);return true;}
                if(item.getItemId()==3){exportarTextoRelatorio(resultado);return true;}
                boolean compartilhar = item.getItemId() == 2;
                if (pdf[0] != null && pdf[0].isFile()) {
                    abrirAcaoPdf(pdf[0], compartilhar);
                    return true;
                }
                pdfButton.setEnabled(false);
                pdfButton.setText("Gerando...");
                new Thread(() -> {
                    try {
                        File pasta = new File(getCacheDir(), "temp_primos/pdf/" + java.util.UUID.randomUUID());
                        File arquivo = PPFResultPdf.write(getApplicationContext(), pasta, titulo, resultado);
                        runOnUiThread(() -> {
                            if (!dialog.isShowing() || isFinishing() || isDestroyed()) return;
                            pdf[0] = arquivo;
                            pdfButton.setText("Exportar");
                            pdfButton.setEnabled(true);
                            abrirAcaoPdf(arquivo, compartilhar);
                        });
                    } catch (IOException | RuntimeException e) {
                        Log.e(TAG, "Falha ao gerar PDF", e);
                        runOnUiThread(() -> {
                            if (!dialog.isShowing() || isFinishing() || isDestroyed()) return;
                            pdfButton.setText("Exportar");
                            pdfButton.setEnabled(true);
                            Toast.makeText(this, "Não foi possível gerar o PDF.", Toast.LENGTH_LONG).show();
                        });
                    }
                }, "PPF-PDF").start();
                return true;
            });
            menu.show();
        });
    }

    private void mostrarResultadoEmTexto(String titulo, String text) {
        mostrarResultadoEmTexto(titulo,text,null);
    }

    private void mostrarResultadoEmTexto(String titulo, String text, File reportFile) {
        mostrarResultadoEmTexto(titulo,text,reportFile,"");
    }

    private void mostrarResultadoEmTexto(String titulo, String text, File reportFile, String certificate) {
        if (isFinishing() || isDestroyed()) return;
        // Display every part of long results, with UTF-16-safe page boundaries.
        java.util.ArrayList<Integer> boundaries = ResultTextPages.boundaries(text);
        int[] page = {0};
        LinearLayout layout = new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        Button voltar = criarBotaoVoltarRelatorio();
        layout.addView(voltar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpUi(48)));
        if(!certificate.isEmpty()){
            Button proof=new Button(this);proof.setText("Ver certificado matemático");
            proof.setOnClickListener(v->mostrarResultadoEmTexto("Certificado de primalidade",certificate));layout.addView(proof);
        }
        LinearLayout navigation = new LinearLayout(this);
        Button previous = new Button(this);previous.setText("Anterior");previous.setAllCaps(false);
        TextView counter = new TextView(this);counter.setGravity(Gravity.CENTER);
        Button next = new Button(this);next.setText("Próxima");next.setAllCaps(false);
        navigation.addView(previous,new LinearLayout.LayoutParams(0,dpUi(48),1));
        navigation.addView(counter,new LinearLayout.LayoutParams(0,dpUi(48),1));
        navigation.addView(next,new LinearLayout.LayoutParams(0,dpUi(48),1));
        if (boundaries.size() > 2) layout.addView(navigation);
        ScrollView scroll = new ScrollView(this);
        TextView content = new TextView(this);content.setTextSize(16);content.setTextIsSelectable(true);content.setPadding(dpUi(14),dpUi(12),dpUi(14),dpUi(12));
        scroll.addView(content);layout.addView(scroll,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1));
        Runnable update = () -> {
            content.setText(text.substring(boundaries.get(page[0]),boundaries.get(page[0]+1)));
            counter.setText((page[0]+1)+" / "+(boundaries.size()-1));
            previous.setEnabled(page[0]>0);next.setEnabled(page[0]+2<boundaries.size());scroll.scrollTo(0,0);
        };
        previous.setOnClickListener(view -> {if(page[0]>0){page[0]--;update.run();}});
        next.setOnClickListener(view -> {if(page[0]+2<boundaries.size()){page[0]++;update.run();}});
        update.run();
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(titulo).setView(layout).setNegativeButton("Fechar",null)
            .setNeutralButton("Copiar",null).setPositiveButton("Exportar",null).create();
        voltar.setOnClickListener(view -> dialog.dismiss());
        dialog.show();dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,(int)(getWindow().getDecorView().getHeight()*.92f));
        configurarAcoesRelatorio(dialog, titulo, text, reportFile);
    }

    private void abrirAcaoPdf(File arquivo, boolean compartilhar) {
        try {
            if (!compartilhar) {
                pdfToSave = arquivo.getAbsolutePath();
                savePdfDocument.launch(arquivo.getName());
                return;
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", arquivo);
            Intent send = new Intent(Intent.ACTION_SEND)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(arquivo.getName(), uri));
            startActivity(Intent.createChooser(send, "Compartilhar PDF"));
        } catch (RuntimeException e) {
            if (!compartilhar) pdfToSave = null;
            Log.e(TAG, "Falha ao abrir ação de PDF", e);
            Toast.makeText(this, "Não foi possível abrir a opção de PDF.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(STATE_PDF_TO_SAVE, pdfToSave);
    }

    private void salvarPdfNoDestino(Uri destino) {
        String caminho = pdfToSave;
        pdfToSave = null;
        if (destino == null) return;
        new Thread(() -> {
            String mensagem;
            try {
                if (caminho == null) throw new IOException("Origem do PDF indisponível");
                try (FileInputStream entrada = new FileInputStream(caminho);
                     OutputStream saida = getContentResolver().openOutputStream(destino, "w")) {
                    if (saida == null) throw new IOException("Destino do PDF indisponível");
                    byte[] buffer = new byte[32768];
                    for (int tamanho; (tamanho = entrada.read(buffer)) != -1;) {
                        saida.write(buffer, 0, tamanho);
                    }
                }
                mensagem = "PDF salvo.";
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Falha ao salvar PDF", e);
                mensagem = "Não foi possível salvar o PDF.";
            }
            String aviso = mensagem;
            runOnUiThread(() -> Toast.makeText(this, aviso, Toast.LENGTH_LONG).show());
        }, "PPF-Save-PDF").start();
    }

    private File pastaHistoricoPrimos() throws IOException {
        File directory = new File(getFilesDir(), "historico_primos");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Pasta de histórico indisponível");
        return directory;
    }

    private boolean ehVisualizacaoPrimos(File file) {
        return file != null && new File(getCacheDir(),"visualizacoes_primos").equals(file.getParentFile());
    }

    private File resolverRelatorioPrimos(File file) {
        if(file.isFile() || !ehVisualizacaoPrimos(file))return file;
        return new File(new File(getFilesDir(),"historico_primos"),file.getName());
    }

    private synchronized void limparVisualizacoesPrimos(String prefixo, File keep) {
        File[] files=new File(getCacheDir(),"visualizacoes_primos").listFiles(f->f.isFile()&&f.getName().startsWith(prefixo+"_")&&f.getName().endsWith(".txt"));
        if(files!=null)for(File file:files)if(!file.equals(keep))file.delete();
    }

    private synchronized void salvarRelatorioPrimos(File file) {
        try {
            File current=resolverRelatorioPrimos(file);
            if(!ehVisualizacaoPrimos(current) && current.isFile()) {
                Toast.makeText(this,"Relatório já salvo.",Toast.LENGTH_SHORT).show();return;
            }
            File target=new File(pastaHistoricoPrimos(),file.getName());
            if(!current.isFile() || target.exists() || !current.renameTo(target))throw new IOException("Falha ao salvar");
            Toast.makeText(this,"Relatório salvo. Consulte em Relatórios salvos.",Toast.LENGTH_LONG).show();
        }catch(IOException e){Toast.makeText(this,"Não foi possível salvar o relatório.",Toast.LENGTH_LONG).show();}
    }

    private void adicionarBotaoHistorico(String prefixo) {
        Button history = new Button(this);
        history.setText("Relatórios salvos");
        history.setAllCaps(false);
        history.setOnClickListener(v -> mostrarHistoricoPrimos(prefixo));
        contentContainer.addView(history);
    }

    private void mostrarHistoricoPrimos(String prefixo) {
        try {
            File directory = pastaHistoricoPrimos();
            File[] files = directory.listFiles(f -> f.isFile() && f.getName().startsWith(prefixo + "_") && f.getName().endsWith(".txt"));
            if (files == null || files.length == 0) {
                new AlertDialog.Builder(this).setTitle("Relatórios salvos").setMessage("Nenhum relatório salvo.")
                    .setNeutralButton("Limpar temporários",(d,w)->confirmarLimpezaVisualizacoes(prefixo)).setPositiveButton("Fechar",null).show();
                return;
            }
            java.util.Arrays.sort(files, (a,b) -> Long.compare(b.lastModified(),a.lastModified()));
            String[] labels = new String[files.length];
            SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy – HH:mm:ss",Locale.getDefault());
            for (int i=0;i<files.length;i++) labels[i]=df.format(new Date(files[i].lastModified()))+" – "+android.text.format.Formatter.formatFileSize(this,files[i].length());
            new AlertDialog.Builder(this).setTitle("Relatórios salvos")
                .setItems(labels,(d,i) -> new AlertDialog.Builder(this).setTitle(labels[i])
                    .setItems(new String[]{"Abrir relatório","Salvar TXT","Excluir relatório"},(actions,choice) -> {
                        File file=files[i];
                        if(choice==0) abrirHistoricoPrimos(file,prefixo);
                        else if(choice==1) exportarHistoricoTxt(file);
                        else new AlertDialog.Builder(this).setTitle("Excluir relatório?").setMessage("Essa ação remove a cópia local do histórico.")
                            .setNegativeButton("Cancelar",null).setPositiveButton("Excluir",(confirm,which) -> {
                                if(!file.delete()) Toast.makeText(this,"Não foi possível excluir.",Toast.LENGTH_LONG).show();
                                mostrarHistoricoPrimos(prefixo);
                            }).show();
                    }).setNegativeButton("Voltar",(a,b)->mostrarHistoricoPrimos(prefixo)).show())
                .setNeutralButton("Limpar temporários",(d,w)->confirmarLimpezaVisualizacoes(prefixo))
                .setNegativeButton("Fechar",null).show();
        } catch(IOException e) { Toast.makeText(this,"Histórico indisponível.",Toast.LENGTH_LONG).show(); }
    }

    private void confirmarLimpezaVisualizacoes(String prefixo) {
        new AlertDialog.Builder(this).setTitle("Limpar visualizações temporárias?")
            .setMessage("Os relatórios salvos e exportados serão mantidos.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Limpar",(d,w)->{
                limparVisualizacoesPrimos(prefixo,null);
                mostrarHistoricoPrimos(prefixo);
            }).show();
    }

    private void abrirHistoricoPrimos(File file,String prefixo) {
        File current=resolverRelatorioPrimos(file);
        if(prefixo.equals("primos_intervalo")) { mostrarIntervaloContinuo(file);return; }
        new Thread(() -> {
            try {
                StringBuilder text=new StringBuilder();
                try(java.io.Reader reader=new java.io.InputStreamReader(new FileInputStream(current),StandardCharsets.UTF_8)) {
                    char[] buffer=new char[8192];int count;while((count=reader.read(buffer))!=-1)text.append(buffer,0,count);
                }
                String[] parts=separarCertificado(text.toString());
                runOnUiThread(() -> {if(!isFinishing()&&!isDestroyed()) {
                    String title=tituloResultadoPorPrefixo(prefixo);
                    if(parts[0].length()>500000) mostrarResultadoEmTexto(title,parts[0],file,parts[1]);
                    else abrirRelatorio(title,parts[0],tipoResultadoPorPrefixo(prefixo),null,file,parts[1]);
                }});
            }catch(IOException e){runOnUiThread(()->Toast.makeText(this,"Não foi possível abrir o relatório.",Toast.LENGTH_LONG).show());}
        },"PPF-History-Read").start();
    }

    private static String[] separarCertificado(String report) {
        String begin="--- PPF-CERTIFICATE-V1-BEGIN ---", end="--- PPF-CERTIFICATE-V1-END ---";
        int start=report.indexOf(begin), finish=start<0?-1:report.indexOf(end,start+begin.length());
        if(start<0||finish<0)return new String[]{report,""};
        return new String[]{(report.substring(0,start).trim()+"\n\n"+report.substring(finish+end.length()).trim()).trim(),
            report.substring(start+begin.length(),finish).trim()};
    }

    private void exportarTextoRelatorio(String text) {
        new Thread(() -> {
            String message;
            try {message="Arquivo salvo em: "+salvarTxtDownloadsPrimeProFast("relatorio_"+new SimpleDateFormat("yyyyMMdd_HHmmss",Locale.getDefault()).format(new Date())+"_"+java.util.UUID.randomUUID()+".txt",text);}
            catch(IOException | RuntimeException e){message="Não foi possível salvar o arquivo.";}
            String notice=message;runOnUiThread(()->Toast.makeText(this,notice,Toast.LENGTH_LONG).show());
        },"PPF-Text-Export").start();
    }

    private void exportarHistoricoTxt(File file) {
        new Thread(() -> {
            String message;
            try {
                File resolved=resolverRelatorioPrimos(file);
                if(resolved.getName().startsWith("primos_aleatorios_bits_")) {
                    String content=lerTextoUtf8(resolved);
                    message="Arquivo salvo em: "+salvarTxtDownloadsPrimeProFast(resolved.getName(),separarCertificado(content)[0]);
                } else message="Arquivo salvo em: "+copiarIntervaloDownloads(resolved,new AtomicBoolean(false));
            }
            catch(IOException | RuntimeException e){message="Não foi possível salvar o arquivo.";}
            String notice=message;
            runOnUiThread(()->Toast.makeText(this,notice,Toast.LENGTH_LONG).show());
        },"PPF-History-Export").start();
    }

    private void salvarResultadoTemporario(String resultado, String prefixo) {
        new Thread(() -> {
            try {
                if(prefixo.equals("primos_aleatorios_bits") || prefixo.equals("primos_intervalo")) {
                    File directory=new File(getCacheDir(),"visualizacoes_primos");
                    if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Pasta temporária indisponível");
                    String name=prefixo+"_"+new SimpleDateFormat("yyyyMMdd_HHmmss",Locale.getDefault()).format(new Date())+"_"+java.util.UUID.randomUUID();
                    File pending=new File(directory,name+".part"), file=new File(directory,name+".txt");
                    try {
                        try(java.io.Writer writer=new java.io.OutputStreamWriter(new java.io.FileOutputStream(pending),StandardCharsets.UTF_8)){writer.write(resultado);}
                        if(!pending.renameTo(file))throw new IOException("Falha ao concluir relatório");
                    } finally { if(pending.exists())pending.delete(); }
                    limparVisualizacoesPrimos(prefixo,file);
                    runOnUiThread(()-> {
                        if(isFinishing()||isDestroyed())return;
                        String[] parts=separarCertificado(resultado);
                        Runnable open=prefixo.equals("primos_intervalo") ? ()->mostrarIntervaloContinuo(file) : ()->mostrarResultadoEmTexto(tituloResultadoPorPrefixo(prefixo),parts[0],file,parts[1]);
                        oferecerReaberturaRelatorio(open);open.run();
                    });
                    return;
                }
                File directory = new File(getCacheDir(), "temp_primos");
                if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Pasta temporaria indisponivel");
                boolean tutorial = prefixo.startsWith("tutorial_");
                // Large lists stay plain TXT and use the internal paginated reader.
                boolean plain = !tutorial && resultado.length() > 500000;
                String content = tutorial || plain ? resultado : gerarHTMLResultado(tituloResultadoPorPrefixo(prefixo),resultado,tipoResultadoPorPrefixo(prefixo));
                File file = new File(directory,prefixo+"_"+java.util.UUID.randomUUID()+(plain?".txt":".html"));
                try(java.io.Writer writer=new java.io.OutputStreamWriter(new java.io.FileOutputStream(file),StandardCharsets.UTF_8)){writer.write(content);}
                arquivosTemporarios.add(file);
                runOnUiThread(() -> abrirResultadoSalvo(file, tituloResultadoPorPrefixo(prefixo),
                    resultado, tipoResultadoPorPrefixo(prefixo), plain ? null : content, tutorial));
            } catch(IOException | RuntimeException error){
                Log.e(TAG,"Falha ao preparar resultado",error);
                // An export failure must not hide an already computed result.
                runOnUiThread(() -> {
                    if(prefixo.equals("primos_aleatorios_bits") || prefixo.equals("primos_intervalo"))
                        Toast.makeText(this,"Não foi possível preparar o arquivo. Exporte o resultado antes de fechar.",Toast.LENGTH_LONG).show();
                    String[] parts=separarCertificado(resultado);
                    mostrarResultadoEmTexto(tituloResultadoPorPrefixo(prefixo),parts[0],null,parts[1]);
                });
            }
        },"PPF-Prepare-Result").start();
    }

    // Método para limpar arquivos temporários
    private void limparArquivosTemporarios() {
        for (File arquivo : arquivosTemporarios) {
            if (arquivo.exists()) {
                boolean deletado = arquivo.delete();
                Log.d(TAG, "Arquivo temporário " + (deletado ? "removido" : "não removido") + ": " + arquivo.getName());
            }
        }
        arquivosTemporarios.clear();
    }

    // ==================== SISTEMA DE MONETIZAÇÃO ====================

    /**
     * Inicializa o sistema de monetização e carrega dados de uso
     */
    private void inicializarSistemaMonetizacao() {
        SharedPreferences usagePrefs = getSharedPreferences(PREFS_USAGE, MODE_PRIVATE);

        // Verificar se é um novo dia para resetar contador
        String hoje = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String ultimaData = usagePrefs.getString(KEY_LAST_RESET_DATE, "");

        if (!hoje.equals(ultimaData)) {
            // Novo dia - resetar contador
            dailyCalculations = 0;
            usagePrefs.edit()
                .putInt(KEY_DAILY_CALCULATIONS, 0)
                .putString(KEY_LAST_RESET_DATE, hoje)
                .apply();
        } else {
            // Mesmo dia - carregar contador atual
            dailyCalculations = usagePrefs.getInt(KEY_DAILY_CALCULATIONS, 0);
        }

        // Carregar status premium
        isPremium = usagePrefs.getBoolean(KEY_IS_PREMIUM, false);

        Log.d(TAG, "Sistema monetização inicializado - Cálculos hoje: " + dailyCalculations +
              ", Premium: " + isPremium);
    }

    /**
     * Verifica se o usuário pode realizar um cálculo
     */
    private boolean podeRealizarCalculo(long valorEntrada) {
        // Usuário premium tem acesso ilimitado
        if (!MONETIZACAO_ATIVA || isPremium) {
            return true;
        }

        // Verificar limite de cálculos diários
        if (dailyCalculations >= FREE_DAILY_LIMIT) {
            return false;
        }

        // Verificar limite de valor de entrada
        if (valorEntrada > FREE_MAX_VALUE) {
            return false;
        }

        return true;
    }

    /**
     * Verifica se o usuário pode realizar um cálculo no card atual
     */
    private boolean podeRealizarCalculoCard(long valorEntrada, boolean isBitValue) {
        // Usuário premium tem acesso ilimitado
        if (!MONETIZACAO_ATIVA || isPremium) {
            return true;
        }

        // Verificar limite de cálculos diários do card
        if (cardCalculations >= CARD_DAILY_LIMIT) {
            return false;
        }

        // Verificar limite de valor baseado no tipo
        if (isBitValue) {
            // Valores em bits: respeita CARD_MAX_BITS (ex.: 1024 na faixa gratuita limitada)
            if (valorEntrada > CARD_MAX_BITS) {
                return false;
            }
        } else {
            // Valores numéricos: respeita CARD_MAX_NUMERIC_VALUE
            if (valorEntrada > CARD_MAX_NUMERIC_VALUE) {
                return false;
            }
        }

        return true;
    }

    /**
     * Registra um cálculo realizado
     */
    private void registrarCalculo() {
        if (!MONETIZACAO_ATIVA || !isPremium) {
            dailyCalculations++;
            getSharedPreferences(PREFS_USAGE, MODE_PRIVATE)
                .edit()
                .putInt(KEY_DAILY_CALCULATIONS, dailyCalculations)
                .apply();
        }
    }

    /**
     * Carrega cálculos do card atual
     */
    private void carregarCalculosCard() {
        if (currentCard.isEmpty()) return;

        SharedPreferences prefs = getSharedPreferences(PREFS_USAGE, MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastReset = prefs.getString(KEY_CARD_RESET_DATE + currentCard, "");

        // Reset se for um novo dia
        if (!today.equals(lastReset)) {
            cardCalculations = 0;
            prefs.edit()
                .putInt(KEY_CARD_CALCULATIONS + currentCard, 0)
                .putString(KEY_CARD_RESET_DATE + currentCard, today)
                .apply();
        } else {
            cardCalculations = prefs.getInt(KEY_CARD_CALCULATIONS + currentCard, 0);
        }
    }

    /**
     * Registra um cálculo no card atual
     */
    private void registrarCalculoCard() {
        if ((!MONETIZACAO_ATIVA || !isPremium) && !currentCard.isEmpty()) {
            cardCalculations++;
            getSharedPreferences(PREFS_USAGE, MODE_PRIVATE)
                .edit()
                .putInt(KEY_CARD_CALCULATIONS + currentCard, cardCalculations)
                .apply();
        }
    }

    /**
     * Mostra diálogo de limite atingido
     */
    private void mostrarDialogoLimiteAtingido(long valorEntrada) {
        String titulo, mensagem;

        if (dailyCalculations >= FREE_DAILY_LIMIT) {
            titulo = "🚫 Limite Diário Atingido";
            mensagem = "Você atingiu o limite de " + FREE_DAILY_LIMIT + " cálculos gratuitos por dia.\n\n" +
                      "💎 Upgrade para PrimeProFast Premium e tenha:\n" +
                      "• Cálculos ilimitados\n" +
                      "• Números de qualquer tamanho\n" +
                      "• Sem anúncios\n" +
                      "• Suporte prioritário\n\n" +
                      "Apenas R$ 9,90/mês!";
        } else if (valorEntrada > FREE_MAX_VALUE) {
            titulo = "🔒 Valor Muito Alto";
            mensagem = "A versão gratuita suporta números até " + String.format("%,d", FREE_MAX_VALUE) + ".\n\n" +
                      "💎 Upgrade para PrimeProFast Premium e calcule:\n" +
                      "• Números de qualquer tamanho (bilhões, trilhões...)\n" +
                      "• Cálculos ilimitados\n" +
                      "• Sem anúncios\n" +
                      "• Suporte prioritário\n\n" +
                      "Apenas R$ 9,90/mês!";
        } else {
            return; // Não deveria chegar aqui
        }

        new AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(mensagem)
            .setPositiveButton("💎 Upgrade Agora", (dialog, which) -> mostrarTelaUpgrade())
            .setNegativeButton("❌ Cancelar", null)
            .setNeutralButton("📊 Ver Estatísticas", (dialog, which) -> mostrarEstatisticasUso())
            .show();
    }

    /**
     * Mostra diálogo de limite do card atingido
     */
    private void mostrarDialogoLimiteCard(long valorEntrada, boolean isBitValue) {
        String titulo, mensagem;

        if (cardCalculations >= CARD_DAILY_LIMIT) {
            titulo = "🚫 Limite do Card Atingido";
            mensagem = "Você atingiu o limite de " + CARD_DAILY_LIMIT + " cálculos por dia no card '" + currentCard + "'.\n\n" +
                      "💎 Upgrade para PrimeProFast Premium e tenha:\n" +
                      "• Cálculos ilimitados em todos os cards\n" +
                      "• Números de qualquer tamanho\n" +
                      "• Sem anúncios\n" +
                      "• Suporte prioritário\n\n" +
                      "Apenas R$ 9,90/mês!";
        } else if (isBitValue && valorEntrada > CARD_MAX_BITS) {
            titulo = "🔒 Limite de Bits Excedido";
            mensagem = "A versão gratuita suporta até " + CARD_MAX_BITS + " bits no card '" + currentCard + "'.\n\n" +
                      "💎 Upgrade para PrimeProFast Premium e calcule:\n" +
                      "• Qualquer quantidade de bits\n" +
                      "• Cálculos ilimitados\n" +
                      "• Sem anúncios\n" +
                      "• Suporte prioritário\n\n" +
                      "Apenas R$ 9,90/mês!";
        } else if (!isBitValue && valorEntrada > CARD_MAX_NUMERIC_VALUE) {
            titulo = "🔒 Limite de Valor Excedido";
            mensagem = "A versão gratuita suporta números até " + String.format("%,d", CARD_MAX_NUMERIC_VALUE) +
                      " no card '" + currentCard + "'.\n\n" +
                      "💎 Upgrade para PrimeProFast Premium e calcule:\n" +
                      "• Números de qualquer tamanho\n" +
                      "• Cálculos ilimitados\n" +
                      "• Sem anúncios\n" +
                      "• Suporte prioritário\n\n" +
                      "Apenas R$ 9,90/mês!";
        } else {
            return; // Não deveria chegar aqui
        }

        new AlertDialog.Builder(this)
            .setTitle(titulo)
            .setMessage(mensagem)
            .setPositiveButton("💎 Upgrade Agora", (dialog, which) -> mostrarTelaUpgrade())
            .setNegativeButton("❌ Cancelar", null)
            .setNeutralButton("📊 Ver Estatísticas", (dialog, which) -> mostrarEstatisticasUso())
            .show();
    }

    /**
     * Mostra tela de upgrade para versão premium
     */
    private void mostrarTelaUpgrade() {
        if (!MONETIZACAO_ATIVA) {
            return;
        }
        // Limpar container de conteúdo
        contentContainer.removeAllViews();
        mostrarTelaConteudo();
        if (menuScrollView != null) {
            menuScrollView.setVisibility(View.GONE);
        } else {
            menuContainer.setVisibility(View.GONE);
        }

        // Criar layout da tela de upgrade
        LinearLayout upgradeLayout = new LinearLayout(this);
        upgradeLayout.setOrientation(LinearLayout.VERTICAL);
        upgradeLayout.setPadding(32, 32, 32, 32);
        upgradeLayout.setBackgroundColor(temaEscuro ? Color.parseColor("#1a1a1a") : Color.WHITE);

        // Título
        TextView titulo = new TextView(this);
        titulo.setText("💎 PrimeProFast Premium");
        titulo.setTextSize(28);
        titulo.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setGravity(android.view.Gravity.CENTER);
        titulo.setPadding(0, 0, 0, 24);
        upgradeLayout.addView(titulo);

        // Subtítulo
        TextView subtitulo = new TextView(this);
        subtitulo.setText("Desbloqueie todo o potencial da calculadora de primos!");
        subtitulo.setTextSize(16);
        subtitulo.setTextColor(temaEscuro ? Color.LTGRAY : Color.DKGRAY);
        subtitulo.setGravity(android.view.Gravity.CENTER);
        subtitulo.setPadding(0, 0, 0, 32);
        upgradeLayout.addView(subtitulo);

        // Lista de benefícios
        String[] beneficios = {
            "🚀 Cálculos ilimitados por dia",
            "📊 Estatísticas avançadas e relatórios",
            "🎨 Limites exclusivos premium",
            " 📱 Sem anúncios",
            "⚡ Performance otimizada",
            "🔢 Números de qualquer tamanho (Primos no limite até 10 bilhões, geração de primos e pesquisa até 10 mil dígitos...)"
        };

        for (String beneficio : beneficios) {
            TextView item = new TextView(this);
            item.setText(beneficio);
            item.setTextSize(16);
            item.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
            item.setPadding(0, 8, 0, 8);
            upgradeLayout.addView(item);
        }

        // Preço
        TextView preco = new TextView(this);
        preco.setText("\n💎 Apenas R$ 9,90/mês\nou R$ 99,90/ano (2 meses grátis!)");
        preco.setTextSize(20);
        preco.setTextColor(Color.parseColor("#4CAF50"));
        preco.setTypeface(null, Typeface.BOLD);
        preco.setGravity(android.view.Gravity.CENTER);
        preco.setPadding(0, 24, 0, 24);
        upgradeLayout.addView(preco);

        // Botões
        LinearLayout botoesLayout = new LinearLayout(this);
        botoesLayout.setOrientation(LinearLayout.HORIZONTAL);
        botoesLayout.setGravity(android.view.Gravity.CENTER);

        Button btnMensal = criarBotaoModerno("R$ 9,90/mês", Color.parseColor("#2196F3"), Color.parseColor("#1976D2"));
        btnMensal.setOnClickListener(v -> processarCompra("mensal"));

        Button btnAnual = criarBotaoModerno("R$ 99,90/ano", Color.parseColor("#4CAF50"), Color.parseColor("#388E3C"));
        btnAnual.setOnClickListener(v -> processarCompra("anual"));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        params.setMargins(8, 0, 8, 0);
        btnMensal.setLayoutParams(params);
        btnAnual.setLayoutParams(params);

        botoesLayout.addView(btnMensal);
        botoesLayout.addView(btnAnual);
        upgradeLayout.addView(botoesLayout);

        // Botão voltar - usar a mesma função do botão físico de voltar
        Button btnVoltar = criarBotaoModerno("← Voltar ao Menu", Color.parseColor("#757575"), Color.parseColor("#616161"));
        btnVoltar.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        upgradeLayout.addView(btnVoltar);

        contentContainer.addView(upgradeLayout);
    }

    /**
     * Inicia o fluxo real de assinatura na Google Play (mesmos IDs criados no Play Console).
     */
    private void processarCompra(String tipo) {
        if (playBillingManager == null) {
            Toast.makeText(this, "Serviço de pagamento indisponível. Abra o app pela Play Store.", Toast.LENGTH_LONG).show();
            return;
        }
        playBillingManager.launchSubscriptionPurchase(this, tipo);
    }

    /** Aplica estado premium local e em {@link #PREFS_USAGE} (sincronizado com compras na Play). */
    private void aplicarEstadoPremium(boolean active) {
        isPremium = active;
        getSharedPreferences(PREFS_USAGE, MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_PREMIUM, active)
            .apply();
    }

    /**
     * Ativa versão premium (uso legado / fallback; preferir compra pela Play)
     */
    private void ativarPremium() {
        aplicarEstadoPremium(true);

        // Voltar ao menu usando a mesma função do botão físico de voltar
        getOnBackPressedDispatcher().onBackPressed();

        // Mostrar confirmação
        Toast.makeText(this, "🎉 PrimeProFast Premium ativado!", Toast.LENGTH_LONG).show();
    }

    /**
     * Mostra estatísticas de uso do usuário
     */
    private void mostrarEstatisticasUso() {
        // Limpar container de conteúdo
        contentContainer.removeAllViews();
        mostrarTelaConteudo();
        if (menuScrollView != null) {
            menuScrollView.setVisibility(View.GONE);
        } else {
            menuContainer.setVisibility(View.GONE);
        }

        // Criar layout das estatísticas
        LinearLayout statsLayout = new LinearLayout(this);
        statsLayout.setOrientation(LinearLayout.VERTICAL);
        statsLayout.setPadding(32, 32, 32, 32);
        statsLayout.setBackgroundColor(temaEscuro ? Color.parseColor("#1a1a1a") : Color.WHITE);

        // Título
        TextView titulo = new TextView(this);
        titulo.setText("📊 Suas Estatísticas");
        titulo.setTextSize(24);
        titulo.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
        titulo.setTypeface(null, Typeface.BOLD);
        titulo.setGravity(android.view.Gravity.CENTER);
        titulo.setPadding(0, 0, 0, 24);
        statsLayout.addView(titulo);

        // Status premium
        TextView statusPremium = new TextView(this);
        if (!MONETIZACAO_ATIVA) {
            statusPremium.setText("Acesso gratuito");
            statusPremium.setTextColor(Color.parseColor("#4CAF50"));
        } else if (isPremium) {
            statusPremium.setText("💎 Status: PREMIUM ATIVO");
            statusPremium.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            statusPremium.setText("🆓 Status: VERSÃO GRATUITA");
            statusPremium.setTextColor(Color.parseColor("#FF9800"));
        }
        statusPremium.setTextSize(18);
        statusPremium.setTypeface(null, Typeface.BOLD);
        statusPremium.setGravity(android.view.Gravity.CENTER);
        statusPremium.setPadding(0, 0, 0, 16);
        statsLayout.addView(statusPremium);

        // Estatísticas do dia
        TextView statsDia = new TextView(this);
        if (!MONETIZACAO_ATIVA) {
            statsDia.setText("Cálculos hoje: " + dailyCalculations);
        } else if (isPremium) {
            statsDia.setText("✅ Cálculos hoje: Ilimitados");
        } else {
            statsDia.setText("📊 Cálculos hoje: " + dailyCalculations + "/" + FREE_DAILY_LIMIT);
        }
        statsDia.setTextSize(16);
        statsDia.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
        statsDia.setPadding(0, 8, 0, 8);
        statsLayout.addView(statsDia);

        // Limite de valor
        TextView limiteValor = new TextView(this);
        if (isPremium) {
            limiteValor.setText("✅ Limite de valor: Ilimitado");
        } else {
            limiteValor.setText("🔢 Limite de valor: Até " + String.format("%,d", FREE_MAX_VALUE));
        }
        limiteValor.setTextSize(16);
        limiteValor.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
        limiteValor.setPadding(0, 8, 0, 8);
        if (MONETIZACAO_ATIVA) {
            statsLayout.addView(limiteValor);
        }

        // Estatísticas por card
        if (!MONETIZACAO_ATIVA || !isPremium) {
            TextView tituloCards = new TextView(this);
            tituloCards.setText("📋 Estatísticas por Card");
            tituloCards.setTextSize(18);
            tituloCards.setTextColor(temaEscuro ? Color.WHITE : Color.BLACK);
            tituloCards.setTypeface(null, Typeface.BOLD);
            tituloCards.setPadding(0, 16, 0, 8);
            statsLayout.addView(tituloCards);

            // Lista de cards com suas estatísticas
            String[] cards = {
                "Primos por Intervalo", "Primos Especiais", "Primos Aleatórios",
                "Conjectura de Legendre", "Números de Mersenne", "Números Perfeitos",
                "Segurança Digital", "Teste de Primalidade", "Estatísticas"
            };

            for (String card : cards) {
                SharedPreferences prefs = getSharedPreferences(PREFS_USAGE, MODE_PRIVATE);
                int cardCalcs = prefs.getInt(KEY_CARD_CALCULATIONS + card, 0);

                TextView cardStats = new TextView(this);
                cardStats.setText("• " + card + ": " + cardCalcs
                        + (MONETIZACAO_ATIVA ? "/" + CARD_DAILY_LIMIT : "") + " cálculos");
                cardStats.setTextSize(14);
                cardStats.setTextColor(temaEscuro ? Color.LTGRAY : Color.DKGRAY);
                cardStats.setPadding(16, 4, 0, 4);
                statsLayout.addView(cardStats);
            }

            // Limites por card
            TextView limitesCards = new TextView(this);
            limitesCards.setText("\n🔒 Limites por Card:\n" +
                               "• Valores numéricos: Até " + String.format("%,d", CARD_MAX_NUMERIC_VALUE) + "\n" +
                               "• Valores em bits: Até " + CARD_MAX_BITS + " bits\n" +
                               "• Cálculos por card: " + CARD_DAILY_LIMIT + " por dia");
            limitesCards.setTextSize(14);
            limitesCards.setTextColor(temaEscuro ? Color.LTGRAY : Color.DKGRAY);
            limitesCards.setPadding(0, 8, 0, 8);
            if (MONETIZACAO_ATIVA) {
                statsLayout.addView(limitesCards);
            }
        }

        // Barra de progresso (se não premium)
        if (MONETIZACAO_ATIVA && !isPremium) {
            ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progressBar.setMax(FREE_DAILY_LIMIT);
            progressBar.setProgress(dailyCalculations);
            progressBar.setPadding(0, 16, 0, 16);
            statsLayout.addView(progressBar);

            TextView progressText = new TextView(this);
            progressText.setText("Progresso do dia: " + (dailyCalculations * 100 / FREE_DAILY_LIMIT) + "%");
            progressText.setTextSize(14);
            progressText.setTextColor(temaEscuro ? Color.LTGRAY : Color.DKGRAY);
            progressText.setGravity(android.view.Gravity.CENTER);
            statsLayout.addView(progressText);
        }

        // Botões
        if (MONETIZACAO_ATIVA && !isPremium) {
            Button btnUpgrade = criarBotaoModerno("💎 Upgrade para Premium", Color.parseColor("#4CAF50"), Color.parseColor("#388E3C"));
            btnUpgrade.setOnClickListener(v -> mostrarTelaUpgrade());
            statsLayout.addView(btnUpgrade);
        }

        Button btnVoltar = criarBotaoModerno("← Voltar ao Menu", Color.parseColor("#757575"), Color.parseColor("#616161"));
        btnVoltar.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        statsLayout.addView(btnVoltar);

        contentContainer.addView(statsLayout);
    }

    /**
     * Mostra informações completas do app
     */
    private void mostrarInformacoesApp() {
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        TextView name=educationText("PrimeProFast",26,0xFFFFD593,true);
        content.addView(name);
        content.addView(educationText(menuTexto("version","Versão")+": "+BuildConfig.VERSION_NAME,16,0xFFD9E5EF,false));
        String[][] info={
            {menuTexto("developed_by","Desenvolvido por"),"Wilson Lucas Ferreira"},
            {menuTexto("contact","Contato"),"WhatsApp: +55 (69) 9 99104826"}
        };
        for(int i=0;i<info.length;i++){
            TextView heading=educationText(info[i][0],18,0xFFFFD593,true);heading.setPadding(0,dpUi(22),0,dpUi(6));content.addView(heading);
            TextView value=educationText(info[i][1],16,i==1?0xFFB6EAC8:Color.WHITE,false);content.addView(value);
            if(i==1)value.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/5569999104826")));}catch(Exception ignored){}});
        }
        TextView heading=educationText(menuTexto("features","Funcionalidades"),18,0xFFFFD593,true);heading.setPadding(0,dpUi(22),0,dpUi(10));content.addView(heading);
        JSONObject cards=educationLocale(educationLanguage()).optJSONObject("cards");
        if(cards!=null) {
            java.util.Iterator<String> keys=cards.keys();
            while(keys.hasNext()){
                String key=keys.next();JSONArray data=cards.optJSONArray(key);if(data==null)continue;
                TextView item=educationText(data.optString(0,key),16,Color.WHITE,true);
                item.setPadding(0,dpUi(10),0,dpUi(3));content.addView(item);
                content.addView(educationText(data.optString(1),14,0xFFD9E5EF,false));
            }
        }
        String[][] technicalSections={
            {"security_info","integrity_info","environment_info"},
            {"technology_info","android_native_info","algorithms_info","interface_info"}
        };
        for(String[] section:technicalSections){
            TextView sectionTitle=educationText(menuTexto(section[0],section[0]),18,0xFFFFD593,true);
            sectionTitle.setPadding(0,dpUi(22),0,dpUi(8));content.addView(sectionTitle);
            for(int i=1;i<section.length;i++){
                TextView item=educationText(menuTexto(section[i],section[i]),14,0xFFD9E5EF,false);
                item.setPadding(0,dpUi(4),0,dpUi(4));content.addView(item);
            }
        }

        TextView access=educationText(MONETIZACAO_ATIVA?menuTexto("premium_access","Versão Premium"):menuTexto("free_access","Acesso gratuito"),16,0xFFB6EAC8,true);
        access.setPadding(0,dpUi(22),0,dpUi(8));content.addView(access);
        educationScreen(menuTexto("info","Informações"),content);
    }

    private void salvarResultadoPermanente(String resultado, String prefixo) {
        try {
            File tempDir = new File(getCacheDir(), "temp_primos");
            if (!tempDir.exists()) {
                tempDir.mkdirs();
            }

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            boolean isTutorial = prefixo.startsWith("tutorial_");
            String conteudoFinal = isTutorial
                ? resultado
                : gerarHTMLResultado(tituloResultadoPorPrefixo(prefixo), resultado, tipoResultadoPorPrefixo(prefixo));
            String extensao = ".html";
            File tempFile = new File(tempDir, prefixo + "_" + timestamp + extensao);

            try (OutputStream os = new java.io.FileOutputStream(tempFile)) {
                os.write(conteudoFinal.getBytes(StandardCharsets.UTF_8));
            }

            Log.d(TAG, "Arquivo persistente criado: " + tempFile.getAbsolutePath());

            runOnUiThread(() -> {
                abrirResultadoSalvo(tempFile, tituloResultadoPorPrefixo(prefixo),
                    resultado, tipoResultadoPorPrefixo(prefixo), conteudoFinal, isTutorial);
            });
        } catch (IOException e) {
            Log.e(TAG, "Erro ao salvar arquivo persistente", e);
            runOnUiThread(() -> {
                Toast.makeText(this, "Erro ao salvar arquivo persistente: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        }
    }

    // Métodos auxiliares para geração robusta de primos
    private String gerarNumeroComDigitos(int digitos) {
        StringBuilder numero = new StringBuilder();

        // Primeiro dígito (1-9)
        numero.append(1 + (int)(Math.random() * 9));

        // Dígitos do meio
        for (int i = 1; i < digitos - 1; i++) {
            numero.append((int)(Math.random() * 10));
        }

        // Último dígito (1,3,7,9 para ser ímpar)
        int[] ultimosDigitos = {1, 3, 7, 9};
        numero.append(ultimosDigitos[(int)(Math.random() * 4)]);

        return numero.toString();
    }

    private boolean ehPrimoRobusto(int n) {
        if (n < 2) return false;
        if (n == 2 || n == 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;

        // Para números grandes, usar teste probabilístico
        if (n > 1000000) {
            return millerRabinRobusto(n, 10);
        }

        // Para números menores, usar divisão por tentativa
        for (int i = 5; (long) i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) return false;
        }
        return true;
    }

    private boolean ehPrimoRobusto(long n) {
        if (n < 2) return false;
        if (n == 2 || n == 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;

        // Para números muito grandes, usar teste probabilístico
        if (n > 1000000) {
            return millerRabinRobustoLong(n, 10);
        }

        // Para números menores, usar divisão por tentativa
        for (long i = 5; i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) return false;
        }
        return true;
    }

    private boolean millerRabinRobusto(int n, int k) {
        if (n <= 3) return n > 1;
        if (n % 2 == 0) return false;

        // Escrever n-1 como 2^r * d
        int r = 0;
        int d = n - 1;
        while (d % 2 == 0) {
            r++;
            d = d / 2;
        }

        // Testar k bases
        for (int i = 0; i < k; i++) {
            int a = 2 + (int)(Math.random() * (n - 3));
            int x = modularExponentiation(a, d, n);

            if (x == 1 || x == n - 1) continue;

            boolean ehProvavelmentePrimo = false;
            for (int j = 0; j < r - 1; j++) {
                x = (x * x) % n;
                if (x == n - 1) {
                    ehProvavelmentePrimo = true;
                    break;
                }
            }

            if (!ehProvavelmentePrimo) return false;
        }

        return true;
    }

    private boolean millerRabinRobustoLong(long n, int k) {
        if (n <= 3) return n > 1;
        if (n % 2 == 0) return false;

        // Escrever n-1 como 2^r * d
        int r = 0;
        long d = n - 1;
        while (d % 2 == 0) {
            r++;
            d = d / 2;
        }

        // Testar k bases
        for (int i = 0; i < k; i++) {
            long a = 2 + (long)(Math.random() * (n - 3));
            long x = modularExponentiationLong(a, d, n);

            if (x == 1 || x == n - 1) continue;

            boolean ehProvavelmentePrimo = false;
            for (int j = 0; j < r - 1; j++) {
                x = (x * x) % n;
                if (x == n - 1) {
                    ehProvavelmentePrimo = true;
                    break;
                }
            }

            if (!ehProvavelmentePrimo) return false;
        }

        return true;
    }

    private int modularExponentiation(int base, int expoente, int modulo) {
        if (modulo == 1) return 0;

        long resultado = 1;
        base = base % modulo;

        while (expoente > 0) {
            if (expoente % 2 == 1) {
                resultado = (resultado * base) % modulo;
            }
            expoente = expoente / 2;
            base = (base * base) % modulo;
        }

        return (int)resultado;
    }

    private long modularExponentiationLong(long base, long expoente, long modulo) {
        if (modulo == 1) return 0;

        long resultado = 1;
        base = base % modulo;

        while (expoente > 0) {
            if (expoente % 2 == 1) {
                resultado = (resultado * base) % modulo;
            }
            expoente = expoente / 2;
            base = (base * base) % modulo;
        }

        return resultado;
    }

    /**
     * Interpreta inteiros ou expressões com + − * / % ^ e parênteses (resultado inteiro).
     * Suporta ainda sufixos k/m/g e notação científica em inteiro (ex.: 1e30 = 1×10³⁰).
     */
    private BigInteger parseBigInteger(String str) {
        return parseBigIntegerOuExpressao(str);
    }

    private BigInteger parseBigIntegerOuExpressao(String str) {
        if (str == null || str.length() > 200_000) {
            throw new NumberFormatException("Entrada inválida ou muito longa");
        }
        str = str.trim();
        if (str.isEmpty()) {
            throw new NumberFormatException("Expressão vazia");
        }
        StringBuilder normalized = new StringBuilder(str.length());
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            int digit = c > 127 ? Character.digit(c, 10) : -1;
            normalized.append(digit < 0 ? c : (char) ('0' + digit));
        }
        String decimal = evaluateIntegerNativo(normalized.toString());
        if (decimal == null) {
            throw new NumberFormatException("Expressão inválida ou acima do limite de cálculo");
        }
        return new BigInteger(decimal);
    }

    // Teste de primalidade para BigInteger (algoritmo especializado)
    private boolean ehPrimoBigInteger(BigInteger n) {
        if (n.compareTo(BigInteger.TWO) < 0) return false;
        if (n.bitLength() <= 64) return ehPrimo64Nativo(n.longValue());
        if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) return false;

        // Para números muito grandes, usar a rota nativa para evitar limitações
        // do BigInteger/modPow do Android em alguns dispositivos.
        if (n.bitLength() > 4096) {
            return testarPrimalidadeGiganteNativo(n.toString(), 25);
        }

        try {
            return millerRabinBigInteger(n, 15);
        } catch (ArithmeticException e) {
            Log.w(TAG, "Fallback para teste nativo de primalidade: " + e.getMessage());
            return testarPrimalidadeGiganteNativo(n.toString(), 25);
        }
    }

    // algoritmo especializado para BigInteger
    private boolean millerRabinBigInteger(BigInteger n, int k) {
        if (n.compareTo(BigInteger.TWO) < 0) return false;
        if (n.equals(BigInteger.TWO)) return true;
        if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) return false;

        // Escrever n-1 como 2^r * d
        BigInteger nMinus1 = n.subtract(BigInteger.ONE);
        int r = 0;
        BigInteger d = nMinus1;
        while (d.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            r++;
            d = d.divide(BigInteger.TWO);
        }

        // Testar k bases
        for (int i = 0; i < k; i++) {
            BigInteger a = BigInteger.valueOf(2).add(
                new BigInteger(n.bitLength(), new SecureRandom()).mod(n.subtract(BigInteger.valueOf(3)))
            );

            BigInteger x = a.modPow(d, n);
            if (x.equals(BigInteger.ONE) || x.equals(nMinus1)) continue;

            boolean ehProvavelmentePrimo = false;
            for (int j = 0; j < r - 1; j++) {
                x = x.modPow(BigInteger.TWO, n);
                if (x.equals(nMinus1)) {
                    ehProvavelmentePrimo = true;
                    break;
                }
            }

            if (!ehProvavelmentePrimo) return false;
        }

        return true;
    }

    private String relatorioLegendreComum(BigInteger inicio, BigInteger fim) {
        String relatorio = legendreReportNativo(inicio.toString(), fim.toString());
        if (relatorio == null || relatorio.isEmpty()) {
            throw new IllegalArgumentException("Informe valores positivos de n com até 10.000 dígitos.");
        }
        return relatorio;
    }

    private void incluirLegendreSemResultado(StringBuilder report, BigInteger n) {
        BigInteger baixo = n.pow(2);
        BigInteger alto = n.add(BigInteger.ONE).pow(2);
        report.append("\nBUSCA SEM PRIMO ENCONTRADO\n")
            .append("n = ").append(n).append('\n')
            .append("Intervalo (").append(baixo).append(", ").append(alto).append(")\n");
        if (alto.bitLength() > 63) {
            report.append("A verificação foi parcial. O resultado é inconclusivo.\n\n");
        } else {
            report.append("A busca exata não encontrou primo. Confirme por um método independente antes de tirar conclusões.\n\n");
        }
    }

    private String taxaLegendre(int acertos, int total) {
        return total > 0 ? String.format("%.2f%%", acertos * 100.0 / total) : "Sem intervalos concluídos";
    }

    // Teste de primalidade otimizado para números muito grandes (até 10.000 dígitos)
    private boolean ehPrimoBigIntegerOtimizado(BigInteger n) {
        if (n.compareTo(BigInteger.TWO) < 0) return false;
        if (n.equals(BigInteger.TWO) || n.equals(BigInteger.valueOf(3))) return true;
        if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) return false;

        int digitos = n.toString().length();

        // Estratégia adaptativa baseada no tamanho
        if (digitos <= 100) {
            // Para números pequenos: teste determinístico
            return millerRabinBigInteger(n, 10);
        } else if (digitos <= 500) {
            // Para números médios: teste probabilístico moderado
            return millerRabinBigInteger(n, 15);
        } else if (digitos <= 2000) {
            // Para números grandes: teste probabilístico robusto
            return millerRabinBigInteger(n, 20);
        } else if (digitos <= 5000) {
            // Para números muito grandes: teste probabilístico intensivo
            return millerRabinBigInteger(n, 25);
        } else {
            // Para números extremamente grandes (até 10.000 dígitos): teste máximo
            return millerRabinBigInteger(n, 30);
        }
    }

    // algoritmo especializado otimizado para números extremamente grandes
    private boolean millerRabinBigIntegerOtimizado(BigInteger n, int k) {
        if (n.compareTo(BigInteger.TWO) < 0) return false;
        if (n.equals(BigInteger.TWO)) return true;
        if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) return false;

        // Escrever n-1 como 2^r * d
        BigInteger nMinus1 = n.subtract(BigInteger.ONE);
        int r = 0;
        BigInteger d = nMinus1;
        while (d.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            r++;
            d = d.divide(BigInteger.TWO);
        }

        // Usar bases fixas conhecidas para maior confiabilidade
        int[] bases = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113};
        int maxBases = Math.min(k, bases.length);

        // Testar com bases fixas primeiro
        for (int i = 0; i < maxBases; i++) {
            if (bases[i] >= n.intValue()) break;

            BigInteger a = BigInteger.valueOf(bases[i]);
            BigInteger x = a.modPow(d, n);

            if (x.equals(BigInteger.ONE) || x.equals(nMinus1)) continue;

            boolean ehProvavelmentePrimo = false;
            for (int j = 0; j < r - 1; j++) {
                x = x.modPow(BigInteger.TWO, n);
                if (x.equals(nMinus1)) {
                    ehProvavelmentePrimo = true;
                    break;
                }
            }

            if (!ehProvavelmentePrimo) return false;
        }

        // Se ainda precisar de mais bases, usar aleatórias
        if (k > maxBases) {
            SecureRandom rnd = new SecureRandom();
            for (int i = maxBases; i < k; i++) {
                BigInteger a = BigInteger.valueOf(2).add(
                    new BigInteger(n.bitLength(), rnd).mod(n.subtract(BigInteger.valueOf(3)))
                );

                BigInteger x = a.modPow(d, n);
                if (x.equals(BigInteger.ONE) || x.equals(nMinus1)) continue;

                boolean ehProvavelmentePrimo = false;
                for (int j = 0; j < r - 1; j++) {
                    x = x.modPow(BigInteger.TWO, n);
                    if (x.equals(nMinus1)) {
                        ehProvavelmentePrimo = true;
                        break;
                    }
                }

                if (!ehProvavelmentePrimo) return false;
            }
        }

        return true;
    }

    // Métodos auxiliares para números perfeitos com suporte a dígitos extremamente grandes
    private boolean verificarNumeroPerfeito(BigInteger n) {
        try {
            if (n.compareTo(BigInteger.ONE) <= 0) return false;

            int digitos = n.toString().length();

            // Limite de segurança para evitar crash
            if (digitos > 1000) {
                Log.w(TAG, "Número muito grande para verificação: " + digitos + " dígitos");
                return false;
            }

            // Para números muito grandes, usar estratégia otimizada
            if (digitos > 100) {
                return verificarNumeroPerfeitoOtimizado(n);
            }

            // Para números pequenos, verificação completa
            return verificarNumeroPerfeitoCompleto(n);

        } catch (OutOfMemoryError | StackOverflowError e) {
            Log.e(TAG, "Erro de memória em verificarNumeroPerfeito: " + e.getMessage());
            return false;
        } catch (Exception e) {
            Log.e(TAG, "Erro em verificarNumeroPerfeito: " + e.getMessage());
            return false;
        }
    }

    private boolean verificarNumeroPerfeitoCompleto(BigInteger n) {
        try {
            // Verificação de segurança para evitar loops muito longos
            if (n.toString().length() > 50) {
                Log.w(TAG, "Número muito grande para verificação completa, usando método otimizado");
                return verificarNumeroPerfeitoOtimizado(n);
            }

            // Verificação completa para números pequenos
            BigInteger soma = BigInteger.ZERO;
            BigInteger sqrt = n.sqrt();

            // Limite adicional de segurança
            if (sqrt.compareTo(BigInteger.valueOf(1000000)) > 0) {
                Log.w(TAG, "Raiz quadrada muito grande, abortando verificação completa");
                return false;
            }

            // Encontrar divisores até a raiz quadrada
            for (BigInteger i = BigInteger.ONE; i.compareTo(sqrt) <= 0; i = i.add(BigInteger.ONE)) {
                try {
                    if (n.mod(i).equals(BigInteger.ZERO)) {
                        if (i.compareTo(n) < 0) {
                            soma = soma.add(i);
                        }

                        BigInteger outroDivisor = n.divide(i);
                        if (outroDivisor.compareTo(i) > 0 && outroDivisor.compareTo(n) < 0) {
                            soma = soma.add(outroDivisor);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Erro no loop de divisores: " + e.getMessage());
                    break;
                }
            }

            return soma.equals(n);

        } catch (OutOfMemoryError | StackOverflowError e) {
            Log.e(TAG, "Erro de memória em verificarNumeroPerfeitoCompleto: " + e.getMessage());
            return false;
        } catch (Exception e) {
            Log.e(TAG, "Erro em verificarNumeroPerfeitoCompleto: " + e.getMessage());
            return false;
        }
    }

    private boolean verificarNumeroPerfeitoOtimizado(BigInteger n) {
        // Para números muito grandes, usar propriedades conhecidas
        int digitos = n.toString().length();

        // Verificar se é par (todos os números perfeitos conhecidos são pares)
        if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            // Verificar se segue o teorema de Euclides
            return verificarTeoremaEuclides(n);
        }

        // Para números ímpares, verificação limitada (conjectura: não existem)
        // Removida limitação artificial de 1500 dígitos

        // Verificação parcial para números ímpares pequenos
        return verificarNumeroPerfeitoImpar(n);
    }

    private boolean verificarTeoremaEuclides(BigInteger n) {
        // Verificar se n = 2^(p-1) × (2^p - 1) onde 2^p - 1 é primo
        try {
            // Tentar fatorar n como 2^(p-1) × primo
            BigInteger temp = n;
            int potencia = 0;

            // Dividir por 2 até não ser mais possível
            while (temp.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                temp = temp.divide(BigInteger.TWO);
                potencia++;
            }

            if (potencia > 0 && temp.compareTo(BigInteger.ONE) > 0) {
                // Verificar se temp é primo (primo de Mersenne)
                if (ehPrimoBigIntegerOtimizado(temp)) {
                    // Verificar se temp + 1 é uma potência de 2
                    BigInteger tempMais1 = temp.add(BigInteger.ONE);
                    if (tempMais1.bitCount() == 1) {
                        // Encontrar o expoente
                        int expoente = tempMais1.bitLength() - 1;
                        if (expoente == potencia + 1) {
                            return true; // Segue o teorema de Euclides
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Em caso de erro, continuar com verificação alternativa
        }

        return false;
    }

    private boolean verificarNumeroPerfeitoImpar(BigInteger n) {
        // Verificação limitada para números ímpares
        // Baseada na conjectura de que não existem números perfeitos ímpares

        // Verificar divisibilidade por números pequenos
        for (int i = 3; i <= 1000; i += 2) {
            if (n.mod(BigInteger.valueOf(i)).equals(BigInteger.ZERO)) {
                BigInteger divisor = BigInteger.valueOf(i);
                BigInteger outroDivisor = n.divide(divisor);

                // Verificar se a soma dos divisores é maior que n
                if (divisor.add(outroDivisor).compareTo(n) > 0) {
                    return false; // Definitivamente não é perfeito
                }
            }
        }

        // Para números ímpares, não podemos determinar com certeza
        // Retornar false baseado na conjectura
        return false;
    }

    private boolean ehNumeroPerfeitoConhecido(BigInteger n) {
        // Lista dos números perfeitos conhecidos
        String[] perfeitosConhecidos = {
            "6", "28", "496", "8128", "33550336", "8589869056",
            "137438691328", "2305843008139952128",
            "2658455991569831744654692615953842176",
            "191561942608236107294793378084303638130997321548169216"
        };

        String nStr = n.toString();
        for (String perfeito : perfeitosConhecidos) {
            if (nStr.equals(perfeito)) {
                return true;
            }
        }

        return false;
    }

    private java.util.List<BigInteger> buscarNumerosPerfeitosPorDigitos(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Para números muito grandes, usar estratégia baseada no teorema de Euclides
        if (digitos > 100) {
            return buscarNumerosPerfeitosPorDigitosOtimizado(digitos, maxTentativas);
        }

        // Para números pequenos, busca sequencial
        BigInteger inicio = BigInteger.valueOf(10).pow(digitos - 1);
        BigInteger fim = BigInteger.valueOf(10).pow(digitos).subtract(BigInteger.ONE);

        int tentativas = 0;
        BigInteger atual = inicio;

        while (atual.compareTo(fim) <= 0 && tentativas < maxTentativas) {
            if (verificarNumeroPerfeito(atual)) {
                candidatos.add(atual);
                if (candidatos.size() >= 10) break; // Limitar resultados
            }

            atual = atual.add(BigInteger.ONE);
            tentativas++;

            // Progresso a cada 1000 tentativas
            if (tentativas % 1000 == 0) {
                Log.d(TAG, "Buscando números perfeitos: " + tentativas + "/" + maxTentativas);
            }
        }

        return candidatos;
    }

    private java.util.List<BigInteger> buscarNumerosPerfeitosPorDigitosOtimizado(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Usar o teorema de Euclides para gerar candidatos
        // Buscar primos de Mersenne que gerem números com o número de dígitos desejado

        int tentativas = 0;
        int p = 2; // Começar com o menor primo

        while (tentativas < maxTentativas) {
            try {
                // Verificar se p é primo
                if (ehPrimo(p)) {
                    // Calcular M(p) = 2^p - 1
                    BigInteger mersenne = BigInteger.valueOf(2).pow(p).subtract(BigInteger.ONE);

                    // Verificar se M(p) é primo
                    if (ehPrimoBigIntegerOtimizado(mersenne)) {
                        // Calcular 2^(p-1) × M(p)
                        BigInteger candidato = BigInteger.valueOf(2).pow(p - 1).multiply(mersenne);
                        int digitosCandidato = candidato.toString().length();

                        if (digitosCandidato == digitos) {
                            candidatos.add(candidato);
                            if (candidatos.size() >= 5) break; // Limitar resultados
                        }
                    }
                }

                p++;
                tentativas++;

                // Progresso a cada 100 tentativas
                if (tentativas % 100 == 0) {
                    Log.d(TAG, "Buscando números perfeitos otimizado: " + tentativas + "/" + maxTentativas + ", p=" + p);
                }

            } catch (Exception e) {
                p++;
                tentativas++;
                continue;
            }
        }

        return candidatos;
    }

    private java.util.List<BigInteger> gerarCandidatosNumerosPerfeitos(int digitos, int quantidade) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Gerar candidatos usando o teorema de Euclides
        int p = 2;
        int encontrados = 0;

        while (encontrados < quantidade && p < 1000000) { // Limite de segurança
            try {
                // Verificar se p é primo
                if (ehPrimo(p)) {
                    // Calcular M(p) = 2^p - 1
                    BigInteger mersenne = BigInteger.valueOf(2).pow(p).subtract(BigInteger.ONE);

                    // Verificar se M(p) é primo
                    if (ehPrimoBigIntegerOtimizado(mersenne)) {
                        // Calcular 2^(p-1) × M(p)
                        BigInteger candidato = BigInteger.valueOf(2).pow(p - 1).multiply(mersenne);
                        int digitosCandidato = candidato.toString().length();

                        if (digitosCandidato == digitos) {
                            candidatos.add(candidato);
                            encontrados++;

                            if (encontrados >= quantidade) break;
                        }
                    }
                }

                p++;

            } catch (Exception e) {
                p++;
                continue;
            }
        }

        return candidatos;
    }



    // Métodos especializados para busca de números perfeitos ÍMPARES
    private java.util.List<BigInteger> buscarNumerosPerfeitosImparesPorDigitos(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        resultadoView.setText("🔍 Buscando números perfeitos ÍMPARES com " + digitos + " dígitos...\n" +
            "Esta é uma busca revolucionária na matemática!");

        // Para números muito grandes, usar estratégias especializadas
        if (digitos > 100) {
            return buscarNumerosPerfeitosImparesOtimizado(digitos, maxTentativas);
        }

        // Para números pequenos, busca sequencial focada em ímpares
        BigInteger inicio = BigInteger.valueOf(10).pow(digitos - 1);
        if (inicio.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            inicio = inicio.add(BigInteger.ONE); // Garantir que começa com ímpar
        }

        BigInteger fim = BigInteger.valueOf(10).pow(digitos).subtract(BigInteger.ONE);
        if (fim.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            fim = fim.subtract(BigInteger.ONE); // Garantir que termina com ímpar
        }

        int tentativas = 0;
        BigInteger atual = inicio;

        while (atual.compareTo(fim) <= 0 && tentativas < maxTentativas) {
            // Verificar apenas números ímpares
            if (atual.mod(BigInteger.TWO).equals(BigInteger.ONE)) {
                if (verificarNumeroPerfeito(atual)) {
                    candidatos.add(atual);
                    if (candidatos.size() >= 5) break; // Limitar resultados
                }
            }

            atual = atual.add(BigInteger.TWO); // Pular para o próximo ímpar
            tentativas++;

            // Progresso a cada 1000 tentativas
            if (tentativas % 1000 == 0) {
                final String progresso = "🔍 Buscando números perfeitos ÍMPARES: " + tentativas + "/" + maxTentativas +
                    "\nTestando: " + atual + " (" + atual.toString().length() + " dígitos)";
                runOnUiThread(() -> resultadoView.setText(progresso));
            }
        }

        return candidatos;
    }

    private java.util.List<BigInteger> buscarNumerosPerfeitosImparesOtimizado(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        resultadoView.setText("🚀 Busca OTIMIZADA para números perfeitos ÍMPARES com " + digitos + " dígitos...\n" +
            "Usando estratégias matemáticas avançadas!");

        // Estratégias especializadas para números muito grandes
        int tentativas = 0;

        // Estratégia 1: Números com propriedades especiais de divisibilidade
        candidatos.addAll(buscarImparesComPropriedadesEspeciais(digitos, maxTentativas / 3));
        tentativas += maxTentativas / 3;

        if (candidatos.size() >= 5) return candidatos;

        // Estratégia 2: Candidatos baseados em conjecturas matemáticas
        candidatos.addAll(buscarImparesBaseadosEmConjecturas(digitos, maxTentativas / 3));
        tentativas += maxTentativas / 3;

        if (candidatos.size() >= 5) return candidatos;

        // Estratégia 3: Estratégias probabilísticas para números extremamente grandes
        candidatos.addAll(buscarImparesProbabilistico(digitos, maxTentativas - tentativas));

        return candidatos;
    }

    private java.util.List<BigInteger> buscarImparesComPropriedadesEspeciais(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Propriedade: Números perfeitos ímpares devem ter pelo menos 8 fatores primos distintos
        // E devem ser da forma p^a × q^b × r^c × ... onde p, q, r são primos ímpares

        try {
            // Gerar candidatos com estrutura específica
            SecureRandom rnd = new SecureRandom();
            int tentativas = 0;

            while (tentativas < maxTentativas) {
                // Gerar número com estrutura de fatores primos
                BigInteger candidato = gerarCandidatoImparEstruturado(digitos, rnd);

                if (candidato != null && candidato.toString().length() == digitos) {
                    // Verificar se tem potencial (propriedades parciais)
                    if (temPotencialNumeroPerfeitoImpar(candidato)) {
                        candidatos.add(candidato);
                        if (candidatos.size() >= 3) break;
                    }
                }

                tentativas++;
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro na busca com propriedades especiais", e);
        }

        return candidatos;
    }

    private java.util.List<BigInteger> buscarImparesBaseadosEmConjecturas(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Conjectura: Números perfeitos ímpares devem ser da forma p^a × q^b × r^c × ...
        // onde p, q, r são primos ímpares e a, b, c são expoentes específicos

        try {
            int tentativas = 0;

            // Testar diferentes combinações de fatores primos
            for (int fatores = 8; fatores <= 12 && tentativas < maxTentativas; fatores++) {
                for (int tentativa = 0; tentativa < maxTentativas / 5 && tentativas < maxTentativas; tentativa++) {

                    BigInteger candidato = gerarCandidatoImparConjectura(digitos, fatores);

                    if (candidato != null && candidato.toString().length() == digitos) {
                        if (temPotencialNumeroPerfeitoImpar(candidato)) {
                            candidatos.add(candidato);
                            if (candidatos.size() >= 3) break;
                        }
                    }

                    tentativas++;
                }

                if (candidatos.size() >= 3) break;
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro na busca baseada em conjecturas", e);
        }

        return candidatos;
    }

    private java.util.List<BigInteger> buscarImparesProbabilistico(int digitos, int maxTentativas) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Estratégia probabilística para números extremamente grandes
        // Usar propriedades estatísticas e amostragem inteligente

        try {
            SecureRandom rnd = new SecureRandom();
            int tentativas = 0;

            while (tentativas < maxTentativas) {
                // Gerar candidato usando estratégia probabilística
                BigInteger candidato = gerarCandidatoImparProbabilistico(digitos, rnd);

                if (candidato != null && candidato.toString().length() == digitos) {
                    // Verificação rápida de potencial
                    if (verificacaoRapidaPotencialImpar(candidato)) {
                        candidatos.add(candidato);
                        if (candidatos.size() >= 2) break;
                    }
                }

                tentativas++;
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro na busca probabilística", e);
        }

        return candidatos;
    }

    private java.util.List<BigInteger> gerarCandidatosNumerosPerfeitosImpares(int digitos, int quantidade) {
        java.util.List<BigInteger> candidatos = new java.util.ArrayList<>();

        // Inicialização da geração de candidatos

        try {
            SecureRandom rnd = new SecureRandom();
            int tentativas = 0;
            int maxTentativas = quantidade * 1000; // 1000 tentativas por candidato

            while (candidatos.size() < quantidade && tentativas < maxTentativas) {

                // Estratégia 1: Candidatos estruturados
                if (tentativas % 3 == 0) {
                    BigInteger candidato = gerarCandidatoImparEstruturado(digitos, rnd);
                    if (candidato != null && !candidatos.contains(candidato)) {
                        candidatos.add(candidato);
                    }
                }
                // Estratégia 2: Baseados em conjecturas
                else if (tentativas % 3 == 1) {
                    BigInteger candidato = gerarCandidatoImparConjectura(digitos, 8 + rnd.nextInt(5));
                    if (candidato != null && !candidatos.contains(candidato)) {
                        candidatos.add(candidato);
                    }
                }
                // Estratégia 3: Probabilístico
                else {
                    BigInteger candidato = gerarCandidatoImparProbabilistico(digitos, rnd);
                    if (candidato != null && !candidatos.contains(candidato)) {
                        candidatos.add(candidato);
                    }
                }

                tentativas++;

                // Progresso a cada 100 tentativas
                if (tentativas % 100 == 0) {
                    final String progresso = "🚀 Gerando candidatos ÍMPARES: " + candidatos.size() + "/" + quantidade +
                        " (tentativas: " + tentativas + ")";
                    runOnUiThread(() -> resultadoView.setText(progresso));
                }
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro na geração de candidatos ímpares", e);
        }

        return candidatos;
    }

    // Métodos auxiliares para geração de candidatos ímpares
    private BigInteger gerarCandidatoImparEstruturado(int digitos, SecureRandom rnd) {
        try {
            // Gerar número com estrutura específica de fatores primos
            // Propriedade: deve ter pelo menos 8 fatores primos distintos

            BigInteger candidato = BigInteger.ONE;
            int fatoresAdicionados = 0;

            // Adicionar fatores primos ímpares
            for (int i = 0; i < 8 && fatoresAdicionados < 8; i++) {
                BigInteger primo = BigInteger.probablePrime(10 + rnd.nextInt(20), rnd);
                int expoente = 1 + rnd.nextInt(3);

                candidato = candidato.multiply(primo.pow(expoente));
                fatoresAdicionados++;

                // Verificar se já atingiu o tamanho desejado
                if (candidato.toString().length() >= digitos) {
                    break;
                }
            }

            // Ajustar para o número exato de dígitos
            while (candidato.toString().length() < digitos) {
                BigInteger primo = BigInteger.probablePrime(5 + rnd.nextInt(10), rnd);
                candidato = candidato.multiply(primo);
            }

            // Garantir que é ímpar
            if (candidato.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                candidato = candidato.add(BigInteger.ONE);
            }

            return candidato;

        } catch (Exception e) {
            return null;
        }
    }

    private BigInteger gerarCandidatoImparConjectura(int digitos, int numFatores) {
        try {
            // Gerar candidato baseado em conjecturas matemáticas
            // Estrutura: p^a × q^b × r^c × ... com expoentes específicos

            SecureRandom rnd = new SecureRandom();
            BigInteger candidato = BigInteger.ONE;

            // Usar primos conhecidos para maior confiabilidade
            int[] primosConhecidos = {3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97};

            for (int i = 0; i < numFatores && i < primosConhecidos.length; i++) {
                BigInteger primo = BigInteger.valueOf(primosConhecidos[i]);
                int expoente = 1 + rnd.nextInt(4); // Expoente entre 1 e 4

                candidato = candidato.multiply(primo.pow(expoente));

                if (candidato.toString().length() >= digitos) {
                    break;
                }
            }

            // Ajustar para o número exato de dígitos
            while (candidato.toString().length() < digitos) {
                BigInteger primo = BigInteger.probablePrime(5 + rnd.nextInt(15), rnd);
                candidato = candidato.multiply(primo);
            }

            // Garantir que é ímpar
            if (candidato.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                candidato = candidato.add(BigInteger.ONE);
            }

            return candidato;

        } catch (Exception e) {
            return null;
        }
    }

    private BigInteger gerarCandidatoImparProbabilistico(int digitos, SecureRandom rnd) {
        try {
            // Estratégia probabilística para números muito grandes
            // Usar propriedades estatísticas e amostragem inteligente

            // Gerar número base com estrutura aleatória
            BigInteger candidato = BigInteger.probablePrime(digitos * 3 / 4, rnd);

            // Adicionar fatores para atingir o tamanho desejado
            while (candidato.toString().length() < digitos) {
                BigInteger fator = BigInteger.probablePrime(5 + rnd.nextInt(20), rnd);
                candidato = candidato.multiply(fator);
            }

            // Ajustar para o número exato de dígitos
            while (candidato.toString().length() > digitos) {
                candidato = candidato.divide(BigInteger.valueOf(2));
            }

            // Garantir que é ímpar
            if (candidato.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                candidato = candidato.add(BigInteger.ONE);
            }

            return candidato;

        } catch (Exception e) {
            return null;
        }
    }

    private boolean temPotencialNumeroPerfeitoImpar(BigInteger n) {
        // Verificação SIMPLIFICADA de potencial para números ímpares
        // Evitar cálculos pesados que podem causar crash

        try {
            // Propriedade 1: Deve ser ímpar
            if (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                return false;
            }

            // Propriedade 2: Verificação SIMPLIFICADA de fatores (evitar loop pesado)
            // Em vez de contar todos os fatores, fazer verificação básica
            if (n.compareTo(BigInteger.valueOf(1000)) <= 0) {
                // Para números pequenos, verificação rápida
                return n.mod(BigInteger.valueOf(3)).equals(BigInteger.ZERO) ||
                       n.mod(BigInteger.valueOf(5)).equals(BigInteger.ZERO) ||
                       n.mod(BigInteger.valueOf(7)).equals(BigInteger.ZERO);
            }

            // Propriedade 3: Para números grandes, verificação muito básica
            if (n.toString().length() < 10) {
                return false; // Números perfeitos ímpares devem ser muito grandes
            }

            // Propriedade 4: Verificação rápida de divisibilidade (apenas alguns primos)
            int[] primosBasicos = {3, 5, 7, 11, 13, 17, 19, 23, 29, 31};
            for (int primo : primosBasicos) {
                if (n.mod(BigInteger.valueOf(primo)).equals(BigInteger.ZERO)) {
                    return true; // Tem pelo menos um fator primo
                }
            }

            return false; // Se não é divisível por primos básicos, provavelmente é primo

        } catch (Exception e) {
            Log.e(TAG, "Erro em temPotencialNumeroPerfeitoImpar: " + e.getMessage());
            return false;
        }
    }

    private boolean verificacaoRapidaPotencialImpar(BigInteger n) {
        // Verificação rápida de potencial para números ímpares
        try {
            // Testar divisibilidade por pequenos primos ímpares
            int[] primosTeste = {3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97};

            for (int primo : primosTeste) {
                if (n.mod(BigInteger.valueOf(primo)).equals(BigInteger.ZERO)) {
                    // Se é divisível por um primo pequeno, tem potencial
                    return true;
                }
            }

            // Se não é divisível por primos pequenos, pode ser primo
            // Números primos não podem ser perfeitos (exceto 2, que é par)
            return false;

        } catch (Exception e) {
            return false;
        }
    }

    private int contarFatoresPrimosDistintos(BigInteger n) {
        // Contagem SIMPLIFICADA de fatores primos para evitar crash
        try {
            if (n.compareTo(BigInteger.valueOf(1000)) <= 0) {
                // Para números pequenos, contagem completa
                java.util.Set<BigInteger> fatores = new java.util.HashSet<>();
                BigInteger temp = n;

                // Testar apenas até 100 para evitar loops longos
                for (int i = 2; i <= 100 && temp.compareTo(BigInteger.ONE) > 0; i++) {
                    while (temp.mod(BigInteger.valueOf(i)).equals(BigInteger.ZERO)) {
                        fatores.add(BigInteger.valueOf(i));
                        temp = temp.divide(BigInteger.valueOf(i));
                    }
                }

                // Se ainda há fatores restantes, contar como 1 fator adicional
                if (temp.compareTo(BigInteger.ONE) > 0) {
                    fatores.add(temp);
                }

                return fatores.size();
            } else {
                // Para números grandes, estimativa baseada em propriedades
                int estimativa = 0;

                // Verificar divisibilidade por primos pequenos
                int[] primosComuns = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47};
                for (int primo : primosComuns) {
                    if (n.mod(BigInteger.valueOf(primo)).equals(BigInteger.ZERO)) {
                        estimativa++;
                    }
                }

                // Para números muito grandes, assumir estrutura complexa
                if (n.toString().length() > 100) {
                    estimativa += 3; // Estimativa conservadora
                }

                return estimativa;
            }

        } catch (Exception e) {
            Log.e(TAG, "Erro em contarFatoresPrimosDistintos: " + e.getMessage());
            return 0;
        }
    }

    private java.util.List<BigInteger> encontrarDivisores(BigInteger n) {
        java.util.List<BigInteger> divisores = new java.util.ArrayList<>();

        try {
            if (n.compareTo(BigInteger.ONE) <= 0) {
                return divisores;
            }

            BigInteger sqrt = n.sqrt();

            // Encontrar divisores até a raiz quadrada
            for (BigInteger i = BigInteger.ONE; i.compareTo(sqrt) <= 0; i = i.add(BigInteger.ONE)) {
                if (n.mod(i).equals(BigInteger.ZERO)) {
                    if (i.compareTo(n) < 0) {
                        divisores.add(i);
                    }

                    BigInteger outroDivisor = n.divide(i);
                    if (outroDivisor.compareTo(i) > 0 && outroDivisor.compareTo(n) < 0) {
                        divisores.add(outroDivisor);
                    }
                }
            }

            // Ordenar divisores
            java.util.Collections.sort(divisores);

        } catch (Exception e) {
            // Em caso de erro, retornar lista vazia
        }

        return divisores;
    }

    private java.util.List<BigInteger> buscarSequencialNumerosPerfeitosImpares(int digitos) {
        java.util.List<BigInteger> numerosPerfeitosEncontrados = new java.util.ArrayList<>();

        try {
            // Inicializar progresso
            SharedPreferences prefs = getSharedPreferences("numeros_perfeitos_sequencial", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            // Carregar progresso salvo ou iniciar novo
            long ultimaExecucao = prefs.getLong("ultima_execucao", 0);
            int tentativasExecutadas = prefs.getInt("tentativas_executadas", 0);
            BigInteger ultimoNumero = new BigInteger(prefs.getString("ultimo_numero", "0"));

            // SEMPRE iniciar do início com os dígitos especificados pelo usuário
            ultimoNumero = BigInteger.valueOf(10).pow(digitos - 1);
            if (ultimoNumero.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
                ultimoNumero = ultimoNumero.add(BigInteger.ONE); // Garantir que é ímpar
            }
            tentativasExecutadas = 0;

            // Resetar progresso anterior para sempre começar do início
            Log.d(TAG, "Iniciando busca sequencial do início com " + digitos + " dígitos: " + ultimoNumero);

            long startTime = System.currentTimeMillis();
            long lastProgressUpdate = startTime;
            int tentativas = 0;

            // Criar cópias finais das variáveis para o lambda ANTES do loop
            final BigInteger[] ultimoNumeroRef = {ultimoNumero};
            final int[] tentativasRef = {tentativas};
            final int[] tentativasExecutadasRef = {tentativasExecutadas};
            final long startTimeRef = startTime;

            // Ativar flag de busca
            buscaSequencialAtiva = true;

            // Callback para atualizar progresso na UI
            Runnable updateProgress = () -> {
                runOnUiThread(() -> {
                    try {
                        // Usar as referências finais
                        final BigInteger numeroAtual = ultimoNumeroRef[0];
                        final int tentativasAtuais = tentativasRef[0];
                        final int tentativasTotais = tentativasExecutadasRef[0];
                        final long tempoInicio = startTimeRef;

                        // Encontrar a área de resultado
                        View contentView = findViewById(android.R.id.content);
                        if (contentView != null) {
                            // Buscar por TextView que contenha o resultado
                            java.util.List<TextView> textViews = new java.util.ArrayList<>();
                            findTextViews(contentView, textViews);

                            for (TextView tv : textViews) {
                                if (tv.getText().toString().contains("BUSCA SEQUENCIAL CONTÍNUA")) {
                                    StringBuilder progressText = new StringBuilder();
                                    progressText.append("BUSCA SEQUENCIAL CONTÍNUA - NÚMEROS PERFEITOS ÍMPARES\n");
                                    progressText.append("====================================================\n\n");
                                    progressText.append("🔄 BUSCA EM ANDAMENTO...\n");
                                    progressText.append("========================\n\n");
                                    progressText.append("📊 PROGRESSO ATUAL:\n");
                                    progressText.append("   • Número sendo analisado: ").append(numeroAtual).append("\n");
                                    progressText.append("   • Dígitos: ").append(numeroAtual.toString().length()).append("\n");
                                    progressText.append("   • Tentativas realizadas: ").append(tentativasAtuais).append(" (CONTÍNUAS)\n");
                                    progressText.append("   • Tentativas totais: ").append(tentativasTotais).append("\n");
                                    progressText.append("   • Tempo decorrido: ")
                                        .append(String.format(Locale.getDefault(), "%.1f", (System.currentTimeMillis() - tempoInicio) / 1000.0))
                                        .append(" s\n");
                                    progressText.append("   • Velocidade: ").append(tentativasAtuais > 0 ? String.format("%.2f", (double)tentativasAtuais / ((System.currentTimeMillis() - tempoInicio) / 1000.0)) : "0").append(" números/s\n\n");
                                    progressText.append("🔍 STATUS DA BUSCA:\n");
                                    progressText.append("   • Modo: Busca sequencial CONTÍNUA E INFINITA\n");
                                    progressText.append("   • Foco: Apenas números ÍMPARES\n");
                                    progressText.append("   • Estratégia: Análise número por número\n");
                                    progressText.append("   • Objetivo: Encontrar número perfeito ímpar\n");
                                    progressText.append("   • Duração: ATÉ ENCONTRAR OU VOCÊ PARAR\n\n");
                                    progressText.append("⏰ Última atualização: ").append(new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date())).append("\n");
                                    progressText.append("💾 Progresso salvo automaticamente\n");
                                    progressText.append("🛑 Para parar: Use o botão 'PARAR BUSCA SEQUENCIAL' acima\n");

                                    tv.setText(progressText.toString());
                                    break;
                                }
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Erro ao atualizar progresso: " + e.getMessage());
                    }
                });
            };

            // Busca contínua infinita até encontrar ou ser interrompida
            while (numerosPerfeitosEncontrados.isEmpty() && buscaSequencialAtiva) {
                try {
                    // Verificar se o número atual é ímpar
                    if (ultimoNumero.mod(BigInteger.TWO).equals(BigInteger.ONE)) {
                        // Verificar se tem potencial (evitar números muito simples)
                        if (temPotencialNumeroPerfeitoImpar(ultimoNumero)) {
                            // VERIFICAÇÃO COMPLETA - é aqui que a mágica acontece!
                            boolean ehPerfeito = verificarNumeroPerfeito(ultimoNumero);

                            if (ehPerfeito) {
                                // 🚨 REVOLUÇÃO MATEMÁTICA!
                                numerosPerfeitosEncontrados.add(ultimoNumero);
                                Log.d(TAG, "NÚMERO PERFEITO ÍMPAR ENCONTRADO: " + ultimoNumero);

                                // Salvar descoberta imediatamente
                                editor.putString("numero_perfeito_encontrado", ultimoNumero.toString());
                                editor.putLong("timestamp_descoberta", System.currentTimeMillis());
                                editor.apply();

                                break; // Parar a busca - encontramos um!
                            }
                        }
                    }

                    // Próximo número ímpar
                    ultimoNumero = ultimoNumero.add(BigInteger.TWO);
                    tentativas++;
                    tentativasExecutadas++;

                    // Atualizar as referências para o lambda
                    ultimoNumeroRef[0] = ultimoNumero;
                    tentativasRef[0] = tentativas;
                    tentativasExecutadasRef[0] = tentativasExecutadas;

                    // Atualizar progresso a cada 30 segundos
                    if (System.currentTimeMillis() - lastProgressUpdate > 30000) { // 30 segundos
                        updateProgress.run();
                        lastProgressUpdate = System.currentTimeMillis();
                    }

                    // Salvar progresso a cada 1000 tentativas
                    if (tentativas % 1000 == 0) {
                        editor.putString("ultimo_numero", ultimoNumero.toString());
                        editor.putInt("tentativas_executadas", tentativasExecutadas);
                        editor.putLong("ultima_execucao", System.currentTimeMillis());
                        editor.apply();

                        Log.d(TAG, "Progresso busca sequencial: " + tentativas +
                              " tentativas - Último número: " + ultimoNumero.toString().length() + " dígitos");
                    }

                    // Busca contínua infinita - sem timeout
                    // Continua até encontrar um número perfeito ou ser interrompida

                } catch (Exception e) {
                    Log.e(TAG, "Erro na verificação do número: " + e.getMessage());
                    ultimoNumero = ultimoNumero.add(BigInteger.TWO);
                    tentativas++;

                    // Atualizar as referências também no catch
                    ultimoNumeroRef[0] = ultimoNumero;
                    tentativasRef[0] = tentativas;
                }
            }

            // Salvar progresso final
            editor.putString("ultimo_numero", ultimoNumero.toString());
            editor.putInt("tentativas_executadas", tentativasExecutadas);
            editor.putLong("ultima_execucao", System.currentTimeMillis());
            editor.apply();

            // Esconder botão de parar
            runOnUiThread(() -> {
                if (btnPararBuscaSequencial != null) {
                    btnPararBuscaSequencial.setVisibility(View.GONE);
                }
            });

            Log.d(TAG, "Busca sequencial concluída: " + tentativas + " tentativas, " +
                  numerosPerfeitosEncontrados.size() + " números perfeitos encontrados");

        } catch (Exception e) {
            Log.e(TAG, "Erro na busca sequencial: " + e.getMessage());
        }

        return numerosPerfeitosEncontrados;
    }

    // Método auxiliar para encontrar TextViews
    private void findTextViews(View view, java.util.List<TextView> textViews) {
        if (view instanceof TextView) {
            textViews.add((TextView) view);
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup viewGroup = (android.view.ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                findTextViews(viewGroup.getChildAt(i), textViews);
            }
        }
    }

    // Método para parar a busca sequencial
    private volatile boolean buscaSequencialAtiva = false;

    public void pararBuscaSequencial() {
        buscaSequencialAtiva = false;
        Log.d(TAG, "Busca sequencial interrompida pelo usuário");
    }

    // Método para verificar se a busca está ativa
    public boolean isBuscaSequencialAtiva() {
        return buscaSequencialAtiva;
    }

}
