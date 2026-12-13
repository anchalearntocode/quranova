package id.quranova.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import id.quranova.app.data.AuthRepository
import id.quranova.app.data.Live
import id.quranova.app.data.Sync
import kotlinx.coroutines.launch
import com.composables.icons.lucide.Award
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.BookText
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.History
import com.composables.icons.lucide.House
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.ListChecks
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquareText
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.Users
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.quranova.app.data.Role
import id.quranova.app.data.Sample
import id.quranova.app.ui.components.NavItem
import id.quranova.app.ui.components.QBottomBar
import id.quranova.app.ui.components.QMenuSheet
import id.quranova.app.ui.components.QTopBar
import id.quranova.app.ui.screens.AdminAccountsScreen
import id.quranova.app.ui.screens.AdminBobotScreen
import id.quranova.app.ui.screens.AdminKelasScreen
import id.quranova.app.ui.screens.AdminOverviewScreen
import id.quranova.app.ui.screens.AdminSurahScreen
import id.quranova.app.ui.screens.AdminWhitelistScreen
import id.quranova.app.ui.screens.TugasKuisScreen
import id.quranova.app.ui.screens.DosenKelasScreen
import id.quranova.app.ui.screens.DosenMonitoringScreen
import id.quranova.app.ui.screens.DosenNilaiScreen
import id.quranova.app.ui.screens.DosenOverviewScreen
import id.quranova.app.ui.screens.MahasiswaBelajarScreen
import id.quranova.app.ui.screens.MahasiswaBerandaScreen
import id.quranova.app.ui.screens.MahasiswaHafalanScreen
import id.quranova.app.ui.screens.MahasiswaNilaiScreen
import id.quranova.app.ui.screens.MentorBimbinganScreen
import id.quranova.app.ui.screens.MentorForumScreen
import id.quranova.app.ui.screens.MentorHafalanScreen
import id.quranova.app.ui.screens.MentorMonitoringScreen
import id.quranova.app.ui.screens.MentorPresensiScreen
import id.quranova.app.ui.screens.MentorRekapScreen
import id.quranova.app.ui.screens.MentorProfileDialog
import id.quranova.app.ui.screens.MentorSlotScreen
import id.quranova.app.ui.screens.PjBookingScreen
import id.quranova.app.ui.screens.PjRiwayatScreen
import id.quranova.app.ui.theme.Q
import id.quranova.app.ui.theme.QTheme

data class ScreenDef(val key: String, val label: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private const val ALL_CLASSES = "Semua kelas"

private val mahasiswaScreens = listOf(
    ScreenDef("beranda", "Beranda", "Beranda", Lucide.House),
    ScreenDef("belajar", "Belajar", "Materi & tugas", Lucide.BookText),
    ScreenDef("hafalan", "Hafalan", "Hafalan wajib", Lucide.BookOpen),
    ScreenDef("nilai", "Nilai", "Nilai saya", Lucide.Award),
)

private val pjScreens = listOf(
    ScreenDef("booking", "Pementor", "Pementor kelas", Lucide.CalendarCheck),
)

private val mentorScreens = listOf(
    ScreenDef("bimbingan", "Bimbingan", "List Pementoring", Lucide.Users),
    ScreenDef("presensi", "Presensi", "Presensi", Lucide.CalendarCheck),
    ScreenDef("hafalan", "Hafalan", "Setoran hafalan", Lucide.BookOpen),
    ScreenDef("forum", "Forum", "Forum & tugas", Lucide.MessageSquareText),
    ScreenDef("soal", "Tugas & kuis", "Tugas & kuis", Lucide.ListChecks),
)

// Tab monitoring Pementor hanya terbuka setelah PJ memilih Pementor (kelompok aktif ada).
private val mentorMonitorTab = ScreenDef("monitoring", "Monitor", "Monitoring kelompok", Lucide.LayoutGrid)

private val dosenScreens = listOf(
    ScreenDef("ringkasan", "Ringkasan", "Ringkasan kelas", Lucide.House),
    ScreenDef("monitoring", "Monitoring", "Monitoring kelompok", Lucide.LayoutGrid),
    ScreenDef("kelas", "Kelas & PJ", "Kelas & PJ", Lucide.Users),
    ScreenDef("nilai", "Nilai", "Rekap nilai", Lucide.Award),
)

private val adminScreens = listOf(
    ScreenDef("ringkasan", "Ringkasan", "Ringkasan sistem", Lucide.LayoutGrid),
    ScreenDef("whitelist", "Whitelist", "Whitelist NIM", Lucide.UserCheck),
    ScreenDef("akun", "Akun", "Manajemen akun", Lucide.Users),
    ScreenDef("kelas", "Kelas", "Manajemen kelas", Lucide.GraduationCap),
    ScreenDef("bobot", "Bobot", "Bobot penilaian", Lucide.SlidersHorizontal),
)

private val adminExtra = listOf(
    ScreenDef("surah", "Surah wajib", "Surah wajib", Lucide.BookOpen),
)

private val pementorExtra = listOf(
    ScreenDef("jadwal", "Atur jadwal", "Atur jadwal", Lucide.CalendarClock),
    ScreenDef("rekap", "Rekap", "Rekap absen", Lucide.CalendarCheck),
)

// PJ adalah mahasiswa yang ditunjuk dosen: seluruh fitur mahasiswa tetap ada,
// lalu ditambah tab Pementor dan Riwayat relasi.
private val pjExtra = listOf(
    ScreenDef("riwayat", "Riwayat Pementor", "Riwayat relasi Pementor", Lucide.History),
)

private fun screensFor(role: Role): List<ScreenDef> = when (role) {
    Role.MAHASISWA -> mahasiswaScreens
    Role.PJ -> mahasiswaScreens + pjScreens
    Role.PEMENTOR -> mentorScreens
    Role.DOSEN -> dosenScreens
    Role.ADMIN -> adminScreens
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranovaApp(
    startRole: String? = null,
    startScreen: String? = null,
    onSignedOut: () -> Unit = {},
) {
    val role = Live.profile?.role
        ?: Role.entries.firstOrNull { it.name.equals(startRole, true) }
        ?: Role.MAHASISWA
    var screenKey by rememberSaveable(role) {
        mutableStateOf(startScreen ?: screensFor(role).first().key)
    }
    var belajarTab by rememberSaveable { mutableStateOf("Tugas") }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var classShort by rememberSaveable {
        mutableStateOf(Sample.classes.firstOrNull()?.short ?: Sample.classInfo.short)
    }
    var groupName by rememberSaveable { mutableStateOf(Sample.mentorGroups.firstOrNull()?.name ?: "") }
    var classPicker by rememberSaveable { mutableStateOf(false) }
    var groupPicker by rememberSaveable { mutableStateOf(false) }
    var profileOpen by rememberSaveable { mutableStateOf(false) }

    val screens = screensFor(role)
    // Pementor baru melihat tab Monitor setelah PJ memilihnya (kelompok aktif terisi).
    val mentorHasGroup = Sample.mentorGroups.isNotEmpty()
    val navScreens = when {
        role == Role.PEMENTOR && mentorHasGroup -> mentorScreens + mentorMonitorTab
        else -> screens
    }
    val current = navScreens.firstOrNull { it.key == screenKey }
    val user = Sample.userFor(role)
    val activeClass = Sample.classes.firstOrNull { it.short == classShort }
        ?: Sample.classes.firstOrNull()
        ?: Sample.classInfo
    val dosenClasses = Sample.classes
    val showAllClasses = classShort == ALL_CLASSES
    val classOptions = listOf(ALL_CLASSES) + dosenClasses.map { it.short }
    val dosenClassLabel = if (showAllClasses) ALL_CLASSES else activeClass.short
    val activeGroup = Sample.mentorGroups.firstOrNull { it.name == groupName }
        ?: Sample.mentorGroups.firstOrNull()
        ?: id.quranova.app.data.Group(
            id = "0",
            name = "Belum ada kelompok",
            gender = Sample.demoStudent.gender,
            mentor = user.name,
            mentorPhone = "",
            pj = "",
            members = 0,
        )

    fun formatClassLabel(name: String, code: String, short: String, fallback: String): String {
        val tag = short.ifBlank { fallback }
        if (name.isBlank()) return tag
        if (tag.isBlank()) return name
        fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        val flatName = norm(name)
        val alreadyHas = (code.isNotBlank() && flatName.contains(norm(code))) ||
            (tag.isNotBlank() && flatName.contains(norm(tag)))
        return if (alreadyHas) name else "$name · $tag"
    }

    fun greetingName(fullName: String): String {
        val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "QURANOVA"
        val first = parts.first()
        val keepTwo = first.endsWith(".") ||
            first.equals("Dosen", ignoreCase = true) ||
            first.equals("Pementor", ignoreCase = true) ||
            first.equals("Admin", ignoreCase = true)
        return if (keepTwo && parts.size >= 2) "${parts[0]} ${parts[1]}" else first
    }

    val subtitle = when (role) {
        Role.MAHASISWA -> {
            val base = formatClassLabel(Sample.classInfo.name, Sample.classInfo.code, Sample.classInfo.short, Sample.myGroupName)
            val grp = Sample.myGroupName
            if (grp.isNotBlank() && !base.contains(grp, ignoreCase = true)) "$base · $grp" else base
        }
        Role.PJ -> {
            val base = formatClassLabel(Sample.classInfo.name, Sample.classInfo.code, Sample.classInfo.short, Sample.myGroupName)
            val grp = Sample.myGroupName
            val withGroup = if (grp.isNotBlank() && !base.contains(grp, ignoreCase = true)) "$base · $grp" else base
            "$withGroup · PJ"
        }
        Role.PEMENTOR -> activeGroup.name
        Role.DOSEN -> if (showAllClasses) "$ALL_CLASSES · ${dosenClasses.size} kelas diampu" else formatClassLabel(activeClass.name, activeClass.code, activeClass.short, "")
        Role.ADMIN -> "Panel Admin · ${Sample.classInfo.year}"
    }
    val headerName = greetingName(user.name)
    val contextLine = when (role) {
        Role.MAHASISWA -> "${formatClassLabel(Sample.classInfo.name, Sample.classInfo.code, Sample.classInfo.short, "")} · ${Sample.classInfo.year}"
        Role.PJ -> "PJ Kelas · ${Sample.classInfo.short} · ${Sample.classInfo.year}"
        Role.PEMENTOR -> "Pementor · ${activeGroup.name} · ${Sample.classInfo.year}"
        Role.DOSEN -> "Dosen Pengampu · ${if (showAllClasses) ALL_CLASSES else activeClass.short} · ${Sample.classInfo.year}"
        Role.ADMIN -> "Admin · KWU Mentoring · ${Sample.classInfo.year}"
    }
    val subtitleClick: (() -> Unit)? = when (role) {
        Role.DOSEN -> ({ classPicker = true })
        Role.PEMENTOR -> ({ groupPicker = true })
        else -> null
    }
    val extraItems = when (role) {
        Role.ADMIN -> adminExtra
        Role.PEMENTOR -> pementorExtra
        Role.PJ -> pjExtra
        else -> emptyList()
    }
    val footerAction: Pair<String, () -> Unit>? =
        if (role == Role.PEMENTOR) "Profil & nomor WhatsApp" to ({ profileOpen = true }) else null

    QTheme {
        val cs = MaterialTheme.colorScheme
        val scope = rememberCoroutineScope()
        val fade = remember(role, screenKey) { Animatable(0f) }
        LaunchedEffect(role, screenKey) { fade.animateTo(1f, tween(durationMillis = 220)) }
        Surface(Modifier.fillMaxSize(), color = cs.background) {
            Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                QTopBar(
                    subtitle = subtitle,
                    onMenu = { menuOpen = true },
                    onSubtitleClick = subtitleClick,
                    userName = headerName,
                )
                Box(Modifier.fillMaxWidth().height(3.dp)) {
                    if (Live.syncing) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxSize(),
                            color = cs.primary,
                            trackColor = cs.surfaceVariant,
                        )
                    }
                }
                PullToRefreshBox(
                    isRefreshing = Live.syncing,
                    onRefresh = {
                        val p = Live.profile
                        if (p != null) scope.launch { Sync.refresh(p) }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                key(role, screenKey) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fade.value
                            translationY = (1f - fade.value) * 10.dp.toPx()
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    when (role) {
                        Role.MAHASISWA -> when (screenKey) {
                            "belajar" -> MahasiswaBelajarScreen(initialTab = belajarTab)
                            "hafalan" -> MahasiswaHafalanScreen()
                            "nilai" -> MahasiswaNilaiScreen()
                            else -> MahasiswaBerandaScreen(
                                onOpenBelajar = { tab -> belajarTab = tab; screenKey = "belajar" },
                                onOpenHafalan = { screenKey = "hafalan" },
                                onOpenNilai = { screenKey = "nilai" },
                            )
                        }
                        Role.PJ -> when (screenKey) {
                            "belajar" -> MahasiswaBelajarScreen(initialTab = belajarTab)
                            "hafalan" -> MahasiswaHafalanScreen()
                            "nilai" -> MahasiswaNilaiScreen()
                            "riwayat" -> PjRiwayatScreen()
                            "booking" -> PjBookingScreen(onOpenRiwayat = { screenKey = "riwayat" })
                            else -> MahasiswaBerandaScreen(
                                onOpenBelajar = { tab -> belajarTab = tab; screenKey = "belajar" },
                                onOpenHafalan = { screenKey = "hafalan" },
                                onOpenNilai = { screenKey = "nilai" },
                                onOpenBooking = { screenKey = "booking" },
                            )
                        }
                        Role.PEMENTOR -> when (screenKey) {
                            "presensi" -> MentorPresensiScreen(activeGroup.name)
                            "rekap" -> MentorRekapScreen(activeGroup.name)
                            "monitoring" -> MentorMonitoringScreen(activeGroup.name)
                            "hafalan" -> MentorHafalanScreen(activeGroup.name)
                            "forum" -> MentorForumScreen(activeGroup.name, onOpenTasks = { screenKey = "soal" })
                            "soal" -> TugasKuisScreen(
                                groupName = activeGroup.name,
                                groupIdOverride = activeGroup.id.toLongOrNull(),
                            )
                            "jadwal" -> MentorSlotScreen(activeGroup.name)
                            else -> MentorBimbinganScreen(
                                groupName = activeGroup.name,
                                onOpenPresensi = { screenKey = "presensi" },
                                onOpenHafalan = { screenKey = "hafalan" },
                                onOpenJadwal = { screenKey = "jadwal" },
                            )
                        }
                        Role.DOSEN -> when (screenKey) {
                            "monitoring" -> DosenMonitoringScreen(dosenClassLabel)
                            "kelas" -> DosenKelasScreen(dosenClassLabel)
                            "nilai" -> DosenNilaiScreen(dosenClassLabel)
                            else -> DosenOverviewScreen(
                                classShort = dosenClassLabel,
                                onOpenNilai = { screenKey = "nilai" },
                                onOpenKelas = { screenKey = "kelas" },
                            )
                        }
                        Role.ADMIN -> when (screenKey) {
                            "whitelist" -> AdminWhitelistScreen()
                            "akun" -> AdminAccountsScreen()
                            "kelas" -> AdminKelasScreen()
                            "bobot" -> AdminBobotScreen()
                            "surah" -> AdminSurahScreen()
                            else -> AdminOverviewScreen(
                                onOpenWhitelist = { screenKey = "whitelist" },
                                onOpenBobot = { screenKey = "bobot" },
                                onOpenAkun = { screenKey = "akun" },
                                onOpenKelas = { screenKey = "kelas" },
                                onOpenSurah = { screenKey = "surah" },
                            )
                        }
                    }
                    Spacer(Modifier.height(104.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
                }
                }
            }

            val navSelectedKey = if (role == Role.PJ && screenKey == "riwayat") "booking" else current?.key ?: ""
            QBottomBar(
                items = navScreens.map { NavItem(it.key, it.label, it.icon) },
                selectedKey = navSelectedKey,
                onSelect = { item -> screenKey = item.key; belajarTab = "Tugas" },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            }

            QMenuSheet(
                visible = menuOpen,
                onClose = { menuOpen = false },
                userName = user.name.ifBlank { Live.profile?.name ?: "Pengguna" },
                userMeta = "${user.role.label} · ${user.meta.ifBlank { Live.profile?.email ?: "" }}",
                contextLine = contextLine,
                navItems = navScreens.map { NavItem(it.key, it.label, it.icon) },
                selectedKey = current?.key ?: "",
                onSelect = { screenKey = it.key },
                onSignOut = {
                    menuOpen = false
                    scope.launch {
                        AuthRepository.signOut()
                        Live.reset()
                        onSignedOut()
                    }
                },
                extraTitle = when (role) {
                    Role.PEMENTOR -> "Jadwal & rekap"
                    Role.PJ -> "Relasi Pementor"
                    else -> "Master data"
                },
                extraItems = extraItems.map { NavItem(it.key, it.label, it.icon) },
                onExtraSelect = { screenKey = it.key },
                footerAction = footerAction,
            )

            if (classPicker) {
                PickerDialog(
                    title = "Pilih kelas",
                    options = classOptions,
                    selected = classShort,
                    onSelect = { label -> classShort = label; classPicker = false },
                    onDismiss = { classPicker = false },
                )
            }
            if (groupPicker) {
                PickerDialog(
                    title = "Pilih kelompok bimbingan",
                    options = Sample.mentorGroups.map { it.name },
                    selected = activeGroup.name,
                    onSelect = { groupName = it; groupPicker = false },
                    onDismiss = { groupPicker = false },
                )
            }
            if (profileOpen) {
                MentorProfileDialog(
                    user = Sample.mentorAkhwat,
                    group = activeGroup,
                    onClose = { profileOpen = false },
                )
            }
        }
    }
}

@Composable
private fun PickerDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        shape = MaterialTheme.shapes.large,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .background(
                                if (option == selected) cs.primaryContainer else cs.surface,
                                MaterialTheme.shapes.small,
                            )
                            .clickable { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (option == selected) cs.onPrimaryContainer else cs.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (option == selected) {
                            Icon(Lucide.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", style = MaterialTheme.typography.labelLarge, color = cs.primary)
            }
        },
    )
}
