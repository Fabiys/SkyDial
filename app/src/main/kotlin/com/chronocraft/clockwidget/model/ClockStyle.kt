package com.chronocraft.clockwidget.model

import android.content.Context
import android.graphics.Color
import android.os.Build
import org.json.JSONObject

enum class ClockCategory(val titleRu: String) {
    ALL("Все"),
    DIGITAL("Цифровые"),
    WEATHER("Погода 7д"),
    ANALOG("Аналоговые"),
    RETRO("Ретро"),
    NEON("Неон"),
    TYPOGRAPHY("Типографика")
}

enum class ClockRenderMode {
    NATIVE_DIGITAL,
    NATIVE_ANALOG,
    PROCEDURAL_CANVAS
}

enum class ClockFontStyle(val titleRu: String, val sample: String) {
    MODERN_SANS("Модерн", "12:45"),
    BOLD_DISPLAY("Жирный", "12:45"),
    LIGHT_THIN("Тонкий", "12:45"),
    CLASSIC_SERIF("Антиква", "12:45"),
    TECH_MONO("Моно", "12:45"),
    ORBITRON("Футуризм", "12:45"),
    BEBAS("Постер", "12:45"),
    AUDIOWIDE("Сай-фай", "12:45"),
    COMFORTAA("Округлый", "12:45"),
    CINZEL("Имперский", "12:45"),
    OSWALD("Узкий", "12:45"),
    RIGHTEOUS("Ретро-поп", "12:45"),
    RAJDHANI("Техно", "12:45"),
    PIXEL("Пиксель", "12:45"),
    RUSSO_ONE("Руссо", "12:45"),
    JURA("Юра", "12:45"),
    POIRET_ONE("Ар-Деко", "12:45"),
    LOBSTER("Лобстер", "12:45"),
    CAVEAT("Рукопись", "12:45"),
    KELLY_SLAB("Чеканка", "12:45"),
    RUBIK_MONO("Блок", "12:45"),
    UNBOUNDED("Широкий", "12:45"),
    TEKTUR("Кибер", "12:45"),
    PACIFICO("Каллиграф", "12:45")
}

enum class AlarmIconStyle(val titleRu: String, val glyph: String, val isMono: Boolean = false) {
    ALARM_CLOCK("Будильник", "⏰"),
    BELL("Колокольчик", "🔔"),
    WATCH("Часы", "⌚"),
    MOON("Сон", "🌙"),
    MONO_ALARM("Будильник (моно)", "", isMono = true),
    MONO_BELL("Колокольчик (моно)", "", isMono = true),
    MONO_BOLT("Молния (моно)", "", isMono = true),
    MONO_STAR("Звезда (моно)", "", isMono = true),
    MONO_MOON("Луна (моно)", "", isMono = true),
    NONE("Без значка", "")
}

enum class WidgetClickAction(val titleRu: String, val subtitleRu: String) {
    OPEN_ALARM("Будильник и часы", "Открывает системное приложение часов"),
    OPEN_CONFIG("Настройка виджета", "Быстро открывает редактор этого виджета"),
    OPEN_CALENDAR("Календарь", "Открывает календарь на сегодняшней дате")
}

enum class WeatherClickAction(val titleRu: String, val subtitleRu: String) {
    OPEN_APP_WEATHER("Встроенная погода", "Открывает вкладку «Погода» в приложении"),
    OPEN_YANDEX_BROWSER("Яндекс.Погода в браузере", "Открывает прогноз на yandex.ru/pogoda"),
    REFRESH_WEATHER("Обновить погоду", "Мгновенно обновляет температуру на виджете")
}

enum class DateClickAction(val titleRu: String, val subtitleRu: String) {
    OPEN_CALENDAR("Календарь", "Открывает календарь на сегодняшней дате"),
    OPEN_ALARM("Будильник и часы", "Открывает системное приложение часов"),
    OPEN_CONFIG("Настройка виджета", "Быстро открывает редактор этого виджета"),
    DO_NOTHING("Ничего не делать", "Отключает действие при нажатии на дату")
}

enum class ClockStyle(
    val titleRu: String,
    val subtitleRu: String,
    val category: ClockCategory,
    val renderMode: ClockRenderMode,
    val defaultTextColor: Int,
    val defaultAccentColor: Int,
    val defaultBackgroundColor: Int,
    val defaultBgAlpha: Float,
    val defaultCornerRadiusDp: Float,
    val defaultFont: ClockFontStyle,
    val supportsDynamicDefault: Boolean = false,
    val defaultShowWeekly: Boolean = false
) {
    // --- DIGITAL / MODERN (11 styles) ---
    MATERIAL_YOU(
        titleRu = "Material You",
        subtitleRu = "Адаптивный стиль под цвета обоев Android",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFEADDFF.toInt(),
        defaultAccentColor = 0xFFD0BCFF.toInt(),
        defaultBackgroundColor = 0xFF211B2E.toInt(),
        defaultBgAlpha = 0.92f,
        defaultCornerRadiusDp = 32f,
        defaultFont = ClockFontStyle.BOLD_DISPLAY,
        supportsDynamicDefault = true
    ),
    AURORA_HOLO(
        titleRu = "Голограмма Аврора",
        subtitleRu = "Перламутрово-лаймовая светлая карточка с тёмными цифрами",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFF0A0C12.toInt(),
        defaultAccentColor = 0xFF3E359B.toInt(),
        defaultBackgroundColor = 0xFFC5FF9B.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.RAJDHANI
    ),
    LIQUID_GRADIENT(
        titleRu = "Жидкий градиент",
        subtitleRu = "Сочная меш-аура лайм и индиго с объёмным свечением",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFA8FF70.toInt(),
        defaultBackgroundColor = 0xFF2B1D8C.toInt(),
        defaultBgAlpha = 0.94f,
        defaultCornerRadiusDp = 30f,
        defaultFont = ClockFontStyle.BOLD_DISPLAY
    ),
    GLASSMORPHISM(
        titleRu = "Матовое стекло",
        subtitleRu = "Полупрозрачный блик, тонкая рамка и воздух",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFF9BE7FF.toInt(),
        defaultBackgroundColor = 0xFF1E293B.toInt(),
        defaultBgAlpha = 0.42f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.LIGHT_THIN
    ),
    IOS_DEPTH_CLEAN(
        titleRu = "Прозрачный Чистый",
        subtitleRu = "Воздушные цифры прямо поверх обоев без рамки и фона",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFE2E8F0.toInt(),
        defaultBackgroundColor = 0xFF000000.toInt(),
        defaultBgAlpha = 0.0f,
        defaultCornerRadiusDp = 0f,
        defaultFont = ClockFontStyle.COMFORTAA
    ),
    PIXEL_BOLD_PILL(
        titleRu = "Pixel Капсула",
        subtitleRu = "Овальная капсула в стиле Google Pixel с акцентной полосой",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFF7DD3FC.toInt(),
        defaultBackgroundColor = 0xFF131826.toInt(),
        defaultBgAlpha = 0.92f,
        defaultCornerRadiusDp = 40f,
        defaultFont = ClockFontStyle.BEBAS
    ),
    MINIMAL_LINE(
        titleRu = "Тонкая линия",
        subtitleRu = "Строгий тёмный блок с неоновой разделительной полосой",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFFA8FF70.toInt(),
        defaultBackgroundColor = 0xFF0F111A.toInt(),
        defaultBgAlpha = 0.88f,
        defaultCornerRadiusDp = 20f,
        defaultFont = ClockFontStyle.OSWALD
    ),
    AMOLED_PURE(
        titleRu = "AMOLED Чистый",
        subtitleRu = "Глубокий чёрный #000000 для экономии OLED-экрана",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFA8FF70.toInt(),
        defaultBackgroundColor = 0xFF000000.toInt(),
        defaultBgAlpha = 1.0f,
        defaultCornerRadiusDp = 26f,
        defaultFont = ClockFontStyle.ORBITRON
    ),
    NEUMORPH_DARK(
        titleRu = "Неоморфизм Тёмный",
        subtitleRu = "Мягкий рельефный объём в глубоких графитовых тонах",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFE2E8F0.toInt(),
        defaultAccentColor = 0xFF38BDF8.toInt(),
        defaultBackgroundColor = 0xFF1E222B.toInt(),
        defaultBgAlpha = 0.98f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.RAJDHANI
    ),
    NEUMORPH_LIGHT(
        titleRu = "Неоморфизм Светлый",
        subtitleRu = "Тактильная светлая керамика с мягкими тенями",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFF1E293B.toInt(),
        defaultAccentColor = 0xFF4F46E5.toInt(),
        defaultBackgroundColor = 0xFFE8ECF4.toInt(),
        defaultBgAlpha = 0.98f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.COMFORTAA
    ),
    SPORT_DASHBOARD(
        titleRu = "Спорт Спидометр",
        subtitleRu = "Приборная панель суперкара с дугой тахометра",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFFF3B30.toInt(),
        defaultBackgroundColor = 0xFF0D1017.toInt(),
        defaultBgAlpha = 0.95f,
        defaultCornerRadiusDp = 26f,
        defaultFont = ClockFontStyle.ORBITRON
    ),
    ORBIT_ARC(
        titleRu = "Орбитальные дуги",
        subtitleRu = "Футуристичные круговые шкалы часов и минут",
        category = ClockCategory.DIGITAL,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFF0F6FF.toInt(),
        defaultAccentColor = 0xFF38BDF8.toInt(),
        defaultBackgroundColor = 0xFF0D1526.toInt(),
        defaultBgAlpha = 0.88f,
        defaultCornerRadiusDp = 30f,
        defaultFont = ClockFontStyle.MODERN_SANS
    ),

    // --- NEON / CYBER (6 styles) ---
    NEON_CYBERPUNK(
        titleRu = "Неон Киберпанк",
        subtitleRu = "Светящийся контур, HUD-уголки и неоновая аура",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFF00F5FF.toInt(),
        defaultAccentColor = 0xFFFF2A85.toInt(),
        defaultBackgroundColor = 0xFF0A0D18.toInt(),
        defaultBgAlpha = 0.88f,
        defaultCornerRadiusDp = 20f,
        defaultFont = ClockFontStyle.AUDIOWIDE
    ),
    CYBER_GLITCH(
        titleRu = "Кибер Глитч",
        subtitleRu = "RGB-расщепление цифр и цифровые помехи киберпанка",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFFF2A85.toInt(),
        defaultBackgroundColor = 0xFF090A12.toInt(),
        defaultBgAlpha = 0.94f,
        defaultCornerRadiusDp = 22f,
        defaultFont = ClockFontStyle.ORBITRON
    ),
    MATRIX_RAIN(
        titleRu = "Матрица Код",
        subtitleRu = "Цифровой дождь символов на фоне светящегося времени",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF4ADE80.toInt(),
        defaultAccentColor = 0xFF86EFAC.toInt(),
        defaultBackgroundColor = 0xFF040D06.toInt(),
        defaultBgAlpha = 0.95f,
        defaultCornerRadiusDp = 20f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),
    VAPOR_CHROME(
        titleRu = "Хром 90-х",
        subtitleRu = "Металлический хромированный градиент и тёмный карбон",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFF38BDF8.toInt(),
        defaultBackgroundColor = 0xFF10121B.toInt(),
        defaultBgAlpha = 0.94f,
        defaultCornerRadiusDp = 24f,
        defaultFont = ClockFontStyle.AUDIOWIDE
    ),
    TERMINAL_HACKER(
        titleRu = "Терминал Linux",
        subtitleRu = "Консоль разработчика с моноширинным выводом и курсором",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF4ADE80.toInt(),
        defaultAccentColor = 0xFF22D3EE.toInt(),
        defaultBackgroundColor = 0xFF0A0E0C.toInt(),
        defaultBgAlpha = 0.94f,
        defaultCornerRadiusDp = 16f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),
    SYNTHWAVE(
        titleRu = "Синтвейв 80-х",
        subtitleRu = "Неоновый закат, ретро-сетка и хром-отблеск",
        category = ClockCategory.NEON,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFE6F7.toInt(),
        defaultAccentColor = 0xFFFF4FD8.toInt(),
        defaultBackgroundColor = 0xFF1A0B2E.toInt(),
        defaultBgAlpha = 0.92f,
        defaultCornerRadiusDp = 24f,
        defaultFont = ClockFontStyle.RIGHTEOUS
    ),

    // --- RETRO DIGITAL (7 styles) ---
    FLIP_CLOCK(
        titleRu = "Flip-часы",
        subtitleRu = "Классические механические перекидные карточки",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFF4F4F6.toInt(),
        defaultAccentColor = 0xFFFF6B35.toInt(),
        defaultBackgroundColor = 0xFF17181C.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 22f,
        defaultFont = ClockFontStyle.BEBAS
    ),
    NIXIE_TUBE(
        titleRu = "Лампы Nixie",
        subtitleRu = "Тёплое газоразрядное свечение в стеклянных колбах",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFF7A18.toInt(),
        defaultAccentColor = 0xFFFFC145.toInt(),
        defaultBackgroundColor = 0xFF130E0C.toInt(),
        defaultBgAlpha = 0.94f,
        defaultCornerRadiusDp = 24f,
        defaultFont = ClockFontStyle.LIGHT_THIN
    ),
    SEVEN_SEGMENT(
        titleRu = "7-сегментный LED",
        subtitleRu = "Винтажный цифровой дисплей с теневыми сегментами",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF39FF14.toInt(),
        defaultAccentColor = 0xFF00E5A0.toInt(),
        defaultBackgroundColor = 0xFF0B140E.toInt(),
        defaultBgAlpha = 0.95f,
        defaultCornerRadiusDp = 18f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),
    LED_RED_ALARM(
        titleRu = "Настольный LED",
        subtitleRu = "Классический красный электронный будильник под тёмным стеклом",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFF2438.toInt(),
        defaultAccentColor = 0xFFFF7582.toInt(),
        defaultBackgroundColor = 0xFF140709.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 20f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),
    CASIO_VINTAGE(
        titleRu = "Casio Retro",
        subtitleRu = "Легендарный ЖК-экран часов 80-х с индикаторами 24H и ALM",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF1A241A.toInt(),
        defaultAccentColor = 0xFFD93829.toInt(),
        defaultBackgroundColor = 0xFF9EB08E.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 18f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),
    DOT_MATRIX(
        titleRu = "Пиксельная матрица",
        subtitleRu = "Светодиодная точечная сетка в духе Nothing",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFF5F7FA.toInt(),
        defaultAccentColor = 0xFFFF3B30.toInt(),
        defaultBackgroundColor = 0xFF111215.toInt(),
        defaultBgAlpha = 0.92f,
        defaultCornerRadiusDp = 26f,
        defaultFont = ClockFontStyle.PIXEL
    ),
    NOTHING_GLASS(
        titleRu = "Nothing OS",
        subtitleRu = "Минималистичная капсула с фирменной красной точкой",
        category = ClockCategory.RETRO,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFFFF2D20.toInt(),
        defaultBackgroundColor = 0xFF16181D.toInt(),
        defaultBgAlpha = 0.86f,
        defaultCornerRadiusDp = 34f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),

    // --- TYPOGRAPHY DIGITAL (5 styles) ---
    OUTLINE_HOLLOW(
        titleRu = "Контурный Неон",
        subtitleRu = "Эффектные полые контурные цифры со свечением",
        category = ClockCategory.TYPOGRAPHY,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFA8FF70.toInt(),
        defaultAccentColor = 0xFF7BE3FF.toInt(),
        defaultBackgroundColor = 0xFF0E1019.toInt(),
        defaultBgAlpha = 0.88f,
        defaultCornerRadiusDp = 26f,
        defaultFont = ClockFontStyle.BEBAS
    ),
    BRUTALIST_CARD(
        titleRu = "Необрутализм",
        subtitleRu = "Дерзкая контрастная карточка с жирной чёрной обводкой",
        category = ClockCategory.TYPOGRAPHY,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFF0A0A0A.toInt(),
        defaultAccentColor = 0xFF111111.toInt(),
        defaultBackgroundColor = 0xFFD9FF54.toInt(),
        defaultBgAlpha = 1.0f,
        defaultCornerRadiusDp = 16f,
        defaultFont = ClockFontStyle.OSWALD
    ),
    SPLIT_DUOTONE(
        titleRu = "Дуотон Постер",
        subtitleRu = "Контрастная карточка 50/50 с крупными часами и минутами",
        category = ClockCategory.TYPOGRAPHY,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF0B0D14.toInt(),
        defaultAccentColor = 0xFFA8FF70.toInt(),
        defaultBackgroundColor = 0xFF131622.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 26f,
        defaultFont = ClockFontStyle.BEBAS
    ),
    STACKED_POSTER(
        titleRu = "Постерная типографика",
        subtitleRu = "Двухстрочный гигантский формат с контрастным акцентом",
        category = ClockCategory.TYPOGRAPHY,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFFFD166.toInt(),
        defaultBackgroundColor = 0xFF18181B.toInt(),
        defaultBgAlpha = 0.78f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.BOLD_DISPLAY
    ),
    EDITORIAL_SERIF(
        titleRu = "Журнальный Serif",
        subtitleRu = "Изящная антиква, тонкие линии и элегантная дата",
        category = ClockCategory.TYPOGRAPHY,
        renderMode = ClockRenderMode.NATIVE_DIGITAL,
        defaultTextColor = 0xFFFAF6F0.toInt(),
        defaultAccentColor = 0xFFD4AF37.toInt(),
        defaultBackgroundColor = 0xFF1C1917.toInt(),
        defaultBgAlpha = 0.90f,
        defaultCornerRadiusDp = 20f,
        defaultFont = ClockFontStyle.CINZEL
    ),

    // --- ANALOG (6 styles) ---
    ANALOG_SWISS(
        titleRu = "Швейцарская классика",
        subtitleRu = "Точный циферблат с минутными делениями и стрелками",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFFEF4444.toInt(),
        defaultBackgroundColor = 0xFF12161F.toInt(),
        defaultBgAlpha = 0.95f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.MODERN_SANS
    ),
    ANALOG_CHRONOGRAPH(
        titleRu = "Хронограф",
        subtitleRu = "Спортивный тахиметр и три декоративных суб-циферблата",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFFFF5A1F.toInt(),
        defaultBackgroundColor = 0xFF0E131D.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.BOLD_DISPLAY
    ),
    ANALOG_BAUHAUS(
        titleRu = "Баухаус",
        subtitleRu = "Чистая геометрия, крупные акценты 12-3-6-9",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFF1A1C20.toInt(),
        defaultAccentColor = 0xFFE63946.toInt(),
        defaultBackgroundColor = 0xFFF5F1E8.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.BOLD_DISPLAY
    ),
    ANALOG_MINIMAL_LUX(
        titleRu = "Минимализм Люкс",
        subtitleRu = "Музейный циферблат с единственной меткой на 12 часов",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFFE2C275.toInt(),
        defaultAccentColor = 0xFFF5D88B.toInt(),
        defaultBackgroundColor = 0xFF0A0B0F.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.LIGHT_THIN
    ),
    ANALOG_SCALLOP(
        titleRu = "Фигурный Material",
        subtitleRu = "12-лепестковый циферблат в стиле Pixel",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFF1F1A24.toInt(),
        defaultAccentColor = 0xFF6750A4.toInt(),
        defaultBackgroundColor = 0xFFE9DDFF.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.MODERN_SANS,
        supportsDynamicDefault = true
    ),
    ANALOG_NEON_SKELETON(
        titleRu = "Неоновый скелетон",
        subtitleRu = "Концентрические tech-кольца и светящиеся стрелки",
        category = ClockCategory.ANALOG,
        renderMode = ClockRenderMode.NATIVE_ANALOG,
        defaultTextColor = 0xFF7CF7FF.toInt(),
        defaultAccentColor = 0xFFA855F7.toInt(),
        defaultBackgroundColor = 0xFF090D16.toInt(),
        defaultBgAlpha = 0.90f,
        defaultCornerRadiusDp = 36f,
        defaultFont = ClockFontStyle.TECH_MONO
    ),

    // --- WEEKLY WEATHER FORECAST (4 dedicated styles) ---
    WEATHER_WEEK_GLASS(
        titleRu = "Погода Неделя Стекло",
        subtitleRu = "Часы, текущая погода и прогноз на 7 дней в стекле",
        category = ClockCategory.WEATHER,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFF7DD3FC.toInt(),
        defaultBackgroundColor = 0xFF141B2D.toInt(),
        defaultBgAlpha = 0.78f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.JURA,
        defaultShowWeekly = true
    ),
    WEATHER_WEEK_AURORA(
        titleRu = "Аврора Прогноз 7д",
        subtitleRu = "Перламутрово-лаймовый стиль с часами и прогнозом на неделю",
        category = ClockCategory.WEATHER,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFF0A0D16.toInt(),
        defaultAccentColor = 0xFF3E359B.toInt(),
        defaultBackgroundColor = 0xFFC5FF9B.toInt(),
        defaultBgAlpha = 0.96f,
        defaultCornerRadiusDp = 28f,
        defaultFont = ClockFontStyle.RUSSO_ONE,
        defaultShowWeekly = true
    ),
    WEATHER_WEEK_MINIMAL(
        titleRu = "Чистый Прогноз 7д",
        subtitleRu = "Прозрачные часы прямо на обоях + лента погоды на 7 дней",
        category = ClockCategory.WEATHER,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFFFFFFF.toInt(),
        defaultAccentColor = 0xFFA8FF70.toInt(),
        defaultBackgroundColor = 0xFF000000.toInt(),
        defaultBgAlpha = 0.0f,
        defaultCornerRadiusDp = 22f,
        defaultFont = ClockFontStyle.COMFORTAA,
        defaultShowWeekly = true
    ),
    WEATHER_WEEK_DASHBOARD(
        titleRu = "Метеостанция 7д",
        subtitleRu = "Тёмный метео-дашборд с ветром, влажностью и прогнозом на неделю",
        category = ClockCategory.WEATHER,
        renderMode = ClockRenderMode.PROCEDURAL_CANVAS,
        defaultTextColor = 0xFFF8FAFC.toInt(),
        defaultAccentColor = 0xFF00F5FF.toInt(),
        defaultBackgroundColor = 0xFF0B0F1A.toInt(),
        defaultBgAlpha = 0.92f,
        defaultCornerRadiusDp = 24f,
        defaultFont = ClockFontStyle.TEKTUR,
        defaultShowWeekly = true
    );

    fun defaultConfig(): ClockWidgetConfig = ClockWidgetConfig(
        style = this,
        textColor = defaultTextColor,
        accentColor = defaultAccentColor,
        backgroundColor = defaultBackgroundColor,
        backgroundAlpha = defaultBgAlpha,
        cornerRadiusDp = defaultCornerRadiusDp,
        fontStyle = defaultFont,
        useDynamicColors = supportsDynamicDefault && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        showWeeklyWeather = defaultShowWeekly
    )
}

data class ColorPreset(
    val id: String,
    val nameRu: String,
    val textColor: Int,
    val accentColor: Int,
    val backgroundColor: Int,
    val useDynamic: Boolean = false
)

object ClockColorPresets {
    val all: List<ColorPreset> = listOf(
        ColorPreset("dynamic", "Material You", 0xFFEADDFF.toInt(), 0xFFD0BCFF.toInt(), 0xFF211B2E.toInt(), useDynamic = true),
        ColorPreset("aurora", "Аврора", 0xFFFFFFFF.toInt(), 0xFFA8FF70.toInt(), 0xFF141728.toInt()),
        ColorPreset("obsidian", "Обсидиан", 0xFFF8FAFC.toInt(), 0xFF60A5FA.toInt(), 0xFF111318.toInt()),
        ColorPreset("cyber", "Кибер-неон", 0xFF00F5FF.toInt(), 0xFFFF2A85.toInt(), 0xFF090C18.toInt()),
        ColorPreset("nixie", "Тёплый Nixie", 0xFFFF881B.toInt(), 0xFFFFCA3A.toInt(), 0xFF16100C.toInt()),
        ColorPreset("emerald", "Изумруд", 0xFF6EE7B7.toInt(), 0xFF10B981.toInt(), 0xFF0B1A16.toInt()),
        ColorPreset("gold", "Золото", 0xFFFAF5E8.toInt(), 0xFFE2B857.toInt(), 0xFF191714.toInt()),
        ColorPreset("arctic", "Арктика", 0xFF0F172A.toInt(), 0xFF2563EB.toInt(), 0xFFF1F5F9.toInt()),
        ColorPreset("terracotta", "Терракота", 0xFF231F20.toInt(), 0xFFD95D39.toInt(), 0xFFF6EFE6.toInt()),
        ColorPreset("synthwave", "Синтвейв", 0xFFFFE5F7.toInt(), 0xFFFF4FD8.toInt(), 0xFF1C0C33.toInt()),
        ColorPreset("crimson", "Кармин", 0xFFFFFFFF.toInt(), 0xFFFF3B30.toInt(), 0xFF141417.toInt()),
        ColorPreset("northern", "Северное сияние", 0xFFE0FFF4.toInt(), 0xFF2DD4BF.toInt(), 0xFF081B26.toInt()),
        ColorPreset("miami", "Закат Майами", 0xFFFFF1E6.toInt(), 0xFFFF6B6B.toInt(), 0xFF2B123A.toInt()),
        ColorPreset("sakura", "Сакура", 0xFF2B1926.toInt(), 0xFFEC4899.toInt(), 0xFFFCE7F3.toInt()),
        ColorPreset("ocean", "Глубокий океан", 0xFFE0F2FE.toInt(), 0xFF38BDF8.toInt(), 0xFF091A2E.toInt()),
        ColorPreset("lava", "Лава", 0xFFFFEDD5.toInt(), 0xFFF97316.toInt(), 0xFF1C0D0A.toInt()),
        ColorPreset("matcha", "Матча", 0xFF1A2E1A.toInt(), 0xFF16A34A.toInt(), 0xFFECFCCB.toInt()),
        ColorPreset("cosmos", "Космос", 0xFFF3E8FF.toInt(), 0xFFA855F7.toInt(), 0xFF120B24.toInt()),
        ColorPreset("amber", "Янтарь", 0xFFFEF3C7.toInt(), 0xFFF59E0B.toInt(), 0xFF1B140A.toInt()),
        ColorPreset("graphite_lime", "Графит Неон", 0xFFD9F99D.toInt(), 0xFF84CC16.toInt(), 0xFF18181B.toInt())
    )
}

data class ResolvedPalette(
    val textColor: Int,
    val accentColor: Int,
    val backgroundColor: Int
)

data class ClockWidgetConfig(
    val style: ClockStyle = ClockStyle.MATERIAL_YOU,
    val textColor: Int = ClockStyle.MATERIAL_YOU.defaultTextColor,
    val accentColor: Int = ClockStyle.MATERIAL_YOU.defaultAccentColor,
    val backgroundColor: Int = ClockStyle.MATERIAL_YOU.defaultBackgroundColor,
    val useDynamicColors: Boolean = false,
    val backgroundAlpha: Float = ClockStyle.MATERIAL_YOU.defaultBgAlpha,
    val cornerRadiusDp: Float = ClockStyle.MATERIAL_YOU.defaultCornerRadiusDp,
    val fontStyle: ClockFontStyle = ClockStyle.MATERIAL_YOU.defaultFont,
    val infoFontStyle: ClockFontStyle = ClockFontStyle.MODERN_SANS,
    val scale: Float = 1.0f,
    val use24Hour: Boolean = true,
    val showDate: Boolean = true,
    val showWeather: Boolean = true,
    val showLocation: Boolean = true,
    val showWeeklyWeather: Boolean = false,
    val showNextAlarm: Boolean = true,
    val alarmIcon: AlarmIconStyle = AlarmIconStyle.ALARM_CLOCK,
    val infoBgColor: Int = 0xFF0A0D16.toInt(),
    val infoBgAlpha: Float = 0.24f,
    val infoCornerRadiusDp: Float = 24f,
    val weeklyBgColor: Int = 0xFF0A0D16.toInt(),
    val weeklyBgAlpha: Float = 0.28f,
    val weeklyCornerRadiusDp: Float = 16f,
    val weeklyTextColor: Int = 0,
    val locationTextColor: Int = 0,
    val locationScale: Float = 1.0f,
    val locationBgAlpha: Float = 0f,
    val clickAction: WidgetClickAction = WidgetClickAction.OPEN_ALARM,
    val weatherClickAction: WeatherClickAction = WeatherClickAction.OPEN_APP_WEATHER,
    val dateClickAction: DateClickAction = DateClickAction.OPEN_CALENDAR
) {
    fun resolvePalette(context: Context): ResolvedPalette {
        if (useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return try {
                val isLightStyle = style == ClockStyle.ANALOG_SCALLOP ||
                    style == ClockStyle.ANALOG_BAUHAUS ||
                    style == ClockStyle.NEUMORPH_LIGHT ||
                    style == ClockStyle.AURORA_HOLO
                if (isLightStyle) {
                    ResolvedPalette(
                        context.getColor(android.R.color.system_neutral1_900),
                        context.getColor(android.R.color.system_accent1_600),
                        context.getColor(android.R.color.system_accent1_100)
                    )
                } else {
                    ResolvedPalette(
                        context.getColor(android.R.color.system_accent1_100),
                        context.getColor(android.R.color.system_accent1_300),
                        context.getColor(android.R.color.system_neutral1_900)
                    )
                }
            } catch (_: Exception) {
                ResolvedPalette(textColor, accentColor, backgroundColor)
            }
        }
        return ResolvedPalette(textColor, accentColor, backgroundColor)
    }

    fun toJson(): String {
        return JSONObject().apply {
            put("style", style.name)
            put("textColor", textColor)
            put("accentColor", accentColor)
            put("backgroundColor", backgroundColor)
            put("useDynamicColors", useDynamicColors)
            put("backgroundAlpha", backgroundAlpha.toDouble())
            put("cornerRadiusDp", cornerRadiusDp.toDouble())
            put("fontStyle", fontStyle.name)
            put("infoFontStyle", infoFontStyle.name)
            put("scale", scale.toDouble())
            put("use24Hour", use24Hour)
            put("showDate", showDate)
            put("showWeather", showWeather)
            put("showLocation", showLocation)
            put("showWeeklyWeather", showWeeklyWeather)
            put("showNextAlarm", showNextAlarm)
            put("alarmIcon", alarmIcon.name)
            put("infoBgColor", infoBgColor)
            put("infoBgAlpha", infoBgAlpha.toDouble())
            put("infoCornerRadiusDp", infoCornerRadiusDp.toDouble())
            put("weeklyBgColor", weeklyBgColor)
            put("weeklyBgAlpha", weeklyBgAlpha.toDouble())
            put("weeklyCornerRadiusDp", weeklyCornerRadiusDp.toDouble())
            put("weeklyTextColor", weeklyTextColor)
            put("locationTextColor", locationTextColor)
            put("locationScale", locationScale.toDouble())
            put("locationBgAlpha", locationBgAlpha.toDouble())
            put("clickAction", clickAction.name)
            put("weatherClickAction", weatherClickAction.name)
            put("dateClickAction", dateClickAction.name)
        }.toString()
    }

    companion object {
        fun fromJson(raw: String?): ClockWidgetConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val json = JSONObject(raw)
                val style = ClockStyle.entries.firstOrNull { it.name == json.optString("style") }
                    ?: ClockStyle.MATERIAL_YOU
                val font = ClockFontStyle.entries.firstOrNull { it.name == json.optString("fontStyle") }
                    ?: style.defaultFont
                val infoFont = ClockFontStyle.entries.firstOrNull { it.name == json.optString("infoFontStyle") }
                    ?: ClockFontStyle.MODERN_SANS
                val rawAlarm = json.optString("alarmIcon")
                val alarmIcon = AlarmIconStyle.entries.firstOrNull { it.name == rawAlarm }
                    ?: when (rawAlarm) {
                        "BOLT" -> AlarmIconStyle.MONO_BOLT
                        "STAR" -> AlarmIconStyle.MONO_STAR
                        else -> AlarmIconStyle.ALARM_CLOCK
                    }
                val clickAction = WidgetClickAction.entries.firstOrNull { it.name == json.optString("clickAction") }
                    ?: WidgetClickAction.OPEN_ALARM
                val weatherClickAction = WeatherClickAction.entries.firstOrNull { it.name == json.optString("weatherClickAction") }
                    ?: WeatherClickAction.OPEN_APP_WEATHER
                val dateClickAction = DateClickAction.entries.firstOrNull { it.name == json.optString("dateClickAction") }
                    ?: DateClickAction.OPEN_CALENDAR
                ClockWidgetConfig(
                    style = style,
                    textColor = json.optInt("textColor", style.defaultTextColor),
                    accentColor = json.optInt("accentColor", style.defaultAccentColor),
                    backgroundColor = json.optInt("backgroundColor", style.defaultBackgroundColor),
                    useDynamicColors = json.optBoolean("useDynamicColors", false),
                    backgroundAlpha = json.optDouble("backgroundAlpha", style.defaultBgAlpha.toDouble()).toFloat().coerceIn(0f, 1f),
                    cornerRadiusDp = json.optDouble("cornerRadiusDp", style.defaultCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 44f),
                    fontStyle = font,
                    infoFontStyle = infoFont,
                    scale = json.optDouble("scale", 1.0).toFloat().coerceIn(0.75f, 1.25f),
                    use24Hour = json.optBoolean("use24Hour", true),
                    showDate = json.optBoolean("showDate", true),
                    showWeather = json.optBoolean("showWeather", true),
                    showLocation = json.optBoolean("showLocation", true),
                    showWeeklyWeather = json.optBoolean("showWeeklyWeather", style.defaultShowWeekly),
                    showNextAlarm = json.optBoolean("showNextAlarm", true),
                    alarmIcon = alarmIcon,
                    infoBgColor = json.optInt("infoBgColor", 0xFF0A0D16.toInt()),
                    infoBgAlpha = json.optDouble("infoBgAlpha", 0.24).toFloat().coerceIn(0f, 1f),
                    infoCornerRadiusDp = json.optDouble("infoCornerRadiusDp", 24.0).toFloat().coerceIn(0f, 36f),
                    weeklyBgColor = json.optInt("weeklyBgColor", 0xFF0A0D16.toInt()),
                    weeklyBgAlpha = json.optDouble("weeklyBgAlpha", 0.28).toFloat().coerceIn(0f, 1f),
                    weeklyCornerRadiusDp = json.optDouble("weeklyCornerRadiusDp", 16.0).toFloat().coerceIn(0f, 36f),
                    weeklyTextColor = json.optInt("weeklyTextColor", 0),
                    locationTextColor = json.optInt("locationTextColor", 0),
                    locationScale = json.optDouble("locationScale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
                    locationBgAlpha = json.optDouble("locationBgAlpha", 0.0).toFloat().coerceIn(0f, 1f),
                    clickAction = clickAction,
                    weatherClickAction = weatherClickAction,
                    dateClickAction = dateClickAction
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

fun Int.withAlphaFraction(fraction: Float): Int {
    val a = (fraction.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    return Color.argb(a, Color.red(this), Color.green(this), Color.blue(this))
}
