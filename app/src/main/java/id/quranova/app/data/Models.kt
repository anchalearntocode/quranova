package id.quranova.app.data

import id.quranova.app.ui.components.AttendanceKind

enum class Role(val label: String, val meta: String) {
    ADMIN("Admin", "Otoritas sistem"),
    DOSEN("Dosen Pengampu", "Pemegang keputusan nilai"),
    PEMENTOR("Pementor", "Pembimbing kelompok"),
    PJ("PJ Kelas", "Penanggung jawab kelompok"),
    MAHASISWA("Mahasiswa", "Peserta mentoring"),
}

enum class Gender(val label: String) {
    IKHWAN("Ikhwan"), AKHWAT("Akhwat")
}

data class User(
    val id: String,
    val nimNip: String,
    val name: String,
    val role: Role,
    val gender: Gender?,
    val meta: String,
    val phone: String = "",
)

data class ClassInfo(
    val id: Long = 0,
    val code: String,
    val short: String,
    val name: String,
    val department: String,
    val year: String,
    val dosen: String,
    val meetingNow: Int = 0,
    val meetingsTotal: Int = 16,
    val combined: Boolean = false,
)

data class Group(
    val id: String,
    val name: String,
    val gender: Gender,
    val mentor: String,
    val mentorPhone: String,
    val pj: String,
    val members: Int,
    val combined: Boolean = false,
    val classCode: String = "",
    val classId: Long? = null,
    val target: Int = 16,
)

data class Student(
    val id: String,
    val nim: String,
    val name: String,
    val gender: Gender,
    val group: String,
    val isPj: Boolean = false,
    val registered: Boolean = true,
    val classCode: String = "",
)

data class Weights(
    val attendance: Int = 15,
    val assignment: Int = 20,
    val quiz: Int = 20,
    val memorization: Int = 30,
    val mentor: Int = 15,
) {
    val total: Int get() = attendance + assignment + quiz + memorization + mentor
}

data class Progress(
    val student: Student,
    val attendance: List<AttendanceKind>,
    val tugasDone: Int,
    val tugasTotal: Int,
    val avgAssignment: Double,
    val quizDone: Int,
    val quizTotal: Int,
    val avgQuiz: Double,
    val surahPassed: Int,
    val avgHafalan: Double,
    val mentorScore: Double,
) {
    val hadir: Int get() = attendance.count { it == AttendanceKind.HADIR }
    val meetingsHeld: Int get() = attendance.count { it != AttendanceKind.BELUM }
    val attendancePct: Double get() = if (meetingsHeld == 0) 0.0 else hadir * 100.0 / meetingsHeld
    val hafalanPct: Double get() = surahPassed * 100.0 / 25.0

    fun recommended(w: Weights): Double =
        attendancePct * w.attendance / 100.0 +
            avgAssignment * w.assignment / 100.0 +
            avgQuiz * w.quiz / 100.0 +
            hafalanPct * w.memorization / 100.0 +
            mentorScore * w.mentor / 100.0

    /** Kontribusi 20% ke mata kuliah Agama (siakad_20pct_contribution). */
    fun siakadContribution(w: Weights): Double = recommended(w) * 0.2

    fun letter(w: Weights): String = letterFor(recommended(w), surahPassed, mentorScore)

    fun rawLetter(w: Weights): String = letterFor(recommended(w))

    fun eligibleForA(w: Weights): Boolean =
        surahPassed >= 20 && mentorScore >= 60.0 && recommended(w) >= 85.0

    /** Skor angka sudah A, tetapi hafalan atau mentoring menahan hurufnya. */
    fun blockedFromA(w: Weights): Boolean = recommended(w) >= 85.0 && !eligibleForA(w)
}

fun letterFor(score: Double, surahPassed: Int = 25, mentorScore: Double = 100.0): String {
    val raw = when {
        score >= 85 -> "A"
        score >= 80 -> "A-"
        score >= 75 -> "B+"
        score >= 70 -> "B"
        score >= 65 -> "B-"
        score >= 60 -> "C+"
        score >= 55 -> "C"
        score >= 45 -> "D"
        else -> "E"
    }
    // Syarat Dosen: A hanya jika >=20 surah lulus dan mentoring di atas C.
    return if (raw == "A" && (surahPassed < 20 || mentorScore < 60.0)) "A-" else raw
}

data class ApprovedGrade(
    val studentId: Long,
    val score: Double,
    val letter: String,
    val siakadContribution: Double,
    val preNotes: String?,
    val postNotes: String?,
    val approvedBy: String,
    val approvedAt: String,
    val weightVersion: Int,
)

data class Surah(
    val number: Int,
    val latin: String,
    val arabic: String,
    val ayah: Int,
    val id: Int = 0,
)

enum class MemorizationStatus(val label: String) {
    BELUM_SETOR("Belum setor"),
    MENUNGGU_REVIEW("Menunggu review"),
    PERLU_PERBAIKAN("Perlu perbaikan"),
    LULUS("Lulus"),
}

data class Memorization(
    val surah: Int,
    val status: MemorizationStatus,
    val score: Double? = null,
    val note: String? = null,
    val id: Long? = null,
    val videoUrl: String? = null,
    val videoPath: String? = null,
) {
    val passed: Boolean get() = status == MemorizationStatus.LULUS
}

data class AttendanceSession(
    val meeting: Int,
    val date: String,
    val topic: String,
    val status: AttendanceKind,
    val note: String? = null,
    val id: Long? = null,
)

data class Material(
    val id: Long = 0,
    val meeting: Int,
    val title: String,
    val summary: String,
    val date: String,
    val file: String,
    val url: String? = null,
)

data class Assignment(
    val id: String,
    val title: String,
    val meeting: Int,
    val due: String,
    val instructions: String,
    val links: List<String> = emptyList(),
    val createdAt: String = "",
    val score: Double? = null,
    val feedback: String? = null,
    /** Jumlah tugas kelompok (untuk progres dinilai Pementor). */
    val taskTotal: Int = 0,
    /** Jumlah mahasiswa yang sudah dinilai untuk tugas ini. */
    val done: Int = 0,
    /** Komentar/hasil pengumpulan mahasiswa untuk tugas ini. */
    val submissionNote: String? = null,
    val submissionFileUrl: String? = null,
    val submittedAt: String? = null,
) {
    val graded: Boolean get() = score != null
    val submitted: Boolean get() = !submissionNote.isNullOrBlank() || !submissionFileUrl.isNullOrBlank()

    fun withSubmission(note: String?, fileUrl: String?, at: String?): Assignment =
        copy(
            submissionNote = note?.ifBlank { null } ?: submissionNote,
            submissionFileUrl = fileUrl?.ifBlank { null } ?: submissionFileUrl,
            submittedAt = at ?: submittedAt,
        )
}

data class Quiz(
    val id: String,
    val title: String,
    val link: String,
    val due: String,
    val createdAt: String = "",
    val score: Double? = null,
)

/** Nilai satu tugas/kuis yang sudah diisi Pementor. */
data class TaskGrade(
    val kind: String,
    val taskId: Long,
    val studentId: Long,
    val score: Double,
    val feedback: String?,
    val gradedAt: String,
    val submissionNote: String? = null,
    val submissionFileUrl: String? = null,
    val submittedAt: String? = null,
)

/** Semester mentoring. Relasi kelas-Pementor berakhir saat semester selesai. */
data class Term(
    val id: Long,
    val name: String,
    val startDate: String,
    val endDate: String,
)

/** Tawaran jadwal tetap Pementor: pola hari + jam yang berulang tiap pekan. */
data class Offering(
    val id: Long,
    val mentorId: Long,
    val mentor: String,
    val gender: Gender,
    val day: Int,
    val dayName: String,
    val start: String,
    val end: String,
    val subuh: Boolean,
    val status: String,
    val takenByGroup: String? = null,
    val takenByGroupId: Long? = null,
) {
    val time: String get() = "${start.take(5).replace(':', '.')}–${end.take(5).replace(':', '.')}"
    val isOpen: Boolean get() = status == "OPEN"
}

/** Relasi kelas dengan Pementor yang berlaku sampai akhir semester. */
data class MentoringRelation(
    val id: Long,
    val groupId: Long,
    val groupName: String,
    val classId: Long,
    val mentorId: Long,
    val mentor: String,
    val offeringId: Long,
    val day: Int,
    val dayName: String,
    val start: String,
    val end: String,
    val subuh: Boolean,
    val termEndIso: String,
    val startedAt: String,
    val endedAt: String?,
    val status: String,
    val endReason: String?,
    val endedBy: String?,
) {
    val time: String get() = "${start.take(5).replace(':', '.')}–${end.take(5).replace(':', '.')}"
    val isActive: Boolean get() = status == "ACTIVE" && termEndIso >= java.time.LocalDate.now().toString()
}

data class Availability(
    val id: Long,
    val day: Int,
    val dayName: String,
    val start: String,
    val end: String,
) {
    val time: String get() = "${start.replace(':', '.')}–${end.replace(':', '.')}"
}

/** Ringkasan aktivitas satu kelompok untuk monitoring Dosen/Pementor. */
data class GroupMonitor(
    val groupId: Long,
    val groupName: String,
    val classShort: String,
    val gender: Gender,
    val mentor: String,
    val pj: String,
    val target: Int,
    val students: Int,
    val sessionsHeld: Int,
    val lastSessionDate: String?,
    val lastSessionTopic: String?,
    val attendanceFilled: Int,
    val hadir: Int,
    val izin: Int,
    val sakit: Int,
    val alpa: Int,
    val setoranSubmitted: Int,
    val setoranWaiting: Int,
    val setoranPassed: Int,
) {
    val hasMentor: Boolean get() = mentor.isNotBlank() && mentor != "-"
    val hasPj: Boolean get() = pj.isNotBlank() && pj != "-"
    val started: Boolean get() = sessionsHeld > 0
    val attendanceExpected: Int get() = sessionsHeld * students
    val attendancePct: Double
        get() = if (attendanceExpected == 0) 0.0 else attendanceFilled * 100.0 / attendanceExpected
}

data class PendingSetoran(
    val id: Long,
    val studentId: Long,
    val studentName: String,
    val surahNumber: Int,
    val surahLatin: String,
    val ayah: Int,
    val videoUrl: String?,
    val videoPath: String?,
    val note: String?,
    val submittedAt: String,
)

data class WhitelistEntry(
    val nim: String,
    val name: String,
    val gender: Gender,
    val registered: Boolean,
    val isPj: Boolean = false,
    val classCode: String = "",
    val classId: Long? = null,
    val groupName: String? = null,
    val verified: Boolean = false,
    val userId: Long? = null,
)
