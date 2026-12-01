# Как сделать, чтобы «обычный шрифт» в режиме No AI менял ВСЕ слова

## В чём причина

Переключатель `noAiStandardFont` правильно меняет шрифт в теме (`Theme.kt`: `design.font`, `LocalTextStyle`, `AppTypography`). Но часть текстов **жёстко привязана к Literata** и игнорирует переключатель:

1. `EditorialMonoTextStyle` и `EditorialLiterataNumberStyle` в `ui/theme/Type.kt` — константы с `fontFamily = LiterataFontFamily`. Используются почти везде: цифры, подписи, «серии … · одиночные …», крупное число «Прочитано слов», табы, поля ввода и т.д.
2. Прямые `fontFamily = LiterataFontFamily` в коде:
   - `ui/screens/EditorialAnalyticsContent.kt` — 6 мест («Слов прочитать», «Томов прочитать», названия статусов, форматов, топ-5 и т.д.)
   - `ui/screens/AddEditBookScreen.kt` — 1 место (текстовое поле, ~строка 1861)

Решение: сделать эти стили зависимыми от `LocalAppDesign.current.font`, который уже правильно переключается (`FontFamily.Default` или `LiterataFontFamily`).

---

## Шаг 1. `ui/theme/Type.kt`

Добавь импорты (если их нет):

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
```

Удали (или оставь, но больше не используй) в самом низу файла:

```kotlin
val EditorialMonoTextStyle = TextStyle(
    fontFamily = LiterataFontFamily,
    fontFeatureSettings = "tnum",
)

val EditorialLiterataNumberStyle = TextStyle(
    fontFamily = LiterataFontFamily,
    fontFeatureSettings = "tnum",
)
```

Вместо них добавь:

```kotlin
@Composable
@ReadOnlyComposable
fun editorialMonoStyle(): TextStyle = TextStyle(
    fontFamily = LocalAppDesign.current.font,
    fontFeatureSettings = "tnum",
)

@Composable
@ReadOnlyComposable
fun editorialNumberStyle(): TextStyle = TextStyle(
    fontFamily = LocalAppDesign.current.font,
    fontFeatureSettings = "tnum",
)
```

`LocalAppDesign` лежит в `Theme.kt` того же пакета `com.example.ui.theme`, импорт не нужен.

---

## Шаг 2. Массовая замена по проекту

Из корня проекта (`ReadTrackerLite-main`), GNU sed (Linux / Git Bash / WSL):

```bash
cd app/src/main/java/com/example

# 1) Использования стилей
grep -rl "EditorialMonoTextStyle\|EditorialLiterataNumberStyle" --include=*.kt . \
  | grep -v "ui/theme/Type.kt" \
  | xargs sed -i \
      -e 's/EditorialMonoTextStyle/editorialMonoStyle()/g' \
      -e 's/EditorialLiterataNumberStyle/editorialNumberStyle()/g'

# 2) Импорты (имена теперь с маленькой буквы)
grep -rl "import com.example.ui.theme.Editorial" --include=*.kt . \
  | xargs sed -i \
      -e 's/import com\.example\.ui\.theme\.EditorialMonoTextStyle/import com.example.ui.theme.editorialMonoStyle/' \
      -e 's/import com\.example\.ui\.theme\.EditorialLiterataNumberStyle/import com.example.ui.theme.editorialNumberStyle/'

# 3) Прямые fontFamily = LiterataFontFamily (кроме Type.kt и Theme.kt)
grep -rl "fontFamily = LiterataFontFamily" --include=*.kt ui/screens ui/components \
  | xargs sed -i 's/fontFamily = LiterataFontFamily/fontFamily = LocalAppDesign.current.font/g'
```

Если какой-то файл использовал стили без явного импорта (через `import com.example.ui.theme.*`) — шаг 2 ему не нужен.

---

## Шаг 3. Поправь импорты вручную (если IDE ругается)

- Файлам из шага 3, где нет `import com.example.ui.theme.LocalAppDesign`, добавь его.
- Неиспользуемые `import com.example.ui.theme.LiterataFontFamily` можно удалить (это только предупреждение, не ошибка).
- Если где-то стиль теперь вызывается вне `@Composable` (например внутри `remember { }` или `derivedStateOf { }`) — вынеси вызов `editorialMonoStyle()` в переменную выше, в теле composable-функции:

  ```kotlin
  val monoStyle = editorialMonoStyle()
  ```

---

## Шаг 4. Проверка

Должно остаться только законное использование Literata:

```bash
grep -rn "LiterataFontFamily" --include=*.kt app/src/main
```

Ожидаемый результат — только `Type.kt` (объявление и `EditorialTypography`), `Theme.kt` (выбор шрифта по настройке) и, возможно, неиспользуемые импорты.

Затем:

1. Собери проект.
2. Settings → включи No AI → включи «Обычный шрифт».
3. Пройди экраны: Библиотека (карточки и табы), Аналитика, Экран тайтла, Добавление/редактирование, Настройки, диалоги. Весь текст и цифры должны быть системным шрифтом.
4. Выключи «Обычный шрифт» — везде должна вернуться Literata.

---

## Заметки

- Тесты `AnalyticsAndSettingsUiTest.kt` на эти константы не ссылаются, их менять не нужно.
- Я не мог собрать проект здесь (нет Gradle/сети), поэтому финальную компиляцию проверь у себя.
- Если захочешь, чтобы цифры в обычном шрифте были моноширинными — в `editorialMonoStyle()` оставлен `tnum` (табличные цифры); он работает и с системным шрифтом.
