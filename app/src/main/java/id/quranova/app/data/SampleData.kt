package id.quranova.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.quranova.app.ui.components.AttendanceKind

private val EmptyClassInfo = ClassInfo(
    code = "",
    short = "",
    name = "Mentoring Al-Qur'an",
    department = "",
    year = "",
    dosen = "",
    meetingNow = 0,
    meetingsTotal = 16,
)

private fun emptyUser(role: Role, gender: Gender? = null) = User(
    id = "",
    nimNip = "",
    name = "",
    role = role,
    gender = gender,
    meta = "",
)

private val EmptyStudent = Student(
    id = "",
    nim = "",
    name = "",
    gender = Gender.AKHWAT,
    group = "",
)

private fun emptyProgress(student: Student) = Progress(
    student = student,
    attendance = List(16) { AttendanceKind.BELUM },
    tugasDone = 0,
    tugasTotal = 1,
    avgAssignment = 0.0,
    quizDone = 0,
    quizTotal = 0,
    avgQuiz = 0.0,
    surahPassed = 0,
    avgHafalan = 0.0,
    mentorScore = 0.0,
)

/**
 * State live aplikasi yang sepenuhnya diisi dari hasil sinkronisasi Supabase oleh [Sync].
 * Tidak ada data demo/simulasi bawaan.
 */
object Live {
    var classInfo by mutableStateOf(EmptyClassInfo)
    var classes by mutableStateOf<List<ClassInfo>>(emptyList())
    var groups by mutableStateOf<List<Group>>(emptyList())
    var mentorGroups by mutableStateOf<List<Group>>(emptyList())
    var students by mutableStateOf<List<Student>>(emptyList())
    var progress by mutableStateOf<List<Progress>>(emptyList())
    var memorizations by mutableStateOf<List<Memorization>>(emptyList())
    var attendanceSessions by mutableStateOf<List<AttendanceSession>>(emptyList())
    var materials by mutableStateOf<List<Material>>(emptyList())
    var assignments by mutableStateOf<List<Assignment>>(emptyList())
    var quizzes by mutableStateOf<List<Quiz>>(emptyList())
    var relations by mutableStateOf<List<MentoringRelation>>(emptyList())
    var whitelist by mutableStateOf<List<WhitelistEntry>>(emptyList())
    var surahs by mutableStateOf<List<Surah>>(emptyList())

    /** Seluruh akun pengelola dari tabel users (diisi [Sync]). */
    var accounts by mutableStateOf<List<User>>(emptyList())

    /** Bobot penilaian aktif dari DB; null = pakai default [Weights]. */
    var weights by mutableStateOf<Weights?>(null)
    var weightVersion by mutableStateOf(1)
    var weightMinSurah by mutableStateOf(20)
    var weightSiakad by mutableStateOf(20)

    /** studentId -> sudah disahkan (APPROVED) di student_final_grades. */
    var approvedGrades by mutableStateOf<Set<Long>>(emptySet())
    /** studentId -> rincian nilai akhir yang disahkan Dosen Pengampu. */
    var approvedGradeDetails by mutableStateOf<Map<Long, ApprovedGrade>>(emptyMap())
    /** studentId -> nama Pementor yang mengisi nilai mentoring. */
    var mentorScoreAuthors by mutableStateOf<Map<Long, String>>(emptyMap())
    /** "$sessionId:$studentId" -> (AttendanceKind, notes) untuk memuat ulang presensi tersimpan. */
    var savedAttendance by mutableStateOf<Map<String, Pair<AttendanceKind, String?>>>(emptyMap())

    var mentorAkhwat by mutableStateOf(emptyUser(Role.PEMENTOR, Gender.AKHWAT))
    var mentorIkhwan by mutableStateOf(emptyUser(Role.PEMENTOR, Gender.IKHWAN))
    var dosen by mutableStateOf(emptyUser(Role.DOSEN))
    var admin by mutableStateOf(emptyUser(Role.ADMIN))
    var pjAkhwat by mutableStateOf(emptyUser(Role.PJ, Gender.AKHWAT))
    var pjIkhwan by mutableStateOf(emptyUser(Role.PJ, Gender.IKHWAN))
    var mahasiswa by mutableStateOf(emptyUser(Role.MAHASISWA))
    var demoStudent by mutableStateOf(EmptyStudent)

    val offerings = mutableStateListOf<Offering>()
    var term by mutableStateOf<Term?>(null)
    val availability = mutableStateListOf<Availability>()

    var myGroupId by mutableStateOf<Long?>(null)
    var myGroupName by mutableStateOf("")
    var myGender by mutableStateOf<Gender?>(null)
    var pendingSetoran by mutableStateOf<List<PendingSetoran>>(emptyList())
    /** Nilai tugas & kuis yang sudah diisi Pementor (semua mahasiswa kelompok). */
    var taskGrades by mutableStateOf<List<TaskGrade>>(emptyList())
    /** studentId -> nama Pementor yang mengisi nilai tugas/kuis. */
    var gradedBy by mutableStateOf<Map<Long, String>>(emptyMap())
    /** Hafalan nyata per mahasiswa (kunci: student id), dipakai Pementor & Dosen. */
    var memorizationsByStudent by mutableStateOf<Map<Long, List<Memorization>>>(emptyMap())
    /** Ringkasan aktivitas per kelompok untuk tab Monitoring Dosen/Pementor. */
    var groupMonitors by mutableStateOf<List<GroupMonitor>>(emptyList())
    val akhwatProgress: List<Progress> get() = progress.filter { it.student.gender == Gender.AKHWAT }

    /** Profil akun yang sedang login di Supabase. */
    var profile by mutableStateOf<Profile?>(null)
    /** Peran baru yang ditetapkan Dosen saat aplikasi berjalan; pengguna diminta masuk ulang. */
    var roleChange by mutableStateOf<Role?>(null)
    var synced by mutableStateOf(false)
    var syncing by mutableStateOf(false)
    var lastError by mutableStateOf<String?>(null)

    fun userFor(role: Role): User {
        val p = profile
        if (p != null) {
            return User(
                id = p.id.toString(),
                nimNip = p.nim ?: "",
                name = p.name,
                role = p.role,
                gender = p.gender,
                meta = p.email,
                phone = p.phone ?: "",
            )
        }
        return when (role) {
            Role.ADMIN -> admin
            Role.DOSEN -> dosen
            Role.PEMENTOR -> mentorAkhwat
            Role.PJ -> pjAkhwat
            Role.MAHASISWA -> mahasiswa
        }
    }

    fun applyProfile(p: Profile?) {
        profile = p
        if (p == null) return
        val me = User(
            id = p.id.toString(),
            nimNip = p.nim ?: "",
            name = p.name,
            role = p.role,
            gender = p.gender,
            meta = p.email,
            phone = p.phone ?: "",
        )
        when (p.role) {
            Role.ADMIN -> admin = me
            Role.DOSEN -> dosen = me
            Role.PEMENTOR -> {
                if (p.gender == Gender.IKHWAN) mentorIkhwan = me else mentorAkhwat = me
            }
            Role.PJ -> {
                if (p.gender == Gender.IKHWAN) pjIkhwan = me else pjAkhwat = me
                demoStudent = Student(
                    id = me.id,
                    nim = me.nimNip,
                    name = me.name,
                    gender = p.gender ?: Gender.AKHWAT,
                    group = myGroupName,
                    isPj = true,
                )
            }
            Role.MAHASISWA -> {
                mahasiswa = me
                demoStudent = Student(
                    id = me.id,
                    nim = me.nimNip,
                    name = me.name,
                    gender = p.gender ?: Gender.AKHWAT,
                    group = myGroupName,
                )
            }
        }
    }

    /** Bersihkan seluruh state saat pengguna keluar (sign out). */
    fun reset() {
        classInfo = EmptyClassInfo
        classes = emptyList()
        groups = emptyList()
        mentorGroups = emptyList()
        students = emptyList()
        progress = emptyList()
        memorizations = emptyList()
        attendanceSessions = emptyList()
        materials = emptyList()
        assignments = emptyList()
        quizzes = emptyList()
        relations = emptyList()
        offerings.clear()
        term = null
        whitelist = emptyList()
        surahs = emptyList()
        accounts = emptyList()
        weights = null
        weightVersion = 1
        weightMinSurah = 20
        weightSiakad = 20
        approvedGrades = emptySet()
        approvedGradeDetails = emptyMap()
        mentorScoreAuthors = emptyMap()
        savedAttendance = emptyMap()
        mentorAkhwat = emptyUser(Role.PEMENTOR, Gender.AKHWAT)
        mentorIkhwan = emptyUser(Role.PEMENTOR, Gender.IKHWAN)
        dosen = emptyUser(Role.DOSEN)
        admin = emptyUser(Role.ADMIN)
        pjAkhwat = emptyUser(Role.PJ, Gender.AKHWAT)
        pjIkhwan = emptyUser(Role.PJ, Gender.IKHWAN)
        mahasiswa = emptyUser(Role.MAHASISWA)
        demoStudent = EmptyStudent
        availability.clear()
        myGroupId = null
        myGroupName = ""
        myGender = null
        pendingSetoran = emptyList()
        taskGrades = emptyList()
        gradedBy = emptyMap()
        groupMonitors = emptyList()
        profile = null
        roleChange = null
        synced = false
        syncing = false
        lastError = null
    }
}

/** Alias bacaan untuk state live Supabase ([Live]). */
object Sample {
    val classInfo get() = Live.classInfo
    val classes get() = Live.classes
    val groups get() = Live.groups
    val mentorGroups get() = Live.mentorGroups
    val students get() = Live.students
    val progress get() = Live.progress
    val akhwatProgress get() = Live.akhwatProgress
    val memorizations get() = Live.memorizations
    val attendanceSessions get() = Live.attendanceSessions
    val materials get() = Live.materials
    val assignments get() = Live.assignments
    val quizzes get() = Live.quizzes
    val relations get() = Live.relations
    val whitelist get() = Live.whitelist
    val surahs get() = Live.surahs
    val accounts get() = Live.accounts
    val weights get() = Live.weights
    val weightVersion get() = Live.weightVersion
    val weightMinSurah get() = Live.weightMinSurah
    val weightSiakad get() = Live.weightSiakad
    val approvedGrades get() = Live.approvedGrades
    val approvedGradeDetails get() = Live.approvedGradeDetails
    val mentorScoreAuthors get() = Live.mentorScoreAuthors
    val savedAttendance get() = Live.savedAttendance
    val usersForAdmin: List<User>
        get() = Live.accounts.filter { it.role != Role.MAHASISWA }
    val offerings get() = Live.offerings
    val term get() = Live.term
    val availability get() = Live.availability
    val myGroupId get() = Live.myGroupId
    val myGroupName get() = Live.myGroupName
    val myGender get() = Live.myGender
    val pendingSetoran get() = Live.pendingSetoran
    val taskGrades get() = Live.taskGrades
    val gradedBy get() = Live.gradedBy
    val memorizationsByStudent get() = Live.memorizationsByStudent
    val groupMonitors get() = Live.groupMonitors
    val mentorAkhwat get() = Live.mentorAkhwat
    val mentorIkhwan get() = Live.mentorIkhwan
    val dosen get() = Live.dosen
    val admin get() = Live.admin
    val pjAkhwat get() = Live.pjAkhwat
    val pjIkhwan get() = Live.pjIkhwan
    val mahasiswa get() = Live.mahasiswa
    val demoStudent get() = Live.demoStudent

    fun userFor(role: Role): User = Live.userFor(role)

    fun myProgress(): Progress {
        val myId = Live.profile?.id?.toString()
        return progress.firstOrNull { myId != null && it.student.id == myId }
            ?: progress.firstOrNull { it.student.id == demoStudent.id }
            ?: emptyProgress(demoStudent)
    }

    fun myApprovedGrade(): ApprovedGrade? {
        val myId = Live.profile?.id ?: demoStudent.id.toLongOrNull() ?: return null
        return approvedGradeDetails[myId]
    }
}
