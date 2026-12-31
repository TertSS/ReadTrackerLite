package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.ui.graphics.vector.ImageVector

object AppIcons {
    val ArrowLeft: ImageVector get() = Icons.AutoMirrored.Outlined.ArrowBack
    val ArrowUp: ImageVector get() = Icons.Outlined.KeyboardArrowUp
    val ArrowDown: ImageVector get() = Icons.Outlined.KeyboardArrowDown
    val Close: ImageVector get() = Icons.Rounded.Close
    val Search: ImageVector get() = Icons.Outlined.Search
    val SearchFilled: ImageVector get() = Icons.Rounded.Search
    val Menu: ImageVector get() = Icons.Outlined.Menu
    val Filter: ImageVector get() = Icons.Outlined.FilterList
    val FilterFilled: ImageVector get() = Icons.Rounded.FilterList
    val MoreVert: ImageVector get() = Icons.Outlined.MoreVert

    val LibraryFilled: ImageVector get() = Icons.Rounded.Book
    val LibraryOutlined: ImageVector get() = Icons.Outlined.Book
    val AnalyticsFilled: ImageVector get() = Icons.Rounded.BarChart
    val AnalyticsOutlined: ImageVector get() = Icons.Outlined.BarChart
    val SettingsFilled: ImageVector get() = Icons.Rounded.Settings
    val SettingsOutlined: ImageVector get() = Icons.Outlined.Settings

    val FormatSeries: ImageVector get() = Icons.AutoMirrored.Outlined.MenuBook
    val FormatSeriesFilled: ImageVector get() = Icons.AutoMirrored.Rounded.MenuBook
    val FormatWeb: ImageVector get() = Icons.AutoMirrored.Outlined.Article
    val FormatSingle: ImageVector get() = Icons.Outlined.BookmarkBorder

    val Plus: ImageVector get() = Icons.Rounded.Add
    val Pencil: ImageVector get() = Icons.Outlined.Edit
    val PencilFilled: ImageVector get() = Icons.Rounded.Edit
    val Trash: ImageVector get() = Icons.Outlined.Delete
    val TrashFilled: ImageVector get() = Icons.Rounded.Delete
    val ChevronRight: ImageVector get() = Icons.Rounded.ChevronRight
    val Check: ImageVector get() = Icons.Rounded.Check
    val Target: ImageVector get() = Icons.Outlined.Flag
    val TargetFilled: ImageVector get() = Icons.Rounded.Flag
    val Share: ImageVector get() = Icons.Outlined.Share
    val Download: ImageVector get() = Icons.Outlined.Download
    val Upload: ImageVector get() = Icons.Outlined.Upload
    val RotateCcw: ImageVector get() = Icons.Outlined.RestartAlt
    val RotateCcwFilled: ImageVector get() = Icons.Rounded.RestartAlt
    val Palette: ImageVector get() = Icons.Outlined.Palette
    val PaletteFilled: ImageVector get() = Icons.Rounded.Palette
    val ClearIcon: ImageVector get() = Icons.Outlined.Close

    // Circular badge & action tile icons matching Telegram Android UI
    val BadgeBookmark: ImageVector get() = Icons.Rounded.Bookmark
    val BadgeFolder: ImageVector get() = Icons.Rounded.Folder
    val BadgePie: ImageVector get() = Icons.Rounded.PieChart
    val BadgeTune: ImageVector get() = Icons.Rounded.Tune
    val BadgeBackup: ImageVector get() = Icons.Rounded.Save
    val BadgeLayers: ImageVector get() = Icons.Rounded.Layers
    val Font: ImageVector get() = Icons.Rounded.TextFields
    val Border: ImageVector get() = Icons.Rounded.CheckBoxOutlineBlank
    val Wallpaper: ImageVector get() = Icons.Rounded.Wallpaper
}
