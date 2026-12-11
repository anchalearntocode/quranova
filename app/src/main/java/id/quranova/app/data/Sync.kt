package id.quranova.app.data

import id.quranova.app.ui.components.AttendanceKind
import io.github.jan.supabase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

internal fun fmtDate(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    val d = iso.take(10)
    val p = d.split("-")
    if (p.size != 3) return d
    val m = p[1].toIntOrNull() ?: return d
    return "${p[2].toIntOrNull() ?: p[2]} ${MONTHS.getOrElse(m - 1) { p[1] }} ${p[0]}"
}

internal fun fmtTime(t: String?): String = t?.take(5)?.replace(':', '.') ?: "-"

internal fun dayName(iso: String): String = runCatching {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date: Date = sdf.parse(iso.take(10)) ?: return@runCatching ""
    SimpleDateFormat("EEEE", Locale("id", "ID")).format(date)
}.getOrDefault("")

internal fun kindOf(status: String?): AttendanceKind = when (status) {
    "HADIR" -> AttendanceKind.HADIR
    "IZIN" -> AttendanceKind.IZIN
    "SAKIT" -> AttendanceKind.SAKIT
    "ALPA" -> AttendanceKind.ALPA
    else -> AttendanceKind.BELUM
}

internal fun memStatusOf(status: String?): MemorizationStatus = when (status) {
    "LULUS" -> MemorizationStatus.LULUS
    "MENUNGGU_REVIEW" -> MemorizationStatus.MENUNGGU_REVIEW
    "PERLU_PERBAIKAN" -> MemorizationStatus.PERLU_PERBAIKAN
    else -> MemorizationStatus.BELUM_SETOR
}

internal fun dayOfWeekName(d: Int): String = when (d) {
    1 -> "Senin"
    2 -> "Selasa"
    3 -> "Rabu"
    4 -> "Kamis"
    5 -> "Jumat"
    6 -> "Sabtu"
    7 -> "Minggu"
    else -> "-"
}

internal fun shortClass(code: String): String = code.replace('-', ' ')

/**
 * Menarik data dari Supabase sesuai peran akun lalu mengisi [Live].
 * Gagal di satu bagian tidak membatalkan bagian lain.
 */
object Sync {

    suspend fun refresh(profile: Profile): Result<Unit> = runCatching {
        Live.syncing = true
        Live.lastError = null
        Live.applyProfile(profile)
        runCatching { Cloud.client.auth.awaitInitialization() }

        val users = Repo.users()
        val classes = Repo.classes()
        val groups = Repo.groups()
        val wl = Repo.whitelist()
        val byId = users.associateBy { it.id }

        // Dosen dapat menunjuk mahasiswa sebagai PJ saat aplikasi masih terbuka.
        // Peran di server berubah; sesi lama tidak memuat tab PJ sehingga pengguna
        // diminta masuk ulang agar hak akses baru dimuat.
        val freshRole = byId[profile.id]?.role
        if (freshRole != null && freshRole != profile.role.name) {
            Live.roleChange = Role.entries.firstOrNull { it.name == freshRole } ?: Role.PJ
        } else {
            Live.roleChange = null
        }

        Live.accounts = users.filter { it.isActive }.map { u ->
            User(
                id = u.id.toString(),
                nimNip = u.nimNip ?: "",
                name = u.fullName,
                role = Role.entries.firstOrNull { it.name == u.role } ?: Role.MAHASISWA,
                gender = Gender.entries.firstOrNull { it.name == u.gender },
                meta = u.role,
                phone = u.phone ?: "",
            )
        }

        val myGroupIds = when (profile.role) {
            Role.ADMIN -> groups.map { it.id }
            Role.DOSEN -> groups.filter { g -> classes.any { it.id == g.classId && it.dosenId == profile.id } }
                .map { it.id }
            Role.PEMENTOR -> groups.filter { it.mentorId == profile.id }.map { it.id }
            Role.PJ -> (
                groups.filter { it.pjId == profile.id }.map { it.id } +
                    wl.filter { it.registeredUserId == profile.id }.mapNotNull { it.groupId }
                )
            Role.MAHASISWA -> wl.filter { it.registeredUserId == profile.id }
                .mapNotNull { it.groupId }
        }.distinct()

        val scopedGroups = groups.filter { it.id in myGroupIds }

        val scopedClasses = when (profile.role) {
            Role.DOSEN -> classes.filter { it.dosenId == profile.id }.ifEmpty { classes }
            else -> classes
        }
        if (scopedClasses.isNotEmpty()) {
            val cls = scopedClasses.firstOrNull { it.id == scopedGroups.firstOrNull()?.classId } ?: scopedClasses.first()
            Live.classes = scopedClasses.map { c ->
                ClassInfo(
                    id = c.id,
                    code = c.code,
                    short = shortClass(c.code),
                    name = c.name,
                    department = c.department ?: "",
                    year = c.year,
                    dosen = byId[c.dosenId]?.fullName ?: "",
                    meetingsTotal = scopedGroups.firstOrNull { it.classId == c.id }?.target ?: 16,
                )
            }
            Live.classInfo = Live.classes.first { it.code == cls.code }
        } else {
            Live.classes = emptyList()
        }

        Live.groups = scopedGroups.map { g ->
            Group(
                id = g.id.toString(),
                name = g.name,
                gender = if (g.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT,
                mentor = g.mentorId?.let { byId[it]?.fullName } ?: "-",
                mentorPhone = g.mentorId?.let { byId[it]?.phone } ?: "",
                pj = g.pjId?.let { byId[it]?.fullName } ?: "-",
                members = wl.count { it.groupId == g.id && it.isRegistered },
                combined = g.combined,
                classCode = classes.firstOrNull { it.id == g.classId }?.let { shortClass(it.code) } ?: "",
                classId = g.classId,
                target = g.target,
            )
        }
        Live.mentorGroups = Live.groups

        val students = wl.filter { it.registeredUserId != null && it.groupId in myGroupIds }
            .mapNotNull { w ->
                val g = scopedGroups.firstOrNull { it.id == w.groupId } ?: return@mapNotNull null
                val clsShort = classes.firstOrNull { it.id == (w.classId ?: g.classId) }?.let { shortClass(it.code) } ?: ""
                Student(
                    id = w.registeredUserId.toString(),
                    nim = w.nim,
                    name = w.name,
                    gender = if (w.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT,
                    group = g.name,
                    isPj = w.isPj,
                    registered = w.isRegistered,
                    classCode = clsShort,
                )
            }
        Live.students = students

        // Kelompok aktif pengguna: dipakai alur setor hafalan, booking PJ, dan unggah materi.
        val myWhitelist = wl.firstOrNull { it.registeredUserId == profile.id }
        val myGroupDto = when (profile.role) {
            Role.MAHASISWA -> myWhitelist?.groupId?.let { gid -> groups.firstOrNull { it.id == gid } }
            Role.PJ -> groups.firstOrNull { it.pjId == profile.id }
                ?: myWhitelist?.groupId?.let { gid -> groups.firstOrNull { it.id == gid } }
            else -> scopedGroups.firstOrNull() ?: groups.firstOrNull()
        }
        Live.myGroupId = myGroupDto?.id
        Live.myGroupName = myGroupDto?.name ?: ""
        Live.myGender = when {
            myGroupDto != null -> if (myGroupDto.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT
            myWhitelist != null -> if (myWhitelist.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT
            byId[profile.id]?.gender != null -> if (byId[profile.id]?.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT
            else -> null
        }
        if (profile.role == Role.MAHASISWA || profile.role == Role.PJ) {
            Live.demoStudent = Student(
                id = profile.id.toString(),
                nim = profile.nim ?: "",
                name = profile.name,
                gender = Live.myGender ?: Gender.AKHWAT,
                group = Live.myGroupName,
                isPj = profile.role == Role.PJ,
                classCode = classes.firstOrNull { it.id == (myWhitelist?.classId ?: myGroupDto?.classId) }?.let { shortClass(it.code) } ?: "",
            )
        }

        // Tabel class_availability baru ada setelah migrasi 0011 dijalankan; jangan gagalkan seluruh sinkronisasi.
        val availabilityRows = runCatching { Repo.availability(myGroupIds) }.getOrDefault(emptyList())
        Live.availability.clear()
        Live.availability.addAll(
            availabilityRows.sortedWith(compareBy({ it.day }, { it.start })).map {
                Availability(
                    id = it.id,
                    day = it.day,
                    dayName = dayOfWeekName(it.day),
                    start = it.start.take(5),
                    end = it.end.take(5),
                )
            },
        )

        Live.whitelist = wl
            .filter { profile.role != Role.DOSEN || it.classId in scopedClasses.map { c -> c.id } }
            .map { w ->
            WhitelistEntry(
                nim = w.nim,
                name = w.name,
                gender = if (w.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT,
                registered = w.isRegistered,
                isPj = w.isPj,
                classCode = classes.firstOrNull { it.id == w.classId }?.let { shortClass(it.code) } ?: "",
                classId = w.classId,
                groupName = groups.firstOrNull { it.id == w.groupId }?.name,
                verified = w.isVerified,
                userId = w.registeredUserId,
            )
        }

        Repo.surahs().takeIf { it.isNotEmpty() }?.let { rows ->
            Live.surahs = rows.map { Surah(it.number, it.latin, it.arabic, it.ayah, it.id) }
        }

        runCatching { Repo.currentWeights() }.getOrNull()?.let { w ->
            Live.weights = Weights(
                attendance = w.attendance,
                assignment = w.assignment,
                quiz = w.quiz,
                memorization = w.memorization,
                mentor = w.mentor,
            )
            Live.weightVersion = w.version
            Live.weightMinSurah = w.minSurah
            Live.weightSiakad = w.siakad
        }

        val finalGradeRows = runCatching { Repo.finalGrades() }.getOrDefault(emptyList())
        Live.approvedGrades = finalGradeRows
            .filter { it.status == "APPROVED" }
            .map { it.studentId }
            .toSet()
        Live.approvedGradeDetails = finalGradeRows
            .filter { it.status == "APPROVED" }
            .associate { g ->
                val sc = g.score ?: 0.0
                val siakad = g.siakadContribution ?: (sc * Live.weightSiakad / 100.0)
                val dosenName = g.approvedByDosenId?.let { byId[it]?.fullName }
                    ?: Live.classInfo.dosen
                g.studentId to ApprovedGrade(
                    studentId = g.studentId,
                    score = sc,
                    letter = g.letter?.ifBlank { letterFor(sc) } ?: letterFor(sc),
                    siakadContribution = siakad,
                    preNotes = g.preNotes?.takeIf { it.isNotBlank() },
                    postNotes = g.postNotes?.takeIf { it.isNotBlank() },
                    approvedBy = dosenName,
                    approvedAt = fmtDate(g.approvedAt),
                    weightVersion = g.weightVersion,
                )
            }
        val mentorScoreByStudent = finalGradeRows
            .mapNotNull { g -> g.mentorScore?.let { g.studentId to it } }
            .toMap()

        val materials = Repo.materials(myGroupIds)
        Live.materials = materials.sortedBy { it.meeting }.map { m ->
            Material(
                id = m.id,
                meeting = m.meeting,
                title = m.title,
                summary = m.content ?: "",
                date = fmtDate(m.createdAt),
                file = m.fileUrl?.substringAfterLast('/') ?: "-",
                url = m.fileUrl,
            )
        }

        val assignments = Repo.assignments(myGroupIds)
        val subs = Repo.submissions(assignments.map { it.id })
        val myLatest = subs.filter { it.studentId == profile.id && it.isLatest }.associateBy { it.assignmentId }
        val collectedByAssignment = subs
            .filter { it.isLatest }
            .map { it.assignmentId to it.studentId }
            .distinct()
            .groupingBy { it.first }
            .eachCount()
        Live.assignments = assignments.map { a ->
            val s = myLatest[a.id]
            Assignment(
                id = a.id.toString(),
                title = a.title,
                meeting = materials.firstOrNull { it.id == a.materialId }?.meeting ?: 0,
                due = fmtDate(a.dueDate),
                dueNote = "Tenggat",
                instructions = a.instructions,
                submitted = s != null,
                version = s?.version ?: 0,
                score = s?.score,
                feedback = s?.feedback,
                summary = s?.summary,
                fileUrl = s?.fileUrl,
                links = a.links,
                collected = collectedByAssignment[a.id] ?: 0,
            )
        }

        if (profile.role != Role.MAHASISWA && profile.role != Role.PJ) {
            Live.pendingSubmissions = subs
                .filter { it.isLatest && it.score == null }
                .sortedByDescending { it.submittedAt ?: "" }
                .map { s ->
                    val a = assignments.firstOrNull { it.id == s.assignmentId }
                    PendingSubmission(
                        id = s.id,
                        assignmentTitle = a?.title ?: "Tugas",
                        studentName = byId[s.studentId]?.fullName ?: "-",
                        version = s.version,
                        fileUrl = s.fileUrl,
                        summary = s.summary,
                        submittedAt = "${fmtDate(s.submittedAt)} ${fmtTime(s.submittedAt?.substringAfter('T'))}",
                        score = s.score,
                    )
                }
        }

        val mems = Repo.memorizations(myGroupIds)
        val targetStudentId = if (profile.role == Role.MAHASISWA || profile.role == Role.PJ) {
            profile.id
        } else {
            mems.firstOrNull()?.studentId
        }
        val surahById = Live.surahs.associateBy { it.id }
        Live.memorizationsByStudent = mems.groupBy { it.studentId }.mapValues { (_, rows) ->
            val bySurah = rows.associateBy { surahById[it.surahId]?.number ?: 0 }
            Live.surahs.sortedBy { it.number }.map { s ->
                val m = bySurah[s.number]
                if (m != null) {
                    Memorization(
                        surah = s.number,
                        status = memStatusOf(m.status),
                        score = m.score,
                        note = m.notes,
                        id = m.id,
                        videoUrl = m.videoUrl,
                        videoPath = m.videoPath,
                    )
                } else {
                    Memorization(surah = s.number, status = MemorizationStatus.BELUM_SETOR)
                }
            }
        }
        if (targetStudentId != null) {
            val mineBySurah = mems.filter { it.studentId == targetStudentId }
                .associateBy { surahById[it.surahId]?.number ?: 0 }
            Live.memorizations = Live.surahs.sortedBy { it.number }.map { s ->
                val m = mineBySurah[s.number]
                if (m != null) {
                    Memorization(
                        surah = s.number,
                        status = memStatusOf(m.status),
                        score = m.score,
                        note = m.notes,
                        id = m.id,
                        videoUrl = m.videoUrl,
                        videoPath = m.videoPath,
                    )
                } else {
                    Memorization(surah = s.number, status = MemorizationStatus.BELUM_SETOR)
                }
            }
        } else {
            Live.memorizations = Live.surahs.sortedBy { it.number }
                .map { Memorization(surah = it.number, status = MemorizationStatus.BELUM_SETOR) }
        }

        if (profile.role != Role.MAHASISWA && profile.role != Role.PJ) {
            Live.pendingSetoran = mems
                .filter { it.status == "MENUNGGU_REVIEW" }
                .sortedByDescending { it.submittedAt ?: "" }
                .mapNotNull { m ->
                    val s = surahById[m.surahId] ?: return@mapNotNull null
                    PendingSetoran(
                        id = m.id,
                        studentName = byId[m.studentId]?.fullName ?: "-",
                        surahNumber = s.number,
                        surahLatin = s.latin,
                        ayah = s.ayah,
                        videoUrl = m.videoUrl,
                        videoPath = m.videoPath,
                        note = m.notes,
                        submittedAt = "${fmtDate(m.submittedAt)} ${fmtTime(m.submittedAt?.substringAfter('T'))}",
                    )
                }
        }

        val sessions = Repo.sessions(myGroupIds)
        val records = Repo.attendanceRecords(sessions.map { it.id })
        Live.savedAttendance = records.associate { r ->
            "${r.sessionId}:${r.studentId}" to (kindOf(r.status) to r.notes)
        }

        // Ringkasan monitoring: apakah tiap kelompok sudah mulai mentoring,
        // presensi terisi, dan setoran hafalan berjalan.
        Live.groupMonitors = scopedGroups.map { g ->
            val groupSessions = sessions.filter { it.groupId == g.id }
            val groupSessionIds = groupSessions.map { it.id }.toSet()
            val groupRecords = records.filter { it.sessionId in groupSessionIds }
            val groupMems = mems.filter { it.groupId == g.id }
            val members = wl.count { it.groupId == g.id && it.isRegistered }
            val latest = groupSessions.maxByOrNull { it.meeting }
            GroupMonitor(
                groupId = g.id,
                groupName = g.name,
                classShort = classes.firstOrNull { it.id == g.classId }?.let { shortClass(it.code) } ?: "",
                gender = if (g.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT,
                mentor = g.mentorId?.let { byId[it]?.fullName } ?: "-",
                pj = g.pjId?.let { byId[it]?.fullName } ?: "-",
                target = g.target,
                students = members,
                sessionsHeld = groupSessions.size,
                lastSessionDate = latest?.date,
                lastSessionTopic = latest?.topic,
                attendanceFilled = groupRecords.size,
                hadir = groupRecords.count { it.status == "HADIR" },
                izin = groupRecords.count { it.status == "IZIN" },
                sakit = groupRecords.count { it.status == "SAKIT" },
                alpa = groupRecords.count { it.status == "ALPA" },
                setoranSubmitted = groupMems.count { it.status != "BELUM_SETOR" },
                setoranWaiting = groupMems.count { it.status == "MENUNGGU_REVIEW" },
                setoranPassed = groupMems.count { it.isPassed },
            )
        }
        val maxMeeting = sessions.maxOfOrNull { it.meeting } ?: 0
        Live.classInfo = Live.classInfo.copy(meetingNow = maxMeeting)
        Live.attendanceSessions = if (targetStudentId != null) {
            val mine = records.filter { it.studentId == targetStudentId }.associateBy { it.sessionId }
            sessions.sortedBy { it.meeting }.map { s ->
                AttendanceSession(
                    meeting = s.meeting,
                    date = fmtDate(s.date),
                    topic = s.topic,
                    status = kindOf(mine[s.id]?.status),
                    note = mine[s.id]?.notes,
                    id = s.id,
                )
            }
        } else {
            // Pementor/Dosen/Admin melihat semua sesi kelompok yang mereka kelola.
            sessions.sortedBy { it.meeting }.map { s ->
                AttendanceSession(
                    meeting = s.meeting,
                    date = fmtDate(s.date),
                    topic = s.topic,
                    status = AttendanceKind.BELUM,
                    id = s.id,
                )
            }
        }

        val slots = Repo.slots()
        val bookings = Repo.bookings(myGroupIds)
        val activeBySlot = bookings.filter { it.status == "ACTIVE" }.associateBy { it.slotId }
        Live.slots.clear()
        Live.slots.addAll(slots.sortedWith(compareBy({ it.date }, { it.start })).map { s ->
            Slot(
                id = s.id.toString(),
                mentor = byId[s.mentorId]?.fullName ?: "-",
                day = dayName(s.date),
                date = fmtDate(s.date),
                time = "${fmtTime(s.start)}–${fmtTime(s.end)}",
                subuh = s.subuh,
                takenBy = activeBySlot[s.id]?.let { b -> groups.firstOrNull { it.id == b.groupId }?.name },
                published = s.status == "AVAILABLE",
                mentorId = s.mentorId,
                gender = if (s.gender == "IKHWAN") Gender.IKHWAN else Gender.AKHWAT,
                status = s.status,
                isoDate = s.date,
                start = s.start,
                end = s.end,
                number = s.number,
            )
        })
        Live.bookings = bookings.map { b ->
            val slot = slots.firstOrNull { it.id == b.slotId }
            Booking(
                id = b.id.toString(),
                mentor = slot?.mentorId?.let { byId[it]?.fullName } ?: "-",
                date = slot?.let { fmtDate(it.date) } ?: "-",
                time = slot?.let { "${fmtTime(it.start)}–${fmtTime(it.end)}" } ?: "-",
                status = if (b.status == "ACTIVE") "Aktif" else "Dibatalkan",
                note = b.cancelReason ?: "",
                slotId = b.slotId,
                groupId = b.groupId,
                rawStatus = b.status,
            )
        }

        val questionRows = runCatching { Repo.questions() }.getOrDefault(emptyList())
        val questionById = questionRows.associateBy { it.id }
        Live.questionBank = questionRows.map {
            QuestionItem(
                topic = it.topic,
                question = it.question,
                active = it.active,
                answer = it.correct,
                id = it.id,
                options = listOf(it.optionA, it.optionB, it.optionC, it.optionD),
            )
        }

        val quizRows = runCatching { Repo.quizzes(myGroupIds) }.getOrDefault(emptyList())
        val quizIds = quizRows.map { it.id }
        val quizItems = runCatching { Repo.quizItems(quizIds) }.getOrDefault(emptyList())
        val quizAttempts = runCatching { Repo.quizAttempts(quizIds) }.getOrDefault(emptyList())
        val myAttemptByQuiz = quizAttempts
            .filter { it.studentId == profile.id }
            .associateBy { it.quizId }

        Live.quizzes = quizRows.map { q ->
            val linkedQuestions = quizItems
                .filter { it.quizId == q.id }
                .sortedBy { it.orderNo }
                .mapNotNull { item ->
                    val dto = questionById[item.questionId] ?: return@mapNotNull null
                    val correctIdx = when (dto.correct.uppercase()) {
                        "B" -> 1
                        "C" -> 2
                        "D" -> 3
                        else -> 0
                    }
                    QuizQuestion(
                        text = dto.question,
                        options = listOf(dto.optionA, dto.optionB, dto.optionC, dto.optionD),
                        correct = correctIdx,
                    )
                }
            val resolvedQuestions = linkedQuestions.ifEmpty { decodeQuizSnapshot(q.description) }
            val myAttempt = myAttemptByQuiz[q.id]
            Quiz(
                id = q.id.toString(),
                title = q.title,
                questions = resolvedQuestions,
                durationMin = q.duration,
                window = "${fmtDate(q.start)} – ${fmtDate(q.end)}",
                done = myAttempt != null,
                score = myAttempt?.autoScore,
            )
        }

        Live.progress = buildProgress(
            students = Live.students,
            sessions = sessions,
            records = records,
            assignments = assignments,
            subs = subs,
            mems = mems,
            quizzes = quizRows,
            attempts = quizAttempts,
            mentorScores = mentorScoreByStudent,
        )
        Live.synced = true
    }.onFailure { e ->
        Live.lastError = e.friendlyMessage("Gagal memuat data dari server. Tarik ke bawah untuk mencoba lagi.")
    }.also {
        Live.syncing = false
    }

    private fun buildProgress(
        students: List<Student>,
        sessions: List<SessionDto>,
        records: List<AttendanceRecordDto>,
        assignments: List<AssignmentDto>,
        subs: List<SubmissionDto>,
        mems: List<MemorizationDto>,
        quizzes: List<QuizDto>,
        attempts: List<QuizAttemptDto>,
        mentorScores: Map<Long, Double>,
    ): List<Progress> {
        if (students.isEmpty()) return emptyList()
        return students.map { st ->
            val sid = st.id.toLongOrNull()
            val myRecords = records.filter { it.studentId == sid }
            val att = mutableListOf<AttendanceKind>()
            sessions.sortedBy { it.meeting }.forEach { s ->
                att += kindOf(myRecords.firstOrNull { it.sessionId == s.id }?.status)
            }
            while (att.size < 16) att += AttendanceKind.BELUM

            val latest = subs.filter { it.studentId == sid && it.isLatest }
            val graded = latest.mapNotNull { it.score }
            val myMem = mems.filter { it.studentId == sid }
            val passed = myMem.count { it.isPassed }
            val memScores = myMem.mapNotNull { it.score }
            val myAttempts = attempts.filter { it.studentId == sid }
            val avgQuiz = if (myAttempts.isEmpty()) 0.0 else myAttempts.map { it.autoScore }.average()

            Progress(
                student = st,
                attendance = att,
                tugasDone = latest.size,
                tugasTotal = assignments.size,
                avgAssignment = if (graded.isEmpty()) 0.0 else graded.average(),
                quizDone = myAttempts.size,
                quizTotal = quizzes.size,
                avgQuiz = avgQuiz,
                surahPassed = passed,
                avgHafalan = if (memScores.isEmpty()) 0.0 else memScores.average(),
                mentorScore = sid?.let { mentorScores[it] } ?: 0.0,
            )
        }
    }
}
