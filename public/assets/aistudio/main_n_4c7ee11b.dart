import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:math' as math;
import 'dart:ui' as ui;
import 'package:flutter/cupertino.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:image_picker/image_picker.dart';
import 'package:cached_network_image/cached_network_image.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'library_db.dart';
import 'package:image_gallery_saver_plus/image_gallery_saver_plus.dart' as igs;
import 'package:share_plus/share_plus.dart';
import 'package:file_picker/file_picker.dart';

// ══════════════════════════════════════════════════════════
// ДИЗАЙН-ТОКЕНЫ
// ══════════════════════════════════════════════════════════
const kAccent = Color(0xFFFF9F0A);
const kSPlanned = Color(0xFF60A5FA);
const kSReading = Color(0xFF34D399);
const kSPaused = Color(0xFFFBBF24);
const kSCompleted = Color(0xFFA78BFA);
const kSDropped = Color(0xFFF87171);
const kAudio = Color(0xFF22D3EE); // бейдж и статистика аудио-тайтлов

// Общие радиусы. Not AI UI использует более строгую геометрию по всему приложению.
double get kR => appState.notAiUi ? 10.0 : 12.0;
double get kRs => appState.notAiUi ? 7.0 : 8.0;
double get kRl => appState.notAiUi ? 12.0 : 20.0;
const kP = 16.0;
const kPs = 8.0;
const kPl = 24.0;

// В режиме Not AI UI все крупные скругления приводятся к единой компактной шкале.
double _uiRadius(double value) =>
    appState.notAiUi ? (value < 10.0 ? value : 10.0) : value;


// Decorative elevation is removed consistently in Not AI UI mode.
BoxShadow _notAiBoxShadow({
  Color color = const Color(0x33000000),
  double blurRadius = 0,
  double spreadRadius = 0,
  Offset offset = Offset.zero,
}) => BoxShadow(
  color: appState.notAiUi ? Colors.transparent : color,
  blurRadius: appState.notAiUi ? 0 : blurRadius,
  spreadRadius: appState.notAiUi ? 0 : spreadRadius,
  offset: appState.notAiUi ? Offset.zero : offset,
);

// ══════════════════════════════════════════════════════════
// КЭШ ТЕКСТОВЫХ СТИЛЕЙ
// ══════════════════════════════════════════════════════════
class _T {
  static TextStyle get cardTitle => GoogleFonts.plusJakartaSans(
    fontSize: 14 * appState.cardScale,
    fontWeight: FontWeight.w700,
  );
  static final meta = GoogleFonts.plusJakartaSans(
    color: Colors.grey,
    fontSize: 11,
  );
  static TextStyle get statusMeta =>
      GoogleFonts.plusJakartaSans(fontSize: 11, fontWeight: FontWeight.w700);
  static final badge = GoogleFonts.plusJakartaSans(
    fontSize: 10,
    fontWeight: FontWeight.w700,
  );
  static final bookmark = GoogleFonts.plusJakartaSans(
    fontSize: 11,
    fontWeight: FontWeight.w600,
  );
  static final ratingBadge = GoogleFonts.plusJakartaSans(
    fontSize: 10,
    fontWeight: FontWeight.w800,
  );
  // Обновлённый интерфейс: одна шкала, табличные цифры для всех чисел
  static TextStyle get newTitle => GoogleFonts.plusJakartaSans(
    fontSize: 15,
    fontWeight: FontWeight.w600,
    height: 1.25,
  );
  static TextStyle get newNumber => GoogleFonts.plusJakartaSans(
    fontSize: 18,
    fontWeight: FontWeight.w700,
    letterSpacing: -0.3,
    fontFeatures: [ui.FontFeature.tabularFigures()],
  );
  static TextStyle get newPercent => GoogleFonts.plusJakartaSans(
    fontSize: 13,
    fontWeight: FontWeight.w700,
    fontFeatures: [ui.FontFeature.tabularFigures()],
  );
  static TextStyle get newUnit => GoogleFonts.plusJakartaSans(
    fontSize: 11,
    fontWeight: FontWeight.w500,
    color: Colors.grey,
  );
  static TextStyle get newCaps => GoogleFonts.plusJakartaSans(
    fontSize: 11,
    fontWeight: FontWeight.w700,
    letterSpacing: 0.8,
    color: Colors.grey,
  );
  static TextStyle get newHero => GoogleFonts.plusJakartaSans(
    fontSize: 40,
    fontWeight: FontWeight.w800,
    letterSpacing: -1.2,
    height: 1.1,
    fontFeatures: [ui.FontFeature.tabularFigures()],
  );
  static TextStyle get newMetric => GoogleFonts.plusJakartaSans(
    fontSize: 20,
    fontWeight: FontWeight.w700,
    fontFeatures: [ui.FontFeature.tabularFigures()],
  );
  static final section = GoogleFonts.plusJakartaSans(
    color: Colors.grey,
    fontSize: 11,
    fontWeight: FontWeight.w700,
    letterSpacing: 0.6,
  );
  static final detailedTitle = GoogleFonts.plusJakartaSans(
    fontSize: 16,
    fontWeight: FontWeight.w800,
    letterSpacing: -0.2,
  );
  static final progressLabel = GoogleFonts.plusJakartaSans(
    fontSize: 11,
    fontWeight: FontWeight.w700,
  );
  static final minimalMeta = GoogleFonts.plusJakartaSans(
    color: Colors.grey,
    fontSize: 10,
  );
  static final rowTitle = GoogleFonts.plusJakartaSans(
    fontWeight: FontWeight.w600,
    fontSize: 14,
  );
  static final rowSub = GoogleFonts.plusJakartaSans(
    color: Colors.grey,
    fontSize: 12,
  );
  static final radioTitle = GoogleFonts.plusJakartaSans(
    fontSize: 14,
    fontWeight: FontWeight.w600,
  );
  static final radioBold = GoogleFonts.plusJakartaSans(
    fontWeight: FontWeight.bold,
    fontSize: 14,
  );
  static final radioSub = GoogleFonts.plusJakartaSans(
    fontSize: 12,
    color: Colors.grey,
  );
  static final dropdownStyle = GoogleFonts.plusJakartaSans(
    fontSize: 15,
    fontWeight: FontWeight.bold,
  );
  static final statValue = GoogleFonts.plusJakartaSans(
    fontSize: 28,
    fontWeight: FontWeight.w800,
    height: 1.1,
  );
  static final statTitle = GoogleFonts.plusJakartaSans(
    color: Colors.grey,
    fontSize: 12,
    fontWeight: FontWeight.w500,
  );
}

// ══════════════════════════════════════════════════════════
// СИСТЕМА ТЕМЫ
// ══════════════════════════════════════════════════════════
ThemeData? _themeCache;
int _themeCacheMode = -999;
int _themeCacheAccent = -999;
int _themeCachePlat = -999;
bool? _themeCacheCenterTitle;
bool? _themeCacheNotAiUi;

ThemeData _buildTheme(int mode) {
  final accentValue = appState.accentValue;
  final plat = appState.uiPlatform;
  final centerTitle = appState.centerAppBarTitle;
  final notAiUi = appState.notAiUi;
  if (_themeCache != null &&
      _themeCacheMode == mode &&
      _themeCacheAccent == accentValue &&
      _themeCachePlat == plat &&
      _themeCacheCenterTitle == centerTitle &&
      _themeCacheNotAiUi == notAiUi) {
    return _themeCache!;
  }
  final isDark = mode != 2;
  final bg = mode == 0
      ? Colors.black
      : mode == 1
      ? const Color(0xFF0F0F0F)
      : const Color(0xFFF2F2F7);
  final card = mode == 0
      ? const Color(0xFF141414)
      : mode == 1
      ? const Color(0xFF1C1C1E)
      : Colors.white;
  final fg = isDark ? Colors.white : Colors.black;
  final divider = isDark ? Colors.white10 : Colors.black12;
  final accent = appState.accent;
  final base = isDark
      ? ThemeData.dark(useMaterial3: true)
      : ThemeData.light(useMaterial3: true);
  final theme = base.copyWith(
    scaffoldBackgroundColor: bg,
    cardColor: card,
    colorScheme: isDark
        ? ColorScheme.dark(
            primary: accent,
            surface: card,
            surfaceContainer: card,
          )
        : ColorScheme.light(primary: accent, surface: card),
    appBarTheme: AppBarTheme(
      backgroundColor: bg,
      elevation: 0,
      scrolledUnderElevation: 0,
      surfaceTintColor: Colors.transparent,
      centerTitle: appState.isIOS || appState.centerAppBarTitle,
      toolbarHeight: 48,
      titleSpacing: 8,
      titleTextStyle: GoogleFonts.plusJakartaSans(
        fontSize: 20,
        fontWeight: FontWeight.w800,
        color: fg,
        letterSpacing: -0.3,
      ),
      iconTheme: IconThemeData(color: fg, size: 22),
      actionsIconTheme: IconThemeData(color: fg, size: 22),
    ),
    bottomNavigationBarTheme: BottomNavigationBarThemeData(
      backgroundColor: card,
      selectedItemColor: accent,
      unselectedItemColor: Colors.grey,
      type: BottomNavigationBarType.fixed,
      elevation: 0,
      selectedLabelStyle: GoogleFonts.plusJakartaSans(
        fontSize: 11,
        fontWeight: FontWeight.w700,
      ),
      unselectedLabelStyle: GoogleFonts.plusJakartaSans(fontSize: 11),
    ),
    textTheme: GoogleFonts.plusJakartaSansTextTheme(
      base.textTheme,
    ).apply(bodyColor: fg, displayColor: fg),
    dividerColor: divider,
    cupertinoOverrideTheme: CupertinoThemeData(
      brightness: isDark ? Brightness.dark : Brightness.light,
      primaryColor: accent,
      scaffoldBackgroundColor: bg,
      barBackgroundColor: card,
      applyThemeToAll: true,
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: card,
      contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 14),
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        borderSide: notAiUi ? BorderSide(color: divider, width: 0.7) : BorderSide.none,
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        borderSide: notAiUi ? BorderSide(color: divider, width: 0.7) : BorderSide.none,
      ),
      focusedBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        borderSide: BorderSide(color: accent, width: 1.5),
      ),
      hintStyle: TextStyle(
        color: isDark ? Colors.white38 : Colors.black38,
        fontSize: 14,
      ),
      labelStyle: TextStyle(color: Colors.grey.shade500, fontSize: 13),
    ),
    cardTheme: CardThemeData(
      color: card,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(_uiRadius(notAiUi ? 10 : kR)),
        side: notAiUi
            ? BorderSide(color: divider, width: 0.8)
            : BorderSide.none,
      ),
    ),
    dialogTheme: DialogThemeData(
      backgroundColor: card,
      surfaceTintColor: Colors.transparent,
      elevation: notAiUi ? 0 : 6,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(_uiRadius(notAiUi ? 12 : kRl)),
        side: notAiUi
            ? BorderSide(color: divider, width: 0.8)
            : BorderSide.none,
      ),
    ),
    bottomSheetTheme: BottomSheetThemeData(
      backgroundColor: card,
      surfaceTintColor: Colors.transparent,
      elevation: notAiUi ? 0 : 8,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(
          top: Radius.circular(_uiRadius(notAiUi ? 12 : kRl)),
        ),
        side: notAiUi
            ? BorderSide(color: divider, width: 0.8)
            : BorderSide.none,
      ),
    ),
    elevatedButtonTheme: notAiUi
        ? ElevatedButtonThemeData(
            style: ElevatedButton.styleFrom(
              elevation: 0,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(8))),
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            ),
          )
        : base.elevatedButtonTheme,
    filledButtonTheme: notAiUi
        ? FilledButtonThemeData(
            style: FilledButton.styleFrom(
              elevation: 0,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(8))),
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            ),
          )
        : base.filledButtonTheme,
    outlinedButtonTheme: notAiUi
        ? OutlinedButtonThemeData(
            style: OutlinedButton.styleFrom(
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(8))),
              side: BorderSide(color: divider),
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            ),
          )
        : base.outlinedButtonTheme,
    textButtonTheme: notAiUi
        ? TextButtonThemeData(
            style: TextButton.styleFrom(
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(8))),
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
            ),
          )
        : base.textButtonTheme,
    chipTheme: notAiUi
        ? base.chipTheme.copyWith(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(7))),
            side: BorderSide(color: divider, width: 0.7),
            elevation: 0,
          )
        : base.chipTheme,
    popupMenuTheme: PopupMenuThemeData(
      color: card,
      elevation: notAiUi ? 0 : 8,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(_uiRadius(notAiUi ? 8 : kR)),
        side: notAiUi ? BorderSide(color: divider, width: 0.7) : BorderSide.none,
      ),
    ),
    dividerTheme: DividerThemeData(color: divider, thickness: 0.7, space: 1),
    listTileTheme: ListTileThemeData(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(notAiUi ? 8 : kR))),
      contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 2),
    ),
    switchTheme: SwitchThemeData(
      thumbColor: WidgetStateProperty.all(Colors.white),
      trackColor: WidgetStateProperty.resolveWith(
        (s) => s.contains(WidgetState.selected)
            ? accent
            : (isDark ? Colors.white24 : Colors.black26),
      ),
    ),
  );
  _themeCache = theme;
  _themeCacheMode = mode;
  _themeCacheAccent = accentValue;
  _themeCachePlat = plat;
  _themeCacheCenterTitle = centerTitle;
  _themeCacheNotAiUi = notAiUi;
  return theme;
}

// ══════════════════════════════════════════════════════════
// ГЛОБАЛЬНОЕ СОСТОЯНИЕ
// ══════════════════════════════════════════════════════════
class AppState extends ChangeNotifier {
  int themeMode = 1;
  bool notAiUi = false;
  int uiPlatform = 0;
  bool shortenNumbers = false;
  bool showShareButton = false;
  bool stackedStats = false;
  int cardStyle = 0;
  bool showTitleProgress =
      false; // блок прогресса («Тома: 3/22 т.») на экране тайтла
  int titleDetailsStyle = 0; // вид экрана тайтла 0..3
  bool hideBottomBar = true;
  bool showWebChapters = true;
  bool disableAnimations = false;
  bool sortByStatus = true;
  bool showBookmarks = true;
  bool cardTitleOneLine = false; // название в карточках: 1 строка или до 2
  bool showStatsDivider = true; // вертикальный разделитель в карточке «Цифры»
  bool simpleUi =
      false; // упрощённый интерфейс: аналитика, экран тайтла и отзывы // обновлённый интерфейс: карточки и аналитика
  int tabStyle = 0; // вкладки: 0 подчёркивание, 1 капсулы, 2 точка
  bool capsuleRaised = false; // капсулы подняты вплотную к шапке
  bool underlineRaised = false; // подчёркивание подняты вплотную к шапке
  int adCardStyle =
      0; // карточки экранизаций: 0 полная, 1 компактная, 2 минимал
  int bookmarkPosition = 1;
  bool enableAdaptationStart = false;
  bool enableHybrid = true;
  bool enableRating = true;
  int ratingScale = 10;
  int statsMode = 0;
  bool fixLibraryTitle = true;
  bool bigHeader = false; // крупная шапка
  bool bigCards = false; // крупные карточки
  bool bigStatus = false; // крупный статус (планы, чтение и т.д.)
  int breakdownStyle = 0; // вид полос по томам 0..9
  int formatDetailStyle =
      0; // вид «Подробно по форматам»: 0 обычный, 1 компакт, 2 плитки
  bool breakdownShowPercent =
      true; // колонка «Доля» в таблице «Минимал · таблица»
  bool formatCompactHideIcons =
      false; // «Компакт» в «Подробно по форматам»: скрыть иконку слева от названия
  bool formatCompactBoxIcons =
      false; // «Компакт» в «Подробно по форматам»: иконка в рамке, как у кнопок
  bool formatCompactHideCount =
      false; // «Компакт» в «Подробно по форматам»: скрыть число тайтлов
  bool formatCompactBoxCount =
      false; // «Компакт» в «Подробно по форматам»: число тайтлов в рамке
  bool formatCompactMergePrint =
      false; // «Компакт» в «Подробно по форматам»: серии и синглы одной строкой «Серии/Синглы»
  bool formatCompactPrintNames =
      false; // «Компакт» в «Подробно по форматам»: названия «Печатное» и «Веб»
  bool wrapBackButton = false; // кнопка «Назад» в рамке, как у иконок шапки
  bool showStatusLabel = true;
  bool enableSearch = false;
  bool alignFilters = true;
  bool fabGlow = false;
  bool enableVN = false;
  bool enableAudio = false;
  bool showAudioStats = true;
  bool foldSettings =
      false; // false = все разделы настроек развёрнуты, как раньше
  bool enableTotalWords = false;
  bool showRowChevron = true;
  bool showAnalyticsChevron = true; // стрелка у блока «Настройки» в аналитике
  bool hideOngoingTag = false;
  bool showDropReason = true;
  bool showTitleReviews = true;
  bool showReviewCount = true;
  bool showReviewCovers = true;
  bool enableEditorReviewAndDrop = true;
  bool showReviewsHeader = true;
  bool enableTitleDetails = false;
  bool enableGoals = false;
  bool simpleAddScreen = false;
  bool showTitleHeader = true; // название, статус и формат на экране тайтла
  bool onboardingDone = true; // false только при самом первом запуске
  Map<String, int> goals = {};

  List<String> genreChartOrder = [];
  int savedTabIndex = 0;
  int libraryMode = 0;
  bool showWatchTime = true;
  bool showSeasonInCard = true;
  int adStatsMode = 0;
  bool enableFabExtras = true;
  bool tierIndependent = false;
  bool centerAppBarTitle = false;
  bool showAdaptModeButton = true; // кнопка режима «Экранизации» в шапке
  bool bigLibraryTitle = false;
  String libTitleBook = '';
  String libTitleAdapt = '';
  String get libraryTitleText {
    final custom = (libraryMode == 1 ? libTitleAdapt : libTitleBook).trim();
    if (custom.isNotEmpty) return custom;
    return libraryMode == 1 ? 'Экранизации' : 'Библиотека';
  }

  void toggleBigLibraryTitle(bool v) {
    bigLibraryTitle = v;
    _saveSetting('bigLibraryTitle');
    notifyListeners();
  }

  void setLibraryTitle(String v) {
    if (libraryMode == 1) {
      libTitleAdapt = v.trim();
      _saveSetting('libTitleAdapt');
    } else {
      libTitleBook = v.trim();
      _saveSetting('libTitleBook');
    }
    notifyListeners();
  }

  bool swapHeaderButtons = false; // экранизации слева, статистика справа
  bool enableGenres = false;
  bool hideGenreChartCounts = false;
  List<String> knownGenres = [];

  bool get isIOS => uiPlatform == 1;

  List<TierRow> tierBooks = [];
  List<TierRow> tierAdapt = [];
  List<TierRow> tierStandalone = [];
  List<TierItem> tierStandalonePool = [];
  Map<String, Map<String, dynamic>> tierCovers = {};

  List<Book> books = [];
  List<Adaptation> adaptations = [];
  List<String> statsSections = [];
  List<String> simplifiedSections = simplifiableSectionIds
      .toList(); // блоки аналитики в упрощённом виде
  bool mergeTitlePickers = false; // вид тайтла и вид полос одним блоком
  bool compactListTitle =
      true; // вид «Список»: прогресс и причина брошено внутри таблицы
  List<int> customColors = [];

  // блоки аналитики, для которых есть упрощённая (краткая) версия
  static const Set<String> simplifiableSectionIds = {
    'summary',
    'topWords',
    'wordsByStatus',
    'statusBreakdown',
    'genreChart',
    'goals',
  };
  static const Map<String, String> statsSectionLabels = {
    'topWords': 'Топ-5 по словам',
    'wordsByStatus': 'Слова по статусам',
    'statusBreakdown': 'По статусам',
    'genreChart': 'Жанровые предпочтения',
    'goals': 'Цели',
    'formatDetail': 'Подробно по форматам',
  };

  static const Map<String, String> goalLabels = {
    'words': 'Слов прочитать',
    'volumes': 'Томов прочитать',
    'web': 'Веб-новелл завершить',
    'series': 'Серий завершить',
    'vn': 'VN завершить',
    'endings': 'Концовок пройти',
  };

  int goalCurrent(String key) => switch (key) {
    'words' => totalWords,
    'volumes' => totalVolumes,
    'web' => completedWeb,
    'series' => completedSeries,
    'vn' => completedVN,
    'endings' => totalEndings,
    _ => 0,
  };

  int accentValue = kAccent.value;
  int cPlannedValue = kSPlanned.value;
  int cReadingValue = kSReading.value;
  int cPausedValue = kSPaused.value;
  int cCompletedValue = kSCompleted.value;
  int cDroppedValue = kSDropped.value;
  int tagSeriesValue = kSCompleted.value;
  int tagWebValue = kSPaused.value;
  int tagSingleValue = kAccent.value;
  int tagHybridValue = kAccent.value;
  int tagOngoingValue = kSReading.value;
  int tagVNValue = kAccent.value;
  int tagAudioValue = kAudio.value;
  int formatSeriesValue = kSCompleted.value;
  int formatWebValue = 0xFF8297E8;
  int formatSingleValue = 0xFF8FB7A0;
  int formatOtherValue = 0xFF9E9E9E;

  Color get accent => Color(accentValue);
  Color get accentDim => accent.withOpacity(0.12);
  Color get cPlanned => Color(cPlannedValue);
  Color get cReading => Color(cReadingValue);
  Color get cPaused => Color(cPausedValue);
  Color get cCompleted => Color(cCompletedValue);
  Color get cDropped => Color(cDroppedValue);
  Color get tagSeries => Color(tagSeriesValue);
  Color get tagWeb => Color(tagWebValue);
  Color get tagSingle => Color(tagSingleValue);
  Color get tagHybrid => Color(tagHybridValue);
  Color get tagOngoing => Color(tagOngoingValue);
  Color get tagVN => Color(tagVNValue);
  Color get tagAudio => Color(tagAudioValue);
  Color get formatSeries => Color(formatSeriesValue);
  Color get formatWeb => Color(formatWebValue);
  Color get formatSingle => Color(formatSingleValue);
  Color get formatOther => Color(formatOtherValue);

  Color statusColor(BookStatus s) => switch (s) {
    BookStatus.planned => cPlanned,
    BookStatus.reading => cReading,
    BookStatus.paused => cPaused,
    BookStatus.completed => cCompleted,
    BookStatus.dropped => cDropped,
  };

  int _totalWords = 0;
  int _totalVolumes = 0;
  int _completedSeries = 0;
  int _completedWeb = 0;
  int _completedVN = 0;
  int _totalEndings = 0;
  bool _anyCountVolumes = false;
  bool _anyVN = false;
  int _audioVolumes = 0;
  int _audioChapters = 0;
  bool _anyAudio = false;
  final Map<BookStatus, int> _countByStatus = {};
  final Map<BookStatus, int> _wordsByStatus = {};
  List<Book> _topByWords = [];

  int _adCompleted = 0,
      _adEpisodes = 0,
      _adSeasonsFull = 0,
      _adMinutes = 0,
      _adTotalSeasons = 0,
      _adMovies = 0;
  bool _anyMovie = false;
  final Map<BookStatus, int> _adCountByStatus = {};

  bool _metricsDirty = true;

  /// Помечает метрики устаревшими; пересчёт — при первом чтении геттера.
  void _recomputeMetrics() {
    _dataVersion++;
    _metricsDirty = true;
  }

  void _ensureMetrics() {
    if (!_metricsDirty) return;
    _metricsDirty = false;
    _computeMetrics();
  }

  void _computeMetrics() {
    _totalWords = 0;
    _totalVolumes = 0;
    _completedSeries = 0;
    _completedWeb = 0;
    _completedVN = 0;
    _totalEndings = 0;
    _anyCountVolumes = false;
    _anyVN = false;
    _audioVolumes = 0;
    _audioChapters = 0;
    _anyAudio = false;
    _countByStatus.clear();
    _wordsByStatus.clear();
    for (final s in BookStatus.values) {
      _countByStatus[s] = 0;
      _wordsByStatus[s] = 0;
    }
    final top = <Book>[];
    for (final b in books) {
      final w = b.effectiveWords;
      _totalWords += w;
      if (b.isAudio) {
        _anyAudio = true;
        _audioVolumes += b.effectiveVolumes;
        if (b.isWeb) _audioChapters += b.webChapters ?? 0;
      } else {
        _totalVolumes += b.effectiveVolumes;
      }
      if (b.status == BookStatus.completed && b.isSeries) _completedSeries++;
      if (b.status == BookStatus.completed && b.isWeb) _completedWeb++;
      if (b.isVN) {
        _anyVN = true;
        _totalEndings += b.endingsRead ?? 0;
        if (b.status == BookStatus.completed) _completedVN++;
      }
      if (b.countVolumes && !b.isAudio) _anyCountVolumes = true;
      _countByStatus[b.status] = (_countByStatus[b.status] ?? 0) + 1;
      _wordsByStatus[b.status] = (_wordsByStatus[b.status] ?? 0) + w;
      if (w > 0) top.add(b);
    }
    top.sort((a, b) => b.effectiveWords.compareTo(a.effectiveWords));
    _topByWords = top.take(5).toList();

    _adCompleted = 0;
    _adEpisodes = 0;
    _adSeasonsFull = 0;
    _adMinutes = 0;
    _adTotalSeasons = 0;
    _adMovies = 0;
    _anyMovie = false;
    _adCountByStatus.clear();
    for (final s in BookStatus.values) {
      _adCountByStatus[s] = 0;
    }
    for (final a in adaptations) {
      if (a.status == BookStatus.completed) _adCompleted++;
      _adMinutes += a.watchedMinutes;
      if (a.isMovie) {
        _anyMovie = true;
        _adMovies += a.watchedMovies;
      } else {
        _adEpisodes += a.watchedEpisodes;
        _adSeasonsFull += a.fullSeasons;
        _adTotalSeasons += a.seasons.length;
      }
      _adCountByStatus[a.status] = (_adCountByStatus[a.status] ?? 0) + 1;
    }
  }

  int get completedSeries {
    _ensureMetrics();
    return _completedSeries;
  }

  int get completedWeb {
    _ensureMetrics();
    return _completedWeb;
  }

  int get completedVN {
    _ensureMetrics();
    return _completedVN;
  }

  int get totalEndings {
    _ensureMetrics();
    return _totalEndings;
  }

  bool get anyVN {
    _ensureMetrics();
    return _anyVN;
  }

  int get totalVolumes {
    _ensureMetrics();
    return _totalVolumes;
  }

  int get totalWords {
    _ensureMetrics();
    return _totalWords;
  }

  bool get anyBooksCountVolumes {
    _ensureMetrics();
    return _anyCountVolumes;
  }

  int get audioVolumes {
    _ensureMetrics();
    return _audioVolumes;
  }

  int get audioChapters {
    _ensureMetrics();
    return _audioChapters;
  }

  bool get anyAudio {
    _ensureMetrics();
    return _anyAudio;
  }

  int countByStatus(BookStatus s) {
    _ensureMetrics();
    return _countByStatus[s] ?? 0;
  }

  int wordsByStatus(BookStatus s) {
    _ensureMetrics();
    return _wordsByStatus[s] ?? 0;
  }

  List<Book> get topByWords {
    _ensureMetrics();
    return _topByWords;
  }

  int _dataVersion = 0;
  int _genreVersion = -1;
  final Map<int, Map<String, int>> _genreCache = {};
  final Map<int, Map<String, int>> _adGenreCache = {};

  void _syncGenreCache() {
    if (_genreVersion == _dataVersion) return;
    _genreVersion = _dataVersion;
    _genreCache.clear();
    _adGenreCache.clear();
  }

  Map<String, int> genreCounts({int limit = 8}) {
    _syncGenreCache();
    return _genreCache[limit] ??= _computeGenreCounts(limit);
  }

  Map<String, int> adGenreCounts({int limit = 8}) {
    _syncGenreCache();
    return _adGenreCache[limit] ??= _computeAdGenreCounts(limit);
  }

  Map<String, int> _computeGenreCounts(int limit) {
    final map = <String, int>{};
    for (final b in books) {
      for (final g in b.genres) {
        final key = g.trim();
        if (key.isEmpty) continue;
        map[key] = (map[key] ?? 0) + 1;
      }
    }
    final sorted = map.entries.toList()
      ..sort((a, b) => b.value.compareTo(a.value));
    return {for (final e in sorted.take(limit)) e.key: e.value};
  }

  Map<String, int> _computeAdGenreCounts(int limit) {
    final map = <String, int>{};
    for (final a in adaptations) {
      for (final g in a.genres) {
        final key = g.trim();
        if (key.isEmpty) continue;
        map[key] = (map[key] ?? 0) + 1;
      }
    }
    final sorted = map.entries.toList()
      ..sort((a, b) => b.value.compareTo(a.value));
    return {for (final e in sorted.take(limit)) e.key: e.value};
  }

  int get adCompleted {
    _ensureMetrics();
    return _adCompleted;
  }

  int get adEpisodes {
    _ensureMetrics();
    return _adEpisodes;
  }

  int get adSeasonsFull {
    _ensureMetrics();
    return _adSeasonsFull;
  }

  int get adMinutes {
    _ensureMetrics();
    return _adMinutes;
  }

  int get adTotalSeasons {
    _ensureMetrics();
    return _adTotalSeasons;
  }

  int get adMovies {
    _ensureMetrics();
    return _adMovies;
  }

  bool get anyMovie {
    _ensureMetrics();
    return _anyMovie;
  }

  int adCountByStatus(BookStatus s) {
    _ensureMetrics();
    return _adCountByStatus[s] ?? 0;
  }

  bool get showWebStats => statsMode == 1 || statsMode == 2 || statsMode == 3;
  bool get showVolumeStats => statsMode == 0 || statsMode == 2;
  bool get showVNStats => statsMode == 2 || statsMode == 3;

  void applyColor({required String target, required Color color}) {
    switch (target) {
      case 'accent':
        accentValue = color.value;
      case 'planned':
        cPlannedValue = color.value;
      case 'reading':
        cReadingValue = color.value;
      case 'paused':
        cPausedValue = color.value;
      case 'completed':
        cCompletedValue = color.value;
      case 'dropped':
        cDroppedValue = color.value;
      case 'tagSeries':
        tagSeriesValue = color.value;
      case 'tagWeb':
        tagWebValue = color.value;
      case 'tagSingle':
        tagSingleValue = color.value;
      case 'tagHybrid':
        tagHybridValue = color.value;
      case 'tagOngoing':
        tagOngoingValue = color.value;
      case 'tagVN':
        tagVNValue = color.value;
      case 'tagAudio':
        tagAudioValue = color.value;
      case 'formatSeries':
        formatSeriesValue = color.value;
      case 'formatWeb':
        formatWebValue = color.value;
      case 'formatSingle':
        formatSingleValue = color.value;
      case 'formatOther':
        formatOtherValue = color.value;
    }
    final colorKey = switch (target) {
      'accent' => 'accentValue',
      'planned' => 'cPlannedValue',
      'reading' => 'cReadingValue',
      'paused' => 'cPausedValue',
      'completed' => 'cCompletedValue',
      'dropped' => 'cDroppedValue',
      'tagSeries' => 'tagSeriesValue',
      'tagWeb' => 'tagWebValue',
      'tagSingle' => 'tagSingleValue',
      'tagHybrid' => 'tagHybridValue',
      'tagOngoing' => 'tagOngoingValue',
      'tagVN' => 'tagVNValue',
      'tagAudio' => 'tagAudioValue',
      'formatSeries' => 'formatSeriesValue',
      'formatWeb' => 'formatWebValue',
      'formatSingle' => 'formatSingleValue',
      'formatOther' => 'formatOtherValue',
      _ => null,
    };
    if (colorKey != null) _saveSetting(colorKey);
    notifyListeners();
  }

  void resetColors() {
    accentValue = kAccent.value;
    cPlannedValue = kSPlanned.value;
    cReadingValue = kSReading.value;
    cPausedValue = kSPaused.value;
    cCompletedValue = kSCompleted.value;
    cDroppedValue = kSDropped.value;
    tagSeriesValue = kSCompleted.value;
    tagWebValue = kSPaused.value;
    tagSingleValue = kAccent.value;
    tagHybridValue = kAccent.value;
    tagOngoingValue = kSReading.value;
    tagVNValue = kAccent.value;
    tagAudioValue = kAudio.value;
    formatSeriesValue = kSCompleted.value;
    formatWebValue = 0xFF8297E8;
    formatSingleValue = 0xFF8FB7A0;
    formatOtherValue = 0xFF9E9E9E;
    _saveSettingKeys(_colorKeys);
    notifyListeners();
  }

  void addCustomColor(int v) {
    if (!customColors.contains(v)) {
      customColors.add(v);
      _saveSetting('customColors');
      notifyListeners();
    }
  }

  void removeCustomColor(int v) {
    customColors.remove(v);
    _saveSetting('customColors');
    notifyListeners();
  }

  Future<void> load() async {
    _hookLifecycle();
    final p = await SharedPreferences.getInstance();
    if (!await _openLibrary(p)) {
      notifyListeners();
      return;
    }
    final tdb = _db;
    themeMode = p.getInt('themeMode') ?? 1;
    notAiUi = p.getBool('notAiUi') ?? false;
    uiPlatform = p.getInt('uiPlatform') ?? 0;
    shortenNumbers = p.getBool('shortenNumbers') ?? false;
    showShareButton = p.getBool('showShareButton') ?? false;
    stackedStats = p.getBool('stackedStats') ?? false;
    cardStyle =
        p.getInt('cardStyle') ?? ((p.getBool('showCovers') ?? false) ? 1 : 0);
    showTitleProgress = p.getBool('showTitleProgress') ?? false;
    titleDetailsStyle = p.getInt('titleDetailsStyle') ?? 0;
    compactListTitle = p.getBool('compactListTitle') ?? true;
    mergeTitlePickers = p.getBool('mergeTitlePickers') ?? false;
    hideBottomBar = p.getBool('hideBottomBar') ?? true;
    showWebChapters = p.getBool('showWebChapters') ?? true;
    disableAnimations = p.getBool('disableAnimations') ?? false;
    sortByStatus = p.getBool('sortByStatus') ?? true;
    showBookmarks = p.getBool('showBookmarks') ?? true;
    cardTitleOneLine = p.getBool('cardTitleOneLine') ?? false;
    showStatsDivider = p.getBool('showStatsDivider') ?? true;
    simpleUi = p.getBool('simpleUi') ?? p.getBool('newUi') ?? false;
    tabStyle = (p.getInt('tabStyle') ?? 0).clamp(0, 2).toInt();
    capsuleRaised = p.getBool('capsuleRaised') ?? false;
    underlineRaised = p.getBool('underlineRaised') ?? false;
    adCardStyle = (p.getInt('adCardStyle') ?? 0).clamp(0, 2).toInt();
    // миграция: раньше карточки и вкладки нового интерфейса хранились отдельно
    if ((p.getBool('newUi') ?? false) && p.getInt('newCardStyle') != null) {
      cardStyle = 22 + p.getInt('newCardStyle')!.clamp(0, 2).toInt();
    }
    if ((p.getBool('newUi') ?? false) && p.getInt('newTabStyle') != null) {
      tabStyle = 2;
    }
    bookmarkPosition = p.getInt('bookmarkPosition') ?? 1;
    enableAdaptationStart = p.getBool('enableAdaptationStart') ?? false;
    enableHybrid = p.getBool('enableHybrid') ?? true;
    enableRating = p.getBool('enableRating') ?? true;
    ratingScale = p.getInt('ratingScale') ?? 10;
    statsMode = p.getInt('statsMode') ?? 0;
    fixLibraryTitle = p.getBool('fixLibraryTitle') ?? true;
    bigHeader = p.getBool('bigHeader') ?? bigCards;
    bigCards = p.getBool('bigCards') ?? false;
    bigStatus = p.getBool('bigStatus') ?? false;
    breakdownStyle = (p.getInt('breakdownStyle') ?? 0).clamp(0, 9).toInt();
    formatDetailStyle = (p.getInt('formatDetailStyle') ?? 0)
        .clamp(0, 2)
        .toInt();
    breakdownShowPercent = p.getBool('breakdownShowPercent') ?? true;
    formatCompactHideIcons = p.getBool('formatCompactHideIcons') ?? false;
    formatCompactBoxIcons = p.getBool('formatCompactBoxIcons') ?? false;
    formatCompactHideCount = p.getBool('formatCompactHideCount') ?? false;
    formatCompactBoxCount = p.getBool('formatCompactBoxCount') ?? false;
    formatCompactMergePrint = p.getBool('formatCompactMergePrint') ?? false;
    formatCompactPrintNames = p.getBool('formatCompactPrintNames') ?? false;
    if (formatCompactPrintNames) formatCompactMergePrint = false;
    wrapBackButton = p.getBool('wrapBackButton') ?? false;
    showStatusLabel = p.getBool('showStatusLabel') ?? true;
    enableSearch = p.getBool('enableSearch') ?? false;
    alignFilters = p.getBool('alignFilters') ?? true;
    fabGlow = p.getBool('fabGlow') ?? false;
    enableVN = p.getBool('enableVN') ?? false;
    enableAudio = p.getBool('enableAudio') ?? false;
    showAudioStats = p.getBool('showAudioStats') ?? true;
    foldSettings = p.getBool('foldSettings') ?? false;
    enableTotalWords = p.getBool('enableTotalWords') ?? false;
    showRowChevron = p.getBool('showRowChevron') ?? true;
    showAnalyticsChevron = p.getBool('showAnalyticsChevron') ?? true;
    hideOngoingTag = p.getBool('hideOngoingTag') ?? false;
    showDropReason = p.getBool('showDropReason') ?? true;
    showTitleReviews = p.getBool('showTitleReviews') ?? true;
    showReviewCount = p.getBool('showReviewCount') ?? true;
    showReviewCovers = p.getBool('showReviewCovers') ?? true;
    enableEditorReviewAndDrop = p.getBool('enableEditorReviewAndDrop') ?? true;
    showReviewsHeader = p.getBool('showReviewsHeader') ?? true;
    enableTitleDetails = p.getBool('enableTitleDetails') ?? false;
    enableGoals = p.getBool('enableGoals') ?? false;
    simpleAddScreen = p.getBool('simpleAddScreen') ?? false;
    showTitleHeader = p.getBool('showTitleHeader') ?? true;
    final gl = p.getString('goals');
    if (gl != null) {
      try {
        goals = (jsonDecode(gl) as Map).map(
          (k, v) => MapEntry(k.toString(), (v as num).toInt()),
        );
      } catch (_) {
        goals = {};
      }
    }
    final gco = p.getString('genreChartOrder');
    if (gco != null) {
      try {
        genreChartOrder = (jsonDecode(gco) as List)
            .map((e) => e.toString())
            .toList();
      } catch (_) {
        genreChartOrder = [];
      }
    }
    savedTabIndex = p.getInt('savedTabIndex') ?? 0;
    libraryMode = p.getInt('libraryMode') ?? 0;
    showWatchTime = p.getBool('showWatchTime') ?? true;
    showSeasonInCard = p.getBool('showSeasonInCard') ?? true;
    adStatsMode = p.getInt('adStatsMode') ?? 0;
    enableFabExtras = p.getBool('enableFabExtras') ?? true;
    tierIndependent = p.getBool('tierIndependent') ?? false;
    centerAppBarTitle = p.getBool('centerAppBarTitle') ?? false;
    swapHeaderButtons = p.getBool('swapHeaderButtons') ?? false;
    showAdaptModeButton = p.getBool('showAdaptModeButton') ?? true;
    bigLibraryTitle = p.getBool('bigLibraryTitle') ?? false;
    libTitleBook = p.getString('libTitleBook') ?? '';
    libTitleAdapt = p.getString('libTitleAdapt') ?? '';
    enableGenres = p.getBool('enableGenres') ?? false;
    hideGenreChartCounts = p.getBool('hideGenreChartCounts') ?? false;
    final kg = p.getString('knownGenres');
    if (kg != null) {
      try {
        knownGenres = (jsonDecode(kg) as List)
            .map((e) => e.toString())
            .toList();
      } catch (_) {
        knownGenres = [];
      }
    }
    tierBooks = decodeTierRows(tdb?.kv('tierBooks'));
    tierAdapt = decodeTierRows(tdb?.kv('tierAdapt'));
    tierStandalone = decodeTierRows(tdb?.kv('tierStandalone'));
    final tPool = tdb?.kv('tierStandalonePool');
    if (tPool != null) {
      try {
        tierStandalonePool = (jsonDecode(tPool) as List)
            .map(
              (e) => e is Map
                  ? TierItem.fromJson(Map<String, dynamic>.from(e))
                  : null,
            )
            .whereType<TierItem>()
            .toList();
      } catch (_) {
        tierStandalonePool = [];
      }
    }
    final tc = tdb?.kv('tierCovers');
    if (tc != null) {
      try {
        tierCovers = (jsonDecode(tc) as Map).map(
          (k, v) => MapEntry(k.toString(), Map<String, dynamic>.from(v as Map)),
        );
      } catch (_) {
        tierCovers = {};
      }
    }
    accentValue = p.getInt('accentValue') ?? kAccent.value;
    cPlannedValue = p.getInt('cPlannedValue') ?? kSPlanned.value;
    cReadingValue = p.getInt('cReadingValue') ?? kSReading.value;
    cPausedValue = p.getInt('cPausedValue') ?? kSPaused.value;
    cCompletedValue = p.getInt('cCompletedValue') ?? kSCompleted.value;
    cDroppedValue = p.getInt('cDroppedValue') ?? kSDropped.value;
    tagSeriesValue = p.getInt('tagSeriesValue') ?? kSCompleted.value;
    tagWebValue = p.getInt('tagWebValue') ?? kSPaused.value;
    tagSingleValue = p.getInt('tagSingleValue') ?? kAccent.value;
    tagHybridValue = p.getInt('tagHybridValue') ?? kAccent.value;
    tagOngoingValue = p.getInt('tagOngoingValue') ?? kSReading.value;
    tagVNValue = p.getInt('tagVNValue') ?? kAccent.value;
    tagAudioValue = p.getInt('tagAudioValue') ?? kAudio.value;
    formatSeriesValue = p.getInt('formatSeriesValue') ?? tagSeriesValue;
    formatWebValue = p.getInt('formatWebValue') ?? 0xFF8297E8;
    formatSingleValue = p.getInt('formatSingleValue') ?? 0xFF8FB7A0;
    formatOtherValue = p.getInt('formatOtherValue') ?? 0xFF9E9E9E;
    final cc = p.getString('customColors');
    if (cc != null) {
      try {
        customColors = (jsonDecode(cc) as List)
            .map((e) => (e as num).toInt())
            .toList();
      } catch (_) {
        customColors = [];
      }
    }
    final ss = p.getString('statsSections');
    if (ss != null) {
      try {
        statsSections = (jsonDecode(ss) as List)
            .map((e) => e as String)
            .toList();
      } catch (_) {
        statsSections = [];
      }
    }
    final simp = p.getString('simplifiedSections');
    if (simp != null) {
      try {
        simplifiedSections = (jsonDecode(simp) as List)
            .map((e) => e as String)
            .toList();
      } catch (_) {
        simplifiedSections = [];
      }
    }
    if (!(p.getBool('statusBreakdownMoved') ?? false)) {
      if (!statsSections.contains('statusBreakdown')) {
        statsSections.add('statusBreakdown');
      }
      p.setBool('statusBreakdownMoved', true);
      p.setString('statsSections', jsonEncode(statsSections));
    }
    // Мастер первого запуска: тем, кто уже пользовался приложением
    // (есть данные или сохранённые настройки), он не показывается.
    onboardingDone =
        p.getBool('onboardingDone') ??
        (books.isNotEmpty ||
            adaptations.isNotEmpty ||
            p.containsKey('themeMode') ||
            p.containsKey('enableTitleDetails'));
    _recomputeMetrics();
    notifyListeners();
  }

  /// Ошибка открытия хранилища; пока она не null, приложение не стартует
  /// и ничего не пишет (данные не повреждаются).
  String? storageError;

  Future<bool> _openLibrary(SharedPreferences p) async {
    _db?.close();
    _db = null;
    LibraryDb? db;
    try {
      db = await LibraryDb.open();
      if (!db.isMigrated) await _migrateFromPrefs(p, db);
      await _migrateTierKeys(p, db);
      final bj = db.loadJson(LibraryDb.tBooks);
      final aj = db.loadJson(LibraryDb.tAds);
      books = List<Book>.from(
        bj.length > 150
            ? await compute(_parseBooksIsolate, bj)
            : _parseBooksIsolate(bj),
      );
      adaptations = List<Adaptation>.from(
        aj.length > 150
            ? await compute(_parseAdaptationsIsolate, aj)
            : _parseAdaptationsIsolate(aj),
      );
      _bookFront = db.minPos(LibraryDb.tBooks);
      _adFront = db.minPos(LibraryDb.tAds);
      _db = db;
      storageError = null;
      return true;
    } catch (e) {
      db?.close();
      _db = null;
      storageError = e.toString();
      return false;
    }
  }

  Future<void> _migrateFromPrefs(SharedPreferences p, LibraryDb db) async {
    final bj = p.getString('books');
    final aj = p.getString('adaptations');
    var b = <List<String>>[];
    var a = <List<String>>[];
    if (bj != null) {
      try {
        b = List<List<String>>.from(
          (await compute(splitLegacyJson, bj)).map((e) => List<String>.from(e)),
        );
      } catch (_) {
        await p.setString('books_backup', bj);
      }
    }
    if (aj != null) {
      try {
        a = List<List<String>>.from(
          (await compute(splitLegacyJson, aj)).map((e) => List<String>.from(e)),
        );
      } catch (_) {
        await p.setString('adaptations_backup', aj);
      }
    }
    // Старые ключи удаляем только после проверки, что всё записалось.
    if (db.migrateLegacy(books: b, ads: a)) {
      await p.remove('books');
      await p.remove('adaptations');
    }
  }

  /// Tier-списки и обложки теперь лежат в БД (таблица kv).
  Future<void> _migrateTierKeys(SharedPreferences p, LibraryDb db) async {
    for (final k in _tierKeys) {
      final old = p.getString(k);
      if (old == null) continue;
      if (db.kv(k) == null) db.setKv(k, old);
      if (db.kv(k) != null) await p.remove(k);
    }
  }

  // ---- Сохранение ----------------------------------------------------
  // Настройки пишутся по одному ключу: меняется только то, что изменилось.
  static const List<String> _allSettingKeys = [
    'themeMode',
    'notAiUi',
    'uiPlatform',
    'shortenNumbers',
    'showShareButton',
    'stackedStats',
    'cardStyle',
    'showTitleProgress',
    'titleDetailsStyle',
    'hideBottomBar',
    'showWebChapters',
    'disableAnimations',
    'sortByStatus',
    'showBookmarks',
    'cardTitleOneLine',
    'showStatsDivider',
    'simpleUi',
    'tabStyle',
    'capsuleRaised',
    'underlineRaised',
    'adCardStyle',
    'bookmarkPosition',
    'enableAdaptationStart',
    'enableHybrid',
    'enableRating',
    'ratingScale',
    'statsMode',
    'fixLibraryTitle',
    'bigCards',
    'bigHeader',
    'bigStatus',
    'breakdownStyle',
    'formatDetailStyle',
    'formatCompactHideIcons',
    'formatCompactBoxIcons',
    'formatCompactHideCount',
    'formatCompactBoxCount',
    'formatCompactMergePrint',
    'formatCompactPrintNames',
    'breakdownShowPercent',
    'wrapBackButton',
    'showStatusLabel',
    'enableSearch',
    'alignFilters',
    'fabGlow',
    'enableVN',
    'enableAudio',
    'showAudioStats',
    'foldSettings',
    'enableTotalWords',
    'showRowChevron',
    'showAnalyticsChevron',
    'hideOngoingTag',
    'showDropReason',
    'showTitleReviews',
    'showReviewCount',
    'showReviewCovers',
    'enableEditorReviewAndDrop',
    'showReviewsHeader',
    'enableTitleDetails',
    'enableGoals',
    'simpleAddScreen',
    'showTitleHeader',
    'onboardingDone',
    'goals',
    'genreChartOrder',
    'libraryMode',
    'showWatchTime',
    'showSeasonInCard',
    'adStatsMode',
    'enableFabExtras',
    'tierIndependent',
    'centerAppBarTitle',
    'swapHeaderButtons',
    'showAdaptModeButton',
    'bigLibraryTitle',
    'libTitleBook',
    'libTitleAdapt',
    'enableGenres',
    'hideGenreChartCounts',
    'knownGenres',
    'tierBooks',
    'tierAdapt',
    'tierStandalone',
    'tierStandalonePool',
    'tierCovers',
    'accentValue',
    'cPlannedValue',
    'cReadingValue',
    'cPausedValue',
    'cCompletedValue',
    'cDroppedValue',
    'tagSeriesValue',
    'tagWebValue',
    'tagSingleValue',
    'tagHybridValue',
    'tagOngoingValue',
    'tagVNValue',
    'tagAudioValue',
    'formatSeriesValue',
    'formatWebValue',
    'formatSingleValue',
    'formatOtherValue',
    'customColors',
    'statsSections',
    'simplifiedSections',
    'compactListTitle',
    'mergeTitlePickers',
  ];

  static const List<String> _colorKeys = [
    'accentValue',
    'cPlannedValue',
    'cReadingValue',
    'cPausedValue',
    'cCompletedValue',
    'cDroppedValue',
    'tagSeriesValue',
    'tagWebValue',
    'tagSingleValue',
    'tagHybridValue',
    'tagOngoingValue',
    'tagVNValue',
    'tagAudioValue',
    'formatSeriesValue',
    'formatWebValue',
    'formatSingleValue',
    'formatOtherValue',
  ];

  static const List<String> _tierKeys = [
    'tierBooks',
    'tierAdapt',
    'tierStandalone',
    'tierStandalonePool',
    'tierCovers',
  ];

  Object _settingValue(String key) => switch (key) {
    'themeMode' => themeMode,
    'notAiUi' => notAiUi,
    'uiPlatform' => uiPlatform,
    'shortenNumbers' => shortenNumbers,
    'showShareButton' => showShareButton,
    'stackedStats' => stackedStats,
    'cardStyle' => cardStyle,
    'showTitleProgress' => showTitleProgress,
    'titleDetailsStyle' => titleDetailsStyle,
    'compactListTitle' => compactListTitle,
    'mergeTitlePickers' => mergeTitlePickers,
    'hideBottomBar' => hideBottomBar,
    'showWebChapters' => showWebChapters,
    'disableAnimations' => disableAnimations,
    'sortByStatus' => sortByStatus,
    'showBookmarks' => showBookmarks,
    'cardTitleOneLine' => cardTitleOneLine,
    'showStatsDivider' => showStatsDivider,
    'simpleUi' => simpleUi,
    'tabStyle' => tabStyle,
    'capsuleRaised' => capsuleRaised,
    'underlineRaised' => underlineRaised,
    'adCardStyle' => adCardStyle,
    'bookmarkPosition' => bookmarkPosition,
    'enableAdaptationStart' => enableAdaptationStart,
    'enableHybrid' => enableHybrid,
    'enableRating' => enableRating,
    'ratingScale' => ratingScale,
    'statsMode' => statsMode,
    'fixLibraryTitle' => fixLibraryTitle,
    'bigCards' => bigCards,
    'bigHeader' => bigHeader,
    'bigStatus' => bigStatus,
    'breakdownStyle' => breakdownStyle,
    'formatDetailStyle' => formatDetailStyle,
    'formatCompactHideIcons' => formatCompactHideIcons,
    'formatCompactBoxIcons' => formatCompactBoxIcons,
    'formatCompactHideCount' => formatCompactHideCount,
    'formatCompactBoxCount' => formatCompactBoxCount,
    'formatCompactMergePrint' => formatCompactMergePrint,
    'formatCompactPrintNames' => formatCompactPrintNames,
    'breakdownShowPercent' => breakdownShowPercent,
    'wrapBackButton' => wrapBackButton,
    'showStatusLabel' => showStatusLabel,
    'enableSearch' => enableSearch,
    'alignFilters' => alignFilters,
    'fabGlow' => fabGlow,
    'enableVN' => enableVN,
    'enableAudio' => enableAudio,
    'showAudioStats' => showAudioStats,
    'foldSettings' => foldSettings,
    'enableTotalWords' => enableTotalWords,
    'showRowChevron' => showRowChevron,
    'showAnalyticsChevron' => showAnalyticsChevron,
    'hideOngoingTag' => hideOngoingTag,
    'showDropReason' => showDropReason,
    'showTitleReviews' => showTitleReviews,
    'showReviewCount' => showReviewCount,
    'showReviewCovers' => showReviewCovers,
    'enableEditorReviewAndDrop' => enableEditorReviewAndDrop,
    'showReviewsHeader' => showReviewsHeader,
    'enableTitleDetails' => enableTitleDetails,
    'enableGoals' => enableGoals,
    'simpleAddScreen' => simpleAddScreen,
    'showTitleHeader' => showTitleHeader,
    'onboardingDone' => onboardingDone,
    'goals' => jsonEncode(goals),
    'genreChartOrder' => jsonEncode(genreChartOrder),
    'libraryMode' => libraryMode,
    'showWatchTime' => showWatchTime,
    'showSeasonInCard' => showSeasonInCard,
    'adStatsMode' => adStatsMode,
    'enableFabExtras' => enableFabExtras,
    'tierIndependent' => tierIndependent,
    'centerAppBarTitle' => centerAppBarTitle,
    'swapHeaderButtons' => swapHeaderButtons,
    'showAdaptModeButton' => showAdaptModeButton,
    'bigLibraryTitle' => bigLibraryTitle,
    'libTitleBook' => libTitleBook,
    'libTitleAdapt' => libTitleAdapt,
    'enableGenres' => enableGenres,
    'hideGenreChartCounts' => hideGenreChartCounts,
    'knownGenres' => jsonEncode(knownGenres),
    'tierBooks' => jsonEncode(tierBooks.map((e) => e.toJson()).toList()),
    'tierAdapt' => jsonEncode(tierAdapt.map((e) => e.toJson()).toList()),
    'tierStandalone' => jsonEncode(
      tierStandalone.map((e) => e.toJson()).toList(),
    ),
    'tierStandalonePool' => jsonEncode(
      tierStandalonePool.map((e) => e.toJson()).toList(),
    ),
    'tierCovers' => jsonEncode(tierCovers),
    'accentValue' => accentValue,
    'cPlannedValue' => cPlannedValue,
    'cReadingValue' => cReadingValue,
    'cPausedValue' => cPausedValue,
    'cCompletedValue' => cCompletedValue,
    'cDroppedValue' => cDroppedValue,
    'tagSeriesValue' => tagSeriesValue,
    'tagWebValue' => tagWebValue,
    'tagSingleValue' => tagSingleValue,
    'tagHybridValue' => tagHybridValue,
    'tagOngoingValue' => tagOngoingValue,
    'tagVNValue' => tagVNValue,
    'tagAudioValue' => tagAudioValue,
    'formatSeriesValue' => formatSeriesValue,
    'formatWebValue' => formatWebValue,
    'formatSingleValue' => formatSingleValue,
    'formatOtherValue' => formatOtherValue,
    'customColors' => jsonEncode(customColors),
    'statsSections' => jsonEncode(statsSections),
    'simplifiedSections' => jsonEncode(simplifiedSections),
    _ => throw ArgumentError('Unknown setting key: $key'),
  };

  // Настройки записываются последовательно: быстрые переключения и импорт
  // настроек не должны перетирать друг друга завершившимися не по порядку задачами.
  Future<void> _settingsSaveChain = Future<void>.value();

  Future<void> _writeSettingKeys(Iterable<String> keys) {
    // Снимаем значения в момент вызова, а не после ожидания предыдущей записи.
    final snapshot = <String, Object>{
      for (final key in keys) key: _settingValue(key),
    };

    _settingsSaveChain = _settingsSaveChain
        .then((_) async {
          final p = await SharedPreferences.getInstance();
          for (final entry in snapshot.entries) {
            final key = entry.key;
            final value = entry.value;
            if (_tierKeys.contains(key)) {
              if (value is String) _db?.setKv(key, value);
              continue;
            }
            if (value is bool) {
              await p.setBool(key, value);
            } else if (value is int) {
              await p.setInt(key, value);
            } else if (value is String) {
              await p.setString(key, value);
            }
          }
        })
        .catchError((Object error, StackTrace stack) {
          debugPrint('settings save failed: $error\n$stack');
          _showGlobalSnack(
            'Не удалось сохранить настройки. Попробуйте ещё раз.',
          );
        });
    return _settingsSaveChain;
  }

  Future<void> _saveSetting(String key) => _writeSettingKeys([key]);
  Future<void> _saveSettingKeys(Iterable<String> keys) =>
      _writeSettingKeys(keys);
  Future<void> _saveAllSettings() => _writeSettingKeys(_allSettingKeys);

  // Книги и экранизации: пишется только изменённая строка, с debounce.
  static const Duration _saveDebounce = Duration(milliseconds: 20);
  LibraryDb? _db;
  Timer? _saveTimer;
  Future<void> _saveChain = Future.value();
  final Set<String> _dirtyBooks = {}, _deletedBooks = {};
  final Set<String> _dirtyAds = {}, _deletedAds = {};
  final Map<String, int> _newBookPos = {}, _newAdPos = {};
  int _bookFront = 0, _adFront = 0;
  bool _fullRewrite = false;

  bool get _hasPending =>
      _fullRewrite ||
      _dirtyBooks.isNotEmpty ||
      _deletedBooks.isNotEmpty ||
      _dirtyAds.isNotEmpty ||
      _deletedAds.isNotEmpty;

  void _scheduleSave() {
    _saveTimer?.cancel();
    _saveTimer = Timer(_saveDebounce, () {
      _flushLibrary();
    });
  }

  void _touchBook(String id, {bool isNew = false}) {
    if (isNew) _newBookPos[id] = --_bookFront;
    _deletedBooks.remove(id);
    _dirtyBooks.add(id);
    _scheduleSave();
  }

  void _dropBook(String id) {
    _dirtyBooks.remove(id);
    _newBookPos.remove(id);
    _deletedBooks.add(id);
    _scheduleSave();
  }

  void _touchAd(String id, {bool isNew = false}) {
    if (isNew) _newAdPos[id] = --_adFront;
    _deletedAds.remove(id);
    _dirtyAds.add(id);
    _scheduleSave();
  }

  void _dropAd(String id) {
    _dirtyAds.remove(id);
    _newAdPos.remove(id);
    _deletedAds.add(id);
    _scheduleSave();
  }

  /// Немедленная запись (импорт, сворачивание приложения).
  Future<void> flushPendingSave() {
    _saveTimer?.cancel();
    _saveTimer = null;
    return _flushLibrary();
  }

  Future<void> _saveNow() => flushPendingSave();

  int _saveFailures = 0;
  DateTime? _lastSaveErrorShown;
  Timer? _retryTimer;

  Future<void> _flushLibrary() {
    if (!_hasPending) return _saveChain;
    final db = _db;
    final full = _fullRewrite;
    _fullRewrite = false;

    var allBooks = const <Book>[];
    var allAds = const <Adaptation>[];
    final upB = <(String, int, String)>[];
    final upA = <(String, int, String)>[];
    final delB = _deletedBooks.toList();
    final delA = _deletedAds.toList();

    if (db != null && full) {
      allBooks = List<Book>.of(books);
      allAds = List<Adaptation>.of(adaptations);
    } else if (db != null) {
      if (_dirtyBooks.isNotEmpty) {
        final byId = {for (final b in books) b.id: b};
        for (final id in _dirtyBooks) {
          final b = byId[id];
          if (b != null) {
            upB.add((id, _newBookPos[id] ?? 0, jsonEncode(b.toJson())));
          }
        }
      }
      if (_dirtyAds.isNotEmpty) {
        final byId = {for (final a in adaptations) a.id: a};
        for (final id in _dirtyAds) {
          final a = byId[id];
          if (a != null) {
            upA.add((id, _newAdPos[id] ?? 0, jsonEncode(a.toJson())));
          }
        }
      }
    }
    _dirtyBooks.clear();
    _deletedBooks.clear();
    _dirtyAds.clear();
    _deletedAds.clear();
    _newBookPos.clear();
    _newAdPos.clear();

    if (db == null) return _saveChain; // хранилище недоступно, писать некуда

    _saveChain = _saveChain.then((_) async {
      try {
        if (full) {
          final eb = await compute(_encodeEachBook, allBooks);
          final ea = await compute(_encodeEachAdaptation, allAds);
          db.replaceBoth(
            books: [
              for (var i = 0; i < allBooks.length; i++) [allBooks[i].id, eb[i]],
            ],
            ads: [
              for (var i = 0; i < allAds.length; i++) [allAds[i].id, ea[i]],
            ],
          );
          _bookFront = 0;
          _adFront = 0;
        } else {
          db.apply(LibraryDb.tBooks, upB, delB);
          db.apply(LibraryDb.tAds, upA, delA);
        }
        _saveFailures = 0;
      } catch (e) {
        // Возвращаем операции в очередь, чтобы ничего не потерять.
        if (full) {
          _fullRewrite = true;
        } else {
          for (final u in upB) {
            _dirtyBooks.add(u.$1);
            if (u.$2 != 0) _newBookPos.putIfAbsent(u.$1, () => u.$2);
          }
          for (final u in upA) {
            _dirtyAds.add(u.$1);
            if (u.$2 != 0) _newAdPos.putIfAbsent(u.$1, () => u.$2);
          }
          _deletedBooks.addAll(delB);
          _deletedAds.addAll(delA);
        }
        _reportSaveError(e);
      }
    });
    return _saveChain;
  }

  void _reportSaveError(Object e) {
    _saveFailures++;
    debugPrint('save failed ($_saveFailures): $e');
    final now = DateTime.now();
    final last = _lastSaveErrorShown;
    if (last == null || now.difference(last).inSeconds >= 10) {
      _lastSaveErrorShown = now;
      _showGlobalSnack(
        _saveFailures < 5
            ? 'Не удалось сохранить изменения, пробую ещё раз…'
            : 'Изменения не сохраняются: $e',
      );
    }
    if (_saveFailures < 5) {
      _retryTimer?.cancel();
      _retryTimer = Timer(const Duration(seconds: 5), () {
        _flushLibrary();
      });
    }
  }

  bool _lifecycleHooked = false;
  void _hookLifecycle() {
    if (_lifecycleHooked) return;
    _lifecycleHooked = true;
    WidgetsBinding.instance.addObserver(_SaveFlusher(this));
  }

  Map<String, dynamic> settingsToJson() => {
    'themeMode': themeMode,
    'notAiUi': notAiUi,
    'uiPlatform': uiPlatform,
    'shortenNumbers': shortenNumbers,
    'showShareButton': showShareButton,
    'stackedStats': stackedStats,
    'cardStyle': cardStyle,
    'showTitleProgress': showTitleProgress,
    'titleDetailsStyle': titleDetailsStyle,
    'hideBottomBar': hideBottomBar,
    'showWebChapters': showWebChapters,
    'disableAnimations': disableAnimations,
    'sortByStatus': sortByStatus,
    'showBookmarks': showBookmarks,
    'cardTitleOneLine': cardTitleOneLine,
    'showStatsDivider': showStatsDivider,
    'simpleUi': simpleUi,
    'tabStyle': tabStyle,
    'capsuleRaised': capsuleRaised,
    'underlineRaised': underlineRaised,
    'adCardStyle': adCardStyle,
    'bookmarkPosition': bookmarkPosition,
    'enableAdaptationStart': enableAdaptationStart,
    'enableHybrid': enableHybrid,
    'enableRating': enableRating,
    'ratingScale': ratingScale,
    'statsMode': statsMode,
    'fixLibraryTitle': fixLibraryTitle,
    'bigCards': bigCards,
    'bigHeader': bigHeader,
    'bigStatus': bigStatus,
    'breakdownStyle': breakdownStyle,
    'formatDetailStyle': formatDetailStyle,
    'formatCompactHideIcons': formatCompactHideIcons,
    'formatCompactBoxIcons': formatCompactBoxIcons,
    'formatCompactHideCount': formatCompactHideCount,
    'formatCompactBoxCount': formatCompactBoxCount,
    'formatCompactMergePrint': formatCompactMergePrint,
    'formatCompactPrintNames': formatCompactPrintNames,
    'breakdownShowPercent': breakdownShowPercent,
    'wrapBackButton': wrapBackButton,
    'showStatusLabel': showStatusLabel,
    'enableSearch': enableSearch,
    'alignFilters': alignFilters,
    'fabGlow': fabGlow,
    'enableVN': enableVN,
    'enableAudio': enableAudio,
    'showAudioStats': showAudioStats,
    'enableTotalWords': enableTotalWords,
    'showRowChevron': showRowChevron,
    'showAnalyticsChevron': showAnalyticsChevron,
    'hideOngoingTag': hideOngoingTag,
    'showDropReason': showDropReason,
    'showTitleReviews': showTitleReviews,
    'showReviewCount': showReviewCount,
    'showReviewCovers': showReviewCovers,
    'enableEditorReviewAndDrop': enableEditorReviewAndDrop,
    'showReviewsHeader': showReviewsHeader,
    'enableTitleDetails': enableTitleDetails,
    'enableGoals': enableGoals,
    'goals': goals,
    'simpleAddScreen': simpleAddScreen,
    'showTitleHeader': showTitleHeader,
    'genreChartOrder': genreChartOrder,
    'libraryMode': libraryMode,
    'showWatchTime': showWatchTime,
    'showSeasonInCard': showSeasonInCard,
    'adStatsMode': adStatsMode,
    'enableFabExtras': enableFabExtras,
    'tierIndependent': tierIndependent,
    'centerAppBarTitle': centerAppBarTitle,
    'swapHeaderButtons': swapHeaderButtons,
    'showAdaptModeButton': showAdaptModeButton,
    'bigLibraryTitle': bigLibraryTitle,
    'libTitleBook': libTitleBook,
    'libTitleAdapt': libTitleAdapt,
    'enableGenres': enableGenres,
    'hideGenreChartCounts': hideGenreChartCounts,
    'knownGenres': knownGenres,
    'accentValue': accentValue,
    'cPlannedValue': cPlannedValue,
    'cReadingValue': cReadingValue,
    'cPausedValue': cPausedValue,
    'cCompletedValue': cCompletedValue,
    'cDroppedValue': cDroppedValue,
    'tagSeriesValue': tagSeriesValue,
    'tagWebValue': tagWebValue,
    'tagSingleValue': tagSingleValue,
    'tagHybridValue': tagHybridValue,
    'tagOngoingValue': tagOngoingValue,
    'tagVNValue': tagVNValue,
    'tagAudioValue': tagAudioValue,
    'formatSeriesValue': formatSeriesValue,
    'formatWebValue': formatWebValue,
    'formatSingleValue': formatSingleValue,
    'formatOtherValue': formatOtherValue,
    'foldSettings': foldSettings,
    'customColors': customColors,
    'statsSections': statsSections,
    'simplifiedSections': simplifiedSections,
    'compactListTitle': compactListTitle,
    'mergeTitlePickers': mergeTitlePickers,
  };

  void applySettings(Map<String, dynamic> j) {
    themeMode = j['themeMode'] as int? ?? themeMode;
    notAiUi = j['notAiUi'] as bool? ?? notAiUi;
    uiPlatform = j['uiPlatform'] as int? ?? uiPlatform;
    shortenNumbers = j['shortenNumbers'] as bool? ?? shortenNumbers;
    showShareButton = j['showShareButton'] as bool? ?? showShareButton;
    stackedStats = j['stackedStats'] as bool? ?? stackedStats;
    cardStyle = j['cardStyle'] as int? ?? cardStyle;
    showTitleProgress = j['showTitleProgress'] as bool? ?? showTitleProgress;
    titleDetailsStyle = j['titleDetailsStyle'] as int? ?? titleDetailsStyle;
    hideBottomBar = j['hideBottomBar'] as bool? ?? hideBottomBar;
    showWebChapters = j['showWebChapters'] as bool? ?? showWebChapters;
    disableAnimations = j['disableAnimations'] as bool? ?? disableAnimations;
    sortByStatus = j['sortByStatus'] as bool? ?? sortByStatus;
    showBookmarks = j['showBookmarks'] as bool? ?? showBookmarks;
    cardTitleOneLine = j['cardTitleOneLine'] as bool? ?? cardTitleOneLine;
    showStatsDivider = j['showStatsDivider'] as bool? ?? showStatsDivider;
    simpleUi = (j['simpleUi'] ?? j['newUi']) as bool? ?? simpleUi;
    tabStyle = j['tabStyle'] as int? ?? tabStyle;
    capsuleRaised = j['capsuleRaised'] as bool? ?? capsuleRaised;
    underlineRaised = j['underlineRaised'] as bool? ?? underlineRaised;
    adCardStyle = (j['adCardStyle'] as int? ?? adCardStyle).clamp(0, 2).toInt();
    bookmarkPosition = j['bookmarkPosition'] as int? ?? bookmarkPosition;
    enableAdaptationStart =
        j['enableAdaptationStart'] as bool? ?? enableAdaptationStart;
    enableHybrid = j['enableHybrid'] as bool? ?? enableHybrid;
    enableRating = j['enableRating'] as bool? ?? enableRating;
    ratingScale = j['ratingScale'] as int? ?? ratingScale;
    statsMode = j['statsMode'] as int? ?? statsMode;
    fixLibraryTitle = j['fixLibraryTitle'] as bool? ?? fixLibraryTitle;
    bigHeader = j['bigHeader'] as bool? ?? bigHeader;
    bigCards = j['bigCards'] as bool? ?? bigCards;
    bigStatus = j['bigStatus'] as bool? ?? bigStatus;
    breakdownStyle = (j['breakdownStyle'] as int? ?? breakdownStyle)
        .clamp(0, 9)
        .toInt();
    formatDetailStyle = (j['formatDetailStyle'] as int? ?? formatDetailStyle)
        .clamp(0, 2)
        .toInt();
    breakdownShowPercent =
        j['breakdownShowPercent'] as bool? ?? breakdownShowPercent;
    formatCompactHideIcons =
        j['formatCompactHideIcons'] as bool? ?? formatCompactHideIcons;
    formatCompactBoxIcons =
        j['formatCompactBoxIcons'] as bool? ?? formatCompactBoxIcons;
    formatCompactHideCount =
        j['formatCompactHideCount'] as bool? ?? formatCompactHideCount;
    formatCompactBoxCount =
        j['formatCompactBoxCount'] as bool? ?? formatCompactBoxCount;
    formatCompactMergePrint =
        j['formatCompactMergePrint'] as bool? ?? formatCompactMergePrint;
    formatCompactPrintNames =
        j['formatCompactPrintNames'] as bool? ?? formatCompactPrintNames;
    if (formatCompactPrintNames) formatCompactMergePrint = false;
    wrapBackButton = j['wrapBackButton'] as bool? ?? wrapBackButton;
    showStatusLabel = j['showStatusLabel'] as bool? ?? showStatusLabel;
    enableSearch = j['enableSearch'] as bool? ?? enableSearch;
    alignFilters = j['alignFilters'] as bool? ?? alignFilters;
    fabGlow = j['fabGlow'] as bool? ?? fabGlow;
    enableVN = j['enableVN'] as bool? ?? enableVN;
    enableAudio = j['enableAudio'] as bool? ?? enableAudio;
    showAudioStats = j['showAudioStats'] as bool? ?? showAudioStats;
    foldSettings = j['foldSettings'] as bool? ?? foldSettings;
    enableTotalWords = j['enableTotalWords'] as bool? ?? enableTotalWords;
    showRowChevron = j['showRowChevron'] as bool? ?? showRowChevron;
    showAnalyticsChevron =
        j['showAnalyticsChevron'] as bool? ?? showAnalyticsChevron;
    hideOngoingTag = j['hideOngoingTag'] as bool? ?? hideOngoingTag;
    showDropReason = j['showDropReason'] as bool? ?? showDropReason;
    showTitleReviews = j['showTitleReviews'] as bool? ?? showTitleReviews;
    showReviewCount = j['showReviewCount'] as bool? ?? showReviewCount;
    showReviewCovers = j['showReviewCovers'] as bool? ?? showReviewCovers;
    enableEditorReviewAndDrop =
        j['enableEditorReviewAndDrop'] as bool? ?? enableEditorReviewAndDrop;
    showReviewsHeader = j['showReviewsHeader'] as bool? ?? showReviewsHeader;
    enableTitleDetails = j['enableTitleDetails'] as bool? ?? enableTitleDetails;
    enableGoals = j['enableGoals'] as bool? ?? enableGoals;
    showTitleHeader = j['showTitleHeader'] as bool? ?? showTitleHeader;
    // simpleAddScreen намеренно не импортируется: старые бэкапы
    // содержат прежнее значение по умолчанию (true).
    goals =
        (j['goals'] as Map?)?.map(
          (k, v) => MapEntry(k.toString(), (v as num).toInt()),
        ) ??
        goals;
    genreChartOrder =
        (j['genreChartOrder'] as List?)?.map((e) => e.toString()).toList() ??
        genreChartOrder;
    libraryMode = j['libraryMode'] as int? ?? libraryMode;
    showWatchTime = j['showWatchTime'] as bool? ?? showWatchTime;
    showSeasonInCard = j['showSeasonInCard'] as bool? ?? showSeasonInCard;
    adStatsMode = j['adStatsMode'] as int? ?? adStatsMode;
    enableFabExtras = j['enableFabExtras'] as bool? ?? enableFabExtras;
    tierIndependent = j['tierIndependent'] as bool? ?? tierIndependent;
    centerAppBarTitle = j['centerAppBarTitle'] as bool? ?? centerAppBarTitle;
    swapHeaderButtons = j['swapHeaderButtons'] as bool? ?? swapHeaderButtons;
    showAdaptModeButton =
        j['showAdaptModeButton'] as bool? ?? showAdaptModeButton;
    bigLibraryTitle = j['bigLibraryTitle'] as bool? ?? bigLibraryTitle;
    libTitleBook = j['libTitleBook'] as String? ?? libTitleBook;
    libTitleAdapt = j['libTitleAdapt'] as String? ?? libTitleAdapt;
    enableGenres = j['enableGenres'] as bool? ?? enableGenres;
    hideGenreChartCounts =
        j['hideGenreChartCounts'] as bool? ?? hideGenreChartCounts;
    knownGenres =
        (j['knownGenres'] as List?)?.map((e) => e.toString()).toList() ??
        knownGenres;
    accentValue = j['accentValue'] as int? ?? accentValue;
    cPlannedValue = j['cPlannedValue'] as int? ?? cPlannedValue;
    cReadingValue = j['cReadingValue'] as int? ?? cReadingValue;
    cPausedValue = j['cPausedValue'] as int? ?? cPausedValue;
    cCompletedValue = j['cCompletedValue'] as int? ?? cCompletedValue;
    cDroppedValue = j['cDroppedValue'] as int? ?? cDroppedValue;
    tagSeriesValue = j['tagSeriesValue'] as int? ?? tagSeriesValue;
    tagWebValue = j['tagWebValue'] as int? ?? tagWebValue;
    tagSingleValue = j['tagSingleValue'] as int? ?? tagSingleValue;
    tagHybridValue = j['tagHybridValue'] as int? ?? tagHybridValue;
    tagOngoingValue = j['tagOngoingValue'] as int? ?? tagOngoingValue;
    tagVNValue = j['tagVNValue'] as int? ?? tagVNValue;
    tagAudioValue = j['tagAudioValue'] as int? ?? tagAudioValue;
    formatSeriesValue = j['formatSeriesValue'] as int? ?? tagSeriesValue;
    formatWebValue = j['formatWebValue'] as int? ?? formatWebValue;
    formatSingleValue = j['formatSingleValue'] as int? ?? formatSingleValue;
    formatOtherValue = j['formatOtherValue'] as int? ?? formatOtherValue;
    customColors =
        (j['customColors'] as List?)?.map((e) => (e as num).toInt()).toList() ??
        customColors;
    statsSections =
        (j['statsSections'] as List?)?.map((e) => e as String).toList() ??
        statsSections;
    simplifiedSections =
        (j['simplifiedSections'] as List?)?.map((e) => e as String).toList() ??
        simplifiedSections;
    compactListTitle = j['compactListTitle'] as bool? ?? compactListTitle;
    mergeTitlePickers = j['mergeTitlePickers'] as bool? ?? mergeTitlePickers;
    themeMode = themeMode.clamp(0, 2).toInt();
    uiPlatform = uiPlatform.clamp(0, 1).toInt();
    cardStyle = cardStyle.clamp(0, 24).toInt();
    tabStyle = tabStyle.clamp(0, 2).toInt();
    titleDetailsStyle = titleDetailsStyle.clamp(0, 4).toInt();
    bookmarkPosition = bookmarkPosition.clamp(0, 1).toInt();
    libraryMode = libraryMode.clamp(0, 1).toInt();
    adStatsMode = adStatsMode.clamp(0, 1).toInt();
    if (ratingScale != 5 && ratingScale != 10) ratingScale = 10;
    if (!const [0, 1, 2, 3].contains(statsMode)) statsMode = 0;
    _saveAllSettings();
    notifyListeners();
  }

  /// Сброс всех настроек и цветов к значениям по умолчанию.
  /// Библиотека (тайтлы, экранизации) и список жанров не затрагиваются.
  void resetAllSettings() {
    final defaults = AppState().settingsToJson();
    defaults['knownGenres'] = List<String>.of(knownGenres);
    applySettings(defaults);
  }

  void toggleNotAiUi(bool v) {
    notAiUi = v;
    _saveSetting('notAiUi');
    _themeCache = null;
    notifyListeners();
  }

  void toggleShortenNumbers(bool v) {
    shortenNumbers = v;
    _saveSetting('shortenNumbers');
    notifyListeners();
  }

  void toggleShareButton(bool v) {
    showShareButton = v;
    _saveSetting('showShareButton');
    notifyListeners();
  }

  void toggleStackedStats(bool v) {
    stackedStats = v;
    _saveSetting('stackedStats');
    notifyListeners();
  }

  void toggleShowTitleProgress(bool v) {
    showTitleProgress = v;
    _saveSetting('showTitleProgress');
    notifyListeners();
  }

  void setTitleDetailsStyle(int v) {
    titleDetailsStyle = v.clamp(0, 4).toInt();
    _saveSetting('titleDetailsStyle');
    notifyListeners();
  }

  void setCardStyle(int v) {
    cardStyle = v;
    _saveSetting('cardStyle');
    notifyListeners();
  }

  void toggleSortByStatus(bool v) {
    sortByStatus = v;
    _saveSetting('sortByStatus');
    notifyListeners();
  }

  void toggleHideBottomBar(bool v) {
    hideBottomBar = v;
    _saveSetting('hideBottomBar');
    notifyListeners();
  }

  void toggleShowWebChapters(bool v) {
    showWebChapters = v;
    _saveSetting('showWebChapters');
    notifyListeners();
  }

  void toggleDisableAnimations(bool v) {
    disableAnimations = v;
    _saveSetting('disableAnimations');
    notifyListeners();
  }

  /// Максимум строк названия во всех карточках (1 или 2).
  int get cardTitleLines => cardTitleOneLine ? 1 : 2;

  void toggleSimpleUi(bool v) {
    simpleUi = v;
    _saveSetting('simpleUi');
    notifyListeners();
  }

  void setAdCardStyle(int v) {
    adCardStyle = v.clamp(0, 2).toInt();
    _saveSetting('adCardStyle');
    notifyListeners();
  }

  void toggleUnderlineRaised(bool v) {
    underlineRaised = v;
    _saveSetting('underlineRaised');
    notifyListeners();
  }

  void toggleCapsuleRaised(bool v) {
    capsuleRaised = v;
    _saveSetting('capsuleRaised');
    notifyListeners();
  }

  void setTabStyle(int v) {
    tabStyle = v.clamp(0, 2).toInt();
    _saveSetting('tabStyle');
    notifyListeners();
  }

  void toggleShowStatsDivider(bool v) {
    showStatsDivider = v;
    _saveSetting('showStatsDivider');
    notifyListeners();
  }

  void toggleCardTitleOneLine(bool v) {
    cardTitleOneLine = v;
    _saveSetting('cardTitleOneLine');
    notifyListeners();
  }

  void toggleShowBookmarks(bool v) {
    showBookmarks = v;
    _saveSetting('showBookmarks');
    notifyListeners();
  }

  void setBookmarkPosition(int pos) {
    bookmarkPosition = pos;
    _saveSetting('bookmarkPosition');
    notifyListeners();
  }

  void toggleAdaptationStart(bool v) {
    enableAdaptationStart = v;
    _saveSetting('enableAdaptationStart');
    notifyListeners();
  }

  void toggleSimpleAddScreen(bool v) {
    simpleAddScreen = v;
    _saveSetting('simpleAddScreen');
    notifyListeners();
  }

  void toggleEnableHybrid(bool v) {
    enableHybrid = v;
    _saveSetting('enableHybrid');
    notifyListeners();
  }

  void toggleEnableRating(bool v) {
    enableRating = v;
    _saveSetting('enableRating');
    notifyListeners();
  }

  void setRatingScale(int v) {
    ratingScale = v;
    _saveSetting('ratingScale');
    notifyListeners();
  }

  void setStatsMode(int v) {
    statsMode = v;
    _saveSetting('statsMode');
    notifyListeners();
  }

  void toggleFixLibraryTitle(bool v) {
    fixLibraryTitle = v;
    _saveSetting('fixLibraryTitle');
    notifyListeners();
  }

  /// Множители размера: шапка, карточки и статус настраиваются отдельно.
  double get headerScale => bigHeader ? 1.15 : 1.0;
  double get cardScale => bigCards ? 1.15 : 1.0;
  double get statusScale => bigStatus ? 1.3 : 1.0;

  void toggleBigHeader(bool v) {
    bigHeader = v;
    _saveSetting('bigHeader');
    notifyListeners();
  }

  void toggleBigCards(bool v) {
    bigCards = v;
    _saveSetting('bigCards');
    notifyListeners();
  }

  void toggleBigStatus(bool v) {
    bigStatus = v;
    _saveSetting('bigStatus');
    notifyListeners();
  }

  void toggleBreakdownShowPercent(bool v) {
    breakdownShowPercent = v;
    _saveSetting('breakdownShowPercent');
    notifyListeners();
  }

  void toggleFormatCompactHideCount(bool v) {
    formatCompactHideCount = v;
    _saveSetting('formatCompactHideCount');
    notifyListeners();
  }

  void toggleFormatCompactMergePrint(bool v) {
    formatCompactMergePrint = v;
    _saveSetting('formatCompactMergePrint');
    if (v && formatCompactPrintNames) {
      formatCompactPrintNames = false; // режимы взаимоисключающие
      _saveSetting('formatCompactPrintNames');
    }
    notifyListeners();
  }

  void toggleFormatCompactPrintNames(bool v) {
    formatCompactPrintNames = v;
    _saveSetting('formatCompactPrintNames');
    if (v && formatCompactMergePrint) {
      formatCompactMergePrint = false; // режимы взаимоисключающие
      _saveSetting('formatCompactMergePrint');
    }
    notifyListeners();
  }

  void toggleFormatCompactBoxCount(bool v) {
    formatCompactBoxCount = v;
    _saveSetting('formatCompactBoxCount');
    notifyListeners();
  }

  void toggleFormatCompactBoxIcons(bool v) {
    formatCompactBoxIcons = v;
    _saveSetting('formatCompactBoxIcons');
    notifyListeners();
  }

  void toggleFormatCompactHideIcons(bool v) {
    formatCompactHideIcons = v;
    _saveSetting('formatCompactHideIcons');
    notifyListeners();
  }

  void setFormatDetailStyle(int v) {
    formatDetailStyle = v.clamp(0, 2).toInt();
    _saveSetting('formatDetailStyle');
    notifyListeners();
  }

  void setBreakdownStyle(int v) {
    breakdownStyle = v.clamp(0, 9).toInt();
    _saveSetting('breakdownStyle');
    notifyListeners();
  }

  void toggleWrapBackButton(bool v) {
    wrapBackButton = v;
    _saveSetting('wrapBackButton');
    notifyListeners();
  }

  void toggleShowStatusLabel(bool v) {
    showStatusLabel = v;
    _saveSetting('showStatusLabel');
    notifyListeners();
  }

  void toggleEnableSearch(bool v) {
    enableSearch = v;
    _saveSetting('enableSearch');
    notifyListeners();
  }

  void toggleAlignFilters(bool v) {
    alignFilters = v;
    _saveSetting('alignFilters');
    notifyListeners();
  }

  void toggleFabGlow(bool v) {
    fabGlow = v;
    _saveSetting('fabGlow');
    notifyListeners();
  }

  void toggleEnableVN(bool v) {
    enableVN = v;
    _saveSetting('enableVN');
    if (!v && statsMode == 3) {
      statsMode = 1; // «Серии + веб»: без VN режим 3 теряет смысл
      _saveSetting('statsMode');
    }
    notifyListeners();
  }

  void toggleEnableAudio(bool v) {
    enableAudio = v;
    _saveSetting('enableAudio');
    notifyListeners();
  }

  void toggleShowAudioStats(bool v) {
    showAudioStats = v;
    _saveSetting('showAudioStats');
    notifyListeners();
  }

  void toggleFoldSettings(bool v) {
    foldSettings = v;
    _saveSetting('foldSettings');
    notifyListeners();
  }

  void toggleEnableTotalWords(bool v) {
    enableTotalWords = v;
    _saveSetting('enableTotalWords');
    notifyListeners();
  }

  void toggleShowAnalyticsChevron(bool v) {
    showAnalyticsChevron = v;
    _saveSetting('showAnalyticsChevron');
    notifyListeners();
  }

  void toggleShowRowChevron(bool v) {
    showRowChevron = v;
    _saveSetting('showRowChevron');
    notifyListeners();
  }

  void toggleHideOngoingTag(bool v) {
    hideOngoingTag = v;
    _saveSetting('hideOngoingTag');
    notifyListeners();
  }

  void toggleShowTitleReviews(bool v) {
    showTitleReviews = v;
    _saveSetting('showTitleReviews');
    notifyListeners();
  }

  void toggleShowDropReason(bool v) {
    showDropReason = v;
    _saveSetting('showDropReason');
    notifyListeners();
  }

  void toggleShowReviewCount(bool v) {
    showReviewCount = v;
    _saveSetting('showReviewCount');
    notifyListeners();
  }

  void toggleShowReviewCovers(bool v) {
    showReviewCovers = v;
    _saveSetting('showReviewCovers');
    notifyListeners();
  }

  void toggleEnableEditorReviewAndDrop(bool v) {
    enableEditorReviewAndDrop = v;
    _saveSetting('enableEditorReviewAndDrop');
    notifyListeners();
  }

  void toggleReviewsHeader(bool v) {
    showReviewsHeader = v;
    _saveSetting('showReviewsHeader');
    notifyListeners();
  }

  void toggleTitleDetails(bool v) {
    enableTitleDetails = v;
    _saveSetting('enableTitleDetails');
    notifyListeners();
  }

  void toggleEnableGoals(bool v) {
    enableGoals = v;
    _saveSetting('enableGoals');
    notifyListeners();
  }

  void toggleShowTitleHeader(bool v) {
    showTitleHeader = v;
    _saveSetting('showTitleHeader');
    notifyListeners();
  }

  /// Применяет выбор из мастера первого запуска и закрывает его.
  void finishOnboarding({
    required Map<String, bool> features,
    Map<String, int> newGoals = const {},
  }) {
    enableTitleDetails = features['titleDetails'] ?? enableTitleDetails;
    showBookmarks = features['bookmarks'] ?? showBookmarks;
    enableRating = features['rating'] ?? enableRating;
    enableSearch = features['search'] ?? enableSearch;
    enableGenres = features['genres'] ?? enableGenres;
    enableHybrid = features['hybrid'] ?? enableHybrid;
    enableVN = features['vn'] ?? enableVN;
    enableAudio = features['audio'] ?? enableAudio;
    enableTotalWords = features['totalWords'] ?? enableTotalWords;
    enableAdaptationStart = features['adaptStart'] ?? enableAdaptationStart;
    enableGoals = features['goals'] ?? enableGoals;
    if (newGoals.isNotEmpty) {
      goals = Map<String, int>.from(newGoals);
      enableGoals = true; // поставил цели — раздел «Цели» нужен
    }
    onboardingDone = true;
    _saveSettingKeys(const [
      'enableTitleDetails',
      'showBookmarks',
      'enableRating',
      'enableSearch',
      'enableGenres',
      'enableHybrid',
      'enableVN',
      'enableAudio',
      'enableTotalWords',
      'enableAdaptationStart',
      'enableGoals',
      'goals',
      'onboardingDone',
    ]);
    notifyListeners();
  }

  void setGoals(Map<String, int> g) {
    goals = g;
    _saveSetting('goals');
    notifyListeners();
  }

  void setGenreChartOrder(List<String> v) {
    genreChartOrder = v;
    _saveSetting('genreChartOrder');
    notifyListeners();
  }

  void toggleFabExtras(bool v) {
    enableFabExtras = v;
    _saveSetting('enableFabExtras');
    notifyListeners();
  }

  void toggleTierIndependent(bool v) {
    tierIndependent = v;
    _saveSetting('tierIndependent');
    notifyListeners();
  }

  void toggleCenterAppBarTitle(bool v) {
    centerAppBarTitle = v;
    _saveSetting('centerAppBarTitle');
    notifyListeners();
  }

  /// Разнесение кнопок шапки возможно только при заголовке по центру.
  bool get canSwapHeaderButtons => isIOS || centerAppBarTitle;

  /// Фактическое состояние: сохранённый выбор + заголовок по центру.
  bool get swapHeaderButtonsActive =>
      swapHeaderButtons && canSwapHeaderButtons && showAdaptModeButton;

  /// Какие кнопки показаны в шапке библиотеки: «Экранизации» и/или «Поделиться».
  void setHeaderButtons({required bool adapt, required bool share}) {
    showAdaptModeButton = adapt;
    showShareButton = share;
    _saveSetting('showAdaptModeButton');
    _saveSetting('showShareButton');
    // без кнопки вернуться из режима «Экранизации» было бы нечем
    if (!adapt && libraryMode != 0) {
      libraryMode = 0;
      _saveSetting('libraryMode');
    }
    notifyListeners();
  }

  void toggleSwapHeaderButtons(bool v) {
    swapHeaderButtons = v;
    _saveSetting('swapHeaderButtons');
    notifyListeners();
  }

  void toggleEnableGenres(bool v) {
    enableGenres = v;
    _saveSetting('enableGenres');
    notifyListeners();
  }

  void toggleHideGenreChartCounts(bool v) {
    hideGenreChartCounts = v;
    _saveSetting('hideGenreChartCounts');
    notifyListeners();
  }

  void setStatsSections(List<String> v) {
    statsSections = v;
    _saveSetting('statsSections');
    notifyListeners();
  }

  void setSimplifiedSections(List<String> v) {
    simplifiedSections = v;
    _saveSetting('simplifiedSections');
    notifyListeners();
  }

  void toggleMergeTitlePickers(bool v) {
    mergeTitlePickers = v;
    _saveSetting('mergeTitlePickers');
    notifyListeners();
  }

  void toggleCompactListTitle(bool v) {
    compactListTitle = v;
    _saveSetting('compactListTitle');
    notifyListeners();
  }

  void changeTheme(int m) {
    themeMode = m;
    _saveSetting('themeMode');
    notifyListeners();
  }

  void setUiPlatform(int v) {
    uiPlatform = v;
    _saveSetting('uiPlatform');
    notifyListeners();
  }

  void setLibraryMode(int v) {
    libraryMode = v;
    _saveSetting('libraryMode');
    notifyListeners();
  }

  void toggleShowWatchTime(bool v) {
    showWatchTime = v;
    _saveSetting('showWatchTime');
    notifyListeners();
  }

  void toggleShowSeasonInCard(bool v) {
    showSeasonInCard = v;
    _saveSetting('showSeasonInCard');
    notifyListeners();
  }

  void setAdStatsMode(int v) {
    adStatsMode = v;
    _saveSetting('adStatsMode');
    notifyListeners();
  }

  List<TierRow> get activeTierRows => tierIndependent
      ? tierStandalone
      : (libraryMode == 1 ? tierAdapt : tierBooks);

  void setTierRows(List<TierRow> rows) {
    if (tierIndependent)
      tierStandalone = rows;
    else if (libraryMode == 1)
      tierAdapt = rows;
    else
      tierBooks = rows;
    _saveSetting(
      tierIndependent
          ? 'tierStandalone'
          : (libraryMode == 1 ? 'tierAdapt' : 'tierBooks'),
    );
    notifyListeners();
  }

  void saveTierRows() {
    _saveSettingKeys(_tierKeys);
    notifyListeners();
  }

  void setTierCover(String sourceId, {String? url, String? path}) {
    tierCovers[sourceId] = {'u': url, 'p': path};
    _saveSetting('tierCovers');
    notifyListeners();
  }

  void clearTierCover(String sourceId) {
    tierCovers.remove(sourceId);
    _saveSetting('tierCovers');
    notifyListeners();
  }

  void addBook(Book b) {
    books.insert(0, b);
    _registerGenres(b.genres);
    _recomputeMetrics();
    _touchBook(b.id, isNew: true);
    notifyListeners();
  }

  void updateBook(Book b) {
    final i = books.indexWhere((x) => x.id == b.id);
    if (i != -1) {
      books[i] = b;
      _registerGenres(b.genres);
      _recomputeMetrics();
      _touchBook(b.id);
      notifyListeners();
    }
  }

  void deleteBook(String id) {
    books.removeWhere((b) => b.id == id);
    _recomputeMetrics();
    _dropBook(id);
    notifyListeners();
  }

  void _registerGenres(List<String> gs) {
    var changed = false;
    for (final raw in gs) {
      final g = raw.trim();
      if (g.isEmpty) continue;
      final exists = knownGenres.any((k) => k.toLowerCase() == g.toLowerCase());
      if (!exists) {
        knownGenres.add(g);
        changed = true;
      }
    }
    if (changed) _saveSetting('knownGenres');
  }

  void addAdaptation(Adaptation a) {
    adaptations.insert(0, a);
    _registerGenres(a.genres);
    _recomputeMetrics();
    _touchAd(a.id, isNew: true);
    notifyListeners();
  }

  void updateAdaptation(Adaptation a) {
    final i = adaptations.indexWhere((x) => x.id == a.id);
    if (i != -1) {
      adaptations[i] = a;
      _registerGenres(a.genres);
      _recomputeMetrics();
      _touchAd(a.id);
      notifyListeners();
    }
  }

  void deleteAdaptation(String id) {
    adaptations.removeWhere((a) => a.id == id);
    _recomputeMetrics();
    _dropAd(id);
    notifyListeners();
  }

  Future<void> importData(
    List<Book> importedBooks,
    List<Adaptation> importedAd, {
    bool merge = false,
  }) async {
    if (merge) {
      final byId = {for (final b in books) b.id: b};
      for (final b in importedBooks) {
        byId[b.id] = b;
      }
      books = byId.values.toList();
      final aById = {for (final a in adaptations) a.id: a};
      for (final a in importedAd) {
        aById[a.id] = a;
      }
      adaptations = aById.values.toList();
    } else {
      books = importedBooks;
      adaptations = importedAd;
    }
    _recomputeMetrics();
    _fullRewrite = true;
    await _saveNow();
    notifyListeners();
  }

  void saveTabIndex(int i) {
    savedTabIndex = i;
    SharedPreferences.getInstance().then(
      (p) => p.setInt('savedTabIndex', savedTabIndex),
    );
  }
}

class _SaveFlusher with WidgetsBindingObserver {
  _SaveFlusher(this._state);
  final AppState _state;

  @override
  void didChangeAppLifecycleState(AppLifecycleState s) {
    if (s == AppLifecycleState.paused ||
        s == AppLifecycleState.inactive ||
        s == AppLifecycleState.detached ||
        s == AppLifecycleState.hidden) {
      _state.flushPendingSave();
    }
  }
}

List<String> _encodeEachBook(List<Book> books) => [
  for (final b in books) jsonEncode(b.toJson()),
];
List<String> _encodeEachAdaptation(List<Adaptation> ad) => [
  for (final a in ad) jsonEncode(a.toJson()),
];

List<Book> _parseBooksIsolate(List<String> raw) {
  final out = <Book>[];
  for (final j in raw) {
    try {
      out.add(Book.fromJson(jsonDecode(j) as Map<String, dynamic>));
    } catch (_) {}
  }
  return out;
}

List<Adaptation> _parseAdaptationsIsolate(List<String> raw) {
  final out = <Adaptation>[];
  for (final j in raw) {
    try {
      out.add(Adaptation.fromJson(jsonDecode(j) as Map<String, dynamic>));
    } catch (_) {}
  }
  return out;
}

String _encodeBackupJson(List<Object> d) =>
    const JsonEncoder.withIndent('  ').convert({
      'version': 3,
      'books': [for (final b in d[0] as List) (b as Book).toJson()],
      'adaptations': [for (final a in d[1] as List) (a as Adaptation).toJson()],
    });

/// Разбор файла бэкапа (в фоновом потоке). Возвращает [books, adaptations].
List<Object> _parseBackupBytes(Uint8List bytes) {
  final decoded = jsonDecode(utf8.decode(bytes));
  final books = <Book>[];
  final ads = <Adaptation>[];
  if (decoded is List) {
    for (final e in decoded) {
      try {
        if (e is Map<String, dynamic>) books.add(Book.fromJson(e));
      } catch (_) {}
    }
  } else if (decoded is Map<String, dynamic>) {
    for (final e in (decoded['books'] as List? ?? [])) {
      try {
        if (e is Map<String, dynamic>) books.add(Book.fromJson(e));
      } catch (_) {}
    }
    for (final e in (decoded['adaptations'] as List? ?? [])) {
      try {
        if (e is Map<String, dynamic>) ads.add(Adaptation.fromJson(e));
      } catch (_) {}
    }
    for (final f in (decoded['franchises'] as List? ?? [])) {
      if (f is Map<String, dynamic> && f['adaptations'] is List) {
        for (final e in f['adaptations'] as List) {
          try {
            if (e is Map<String, dynamic>) ads.add(Adaptation.fromJson(e));
          } catch (_) {}
        }
      }
    }
  }
  return [books, ads];
}

List<TierRow> decodeTierRows(String? raw) {
  if (raw == null) return [];
  try {
    final d = jsonDecode(raw);
    if (d is List) {
      return d
          .map(
            (e) => e is Map
                ? TierRow.fromJson(Map<String, dynamic>.from(e))
                : null,
          )
          .whereType<TierRow>()
          .toList();
    }
  } catch (_) {}
  return [];
}

final appState = AppState();

final GlobalKey<ScaffoldMessengerState> _messengerKey =
    GlobalKey<ScaffoldMessengerState>();

void _showGlobalSnack(String text) {
  _messengerKey.currentState?.showSnackBar(
    SnackBar(content: Text(text), duration: const Duration(seconds: 6)),
  );
}

// ══════════════════════════════════════════════════════════
// ФОРМАТИРОВАНИЕ ЧИСЕЛ
// ══════════════════════════════════════════════════════════
final _groupingRegExp = RegExp(r'(\d{1,3})(?=(\d{3})+(?!\d))');
String fmtNum(int n) {
  if (appState.shortenNumbers) {
    if (n >= 1000000) return '${(n / 1000000).toStringAsFixed(1)}M';
    if (n >= 1000) return '${(n / 1000).toStringAsFixed(0)}K';
  }
  return n.toString().replaceAllMapped(_groupingRegExp, (m) => '${m[1]} ');
}

// ══════════════════════════════════════════════════════════
// МОДЕЛИ ДАННЫХ
// ══════════════════════════════════════════════════════════
enum BookStatus { planned, reading, paused, completed, dropped }

extension BookStatusX on BookStatus {
  String get label => switch (this) {
    BookStatus.planned => 'В планах',
    BookStatus.reading => 'Читаю',
    BookStatus.paused => 'На паузе',
    BookStatus.completed => 'Завершено',
    BookStatus.dropped => 'Брошено',
  };
  String get labelAdapt => switch (this) {
    BookStatus.planned => 'В планах',
    BookStatus.reading => 'Смотрю',
    BookStatus.paused => 'На паузе',
    BookStatus.completed => 'Просмотрено',
    BookStatus.dropped => 'Брошено',
  };
  Color get color => appState.statusColor(this);
  int get sortPriority => switch (this) {
    BookStatus.planned => 0,
    BookStatus.reading => 1,
    BookStatus.paused => 2,
    BookStatus.dropped => 2,
    BookStatus.completed => 3,
  };
}

class Book {
  String id, title;
  BookStatus status;
  bool isSeries, isWeb, isSingle, countVolumes, isOngoing, useDetailedVolumes;
  bool useDetailedChapters; // веб: расчёт слов по каждой главе
  bool isVN;
  bool
  isAudio; // прослушано (аудио): учитываются только тома, слова не вводятся
  int? words, volumes, totalVolumesInSeries;
  int? webChapters, totalWebChapters;
  int? endingsRead, endingsTotal;
  int? totalWordsInBook;
  Color coverColor;
  String? coverUrl, localImagePath;
  List<Map<String, dynamic>> volumeEntries;
  List<Map<String, dynamic>> chapterEntries; // {'c': номер главы, 'w': слов}
  String? currentBookmark;
  bool isHybridFormat;
  int? hybridWebChapters;
  int? hybridTotalWebChapters;
  int? rating;
  int? startVolume;
  int? startChapter;
  List<String> genres;
  List<Review> reviews;
  String? dropReason;
  bool showInReviews;
  String? author, description;

  Book({
    required this.id,
    required this.title,
    required this.status,
    this.isSeries = false,
    this.isWeb = false,
    this.isSingle = false,
    this.countVolumes = true,
    this.words = 0,
    this.volumes = 0,
    this.totalVolumesInSeries,
    this.isOngoing = false,
    this.isVN = false,
    this.isAudio = false,
    this.endingsRead,
    this.endingsTotal,
    this.totalWordsInBook,
    this.coverColor = Colors.blueGrey,
    this.coverUrl,
    this.localImagePath,
    this.useDetailedVolumes = false,
    this.useDetailedChapters = false,
    this.webChapters,
    this.totalWebChapters,
    List<Map<String, dynamic>>? volumeEntries,
    List<Map<String, dynamic>>? chapterEntries,
    this.currentBookmark,
    this.isHybridFormat = false,
    this.hybridWebChapters,
    this.hybridTotalWebChapters,
    this.rating,
    this.startVolume,
    this.startChapter,
    List<String>? genres,
    List<Review>? reviews,
    this.dropReason,
    this.showInReviews = false,
    this.author,
    this.description,
  }) : volumeEntries = volumeEntries ?? [],
       chapterEntries = chapterEntries ?? [],
       genres = genres ?? [],
       reviews = reviews ?? [];

  int get effectiveWords {
    if (isAudio) return 0;
    if (useDetailedVolumes && !isWeb) {
      return volumeEntries.fold(
        0,
        (s, e) => s + ((e['w'] as num?)?.toInt() ?? 0),
      );
    }
    if (useDetailedChapters && isWeb) {
      return chapterEntries.fold(
        0,
        (s, e) => s + ((e['w'] as num?)?.toInt() ?? 0),
      );
    }
    return words ?? 0;
  }

  int get effectiveVolumes =>
      (useDetailedVolumes && !isAudio) ? volumeEntries.length : (volumes ?? 0);

  String volumeLabel() {
    if (!countVolumes && !isHybridFormat) return '';
    final v = effectiveVolumes;
    if (isOngoing) return '$v/? т.';
    if (totalVolumesInSeries != null) return '$v/$totalVolumesInSeries т.';
    return '$v т.';
  }

  String chapterLabel() {
    int c = 0;
    int? tot;
    if (isHybridFormat) {
      c = hybridWebChapters ?? 0;
      tot = hybridTotalWebChapters;
    } else {
      c = webChapters ?? 0;
      tot = totalWebChapters;
    }
    if (tot != null) return '$c/$tot гл.';
    return '$c гл.';
  }

  String endingsLabel() {
    final r = endingsRead ?? 0;
    if (endingsTotal != null) return '$r/$endingsTotal кон.';
    return '$r кон.';
  }

  String getRatingDisplay(int scale) {
    if (rating == null) return '';
    if (scale == 5) {
      final val = (rating! / 2).round();
      return '$val/5 ★';
    }
    return '$rating/10 ★';
  }

  Map<String, dynamic> toJson() => {
    'id': id,
    'title': title,
    'status': status.index,
    'isSeries': isSeries,
    'isWeb': isWeb,
    'isSingle': isSingle,
    'countVolumes': countVolumes,
    'words': words ?? 0,
    'volumes': volumes ?? 0,
    'totalVolumesInSeries': totalVolumesInSeries,
    'isOngoing': isOngoing,
    'isVN': isVN,
    'isAudio': isAudio,
    'endingsRead': endingsRead,
    'endingsTotal': endingsTotal,
    'totalWordsInBook': totalWordsInBook,
    'coverColor': coverColor.value,
    'coverUrl': coverUrl,
    'localImagePath': localImagePath,
    'useDetailedVolumes': useDetailedVolumes,
    'volumeEntries': volumeEntries,
    'useDetailedChapters': useDetailedChapters,
    'chapterEntries': chapterEntries,
    'webChapters': webChapters,
    'totalWebChapters': totalWebChapters,
    'currentBookmark': currentBookmark,
    'isHybridFormat': isHybridFormat,
    'hybridWebChapters': hybridWebChapters,
    'hybridTotalWebChapters': hybridTotalWebChapters,
    'rating': rating,
    'startVolume': startVolume,
    'startChapter': startChapter,
    'genres': genres,
    'reviews': reviews.map((r) => r.toJson()).toList(),
    'dropReason': dropReason,
    'showInReviews': showInReviews,
    'author': author,
    'description': description,
  };

  factory Book.fromJson(Map<String, dynamic> j) {
    List<Map<String, dynamic>> entries = [];
    final rawEntries = j['volumeEntries'];
    if (rawEntries is List) {
      for (final e in rawEntries) {
        if (e is Map) {
          final m = Map<String, dynamic>.from(e);
          entries.add({
            'v': (m['v'] as num?)?.toDouble() ?? 0.0,
            'w': (m['w'] as num?)?.toInt() ?? 0,
          });
        }
      }
    }
    final chEntries = <Map<String, dynamic>>[];
    final rawCh = j['chapterEntries'];
    if (rawCh is List) {
      for (final e in rawCh) {
        if (e is Map) {
          final m = Map<String, dynamic>.from(e);
          chEntries.add({
            'c': (m['c'] as num?)?.toDouble() ?? 0.0,
            'w': (m['w'] as num?)?.toInt() ?? 0,
          });
        }
      }
    }
    final statusIdx = (j['status'] as num?)?.toInt() ?? 0;
    final status = (statusIdx >= 0 && statusIdx < BookStatus.values.length)
        ? BookStatus.values[statusIdx]
        : BookStatus.planned;
    return Book(
      id: j['id']?.toString() ?? '',
      title: j['title']?.toString() ?? '',
      status: status,
      isSeries: j['isSeries'] as bool? ?? false,
      isWeb: j['isWeb'] as bool? ?? false,
      isSingle: j['isSingle'] as bool? ?? false,
      countVolumes: j['countVolumes'] as bool? ?? true,
      words: (j['words'] as num?)?.toInt() ?? 0,
      volumes: (j['volumes'] as num?)?.toInt() ?? 0,
      totalVolumesInSeries: (j['totalVolumesInSeries'] as num?)?.toInt(),
      isOngoing: j['isOngoing'] as bool? ?? false,
      isVN: j['isVN'] as bool? ?? false,
      isAudio: j['isAudio'] as bool? ?? false,
      endingsRead: (j['endingsRead'] as num?)?.toInt(),
      endingsTotal: (j['endingsTotal'] as num?)?.toInt(),
      totalWordsInBook: (j['totalWordsInBook'] as num?)?.toInt(),
      coverColor: Color(
        (j['coverColor'] as num?)?.toInt() ?? Colors.blueGrey.value,
      ),
      coverUrl: j['coverUrl'] as String?,
      localImagePath: j['localImagePath'] as String?,
      useDetailedVolumes: j['useDetailedVolumes'] as bool? ?? false,
      volumeEntries: entries,
      useDetailedChapters: j['useDetailedChapters'] as bool? ?? false,
      chapterEntries: chEntries,
      webChapters: (j['webChapters'] as num?)?.toInt(),
      totalWebChapters: (j['totalWebChapters'] as num?)?.toInt(),
      currentBookmark: j['currentBookmark'] as String?,
      isHybridFormat: j['isHybridFormat'] as bool? ?? false,
      hybridWebChapters: (j['hybridWebChapters'] as num?)?.toInt(),
      hybridTotalWebChapters: (j['hybridTotalWebChapters'] as num?)?.toInt(),
      rating: (j['rating'] as num?)?.toInt(),
      startVolume: (j['startVolume'] as num?)?.toInt(),
      startChapter: (j['startChapter'] as num?)?.toInt(),
      genres: (j['genres'] as List?)?.map((e) => e.toString()).toList() ?? [],
      reviews:
          (j['reviews'] as List?)
              ?.map(
                (e) => e is Map
                    ? Review.fromJson(Map<String, dynamic>.from(e))
                    : null,
              )
              .whereType<Review>()
              .toList() ??
          [],
      dropReason: j['dropReason'] as String?,
      showInReviews: j['showInReviews'] as bool? ?? false,
      author: j['author'] as String?,
      description: j['description'] as String?,
    );
  }
}

// ══════════════════════════════════════════════════════════
// ЭКРАНИЗАЦИИ
// ══════════════════════════════════════════════════════════
class AnimeSeason {
  int number, total, watched;
  int? episodeMin;
  List<int?> epMins;

  AnimeSeason({
    required this.number,
    required this.total,
    this.watched = 0,
    this.episodeMin,
    List<int?>? epMins,
  }) : epMins = epMins ?? [];

  int epMinFor(int i) =>
      (i < epMins.length ? epMins[i] : null) ?? episodeMin ?? 0;

  int get watchedMin {
    var sum = 0;
    for (var i = 0; i < watched; i++) {
      sum += epMinFor(i);
    }
    return sum;
  }

  Map<String, dynamic> toJson() => {
    'n': number,
    't': total,
    'w': watched,
    'm': episodeMin,
    if (epMins.isNotEmpty) 'em': epMins,
  };

  factory AnimeSeason.fromJson(Map<String, dynamic> j) => AnimeSeason(
    number: (j['n'] as num?)?.toInt() ?? 1,
    total: (j['t'] as num?)?.toInt() ?? 0,
    watched: (j['w'] as num?)?.toInt() ?? 0,
    episodeMin: (j['m'] as num?)?.toInt(),
    epMins: (j['em'] as List?)?.map((e) => (e as num?)?.toInt()).toList(),
  );
}

class Adaptation {
  String id, title;
  BookStatus status;
  bool isMovie;
  List<AnimeSeason> seasons;
  String? currentBookmark;
  int? rating;
  List<String> genres;
  List<Review> reviews;
  String? dropReason;
  bool showInReviews;

  Adaptation({
    required this.id,
    required this.title,
    this.status = BookStatus.planned,
    this.isMovie = false,
    List<AnimeSeason>? seasons,
    this.currentBookmark,
    this.rating,
    List<String>? genres,
    List<Review>? reviews,
    this.dropReason,
    this.showInReviews = false,
  }) : seasons = seasons ?? [],
       genres = genres ?? [],
       reviews = reviews ?? [];

  int get watchedEpisodes => seasons.fold(0, (s, e) => s + e.watched);
  int get totalEpisodes => seasons.fold(0, (s, e) => s + e.total);
  int get watchedMinutes => seasons.fold(0, (s, e) => s + e.watchedMin);
  int get fullSeasons =>
      seasons.where((e) => e.total > 0 && e.watched >= e.total).length;
  int get totalMovies => isMovie ? seasons.length : 0;
  int get watchedMovies =>
      isMovie ? seasons.where((e) => e.watched > 0).length : 0;

  Map<String, dynamic> toJson() => {
    'id': id,
    'title': title,
    'status': status.index,
    'mv': isMovie,
    'seasons': seasons.map((s) => s.toJson()).toList(),
    'bm': currentBookmark,
    'r': rating,
    'genres': genres,
    'rv': reviews.map((r) => r.toJson()).toList(),
    'dr': dropReason,
    'showInReviews': showInReviews,
  };

  factory Adaptation.fromJson(Map<String, dynamic> j) {
    final idx = (j['status'] as num?)?.toInt() ?? 0;
    return Adaptation(
      id: j['id']?.toString() ?? '',
      title: j['title']?.toString() ?? '',
      status: (idx >= 0 && idx < BookStatus.values.length)
          ? BookStatus.values[idx]
          : BookStatus.planned,
      isMovie: j['mv'] as bool? ?? false,
      seasons:
          (j['seasons'] as List?)
              ?.map(
                (e) => e is Map
                    ? AnimeSeason.fromJson(Map<String, dynamic>.from(e))
                    : null,
              )
              .whereType<AnimeSeason>()
              .toList() ??
          [],
      currentBookmark: j['bm'] as String?,
      rating: (j['r'] as num?)?.toInt(),
      genres: (j['genres'] as List?)?.map((e) => e.toString()).toList() ?? [],
      reviews:
          (j['rv'] as List?)
              ?.map(
                (e) => e is Map
                    ? Review.fromJson(Map<String, dynamic>.from(e))
                    : null,
              )
              .whereType<Review>()
              .toList() ??
          [],
      dropReason: j['dr'] as String?,
      showInReviews: j['showInReviews'] as bool? ?? false,
    );
  }
}

String fmtDuration(int min) {
  if (min <= 0) return '0 мин';
  final h = min ~/ 60, m = min % 60;
  if (h == 0) return '$m мин';
  if (m == 0) return '$h ч';
  return '$h ч $m мин';
}

String pluralRu(int n, String one, String few, String many) {
  final m10 = n % 10, m100 = n % 100;
  if (m10 == 1 && m100 != 11) return one;
  if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return few;
  return many;
}

String fmtSeasons(int n) => '$n ${pluralRu(n, 'сезон', 'сезона', 'сезонов')}';
String fmtEpisodes(int n) => '$n ${pluralRu(n, 'серия', 'серии', 'серий')}';
String fmtMovies(int n) => '$n ${pluralRu(n, 'фильм', 'фильма', 'фильмов')}';

// ══════════════════════════════════════════════════════════
// ОТЗЫВЫ — МОДЕЛЬ
// ══════════════════════════════════════════════════════════
String _reviewId() =>
    'r${DateTime.now().microsecondsSinceEpoch}${math.Random().nextInt(9999)}';

class Review {
  String id;
  String kind; // volume | chapters | season | movie | overall
  int? from;
  int? to;
  String text;
  int createdAt;

  Review({
    required this.id,
    required this.kind,
    this.from,
    this.to,
    required this.text,
    int? createdAt,
  }) : createdAt = createdAt ?? DateTime.now().millisecondsSinceEpoch;

  String get label => switch (kind) {
    'volume' => 'Том $from',
    'chapters' =>
      (to == null || to == from) ? 'Глава $from' : 'Главы $from–$to',
    'season' => 'Сезон $from',
    'movie' => 'Фильм $from',
    _ => 'Общее впечатление',
  };

  Map<String, dynamic> toJson() => {
    'id': id,
    'k': kind,
    'f': from,
    't': to,
    'x': text,
    'd': createdAt,
  };

  factory Review.fromJson(Map<String, dynamic> j) => Review(
    id: j['id']?.toString() ?? _reviewId(),
    kind: j['k']?.toString() ?? 'overall',
    from: (j['f'] as num?)?.toInt(),
    to: (j['t'] as num?)?.toInt(),
    text: j['x']?.toString() ?? '',
    createdAt: (j['d'] as num?)?.toInt(),
  );
}

String fmtReviewDate(int ms) {
  final d = DateTime.fromMillisecondsSinceEpoch(ms);
  const months = [
    'янв',
    'фев',
    'мар',
    'апр',
    'мая',
    'июн',
    'июл',
    'авг',
    'сен',
    'окт',
    'ноя',
    'дек',
  ];
  return '${d.day} ${months[d.month - 1]} ${d.year}';
}

// ══════════════════════════════════════════════════════════
// ТИР-ЛИСТ — МОДЕЛИ
// ══════════════════════════════════════════════════════════
String _tierId() =>
    '${DateTime.now().microsecondsSinceEpoch}${math.Random().nextInt(9999)}';

class TierItem {
  String id;
  String? sourceId;
  String title;
  String? coverUrl;
  String? localImagePath;
  int placeholderColor;

  TierItem({
    required this.id,
    this.sourceId,
    required this.title,
    this.coverUrl,
    this.localImagePath,
    this.placeholderColor = 0xFF3A3A3C,
  });

  Map<String, dynamic> toJson() => {
    'id': id,
    'src': sourceId,
    't': title,
    'u': coverUrl,
    'p': localImagePath,
    'c': placeholderColor,
  };

  factory TierItem.fromJson(Map<String, dynamic> j) => TierItem(
    id: j['id']?.toString() ?? '',
    sourceId: j['src'] as String?,
    title: j['t']?.toString() ?? '',
    coverUrl: j['u'] as String?,
    localImagePath: j['p'] as String?,
    placeholderColor: (j['c'] as num?)?.toInt() ?? 0xFF3A3A3C,
  );
}

class TierRow {
  String id;
  String label;
  int colorValue;
  int labelColorValue;
  List<TierItem> items;

  TierRow({
    required this.id,
    required this.label,
    required this.colorValue,
    this.labelColorValue = 0xFFFFFFFF,
    List<TierItem>? items,
  }) : items = items ?? [];

  Map<String, dynamic> toJson() => {
    'id': id,
    'l': label,
    'c': colorValue,
    'tc': labelColorValue,
    'i': items.map((e) => e.toJson()).toList(),
  };

  factory TierRow.fromJson(Map<String, dynamic> j) => TierRow(
    id: j['id']?.toString() ?? '',
    label: j['l']?.toString() ?? '',
    colorValue: (j['c'] as num?)?.toInt() ?? 0xFF60A5FA,
    labelColorValue: (j['tc'] as num?)?.toInt() ?? 0xFFFFFFFF,
    items:
        (j['i'] as List?)
            ?.map(
              (e) => e is Map
                  ? TierItem.fromJson(Map<String, dynamic>.from(e))
                  : null,
            )
            .whereType<TierItem>()
            .toList() ??
        [],
  );
}

enum TierPreset { classic, letters, numbers }

const _tierRainbow = [
  0xFFFF453A,
  0xFFFF9F0A,
  0xFFFFD60A,
  0xFF32D74B,
  0xFF0A84FF,
  0xFF8E8E93,
];

List<TierRow> buildTierPreset(TierPreset p) {
  switch (p) {
    case TierPreset.classic:
      return [
        TierRow(id: _tierId(), label: 'Peak', colorValue: 0xFFFF453A),
        TierRow(id: _tierId(), label: 'Mid', colorValue: 0xFFFF9F0A),
        TierRow(id: _tierId(), label: 'Weak', colorValue: 0xFF0A84FF),
        TierRow(id: _tierId(), label: 'Trash', colorValue: 0xFF8E8E93),
      ];
    case TierPreset.letters:
      const labels = ['S', 'A', 'B', 'C', 'D', 'F'];
      return [
        for (var i = 0; i < labels.length; i++)
          TierRow(id: _tierId(), label: labels[i], colorValue: _tierRainbow[i]),
      ];
    case TierPreset.numbers:
      return [
        for (var i = 10; i >= 1; i--)
          TierRow(
            id: _tierId(),
            label: '$i',
            colorValue: HSLColor.fromAHSL(
              1,
              (120 - (i - 1) * 12).toDouble(),
              0.72,
              0.45,
            ).toColor().value,
          ),
      ];
  }
}

// ══════════════════════════════════════════════════════════
// АДАПТИВНОСТЬ (телефон / планшет / десктоп / веб)
// ══════════════════════════════════════════════════════════
const kSheetMax = BoxConstraints(maxWidth: 520);

class _R {
  static double widthOf(BuildContext c) => MediaQuery.sizeOf(c).width;
  static bool isPhone(BuildContext c) => widthOf(c) < 600;
  static bool isDesktop(BuildContext c) => widthOf(c) >= 1000;
  static bool get isWeb => kIsWeb;

  static int cardColumns(BuildContext c) {
    final w = widthOf(c);
    if (w < 600) return 1;
    if (w < 900) return 2;
    if (w < 1250) return 3;
    return 4;
  }

  static double contentMax(BuildContext c) {
    final w = widthOf(c);
    if (w < 600) return double.infinity;
    if (w < 1000) return 760;
    return 980;
  }
}

/// Центрирует контент на широких экранах
/// Центрирует контент по горизонтали на широких экранах,
/// НЕ ломая вертикальное раскрытие PageView / ListView.
class _Constrain extends StatelessWidget {
  final Widget child;
  const _Constrain({required this.child});
  @override
  Widget build(BuildContext context) {
    final maxW = _R.contentMax(context);
    return LayoutBuilder(
      builder: (ctx, c) {
        final w = maxW.isInfinite ? c.maxWidth : math.min(c.maxWidth, maxW);
        return SizedBox(
          width: c.maxWidth,
          height: c.maxHeight,
          child: Align(
            alignment: Alignment.topCenter,
            child: SizedBox(width: w, height: c.maxHeight, child: child),
          ),
        );
      },
    );
  }
}

/// Скроллбар на десктопе и в браузере
class _ScrollArea extends StatelessWidget {
  final Widget child;
  const _ScrollArea({required this.child});
  @override
  Widget build(BuildContext context) => (_R.isDesktop(context) || _R.isWeb)
      ? Scrollbar(thickness: 8, child: child)
      : child;
}

/// Список карточек: 1 колонка на телефоне, сетка на планшете/десктопе
class _CardGrid extends StatelessWidget {
  final int count;
  final Widget Function(BuildContext, int) builder;
  const _CardGrid({required this.count, required this.builder});

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, cons) {
        // колонок столько, чтобы карточка была не уже ~340 px
        final cols = _R.isPhone(context)
            ? 1
            : (cons.maxWidth / 340).floor().clamp(1, 4);
        if (cols <= 1) {
          return ListView.builder(
            padding: const EdgeInsets.only(top: 4, bottom: 100),
            cacheExtent: 250,
            addAutomaticKeepAlives: false,
            itemCount: count,
            itemBuilder: builder,
          );
        }
        // у карточек уже есть собственные горизонтальные отступы (kP),
        // поэтому у сетки своих отступов по бокам нет
        final w = cons.maxWidth / cols;
        return SingleChildScrollView(
          padding: const EdgeInsets.only(top: 4, bottom: 100),
          child: Wrap(
            children: [
              for (var i = 0; i < count; i++)
                SizedBox(width: w, child: builder(context, i)),
            ],
          ),
        );
      },
    );
  }
}

// ══════════════════════════════════════════════════════════
// ЭКСПОРТ PNG (галерея на мобильных, скачивание в браузере)
// ══════════════════════════════════════════════════════════
Future<void> _exportPng(Uint8List bytes, String name) async {
  if (kIsWeb) {
    final file = File('${Directory.systemTemp.path}/$name.png');
    await file.writeAsBytes(bytes);
    await Share.shareXFiles([XFile(file.path)], text: 'ReadTracker');
  } else {
    await igs.ImageGallerySaverPlus.saveImage(bytes, name: name);
  }
}

String get _savedMsg =>
    kIsWeb ? 'Файл отправлен на скачивание' : 'Сохранено в галерею';

IconData _goalIcon(String k) => switch (k) {
  'words' => Icons.text_fields_rounded,
  'volumes' => Icons.layers_rounded,
  'web' => Icons.language_rounded,
  'series' => Icons.emoji_events_rounded,
  'vn' => Icons.videogame_asset_rounded,
  _ => Icons.outlined_flag_rounded,
};

// ══════════════════════════════════════════════════════════
// SCROLL BEHAVIOR
// ══════════════════════════════════════════════════════════
class _Bouncy extends ScrollBehavior {
  @override
  Widget buildOverscrollIndicator(
    BuildContext c,
    Widget child,
    ScrollableDetails d,
  ) => child;
  @override
  ScrollPhysics getScrollPhysics(BuildContext c) =>
      const BouncingScrollPhysics(parent: AlwaysScrollableScrollPhysics());
}

// ══════════════════════════════════════════════════════════
// ТОЧКА ВХОДА
// ══════════════════════════════════════════════════════════
void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await appState.load();
  if (appState.storageError != null) {
    runApp(const _StorageErrorApp());
  } else {
    runApp(const _App());
  }
}

class _StorageErrorApp extends StatefulWidget {
  const _StorageErrorApp();
  @override
  State<_StorageErrorApp> createState() => _StorageErrorAppState();
}

class _StorageErrorAppState extends State<_StorageErrorApp> {
  bool _busy = false;

  Future<void> _retry() async {
    setState(() => _busy = true);
    await appState.load();
    if (appState.storageError == null) {
      runApp(const _App());
    } else if (mounted) {
      setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) => MaterialApp(
    debugShowCheckedModeBanner: false,
    theme: ThemeData.dark(),
    home: Scaffold(
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 480),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.error_outline_rounded, size: 48),
                const SizedBox(height: 16),
                const Text(
                  'Не удалось открыть библиотеку',
                  textAlign: TextAlign.center,
                  style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
                ),
                const SizedBox(height: 8),
                const Text(
                  'Ваши данные не удалены. Приложение ничего не записывает, '
                  'пока хранилище недоступно.',
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: 12),
                SelectableText(
                  appState.storageError ?? '',
                  textAlign: TextAlign.center,
                  style: const TextStyle(fontSize: 12, color: Colors.grey),
                ),
                const SizedBox(height: 20),
                ElevatedButton(
                  onPressed: _busy ? null : _retry,
                  child: const Text('Повторить'),
                ),
              ],
            ),
          ),
        ),
      ),
    ),
  );
}

class _App extends StatelessWidget {
  const _App();
  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => MaterialApp(
      title: 'ReadTracker',
      scaffoldMessengerKey: _messengerKey,
      debugShowCheckedModeBanner: false,
      theme: _buildTheme(appState.themeMode),
      builder: (c, child) =>
          ScrollConfiguration(behavior: _Bouncy(), child: child!),
      home: appState.onboardingDone ? const _Nav() : const _OnboardingPage(),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// МАСТЕР ПЕРВОГО ЗАПУСКА: 1) функции  2) вид карточек  3) цели (можно пропустить)
// ══════════════════════════════════════════════════════════
class _OnboardingPage extends StatefulWidget {
  const _OnboardingPage();
  @override
  State<_OnboardingPage> createState() => _OnboardingPageState();
}

class _OnboardingPageState extends State<_OnboardingPage> {
  int _step = 0;

  static const List<(String, String, String)> _features = [
    (
      'titleDetails',
      'Экран тайтла по тапу',
      'Подробный просмотр карточки вместо сразу редактора',
    ),
    ('bookmarks', 'Закладки', 'Заметка «где остановился»'),
    ('goals', 'Цели', 'Прогресс по целям в аналитике'),
    ('rating', 'Оценка тайтлов', 'Звёздный рейтинг в карточке'),
    ('search', 'Поиск и фильтр', 'Строка поиска и фильтр над списком'),
    ('genres', 'Жанры', 'Поле жанров и диаграмма предпочтений'),
    ('hybrid', 'Гибрид LN+WN', 'Тома и веб-главы в одной карточке'),
    ('vn', 'Визуальные новеллы (VN)', 'Формат с учётом пройденных концовок'),
    ('audio', 'Аудио-тайтлы', 'Отметка «прослушано» — только тома'),
    ('totalWords', 'Всего слов в тайтле', 'Прогресс «прочитано / всего»'),
    (
      'adaptStart',
      'Старт после адаптации',
      'Метка тома/главы, с которых начали читать',
    ),
  ];

  late final Map<String, bool> _sel = {
    'titleDetails': appState.enableTitleDetails,
    'bookmarks': appState.showBookmarks,
    'goals': appState.enableGoals,
    'rating': appState.enableRating,
    'search': appState.enableSearch,
    'genres': appState.enableGenres,
    'hybrid': appState.enableHybrid,
    'vn': appState.enableVN,
    'audio': appState.enableAudio,
    'totalWords': appState.enableTotalWords,
    'adaptStart': appState.enableAdaptationStart,
  };

  late final Map<String, TextEditingController> _goalCtrls = {
    for (final k in AppState.goalLabels.keys)
      k: TextEditingController(text: appState.goals[k]?.toString() ?? ''),
  };

  @override
  void dispose() {
    for (final c in _goalCtrls.values) {
      c.dispose();
    }
    super.dispose();
  }

  void _finish({required bool withGoals}) {
    final map = <String, int>{};
    if (withGoals) {
      _goalCtrls.forEach((k, c) {
        final v = int.tryParse(c.text.trim());
        if (v != null && v > 0) map[k] = v;
      });
    }
    appState.finishOnboarding(features: _sel, newGoals: map);
  }

  Widget _indicator() => Row(
    children: [
      for (int i = 0; i < 3; i++) ...[
        Expanded(
          child: Container(
            height: 4,
            decoration: BoxDecoration(
              color: i <= _step
                  ? appState.accent
                  : Colors.grey.withOpacity(0.25),
              borderRadius: BorderRadius.circular(_uiRadius(2)),
            ),
          ),
        ),
        if (i < 2) const SizedBox(width: 6),
      ],
    ],
  );

  Widget _featuresStep() => ListView(
    key: const ValueKey('step-features'),
    padding: const EdgeInsets.fromLTRB(kP, kP, kP, kP),
    children: [
      Text(
        'Какие функции включить?',
        style: GoogleFonts.plusJakartaSans(
          fontSize: 22,
          fontWeight: FontWeight.w900,
          letterSpacing: -0.4,
        ),
      ),
      const SizedBox(height: 6),
      Text('Всё можно поменять позже в настройках.', style: _T.rowSub),
      const SizedBox(height: kPl),
      _CardGroup(
        children: [
          for (final f in _features)
            _SwitchRow(
              f.$2,
              _sel[f.$1] ?? false,
              f.$3,
              (v) => setState(() => _sel[f.$1] = v),
            ),
        ],
      ),
    ],
  );

  Widget _cardsStep() => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => ListView(
      key: const ValueKey('step-cards'),
      padding: const EdgeInsets.fromLTRB(kP, kP, kP, kP),
      children: [
        Text(
          'Какой вид карточек?',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 22,
            fontWeight: FontWeight.w900,
            letterSpacing: -0.4,
          ),
        ),
        const SizedBox(height: 6),
        Text('Всё можно поменять позже в настройках.', style: _T.rowSub),
        const SizedBox(height: kPl),
        _CardGroup(
          children: [
            for (final o in _cardStyles) _CardStyleTile(o.$1, o.$2, o.$3),
          ],
        ),
      ],
    ),
  );

  static const List<(int, String, String)> _cardStyles = [
    (0, 'Компактный', 'Цветная полоска и вся информация в две строки'),
    (
      12,
      'Две строки · обложка',
      'Мини-обложка слева, название и данные в две строки',
    ),
    (
      13,
      'Две строки · прогресс',
      'Точка статуса, процент и тонкая полоса прогресса',
    ),
    (14, 'Две строки · чипы', 'Название сверху, чипы статуса и формата ниже'),
    (1, 'С обложкой', 'Обложка слева, бейджи и метрики справа'),
    (2, 'Стандарт', 'Цветная шапка со статусом и форматом, ниже метрики'),
    (3, 'Развёрнутый', 'Крупный заголовок и прогресс-бар чтения'),
    (
      4,
      'Минимал',
      'Плоская строка без фона: точка статуса и тонкий разделитель',
    ),
    (5, 'Кольцо', 'Кольцо прогресса слева, чипы статуса и формата справа'),
    (9, 'Кольцо справа', 'Текст слева, кольцо прогресса справа'),
    (
      10,
      'Кольцо и обложка',
      'Круглая обложка в кольце прогресса, процент в чипе',
    ),
    (
      11,
      'Кольцо · простой фон',
      'Кольцо слева, фон карточки как у «Компактного»',
    ),
    (6, 'Тикет', 'Цветной штамп слева с оценкой, справа название и метрики'),
    (7, 'Градиент', 'Подсветка цветом статуса и полоска прогресса снизу'),
    (8, 'Цифры', 'Крупное число справа: слова, тома или концовки'),
    (15, 'Цифры · плитка', 'Число в цветной плитке справа'),
    (16, 'Цифры · полоса', 'Число справа и полоса прогресса по низу карточки'),
    (17, 'Корешок', 'Цветная полоса статуса вдоль карточки и метрики справа'),
    (18, 'Сегменты', 'Прогресс делением на 10 блоков и процент сверху'),
    (19, 'Мягкий градиент', 'Фон плавно переходит от цвета статуса'),
    (
      20,
      'Минимал · цифра',
      'Без фона: точка статуса, название и светлая цифра справа',
    ),
    (21, 'Минимал · полоска', 'Без фона: название и тонкая полоска прогресса'),
  ];

  Widget _goalsStep() => ListView(
    key: const ValueKey('step-goals'),
    padding: EdgeInsets.fromLTRB(
      kP,
      kP,
      kP,
      math.max(MediaQuery.viewInsetsOf(context).bottom, kP),
    ),
    children: [
      Text(
        'Поставьте цели',
        style: GoogleFonts.plusJakartaSans(
          fontSize: 22,
          fontWeight: FontWeight.w900,
          letterSpacing: -0.4,
        ),
      ),
      const SizedBox(height: 6),
      Text(
        'Заполните только нужное — пустые поля не считаются целью. '
        'Этот шаг можно пропустить.',
        style: _T.rowSub,
      ),
      const SizedBox(height: kPl),
      for (final e in AppState.goalLabels.entries) ...[
        Text(e.value.toUpperCase(), style: _T.section),
        const SizedBox(height: 6),
        TextField(
          controller: _goalCtrls[e.key],
          keyboardType: TextInputType.number,
          inputFormatters: [
            FilteringTextInputFormatter.digitsOnly,
            LengthLimitingTextInputFormatter(9),
          ],
          style: GoogleFonts.plusJakartaSans(fontSize: 14),
          decoration: InputDecoration(
            hintText: 'Например: ${e.key == 'words' ? '1000000' : '25'}',
            prefixIcon: Icon(_goalIcon(e.key), size: 18, color: Colors.grey),
          ),
        ),
        const SizedBox(height: 14),
      ],
    ],
  );

  ButtonStyle get _primary => ElevatedButton.styleFrom(
    backgroundColor: appState.accent,
    foregroundColor: Colors.white,
    elevation: 0,
    minimumSize: const Size(double.infinity, 48),
    shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(14))),
  );

  @override
  Widget build(BuildContext context) => Scaffold(
    body: SafeArea(
      child: _Constrain(
        child: Column(
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(kP, kP, kP, 0),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _indicator(),
                  const SizedBox(height: 8),
                  Text(
                    'ШАГ ${_step + 1} ИЗ 3 · ${const ['ФУНКЦИИ', 'ВИД КАРТОЧЕК', 'ЦЕЛИ'][_step]}',
                    style: _T.section,
                  ),
                ],
              ),
            ),
            Expanded(
              child: switch (_step) {
                0 => _featuresStep(),
                1 => _cardsStep(),
                _ => _goalsStep(),
              },
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(kP, 8, kP, kP),
              child: _step == 0
                  ? ElevatedButton(
                      onPressed: () => setState(() => _step = 1),
                      style: _primary,
                      child: const Text(
                        'Далее',
                        style: TextStyle(fontWeight: FontWeight.w800),
                      ),
                    )
                  : _step == 1
                  ? Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        ElevatedButton(
                          onPressed: () => setState(() => _step = 2),
                          style: _primary,
                          child: const Text(
                            'Далее',
                            style: TextStyle(fontWeight: FontWeight.w800),
                          ),
                        ),
                        const SizedBox(height: 4),
                        Align(
                          alignment: Alignment.centerLeft,
                          child: TextButton(
                            onPressed: () => setState(() => _step = 0),
                            child: const Text('Назад'),
                          ),
                        ),
                      ],
                    )
                  : Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        ElevatedButton(
                          onPressed: () => _finish(withGoals: true),
                          style: _primary,
                          child: const Text(
                            'Готово',
                            style: TextStyle(fontWeight: FontWeight.w800),
                          ),
                        ),
                        const SizedBox(height: 4),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: [
                            TextButton(
                              onPressed: () => setState(() => _step = 1),
                              child: const Text('Назад'),
                            ),
                            TextButton(
                              onPressed: () => _finish(withGoals: false),
                              child: const Text('Пропустить'),
                            ),
                          ],
                        ),
                      ],
                    ),
            ),
          ],
        ),
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// НАВИГАЦИЯ (адаптивная: бар на телефоне, рейл на десктопе)
// ══════════════════════════════════════════════════════════
class _Nav extends StatefulWidget {
  const _Nav();
  @override
  State<_Nav> createState() => _NavState();
}

class _NavState extends State<_Nav> {
  int _tab = 0;
  bool _dialOpen = false;

  void _closeDial() {
    if (_dialOpen && mounted) setState(() => _dialOpen = false);
  }

  Widget _buildFab() => Container(
    decoration: BoxDecoration(
      borderRadius: BorderRadius.circular(_uiRadius(appState.notAiUi ? 10 : (appState.isIOS ? 28 : 16))),
      boxShadow: !appState.notAiUi && appState.fabGlow
          ? [
              _notAiBoxShadow(
                color: appState.accent.withOpacity(0.4),
                blurRadius: 16,
                offset: const Offset(0, 6),
              ),
            ]
          : null,
    ),
    child: GestureDetector(
      onLongPress: appState.enableFabExtras
          ? () => setState(() => _dialOpen = !_dialOpen)
          : null,
      child: FloatingActionButton(
        heroTag: null,
        backgroundColor: appState.accent,
        foregroundColor: Colors.white,
        elevation: 0,
        shape: appState.isIOS
            ? const CircleBorder()
            : RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(16))),
        onPressed: () {
          if (_dialOpen) {
            _closeDial();
            return;
          }
          Navigator.push(
            context,
            _route(
              appState.libraryMode == 1
                  ? const AddEditAdaptScreen()
                  : const AddEditBookScreen(),
            ),
          );
        },
        child: AnimatedRotation(
          turns: _dialOpen ? 0.125 : 0.0,
          duration: const Duration(milliseconds: 240),
          curve: Curves.easeOutBack,
          child: Icon(
            appState.isIOS ? CupertinoIcons.add : Icons.add_rounded,
            size: 26,
          ),
        ),
      ),
    ),
  );

  Widget? _fabSlot() {
    final fab = _buildFab();
    if (!appState.enableFabExtras || !_dialOpen) return fab;
    return Column(
      mainAxisSize: MainAxisSize.min,
      crossAxisAlignment: CrossAxisAlignment.end,
      children: [
        _DialButton(
          label: 'Отзывы',
          icon: Icons.rate_review_rounded,
          color: appState.cCompleted,
          onTap: () {
            _closeDial();
            Navigator.push(context, _route(const ReviewsPage()));
          },
        ),
        const SizedBox(height: 10),
        _DialButton(
          label: 'Тир-лист',
          icon: Icons.emoji_events_rounded,
          color: appState.accent,
          onTap: () {
            _closeDial();
            Navigator.push(context, _route(const TierListPage()));
          },
        ),
        const SizedBox(height: 10),
        fab,
      ],
    );
  }

  Widget _wrapBody(Widget child) => Listener(
    behavior: HitTestBehavior.translucent,
    onPointerDown: (_) => _closeDial(),
    child: child,
  );

  @override
  Widget build(BuildContext context) {
    const library = LibraryPage(showStatsButton: true);
    const statistics = StatisticsPage();
    final wide = _R.isDesktop(context);

    // Телефон: без бара, если скрыт
    if (appState.hideBottomBar && !wide) {
      return Scaffold(
        body: _wrapBody(library),
        floatingActionButton: _fabSlot(),
      );
    }

    // Десктоп / широкий планшет: боковая навигация
    if (wide) {
      return Scaffold(
        body: _wrapBody(
          Row(
            children: [
              NavigationRail(
                selectedIndex: _tab,
                onDestinationSelected: (i) {
                  _closeDial();
                  setState(() => _tab = i);
                },
                backgroundColor: Theme.of(context).cardColor,
                indicatorColor: appState.accentDim,
                minWidth: 84,
                selectedIconTheme: IconThemeData(color: appState.accent),
                unselectedIconTheme: const IconThemeData(color: Colors.grey),
                selectedLabelTextStyle: GoogleFonts.plusJakartaSans(
                  fontSize: 12,
                  fontWeight: FontWeight.w700,
                  color: appState.accent,
                ),
                unselectedLabelTextStyle: GoogleFonts.plusJakartaSans(
                  fontSize: 12,
                  color: Colors.grey,
                ),
                labelType: NavigationRailLabelType.all,
                leading: Padding(
                  padding: const EdgeInsets.only(top: 8, bottom: 16),
                  child: _buildFab(),
                ),
                destinations: const [
                  NavigationRailDestination(
                    icon: Icon(Icons.library_books_rounded),
                    label: Text('Библиотека'),
                  ),
                  NavigationRailDestination(
                    icon: Icon(Icons.bar_chart_rounded),
                    label: Text('Аналитика'),
                  ),
                ],
              ),
              VerticalDivider(
                thickness: 1,
                width: 1,
                color: Theme.of(context).dividerColor,
              ),
              Expanded(
                child: IndexedStack(
                  index: _tab,
                  children: const [library, statistics],
                ),
              ),
            ],
          ),
        ),
        floatingActionButton: (_tab == 0 && _dialOpen) ? _fabSlot() : null,
      );
    }

    // Телефон / планшет: нижний бар
    final iosBar = appState.isIOS;
    return Scaffold(
      body: _wrapBody(
        IndexedStack(index: _tab, children: const [library, statistics]),
      ),
      bottomNavigationBar: iosBar
          ? CupertinoTabBar(
              currentIndex: _tab,
              onTap: (i) {
                _closeDial();
                setState(() => _tab = i);
              },
              backgroundColor: Theme.of(context).cardColor,
              activeColor: appState.accent,
              inactiveColor: Colors.grey,
              iconSize: 24,
              items: const [
                BottomNavigationBarItem(
                  icon: Icon(CupertinoIcons.book_fill),
                  label: 'Библиотека',
                ),
                BottomNavigationBarItem(
                  icon: Icon(CupertinoIcons.chart_bar_fill),
                  label: 'Аналитика',
                ),
              ],
            )
          : Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Divider(
                  height: 0.5,
                  thickness: 0.5,
                  color: Theme.of(context).dividerColor,
                ),
                BottomNavigationBar(
                  currentIndex: _tab,
                  onTap: (i) {
                    _closeDial();
                    setState(() => _tab = i);
                  },
                  items: const [
                    BottomNavigationBarItem(
                      icon: Icon(Icons.library_books_rounded),
                      label: 'Библиотека',
                    ),
                    BottomNavigationBarItem(
                      icon: Icon(Icons.bar_chart_rounded),
                      label: 'Аналитика',
                    ),
                  ],
                ),
              ],
            ),
      floatingActionButton: _tab == 0 ? _fabSlot() : null,
    );
  }
}

class _DialButton extends StatelessWidget {
  final String label;
  final IconData icon;
  final Color color;
  final VoidCallback onTap;
  const _DialButton({
    required this.label,
    required this.icon,
    required this.color,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) => TweenAnimationBuilder<double>(
    tween: Tween(begin: 0.0, end: 1.0),
    duration: const Duration(milliseconds: 260),
    curve: Curves.easeOutBack,
    builder: (context, t, child) => Opacity(
      opacity: t.clamp(0.0, 1.0),
      child: Transform.translate(
        offset: Offset(0, 18 * (1 - t)),
        child: Transform.scale(
          scale: 0.7 + 0.3 * t,
          alignment: Alignment.bottomRight,
          child: child,
        ),
      ),
    ),
    child: Row(
      mainAxisAlignment: MainAxisAlignment.end,
      children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 7),
          decoration: BoxDecoration(
            color: Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
            boxShadow: appState.notAiUi ? null : [
              _notAiBoxShadow(
                color: Colors.black.withOpacity(0.25),
                blurRadius: 10,
                offset: const Offset(0, 3),
              ),
            ],
          ),
          child: Text(
            label,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
        const SizedBox(width: 10),
        Material(
          color: color,
          borderRadius: BorderRadius.circular(_uiRadius(14)),
          child: InkWell(
            borderRadius: BorderRadius.circular(_uiRadius(14)),
            onTap: onTap,
            child: SizedBox(
              width: 46,
              height: 46,
              child: Icon(icon, color: Colors.white, size: 22),
            ),
          ),
        ),
      ],
    ),
  );
}

// ══════════════════════════════════════════════════════════
// БИБЛИОТЕКА
// ══════════════════════════════════════════════════════════
class LibraryPage extends StatefulWidget {
  final bool showStatsButton;
  const LibraryPage({super.key, this.showStatsButton = false});
  @override
  State<LibraryPage> createState() => _LibraryPageState();
}

class _LibraryPageState extends State<LibraryPage>
    with SingleTickerProviderStateMixin {
  late TabController _tabs;

  List<String> get _labels => appState.libraryMode == 1
      ? ['Все', 'Смотрю', 'В планах', 'Просмотрено', 'На паузе', 'Брошено']
      : ['Все', 'Читаю', 'В планах', 'Завершено', 'На паузе', 'Брошено'];

  static const _filters = <BookStatus?>[
    null,
    BookStatus.reading,
    BookStatus.planned,
    BookStatus.completed,
    BookStatus.paused,
    BookStatus.dropped,
  ];

  final _searchCtrl = TextEditingController();
  String _searchQuery = '';
  final Set<String> _formatFilter = {};
  Timer? _searchTimer;

  @override
  void initState() {
    super.initState();
    _tabs = TabController(
      length: _labels.length,
      vsync: this,
      initialIndex: appState.savedTabIndex.clamp(0, _labels.length - 1),
    );
    _tabs.addListener(() {
      if (!_tabs.indexIsChanging) appState.saveTabIndex(_tabs.index);
    });
  }

  @override
  void dispose() {
    _searchTimer?.cancel();
    _tabs.dispose();
    _searchCtrl.dispose();
    super.dispose();
  }

  void _onSearchChanged(String v) {
    _searchTimer?.cancel();
    _searchTimer = Timer(const Duration(milliseconds: 250), () {
      if (mounted) setState(() => _searchQuery = v);
    });
  }

  void _toggleMode() {
    setState(() => _formatFilter.clear());
    appState.setLibraryMode(appState.libraryMode == 0 ? 1 : 0);
  }

  void _openFilterSheet() {
    final isAd = appState.libraryMode == 1;
    final options = isAd
        ? <String, String>{
            'series': 'Сериалы',
            'movie': 'Фильмы',
            'fullSeasons': 'Есть сезоны целиком',
            'watchTime': 'Учтено время просмотра',
            'multiSeason': 'Несколько сезонов',
          }
        : <String, String>{
            'series': 'Серии',
            'web': 'Веб-новеллы',
            'single': 'Синглы',
            'hybrid': 'LN+WN Гибрид',
            if (appState.enableVN) 'vn': 'Визуальные новеллы',
          };
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      backgroundColor: Colors.transparent,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => BackdropFilter(
          filter: ui.ImageFilter.blur(sigmaX: 12, sigmaY: 12),
          child: Container(
            decoration: BoxDecoration(
              color: const Color(0xFF1C1C1E),
              borderRadius: BorderRadius.vertical(
                top: Radius.circular(_uiRadius(24)),
              ),
              border: Border(
                top: BorderSide(color: Colors.white.withOpacity(0.08)),
              ),
            ),
            padding: EdgeInsets.fromLTRB(
              20,
              12,
              20,
              math.max(MediaQuery.paddingOf(ctx).bottom, 20),
            ),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Center(
                  child: Container(
                    width: 36,
                    height: 4,
                    decoration: BoxDecoration(
                      color: Colors.white.withOpacity(0.15),
                      borderRadius: BorderRadius.circular(_uiRadius(2)),
                    ),
                  ),
                ),
                const SizedBox(height: 20),
                Text(
                  isAd ? 'Фильтр экранизаций' : 'Фильтр по формату',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 20,
                    fontWeight: FontWeight.w800,
                    color: Colors.white,
                  ),
                ),
                const SizedBox(height: 20),
                Wrap(
                  spacing: 10,
                  runSpacing: 10,
                  children: options.entries.map((e) {
                    final selected = _formatFilter.contains(e.key);
                    return ChoiceChip(
                      label: Text(e.value),
                      selected: selected,
                      onSelected: (v) => setSheetState(() {
                        v
                            ? _formatFilter.add(e.key)
                            : _formatFilter.remove(e.key);
                      }),
                      showCheckmark: false,
                      labelPadding: const EdgeInsets.symmetric(
                        horizontal: 14,
                        vertical: 2,
                      ),
                      selectedColor: appState.accent,
                      backgroundColor: Colors.white.withOpacity(0.06),
                      side: BorderSide(
                        color: selected
                            ? appState.accent
                            : Colors.white.withOpacity(0.1),
                      ),
                      labelStyle: GoogleFonts.plusJakartaSans(
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                        color: selected ? Colors.black : Colors.grey.shade400,
                      ),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(_uiRadius(20)),
                      ),
                    );
                  }).toList(),
                ),
                const SizedBox(height: 28),
                Row(
                  children: [
                    Expanded(
                      child: OutlinedButton(
                        onPressed: () =>
                            setSheetState(() => _formatFilter.clear()),
                        style: OutlinedButton.styleFrom(
                          foregroundColor: Colors.white,
                          side: BorderSide(
                            color: Colors.white.withOpacity(0.15),
                          ),
                          minimumSize: const Size(double.infinity, 48),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(_uiRadius(14)),
                          ),
                        ),
                        child: Text(
                          'Сбросить',
                          style: GoogleFonts.plusJakartaSans(
                            fontWeight: FontWeight.w700,
                            fontSize: 15,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: ElevatedButton(
                        onPressed: () => Navigator.pop(ctx),
                        style: ElevatedButton.styleFrom(
                          backgroundColor: appState.accent,
                          foregroundColor: Colors.black,
                          minimumSize: const Size(double.infinity, 48),
                          elevation: 0,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(_uiRadius(14)),
                          ),
                        ),
                        child: Text(
                          'Применить',
                          style: GoogleFonts.plusJakartaSans(
                            fontWeight: FontWeight.w800,
                            fontSize: 15,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    ).whenComplete(() {
      if (mounted) setState(() {});
    });
  }

  void _shareSheet() => showModalBottomSheet(
    context: context,
    constraints: kSheetMax,
    backgroundColor: Theme.of(context).cardColor,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
    ),
    builder: (ctx) => SafeArea(
      child: Padding(
        padding: const EdgeInsets.fromLTRB(kP, 12, kP, kP),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 36,
              height: 4,
              decoration: BoxDecoration(
                color: Colors.grey.withOpacity(0.3),
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(height: 16),
            Align(
              alignment: Alignment.centerLeft,
              child: Text(
                'Поделиться',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 17,
                  fontWeight: FontWeight.w800,
                ),
              ),
            ),
            const SizedBox(height: 14),
            _ShareOptionTile(
              icon: Icons.analytics_outlined,
              color: appState.accent,
              title: 'Аналитика',
              sub: 'Карточка со статистикой',
              onTap: () {
                Navigator.pop(ctx);
                Navigator.push(context, _route(const ShareAnalyticsPage()));
              },
            ),
            const SizedBox(height: kPs),
            _ShareOptionTile(
              icon: Icons.format_list_bulleted_rounded,
              color: appState.cReading,
              title: 'Список тайтлов',
              sub: 'Все тайтлы в одной карточке',
              onTap: () {
                Navigator.pop(ctx);
                Navigator.push(context, _route(const ShareLibraryPage()));
              },
            ),
          ],
        ),
      ),
    ),
  );

  int _countFor(BookStatus? f) => f == null
      ? appState.books.length
      : appState.books.where((b) => b.status == f).length;

  /// Выбор панели вкладок по настройкам текущего интерфейса.
  PreferredSizeWidget _tabBarFor() {
    return switch (appState.tabStyle) {
      1 => _chipBar(),
      2 => _dotBar(),
      _ => _legacyTabBar(),
    };
  }

  /// Старый интерфейс, вариант «Капсулы»: вкладки-рамки без счётчиков.
  PreferredSizeWidget _chipBar() => PreferredSize(
    preferredSize: Size.fromHeight(appState.capsuleRaised ? 40 : 50),
    child: ListenableBuilder(
      listenable: _tabs,
      builder: (context, _) => SingleChildScrollView(
        scrollDirection: Axis.horizontal,
        padding: EdgeInsets.fromLTRB(
          kP,
          appState.capsuleRaised ? 0 : 8,
          kP,
          appState.capsuleRaised ? 2 : 8,
        ),
        child: Row(
          children: [
            for (var i = 0; i < _labels.length; i++) ...[
              if (i > 0) const SizedBox(width: kPs),
              _chipItem(i),
            ],
          ],
        ),
      ),
    ),
  );

  Widget _chipItem(int i) {
    final sel = _tabs.index == i;
    return GestureDetector(
      onTap: () => _tabs.animateTo(i),
      child: AnimatedContainer(
        duration: appState.disableAnimations
            ? Duration.zero
            : const Duration(milliseconds: 180),
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
        decoration: BoxDecoration(
          color: sel ? appState.accent : Colors.transparent,
          borderRadius: BorderRadius.circular(_uiRadius(8)),
          border: Border.all(
            color: sel ? appState.accent : Colors.grey.withOpacity(0.4),
          ),
        ),
        child: Text(
          _labels[i],
          style: GoogleFonts.plusJakartaSans(
            fontSize: 13,
            fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
            color: sel ? Colors.white : null,
          ),
        ),
      ),
    );
  }

  /// Вариант «Точка»: выбранная вкладка акцентом и точка под ней.
  PreferredSizeWidget _dotBar() => PreferredSize(
    preferredSize: const Size.fromHeight(28),
    child: ListenableBuilder(
      listenable: _tabs,
      builder: (context, _) => SingleChildScrollView(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.fromLTRB(kP, 0, kP, 0),
        child: Row(
          children: [for (var i = 0; i < _labels.length; i++) _dotItem(i)],
        ),
      ),
    ),
  );

  Widget _dotItem(int i) {
    final sel = _tabs.index == i;
    final accent = appState.accent;
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () => _tabs.animateTo(i),
      child: Padding(
        padding: const EdgeInsets.only(right: 20),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(
              _labels[i],
              style: GoogleFonts.plusJakartaSans(
                fontSize: 13,
                fontWeight: sel ? FontWeight.w800 : FontWeight.w500,
                color: sel ? accent : Colors.grey,
              ),
            ),
            const SizedBox(height: 5),
            AnimatedContainer(
              duration: appState.disableAnimations
                  ? Duration.zero
                  : const Duration(milliseconds: 180),
              width: 4,
              height: 4,
              decoration: BoxDecoration(
                color: sel ? accent : Colors.transparent,
                shape: BoxShape.circle,
              ),
            ),
          ],
        ),
      ),
    );
  }

  PreferredSizeWidget _legacyTabBar() => PreferredSize(
    preferredSize: Size.fromHeight(
      (appState.underlineRaised ? 22 : 26) * appState.statusScale +
          (appState.underlineRaised ? 0 : 2),
    ),
    child: Container(
      alignment: Alignment.centerLeft,
      padding: EdgeInsets.only(
        left: appState.alignFilters ? 6 : 0,
        bottom: appState.underlineRaised ? 0 : 2,
      ),
      child: TabBar(
        controller: _tabs,
        isScrollable: true,
        tabAlignment: TabAlignment.start,
        dividerColor: Colors.transparent,
        indicator: UnderlineTabIndicator(
          borderSide: BorderSide(color: appState.accent, width: 2.2),
          borderRadius: BorderRadius.circular(_uiRadius(2)),
        ),
        labelColor: appState.accent,
        unselectedLabelColor: Colors.grey,
        labelStyle: GoogleFonts.plusJakartaSans(
          fontSize: 13 * appState.statusScale,
          fontWeight: FontWeight.w700,
        ),
        unselectedLabelStyle: GoogleFonts.plusJakartaSans(
          fontSize: 13 * appState.statusScale,
          fontWeight: FontWeight.w500,
        ),
        labelPadding: const EdgeInsets.symmetric(horizontal: 10),
        tabs: _labels
            .map(
              (t) => Tab(
                height:
                    (appState.underlineRaised ? 22 : 26) * appState.statusScale,
                text: t,
              ),
            )
            .toList(),
      ),
    ),
  );

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => _buildScaffold(context),
  );

  Widget _buildScaffold(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final ios = appState.isIOS;
    final libTitle = appState.libraryTitleText;
    final backLeading = _bkLeading(context);
    // кнопка режима слева — только при заголовке по центру и без кнопки «назад»
    final swapButtons = appState.swapHeaderButtonsActive && backLeading == null;
    final showMode = appState.showAdaptModeButton;
    final btnBg = isDark
        ? Colors.white.withOpacity(0.06)
        : Colors.black.withOpacity(0.04);
    final modeBtn = SizedBox(
      width: 36,
      height: 36,
      child: Material(
        color: btnBg,
        borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
        clipBehavior: Clip.antiAlias,
        child: IconButton(
          padding: EdgeInsets.zero,
          iconSize: 18,
          tooltip: appState.libraryMode == 0
              ? 'Режим «Экранизации»'
              : 'Классический режим',
          icon: Icon(
            appState.libraryMode == 0
                ? (ios ? CupertinoIcons.tv : Icons.live_tv_rounded)
                : (ios ? CupertinoIcons.book : Icons.menu_book_rounded),
            color: appState.accent,
          ),
          onPressed: _toggleMode,
        ),
      ),
    );
    final statsBtn = SizedBox(
      width: 36,
      height: 36,
      child: Material(
        color: btnBg,
        borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
        clipBehavior: Clip.antiAlias,
        child: IconButton(
          padding: EdgeInsets.zero,
          iconSize: 18,
          icon: Icon(
            ios ? CupertinoIcons.chart_bar : Icons.bar_chart_rounded,
            color: appState.accent,
          ),
          onPressed: () =>
              Navigator.push(context, _route(const StatisticsPage())),
        ),
      ),
    );
    final shareBtn = SizedBox(
      width: 36,
      height: 36,
      child: Material(
        color: btnBg,
        borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
        clipBehavior: Clip.antiAlias,
        child: IconButton(
          padding: EdgeInsets.zero,
          iconSize: 17,
          icon: Icon(
            ios ? CupertinoIcons.share : Icons.ios_share_rounded,
            color: appState.accent,
          ),
          onPressed: _shareSheet,
        ),
      ),
    );
    return GestureDetector(
      onTap: () => FocusManager.instance.primaryFocus?.unfocus(),
      child: Scaffold(
        appBar: AppBar(
          leading: swapButtons
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.only(left: kP),
                    child: modeBtn,
                  ),
                )
              : backLeading,
          leadingWidth: swapButtons ? 36 + kP + 4 : null,
          toolbarHeight: appState.bigLibraryTitle
              ? 64
              : 46 * appState.headerScale,
          titleSpacing: kP,
          title: FittedBox(
            fit: BoxFit.scaleDown,
            alignment: Alignment.centerLeft,
            child: Text(
              libTitle,
              maxLines: 1,
              style: GoogleFonts.plusJakartaSans(
                fontSize: appState.bigLibraryTitle
                    ? 42
                    : 24 * appState.headerScale,
                fontWeight: FontWeight.w900,
                letterSpacing: appState.bigLibraryTitle ? -1.0 : -0.6,
                height: appState.bigLibraryTitle ? 1.0 : 1.15,
              ),
            ),
          ),
          actions: [
            if (!swapButtons && showMode)
              Padding(padding: const EdgeInsets.only(right: 4), child: modeBtn),
            if (widget.showStatsButton)
              Padding(
                padding: EdgeInsets.only(
                  right: appState.showShareButton ? 4 : 0,
                ),
                child: statsBtn,
              ),
            if (appState.showShareButton) shareBtn,
            const SizedBox(width: kP),
          ],
          bottom: _tabBarFor(),
        ),
        body: _Constrain(
          child: Column(
            children: [
              if (appState.enableSearch)
                Padding(
                  padding: const EdgeInsets.fromLTRB(kP, 8, kP, 8),
                  child: Row(
                    children: [
                      Expanded(
                        child: TextField(
                          controller: _searchCtrl,
                          onChanged: _onSearchChanged,
                          style: GoogleFonts.plusJakartaSans(fontSize: 14),
                          decoration: InputDecoration(
                            hintText: 'Поиск по названию...',
                            hintStyle: GoogleFonts.plusJakartaSans(
                              fontSize: 14,
                              color: Colors.grey,
                            ),
                            prefixIcon: Icon(
                              ios
                                  ? CupertinoIcons.search
                                  : Icons.search_rounded,
                              size: 20,
                            ),
                            isDense: true,
                            contentPadding: const EdgeInsets.symmetric(
                              vertical: 10,
                            ),
                            filled: true,
                            fillColor: isDark
                                ? Colors.white.withOpacity(0.06)
                                : Colors.black.withOpacity(0.04),
                            border: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(_uiRadius(kR)),
                              borderSide: BorderSide.none,
                            ),
                            suffixIcon: _searchQuery.isEmpty
                                ? null
                                : IconButton(
                                    icon: const Icon(
                                      Icons.clear_rounded,
                                      size: 18,
                                    ),
                                    onPressed: () {
                                      _searchTimer?.cancel();
                                      _searchCtrl.clear();
                                      setState(() => _searchQuery = '');
                                    },
                                  ),
                          ),
                        ),
                      ),
                      const SizedBox(width: kPs),
                      SizedBox(
                        width: 40,
                        height: 40,
                        child: Material(
                          color: _formatFilter.isNotEmpty
                              ? appState.accent.withOpacity(0.15)
                              : (isDark
                                    ? Colors.white.withOpacity(0.06)
                                    : Colors.black.withOpacity(0.04)),
                          borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                          clipBehavior: Clip.antiAlias,
                          child: IconButton(
                            padding: EdgeInsets.zero,
                            iconSize: 19,
                            tooltip: appState.libraryMode == 1
                                ? 'Фильтр экранизаций'
                                : 'Фильтр по формату',
                            icon: Icon(
                              ios
                                  ? CupertinoIcons.slider_horizontal_3
                                  : Icons.filter_alt_rounded,
                              color: _formatFilter.isNotEmpty
                                  ? appState.accent
                                  : Colors.grey,
                            ),
                            onPressed: _openFilterSheet,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              Expanded(
                child: TabBarView(
                  controller: _tabs,
                  children: List.generate(
                    _filters.length,
                    (i) => appState.libraryMode == 1
                        ? _AdaptationList(
                            filter: _filters[i],
                            searchQuery: _searchQuery,
                            formatFilter: _formatFilter,
                          )
                        : _BookList(
                            filter: _filters[i],
                            searchQuery: _searchQuery,
                            formatFilter: _formatFilter,
                          ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// СПИСОК КНИГ
// ══════════════════════════════════════════════════════════
class _BookList extends StatelessWidget {
  final BookStatus? filter;
  final String searchQuery;
  final Set<String> formatFilter;
  const _BookList({
    this.filter,
    this.searchQuery = '',
    this.formatFilter = const {},
  });

  bool _matchesFormat(Book b) {
    if (formatFilter.isEmpty) return true;
    if (b.isVN) return formatFilter.contains('vn');
    if (b.isHybridFormat) return formatFilter.contains('hybrid');
    if (b.isSeries) return formatFilter.contains('series');
    if (b.isWeb) return formatFilter.contains('web');
    if (b.isSingle) return formatFilter.contains('single');
    return false;
  }

  @override
  Widget build(BuildContext context) {
    var books = filter == null
        ? appState.books.toList()
        : appState.books.where((b) => b.status == filter).toList();
    if (searchQuery.trim().isNotEmpty) {
      final q = searchQuery.trim().toLowerCase();
      books = books.where((b) => b.title.toLowerCase().contains(q)).toList();
    }
    if (formatFilter.isNotEmpty) books = books.where(_matchesFormat).toList();
    if (filter == null && appState.sortByStatus) {
      final grouped = <Book>[];
      for (final p in [0, 1, 2, 3]) {
        grouped.addAll(books.where((b) => b.status.sortPriority == p));
      }
      books
        ..clear()
        ..addAll(grouped);
    }
    if (books.isEmpty) return const _Empty();
    return _CardGrid(
      count: books.length,
      builder: (ctx, i) {
        final book = books[i];
        switch (appState.cardStyle) {
          case 1:
            return BookCardCover(book: book);
          case 2:
            return BookCardStandard(book: book);
          case 3:
            return BookCardDetailed(book: book);
          case 4:
            return BookCardMinimal(book: book);
          case 5:
            return BookCardRing(book: book);
          case 6:
            return BookCardTicket(book: book);
          case 7:
            return BookCardGlow(book: book);
          case 8:
            return BookCardStats(book: book);
          case 9:
            return BookCardRingEnd(book: book);
          case 10:
            return BookCardRingCover(book: book);
          case 11:
            return BookCardRingPlain(book: book);
          case 12:
            return BookCardTwoCover(book: book);
          case 13:
            return BookCardTwoDot(book: book);
          case 14:
            return BookCardTwoChips(book: book);
          case 15:
            return BookCardNumTile(book: book);
          case 16:
            return BookCardNumBar(book: book);
          case 17:
            return BookCardSpine(book: book);
          case 18:
            return BookCardSegments(book: book);
          case 19:
            return BookCardSoft(book: book);
          case 20:
            return BookCardFlatNum(book: book);
          case 21:
            return BookCardFlatLine(book: book);
          case 22:
            return BookCardNewNum(book: book);
          case 23:
            return BookCardNewSegments(book: book);
          case 24:
            return BookCardNewCompact(book: book);
          default:
            return BookCardCompact(book: book);
        }
      },
    );
  }
}

class _Empty extends StatelessWidget {
  const _Empty();
  @override
  Widget build(BuildContext context) => Center(
    child: Column(
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        Container(
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(
            color: appState.accentDim,
            shape: BoxShape.circle,
          ),
          child: Icon(
            Icons.menu_book_rounded,
            size: 40,
            color: appState.accent,
          ),
        ),
        const SizedBox(height: 16),
        Text(
          'Список пуст',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 17,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 6),
        Text(
          'Нажмите + чтобы добавить тайтл',
          style: GoogleFonts.plusJakartaSans(fontSize: 13, color: Colors.grey),
        ),
      ],
    ),
  );
}

class BookCardCover extends StatelessWidget {
  final Book book;
  const BookCardCover({super.key, required this.book});

  Widget _cover(BuildContext context) {
    final cacheW = (MediaQuery.devicePixelRatioOf(context) * 52).round();
    if (book.localImagePath?.isNotEmpty == true) {
      return Image.file(
        File(book.localImagePath!),
        fit: BoxFit.cover,
        cacheWidth: cacheW,
      );
    }
    if (book.coverUrl?.isNotEmpty == true) {
      return CachedNetworkImage(
        imageUrl: book.coverUrl!,
        fit: BoxFit.cover,
        memCacheWidth: cacheW,
        placeholder: (_, __) =>
            Container(color: book.coverColor.withOpacity(0.3)),
        errorWidget: (_, __, ___) => Center(
          child: Icon(
            Icons.broken_image_rounded,
            color: Colors.grey.shade600,
            size: 20,
          ),
        ),
      );
    }
    return Center(
      child: Icon(Icons.image_rounded, color: Colors.grey.shade600, size: 22),
    );
  }

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final vol = book.volumeLabel();
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        padding: const EdgeInsets.all(10),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: Row(
          children: [
            ClipRRect(
              borderRadius: BorderRadius.circular(_uiRadius(kRs)),
              child: Container(
                width: 52,
                height: 74,
                color: book.coverColor,
                child: _cover(context),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          book.title,
                          style: _T.cardTitle,
                          maxLines: appState.cardTitleLines,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                      if (ratingStr.isNotEmpty) ...[
                        const SizedBox(width: 4),
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 6,
                            vertical: 2,
                          ),
                          decoration: BoxDecoration(
                            color: appState.accent.withOpacity(0.12),
                            borderRadius: BorderRadius.circular(_uiRadius(6)),
                          ),
                          child: Text(
                            ratingStr,
                            style: _T.ratingBadge.copyWith(
                              color: appState.accent,
                            ),
                          ),
                        ),
                      ],
                      if (appState.showReviewCount &&
                          book.reviews.isNotEmpty) ...[
                        const SizedBox(width: 4),
                        _ReviewCountChip(book.reviews.length),
                      ],
                    ],
                  ),
                  const SizedBox(height: 5),
                  Wrap(
                    spacing: 5,
                    runSpacing: 4,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    children: [
                      Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Container(
                            width: 7,
                            height: 7,
                            decoration: BoxDecoration(
                              color: sc,
                              shape: BoxShape.circle,
                            ),
                          ),
                          if (appState.showStatusLabel) ...[
                            const SizedBox(width: 4),
                            Text(
                              book.status.label,
                              style: _T.statusMeta.copyWith(color: sc),
                            ),
                          ],
                        ],
                      ),
                      if (book.isVN) _Badge('VN', appState.tagVN),
                      if (book.isAudio) _Badge('Аудио', appState.tagAudio),
                      if (book.isHybridFormat)
                        _Badge('LN+WN', appState.tagHybrid),
                      if (book.isSeries && !book.isHybridFormat)
                        _Badge('Серия', appState.tagSeries),
                      if (book.isWeb && !book.isHybridFormat)
                        _Badge('Веб', appState.tagWeb),
                      if (book.isSingle) _Badge('Сингл', appState.tagSingle),
                      if (book.isOngoing && !appState.hideOngoingTag)
                        _Badge('Онг.', appState.tagOngoing),
                      if (appState.enableAdaptationStart) ...[
                        if (book.startVolume != null &&
                            (book.isSeries || book.isSingle))
                          _Badge(
                            'Старт: т. ${book.startVolume}',
                            appState.cReading,
                          ),
                        if (book.startChapter != null &&
                            (book.isWeb || book.isHybridFormat))
                          _Badge(
                            'Старт: гл. ${book.startChapter}',
                            appState.cReading,
                          ),
                      ],
                    ],
                  ),
                  const SizedBox(height: 5),
                  Row(
                    children: [
                      if (!book.isVN && !book.isAudio) ...[
                        const Icon(
                          Icons.text_fields_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(
                          hasTotalWords
                              ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
                              : '${fmtNum(book.effectiveWords)} сл.',
                          style: _T.meta,
                        ),
                      ],
                      if (book.isVN) ...[
                        const Icon(
                          Icons.videogame_asset_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(book.endingsLabel(), style: _T.meta),
                      ],
                      if ((book.countVolumes || book.isHybridFormat) &&
                          vol.isNotEmpty) ...[
                        const SizedBox(width: 10),
                        const Icon(
                          Icons.layers_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(vol, style: _T.meta),
                      ],
                      if ((book.isWeb || book.isHybridFormat) &&
                          appState.showWebChapters) ...[
                        const SizedBox(width: 10),
                        const Icon(
                          Icons.format_list_numbered_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(book.chapterLabel(), style: _T.meta),
                      ],
                      if (appState.showBookmarks &&
                          appState.bookmarkPosition == 1 &&
                          book.currentBookmark != null &&
                          book.currentBookmark!.trim().isNotEmpty) ...[
                        const SizedBox(width: 10),
                        Icon(
                          Icons.bookmark_rounded,
                          size: 11,
                          color: appState.accent,
                        ),
                        const SizedBox(width: 3),
                        Flexible(
                          child: Text(
                            book.currentBookmark!,
                            style: _T.bookmark.copyWith(color: appState.accent),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ],
                  ),
                  if (appState.showBookmarks &&
                      appState.bookmarkPosition == 0 &&
                      book.currentBookmark != null &&
                      book.currentBookmark!.trim().isNotEmpty) ...[
                    const SizedBox(height: 4),
                    Row(
                      children: [
                        Icon(
                          Icons.bookmark_rounded,
                          size: 11,
                          color: appState.accent,
                        ),
                        const SizedBox(width: 3),
                        Expanded(
                          child: Text(
                            book.currentBookmark!,
                            style: _T.bookmark.copyWith(color: appState.accent),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  ],
                  if (appState.showDropReason &&
                      book.status == BookStatus.dropped &&
                      (book.dropReason?.trim().isNotEmpty ?? false)) ...[
                    const SizedBox(height: 4),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
            if (appState.showRowChevron)
              const Icon(
                Icons.chevron_right_rounded,
                color: Colors.grey,
                size: 18,
              ),
          ],
        ),
      ),
    );
  }
}

class BookCardCompact extends StatelessWidget {
  final Book book;
  const BookCardCompact({super.key, required this.book});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final vol = book.volumeLabel();
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 3),
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 11),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: Row(
          children: [
            Container(
              width: 3,
              height: 40,
              decoration: BoxDecoration(
                color: sc,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 11),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          book.title,
                          style: _T.cardTitle,
                          maxLines: appState.cardTitleLines,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                      const SizedBox(width: 6),
                      if (ratingStr.isNotEmpty) ...[
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 5,
                            vertical: 1,
                          ),
                          decoration: BoxDecoration(
                            color: appState.accent.withOpacity(0.12),
                            borderRadius: BorderRadius.circular(_uiRadius(5)),
                          ),
                          child: Text(
                            ratingStr,
                            style: _T.ratingBadge.copyWith(
                              color: appState.accent,
                            ),
                          ),
                        ),
                        const SizedBox(width: 4),
                      ],
                      if (appState.showReviewCount &&
                          book.reviews.isNotEmpty) ...[
                        _ReviewCountChip(book.reviews.length),
                        const SizedBox(width: 4),
                      ],
                      if (book.isVN) _Badge('VN', appState.tagVN),
                      if (book.isAudio) _Badge('Аудио', appState.tagAudio),
                      if (book.isHybridFormat)
                        _Badge('LN+WN', appState.tagHybrid),
                      if (book.isSeries && !book.isHybridFormat)
                        _Badge('Серия', appState.tagSeries),
                      if (book.isWeb && !book.isHybridFormat)
                        _Badge('Веб', appState.tagWeb),
                      if (book.isSingle) _Badge('Сингл', appState.tagSingle),
                      if (book.isOngoing && !appState.hideOngoingTag)
                        _Badge('Онг.', appState.tagOngoing),
                      if (appState.enableAdaptationStart) ...[
                        if (book.startVolume != null &&
                            (book.isSeries || book.isSingle))
                          _Badge(
                            'Старт: т. ${book.startVolume}',
                            appState.cReading,
                          ),
                        if (book.startChapter != null &&
                            (book.isWeb || book.isHybridFormat))
                          _Badge(
                            'Старт: гл. ${book.startChapter}',
                            appState.cReading,
                          ),
                      ],
                    ],
                  ),
                  const SizedBox(height: 4),
                  Row(
                    children: [
                      if (appState.showStatusLabel) ...[
                        Text(
                          book.status.label,
                          style: _T.statusMeta.copyWith(color: sc),
                        ),
                        const SizedBox(width: 8),
                      ],
                      if (!book.isVN && !book.isAudio) ...[
                        const Icon(
                          Icons.text_fields_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(
                          hasTotalWords
                              ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
                              : '${fmtNum(book.effectiveWords)} сл.',
                          style: _T.meta,
                        ),
                      ],
                      if (book.isVN) ...[
                        const Icon(
                          Icons.videogame_asset_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(book.endingsLabel(), style: _T.meta),
                      ],
                      if ((book.countVolumes || book.isHybridFormat) &&
                          vol.isNotEmpty) ...[
                        const SizedBox(width: 8),
                        const Icon(
                          Icons.layers_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(vol, style: _T.meta),
                      ],
                      if ((book.isWeb || book.isHybridFormat) &&
                          appState.showWebChapters) ...[
                        const SizedBox(width: 8),
                        const Icon(
                          Icons.format_list_numbered_rounded,
                          size: 11,
                          color: Colors.grey,
                        ),
                        const SizedBox(width: 3),
                        Text(book.chapterLabel(), style: _T.meta),
                      ],
                      if (appState.showBookmarks &&
                          appState.bookmarkPosition == 1 &&
                          book.currentBookmark != null &&
                          book.currentBookmark!.trim().isNotEmpty) ...[
                        const SizedBox(width: 8),
                        Icon(
                          Icons.bookmark_rounded,
                          size: 11,
                          color: appState.accent,
                        ),
                        const SizedBox(width: 3),
                        Flexible(
                          child: Text(
                            book.currentBookmark!,
                            style: _T.bookmark.copyWith(color: appState.accent),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ],
                  ),
                  if (appState.showBookmarks &&
                      appState.bookmarkPosition == 0 &&
                      book.currentBookmark != null &&
                      book.currentBookmark!.trim().isNotEmpty) ...[
                    const SizedBox(height: 4),
                    Row(
                      children: [
                        Icon(
                          Icons.bookmark_rounded,
                          size: 11,
                          color: appState.accent,
                        ),
                        const SizedBox(width: 3),
                        Expanded(
                          child: Text(
                            book.currentBookmark!,
                            style: _T.bookmark.copyWith(color: appState.accent),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  ],
                  if (appState.showDropReason &&
                      book.status == BookStatus.dropped &&
                      (book.dropReason?.trim().isNotEmpty ?? false)) ...[
                    const SizedBox(height: 4),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
            if (appState.showRowChevron)
              const Icon(
                Icons.chevron_right_rounded,
                color: Colors.grey,
                size: 18,
              ),
          ],
        ),
      ),
    );
  }
}

// ── общий хелпер: тег формата для новых карточек ──
(String, Color)? _cardFormatTag(Book b) {
  if (b.isVN) return ('VN', appState.tagVN);
  if (b.isAudio) return ('Аудио', appState.tagAudio);
  if (b.isHybridFormat) return ('LN+WN', appState.tagHybrid);
  if (b.isSeries) return ('Серия', appState.tagSeries);
  if (b.isWeb) return ('Веб', appState.tagWeb);
  if (b.isSingle) return ('Сингл', appState.tagSingle);
  return null;
}

/// Метрики одной строкой: слова · тома · главы (или концовки у VN).
List<String> _cardMetrics(Book book) {
  final vol = book.volumeLabel();
  final hasTotalWords =
      book.totalWordsInBook != null && book.totalWordsInBook! > 0;
  return [
    if (!book.isVN && !book.isAudio)
      hasTotalWords
          ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
          : '${fmtNum(book.effectiveWords)} сл.',
    if (book.isVN) book.endingsLabel(),
    // volumeLabel()/chapterLabel() уже содержат «т.» и «гл.» — префикс не нужен
    if ((book.countVolumes || book.isHybridFormat) && vol.isNotEmpty) vol,
    if ((book.isWeb || book.isHybridFormat) && appState.showWebChapters)
      book.chapterLabel(),
  ];
}

// ── «МИНИМАЛ»: плоская строка без фона, точка статуса, тонкий разделитель ──
class BookCardMinimal extends StatelessWidget {
  final Book book;
  const BookCardMinimal({super.key, required this.book});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final showOng = book.isOngoing && !appState.hideOngoingTag;
    final vol = book.volumeLabel();
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    final metrics = <String>[
      if (!book.isVN && !book.isAudio)
        hasTotalWords
            ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
            : '${fmtNum(book.effectiveWords)} сл.',
      if (book.isVN) book.endingsLabel(),
      if ((book.countVolumes || book.isHybridFormat) && vol.isNotEmpty) vol,
      if ((book.isWeb || book.isHybridFormat) && appState.showWebChapters)
        book.chapterLabel(),
    ].join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    return GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP),
        padding: const EdgeInsets.symmetric(vertical: 11),
        decoration: BoxDecoration(
          border: Border(
            bottom: BorderSide(color: Colors.grey.withOpacity(0.18)),
          ),
        ),
        child: Row(
          children: [
            Container(
              width: 9,
              height: 9,
              decoration: BoxDecoration(color: sc, shape: BoxShape.circle),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    book.title,
                    style: _T.cardTitle,
                    maxLines: appState.cardTitleLines,
                    overflow: TextOverflow.ellipsis,
                  ),
                  ..._cardMetaWithBookmark(
                    Text.rich(
                      TextSpan(
                        children: [
                          if (appState.showStatusLabel)
                            TextSpan(
                              text: book.status.label,
                              style: _T.statusMeta.copyWith(color: sc),
                            ),
                          if (appState.showStatusLabel && metrics.isNotEmpty)
                            TextSpan(text: '  ·  ', style: _T.meta),
                          TextSpan(text: metrics, style: _T.meta),
                        ],
                      ),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                    bookmark,
                    gap: 3,
                  ),
                  if (_cardHasDrop(book)) ...[
                    const SizedBox(height: 4),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
            if (fmt != null || showOng || ratingStr.isNotEmpty) ...[
              const SizedBox(width: 8),
              Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  if (fmt != null || showOng)
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        if (fmt != null) _Badge(fmt.$1, fmt.$2),
                        if (showOng) _Badge('Онг.', appState.tagOngoing),
                      ],
                    ),
                  if (ratingStr.isNotEmpty) ...[
                    if (fmt != null || showOng) const SizedBox(height: 4),
                    Text(
                      ratingStr,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 13,
                        fontWeight: FontWeight.w800,
                        color: appState.accent,
                      ),
                    ),
                  ],
                ],
              ),
            ],
            if (appState.showRowChevron) ...[
              const SizedBox(width: 2),
              const Icon(
                Icons.chevron_right_rounded,
                color: Colors.grey,
                size: 18,
              ),
            ],
          ],
        ),
      ),
    );
  }
}

// ── «КОЛЬЦО»: кольцо прогресса слева, чипы статуса и формата справа ──
class BookCardRing extends StatelessWidget {
  final Book book;
  const BookCardRing({super.key, required this.book});

  static IconData _statusIcon(BookStatus s) => switch (s) {
    BookStatus.planned => Icons.schedule_rounded,
    BookStatus.reading => Icons.auto_stories_rounded,
    BookStatus.paused => Icons.pause_rounded,
    BookStatus.completed => Icons.check_rounded,
    BookStatus.dropped => Icons.close_rounded,
  };

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0);
    final ringColor = prog?.color ?? sc;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final metrics = _cardMetrics(book).join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(
          color: Color.alphaBlend(
            sc.withOpacity(0.06),
            Theme.of(context).cardColor,
          ),
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border.all(color: sc.withOpacity(0.18)),
        ),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            SizedBox(
              width: 48,
              height: 48,
              child: Stack(
                alignment: Alignment.center,
                children: [
                  SizedBox.expand(
                    child: CircularProgressIndicator(
                      value: value,
                      strokeWidth: 4,
                      backgroundColor: ringColor.withOpacity(0.15),
                      valueColor: AlwaysStoppedAnimation(ringColor),
                    ),
                  ),
                  if (prog != null)
                    Text(
                      '${(value * 100).round()}%',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 11,
                        fontWeight: FontWeight.w800,
                      ),
                    )
                  else
                    Icon(_statusIcon(book.status), size: 19, color: sc),
                ],
              ),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    book.title,
                    style: _T.cardTitle,
                    maxLines: appState.cardTitleLines,
                    overflow: TextOverflow.ellipsis,
                  ),
                  const SizedBox(height: 6),
                  Wrap(
                    spacing: 5,
                    runSpacing: 4,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    children: [
                      if (appState.showStatusLabel)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 7,
                            vertical: 2,
                          ),
                          decoration: BoxDecoration(
                            color: sc.withOpacity(0.14),
                            borderRadius: BorderRadius.circular(_uiRadius(6)),
                          ),
                          child: Text(
                            book.status.label,
                            style: _T.statusMeta.copyWith(color: sc),
                          ),
                        ),
                      if (fmt != null) _Badge(fmt.$1, fmt.$2),
                      if (book.isOngoing && !appState.hideOngoingTag)
                        _Badge('Онг.', appState.tagOngoing),
                      if (ratingStr.isNotEmpty)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 6,
                            vertical: 2,
                          ),
                          decoration: BoxDecoration(
                            color: appState.accent.withOpacity(0.12),
                            borderRadius: BorderRadius.circular(_uiRadius(6)),
                          ),
                          child: Text(
                            ratingStr,
                            style: _T.ratingBadge.copyWith(
                              color: appState.accent,
                            ),
                          ),
                        ),
                      if (appState.showReviewCount && book.reviews.isNotEmpty)
                        _ReviewCountChip(book.reviews.length),
                    ],
                  ),
                  ..._cardMetaWithBookmark(
                    metrics.isNotEmpty
                        ? Text(
                            metrics,
                            style: _T.meta,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          )
                        : null,
                    bookmark,
                    gap: 6,
                  ),
                  if (appState.showDropReason &&
                      book.status == BookStatus.dropped &&
                      (book.dropReason?.trim().isNotEmpty ?? false)) ...[
                    const SizedBox(height: 4),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
            if (appState.showRowChevron)
              const Padding(
                padding: EdgeInsets.only(top: 14),
                child: Icon(
                  Icons.chevron_right_rounded,
                  color: Colors.grey,
                  size: 18,
                ),
              ),
          ],
        ),
      ),
    );
  }
}

// ── Кольцо: два дополнительных вида ──
// 9  «Кольцо справа»   — то же кольцо, но справа от текста;
// 10 «Кольцо и обложка» — круглая обложка внутри кольца прогресса слева,
//                         процент прогресса уходит в чип.
class BookCardRingEnd extends StatelessWidget {
  final Book book;
  const BookCardRingEnd({super.key, required this.book});
  @override
  Widget build(BuildContext context) =>
      _RingVariantCard(book: book, ringAtEnd: true, coverInRing: false);
}

class BookCardRingCover extends StatelessWidget {
  final Book book;
  const BookCardRingCover({super.key, required this.book});
  @override
  Widget build(BuildContext context) =>
      _RingVariantCard(book: book, ringAtEnd: false, coverInRing: true);
}

// 11 «Кольцо · простой фон» — кольцо слева, фон карточки как у «Компактного»
// (обычный цвет карточки, без подсветки статусом и без рамки).
class BookCardRingPlain extends StatelessWidget {
  final Book book;
  const BookCardRingPlain({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _RingVariantCard(
    book: book,
    ringAtEnd: false,
    coverInRing: false,
    plainBg: true,
  );
}

class _RingVariantCard extends StatelessWidget {
  final Book book;
  final bool ringAtEnd, coverInRing, plainBg;
  const _RingVariantCard({
    required this.book,
    required this.ringAtEnd,
    required this.coverInRing,
    this.plainBg = false,
  });

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0);
    final ringColor = prog?.color ?? sc;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    // обложка в центре кольца — только если она у тайтла есть
    final coverCenter =
        coverInRing &&
        ((book.localImagePath?.isNotEmpty ?? false) ||
            (book.coverUrl?.isNotEmpty ?? false));
    final fmt = _cardFormatTag(book);
    final metrics = _cardMetrics(book).join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    final ringSize = coverInRing ? 58.0 : 50.0;

    Widget ring() => SizedBox(
      width: ringSize,
      height: ringSize,
      child: Stack(
        alignment: Alignment.center,
        children: [
          if (coverCenter)
            Container(
              margin: const EdgeInsets.all(6),
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: book.coverColor,
              ),
              clipBehavior: Clip.antiAlias,
              child: SizedBox.expand(
                child: BookCardCover(book: book)._cover(context),
              ),
            ),
          SizedBox.expand(
            child: CircularProgressIndicator(
              value: value,
              strokeWidth: 4,
              backgroundColor: ringColor.withOpacity(0.15),
              valueColor: AlwaysStoppedAnimation(ringColor),
            ),
          ),
          if (coverCenter)
            const SizedBox.shrink()
          else if (prog != null)
            Text(
              '${(value * 100).round()}%',
              style: GoogleFonts.plusJakartaSans(
                fontSize: 11,
                fontWeight: FontWeight.w800,
              ),
            )
          else
            Icon(BookCardRing._statusIcon(book.status), size: 20, color: sc),
        ],
      ),
    );

    Widget chip(String text, Color color) => Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: color.withOpacity(0.13),
        borderRadius: BorderRadius.circular(_uiRadius(6)),
      ),
      child: Text(text, style: _T.ratingBadge.copyWith(color: color)),
    );

    final textColumn = Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          book.title,
          style: _T.cardTitle,
          maxLines: appState.cardTitleLines,
          overflow: TextOverflow.ellipsis,
        ),
        const SizedBox(height: 6),
        Wrap(
          spacing: 5,
          runSpacing: 4,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            if (appState.showStatusLabel)
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
                decoration: BoxDecoration(
                  color: sc.withOpacity(0.14),
                  borderRadius: BorderRadius.circular(_uiRadius(6)),
                ),
                child: Text(
                  book.status.label,
                  style: _T.statusMeta.copyWith(color: sc),
                ),
              ),
            if (fmt != null) _Badge(fmt.$1, fmt.$2),
            if (book.isOngoing && !appState.hideOngoingTag)
              _Badge('Онг.', appState.tagOngoing),
            if (ratingStr.isNotEmpty) chip(ratingStr, appState.accent),
            // процент уходит в чип, раз центр кольца занят обложкой
            if (coverCenter && prog != null)
              chip('${(value * 100).round()}%', ringColor),
            if (appState.showReviewCount && book.reviews.isNotEmpty)
              _ReviewCountChip(book.reviews.length),
          ],
        ),
        ..._cardMetaWithBookmark(
          metrics.isNotEmpty
              ? Text(
                  metrics,
                  style: _T.meta,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                )
              : null,
          bookmark,
          gap: 6,
        ),
        if (appState.showDropReason &&
            book.status == BookStatus.dropped &&
            (book.dropReason?.trim().isNotEmpty ?? false)) ...[
          const SizedBox(height: 4),
          _DropReasonRow(book.dropReason!.trim()),
        ],
      ],
    );

    final chevron = appState.showRowChevron
        ? const Padding(
            padding: EdgeInsets.only(left: 2),
            child: Icon(
              Icons.chevron_right_rounded,
              color: Colors.grey,
              size: 18,
            ),
          )
        : null;

    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: EdgeInsets.symmetric(horizontal: kP, vertical: plainBg ? 3 : 4),
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(
          color: plainBg
              ? Theme.of(context).cardColor
              : Color.alphaBlend(
                  sc.withOpacity(0.06),
                  Theme.of(context).cardColor,
                ),
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: plainBg ? null : Border.all(color: sc.withOpacity(0.18)),
        ),
        child: Row(
          crossAxisAlignment: ringAtEnd
              ? CrossAxisAlignment.center
              : CrossAxisAlignment.start,
          children: ringAtEnd
              ? [
                  Expanded(child: textColumn),
                  const SizedBox(width: 12),
                  ring(),
                  if (chevron != null) chevron,
                ]
              : [
                  ring(),
                  const SizedBox(width: 12),
                  Expanded(child: textColumn),
                  if (chevron != null)
                    Padding(
                      padding: EdgeInsets.only(top: (ringSize - 18) / 2),
                      child: chevron,
                    ),
                ],
        ),
      ),
    );
  }
}

// ── «ДВЕ СТРОКИ»: три варианта, в каждом ровно две строки текста ──
class BookCardTwoCover extends StatelessWidget {
  final Book book;
  const BookCardTwoCover({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _TwoLineCard(book: book, variant: 0);
}

class BookCardTwoDot extends StatelessWidget {
  final Book book;
  const BookCardTwoDot({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _TwoLineCard(book: book, variant: 1);
}

class BookCardTwoChips extends StatelessWidget {
  final Book book;
  const BookCardTwoChips({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _TwoLineCard(book: book, variant: 2);
}

class _TwoLineCard extends StatelessWidget {
  final Book book;
  final int variant; // 0 — с обложкой, 1 — точка и прогресс, 2 — чипы
  const _TwoLineCard({required this.book, required this.variant});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final metrics = _cardMetrics(book).join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    final hasCover =
        (book.localImagePath?.isNotEmpty ?? false) ||
        (book.coverUrl?.isNotEmpty ?? false);

    Widget ratingBox() => Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: appState.accent.withOpacity(0.12),
        borderRadius: BorderRadius.circular(_uiRadius(6)),
      ),
      child: Text(
        ratingStr,
        style: _T.ratingBadge.copyWith(color: appState.accent),
      ),
    );

    Widget titleRow({Widget? trailing}) => Row(
      children: [
        Expanded(
          child: Text(
            book.title,
            style: _T.cardTitle,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
        ),
        if (trailing != null) ...[const SizedBox(width: 6), trailing],
      ],
    );

    // статистика всегда прижата вправо
    Widget metaText() => Align(
      alignment: Alignment.centerRight,
      child: Text(
        metrics,
        style: _T.meta,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
        textAlign: TextAlign.right,
      ),
    );

    Widget bookmarkInline() => Padding(
      padding: const EdgeInsets.only(left: 8),
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 110),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.bookmark_rounded, size: 11, color: appState.accent),
            const SizedBox(width: 3),
            Flexible(
              child: Text(
                bookmark,
                style: _T.bookmark.copyWith(color: appState.accent),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
            ),
          ],
        ),
      ),
    );

    Widget body;
    Widget? leading;
    if (variant == 0) {
      // обложка слева; строка 2: статус · формат · метрики
      if (hasCover) {
        leading = Container(
          width: 36,
          height: 50,
          margin: const EdgeInsets.only(right: 11),
          decoration: BoxDecoration(
            color: book.coverColor,
            borderRadius: BorderRadius.circular(_uiRadius(6)),
          ),
          clipBehavior: Clip.antiAlias,
          child: BookCardCover(book: book)._cover(context),
        );
      } else {
        leading = Container(
          width: 3,
          height: 40,
          margin: const EdgeInsets.only(right: 11),
          decoration: BoxDecoration(
            color: sc,
            borderRadius: BorderRadius.circular(_uiRadius(2)),
          ),
        );
      }
      body = Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          titleRow(trailing: ratingStr.isNotEmpty ? ratingBox() : null),
          const SizedBox(height: 5),
          Row(
            children: [
              if (appState.showStatusLabel) ...[
                Text(
                  book.status.label,
                  style: _T.statusMeta.copyWith(color: sc),
                ),
                const SizedBox(width: 6),
              ],
              if (fmt != null) ...[
                _Badge(fmt.$1, fmt.$2),
                const SizedBox(width: 6),
              ],
              if (book.isOngoing && !appState.hideOngoingTag) ...[
                _Badge('Онг.', appState.tagOngoing),
                const SizedBox(width: 6),
              ],
              if (bookmark.isNotEmpty) bookmarkInline(),
              Expanded(child: metaText()),
            ],
          ),
        ],
      );
    } else if (variant == 1) {
      // точка статуса; справа процент; снизу тонкая полоса прогресса
      leading = Container(
        width: 9,
        height: 9,
        margin: const EdgeInsets.only(right: 11),
        decoration: BoxDecoration(color: sc, shape: BoxShape.circle),
      );
      body = Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          titleRow(
            trailing: prog != null
                ? Text(
                    '${(prog.value * 100).round()}%',
                    style: _T.ratingBadge.copyWith(color: prog.color),
                  )
                : (ratingStr.isNotEmpty ? ratingBox() : null),
          ),
          const SizedBox(height: 5),
          Row(
            children: [
              if (fmt != null) ...[
                _Badge(fmt.$1, fmt.$2),
                const SizedBox(width: 6),
              ],
              if (book.isOngoing && !appState.hideOngoingTag) ...[
                _Badge('Онг.', appState.tagOngoing),
                const SizedBox(width: 6),
              ],
              if (prog != null && ratingStr.isNotEmpty) ...[
                ratingBox(),
                const SizedBox(width: 6),
              ],
              if (bookmark.isNotEmpty) bookmarkInline(),
              Expanded(child: metaText()),
            ],
          ),
          if (prog != null) ...[
            const SizedBox(height: 7),
            ClipRRect(
              borderRadius: BorderRadius.circular(_uiRadius(2)),
              child: LinearProgressIndicator(
                value: prog.value,
                minHeight: 3,
                backgroundColor: prog.color.withOpacity(0.15),
                valueColor: AlwaysStoppedAnimation(prog.color),
              ),
            ),
          ],
        ],
      );
    } else {
      // строка 2 — чипы статуса и формата, метрики и оценка справа
      body = Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          titleRow(),
          const SizedBox(height: 6),
          Row(
            children: [
              if (appState.showStatusLabel) ...[
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 7,
                    vertical: 2,
                  ),
                  decoration: BoxDecoration(
                    color: sc.withOpacity(0.14),
                    borderRadius: BorderRadius.circular(_uiRadius(6)),
                  ),
                  child: Text(
                    book.status.label,
                    style: _T.statusMeta.copyWith(color: sc),
                  ),
                ),
                const SizedBox(width: 5),
              ],
              if (fmt != null) ...[
                _Badge(fmt.$1, fmt.$2),
                const SizedBox(width: 6),
              ],
              if (book.isOngoing && !appState.hideOngoingTag) ...[
                _Badge('Онг.', appState.tagOngoing),
                const SizedBox(width: 6),
              ],
              if (ratingStr.isNotEmpty) ...[
                ratingBox(),
                const SizedBox(width: 6),
              ],
              if (bookmark.isNotEmpty) bookmarkInline(),
              Expanded(child: metaText()),
            ],
          ),
        ],
      );
    }

    return GestureDetector(
      onTap: () => _openBookFromCard(context, book),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 3),
        padding: EdgeInsets.symmetric(
          horizontal: 12,
          vertical: variant == 0 && hasCover ? 9 : 11,
        ),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: Row(
          children: [
            if (leading != null) leading,
            Expanded(child: body),
            if (appState.showRowChevron)
              const Padding(
                padding: EdgeInsets.only(left: 4),
                child: Icon(
                  Icons.chevron_right_rounded,
                  color: Colors.grey,
                  size: 18,
                ),
              ),
          ],
        ),
      ),
    );
  }
}

// ── «ЦИФРЫ» — два новых варианта: плитка и полоса прогресса ──
class BookCardNumTile extends StatelessWidget {
  final Book book;
  const BookCardNumTile({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _NumCard(book: book, tile: true);
}

class BookCardNumBar extends StatelessWidget {
  final Book book;
  const BookCardNumBar({super.key, required this.book});
  @override
  Widget build(BuildContext context) => _NumCard(book: book, tile: false);
}

class _NumCard extends StatelessWidget {
  final Book book;
  final bool
  tile; // true — число в цветной плитке, false — полоса прогресса снизу
  const _NumCard({required this.book, required this.tile});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final String bigNum;
    final String? bigLabel; // у слов подписи нет
    if (book.isVN) {
      bigNum = '${book.endingsRead ?? 0}';
      bigLabel = 'концовок';
    } else if (book.isAudio) {
      bigNum = '${book.effectiveVolumes}';
      bigLabel = 'томов';
    } else {
      bigNum = fmtNum(book.effectiveWords);
      bigLabel = null;
    }
    final vol = book.volumeLabel();
    final second = <String>[
      if (!book.isVN &&
          !book.isAudio &&
          (book.countVolumes || book.isHybridFormat) &&
          vol.isNotEmpty)
        vol,
      if ((book.isWeb || book.isHybridFormat) && appState.showWebChapters)
        book.chapterLabel(),
    ].join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';

    final left = Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        Text(
          book.title,
          style: _T.cardTitle,
          maxLines: appState.cardTitleLines,
          overflow: TextOverflow.ellipsis,
        ),
        const SizedBox(height: 5),
        Wrap(
          spacing: 6,
          runSpacing: 3,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            if (appState.showStatusLabel)
              Text(book.status.label, style: _T.statusMeta.copyWith(color: sc)),
            if (fmt != null) _Badge(fmt.$1, fmt.$2),
            if (book.isOngoing && !appState.hideOngoingTag)
              _Badge('Онг.', appState.tagOngoing),
            if (appState.showReviewCount && book.reviews.isNotEmpty)
              _ReviewCountChip(book.reviews.length),
          ],
        ),
        if (bookmark.isNotEmpty) ...[
          const SizedBox(height: 4),
          _cardBookmarkLine(bookmark),
        ],
        if (_cardHasDrop(book)) ...[
          const SizedBox(height: 4),
          _DropReasonRow(book.dropReason!.trim()),
        ],
      ],
    );

    final bigText = FittedBox(
      fit: BoxFit.scaleDown,
      child: Text(
        bigNum,
        style: GoogleFonts.plusJakartaSans(
          fontSize: tile ? 20 : 22,
          fontWeight: FontWeight.w900,
          letterSpacing: -0.5,
          color: appState.accent,
        ),
      ),
    );

    final Widget right;
    if (tile) {
      right = ConstrainedBox(
        constraints: const BoxConstraints(minWidth: 78, maxWidth: 112),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
          decoration: BoxDecoration(
            color: appState.accent.withOpacity(0.11),
            borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              bigText,
              if (bigLabel != null) Text(bigLabel, style: _T.meta),
              if (second.isNotEmpty) ...[
                const SizedBox(height: 3),
                Text(
                  second,
                  style: _T.meta,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ],
              if (ratingStr.isNotEmpty) ...[
                const SizedBox(height: 3),
                Text(
                  ratingStr,
                  style: _T.ratingBadge.copyWith(color: appState.accent),
                ),
              ],
            ],
          ),
        ),
      );
    } else {
      right = ConstrainedBox(
        constraints: const BoxConstraints(minWidth: 62, maxWidth: 108),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            bigText,
            if (bigLabel != null) Text(bigLabel, style: _T.meta),
            if (second.isNotEmpty)
              Text(
                second,
                style: _T.meta,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
            if (ratingStr.isNotEmpty)
              Text(
                ratingStr,
                style: _T.ratingBadge.copyWith(color: appState.accent),
              ),
          ],
        ),
      );
    }

    return GestureDetector(
      onTap: () => _openBookFromCard(context, book),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        clipBehavior: Clip.antiAlias,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Padding(
              padding: EdgeInsets.fromLTRB(14, 11, tile ? 11 : 14, 11),
              child: IntrinsicHeight(
                child: Row(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    if (tile)
                      Center(
                        child: Container(
                          width: 3,
                          height: 40,
                          decoration: BoxDecoration(
                            color: sc,
                            borderRadius: BorderRadius.circular(_uiRadius(2)),
                          ),
                        ),
                      ),
                    if (tile) const SizedBox(width: 11),
                    Expanded(child: left),
                    const SizedBox(width: 10),
                    right,
                  ],
                ),
              ),
            ),
            if (!tile)
              LinearProgressIndicator(
                value:
                    prog?.value ??
                    (book.status == BookStatus.completed ? 1.0 : 0.0),
                minHeight: 3,
                backgroundColor: (prog?.color ?? sc).withOpacity(0.14),
                valueColor: AlwaysStoppedAnimation(prog?.color ?? sc),
              ),
          ],
        ),
      ),
    );
  }
}

// ── общие куски для карточек «Тикет», «Градиент», «Цифры» ──
Widget _cardBookmarkLine(String text) => Row(
  children: [
    Icon(Icons.bookmark_rounded, size: 11, color: appState.accent),
    const SizedBox(width: 3),
    Expanded(
      child: Text(
        text,
        style: _T.bookmark.copyWith(color: appState.accent),
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
    ),
  ],
);

// Метрики + закладка с учётом настройки «Расположение закладки»:
// 0 — отдельной строкой снизу, 1 — в одном ряду с метриками.
List<Widget> _cardMetaWithBookmark(
  Widget? metrics,
  String bookmark, {
  double gap = 4,
}) {
  final hasBookmark = bookmark.isNotEmpty;
  final inline =
      metrics != null && hasBookmark && appState.bookmarkPosition == 1;
  if (inline) {
    return [
      SizedBox(height: gap),
      Row(
        children: [
          Flexible(child: metrics),
          const SizedBox(width: 10),
          Icon(Icons.bookmark_rounded, size: 11, color: appState.accent),
          const SizedBox(width: 3),
          Flexible(
            child: Text(
              bookmark,
              style: _T.bookmark.copyWith(color: appState.accent),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
      ),
    ];
  }
  return [
    if (metrics != null) ...[SizedBox(height: gap), metrics],
    if (hasBookmark) ...[
      const SizedBox(height: 4),
      _cardBookmarkLine(bookmark),
    ],
  ];
}

// Компактная закладка для Wrap (карточка «Цифры»): не шире maxWidth.
Widget _cardBookmarkChip(String text, {double maxWidth = 150}) =>
    ConstrainedBox(
      constraints: BoxConstraints(maxWidth: maxWidth),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(Icons.bookmark_rounded, size: 11, color: appState.accent),
          const SizedBox(width: 3),
          Flexible(
            child: Text(
              text,
              style: _T.bookmark.copyWith(color: appState.accent),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
      ),
    );

void _openBookFromCard(BuildContext context, Book book) => Navigator.push(
  context,
  _route(
    appState.enableTitleDetails
        ? TitleDetailsPage(id: book.id, isAdapt: false)
        : AddEditBookScreen(book: book),
  ),
);

bool _cardHasDrop(Book book) =>
    appState.showDropReason &&
    book.status == BookStatus.dropped &&
    (book.dropReason?.trim().isNotEmpty ?? false);

// ── «ТИКЕТ»: цветной штамп слева (оценка или буква), справа данные ──
class BookCardTicket extends StatelessWidget {
  final Book book;
  const BookCardTicket({super.key, required this.book});

  static IconData _statusIcon(BookStatus s) => switch (s) {
    BookStatus.planned => Icons.schedule_rounded,
    BookStatus.reading => Icons.auto_stories_rounded,
    BookStatus.paused => Icons.pause_rounded,
    BookStatus.completed => Icons.check_rounded,
    BookStatus.dropped => Icons.close_rounded,
  };

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final t = book.title.trim();
    final stamp = ratingStr.isNotEmpty
        ? ratingStr
        : (t.isEmpty ? '?' : String.fromCharCode(t.runes.first).toUpperCase());
    final fmt = _cardFormatTag(book);
    final metrics = _cardMetrics(book).join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    return GestureDetector(
      onTap: () => _openBookFromCard(context, book),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        clipBehavior: Clip.antiAlias,
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: IntrinsicHeight(
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Container(
                width: 56,
                color: sc.withOpacity(0.15),
                padding: const EdgeInsets.symmetric(horizontal: 4, vertical: 8),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    FittedBox(
                      fit: BoxFit.scaleDown,
                      child: Text(
                        stamp,
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 19,
                          fontWeight: FontWeight.w900,
                          color: sc,
                        ),
                      ),
                    ),
                    const SizedBox(height: 4),
                    Icon(_statusIcon(book.status), size: 14, color: sc),
                  ],
                ),
              ),
              Expanded(
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(12, 10, 8, 10),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        book.title,
                        style: _T.cardTitle,
                        maxLines: appState.cardTitleLines,
                        overflow: TextOverflow.ellipsis,
                      ),
                      const SizedBox(height: 5),
                      Wrap(
                        spacing: 5,
                        runSpacing: 4,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          if (appState.showStatusLabel)
                            Text(
                              book.status.label,
                              style: _T.statusMeta.copyWith(color: sc),
                            ),
                          if (fmt != null) _Badge(fmt.$1, fmt.$2),
                          if (book.isOngoing && !appState.hideOngoingTag)
                            _Badge('Онг.', appState.tagOngoing),
                          if (appState.showReviewCount &&
                              book.reviews.isNotEmpty)
                            _ReviewCountChip(book.reviews.length),
                        ],
                      ),
                      ..._cardMetaWithBookmark(
                        metrics.isNotEmpty
                            ? Text(
                                metrics,
                                style: _T.meta,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                              )
                            : null,
                        bookmark,
                        gap: 5,
                      ),
                      if (_cardHasDrop(book)) ...[
                        const SizedBox(height: 4),
                        _DropReasonRow(book.dropReason!.trim()),
                      ],
                    ],
                  ),
                ),
              ),
              if (appState.showRowChevron)
                const Padding(
                  padding: EdgeInsets.only(right: 6),
                  child: Icon(
                    Icons.chevron_right_rounded,
                    color: Colors.grey,
                    size: 18,
                  ),
                ),
            ],
          ),
        ),
      ),
    );
  }
}

// ── «ГРАДИЕНТ»: подсветка цветом статуса слева и полоска прогресса снизу ──
class BookCardGlow extends StatelessWidget {
  final Book book;
  const BookCardGlow({super.key, required this.book});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final cardColor = Theme.of(context).cardColor;
    final prog = BookCardDetailed(book: book)._progress;
    final barValue =
        prog?.value ?? (book.status == BookStatus.completed ? 1.0 : null);
    final barColor = prog?.color ?? sc;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final metrics = _cardMetrics(book).join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    return GestureDetector(
      onTap: () => _openBookFromCard(context, book),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        clipBehavior: Clip.antiAlias,
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          gradient: appState.notAiUi ? null : LinearGradient(
            begin: Alignment.centerLeft,
            end: Alignment.centerRight,
            colors: [sc.withOpacity(0.22), cardColor],
            stops: const [0.0, 0.75],
          ),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(14, 11, 12, 10),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      if (appState.showStatusLabel)
                        Text(
                          book.status.label.toUpperCase(),
                          style: _T.statusMeta.copyWith(
                            color: sc,
                            fontSize: 10,
                            letterSpacing: 0.6,
                          ),
                        ),
                      if (fmt != null) ...[
                        if (appState.showStatusLabel) const SizedBox(width: 8),
                        Text(
                          fmt.$1.toUpperCase(),
                          style: _T.statusMeta.copyWith(
                            color: fmt.$2,
                            fontSize: 10,
                            letterSpacing: 0.6,
                          ),
                        ),
                      ],
                      if (book.isOngoing && !appState.hideOngoingTag) ...[
                        const SizedBox(width: 8),
                        Text(
                          'ОНГ.',
                          style: _T.statusMeta.copyWith(
                            color: appState.tagOngoing,
                            fontSize: 10,
                            letterSpacing: 0.6,
                          ),
                        ),
                      ],
                      const Spacer(),
                      if (appState.showReviewCount &&
                          book.reviews.isNotEmpty) ...[
                        _ReviewCountChip(book.reviews.length),
                        const SizedBox(width: 6),
                      ],
                      if (ratingStr.isNotEmpty)
                        Text(
                          ratingStr,
                          style: _T.ratingBadge.copyWith(
                            color: appState.accent,
                            fontSize: 12,
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 5),
                  Text(
                    book.title,
                    style: _T.cardTitle.copyWith(fontSize: 15.5),
                    maxLines: appState.cardTitleLines,
                    overflow: TextOverflow.ellipsis,
                  ),
                  ..._cardMetaWithBookmark(
                    metrics.isNotEmpty
                        ? Text(
                            metrics,
                            style: _T.meta,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          )
                        : null,
                    bookmark,
                  ),
                  if (_cardHasDrop(book)) ...[
                    const SizedBox(height: 4),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
            if (barValue != null)
              LinearProgressIndicator(
                value: barValue,
                minHeight: 3,
                backgroundColor: barColor.withOpacity(0.12),
                valueColor: AlwaysStoppedAnimation(barColor),
              ),
          ],
        ),
      ),
    );
  }
}

// ── «ЦИФРЫ»: слева название, справа крупное число (слова / тома / концовки) ──
class BookCardStats extends StatelessWidget {
  final Book book;
  const BookCardStats({super.key, required this.book});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final fmt = _cardFormatTag(book);
    final String bigNum;
    final String? bigLabel; // у слов подписи нет — просто число
    if (book.isVN) {
      bigNum = '${book.endingsRead ?? 0}';
      bigLabel = 'концовок';
    } else if (book.isAudio) {
      bigNum = '${book.effectiveVolumes}';
      bigLabel = 'томов';
    } else {
      bigNum = fmtNum(book.effectiveWords);
      bigLabel = null;
    }
    final vol = book.volumeLabel();
    final second = <String>[
      if (!book.isVN &&
          !book.isAudio &&
          (book.countVolumes || book.isHybridFormat) &&
          vol.isNotEmpty)
        vol,
      if ((book.isWeb || book.isHybridFormat) && appState.showWebChapters)
        book.chapterLabel(),
    ].join('  ·  ');
    final bookmark = appState.showBookmarks
        ? book.currentBookmark?.trim() ?? ''
        : '';
    return GestureDetector(
      onTap: () => _openBookFromCard(context, book),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
        padding: const EdgeInsets.fromLTRB(14, 11, 12, 11),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: IntrinsicHeight(
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Center(
                child: Container(
                  width: 3,
                  height: 40,
                  decoration: BoxDecoration(
                    color: sc,
                    borderRadius: BorderRadius.circular(_uiRadius(2)),
                  ),
                ),
              ),
              const SizedBox(width: 11),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      book.title,
                      style: _T.cardTitle,
                      maxLines: appState.cardTitleLines,
                      overflow: TextOverflow.ellipsis,
                    ),
                    const SizedBox(height: 4),
                    Wrap(
                      spacing: 8,
                      runSpacing: 2,
                      crossAxisAlignment: WrapCrossAlignment.center,
                      children: [
                        if (appState.showStatusLabel)
                          Text(
                            book.status.label,
                            style: _T.statusMeta.copyWith(color: sc),
                          ),
                        if (fmt != null) _Badge(fmt.$1, fmt.$2),
                        if (book.isOngoing && !appState.hideOngoingTag)
                          _Badge('Онг.', appState.tagOngoing),
                        if (bookmark.isNotEmpty &&
                            appState.bookmarkPosition == 1)
                          _cardBookmarkChip(bookmark),
                      ],
                    ),
                    if (bookmark.isNotEmpty &&
                        appState.bookmarkPosition != 1) ...[
                      const SizedBox(height: 4),
                      _cardBookmarkLine(bookmark),
                    ],
                    if (_cardHasDrop(book)) ...[
                      const SizedBox(height: 4),
                      _DropReasonRow(book.dropReason!.trim()),
                    ],
                  ],
                ),
              ),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 10),
                child: appState.showStatsDivider
                    ? VerticalDivider(
                        width: 1,
                        thickness: 1,
                        color: Colors.grey.withOpacity(0.2),
                      )
                    : const SizedBox(width: 1),
              ),
              ConstrainedBox(
                constraints: const BoxConstraints(minWidth: 62, maxWidth: 104),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    FittedBox(
                      fit: BoxFit.scaleDown,
                      child: Text(
                        bigNum,
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 19,
                          fontWeight: FontWeight.w900,
                          color: appState.accent,
                        ),
                      ),
                    ),
                    if (bigLabel != null) Text(bigLabel, style: _T.meta),
                    if (second.isNotEmpty) ...[
                      const SizedBox(height: 3),
                      Text(
                        second,
                        style: _T.meta,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ],
                    if (ratingStr.isNotEmpty) ...[
                      const SizedBox(height: 3),
                      Text(
                        ratingStr,
                        style: _T.ratingBadge.copyWith(color: appState.accent),
                      ),
                    ],
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

// ── НОВЫЙ «СТАНДАРТ»: цветная шапка статуса + метрики с разделителями ──
class BookCardStandard extends StatelessWidget {
  final Book book;
  const BookCardStandard({super.key, required this.book});

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final vol = book.volumeLabel();
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    final initial = book.title.trim().isNotEmpty
        ? book.title.trim()[0].toUpperCase()
        : '?';
    final hasBookmark =
        appState.showBookmarks &&
        book.currentBookmark != null &&
        book.currentBookmark!.trim().isNotEmpty;
    final isDark = Theme.of(context).brightness == Brightness.dark;

    Widget stat(IconData icon, String text) => Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icon, size: 12, color: Colors.grey),
        const SizedBox(width: 4),
        Text(text, style: _T.meta.copyWith(fontSize: 11.5)),
      ],
    );
    Widget sep() => Container(
      width: 1,
      height: 12,
      margin: const EdgeInsets.symmetric(horizontal: 10),
      color: Theme.of(context).dividerColor,
    );

    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 5),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border.all(color: sc.withOpacity(0.18)),
        ),
        clipBehavior: Clip.antiAlias,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            // ── шапка, тонированная статусом ──
            Container(
              width: double.infinity,
              padding: const EdgeInsets.fromLTRB(12, 11, 10, 11),
              color: sc.withOpacity(isDark ? 0.10 : 0.08),
              child: Row(
                children: [
                  Container(
                    width: 38,
                    height: 38,
                    decoration: BoxDecoration(
                      color: sc.withOpacity(0.18),
                      borderRadius: BorderRadius.circular(_uiRadius(11)),
                      border: Border.all(color: sc.withOpacity(0.35)),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      initial,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 16,
                        fontWeight: FontWeight.w900,
                        color: sc,
                      ),
                    ),
                  ),
                  const SizedBox(width: 11),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          book.title,
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 14.5,
                            fontWeight: FontWeight.w800,
                            letterSpacing: -0.2,
                          ),
                          maxLines: appState.cardTitleLines,
                          overflow: TextOverflow.ellipsis,
                        ),
                        const SizedBox(height: 3),
                        Wrap(
                          spacing: 5,
                          runSpacing: 3,
                          crossAxisAlignment: WrapCrossAlignment.center,
                          children: [
                            Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Container(
                                  width: 6,
                                  height: 6,
                                  decoration: BoxDecoration(
                                    color: sc,
                                    shape: BoxShape.circle,
                                  ),
                                ),
                                if (appState.showStatusLabel) ...[
                                  const SizedBox(width: 5),
                                  Text(
                                    book.status.label,
                                    style: _T.statusMeta.copyWith(color: sc),
                                  ),
                                ],
                              ],
                            ),
                            if (book.isVN) _Badge('VN', appState.tagVN),
                            if (book.isAudio)
                              _Badge('Аудио', appState.tagAudio),
                            if (book.isHybridFormat)
                              _Badge('LN+WN', appState.tagHybrid),
                            if (book.isSeries && !book.isHybridFormat)
                              _Badge('Серия', appState.tagSeries),
                            if (book.isWeb && !book.isHybridFormat)
                              _Badge('Веб', appState.tagWeb),
                            if (book.isSingle)
                              _Badge('Сингл', appState.tagSingle),
                            if (book.isOngoing && !appState.hideOngoingTag)
                              _Badge('Онг.', appState.tagOngoing),
                          ],
                        ),
                      ],
                    ),
                  ),
                  if (ratingStr.isNotEmpty)
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 6,
                        vertical: 2,
                      ),
                      decoration: BoxDecoration(
                        color: appState.accent.withOpacity(0.14),
                        borderRadius: BorderRadius.circular(_uiRadius(6)),
                      ),
                      child: Text(
                        ratingStr,
                        style: _T.ratingBadge.copyWith(color: appState.accent),
                      ),
                    ),
                  if (appState.showReviewCount && book.reviews.isNotEmpty) ...[
                    const SizedBox(width: 5),
                    _ReviewCountChip(book.reviews.length),
                  ],
                  if (appState.showRowChevron)
                    const Padding(
                      padding: EdgeInsets.only(left: 2),
                      child: Icon(
                        Icons.chevron_right_rounded,
                        color: Colors.grey,
                        size: 18,
                      ),
                    ),
                ],
              ),
            ),
            // ── тело карточки ──
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 10, 12, 11),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  if (appState.enableAdaptationStart &&
                      ((book.startVolume != null &&
                              (book.isSeries || book.isSingle)) ||
                          (book.startChapter != null &&
                              (book.isWeb || book.isHybridFormat)))) ...[
                    Wrap(
                      spacing: 5,
                      runSpacing: 4,
                      children: [
                        if (book.startVolume != null &&
                            (book.isSeries || book.isSingle))
                          _Badge(
                            'Старт: т. ${book.startVolume}',
                            appState.cReading,
                          ),
                        if (book.startChapter != null &&
                            (book.isWeb || book.isHybridFormat))
                          _Badge(
                            'Старт: гл. ${book.startChapter}',
                            appState.cReading,
                          ),
                      ],
                    ),
                    const SizedBox(height: 9),
                  ],
                  Row(
                    children: [
                      if (!book.isVN && !book.isAudio)
                        stat(
                          Icons.text_fields_rounded,
                          hasTotalWords
                              ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
                              : '${fmtNum(book.effectiveWords)} сл.',
                        ),
                      if (book.isVN)
                        stat(
                          Icons.videogame_asset_rounded,
                          book.endingsLabel(),
                        ),
                      if ((book.countVolumes || book.isHybridFormat) &&
                          vol.isNotEmpty) ...[
                        sep(),
                        stat(Icons.layers_rounded, vol),
                      ],
                      if ((book.isWeb || book.isHybridFormat) &&
                          appState.showWebChapters) ...[
                        sep(),
                        stat(
                          Icons.format_list_numbered_rounded,
                          book.chapterLabel(),
                        ),
                      ],
                    ],
                  ),
                  if (hasBookmark) ...[
                    const SizedBox(height: 7),
                    Row(
                      children: [
                        Icon(
                          Icons.bookmark_rounded,
                          size: 12,
                          color: appState.accent,
                        ),
                        const SizedBox(width: 4),
                        Expanded(
                          child: Text(
                            book.currentBookmark!,
                            style: _T.bookmark.copyWith(color: appState.accent),
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  ],
                  if (appState.showDropReason &&
                      book.status == BookStatus.dropped &&
                      (book.dropReason?.trim().isNotEmpty ?? false)) ...[
                    const SizedBox(height: 7),
                    _DropReasonRow(book.dropReason!.trim()),
                  ],
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class BookCardDetailed extends StatelessWidget {
  final Book book;
  const BookCardDetailed({super.key, required this.book});

  static double _pct(int cur, int total) {
    if (total <= 0) return 0;
    final p = cur / total;
    return p < 0 ? 0 : (p > 1 ? 1 : p);
  }

  ({double value, String label, Color color})? get _progress {
    if (book.isVN) {
      final t = book.endingsTotal;
      if (t != null && t > 0) {
        return (
          value: _pct(book.endingsRead ?? 0, t),
          label: 'Концовки: ${book.endingsRead ?? 0}/$t',
          color: appState.cCompleted,
        );
      }
      return null;
    }
    final tw = book.totalWordsInBook;
    if (appState.enableTotalWords && tw != null && tw > 0) {
      return (
        value: _pct(book.effectiveWords, tw),
        label: 'Слова: ${fmtNum(book.effectiveWords)} / ${fmtNum(tw)}',
        color: appState.accent,
      );
    }
    if ((book.countVolumes || book.isHybridFormat) &&
        book.totalVolumesInSeries != null &&
        book.totalVolumesInSeries! > 0) {
      return (
        value: _pct(book.effectiveVolumes, book.totalVolumesInSeries!),
        label: 'Тома: ${book.volumeLabel()}',
        color: book.status.color,
      );
    }
    if (book.isWeb || book.isHybridFormat) {
      final c = book.isHybridFormat ? book.hybridWebChapters : book.webChapters;
      final t = book.isHybridFormat
          ? book.hybridTotalWebChapters
          : book.totalWebChapters;
      if (t != null && t > 0) {
        return (
          value: _pct(c ?? 0, t),
          label: 'Главы: ${book.chapterLabel()}',
          color: appState.tagWeb,
        );
      }
    }
    return null;
  }

  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final vol = book.volumeLabel();
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    final prog = _progress;
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: book.id, isAdapt: false)
              : AddEditBookScreen(book: book),
        ),
      ),
      onLongPress: () => _confirmDelete(context, book),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 5),
        padding: const EdgeInsets.fromLTRB(14, 12, 14, 13),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border(
            left: BorderSide(color: sc.withOpacity(0.55), width: 3),
          ),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 3,
                  ),
                  decoration: BoxDecoration(
                    color: sc.withOpacity(0.14),
                    borderRadius: BorderRadius.circular(_uiRadius(6)),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Container(
                        width: 6,
                        height: 6,
                        decoration: BoxDecoration(
                          color: sc,
                          shape: BoxShape.circle,
                        ),
                      ),
                      if (appState.showStatusLabel) ...[
                        const SizedBox(width: 5),
                        Text(
                          book.status.label,
                          style: _T.statusMeta.copyWith(color: sc),
                        ),
                      ],
                    ],
                  ),
                ),
                const SizedBox(width: 6),
                Expanded(
                  child: Wrap(
                    spacing: 5,
                    runSpacing: 4,
                    children: [
                      if (book.isVN) _Badge('VN', appState.tagVN),
                      if (book.isAudio) _Badge('Аудио', appState.tagAudio),
                      if (book.isHybridFormat)
                        _Badge('LN+WN', appState.tagHybrid),
                      if (book.isSeries && !book.isHybridFormat)
                        _Badge('Серия', appState.tagSeries),
                      if (book.isWeb && !book.isHybridFormat)
                        _Badge('Веб', appState.tagWeb),
                      if (book.isSingle) _Badge('Сингл', appState.tagSingle),
                      if (book.isOngoing && !appState.hideOngoingTag)
                        _Badge('Онг.', appState.tagOngoing),
                      if (appState.enableAdaptationStart) ...[
                        if (book.startVolume != null &&
                            (book.isSeries || book.isSingle))
                          _Badge(
                            'Старт: т. ${book.startVolume}',
                            appState.cReading,
                          ),
                        if (book.startChapter != null &&
                            (book.isWeb || book.isHybridFormat))
                          _Badge(
                            'Старт: гл. ${book.startChapter}',
                            appState.cReading,
                          ),
                      ],
                    ],
                  ),
                ),
                if (ratingStr.isNotEmpty)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 6,
                      vertical: 2,
                    ),
                    decoration: BoxDecoration(
                      color: appState.accent.withOpacity(0.12),
                      borderRadius: BorderRadius.circular(_uiRadius(6)),
                    ),
                    child: Text(
                      ratingStr,
                      style: _T.ratingBadge.copyWith(color: appState.accent),
                    ),
                  ),
                if (appState.showReviewCount && book.reviews.isNotEmpty) ...[
                  const SizedBox(width: 6),
                  _ReviewCountChip(book.reviews.length),
                ],
              ],
            ),
            const SizedBox(height: 8),
            Text(
              book.title,
              style: _T.detailedTitle,
              maxLines: appState.cardTitleLines,
              overflow: TextOverflow.ellipsis,
            ),
            if (prog != null) ...[
              const SizedBox(height: 10),
              ClipRRect(
                borderRadius: BorderRadius.circular(_uiRadius(3)),
                child: LinearProgressIndicator(
                  value: prog.value,
                  minHeight: 5,
                  backgroundColor: prog.color.withOpacity(0.12),
                  valueColor: AlwaysStoppedAnimation(prog.color),
                ),
              ),
              const SizedBox(height: 5),
              Text(
                prog.label,
                style: _T.progressLabel.copyWith(color: prog.color),
              ),
            ],
            if (appState.showDropReason &&
                book.status == BookStatus.dropped &&
                (book.dropReason?.trim().isNotEmpty ?? false)) ...[
              const SizedBox(height: 8),
              _DropReasonRow(book.dropReason!.trim()),
            ],
            const SizedBox(height: 8),
            Row(
              children: [
                if (!book.isVN && !book.isAudio) ...[
                  const Icon(
                    Icons.text_fields_rounded,
                    size: 11,
                    color: Colors.grey,
                  ),
                  const SizedBox(width: 3),
                  Text(
                    hasTotalWords
                        ? '${fmtNum(book.effectiveWords)}/${fmtNum(book.totalWordsInBook!)} сл.'
                        : '${fmtNum(book.effectiveWords)} сл.',
                    style: _T.meta,
                  ),
                ],
                if (book.isVN) ...[
                  const Icon(
                    Icons.videogame_asset_rounded,
                    size: 11,
                    color: Colors.grey,
                  ),
                  const SizedBox(width: 3),
                  Text(book.endingsLabel(), style: _T.meta),
                ],
                if ((book.countVolumes || book.isHybridFormat) &&
                    vol.isNotEmpty &&
                    prog?.label.startsWith('Тома') != true) ...[
                  const SizedBox(width: 10),
                  const Icon(
                    Icons.layers_rounded,
                    size: 11,
                    color: Colors.grey,
                  ),
                  const SizedBox(width: 3),
                  Text(vol, style: _T.meta),
                ],
                if ((book.isWeb || book.isHybridFormat) &&
                    appState.showWebChapters &&
                    prog?.label.startsWith('Главы') != true) ...[
                  const SizedBox(width: 10),
                  const Icon(
                    Icons.format_list_numbered_rounded,
                    size: 11,
                    color: Colors.grey,
                  ),
                  const SizedBox(width: 3),
                  Text(book.chapterLabel(), style: _T.meta),
                ],
                if (appState.showBookmarks &&
                    book.currentBookmark != null &&
                    book.currentBookmark!.trim().isNotEmpty) ...[
                  const SizedBox(width: 10),
                  Icon(
                    Icons.bookmark_rounded,
                    size: 11,
                    color: appState.accent,
                  ),
                  const SizedBox(width: 3),
                  Flexible(
                    child: Text(
                      book.currentBookmark!,
                      style: _T.bookmark.copyWith(color: appState.accent),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                ],
                const Spacer(),
                if (appState.showRowChevron)
                  const Icon(
                    Icons.chevron_right_rounded,
                    color: Colors.grey,
                    size: 17,
                  ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

class _Badge extends StatelessWidget {
  final String label;
  final Color color;
  const _Badge(this.label, this.color);
  @override
  Widget build(BuildContext context) => Container(
    margin: const EdgeInsets.only(right: 2),
    padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
    decoration: BoxDecoration(
      color: color.withOpacity(0.14),
      borderRadius: BorderRadius.circular(_uiRadius(5)),
    ),
    child: Text(label, style: _T.badge.copyWith(color: color)),
  );
}

void _confirmDelete(BuildContext context, Book book) async {
  final ok = await _confirm(
    context,
    title: 'Удалить тайтл?',
    message: '«${book.title}» будет удалён без возможности восстановления.',
  );
  if (ok) appState.deleteBook(book.id);
}

// ══════════════════════════════════════════════════════════
// СПИСОК ЭКРАНИЗАЦИЙ
// ══════════════════════════════════════════════════════════
class _AdaptationList extends StatelessWidget {
  final BookStatus? filter;
  final String searchQuery;
  final Set<String> formatFilter;
  const _AdaptationList({
    this.filter,
    this.searchQuery = '',
    this.formatFilter = const {},
  });

  bool _matches(Adaptation a) {
    if (formatFilter.isEmpty) return true;
    for (final k in formatFilter) {
      final ok = switch (k) {
        'series' => !a.isMovie,
        'movie' => a.isMovie,
        'fullSeasons' => !a.isMovie && a.fullSeasons > 0,
        'watchTime' => a.watchedMinutes > 0,
        'multiSeason' => !a.isMovie && a.seasons.length > 1,
        _ => false,
      };
      if (ok) return true;
    }
    return false;
  }

  @override
  Widget build(BuildContext context) {
    var list = filter == null
        ? appState.adaptations.toList()
        : appState.adaptations.where((a) => a.status == filter).toList();
    if (searchQuery.trim().isNotEmpty) {
      final q = searchQuery.trim().toLowerCase();
      list = list.where((a) => a.title.toLowerCase().contains(q)).toList();
    }
    if (formatFilter.isNotEmpty) list = list.where(_matches).toList();
    if (filter == null && appState.sortByStatus) {
      final grouped = <Adaptation>[];
      for (final p in [0, 1, 2, 3]) {
        grouped.addAll(list.where((a) => a.status.sortPriority == p));
      }
      list
        ..clear()
        ..addAll(grouped);
    }
    if (list.isEmpty) return const _EmptyAdapt();
    return _CardGrid(
      count: list.length,
      builder: (ctx, i) => switch (appState.adCardStyle) {
        1 => AdaptationCompactCard(ad: list[i]),
        2 => AdaptationMinimalCard(ad: list[i]),
        _ => AdaptationCard(ad: list[i]),
      },
    );
  }
}

/// Экранизация «Компактная»: одна строка — название, статус и процент.
class AdaptationCompactCard extends StatelessWidget {
  final Adaptation ad;
  const AdaptationCompactCard({super.key, required this.ad});
  @override
  Widget build(BuildContext context) {
    final sc = ad.status.color;
    final isMv = ad.isMovie;
    final ep = ad.watchedEpisodes, epT = ad.totalEpisodes;
    final mv = ad.watchedMovies, mvT = ad.totalMovies;
    final pv = isMv
        ? (mvT > 0 ? (mv / mvT).clamp(0.0, 1.0) : null)
        : (epT > 0 ? (ep / epT).clamp(0.0, 1.0) : null);
    final progColor = isMv ? appState.tagSingle : appState.cCompleted;
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: ad.id, isAdapt: true)
              : AddEditAdaptScreen(adaptation: ad),
        ),
      ),
      onLongPress: () => _confirmDeleteAdapt(context, ad),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 3),
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 11),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border(
            left: BorderSide(color: sc.withOpacity(0.55), width: 3),
          ),
        ),
        child: Row(
          children: [
            Expanded(
              child: Text(
                ad.title,
                style: _T.newTitle.copyWith(fontSize: 14),
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
            ),
            if (appState.showStatusLabel) ...[
              const SizedBox(width: 8),
              Text(
                ad.status.labelAdapt,
                style: _T.statusMeta.copyWith(color: sc),
              ),
            ],
            if (pv != null) ...[
              const SizedBox(width: 10),
              Text(
                '${(pv * 100).round()}%',
                style: _T.newPercent.copyWith(color: progColor),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

/// Экранизация «Минимал»: без фона — название, данные и тонкая полоска прогресса.
class AdaptationMinimalCard extends StatelessWidget {
  final Adaptation ad;
  const AdaptationMinimalCard({super.key, required this.ad});
  @override
  Widget build(BuildContext context) {
    final sc = ad.status.color;
    final isMv = ad.isMovie;
    final ep = ad.watchedEpisodes, epT = ad.totalEpisodes;
    final mv = ad.watchedMovies, mvT = ad.totalMovies;
    final pv = isMv
        ? (mvT > 0 ? (mv / mvT).clamp(0.0, 1.0) : null)
        : (epT > 0 ? (ep / epT).clamp(0.0, 1.0) : null);
    final progColor = isMv ? appState.tagSingle : appState.cCompleted;
    final kind = isMv ? fmtMovies(mvT) : fmtSeasons(ad.seasons.length);
    final count = isMv
        ? (mvT > 0 ? '$mv/$mvT фильм.' : '$mv фильм.')
        : (epT > 0 ? '$ep/$epT сер.' : '$ep сер.');
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: ad.id, isAdapt: true)
              : AddEditAdaptScreen(adaptation: ad),
        ),
      ),
      onLongPress: () => _confirmDeleteAdapt(context, ad),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    ad.title,
                    style: _T.newTitle,
                    maxLines: appState.cardTitleLines,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                if (appState.showStatusLabel) ...[
                  const SizedBox(width: 8),
                  Text(
                    ad.status.labelAdapt,
                    style: _T.statusMeta.copyWith(color: sc),
                  ),
                ],
              ],
            ),
            const SizedBox(height: 3),
            Text('$kind · $count', style: _T.newUnit),
            if (pv != null) ...[
              const SizedBox(height: 8),
              ClipRRect(
                borderRadius: BorderRadius.circular(_uiRadius(1)),
                child: LinearProgressIndicator(
                  value: pv,
                  minHeight: 2,
                  backgroundColor: progColor.withOpacity(0.12),
                  valueColor: AlwaysStoppedAnimation(progColor),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

/// Вид карточки экранизаций (0..2).
class _AdCardStyleTile extends StatelessWidget {
  final int value;
  final String title, subtitle;
  const _AdCardStyleTile(this.value, this.title, this.subtitle);
  @override
  Widget build(BuildContext context) {
    final sel = appState.adCardStyle == value;
    return InkWell(
      onTap: () => appState.setAdCardStyle(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _EmptyAdapt extends StatelessWidget {
  const _EmptyAdapt();
  @override
  Widget build(BuildContext context) => Center(
    child: Column(
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        Container(
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(
            color: appState.accentDim,
            shape: BoxShape.circle,
          ),
          child: Icon(Icons.live_tv_rounded, size: 40, color: appState.accent),
        ),
        const SizedBox(height: 16),
        Text(
          'Экранизаций пока нет',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 17,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 6),
        Text(
          'Нажмите + чтобы добавить сериал или фильм',
          style: GoogleFonts.plusJakartaSans(fontSize: 13, color: Colors.grey),
        ),
      ],
    ),
  );
}

class AdaptationCard extends StatelessWidget {
  final Adaptation ad;
  const AdaptationCard({super.key, required this.ad});

  @override
  Widget build(BuildContext context) {
    final sc = ad.status.color;
    final isMv = ad.isMovie;
    final ep = ad.watchedEpisodes, epT = ad.totalEpisodes;
    final mv = ad.watchedMovies, mvT = ad.totalMovies;
    final ratingStr = appState.enableRating && ad.rating != null
        ? (appState.ratingScale == 5
              ? '${(ad.rating! / 2).round()}/5 ★'
              : '${ad.rating}/10 ★')
        : '';
    final pv = isMv
        ? (mvT > 0 ? (mv / mvT).clamp(0.0, 1.0) : null)
        : (epT > 0 ? (ep / epT).clamp(0.0, 1.0) : null);
    final progColor = isMv ? appState.tagSingle : appState.cCompleted;
    return GestureDetector(
      onTap: () => Navigator.push(
        context,
        _route(
          appState.enableTitleDetails
              ? TitleDetailsPage(id: ad.id, isAdapt: true)
              : AddEditAdaptScreen(adaptation: ad),
        ),
      ),
      onLongPress: () => _confirmDeleteAdapt(context, ad),
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 5),
        padding: const EdgeInsets.fromLTRB(14, 12, 14, 13),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border(
            left: BorderSide(color: sc.withOpacity(0.55), width: 3),
          ),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 3,
                  ),
                  decoration: BoxDecoration(
                    color: sc.withOpacity(0.14),
                    borderRadius: BorderRadius.circular(_uiRadius(6)),
                  ),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Container(
                        width: 6,
                        height: 6,
                        decoration: BoxDecoration(
                          color: sc,
                          shape: BoxShape.circle,
                        ),
                      ),
                      if (appState.showStatusLabel) ...[
                        const SizedBox(width: 5),
                        Text(
                          ad.status.labelAdapt,
                          style: _T.statusMeta.copyWith(color: sc),
                        ),
                      ],
                    ],
                  ),
                ),
                const SizedBox(width: 6),
                _Badge(
                  isMv ? 'Фильм' : 'Сериал',
                  isMv ? appState.tagSingle : appState.tagSeries,
                ),
                const SizedBox(width: 4),
                Text(
                  isMv ? fmtMovies(mvT) : fmtSeasons(ad.seasons.length),
                  style: _T.minimalMeta,
                ),
                const Spacer(),
                if (ratingStr.isNotEmpty)
                  Container(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 6,
                      vertical: 2,
                    ),
                    decoration: BoxDecoration(
                      color: appState.accent.withOpacity(0.12),
                      borderRadius: BorderRadius.circular(_uiRadius(6)),
                    ),
                    child: Text(
                      ratingStr,
                      style: _T.ratingBadge.copyWith(color: appState.accent),
                    ),
                  ),
                if (appState.showReviewCount && ad.reviews.isNotEmpty) ...[
                  const SizedBox(width: 6),
                  _ReviewCountChip(ad.reviews.length),
                ],
              ],
            ),
            const SizedBox(height: 8),
            Text(
              ad.title,
              style: _T.detailedTitle,
              maxLines: appState.cardTitleLines,
              overflow: TextOverflow.ellipsis,
            ),
            if (pv != null) ...[
              const SizedBox(height: 10),
              ClipRRect(
                borderRadius: BorderRadius.circular(_uiRadius(3)),
                child: LinearProgressIndicator(
                  value: pv,
                  minHeight: 5,
                  backgroundColor: progColor.withOpacity(0.12),
                  valueColor: AlwaysStoppedAnimation(progColor),
                ),
              ),
              const SizedBox(height: 5),
              Text(
                isMv ? 'Фильмы: $mv/$mvT' : 'Серии: $ep/$epT',
                style: _T.progressLabel.copyWith(color: progColor),
              ),
            ],
            const SizedBox(height: 8),
            Wrap(
              spacing: 10,
              runSpacing: 4,
              children: [
                Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(
                      isMv ? Icons.theaters_rounded : Icons.movie_rounded,
                      size: 11,
                      color: Colors.grey,
                    ),
                    const SizedBox(width: 3),
                    Text(
                      isMv
                          ? (mvT > 0 ? '$mv/$mvT фильм.' : '$mv фильм.')
                          : (epT > 0 ? '$ep/$epT сер.' : '$ep сер.'),
                      style: _T.meta,
                    ),
                  ],
                ),
                if (!isMv && appState.showSeasonInCard && ad.fullSeasons > 0)
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Icon(
                        Icons.layers_rounded,
                        size: 11,
                        color: Colors.grey,
                      ),
                      const SizedBox(width: 3),
                      Text(
                        '${ad.fullSeasons}/${ad.seasons.length} сез.',
                        style: _T.meta,
                      ),
                    ],
                  ),
                if (appState.showWatchTime && ad.watchedMinutes > 0)
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Icon(
                        Icons.schedule_rounded,
                        size: 11,
                        color: Colors.grey,
                      ),
                      const SizedBox(width: 3),
                      Text(fmtDuration(ad.watchedMinutes), style: _T.meta),
                    ],
                  ),
                if (appState.showBookmarks &&
                    ad.currentBookmark != null &&
                    ad.currentBookmark!.trim().isNotEmpty)
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Icon(
                        Icons.bookmark_rounded,
                        size: 11,
                        color: appState.accent,
                      ),
                      const SizedBox(width: 3),
                      Flexible(
                        child: Text(
                          ad.currentBookmark!,
                          style: _T.bookmark.copyWith(color: appState.accent),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    ],
                  ),
                if (appState.showDropReason &&
                    ad.status == BookStatus.dropped &&
                    (ad.dropReason?.trim().isNotEmpty ?? false))
                  _DropReasonRow(ad.dropReason!.trim()),
                if (appState.showRowChevron)
                  const Icon(
                    Icons.chevron_right_rounded,
                    color: Colors.grey,
                    size: 17,
                  ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

void _confirmDeleteAdapt(BuildContext context, Adaptation ad) async {
  final ok = await _confirm(
    context,
    title: 'Удалить экранизацию?',
    message: '«${ad.title}» будет удалена вместе со всеми сезонами и фильмами.',
  );
  if (ok) appState.deleteAdaptation(ad.id);
}

// ══════════════════════════════════════════════════════════
// ЭКРАН ТАЙТЛА (ПОДРОБНЫЙ ПРОСМОТР)
// ══════════════════════════════════════════════════════════
class TitleDetailsPage extends StatelessWidget {
  final String id;
  final bool isAdapt;
  const TitleDetailsPage({super.key, required this.id, required this.isAdapt});

  static double _pct(int cur, int total) {
    if (total <= 0) return 0;
    final p = cur / total;
    return p < 0 ? 0 : (p > 1 ? 1 : p);
  }

  ({double value, String label, Color color})? _bookProgress(Book b) {
    if (b.isVN) {
      final t = b.endingsTotal;
      if (t != null && t > 0) {
        return (
          value: _pct(b.endingsRead ?? 0, t),
          label: 'Концовки: ${b.endingsRead ?? 0}/$t',
          color: appState.cCompleted,
        );
      }
      return null;
    }
    final tw = b.totalWordsInBook;
    if (appState.enableTotalWords && tw != null && tw > 0) {
      return (
        value: _pct(b.effectiveWords, tw),
        label: 'Слова: ${fmtNum(b.effectiveWords)} / ${fmtNum(tw)}',
        color: appState.accent,
      );
    }
    if ((b.countVolumes || b.isHybridFormat) &&
        b.totalVolumesInSeries != null &&
        b.totalVolumesInSeries! > 0) {
      return (
        value: _pct(b.effectiveVolumes, b.totalVolumesInSeries!),
        label: 'Тома: ${b.volumeLabel()}',
        color: b.status.color,
      );
    }
    if (b.isWeb || b.isHybridFormat) {
      final c = b.isHybridFormat ? b.hybridWebChapters : b.webChapters;
      final t = b.isHybridFormat
          ? b.hybridTotalWebChapters
          : b.totalWebChapters;
      if (t != null && t > 0) {
        return (
          value: _pct(c ?? 0, t),
          label: 'Главы: ${b.chapterLabel()}',
          color: appState.tagWeb,
        );
      }
    }
    return null;
  }

  Widget _infoRow(
    BuildContext context,
    IconData icon,
    String label,
    String value, {
    Color? valueColor,
  }) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 9),
    child: Row(
      children: [
        Icon(icon, size: 16, color: Colors.grey),
        const SizedBox(width: 10),
        Expanded(child: Text(label, style: _T.rowSub)),
        const SizedBox(width: 12),
        // значение — без flex, поэтому липнет к правому краю строки
        ConstrainedBox(
          constraints: BoxConstraints(
            maxWidth: MediaQuery.sizeOf(context).width * 0.55,
          ),
          child: Text(
            value,
            textAlign: TextAlign.right,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              fontWeight: FontWeight.w700,
              color: valueColor,
            ),
          ),
        ),
      ],
    ),
  );

  Widget _progressBlock(
    BuildContext context,
    double value,
    String label,
    Color color,
  ) {
    final pct = (value * 100).round();
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(kP),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border.all(color: color.withOpacity(0.25)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  label,
                  style: _T.progressLabel.copyWith(color: color),
                ),
              ),
              Text(
                '$pct%',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 15,
                  fontWeight: FontWeight.w900,
                  color: color,
                ),
              ),
            ],
          ),
          const SizedBox(height: 9),
          ClipRRect(
            borderRadius: BorderRadius.circular(_uiRadius(3)),
            child: LinearProgressIndicator(
              value: value,
              minHeight: 6,
              backgroundColor: color.withOpacity(0.12),
              valueColor: AlwaysStoppedAnimation(color),
            ),
          ),
        ],
      ),
    );
  }

  Widget _dropBlock(BuildContext context, String reason) => Container(
    width: double.infinity,
    padding: const EdgeInsets.all(kP),
    decoration: BoxDecoration(
      color: appState.cDropped.withOpacity(0.08),
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      border: Border.all(color: appState.cDropped.withOpacity(0.25)),
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(Icons.heart_broken, color: appState.cDropped, size: 17),
        const SizedBox(width: 10),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'ПОЧЕМУ БРОШЕНО',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 10,
                  fontWeight: FontWeight.w800,
                  color: appState.cDropped,
                  letterSpacing: 0.5,
                ),
              ),
              const SizedBox(height: 5),
              Text(
                reason,
                style: GoogleFonts.plusJakartaSans(fontSize: 13.5, height: 1.4),
              ),
            ],
          ),
        ),
      ],
    ),
  );

  Widget _reviewsBlock(
    BuildContext context,
    List<Review> reviews, {
    required VoidCallback onOpen,
  }) {
    final sorted = reviews.toList()
      ..sort((a, b) => b.createdAt.compareTo(a.createdAt));
    final last = sorted.isEmpty ? null : sorted.first;
    return GestureDetector(
      onTap: onOpen,
      child: Container(
        width: double.infinity,
        padding: const EdgeInsets.all(kP),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border.all(color: appState.accent.withOpacity(0.22)),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: appState.accentDim,
                    borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                  ),
                  child: Icon(
                    Icons.rate_review_rounded,
                    color: appState.accent,
                    size: 18,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    'Отзывы',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 8,
                    vertical: 3,
                  ),
                  decoration: BoxDecoration(
                    color: appState.accentDim,
                    borderRadius: BorderRadius.circular(_uiRadius(6)),
                  ),
                  child: Text(
                    '${reviews.length}',
                    style: _T.badge.copyWith(color: appState.accent),
                  ),
                ),
                const SizedBox(width: 6),
                const Icon(
                  Icons.chevron_right_rounded,
                  color: Colors.grey,
                  size: 18,
                ),
              ],
            ),
            if (last != null) ...[
              const SizedBox(height: 10),
              Text(
                '«${last.text}»',
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 12.5,
                  color: Colors.grey,
                  fontStyle: FontStyle.italic,
                  height: 1.35,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                '${last.label} · ${fmtReviewDate(last.createdAt)}',
                style: _T.minimalMeta,
              ),
            ],
          ],
        ),
      ),
    );
  }

  Widget _simpleReviewsRow(
    BuildContext context,
    List<Review> reviews, {
    required VoidCallback onOpen,
  }) {
    final sorted = reviews.toList()
      ..sort((a, b) => b.createdAt.compareTo(a.createdAt));
    final last = sorted.isEmpty ? '—' : sorted.first.text;
    return _CardGroup(
      children: [
        InkWell(
          onTap: onOpen,
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
            child: Row(
              children: [
                Text(
                  'Отзывы',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const SizedBox(width: 8),
                Text('${reviews.length}', style: _T.newPercent),
                const SizedBox(width: 10),
                Expanded(
                  child: Text(
                    last,
                    textAlign: TextAlign.right,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: _T.rowSub,
                  ),
                ),
                const SizedBox(width: 4),
                const Icon(
                  Icons.chevron_right_rounded,
                  color: Colors.grey,
                  size: 18,
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }

  Widget _bookmarkBlock(BuildContext context, String text) => Container(
    width: double.infinity,
    padding: const EdgeInsets.all(kP),
    decoration: BoxDecoration(
      color: appState.accent.withOpacity(0.08),
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      border: Border.all(color: appState.accent.withOpacity(0.25)),
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(Icons.bookmark_rounded, color: appState.accent, size: 17),
        const SizedBox(width: 10),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'ЗАКЛАДКА',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 10,
                  fontWeight: FontWeight.w800,
                  color: appState.accent,
                  letterSpacing: 0.5,
                ),
              ),
              const SizedBox(height: 5),
              Text(
                text,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w600,
                  height: 1.4,
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );

  Widget _descriptionBlock(BuildContext context, String text) => Container(
    width: double.infinity,
    padding: const EdgeInsets.all(kP),
    decoration: BoxDecoration(
      color: Theme.of(context).cardColor,
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
    
      border: appState.notAiUi
          ? Border.all(
              color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
              width: 0.7,
            )
          : null,
        ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'ОПИСАНИЕ',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 10,
            fontWeight: FontWeight.w800,
            color: Colors.grey,
            letterSpacing: 0.5,
          ),
        ),
        const SizedBox(height: 6),
        Text(
          text,
          style: GoogleFonts.plusJakartaSans(fontSize: 13.5, height: 1.4),
        ),
      ],
    ),
  );

  Widget _genresBlock(List<String> genres) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      const _SectionLabel('ЖАНРЫ'),
      Wrap(
        spacing: 8,
        runSpacing: 8,
        children: genres
            .map(
              (g) => Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 12,
                  vertical: 7,
                ),
                decoration: BoxDecoration(
                  color: appState.accent.withOpacity(0.12),
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  border: Border.all(color: appState.accent.withOpacity(0.25)),
                ),
                child: Text(
                  g,
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                    color: appState.accent,
                  ),
                ),
              ),
            )
            .toList(),
      ),
    ],
  );

  Widget _editButton(BuildContext context, Widget editor) => SizedBox(
    width: double.infinity,
    child: OutlinedButton.icon(
      onPressed: () => Navigator.push(context, _route(editor)),
      icon: Icon(Icons.edit_rounded, size: 17, color: appState.accent),
      label: Text(
        'Редактировать',
        style: GoogleFonts.plusJakartaSans(
          fontSize: 14,
          fontWeight: FontWeight.w700,
          color: appState.accent,
        ),
      ),
      style: OutlinedButton.styleFrom(
        side: BorderSide(color: appState.accent.withOpacity(0.5)),
        padding: const EdgeInsets.symmetric(vertical: 13),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kR))),
      ),
    ),
  );

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) {
      if (isAdapt) {
        final i = appState.adaptations.indexWhere((a) => a.id == id);
        if (i == -1) return const _GonePage();
        return _buildAdapt(context, appState.adaptations[i]);
      }
      final i = appState.books.indexWhere((b) => b.id == id);
      if (i == -1) return const _GonePage();
      return _buildBook(context, appState.books[i]);
    },
  );

  Widget _buildBook(BuildContext context, Book book) {
    final sc = book.status.color;
    final hasCover =
        (book.localImagePath?.isNotEmpty == true) ||
        (book.coverUrl?.isNotEmpty == true);
    final prog = _bookProgress(book);
    final hasTotalWords =
        book.totalWordsInBook != null && book.totalWordsInBook! > 0;
    final ratingStr = appState.enableRating && book.rating != null
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    final drop = book.status == BookStatus.dropped
        ? book.dropReason?.trim()
        : null;
    final author = book.author?.trim() ?? '';

    Widget? coverW;
    if (book.localImagePath?.isNotEmpty == true) {
      coverW = Image.file(
        File(book.localImagePath!),
        fit: BoxFit.cover,
        cacheWidth: 300,
      );
    } else if (book.coverUrl?.isNotEmpty == true) {
      coverW = CachedNetworkImage(
        imageUrl: book.coverUrl!,
        fit: BoxFit.cover,
        memCacheWidth: 300,
        placeholder: (_, __) => Center(
          child: CircularProgressIndicator(
            strokeWidth: 2,
            color: appState.accent,
          ),
        ),
        errorWidget: (_, __, ___) => Center(
          child: Icon(
            Icons.broken_image_rounded,
            color: Colors.grey.shade600,
            size: 28,
          ),
        ),
      );
    }

    // ── плитки со статистикой ──
    final tiles = <Widget>[];
    if (!book.isVN && !book.isAudio) {
      tiles.add(
        _StatTile(
          icon: Icons.text_fields_rounded,
          label: 'Слова',
          value: fmtNum(book.effectiveWords),
          hint: hasTotalWords ? 'из ${fmtNum(book.totalWordsInBook!)}' : null,
          color: appState.accent,
        ),
      );
    }
    if (book.isVN) {
      tiles.add(
        _StatTile(
          icon: Icons.videogame_asset_rounded,
          label: 'Концовки',
          value: '${book.endingsRead ?? 0}',
          hint: book.endingsTotal != null ? 'из ${book.endingsTotal}' : null,
          color: appState.cCompleted,
        ),
      );
    }
    if ((book.countVolumes || book.isHybridFormat) &&
        book.volumeLabel().isNotEmpty) {
      tiles.add(
        _StatTile(
          icon: Icons.layers_rounded,
          label: 'Тома',
          value: '${book.effectiveVolumes}',
          hint: book.isOngoing
              ? 'онгоинг'
              : (book.totalVolumesInSeries != null
                    ? 'из ${book.totalVolumesInSeries}'
                    : null),
          color: appState.tagSeries,
        ),
      );
    }
    if (book.isWeb || book.isHybridFormat) {
      final c = book.isHybridFormat ? book.hybridWebChapters : book.webChapters;
      final t = book.isHybridFormat
          ? book.hybridTotalWebChapters
          : book.totalWebChapters;
      tiles.add(
        _StatTile(
          icon: Icons.format_list_numbered_rounded,
          label: 'Главы',
          value: '${c ?? 0}',
          hint: t != null ? 'из $t' : null,
          color: appState.tagWeb,
        ),
      );
    }

    // ── разбивка по томам / главам ──
    Widget? breakdown;
    if (!book.isAudio && !book.isVN) {
      if (book.useDetailedVolumes &&
          !book.isWeb &&
          book.volumeEntries.isNotEmpty) {
        breakdown = _BreakdownCard(
          title: 'ПО ТОМАМ',
          itemWord: 'Том',
          perWord: 'том',
          entries: book.volumeEntries
              .map(
                (e) => (
                  n: (e['v'] as num?)?.toDouble() ?? 0.0,
                  w: (e['w'] as num?)?.toInt() ?? 0,
                ),
              )
              .toList(),
          color: appState.tagSeries,
          markAt: appState.enableAdaptationStart
              ? book.startVolume?.toDouble()
              : null,
          style: appState.breakdownStyle,
          flat: appState.mergeTitlePickers,
        );
      } else if (book.isWeb &&
          book.useDetailedChapters &&
          book.chapterEntries.isNotEmpty) {
        breakdown = _BreakdownCard(
          title: 'ПО ГЛАВАМ',
          itemWord: 'Глава',
          perWord: 'главу',
          entries: book.chapterEntries
              .map(
                (e) => (
                  n: (e['c'] as num?)?.toDouble() ?? 0.0,
                  w: (e['w'] as num?)?.toInt() ?? 0,
                ),
              )
              .toList(),
          color: appState.tagWeb,
          markAt: appState.enableAdaptationStart
              ? book.startChapter?.toDouble()
              : null,
          flat: appState.mergeTitlePickers,
        );
      }
    }

    final infoRows = <Widget>[
      if (appState.enableAdaptationStart && book.startVolume != null)
        _infoRow(
          context,
          Icons.play_arrow_rounded,
          'Старт после адаптации',
          'том ${book.startVolume}',
        ),
      if (appState.enableAdaptationStart && book.startChapter != null)
        _infoRow(
          context,
          Icons.play_arrow_rounded,
          'Старт после адаптации',
          'глава ${book.startChapter}',
        ),
    ];

    // «Объединить виды»: данные тайтла и полосы по томам — одна карточка
    // при любом выбранном виде экрана и виде полос.
    final mergeCard = appState.mergeTitlePickers && breakdown != null;
    Widget? joinedCard;
    if (mergeCard) {
      final dv = Divider(
        height: 1,
        indent: kP,
        endIndent: kP,
        color: Theme.of(context).dividerColor,
      );
      joinedCard = Container(
        width: double.infinity,
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: Material(
          type: MaterialType.transparency,
          child: Column(
            children: [
              for (final r in infoRows) ...[r, dv],
              breakdown!,
            ],
          ),
        ),
      );
    }

    final bgc = Theme.of(context).scaffoldBackgroundColor;
    final style = appState.titleDetailsStyle.clamp(0, 4).toInt();
    final hdr = appState.showTitleHeader;

    Widget statusChip() => Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5),
      decoration: BoxDecoration(
        color: sc.withOpacity(0.14),
        borderRadius: BorderRadius.circular(_uiRadius(8)),
        border: Border.all(color: sc.withOpacity(0.3)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 7,
            height: 7,
            decoration: BoxDecoration(color: sc, shape: BoxShape.circle),
          ),
          const SizedBox(width: 6),
          Text(
            book.status.label,
            style: _T.statusMeta.copyWith(color: sc, fontSize: 12),
          ),
        ],
      ),
    );

    Widget ratingChip() => Container(
      padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 3),
      decoration: BoxDecoration(
        color: appState.accent.withOpacity(0.14),
        borderRadius: BorderRadius.circular(_uiRadius(6)),
      ),
      child: Text(
        ratingStr,
        style: _T.ratingBadge.copyWith(color: appState.accent, fontSize: 11),
      ),
    );

    String formatLabel() {
      if (book.isVN) return 'Визуальная новелла';
      if (book.isAudio) return 'Аудио';
      if (book.isHybridFormat) return 'LN+WN';
      if (book.isWeb) return 'Веб';
      if (book.isSeries) return 'Серия';
      if (book.isSingle) return 'Сингл';
      return '—';
    }

    List<Widget> formatBadges() => [
      if (book.isVN) _Badge('VN', appState.tagVN),
      if (book.isAudio) _Badge('Аудио', appState.tagAudio),
      if (book.isHybridFormat) _Badge('LN+WN', appState.tagHybrid),
      if (book.isSeries && !book.isHybridFormat)
        _Badge('Серия', appState.tagSeries),
      if (book.isWeb && !book.isHybridFormat) _Badge('Веб', appState.tagWeb),
      if (book.isSingle) _Badge('Сингл', appState.tagSingle),
      if (book.isOngoing && !appState.hideOngoingTag)
        _Badge('Онг.', appState.tagOngoing),
    ];

    Widget badgesWrap(WrapAlignment al) {
      final items = <Widget>[
        if (hdr) statusChip(),
        if (hdr) ...formatBadges(),
        if (ratingStr.isNotEmpty) ratingChip(),
      ];
      if (items.isEmpty) return const SizedBox.shrink();
      return Wrap(
        spacing: 6,
        runSpacing: 6,
        alignment: al,
        crossAxisAlignment: WrapCrossAlignment.center,
        children: items,
      );
    }

    Widget titleText(
      TextAlign al, {
      double size = 21,
      Color? color,
      int? maxLines,
    }) => Text(
      book.title,
      textAlign: al,
      maxLines: maxLines,
      overflow: maxLines != null ? TextOverflow.ellipsis : null,
      style: GoogleFonts.plusJakartaSans(
        fontSize: size,
        fontWeight: FontWeight.w900,
        letterSpacing: -0.4,
        height: 1.2,
        color: color,
      ),
    );

    Widget authorText(TextAlign al, {Color? color}) => Text(
      author,
      textAlign: al,
      style: GoogleFonts.plusJakartaSans(
        fontSize: 13.5,
        fontWeight: FontWeight.w600,
        color: color ?? Colors.grey,
      ),
    );

    Widget coverBox(double w, double h, double r) => Container(
      width: w,
      height: h,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(_uiRadius(r)),
        boxShadow: appState.notAiUi ? null : [
          _notAiBoxShadow(
            color: book.coverColor.withOpacity(0.35),
            blurRadius: 22,
            offset: const Offset(0, 9),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(_uiRadius(r)),
        child: ColoredBox(color: book.coverColor, child: coverW),
      ),
    );

    final bookmarkW =
        (appState.showBookmarks &&
            book.currentBookmark?.trim().isNotEmpty == true)
        ? _bookmarkBlock(context, book.currentBookmark!.trim())
        : null;
    // Блок прогресса (например «Тома: 3/22 т.») — только по настройке,
    // независимо от формата тайтла и режима «по томам».
    final progW = (appState.showTitleProgress && prog != null)
        ? _progressBlock(context, prog.value, prog.label, prog.color)
        : null;
    final tilesRow = tiles.isEmpty
        ? null
        : Row(
            children: [
              for (int i = 0; i < tiles.length; i++) ...[
                Expanded(child: tiles[i]),
                if (i < tiles.length - 1) const SizedBox(width: 8),
              ],
            ],
          );

    // «Список» в компактном режиме: прогресс и причина брошено уходят в таблицу
    final compactList = style == 3 && appState.compactListTitle;
    final List<Widget> tail = [
      if (progW != null && !compactList) ...[progW, const SizedBox(height: 12)],
      if (drop != null &&
          drop.isNotEmpty &&
          appState.showDropReason &&
          !compactList) ...[
        _dropBlock(context, drop),
        const SizedBox(height: 12),
      ],
      if (joinedCard != null) ...[
        joinedCard,
        const SizedBox(height: kPl),
      ] else ...[
        if (breakdown != null) ...[breakdown, const SizedBox(height: kPl)],
        if (infoRows.isNotEmpty) ...[
          _CardGroup(children: infoRows),
          const SizedBox(height: kPl),
        ],
      ],
      if (appState.enableGenres && book.genres.isNotEmpty) ...[
        _genresBlock(book.genres),
        const SizedBox(height: kPl),
      ],
      if (book.description?.trim().isNotEmpty == true) ...[
        _descriptionBlock(context, book.description!.trim()),
        const SizedBox(height: kPl),
      ],
      if (appState.showTitleReviews)
        _reviewsBlock(
          context,
          book.reviews,
          onOpen: () => Navigator.push(
            context,
            _route(TitleReviewsPage(id: book.id, isAdapt: false)),
          ),
        ),
    ];

    if (style == 4) {
      final simpleRows = <Widget>[
        _infoRow(context, Icons.flag_rounded, 'Статус', book.status.label),
        _infoRow(
          context,
          Icons.auto_stories_rounded,
          'Формат',
          formatLabel() + (book.isOngoing ? ' · онгоинг' : ''),
        ),
        if (!book.isVN && !book.isAudio)
          _infoRow(
            context,
            Icons.text_fields_rounded,
            'Слова',
            fmtNum(book.effectiveWords) +
                (hasTotalWords ? ' / ${fmtNum(book.totalWordsInBook!)}' : ''),
          ),
        if (book.isVN)
          _infoRow(
            context,
            Icons.videogame_asset_rounded,
            'Концовки',
            '${book.endingsRead ?? 0}' +
                (book.endingsTotal != null ? ' / ${book.endingsTotal}' : ''),
          ),
        if ((book.countVolumes || book.isHybridFormat) &&
            book.volumeLabel().isNotEmpty)
          _infoRow(
            context,
            Icons.layers_rounded,
            'Тома',
            '${book.effectiveVolumes}' +
                (book.isOngoing
                    ? ' · онгоинг'
                    : (book.totalVolumesInSeries != null
                          ? ' / ${book.totalVolumesInSeries}'
                          : '')),
          ),
        if (ratingStr.isNotEmpty)
          _infoRow(context, Icons.star_rounded, 'Оценка', ratingStr),
        if (appState.enableGenres && book.genres.isNotEmpty)
          _infoRow(
            context,
            Icons.local_offer_rounded,
            'Жанры',
            book.genres.join(', '),
          ),
      ];
      final simpleTail = <Widget>[
        if (progW != null) ...[progW, const SizedBox(height: 12)],
        if (drop != null && drop.isNotEmpty && appState.showDropReason) ...[
          _dropBlock(context, drop),
          const SizedBox(height: 12),
        ],
        if (breakdown != null && !mergeCard) ...[
          breakdown,
          const SizedBox(height: kPl),
        ],
        if (book.description?.trim().isNotEmpty == true) ...[
          _descriptionBlock(context, book.description!.trim()),
          const SizedBox(height: kPl),
        ],
        if (appState.showTitleReviews) ...[
          _simpleReviewsRow(
            context,
            book.reviews,
            onOpen: () => Navigator.push(
              context,
              _route(TitleReviewsPage(id: book.id, isAdapt: false)),
            ),
          ),
          const SizedBox(height: kPl),
        ],
      ];
      return Scaffold(
        appBar: AppBar(
          leading: _bkLeading(context),
          title: const Text('Тайтл'),
          actions: [
            _bkIconButton(
              context,
              tooltip: 'Редактировать',
              icon: Icon(Icons.edit_rounded, color: appState.accent),
              onPressed: () => Navigator.push(
                context,
                _route(AddEditBookScreen(book: book)),
              ),
            ),
            const SizedBox(width: 4),
          ],
        ),
        body: _ScrollArea(
          child: _Constrain(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
              children: [
                if (hdr || (hasCover && coverW != null)) ...[
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      if (hasCover && coverW != null) ...[
                        SizedBox(
                          width: 56,
                          height: 80,
                          child: ClipRRect(
                            borderRadius: BorderRadius.circular(_uiRadius(8)),
                            child: ColoredBox(
                              color: book.coverColor,
                              child: coverW,
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                      ],
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            if (hdr)
                              titleText(TextAlign.left, size: 18, maxLines: 3),
                            if (hdr && author.isNotEmpty) ...[
                              const SizedBox(height: 3),
                              authorText(TextAlign.left),
                            ],
                          ],
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: kPl),
                ],
                if (bookmarkW != null) ...[
                  bookmarkW,
                  const SizedBox(height: kPl),
                ],
                if (mergeCard)
                  _JoinedCard(rows: simpleRows, extra: breakdown!)
                else
                  _CardGroup(children: simpleRows),
                const SizedBox(height: kPl),
                ...simpleTail,
              ],
            ),
          ),
        ),
      );
    }

    final List<Widget> content;
    EdgeInsets pad = const EdgeInsets.fromLTRB(kP, kP, kP, 40);

    if (style == 1) {
      // ── «Постер»: большая обложка с градиентом, заголовок поверх ──
      pad = const EdgeInsets.fromLTRB(0, 0, 0, 40);
      final hasHero = hasCover && coverW != null;
      content = [
        if (!hasHero && (hdr || ratingStr.isNotEmpty))
          Padding(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 4),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (hdr) titleText(TextAlign.left, size: 24),
                if (hdr && author.isNotEmpty) ...[
                  const SizedBox(height: 4),
                  authorText(TextAlign.left),
                ],
                const SizedBox(height: 10),
                badgesWrap(WrapAlignment.start),
              ],
            ),
          ),
        if (hasHero)
          SizedBox(
            height: 320,
            child: Stack(
              fit: StackFit.expand,
              children: [
                ColoredBox(color: book.coverColor, child: coverW),
                DecoratedBox(
                  decoration: BoxDecoration(
                    gradient: appState.notAiUi ? null : LinearGradient(
                      begin: Alignment.topCenter,
                      end: Alignment.bottomCenter,
                      stops: const [0.0, 0.45, 1.0],
                      colors: [Colors.transparent, bgc.withOpacity(0.55), bgc],
                    ),
                  ),
                ),
                Positioned(
                  left: kP,
                  right: kP,
                  bottom: 12,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (hdr) titleText(TextAlign.left, size: 24),
                      if (hdr && author.isNotEmpty) ...[
                        const SizedBox(height: 4),
                        authorText(TextAlign.left),
                      ],
                      const SizedBox(height: 10),
                      badgesWrap(WrapAlignment.start),
                    ],
                  ),
                ),
              ],
            ),
          ),
        Padding(
          padding: const EdgeInsets.fromLTRB(kP, 12, kP, 0),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              if (bookmarkW != null) ...[
                bookmarkW,
                const SizedBox(height: kPl),
              ],
              if (tilesRow != null) ...[tilesRow, const SizedBox(height: 12)],
              ...tail,
            ],
          ),
        ),
      ];
    } else if (style == 2) {
      // ── «Компактный»: маленькая обложка слева, данные справа ──
      final showHead2 =
          (hasCover && coverW != null) || hdr || ratingStr.isNotEmpty;
      content = [
        if (showHead2) ...[
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              if (hasCover && coverW != null) ...[
                coverBox(104, 148, 12),
                const SizedBox(width: 14),
              ],
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (hdr) titleText(TextAlign.left, size: 19, maxLines: 4),
                    if (hdr && author.isNotEmpty) ...[
                      const SizedBox(height: 4),
                      authorText(TextAlign.left),
                    ],
                    const SizedBox(height: 10),
                    badgesWrap(WrapAlignment.start),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: kPl),
        ],
        if (bookmarkW != null) ...[bookmarkW, const SizedBox(height: kPl)],
        if (tilesRow != null) ...[tilesRow, const SizedBox(height: 12)],
        ...tail,
      ];
    } else if (style == 3) {
      // ── «Список»: шапка в одну строку + все данные таблицей ──
      final rows = <Widget>[
        _infoRow(context, Icons.flag_rounded, 'Статус', book.status.label),
        _infoRow(
          context,
          Icons.auto_stories_rounded,
          'Формат',
          formatLabel() + (book.isOngoing ? ' · онгоинг' : ''),
        ),
        if (!book.isVN && !book.isAudio)
          _infoRow(
            context,
            Icons.text_fields_rounded,
            'Слова',
            fmtNum(book.effectiveWords) +
                (hasTotalWords ? ' / ${fmtNum(book.totalWordsInBook!)}' : ''),
          ),
        if (book.isVN)
          _infoRow(
            context,
            Icons.videogame_asset_rounded,
            'Концовки',
            '${book.endingsRead ?? 0}' +
                (book.endingsTotal != null ? ' / ${book.endingsTotal}' : ''),
          ),
        if ((book.countVolumes || book.isHybridFormat) &&
            book.volumeLabel().isNotEmpty)
          _infoRow(
            context,
            Icons.layers_rounded,
            'Тома',
            '${book.effectiveVolumes}' +
                (book.isOngoing
                    ? ' · онгоинг'
                    : (book.totalVolumesInSeries != null
                          ? ' / ${book.totalVolumesInSeries}'
                          : '')),
          ),
        if (book.isWeb || book.isHybridFormat)
          _infoRow(
            context,
            Icons.format_list_numbered_rounded,
            'Главы',
            '${(book.isHybridFormat ? book.hybridWebChapters : book.webChapters) ?? 0}' +
                (((book.isHybridFormat
                            ? book.hybridTotalWebChapters
                            : book.totalWebChapters)) !=
                        null
                    ? ' / ${book.isHybridFormat ? book.hybridTotalWebChapters : book.totalWebChapters}'
                    : ''),
          ),
        if (ratingStr.isNotEmpty)
          _infoRow(context, Icons.star_rounded, 'Оценка', ratingStr),
        if (compactList && progW != null && prog != null)
          _infoRow(context, Icons.bar_chart_rounded, 'Прогресс', prog.label),
        if (compactList &&
            drop != null &&
            drop.isNotEmpty &&
            appState.showDropReason)
          _infoRow(context, Icons.heart_broken, 'Почему брошено', drop),
      ];
      final showHead = (hasCover && coverW != null) || hdr;
      content = [
        if (showHead) ...[
          Row(
            children: [
              if (hasCover && coverW != null) ...[
                SizedBox(
                  width: 56,
                  height: 80,
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(_uiRadius(8)),
                    child: ColoredBox(color: book.coverColor, child: coverW),
                  ),
                ),
                const SizedBox(width: 12),
              ],
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (hdr) titleText(TextAlign.left, size: 18, maxLines: 3),
                    if (hdr && author.isNotEmpty) ...[
                      const SizedBox(height: 3),
                      authorText(TextAlign.left),
                    ],
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: kPl),
        ],
        if (bookmarkW != null) ...[bookmarkW, const SizedBox(height: kPl)],
        _CardGroup(children: rows),
        const SizedBox(height: 12),
        ...tail,
      ];
    } else {
      // ── 0: прежний вид ──
      content = [
        if (bookmarkW != null) ...[bookmarkW, const SizedBox(height: kPl)],
        if (hasCover && coverW != null) ...[
          Center(child: coverBox(150, 214, 14)),
          const SizedBox(height: kPl),
        ],
        if (hdr) Center(child: titleText(TextAlign.center)),
        if (hdr && author.isNotEmpty) ...[
          const SizedBox(height: 6),
          Center(child: authorText(TextAlign.center)),
        ],
        if (hdr || ratingStr.isNotEmpty) ...[
          const SizedBox(height: 12),
          Center(child: badgesWrap(WrapAlignment.center)),
          const SizedBox(height: kPl),
        ],
        if (tilesRow != null) ...[tilesRow, const SizedBox(height: 12)],
        ...tail,
      ];
    }

    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Тайтл'),
        actions: [
          _bkIconButton(
            context,
            tooltip: 'Редактировать',
            icon: Icon(Icons.edit_rounded, color: appState.accent),
            onPressed: () =>
                Navigator.push(context, _route(AddEditBookScreen(book: book))),
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(padding: pad, children: content),
        ),
      ),
    );
  }

  Widget _buildAdapt(BuildContext context, Adaptation ad) {
    final sc = ad.status.color;
    final isMv = ad.isMovie;
    final ep = ad.watchedEpisodes, epT = ad.totalEpisodes;
    final mv = ad.watchedMovies, mvT = ad.totalMovies;
    final ratingStr = appState.enableRating && ad.rating != null
        ? (appState.ratingScale == 5
              ? '${(ad.rating! / 2).round()}/5 ★'
              : '${ad.rating}/10 ★')
        : '';
    final pv = isMv
        ? (mvT > 0 ? (mv / mvT).clamp(0.0, 1.0) : null)
        : (epT > 0 ? (ep / epT).clamp(0.0, 1.0) : null);
    final progColor = isMv ? appState.tagSingle : appState.cCompleted;
    final drop = ad.status == BookStatus.dropped ? ad.dropReason?.trim() : null;

    final infoRows = <Widget>[
      _infoRow(
        context,
        isMv ? Icons.theaters_rounded : Icons.live_tv_rounded,
        'Тип',
        isMv ? fmtMovies(mvT) : fmtSeasons(ad.seasons.length),
      ),
      if (!isMv) ...[
        _infoRow(
          context,
          Icons.movie_rounded,
          'Серии',
          epT > 0 ? '$ep / $epT' : '$ep',
        ),
        if (ad.fullSeasons > 0)
          _infoRow(
            context,
            Icons.layers_rounded,
            'Сезоны целиком',
            '${ad.fullSeasons} / ${ad.seasons.length}',
          ),
      ],
      if (isMv)
        _infoRow(
          context,
          Icons.movie_rounded,
          'Фильмы',
          mvT > 0 ? '$mv / $mvT' : '$mv',
        ),
      if (ad.watchedMinutes > 0)
        _infoRow(
          context,
          Icons.schedule_rounded,
          'Время просмотра',
          fmtDuration(ad.watchedMinutes),
        ),
    ];

    {
      final adRows = <Widget>[
        _infoRow(context, Icons.flag_rounded, 'Статус', ad.status.labelAdapt),
        ...infoRows,
        if (ratingStr.isNotEmpty)
          _infoRow(context, Icons.star_rounded, 'Оценка', ratingStr),
        if (appState.enableGenres && ad.genres.isNotEmpty)
          _infoRow(
            context,
            Icons.local_offer_rounded,
            'Жанры',
            ad.genres.join(', '),
          ),
      ];
      return Scaffold(
        appBar: AppBar(
          leading: _bkLeading(context),
          title: const Text('Экранизация'),
          actions: [
            _bkIconButton(
              context,
              tooltip: 'Редактировать',
              icon: Icon(Icons.edit_rounded, color: appState.accent),
              onPressed: () => Navigator.push(
                context,
                _route(AddEditAdaptScreen(adaptation: ad)),
              ),
            ),
            const SizedBox(width: 4),
          ],
        ),
        body: _ScrollArea(
          child: _Constrain(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
              children: [
                if (appState.showTitleHeader) ...[
                  Text(
                    ad.title,
                    maxLines: 3,
                    overflow: TextOverflow.ellipsis,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 18,
                      fontWeight: FontWeight.w800,
                      letterSpacing: -0.3,
                      height: 1.2,
                    ),
                  ),
                  const SizedBox(height: kP),
                ],
                if (appState.showBookmarks &&
                    ad.currentBookmark?.trim().isNotEmpty == true) ...[
                  _bookmarkBlock(context, ad.currentBookmark!.trim()),
                  const SizedBox(height: kPl),
                ],
                _CardGroup(children: adRows),
                const SizedBox(height: kPl),
                if (pv != null) ...[
                  _progressBlock(
                    context,
                    pv,
                    isMv ? 'Фильмы: $mv/$mvT' : 'Серии: $ep/$epT',
                    progColor,
                  ),
                  const SizedBox(height: 12),
                ],
                if (drop != null &&
                    drop.isNotEmpty &&
                    appState.showDropReason) ...[
                  _dropBlock(context, drop),
                  const SizedBox(height: 12),
                ],
                if (appState.showTitleReviews) ...[
                  _simpleReviewsRow(
                    context,
                    ad.reviews,
                    onOpen: () => Navigator.push(
                      context,
                      _route(TitleReviewsPage(id: ad.id, isAdapt: true)),
                    ),
                  ),
                  const SizedBox(height: kPl),
                ],
              ],
            ),
          ),
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Экранизация'),
        actions: [
          _bkIconButton(
            context,
            tooltip: 'Редактировать',
            icon: Icon(Icons.edit_rounded, color: appState.accent),
            onPressed: () => Navigator.push(
              context,
              _route(AddEditAdaptScreen(adaptation: ad)),
            ),
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: [
              if (appState.showBookmarks &&
                  ad.currentBookmark?.trim().isNotEmpty == true) ...[
                _bookmarkBlock(context, ad.currentBookmark!.trim()),
                const SizedBox(height: kPl),
              ],
              if (appState.showTitleHeader)
                Center(
                  child: Text(
                    ad.title,
                    textAlign: TextAlign.center,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 21,
                      fontWeight: FontWeight.w900,
                      letterSpacing: -0.4,
                      height: 1.2,
                    ),
                  ),
                ),
              if (appState.showTitleHeader || ratingStr.isNotEmpty) ...[
                const SizedBox(height: 12),
                Center(
                  child: Wrap(
                    spacing: 6,
                    runSpacing: 6,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    children: [
                      if (appState.showTitleHeader)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 9,
                            vertical: 5,
                          ),
                          decoration: BoxDecoration(
                            color: sc.withOpacity(0.14),
                            borderRadius: BorderRadius.circular(_uiRadius(8)),
                            border: Border.all(color: sc.withOpacity(0.3)),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Container(
                                width: 7,
                                height: 7,
                                decoration: BoxDecoration(
                                  color: sc,
                                  shape: BoxShape.circle,
                                ),
                              ),
                              const SizedBox(width: 6),
                              Text(
                                ad.status.labelAdapt,
                                style: _T.statusMeta.copyWith(
                                  color: sc,
                                  fontSize: 12,
                                ),
                              ),
                            ],
                          ),
                        ),
                      if (appState.showTitleHeader)
                        _Badge(
                          isMv ? 'Фильм' : 'Сериал',
                          isMv ? appState.tagSingle : appState.tagSeries,
                        ),
                      if (ratingStr.isNotEmpty)
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 7,
                            vertical: 3,
                          ),
                          decoration: BoxDecoration(
                            color: appState.accent.withOpacity(0.14),
                            borderRadius: BorderRadius.circular(_uiRadius(6)),
                          ),
                          child: Text(
                            ratingStr,
                            style: _T.ratingBadge.copyWith(
                              color: appState.accent,
                              fontSize: 11,
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
                const SizedBox(height: kPl),
              ],
              if (pv != null) ...[
                _progressBlock(
                  context,
                  pv,
                  isMv ? 'Фильмы: $mv/$mvT' : 'Серии: $ep/$epT',
                  progColor,
                ),
                const SizedBox(height: 12),
              ],
              if (drop != null &&
                  drop.isNotEmpty &&
                  appState.showDropReason) ...[
                _dropBlock(context, drop),
                const SizedBox(height: 12),
              ],
              _CardGroup(children: infoRows),
              const SizedBox(height: kPl),
              if (appState.enableGenres && ad.genres.isNotEmpty) ...[
                _genresBlock(ad.genres),
                const SizedBox(height: kPl),
              ],
              if (appState.showTitleReviews)
                _reviewsBlock(
                  context,
                  ad.reviews,
                  onOpen: () => Navigator.push(
                    context,
                    _route(TitleReviewsPage(id: ad.id, isAdapt: true)),
                  ),
                ),
              const SizedBox(height: kPl),
              _editButton(context, AddEditAdaptScreen(adaptation: ad)),
            ],
          ),
        ),
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ЭКРАН ТАЙТЛА: плитки статистики и разбивка по томам / главам
// ══════════════════════════════════════════════════════════
class _StatTile extends StatelessWidget {
  final IconData icon;
  final String label, value;
  final String? hint;
  final Color color;
  const _StatTile({
    required this.icon,
    required this.label,
    required this.value,
    required this.color,
    this.hint,
  });
  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.fromLTRB(12, 12, 12, 11),
    decoration: BoxDecoration(
      color: Theme.of(context).cardColor,
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      border: Border.all(color: color.withOpacity(0.18)),
    ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Icon(icon, size: 14, color: color),
            const SizedBox(width: 6),
            Expanded(
              child: Text(
                label,
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
                style: _T.rowSub,
              ),
            ),
          ],
        ),
        const SizedBox(height: 8),
        FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerLeft,
          child: Text(
            value,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 20,
              fontWeight: FontWeight.w900,
              letterSpacing: -0.4,
            ),
          ),
        ),
        const SizedBox(height: 2),
        Text(
          hint ?? ' ',
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
          style: _T.minimalMeta,
        ),
      ],
    ),
  );
}

typedef _VolRow = ({double n, int w});

class _BreakdownCard extends StatefulWidget {
  final String title, itemWord, perWord;
  final List<_VolRow> entries;
  final Color color;
  final double? markAt;
  // 0 — фиолетовые полосы, 1 — бесцветные полосы, 2 — колонки,
  // 3 — плитки (яркость по объёму), 4 — градиентные пилюли.
  final int style;
  final bool flat; // без своей подложки — для объединённой карточки
  const _BreakdownCard({
    required this.title,
    required this.itemWord,
    required this.perWord,
    required this.entries,
    required this.color,
    this.markAt,
    this.style = 0,
    this.flat = false,
  });
  @override
  State<_BreakdownCard> createState() => _BreakdownCardState();
}

class _BreakdownCardState extends State<_BreakdownCard> {
  static const _limit = 10;
  bool _all = false;

  static String _n(double v) =>
      v == v.truncateToDouble() ? v.toInt().toString() : v.toString();

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final style = widget.style.clamp(0, 9).toInt();
    // Бесцветный вид использует нейтральный цвет темы вместо цвета серии.
    final c = (style == 1 || style == 5 || style == 9)
        ? theme.colorScheme.onSurface.withOpacity(0.55)
        : widget.color;
    final rows = widget.entries.toList()..sort((a, b) => a.n.compareTo(b.n));
    final total = rows.fold<int>(0, (s, e) => s + e.w);
    final maxW = rows.fold<int>(0, (m, e) => e.w > m ? e.w : m);
    final avg = rows.isEmpty ? 0 : (total / rows.length).round();
    // Колонки и плитки компактны, поэтому показываются целиком.
    final compact = style == 2 || style == 3 || style == 7 || style == 8;
    final listed = (compact || _all || rows.length <= _limit)
        ? rows
        : rows.take(_limit).toList();
    final divider = Divider(
      height: 1,
      indent: kP,
      endIndent: kP,
      color: theme.dividerColor,
    );
    final Widget body;
    switch (style) {
      case 2:
        body = _columns(rows, maxW, c);
      case 3:
        body = _tiles(rows, maxW, c);
      case 5:
        body = _table(listed, total, theme);
      case 6:
        body = _dots(listed, maxW, c);
      case 7:
        body = _rings(rows, maxW, c);
      case 8:
        body = _grid(rows, theme);
      case 9:
        body = _figures(listed, theme);
      default:
        body = Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            for (final e in listed) ...[divider, _listRow(e, maxW, style, c)],
          ],
        );
    }
    return Container(
      decoration: widget.flat
          ? null
          : BoxDecoration(
              color: theme.cardColor,
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(child: Text(widget.title, style: _T.section)),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 3,
                      ),
                      decoration: BoxDecoration(
                        color: c.withOpacity(0.14),
                        borderRadius: BorderRadius.circular(_uiRadius(6)),
                      ),
                      child: Text(
                        '${rows.length}',
                        style: _T.badge.copyWith(color: c),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Text(
                  'Всего ${fmtNum(total)} слов · в среднем ${fmtNum(avg)} на ${widget.perWord}',
                  style: _T.rowSub,
                ),
              ],
            ),
          ),
          body,
          if (!compact && rows.length > _limit) ...[
            divider,
            InkWell(
              borderRadius: BorderRadius.vertical(
                bottom: Radius.circular(_uiRadius(kR)),
              ),
              onTap: () => setState(() => _all = !_all),
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 13),
                child: Center(
                  child: Text(
                    _all ? 'Свернуть' : 'Показать все (${rows.length})',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 13,
                      fontWeight: FontWeight.w700,
                      color: c,
                    ),
                  ),
                ),
              ),
            ),
          ] else
            const SizedBox(height: 4),
        ],
      ),
    );
  }

  // Строка со списком: номер тома, слова и полоса (виды 0, 1, 4).
  Widget _listRow(_VolRow e, int maxW, int style, Color c) {
    final ratio = maxW > 0 ? e.w / maxW : 0.0;
    final isMark = widget.markAt != null && widget.markAt == e.n;
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 10),
      child: Column(
        children: [
          Row(
            children: [
              Text(
                '${widget.itemWord} ${_n(e.n)}',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w700,
                ),
              ),
              if (isMark) ...[
                const SizedBox(width: 8),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 6,
                    vertical: 2,
                  ),
                  decoration: BoxDecoration(
                    color: appState.accent.withOpacity(0.14),
                    borderRadius: BorderRadius.circular(_uiRadius(5)),
                  ),
                  child: Text(
                    'старт',
                    style: _T.badge.copyWith(
                      color: appState.accent,
                      fontSize: 10,
                    ),
                  ),
                ),
              ],
              const Spacer(),
              Text(
                e.w > 0 ? fmtNum(e.w) : '—',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w800,
                  color: e.w > 0 ? null : Colors.grey,
                ),
              ),
            ],
          ),
          const SizedBox(height: 7),
          _bar(ratio, style, c),
        ],
      ),
    );
  }

  // Полоса прогресса: обычная (0, 1) или градиентная пилюля (4).
  Widget _bar(double ratio, int style, Color c) {
    final r = ratio.clamp(0.0, 1.0).toDouble();
    if (style == 4) {
      return Container(
        height: 14,
        decoration: BoxDecoration(
          color: c.withOpacity(0.10),
          borderRadius: BorderRadius.circular(_uiRadius(7)),
        ),
        child: FractionallySizedBox(
          alignment: Alignment.centerLeft,
          widthFactor: r,
          child: Container(
            decoration: BoxDecoration(
              gradient: appState.notAiUi ? null : LinearGradient(colors: [c.withOpacity(0.35), c]),
              borderRadius: BorderRadius.circular(_uiRadius(7)),
            ),
          ),
        ),
      );
    }
    return ClipRRect(
      borderRadius: BorderRadius.circular(_uiRadius(3)),
      child: LinearProgressIndicator(
        value: r,
        minHeight: 4,
        backgroundColor: c.withOpacity(0.12),
        valueColor: AlwaysStoppedAnimation(c),
      ),
    );
  }

  // Минимал-таблица без полос (вид 5): колонки «Том», «Слова», «Доля».
  Widget _table(List<_VolRow> rows, int total, ThemeData theme) {
    final muted = theme.colorScheme.onSurface.withOpacity(0.5);
    final head = GoogleFonts.plusJakartaSans(
      fontSize: 11,
      fontWeight: FontWeight.w600,
      color: muted,
    );
    final cell = GoogleFonts.plusJakartaSans(
      fontSize: 13.5,
      fontWeight: FontWeight.w600,
    );
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(kP, 2, kP, 4),
          child: Row(
            children: [
              Expanded(flex: 3, child: Text('Том', style: head)),
              Expanded(
                flex: 3,
                child: Text('Слова', style: head, textAlign: TextAlign.right),
              ),
              if (appState.breakdownShowPercent)
                Expanded(
                  flex: 2,
                  child: Text('Доля', style: head, textAlign: TextAlign.right),
                ),
            ],
          ),
        ),
        for (final e in rows) ...[
          Divider(
            height: 1,
            indent: kP,
            endIndent: kP,
            color: theme.dividerColor,
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 10),
            child: Row(
              children: [
                Expanded(
                  flex: 3,
                  child: Text('${widget.itemWord} ${_n(e.n)}', style: cell),
                ),
                Expanded(
                  flex: 3,
                  child: Text(
                    e.w > 0 ? fmtNum(e.w) : '—',
                    style: cell,
                    textAlign: TextAlign.right,
                  ),
                ),
                if (appState.breakdownShowPercent)
                  Expanded(
                    flex: 2,
                    child: Text(
                      total > 0
                          ? '${(e.w * 100 / total).toStringAsFixed(1)}%'
                          : '—',
                      style: cell.copyWith(color: muted),
                      textAlign: TextAlign.right,
                    ),
                  ),
              ],
            ),
          ),
        ],
      ],
    );
  }

  // Ряд точек: закрашенные точки показывают объём тома (вид 6).
  Widget _dots(List<_VolRow> rows, int maxW, Color c) {
    const count = 20;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        for (final e in rows)
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 10),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      '${widget.itemWord} ${_n(e.n)}',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 13.5,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    const Spacer(),
                    Text(
                      e.w > 0 ? fmtNum(e.w) : '—',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 13.5,
                        fontWeight: FontWeight.w800,
                        color: e.w > 0 ? null : Colors.grey,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Row(
                  children: [
                    for (var i = 0; i < count; i++)
                      Expanded(
                        child: Align(
                          child: Container(
                            width: 5,
                            height: 5,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              color:
                                  i <
                                      (count * (maxW > 0 ? e.w / maxW : 0.0))
                                          .round()
                                  ? c
                                  : c.withOpacity(0.15),
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ],
            ),
          ),
      ],
    );
  }

  // Кольца прогресса по каждому тому, относительно самого большого (вид 7).
  Widget _rings(List<_VolRow> rows, int maxW, Color c) => Padding(
    padding: const EdgeInsets.fromLTRB(kP, 4, kP, kP),
    child: Wrap(
      spacing: 14,
      runSpacing: 16,
      children: [
        for (final e in rows)
          SizedBox(
            width: 56,
            child: Column(
              children: [
                SizedBox(
                  width: 50,
                  height: 50,
                  child: Stack(
                    alignment: Alignment.center,
                    children: [
                      CircularProgressIndicator(
                        value: maxW > 0 ? e.w / maxW : 0.0,
                        strokeWidth: 4,
                        backgroundColor: c.withOpacity(0.14),
                        valueColor: AlwaysStoppedAnimation(
                          widget.markAt == e.n ? appState.accent : c,
                        ),
                      ),
                      SizedBox(
                        width: 30,
                        child: FittedBox(
                          child: Text(
                            _n(e.n),
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 12,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 5),
                FittedBox(
                  child: Text(e.w > 0 ? fmtNum(e.w) : '—', style: _T.meta),
                ),
              ],
            ),
          ),
      ],
    ),
  );

  // Ячейки с тонкой рамкой и крупными цифрами (вид 8).
  Widget _grid(List<_VolRow> rows, ThemeData theme) {
    final muted = theme.colorScheme.onSurface.withOpacity(0.5);
    return Padding(
      padding: const EdgeInsets.fromLTRB(kP, 4, kP, kP),
      child: Wrap(
        spacing: 8,
        runSpacing: 8,
        children: [
          for (final e in rows)
            Container(
              width: 96,
              padding: const EdgeInsets.fromLTRB(10, 9, 10, 10),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                border: Border.all(
                  color: widget.markAt == e.n
                      ? appState.accent
                      : theme.dividerColor,
                ),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    '${widget.itemWord} ${_n(e.n)}',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      color: muted,
                    ),
                  ),
                  const SizedBox(height: 4),
                  FittedBox(
                    fit: BoxFit.scaleDown,
                    alignment: Alignment.centerLeft,
                    child: Text(
                      e.w > 0 ? fmtNum(e.w) : '—',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 18,
                        fontWeight: FontWeight.w300,
                      ),
                    ),
                  ),
                ],
              ),
            ),
        ],
      ),
    );
  }

  // Только число слов крупным светлым шрифтом (вид 9).
  Widget _figures(List<_VolRow> rows, ThemeData theme) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      for (final e in rows)
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 8),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                '${widget.itemWord} ${_n(e.n)}',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  color: theme.colorScheme.onSurface.withOpacity(0.5),
                ),
              ),
              const Spacer(),
              Text(
                e.w > 0 ? fmtNum(e.w) : '—',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 24,
                  fontWeight: FontWeight.w300,
                  letterSpacing: -0.6,
                  color: e.w > 0 ? null : Colors.grey,
                ),
              ),
            ],
          ),
        ),
    ],
  );

  // Вертикальные колонки с прокруткой вбок (вид 2).
  Widget _columns(List<_VolRow> rows, int maxW, Color c) {
    const barMax = 110.0;
    return Padding(
      padding: const EdgeInsets.fromLTRB(kP, 4, kP, kP),
      child: SingleChildScrollView(
        scrollDirection: Axis.horizontal,
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.end,
          children: [
            for (final e in rows)
              Padding(
                padding: const EdgeInsets.only(right: 10),
                child: SizedBox(
                  width: 34,
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      FittedBox(
                        fit: BoxFit.scaleDown,
                        child: Text(
                          e.w > 0 ? fmtNum(e.w) : '—',
                          style: _T.badge.copyWith(
                            fontSize: 9,
                            color: e.w > 0 ? null : Colors.grey,
                          ),
                        ),
                      ),
                      const SizedBox(height: 4),
                      SizedBox(
                        height: barMax,
                        child: Align(
                          alignment: Alignment.bottomCenter,
                          child: Container(
                            width: 22,
                            height: math.max(
                              3.0,
                              barMax * (maxW > 0 ? e.w / maxW : 0.0),
                            ),
                            decoration: BoxDecoration(
                              color: widget.markAt == e.n
                                  ? appState.accent
                                  : (e.w > 0 ? c : c.withOpacity(0.15)),
                              borderRadius: BorderRadius.vertical(
                                top: Radius.circular(_uiRadius(6)),
                              ),
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(height: 6),
                      FittedBox(
                        fit: BoxFit.scaleDown,
                        child: Text(
                          _n(e.n),
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }

  // Плитки: фон темнеет с ростом объёма тома (вид 3).
  Widget _tiles(List<_VolRow> rows, int maxW, Color c) {
    final theme = Theme.of(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(kP, 4, kP, kP),
      child: Wrap(
        spacing: 8,
        runSpacing: 8,
        children: [
          for (final e in rows)
            Container(
              width: 84,
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(
                color: e.w > 0
                    ? c.withOpacity(0.06 + 0.34 * (maxW > 0 ? e.w / maxW : 0.0))
                    : theme.dividerColor.withOpacity(0.12),
                borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                border: widget.markAt == e.n
                    ? Border.all(color: appState.accent, width: 1.5)
                    : null,
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  FittedBox(
                    fit: BoxFit.scaleDown,
                    alignment: Alignment.centerLeft,
                    child: Text(
                      '${widget.itemWord} ${_n(e.n)}',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ),
                  const SizedBox(height: 6),
                  FittedBox(
                    fit: BoxFit.scaleDown,
                    alignment: Alignment.centerLeft,
                    child: Text(
                      e.w > 0 ? fmtNum(e.w) : '—',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 15,
                        fontWeight: FontWeight.w800,
                        color: e.w > 0 ? null : Colors.grey,
                      ),
                    ),
                  ),
                ],
              ),
            ),
        ],
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ДОБАВИТЬ / РЕДАКТИРОВАТЬ (классика)
// ══════════════════════════════════════════════════════════
class _VolCtrl {
  final TextEditingController vol, words;
  _VolCtrl({String v = '', String w = ''})
    : vol = TextEditingController(text: v),
      words = TextEditingController(text: w);
  void dispose() {
    vol.dispose();
    words.dispose();
  }
}

const _kStepTitles = ['Тайтл', 'Статус', 'Данные'];

class AddEditBookScreen extends StatefulWidget {
  final Book? book;
  const AddEditBookScreen({super.key, this.book});
  @override
  State<AddEditBookScreen> createState() => _AddEditState();
}

class _AddEditState extends State<AddEditBookScreen>
    with SingleTickerProviderStateMixin {
  late TextEditingController _title, _words, _vols, _totalVols;
  late TextEditingController _webChaps, _totalWebChaps;
  late TextEditingController _bookmarkCtrl;
  late TextEditingController _hybridWebChaps, _hybridTotalWebChaps;
  late TextEditingController _startVolumeCtrl, _startChapterCtrl;
  late TextEditingController _endingsRead, _endingsTotal, _totalWordsCtrl;
  late TextEditingController _dropReasonCtrl;
  late TextEditingController _authorCtrl, _descriptionCtrl;
  late BookStatus _status;
  late bool _isSeries, _isWeb, _isSingle, _countVols, _detailed, _ongoing;
  late bool _isHybridFormat, _isVN, _isAudio;
  late bool _showInReviews;
  int? _ratingValue;
  List<String> _genres = [];
  String? _coverUrl, _localImg;
  Color _coverColor = Colors.indigo.shade900;
  final _picker = ImagePicker();
  List<_VolCtrl> _volCtrls = [];
  bool _detailedCh = false;
  List<_ChRow> _chRows = [];
  final _pageCtrl = PageController();
  int _step = 0;

  @override
  void initState() {
    super.initState();
    final b = widget.book;
    _title = TextEditingController(text: b?.title ?? '');
    _words = TextEditingController(text: b?.words?.toString() ?? '0');
    _vols = TextEditingController(text: b?.volumes?.toString() ?? '0');
    _totalVols = TextEditingController(
      text: b?.totalVolumesInSeries?.toString() ?? '',
    );
    _webChaps = TextEditingController(text: b?.webChapters?.toString() ?? '0');
    _totalWebChaps = TextEditingController(
      text: b?.totalWebChapters?.toString() ?? '0',
    );
    _bookmarkCtrl = TextEditingController(text: b?.currentBookmark ?? '');
    _hybridWebChaps = TextEditingController(
      text: b?.hybridWebChapters?.toString() ?? '0',
    );
    _hybridTotalWebChaps = TextEditingController(
      text: b?.hybridTotalWebChapters?.toString() ?? '0',
    );
    _startVolumeCtrl = TextEditingController(
      text: b?.startVolume?.toString() ?? '',
    );
    _startChapterCtrl = TextEditingController(
      text: b?.startChapter?.toString() ?? '',
    );
    _endingsRead = TextEditingController(
      text: b?.endingsRead?.toString() ?? '0',
    );
    _endingsTotal = TextEditingController(
      text: b?.endingsTotal?.toString() ?? '',
    );
    _totalWordsCtrl = TextEditingController(
      text: b?.totalWordsInBook?.toString() ?? '',
    );
    _status = b?.status ?? BookStatus.planned;
    _isSeries = b?.isSeries ?? false;
    _isWeb = b?.isWeb ?? false;
    _isSingle = b?.isSingle ?? false;
    _countVols = b?.countVolumes ?? true;
    _detailed = b?.useDetailedVolumes ?? false;
    _ongoing = b?.isOngoing ?? false;
    _coverUrl = b?.coverUrl;
    _localImg = b?.localImagePath;
    _coverColor = b?.coverColor ?? Colors.indigo.shade900;
    _isHybridFormat = b?.isHybridFormat ?? false;
    _isVN = b?.isVN ?? false;
    _isAudio = b?.isAudio ?? false;
    _showInReviews = b?.showInReviews ?? false;
    _ratingValue = b?.rating;
    _genres = List<String>.from(b?.genres ?? []);
    _dropReasonCtrl = TextEditingController(text: b?.dropReason ?? '');
    _authorCtrl = TextEditingController(text: b?.author ?? '');
    _descriptionCtrl = TextEditingController(text: b?.description ?? '');
    if (_detailed && b != null && b.volumeEntries.isNotEmpty) {
      _volCtrls = b.volumeEntries.map((e) {
        final vn = e['v'] as double? ?? 0.0;
        return _VolCtrl(
          v: vn == vn.truncateToDouble()
              ? vn.toInt().toString()
              : vn.toString(),
          w: (e['w'] as int? ?? 0).toString(),
        );
      }).toList();
    } else if (_detailed) {
      _volCtrls = [_VolCtrl(v: '1', w: '')];
    }
    _detailedCh = (b?.useDetailedChapters ?? false) && (b?.isWeb ?? false);
    if (b != null && b.chapterEntries.isNotEmpty) {
      _chRows = b.chapterEntries
          .map(
            (e) => _ChRow(
              (e['c'] as num?)?.toDouble() ?? 0.0,
              (e['w'] as num?)?.toInt() ?? 0,
            ),
          )
          .toList();
    }
  }

  @override
  void dispose() {
    _title.dispose();
    _words.dispose();
    _vols.dispose();
    _totalVols.dispose();
    _webChaps.dispose();
    _totalWebChaps.dispose();
    _bookmarkCtrl.dispose();
    _hybridWebChaps.dispose();
    _hybridTotalWebChaps.dispose();
    _startVolumeCtrl.dispose();
    _startChapterCtrl.dispose();
    _endingsRead.dispose();
    _endingsTotal.dispose();
    _totalWordsCtrl.dispose();
    _dropReasonCtrl.dispose();
    _authorCtrl.dispose();
    _descriptionCtrl.dispose();
    _pageCtrl.dispose();
    for (final c in _volCtrls) c.dispose();
    super.dispose();
  }

  void _goTo(int step) {
    setState(() => _step = step);
    _pageCtrl.animateToPage(
      step,
      duration: const Duration(milliseconds: 320),
      curve: Curves.easeInOut,
    );
  }

  void _next() {
    if (_step < 2)
      _goTo(_step + 1);
    else
      _save();
  }

  void _back() {
    if (_step > 0)
      _goTo(_step - 1);
    else
      Navigator.pop(context);
  }

  void _toggleDetailed(bool v) {
    setState(() {
      _detailed = v;
      if (v && _volCtrls.isEmpty) _volCtrls = [_VolCtrl(v: '1', w: '')];
      if (!v) {
        _words.text = _volCtrls
            .fold(0, (s, c) => s + (int.tryParse(c.words.text) ?? 0))
            .toString();
        _vols.text = _volCtrls.length.toString();
      }
    });
  }

  static String _fmtCh(double v) =>
      v == v.truncateToDouble() ? v.toInt().toString() : v.toString();

  int get _totalChapterWords => _chRows.fold(0, (s, r) => s + r.w);

  void _onChaptersChanged() => setState(() {});

  void _toggleDetailedCh(bool v) {
    setState(() {
      _detailedCh = v;
      if (!v && _chRows.isNotEmpty) {
        _words.text = _totalChapterWords.toString();
      }
    });
  }

  void _toggleAudio(bool v) {
    // слова и расчёт по томам не стираются: у аудио-тайтла они просто не учитываются,
    // а при выключении переключателя возвращаются как были
    setState(() {
      _isAudio = v;
      if (v && _detailed && !_isWeb && (int.tryParse(_vols.text) ?? 0) == 0) {
        _vols.text = _volCtrls.length.toString();
      }
    });
  }

  void _addVol() {
    double next = 1;
    if (_volCtrls.isNotEmpty) {
      final last =
          double.tryParse(_volCtrls.last.vol.text) ??
          _volCtrls.length.toDouble();
      next = last + 1;
    }
    final s = next == next.truncateToDouble()
        ? next.toInt().toString()
        : next.toString();
    setState(() => _volCtrls.add(_VolCtrl(v: s, w: '')));
  }

  void _removeVol(int i) => setState(() {
    _volCtrls[i].dispose();
    _volCtrls.removeAt(i);
  });

  bool get _hasEnteredProgressData {
    final hasWords = (int.tryParse(_words.text) ?? 0) > 0;
    final hasVols = (int.tryParse(_vols.text) ?? 0) > 0;
    final hasWebChaps = (int.tryParse(_webChaps.text) ?? 0) > 0;
    final hasHybridCh = (int.tryParse(_hybridWebChaps.text) ?? 0) > 0;
    final hasEndings = (int.tryParse(_endingsRead.text) ?? 0) > 0;
    final hasVolEntry = _volCtrls.any(
      (c) => c.words.text.trim().isNotEmpty && c.words.text.trim() != '0',
    );
    final hasChEntry = _chRows.any((r) => r.w > 0);
    return hasChEntry ||
        hasWords ||
        hasVols ||
        hasWebChaps ||
        hasHybridCh ||
        hasEndings ||
        hasVolEntry;
  }

  Future<void> _changeFormat(VoidCallback apply) async {
    if (!_hasEnteredProgressData) {
      setState(apply);
      return;
    }
    final ok = await _confirm(
      context,
      title: 'Сменить формат издания?',
      message:
          'Введённые данные о словах, томах, главах или концовках относятся к другому формату и могут быть потеряны при смене.',
      confirm: 'Сменить',
    );
    if (ok) setState(apply);
  }

  String? _validationError() {
    if (_isVN) {
      if (_endingsTotal.text.trim().isNotEmpty) {
        final read = int.tryParse(_endingsRead.text) ?? 0;
        final total = int.tryParse(_endingsTotal.text) ?? 0;
        if (total > 0 && read > total)
          return 'Пройдено концовок больше, чем всего концовок';
      }
    }
    if (_isWeb || _isHybridFormat) {
      final readCtrl = _isHybridFormat ? _hybridWebChaps : _webChaps;
      final totalCtrl = _isHybridFormat ? _hybridTotalWebChaps : _totalWebChaps;
      if (totalCtrl.text.trim().isNotEmpty) {
        final read = int.tryParse(readCtrl.text) ?? 0;
        final total = int.tryParse(totalCtrl.text) ?? 0;
        if (total > 0 && read > total)
          return _isAudio
              ? 'Прослушано глав больше, чем указано всего глав'
              : 'Прочитано глав больше, чем указано всего глав';
      }
    }
    if (!_isVN &&
        !_isAudio &&
        appState.enableTotalWords &&
        _totalWordsCtrl.text.trim().isNotEmpty) {
      final read = (_isWeb && _detailedCh)
          ? _totalChapterWords
          : (int.tryParse(_words.text) ?? 0);
      final total = int.tryParse(_totalWordsCtrl.text) ?? 0;
      if (total > 0 && read > total)
        return 'Слов прочитано больше, чем всего слов в тайтле';
    }
    if ((_countVols || (_isAudio && !_isWeb)) &&
        !_ongoing &&
        _totalVols.text.trim().isNotEmpty) {
      final total = int.tryParse(_totalVols.text) ?? 0;
      final current = (_detailed && !_isAudio)
          ? _volCtrls.length
          : (int.tryParse(_vols.text) ?? 0);
      if (total > 0 && current > total)
        return 'Указано томов больше, чем всего томов в серии';
    }
    return null;
  }

  void _save() {
    final error = _validationError();
    if (error != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            error,
            style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
          ),
          backgroundColor: appState.cDropped,
          behavior: SnackBarBehavior.floating,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          ),
          margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
        ),
      );
      return;
    }
    final prev = widget.book;
    final vEntries = _detailed
        ? _volCtrls
              .map(
                (c) => {
                  'v': double.tryParse(c.vol.text) ?? 0.0,
                  'w': int.tryParse(c.words.text) ?? 0,
                },
              )
              .toList()
        : <Map<String, dynamic>>[];
    final calculatedWords = (!_isWeb && _detailed)
        ? _volCtrls.fold(0, (s, c) => s + (int.tryParse(c.words.text) ?? 0))
        : (_isWeb && _detailedCh)
        ? _totalChapterWords
        : int.tryParse(_words.text) ?? 0;
    final chEntries = (_isWeb && _detailedCh)
        ? (_chRows.toList()..sort((a, b) => a.n.compareTo(b.n)))
              .map((r) => {'c': r.n, 'w': r.w})
              .toList()
        : <Map<String, dynamic>>[];
    final reviews = prev?.reviews ?? <Review>[];
    final dropReason = _dropReasonCtrl.text.trim();
    final book = Book(
      id: prev?.id ?? DateTime.now().millisecondsSinceEpoch.toString(),
      title: _title.text.trim().isEmpty ? 'Без названия' : _title.text.trim(),
      status: _status,
      isSeries: _isSeries,
      isWeb: _isWeb,
      isSingle: _isSingle,
      countVolumes: _countVols || (_isAudio && !_isWeb),
      isVN: _isVN,
      isAudio: _isAudio,
      endingsRead: _isVN ? (int.tryParse(_endingsRead.text) ?? 0) : null,
      endingsTotal: _isVN && _endingsTotal.text.isNotEmpty
          ? int.tryParse(_endingsTotal.text)
          : null,
      totalWordsInBook: (appState.enableTotalWords && !_isVN)
          ? (_totalWordsCtrl.text.isNotEmpty
                ? int.tryParse(_totalWordsCtrl.text)
                : null)
          : prev?.totalWordsInBook,
      words: calculatedWords,
      volumes: int.tryParse(_vols.text) ?? 0,
      totalVolumesInSeries: (_ongoing || _totalVols.text.isEmpty)
          ? null
          : int.tryParse(_totalVols.text),
      isOngoing: _ongoing,
      coverUrl: _coverUrl,
      localImagePath: _localImg,
      coverColor: _coverColor,
      useDetailedVolumes: _detailed,
      volumeEntries: vEntries,
      useDetailedChapters: _isWeb && _detailedCh,
      chapterEntries: chEntries,
      webChapters: _isWeb ? (int.tryParse(_webChaps.text) ?? 0) : null,
      totalWebChapters: _isWeb && _totalWebChaps.text.isNotEmpty
          ? int.tryParse(_totalWebChaps.text)
          : null,
      currentBookmark: _bookmarkCtrl.text,
      isHybridFormat: _isHybridFormat,
      hybridWebChapters: _isHybridFormat
          ? (int.tryParse(_hybridWebChaps.text) ?? 0)
          : null,
      hybridTotalWebChapters:
          _isHybridFormat && _hybridTotalWebChaps.text.isNotEmpty
          ? int.tryParse(_hybridTotalWebChaps.text)
          : null,
      rating: appState.enableRating ? _ratingValue : null,
      startVolume: appState.enableAdaptationStart && (_isSeries || _isSingle)
          ? int.tryParse(_startVolumeCtrl.text)
          : null,
      startChapter:
          appState.enableAdaptationStart && (_isWeb || _isHybridFormat)
          ? int.tryParse(_startChapterCtrl.text)
          : null,
      genres: appState.enableGenres ? _genres : (prev?.genres ?? []),
      reviews: reviews,
      dropReason: dropReason.isEmpty ? null : dropReason,
      showInReviews: _showInReviews,
      author: _authorCtrl.text.trim().isEmpty ? null : _authorCtrl.text.trim(),
      description: _descriptionCtrl.text.trim().isEmpty
          ? null
          : _descriptionCtrl.text.trim(),
    );
    prev == null ? appState.addBook(book) : appState.updateBook(book);
    Navigator.pop(context);
  }

  void _pickImage() => showModalBottomSheet(
    context: context,
    constraints: kSheetMax,
    backgroundColor: Theme.of(context).cardColor,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
    ),
    builder: (ctx) => SafeArea(
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: kPs),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            _PickerTile(Icons.photo_library_rounded, 'Из галереи', () async {
              Navigator.pop(ctx);
              final f = await _picker.pickImage(source: ImageSource.gallery);
              if (f != null)
                setState(() {
                  _localImg = f.path;
                  _coverUrl = null;
                });
            }),
            _PickerTile(Icons.link_rounded, 'По URL', () {
              Navigator.pop(ctx);
              _askUrl();
            }),
          ],
        ),
      ),
    ),
  );

  Future<void> _askUrl() async {
    final ctrl = TextEditingController(text: _coverUrl ?? '');
    final url = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: Theme.of(ctx).cardColor,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kRl))),
        title: Text(
          'URL обложки',
          style: GoogleFonts.plusJakartaSans(
            fontWeight: FontWeight.w800,
            fontSize: 17,
          ),
        ),
        content: TextField(
          controller: ctrl,
          decoration: const InputDecoration(hintText: 'Вставьте ссылку...'),
          style: GoogleFonts.plusJakartaSans(fontSize: 14),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: Text(
              'Отмена',
              style: GoogleFonts.plusJakartaSans(color: Colors.grey),
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx, ctrl.text),
            child: Text(
              'Сохранить',
              style: GoogleFonts.plusJakartaSans(
                color: appState.accent,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
    if (url != null && url.isNotEmpty)
      setState(() {
        _coverUrl = url;
        _localImg = null;
      });
  }

  Widget? _coverWidget() {
    if (_localImg?.isNotEmpty == true) {
      return Image.file(File(_localImg!), fit: BoxFit.cover, cacheWidth: 200);
    }
    if (_coverUrl?.isNotEmpty == true) {
      return CachedNetworkImage(
        imageUrl: _coverUrl!,
        fit: BoxFit.cover,
        memCacheWidth: 200,
        placeholder: (_, __) => Center(
          child: CircularProgressIndicator(
            strokeWidth: 2,
            color: appState.accent,
          ),
        ),
        errorWidget: (_, __, ___) => const Center(
          child: Icon(Icons.broken_image_rounded, color: Colors.grey),
        ),
      );
    }
    return null;
  }

  bool get _hasCover =>
      (_localImg?.isNotEmpty == true) || (_coverUrl?.isNotEmpty == true);
  int get _totalDetailed =>
      _volCtrls.fold(0, (s, c) => s + (int.tryParse(c.words.text) ?? 0));

  String get _formatGroupValue => _isHybridFormat
      ? 'hybrid'
      : _isVN
      ? 'vn'
      : (_isSeries ? 'series' : (_isWeb ? 'web' : 'single'));

  void _applyFormat(String fmt) {
    _changeFormat(() {
      _isHybridFormat = fmt == 'hybrid';
      _isVN = fmt == 'vn';
      _isSeries = fmt == 'series' || fmt == 'hybrid';
      _isWeb = fmt == 'web';
      _isSingle = fmt == 'single';
      _countVols = fmt != 'web' && fmt != 'vn';
      if (fmt == 'vn' || fmt == 'hybrid') _isAudio = false;
    });
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final card = Theme.of(context).cardColor;
    final isEdit = widget.book != null;
    if (isEdit || appState.simpleAddScreen)
      return _buildEditForm(context, isDark, card);
    return Scaffold(
      appBar: AppBar(
        leading: IconButton(
          icon: Icon(
            _step == 0 ? Icons.close_rounded : Icons.arrow_back_rounded,
          ),
          onPressed: _back,
        ),
        title: const Text('Добавить тайтл'),
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(48),
          child: _StepIndicator(current: _step, onTap: _goTo),
        ),
      ),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 560),
          child: ScrollConfiguration(
            behavior: ScrollConfiguration.of(
              context,
            ).copyWith(scrollbars: false),
            child: PageView(
              controller: _pageCtrl,
              physics: const NeverScrollableScrollPhysics(),
              children: [
                _StepCover(
                  hasCover: _hasCover,
                  coverColor: _coverColor,
                  coverChild: _hasCover ? _coverWidget() : null,
                  title: _title,
                  onPickImage: _pickImage,
                  isDark: isDark,
                  author: _authorCtrl,
                  description: _descriptionCtrl,
                ),
                _StepStatus(
                  status: _status,
                  isSeries: _isSeries,
                  isWeb: _isWeb,
                  isSingle: _isSingle,
                  countVols: _countVols,
                  card: card,
                  isDark: isDark,
                  enableHybrid: appState.enableHybrid,
                  isHybrid: _isHybridFormat,
                  enableVN: appState.enableVN,
                  isVN: _isVN,
                  enableAudio: appState.enableAudio,
                  isAudio: _isAudio,
                  onAudio: _toggleAudio,
                  formatGroupValue: _formatGroupValue,
                  onFormat: _applyFormat,
                  onStatus: (s) => setState(() => _status = s),
                  onCountVols: (v) => setState(() => _countVols = v),
                ),
                _StepData(
                  words: _words,
                  vols: _vols,
                  totalVols: _totalVols,
                  webChaps: _webChaps,
                  totalWebChaps: _totalWebChaps,
                  countVols: _countVols,
                  detailed: _detailed,
                  ongoing: _ongoing,
                  isWeb: _isWeb,
                  volCtrls: _volCtrls,
                  totalDetailed: _totalDetailed,
                  detailedCh: _detailedCh,
                  chRows: _chRows,
                  onToggleDetailedCh: _toggleDetailedCh,
                  onChangedCh: _onChaptersChanged,
                  onToggleDetailed: _toggleDetailed,
                  onToggleOngoing: (v) => setState(() => _ongoing = v),
                  onAddVol: _addVol,
                  onRemoveVol: _removeVol,
                  onChanged: () => setState(() {}),
                  card: card,
                  showBookmarks: appState.showBookmarks,
                  bookmarkCtrl: _bookmarkCtrl,
                  isHybrid: _isHybridFormat,
                  hybridWebChaps: _hybridWebChaps,
                  hybridTotalWebChaps: _hybridTotalWebChaps,
                  isVN: _isVN,
                  endingsRead: _endingsRead,
                  endingsTotal: _endingsTotal,
                  isAudio: _isAudio,
                  enableTotalWords: appState.enableTotalWords,
                  totalWordsCtrl: _totalWordsCtrl,
                  enableRating: appState.enableRating,
                  ratingScale: appState.ratingScale,
                  ratingValue: _ratingValue,
                  onRatingChanged: (v) => setState(() => _ratingValue = v),
                  enableAdaptationStart: appState.enableAdaptationStart,
                  startVolumeCtrl: _startVolumeCtrl,
                  startChapterCtrl: _startChapterCtrl,
                  isSeries: _isSeries,
                  isSingle: _isSingle,
                  enableGenres: appState.enableGenres,
                  genres: _genres,
                  onGenresChanged: (v) => setState(() => _genres = v),
                  dropReasonCtrl: _dropReasonCtrl,
                  status: _status,
                  showInReviews: _showInReviews,
                  onShowInReviews: (v) => setState(() => _showInReviews = v),
                ),
              ],
            ),
          ),
        ),
      ),
      bottomNavigationBar: SafeArea(
        child: Center(
          heightFactor: 1,
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 560),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(kP, 0, kP, kP),
              child: SizedBox(
                height: 52,
                child: ElevatedButton(
                  onPressed: _next,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    elevation: 0,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    ),
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(
                        _step < 2 ? 'Далее' : 'Добавить',
                        style: GoogleFonts.plusJakartaSans(
                          color: Colors.white,
                          fontSize: 16,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const SizedBox(width: 6),
                      Icon(
                        _step < 2
                            ? Icons.arrow_forward_rounded
                            : Icons.check_rounded,
                        color: Colors.white,
                        size: 20,
                      ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildEditForm(BuildContext context, bool isDark, Color card) {
    final isEdit = widget.book != null;
    return Scaffold(
      appBar: AppBar(
        leading: isEdit
            ? _bkLeading(context)
            : IconButton(
                icon: const Icon(Icons.close_rounded),
                onPressed: () => Navigator.pop(context),
              ),
        title: Text(isEdit ? 'Редактировать' : 'Добавить тайтл'),
        actions: [
          _bkIconButton(
            context,
            icon: Icon(Icons.check_rounded, color: appState.accent),
            onPressed: _save,
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 60),
            children: [
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  GestureDetector(
                    onTap: _pickImage,
                    child: Container(
                      width: 80,
                      height: 110,
                      decoration: BoxDecoration(
                        color: _hasCover ? _coverColor : Colors.transparent,
                        borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                        boxShadow: !appState.notAiUi && (_hasCover) ? [
                                _notAiBoxShadow(
                                  color: _coverColor.withOpacity(0.3),
                                  blurRadius: 10,
                                  offset: const Offset(0, 4),
                                ),
                              ]
                            : null,
                      ),
                      child: Builder(
                        builder: (_) {
                          final cover = _hasCover ? _coverWidget() : null;
                          return ClipRRect(
                            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                            child: cover != null
                                ? Stack(
                                    children: [
                                      Positioned.fill(child: cover),
                                      Positioned(
                                        bottom: 0,
                                        left: 0,
                                        right: 0,
                                        child: Container(
                                          padding: const EdgeInsets.symmetric(
                                            vertical: 5,
                                          ),
                                          color: Colors.black.withOpacity(0.55),
                                          child: Center(
                                            child: Text(
                                              'Изменить',
                                              style:
                                                  GoogleFonts.plusJakartaSans(
                                                    color: Colors.white,
                                                    fontSize: 9,
                                                    fontWeight: FontWeight.w700,
                                                  ),
                                            ),
                                          ),
                                        ),
                                      ),
                                    ],
                                  )
                                : CustomPaint(
                                    painter: _DashedBorderPainter(),
                                    child: Center(
                                      child: Column(
                                        mainAxisAlignment:
                                            MainAxisAlignment.center,
                                        children: [
                                          Icon(
                                            Icons.camera_alt_rounded,
                                            color: appState.accent,
                                            size: 24,
                                          ),
                                          const SizedBox(height: 4),
                                          Text(
                                            'Обложка',
                                            style: GoogleFonts.plusJakartaSans(
                                              color: appState.accent,
                                              fontSize: 9,
                                              fontWeight: FontWeight.w700,
                                            ),
                                          ),
                                        ],
                                      ),
                                    ),
                                  ),
                          );
                        },
                      ),
                    ),
                  ),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const SizedBox(height: 2),
                        const _SectionLabel('НАЗВАНИЕ'),
                        TextField(
                          controller: _title,
                          textCapitalization: TextCapitalization.sentences,
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 15,
                            fontWeight: FontWeight.w600,
                          ),
                          decoration: const InputDecoration(
                            hintText: 'Введите название...',
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('АВТОР'),
              TextField(
                controller: _authorCtrl,
                textCapitalization: TextCapitalization.words,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                ),
                decoration: const InputDecoration(hintText: 'Необязательно'),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ОПИСАНИЕ'),
              TextField(
                controller: _descriptionCtrl,
                minLines: 3,
                maxLines: 6,
                textCapitalization: TextCapitalization.sentences,
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
                decoration: const InputDecoration(
                  hintText: 'Краткое описание сюжета...',
                ),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('СТАТУС'),
              Wrap(
                spacing: kPs,
                runSpacing: kPs,
                children: BookStatus.values.map((s) {
                  final sel = _status == s;
                  return GestureDetector(
                    onTap: () => setState(() => _status = s),
                    child: AnimatedContainer(
                      duration: const Duration(milliseconds: 140),
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 8,
                      ),
                      decoration: BoxDecoration(
                        color: sel ? s.color.withOpacity(0.12) : card,
                        borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                        border: Border.all(
                          color: sel
                              ? s.color
                              : (isDark ? Colors.white12 : Colors.black12),
                          width: sel ? 1.5 : 1,
                        ),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Container(
                            width: 8,
                            height: 8,
                            decoration: BoxDecoration(
                              color: s.color,
                              shape: BoxShape.circle,
                            ),
                          ),
                          const SizedBox(width: 6),
                          Text(
                            s.label,
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 13,
                              fontWeight: sel
                                  ? FontWeight.w700
                                  : FontWeight.w500,
                              color: sel ? s.color : null,
                            ),
                          ),
                        ],
                      ),
                    ),
                  );
                }).toList(),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ФОРМАТ ИЗДАНИЯ'),
              Container(
                padding: const EdgeInsets.all(4),
                decoration: BoxDecoration(
                  color: card,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                
                  border: appState.notAiUi
                      ? Border.all(
                          color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                          width: 0.7,
                        )
                      : null,
                    ),
                child: Material(
                  type: MaterialType.transparency,
                  child: Column(
                    children: [
                      if (appState.enableHybrid) ...[
                        RadioListTile<String>(
                          value: 'hybrid',
                          groupValue: _formatGroupValue,
                          activeColor: appState.accent,
                          title: Text('LN+WN Гибрид', style: _T.radioBold),
                          subtitle: Text(
                            'Комплексный формат (LN тома + WN онгоинг главы)',
                            style: _T.radioSub,
                          ),
                          secondary: const Icon(Icons.bolt_rounded),
                          onChanged: (val) {
                            if (val != null) _applyFormat(val);
                          },
                        ),
                        Divider(
                          height: 1,
                          indent: kP,
                          endIndent: kP,
                          color: Theme.of(context).dividerColor,
                        ),
                      ],
                      RadioListTile<String>(
                        value: 'series',
                        groupValue: _formatGroupValue,
                        activeColor: appState.accent,
                        title: Text('Серия томов', style: _T.radioBold),
                        subtitle: Text(
                          'Серийное издание печатных томов (LN / Книги)',
                          style: _T.radioSub,
                        ),
                        secondary: const Icon(Icons.layers_rounded),
                        onChanged: (val) {
                          if (val != null) _applyFormat(val);
                        },
                      ),
                      Divider(
                        height: 1,
                        indent: kP,
                        endIndent: kP,
                        color: Theme.of(context).dividerColor,
                      ),
                      RadioListTile<String>(
                        value: 'web',
                        groupValue: _formatGroupValue,
                        activeColor: appState.accent,
                        title: Text('Веб-новелла', style: _T.radioBold),
                        subtitle: Text(
                          'Азиатские веб-романы, разбитые строго по главам (WN)',
                          style: _T.radioSub,
                        ),
                        secondary: const Icon(Icons.language_rounded),
                        onChanged: (val) {
                          if (val != null) _applyFormat(val);
                        },
                      ),
                      Divider(
                        height: 1,
                        indent: kP,
                        endIndent: kP,
                        color: Theme.of(context).dividerColor,
                      ),
                      RadioListTile<String>(
                        value: 'single',
                        groupValue: _formatGroupValue,
                        activeColor: appState.accent,
                        title: Text('Сингл (Одиночное)', style: _T.radioBold),
                        subtitle: Text(
                          'Одиночный роман (Ваншот / Том-сингл)',
                          style: _T.radioSub,
                        ),
                        secondary: const Icon(Icons.menu_book_rounded),
                        onChanged: (val) {
                          if (val != null) _applyFormat(val);
                        },
                      ),
                      if (appState.enableVN) ...[
                        Divider(
                          height: 1,
                          indent: kP,
                          endIndent: kP,
                          color: Theme.of(context).dividerColor,
                        ),
                        RadioListTile<String>(
                          value: 'vn',
                          groupValue: _formatGroupValue,
                          activeColor: appState.accent,
                          title: Text(
                            'Визуальная новелла (VN)',
                            style: _T.radioBold,
                          ),
                          subtitle: Text(
                            'Прогресс по пройденным концовкам',
                            style: _T.radioSub,
                          ),
                          secondary: const Icon(Icons.videogame_asset_rounded),
                          onChanged: (val) {
                            if (val != null) _applyFormat(val);
                          },
                        ),
                      ],
                    ],
                  ),
                ),
              ),
              if (!_isHybridFormat &&
                  !_isVN &&
                  (!_isWeb || appState.enableAudio || _isAudio)) ...[
                const SizedBox(height: 12),
                _CardGroup(
                  children: [
                    if (!_isAudio && !_isWeb)
                      _SwitchRow(
                        'Учитывать тома',
                        _countVols,
                        'Отключите для изданий без томов',
                        (v) => setState(() => _countVols = v),
                      ),
                    if (appState.enableAudio || _isAudio)
                      _SwitchRow(
                        'Прослушано (аудио)',
                        _isAudio,
                        _isAudio
                            ? (_isWeb
                                  ? 'Вводятся только главы, слова не учитываются'
                                  : 'Вводятся только тома, слова не учитываются')
                            : 'Включите, если тайтл не прочитан, а прослушан',
                        _toggleAudio,
                      ),
                  ],
                ),
              ],
              const SizedBox(height: kPl),
              if (appState.showBookmarks) ...[
                const _SectionLabel('ЗАКЛАДКА'),
                TextField(
                  controller: _bookmarkCtrl,
                  decoration: InputDecoration(
                    hintText: 'Пример: 1.4 глава, 2х3.1 арка...',
                    prefixIcon: Icon(
                      Icons.bookmark_rounded,
                      size: 18,
                      color: appState.accent,
                    ),
                  ),
                  style: GoogleFonts.plusJakartaSans(fontSize: 14),
                ),
                const SizedBox(height: kPl),
              ],
              if (appState.enableAdaptationStart) ...[
                const _SectionLabel('СТАРТ ПОСЛЕ АДАПТАЦИИ'),
                if (_isSeries || _isSingle) ...[
                  TextField(
                    controller: _startVolumeCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: InputDecoration(
                      labelText: 'Начальный том (с какого начали)',
                      prefixIcon: Icon(
                        Icons.play_arrow_rounded,
                        color: appState.accent,
                      ),
                    ),
                    style: GoogleFonts.plusJakartaSans(fontSize: 14),
                  ),
                ],
                if (_isWeb || _isHybridFormat) ...[
                  if (_isSeries || _isSingle) const SizedBox(height: kPs),
                  TextField(
                    controller: _startChapterCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: InputDecoration(
                      labelText: 'Начальная глава (с какой начали)',
                      prefixIcon: Icon(
                        Icons.play_arrow_rounded,
                        color: appState.accent,
                      ),
                    ),
                    style: GoogleFonts.plusJakartaSans(fontSize: 14),
                  ),
                ],
                const SizedBox(height: kPl),
              ],
              if (appState.enableRating) ...[
                const _SectionLabel('ОЦЕНКА ТАЙТЛА'),
                _buildRatingSelector(),
                const SizedBox(height: kPl),
              ],
              if (appState.enableGenres) ...[
                const _SectionLabel('ЖАНРЫ'),
                _GenreEditor(
                  selectedGenres: _genres,
                  onChanged: (v) => setState(() => _genres = v),
                ),
                const SizedBox(height: kPl),
              ],
              if (appState.enableEditorReviewAndDrop) ...[
                const _SectionLabel('ЖУРНАЛ ОТЗЫВОВ'),
                _CardGroup(
                  children: [
                    _SwitchRow(
                      'Показывать в отзывах',
                      _showInReviews,
                      'Тайтл появится в журнале отзывов — впечатления пишутся там',
                      (v) => setState(() => _showInReviews = v),
                    ),
                  ],
                ),
                if (_status == BookStatus.dropped) ...[
                  const SizedBox(height: kPl),
                  const _SectionLabel('ПОЧЕМУ БРОШЕНО'),
                  TextField(
                    controller: _dropReasonCtrl,
                    maxLines: 4,
                    minLines: 2,
                    style: GoogleFonts.plusJakartaSans(fontSize: 14),
                    decoration: InputDecoration(
                      hintText: 'Причина, по которой вы бросили тайтл...',
                      alignLabelWithHint: true,
                      prefixIcon: Icon(
                        Icons.heart_broken,
                        size: 18,
                        color: appState.cDropped,
                      ),
                    ),
                  ),
                  const SizedBox(height: kPl),
                ],
              ],
              if (_isVN) ...[
                const _SectionLabel('ПРОГРЕСС КОНЦОВОК'),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _endingsRead,
                        keyboardType: TextInputType.number,
                        inputFormatters: [
                          FilteringTextInputFormatter.digitsOnly,
                        ],
                        decoration: const InputDecoration(
                          labelText: 'Пройдено концовок',
                          prefixIcon: Icon(
                            Icons.videogame_asset_rounded,
                            size: 18,
                            color: Colors.grey,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: TextField(
                        controller: _endingsTotal,
                        keyboardType: TextInputType.number,
                        inputFormatters: [
                          FilteringTextInputFormatter.digitsOnly,
                        ],
                        decoration: const InputDecoration(
                          labelText: 'Всего концовок',
                          hintText: 'Необяз.',
                          prefixIcon: Icon(
                            Icons.bookmark_border_rounded,
                            size: 18,
                            color: Colors.grey,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: kPl),
              ],
              if (_isWeb || _isHybridFormat) ...[
                _SectionLabel(
                  _isHybridFormat
                      ? 'ПРОГРЕСС ВЕБ-ГЛАВ (В ГИБРИДЕ)'
                      : 'ПРОГРЕСС ГЛАВ',
                ),
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          _SectionLabel(_isAudio ? 'ПРОСЛУШАНО' : 'ПРОЧИТАНО'),
                          TextField(
                            controller: _isHybridFormat
                                ? _hybridWebChaps
                                : _webChaps,
                            keyboardType: TextInputType.number,
                            inputFormatters: [
                              FilteringTextInputFormatter.digitsOnly,
                            ],
                            decoration: const InputDecoration(
                              prefixIcon: Icon(
                                Icons.format_list_numbered_rounded,
                                size: 18,
                                color: Colors.grey,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const _SectionLabel('ВСЕГО'),
                          TextField(
                            controller: _isHybridFormat
                                ? _hybridTotalWebChaps
                                : _totalWebChaps,
                            keyboardType: TextInputType.number,
                            inputFormatters: [
                              FilteringTextInputFormatter.digitsOnly,
                            ],
                            decoration: const InputDecoration(
                              hintText: 'Необяз.',
                              prefixIcon: Icon(
                                Icons.bookmark_border_rounded,
                                size: 18,
                                color: Colors.grey,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: kPl),
              ],
              if (_isAudio && !_isWeb) ...[
                const _SectionLabel('ПРОСЛУШАНО ТОМОВ'),
                TextField(
                  controller: _vols,
                  keyboardType: TextInputType.number,
                  inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                  decoration: const InputDecoration(
                    prefixIcon: Icon(
                      Icons.headphones_rounded,
                      size: 18,
                      color: Colors.grey,
                    ),
                  ),
                ),
                const SizedBox(height: kPl),
                const _SectionLabel('ВСЕГО ТОМОВ В СЕРИИ'),
                _CardGroup(
                  children: [
                    _SwitchRow(
                      'Онгоинг',
                      _ongoing,
                      _ongoing
                          ? 'Отображается как 5/?'
                          : 'Кол-во томов известно',
                      (v) => setState(() => _ongoing = v),
                    ),
                  ],
                ),
                if (!_ongoing) ...[
                  const SizedBox(height: kPs),
                  TextField(
                    controller: _totalVols,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      hintText: 'Необязательно — напр. 25',
                      prefixIcon: Icon(
                        Icons.bookmark_border_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ],
              ],
              if (!_isVN && !_isAudio) ...[
                const _SectionLabel('СЛОВА / РАСЧЁТ'),
                if (_isWeb) ...[
                  _CardGroup(
                    children: [
                      _SwitchRow(
                        'Расчёт по главам',
                        _detailedCh,
                        _detailedCh
                            ? 'Слова по каждой главе'
                            : 'Ввести суммарно',
                        _toggleDetailedCh,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                ],
                if (!_isWeb && _countVols) ...[
                  _CardGroup(
                    children: [
                      _SwitchRow(
                        'Расчёт по томам',
                        _detailed,
                        _detailed ? 'Слова по каждому тому' : 'Ввести суммарно',
                        _toggleDetailed,
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                ],
                if (_isWeb && _detailedCh) ...[
                  _ChapterWordsEditor(
                    rows: _chRows,
                    onChanged: _onChaptersChanged,
                  ),
                ] else if (!_isWeb && _detailed) ...[
                  ..._volCtrls.asMap().entries.map((entry) {
                    final i = entry.key;
                    final c = entry.value;
                    return Padding(
                      padding: const EdgeInsets.only(bottom: kPs),
                      child: Row(
                        children: [
                          SizedBox(
                            width: 76,
                            child: TextField(
                              controller: c.vol,
                              keyboardType:
                                  const TextInputType.numberWithOptions(
                                    decimal: true,
                                  ),
                              inputFormatters: [
                                FilteringTextInputFormatter.allow(
                                  RegExp(r'^\d*\.?\d*$'),
                                ),
                              ],
                              onChanged: (_) => setState(() {}),
                              decoration: const InputDecoration(
                                labelText: 'Том',
                              ),
                            ),
                          ),
                          const SizedBox(width: kPs),
                          Expanded(
                            child: TextField(
                              controller: c.words,
                              keyboardType: TextInputType.number,
                              inputFormatters: [
                                FilteringTextInputFormatter.digitsOnly,
                              ],
                              onChanged: (_) => setState(() {}),
                              decoration: const InputDecoration(
                                labelText: 'Слов',
                              ),
                            ),
                          ),
                          const SizedBox(width: kPs),
                          GestureDetector(
                            onTap: () => _removeVol(i),
                            child: Container(
                              padding: const EdgeInsets.all(11),
                              decoration: BoxDecoration(
                                color: appState.cDropped.withOpacity(0.1),
                                borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                              ),
                              child: Icon(
                                Icons.remove_rounded,
                                color: appState.cDropped,
                                size: 18,
                              ),
                            ),
                          ),
                        ],
                      ),
                    );
                  }),
                  OutlinedButton.icon(
                    onPressed: _addVol,
                    icon: Icon(
                      Icons.add_rounded,
                      color: appState.accent,
                      size: 18,
                    ),
                    label: Text(
                      'Добавить том',
                      style: GoogleFonts.plusJakartaSans(
                        color: appState.accent,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    style: OutlinedButton.styleFrom(
                      side: BorderSide(color: appState.accent),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                      ),
                      padding: const EdgeInsets.symmetric(vertical: 13),
                      minimumSize: const Size(double.infinity, 0),
                    ),
                  ),
                  if (_volCtrls.isNotEmpty) ...[
                    const SizedBox(height: 10),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: kP,
                        vertical: 12,
                      ),
                      decoration: BoxDecoration(
                        color: appState.accentDim,
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                        border: Border.all(
                          color: appState.accent.withOpacity(0.2),
                        ),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            'Томов: ${_volCtrls.length}',
                            style: GoogleFonts.plusJakartaSans(
                              color: appState.accent,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          Text(
                            'Слов: ${fmtNum(_totalDetailed)}',
                            style: GoogleFonts.plusJakartaSans(
                              color: appState.accent,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ] else ...[
                  Row(
                    children: [
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const _SectionLabel('СЛОВ'),
                            TextField(
                              controller: _words,
                              keyboardType: TextInputType.number,
                              inputFormatters: [
                                FilteringTextInputFormatter.digitsOnly,
                              ],
                              decoration: const InputDecoration(
                                prefixIcon: Icon(
                                  Icons.text_fields_rounded,
                                  size: 18,
                                  color: Colors.grey,
                                ),
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (_countVols) ...[
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              const _SectionLabel('ТОМОВ'),
                              TextField(
                                controller: _vols,
                                keyboardType: TextInputType.number,
                                inputFormatters: [
                                  FilteringTextInputFormatter.digitsOnly,
                                ],
                                decoration: const InputDecoration(
                                  prefixIcon: Icon(
                                    Icons.layers_rounded,
                                    size: 18,
                                    color: Colors.grey,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ],
                  ),
                ],
                if (appState.enableTotalWords) ...[
                  const SizedBox(height: kPl),
                  const _SectionLabel('ВСЕГО СЛОВ В ТАЙТЛЕ'),
                  TextField(
                    controller: _totalWordsCtrl,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      hintText: 'Например: 1 200 000',
                      prefixIcon: Icon(
                        Icons.text_snippet_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ],
                if (_countVols) ...[
                  const SizedBox(height: kPl),
                  const _SectionLabel('ВСЕГО ТОМОВ В СЕРИИ'),
                  _CardGroup(
                    children: [
                      _SwitchRow(
                        'Онгоинг',
                        _ongoing,
                        _ongoing
                            ? 'Отображается как 5/?'
                            : 'Кол-во томов известно',
                        (v) => setState(() => _ongoing = v),
                      ),
                    ],
                  ),
                  if (!_ongoing) ...[
                    const SizedBox(height: kPs),
                    TextField(
                      controller: _totalVols,
                      keyboardType: TextInputType.number,
                      inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                      decoration: const InputDecoration(
                        hintText: 'Необязательно — напр. 25',
                        prefixIcon: Icon(
                          Icons.bookmark_border_rounded,
                          size: 18,
                          color: Colors.grey,
                        ),
                      ),
                    ),
                  ],
                ],
              ],
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildRatingSelector() {
    final scale = appState.ratingScale;
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 10),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: appState.notAiUi
            ? Border.all(color: Theme.of(context).dividerColor, width: 0.8)
            : null,
      ),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(scale, (index) {
              final starVal = index + 1;
              bool isActive = false;
              if (_ratingValue != null) {
                isActive = scale == 5
                    ? (_ratingValue! / 2).round() >= starVal
                    : _ratingValue! >= starVal;
              }
              return GestureDetector(
                onTap: () {
                  setState(() {
                    _ratingValue = scale == 5 ? starVal * 2 : starVal;
                  });
                },
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 2),
                  child: Icon(
                    isActive ? Icons.star_rounded : Icons.star_outline_rounded,
                    color: isActive ? appState.accent : Colors.grey.shade600,
                    size: scale == 5 ? 32 : 24,
                  ),
                ),
              );
            }),
          ),
          if (_ratingValue != null) ...[
            const SizedBox(height: 8),
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  'Выбрано: ${scale == 5 ? (_ratingValue! / 2).round() : _ratingValue} из $scale',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 13,
                    fontWeight: FontWeight.w700,
                    color: appState.accent,
                  ),
                ),
                const SizedBox(width: 8),
                GestureDetector(
                  onTap: () => setState(() {
                    _ratingValue = null;
                  }),
                  child: Text(
                    'Сбросить',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 12,
                      color: appState.cDropped,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// РАСЧЁТ ПО ГЛАВАМ (веб-новеллы)
// В форме — только «Глав / Слов» и кнопка. Сам список глав — на отдельном экране.
// ══════════════════════════════════════════════════════════
class _ChRow {
  double n;
  int w;
  _ChRow(this.n, [this.w = 0]);
}

String _fmtChNum(double v) =>
    v == v.truncateToDouble() ? v.toInt().toString() : v.toString();

class _ChapterWordsEditor extends StatefulWidget {
  final List<_ChRow> rows;
  final VoidCallback onChanged;
  const _ChapterWordsEditor({required this.rows, required this.onChanged});
  @override
  State<_ChapterWordsEditor> createState() => _ChapterWordsEditorState();
}

class _ChapterWordsEditorState extends State<_ChapterWordsEditor> {
  Future<void> _openTable() async {
    await Navigator.push(
      context,
      _route(_ChapterTablePage(rows: widget.rows, onChanged: widget.onChanged)),
    );
    if (mounted) setState(() {});
  }

  Widget _stat(String label, String value, {Color? color}) => Expanded(
    child: Column(
      children: [
        FittedBox(
          fit: BoxFit.scaleDown,
          child: Text(
            value,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 22,
              fontWeight: FontWeight.w900,
              color: color,
            ),
          ),
        ),
        const SizedBox(height: 2),
        Text(label, style: _T.rowSub),
      ],
    ),
  );

  @override
  Widget build(BuildContext context) {
    final rows = widget.rows;
    final total = rows.fold<int>(0, (s, r) => s + r.w);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          padding: const EdgeInsets.symmetric(vertical: kP),
          decoration: BoxDecoration(
            color: Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          
            border: appState.notAiUi
                ? Border.all(
                    color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                    width: 0.7,
                  )
                : null,
              ),
          child: Row(
            children: [
              _stat('Глав', '${rows.length}'),
              _stat('Слов', fmtNum(total), color: appState.accent),
            ],
          ),
        ),
        const SizedBox(height: 12),
        SizedBox(
          width: double.infinity,
          child: OutlinedButton.icon(
            onPressed: _openTable,
            icon: Icon(
              Icons.table_rows_rounded,
              color: appState.accent,
              size: 18,
            ),
            label: Text(
              'Открыть список глав',
              style: GoogleFonts.plusJakartaSans(
                color: appState.accent,
                fontWeight: FontWeight.w700,
              ),
            ),
            style: OutlinedButton.styleFrom(
              side: BorderSide(color: appState.accent.withOpacity(0.6)),
              padding: const EdgeInsets.symmetric(vertical: 13),
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              ),
            ),
          ),
        ),
      ],
    );
  }
}

/// Полноэкранный список глав: ленивый (тянет и 5000 глав), с переходом к главе,
/// добавлением одной главы (в т.ч. дробной) и заполнением диапазона.
class _ChapterTablePage extends StatefulWidget {
  final List<_ChRow> rows;
  final VoidCallback onChanged;
  const _ChapterTablePage({required this.rows, required this.onChanged});
  @override
  State<_ChapterTablePage> createState() => _ChapterTablePageState();
}

class _ChapterTablePageState extends State<_ChapterTablePage> {
  static const _extent = 60.0;
  final _scroll = ScrollController();
  final _jumpCtrl = TextEditingController();

  List<_ChRow> get _rows => widget.rows;

  @override
  void dispose() {
    _scroll.dispose();
    _jumpCtrl.dispose();
    super.dispose();
  }

  void _sort() => _rows.sort((a, b) => a.n.compareTo(b.n));

  void _structural() {
    setState(_sort);
    widget.onChanged();
  }

  void _wordsChanged() {
    setState(() {});
    widget.onChanged();
  }

  void _scrollToIndex(int idx, {bool animate = true}) {
    if (!_scroll.hasClients || _rows.isEmpty) return;
    final to = (idx * _extent).clamp(0.0, _scroll.position.maxScrollExtent);
    if (animate) {
      _scroll.animateTo(
        to,
        duration: const Duration(milliseconds: 260),
        curve: Curves.easeOut,
      );
    } else {
      _scroll.jumpTo(to);
    }
  }

  void _jump() {
    final v = double.tryParse(_jumpCtrl.text);
    if (v == null || _rows.isEmpty) return;
    var idx = _rows.indexWhere((r) => r.n >= v);
    if (idx < 0) idx = _rows.length - 1;
    _scrollToIndex(idx);
    FocusScope.of(context).unfocus();
  }

  void _remove(_ChRow r) {
    _rows.remove(r);
    _structural();
  }

  void _snack(String text) => ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(
      content: Text(
        text,
        style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
      ),
      behavior: SnackBarBehavior.floating,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kR))),
    ),
  );

  void _addOne(double n, int w) {
    if (_rows.any((r) => r.n == n)) {
      _snack('Глава ${_fmtChNum(n)} уже есть');
      return;
    }
    _rows.add(_ChRow(n, w));
    _structural();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final idx = _rows.indexWhere((r) => r.n == n);
      if (idx >= 0) _scrollToIndex(idx, animate: false);
    });
  }

  void _applyRange(int from, int to, int words, bool isTotal) {
    final count = to - from + 1;
    final base = isTotal ? words ~/ count : words;
    var rem = isTotal ? words % count : 0;
    final byN = {for (final r in _rows) r.n: r};
    for (var i = from; i <= to; i++) {
      final w = base + (rem > 0 ? 1 : 0);
      if (rem > 0) rem--;
      final v = i.toDouble();
      final r = byN[v];
      if (r != null) {
        r.w = w;
      } else {
        final nr = _ChRow(v, w);
        _rows.add(nr);
        byN[v] = nr;
      }
    }
    _structural();
    _snack('Глав в диапазоне: $count');
  }

  Future<void> _deleteRange(int from, int to) async {
    final hit = _rows.where((r) => r.n >= from && r.n <= to).length;
    if (hit == 0) {
      _snack('В этом диапазоне глав нет');
      return;
    }
    final ok = await _confirm(
      context,
      title: 'Удалить главы?',
      message: 'Будет удалено глав: $hit (с $from по $to).',
      confirm: 'Удалить',
    );
    if (!ok || !mounted) return;
    _rows.removeWhere((r) => r.n >= from && r.n <= to);
    _structural();
  }

  void _openSheet(Widget Function(BuildContext ctx) builder) {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      constraints: kSheetMax,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: builder,
    );
  }

  void _openRangeSheet() => _openSheet(
    (ctx) => _ChapterRangeSheet(
      onFill: (f, t, w, total) {
        Navigator.pop(ctx);
        _applyRange(f, t, w, total);
      },
      onDelete: (f, t) {
        Navigator.pop(ctx);
        _deleteRange(f, t);
      },
    ),
  );

  void _openAddSheet() {
    final top = _rows.fold<double>(0, (m, r) => r.n > m ? r.n : m);
    final next = _rows.isEmpty ? 1.0 : top.floorToDouble() + 1;
    _openSheet(
      (ctx) => _ChapterAddSheet(
        initialNumber: _fmtChNum(next),
        onAdd: (n, w) {
          Navigator.pop(ctx);
          _addOne(n, w);
        },
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final total = _rows.fold<int>(0, (s, r) => s + r.w);
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Главы'),
        actions: [
          IconButton(
            tooltip: 'Заполнить диапазон',
            icon: Icon(Icons.edit_note_rounded, color: appState.accent),
            onPressed: _openRangeSheet,
          ),
          IconButton(
            tooltip: 'Добавить главу',
            icon: Icon(Icons.add_rounded, color: appState.accent),
            onPressed: _openAddSheet,
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 560),
          child: Column(
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(kP, kPs, kP, kPs),
                child: Column(
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: kP,
                        vertical: 11,
                      ),
                      decoration: BoxDecoration(
                        color: appState.accentDim,
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                        border: Border.all(
                          color: appState.accent.withOpacity(0.2),
                        ),
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            'Глав: ${_rows.length}',
                            style: GoogleFonts.plusJakartaSans(
                              color: appState.accent,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          Text(
                            'Слов: ${fmtNum(total)}',
                            style: GoogleFonts.plusJakartaSans(
                              color: appState.accent,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ],
                      ),
                    ),
                    if (_rows.length > 12) ...[
                      const SizedBox(height: kPs),
                      TextField(
                        controller: _jumpCtrl,
                        keyboardType: const TextInputType.numberWithOptions(
                          decimal: true,
                        ),
                        inputFormatters: [
                          FilteringTextInputFormatter.allow(
                            RegExp(r'^\d*\.?\d*$'),
                          ),
                        ],
                        onSubmitted: (_) => _jump(),
                        decoration: InputDecoration(
                          hintText: 'Перейти к главе №',
                          prefixIcon: const Icon(
                            Icons.search_rounded,
                            size: 18,
                            color: Colors.grey,
                          ),
                          suffixIcon: IconButton(
                            icon: Icon(
                              Icons.arrow_forward_rounded,
                              size: 18,
                              color: appState.accent,
                            ),
                            onPressed: _jump,
                          ),
                        ),
                      ),
                    ],
                  ],
                ),
              ),
              Expanded(
                child: _rows.isEmpty
                    ? Center(
                        child: Padding(
                          padding: const EdgeInsets.all(kPl),
                          child: Text(
                            'Глав пока нет.\n«+» — добавить одну главу,\nзначок справа — заполнить диапазон.',
                            textAlign: TextAlign.center,
                            style: _T.rowSub,
                          ),
                        ),
                      )
                    : ListView.builder(
                        controller: _scroll,
                        itemExtent: _extent,
                        itemCount: _rows.length,
                        padding: const EdgeInsets.fromLTRB(kP, 0, kP, 24),
                        itemBuilder: (_, i) {
                          final r = _rows[i];
                          return Padding(
                            key: ObjectKey(r),
                            padding: const EdgeInsets.symmetric(vertical: 6),
                            child: Row(
                              children: [
                                SizedBox(
                                  width: 100,
                                  child: TextFormField(
                                    initialValue: _fmtChNum(r.n),
                                    keyboardType:
                                        const TextInputType.numberWithOptions(
                                          decimal: true,
                                        ),
                                    inputFormatters: [
                                      FilteringTextInputFormatter.allow(
                                        RegExp(r'^\d*\.?\d*$'),
                                      ),
                                    ],
                                    onChanged: (v) {
                                      final d = double.tryParse(v);
                                      if (d != null) {
                                        r.n = d;
                                        widget.onChanged();
                                      }
                                    },
                                    decoration: const InputDecoration(
                                      isDense: true,
                                      prefixText: '№ ',
                                    ),
                                  ),
                                ),
                                const SizedBox(width: kPs),
                                Expanded(
                                  child: TextFormField(
                                    initialValue: r.w > 0 ? '${r.w}' : '',
                                    keyboardType: TextInputType.number,
                                    inputFormatters: [
                                      FilteringTextInputFormatter.digitsOnly,
                                    ],
                                    onChanged: (v) {
                                      r.w = int.tryParse(v) ?? 0;
                                      _wordsChanged();
                                    },
                                    decoration: const InputDecoration(
                                      isDense: true,
                                      hintText: 'Слов',
                                    ),
                                  ),
                                ),
                                const SizedBox(width: kPs),
                                GestureDetector(
                                  onTap: () => _remove(r),
                                  child: Container(
                                    padding: const EdgeInsets.all(9),
                                    decoration: BoxDecoration(
                                      color: appState.cDropped.withOpacity(0.1),
                                      borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                                    ),
                                    child: Icon(
                                      Icons.remove_rounded,
                                      color: appState.cDropped,
                                      size: 18,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          );
                        },
                      ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Добавить одну главу (подходит для дробных: 1.5, 2.4 …)
class _ChapterAddSheet extends StatefulWidget {
  final String initialNumber;
  final void Function(double n, int words) onAdd;
  const _ChapterAddSheet({required this.initialNumber, required this.onAdd});
  @override
  State<_ChapterAddSheet> createState() => _ChapterAddSheetState();
}

class _ChapterAddSheetState extends State<_ChapterAddSheet> {
  late final TextEditingController _n = TextEditingController(
    text: widget.initialNumber,
  );
  final _w = TextEditingController();

  @override
  void dispose() {
    _n.dispose();
    _w.dispose();
    super.dispose();
  }

  void _submit() {
    final n = double.tryParse(_n.text);
    if (n == null) return;
    widget.onAdd(n, int.tryParse(_w.text) ?? 0);
  }

  @override
  Widget build(BuildContext context) => SafeArea(
    child: Padding(
      padding: EdgeInsets.fromLTRB(
        kP,
        kP,
        kP,
        kP + MediaQuery.of(context).viewInsets.bottom,
      ),
      child: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Добавить главу',
              style: GoogleFonts.plusJakartaSans(
                fontSize: 17,
                fontWeight: FontWeight.w800,
              ),
            ),
            const SizedBox(height: 4),
            Text(
              'Подходит для дробных глав: 1.5, 2.4 — через точку.',
              style: _T.rowSub,
            ),
            const SizedBox(height: kP),
            Row(
              children: [
                SizedBox(
                  width: 120,
                  child: TextField(
                    controller: _n,
                    keyboardType: const TextInputType.numberWithOptions(
                      decimal: true,
                    ),
                    inputFormatters: [
                      FilteringTextInputFormatter.allow(RegExp(r'^\d*\.?\d*$')),
                    ],
                    decoration: const InputDecoration(labelText: 'Глава №'),
                  ),
                ),
                const SizedBox(width: kPs),
                Expanded(
                  child: TextField(
                    controller: _w,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    onSubmitted: (_) => _submit(),
                    decoration: const InputDecoration(labelText: 'Слов'),
                  ),
                ),
              ],
            ),
            const SizedBox(height: kP),
            SizedBox(
              width: double.infinity,
              height: 50,
              child: ElevatedButton(
                onPressed: _submit,
                style: ElevatedButton.styleFrom(
                  backgroundColor: appState.accent,
                  elevation: 0,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                ),
                child: Text(
                  'Добавить',
                  style: GoogleFonts.plusJakartaSans(
                    color: Colors.white,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    ),
  );
}

/// Диапазон целых глав: с главы, по главу, слов (на каждую / всего поровну)
class _ChapterRangeSheet extends StatefulWidget {
  final void Function(int from, int to, int words, bool isTotal) onFill;
  final void Function(int from, int to) onDelete;
  const _ChapterRangeSheet({required this.onFill, required this.onDelete});
  @override
  State<_ChapterRangeSheet> createState() => _ChapterRangeSheetState();
}

class _ChapterRangeSheetState extends State<_ChapterRangeSheet> {
  final _from = TextEditingController();
  final _to = TextEditingController();
  final _words = TextEditingController();
  bool _isTotal = true;

  @override
  void dispose() {
    _from.dispose();
    _to.dispose();
    _words.dispose();
    super.dispose();
  }

  int? get _f => int.tryParse(_from.text);
  int? get _t => int.tryParse(_to.text);
  int? get _w => int.tryParse(_words.text);
  bool get _rangeOk =>
      _f != null && _t != null && _t! >= _f! && _t! - _f! <= 5000;

  Widget _num(TextEditingController c, String label) => Expanded(
    child: TextField(
      controller: c,
      keyboardType: TextInputType.number,
      inputFormatters: [FilteringTextInputFormatter.digitsOnly],
      onChanged: (_) => setState(() {}),
      decoration: InputDecoration(labelText: label),
    ),
  );

  @override
  Widget build(BuildContext context) {
    final canApply = _rangeOk && _w != null;
    return SafeArea(
      child: Padding(
        padding: EdgeInsets.fromLTRB(
          kP,
          kP,
          kP,
          kP + MediaQuery.of(context).viewInsets.bottom,
        ),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Заполнить диапазон',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 17,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                'Создаёт целые главы (1, 2, 3…), недостающие добавятся. '
                'Дробные главы (1.5, 2.4) добавляйте по одной через «+».',
                style: _T.rowSub,
              ),
              const SizedBox(height: kP),
              Row(
                children: [
                  _num(_from, 'С главы'),
                  const SizedBox(width: kPs),
                  _num(_to, 'По главу'),
                ],
              ),
              const SizedBox(height: kPs),
              TextField(
                controller: _words,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                onChanged: (_) => setState(() {}),
                decoration: InputDecoration(
                  labelText: _isTotal
                      ? 'Всего слов в диапазоне'
                      : 'Слов в каждой главе',
                ),
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  ChoiceChip(
                    label: const Text('Всего на диапазон'),
                    selected: _isTotal,
                    onSelected: (_) => setState(() => _isTotal = true),
                  ),
                  const SizedBox(width: 8),
                  ChoiceChip(
                    label: const Text('На каждую главу'),
                    selected: !_isTotal,
                    onSelected: (_) => setState(() => _isTotal = false),
                  ),
                ],
              ),
              if (_isTotal && _rangeOk && _w != null) ...[
                const SizedBox(height: 8),
                Text(
                  'По ~${fmtNum((_w! / (_t! - _f! + 1)).round())} слов на главу '
                  '(${_t! - _f! + 1} гл.)',
                  style: _T.minimalMeta,
                ),
              ],
              const SizedBox(height: kP),
              SizedBox(
                width: double.infinity,
                height: 50,
                child: ElevatedButton(
                  onPressed: canApply
                      ? () => widget.onFill(_f!, _t!, _w!, _isTotal)
                      : null,
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    elevation: 0,
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    ),
                  ),
                  child: Text(
                    'Применить',
                    style: GoogleFonts.plusJakartaSans(
                      color: Colors.white,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ),
              ),
              const SizedBox(height: kPs),
              SizedBox(
                width: double.infinity,
                height: 46,
                child: OutlinedButton(
                  onPressed: _rangeOk ? () => widget.onDelete(_f!, _t!) : null,
                  style: OutlinedButton.styleFrom(
                    side: BorderSide(
                      color: appState.cDropped.withOpacity(
                        _rangeOk ? 0.7 : 0.25,
                      ),
                    ),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    ),
                  ),
                  child: Text(
                    'Удалить главы диапазона',
                    style: GoogleFonts.plusJakartaSans(
                      color: appState.cDropped,
                      fontWeight: FontWeight.w600,
                      fontSize: 13,
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _StepIndicator extends StatelessWidget {
  final int current;
  final ValueChanged<int> onTap;
  const _StepIndicator({required this.current, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(kP, 0, kP, 12),
      child: Row(
        children: List.generate(3, (i) {
          final done = i < current;
          final active = i == current;
          return Expanded(
            child: GestureDetector(
              onTap: () {
                if (done) onTap(i);
              },
              child: Padding(
                padding: EdgeInsets.only(right: i < 2 ? 8 : 0),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    AnimatedContainer(
                      duration: const Duration(milliseconds: 280),
                      height: 3,
                      decoration: BoxDecoration(
                        color: active || done
                            ? appState.accent
                            : Colors.grey.withOpacity(0.25),
                        borderRadius: BorderRadius.circular(_uiRadius(2)),
                      ),
                    ),
                    const SizedBox(height: 5),
                    Text(
                      _kStepTitles[i],
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 11,
                        fontWeight: active ? FontWeight.w700 : FontWeight.w500,
                        color: active
                            ? appState.accent
                            : done
                            ? Colors.grey
                            : Colors.grey.withOpacity(0.5),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          );
        }),
      ),
    );
  }
}

class _StepCover extends StatelessWidget {
  final bool hasCover;
  final Color coverColor;
  final Widget? coverChild;
  final TextEditingController title;
  final TextEditingController author;
  final TextEditingController description;
  final VoidCallback onPickImage;
  final bool isDark;
  const _StepCover({
    required this.hasCover,
    required this.coverColor,
    required this.coverChild,
    required this.title,
    required this.onPickImage,
    required this.isDark,
    required this.author,
    required this.description,
  });

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(kP, kPl, kP, kP),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Center(
            child: GestureDetector(
              onTap: onPickImage,
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 200),
                height: 200,
                width: 138,
                decoration: BoxDecoration(
                  color: hasCover ? coverColor : Colors.transparent,
                  borderRadius: BorderRadius.circular(_uiRadius(kR + 4)),
                  boxShadow: !appState.notAiUi && (hasCover) ? [
                          _notAiBoxShadow(
                            color: coverColor.withOpacity(0.35),
                            blurRadius: 24,
                            offset: const Offset(0, 8),
                          ),
                        ]
                      : null,
                ),
                child: ClipRRect(
                  borderRadius: BorderRadius.circular(_uiRadius(kR + 4)),
                  child: Stack(
                    children: [
                      if (hasCover && coverChild != null)
                        Positioned.fill(child: coverChild!),
                      if (!hasCover)
                        Positioned.fill(
                          child: CustomPaint(
                            painter: _DashedBorderPainter(),
                            child: Center(
                              child: Column(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Icon(
                                    Icons.camera_alt_rounded,
                                    color: appState.accent,
                                    size: 32,
                                  ),
                                  const SizedBox(height: 8),
                                  Text(
                                    'Обложка',
                                    style: GoogleFonts.plusJakartaSans(
                                      color: appState.accent,
                                      fontSize: 11,
                                      fontWeight: FontWeight.w700,
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ),
                      if (hasCover)
                        Positioned(
                          bottom: 0,
                          left: 0,
                          right: 0,
                          child: Container(
                            padding: const EdgeInsets.symmetric(vertical: 8),
                            decoration: BoxDecoration(
                              gradient: appState.notAiUi ? null : LinearGradient(
                                begin: Alignment.topCenter,
                                end: Alignment.bottomCenter,
                                colors: [
                                  Colors.transparent,
                                  Colors.black.withOpacity(0.72),
                                ],
                              ),
                            ),
                            child: Center(
                              child: Text(
                                'Изменить',
                                style: GoogleFonts.plusJakartaSans(
                                  color: Colors.white,
                                  fontSize: 11,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
              ),
            ),
          ),
          const SizedBox(height: kPl + 8),
          Text('НАЗВАНИЕ', style: _T.section),
          const SizedBox(height: kPs),
          TextField(
            controller: title,
            autofocus: true,
            textCapitalization: TextCapitalization.sentences,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 16,
              fontWeight: FontWeight.w600,
            ),
            decoration: const InputDecoration(hintText: 'Введите название...'),
          ),
          const SizedBox(height: kP),
          Row(
            children: [
              const Icon(
                Icons.info_outline_rounded,
                size: 14,
                color: Colors.grey,
              ),
              const SizedBox(width: 6),
              Text(
                'Обложка необязательна',
                style: GoogleFonts.plusJakartaSans(
                  color: Colors.grey,
                  fontSize: 12,
                ),
              ),
            ],
          ),
          const SizedBox(height: kPl),
          Text('АВТОР', style: _T.section),
          const SizedBox(height: kPs),
          TextField(
            controller: author,
            textCapitalization: TextCapitalization.words,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 14,
              fontWeight: FontWeight.w600,
            ),
            decoration: const InputDecoration(hintText: 'Необязательно'),
          ),
          const SizedBox(height: kPl),
          Text('ОПИСАНИЕ', style: _T.section),
          const SizedBox(height: kPs),
          TextField(
            controller: description,
            minLines: 3,
            maxLines: 6,
            textCapitalization: TextCapitalization.sentences,
            style: GoogleFonts.plusJakartaSans(fontSize: 14),
            decoration: const InputDecoration(
              hintText: 'Краткое описание сюжета...',
            ),
          ),
        ],
      ),
    );
  }
}

class _StepStatus extends StatelessWidget {
  final BookStatus status;
  final bool isSeries, isWeb, isSingle, countVols, isDark;
  final Color card;
  final ValueChanged<BookStatus> onStatus;
  final ValueChanged<bool> onCountVols;
  final bool enableHybrid, isHybrid;
  final bool enableVN, isVN;
  final bool enableAudio, isAudio;
  final ValueChanged<bool> onAudio;
  final String formatGroupValue;
  final ValueChanged<String> onFormat;
  const _StepStatus({
    required this.status,
    required this.isSeries,
    required this.isWeb,
    required this.isSingle,
    required this.countVols,
    required this.isDark,
    required this.card,
    required this.onStatus,
    required this.onCountVols,
    required this.enableHybrid,
    required this.isHybrid,
    required this.enableVN,
    required this.isVN,
    required this.enableAudio,
    required this.isAudio,
    required this.onAudio,
    required this.formatGroupValue,
    required this.onFormat,
  });

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(kP, kPl, kP, kP),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('СТАТУС', style: _T.section),
          const SizedBox(height: kPs),
          ...BookStatus.values.map((s) {
            final sel = status == s;
            return Padding(
              padding: const EdgeInsets.only(bottom: kPs - 2),
              child: GestureDetector(
                onTap: () => onStatus(s),
                child: AnimatedContainer(
                  duration: const Duration(milliseconds: 150),
                  padding: const EdgeInsets.symmetric(
                    horizontal: kP,
                    vertical: 13,
                  ),
                  decoration: BoxDecoration(
                    color: sel ? s.color.withOpacity(0.10) : card,
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    border: Border.all(
                      color: sel
                          ? s.color
                          : (isDark ? Colors.white12 : Colors.black12),
                      width: sel ? 1.5 : 1,
                    ),
                  ),
                  child: Row(
                    children: [
                      Container(
                        width: 10,
                        height: 10,
                        decoration: BoxDecoration(
                          color: s.color,
                          shape: BoxShape.circle,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Text(
                          s.label,
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 15,
                            fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                            color: sel ? s.color : null,
                          ),
                        ),
                      ),
                      if (sel)
                        Icon(
                          Icons.check_circle_rounded,
                          color: s.color,
                          size: 18,
                        ),
                    ],
                  ),
                ),
              ),
            );
          }),
          const SizedBox(height: kP),
          Text('ФОРМАТ ИЗДАНИЯ', style: _T.section),
          const SizedBox(height: kPs),
          Container(
            padding: const EdgeInsets.all(4),
            decoration: BoxDecoration(
              color: card,
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            
              border: appState.notAiUi
                  ? Border.all(
                      color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                      width: 0.7,
                    )
                  : null,
                ),
            child: Material(
              type: MaterialType.transparency,
              child: Column(
                children: [
                  if (enableHybrid) ...[
                    RadioListTile<String>(
                      value: 'hybrid',
                      groupValue: formatGroupValue,
                      activeColor: appState.accent,
                      title: Text('LN+WN Гибрид', style: _T.radioBold),
                      subtitle: Text(
                        'Комплексный формат (LN тома + WN онгоинг главы)',
                        style: _T.radioSub,
                      ),
                      secondary: const Icon(Icons.bolt_rounded),
                      onChanged: (val) {
                        if (val != null) onFormat(val);
                      },
                    ),
                    Divider(
                      height: 1,
                      indent: kP,
                      endIndent: kP,
                      color: Theme.of(context).dividerColor,
                    ),
                  ],
                  RadioListTile<String>(
                    value: 'series',
                    groupValue: formatGroupValue,
                    activeColor: appState.accent,
                    title: Text('Серия томов', style: _T.radioBold),
                    subtitle: Text(
                      'Серийное издание печатных томов (LN / Книги)',
                      style: _T.radioSub,
                    ),
                    secondary: const Icon(Icons.layers_rounded),
                    onChanged: (val) {
                      if (val != null) onFormat(val);
                    },
                  ),
                  Divider(
                    height: 1,
                    indent: kP,
                    endIndent: kP,
                    color: Theme.of(context).dividerColor,
                  ),
                  RadioListTile<String>(
                    value: 'web',
                    groupValue: formatGroupValue,
                    activeColor: appState.accent,
                    title: Text('Веб-новелла', style: _T.radioBold),
                    subtitle: Text(
                      'Азиатские веб-романы, разбитые строго по главам (WN)',
                      style: _T.radioSub,
                    ),
                    secondary: const Icon(Icons.language_rounded),
                    onChanged: (val) {
                      if (val != null) onFormat(val);
                    },
                  ),
                  Divider(
                    height: 1,
                    indent: kP,
                    endIndent: kP,
                    color: Theme.of(context).dividerColor,
                  ),
                  RadioListTile<String>(
                    value: 'single',
                    groupValue: formatGroupValue,
                    activeColor: appState.accent,
                    title: Text('Сингл (Одиночное)', style: _T.radioBold),
                    subtitle: Text(
                      'Одиночный роман (Ваншот / Том-сингл)',
                      style: _T.radioSub,
                    ),
                    secondary: const Icon(Icons.menu_book_rounded),
                    onChanged: (val) {
                      if (val != null) onFormat(val);
                    },
                  ),
                  if (enableVN) ...[
                    Divider(
                      height: 1,
                      indent: kP,
                      endIndent: kP,
                      color: Theme.of(context).dividerColor,
                    ),
                    RadioListTile<String>(
                      value: 'vn',
                      groupValue: formatGroupValue,
                      activeColor: appState.accent,
                      title: Text(
                        'Визуальная новелла (VN)',
                        style: _T.radioBold,
                      ),
                      subtitle: Text(
                        'Прогресс по пройденным концовкам',
                        style: _T.radioSub,
                      ),
                      secondary: const Icon(Icons.videogame_asset_rounded),
                      onChanged: (val) {
                        if (val != null) onFormat(val);
                      },
                    ),
                  ],
                ],
              ),
            ),
          ),
          if (!isHybrid && !isVN && (!isWeb || enableAudio || isAudio)) ...[
            const SizedBox(height: 12),
            Container(
              decoration: BoxDecoration(
                color: card,
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              
                border: appState.notAiUi
                    ? Border.all(
                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                        width: 0.7,
                      )
                    : null,
                  ),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  if (!isAudio && !isWeb)
                    _SwitchRow(
                      'Учитывать тома',
                      countVols,
                      'Отключите для изданий без томов',
                      (v) => onCountVols(v),
                    ),
                  if (enableAudio || isAudio)
                    _SwitchRow(
                      'Прослушано (аудио)',
                      isAudio,
                      isAudio
                          ? (isWeb
                                ? 'Вводятся только главы, слова не учитываются'
                                : 'Вводятся только тома, слова не учитываются')
                          : 'Включите, если тайтл не прочитан, а прослушан',
                      onAudio,
                    ),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _StepData extends StatelessWidget {
  final TextEditingController words, vols, totalVols;
  final TextEditingController webChaps, totalWebChaps;
  final bool countVols, detailed, ongoing, isWeb;
  final List<_VolCtrl> volCtrls;
  final int totalDetailed;
  final bool detailedCh;
  final List<_ChRow> chRows;
  final ValueChanged<bool> onToggleDetailedCh;
  final VoidCallback onChangedCh;
  final Color card;
  final ValueChanged<bool> onToggleDetailed, onToggleOngoing;
  final VoidCallback onAddVol, onChanged;
  final ValueChanged<int> onRemoveVol;
  final bool showBookmarks;
  final TextEditingController bookmarkCtrl;
  final bool isHybrid;
  final TextEditingController hybridWebChaps, hybridTotalWebChaps;
  final bool isVN;
  final bool isAudio;
  final TextEditingController endingsRead, endingsTotal;
  final bool enableTotalWords;
  final TextEditingController totalWordsCtrl;
  final bool enableRating;
  final int ratingScale;
  final int? ratingValue;
  final ValueChanged<int?> onRatingChanged;
  final bool enableAdaptationStart;
  final TextEditingController startVolumeCtrl, startChapterCtrl;
  final bool isSeries, isSingle;
  final bool enableGenres;
  final List<String> genres;
  final ValueChanged<List<String>> onGenresChanged;
  final TextEditingController dropReasonCtrl;
  final BookStatus status;
  final bool showInReviews;
  final ValueChanged<bool> onShowInReviews;
  const _StepData({
    required this.words,
    required this.vols,
    required this.totalVols,
    required this.webChaps,
    required this.totalWebChaps,
    required this.countVols,
    required this.detailed,
    required this.ongoing,
    required this.isWeb,
    required this.volCtrls,
    required this.totalDetailed,
    required this.detailedCh,
    required this.chRows,
    required this.onToggleDetailedCh,
    required this.onChangedCh,
    required this.card,
    required this.onToggleDetailed,
    required this.onToggleOngoing,
    required this.onAddVol,
    required this.onRemoveVol,
    required this.onChanged,
    required this.showBookmarks,
    required this.bookmarkCtrl,
    required this.isHybrid,
    required this.hybridWebChaps,
    required this.hybridTotalWebChaps,
    required this.isVN,
    required this.isAudio,
    required this.endingsRead,
    required this.endingsTotal,
    required this.enableTotalWords,
    required this.totalWordsCtrl,
    required this.enableRating,
    required this.ratingScale,
    required this.ratingValue,
    required this.onRatingChanged,
    required this.enableAdaptationStart,
    required this.startVolumeCtrl,
    required this.startChapterCtrl,
    required this.isSeries,
    required this.isSingle,
    required this.enableGenres,
    required this.genres,
    required this.onGenresChanged,
    required this.dropReasonCtrl,
    required this.status,
    required this.showInReviews,
    required this.onShowInReviews,
  });

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      padding: const EdgeInsets.fromLTRB(kP, kPl, kP, kP),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          if (showBookmarks) ...[
            Text('ЗАКЛАДКА', style: _T.section),
            const SizedBox(height: kPs),
            TextField(
              controller: bookmarkCtrl,
              decoration: InputDecoration(
                hintText: 'Впишите главу/том, например: 1.4 глава, 1х3.3',
                prefixIcon: Icon(
                  Icons.bookmark_rounded,
                  size: 18,
                  color: appState.accent,
                ),
              ),
              style: GoogleFonts.plusJakartaSans(fontSize: 14),
            ),
            const SizedBox(height: kPl),
          ],
          if (enableAdaptationStart) ...[
            Text('СТАРТ ПОСЛЕ АДАПТАЦИИ', style: _T.section),
            const SizedBox(height: kPs),
            if (isSeries || isSingle) ...[
              TextField(
                controller: startVolumeCtrl,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                decoration: InputDecoration(
                  labelText: 'Начальный том (с какого начали)',
                  prefixIcon: Icon(
                    Icons.play_arrow_rounded,
                    color: appState.accent,
                  ),
                ),
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
              ),
            ],
            if (isWeb || isHybrid) ...[
              if (isSeries || isSingle) const SizedBox(height: kPs),
              TextField(
                controller: startChapterCtrl,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                decoration: InputDecoration(
                  labelText: 'Начальная глава (с какой начали)',
                  prefixIcon: Icon(
                    Icons.play_arrow_rounded,
                    color: appState.accent,
                  ),
                ),
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
              ),
            ],
            const SizedBox(height: kPl),
          ],
          if (enableRating) ...[
            Text('ОЦЕНКА ТАЙТЛА', style: _T.section),
            const SizedBox(height: kPs),
            _buildRatingSelector(context),
            const SizedBox(height: kPl),
          ],
          if (enableGenres) ...[
            Text('ЖАНРЫ', style: _T.section),
            const SizedBox(height: kPs),
            _GenreEditor(selectedGenres: genres, onChanged: onGenresChanged),
            const SizedBox(height: kPl),
          ],
          if (isVN) ...[
            Text('ПРОГРЕСС КОНЦОВОК', style: _T.section),
            const SizedBox(height: kPs),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: endingsRead,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      labelText: 'Пройдено концовок',
                      prefixIcon: Icon(
                        Icons.videogame_asset_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: TextField(
                    controller: endingsTotal,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      labelText: 'Всего концовок',
                      hintText: 'Необяз.',
                      prefixIcon: Icon(
                        Icons.bookmark_border_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: kPl),
          ],
          if (isWeb) ...[
            Text('ПРОГРЕСС ГЛАВ ВЕБ-НОВЕЛЛЫ', style: _T.section),
            const SizedBox(height: kPs),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: webChaps,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: InputDecoration(
                      labelText: isAudio ? 'Прослушано глав' : 'Прочитано глав',
                      prefixIcon: Icon(
                        Icons.format_list_numbered_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: TextField(
                    controller: totalWebChaps,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      labelText: 'Всего глав',
                      hintText: 'Необяз.',
                      prefixIcon: Icon(
                        Icons.bookmark_border_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: kPl),
          ],
          if (isHybrid) ...[
            Text('ПРОГРЕСС ВЕБ-ГЛАВ (В ГИБРИДЕ)', style: _T.section),
            const SizedBox(height: kPs),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: hybridWebChaps,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      labelText: 'Прочитано веб-глав',
                      prefixIcon: Icon(
                        Icons.format_list_numbered_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: TextField(
                    controller: hybridTotalWebChaps,
                    keyboardType: TextInputType.number,
                    inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                    decoration: const InputDecoration(
                      labelText: 'Всего глав',
                      hintText: 'Необяз.',
                      prefixIcon: Icon(
                        Icons.bookmark_border_rounded,
                        size: 18,
                        color: Colors.grey,
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: kPl),
          ],
          if (isAudio && !isWeb) ...[
            Text('ПРОСЛУШАНО ТОМОВ', style: _T.section),
            const SizedBox(height: kPs),
            TextField(
              controller: vols,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: const InputDecoration(
                prefixIcon: Icon(
                  Icons.headphones_rounded,
                  size: 18,
                  color: Colors.grey,
                ),
              ),
            ),
            const SizedBox(height: kPl),
            Text('ВСЕГО ТОМОВ В СЕРИИ', style: _T.section),
            const SizedBox(height: kPs),
            _CardGroup(
              children: [
                _SwitchRow(
                  'Онгоинг',
                  ongoing,
                  ongoing ? 'Отображается как 5/?' : 'Кол-во томов известно',
                  onToggleOngoing,
                ),
              ],
            ),
            if (!ongoing) ...[
              const SizedBox(height: kPs),
              TextField(
                controller: totalVols,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                decoration: const InputDecoration(
                  hintText: 'Необязательно — напр. 25',
                  prefixIcon: Icon(
                    Icons.bookmark_border_rounded,
                    size: 18,
                    color: Colors.grey,
                  ),
                ),
              ),
            ],
          ],
          if (!isVN && !isAudio) ...[
            Text('СЛОВА И РАСЧЁТЫ', style: _T.section),
            const SizedBox(height: kPs),
            if (isWeb) ...[
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Расчёт по главам',
                    detailedCh,
                    detailedCh
                        ? 'Записывать слова каждой главы'
                        : 'Ввести суммарно',
                    onToggleDetailedCh,
                  ),
                ],
              ),
              const SizedBox(height: kP),
            ],
            if (!isWeb && countVols) ...[
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Расчёт по томам',
                    detailed,
                    detailed
                        ? 'Записывать слова каждого тома'
                        : 'Ввести суммарно по книге',
                    onToggleDetailed,
                  ),
                ],
              ),
              const SizedBox(height: kP),
            ],
            if (isWeb && detailedCh) ...[
              _ChapterWordsEditor(rows: chRows, onChanged: onChangedCh),
            ] else if (!isWeb && detailed) ...[
              ...volCtrls.asMap().entries.map((e) {
                final i = e.key;
                final c = e.value;
                return Padding(
                  padding: const EdgeInsets.only(bottom: kPs),
                  child: Row(
                    children: [
                      SizedBox(
                        width: 76,
                        child: TextField(
                          controller: c.vol,
                          keyboardType: const TextInputType.numberWithOptions(
                            decimal: true,
                          ),
                          inputFormatters: [
                            FilteringTextInputFormatter.allow(
                              RegExp(r'^\d*\.?\d*$'),
                            ),
                          ],
                          onChanged: (_) => onChanged(),
                          decoration: const InputDecoration(labelText: 'Том'),
                        ),
                      ),
                      const SizedBox(width: kPs),
                      Expanded(
                        child: TextField(
                          controller: c.words,
                          keyboardType: TextInputType.number,
                          inputFormatters: [
                            FilteringTextInputFormatter.digitsOnly,
                          ],
                          onChanged: (_) => onChanged(),
                          decoration: const InputDecoration(labelText: 'Слов'),
                        ),
                      ),
                      const SizedBox(width: kPs),
                      GestureDetector(
                        onTap: () => onRemoveVol(i),
                        child: Container(
                          padding: const EdgeInsets.all(11),
                          decoration: BoxDecoration(
                            color: appState.cDropped.withOpacity(0.1),
                            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                          ),
                          child: Icon(
                            Icons.remove_rounded,
                            color: appState.cDropped,
                            size: 18,
                          ),
                        ),
                      ),
                    ],
                  ),
                );
              }),
              OutlinedButton.icon(
                onPressed: onAddVol,
                icon: Icon(Icons.add_rounded, color: appState.accent, size: 18),
                label: Text(
                  'Добавить том',
                  style: GoogleFonts.plusJakartaSans(
                    color: appState.accent,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                style: OutlinedButton.styleFrom(
                  side: BorderSide(color: appState.accent),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                  padding: const EdgeInsets.symmetric(vertical: 13),
                  minimumSize: const Size(double.infinity, 0),
                ),
              ),
              if (volCtrls.isNotEmpty) ...[
                const SizedBox(height: 10),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: kP,
                    vertical: 12,
                  ),
                  decoration: BoxDecoration(
                    color: appState.accentDim,
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    border: Border.all(color: appState.accent.withOpacity(0.2)),
                  ),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        'Томов: ${volCtrls.length}',
                        style: GoogleFonts.plusJakartaSans(
                          color: appState.accent,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      Text(
                        'Слов: ${fmtNum(totalDetailed)}',
                        style: GoogleFonts.plusJakartaSans(
                          color: appState.accent,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ],
                  ),
                ),
              ],
            ] else ...[
              Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('СЛОВ', style: _T.section),
                        const SizedBox(height: kPs),
                        TextField(
                          controller: words,
                          keyboardType: TextInputType.number,
                          inputFormatters: [
                            FilteringTextInputFormatter.digitsOnly,
                          ],
                          decoration: const InputDecoration(
                            prefixIcon: Icon(
                              Icons.text_fields_rounded,
                              size: 18,
                              color: Colors.grey,
                            ),
                          ),
                        ),
                      ],
                    ),
                  ),
                  if (countVols) ...[
                    const SizedBox(width: 12),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('ТОМОВ', style: _T.section),
                          const SizedBox(height: kPs),
                          TextField(
                            controller: vols,
                            keyboardType: TextInputType.number,
                            inputFormatters: [
                              FilteringTextInputFormatter.digitsOnly,
                            ],
                            decoration: const InputDecoration(
                              prefixIcon: Icon(
                                Icons.layers_rounded,
                                size: 18,
                                color: Colors.grey,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ],
                ],
              ),
            ],
            if (enableTotalWords) ...[
              const SizedBox(height: kPl),
              Text('ВСЕГО СЛОВ В ТАЙТЛЕ', style: _T.section),
              const SizedBox(height: kPs),
              TextField(
                controller: totalWordsCtrl,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                decoration: const InputDecoration(
                  hintText: 'Например: 1 200 000',
                  prefixIcon: Icon(
                    Icons.text_snippet_rounded,
                    size: 18,
                    color: Colors.grey,
                  ),
                ),
              ),
            ],
            if (countVols) ...[
              const SizedBox(height: kPl),
              Text('ВСЕГО ТОМОВ В СЕРИИ', style: _T.section),
              const SizedBox(height: kPs),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Онгоинг',
                    ongoing,
                    ongoing ? 'Отображается как 5/?' : 'Кол-во томов известно',
                    onToggleOngoing,
                  ),
                ],
              ),
              if (!ongoing) ...[
                const SizedBox(height: kPs),
                TextField(
                  controller: totalVols,
                  keyboardType: TextInputType.number,
                  inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                  decoration: const InputDecoration(
                    hintText: 'Необязательно — напр. 25',
                    prefixIcon: Icon(
                      Icons.bookmark_border_rounded,
                      size: 18,
                      color: Colors.grey,
                    ),
                  ),
                ),
              ],
            ],
          ],
          if (appState.enableEditorReviewAndDrop) ...[
            const SizedBox(height: kPl),
            Text('ЖУРНАЛ ОТЗЫВОВ', style: _T.section),
            const SizedBox(height: kPs),
            _CardGroup(
              children: [
                _SwitchRow(
                  'Показывать в отзывах',
                  showInReviews,
                  'Тайтл появится в журнале отзывов — впечатления пишутся там',
                  onShowInReviews,
                ),
              ],
            ),
            if (status == BookStatus.dropped) ...[
              const SizedBox(height: kPl),
              Text('ПОЧЕМУ БРОШЕНО', style: _T.section),
              const SizedBox(height: kPs),
              TextField(
                controller: dropReasonCtrl,
                maxLines: 4,
                minLines: 2,
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
                decoration: const InputDecoration(
                  hintText: 'Причина дропа...',
                  alignLabelWithHint: true,
                  prefixIcon: Icon(
                    Icons.heart_broken,
                    size: 18,
                    color: Color(0xFFF87171),
                  ),
                ),
              ),
            ],
          ],
        ],
      ),
    );
  }

  Widget _buildRatingSelector(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 10),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(ratingScale, (index) {
              final starVal = index + 1;
              bool isActive = false;
              if (ratingValue != null) {
                isActive = ratingScale == 5
                    ? (ratingValue! / 2).round() >= starVal
                    : ratingValue! >= starVal;
              }
              return GestureDetector(
                onTap: () =>
                    onRatingChanged(ratingScale == 5 ? starVal * 2 : starVal),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 2),
                  child: Icon(
                    isActive ? Icons.star_rounded : Icons.star_outline_rounded,
                    color: isActive ? appState.accent : Colors.grey.shade600,
                    size: ratingScale == 5 ? 32 : 24,
                  ),
                ),
              );
            }),
          ),
          if (ratingValue != null) ...[
            const SizedBox(height: 8),
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Text(
                  'Выбрано: ${ratingScale == 5 ? (ratingValue! / 2).round() : ratingValue} из $ratingScale',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 13,
                    fontWeight: FontWeight.w700,
                    color: appState.accent,
                  ),
                ),
                const SizedBox(width: 8),
                GestureDetector(
                  onTap: () => onRatingChanged(null),
                  child: Text(
                    'Сбросить',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 12,
                      color: appState.cDropped,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
              ],
            ),
          ],
        ],
      ),
    );
  }
}

class _PickerTile extends StatelessWidget {
  final IconData icon;
  final String label;
  final VoidCallback onTap;
  const _PickerTile(this.icon, this.label, this.onTap);
  @override
  Widget build(BuildContext context) => ListTile(
    leading: Container(
      padding: const EdgeInsets.all(8),
      decoration: BoxDecoration(
        color: appState.accentDim,
        borderRadius: BorderRadius.circular(_uiRadius(kRs)),
      ),
      child: Icon(icon, color: appState.accent, size: 20),
    ),
    title: Text(
      label,
      style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
    ),
    onTap: onTap,
  );
}

// ══════════════════════════════════════════════════════════
// ДОБАВИТЬ / РЕДАКТИРОВАТЬ ЭКРАНИЗАЦИЮ
// ══════════════════════════════════════════════════════════
class _SeasonCtrl {
  final TextEditingController total, watched, minutes;
  final List<TextEditingController> epCtrls = [];
  bool expanded = false;

  _SeasonCtrl({String t = '', String w = '', String m = ''})
    : total = TextEditingController(text: t),
      watched = TextEditingController(text: w),
      minutes = TextEditingController(text: m);

  int get epCount {
    final t = int.tryParse(total.text) ?? 0;
    final w = int.tryParse(watched.text) ?? 0;
    return t > w ? t : w;
  }

  void syncEpCtrls() {
    final n = epCount;
    while (epCtrls.length < n) epCtrls.add(TextEditingController());
    while (epCtrls.length > n) epCtrls.removeLast().dispose();
  }

  void dispose() {
    total.dispose();
    watched.dispose();
    minutes.dispose();
    for (final c in epCtrls) c.dispose();
  }
}

class AddEditAdaptScreen extends StatefulWidget {
  final Adaptation? adaptation;
  const AddEditAdaptScreen({super.key, this.adaptation});
  @override
  State<AddEditAdaptScreen> createState() => _AddEditAdaptState();
}

class _AddEditAdaptState extends State<AddEditAdaptScreen> {
  late TextEditingController _title, _bookmarkCtrl;
  late TextEditingController _dropReasonCtrl;
  late BookStatus _status;
  late bool _isMovie;
  late bool _showInReviews;
  int? _ratingValue;
  List<String> _genres = [];
  List<_SeasonCtrl> _ctrls = [];

  @override
  void initState() {
    super.initState();
    final a = widget.adaptation;
    _title = TextEditingController(text: a?.title ?? '');
    _bookmarkCtrl = TextEditingController(text: a?.currentBookmark ?? '');
    _status = a?.status ?? BookStatus.planned;
    _isMovie = a?.isMovie ?? false;
    _showInReviews = a?.showInReviews ?? false;
    _ratingValue = a?.rating;
    _genres = List<String>.from(a?.genres ?? []);
    _dropReasonCtrl = TextEditingController(text: a?.dropReason ?? '');
    _ctrls = (a != null && a.seasons.isNotEmpty)
        ? a.seasons.map((s) {
            final c = _SeasonCtrl(
              t: a.isMovie ? '' : (s.total > 0 ? s.total.toString() : ''),
              w: s.watched > 0 ? s.watched.toString() : '',
              m: s.episodeMin?.toString() ?? '',
            );
            for (final em in s.epMins) {
              c.epCtrls.add(TextEditingController(text: em?.toString() ?? ''));
            }
            c.syncEpCtrls();
            return c;
          }).toList()
        : [_SeasonCtrl()];
  }

  @override
  void dispose() {
    _title.dispose();
    _bookmarkCtrl.dispose();
    _dropReasonCtrl.dispose();
    for (final c in _ctrls) c.dispose();
    super.dispose();
  }

  bool get _hasData => _ctrls.any(
    (c) =>
        c.total.text.trim().isNotEmpty ||
        c.watched.text.trim().isNotEmpty ||
        c.minutes.text.trim().isNotEmpty ||
        c.epCtrls.any((e) => e.text.trim().isNotEmpty),
  );

  Future<void> _toggleType(bool movie) async {
    if (_isMovie == movie) return;
    if (_hasData) {
      final ok = await _confirm(
        context,
        title: 'Сменить тип экранизации?',
        message:
            'Введённые сезоны, серии и минуты относятся к типу «${_isMovie ? 'Фильм' : 'Сериал'}» и будут сброшены.',
        confirm: 'Сменить',
      );
      if (!ok) return;
      for (final c in _ctrls) c.dispose();
      _ctrls = [_SeasonCtrl()];
    }
    setState(() => _isMovie = movie);
  }

  int get _sumWatched =>
      _ctrls.fold(0, (s, c) => s + (int.tryParse(c.watched.text) ?? 0));
  int get _sumTotal => _isMovie
      ? _ctrls.length
      : _ctrls.fold(0, (s, c) => s + (int.tryParse(c.total.text) ?? 0));

  int _ctrlWatchedMin(_SeasonCtrl c) {
    final w = int.tryParse(c.watched.text) ?? 0;
    if (_isMovie) return w > 0 ? (int.tryParse(c.minutes.text) ?? 0) : 0;
    final def = int.tryParse(c.minutes.text) ?? 0;
    var sum = 0;
    for (var i = 0; i < w; i++) {
      final t = i < c.epCtrls.length ? int.tryParse(c.epCtrls[i].text) : null;
      sum += t ?? def;
    }
    return sum;
  }

  int get _sumMin => _ctrls.fold(0, (s, c) => s + _ctrlWatchedMin(c));

  void _save() {
    for (final c in _ctrls) {
      final w = int.tryParse(c.watched.text) ?? 0;
      final t = int.tryParse(c.total.text) ?? 0;
      if (!_isMovie && t > 0 && w > t) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              'Просмотрено серий больше, чем всего в сезоне',
              style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
            ),
            backgroundColor: appState.cDropped,
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            ),
            margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
          ),
        );
        return;
      }
    }
    final seasons = <AnimeSeason>[];
    for (var i = 0; i < _ctrls.length; i++) {
      final c = _ctrls[i];
      if (_isMovie) {
        seasons.add(
          AnimeSeason(
            number: i + 1,
            total: 1,
            watched: (int.tryParse(c.watched.text) ?? 0) > 0 ? 1 : 0,
            episodeMin: int.tryParse(c.minutes.text),
          ),
        );
      } else {
        c.syncEpCtrls();
        final epMins = <int?>[
          for (final e in c.epCtrls)
            e.text.trim().isEmpty ? null : int.tryParse(e.text),
        ];
        while (epMins.isNotEmpty && epMins.last == null) {
          epMins.removeLast();
        }
        seasons.add(
          AnimeSeason(
            number: i + 1,
            total: int.tryParse(c.total.text) ?? 0,
            watched: int.tryParse(c.watched.text) ?? 0,
            episodeMin: int.tryParse(c.minutes.text),
            epMins: epMins,
          ),
        );
      }
    }
    final prev = widget.adaptation;
    final reviews = prev?.reviews ?? <Review>[];
    final dropReason = _dropReasonCtrl.text.trim();
    final ad = Adaptation(
      id: prev?.id ?? DateTime.now().millisecondsSinceEpoch.toString(),
      title: _title.text.trim().isEmpty ? 'Без названия' : _title.text.trim(),
      status: _status,
      isMovie: _isMovie,
      seasons: seasons,
      currentBookmark: _bookmarkCtrl.text,
      rating: appState.enableRating ? _ratingValue : null,
      genres: appState.enableGenres ? _genres : (prev?.genres ?? []),
      reviews: reviews,
      dropReason: dropReason.isEmpty ? null : dropReason,
      showInReviews: _showInReviews,
    );
    prev == null ? appState.addAdaptation(ad) : appState.updateAdaptation(ad);
    Navigator.pop(context);
  }

  Widget cell(TextEditingController c, String hint, {VoidCallback? onExtra}) =>
      Expanded(
        child: TextField(
          controller: c,
          keyboardType: TextInputType.number,
          inputFormatters: [FilteringTextInputFormatter.digitsOnly],
          onChanged: (_) {
            onExtra?.call();
            setState(() {});
          },
          decoration: InputDecoration(
            hintText: hint,
            isDense: true,
            contentPadding: const EdgeInsets.symmetric(
              horizontal: 10,
              vertical: 12,
            ),
          ),
          style: GoogleFonts.plusJakartaSans(fontSize: 13),
        ),
      );

  Widget _seasonCard(int i, _SeasonCtrl c, bool isDark) {
    final watched = int.tryParse(c.watched.text) ?? 0;
    final epN = c.epCount;
    final defMin = int.tryParse(c.minutes.text);
    final rowMin = _ctrlWatchedMin(c);
    return Container(
      margin: const EdgeInsets.only(bottom: kPs),
      decoration: BoxDecoration(
        color: isDark
            ? Colors.white.withOpacity(0.03)
            : Colors.black.withOpacity(0.02),
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border.all(
          color: c.expanded
              ? appState.accent.withOpacity(0.45)
              : (isDark ? Colors.white10 : Colors.black12),
        ),
      ),
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(10, 8, 6, 8),
            child: Row(
              children: [
                GestureDetector(
                  onTap: () => setState(() => c.expanded = !c.expanded),
                  child: Row(
                    children: [
                      AnimatedRotation(
                        turns: c.expanded ? 0.5 : 0,
                        duration: const Duration(milliseconds: 220),
                        child: Icon(
                          Icons.expand_more_rounded,
                          color: c.expanded ? appState.accent : Colors.grey,
                          size: 20,
                        ),
                      ),
                      const SizedBox(width: 2),
                      Text(
                        'Сез.\n${i + 1}',
                        textAlign: TextAlign.center,
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: appState.accent,
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                cell(c.total, 'всего', onExtra: c.syncEpCtrls),
                const SizedBox(width: 6),
                cell(c.watched, 'смотр.', onExtra: c.syncEpCtrls),
                const SizedBox(width: 6),
                cell(c.minutes, 'мин/сер'),
                GestureDetector(
                  onTap: () => setState(() {
                    c.dispose();
                    _ctrls.removeAt(i);
                  }),
                  child: Padding(
                    padding: const EdgeInsets.all(8),
                    child: Icon(
                      Icons.remove_circle_outline_rounded,
                      color: appState.cDropped,
                      size: 18,
                    ),
                  ),
                ),
              ],
            ),
          ),
          if (c.expanded) ...[
            Divider(
              height: 1,
              indent: 12,
              endIndent: 12,
              color: Theme.of(context).dividerColor,
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(14, 10, 12, 12),
              child: epN == 0
                  ? Text(
                      'Укажите «всего» или «смотр.», чтобы задать минуты отдельным сериям',
                      style: _T.minimalMeta,
                    )
                  : Column(
                      children: [
                        for (var e = 0; e < epN; e++)
                          Padding(
                            padding: const EdgeInsets.only(bottom: 6),
                            child: Row(
                              children: [
                                SizedBox(
                                  width: 64,
                                  child: Text(
                                    'Серия ${e + 1}',
                                    style: GoogleFonts.plusJakartaSans(
                                      fontSize: 12,
                                      fontWeight: FontWeight.w600,
                                      color: e < watched
                                          ? appState.cReading
                                          : Colors.grey,
                                    ),
                                  ),
                                ),
                                Expanded(
                                  child: TextField(
                                    controller: c.epCtrls[e],
                                    keyboardType: TextInputType.number,
                                    inputFormatters: [
                                      FilteringTextInputFormatter.digitsOnly,
                                    ],
                                    onChanged: (_) => setState(() {}),
                                    decoration: InputDecoration(
                                      hintText: defMin != null
                                          ? '$defMin мин'
                                          : 'минуты',
                                      isDense: true,
                                      contentPadding:
                                          const EdgeInsets.symmetric(
                                            horizontal: 10,
                                            vertical: 10,
                                          ),
                                    ),
                                    style: GoogleFonts.plusJakartaSans(
                                      fontSize: 13,
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 8),
                                SizedBox(
                                  width: 60,
                                  child: Text(
                                    e < watched
                                        ? fmtDuration(
                                            (e < c.epCtrls.length
                                                    ? int.tryParse(
                                                        c.epCtrls[e].text,
                                                      )
                                                    : null) ??
                                                defMin ??
                                                0,
                                          )
                                        : '—',
                                    textAlign: TextAlign.right,
                                    style: _T.minimalMeta.copyWith(
                                      color: e < watched
                                          ? appState.cReading
                                          : Colors.grey,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                        Text(
                          'Пустое поле — длительность «мин/сер» по умолчанию',
                          style: _T.minimalMeta,
                        ),
                      ],
                    ),
            ),
            if (rowMin > 0)
              Padding(
                padding: const EdgeInsets.fromLTRB(14, 0, 12, 10),
                child: Row(
                  children: [
                    const Icon(
                      Icons.schedule_rounded,
                      size: 12,
                      color: Colors.grey,
                    ),
                    const SizedBox(width: 4),
                    Text(
                      'Просмотрено: ${fmtDuration(rowMin)}',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        color: appState.accent,
                      ),
                    ),
                  ],
                ),
              ),
          ],
        ],
      ),
    );
  }

  Widget _movieRow(int i, _SeasonCtrl c, bool isDark) {
    final watched = (int.tryParse(c.watched.text) ?? 0) > 0;
    final mins = int.tryParse(c.minutes.text) ?? 0;
    return Container(
      margin: const EdgeInsets.only(bottom: kPs),
      padding: const EdgeInsets.fromLTRB(10, 8, 6, 8),
      decoration: BoxDecoration(
        color: isDark
            ? Colors.white.withOpacity(0.03)
            : Colors.black.withOpacity(0.02),
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border.all(
          color: watched
              ? appState.cReading.withOpacity(0.4)
              : (isDark ? Colors.white10 : Colors.black12),
        ),
      ),
      child: Row(
        children: [
          SizedBox(
            width: 46,
            child: Text(
              'Фильм\n${i + 1}',
              textAlign: TextAlign.center,
              style: GoogleFonts.plusJakartaSans(
                fontSize: 11,
                fontWeight: FontWeight.w700,
                color: appState.accent,
              ),
            ),
          ),
          const SizedBox(width: 8),
          GestureDetector(
            onTap: () => setState(() => c.watched.text = watched ? '0' : '1'),
            child: AnimatedContainer(
              duration: const Duration(milliseconds: 180),
              height: 42,
              width: 52,
              decoration: BoxDecoration(
                color: watched
                    ? appState.cReading.withOpacity(0.15)
                    : (isDark
                          ? Colors.white.withOpacity(0.05)
                          : Colors.black.withOpacity(0.04)),
                borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                border: Border.all(
                  color: watched ? appState.cReading : Colors.transparent,
                ),
              ),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(
                    watched ? Icons.check_rounded : Icons.remove_rounded,
                    size: 16,
                    color: watched ? appState.cReading : Colors.grey,
                  ),
                  const SizedBox(width: 2),
                  Text(
                    watched ? 'да' : 'нет',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                      color: watched ? appState.cReading : Colors.grey,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(width: 6),
          Expanded(
            child: TextField(
              controller: c.minutes,
              keyboardType: TextInputType.number,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              onChanged: (_) => setState(() {}),
              decoration: InputDecoration(
                hintText: 'длительность, мин',
                isDense: true,
                contentPadding: const EdgeInsets.symmetric(
                  horizontal: 10,
                  vertical: 12,
                ),
              ),
              style: GoogleFonts.plusJakartaSans(fontSize: 13),
            ),
          ),
          const SizedBox(width: 4),
          SizedBox(
            width: 56,
            child: Text(
              watched && mins > 0 ? fmtDuration(mins) : '',
              textAlign: TextAlign.right,
              style: _T.minimalMeta.copyWith(color: appState.cReading),
            ),
          ),
          GestureDetector(
            onTap: () => setState(() {
              c.dispose();
              _ctrls.removeAt(i);
            }),
            child: Padding(
              padding: const EdgeInsets.all(8),
              child: Icon(
                Icons.remove_circle_outline_rounded,
                color: appState.cDropped,
                size: 18,
              ),
            ),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final card = Theme.of(context).cardColor;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: Text(
          widget.adaptation == null ? 'Новая экранизация' : 'Экранизация',
        ),
        actions: [
          _bkIconButton(
            context,
            icon: Icon(Icons.check_rounded, color: appState.accent),
            onPressed: _save,
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 60),
            children: [
              const _SectionLabel('НАЗВАНИЕ'),
              TextField(
                controller: _title,
                textCapitalization: TextCapitalization.sentences,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 15,
                  fontWeight: FontWeight.w600,
                ),
                decoration: const InputDecoration(
                  hintText: 'Например: Re:Zero (TV 2016)',
                ),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ТИП'),
              Row(
                children: [
                  _AdaptTypeTile(
                    icon: Icons.live_tv_rounded,
                    title: 'Сериал',
                    selected: !_isMovie,
                    onTap: () => _toggleType(false),
                  ),
                  const SizedBox(width: kPs),
                  _AdaptTypeTile(
                    icon: Icons.theaters_rounded,
                    title: 'Фильм',
                    selected: _isMovie,
                    onTap: () => _toggleType(true),
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('СТАТУС ПРОСМОТРА'),
              Wrap(
                spacing: kPs,
                runSpacing: kPs,
                children: BookStatus.values.map((s) {
                  final sel = _status == s;
                  return GestureDetector(
                    onTap: () => setState(() => _status = s),
                    child: AnimatedContainer(
                      duration: const Duration(milliseconds: 140),
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 8,
                      ),
                      decoration: BoxDecoration(
                        color: sel ? s.color.withOpacity(0.12) : card,
                        borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                        border: Border.all(
                          color: sel
                              ? s.color
                              : (isDark ? Colors.white12 : Colors.black12),
                          width: sel ? 1.5 : 1,
                        ),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Container(
                            width: 8,
                            height: 8,
                            decoration: BoxDecoration(
                              color: s.color,
                              shape: BoxShape.circle,
                            ),
                          ),
                          const SizedBox(width: 6),
                          Text(
                            s.labelAdapt,
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 13,
                              fontWeight: sel
                                  ? FontWeight.w700
                                  : FontWeight.w500,
                              color: sel ? s.color : null,
                            ),
                          ),
                        ],
                      ),
                    ),
                  );
                }).toList(),
              ),
              const SizedBox(height: kPl),
              _SectionLabel(_isMovie ? 'ФИЛЬМЫ' : 'СЕЗОНЫ И СЕРИИ'),
              ..._ctrls.asMap().entries.map(
                (e) => _isMovie
                    ? _movieRow(e.key, e.value, isDark)
                    : _seasonCard(e.key, e.value, isDark),
              ),
              OutlinedButton.icon(
                onPressed: () => setState(() => _ctrls.add(_SeasonCtrl())),
                icon: Icon(Icons.add_rounded, color: appState.accent, size: 18),
                label: Text(
                  _isMovie ? 'Добавить фильм' : 'Добавить сезон',
                  style: GoogleFonts.plusJakartaSans(
                    color: appState.accent,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                style: OutlinedButton.styleFrom(
                  side: BorderSide(color: appState.accent),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                  padding: const EdgeInsets.symmetric(vertical: 13),
                  minimumSize: const Size(double.infinity, 0),
                ),
              ),
              const SizedBox(height: 6),
              Text(
                _isMovie
                    ? 'Каждая строка — отдельный фильм: отметьте просмотр и длительность'
                    : '«мин/сер» — длительность по умолчанию; в развёрнутом сезоне можно задать минуты каждой серии. Сезоны с 0 серий тоже учитываются.',
                style: _T.minimalMeta,
              ),
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: kP,
                  vertical: 12,
                ),
                decoration: BoxDecoration(
                  color: appState.accentDim,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  border: Border.all(color: appState.accent.withOpacity(0.2)),
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Text(
                      _isMovie
                          ? 'Фильмы: $_sumWatched/$_sumTotal'
                          : 'Серии: $_sumWatched/$_sumTotal',
                      style: GoogleFonts.plusJakartaSans(
                        color: appState.accent,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                    Text(
                      'Время: ${fmtDuration(_sumMin)}',
                      style: GoogleFonts.plusJakartaSans(
                        color: appState.accent,
                        fontWeight: FontWeight.w700,
                      ),
                    ),
                  ],
                ),
              ),
              if (appState.showBookmarks) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ЗАКЛАДКА'),
                TextField(
                  controller: _bookmarkCtrl,
                  decoration: InputDecoration(
                    hintText: _isMovie
                        ? 'Например: 2 фильм, 1:12:30'
                        : 'Например: 2 сезон, 7 серия',
                    prefixIcon: Icon(
                      Icons.bookmark_rounded,
                      size: 18,
                      color: appState.accent,
                    ),
                  ),
                  style: GoogleFonts.plusJakartaSans(fontSize: 14),
                ),
              ],
              if (appState.enableRating) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ОЦЕНКА'),
                _RatingSelector(
                  value: _ratingValue,
                  onChanged: (v) => setState(() => _ratingValue = v),
                ),
              ],
              if (appState.enableGenres) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ЖАНРЫ'),
                _GenreEditor(
                  selectedGenres: _genres,
                  onChanged: (v) => setState(() => _genres = v),
                ),
              ],
              if (appState.enableEditorReviewAndDrop) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ЖУРНАЛ ОТЗЫВОВ'),
                _CardGroup(
                  children: [
                    _SwitchRow(
                      'Показывать в отзывах',
                      _showInReviews,
                      'Тайтл появится в журнале отзывов — впечатления пишутся там',
                      (v) => setState(() => _showInReviews = v),
                    ),
                  ],
                ),
                if (_status == BookStatus.dropped) ...[
                  const SizedBox(height: kPl),
                  const _SectionLabel('ПОЧЕМУ БРОШЕНО'),
                  TextField(
                    controller: _dropReasonCtrl,
                    maxLines: 4,
                    minLines: 2,
                    style: GoogleFonts.plusJakartaSans(fontSize: 14),
                    decoration: InputDecoration(
                      hintText: 'Причина, по которой вы бросили просмотр...',
                      alignLabelWithHint: true,
                      prefixIcon: Icon(
                        Icons.heart_broken,
                        size: 18,
                        color: appState.cDropped,
                      ),
                    ),
                  ),
                ],
              ],
            ],
          ),
        ),
      ),
    );
  }
}

class _AdaptTypeTile extends StatelessWidget {
  final IconData icon;
  final String title;
  final bool selected;
  final VoidCallback onTap;
  const _AdaptTypeTile({
    required this.icon,
    required this.title,
    required this.selected,
    required this.onTap,
  });
  @override
  Widget build(BuildContext context) {
    return Expanded(
      child: GestureDetector(
        onTap: onTap,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          padding: const EdgeInsets.symmetric(vertical: 12),
          decoration: BoxDecoration(
            color: selected
                ? appState.accent.withOpacity(0.12)
                : Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
            border: Border.all(
              color: selected
                  ? appState.accent
                  : (Theme.of(context).brightness == Brightness.dark
                        ? Colors.white12
                        : Colors.black12),
              width: selected ? 1.5 : 1,
            ),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(
                icon,
                size: 18,
                color: selected ? appState.accent : Colors.grey,
              ),
              const SizedBox(width: 8),
              Text(
                title,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 14,
                  fontWeight: selected ? FontWeight.w800 : FontWeight.w500,
                  color: selected ? appState.accent : null,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _RatingSelector extends StatelessWidget {
  final int? value;
  final ValueChanged<int?> onChanged;
  const _RatingSelector({required this.value, required this.onChanged});
  @override
  Widget build(BuildContext context) {
    final scale = appState.ratingScale;
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 10),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: List.generate(scale, (index) {
              final starVal = index + 1;
              bool isActive =
                  value != null &&
                  (scale == 5
                      ? (value! / 2).round() >= starVal
                      : value! >= starVal);
              return GestureDetector(
                onTap: () => onChanged(scale == 5 ? starVal * 2 : starVal),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 2),
                  child: Icon(
                    isActive ? Icons.star_rounded : Icons.star_outline_rounded,
                    color: isActive ? appState.accent : Colors.grey.shade600,
                    size: scale == 5 ? 32 : 24,
                  ),
                ),
              );
            }),
          ),
          if (value != null) ...[
            const SizedBox(height: 8),
            GestureDetector(
              onTap: () => onChanged(null),
              child: Text(
                'Сбросить',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 12,
                  color: appState.cDropped,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ОТЗЫВЫ — ШТОРКА ДОБАВЛЕНИЯ
// ══════════════════════════════════════════════════════════
Future<void> _addReviewSheet(
  BuildContext context,
  List<String> kinds,
  void Function(Review) onAdd,
) async {
  var kind = kinds.first;
  final numCtrl = TextEditingController();
  final fromCtrl = TextEditingController();
  final toCtrl = TextEditingController();
  final textCtrl = TextEditingController();

  void snack(String msg) => ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(
      content: Text(
        msg,
        style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
      ),
      backgroundColor: appState.cDropped,
      behavior: SnackBarBehavior.floating,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kR))),
      margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
    ),
  );

  const labels = <String, String>{
    'volume': 'Том',
    'chapters': 'Главы',
    'season': 'Сезон',
    'movie': 'Фильм',
    'overall': 'Общее',
  };
  const icons = <String, IconData>{
    'volume': Icons.layers_rounded,
    'chapters': Icons.format_list_numbered_rounded,
    'season': Icons.live_tv_rounded,
    'movie': Icons.theaters_rounded,
    'overall': Icons.auto_stories_rounded,
  };

  await showModalBottomSheet(
    context: context,
    constraints: kSheetMax,
    isScrollControlled: true,
    backgroundColor: Theme.of(context).cardColor,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
    ),
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setSheet) => Padding(
        padding: EdgeInsets.fromLTRB(
          kP,
          12,
          kP,
          math.max(MediaQuery.viewInsetsOf(ctx).bottom, 20),
        ),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  decoration: BoxDecoration(
                    color: Colors.grey.withOpacity(0.3),
                    borderRadius: BorderRadius.circular(_uiRadius(2)),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Новый отзыв',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 17,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 16),
              if (kinds.length > 1) ...[
                const _SectionLabel('К ЧЕМУ ОТЗЫВ'),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    for (final k in kinds)
                      GestureDetector(
                        onTap: () => setSheet(() => kind = k),
                        child: AnimatedContainer(
                          duration: const Duration(milliseconds: 150),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 14,
                            vertical: 9,
                          ),
                          decoration: BoxDecoration(
                            color: kind == k
                                ? appState.accent.withOpacity(0.14)
                                : Colors.transparent,
                            borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                            border: Border.all(
                              color: kind == k
                                  ? appState.accent
                                  : Colors.grey.withOpacity(0.35),
                              width: kind == k ? 1.5 : 1,
                            ),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                icons[k],
                                size: 15,
                                color: kind == k
                                    ? appState.accent
                                    : Colors.grey,
                              ),
                              const SizedBox(width: 6),
                              Text(
                                labels[k] ?? k,
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 13,
                                  fontWeight: kind == k
                                      ? FontWeight.w800
                                      : FontWeight.w500,
                                  color: kind == k ? appState.accent : null,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                  ],
                ),
                const SizedBox(height: 16),
              ],
              if (kind == 'volume' || kind == 'season' || kind == 'movie') ...[
                _SectionLabel(
                  kind == 'volume'
                      ? 'НОМЕР ТОМА'
                      : kind == 'season'
                      ? 'НОМЕР СЕЗОНА'
                      : 'НОМЕР ФИЛЬМА',
                ),
                TextField(
                  controller: numCtrl,
                  keyboardType: TextInputType.number,
                  inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                  style: GoogleFonts.plusJakartaSans(fontSize: 14),
                  decoration: InputDecoration(
                    hintText: 'Например: 3',
                    prefixIcon: Icon(icons[kind], size: 18, color: Colors.grey),
                  ),
                ),
              ],
              if (kind == 'chapters') ...[
                const _SectionLabel('ДИАПАЗОН ГЛАВ'),
                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: fromCtrl,
                        keyboardType: TextInputType.number,
                        inputFormatters: [
                          FilteringTextInputFormatter.digitsOnly,
                        ],
                        style: GoogleFonts.plusJakartaSans(fontSize: 14),
                        decoration: const InputDecoration(
                          labelText: 'С главы',
                          prefixIcon: Icon(
                            Icons.format_list_numbered_rounded,
                            size: 18,
                            color: Colors.grey,
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: TextField(
                        controller: toCtrl,
                        keyboardType: TextInputType.number,
                        inputFormatters: [
                          FilteringTextInputFormatter.digitsOnly,
                        ],
                        style: GoogleFonts.plusJakartaSans(fontSize: 14),
                        decoration: const InputDecoration(
                          labelText: 'По главу',
                          hintText: 'Необяз.',
                          prefixIcon: Icon(
                            Icons.bookmark_border_rounded,
                            size: 18,
                            color: Colors.grey,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 6),
                Text(
                  'Оставьте «по главу» пустым — отзыв на одну главу.',
                  style: _T.minimalMeta,
                ),
              ],
              const SizedBox(height: 16),
              const _SectionLabel('ТЕКСТ ОТЗЫВА'),
              TextField(
                controller: textCtrl,
                maxLines: 6,
                minLines: 3,
                style: GoogleFonts.plusJakartaSans(fontSize: 14, height: 1.35),
                decoration: const InputDecoration(
                  hintText: 'Ваши впечатления...',
                  alignLabelWithHint: true,
                ),
              ),
              const SizedBox(height: 20),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: () {
                    int? from, to;
                    if (kind == 'chapters') {
                      from = int.tryParse(fromCtrl.text.trim());
                      if (from == null || from < 1) {
                        snack('Укажите, с какой главы');
                        return;
                      }
                      to = int.tryParse(toCtrl.text.trim());
                      if (to != null && to < from) {
                        snack('«По главу» раньше «с главы»');
                        return;
                      }
                    } else if (kind != 'overall') {
                      from = int.tryParse(numCtrl.text.trim());
                      if (from == null || from < 1) {
                        snack('Укажите номер');
                        return;
                      }
                    }
                    final text = textCtrl.text.trim();
                    if (text.isEmpty) {
                      snack('Введите текст отзыва');
                      return;
                    }
                    onAdd(
                      Review(
                        id: _reviewId(),
                        kind: kind,
                        from: from,
                        to: to,
                        text: text,
                      ),
                    );
                    Navigator.pop(ctx);
                  },
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    minimumSize: const Size(double.infinity, 48),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(14)),
                    ),
                  ),
                  child: const Text(
                    'Сохранить',
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    ),
  );
  numCtrl.dispose();
  fromCtrl.dispose();
  toCtrl.dispose();
  textCtrl.dispose();
}

class _ReviewCountChip extends StatelessWidget {
  final int count;
  const _ReviewCountChip(this.count);
  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 2),
    decoration: BoxDecoration(
      color: Colors.grey.withOpacity(0.14),
      borderRadius: BorderRadius.circular(_uiRadius(5)),
    ),
    child: Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        const Icon(Icons.rate_review_rounded, size: 9, color: Colors.grey),
        const SizedBox(width: 3),
        Text(
          '$count',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 10,
            fontWeight: FontWeight.w700,
            color: Colors.grey,
          ),
        ),
      ],
    ),
  );
}

class _DropReasonRow extends StatelessWidget {
  final String reason;
  const _DropReasonRow(this.reason);
  @override
  Widget build(BuildContext context) => Row(
    children: [
      Icon(Icons.heart_broken, size: 11, color: appState.cDropped),
      const SizedBox(width: 4),
      Flexible(
        child: Text(
          reason,
          style: GoogleFonts.plusJakartaSans(
            fontSize: 11,
            fontWeight: FontWeight.w600,
            color: appState.cDropped,
          ),
          maxLines: 1,
          overflow: TextOverflow.ellipsis,
        ),
      ),
    ],
  );
}

// ══════════════════════════════════════════════════════════
// АНАЛИТИКА / СТАТИСТИКА
// ══════════════════════════════════════════════════════════
class StatisticsPage extends StatefulWidget {
  const StatisticsPage({super.key});
  @override
  State<StatisticsPage> createState() => _StatsState();
}

class _StatsState extends State<StatisticsPage> {
  Map<String, int> _orderByUser(Map<String, int> counts) {
    final order = appState.genreChartOrder;
    final keys = counts.keys.toList()
      ..sort((a, b) {
        final ia = order.indexOf(a), ib = order.indexOf(b);
        final ai = ia < 0 ? 999999 : ia, bi = ib < 0 ? 999999 : ib;
        if (ai != bi) return ai - bi;
        return (counts[b] ?? 0).compareTo(counts[a] ?? 0);
      });
    return {for (final k in keys) k: counts[k]!};
  }

  Widget _simpleSection(
    BuildContext context,
    String title,
    List<_SimpleRow> rows,
  ) {
    if (rows.isEmpty) return const SizedBox.shrink();
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        _SectionLabel(title),
        const SizedBox(height: kPs),
        Container(
          width: double.infinity,
          decoration: BoxDecoration(
            color: Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          
            border: appState.notAiUi
                ? Border.all(
                    color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                    width: 0.7,
                  )
                : null,
              ),
          child: Column(
            children: [
              for (final r in rows)
                Padding(
                  padding: const EdgeInsets.symmetric(
                    horizontal: kP,
                    vertical: 10,
                  ),
                  child: Row(
                    children: [
                      Expanded(
                        child: Text(
                          r.label,
                          style: _T.rowTitle,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Text(
                        r.value,
                        style: _T.newPercent.copyWith(color: r.color),
                      ),
                    ],
                  ),
                ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _simpleDynamic(BuildContext context, String id) {
    switch (id) {
      case 'topWords':
        final top = appState.topByWords;
        return _simpleSection(context, 'ТОП-5 ПО СЛОВАМ', [
          for (final b in top)
            _SimpleRow(b.title, '${fmtNum(b.effectiveWords)} сл.'),
        ]);
      case 'wordsByStatus':
        return _simpleSection(context, 'СЛОВА ПО СТАТУСАМ', [
          for (final s in BookStatus.values)
            _SimpleRow(
              s.label,
              '${fmtNum(appState.wordsByStatus(s))} сл.',
              color: s.color,
            ),
        ]);
      case 'genreChart':
        if (!appState.enableGenres) return const SizedBox.shrink();
        final counts = _orderByUser(appState.genreCounts());
        return _simpleSection(context, 'ЖАНРЫ', [
          for (final e in counts.entries) _SimpleRow(e.key, fmtNum(e.value)),
        ]);
      case 'statusBreakdown':
        return _simpleSection(context, 'ПО СТАТУСАМ', [
          for (final s in BookStatus.values)
            _SimpleRow(
              s.label,
              fmtNum(appState.countByStatus(s)),
              color: s.color,
            ),
        ]);
      case 'goals':
        if (!appState.enableGoals || appState.goals.isEmpty) {
          return const SizedBox.shrink();
        }
        return _simpleSection(context, 'ЦЕЛИ', [
          for (final e in AppState.goalLabels.entries)
            if ((appState.goals[e.key] ?? 0) > 0)
              _SimpleRow(
                e.value,
                '${fmtNum(appState.goalCurrent(e.key))} / ${fmtNum(appState.goals[e.key]!)}',
                color: appState.goalCurrent(e.key) >= appState.goals[e.key]!
                    ? appState.cCompleted
                    : null,
              ),
        ]);
      default:
        return const SizedBox.shrink();
    }
  }

  Widget _dynamicSection(BuildContext context, String id) {
    if (appState.simpleUi && appState.simplifiedSections.contains(id)) {
      return _simpleDynamic(context, id);
    }
    switch (id) {
      case 'topWords':
        final top = appState.topByWords;
        if (top.isEmpty) return const SizedBox.shrink();
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _SectionLabel('ТОП-5 ПО СЛОВАМ'),
            const SizedBox(height: kPs),
            Container(
              decoration: BoxDecoration(
                color: Theme.of(context).cardColor,
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              
                border: appState.notAiUi
                    ? Border.all(
                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                        width: 0.7,
                      )
                    : null,
                  ),
              child: Column(
                children: List.generate(top.length, (i) {
                  final b = top[i];
                  return Column(
                    children: [
                      Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: kP,
                          vertical: 11,
                        ),
                        child: Row(
                          children: [
                            Text(
                              '${i + 1}',
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 15,
                                fontWeight: FontWeight.w900,
                                color: i == 0 ? appState.accent : Colors.grey,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Text(
                                b.title,
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 13,
                                  fontWeight: FontWeight.w600,
                                ),
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                              ),
                            ),
                            Text(
                              '${fmtNum(b.effectiveWords)} сл.',
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 12,
                                fontWeight: FontWeight.w700,
                                color: Colors.grey,
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (i < top.length - 1)
                        Divider(
                          height: 1,
                          indent: kP,
                          endIndent: kP,
                          color: Theme.of(context).dividerColor,
                        ),
                    ],
                  );
                }),
              ),
            ),
          ],
        );
      case 'wordsByStatus':
        final totalW = appState.totalWords;
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _SectionLabel('СЛОВА ПО СТАТУСАМ'),
            const SizedBox(height: kPs),
            Container(
              decoration: BoxDecoration(
                color: Theme.of(context).cardColor,
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              
                border: appState.notAiUi
                    ? Border.all(
                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                        width: 0.7,
                      )
                    : null,
                  ),
              child: Column(
                children: List.generate(BookStatus.values.length, (i) {
                  final s = BookStatus.values[i];
                  final w = appState.wordsByStatus(s);
                  final pct = totalW == 0 ? 0.0 : w / totalW;
                  return Column(
                    children: [
                      Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: kP,
                          vertical: 11,
                        ),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: [
                                Container(
                                  width: 9,
                                  height: 9,
                                  decoration: BoxDecoration(
                                    color: s.color,
                                    shape: BoxShape.circle,
                                  ),
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: Text(
                                    s.label,
                                    style: GoogleFonts.plusJakartaSans(
                                      fontWeight: FontWeight.w600,
                                      fontSize: 13,
                                    ),
                                  ),
                                ),
                                Text(
                                  '${fmtNum(w)} сл.',
                                  style: GoogleFonts.plusJakartaSans(
                                    color: s.color,
                                    fontWeight: FontWeight.w800,
                                    fontSize: 12,
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 7),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(_uiRadius(3)),
                              child: LinearProgressIndicator(
                                value: pct,
                                minHeight: 4,
                                backgroundColor: s.color.withOpacity(0.10),
                                valueColor: AlwaysStoppedAnimation(s.color),
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (i < BookStatus.values.length - 1)
                        Divider(
                          height: 1,
                          indent: kP,
                          endIndent: kP,
                          color: Theme.of(context).dividerColor,
                        ),
                    ],
                  );
                }),
              ),
            ),
          ],
        );
      case 'genreChart':
        if (!appState.enableGenres) return const SizedBox.shrink();
        final counts = _orderByUser(appState.genreCounts());
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _SectionLabel('ЖАНРОВЫЕ ПРЕДПОЧТЕНИЯ'),
            const SizedBox(height: kPs),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.all(kP),
              decoration: BoxDecoration(
                color: Theme.of(context).cardColor,
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              
                border: appState.notAiUi
                    ? Border.all(
                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                        width: 0.7,
                      )
                    : null,
                  ),
              child: counts.length < 3
                  ? Padding(
                      padding: const EdgeInsets.symmetric(vertical: 10),
                      child: Text(
                        'Добавьте жанры минимум для 3 разных жанров, чтобы увидеть диаграмму',
                        style: GoogleFonts.plusJakartaSans(
                          color: Colors.grey,
                          fontSize: 13,
                        ),
                      ),
                    )
                  : _GenreRadarChart(
                      data: counts,
                      color: appState.accent,
                      showCounts: !appState.hideGenreChartCounts,
                    ),
            ),
          ],
        );
      case 'statusBreakdown':
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _SectionLabel('ПО СТАТУСАМ'),
            const SizedBox(height: kPs),
            _statusBreakdown(
              count: (s) => appState.countByStatus(s),
              total: appState.books.isEmpty ? 1 : appState.books.length,
            ),
          ],
        );
      case 'goals':
        if (!appState.enableGoals || appState.goals.isEmpty)
          return const SizedBox.shrink();
        final goalEntries = AppState.goalLabels.entries
            .where((e) => (appState.goals[e.key] ?? 0) > 0)
            .toList();
        if (goalEntries.isEmpty) return const SizedBox.shrink();
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const _SectionLabel('ЦЕЛИ'),
            const SizedBox(height: kPs),
            Container(
              width: double.infinity,
              decoration: BoxDecoration(
                color: Theme.of(context).cardColor,
                borderRadius: BorderRadius.circular(_uiRadius(kR)),
              
                border: appState.notAiUi
                    ? Border.all(
                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                        width: 0.7,
                      )
                    : null,
                  ),
              child: Column(
                children: List.generate(goalEntries.length, (i) {
                  final e = goalEntries[i];
                  final target = appState.goals[e.key]!;
                  final cur = appState.goalCurrent(e.key);
                  final ratio = target <= 0
                      ? 0.0
                      : (cur / target).clamp(0.0, 1.0);
                  final done = cur >= target;
                  final color = done ? appState.cCompleted : appState.accent;
                  final pct = target <= 0 ? 0 : (cur * 100 / target).round();
                  return Column(
                    children: [
                      Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: kP,
                          vertical: 11,
                        ),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              children: [
                                Icon(_goalIcon(e.key), size: 15, color: color),
                                const SizedBox(width: 8),
                                Expanded(
                                  child: Text(
                                    e.value,
                                    style: GoogleFonts.plusJakartaSans(
                                      fontWeight: FontWeight.w600,
                                      fontSize: 13,
                                    ),
                                  ),
                                ),
                                Text(
                                  '${fmtNum(cur)} / ${fmtNum(target)}',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontSize: 12,
                                    color: Colors.grey,
                                  ),
                                ),
                                const SizedBox(width: 8),
                                Container(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 7,
                                    vertical: 2,
                                  ),
                                  decoration: BoxDecoration(
                                    color: color.withOpacity(0.14),
                                    borderRadius: BorderRadius.circular(_uiRadius(5)),
                                  ),
                                  child: Text(
                                    done ? '100%' : '$pct%',
                                    style: _T.badge.copyWith(color: color),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 7),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(_uiRadius(3)),
                              child: LinearProgressIndicator(
                                value: ratio,
                                minHeight: 5,
                                backgroundColor: color.withOpacity(0.10),
                                valueColor: AlwaysStoppedAnimation(color),
                              ),
                            ),
                          ],
                        ),
                      ),
                      if (i < goalEntries.length - 1)
                        Divider(
                          height: 1,
                          indent: kP,
                          endIndent: kP,
                          color: Theme.of(context).dividerColor,
                        ),
                    ],
                  );
                }),
              ),
            ),
          ],
        );
      case 'formatDetail':
        return _formatDetailBlock(context);
      default:
        return const SizedBox.shrink();
    }
  }

  // ── «Подробно по форматам»: сколько читаю / брошено / завершено и т.д. ──
  String _fmtKeyOf(Book b) {
    if (b.isVN) return 'vn';
    if (b.isAudio) return 'audio';
    if (b.isHybridFormat) return 'hybrid';
    if (b.isWeb) return 'web';
    if (b.isSeries) return 'series';
    if (b.isSingle) return 'single';
    return 'other';
  }

  Widget _formatDetailBlock(BuildContext context) {
    final fmts = <(String, String, Color, IconData)>[
      (
        'series',
        'Серии',
        appState.formatSeries,
        Icons.collections_bookmark_rounded,
      ),
      // цвета веб-новелл и синглов только для этого блока
      ('web', 'Веб-новеллы', appState.formatWeb, Icons.language_rounded),
      ('hybrid', 'LN+WN', appState.tagHybrid, Icons.merge_type_rounded),
      ('single', 'Синглы', appState.formatSingle, Icons.library_books_rounded),
      (
        'vn',
        'Визуальные новеллы',
        appState.tagVN,
        Icons.videogame_asset_rounded,
      ),
      ('audio', 'Аудио', appState.tagAudio, Icons.headphones_rounded),
      (
        'other',
        'Без формата',
        appState.formatOther,
        Icons.help_outline_rounded,
      ),
    ];
    const order = [
      BookStatus.reading,
      BookStatus.completed,
      BookStatus.paused,
      BookStatus.dropped,
      BookStatus.planned,
    ];
    final cards = <Widget>[];
    final fstyle = appState.formatDetailStyle.clamp(0, 2).toInt();
    // только для «Компакт»: серии+синглы одной строкой и/или короткие названия
    final printNames = fstyle == 1 && appState.formatCompactPrintNames;
    final mergePrint =
        fstyle == 1 && (appState.formatCompactMergePrint || printNames);
    for (final f0 in fmts) {
      if (mergePrint && f0.$1 == 'single') continue;
      final keys = (mergePrint && f0.$1 == 'series')
          ? const {'series', 'single'}
          : {f0.$1};
      var label = f0.$2;
      if (mergePrint && f0.$1 == 'series') {
        label = printNames ? 'Печатное' : 'Серии/Синглы';
      } else if (printNames && f0.$1 == 'web') {
        label = 'Веб';
      }
      final f = (f0.$1, label, f0.$3, f0.$4);
      final list = appState.books
          .where((b) => keys.contains(_fmtKeyOf(b)))
          .toList();
      if (list.isEmpty) continue;
      final byStatus = {
        for (final s in BookStatus.values)
          s: list.where((b) => b.status == s).length,
      };
      final words = list.fold<int>(0, (a, b) => a + b.effectiveWords);
      final noWords = f.$1 == 'vn' || f.$1 == 'audio';
      if (fstyle == 1) {
        cards.add(
          _fmtCompactCard(
            context,
            f,
            byStatus,
            order,
            list.length,
            words,
            noWords,
          ),
        );
        continue;
      }
      if (fstyle == 2) {
        cards.add(_fmtTile(context, f, byStatus, order, list.length));
        continue;
      }
      cards.add(
        Container(
          width: double.infinity,
          padding: const EdgeInsets.fromLTRB(14, 12, 14, 12),
          decoration: BoxDecoration(
            color: Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          
            border: appState.notAiUi
                ? Border.all(
                    color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                    width: 0.7,
                  )
                : null,
              ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Container(
                    width: 36,
                    height: 36,
                    decoration: BoxDecoration(
                      color: f.$3.withOpacity(0.16),
                      borderRadius: BorderRadius.circular(_uiRadius(10)),
                    ),
                    child: Icon(f.$4, size: 19, color: f.$3),
                  ),
                  const SizedBox(width: 11),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          f.$2,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: GoogleFonts.plusJakartaSans(
                            fontWeight: FontWeight.w800,
                            fontSize: 15,
                          ),
                        ),
                        const SizedBox(height: 1),
                        Text(
                          noWords
                              ? 'без подсчёта слов'
                              : '${fmtNum(words)} слов',
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 11.5,
                            fontWeight: FontWeight.w600,
                            color: Colors.grey,
                          ),
                        ),
                      ],
                    ),
                  ),
                  Text(
                    '${list.length}',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 24,
                      fontWeight: FontWeight.w900,
                      color: f.$3,
                      height: 1,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 11),
              Row(
                children: [
                  for (final s in order)
                    if (byStatus[s]! > 0)
                      Expanded(
                        flex: byStatus[s]!,
                        child: Container(
                          height: 6,
                          margin: const EdgeInsets.only(right: 2),
                          decoration: BoxDecoration(
                            color: s.color,
                            borderRadius: BorderRadius.circular(_uiRadius(3)),
                          ),
                        ),
                      ),
                ],
              ),
              const SizedBox(height: 11),
              Row(
                children: [
                  for (final s in order)
                    Expanded(
                      child: Column(
                        children: [
                          Text(
                            '${byStatus[s]}',
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 17,
                              fontWeight: FontWeight.w900,
                              color: byStatus[s]! > 0
                                  ? s.color
                                  : Colors.grey.withOpacity(0.35),
                            ),
                          ),
                          const SizedBox(height: 1),
                          FittedBox(
                            fit: BoxFit.scaleDown,
                            child: Text(
                              s.label,
                              maxLines: 1,
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 10.5,
                                fontWeight: FontWeight.w600,
                                color: byStatus[s]! > 0
                                    ? Colors.grey
                                    : Colors.grey.withOpacity(0.4),
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                ],
              ),
            ],
          ),
        ),
      );
    }
    if (cards.isEmpty) return const SizedBox.shrink();
    final Widget body;
    if (appState.formatDetailStyle == 2) {
      // плитки в две колонки
      body = LayoutBuilder(
        builder: (ctx, c) {
          final w = (c.maxWidth - 8) / 2;
          return Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [for (final c in cards) SizedBox(width: w, child: c)],
          );
        },
      );
    } else {
      final gap = appState.formatDetailStyle == 1 ? 6.0 : 8.0;
      body = Column(
        children: [
          for (int i = 0; i < cards.length; i++) ...[
            cards[i],
            if (i < cards.length - 1) SizedBox(height: gap),
          ],
        ],
      );
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const _SectionLabel('ПОДРОБНО ПО ФОРМАТАМ'),
        const SizedBox(height: kPs),
        body,
      ],
    );
  }

  // ── вид 1 «Компакт»: одна строка, статусы цифрами, тонкая полоса ──
  Widget _fmtCompactCard(
    BuildContext context,
    (String, String, Color, IconData) f,
    Map<BookStatus, int> byStatus,
    List<BookStatus> order,
    int total,
    int words,
    bool noWords,
  ) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.fromLTRB(12, 9, 12, 9),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              if (!appState.formatCompactHideIcons) ...[
                if (appState.formatCompactBoxIcons)
                  Container(
                    width: 30,
                    height: 30,
                    decoration: BoxDecoration(
                      color: Theme.of(context).brightness == Brightness.dark
                          ? Colors.white.withOpacity(0.06)
                          : Colors.black.withOpacity(0.04),
                      borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                    ),
                    child: Icon(f.$4, size: 17, color: f.$3),
                  )
                else
                  Icon(f.$4, size: 17, color: f.$3),
                SizedBox(width: appState.formatCompactBoxIcons ? 10 : 8),
              ],
              Expanded(
                child: Text(
                  f.$2,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w800,
                    fontSize: 13.5,
                  ),
                ),
              ),
              if (!noWords)
                Padding(
                  padding: EdgeInsets.only(
                    right: appState.formatCompactHideCount ? 0 : 10,
                  ),
                  child: Text(
                    '${fmtNum(words)} сл.',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                      color: Colors.grey,
                    ),
                  ),
                ),
              if (!appState.formatCompactHideCount)
                if (appState.formatCompactBoxCount)
                  Container(
                    constraints: const BoxConstraints(minWidth: 30),
                    height: 30,
                    padding: const EdgeInsets.symmetric(horizontal: 8),
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: Theme.of(context).brightness == Brightness.dark
                          ? Colors.white.withOpacity(0.06)
                          : Colors.black.withOpacity(0.04),
                      borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
                    ),
                    child: Text(
                      '$total',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 15,
                        fontWeight: FontWeight.w900,
                        color: f.$3,
                        height: 1,
                      ),
                    ),
                  )
                else
                  Text(
                    '$total',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 17,
                      fontWeight: FontWeight.w900,
                      color: f.$3,
                      height: 1,
                    ),
                  ),
            ],
          ),
          const SizedBox(height: 7),
          _fmtStatusBar(byStatus, order, 4),
          const SizedBox(height: 7),
          Wrap(
            spacing: 12,
            runSpacing: 2,
            children: [
              for (final s in order)
                if (byStatus[s]! > 0)
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Container(
                        width: 6,
                        height: 6,
                        decoration: BoxDecoration(
                          color: s.color,
                          shape: BoxShape.circle,
                        ),
                      ),
                      const SizedBox(width: 4),
                      Text(
                        '${byStatus[s]} ${s.label.toLowerCase()}',
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 10.5,
                          fontWeight: FontWeight.w600,
                          color: Colors.grey,
                        ),
                      ),
                    ],
                  ),
            ],
          ),
        ],
      ),
    );
  }

  // ── вид 2 «Плитки»: две колонки, цвет формата, число и полоса ──
  Widget _fmtTile(
    BuildContext context,
    (String, String, Color, IconData) f,
    Map<BookStatus, int> byStatus,
    List<BookStatus> order,
    int total,
  ) {
    return Container(
      padding: const EdgeInsets.fromLTRB(11, 10, 11, 10),
      decoration: BoxDecoration(
        color: f.$3.withOpacity(0.10),
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border.all(color: f.$3.withOpacity(0.28)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Icon(f.$4, size: 16, color: f.$3),
              const Spacer(),
              Text(
                '$total',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 22,
                  fontWeight: FontWeight.w900,
                  color: f.$3,
                  height: 1,
                ),
              ),
            ],
          ),
          const SizedBox(height: 6),
          Text(
            f.$2,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: GoogleFonts.plusJakartaSans(
              fontWeight: FontWeight.w800,
              fontSize: 12.5,
            ),
          ),
          const SizedBox(height: 7),
          _fmtStatusBar(byStatus, order, 4),
          const SizedBox(height: 6),
          Row(
            children: [
              for (final s in order)
                if (byStatus[s]! > 0)
                  Padding(
                    padding: const EdgeInsets.only(right: 8),
                    child: Text(
                      '${byStatus[s]}',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 11.5,
                        fontWeight: FontWeight.w800,
                        color: s.color,
                      ),
                    ),
                  ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _fmtStatusBar(
    Map<BookStatus, int> byStatus,
    List<BookStatus> order,
    double h,
  ) => Row(
    children: [
      for (final s in order)
        if (byStatus[s]! > 0)
          Expanded(
            flex: byStatus[s]!,
            child: Container(
              height: h,
              margin: const EdgeInsets.only(right: 2),
              decoration: BoxDecoration(
                color: s.color,
                borderRadius: BorderRadius.circular(_uiRadius(h / 2)),
              ),
            ),
          ),
    ],
  );

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => _buildScaffold(context),
  );

  Widget _buildScaffold(BuildContext context) {
    if (appState.libraryMode == 1) return _adScaffold(context);
    if (appState.simpleUi) return _newScaffold(context);
    final hasVols = appState.anyBooksCountVolumes;
    final showVolumes = appState.showVolumeStats && hasVols;
    final showWeb = appState.showWebStats;
    final showVN = appState.showVNStats && appState.anyVN;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Аналитика'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: [
              if (appState.stackedStats) ...[
                _StatCard(
                  Icons.emoji_events_rounded,
                  appState.cReading,
                  'Завершено серий',
                  appState.completedSeries.toString(),
                ),
                if (showWeb) ...[
                  const SizedBox(height: 10),
                  _StatCard(
                    Icons.language_rounded,
                    appState.cCompleted,
                    'Завершено веб-новелл',
                    appState.completedWeb.toString(),
                  ),
                ],
                if (showVolumes) ...[
                  const SizedBox(height: 10),
                  _StatCard(
                    Icons.layers_rounded,
                    appState.cPlanned,
                    'Прочитано томов',
                    fmtNum(appState.totalVolumes),
                  ),
                ],
                if (showVN) ...[
                  const SizedBox(height: 10),
                  _StatCard(
                    Icons.videogame_asset_rounded,
                    appState.cPaused,
                    'Завершено VN',
                    appState.completedVN.toString(),
                  ),
                  const SizedBox(height: 10),
                  _StatCard(
                    Icons.outlined_flag_rounded,
                    appState.cCompleted,
                    'Концовок пройдено',
                    fmtNum(appState.totalEndings),
                  ),
                ],
              ] else ...[
                IntrinsicHeight(
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Expanded(
                        child: _StatCard(
                          Icons.emoji_events_rounded,
                          appState.cReading,
                          'Завершено серий',
                          appState.completedSeries.toString(),
                        ),
                      ),
                      if (showWeb) ...[
                        const SizedBox(width: 10),
                        Expanded(
                          child: _StatCard(
                            Icons.language_rounded,
                            appState.cCompleted,
                            'Завершено веб',
                            appState.completedWeb.toString(),
                          ),
                        ),
                      ],
                      if (showVolumes) ...[
                        const SizedBox(width: 10),
                        Expanded(
                          child: _StatCard(
                            Icons.layers_rounded,
                            appState.cPlanned,
                            'Прочитано томов',
                            fmtNum(appState.totalVolumes),
                          ),
                        ),
                      ],
                    ],
                  ),
                ),
                if (showVN) ...[
                  const SizedBox(height: 10),
                  IntrinsicHeight(
                    child: Row(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Expanded(
                          child: _StatCard(
                            Icons.videogame_asset_rounded,
                            appState.cPaused,
                            'Завершено VN',
                            appState.completedVN.toString(),
                          ),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: _StatCard(
                            Icons.outlined_flag_rounded,
                            appState.cCompleted,
                            'Концовок пройдено',
                            fmtNum(appState.totalEndings),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ],
              const SizedBox(height: 10),
              _StatCard(
                Icons.text_fields_rounded,
                appState.accent,
                'Прочитано слов',
                fmtNum(appState.totalWords),
                wide: true,
              ),
              ..._audioStatsBlock(),
              for (final id in appState.statsSections)
                if (_dynamicSection(context, id) case final w
                    when w is! SizedBox) ...[
                  const SizedBox(height: kPl),
                  w,
                ],
              const SizedBox(height: kPl),
              _settingsTile(),
            ],
          ),
        ),
      ),
    );
  }

  List<Widget> _audioStatsBlock() {
    if (!appState.enableAudio || !appState.showAudioStats || !appState.anyAudio)
      return const [];
    if (appState.simpleUi) {
      return [
        const SizedBox(height: kPl),
        _simpleSection(context, 'ПРОСЛУШАНО', [
          if (appState.audioVolumes > 0 || appState.audioChapters == 0)
            _SimpleRow('Томов', fmtNum(appState.audioVolumes)),
          if (appState.audioChapters > 0)
            _SimpleRow('Глав', fmtNum(appState.audioChapters)),
        ]),
      ];
    }
    final cards = <Widget>[
      if (appState.audioVolumes > 0 || appState.audioChapters == 0)
        _StatCard(
          Icons.headphones_rounded,
          appState.tagAudio,
          'Прослушано томов',
          fmtNum(appState.audioVolumes),
        ),
      if (appState.audioChapters > 0)
        _StatCard(
          Icons.headphones_rounded,
          appState.tagAudio,
          'Прослушано глав',
          fmtNum(appState.audioChapters),
        ),
    ];
    return [
      const SizedBox(height: kPl),
      const _SectionLabel('ПРОСЛУШАНО'),
      const SizedBox(height: kPs),
      if (cards.length == 1 || appState.stackedStats) ...[
        for (int i = 0; i < cards.length; i++) ...[
          if (i > 0) const SizedBox(height: 10),
          cards[i],
        ],
      ] else
        IntrinsicHeight(
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Expanded(child: cards[0]),
              const SizedBox(width: 10),
              Expanded(child: cards[1]),
            ],
          ),
        ),
    ];
  }

  Widget _adScaffold(BuildContext context) {
    final triple = appState.adStatsMode == 1 && appState.anyMovie;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Аналитика · Экранизации'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: [
              if (triple) ...[
                IntrinsicHeight(
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Expanded(
                        child: _StatCard(
                          Icons.live_tv_rounded,
                          appState.cCompleted,
                          'Просмотрено тайтлов',
                          appState.adCompleted.toString(),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: _StatCard(
                          Icons.theaters_rounded,
                          appState.cDropped,
                          'Просмотрено фильмов',
                          fmtNum(appState.adMovies),
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 10),
                _StatCard(
                  Icons.movie_rounded,
                  appState.cReading,
                  'Просмотрено серий',
                  fmtNum(appState.adEpisodes),
                  wide: true,
                ),
              ] else ...[
                IntrinsicHeight(
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Expanded(
                        child: _StatCard(
                          Icons.live_tv_rounded,
                          appState.cCompleted,
                          'Просмотрено тайтлов',
                          appState.adCompleted.toString(),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: _StatCard(
                          Icons.movie_rounded,
                          appState.cReading,
                          'Просмотрено серий',
                          fmtNum(appState.adEpisodes),
                        ),
                      ),
                    ],
                  ),
                ),
              ],
              const SizedBox(height: 10),
              _StatCard(
                Icons.schedule_rounded,
                appState.cPaused,
                'Время просмотра',
                fmtDuration(appState.adMinutes),
                wide: true,
              ),
              if (appState.enableGenres) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ЖАНРОВЫЕ ПРЕДПОЧТЕНИЯ'),
                const SizedBox(height: kPs),
                Builder(
                  builder: (context) {
                    final counts = _orderByUser(appState.adGenreCounts());
                    return Container(
                      width: double.infinity,
                      padding: const EdgeInsets.all(kP),
                      decoration: BoxDecoration(
                        color: Theme.of(context).cardColor,
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                      
                        border: appState.notAiUi
                            ? Border.all(
                                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                                width: 0.7,
                              )
                            : null,
                          ),
                      child: counts.length < 3
                          ? Padding(
                              padding: const EdgeInsets.symmetric(vertical: 10),
                              child: Text(
                                'Добавьте жанры минимум для 3 разных жанров, чтобы увидеть диаграмму',
                                style: GoogleFonts.plusJakartaSans(
                                  color: Colors.grey,
                                  fontSize: 13,
                                ),
                              ),
                            )
                          : _GenreRadarChart(
                              data: counts,
                              color: appState.accent,
                              showCounts: !appState.hideGenreChartCounts,
                            ),
                    );
                  },
                ),
              ],
              const SizedBox(height: kPl),
              const _SectionLabel('ПО СТАТУСАМ'),
              const SizedBox(height: kPs),
              _statusBreakdown(
                count: (s) => appState.adCountByStatus(s),
                total: appState.adaptations.isEmpty
                    ? 1
                    : appState.adaptations.length,
                adaptLabels: true,
              ),
              const SizedBox(height: kPl),
              _settingsTile(),
            ],
          ),
        ),
      ),
    );
  }

  Widget _statusBreakdown({
    required int Function(BookStatus) count,
    required int total,
    bool adaptLabels = false,
  }) {
    return Container(
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Column(
        children: List.generate(BookStatus.values.length, (i) {
          final s = BookStatus.values[i];
          final c = count(s);
          return Column(
            children: [
              Padding(
                padding: const EdgeInsets.symmetric(
                  horizontal: kP,
                  vertical: 12,
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Container(
                          width: 9,
                          height: 9,
                          decoration: BoxDecoration(
                            color: s.color,
                            shape: BoxShape.circle,
                          ),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Text(
                            adaptLabels ? s.labelAdapt : s.label,
                            style: GoogleFonts.plusJakartaSans(
                              fontWeight: FontWeight.w600,
                              fontSize: 14,
                            ),
                          ),
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 10,
                            vertical: 3,
                          ),
                          decoration: BoxDecoration(
                            color: s.color.withOpacity(0.12),
                            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                          ),
                          child: Text(
                            c.toString(),
                            style: GoogleFonts.plusJakartaSans(
                              color: s.color,
                              fontWeight: FontWeight.w800,
                              fontSize: 13,
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    ClipRRect(
                      borderRadius: BorderRadius.circular(_uiRadius(3)),
                      child: LinearProgressIndicator(
                        value: c / total,
                        minHeight: 4,
                        backgroundColor: s.color.withOpacity(0.10),
                        valueColor: AlwaysStoppedAnimation(s.color),
                      ),
                    ),
                  ],
                ),
              ),
              if (i < BookStatus.values.length - 1)
                Divider(
                  height: 1,
                  indent: kP,
                  endIndent: kP,
                  color: Theme.of(context).dividerColor,
                ),
            ],
          );
        }),
      ),
    );
  }

  /// Обновлённая аналитика: один главный показатель и сетка цифр без иконок.
  Widget _newScaffold(BuildContext context) {
    final showVolumes =
        appState.showVolumeStats && appState.anyBooksCountVolumes;
    final showWeb = appState.showWebStats;
    final showVN = appState.showVNStats && appState.anyVN;
    final metrics = <(String, String)>[
      ('Завершено серий', '${appState.completedSeries}'),
      if (showWeb) ('Завершено веб', '${appState.completedWeb}'),
      if (showVolumes) ('Прочитано томов', fmtNum(appState.totalVolumes)),
      if (showVN) ('Завершено VN', '${appState.completedVN}'),
      if (showVN) ('Концовок пройдено', fmtNum(appState.totalEndings)),
    ];
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Аналитика'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: [
              if (appState.simplifiedSections.contains('summary'))
                _newSummary(context, metrics)
              else
                _fullSummary(context),
              ..._audioStatsBlock(),
              for (final id in appState.statsSections)
                if (_dynamicSection(context, id) case final w
                    when w is! SizedBox) ...[
                  const SizedBox(height: kPl),
                  w,
                ],
              const SizedBox(height: kPl),
              _settingsTile(),
            ],
          ),
        ),
      ),
    );
  }

  Widget _fullSummary(BuildContext context) {
    final showVolumes =
        appState.showVolumeStats && appState.anyBooksCountVolumes;
    final showWeb = appState.showWebStats;
    final showVN = appState.showVNStats && appState.anyVN;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        if (appState.stackedStats) ...[
          _StatCard(
            Icons.emoji_events_rounded,
            appState.cReading,
            'Завершено серий',
            appState.completedSeries.toString(),
          ),
          if (showWeb) ...[
            const SizedBox(height: 10),
            _StatCard(
              Icons.language_rounded,
              appState.cCompleted,
              'Завершено веб-новелл',
              appState.completedWeb.toString(),
            ),
          ],
          if (showVolumes) ...[
            const SizedBox(height: 10),
            _StatCard(
              Icons.layers_rounded,
              appState.cPlanned,
              'Прочитано томов',
              fmtNum(appState.totalVolumes),
            ),
          ],
          if (showVN) ...[
            const SizedBox(height: 10),
            _StatCard(
              Icons.videogame_asset_rounded,
              appState.cPaused,
              'Завершено VN',
              appState.completedVN.toString(),
            ),
            const SizedBox(height: 10),
            _StatCard(
              Icons.outlined_flag_rounded,
              appState.cCompleted,
              'Концовок пройдено',
              fmtNum(appState.totalEndings),
            ),
          ],
        ] else ...[
          IntrinsicHeight(
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Expanded(
                  child: _StatCard(
                    Icons.emoji_events_rounded,
                    appState.cReading,
                    'Завершено серий',
                    appState.completedSeries.toString(),
                  ),
                ),
                if (showWeb) ...[
                  const SizedBox(width: 10),
                  Expanded(
                    child: _StatCard(
                      Icons.language_rounded,
                      appState.cCompleted,
                      'Завершено веб',
                      appState.completedWeb.toString(),
                    ),
                  ),
                ],
                if (showVolumes) ...[
                  const SizedBox(width: 10),
                  Expanded(
                    child: _StatCard(
                      Icons.layers_rounded,
                      appState.cPlanned,
                      'Прочитано томов',
                      fmtNum(appState.totalVolumes),
                    ),
                  ),
                ],
              ],
            ),
          ),
          if (showVN) ...[
            const SizedBox(height: 10),
            IntrinsicHeight(
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Expanded(
                    child: _StatCard(
                      Icons.videogame_asset_rounded,
                      appState.cPaused,
                      'Завершено VN',
                      appState.completedVN.toString(),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: _StatCard(
                      Icons.outlined_flag_rounded,
                      appState.cCompleted,
                      'Концовок пройдено',
                      fmtNum(appState.totalEndings),
                    ),
                  ),
                ],
              ),
            ),
          ],
        ],
        const SizedBox(height: 10),
        _StatCard(
          Icons.text_fields_rounded,
          appState.accent,
          'Прочитано слов',
          fmtNum(appState.totalWords),
          wide: true,
        ),
      ],
    );
  }

  Widget _newSummary(BuildContext context, List<(String, String)> metrics) =>
      Container(
        width: double.infinity,
        padding: const EdgeInsets.all(kP),
        decoration: BoxDecoration(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
        
          border: appState.notAiUi
              ? Border.all(
                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                  width: 0.7,
                )
              : null,
            ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('ПРОЧИТАНО СЛОВ', style: _T.newCaps),
            const SizedBox(height: kPs),
            FittedBox(
              fit: BoxFit.scaleDown,
              alignment: Alignment.centerLeft,
              child: Text(fmtNum(appState.totalWords), style: _T.newHero),
            ),
            if (metrics.isNotEmpty) ...[
              const SizedBox(height: kP),
              Divider(height: 1, color: Theme.of(context).dividerColor),
              const SizedBox(height: kP),
              if (appState.stackedStats) ...[
                for (final m in metrics) ...[
                  const SizedBox(height: 10),
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          m.$1,
                          style: _T.newUnit.copyWith(fontSize: 13),
                        ),
                      ),
                      Text(m.$2, style: _T.newMetric),
                    ],
                  ),
                ],
              ] else ...[
                for (var i = 0; i < metrics.length; i += 2) ...[
                  if (i > 0) const SizedBox(height: kP),
                  Row(
                    children: [
                      Expanded(child: _newMetric(metrics[i].$2, metrics[i].$1)),
                      const SizedBox(width: kP),
                      Expanded(
                        child: i + 1 < metrics.length
                            ? _newMetric(metrics[i + 1].$2, metrics[i + 1].$1)
                            : const SizedBox.shrink(),
                      ),
                    ],
                  ),
                ],
              ],
            ],
          ],
        ),
      );

  Widget _newMetric(String value, String label) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      FittedBox(
        fit: BoxFit.scaleDown,
        alignment: Alignment.centerLeft,
        child: Text(value, style: _T.newMetric),
      ),
      const SizedBox(height: 2),
      Text(
        label,
        style: _T.newUnit,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
    ],
  );

  Widget _settingsTile() => GestureDetector(
    onTap: () => Navigator.push(context, _route(const SettingsPage())),
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 14),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: appState.accentDim,
              borderRadius: BorderRadius.circular(_uiRadius(kRs)),
            ),
            child: Icon(
              Icons.settings_rounded,
              color: appState.accent,
              size: 20,
            ),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Настройки',
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w700,
                    fontSize: 15,
                  ),
                ),
                Text(
                  'Управление функциями, тема, экспорт',
                  style: GoogleFonts.plusJakartaSans(
                    color: Colors.grey,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
          ),
          if (appState.showAnalyticsChevron)
            const Icon(
              Icons.chevron_right_rounded,
              color: Colors.grey,
              size: 20,
            ),
        ],
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// НАСТРОЙКИ
// ══════════════════════════════════════════════════════════
class SettingsPage extends StatefulWidget {
  const SettingsPage({super.key});
  @override
  State<SettingsPage> createState() => _SettingsState();
}

class _SettingsState extends State<SettingsPage> {
  final Set<String> _openSections = {};

  /// В обычном режиме возвращает список как есть. В режиме «Сворачиваемые разделы»
  /// группирует виджеты между заголовками _SectionLabel в сворачиваемые блоки.
  List<Widget> _foldSections(List<Widget> items) {
    if (!appState.foldSettings) return items;
    final out = <Widget>[];
    String? title;
    var group = <Widget>[];
    void flush() {
      final id = title;
      if (id == null) return;
      out.add(
        _FoldSection(
          key: ValueKey('fold_$id'),
          title: id,
          open: _openSections.contains(id),
          onToggle: () => setState(() {
            if (!_openSections.add(id)) _openSections.remove(id);
          }),
          children: group,
        ),
      );
      group = <Widget>[];
    }

    for (final w in items) {
      if (w is _SectionLabel) {
        flush();
        title = w.text;
      } else if (title == null) {
        out.add(w);
      } else {
        group.add(w);
      }
    }
    flush();
    return out;
  }

  Future<void> _export() async {
    try {
      final json = await compute(_encodeBackupJson, <Object>[
        List<Book>.of(appState.books),
        List<Adaptation>.of(appState.adaptations),
      ]);
      await _deliverJson(
        json,
        'readtracker_backup',
        'ReadTracker — экспорт библиотеки',
      );
    } catch (e) {
      if (mounted) _snack('Ошибка экспорта: $e', isError: true);
    }
  }

  Future<void> _import() async {
    try {
      final result = await FilePicker.platform.pickFiles(
        type: FileType.custom,
        allowedExtensions: ['json'],
        withData: true,
      );
      if (result == null || result.files.isEmpty) return;
      final bytes = result.files.first.bytes;
      if (bytes == null) return;
      final parsed = await compute(_parseBackupBytes, bytes);
      final books = List<Book>.from(parsed[0] as List);
      final ads = List<Adaptation>.from(parsed[1] as List);
      if (!mounted) return;
      final choice = await showDialog<String>(
        context: context,
        builder: (ctx) => AlertDialog(
          backgroundColor: Theme.of(ctx).cardColor,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kRl)),
          ),
          title: Text(
            'Импорт библиотеки',
            style: GoogleFonts.plusJakartaSans(
              fontWeight: FontWeight.w800,
              fontSize: 17,
            ),
          ),
          content: Text(
            'Будет загружено ${books.length} тайтлов и ${ads.length} экранизаций. Дополнить текущую библиотеку или полностью заменить её?',
            style: GoogleFonts.plusJakartaSans(
              color: Colors.grey,
              fontSize: 14,
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx, null),
              child: Text(
                'Отмена',
                style: GoogleFonts.plusJakartaSans(color: Colors.grey),
              ),
            ),
            TextButton(
              onPressed: () => Navigator.pop(ctx, 'merge'),
              child: Text(
                'Дополнить',
                style: GoogleFonts.plusJakartaSans(
                  color: appState.accent,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
            TextButton(
              onPressed: () => Navigator.pop(ctx, 'replace'),
              child: Text(
                'Заменить',
                style: GoogleFonts.plusJakartaSans(
                  color: appState.cDropped,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
      );
      if (choice == null) return;
      if (choice == 'replace') {
        if (!mounted) return;
        final sure = await _confirmAction(
          'Заменить библиотеку?',
          'Текущая библиотека (${appState.books.length} тайтлов и ${appState.adaptations.length} экранизаций) будет полностью удалена и заменена данными из файла. Это нельзя отменить — если сомневаетесь, сначала сделайте экспорт.',
          'Заменить',
        );
        if (!sure) return;
      }
      await appState.importData(books, ads, merge: choice == 'merge');
      if (mounted)
        _snack(
          choice == 'merge'
              ? 'Добавлено/обновлено: ${books.length} тайтлов, ${ads.length} экранизаций'
              : 'Загружено: ${books.length} тайтлов, ${ads.length} экранизаций',
        );
    } catch (e) {
      if (mounted) _snack('Ошибка импорта: $e', isError: true);
    }
  }

  /// Отдаёт JSON пользователю: на ПК (при включённых исправлениях) —
  /// диалог «Сохранить как…», иначе — системное «Поделиться».
  Future<void> _deliverJson(
    String json,
    String baseName,
    String shareText,
  ) async {
    final desktop = Platform.isWindows || Platform.isLinux || Platform.isMacOS;
    if (desktop) {
      final d = DateTime.now();
      final stamp =
          '${d.year}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';
      final path = await FilePicker.platform.saveFile(
        dialogTitle: 'Сохранить файл',
        fileName: '${baseName}_$stamp.json',
        type: FileType.custom,
        allowedExtensions: ['json'],
      );
      if (path == null) return;
      final out = path.toLowerCase().endsWith('.json') ? path : '$path.json';
      await File(out).writeAsString(json);
      if (mounted) _snack('Сохранено: $out');
      return;
    }
    final file = File(
      '${Directory.systemTemp.path}/$baseName${DateTime.now().millisecondsSinceEpoch}.json',
    );
    await file.writeAsString(json);
    await Share.shareXFiles([XFile(file.path)], text: shareText);
  }

  Future<bool> _confirmAction(String title, String text, String okLabel) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: Theme.of(ctx).cardColor,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kRl))),
        title: Text(
          title,
          style: GoogleFonts.plusJakartaSans(
            fontWeight: FontWeight.w800,
            fontSize: 17,
          ),
        ),
        content: Text(
          text,
          style: GoogleFonts.plusJakartaSans(color: Colors.grey, fontSize: 14),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: Text(
              'Отмена',
              style: GoogleFonts.plusJakartaSans(color: Colors.grey),
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx, true),
            child: Text(
              okLabel,
              style: GoogleFonts.plusJakartaSans(
                color: appState.cDropped,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
    return ok ?? false;
  }

  Future<void> _resetColorsTap() async {
    if (!await _confirmAction(
      'Сбросить цвета?',
      'Все выбранные цвета акцента, статусов, тегов и форматов вернутся к стандартным.',
      'Сбросить',
    )) {
      return;
    }
    appState.resetColors();
  }

  Future<void> _resetAllSettingsTap() async {
    if (!await _confirmAction(
      'Сбросить все настройки?',
      'Все параметры и цвета вернутся к значениям по умолчанию. Библиотека не изменится.',
      'Сбросить',
    )) {
      return;
    }
    appState.resetAllSettings();
    if (mounted) _snack('Настройки сброшены');
  }

  Future<void> _exportSettings() async {
    try {
      final json = const JsonEncoder.withIndent(
        '  ',
      ).convert(appState.settingsToJson());
      await _deliverJson(
        json,
        'readtracker_settings',
        'ReadTracker — экспорт настроек',
      );
    } catch (e) {
      if (mounted) _snack('Ошибка экспорта: $e', isError: true);
    }
  }

  Future<void> _importSettings() async {
    try {
      final result = await FilePicker.platform.pickFiles(
        type: FileType.custom,
        allowedExtensions: ['json'],
        withData: true,
      );
      if (result == null || result.files.isEmpty) return;
      final bytes = result.files.first.bytes;
      if (bytes == null) return;
      final decoded = jsonDecode(utf8.decode(bytes));
      if (decoded is! Map<String, dynamic>) {
        throw const FormatException('неверный формат файла');
      }
      final map = decoded;

      // Проверяем типы до применения: повреждённый JSON не должен успеть
      // частично изменить настройки приложения.
      final defaults = AppState().settingsToJson();
      const stringListKeys = {
        'genreChartOrder',
        'knownGenres',
        'statsSections',
        'simplifiedSections',
      };
      const colorValueKeys = {
        'accentValue',
        'cPlannedValue',
        'cReadingValue',
        'cPausedValue',
        'cCompletedValue',
        'cDroppedValue',
        'tagSeriesValue',
        'tagWebValue',
        'tagSingleValue',
        'tagHybridValue',
        'tagOngoingValue',
        'tagVNValue',
        'tagAudioValue',
        'formatSeriesValue',
        'formatWebValue',
        'formatSingleValue',
        'formatOtherValue',
      };
      for (final entry in map.entries) {
        if (!defaults.containsKey(entry.key)) continue;
        final expected = defaults[entry.key];
        final value = entry.value;
        final validType = switch (expected) {
          bool _ => value is bool,
          int _ => value is int,
          String _ => value is String,
          List _ => value is List,
          Map _ => value is Map,
          _ => true,
        };
        if (!validType) {
          throw FormatException('неверный тип параметра «${entry.key}»');
        }
        if (colorValueKeys.contains(entry.key) &&
            value is int &&
            (value < 0 || value > 0xFFFFFFFF)) {
          throw FormatException('некорректное значение цвета «${entry.key}»');
        }
        if (entry.key == 'customColors' &&
            value is List &&
            value.any((v) => v is! int || v < 0 || v > 0xFFFFFFFF)) {
          throw const FormatException(
            'некорректный список пользовательских цветов',
          );
        }
        if (entry.key == 'goals' &&
            value is Map &&
            value.values.any((v) => v is! num)) {
          throw const FormatException('некорректные значения целей');
        }
        if (stringListKeys.contains(entry.key) &&
            value is List &&
            value.any((v) => v is! String)) {
          throw FormatException('некорректный список «${entry.key}»');
        }
      }
      if (mounted) {
        final ok = await _confirmAction(
          'Применить настройки?',
          'Текущие параметры и цвета будут заменены значениями из файла. Библиотека не изменится.',
          'Применить',
        );
        if (!ok) return;
      }
      appState.applySettings(map);
      if (mounted) _snack('Настройки импортированы');
    } catch (e) {
      if (mounted) _snack('Ошибка импорта: $e', isError: true);
    }
  }

  void _snack(String msg, {bool isError = false}) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          msg,
          style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
        ),
        backgroundColor: isError ? appState.cDropped : appState.accent,
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kR))),
        margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
      ),
    );
  }

  void _pickColor(String title, String target, Color current) {
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      isScrollControlled: true,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => _ColorPickerSheet(
        title: title,
        current: current,
        onPick: (c) => appState.applyColor(target: target, color: c),
      ),
    );
  }

  Widget _simpleBlocksCard() => _CardGroup(
    children: [
      for (final id in AppState.simplifiableSectionIds)
        _SwitchRow(
          id == 'summary'
              ? 'Статистика вверху'
              : (AppState.statsSectionLabels[id] ?? id),
          appState.simplifiedSections.contains(id),
          appState.simplifiedSections.contains(id)
              ? 'Краткая версия'
              : 'Полная версия',
          (v) {
            final list = List<String>.from(appState.simplifiedSections);
            if (v) {
              if (!list.contains(id)) list.add(id);
            } else {
              list.remove(id);
            }
            appState.setSimplifiedSections(list);
          },
        ),
    ],
  );

  void _toggleSection(String id, bool enable) {
    final list = List<String>.from(appState.statsSections);
    if (enable) {
      if (!list.contains(id)) list.add(id);
    } else {
      list.remove(id);
    }
    appState.setStatsSections(list);
  }

  void _openGenreOrderSheet() {
    final present = <String>{
      ...appState.genreCounts(limit: 100).keys,
      ...appState.adGenreCounts(limit: 100).keys,
    };
    if (present.isEmpty) {
      _snack('Сначала добавьте жанры тайтлам', isError: true);
      return;
    }
    final order = appState.genreChartOrder;
    var list = [
      ...order.where(present.contains),
      ...present.where((g) => !order.contains(g)).toList()..sort(),
    ];
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      isScrollControlled: true,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheet) => Padding(
          padding: EdgeInsets.fromLTRB(
            kP,
            12,
            kP,
            math.max(MediaQuery.viewInsetsOf(ctx).bottom, 20),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  decoration: BoxDecoration(
                    color: Colors.grey.withOpacity(0.3),
                    borderRadius: BorderRadius.circular(_uiRadius(2)),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Порядок лепестков',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 17,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                'Перетаскивайте за ⠿ — так жанры лягут на диаграмму по часовой стрелке.',
                style: _T.rowSub,
              ),
              const SizedBox(height: 12),
              ConstrainedBox(
                constraints: BoxConstraints(
                  maxHeight: MediaQuery.of(ctx).size.height * 0.5,
                ),
                child: ReorderableListView.builder(
                  shrinkWrap: true,
                  buildDefaultDragHandles: false,
                  itemCount: list.length,
                  onReorder: (oldI, newI) {
                    setSheet(() {
                      if (newI > oldI) newI--;
                      final it = list.removeAt(oldI);
                      list.insert(newI, it);
                    });
                  },
                  itemBuilder: (c, i) => Material(
                    key: ValueKey(list[i]),
                    color: Theme.of(context).cardColor,
                    child: Padding(
                      padding: const EdgeInsets.symmetric(vertical: 4),
                      child: Row(
                        children: [
                          const SizedBox(width: 8),
                          Expanded(
                            child: Text(
                              list[i],
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 14,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ),
                          ReorderableDragStartListener(
                            index: i,
                            child: const Padding(
                              padding: EdgeInsets.all(8),
                              child: Icon(
                                Icons.drag_handle_rounded,
                                color: Colors.grey,
                                size: 20,
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: () {
                    appState.setGenreChartOrder(list);
                    Navigator.pop(ctx);
                  },
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    minimumSize: const Size(double.infinity, 48),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(14)),
                    ),
                  ),
                  child: const Text(
                    'Сохранить',
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _openGoalsSheet() {
    final ctrls = <String, TextEditingController>{
      for (final k in AppState.goalLabels.keys)
        k: TextEditingController(text: appState.goals[k]?.toString() ?? ''),
    };
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      isScrollControlled: true,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => Padding(
        padding: EdgeInsets.fromLTRB(
          kP,
          12,
          kP,
          math.max(MediaQuery.viewInsetsOf(ctx).bottom, 20),
        ),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  decoration: BoxDecoration(
                    color: Colors.grey.withOpacity(0.3),
                    borderRadius: BorderRadius.circular(_uiRadius(2)),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Мои цели',
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 17,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                'Заполните только нужное — пустые поля не считаются целью.',
                style: _T.rowSub,
              ),
              const SizedBox(height: 16),
              for (final e in AppState.goalLabels.entries) ...[
                Text(e.value.toUpperCase(), style: _T.section),
                const SizedBox(height: 6),
                TextField(
                  controller: ctrls[e.key],
                  keyboardType: TextInputType.number,
                  inputFormatters: [
                    FilteringTextInputFormatter.digitsOnly,
                    LengthLimitingTextInputFormatter(9),
                  ],
                  style: GoogleFonts.plusJakartaSans(fontSize: 14),
                  decoration: InputDecoration(
                    hintText:
                        'Например: ${e.key == 'words' ? '1000000' : '25'}',
                    prefixIcon: Icon(
                      _goalIcon(e.key),
                      size: 18,
                      color: Colors.grey,
                    ),
                  ),
                ),
                const SizedBox(height: 14),
              ],
              SizedBox(
                width: double.infinity,
                child: ElevatedButton(
                  onPressed: () {
                    final map = <String, int>{};
                    ctrls.forEach((k, c) {
                      final v = int.tryParse(c.text.trim());
                      if (v != null && v > 0) map[k] = v;
                    });
                    appState.setGoals(map);
                    Navigator.pop(ctx);
                  },
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    minimumSize: const Size(double.infinity, 48),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(14)),
                    ),
                  ),
                  child: const Text(
                    'Сохранить',
                    style: TextStyle(fontWeight: FontWeight.w800),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    ).whenComplete(() {
      void disposeAll() {
        for (final c in ctrls.values) {
          c.dispose();
        }
      }

      // Поле ввода ещё анимируется при закрытии листа — освобождаем позже.
      Future.delayed(const Duration(milliseconds: 500), disposeAll);
    });
  }

  void _showWordsHelp() {
    showDialog(
      context: context,
      builder: (ctx) => Dialog(
        backgroundColor: Theme.of(context).cardColor,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kRl))),
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 480),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(kPl, kPl, kPl, kP),
            child: SingleChildScrollView(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Container(
                        padding: const EdgeInsets.all(10),
                        decoration: BoxDecoration(
                          color: appState.accentDim,
                          borderRadius: BorderRadius.circular(_uiRadius(kR)),
                        
                          border: appState.notAiUi
                              ? Border.all(
                                  color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                                  width: 0.7,
                                )
                              : null,
                            ),
                        child: Icon(
                          Icons.auto_stories_rounded,
                          color: appState.accent,
                          size: 22,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Text(
                          'Как узнать количество слов в книге?',
                          style: GoogleFonts.plusJakartaSans(
                            fontSize: 17,
                            fontWeight: FontWeight.w800,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: kPl),
                  _HelpBlock(
                    icon: Icons.warning_amber_rounded,
                    color: appState.cPaused,
                    title: 'Moon+ Reader — счётчик врёт',
                    text:
                        'Встроенный подсчёт слов в Moon+ Reader некорректный и сильно искажает статистику. Ориентироваться на него не стоит.',
                  ),
                  _HelpBlock(
                    icon: Icons.menu_book_rounded,
                    color: appState.cReading,
                    title: 'Calibre + плагин Count Pages',
                    text:
                        'Надёжный способ: загрузите книгу в Calibre и установите плагин Count Pages — он точно считает слова по файлу.',
                  ),
                  _HelpBlock(
                    icon: Icons.android_rounded,
                    color: appState.cPlanned,
                    title: 'На Android — Winlator',
                    text:
                        'Calibre — программа для ПК. На Android её можно запустить через эмулятор Winlator. Желательно отключить OpenGL в настройках эмулятора, чтобы Calibre работал стабильно.',
                  ),
                  _HelpBlock(
                    icon: Icons.local_library_rounded,
                    color: appState.cCompleted,
                    title: 'Читали печатную книгу?',
                    text:
                        'Просто найдите epub-файл того же перевода и издателя и посчитайте слова в нём — объём совпадёт с достаточной точностью.',
                  ),
                  const SizedBox(height: kPs),
                  Align(
                    alignment: Alignment.centerRight,
                    child: TextButton(
                      onPressed: () => Navigator.pop(ctx),
                      child: Text(
                        'Понятно',
                        style: GoogleFonts.plusJakartaSans(
                          color: appState.accent,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => _buildBody(context),
  );

  Widget _buildBody(BuildContext context) {
    final visibleSectionIds = AppState.statsSectionLabels.keys
        .where(
          (k) =>
              (k != 'genreChart' || appState.enableGenres) &&
              (k != 'goals' || appState.enableGoals),
        )
        .toSet();
    final enabledSections = appState.statsSections
        .where((k) => visibleSectionIds.contains(k))
        .toList();
    final disabledSections = visibleSectionIds
        .where((k) => !enabledSections.contains(k))
        .toList();
    final isAd = appState.libraryMode == 1;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Настройки'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: _foldSections([
              if (!isAd)
                GestureDetector(
                  onTap: _showWordsHelp,
                  child: Container(
                    margin: const EdgeInsets.only(bottom: kPl),
                    padding: const EdgeInsets.all(kP),
                    decoration: BoxDecoration(
                      gradient: appState.notAiUi ? null : LinearGradient(
                        begin: Alignment.topLeft,
                        end: Alignment.bottomRight,
                        colors: [
                          appState.accent.withOpacity(0.16),
                          appState.accent.withOpacity(0.04),
                        ],
                      ),
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                      border: Border.all(
                        color: appState.accent.withOpacity(0.28),
                      ),
                    ),
                    child: Row(
                      children: [
                        Container(
                          padding: const EdgeInsets.all(9),
                          decoration: BoxDecoration(
                            color: appState.accent.withOpacity(0.2),
                            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                          ),
                          child: Icon(
                            Icons.help_outline_rounded,
                            color: appState.accent,
                            size: 20,
                          ),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                'Как узнать количество слов в книге?',
                                style: GoogleFonts.plusJakartaSans(
                                  fontWeight: FontWeight.w700,
                                  fontSize: 14,
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                'Нажмите — пошаговая инструкция',
                                style: _T.rowSub,
                              ),
                            ],
                          ),
                        ),
                        Icon(
                          Icons.chevron_right_rounded,
                          color: appState.accent,
                          size: 20,
                        ),
                      ],
                    ),
                  ),
                ),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Сворачиваемые разделы',
                    appState.foldSettings,
                    appState.foldSettings
                        ? 'Разделы настроек свёрнуты и раскрываются по нажатию'
                        : 'Все разделы настроек развёрнуты',
                    appState.toggleFoldSettings,
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ОФОРМЛЕНИЕ'),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Not AI UI',
                    appState.notAiUi,
                    appState.notAiUi
                        ? 'Строгие карточки, компактные радиусы, спокойные поверхности и единый стиль окон'
                        : 'Стандартное оформление приложения',
                    appState.toggleNotAiUi,
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('УПРОЩЁННЫЙ ИНТЕРФЕЙС'),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Упрощённый интерфейс аналитики',
                    appState.simpleUi,
                    appState.simpleUi
                        ? 'Аналитика в минимальном виде'
                        : 'Классический вид аналитики',
                    appState.toggleSimpleUi,
                  ),
                ],
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(kP, 6, kP, 0),
                child: Text(
                  'Экраны тайтлов, экранизаций и отзывов уже в минимальном виде.',
                  style: _T.rowSub,
                ),
              ),
              if (appState.simpleUi) ...[
                const SizedBox(height: kPs),
                const _SectionLabel('ЧТО УПРОЩАТЬ В АНАЛИТИКЕ'),
                _simpleBlocksCard(),
              ],
              const SizedBox(height: kPl),
              const _SectionLabel('РЕЖИМ БИБЛИОТЕКИ'),
              _CardGroup(
                children: [
                  _ModeTile(
                    0,
                    'Классический',
                    'Одна карточка — одна работа',
                    Icons.menu_book_rounded,
                  ),
                  _ModeTile(
                    1,
                    'Режим «Экранизации»',
                    'Статистика экранизаций',
                    Icons.live_tv_rounded,
                  ),
                ],
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(kP, 6, kP, 0),
                child: Text(
                  'Режимы независимы: можно вести обе библиотеки параллельно.',
                  style: _T.rowSub,
                ),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ПЛАТФОРМА ИНТЕРФЕЙСА'),
              _CardGroup(
                children: [
                  _PlatformTile(
                    0,
                    'Android',
                    'Material: нижний бар, FAB, стрелки назад',
                    Icons.android_rounded,
                  ),
                  _PlatformTile(
                    1,
                    'iOS',
                    'Купертино: свайп назад, тумблеры, центрированные заголовки',
                    CupertinoIcons.device_phone_portrait,
                  ),
                ],
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(kP, 6, kP, 0),
                child: Text(
                  'Стиль переключается мгновенно, данные общие для обоих режимов.',
                  style: _T.rowSub,
                ),
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ТЕМА'),
              _CardGroup(
                children: [
                  _ThemeTile('AMOLED', Icons.dark_mode_rounded, 0),
                  _ThemeTile('Тёмная', Icons.nightlight_round_rounded, 1),
                  _ThemeTile('Светлая', Icons.wb_sunny_rounded, 2),
                ],
              ),
              const SizedBox(height: kPl),
              if (!isAd) ...[
                const _SectionLabel('ВИД КАРТОЧЕК'),
                _CardGroup(
                  children: [
                    _CardStyleTile(
                      0,
                      'Компактный',
                      'Цветная полоска и вся информация в две строки',
                    ),
                    _CardStyleTile(
                      12,
                      'Две строки · обложка',
                      'Мини-обложка слева, название и данные в две строки',
                    ),
                    _CardStyleTile(
                      13,
                      'Две строки · прогресс',
                      'Точка статуса, процент и тонкая полоса прогресса',
                    ),
                    _CardStyleTile(
                      14,
                      'Две строки · чипы',
                      'Название сверху, чипы статуса и формата ниже',
                    ),
                    _CardStyleTile(
                      1,
                      'С обложкой',
                      'Обложка слева, бейджи и метрики справа',
                    ),
                    _CardStyleTile(
                      2,
                      'Стандарт',
                      'Цветная шапка со статусом и форматом, ниже метрики',
                    ),
                    _CardStyleTile(
                      3,
                      'Развёрнутый',
                      'Крупный заголовок и прогресс-бар чтения',
                    ),
                    _CardStyleTile(
                      4,
                      'Минимал',
                      'Плоская строка без фона: точка статуса и тонкий разделитель',
                    ),
                    _CardStyleTile(
                      5,
                      'Кольцо',
                      'Кольцо прогресса слева, чипы статуса и формата справа',
                    ),
                    _CardStyleTile(
                      9,
                      'Кольцо справа',
                      'Текст слева, кольцо прогресса справа',
                    ),
                    _CardStyleTile(
                      10,
                      'Кольцо и обложка',
                      'Круглая обложка в кольце прогресса, процент в чипе',
                    ),
                    _CardStyleTile(
                      11,
                      'Кольцо · простой фон',
                      'Кольцо слева, фон карточки как у «Компактного»',
                    ),
                    _CardStyleTile(
                      6,
                      'Тикет',
                      'Цветной штамп слева с оценкой, справа название и метрики',
                    ),
                    _CardStyleTile(
                      7,
                      'Градиент',
                      'Подсветка цветом статуса и полоска прогресса снизу',
                    ),
                    _CardStyleTile(
                      8,
                      'Цифры',
                      'Крупное число справа: слова, тома или концовки',
                    ),
                    _CardStyleTile(
                      15,
                      'Цифры · плитка',
                      'Число в цветной плитке справа',
                    ),
                    _CardStyleTile(
                      16,
                      'Цифры · полоса',
                      'Число справа и полоса прогресса по низу карточки',
                    ),
                    _CardStyleTile(
                      17,
                      'Корешок',
                      'Цветная полоса статуса вдоль карточки и метрики справа',
                    ),
                    _CardStyleTile(
                      18,
                      'Сегменты',
                      'Прогресс делением на 10 блоков и процент сверху',
                    ),
                    _CardStyleTile(
                      19,
                      'Мягкий градиент',
                      'Фон плавно переходит от цвета статуса',
                    ),
                    _CardStyleTile(
                      20,
                      'Минимал · цифра',
                      'Без фона: точка статуса, название и светлая цифра справа',
                    ),
                    _CardStyleTile(
                      21,
                      'Минимал · полоска',
                      'Без фона: название и тонкая полоска прогресса',
                    ),
                    _CardStyleTile(
                      22,
                      'Цифры',
                      'Название, статус и число слов справа',
                    ),
                    _CardStyleTile(
                      23,
                      'Сегменты',
                      'Процент и десять блоков прогресса',
                    ),
                    _CardStyleTile(
                      24,
                      'Компактная',
                      'Одна строка: название, статус и процент',
                    ),
                    _SwitchRow(
                      'Название в одну строку',
                      appState.cardTitleOneLine,
                      appState.cardTitleOneLine
                          ? 'Длинные названия обрезаются во всех карточках'
                          : 'До двух строк во всех карточках',
                      appState.toggleCardTitleOneLine,
                    ),
                    if (appState.cardStyle == 8)
                      _SwitchRow(
                        'Разделитель в «Цифрах»',
                        appState.showStatsDivider,
                        appState.showStatsDivider
                            ? 'Вертикальная линия между названием и числом'
                            : 'Линия скрыта',
                        appState.toggleShowStatsDivider,
                      ),
                  ],
                ),
                const SizedBox(height: kPl),
              ] else ...[
                const _SectionLabel('ВИД КАРТОЧЕК'),
                _CardGroup(
                  children: [
                    _AdCardStyleTile(
                      0,
                      'Полная',
                      'Статус, бейджи, полоса прогресса и отзывы',
                    ),
                    _AdCardStyleTile(
                      1,
                      'Компактная',
                      'Одна строка: название, статус и процент',
                    ),
                    _AdCardStyleTile(
                      2,
                      'Минимал',
                      'Без фона: название, данные и тонкая полоска',
                    ),
                    _SwitchRow(
                      'Название в одну строку',
                      appState.cardTitleOneLine,
                      appState.cardTitleOneLine
                          ? 'Длинные названия обрезаются во всех карточках'
                          : 'До двух строк во всех карточках',
                      appState.toggleCardTitleOneLine,
                    ),
                  ],
                ),
                const SizedBox(height: kPl),
              ],
              const _SectionLabel('ВКЛАДКИ'),
              _CardGroup(
                children: [
                  _TabStyleTile(
                    0,
                    'Подчёркивание',
                    'Текст и линия под выбранной вкладкой',
                  ),
                  if (appState.tabStyle == 0)
                    _SwitchRow(
                      'Подчёркивание ближе к шапке',
                      appState.underlineRaised,
                      appState.underlineRaised
                          ? 'Вкладки подняты вплотную к шапке'
                          : 'Обычный отступ от шапки',
                      appState.toggleUnderlineRaised,
                    ),
                  _TabStyleTile(
                    1,
                    'Капсулы',
                    'Вкладки-рамки, выбранная закрашена',
                  ),
                  _TabStyleTile(
                    2,
                    'Точка',
                    'Выбранная вкладка акцентом и точка под ней',
                  ),
                  if (appState.tabStyle == 1)
                    _SwitchRow(
                      'Капсулы ближе к шапке',
                      appState.capsuleRaised,
                      appState.capsuleRaised
                          ? 'Вкладки подняты вплотную к шапке'
                          : 'Обычный отступ от шапки',
                      appState.toggleCapsuleRaised,
                    ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('КНОПКИ В ШАПКЕ'),
              _CardGroup(
                children: [
                  _HeaderButtonsTile(
                    adapt: true,
                    share: false,
                    title: 'Экранизации',
                    subtitle: 'Переключатель режима «Экранизации»',
                    icon: Icons.live_tv_rounded,
                  ),
                  _HeaderButtonsTile(
                    adapt: false,
                    share: true,
                    title: 'Поделиться',
                    subtitle: 'Экспорт карточек библиотеки',
                    icon: Icons.ios_share_rounded,
                  ),
                  _HeaderButtonsTile(
                    adapt: true,
                    share: true,
                    title: 'Обе кнопки',
                    subtitle: 'Экранизации и «Поделиться»',
                    icon: Icons.apps_rounded,
                  ),
                  _HeaderButtonsTile(
                    adapt: false,
                    share: false,
                    title: 'Никакие',
                    subtitle: 'Остаётся только статистика',
                    icon: Icons.visibility_off_rounded,
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ИНТЕРФЕЙС'),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Шапка «Журнал впечатлений»',
                    appState.showReviewsHeader,
                    appState.showReviewsHeader
                        ? 'Карточка со счётчиками отзывов и дропов вверху'
                        : 'Шапка скрыта',
                    appState.toggleReviewsHeader,
                  ),
                  _SwitchRow(
                    'Крупная шапка',
                    appState.bigHeader,
                    appState.bigHeader
                        ? 'Заголовок и кнопки шапки чуть крупнее'
                        : 'Стандартный размер',
                    appState.toggleBigHeader,
                  ),
                  _SwitchRow(
                    'Крупные карточки',
                    appState.bigCards,
                    appState.bigCards
                        ? 'Названия карточек чуть крупнее'
                        : 'Стандартный размер',
                    appState.toggleBigCards,
                  ),
                  _SwitchRow(
                    'Крупный статус',
                    appState.bigStatus,
                    appState.bigStatus
                        ? 'Статус читаемой книги (планы, чтение и т.д.) крупнее'
                        : 'Стандартный размер',
                    appState.toggleBigStatus,
                  ),
                  _SwitchRow(
                    'Огромный заголовок библиотеки',
                    appState.bigLibraryTitle,
                    appState.bigLibraryTitle
                        ? 'Заголовок растянут по ширине, до 42 px'
                        : 'Обычный размер',
                    appState.toggleBigLibraryTitle,
                  ),
                  const _LibraryTitleTile(),
                  _SwitchRow(
                    'Заголовки по центру',
                    appState.centerAppBarTitle,
                    appState.centerAppBarTitle
                        ? 'Заголовок экрана выровнен по центру'
                        : 'Заголовок экрана выровнен по левому краю',
                    appState.toggleCenterAppBarTitle,
                  ),
                  _SwitchRow(
                    'Кнопки по краям шапки',
                    appState.swapHeaderButtonsActive,
                    appState.canSwapHeaderButtons &&
                            appState.showAdaptModeButton
                        ? (appState.swapHeaderButtons
                              ? 'Экранизации слева, статистика справа'
                              : 'Обе кнопки справа')
                        : (appState.showAdaptModeButton
                              ? 'Доступно только при включённых «Заголовках по центру»'
                              : 'Доступно только при включённой кнопке «Экранизации»'),
                    appState.canSwapHeaderButtons &&
                            appState.showAdaptModeButton
                        ? appState.toggleSwapHeaderButtons
                        : null,
                  ),
                  _SwitchRow(
                    'Выравнивание фильтров',
                    appState.alignFilters,
                    appState.alignFilters
                        ? 'Вкладки начинаются ровно под заголовком'
                        : 'Вкладки у самого края экрана',
                    appState.toggleAlignFilters,
                  ),
                  _SwitchRow(
                    'Стрелка в карточках',
                    appState.showRowChevron,
                    appState.showRowChevron
                        ? 'Значок «>» показывается на карточках и в экранизациях'
                        : 'Значок «>» скрыт',
                    appState.toggleShowRowChevron,
                  ),
                  _SwitchRow(
                    'Стрелка в аналитике',
                    appState.showAnalyticsChevron,
                    appState.showAnalyticsChevron
                        ? 'Значок «>» у блока «Настройки» виден'
                        : 'Значок «>» скрыт',
                    appState.toggleShowAnalyticsChevron,
                  ),
                  _SwitchRow(
                    'Текст статуса в списке',
                    appState.showStatusLabel,
                    appState.showStatusLabel
                        ? 'Подписи статуса в карточках'
                        : 'Только цветной индикатор',
                    appState.toggleShowStatusLabel,
                  ),
                  _SwitchRow(
                    'Причина дропа в карточках',
                    appState.showDropReason,
                    appState.showDropReason
                        ? 'Почему брошено — видно в списке'
                        : 'Причина дропа скрыта',
                    appState.toggleShowDropReason,
                  ),
                  _SwitchRow(
                    'Счётчик отзывов',
                    appState.showReviewCount,
                    appState.showReviewCount
                        ? 'Число отзывов на карточке тайтла'
                        : 'Счётчик скрыт',
                    appState.toggleShowReviewCount,
                  ),
                  _SwitchRow(
                    'Обложки в отзывах',
                    appState.showReviewCovers,
                    appState.showReviewCovers
                        ? 'Обложка тайтла видна в журнале и на экране отзывов'
                        : 'Обложка скрыта в отзывах',
                    appState.toggleShowReviewCovers,
                  ),
                  _SwitchRow(
                    'Отзывы и дроп в редакторе',
                    appState.enableEditorReviewAndDrop,
                    appState.enableEditorReviewAndDrop
                        ? 'В редакторе есть галочка отзывов и поле «почему брошено»'
                        : 'Секции отзывов и дропа скрыты из редактора',
                    appState.toggleEnableEditorReviewAndDrop,
                  ),
                  _SwitchRow(
                    'Скрывать тег «Онг.»',
                    appState.hideOngoingTag,
                    appState.hideOngoingTag
                        ? 'Бейдж онгоинга не показывается в карточках'
                        : 'Бейдж «Онг.» показывается у онгоингов',
                    appState.toggleHideOngoingTag,
                  ),
                  _SwitchRow(
                    'Сокращать числа',
                    appState.shortenNumbers,
                    !appState.shortenNumbers
                        ? 'Полные числа: 150 000'
                        : '150K вместо 150 000 в статистике и карточках',
                    appState.toggleShortenNumbers,
                  ),
                  _SwitchRow(
                    'Отключить анимации',
                    appState.disableAnimations,
                    appState.disableAnimations
                        ? 'Переходы между экранами мгновенные'
                        : 'Обычные системные переходы',
                    appState.toggleDisableAnimations,
                  ),
                  _SwitchRow(
                    'Свечение кнопки «+»',
                    appState.fabGlow,
                    appState.fabGlow
                        ? 'Цветная тень под кнопкой добавления'
                        : 'Тень отключена',
                    appState.toggleFabGlow,
                  ),
                  _SwitchRow(
                    'Доп. функции кнопки «+»',
                    appState.enableFabExtras,
                    appState.enableFabExtras
                        ? 'Долгое нажатие на «+» открывает отзывы и тир-лист'
                        : 'Долгое нажатие на «+» отключено',
                    appState.toggleFabExtras,
                  ),
                  _SwitchRow(
                    'Кнопки шапки в рамке',
                    appState.wrapBackButton,
                    appState.wrapBackButton
                        ? 'Иконки в шапке экранов обведены рамкой'
                        : 'Иконки в шапке без рамки',
                    appState.toggleWrapBackButton,
                  ),
                  _SwitchRow(
                    'Скрыть нижний бар',
                    appState.hideBottomBar,
                    appState.hideBottomBar
                        ? 'Аналитика открывается кнопкой в шапке'
                        : 'Вкладки «Библиотека» и «Аналитика» внизу',
                    appState.toggleHideBottomBar,
                  ),
                ],
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ФУНКЦИИ'),
              _CardGroup(
                children: [
                  _SwitchRow(
                    'Экран тайтла по тапу',
                    appState.enableTitleDetails,
                    appState.enableTitleDetails
                        ? 'Карточка открывается в подробном просмотре'
                        : 'Карточка открывается сразу в редакторе',
                    appState.toggleTitleDetails,
                  ),
                  if (appState.enableTitleDetails)
                    _SwitchRow(
                      'Отзывы на экране тайтла',
                      appState.showTitleReviews,
                      appState.showTitleReviews
                          ? 'Внизу экрана тайтла есть блок «Отзывы»'
                          : 'Блок «Отзывы» на экране тайтла скрыт',
                      appState.toggleShowTitleReviews,
                    ),
                  if (appState.enableTitleDetails)
                    _SwitchRow(
                      'Название и статус на экране тайтла',
                      appState.showTitleHeader,
                      appState.showTitleHeader
                          ? 'Показываются название, статус и формат (серия / веб / VN)'
                          : 'Название, статус и формат скрыты',
                      appState.toggleShowTitleHeader,
                    ),
                  if (appState.enableTitleDetails)
                    _SwitchRow(
                      'Блок прогресса на экране тайтла',
                      appState.showTitleProgress,
                      appState.showTitleProgress
                          ? 'Показывается полоса «Тома: 3/22 т.» с процентом, для любого формата'
                          : 'Блок с томами и процентом скрыт',
                      appState.toggleShowTitleProgress,
                    ),
                  if (appState.enableTitleDetails)
                    _SwitchRow(
                      'Объединить виды тайтла и полос',
                      appState.mergeTitlePickers,
                      appState.mergeTitlePickers
                          ? 'Вид экрана и вид полос одним блоком'
                          : 'Вид экрана и вид полос отдельными блоками',
                      appState.toggleMergeTitlePickers,
                    ),
                  if (appState.enableTitleDetails &&
                      !appState.mergeTitlePickers) ...const [
                    _TitleStylePicker(),
                    _BreakdownStylePicker(),
                  ],
                  if (appState.enableTitleDetails && appState.mergeTitlePickers)
                    const _MergedStylePicker(),
                  if (appState.enableTitleDetails &&
                      appState.breakdownStyle == 5)
                    _SwitchRow(
                      'Проценты в таблице',
                      appState.breakdownShowPercent,
                      appState.breakdownShowPercent
                          ? 'Колонка «Доля» справа видна'
                          : 'Колонка «Доля» скрыта',
                      appState.toggleBreakdownShowPercent,
                    ),
                  _SwitchRow(
                    'Упрощённое добавление',
                    appState.simpleAddScreen,
                    appState.simpleAddScreen
                        ? 'Добавление тайтла на одном экране, как в редакторе'
                        : 'Добавление тайтла через пошаговый мастер',
                    appState.toggleSimpleAddScreen,
                  ),
                  _SwitchRow(
                    'Цели',
                    appState.enableGoals,
                    appState.enableGoals
                        ? 'Прогресс по целям в разделе аналитики'
                        : 'Цели скрыты',
                    appState.toggleEnableGoals,
                  ),
                  _SwitchRow(
                    'Закладки',
                    appState.showBookmarks,
                    appState.showBookmarks
                        ? 'Заметка «где остановился» в карточке'
                        : 'Поле закладки скрыто',
                    appState.toggleShowBookmarks,
                  ),
                  if (appState.showBookmarks)
                    Padding(
                      padding: const EdgeInsets.symmetric(
                        horizontal: kP,
                        vertical: 8,
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('Расположение закладки', style: _T.rowTitle),
                          DropdownButton<int>(
                            value: appState.bookmarkPosition,
                            dropdownColor: Theme.of(context).cardColor,
                            underline: Container(),
                            style: _T.dropdownStyle.copyWith(
                              color: appState.accent,
                            ),
                            items: const [
                              DropdownMenuItem(value: 0, child: Text('Снизу')),
                              DropdownMenuItem(value: 1, child: Text('В ряд')),
                            ],
                            onChanged: (val) {
                              if (val != null)
                                appState.setBookmarkPosition(val);
                            },
                          ),
                        ],
                      ),
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Старт после адаптации',
                      appState.enableAdaptationStart,
                      appState.enableAdaptationStart
                          ? 'Метка тома/главы, с которых вы начали читать'
                          : 'Метка старта скрыта',
                      appState.toggleAdaptationStart,
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Гибридный формат LN+WN',
                      appState.enableHybrid,
                      appState.enableHybrid
                          ? 'Тома лайт-новеллы и главы веб-новеллы в одной карточке'
                          : 'LN и WN ведутся отдельными карточками',
                      appState.toggleEnableHybrid,
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Визуальные новеллы (VN)',
                      appState.enableVN,
                      appState.enableVN
                          ? 'Отдельный формат с учётом пройденных концовок'
                          : 'Формат VN скрыт',
                      appState.toggleEnableVN,
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Аудио-тайтлы',
                      appState.enableAudio,
                      appState.enableAudio
                          ? 'Тайтл можно отметить как прослушанный — вводятся только тома, без слов'
                          : 'Все тайтлы считаются прочитанными',
                      appState.toggleEnableAudio,
                    ),
                  if (!isAd && appState.enableAudio)
                    _SwitchRow(
                      'Блок «Прослушано» в аналитике',
                      appState.showAudioStats,
                      appState.showAudioStats
                          ? 'Тома и главы аудио-тайтлов отдельным блоком под «Прочитано»'
                          : 'Блок скрыт',
                      appState.toggleShowAudioStats,
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Всего слов в тайтле',
                      appState.enableTotalWords,
                      appState.enableTotalWords
                          ? 'Поле «всего слов» и прогресс прочитано/всего'
                          : 'Только прочитанные слова',
                      appState.toggleEnableTotalWords,
                    ),
                  _SwitchRow(
                    'Оценка тайтлов',
                    appState.enableRating,
                    appState.enableRating
                        ? 'Звёздный рейтинг в карточке'
                        : 'Рейтинг скрыт',
                    appState.toggleEnableRating,
                  ),
                  if (appState.enableRating)
                    Padding(
                      padding: const EdgeInsets.symmetric(
                        horizontal: kP,
                        vertical: 8,
                      ),
                      child: Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text('Шкала оценки', style: _T.rowTitle),
                          DropdownButton<int>(
                            value: appState.ratingScale,
                            dropdownColor: Theme.of(context).cardColor,
                            underline: Container(),
                            style: _T.dropdownStyle.copyWith(
                              color: appState.accent,
                            ),
                            items: const [
                              DropdownMenuItem(
                                value: 5,
                                child: Text('5 звёзд'),
                              ),
                              DropdownMenuItem(
                                value: 10,
                                child: Text('10 звёзд'),
                              ),
                            ],
                            onChanged: (val) {
                              if (val != null) appState.setRatingScale(val);
                            },
                          ),
                        ],
                      ),
                    ),
                  _SwitchRow(
                    'Поиск и фильтр',
                    appState.enableSearch,
                    appState.enableSearch
                        ? 'Строка поиска и фильтр над списком'
                        : 'Панель поиска скрыта',
                    appState.toggleEnableSearch,
                  ),
                  _SwitchRow(
                    'Жанры',
                    appState.enableGenres,
                    appState.enableGenres
                        ? 'Поле жанров в редакторе; в карточках не отображается'
                        : 'Поле жанров скрыто в редакторе',
                    appState.toggleEnableGenres,
                  ),
                  if (appState.enableGenres)
                    _SwitchRow(
                      'Только жанры в диаграмме',
                      appState.hideGenreChartCounts,
                      appState.hideGenreChartCounts
                          ? 'В «Жанровых предпочтениях» скрыты цифры количества тайтлов'
                          : 'В «Жанровых предпочтениях» под жанром показано количество тайтлов',
                      appState.toggleHideGenreChartCounts,
                    ),
                ],
              ),
              if (appState.enableGenres) ...[
                const SizedBox(height: 10),
                _ActionTile(
                  Icons.tune_rounded,
                  appState.accent,
                  'Редактор диаграммы жанров',
                  'Менять порядок лепестков перетаскиванием',
                  _openGenreOrderSheet,
                ),
              ],
              if (appState.enableGoals) ...[
                const SizedBox(height: 10),
                _ActionTile(
                  Icons.flag_rounded,
                  appState.cCompleted,
                  'Мои цели',
                  'Задать целевые значения',
                  _openGoalsSheet,
                ),
              ],
              if (isAd) ...[
                const SizedBox(height: kPl),
                const _SectionLabel('ЭКРАНИЗАЦИИ'),
                _CardGroup(
                  children: [
                    _SwitchRow(
                      'Время просмотра',
                      appState.showWatchTime,
                      !appState.showWatchTime
                          ? 'Время просмотра не считается'
                          : 'Считать часы по формуле: серии × минуты серии',
                      appState.toggleShowWatchTime,
                    ),
                    _SwitchRow(
                      'Сезоны в карточке',
                      appState.showSeasonInCard,
                      !appState.showSeasonInCard
                          ? 'Сезоны в карточке скрыты'
                          : 'Прогресс полностью просмотренных сезонов',
                      appState.toggleShowSeasonInCard,
                    ),
                  ],
                ),
              ],
              const SizedBox(height: kPl),
              const _SectionLabel('АНАЛИТИКА'),
              _CardGroup(
                children: [
                  if (isAd) ...[
                    Padding(
                      padding: const EdgeInsets.fromLTRB(kP, 10, kP, 2),
                      child: Text(
                        'Режим аналитики',
                        style: GoogleFonts.plusJakartaSans(
                          fontWeight: FontWeight.w700,
                          fontSize: 14,
                        ),
                      ),
                    ),
                    RadioListTile<int>(
                      value: 0,
                      groupValue: appState.adStatsMode,
                      activeColor: appState.accent,
                      dense: true,
                      contentPadding: const EdgeInsets.symmetric(
                        horizontal: kP,
                      ),
                      title: Text('Стандарт', style: _T.radioTitle),
                      subtitle: Text(
                        'Тайтлы и серии в ряд, время просмотра снизу',
                        style: _T.radioSub,
                      ),
                      onChanged: (v) {
                        if (v != null) appState.setAdStatsMode(v);
                      },
                    ),
                    RadioListTile<int>(
                      value: 1,
                      groupValue: appState.adStatsMode,
                      activeColor: appState.accent,
                      dense: true,
                      contentPadding: const EdgeInsets.symmetric(
                        horizontal: kP,
                      ),
                      title: Text('Три в ряд', style: _T.radioTitle),
                      subtitle: Text(
                        'Тайтлы и фильмы в ряд, серии и время — снизу в ширину',
                        style: _T.radioSub,
                      ),
                      onChanged: (v) {
                        if (v != null) appState.setAdStatsMode(v);
                      },
                    ),
                  ],
                  if (!isAd)
                    _Dim(
                      dim: false,
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Padding(
                            padding: const EdgeInsets.fromLTRB(kP, 10, kP, 2),
                            child: Text(
                              'Режим аналитики',
                              style: GoogleFonts.plusJakartaSans(
                                fontWeight: FontWeight.w700,
                                fontSize: 14,
                              ),
                            ),
                          ),
                          RadioListTile<int>(
                            value: 0,
                            groupValue: appState.statsMode,
                            activeColor: appState.accent,
                            dense: true,
                            contentPadding: const EdgeInsets.symmetric(
                              horizontal: kP,
                            ),
                            title: Text('Серии + тома', style: _T.radioTitle),
                            onChanged: (v) {
                              if (v != null) appState.setStatsMode(v);
                            },
                          ),
                          RadioListTile<int>(
                            value: 1,
                            groupValue: appState.statsMode,
                            activeColor: appState.accent,
                            dense: true,
                            contentPadding: const EdgeInsets.symmetric(
                              horizontal: kP,
                            ),
                            title: Text('Серии + веб', style: _T.radioTitle),
                            onChanged: (v) {
                              if (v != null) appState.setStatsMode(v);
                            },
                          ),
                          if (appState.enableVN || appState.statsMode == 3)
                            RadioListTile<int>(
                              value: 3,
                              groupValue: appState.statsMode,
                              activeColor: appState.accent,
                              dense: true,
                              contentPadding: const EdgeInsets.symmetric(
                                horizontal: kP,
                              ),
                              title: Text(
                                'Серии + веб + VN',
                                style: _T.radioTitle,
                              ),
                              onChanged: (v) {
                                if (v != null) appState.setStatsMode(v);
                              },
                            ),
                          RadioListTile<int>(
                            value: 2,
                            groupValue: appState.statsMode,
                            activeColor: appState.accent,
                            dense: true,
                            contentPadding: const EdgeInsets.symmetric(
                              horizontal: kP,
                            ),
                            title: Text('Все метрики', style: _T.radioTitle),
                            subtitle: Text(
                              'Серии, веб, тома и визуальные новеллы',
                              style: _T.radioSub,
                            ),
                            onChanged: (v) {
                              if (v != null) appState.setStatsMode(v);
                            },
                          ),
                        ],
                      ),
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Широкие карточки метрик',
                      appState.stackedStats,
                      appState.stackedStats
                          ? 'Метрики в столбик, крупнее'
                          : 'Метрики в один ряд',
                      appState.toggleStackedStats,
                    ),
                  if (!isAd)
                    _SwitchRow(
                      'Главы веб-романов',
                      appState.showWebChapters,
                      appState.showWebChapters
                          ? 'Прогресс X/Y гл. в карточках'
                          : 'Прогресс глав скрыт',
                      appState.toggleShowWebChapters,
                    ),
                  _SwitchRow(
                    'Сортировка «Все» по статусу',
                    appState.sortByStatus,
                    appState.sortByStatus
                        ? 'Активные → пауза → завершено'
                        : 'Обычный порядок добавления',
                    appState.toggleSortByStatus,
                  ),
                  if (!isAd && appState.statsSections.contains('formatDetail'))
                    const _FormatDetailStylePicker(),
                ],
              ),
              if (!isAd) ...[
                const SizedBox(height: 12),
                Text(
                  'Разделы аналитики',
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w700,
                    fontSize: 14,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  'Включённые можно перетаскивать за ⠿, чтобы поменять порядок',
                  style: _T.rowSub,
                ),
                const SizedBox(height: kPs),
                if (enabledSections.isEmpty)
                  _CardGroup(
                    children: [
                      Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: kP,
                          vertical: 14,
                        ),
                        child: Text(
                          'Разделы не выбраны',
                          style: GoogleFonts.plusJakartaSans(
                            color: Colors.grey,
                            fontSize: 13,
                          ),
                        ),
                      ),
                    ],
                  )
                else
                  ClipRRect(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    child: ReorderableListView.builder(
                      shrinkWrap: true,
                      physics: const NeverScrollableScrollPhysics(),
                      buildDefaultDragHandles: false,
                      itemCount: enabledSections.length,
                      onReorder: (oldI, newI) {
                        if (newI > oldI) newI--;
                        // индексы относятся к видимому списку, а не ко всему
                        // statsSections — скрытые разделы сохраняем на месте.
                        final shown = List<String>.from(enabledSections);
                        shown.insert(newI, shown.removeAt(oldI));
                        final hidden = appState.statsSections.where(
                          (k) => !visibleSectionIds.contains(k),
                        );
                        appState.setStatsSections([...shown, ...hidden]);
                      },
                      itemBuilder: (ctx, i) {
                        final id = enabledSections[i];
                        return Material(
                          key: ValueKey(id),
                          color: Theme.of(context).cardColor,
                          child: Column(
                            children: [
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: kP,
                                  vertical: 2,
                                ),
                                child: Row(
                                  children: [
                                    Checkbox(
                                      value: true,
                                      activeColor: appState.accent,
                                      onChanged: (_) =>
                                          _toggleSection(id, false),
                                    ),
                                    Expanded(
                                      child: Text(
                                        AppState.statsSectionLabels[id] ?? id,
                                        style: GoogleFonts.plusJakartaSans(
                                          fontWeight: FontWeight.w600,
                                          fontSize: 14,
                                        ),
                                      ),
                                    ),
                                    ReorderableDragStartListener(
                                      index: i,
                                      child: const Padding(
                                        padding: EdgeInsets.all(8),
                                        child: Icon(
                                          Icons.drag_handle_rounded,
                                          color: Colors.grey,
                                          size: 20,
                                        ),
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                              if (i < enabledSections.length - 1)
                                Divider(
                                  height: 1,
                                  indent: kP,
                                  endIndent: kP,
                                  color: Theme.of(context).dividerColor,
                                ),
                            ],
                          ),
                        );
                      },
                    ),
                  ),
                if (disabledSections.isNotEmpty) ...[
                  const SizedBox(height: kPs),
                  _CardGroup(
                    children: disabledSections
                        .map(
                          (id) => Padding(
                            padding: const EdgeInsets.symmetric(
                              horizontal: kP,
                              vertical: 2,
                            ),
                            child: Row(
                              children: [
                                Checkbox(
                                  value: false,
                                  activeColor: appState.accent,
                                  onChanged: (_) => _toggleSection(id, true),
                                ),
                                Expanded(
                                  child: Text(
                                    AppState.statsSectionLabels[id] ?? id,
                                    style: GoogleFonts.plusJakartaSans(
                                      fontWeight: FontWeight.w600,
                                      fontSize: 14,
                                    ),
                                  ),
                                ),
                              ],
                            ),
                          ),
                        )
                        .toList(),
                  ),
                ],
              ],
              const SizedBox(height: kPl),
              const _SectionLabel('ПЕРСОНАЛИЗАЦИЯ'),
              _CardGroup(
                children: [
                  _ColorTile(
                    'Основной цвет (акцент)',
                    appState.accent,
                    () =>
                        _pickColor('Основной цвет', 'accent', appState.accent),
                  ),
                  _ColorTile(
                    'Статус: В планах',
                    appState.cPlanned,
                    () => _pickColor('В планах', 'planned', appState.cPlanned),
                  ),
                  _ColorTile(
                    'Статус: Читаю / Смотрю',
                    appState.cReading,
                    () => _pickColor('Читаю', 'reading', appState.cReading),
                  ),
                  _ColorTile(
                    'Статус: На паузе',
                    appState.cPaused,
                    () => _pickColor('На паузе', 'paused', appState.cPaused),
                  ),
                  _ColorTile(
                    'Статус: Завершено / Просмотрено',
                    appState.cCompleted,
                    () => _pickColor(
                      'Завершено',
                      'completed',
                      appState.cCompleted,
                    ),
                  ),
                  _ColorTile(
                    'Статус: Брошено',
                    appState.cDropped,
                    () => _pickColor('Брошено', 'dropped', appState.cDropped),
                  ),
                  _ColorTile(
                    'Тег «Серия»',
                    appState.tagSeries,
                    () => _pickColor(
                      'Тег «Серия»',
                      'tagSeries',
                      appState.tagSeries,
                    ),
                  ),
                  _ColorTile(
                    'Тег «Веб»',
                    appState.tagWeb,
                    () => _pickColor('Тег «Веб»', 'tagWeb', appState.tagWeb),
                  ),
                  _ColorTile(
                    'Тег «Сингл»',
                    appState.tagSingle,
                    () => _pickColor(
                      'Тег «Сингл»',
                      'tagSingle',
                      appState.tagSingle,
                    ),
                  ),
                  _ColorTile(
                    'Тег «LN+WN»',
                    appState.tagHybrid,
                    () => _pickColor(
                      'Тег «LN+WN»',
                      'tagHybrid',
                      appState.tagHybrid,
                    ),
                  ),
                  _ColorTile(
                    'Тег «Онг.»',
                    appState.tagOngoing,
                    () => _pickColor(
                      'Тег «Онг.»',
                      'tagOngoing',
                      appState.tagOngoing,
                    ),
                  ),
                  if (appState.enableVN)
                    _ColorTile(
                      'Тег «VN»',
                      appState.tagVN,
                      () => _pickColor('Тег «VN»', 'tagVN', appState.tagVN),
                    ),
                  if (appState.enableAudio)
                    _ColorTile(
                      'Тег «Аудио»',
                      appState.tagAudio,
                      () => _pickColor(
                        'Тег «Аудио»',
                        'tagAudio',
                        appState.tagAudio,
                      ),
                    ),
                  _ColorTile(
                    'Формат: Серии',
                    appState.formatSeries,
                    () => _pickColor(
                      'Формат: Серии',
                      'formatSeries',
                      appState.formatSeries,
                    ),
                  ),
                  _ColorTile(
                    'Формат: Веб-новеллы',
                    appState.formatWeb,
                    () => _pickColor(
                      'Формат: Веб-новеллы',
                      'formatWeb',
                      appState.formatWeb,
                    ),
                  ),
                  _ColorTile(
                    'Формат: Синглы',
                    appState.formatSingle,
                    () => _pickColor(
                      'Формат: Синглы',
                      'formatSingle',
                      appState.formatSingle,
                    ),
                  ),
                  _ColorTile(
                    'Формат: Без формата',
                    appState.formatOther,
                    () => _pickColor(
                      'Формат: Без формата',
                      'formatOther',
                      appState.formatOther,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              _ActionTile(
                Icons.restart_alt_rounded,
                appState.cDropped,
                'Сбросить цвета',
                'Вернуть стандартную палитру',
                _resetColorsTap,
              ),
              const SizedBox(height: kPl),
              const _SectionLabel('ДАННЫЕ'),
              _CardGroup(
                children: [
                  _ActionTile(
                    Icons.upload_file_rounded,
                    appState.cReading,
                    'Экспорт библиотеки',
                    'Тайтлы и экранизации в JSON-файл',
                    _export,
                  ),
                  _ActionTile(
                    Icons.download_for_offline_rounded,
                    appState.cPlanned,
                    'Импорт библиотеки',
                    'Загрузить тайтлы и экранизации из JSON',
                    _import,
                  ),
                  _ActionTile(
                    Icons.tune_rounded,
                    appState.cCompleted,
                    'Экспорт настроек',
                    'Все параметры и цвета в JSON-файл',
                    _exportSettings,
                  ),
                  _ActionTile(
                    Icons.settings_backup_restore_rounded,
                    appState.cPaused,
                    'Импорт настроек',
                    'Применить параметры из JSON-файла',
                    _importSettings,
                  ),
                ],
              ),
              const SizedBox(height: 10),
              _ActionTile(
                Icons.restart_alt_rounded,
                appState.cDropped,
                'Сбросить все настройки',
                'Параметры и цвета — по умолчанию, библиотека не меняется',
                _resetAllSettingsTap,
              ),
            ]),
          ),
        ),
      ),
    );
  }
}

class _HelpBlock extends StatelessWidget {
  final IconData icon;
  final Color color;
  final String title, text;
  const _HelpBlock({
    required this.icon,
    required this.color,
    required this.title,
    required this.text,
  });
  @override
  Widget build(BuildContext context) => Container(
    margin: const EdgeInsets.only(bottom: kPs),
    padding: const EdgeInsets.all(kP),
    decoration: BoxDecoration(
      color: color.withOpacity(0.07),
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      border: Border.all(color: color.withOpacity(0.18)),
    ),
    child: Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, color: color, size: 20),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: GoogleFonts.plusJakartaSans(
                  fontWeight: FontWeight.w700,
                  fontSize: 14,
                  color: color,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                text,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13,
                  color: Colors.grey,
                  height: 1.35,
                ),
              ),
            ],
          ),
        ),
      ],
    ),
  );
}

class _HeaderButtonsTile extends StatelessWidget {
  final bool adapt, share;
  final String title, subtitle;
  final IconData icon;
  const _HeaderButtonsTile({
    required this.adapt,
    required this.share,
    required this.title,
    required this.subtitle,
    required this.icon,
  });
  @override
  Widget build(BuildContext context) {
    final sel =
        appState.showAdaptModeButton == adapt &&
        appState.showShareButton == share;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: () => appState.setHeaderButtons(adapt: adapt, share: share),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Icon(icon, color: sel ? appState.accent : Colors.grey, size: 20),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _ModeTile extends StatelessWidget {
  final int value;
  final String title, subtitle;
  final IconData icon;
  const _ModeTile(this.value, this.title, this.subtitle, this.icon);
  @override
  Widget build(BuildContext context) {
    final sel = appState.libraryMode == value;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: () => appState.setLibraryMode(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Icon(icon, color: sel ? appState.accent : Colors.grey, size: 20),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _PlatformTile extends StatelessWidget {
  final int value;
  final String title, subtitle;
  final IconData icon;
  const _PlatformTile(this.value, this.title, this.subtitle, this.icon);
  @override
  Widget build(BuildContext context) {
    final sel = appState.uiPlatform == value;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: () => appState.setUiPlatform(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Icon(icon, color: sel ? appState.accent : Colors.grey, size: 20),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _CardStyleTile extends StatelessWidget {
  final int value;
  final String title, subtitle;
  const _CardStyleTile(this.value, this.title, this.subtitle);
  @override
  Widget build(BuildContext context) =>
      Opacity(opacity: 1.0, child: _tile(context));

  Widget _tile(BuildContext context) {
    final sel = appState.cardStyle == value;
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final line = isDark ? Colors.white24 : Colors.black26;
    final barColor = sel ? appState.accent : Colors.grey;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: () => appState.setCardStyle(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Container(
              width: 46,
              height: 38,
              padding: const EdgeInsets.all(5),
              decoration: BoxDecoration(
                color: isDark
                    ? Colors.white.withOpacity(0.05)
                    : Colors.black.withOpacity(0.04),
                borderRadius: BorderRadius.circular(_uiRadius(kRs)),
                border: Border.all(
                  color: sel ? appState.accent.withOpacity(0.6) : line,
                ),
              ),
              child: _CardStylePreview(value, barColor, line),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _CardStylePreview extends StatelessWidget {
  final int style;
  final Color bar, line;
  const _CardStylePreview(this.style, this.bar, this.line);

  Widget _ln(Color c, double w, double h) => Container(
    width: w,
    height: h,
    decoration: BoxDecoration(color: c, borderRadius: BorderRadius.circular(_uiRadius(2))),
  );

  @override
  Widget build(BuildContext context) {
    switch (style) {
      case 1:
        return Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: 11,
              height: 16,
              decoration: BoxDecoration(
                color: bar,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 20, 3),
                ],
              ),
            ),
          ],
        );
      case 2:
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              width: double.infinity,
              height: 10,
              decoration: BoxDecoration(
                color: bar.withOpacity(0.5),
                borderRadius: BorderRadius.circular(_uiRadius(3)),
              ),
              padding: const EdgeInsets.all(2),
              child: Align(
                alignment: Alignment.centerLeft,
                child: Container(
                  width: 8,
                  height: 6,
                  decoration: BoxDecoration(
                    color: bar,
                    borderRadius: BorderRadius.circular(_uiRadius(2)),
                  ),
                ),
              ),
            ),
            const SizedBox(height: 3),
            _ln(line, double.infinity, 4),
            const SizedBox(height: 3),
            _ln(line, 16, 3),
          ],
        );
      case 3:
        return Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _ln(bar, 14, 4),
            const SizedBox(height: 3),
            _ln(line, double.infinity, 4),
            const SizedBox(height: 4),
            Stack(
              children: [
                _ln(line.withOpacity(0.5), double.infinity, 3),
                FractionallySizedBox(
                  widthFactor: 0.6,
                  child: _ln(bar, double.infinity, 3),
                ),
              ],
            ),
          ],
        );
      case 4:
        return Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Row(
              children: [
                Container(
                  width: 6,
                  height: 6,
                  decoration: BoxDecoration(color: bar, shape: BoxShape.circle),
                ),
                const SizedBox(width: 5),
                Expanded(child: _ln(line, double.infinity, 4)),
              ],
            ),
            const SizedBox(height: 4),
            Padding(
              padding: const EdgeInsets.only(left: 11),
              child: Align(
                alignment: Alignment.centerLeft,
                child: _ln(line, 16, 3),
              ),
            ),
            const SizedBox(height: 4),
            Container(height: 1, color: line.withOpacity(0.5)),
          ],
        );
      case 5:
        return Row(
          children: [
            SizedBox(
              width: 17,
              height: 17,
              child: CircularProgressIndicator(
                value: 0.65,
                strokeWidth: 2.5,
                backgroundColor: line.withOpacity(0.5),
                valueColor: AlwaysStoppedAnimation(bar),
              ),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 14, 3),
                ],
              ),
            ),
          ],
        );
      case 6:
        return Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              width: 10,
              decoration: BoxDecoration(
                color: bar.withOpacity(0.5),
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 16, 3),
                ],
              ),
            ),
          ],
        );
      case 7:
        return Container(
          padding: const EdgeInsets.all(3),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(_uiRadius(3)),
            gradient: appState.notAiUi ? null : LinearGradient(
              colors: [bar.withOpacity(0.35), Colors.transparent],
            ),
          ),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _ln(line, double.infinity, 4),
              const SizedBox(height: 3),
              _ln(line, 14, 3),
              const SizedBox(height: 4),
              Stack(
                children: [
                  _ln(line.withOpacity(0.5), double.infinity, 3),
                  FractionallySizedBox(
                    widthFactor: 0.6,
                    child: _ln(bar, double.infinity, 3),
                  ),
                ],
              ),
            ],
          ),
        );
      case 8:
        return Row(
          children: [
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 12, 3),
                ],
              ),
            ),
            const SizedBox(width: 3),
            Container(width: 1, height: 22, color: line),
            const SizedBox(width: 3),
            Column(
              mainAxisAlignment: MainAxisAlignment.center,
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                _ln(bar, 9, 5),
                const SizedBox(height: 3),
                _ln(line, 9, 3),
              ],
            ),
          ],
        );
      case 9:
        return Row(
          children: [
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 14, 3),
                ],
              ),
            ),
            const SizedBox(width: 4),
            SizedBox(
              width: 17,
              height: 17,
              child: CircularProgressIndicator(
                value: 0.65,
                strokeWidth: 2.5,
                backgroundColor: line.withOpacity(0.5),
                valueColor: AlwaysStoppedAnimation(bar),
              ),
            ),
          ],
        );
      case 15:
        return Row(
          children: [
            Container(
              width: 3,
              height: 14,
              decoration: BoxDecoration(
                color: bar,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 4),
            Expanded(child: _ln(line, double.infinity, 4)),
            const SizedBox(width: 4),
            Container(
              width: 16,
              height: 14,
              decoration: BoxDecoration(
                color: bar.withOpacity(0.3),
                borderRadius: BorderRadius.circular(_uiRadius(3)),
              ),
            ),
          ],
        );
      case 16:
        return Column(
          children: [
            Expanded(
              child: Row(
                children: [
                  Expanded(child: _ln(line, double.infinity, 4)),
                  const SizedBox(width: 4),
                  _ln(bar, 12, 6),
                ],
              ),
            ),
            _ln(bar, double.infinity, 2),
          ],
        );
      case 12:
        return Row(
          children: [
            Container(
              width: 11,
              height: 17,
              decoration: BoxDecoration(
                color: bar.withOpacity(0.5),
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 4),
                  _ln(line, 14, 3),
                ],
              ),
            ),
          ],
        );
      case 13:
        return Row(
          children: [
            Container(
              width: 5,
              height: 5,
              decoration: BoxDecoration(color: bar, shape: BoxShape.circle),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 14, 3),
                  const SizedBox(height: 3),
                  _ln(bar, 22, 2),
                ],
              ),
            ),
          ],
        );
      case 14:
        return Column(
          mainAxisAlignment: MainAxisAlignment.center,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            _ln(line, double.infinity, 4),
            const SizedBox(height: 4),
            Row(
              children: [
                _ln(bar.withOpacity(0.7), 10, 5),
                const SizedBox(width: 3),
                _ln(line, 8, 5),
                const SizedBox(width: 3),
                _ln(line, 10, 3),
              ],
            ),
          ],
        );
      case 11:
        return Container(
          padding: const EdgeInsets.all(2),
          decoration: BoxDecoration(
            color: line.withOpacity(0.18),
            borderRadius: BorderRadius.circular(_uiRadius(3)),
          ),
          child: Row(
            children: [
              SizedBox(
                width: 16,
                height: 16,
                child: CircularProgressIndicator(
                  value: 0.65,
                  strokeWidth: 2.5,
                  backgroundColor: line.withOpacity(0.5),
                  valueColor: AlwaysStoppedAnimation(bar),
                ),
              ),
              const SizedBox(width: 4),
              Expanded(
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    _ln(line, double.infinity, 4),
                    const SizedBox(height: 3),
                    _ln(line, 12, 3),
                  ],
                ),
              ),
            ],
          ),
        );
      case 10:
        return Row(
          children: [
            SizedBox(
              width: 20,
              height: 20,
              child: Stack(
                alignment: Alignment.center,
                children: [
                  SizedBox.expand(
                    child: CircularProgressIndicator(
                      value: 0.65,
                      strokeWidth: 3,
                      backgroundColor: line.withOpacity(0.5),
                      valueColor: AlwaysStoppedAnimation(bar),
                    ),
                  ),
                  Container(
                    width: 11,
                    height: 11,
                    decoration: BoxDecoration(
                      color: bar.withOpacity(0.4),
                      shape: BoxShape.circle,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 4),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 14, 3),
                ],
              ),
            ),
          ],
        );
      case 17:
        return Row(
          children: [
            Container(
              width: 7,
              height: 20,
              decoration: BoxDecoration(
                color: bar,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 5),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 4),
                  _ln(line, 14, 3),
                ],
              ),
            ),
          ],
        );
      case 18:
        return Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            _ln(line, double.infinity, 4),
            const SizedBox(height: 5),
            Row(
              children: [
                for (var i = 0; i < 5; i++) ...[
                  if (i > 0) const SizedBox(width: 2),
                  Expanded(child: _ln(i < 3 ? bar : line, double.infinity, 4)),
                ],
              ],
            ),
          ],
        );
      case 19:
        return Container(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(_uiRadius(3)),
            gradient: appState.notAiUi ? null : LinearGradient(colors: [bar, bar.withOpacity(0.12)]),
          ),
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Padding(
                padding: const EdgeInsets.only(left: 6),
                child: _ln(line, 22, 4),
              ),
              const SizedBox(height: 4),
              Padding(
                padding: const EdgeInsets.only(left: 6),
                child: _ln(line, 14, 3),
              ),
            ],
          ),
        );
      case 20:
        return Row(
          children: [
            Container(
              width: 6,
              height: 6,
              decoration: BoxDecoration(color: bar, shape: BoxShape.circle),
            ),
            const SizedBox(width: 6),
            Expanded(
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 4),
                  _ln(line, 14, 3),
                ],
              ),
            ),
            const SizedBox(width: 6),
            _ln(bar, 10, 8),
          ],
        );
      case 21:
        return Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Row(
              children: [
                Expanded(child: _ln(line, double.infinity, 4)),
                const SizedBox(width: 6),
                _ln(bar, 10, 4),
              ],
            ),
            const SizedBox(height: 6),
            _ln(bar, double.infinity, 2),
          ],
        );
      default:
        return Row(
          children: [
            Container(
              width: 3,
              height: 20,
              decoration: BoxDecoration(
                color: bar,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 5),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _ln(line, double.infinity, 4),
                  const SizedBox(height: 3),
                  _ln(line, 22, 3),
                ],
              ),
            ),
          ],
        );
    }
  }
}

// ══════════════════════════════════════════════════════════
// ПОДЕЛИТЬСЯ — КАРТОЧКА АНАЛИТИКИ
// ══════════════════════════════════════════════════════════
/// Мягкий градиент вместо фона: для режима «Без фона».
LinearGradient _noBgGlow(Color c) => LinearGradient(
  begin: Alignment.topLeft,
  end: Alignment.bottomRight,
  colors: [c.withOpacity(0.22), c.withOpacity(0.0)],
);

/// Переключатель «Без фона» на экранах «Поделиться».
class _NoBgTile extends StatelessWidget {
  final bool value;
  final ValueChanged<bool> onChanged;
  const _NoBgTile({required this.value, required this.onChanged});
  @override
  Widget build(BuildContext context) => _CardGroup(
    children: [
      _SwitchRow(
        'Без фона',
        value,
        value
            ? 'PNG с прозрачным фоном и мягким градиентом'
            : 'Обычный фон карточки',
        onChanged,
      ),
    ],
  );
}

class ShareAnalyticsPage extends StatefulWidget {
  const ShareAnalyticsPage({super.key});
  @override
  State<ShareAnalyticsPage> createState() => _ShareAnalyticsState();
}

class _ShareAnalyticsState extends State<ShareAnalyticsPage> {
  final _key = GlobalKey();
  bool _saving = false;
  bool _noBg = false; // без фона: прозрачный PNG с мягким градиентом

  Future<void> _save() async {
    setState(() => _saving = true);
    try {
      final boundary =
          _key.currentContext!.findRenderObject() as RenderRepaintBoundary;
      const maxDimension = 4096.0;
      final boundarySize = boundary.size;
      final maxSide = boundarySize.width > boundarySize.height
          ? boundarySize.width
          : boundarySize.height;
      double pixelRatio = 3.0;
      if (maxSide * pixelRatio > maxDimension) {
        pixelRatio = (maxDimension / maxSide).clamp(1.0, 3.0);
      }
      final image = await boundary.toImage(pixelRatio: pixelRatio);
      final bd = await image.toByteData(format: ui.ImageByteFormat.png);
      if (bd == null) throw Exception('no bytes');
      await _exportPng(
        bd.buffer.asUint8List(),
        'readtracker_analytics${DateTime.now().millisecondsSinceEpoch}',
      );
      if (mounted)
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Row(
              children: [
                const Icon(
                  Icons.check_circle_rounded,
                  color: Colors.white,
                  size: 18,
                ),
                const SizedBox(width: 10),
                Text(
                  _savedMsg,
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
            backgroundColor: appState.accent,
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            ),
            margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
          ),
        );
    } catch (e) {
      if (mounted)
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Ошибка: $e'),
            backgroundColor: appState.cDropped,
          ),
        );
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final isAd = appState.libraryMode == 1;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Аналитика'),
      ),
      body: _Constrain(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(kPl),
            child: Column(
              children: [
                RepaintBoundary(
                  key: _key,
                  child: Container(
                    padding: const EdgeInsets.all(kPl),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(_uiRadius(kRl)),
                      gradient: appState.notAiUi ? null : (_noBg ? _noBgGlow(appState.accent)
                          : LinearGradient(
                              begin: Alignment.topLeft,
                              end: Alignment.bottomRight,
                              colors: isDark
                                  ? [
                                      const Color(0xFF1A1024),
                                      const Color(0xFF0F0A1A),
                                    ]
                                  : [
                                      const Color(0xFFFFF8EC),
                                      const Color(0xFFFFF0D0),
                                    ],
                            )),
                      border: Border.all(
                        color: isDark
                            ? Colors.white.withOpacity(0.06)
                            : Colors.black.withOpacity(0.06),
                      ),
                    ),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Container(
                              padding: const EdgeInsets.all(10),
                              decoration: BoxDecoration(
                                color: appState.accentDim,
                                borderRadius: BorderRadius.circular(_uiRadius(kR)),
                              
                                border: appState.notAiUi
                                    ? Border.all(
                                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                                        width: 0.7,
                                      )
                                    : null,
                                  ),
                              child: Icon(
                                isAd
                                    ? Icons.live_tv_rounded
                                    : Icons.auto_stories_rounded,
                                color: appState.accent,
                                size: 22,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'ReadTracker',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontSize: 17,
                                    fontWeight: FontWeight.w900,
                                    color: appState.accent,
                                  ),
                                ),
                                Text(
                                  isAd
                                      ? 'Моя статистика · Экранизации'
                                      : 'Моя статистика',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontSize: 12,
                                    color: Colors.grey,
                                  ),
                                ),
                              ],
                            ),
                          ],
                        ),
                        const SizedBox(height: kPl),
                        if (isAd) ...[
                          _ShareMetricRow(
                            Icons.live_tv_rounded,
                            appState.cCompleted,
                            'Просмотрено тайтлов',
                            appState.adCompleted.toString(),
                          ),
                          const SizedBox(height: 14),
                          _ShareMetricRow(
                            Icons.movie_rounded,
                            appState.cReading,
                            'Просмотрено серий',
                            fmtNum(appState.adEpisodes),
                          ),
                          if (appState.anyMovie) ...[
                            const SizedBox(height: 14),
                            _ShareMetricRow(
                              Icons.theaters_rounded,
                              appState.cDropped,
                              'Просмотрено фильмов',
                              fmtNum(appState.adMovies),
                            ),
                          ],
                          const SizedBox(height: 14),
                          _ShareMetricRow(
                            Icons.schedule_rounded,
                            appState.cPaused,
                            'Минут / часов просмотрено',
                            fmtDuration(appState.adMinutes),
                          ),
                          const SizedBox(height: 14),
                          _ShareMetricRow(
                            Icons.layers_rounded,
                            appState.cPlanned,
                            'Сезонов полностью',
                            fmtNum(appState.adSeasonsFull),
                          ),
                        ] else ...[
                          _ShareMetricRow(
                            Icons.emoji_events_rounded,
                            appState.cReading,
                            'Завершено серий',
                            appState.completedSeries.toString(),
                          ),
                          if (appState.showWebStats) ...[
                            const SizedBox(height: 14),
                            _ShareMetricRow(
                              Icons.language_rounded,
                              appState.cCompleted,
                              'Завершено веб-новелл',
                              appState.completedWeb.toString(),
                            ),
                          ],
                          if (appState.showVNStats && appState.anyVN) ...[
                            const SizedBox(height: 14),
                            _ShareMetricRow(
                              Icons.videogame_asset_rounded,
                              appState.cPaused,
                              'Завершено VN',
                              appState.completedVN.toString(),
                            ),
                            const SizedBox(height: 14),
                            _ShareMetricRow(
                              Icons.outlined_flag_rounded,
                              appState.cCompleted,
                              'Пройдено концовок',
                              fmtNum(appState.totalEndings),
                            ),
                          ],
                          if (appState.anyBooksCountVolumes) ...[
                            const SizedBox(height: 14),
                            _ShareMetricRow(
                              Icons.layers_rounded,
                              appState.cPlanned,
                              'Прочитано томов',
                              fmtNum(appState.totalVolumes),
                            ),
                          ],
                          const SizedBox(height: 14),
                          _ShareMetricRow(
                            Icons.text_fields_rounded,
                            appState.accent,
                            'Прочитано слов',
                            fmtNum(appState.totalWords),
                          ),
                        ],
                      ],
                    ),
                  ),
                ),
                _NoBgTile(
                  value: _noBg,
                  onChanged: (v) => setState(() => _noBg = v),
                ),
                const SizedBox(height: kPl),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    onPressed: _saving ? null : _save,
                    icon: _saving
                        ? const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(
                              strokeWidth: 2,
                              color: Colors.white,
                            ),
                          )
                        : const Icon(
                            Icons.download_rounded,
                            color: Colors.white,
                          ),
                    label: Text(
                      _saving
                          ? 'Сохраняем...'
                          : (_R.isWeb ? 'Скачать PNG' : 'Сохранить в галерею'),
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 15,
                        fontWeight: FontWeight.w700,
                        color: Colors.white,
                      ),
                    ),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: appState.accent,
                      padding: const EdgeInsets.symmetric(vertical: 15),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                      ),
                      elevation: 0,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ПОДЕЛИТЬСЯ — СПИСОК ТАЙТЛОВ В КАРТОЧКЕ
// ══════════════════════════════════════════════════════════
class ShareLibraryPage extends StatefulWidget {
  const ShareLibraryPage({super.key});
  @override
  State<ShareLibraryPage> createState() => _ShareLibraryState();
}

class _ShareLibraryState extends State<ShareLibraryPage> {
  final _key = GlobalKey();
  bool _saving = false;
  bool _noBg = false; // без фона: прозрачный PNG с мягким градиентом
  static const int _maxShareItems = 50;

  Future<void> _save() async {
    setState(() => _saving = true);
    try {
      final boundary =
          _key.currentContext!.findRenderObject() as RenderRepaintBoundary;
      const maxDimension = 4096.0;
      final boundarySize = boundary.size;
      final maxSide = boundarySize.width > boundarySize.height
          ? boundarySize.width
          : boundarySize.height;
      double pixelRatio = 3.0;
      if (maxSide * pixelRatio > maxDimension) {
        pixelRatio = (maxDimension / maxSide).clamp(1.0, 3.0);
      }
      final image = await boundary.toImage(pixelRatio: pixelRatio);
      final bd = await image.toByteData(format: ui.ImageByteFormat.png);
      if (bd == null) throw Exception('no bytes');
      await _exportPng(
        bd.buffer.asUint8List(),
        'readtracker_library${DateTime.now().millisecondsSinceEpoch}',
      );
      if (mounted)
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Row(
              children: [
                const Icon(
                  Icons.check_circle_rounded,
                  color: Colors.white,
                  size: 18,
                ),
                const SizedBox(width: 10),
                Text(
                  _savedMsg,
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
            backgroundColor: appState.cReading,
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            ),
            margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
          ),
        );
    } catch (e) {
      if (mounted)
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Ошибка: $e'),
            backgroundColor: appState.cDropped,
          ),
        );
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final isAd = appState.libraryMode == 1;
    final books = appState.books;
    final adapts = appState.adaptations;
    final count = isAd ? adapts.length : books.length;
    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Список тайтлов'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(kPl),
            child: Column(
              children: [
                RepaintBoundary(
                  key: _key,
                  child: Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(kPl),
                    decoration: BoxDecoration(
                      borderRadius: BorderRadius.circular(_uiRadius(kRl)),
                      gradient: appState.notAiUi ? null : (_noBg ? _noBgGlow(appState.accent)
                          : LinearGradient(
                              begin: Alignment.topLeft,
                              end: Alignment.bottomRight,
                              colors: isDark
                                  ? [
                                      const Color(0xFF0D1A14),
                                      const Color(0xFF061008),
                                    ]
                                  : [
                                      const Color(0xFFECFDF5),
                                      const Color(0xFFD1FAE5),
                                    ],
                            )),
                      border: Border.all(
                        color: isDark
                            ? Colors.white.withOpacity(0.06)
                            : Colors.black.withOpacity(0.06),
                      ),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Container(
                              padding: const EdgeInsets.all(10),
                              decoration: BoxDecoration(
                                color: appState.cReading.withOpacity(0.15),
                                borderRadius: BorderRadius.circular(_uiRadius(kR)),
                              
                                border: appState.notAiUi
                                    ? Border.all(
                                        color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                                        width: 0.7,
                                      )
                                    : null,
                                  ),
                              child: Icon(
                                isAd
                                    ? Icons.live_tv_rounded
                                    : Icons.format_list_bulleted_rounded,
                                color: appState.cReading,
                                size: 22,
                              ),
                            ),
                            const SizedBox(width: 12),
                            Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  'ReadTracker',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontSize: 17,
                                    fontWeight: FontWeight.w900,
                                    color: appState.cReading,
                                  ),
                                ),
                                Text(
                                  isAd
                                      ? 'Экранизаций: $count'
                                      : 'Тайтлов: $count',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontSize: 12,
                                    color: Colors.grey,
                                  ),
                                ),
                              ],
                            ),
                          ],
                        ),
                        const SizedBox(height: kP),
                        if (isAd) ...[
                          Padding(
                            padding: const EdgeInsets.only(bottom: 12),
                            child: Text(
                              'Просмотрено: ${appState.adCompleted} тайтлов   |   ${fmtNum(appState.adEpisodes)} серий${appState.anyMovie ? '   |   ${fmtMovies(appState.adMovies)}' : ''}   |   ${fmtDuration(appState.adMinutes)}',
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 12,
                                fontWeight: FontWeight.bold,
                                color: appState.cReading,
                              ),
                            ),
                          ),
                          ...(adapts.length > _maxShareItems
                                  ? adapts.sublist(0, _maxShareItems)
                                  : adapts)
                              .map((a) {
                                final sc = a.status.color;
                                return Padding(
                                  padding: const EdgeInsets.only(bottom: 9),
                                  child: Row(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Container(
                                        width: 3,
                                        height: 44,
                                        decoration: BoxDecoration(
                                          color: sc,
                                          borderRadius: BorderRadius.circular(_uiRadius(
                                            2,
                                          )),
                                        ),
                                      ),
                                      const SizedBox(width: 10),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment:
                                              CrossAxisAlignment.start,
                                          children: [
                                            Text(
                                              a.title,
                                              style:
                                                  GoogleFonts.plusJakartaSans(
                                                    fontSize: 13,
                                                    fontWeight: FontWeight.w700,
                                                  ),
                                              maxLines: 1,
                                              overflow: TextOverflow.ellipsis,
                                            ),
                                            const SizedBox(height: 2),
                                            Row(
                                              children: [
                                                Text(
                                                  a.status.labelAdapt,
                                                  style:
                                                      GoogleFonts.plusJakartaSans(
                                                        fontSize: 11,
                                                        color: sc,
                                                        fontWeight:
                                                            FontWeight.w600,
                                                      ),
                                                ),
                                                const Spacer(),
                                                Text(
                                                  a.isMovie
                                                      ? '${a.watchedMovies}/${a.totalMovies} фильм.'
                                                      : (a.totalEpisodes > 0
                                                            ? '${a.watchedEpisodes}/${a.totalEpisodes} сер.'
                                                            : '${a.watchedEpisodes} сер.'),
                                                  style:
                                                      GoogleFonts.plusJakartaSans(
                                                        fontSize: 11,
                                                        color: Colors.grey,
                                                      ),
                                                ),
                                                if (a.watchedMinutes > 0) ...[
                                                  const SizedBox(width: 6),
                                                  Text(
                                                    fmtDuration(
                                                      a.watchedMinutes,
                                                    ),
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 11,
                                                          color: Colors.grey,
                                                        ),
                                                  ),
                                                ],
                                              ],
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                  ),
                                );
                              }),
                          if (adapts.length > _maxShareItems)
                            Padding(
                              padding: const EdgeInsets.only(top: 2),
                              child: Text(
                                '...и ещё ${adapts.length - _maxShareItems} экранизаций не показаны на карточке',
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 11,
                                  color: Colors.grey,
                                  fontStyle: FontStyle.italic,
                                ),
                              ),
                            ),
                        ] else ...[
                          if (appState.showWebStats) ...[
                            Padding(
                              padding: const EdgeInsets.only(bottom: 12),
                              child: Text(
                                'Серий завершено: ${appState.completedSeries}   |   Веб завершено: ${appState.completedWeb}',
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 12,
                                  fontWeight: FontWeight.bold,
                                  color: appState.cReading,
                                ),
                              ),
                            ),
                          ],
                          ...(books.length > _maxShareItems
                                  ? books.sublist(0, _maxShareItems)
                                  : books)
                              .map((book) {
                                final sc = book.status.color;
                                final vl = book.volumeLabel();
                                final ratingStr = appState.enableRating
                                    ? book.getRatingDisplay(
                                        appState.ratingScale,
                                      )
                                    : '';
                                return Padding(
                                  padding: const EdgeInsets.only(bottom: 9),
                                  child: Row(
                                    crossAxisAlignment:
                                        CrossAxisAlignment.start,
                                    children: [
                                      Container(
                                        width: 3,
                                        height: 44,
                                        decoration: BoxDecoration(
                                          color: sc,
                                          borderRadius: BorderRadius.circular(_uiRadius(
                                            2,
                                          )),
                                        ),
                                      ),
                                      const SizedBox(width: 10),
                                      Expanded(
                                        child: Column(
                                          crossAxisAlignment:
                                              CrossAxisAlignment.start,
                                          children: [
                                            Row(
                                              children: [
                                                Expanded(
                                                  child: Text(
                                                    book.title,
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 13,
                                                          fontWeight:
                                                              FontWeight.w700,
                                                        ),
                                                    maxLines: 1,
                                                    overflow:
                                                        TextOverflow.ellipsis,
                                                  ),
                                                ),
                                                if (ratingStr.isNotEmpty) ...[
                                                  const SizedBox(width: 4),
                                                  Text(
                                                    ratingStr,
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 11,
                                                          color:
                                                              appState.accent,
                                                          fontWeight:
                                                              FontWeight.bold,
                                                        ),
                                                  ),
                                                ],
                                              ],
                                            ),
                                            const SizedBox(height: 2),
                                            Row(
                                              children: [
                                                Text(
                                                  book.status.label,
                                                  style:
                                                      GoogleFonts.plusJakartaSans(
                                                        fontSize: 11,
                                                        color: sc,
                                                        fontWeight:
                                                            FontWeight.w600,
                                                      ),
                                                ),
                                                const Spacer(),
                                                if (!book.isVN && !book.isAudio)
                                                  Text(
                                                    '${fmtNum(book.effectiveWords)} сл.',
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 11,
                                                          color: Colors.grey,
                                                        ),
                                                  ),
                                                if (book.isVN)
                                                  Text(
                                                    book.endingsLabel(),
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 11,
                                                          color: Colors.grey,
                                                        ),
                                                  ),
                                                if ((book.countVolumes ||
                                                        book.isHybridFormat) &&
                                                    vl.isNotEmpty) ...[
                                                  const SizedBox(width: 6),
                                                  Text(
                                                    vl,
                                                    style:
                                                        GoogleFonts.plusJakartaSans(
                                                          fontSize: 11,
                                                          color: Colors.grey,
                                                        ),
                                                  ),
                                                ],
                                              ],
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                  ),
                                );
                              }),
                          if (books.length > _maxShareItems)
                            Padding(
                              padding: const EdgeInsets.only(top: 2),
                              child: Text(
                                '...и ещё ${books.length - _maxShareItems} тайтлов не показаны на карточке',
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 11,
                                  color: Colors.grey,
                                  fontStyle: FontStyle.italic,
                                ),
                              ),
                            ),
                        ],
                      ],
                    ),
                  ),
                ),
                _NoBgTile(
                  value: _noBg,
                  onChanged: (v) => setState(() => _noBg = v),
                ),
                const SizedBox(height: kP),
                SizedBox(
                  width: double.infinity,
                  child: ElevatedButton.icon(
                    onPressed: _saving ? null : _save,
                    icon: _saving
                        ? const SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(
                              strokeWidth: 2,
                              color: Colors.white,
                            ),
                          )
                        : const Icon(
                            Icons.download_rounded,
                            color: Colors.white,
                          ),
                    label: Text(
                      _saving
                          ? 'Сохраняем...'
                          : (_R.isWeb ? 'Скачать PNG' : 'Сохранить в галерею'),
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 15,
                        fontWeight: FontWeight.w700,
                        color: Colors.white,
                      ),
                    ),
                    style: ElevatedButton.styleFrom(
                      backgroundColor: appState.cReading,
                      padding: const EdgeInsets.symmetric(vertical: 15),
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                      ),
                      elevation: 0,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ОТЗЫВЫ — ЖУРНАЛ ПО ТАЙТЛАМ
// ══════════════════════════════════════════════════════════
class _ReviewableTitle {
  final String id;
  final String title;
  final BookStatus status;
  final bool isAdapt, isMovie, isVN, isSeries, isWeb, isSingle, isHybrid;
  final List<Review> reviews;
  final String? dropReason;
  final String? coverUrl, localImagePath;
  final String meta;
  const _ReviewableTitle({
    required this.id,
    required this.title,
    required this.status,
    required this.isAdapt,
    required this.isMovie,
    required this.isVN,
    required this.isSeries,
    required this.isWeb,
    required this.isSingle,
    required this.isHybrid,
    required this.reviews,
    required this.dropReason,
    required this.coverUrl,
    required this.localImagePath,
    required this.meta,
  });
  bool get hasDrop => dropReason?.trim().isNotEmpty == true;
  int get latest =>
      reviews.fold(0, (m, r) => r.createdAt > m ? r.createdAt : m);
  Review? get lastReview {
    Review? res;
    for (final r in reviews) {
      if (res == null || r.createdAt > res.createdAt) res = r;
    }
    return res;
  }
}

Color _kindColor(String kind) => switch (kind) {
  'volume' => appState.cPlanned,
  'chapters' => appState.cReading,
  'season' => appState.cCompleted,
  'movie' => appState.tagSingle,
  _ => appState.accent,
};

IconData _kindIcon(String kind) => switch (kind) {
  'volume' => Icons.layers_rounded,
  'chapters' => Icons.format_list_numbered_rounded,
  'season' => Icons.live_tv_rounded,
  'movie' => Icons.theaters_rounded,
  _ => Icons.auto_stories_rounded,
};

class ReviewsPage extends StatefulWidget {
  const ReviewsPage({super.key});
  @override
  State<ReviewsPage> createState() => _ReviewsPageState();
}

class _ReviewsPageState extends State<ReviewsPage> {
  int _filter = 0; // 0 все · 1 тайтлы · 2 экранизации

  List<_ReviewableTitle> _titles() {
    final list = <_ReviewableTitle>[];
    if (_filter != 2) {
      for (final b in appState.books) {
        final hasDrop =
            b.status == BookStatus.dropped &&
            (b.dropReason?.trim().isNotEmpty ?? false);
        if (!b.showInReviews && b.reviews.isEmpty && !hasDrop) continue;
        final meta = [
          if (!b.isVN && !b.isAudio) '${fmtNum(b.effectiveWords)} сл.',
          if (b.isVN) b.endingsLabel(),
          if ((b.countVolumes || b.isHybridFormat) &&
              b.volumeLabel().isNotEmpty)
            b.volumeLabel(),
          if (b.isWeb || b.isHybridFormat) b.chapterLabel(),
        ].join(' · ');
        list.add(
          _ReviewableTitle(
            id: b.id,
            title: b.title,
            status: b.status,
            isAdapt: false,
            isMovie: false,
            isVN: b.isVN,
            isSeries: b.isSeries,
            isWeb: b.isWeb,
            isSingle: b.isSingle,
            isHybrid: b.isHybridFormat,
            reviews: b.reviews,
            dropReason: hasDrop ? b.dropReason : null,
            coverUrl: b.coverUrl,
            localImagePath: b.localImagePath,
            meta: meta,
          ),
        );
      }
    }
    if (_filter != 1) {
      for (final a in appState.adaptations) {
        final hasDrop =
            a.status == BookStatus.dropped &&
            (a.dropReason?.trim().isNotEmpty ?? false);
        if (!a.showInReviews && a.reviews.isEmpty && !hasDrop) continue;
        final meta = [
          a.isMovie ? fmtMovies(a.totalMovies) : fmtSeasons(a.seasons.length),
          a.isMovie
              ? '${a.watchedMovies}/${a.totalMovies} просмотрено'
              : (a.totalEpisodes > 0
                    ? '${a.watchedEpisodes}/${a.totalEpisodes} сер.'
                    : '${a.watchedEpisodes} сер.'),
          if (a.watchedMinutes > 0) fmtDuration(a.watchedMinutes),
        ].join(' · ');
        list.add(
          _ReviewableTitle(
            id: a.id,
            title: a.title,
            status: a.status,
            isAdapt: true,
            isMovie: a.isMovie,
            isVN: false,
            isSeries: false,
            isWeb: false,
            isSingle: false,
            isHybrid: false,
            reviews: a.reviews,
            dropReason: hasDrop ? a.dropReason : null,
            coverUrl: null,
            localImagePath: null,
            meta: meta,
          ),
        );
      }
    }
    list.sort((a, b) => b.latest.compareTo(a.latest));
    return list;
  }

  Widget _revRow(String label, String value) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 11),
    child: Row(
      children: [
        Text(label, style: _T.rowSub),
        const Spacer(),
        Text(
          value,
          style: GoogleFonts.plusJakartaSans(
            fontSize: 13,
            fontWeight: FontWeight.w700,
          ),
        ),
      ],
    ),
  );

  Widget _chip(int v, String label) => Expanded(
    child: GestureDetector(
      behavior: HitTestBehavior.opaque,
      onTap: () => setState(() => _filter = v),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(
            label,
            textAlign: TextAlign.center,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              fontWeight: _filter == v ? FontWeight.w800 : FontWeight.w500,
              color: _filter == v ? appState.accent : Colors.grey,
            ),
          ),
          const SizedBox(height: 6),
          Container(
            height: 2.2,
            decoration: BoxDecoration(
              color: _filter == v ? appState.accent : Colors.transparent,
              borderRadius: BorderRadius.circular(_uiRadius(2)),
            ),
          ),
        ],
      ),
    ),
  );

  Widget _initialAvatar(_ReviewableTitle t, Color sc) {
    final initial = t.title.trim().isNotEmpty
        ? t.title.trim()[0].toUpperCase()
        : '?';
    return Container(
      width: 44,
      height: 62,
      color: sc.withOpacity(0.15),
      alignment: Alignment.center,
      child: Text(
        initial,
        style: GoogleFonts.plusJakartaSans(
          fontSize: 20,
          fontWeight: FontWeight.w900,
          color: sc,
        ),
      ),
    );
  }

  Widget _titleCard(_ReviewableTitle t) {
    final sc = t.status.color;
    final last = t.lastReview;
    return InkWell(
      onTap: () => Navigator.push(
        context,
        _route(TitleReviewsPage(id: t.id, isAdapt: t.isAdapt)),
      ),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 11),
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    t.title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                    ),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                  const SizedBox(height: 3),
                  Text(
                    last != null
                        ? last.text
                        : (t.hasDrop ? t.dropReason!.trim() : t.meta),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: _T.rowSub,
                  ),
                ],
              ),
            ),
            const SizedBox(width: 10),
            Column(
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text(
                  t.isAdapt ? t.status.labelAdapt : t.status.label,
                  style: _T.statusMeta.copyWith(color: sc),
                ),
                const SizedBox(height: 3),
                Text('${t.reviews.length}', style: _T.newPercent),
              ],
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) {
      final titles = _titles();
      final reviewCount =
          appState.books.fold<int>(0, (s, b) => s + b.reviews.length) +
          appState.adaptations.fold<int>(0, (s, a) => s + a.reviews.length);
      final dropCount =
          appState.books
              .where(
                (b) =>
                    b.status == BookStatus.dropped &&
                    (b.dropReason?.trim().isNotEmpty ?? false),
              )
              .length +
          appState.adaptations
              .where(
                (a) =>
                    a.status == BookStatus.dropped &&
                    (a.dropReason?.trim().isNotEmpty ?? false),
              )
              .length;
      return Scaffold(
        appBar: AppBar(
          leading: _bkLeading(context),
          title: const Text('Отзывы'),
        ),
        body: _ScrollArea(
          child: _Constrain(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
              children: [
                if (appState.showReviewsHeader) ...[
                  _CardGroup(
                    children: [
                      _revRow('Отзывов', '$reviewCount'),
                      _revRow('Причин дропа', '$dropCount'),
                      _revRow('Тайтлов', '${titles.length}'),
                    ],
                  ),
                  const SizedBox(height: kP),
                ],
                Row(
                  children: [
                    _chip(0, 'Все'),
                    const SizedBox(width: 8),
                    _chip(1, 'Тайтлы'),
                    const SizedBox(width: 8),
                    _chip(2, 'Экранизации'),
                  ],
                ),
                const SizedBox(height: kP),
                if (titles.isEmpty)
                  const _EmptyReviews()
                else
                  _CardGroup(children: titles.map(_titleCard).toList()),
              ],
            ),
          ),
        ),
      );
    },
  );
}

class _EmptyReviews extends StatelessWidget {
  const _EmptyReviews();
  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(top: 70),
    child: Center(
      child: Column(
        children: [
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: appState.accentDim,
              shape: BoxShape.circle,
            ),
            child: Icon(
              Icons.rate_review_rounded,
              size: 40,
              color: appState.accent,
            ),
          ),
          const SizedBox(height: 16),
          Text(
            'Отзывов пока нет',
            style: GoogleFonts.plusJakartaSans(
              fontSize: 17,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 6),
          Text(
            'Включите «Показывать в отзывах» в редакторе тайтла,\nзатем откройте тайтл здесь и нажмите «Добавить отзыв»',
            textAlign: TextAlign.center,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              color: Colors.grey,
            ),
          ),
        ],
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// ОТЗЫВЫ — ЭКРАН ОДНОГО ТАЙТЛА
// ══════════════════════════════════════════════════════════
class TitleReviewsPage extends StatelessWidget {
  final String id;
  final bool isAdapt;
  const TitleReviewsPage({super.key, required this.id, required this.isAdapt});

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) {
      if (isAdapt) {
        final i = appState.adaptations.indexWhere((a) => a.id == id);
        if (i == -1) return const _GonePage();
        return _build(context, adaptation: appState.adaptations[i]);
      }
      final i = appState.books.indexWhere((b) => b.id == id);
      if (i == -1) return const _GonePage();
      return _build(context, book: appState.books[i]);
    },
  );

  Widget _miniStat(
    BuildContext context,
    IconData icon,
    Color color,
    String value,
    String label,
  ) => Container(
    padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 10),
    decoration: BoxDecoration(
      color: Theme.of(context).cardColor,
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      border: Border.all(color: color.withOpacity(0.22)),
    ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(icon, size: 15, color: color),
        const SizedBox(height: 6),
        FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerLeft,
          child: Text(
            value,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 14,
              fontWeight: FontWeight.w800,
            ),
          ),
        ),
        Text(label, style: _T.minimalMeta),
      ],
    ),
  );

  Widget _reviewCard(
    BuildContext context,
    Review r, {
    required VoidCallback onDelete,
  }) {
    final kc = _kindColor(r.kind);
    return Container(
      margin: const EdgeInsets.only(bottom: 10),
      padding: const EdgeInsets.fromLTRB(14, 12, 6, 12),
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border(left: BorderSide(color: kc.withOpacity(0.6), width: 3)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(7),
                decoration: BoxDecoration(
                  color: kc.withOpacity(0.13),
                  borderRadius: BorderRadius.circular(_uiRadius(8)),
                ),
                child: Icon(_kindIcon(r.kind), size: 14, color: kc),
              ),
              const SizedBox(width: 8),
              Text(
                r.label,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13,
                  fontWeight: FontWeight.w800,
                  color: kc,
                ),
              ),
              const Spacer(),
              Text(fmtReviewDate(r.createdAt), style: _T.minimalMeta),
              GestureDetector(
                onTap: onDelete,
                child: Padding(
                  padding: const EdgeInsets.all(8),
                  child: Icon(
                    Icons.delete_outline_rounded,
                    size: 17,
                    color: appState.cDropped.withOpacity(0.8),
                  ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 9),
          Padding(
            padding: const EdgeInsets.only(right: 10),
            child: Text(
              r.text,
              style: GoogleFonts.plusJakartaSans(fontSize: 14, height: 1.45),
            ),
          ),
        ],
      ),
    );
  }

  Widget _simpleRow(
    BuildContext context,
    IconData icon,
    String label,
    String value,
  ) => Padding(
    padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 11),
    child: Row(
      children: [
        Icon(icon, size: 16, color: Colors.grey),
        const SizedBox(width: 10),
        Text(label, style: _T.rowSub),
        const SizedBox(width: 10),
        Expanded(
          child: Text(
            value,
            textAlign: TextAlign.right,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 13,
              fontWeight: FontWeight.w600,
            ),
          ),
        ),
      ],
    ),
  );

  Widget _simpleReviewRow(
    BuildContext context,
    Review r, {
    required VoidCallback onDelete,
  }) {
    final kc = _kindColor(r.kind);
    return Padding(
      padding: const EdgeInsets.fromLTRB(kP, 11, 4, 11),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Text(
                      r.label,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 12,
                        fontWeight: FontWeight.w800,
                        color: kc,
                      ),
                    ),
                    const Spacer(),
                    Text(fmtReviewDate(r.createdAt), style: _T.minimalMeta),
                  ],
                ),
                const SizedBox(height: 4),
                Text(
                  r.text,
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 13.5,
                    height: 1.4,
                  ),
                ),
              ],
            ),
          ),
          GestureDetector(
            onTap: onDelete,
            child: Padding(
              padding: const EdgeInsets.all(6),
              child: Icon(
                Icons.delete_outline_rounded,
                size: 17,
                color: appState.cDropped.withOpacity(0.8),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _bigInitial(String title, Color sc) {
    final initial = title.trim().isNotEmpty
        ? title.trim()[0].toUpperCase()
        : '?';
    return Container(
      width: 66,
      height: 92,
      color: sc.withOpacity(0.15),
      alignment: Alignment.center,
      child: Text(
        initial,
        style: GoogleFonts.plusJakartaSans(
          fontSize: 26,
          fontWeight: FontWeight.w900,
          color: sc,
        ),
      ),
    );
  }

  Widget _build(BuildContext context, {Book? book, Adaptation? adaptation}) {
    final String title;
    final BookStatus status;
    final int? rating;
    final List<Review> rawReviews;
    final String? rawDrop;
    final String meta;
    final List<String> kinds;
    final Widget coverW;
    if (adaptation != null) {
      title = adaptation.title;
      status = adaptation.status;
      rating = adaptation.rating;
      rawReviews = adaptation.reviews;
      rawDrop = adaptation.dropReason;
      meta = [
        adaptation.isMovie
            ? fmtMovies(adaptation.totalMovies)
            : fmtSeasons(adaptation.seasons.length),
        adaptation.isMovie
            ? '${adaptation.watchedMovies}/${adaptation.totalMovies} просмотрено'
            : (adaptation.totalEpisodes > 0
                  ? '${adaptation.watchedEpisodes}/${adaptation.totalEpisodes} сер.'
                  : '${adaptation.watchedEpisodes} сер.'),
        if (adaptation.watchedMinutes > 0)
          fmtDuration(adaptation.watchedMinutes),
      ].join(' · ');
      kinds = [adaptation.isMovie ? 'movie' : 'season', 'overall'];
      coverW = _bigInitial(title, status.color);
    } else {
      final b = book!;
      title = b.title;
      status = b.status;
      rating = b.rating;
      rawReviews = b.reviews;
      rawDrop = b.dropReason;
      meta = [
        if (!b.isVN && !b.isAudio) '${fmtNum(b.effectiveWords)} сл.',
        if (b.isVN) b.endingsLabel(),
        if ((b.countVolumes || b.isHybridFormat) && b.volumeLabel().isNotEmpty)
          b.volumeLabel(),
        if (b.isWeb || b.isHybridFormat) b.chapterLabel(),
      ].join(' · ');
      kinds = [
        if (b.isHybridFormat) ...[
          'volume',
          'chapters',
        ] else if (b.isWeb)
          'chapters'
        else if (b.isSeries)
          'volume',
        'overall',
      ];
      if (b.localImagePath?.isNotEmpty == true) {
        coverW = Image.file(
          File(b.localImagePath!),
          width: 66,
          height: 92,
          fit: BoxFit.cover,
        );
      } else if (b.coverUrl?.isNotEmpty == true) {
        coverW = CachedNetworkImage(
          imageUrl: b.coverUrl!,
          width: 66,
          height: 92,
          fit: BoxFit.cover,
          memCacheWidth: 132,
          placeholder: (_, __) => Container(
            width: 66,
            height: 92,
            color: b.status.color.withOpacity(0.15),
          ),
          errorWidget: (_, __, ___) => _bigInitial(title, b.status.color),
        );
      } else {
        coverW = _bigInitial(title, b.status.color);
      }
    }
    final sc = status.color;
    final reviews = rawReviews.toList()
      ..sort((a, b) {
        final ao = a.kind == 'overall' ? 0 : 1;
        final bo = b.kind == 'overall' ? 0 : 1;
        if (ao != bo) return ao - bo;
        final af = a.from ?? 0, bf = b.from ?? 0;
        if (af != bf) return af - bf;
        return a.createdAt.compareTo(b.createdAt);
      });
    final dropReason = rawDrop?.trim();
    final hasDrop =
        status == BookStatus.dropped && (dropReason?.isNotEmpty ?? false);
    final ratingStr = appState.enableRating && rating != null
        ? (appState.ratingScale == 5
              ? '${(rating / 2).round()}/5 ★'
              : '$rating/10 ★')
        : '';

    void onAddReview(Review r) {
      if (adaptation != null) {
        adaptation.reviews.add(r);
        appState.updateAdaptation(adaptation);
      } else {
        book!.reviews.add(r);
        appState.updateBook(book!);
      }
    }

    Future<void> onDeleteReview(Review r) async {
      final ok = await _confirm(
        context,
        title: 'Удалить отзыв?',
        message: '«${r.label}» будет удалён безвозвратно.',
      );
      if (!ok) return;
      if (adaptation != null) {
        adaptation.reviews.removeWhere((e) => e.id == r.id);
        appState.updateAdaptation(adaptation);
      } else {
        book!.reviews.removeWhere((e) => e.id == r.id);
        appState.updateBook(book!);
      }
    }

    {
      final statusLabel = isAdapt ? status.labelAdapt : status.label;
      return Scaffold(
        appBar: AppBar(
          leading: _bkLeading(context),
          title: const Text('Отзывы'),
          actions: [
            IconButton(
              tooltip: 'Добавить отзыв',
              icon: Icon(Icons.add_rounded, color: appState.accent),
              onPressed: () => _addReviewSheet(context, kinds, onAddReview),
            ),
          ],
        ),
        body: _ScrollArea(
          child: _Constrain(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(kP, kP, kP, 30),
              children: [
                Text(
                  title,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 18,
                    fontWeight: FontWeight.w800,
                    letterSpacing: -0.3,
                  ),
                ),
                const SizedBox(height: 4),
                Text(meta, style: _T.meta),
                const SizedBox(height: kP),
                _CardGroup(
                  children: [
                    _simpleRow(
                      context,
                      Icons.flag_rounded,
                      'Статус',
                      statusLabel,
                    ),
                    if (ratingStr.isNotEmpty)
                      _simpleRow(
                        context,
                        Icons.star_rounded,
                        'Оценка',
                        ratingStr,
                      ),
                    _simpleRow(
                      context,
                      Icons.chat_bubble_outline_rounded,
                      'Отзывов',
                      '${reviews.length}',
                    ),
                    _simpleRow(
                      context,
                      Icons.schedule_rounded,
                      'Последний',
                      reviews.isNotEmpty
                          ? fmtReviewDate(reviews.last.createdAt)
                          : '—',
                    ),
                    if (hasDrop)
                      _simpleRow(
                        context,
                        Icons.heart_broken,
                        'Дроп',
                        dropReason!,
                      ),
                  ],
                ),
                const SizedBox(height: kPl),
                const _SectionLabel('ОТЗЫВЫ'),
                if (reviews.isEmpty)
                  Padding(
                    padding: const EdgeInsets.symmetric(vertical: 20),
                    child: Text('Пока нет отзывов', style: _T.rowSub),
                  )
                else
                  _CardGroup(
                    children: [
                      for (final r in reviews.reversed)
                        _simpleReviewRow(
                          context,
                          r,
                          onDelete: () => onDeleteReview(r),
                        ),
                    ],
                  ),
              ],
            ),
          ),
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: const Text('Отзывы тайтла'),
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 30),
            children: [
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(kP),
                decoration: BoxDecoration(
                  gradient: appState.notAiUi ? null : LinearGradient(
                    begin: Alignment.topLeft,
                    end: Alignment.bottomRight,
                    colors: [
                      sc.withOpacity(0.20),
                      sc.withOpacity(0.06),
                      sc.withOpacity(0.0),
                    ],
                  ),
                  borderRadius: BorderRadius.circular(_uiRadius(kRl)),
                  border: Border.all(color: sc.withOpacity(0.28)),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        if (appState.showReviewCovers) ...[
                          Container(
                            decoration: BoxDecoration(
                              borderRadius: BorderRadius.circular(_uiRadius(10)),
                              boxShadow: appState.notAiUi ? null : [
                                _notAiBoxShadow(
                                  color: sc.withOpacity(0.35),
                                  blurRadius: 14,
                                  offset: const Offset(0, 5),
                                ),
                              ],
                            ),
                            child: ClipRRect(
                              borderRadius: BorderRadius.circular(_uiRadius(10)),
                              child: coverW,
                            ),
                          ),
                          const SizedBox(width: 14),
                        ],
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Container(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 8,
                                  vertical: 4,
                                ),
                                decoration: BoxDecoration(
                                  color: sc.withOpacity(0.14),
                                  borderRadius: BorderRadius.circular(_uiRadius(6)),
                                ),
                                child: Row(
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    Container(
                                      width: 6,
                                      height: 6,
                                      decoration: BoxDecoration(
                                        color: sc,
                                        shape: BoxShape.circle,
                                      ),
                                    ),
                                    const SizedBox(width: 5),
                                    Text(
                                      isAdapt
                                          ? status.labelAdapt
                                          : status.label,
                                      style: _T.statusMeta.copyWith(color: sc),
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(height: 8),
                              Text(
                                title,
                                maxLines: 3,
                                overflow: TextOverflow.ellipsis,
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: 19,
                                  fontWeight: FontWeight.w900,
                                  letterSpacing: -0.3,
                                  height: 1.2,
                                ),
                              ),
                              const SizedBox(height: 8),
                              Wrap(
                                spacing: 5,
                                runSpacing: 4,
                                children: [
                                  if (!isAdapt && book!.isVN)
                                    _Badge('VN', appState.tagVN),
                                  if (!isAdapt && book!.isAudio)
                                    _Badge('Аудио', appState.tagAudio),
                                  if (!isAdapt && book!.isHybridFormat)
                                    _Badge('LN+WN', appState.tagHybrid),
                                  if (!isAdapt &&
                                      book!.isSeries &&
                                      !book.isHybridFormat)
                                    _Badge('Серия', appState.tagSeries),
                                  if (!isAdapt &&
                                      book!.isWeb &&
                                      !book.isHybridFormat)
                                    _Badge('Веб', appState.tagWeb),
                                  if (!isAdapt && book!.isSingle)
                                    _Badge('Сингл', appState.tagSingle),
                                  if (isAdapt)
                                    _Badge(
                                      adaptation!.isMovie ? 'Фильм' : 'Сериал',
                                      adaptation.isMovie
                                          ? appState.tagSingle
                                          : appState.tagSeries,
                                    ),
                                  if (ratingStr.isNotEmpty)
                                    Container(
                                      padding: const EdgeInsets.symmetric(
                                        horizontal: 6,
                                        vertical: 2,
                                      ),
                                      decoration: BoxDecoration(
                                        color: appState.accent.withOpacity(
                                          0.12,
                                        ),
                                        borderRadius: BorderRadius.circular(_uiRadius(5)),
                                      ),
                                      child: Text(
                                        ratingStr,
                                        style: _T.ratingBadge.copyWith(
                                          color: appState.accent,
                                        ),
                                      ),
                                    ),
                                ],
                              ),
                              const SizedBox(height: 6),
                              Text(meta, style: _T.meta),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 14),
                    Row(
                      children: [
                        Expanded(
                          child: _miniStat(
                            context,
                            Icons.rate_review_rounded,
                            appState.accent,
                            '${reviews.length}',
                            pluralRu(
                              reviews.length,
                              'отзыв',
                              'отзыва',
                              'отзывов',
                            ),
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: _miniStat(
                            context,
                            Icons.schedule_rounded,
                            sc,
                            reviews.isNotEmpty
                                ? fmtReviewDate(reviews.first.createdAt)
                                : '—',
                            'последний',
                          ),
                        ),
                        if (hasDrop) ...[
                          const SizedBox(width: 8),
                          Expanded(
                            child: _miniStat(
                              context,
                              Icons.heart_broken,
                              appState.cDropped,
                              'Дроп',
                              'статус',
                            ),
                          ),
                        ],
                      ],
                    ),
                  ],
                ),
              ),
              if (hasDrop)
                Container(
                  width: double.infinity,
                  margin: const EdgeInsets.only(top: kP),
                  padding: const EdgeInsets.all(kP),
                  decoration: BoxDecoration(
                    color: appState.cDropped.withOpacity(0.08),
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    border: Border.all(
                      color: appState.cDropped.withOpacity(0.25),
                    ),
                  ),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Icon(
                        Icons.heart_broken,
                        color: appState.cDropped,
                        size: 18,
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'ПОЧЕМУ БРОШЕНО',
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 11,
                                fontWeight: FontWeight.w800,
                                color: appState.cDropped,
                                letterSpacing: 0.5,
                              ),
                            ),
                            const SizedBox(height: 5),
                            Text(
                              dropReason!,
                              style: GoogleFonts.plusJakartaSans(
                                fontSize: 14,
                                height: 1.4,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              const SizedBox(height: kPl),
              const _SectionLabel('ОТЗЫВЫ'),
              if (reviews.isEmpty)
                Container(
                  margin: const EdgeInsets.only(bottom: 10),
                  padding: const EdgeInsets.symmetric(vertical: 26),
                  decoration: BoxDecoration(
                    color: Theme.of(context).cardColor,
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    border: Border.all(color: Theme.of(context).dividerColor),
                  ),
                  child: Column(
                    children: [
                      Icon(
                        Icons.chat_bubble_outline_rounded,
                        size: 30,
                        color: Colors.grey.withOpacity(0.6),
                      ),
                      const SizedBox(height: 10),
                      Text(
                        'Пока нет отзывов',
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 14,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Text(
                        'Поделитесь впечатлением — по тому, главам или в целом',
                        style: GoogleFonts.plusJakartaSans(
                          fontSize: 12,
                          color: Colors.grey,
                        ),
                      ),
                    ],
                  ),
                )
              else
                ...reviews.map(
                  (r) => _reviewCard(
                    context,
                    r,
                    onDelete: () => onDeleteReview(r),
                  ),
                ),
              const SizedBox(height: 6),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  onPressed: () => _addReviewSheet(context, kinds, onAddReview),
                  icon: const Icon(Icons.add_rounded, size: 18),
                  label: Text(
                    'Добавить отзыв',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 15,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    foregroundColor: Colors.white,
                    elevation: 0,
                    padding: const EdgeInsets.symmetric(vertical: 14),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _GonePage extends StatelessWidget {
  const _GonePage();
  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(leading: _bkLeading(context), title: const Text('Отзывы')),
    body: Center(
      child: Column(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(
            Icons.search_off_rounded,
            size: 40,
            color: Colors.grey.withOpacity(0.6),
          ),
          const SizedBox(height: 12),
          Text(
            'Тайтл был удалён',
            style: GoogleFonts.plusJakartaSans(
              fontSize: 15,
              fontWeight: FontWeight.w700,
              color: Colors.grey,
            ),
          ),
        ],
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// ТИР-ЛИСТ — ЭКРАН
// ══════════════════════════════════════════════════════════
class TierListPage extends StatefulWidget {
  const TierListPage({super.key});
  @override
  State<TierListPage> createState() => _TierListPageState();
}

class _TierListPageState extends State<TierListPage> {
  final _picker = ImagePicker();
  final _boardKey = GlobalKey();
  bool _saving = false;
  bool _plainExport = false;

  bool get _independent => appState.tierIndependent;
  bool get _isAdapt => appState.libraryMode == 1;
  List<TierRow> get _rows => appState.activeTierRows;

  @override
  void initState() {
    super.initState();
    var changed = false;
    if (appState.tierBooks.isEmpty) {
      appState.tierBooks = buildTierPreset(TierPreset.classic);
      changed = true;
    }
    if (appState.tierAdapt.isEmpty) {
      appState.tierAdapt = buildTierPreset(TierPreset.classic);
      changed = true;
    }
    if (appState.tierStandalone.isEmpty) {
      appState.tierStandalone = buildTierPreset(TierPreset.classic);
      changed = true;
    }
    if (changed) appState.saveTierRows();
  }

  TierItem _buildLibItem(
    String id,
    String title,
    String? bookUrl,
    String? bookPath,
    int color,
  ) {
    final ov = appState.tierCovers[id];
    final ovUrl = ov?['u'] as String?;
    final ovPath = ov?['p'] as String?;
    final hasOverride =
        (ovUrl != null && ovUrl.isNotEmpty) ||
        (ovPath != null && ovPath.isNotEmpty);
    return TierItem(
      id: 'lib$id',
      sourceId: id,
      title: title,
      coverUrl: hasOverride ? ovUrl : null,
      localImagePath: hasOverride ? ovPath : null,
      placeholderColor: color,
    );
  }

  List<TierItem> get _pool {
    if (_independent) return appState.tierStandalonePool;
    final placed = <String>{};
    for (final r in _rows) {
      for (final it in r.items) {
        if (it.sourceId != null) placed.add(it.sourceId!);
      }
    }
    if (_isAdapt) {
      return [
        for (final a in appState.adaptations)
          if (!placed.contains(a.id))
            _buildLibItem(a.id, a.title, null, null, a.status.color.value),
      ];
    }
    return [
      for (final b in appState.books)
        if (!placed.contains(b.id))
          _buildLibItem(
            b.id,
            b.title,
            b.coverUrl,
            b.localImagePath,
            b.coverColor.value,
          ),
    ];
  }

  ({String? url, String? path, int color}) _coverOf(TierItem it) {
    if (it.localImagePath != null && it.localImagePath!.isNotEmpty) {
      return (url: null, path: it.localImagePath, color: it.placeholderColor);
    }
    if (it.coverUrl != null && it.coverUrl!.isNotEmpty) {
      return (url: it.coverUrl, path: null, color: it.placeholderColor);
    }
    if (!_independent && it.sourceId != null) {
      for (final b in appState.books) {
        if (b.id == it.sourceId) {
          return (
            url: b.coverUrl,
            path: b.localImagePath,
            color: b.coverColor.value,
          );
        }
      }
      for (final a in appState.adaptations) {
        if (a.id == it.sourceId)
          return (url: null, path: null, color: a.status.color.value);
      }
    }
    return (url: null, path: null, color: it.placeholderColor);
  }

  bool _hasOverride(TierItem it) =>
      (it.coverUrl != null && it.coverUrl!.isNotEmpty) ||
      (it.localImagePath != null && it.localImagePath!.isNotEmpty);

  void _applyCoverToItem(TierItem item, {String? url, String? path}) {
    item.coverUrl = url;
    item.localImagePath = path;
    if (!_independent && item.sourceId != null) {
      if ((url == null || url.isEmpty) && (path == null || path.isEmpty)) {
        appState.clearTierCover(item.sourceId!);
      } else {
        appState.setTierCover(item.sourceId!, url: url, path: path);
      }
    }
    setState(() {});
    appState.saveTierRows();
  }

  void _moveItem(TierItem item, {TierRow? toRow, TierItem? before}) {
    for (final r in _rows) {
      r.items.removeWhere((e) => e.id == item.id);
    }
    if (_independent)
      appState.tierStandalonePool.removeWhere((e) => e.id == item.id);
    if (toRow == null) {
      if (_independent) appState.tierStandalonePool.add(item);
    } else if (before != null) {
      final idx = toRow.items.indexWhere((e) => e.id == before.id);
      idx >= 0 ? toRow.items.insert(idx, item) : toRow.items.add(item);
    } else {
      toRow.items.add(item);
    }
    setState(() {});
    appState.saveTierRows();
  }

  void _deleteRow(TierRow row) {
    if (_independent) appState.tierStandalonePool.addAll(row.items);
    _rows.removeWhere((r) => r.id == row.id);
    setState(() {});
    appState.saveTierRows();
  }

  void _deleteItem(TierItem item) {
    for (final r in _rows) {
      r.items.removeWhere((e) => e.id == item.id);
    }
    appState.tierStandalonePool.removeWhere((e) => e.id == item.id);
    setState(() {});
    appState.saveTierRows();
  }

  Future<void> _applyPreset(TierPreset p) async {
    if (_rows.any((r) => r.items.isNotEmpty)) {
      final ok = await _confirm(
        context,
        title: 'Заменить ряды пресетом?',
        message: 'Текущие ряды будут заменены. Тайтлы вернутся в список снизу.',
        confirm: 'Заменить',
      );
      if (!ok) return;
    }
    if (_independent) {
      for (final r in _rows) {
        appState.tierStandalonePool.addAll(r.items);
      }
    }
    appState.setTierRows(buildTierPreset(p));
    setState(() {});
  }

  void _rowSheet(TierRow? row) {
    final labelCtrl = TextEditingController(text: row?.label ?? '');
    final hexCtrl = TextEditingController();
    final hexTextCtrl = TextEditingController();
    Color sel = row != null ? Color(row.colorValue) : const Color(0xFF60A5FA);
    Color textSel = row != null
        ? Color(row.labelColorValue)
        : const Color(0xFFFFFFFF);
    const cellPalette = _tierRainbow;
    const textPalette = [
      0xFFFFFFFF,
      0xFF000000,
      0xFFFF453A,
      0xFFFF9F0A,
      0xFFFFD60A,
      0xFF32D74B,
      0xFF0A84FF,
      0xFF8E8E93,
    ];
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      isScrollControlled: true,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheet) {
          void applyHexText() {
            var s = hexTextCtrl.text.trim().toUpperCase().replaceFirst('#', '');
            if (s.length == 6) s = 'FF$s';
            final v = int.tryParse(s, radix: 16);
            if (v == null || s.length != 8) {
              ScaffoldMessenger.of(ctx).showSnackBar(
                SnackBar(
                  content: Text(
                    'Неверный HEX — например FF9F0A',
                    style: GoogleFonts.plusJakartaSans(
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  backgroundColor: appState.cDropped,
                  behavior: SnackBarBehavior.floating,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                  margin: const EdgeInsets.only(
                    bottom: 20,
                    left: kP,
                    right: kP,
                  ),
                ),
              );
              return;
            }
            setSheet(() => textSel = Color(v));
          }

          return Padding(
            padding: EdgeInsets.fromLTRB(
              kP,
              12,
              kP,
              math.max(MediaQuery.viewInsetsOf(ctx).bottom, 20),
            ),
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Center(
                    child: Container(
                      width: 36,
                      height: 4,
                      decoration: BoxDecoration(
                        color: Colors.grey.withOpacity(0.3),
                        borderRadius: BorderRadius.circular(_uiRadius(2)),
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Text(
                    row == null ? 'Новый ряд' : 'Ряд «${row.label}»',
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 17,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 16),
                  const _SectionLabel('НАЗВАНИЕ'),
                  TextField(
                    controller: labelCtrl,
                    autofocus: row == null,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 15,
                      fontWeight: FontWeight.w600,
                    ),
                    decoration: const InputDecoration(
                      hintText: 'Например: Peak',
                    ),
                  ),
                  const SizedBox(height: 16),
                  const _SectionLabel('ЦВЕТ ЯЧЕЙКИ'),
                  Wrap(
                    spacing: 9,
                    runSpacing: 9,
                    children: [
                      for (final v in cellPalette)
                        GestureDetector(
                          onTap: () => setSheet(() => sel = Color(v)),
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 140),
                            width: 38,
                            height: 38,
                            decoration: BoxDecoration(
                              color: Color(v),
                              borderRadius: BorderRadius.circular(_uiRadius(10)),
                              border: Border.all(
                                color: sel.value == v
                                    ? Colors.white
                                    : Colors.black.withOpacity(0.08),
                                width: sel.value == v ? 2.5 : 1,
                              ),
                              boxShadow: !appState.notAiUi && (sel.value == v) ? [
                                      _notAiBoxShadow(
                                        color: Color(v).withOpacity(0.5),
                                        blurRadius: 8,
                                      ),
                                    ]
                                  : null,
                            ),
                            child: sel.value == v
                                ? Icon(
                                    Icons.check_rounded,
                                    color: Colors.white,
                                    size: 18,
                                    shadows: appState.notAiUi ? const [] : const [
                                      Shadow(
                                        color: Colors.black45,
                                        blurRadius: 3,
                                      ),
                                    ],
                                  )
                                : null,
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Container(
                        width: 38,
                        height: 38,
                        decoration: BoxDecoration(
                          color: sel,
                          borderRadius: BorderRadius.circular(_uiRadius(10)),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: TextField(
                          controller: hexCtrl,
                          maxLength: 8,
                          textCapitalization: TextCapitalization.characters,
                          style: GoogleFonts.plusJakartaSans(fontSize: 14),
                          decoration: const InputDecoration(
                            hintText: 'HEX, например FF9F0A',
                            prefixText: '#',
                            counterText: '',
                            isDense: true,
                            contentPadding: EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 12,
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      ElevatedButton(
                        onPressed: () {
                          var s = hexCtrl.text
                              .trim()
                              .toUpperCase()
                              .replaceFirst('#', '');
                          if (s.length == 6) s = 'FF$s';
                          final v = int.tryParse(s, radix: 16);
                          if (v == null || s.length != 8) {
                            ScaffoldMessenger.of(ctx).showSnackBar(
                              SnackBar(
                                content: Text(
                                  'Неверный HEX — например FF9F0A',
                                  style: GoogleFonts.plusJakartaSans(
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                                backgroundColor: appState.cDropped,
                                behavior: SnackBarBehavior.floating,
                                shape: RoundedRectangleBorder(
                                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                                ),
                                margin: const EdgeInsets.only(
                                  bottom: 20,
                                  left: kP,
                                  right: kP,
                                ),
                              ),
                            );
                            return;
                          }
                          setSheet(() => sel = Color(v));
                        },
                        style: ElevatedButton.styleFrom(
                          backgroundColor: appState.accent,
                          foregroundColor: Colors.white,
                          elevation: 0,
                          padding: const EdgeInsets.symmetric(
                            vertical: 13,
                            horizontal: 14,
                          ),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(_uiRadius(kR)),
                          ),
                        ),
                        child: const Text(
                          'OK',
                          style: TextStyle(fontWeight: FontWeight.w800),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 18),
                  const _SectionLabel('ЦВЕТ ТЕКСТА'),
                  Wrap(
                    spacing: 9,
                    runSpacing: 9,
                    children: [
                      for (final v in textPalette)
                        GestureDetector(
                          onTap: () => setSheet(() => textSel = Color(v)),
                          child: AnimatedContainer(
                            duration: const Duration(milliseconds: 140),
                            width: 38,
                            height: 38,
                            decoration: BoxDecoration(
                              color: Color(v),
                              borderRadius: BorderRadius.circular(_uiRadius(10)),
                              border: Border.all(
                                color: textSel.value == v
                                    ? appState.accent
                                    : Colors.grey.withOpacity(0.4),
                                width: textSel.value == v ? 2.5 : 1,
                              ),
                            ),
                            child: (textSel.value == v && v != 0xFFFFFFFF)
                                ? Icon(
                                    Icons.check_rounded,
                                    color: v == 0xFF000000
                                        ? Colors.white
                                        : Colors.black,
                                    size: 18,
                                  )
                                : null,
                          ),
                        ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Container(
                        width: 38,
                        height: 38,
                        decoration: BoxDecoration(
                          color: sel,
                          borderRadius: BorderRadius.circular(_uiRadius(10)),
                        ),
                        alignment: Alignment.center,
                        child: Text(
                          'Aa',
                          style: GoogleFonts.plusJakartaSans(
                            color: textSel,
                            fontWeight: FontWeight.w900,
                            fontSize: 14,
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: TextField(
                          controller: hexTextCtrl,
                          maxLength: 8,
                          textCapitalization: TextCapitalization.characters,
                          style: GoogleFonts.plusJakartaSans(fontSize: 14),
                          decoration: const InputDecoration(
                            hintText: 'HEX текста',
                            prefixText: '#',
                            counterText: '',
                            isDense: true,
                            contentPadding: EdgeInsets.symmetric(
                              horizontal: 12,
                              vertical: 12,
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(width: 10),
                      ElevatedButton(
                        onPressed: applyHexText,
                        style: ElevatedButton.styleFrom(
                          backgroundColor: appState.accent,
                          foregroundColor: Colors.white,
                          elevation: 0,
                          padding: const EdgeInsets.symmetric(
                            vertical: 13,
                            horizontal: 14,
                          ),
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(_uiRadius(kR)),
                          ),
                        ),
                        child: const Text(
                          'OK',
                          style: TextStyle(fontWeight: FontWeight.w800),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),
                  Row(
                    children: [
                      if (row != null) ...[
                        Expanded(
                          child: OutlinedButton(
                            onPressed: () {
                              Navigator.pop(ctx);
                              _deleteRow(row);
                            },
                            style: OutlinedButton.styleFrom(
                              foregroundColor: appState.cDropped,
                              side: BorderSide(
                                color: appState.cDropped.withOpacity(0.5),
                              ),
                              minimumSize: const Size(double.infinity, 48),
                              shape: RoundedRectangleBorder(
                                borderRadius: BorderRadius.circular(_uiRadius(14)),
                              ),
                            ),
                            child: const Text(
                              'Удалить ряд',
                              style: TextStyle(fontWeight: FontWeight.w700),
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),
                      ],
                      Expanded(
                        child: ElevatedButton(
                          onPressed: () {
                            final label = labelCtrl.text.trim().isEmpty
                                ? '—'
                                : labelCtrl.text.trim();
                            if (row == null) {
                              _rows.add(
                                TierRow(
                                  id: _tierId(),
                                  label: label,
                                  colorValue: sel.value,
                                  labelColorValue: textSel.value,
                                ),
                              );
                            } else {
                              row.label = label;
                              row.colorValue = sel.value;
                              row.labelColorValue = textSel.value;
                            }
                            setState(() {});
                            appState.saveTierRows();
                            Navigator.pop(ctx);
                          },
                          style: ElevatedButton.styleFrom(
                            backgroundColor: appState.accent,
                            foregroundColor: Colors.white,
                            elevation: 0,
                            minimumSize: const Size(double.infinity, 48),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(_uiRadius(14)),
                            ),
                          ),
                          child: const Text(
                            'Сохранить',
                            style: TextStyle(fontWeight: FontWeight.w800),
                          ),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }

  void _itemSheet(TierItem item, {TierRow? row}) {
    final hasOverride = _hasOverride(item);
    final cov = _coverOf(item);
    final hasAny =
        (cov.url != null && cov.url!.isNotEmpty) ||
        (cov.path != null && cov.path!.isNotEmpty);
    final coverLabel = hasOverride || hasAny
        ? 'Заменить обложку'
        : 'Загрузить обложку';
    showModalBottomSheet(
      context: context,
      constraints: kSheetMax,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(kP, 12, kP, kP),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 36,
                height: 4,
                decoration: BoxDecoration(
                  color: Colors.grey.withOpacity(0.3),
                  borderRadius: BorderRadius.circular(_uiRadius(2)),
                ),
              ),
              const SizedBox(height: 16),
              Row(
                children: [
                  _tileVisual(item, height: 56),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Text(
                      item.title,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 15,
                        fontWeight: FontWeight.w800,
                      ),
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              if (row != null)
                _PickerTile(Icons.undo_rounded, 'Вернуть в общий список', () {
                  Navigator.pop(ctx);
                  _moveItem(item);
                }),
              if (_independent)
                _PickerTile(Icons.edit_rounded, 'Переименовать', () {
                  Navigator.pop(ctx);
                  _renameItem(item);
                }),
              _PickerTile(Icons.image_rounded, coverLabel, () {
                Navigator.pop(ctx);
                _replaceCover(item);
              }),
              if (hasOverride)
                _PickerTile(
                  Icons.block_rounded,
                  'Убрать обложку тир-листа',
                  () {
                    Navigator.pop(ctx);
                    _applyCoverToItem(item, url: null, path: null);
                  },
                ),
              if (_independent)
                _PickerTile(Icons.delete_outline_rounded, 'Удалить', () {
                  Navigator.pop(ctx);
                  _deleteItem(item);
                }),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _renameItem(TierItem item) async {
    final ctrl = TextEditingController(text: item.title);
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        backgroundColor: Theme.of(ctx).cardColor,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kRl))),
        title: Text(
          'Название',
          style: GoogleFonts.plusJakartaSans(
            fontWeight: FontWeight.w800,
            fontSize: 17,
          ),
        ),
        content: TextField(
          controller: ctrl,
          autofocus: true,
          style: GoogleFonts.plusJakartaSans(fontSize: 14),
          decoration: const InputDecoration(hintText: 'Введите название...'),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: Text(
              'Отмена',
              style: GoogleFonts.plusJakartaSans(color: Colors.grey),
            ),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx, true),
            child: Text(
              'Сохранить',
              style: GoogleFonts.plusJakartaSans(
                color: appState.accent,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
        ],
      ),
    );
    if (ok == true && ctrl.text.trim().isNotEmpty) {
      item.title = ctrl.text.trim();
      setState(() {});
      appState.saveTierRows();
    }
  }

  Future<void> _replaceCover(TierItem item) async {
    final src = await showModalBottomSheet<String>(
      context: context,
      constraints: kSheetMax,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: kPs),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              _PickerTile(
                Icons.photo_library_rounded,
                'Из галереи',
                () => Navigator.pop(ctx, 'gallery'),
              ),
              _PickerTile(
                Icons.link_rounded,
                'По URL',
                () => Navigator.pop(ctx, 'url'),
              ),
            ],
          ),
        ),
      ),
    );
    if (src == 'gallery') {
      final f = await _picker.pickImage(source: ImageSource.gallery);
      if (f == null) return;
      _applyCoverToItem(item, path: f.path);
    } else if (src == 'url') {
      final ctrl = TextEditingController(text: item.coverUrl ?? '');
      final url = await showDialog<String>(
        context: context,
        builder: (ctx) => AlertDialog(
          backgroundColor: Theme.of(ctx).cardColor,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kRl)),
          ),
          title: Text(
            'URL обложки',
            style: GoogleFonts.plusJakartaSans(
              fontWeight: FontWeight.w800,
              fontSize: 17,
            ),
          ),
          content: TextField(
            controller: ctrl,
            style: GoogleFonts.plusJakartaSans(fontSize: 14),
            decoration: const InputDecoration(hintText: 'Вставьте ссылку...'),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: Text(
                'Отмена',
                style: GoogleFonts.plusJakartaSans(color: Colors.grey),
              ),
            ),
            TextButton(
              onPressed: () => Navigator.pop(ctx, ctrl.text),
              child: Text(
                'Сохранить',
                style: GoogleFonts.plusJakartaSans(
                  color: appState.accent,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
      );
      if (url == null || url.trim().isEmpty) return;
      _applyCoverToItem(item, url: url.trim());
    }
  }

  Future<void> _addStandaloneSheet() async {
    final src = await showModalBottomSheet<String>(
      context: context,
      constraints: kSheetMax,
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(_uiRadius(kRl))),
      ),
      builder: (ctx) => SafeArea(
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: kPs),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              _PickerTile(
                Icons.photo_library_rounded,
                'Обложка из галереи',
                () => Navigator.pop(ctx, 'gallery'),
              ),
              _PickerTile(
                Icons.link_rounded,
                'Обложка по URL',
                () => Navigator.pop(ctx, 'url'),
              ),
              _PickerTile(
                Icons.text_fields_rounded,
                'Только текст',
                () => Navigator.pop(ctx, 'text'),
              ),
            ],
          ),
        ),
      ),
    );
    if (src == 'gallery') {
      final f = await _picker.pickImage(source: ImageSource.gallery);
      if (f == null) return;
      var name = f.name.replaceFirst(RegExp(r'\.[^.]+$'), '').trim();
      if (name.isEmpty) name = 'Без названия';
      appState.tierStandalonePool.add(
        TierItem(id: _tierId(), title: name, localImagePath: f.path),
      );
    } else if (src == 'url') {
      final urlCtrl = TextEditingController();
      final titleCtrl = TextEditingController();
      final ok = await showDialog<bool>(
        context: context,
        builder: (ctx) => AlertDialog(
          backgroundColor: Theme.of(ctx).cardColor,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kRl)),
          ),
          title: Text(
            'Обложка по URL',
            style: GoogleFonts.plusJakartaSans(
              fontWeight: FontWeight.w800,
              fontSize: 17,
            ),
          ),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(
                controller: titleCtrl,
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
                decoration: const InputDecoration(
                  hintText: 'Название (необязательно)',
                ),
              ),
              const SizedBox(height: 10),
              TextField(
                controller: urlCtrl,
                autofocus: true,
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
                decoration: const InputDecoration(hintText: 'https://...'),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx, false),
              child: Text(
                'Отмена',
                style: GoogleFonts.plusJakartaSans(color: Colors.grey),
              ),
            ),
            TextButton(
              onPressed: () => Navigator.pop(ctx, true),
              child: Text(
                'Добавить',
                style: GoogleFonts.plusJakartaSans(
                  color: appState.accent,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
      );
      if (ok != true || urlCtrl.text.trim().isEmpty) return;
      appState.tierStandalonePool.add(
        TierItem(
          id: _tierId(),
          title: titleCtrl.text.trim().isEmpty
              ? 'Тайтл'
              : titleCtrl.text.trim(),
          coverUrl: urlCtrl.text.trim(),
        ),
      );
    } else if (src == 'text') {
      final ctrl = TextEditingController();
      final ok = await showDialog<bool>(
        context: context,
        builder: (ctx) => AlertDialog(
          backgroundColor: Theme.of(ctx).cardColor,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kRl)),
          ),
          title: Text(
            'Новая ячейка',
            style: GoogleFonts.plusJakartaSans(
              fontWeight: FontWeight.w800,
              fontSize: 17,
            ),
          ),
          content: TextField(
            controller: ctrl,
            autofocus: true,
            style: GoogleFonts.plusJakartaSans(fontSize: 14),
            decoration: const InputDecoration(hintText: 'Название тайтла'),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx, false),
              child: Text(
                'Отмена',
                style: GoogleFonts.plusJakartaSans(color: Colors.grey),
              ),
            ),
            TextButton(
              onPressed: () => Navigator.pop(ctx, true),
              child: Text(
                'Добавить',
                style: GoogleFonts.plusJakartaSans(
                  color: appState.accent,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
      );
      if (ok != true || ctrl.text.trim().isEmpty) return;
      appState.tierStandalonePool.add(
        TierItem(id: _tierId(), title: ctrl.text.trim()),
      );
    } else {
      return;
    }
    setState(() {});
    appState.saveTierRows();
  }

  Future<void> _saveBoard() async {
    setState(() => _saving = true);
    try {
      final boundary =
          _boardKey.currentContext!.findRenderObject() as RenderRepaintBoundary;
      const maxDimension = 4096.0;
      final maxSide = boundary.size.width > boundary.size.height
          ? boundary.size.width
          : boundary.size.height;
      double pixelRatio = 3.0;
      if (maxSide * pixelRatio > maxDimension) {
        pixelRatio = (maxDimension / maxSide).clamp(1.0, 3.0);
      }
      final image = await boundary.toImage(pixelRatio: pixelRatio);
      final bd = await image.toByteData(format: ui.ImageByteFormat.png);
      if (bd == null) throw Exception('no bytes');
      await _exportPng(
        bd.buffer.asUint8List(),
        'readtracker_tierlist${DateTime.now().millisecondsSinceEpoch}',
      );
      if (mounted) _snack(_savedMsg, appState.accent);
    } catch (e) {
      if (mounted) _snack('Ошибка: $e', appState.cDropped);
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  void _snack(String msg, Color color) =>
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            msg,
            style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w700),
          ),
          backgroundColor: color,
          behavior: SnackBarBehavior.floating,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          ),
          margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
        ),
      );

  Widget _ph(
    String initial,
    int colorValue, {
    required double w,
    required double h,
  }) {
    final c = Color(colorValue);
    final fg = ThemeData.estimateBrightnessForColor(c) == Brightness.dark
        ? Colors.white
        : Colors.black;
    return Container(
      width: w,
      height: h,
      color: c,
      alignment: Alignment.center,
      child: Text(
        initial,
        style: GoogleFonts.plusJakartaSans(
          fontSize: h * 0.34,
          fontWeight: FontWeight.w900,
          color: fg.withOpacity(0.9),
        ),
      ),
    );
  }

  Widget _tileVisual(TierItem item, {double height = 86, bool lifted = false}) {
    final width = (height * 0.70).roundToDouble();
    final cov = _coverOf(item);
    final hasPath = cov.path?.isNotEmpty == true;
    final hasUrl = cov.url?.isNotEmpty == true;
    final initial = item.title.trim().isNotEmpty
        ? item.title.trim()[0].toUpperCase()
        : '?';
    return Container(
      width: width,
      height: height,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(_uiRadius(9)),
        color: Color(cov.color),
        boxShadow: !appState.notAiUi && (lifted) ? [
                _notAiBoxShadow(
                  color: Colors.black.withOpacity(0.4),
                  blurRadius: 14,
                  offset: const Offset(0, 6),
                ),
              ]
            : null,
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(_uiRadius(9)),
        child: Stack(
          fit: StackFit.expand,
          children: [
            if (hasPath)
              Image.file(File(cov.path!), fit: BoxFit.cover)
            else if (hasUrl)
              CachedNetworkImage(
                imageUrl: cov.url!,
                fit: BoxFit.cover,
                memCacheWidth: 160,
                placeholder: (_, __) => Container(color: Color(cov.color)),
                errorWidget: (_, __, ___) =>
                    _ph(initial, cov.color, w: width, h: height),
              )
            else
              _ph(initial, cov.color, w: width, h: height),
          ],
        ),
      ),
    );
  }

  Widget _dragTile(TierItem item, TierRow row) => DragTarget<TierItem>(
    onWillAcceptWithDetails: (d) => d.data.id != item.id,
    onAcceptWithDetails: (d) => _moveItem(d.data, toRow: row, before: item),
    builder: (ctx, candidate, _) => AnimatedContainer(
      duration: const Duration(milliseconds: 140),
      transform: Matrix4.identity()..scale(candidate.isNotEmpty ? 1.08 : 1.0),
      transformAlignment: Alignment.center,
      child: LongPressDraggable<TierItem>(
        data: item,
        feedback: Material(
          color: Colors.transparent,
          child: _tileVisual(item, height: 96, lifted: true),
        ),
        childWhenDragging: Opacity(opacity: 0.25, child: _tileVisual(item)),
        child: GestureDetector(
          onTap: () => _itemSheet(item, row: row),
          child: _tileVisual(item),
        ),
      ),
    ),
  );

  Widget _poolTile(TierItem item) => LongPressDraggable<TierItem>(
    data: item,
    feedback: Material(
      color: Colors.transparent,
      child: _tileVisual(item, height: 96, lifted: true),
    ),
    childWhenDragging: Opacity(opacity: 0.25, child: _tileVisual(item)),
    child: GestureDetector(
      onTap: () => _itemSheet(item),
      child: _tileVisual(item),
    ),
  );

  Widget _boardRow(TierRow row, bool isDark) {
    final textColor = Color(row.labelColorValue);
    return Container(
      margin: const EdgeInsets.only(bottom: 8),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(_uiRadius(10)),
        border: Border.all(
          color: isDark
              ? Colors.white.withOpacity(0.08)
              : Colors.black.withOpacity(0.08),
        ),
      ),
      clipBehavior: Clip.antiAlias,
      child: IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            GestureDetector(
              onTap: () => _rowSheet(row),
              child: Container(
                width: 76,
                color: Color(row.colorValue),
                padding: const EdgeInsets.symmetric(
                  vertical: 12,
                  horizontal: 4,
                ),
                alignment: Alignment.center,
                child: FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Text(
                    row.label,
                    textAlign: TextAlign.center,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: FontWeight.w900,
                      letterSpacing: 0.2,
                      color: textColor,
                    ),
                  ),
                ),
              ),
            ),
            Expanded(
              child: DragTarget<TierItem>(
                onWillAcceptWithDetails: (d) => true,
                onAcceptWithDetails: (d) => _moveItem(d.data, toRow: row),
                builder: (ctx, candidate, _) => AnimatedContainer(
                  duration: const Duration(milliseconds: 150),
                  constraints: const BoxConstraints(minHeight: 98),
                  color: candidate.isNotEmpty
                      ? Color(row.colorValue).withOpacity(0.22)
                      : (isDark
                            ? Colors.white.withOpacity(0.03)
                            : Colors.black.withOpacity(0.02)),
                  padding: const EdgeInsets.all(6),
                  child: Wrap(
                    spacing: 6,
                    runSpacing: 6,
                    children: [
                      for (final item in row.items) _dragTile(item, row),
                      if (row.items.isEmpty)
                        Padding(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 8,
                            vertical: 16,
                          ),
                          child: Text(
                            'Перетащите сюда',
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 11,
                              color: Colors.grey.withOpacity(0.55),
                            ),
                          ),
                        ),
                    ],
                  ),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  String get _boardSubtitle => _independent
      ? 'Тир-лист · свой список'
      : (_isAdapt ? 'Тир-лист · экранизации' : 'Тир-лист · библиотека');

  Widget _plainBoard() {
    return Container(
      width: double.infinity,
      color: Colors.black,
      padding: const EdgeInsets.all(12),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [for (final row in _rows) _boardRow(row, true)],
      ),
    );
  }

  Widget _board(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(kPl),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(_uiRadius(kRl)),
        gradient: appState.notAiUi ? null : LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: isDark
              ? [const Color(0xFF191024), const Color(0xFF0D0A14)]
              : [const Color(0xFFFBF7FF), const Color(0xFFEFE9FA)],
        ),
        border: Border.all(
          color: isDark
              ? Colors.white.withOpacity(0.07)
              : Colors.black.withOpacity(0.07),
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(10),
                decoration: BoxDecoration(
                  color: appState.accentDim,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                
                  border: appState.notAiUi
                      ? Border.all(
                          color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                          width: 0.7,
                        )
                      : null,
                    ),
                child: Icon(
                  Icons.emoji_events_rounded,
                  color: appState.accent,
                  size: 22,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'ReadTracker',
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 17,
                        fontWeight: FontWeight.w900,
                        color: appState.accent,
                      ),
                    ),
                    Text(
                      _boardSubtitle,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 12,
                        color: Colors.grey,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: kP),
          for (final row in _rows) _boardRow(row, isDark),
        ],
      ),
    );
  }

  Widget _modeTile(bool independent, String label, IconData icon) {
    final sel = _independent == independent;
    return Expanded(
      child: GestureDetector(
        onTap: () => appState.toggleTierIndependent(independent),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          padding: const EdgeInsets.symmetric(vertical: 10),
          decoration: BoxDecoration(
            color: sel ? appState.accent.withOpacity(0.14) : Colors.transparent,
            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(icon, size: 16, color: sel ? appState.accent : Colors.grey),
              const SizedBox(width: 6),
              Text(
                label,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 13,
                  fontWeight: sel ? FontWeight.w800 : FontWeight.w500,
                  color: sel ? appState.accent : Colors.grey,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _exportModeTile(bool plain, String label, IconData icon) {
    final sel = _plainExport == plain;
    return Expanded(
      child: GestureDetector(
        onTap: () => setState(() => _plainExport = plain),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 180),
          padding: const EdgeInsets.symmetric(vertical: 10),
          decoration: BoxDecoration(
            color: sel ? appState.accent.withOpacity(0.14) : Colors.transparent,
            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
          ),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(icon, size: 16, color: sel ? appState.accent : Colors.grey),
              const SizedBox(width: 6),
              Flexible(
                child: Text(
                  label,
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 13,
                    fontWeight: sel ? FontWeight.w800 : FontWeight.w500,
                    color: sel ? appState.accent : Colors.grey,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _poolSection() {
    final pool = _pool;
    return DragTarget<TierItem>(
      onWillAcceptWithDetails: (d) => true,
      onAcceptWithDetails: (d) => _moveItem(d.data),
      builder: (ctx, candidate, _) => AnimatedContainer(
        duration: const Duration(milliseconds: 160),
        constraints: const BoxConstraints(minHeight: 116),
        padding: const EdgeInsets.all(12),
        decoration: BoxDecoration(
          color: candidate.isNotEmpty
              ? appState.accentDim
              : Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          border: Border.all(
            color: candidate.isNotEmpty
                ? appState.accent.withOpacity(0.5)
                : Theme.of(context).dividerColor,
          ),
        ),
        child: pool.isEmpty && !_independent
            ? Center(
                child: Text(
                  'Все тайтлы разобраны по тирам',
                  style: GoogleFonts.plusJakartaSans(
                    color: Colors.grey,
                    fontSize: 13,
                  ),
                ),
              )
            : Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  for (final item in pool) _poolTile(item),
                  if (_independent)
                    GestureDetector(
                      onTap: _addStandaloneSheet,
                      child: Container(
                        width: 60,
                        height: 86,
                        decoration: BoxDecoration(
                          borderRadius: BorderRadius.circular(_uiRadius(9)),
                          color: appState.accent.withOpacity(0.08),
                          border: Border.all(
                            color: appState.accent.withOpacity(0.45),
                          ),
                        ),
                        child: Icon(
                          Icons.add_rounded,
                          color: appState.accent,
                          size: 22,
                        ),
                      ),
                    ),
                ],
              ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => Scaffold(
      appBar: AppBar(
        leading: _bkLeading(context),
        title: Text(
          _independent
              ? 'Тир-лист · Свой'
              : (_isAdapt ? 'Тир-лист · Экранизации' : 'Тир-лист · Библиотека'),
        ),
        actions: [
          PopupMenuButton<TierPreset>(
            tooltip: 'Готовые наборы рядов',
            icon: Icon(
              Icons.auto_awesome_rounded,
              color: appState.accent,
              size: 20,
            ),
            color: Theme.of(context).cardColor,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(_uiRadius(kR)),
            ),
            onSelected: _applyPreset,
            itemBuilder: (ctx) => [
              PopupMenuItem(
                value: TierPreset.classic,
                child: Text(
                  'Peak · Mid · Weak · Trash',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              PopupMenuItem(
                value: TierPreset.letters,
                child: Text(
                  'S · A · B · C · D · F',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              PopupMenuItem(
                value: TierPreset.numbers,
                child: Text(
                  'От 10 до 1',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            ],
          ),
          IconButton(
            tooltip: 'Добавить ряд',
            icon: Icon(Icons.add_rounded, color: appState.accent),
            onPressed: () => _rowSheet(null),
          ),
          const SizedBox(width: 4),
        ],
      ),
      body: _ScrollArea(
        child: _Constrain(
          child: ListView(
            padding: const EdgeInsets.fromLTRB(kP, kP, kP, 40),
            children: [
              Container(
                padding: const EdgeInsets.all(4),
                decoration: BoxDecoration(
                  color: Theme.of(context).cardColor,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                
                  border: appState.notAiUi
                      ? Border.all(
                          color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                          width: 0.7,
                        )
                      : null,
                    ),
                child: Row(
                  children: [
                    _modeTile(
                      false,
                      _isAdapt ? 'Из экранизаций' : 'Из библиотеки',
                      _isAdapt
                          ? Icons.live_tv_rounded
                          : Icons.menu_book_rounded,
                    ),
                    _modeTile(
                      true,
                      'Свой список',
                      Icons.add_photo_alternate_rounded,
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 6),
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 4),
                child: Text(
                  _independent
                      ? 'Добавляйте обложки и перетаскивайте их в ряды долгим нажатием.'
                      : 'Тап по тайтлу — загрузить обложку. Перетаскивание — долгим нажатием.',
                  style: _T.rowSub,
                ),
              ),
              const SizedBox(height: kP),
              RepaintBoundary(
                key: _boardKey,
                child: _plainExport ? _plainBoard() : _board(context),
              ),
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.all(4),
                decoration: BoxDecoration(
                  color: Theme.of(context).cardColor,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                
                  border: appState.notAiUi
                      ? Border.all(
                          color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                          width: 0.7,
                        )
                      : null,
                    ),
                child: Row(
                  children: [
                    _exportModeTile(
                      false,
                      'С оформлением',
                      Icons.photo_size_select_large_rounded,
                    ),
                    _exportModeTile(
                      true,
                      'Только ряды',
                      Icons.grid_view_rounded,
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 12),
              SizedBox(
                width: double.infinity,
                child: ElevatedButton.icon(
                  onPressed: _saving ? null : _saveBoard,
                  icon: _saving
                      ? const SizedBox(
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            color: Colors.white,
                          ),
                        )
                      : const Icon(Icons.download_rounded, color: Colors.white),
                  label: Text(
                    _saving
                        ? 'Сохраняем...'
                        : (_R.isWeb ? 'Скачать PNG' : 'Сохранить в галерею'),
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 15,
                      fontWeight: FontWeight.w700,
                      color: Colors.white,
                    ),
                  ),
                  style: ElevatedButton.styleFrom(
                    backgroundColor: appState.accent,
                    padding: const EdgeInsets.symmetric(vertical: 15),
                    shape: RoundedRectangleBorder(
                      borderRadius: BorderRadius.circular(_uiRadius(kR)),
                    ),
                    elevation: 0,
                  ),
                ),
              ),
              const SizedBox(height: kPl),
              _SectionLabel(
                _independent
                    ? 'ОБЛОЖКИ'
                    : (_isAdapt ? 'ЭКРАНИЗАЦИИ БЕЗ ТИРА' : 'ТАЙТЛЫ БЕЗ ТИРА'),
              ),
              _poolSection(),
            ],
          ),
        ),
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// ПЕРЕИСПОЛЬЗУЕМЫЕ МИНИ-ВИДЖЕТЫ
// ══════════════════════════════════════════════════════════
class _SectionLabel extends StatelessWidget {
  final String text;
  const _SectionLabel(this.text);
  String _normalTitle(String value) {
    final lower = value.toLowerCase();
    if (lower.isEmpty) return lower;
    return lower[0].toUpperCase() + lower.substring(1);
  }

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(bottom: kPs),
    child: Text(
      appState.notAiUi ? _normalTitle(text) : text,
      style: appState.notAiUi
          ? GoogleFonts.plusJakartaSans(
              fontSize: 14,
              fontWeight: FontWeight.w600,
              color: Theme.of(context).colorScheme.onSurface,
            )
          : _T.section,
    ),
  );
}

/// Сворачиваемый раздел настроек (режим «Сворачиваемые разделы»)
class _FoldSection extends StatelessWidget {
  final String title;
  final bool open;
  final VoidCallback onToggle;
  final List<Widget> children;
  const _FoldSection({
    super.key,
    required this.title,
    required this.open,
    required this.onToggle,
    required this.children,
  });

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(bottom: 10),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Material(
          color: Theme.of(context).cardColor,
          borderRadius: BorderRadius.circular(_uiRadius(kR)),
          clipBehavior: Clip.antiAlias,
          child: InkWell(
            onTap: onToggle,
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 14),
              child: Row(
                children: [
                  Expanded(child: Text(title, style: _T.section)),
                  AnimatedRotation(
                    turns: open ? 0.5 : 0.0,
                    duration: const Duration(milliseconds: 200),
                    child: const Icon(
                      Icons.expand_more_rounded,
                      color: Colors.grey,
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
        if (open) ...[const SizedBox(height: kPs + 2), ...children],
      ],
    ),
  );
}

/// Одна карточка: строки данных + вложенный блок (полосы по томам) без разрыва.
class _JoinedCard extends StatelessWidget {
  final List<Widget> rows;
  final Widget extra;
  const _JoinedCard({required this.rows, required this.extra});
  @override
  Widget build(BuildContext context) {
    final div = Divider(
      height: 1,
      indent: kP,
      endIndent: kP,
      color: Theme.of(context).dividerColor,
    );
    return Container(
      width: double.infinity,
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Material(
        type: MaterialType.transparency,
        child: Column(
          children: [
            for (final r in rows) ...[r, div],
            extra,
          ],
        ),
      ),
    );
  }
}

class _CardGroup extends StatelessWidget {
  final List<Widget> children;
  const _CardGroup({required this.children});
  @override
  Widget build(BuildContext context) {
    final div = Divider(
      height: 1,
      indent: kP,
      endIndent: kP,
      color: Theme.of(context).dividerColor,
    );
    return Container(
      decoration: BoxDecoration(
        color: Theme.of(context).cardColor,
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
      
        border: appState.notAiUi
            ? Border.all(
                color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                width: 0.7,
              )
            : null,
          ),
      child: Material(
        type: MaterialType.transparency,
        child: Column(
          children: [
            for (int i = 0; i < children.length; i++) ...[
              children[i],
              if (i < children.length - 1) div,
            ],
          ],
        ),
      ),
    );
  }
}

class _SwitchRow extends StatelessWidget {
  final String title;
  final String? subtitle;
  final bool value;
  final ValueChanged<bool>? onChanged;
  const _SwitchRow(this.title, this.value, this.subtitle, this.onChanged);
  @override
  Widget build(BuildContext context) => Opacity(
    opacity: onChanged == null ? 0.38 : 1.0,
    child: Padding(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 9),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: _T.rowTitle),
                if (subtitle != null) ...[
                  const SizedBox(height: 2),
                  Text(subtitle!, style: _T.rowSub),
                ],
              ],
            ),
          ),
          const SizedBox(width: kPs),
          appState.isIOS
              ? CupertinoSwitch(
                  value: value,
                  onChanged: onChanged,
                  activeTrackColor: appState.accent,
                )
              : Switch(value: value, onChanged: onChanged),
        ],
      ),
    ),
  );
}

/// Неактуальная в обновлённом интерфейсе настройка: приглушена, не реагирует на нажатия.
class _Dim extends StatelessWidget {
  final bool dim;
  final Widget child;
  const _Dim({required this.dim, required this.child});
  @override
  Widget build(BuildContext context) =>
      dim ? IgnorePointer(child: Opacity(opacity: 0.38, child: child)) : child;
}

/// Вид вкладок библиотеки (0..3).
class _TabStyleTile extends StatelessWidget {
  final int value;
  final String title, subtitle;
  const _TabStyleTile(this.value, this.title, this.subtitle);
  @override
  Widget build(BuildContext context) {
    final sel = appState.tabStyle == value;
    return InkWell(
      onTap: () => appState.setTabStyle(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    title,
                    style: GoogleFonts.plusJakartaSans(
                      fontSize: 14,
                      fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                      color: sel ? appState.accent : null,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(subtitle, style: _T.rowSub),
                ],
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _GenreEditor extends StatefulWidget {
  final List<String> selectedGenres;
  final ValueChanged<List<String>> onChanged;
  const _GenreEditor({required this.selectedGenres, required this.onChanged});
  @override
  State<_GenreEditor> createState() => _GenreEditorState();
}

class _GenreEditorState extends State<_GenreEditor> {
  final _ctrl = TextEditingController();
  @override
  void dispose() {
    _ctrl.dispose();
    super.dispose();
  }

  void _add(String raw) {
    final g = raw.trim();
    if (g.isEmpty) return;
    final exists = widget.selectedGenres.any(
      (e) => e.toLowerCase() == g.toLowerCase(),
    );
    if (!exists) widget.onChanged([...widget.selectedGenres, g]);
    setState(() => _ctrl.clear());
  }

  void _remove(String g) =>
      widget.onChanged(widget.selectedGenres.where((e) => e != g).toList());

  @override
  Widget build(BuildContext context) {
    final suggestions = appState.knownGenres
        .where(
          (g) => !widget.selectedGenres.any(
            (s) => s.toLowerCase() == g.toLowerCase(),
          ),
        )
        .toList();
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        if (widget.selectedGenres.isNotEmpty) ...[
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: widget.selectedGenres
                .map(
                  (g) => Chip(
                    label: Text(
                      g,
                      style: GoogleFonts.plusJakartaSans(
                        fontSize: 12,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    backgroundColor: appState.accent.withOpacity(0.14),
                    side: BorderSide(color: appState.accent.withOpacity(0.3)),
                    deleteIcon: const Icon(Icons.close_rounded, size: 16),
                    onDeleted: () => _remove(g),
                    visualDensity: VisualDensity.compact,
                    materialTapTargetSize: MaterialTapTargetSize.shrinkWrap,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 8,
                      vertical: 2,
                    ),
                  ),
                )
                .toList(),
          ),
          const SizedBox(height: 10),
        ],
        Row(
          children: [
            Expanded(
              child: TextField(
                controller: _ctrl,
                decoration: const InputDecoration(
                  hintText: 'Например: Фэнтези, Романтика...',
                  prefixIcon: Icon(
                    Icons.sell_outlined,
                    size: 18,
                    color: Colors.grey,
                  ),
                ),
                style: GoogleFonts.plusJakartaSans(fontSize: 14),
                textInputAction: TextInputAction.done,
                onSubmitted: _add,
              ),
            ),
            const SizedBox(width: 8),
            GestureDetector(
              onTap: () => _add(_ctrl.text),
              child: Container(
                padding: const EdgeInsets.all(13),
                decoration: BoxDecoration(
                  color: appState.accent,
                  borderRadius: BorderRadius.circular(_uiRadius(kR)),
                
                  border: appState.notAiUi
                      ? Border.all(
                          color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
                          width: 0.7,
                        )
                      : null,
                    ),
                child: const Icon(
                  Icons.add_rounded,
                  color: Colors.white,
                  size: 20,
                ),
              ),
            ),
          ],
        ),
        if (suggestions.isNotEmpty) ...[
          const SizedBox(height: 10),
          Text('Уже используются:', style: _T.minimalMeta),
          const SizedBox(height: 6),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: suggestions
                .map(
                  (g) => GestureDetector(
                    onTap: () => _add(g),
                    child: Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 7,
                      ),
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(_uiRadius(kR)),
                        border: Border.all(color: Colors.grey.withOpacity(0.3)),
                      ),
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          const Icon(
                            Icons.add_rounded,
                            size: 14,
                            color: Colors.grey,
                          ),
                          const SizedBox(width: 4),
                          Text(
                            g,
                            style: GoogleFonts.plusJakartaSans(
                              fontSize: 12,
                              color: Colors.grey.shade400,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                )
                .toList(),
          ),
        ],
      ],
    );
  }
}

class _GenreRadarChart extends StatelessWidget {
  final Map<String, int> data;
  final Color color;
  final bool showCounts;
  const _GenreRadarChart({
    required this.data,
    required this.color,
    this.showCounts = true,
  });
  @override
  Widget build(BuildContext context) {
    final textColor =
        Theme.of(context).textTheme.bodyLarge?.color ?? Colors.white;
    return AspectRatio(
      aspectRatio: 1.05,
      child: CustomPaint(
        painter: _RadarPainter(
          data: data,
          color: color,
          textColor: textColor,
          showCounts: showCounts,
        ),
        size: Size.infinite,
      ),
    );
  }
}

class _RadarPainter extends CustomPainter {
  final Map<String, int> data;
  final Color color;
  final Color textColor;
  final bool showCounts;
  _RadarPainter({
    required this.data,
    required this.color,
    required this.textColor,
    this.showCounts = true,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final n = data.length;
    if (n == 0) return;
    final center = Offset(size.width / 2, size.height / 2);
    final radius = math.min(size.width, size.height) / 2 - 78;
    final maxVal = data.values.reduce(math.max).toDouble();
    final angleStep = 2 * math.pi / n;

    final gridPaint = Paint()
      ..color = textColor.withOpacity(0.12)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1;
    for (int ring = 1; ring <= 4; ring++) {
      final r = radius * ring / 4;
      final path = Path();
      for (int i = 0; i < n; i++) {
        final angle = -math.pi / 2 + angleStep * i;
        final p = Offset(
          center.dx + r * math.cos(angle),
          center.dy + r * math.sin(angle),
        );
        if (i == 0)
          path.moveTo(p.dx, p.dy);
        else
          path.lineTo(p.dx, p.dy);
      }
      path.close();
      canvas.drawPath(path, gridPaint);
    }

    final axisPaint = Paint()
      ..color = textColor.withOpacity(0.12)
      ..strokeWidth = 1;
    for (int i = 0; i < n; i++) {
      final angle = -math.pi / 2 + angleStep * i;
      final p = Offset(
        center.dx + radius * math.cos(angle),
        center.dy + radius * math.sin(angle),
      );
      canvas.drawLine(center, p, axisPaint);
    }

    final fillPaint = Paint()
      ..color = color.withOpacity(0.35)
      ..style = PaintingStyle.fill;
    final strokePaint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 2;
    final dotPaint = Paint()..color = color;

    final path = Path();
    final points = <Offset>[];
    int i = 0;
    for (final entry in data.entries) {
      final angle = -math.pi / 2 + angleStep * i;
      final ratio = maxVal == 0 ? 0.0 : entry.value / maxVal;
      final r = radius * ratio;
      final p = Offset(
        center.dx + r * math.cos(angle),
        center.dy + r * math.sin(angle),
      );
      points.add(p);
      if (i == 0)
        path.moveTo(p.dx, p.dy);
      else
        path.lineTo(p.dx, p.dy);
      i++;
    }
    path.close();
    canvas.drawPath(path, fillPaint);
    canvas.drawPath(path, strokePaint);
    for (final p in points) {
      canvas.drawCircle(p, 3, dotPaint);
    }

    final labelR = radius + 16;
    final labelMaxW = (radius * 0.62).clamp(58.0, 96.0);
    const lineGap = 2.0;
    final labelStyle = GoogleFonts.plusJakartaSans(
      color: textColor,
      fontSize: 10,
      fontWeight: FontWeight.w600,
    );
    double measure(String s) {
      final tp = TextPainter(
        text: TextSpan(text: s, style: labelStyle),
        textDirection: TextDirection.ltr,
      )..layout();
      return tp.width;
    }

    i = 0;
    for (final entry in data.entries) {
      final angle = -math.pi / 2 + angleStep * i;
      final cosA = math.cos(angle);
      final px = center.dx + labelR * cosA;
      final py = center.dy + labelR * math.sin(angle);
      final align = cosA > 0.3 ? 1 : (cosA < -0.3 ? -1 : 0);
      final words = entry.key.split(RegExp(r'\s+'));
      final lines = <String>[];
      var cur = '';
      for (final w in words) {
        final test = cur.isEmpty ? w : '$cur $w';
        if (measure(test) <= labelMaxW || cur.isEmpty) {
          cur = test;
        } else {
          lines.add(cur);
          cur = w;
        }
      }
      if (cur.isNotEmpty) lines.add(cur);
      if (showCounts) lines.add('(${entry.value})');
      final painters = <TextPainter>[];
      var totalH = 0.0;
      for (final ln in lines) {
        final tp = TextPainter(
          text: TextSpan(text: ln, style: labelStyle),
          textDirection: TextDirection.ltr,
        )..layout();
        painters.add(tp);
        totalH += tp.height;
      }
      totalH += lineGap * (lines.length - 1);
      var y = py - totalH / 2;
      for (final tp in painters) {
        double dx;
        if (align == 1) {
          dx = px + 8;
        } else if (align == -1) {
          dx = px - 8 - tp.width;
        } else {
          dx = px - tp.width / 2;
        }
        dx = dx.clamp(2.0, math.max(2.0, size.width - tp.width - 2.0));
        tp.paint(canvas, Offset(dx, y));
        y += tp.height + lineGap;
      }
      i++;
    }
  }

  @override
  bool shouldRepaint(covariant _RadarPainter oldDelegate) =>
      oldDelegate.data != data ||
      oldDelegate.color != color ||
      oldDelegate.textColor != textColor ||
      oldDelegate.showCounts != showCounts;
}

class _ThemeTile extends StatelessWidget {
  final String title;
  final IconData icon;
  final int value;
  const _ThemeTile(this.title, this.icon, this.value);
  @override
  Widget build(BuildContext context) {
    final sel = appState.themeMode == value;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: () => appState.changeTheme(value),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 12),
        child: Row(
          children: [
            Icon(icon, color: sel ? appState.accent : Colors.grey, size: 20),
            const SizedBox(width: 14),
            Expanded(
              child: Text(
                title,
                style: GoogleFonts.plusJakartaSans(
                  fontSize: 14,
                  fontWeight: sel ? FontWeight.w700 : FontWeight.w500,
                  color: sel ? appState.accent : null,
                ),
              ),
            ),
            Icon(
              sel ? Icons.check_circle_rounded : Icons.circle_outlined,
              color: sel ? appState.accent : Colors.grey,
              size: 20,
            ),
          ],
        ),
      ),
    );
  }
}

class _ActionTile extends StatelessWidget {
  final IconData icon;
  final Color color;
  final String title, subtitle;
  final VoidCallback onTap;
  const _ActionTile(
    this.icon,
    this.color,
    this.title,
    this.subtitle,
    this.onTap,
  );
  @override
  Widget build(BuildContext context) => InkWell(
    borderRadius: BorderRadius.circular(_uiRadius(kR)),
    onTap: onTap,
    child: Padding(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 11),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: color.withOpacity(0.12),
              borderRadius: BorderRadius.circular(_uiRadius(kRs)),
            ),
            child: Icon(icon, color: color, size: 20),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: _T.rowTitle),
                Text(subtitle, style: _T.rowSub),
              ],
            ),
          ),
          const Icon(Icons.chevron_right_rounded, color: Colors.grey, size: 20),
        ],
      ),
    ),
  );
}

class _SimpleRow {
  final String label, value;
  final Color? color;
  const _SimpleRow(this.label, this.value, {this.color});
}

class _LibraryTitleTile extends StatelessWidget {
  const _LibraryTitleTile();

  Future<void> _edit(BuildContext context) async {
    final ctrl = TextEditingController(
      text: appState.libraryMode == 1
          ? appState.libTitleAdapt
          : appState.libTitleBook,
    );
    final def = appState.libraryMode == 1 ? 'Экранизации' : 'Библиотека';
    final result = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Название заголовка'),
        content: TextField(
          controller: ctrl,
          autofocus: true,
          inputFormatters: [LengthLimitingTextInputFormatter(24)],
          decoration: InputDecoration(hintText: def),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, ''),
            child: const Text('Сбросить'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Отмена'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx, ctrl.text),
            child: const Text('Сохранить'),
          ),
        ],
      ),
    );
    Future.delayed(const Duration(milliseconds: 500), ctrl.dispose);
    if (result != null) appState.setLibraryTitle(result);
  }

  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) {
      final def = appState.libraryMode == 1 ? 'Экранизации' : 'Библиотека';
      final text = appState.libraryTitleText;
      return InkWell(
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        onTap: () => _edit(context),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 11),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('Название заголовка', style: _T.rowTitle),
                    Text(
                      text == def ? 'По умолчанию: $def' : 'Сейчас: $text',
                      style: _T.rowSub,
                    ),
                  ],
                ),
              ),
              const Icon(Icons.edit_rounded, color: Colors.grey, size: 20),
            ],
          ),
        ),
      );
    },
  );
}

class _ColorTile extends StatelessWidget {
  final String label;
  final Color color;
  final VoidCallback onTap;
  const _ColorTile(this.label, this.color, this.onTap);
  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return InkWell(
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 10),
        child: Row(
          children: [
            AnimatedContainer(
              duration: const Duration(milliseconds: 180),
              width: 22,
              height: 22,
              decoration: BoxDecoration(
                color: color,
                borderRadius: BorderRadius.circular(_uiRadius(7)),
                border: Border.all(
                  color: isDark ? Colors.white24 : Colors.black12,
                  width: 1,
                ),
                boxShadow: appState.notAiUi ? null : [
                  _notAiBoxShadow(color: color.withOpacity(0.35), blurRadius: 6),
                ],
              ),
            ),
            const SizedBox(width: 14),
            Expanded(child: Text(label, style: _T.rowTitle)),
            const Icon(
              Icons.chevron_right_rounded,
              color: Colors.grey,
              size: 18,
            ),
          ],
        ),
      ),
    );
  }
}

class _ColorPickerSheet extends StatefulWidget {
  final String title;
  final Color current;
  final ValueChanged<Color> onPick;
  const _ColorPickerSheet({
    required this.title,
    required this.current,
    required this.onPick,
  });
  @override
  State<_ColorPickerSheet> createState() => _ColorPickerSheetState();
}

class _ColorPickerSheetState extends State<_ColorPickerSheet> {
  final _hexCtrl = TextEditingController();
  static const _palette = [
    0xFFFF9F0A,
    0xFFFF7A00,
    0xFFEF4444,
    0xFFF87171,
    0xFFEC4899,
    0xFFD946EF,
    0xFFA78BFA,
    0xFF8B5CF6,
    0xFF6366F1,
    0xFF60A5FA,
    0xFF38BDF8,
    0xFF22D3EE,
    0xFF2DD4BF,
    0xFF34D399,
    0xFF4ADE80,
    0xFFA3E635,
    0xFFFACC15,
    0xFFA1887F,
    0xFF9CA3AF,
    0xFFE5E7EB,
  ];

  void _onChange() {
    if (mounted) setState(() {});
  }

  @override
  void initState() {
    super.initState();
    appState.addListener(_onChange);
  }

  @override
  void dispose() {
    appState.removeListener(_onChange);
    _hexCtrl.dispose();
    super.dispose();
  }

  void _addHex() {
    var s = _hexCtrl.text.trim().toUpperCase().replaceFirst('#', '');
    if (s.length == 6) s = 'FF$s';
    final v = int.tryParse(s, radix: 16);
    if (v == null || s.length != 8) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            'Неверный HEX — например FF9F0A',
            style: GoogleFonts.plusJakartaSans(fontWeight: FontWeight.w600),
          ),
          backgroundColor: appState.cDropped,
          behavior: SnackBarBehavior.floating,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          ),
          margin: const EdgeInsets.only(bottom: 20, left: kP, right: kP),
        ),
      );
      return;
    }
    appState.addCustomColor(v);
    _hexCtrl.clear();
    FocusManager.instance.primaryFocus?.unfocus();
  }

  Widget _swatch(Color c, {bool custom = false}) {
    final sel = c.value == widget.current.value;
    return GestureDetector(
      onTap: () {
        widget.onPick(c);
        Navigator.pop(context);
      },
      onLongPress: custom
          ? () {
              appState.removeCustomColor(c.value);
              ScaffoldMessenger.of(context).showSnackBar(
                SnackBar(
                  content: Text(
                    'Свой цвет удалён',
                    style: GoogleFonts.plusJakartaSans(
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  backgroundColor: appState.accent,
                  behavior: SnackBarBehavior.floating,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                  margin: const EdgeInsets.only(
                    bottom: 20,
                    left: kP,
                    right: kP,
                  ),
                ),
              );
            }
          : null,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 150),
        width: 44,
        height: 44,
        decoration: BoxDecoration(
          color: c,
          borderRadius: BorderRadius.circular(_uiRadius(12)),
          border: Border.all(
            color: sel ? Colors.white : Colors.black.withOpacity(0.08),
            width: sel ? 2.5 : 1,
          ),
          boxShadow: !appState.notAiUi && (sel) ? [_notAiBoxShadow(color: c.withOpacity(0.5), blurRadius: 10)]
              : null,
        ),
        child: sel
            ? Icon(
                Icons.check_rounded,
                color: Colors.white,
                size: 20,
                shadows: appState.notAiUi
                    ? const []
                    : const [Shadow(color: Colors.black45, blurRadius: 3)],
              )
            : null,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final custom = appState.customColors.map((v) => Color(v)).toList();
    final bottomInset = MediaQuery.viewInsetsOf(context).bottom;
    return SingleChildScrollView(
      padding: EdgeInsets.fromLTRB(kP, 14, kP, math.max(bottomInset, 16)),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Center(
            child: Container(
              width: 36,
              height: 4,
              decoration: BoxDecoration(
                color: Colors.grey.withOpacity(0.3),
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
          ),
          const SizedBox(height: 16),
          Text(
            widget.title,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 17,
              fontWeight: FontWeight.w800,
            ),
          ),
          const SizedBox(height: 16),
          Text('СТАНДАРТНЫЕ', style: _T.section),
          const SizedBox(height: 8),
          Wrap(
            spacing: 10,
            runSpacing: 10,
            children: _palette.map((v) => _swatch(Color(v))).toList(),
          ),
          if (custom.isNotEmpty) ...[
            const SizedBox(height: 16),
            Text('СВОИ  ·  долгое нажатие — удалить', style: _T.section),
            const SizedBox(height: 8),
            Wrap(
              spacing: 10,
              runSpacing: 10,
              children: custom.map((c) => _swatch(c, custom: true)).toList(),
            ),
          ],
          const SizedBox(height: 16),
          Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _hexCtrl,
                  maxLength: 8,
                  textCapitalization: TextCapitalization.characters,
                  style: GoogleFonts.plusJakartaSans(fontSize: 14),
                  decoration: const InputDecoration(
                    hintText: 'FF9F0A',
                    prefixText: '#',
                    counterText: '',
                    isDense: true,
                    contentPadding: EdgeInsets.symmetric(
                      horizontal: 12,
                      vertical: 12,
                    ),
                  ),
                ),
              ),
              const SizedBox(width: 10),
              ElevatedButton(
                onPressed: _addHex,
                style: ElevatedButton.styleFrom(
                  backgroundColor: appState.accent,
                  foregroundColor: Colors.white,
                  elevation: 0,
                  padding: const EdgeInsets.symmetric(
                    vertical: 13,
                    horizontal: 16,
                  ),
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(_uiRadius(kR)),
                  ),
                ),
                child: Text(
                  'Добавить',
                  style: GoogleFonts.plusJakartaSans(
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _StatCard extends StatelessWidget {
  final IconData icon;
  final Color iconColor;
  final String title, value;
  final bool wide;
  const _StatCard(
    this.icon,
    this.iconColor,
    this.title,
    this.value, {
    this.wide = false,
  });
  @override
  Widget build(BuildContext context) => Container(
    width: wide ? double.infinity : null,
    padding: const EdgeInsets.all(kP),
    decoration: BoxDecoration(
      color: Theme.of(context).cardColor,
      borderRadius: BorderRadius.circular(_uiRadius(kR)),
    
      border: appState.notAiUi
          ? Border.all(
              color: appState.themeMode == 2 ? Colors.black12 : Colors.white12,
              width: 0.7,
            )
          : null,
        ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Container(
          padding: const EdgeInsets.all(8),
          decoration: BoxDecoration(
            color: iconColor.withOpacity(0.12),
            borderRadius: BorderRadius.circular(_uiRadius(kRs)),
          ),
          child: Icon(icon, color: iconColor, size: 18),
        ),
        const SizedBox(height: 10),
        FittedBox(
          fit: BoxFit.scaleDown,
          alignment: Alignment.centerLeft,
          child: Text(value, style: _T.statValue),
        ),
        const SizedBox(height: 2),
        Text(title, style: _T.statTitle),
      ],
    ),
  );
}

class _ShareMetricRow extends StatelessWidget {
  final IconData icon;
  final Color iconColor;
  final String label, value;
  const _ShareMetricRow(this.icon, this.iconColor, this.label, this.value);
  @override
  Widget build(BuildContext context) => Row(
    children: [
      Container(
        padding: const EdgeInsets.all(8),
        decoration: BoxDecoration(
          color: iconColor.withOpacity(0.12),
          borderRadius: BorderRadius.circular(_uiRadius(kRs)),
        ),
        child: Icon(icon, color: iconColor, size: 18),
      ),
      const SizedBox(width: 14),
      Expanded(
        child: Text(
          label,
          style: GoogleFonts.plusJakartaSans(
            fontSize: 14,
            color: Colors.grey,
            fontWeight: FontWeight.w500,
          ),
        ),
      ),
      Text(
        value,
        style: GoogleFonts.plusJakartaSans(
          fontSize: 22,
          fontWeight: FontWeight.w800,
        ),
      ),
    ],
  );
}

class _ShareOptionTile extends StatelessWidget {
  final IconData icon;
  final Color color;
  final String title, sub;
  final VoidCallback onTap;
  const _ShareOptionTile({
    required this.icon,
    required this.color,
    required this.title,
    required this.sub,
    required this.onTap,
  });
  @override
  Widget build(BuildContext context) => GestureDetector(
    onTap: onTap,
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 13),
      decoration: BoxDecoration(
        color: color.withOpacity(0.08),
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        border: Border.all(color: color.withOpacity(0.18)),
      ),
      child: Row(
        children: [
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(
              color: color.withOpacity(0.14),
              borderRadius: BorderRadius.circular(_uiRadius(kRs)),
            ),
            child: Icon(icon, color: color, size: 20),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 15,
                    fontWeight: FontWeight.w700,
                  ),
                ),
                Text(
                  sub,
                  style: GoogleFonts.plusJakartaSans(
                    color: Colors.grey,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
          ),
          Icon(Icons.arrow_forward_ios_rounded, color: color, size: 15),
        ],
      ),
    ),
  );
}

// ══════════════════════════════════════════════════════════
// ГЛОБАЛЬНЫЙ РОУТЕР И ДИАЛОГИ
// ══════════════════════════════════════════════════════════
/// Кнопка «Назад» в рамке (включается в настройках).
const kSubRouteName = 'sub-page';

Widget? _bkLeading(BuildContext context) =>
    appState.wrapBackButton &&
        ModalRoute.of(context)?.settings.name == kSubRouteName
    ? const _WrappedBack()
    : null;

class _WrappedBack extends StatelessWidget {
  const _WrappedBack();
  @override
  Widget build(BuildContext context) {
    if (!Navigator.canPop(context)) return const SizedBox.shrink();
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Center(
      child: Padding(
        padding: const EdgeInsets.only(left: 8),
        child: SizedBox(
          width: 36,
          height: 36,
          child: Material(
            color: isDark
                ? Colors.white.withOpacity(0.06)
                : Colors.black.withOpacity(0.04),
            borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
            clipBehavior: Clip.antiAlias,
            child: IconButton(
              padding: EdgeInsets.zero,
              iconSize: 18,
              icon: Icon(
                appState.isIOS ? CupertinoIcons.back : Icons.arrow_back_rounded,
                color: appState.accent,
              ),
              onPressed: () => Navigator.maybePop(context),
            ),
          ),
        ),
      ),
    );
  }
}

/// Иконка действия в шапке; при включённом переключателе обводится рамкой.
Widget _bkIconButton(
  BuildContext context, {
  String? tooltip,
  required Widget icon,
  required VoidCallback onPressed,
}) {
  if (!appState.wrapBackButton) {
    return IconButton(tooltip: tooltip, icon: icon, onPressed: onPressed);
  }
  final isDark = Theme.of(context).brightness == Brightness.dark;
  return Center(
    child: Padding(
      padding: const EdgeInsets.only(right: 8),
      child: SizedBox(
        width: 36,
        height: 36,
        child: Material(
          color: isDark
              ? Colors.white.withOpacity(0.06)
              : Colors.black.withOpacity(0.04),
          borderRadius: BorderRadius.circular(_uiRadius(kRs + 2)),
          clipBehavior: Clip.antiAlias,
          child: IconButton(
            padding: EdgeInsets.zero,
            iconSize: 18,
            tooltip: tooltip,
            icon: icon,
            onPressed: onPressed,
          ),
        ),
      ),
    ),
  );
}

Route _route(Widget page) {
  if (appState.disableAnimations) {
    return PageRouteBuilder(
      pageBuilder: (context, animation, secondaryAnimation) => page,
      transitionDuration: Duration.zero,
      reverseTransitionDuration: Duration.zero,
      settings: const RouteSettings(name: kSubRouteName),
    );
  }
  if (appState.isIOS) {
    return CupertinoPageRoute(
      builder: (context) => page,
      settings: const RouteSettings(name: kSubRouteName),
    );
  }
  return MaterialPageRoute(
    builder: (context) => page,
    settings: const RouteSettings(name: kSubRouteName),
  );
}

Future<bool> _confirm(
  BuildContext context, {
  required String title,
  required String message,
  String confirm = 'Удалить',
}) async {
  if (appState.isIOS && !appState.notAiUi) {
    final ok = await showCupertinoDialog<bool>(
      context: context,
      builder: (dlg) => CupertinoAlertDialog(
        title: Text(title),
        content: Padding(
          padding: const EdgeInsets.only(top: 6),
          child: Text(
            message,
            style: const TextStyle(fontSize: 13, height: 1.3),
          ),
        ),
        actions: [
          CupertinoDialogAction(
            isDefaultAction: true,
            onPressed: () => Navigator.pop(dlg, false),
            child: const Text('Отмена'),
          ),
          CupertinoDialogAction(
            isDestructiveAction: true,
            onPressed: () => Navigator.pop(dlg, true),
            child: Text(confirm),
          ),
        ],
      ),
    );
    return ok == true;
  }
  final ok = await showDialog<bool>(
    context: context,
    builder: (dlg) => AlertDialog(
      backgroundColor: Theme.of(context).cardColor,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(_uiRadius(kRl))),
      title: Text(
        title,
        style: GoogleFonts.plusJakartaSans(
          fontSize: 17,
          fontWeight: FontWeight.w800,
        ),
      ),
      content: Text(
        message,
        style: GoogleFonts.plusJakartaSans(color: Colors.grey, fontSize: 14),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(dlg, false),
          child: Text(
            'Отмена',
            style: GoogleFonts.plusJakartaSans(
              color: Colors.grey,
              fontWeight: FontWeight.w600,
            ),
          ),
        ),
        TextButton(
          onPressed: () => Navigator.pop(dlg, true),
          child: Text(
            confirm,
            style: GoogleFonts.plusJakartaSans(
              color: appState.cDropped,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
      ],
    ),
  );
  return ok == true;
}

class _DashedBorderPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = appState.accent.withOpacity(0.4)
      ..strokeWidth = 1.5
      ..style = PaintingStyle.stroke;
    const dashW = 6.0;
    const gapW = 4.0;
    final r = Radius.circular(_uiRadius(kR + 4));
    final path = Path()
      ..addRRect(
        RRect.fromRectAndRadius(
          Rect.fromLTWH(0, 0, size.width, size.height),
          r,
        ),
      );
    final metric = path.computeMetrics().first;
    double dist = 0;
    while (dist < metric.length) {
      final end = (dist + dashW).clamp(0.0, metric.length);
      canvas.drawPath(metric.extractPath(dist, end), paint);
      dist += dashW + gapW;
    }
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

// ── выбор вида карточки «Подробно по форматам» ──
class _FormatDetailStylePicker extends StatelessWidget {
  const _FormatDetailStylePicker();
  static const _opts = <(int, String, String)>[
    (0, 'Обычный', 'Крупные карточки: слова, полоса и все статусы'),
    (1, 'Компакт', 'Одна строка на формат, статусы подписаны под полосой'),
    (2, 'Плитки', 'Две колонки: число, полоса и цифры статусов'),
  ];
  @override
  Widget build(BuildContext context) => ListenableBuilder(
    listenable: appState,
    builder: (context, _) => Padding(
      padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 9),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Вид «Подробно по форматам»',
            style: GoogleFonts.plusJakartaSans(
              fontSize: 14,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: 2),
          Text(
            _opts[appState.formatDetailStyle.clamp(0, 2).toInt()].$3,
            style: _T.meta,
          ),
          const SizedBox(height: 8),
          Wrap(
            spacing: 6,
            runSpacing: 6,
            children: [
              for (final o in _opts)
                ChoiceChip(
                  label: Text(o.$2),
                  selected: appState.formatDetailStyle == o.$1,
                  selectedColor: appState.accent.withOpacity(0.2),
                  onSelected: (_) => appState.setFormatDetailStyle(o.$1),
                ),
            ],
          ),
          if (appState.formatDetailStyle == 1) ...[
            const SizedBox(height: 4),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              dense: true,
              activeColor: appState.accent,
              title: Text('Без иконок', style: _T.radioTitle),
              subtitle: Text(
                'Скрыть иконки слева от названия формата',
                style: _T.radioSub,
              ),
              value: appState.formatCompactHideIcons,
              onChanged: appState.toggleFormatCompactHideIcons,
            ),
            if (!appState.formatCompactHideIcons)
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                dense: true,
                activeColor: appState.accent,
                title: Text('Иконки в рамке', style: _T.radioTitle),
                subtitle: Text(
                  'Иконка в рамке, как у кнопок «Назад» и шапки',
                  style: _T.radioSub,
                ),
                value: appState.formatCompactBoxIcons,
                onChanged: appState.toggleFormatCompactBoxIcons,
              ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              dense: true,
              activeColor: appState.accent,
              title: Text('Без числа тайтлов', style: _T.radioTitle),
              subtitle: Text(
                'Скрыть число тайтлов справа в строке',
                style: _T.radioSub,
              ),
              value: appState.formatCompactHideCount,
              onChanged: appState.toggleFormatCompactHideCount,
            ),
            if (!appState.formatCompactHideCount)
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                dense: true,
                activeColor: appState.accent,
                title: Text('Число в рамке', style: _T.radioTitle),
                subtitle: Text(
                  'Число тайтлов в рамке, как у кнопок шапки',
                  style: _T.radioSub,
                ),
                value: appState.formatCompactBoxCount,
                onChanged: appState.toggleFormatCompactBoxCount,
              ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              dense: true,
              activeColor: appState.accent,
              title: Text('Серии/Синглы', style: _T.radioTitle),
              subtitle: Text(
                'Серии и синглы одной строкой «Серии/Синглы»',
                style: _T.radioSub,
              ),
              value: appState.formatCompactMergePrint,
              onChanged: appState.toggleFormatCompactMergePrint,
            ),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              dense: true,
              activeColor: appState.accent,
              title: Text('Печатное и веб', style: _T.radioTitle),
              subtitle: Text(
                'Серии и синглы одной строкой «Печатное», веб-новеллы — «Веб»',
                style: _T.radioSub,
              ),
              value: appState.formatCompactPrintNames,
              onChanged: appState.toggleFormatCompactPrintNames,
            ),
          ],
        ],
      ),
    ),
  );
}

// ── выбор вида экрана тайтла ──
class _TitleStylePicker extends StatelessWidget {
  const _TitleStylePicker();
  static const _opts = <(int, String, String)>[
    (0, 'Классический', 'Обложка по центру, плитки и блоки ниже'),
    (1, 'Постер', 'Большая обложка с градиентом, название поверх'),
    (2, 'Компактный', 'Маленькая обложка слева, данные справа'),
    (3, 'Список', 'Шапка в одну строку и данные таблицей'),
    (4, 'Простой', 'Маленькая обложка, название и данные списком'),
  ];
  @override
  Widget build(BuildContext context) =>
      ListenableBuilder(listenable: appState, builder: (context, _) => _body());

  Widget _body() => Padding(
    padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 9),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Вид экрана тайтла',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          _opts[appState.titleDetailsStyle.clamp(0, 4).toInt()].$3,
          style: _T.meta,
        ),
        const SizedBox(height: 8),
        Wrap(
          spacing: 6,
          runSpacing: 6,
          children: [
            for (final o in _opts)
              ChoiceChip(
                label: Text(o.$2),
                selected: appState.titleDetailsStyle == o.$1,
                selectedColor: appState.accent.withOpacity(0.2),
                onSelected: (_) => appState.setTitleDetailsStyle(o.$1),
              ),
          ],
        ),
        if (appState.titleDetailsStyle == 3) ...[
          const SizedBox(height: 4),
          SwitchListTile(
            contentPadding: EdgeInsets.zero,
            dense: true,
            activeColor: appState.accent,
            title: Text('Упрощённый список', style: _T.radioTitle),
            subtitle: Text(
              'Прогресс строкой, причина брошено внутри таблицы',
              style: _T.radioSub,
            ),
            value: appState.compactListTitle,
            onChanged: appState.toggleCompactListTitle,
          ),
        ],
      ],
    ),
  );
}

// ── объединённый блок: вид экрана тайтла + вид полос по томам ──
class _MergedStylePicker extends StatelessWidget {
  const _MergedStylePicker();
  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      const _TitleStylePicker(),
      Divider(
        height: 1,
        indent: kP,
        endIndent: kP,
        color: Theme.of(context).dividerColor,
      ),
      const _BreakdownStylePicker(),
    ],
  );
}

// ── выбор вида полос по томам на экране тайтла ──
class _BreakdownStylePicker extends StatelessWidget {
  const _BreakdownStylePicker();
  static const _opts = <(int, String, String)>[
    (0, 'Фиолетовые', 'Классические полосы в цвете серии'),
    (1, 'Бесцветные', 'Полосы в нейтральном сером'),
    (2, 'Колонки', 'Столбцы по томам, прокрутка вбок'),
    (3, 'Плитки', 'Плитки, чем больше слов, тем ярче фон'),
    (4, 'Пилюли', 'Градиентные полосы со скруглёнными концами'),
    (5, 'Минимал · таблица', 'Таблица без полос: том, слова и доля'),
    (6, 'Точки', 'Ряд точек, закрашенных по объёму тома'),
    (7, 'Кольца', 'Маленькие кольца прогресса по каждому тому'),
    (8, 'Сетка', 'Ячейки с тонкой рамкой и крупными цифрами'),
    (9, 'Цифры', 'Только число слов крупным светлым шрифтом'),
  ];
  @override
  Widget build(BuildContext context) =>
      ListenableBuilder(listenable: appState, builder: (context, _) => _body());

  Widget _body() => Padding(
    padding: const EdgeInsets.symmetric(horizontal: kP, vertical: 9),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Вид полос по томам',
          style: GoogleFonts.plusJakartaSans(
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
        const SizedBox(height: 2),
        Text(
          _opts[appState.breakdownStyle.clamp(0, 9).toInt()].$3,
          style: _T.meta,
        ),
        const SizedBox(height: 8),
        Wrap(
          spacing: 6,
          runSpacing: 6,
          children: [
            for (final o in _opts)
              ChoiceChip(
                label: Text(o.$2),
                selected: appState.breakdownStyle == o.$1,
                selectedColor: appState.accent.withOpacity(0.2),
                onSelected: (_) => appState.setBreakdownStyle(o.$1),
              ),
          ],
        ),
      ],
    ),
  );
}

// ══════════════════════════════════════════════════════════
// НОВЫЕ ВИДЫ КАРТОЧЕК (17–19)
// ══════════════════════════════════════════════════════════

/// Общая рамка новых карточек: отступы, нажатие и долгое нажатие как у остальных.
class _NewCardFrame extends StatelessWidget {
  final Book book;
  final Widget child;
  final Decoration? decoration;
  const _NewCardFrame({
    required this.book,
    required this.child,
    this.decoration,
  });
  @override
  Widget build(BuildContext context) => GestureDetector(
    onTap: () => _openBookFromCard(context, book),
    onLongPress: () => _confirmDelete(context, book),
    child: Container(
      margin: const EdgeInsets.symmetric(horizontal: kP, vertical: 4),
      clipBehavior: Clip.antiAlias,
      decoration:
          decoration ??
          BoxDecoration(
            color: Theme.of(context).cardColor,
            borderRadius: BorderRadius.circular(_uiRadius(kR)),
          ),
      child: child,
    ),
  );
}

/// Строка метрик для новых карточек: слова, томы или концовки.
String _newCardMetrics(Book book) {
  final vol = book.volumeLabel();
  return [
    if (book.isVN)
      book.endingsLabel()
    else if (book.isAudio)
      '${book.effectiveVolumes} томов'
    else
      '${fmtNum(book.effectiveWords)} сл.',
    if (!book.isVN &&
        !book.isAudio &&
        (book.countVolumes || book.isHybridFormat) &&
        vol.isNotEmpty)
      vol,
  ].join('  ·  ');
}

/// 17 — «Корешок»: цветная полоса статуса вдоль карточки, как корешок книги.
class BookCardSpine extends StatelessWidget {
  final Book book;
  const BookCardSpine({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    return _NewCardFrame(
      book: book,
      child: IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              width: 30,
              color: sc,
              alignment: Alignment.center,
              child: RotatedBox(
                quarterTurns: 3,
                child: appState.showStatusLabel
                    ? Text(
                        book.status.label,
                        maxLines: 1,
                        style: _T.statusMeta.copyWith(color: Colors.white),
                      )
                    : const SizedBox.shrink(),
              ),
            ),
            Expanded(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(12, 12, kP, 12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      book.title,
                      style: _T.cardTitle,
                      maxLines: appState.cardTitleLines,
                      overflow: TextOverflow.ellipsis,
                    ),
                    const SizedBox(height: 5),
                    Text(
                      _newCardMetrics(book),
                      style: _T.meta,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// 18 — «Сегменты»: прогресс делится на 10 блоков, сверху процент.
class BookCardSegments extends StatelessWidget {
  final Book book;
  const BookCardSegments({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        (prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0))
            .clamp(0.0, 1.0)
            .toDouble();
    final color = prog?.color ?? sc;
    final filled = (value * 10).round();
    return _NewCardFrame(
      book: book,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 12, 14, 12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(
                    book.title,
                    style: _T.cardTitle,
                    maxLines: appState.cardTitleLines,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  '${(value * 100).round()}%',
                  style: GoogleFonts.plusJakartaSans(
                    fontSize: 13,
                    fontWeight: FontWeight.w800,
                    color: color,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 9),
            Row(
              children: [
                for (var i = 0; i < 10; i++) ...[
                  if (i > 0) const SizedBox(width: 3),
                  Expanded(
                    child: Container(
                      height: 6,
                      decoration: BoxDecoration(
                        color: i < filled ? color : color.withOpacity(0.14),
                        borderRadius: BorderRadius.circular(_uiRadius(2)),
                      ),
                    ),
                  ),
                ],
              ],
            ),
            const SizedBox(height: 8),
            Row(
              children: [
                if (appState.showStatusLabel)
                  Text(
                    book.status.label,
                    style: _T.statusMeta.copyWith(color: sc),
                  ),
                if (appState.showStatusLabel) const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    _newCardMetrics(book),
                    style: _T.meta,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

/// 19 — «Мягкий градиент»: фон плавно переходит от цвета статуса к цвету карточки.
class BookCardSoft extends StatelessWidget {
  final Book book;
  const BookCardSoft({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final card = Theme.of(context).cardColor;
    final fmt = _cardFormatTag(book);
    final ratingStr = appState.enableRating
        ? book.getRatingDisplay(appState.ratingScale)
        : '';
    return _NewCardFrame(
      book: book,
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(_uiRadius(kR)),
        gradient: appState.notAiUi ? null : LinearGradient(
          begin: Alignment.centerLeft,
          end: Alignment.centerRight,
          colors: [sc.withOpacity(0.22), card],
        ),
      ),
      child: Padding(
        padding: const EdgeInsets.fromLTRB(kP, 13, kP, 13),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                if (appState.showStatusLabel)
                  Text(
                    book.status.label,
                    style: _T.statusMeta.copyWith(color: sc),
                  ),
                if (fmt != null) ...[
                  const SizedBox(width: 6),
                  _Badge(fmt.$1, fmt.$2),
                ],
                const Spacer(),
                if (ratingStr.isNotEmpty)
                  Text(
                    ratingStr,
                    style: _T.ratingBadge.copyWith(color: appState.accent),
                  ),
              ],
            ),
            const SizedBox(height: 7),
            Text(
              book.title,
              style: _T.cardTitle,
              maxLines: appState.cardTitleLines,
              overflow: TextOverflow.ellipsis,
            ),
            const SizedBox(height: 4),
            Text(
              _newCardMetrics(book),
              style: _T.meta,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ],
        ),
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// МИНИМАЛИСТИЧНЫЕ ВИДЫ КАРТОЧЕК (20–21)
// ══════════════════════════════════════════════════════════

/// Плоская рамка: без фона, только тонкий разделитель снизу.
class _FlatCardFrame extends StatelessWidget {
  final Book book;
  final Widget child;
  const _FlatCardFrame({required this.book, required this.child});
  @override
  Widget build(BuildContext context) => GestureDetector(
    behavior: HitTestBehavior.opaque,
    onTap: () => _openBookFromCard(context, book),
    onLongPress: () => _confirmDelete(context, book),
    child: Container(
      margin: const EdgeInsets.symmetric(horizontal: kP),
      padding: const EdgeInsets.symmetric(vertical: 13),
      decoration: BoxDecoration(
        border: Border(
          bottom: BorderSide(color: Colors.grey.withOpacity(0.18)),
        ),
      ),
      child: child,
    ),
  );
}

/// 20 — «Минимал · цифра»: точка статуса, название и крупная светлая цифра справа.
class BookCardFlatNum extends StatelessWidget {
  final Book book;
  const BookCardFlatNum({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final String big;
    if (book.isVN) {
      big = '${book.endingsRead ?? 0}';
    } else if (book.isAudio) {
      big = '${book.effectiveVolumes}';
    } else {
      big = fmtNum(book.effectiveWords);
    }
    return _FlatCardFrame(
      book: book,
      child: Row(
        children: [
          Container(
            width: 7,
            height: 7,
            decoration: BoxDecoration(color: sc, shape: BoxShape.circle),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  book.title,
                  style: _T.cardTitle,
                  maxLines: appState.cardTitleLines,
                  overflow: TextOverflow.ellipsis,
                ),
                if (appState.showStatusLabel) ...[
                  const SizedBox(height: 3),
                  Text(book.status.label, style: _T.meta),
                ],
              ],
            ),
          ),
          const SizedBox(width: 10),
          Text(
            big,
            style: GoogleFonts.plusJakartaSans(
              fontSize: 17,
              fontWeight: FontWeight.w300,
              letterSpacing: -0.4,
            ),
          ),
        ],
      ),
    );
  }
}

/// 21 — «Минимал · полоска»: название, метка статуса и тонкая полоска прогресса.
class BookCardFlatLine extends StatelessWidget {
  final Book book;
  const BookCardFlatLine({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        (prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0))
            .clamp(0.0, 1.0)
            .toDouble();
    final color = prog?.color ?? sc;
    return _FlatCardFrame(
      book: book,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  book.title,
                  style: _T.cardTitle,
                  maxLines: appState.cardTitleLines,
                  overflow: TextOverflow.ellipsis,
                ),
              ),
              if (appState.showStatusLabel) ...[
                const SizedBox(width: 8),
                Text(
                  book.status.label,
                  style: _T.statusMeta.copyWith(color: sc),
                ),
              ],
            ],
          ),
          const SizedBox(height: 8),
          ClipRRect(
            borderRadius: BorderRadius.circular(_uiRadius(1)),
            child: LinearProgressIndicator(
              value: value,
              minHeight: 2,
              backgroundColor: color.withOpacity(0.12),
              valueColor: AlwaysStoppedAnimation(color),
            ),
          ),
        ],
      ),
    );
  }
}

// ══════════════════════════════════════════════════════════
// ОБНОВЛЁННЫЙ ИНТЕРФЕЙС: КОМПАКТНЫЕ СТРОКИ «ЦИФРЫ» И «СЕГМЕНТЫ»
// ══════════════════════════════════════════════════════════

/// Строка без фона: полоска статуса слева и разделитель снизу.
class _NewRowFrame extends StatelessWidget {
  final Book book;
  final Widget child;
  final double vPad;
  const _NewRowFrame({required this.book, required this.child, this.vPad = 12});
  @override
  Widget build(BuildContext context) => GestureDetector(
    behavior: HitTestBehavior.opaque,
    onTap: () => _openBookFromCard(context, book),
    onLongPress: () => _confirmDelete(context, book),
    child: Container(
      margin: const EdgeInsets.symmetric(horizontal: kP),
      padding: EdgeInsets.symmetric(vertical: vPad),
      decoration: BoxDecoration(
        border: Border(
          bottom: BorderSide(color: Theme.of(context).dividerColor),
        ),
      ),
      child: IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              width: 3,
              decoration: BoxDecoration(
                color: book.status.color,
                borderRadius: BorderRadius.circular(_uiRadius(2)),
              ),
            ),
            const SizedBox(width: 12),
            Expanded(child: child),
          ],
        ),
      ),
    ),
  );
}

/// Название и подпись статуса для обновлённых строк.
Widget _newTitleBlock(Book book) => Column(
  crossAxisAlignment: CrossAxisAlignment.start,
  mainAxisSize: MainAxisSize.min,
  children: [
    Text(
      book.title,
      style: _T.newTitle,
      maxLines: appState.cardTitleLines,
      overflow: TextOverflow.ellipsis,
    ),
    if (appState.showStatusLabel) ...[
      const SizedBox(height: 3),
      Text(
        book.status.label,
        style: _T.statusMeta.copyWith(color: book.status.color),
      ),
    ],
  ],
);

/// «Цифры»: название и статус слева, крупное число с подписью справа.
class BookCardNewNum extends StatelessWidget {
  final Book book;
  const BookCardNewNum({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final String value;
    final String unit;
    if (book.isVN) {
      value = '${book.endingsRead ?? 0}';
      unit = 'концовок';
    } else if (book.isAudio) {
      value = '${book.effectiveVolumes}';
      unit = 'томов';
    } else {
      value = fmtNum(book.effectiveWords);
      unit = 'слов';
    }
    return _NewRowFrame(
      book: book,
      child: Row(
        children: [
          Expanded(child: _newTitleBlock(book)),
          const SizedBox(width: kP),
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(value, style: _T.newNumber),
              Text(unit, style: _T.newUnit),
            ],
          ),
        ],
      ),
    );
  }
}

/// «Сегменты»: процент сверху справа, десять блоков прогресса, метрики под ними.
class BookCardNewSegments extends StatelessWidget {
  final Book book;
  const BookCardNewSegments({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final sc = book.status.color;
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        (prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0))
            .clamp(0.0, 1.0)
            .toDouble();
    final color = prog?.color ?? sc;
    final filled = (value * 10).round();
    return _NewRowFrame(
      book: book,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  book.title,
                  style: _T.newTitle,
                  maxLines: appState.cardTitleLines,
                  overflow: TextOverflow.ellipsis,
                ),
              ),
              const SizedBox(width: 8),
              Text(
                '${(value * 100).round()}%',
                style: _T.newPercent.copyWith(color: color),
              ),
            ],
          ),
          const SizedBox(height: 8),
          Row(
            children: [
              for (var i = 0; i < 10; i++) ...[
                if (i > 0) const SizedBox(width: 3),
                Expanded(
                  child: Container(
                    height: 4,
                    decoration: BoxDecoration(
                      color: i < filled ? color : color.withOpacity(0.16),
                      borderRadius: BorderRadius.circular(_uiRadius(2)),
                    ),
                  ),
                ),
              ],
            ],
          ),
          const SizedBox(height: 6),
          Row(
            children: [
              if (appState.showStatusLabel) ...[
                Text(
                  book.status.label,
                  style: _T.statusMeta.copyWith(color: sc),
                ),
                const SizedBox(width: 8),
              ],
              Expanded(
                child: Text(
                  _newCardMetrics(book),
                  style: _T.newUnit,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

/// «Компактная»: одна строка — название, статус и процент, без лишних отступов.
class BookCardNewCompact extends StatelessWidget {
  final Book book;
  const BookCardNewCompact({super.key, required this.book});
  @override
  Widget build(BuildContext context) {
    final prog = BookCardDetailed(book: book)._progress;
    final value =
        (prog?.value ?? (book.status == BookStatus.completed ? 1.0 : 0.0))
            .clamp(0.0, 1.0)
            .toDouble();
    final color = prog?.color ?? book.status.color;
    return _NewRowFrame(
      book: book,
      vPad: 9,
      child: Row(
        children: [
          Expanded(
            child: Text(
              book.title,
              style: _T.newTitle.copyWith(fontSize: 14),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
          if (appState.showStatusLabel) ...[
            const SizedBox(width: 8),
            Text(
              book.status.label,
              style: _T.statusMeta.copyWith(color: book.status.color),
            ),
          ],
          const SizedBox(width: 10),
          Text(
            '${(value * 100).round()}%',
            style: _T.newPercent.copyWith(color: color),
          ),
        ],
      ),
    );
  }
}
