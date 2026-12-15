package id.quranova.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlin.time.Duration.Companion.hours
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// DTO = cermin kolom tabel Supabase.

@Serializable
data class UserDto(
    val id: Long,
    @SerialName("auth_user_id") val authUserId: String? = null,
    @SerialName("nim_nip") val nimNip: String? = null,
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("phone_number") val phone: String? = null,
    val role: String,
    val gender: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class ClassDto(
    val id: Long,
    @SerialName("class_code") val code: String,
    @SerialName("class_name") val name: String,
    @SerialName("department_name") val department: String? = null,
    @SerialName("academic_year") val year: String,
    @SerialName("dosen_id") val dosenId: Long,
)

@Serializable
data class GroupDto(
    val id: Long,
    @SerialName("class_id") val classId: Long? = null,
    val gender: String,
    @SerialName("group_name") val name: String,
    @SerialName("is_combined_group") val combined: Boolean = false,
    @SerialName("pj_user_id") val pjId: Long? = null,
    @SerialName("active_mentor_id") val mentorId: Long? = null,
    @SerialName("target_meetings") val target: Int = 16,
)

@Serializable
data class MaterialDto(
    val id: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    @SerialName("meeting_number") val meeting: Int,
    val title: String,
    @SerialName("content_text") val content: String? = null,
    @SerialName("file_storage_url") val fileUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class AssignmentDto(
    val id: Long,
    @SerialName("material_id") val materialId: Long? = null,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    val title: String,
    val instructions: String? = null,
    val kind: String = "TASK",
    @SerialName("submission_type") val submissionType: String = "BOTH",
    @SerialName("due_date") val dueDate: String,
    val links: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
)

/** Satu baris nilai tugas/kuis (isi assignment_submissions hasil mentor_save_task_grade). */
@Serializable
data class SubmissionDto(
    val id: Long,
    @SerialName("assignment_id") val assignmentId: Long? = null,
    @SerialName("quiz_id") val quizId: Long? = null,
    val kind: String = "TASK",
    @SerialName("student_id") val studentId: Long,
    val score: Double? = null,
    @SerialName("mentor_feedback") val feedback: String? = null,
    @SerialName("graded_by_mentor_id") val gradedBy: Long? = null,
    @SerialName("graded_at") val gradedAt: String? = null,
    @SerialName("summary_text") val summaryText: String? = null,
    @SerialName("file_storage_url") val fileUrl: String? = null,
    @SerialName("submitted_at") val submittedAt: String? = null,
)

@Serializable
data class MemorizationDto(
    val id: Long,
    @SerialName("student_id") val studentId: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("surah_id") val surahId: Int,
    @SerialName("is_passed") val isPassed: Boolean = false,
    val status: String,
    @SerialName("mentor_score") val score: Double? = null,
    @SerialName("mentor_notes") val notes: String? = null,
    @SerialName("video_storage_path") val videoPath: String? = null,
    @SerialName("video_storage_url") val videoUrl: String? = null,
    @SerialName("submitted_at") val submittedAt: String? = null,
)

@Serializable
data class AvailabilityDto(
    val id: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("day_of_week") val day: Int,
    @SerialName("start_time") val start: String,
    @SerialName("end_time") val end: String,
)

@Serializable
data class SurahRef(
    val id: Int,
    @SerialName("surah_number") val number: Int,
)

@Serializable
data class SessionDto(
    val id: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("meeting_number") val meeting: Int,
    @SerialName("session_date") val date: String,
    val topic: String,
)

@Serializable
data class AttendanceRecordDto(
    val id: Long,
    @SerialName("session_id") val sessionId: Long,
    @SerialName("student_id") val studentId: Long,
    val status: String,
    val notes: String? = null,
)

@Serializable
data class TermDto(
    val id: Long,
    val name: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    @SerialName("is_active") val isActive: Boolean = false,
)

@Serializable
data class OfferingDto(
    val id: Long,
    @SerialName("term_id") val termId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    @SerialName("mentor_full_name") val mentorName: String,
    val gender: String,
    @SerialName("day_of_week") val day: Int,
    @SerialName("start_time") val start: String,
    @SerialName("end_time") val end: String,
    @SerialName("is_subuh_session") val subuh: Boolean = false,
    val status: String,
    @SerialName("taken_by_group_id") val takenByGroupId: Long? = null,
    @SerialName("taken_by_group_name") val takenByGroupName: String? = null,
)

@Serializable
data class MentoringAssignmentDto(
    val id: Long,
    @SerialName("term_id") val termId: Long,
    @SerialName("class_id") val classId: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("offering_id") val offeringId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    @SerialName("mentor_full_name") val mentorName: String,
    @SerialName("day_of_week") val day: Int,
    @SerialName("start_time") val start: String,
    @SerialName("end_time") val end: String,
    @SerialName("is_subuh_session") val subuh: Boolean = false,
    @SerialName("group_name") val groupName: String,
    @SerialName("term_end") val termEnd: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("ended_at") val endedAt: String? = null,
    val status: String,
    @SerialName("end_reason") val endReason: String? = null,
    @SerialName("ended_by_name") val endedByName: String? = null,
)

@Serializable
data class QuestionDto(
    val id: Long,
    @SerialName("topic_category") val topic: String,
    @SerialName("question_text") val question: String,
    @SerialName("option_a") val optionA: String = "Opsi A",
    @SerialName("option_b") val optionB: String = "Opsi B",
    @SerialName("option_c") val optionC: String = "Opsi C",
    @SerialName("option_d") val optionD: String = "Opsi D",
    @SerialName("correct_option") val correct: String,
    @SerialName("is_active") val active: Boolean = true,
)

@Serializable
data class WhitelistDto(
    val nim: String,
    @SerialName("student_name") val name: String,
    @SerialName("class_id") val classId: Long,
    @SerialName("assigned_group_id") val groupId: Long? = null,
    val gender: String,
    @SerialName("is_pj_designated") val isPj: Boolean = false,
    @SerialName("is_registered") val isRegistered: Boolean = false,
    @SerialName("registered_user_id") val registeredUserId: Long? = null,
    @SerialName("is_verified_by_dosen") val isVerified: Boolean = false,
)

@Serializable
data class SurahDto(
    val id: Int,
    @SerialName("surah_number") val number: Int,
    @SerialName("surah_name_latin") val latin: String,
    @SerialName("surah_name_arabic") val arabic: String,
    @SerialName("total_ayah") val ayah: Int,
)

@Serializable
data class WeightDto(
    @SerialName("weight_attendance") val attendance: Int = 15,
    @SerialName("weight_assignment") val assignment: Int = 20,
    @SerialName("weight_quiz") val quiz: Int = 20,
    @SerialName("weight_memorization") val memorization: Int = 30,
    @SerialName("weight_mentor_progress") val mentor: Int = 15,
    @SerialName("min_surah_for_grade_a") val minSurah: Int = 20,
    @SerialName("mentoring_siakad_percentage") val siakad: Int = 20,
    @SerialName("config_version") val version: Int = 1,
    @SerialName("is_current") val isCurrent: Boolean = true,
)

@Serializable
data class QuizDto(
    val id: Long,
    @SerialName("class_group_id") val groupId: Long,
    val title: String,
    val description: String? = null,
    @SerialName("duration_minutes") val duration: Int? = null,
    @SerialName("start_time") val start: String? = null,
    @SerialName("end_time") val end: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

/** Baris RPC list_group_tasks: tugas (assignments) + kuis tautan (quizzes) satu kelompok. */
@Serializable
data class TaskRowDto(
    val kind: String,
    val id: Long,
    val title: String,
    @SerialName("description") val description: String? = null,
    @SerialName("due_date") val dueDate: String? = null,
    val links: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
)

/** Baris RPC list_task_grades: nilai per mahasiswa per tugas/kuis. */
@Serializable
data class TaskGradeRowDto(
    @SerialName("student_id") val studentId: Long,
    @SerialName("task_id") val taskId: Long,
    val score: Double? = null,
    val feedback: String? = null,
    @SerialName("graded_at") val gradedAt: String? = null,
)

@Serializable
data class FinalGradeDto(
    @SerialName("student_id") val studentId: Long,
    @SerialName("class_group_id") val classGroupId: Long,
    @SerialName("mentor_progress_score") val mentorScore: Double? = null,
    @SerialName("mentor_scored_by") val mentorScoredBy: Long? = null,
    @SerialName("mentor_scored_at") val mentorScoredAt: String? = null,
    @SerialName("final_approved_score") val score: Double? = null,
    @SerialName("final_grade_letter") val letter: String? = null,
    @SerialName("siakad_20pct_contribution") val siakadContribution: Double? = null,
    @SerialName("pre_test_recitation_notes") val preNotes: String? = null,
    @SerialName("post_test_recitation_notes") val postNotes: String? = null,
    @SerialName("approval_status") val status: String = "DRAFT",
    @SerialName("approved_by_dosen_id") val approvedByDosenId: Long? = null,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("applied_weight_version") val weightVersion: Int = 1,
)

object Repo {
    private fun db() = Cloud.client

    /** URL bertanda tangan untuk video hafalan di bucket privat; hanya berhasil untuk Pementor. */
    suspend fun hafalanVideoUrl(path: String): String =
        db().storage.from("hafalan").createSignedUrl(path, 1.hours)

    /** Direktori pengguna via view aman (email/NIM kosong untuk non-staf); fallback ke tabel bila view belum ada. */
    suspend fun users(): List<UserDto> =
        runCatching { db().from("users_directory").select().decodeList<UserDto>() }
            .getOrElse { db().from("users").select().decodeList<UserDto>() }

    suspend fun classes(): List<ClassDto> =
        db().from("classes").select().decodeList<ClassDto>()

    suspend fun groups(): List<GroupDto> =
        db().from("class_groups").select().decodeList<GroupDto>()

    suspend fun materials(groupIds: List<Long>): List<MaterialDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("learning_materials").select {
            filter { isIn("class_group_id", groupIds) }
        }.decodeList<MaterialDto>()
    }

    suspend fun assignments(groupIds: List<Long>): List<AssignmentDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("assignments").select {
            filter {
                isIn("class_group_id", groupIds)
                eq("kind", "TASK")
            }
        }.decodeList<AssignmentDto>()
    }

    suspend fun submissions(assignmentIds: List<Long>): List<SubmissionDto> {
        if (assignmentIds.isEmpty()) return emptyList()
        return db().from("assignment_submissions").select {
            filter {
                isIn("assignment_id", assignmentIds)
                filterNot("score", FilterOperator.IS, "null")
            }
        }.decodeList<SubmissionDto>()
    }

    suspend fun memorizations(groupIds: List<Long>): List<MemorizationDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("memorization_checklists").select {
            filter { isIn("class_group_id", groupIds) }
        }.decodeList<MemorizationDto>()
    }

    suspend fun sessions(groupIds: List<Long>): List<SessionDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("attendance_sessions").select {
            filter { isIn("class_group_id", groupIds) }
        }.decodeList<SessionDto>()
    }

    suspend fun attendanceRecords(sessionIds: List<Long>): List<AttendanceRecordDto> {
        if (sessionIds.isEmpty()) return emptyList()
        return db().from("attendance_records").select {
            filter { isIn("session_id", sessionIds) }
        }.decodeList<AttendanceRecordDto>()
    }

    suspend fun activeTerm(): TermDto? =
        db().from("mentoring_terms").select {
            filter { eq("is_active", true) }
            limit(1)
        }.decodeSingleOrNull<TermDto>()

    suspend fun offerings(): List<OfferingDto> =
        db().postgrest.rpc("list_mentor_offerings").decodeList<OfferingDto>()

    suspend fun mentoringAssignments(): List<MentoringAssignmentDto> =
        db().postgrest.rpc("list_mentoring_assignments").decodeList<MentoringAssignmentDto>()

    suspend fun availability(groupIds: List<Long>): List<AvailabilityDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("class_availability").select {
            filter { isIn("class_group_id", groupIds) }
        }.decodeList<AvailabilityDto>()
    }

    suspend fun questions(): List<QuestionDto> =
        db().from("question_bank").select().decodeList<QuestionDto>()

    suspend fun whitelist(): List<WhitelistDto> =
        db().from("nim_whitelists").select().decodeList<WhitelistDto>()

    suspend fun surahs(): List<SurahDto> =
        db().from("surah_catalog").select().decodeList<SurahDto>()

    suspend fun currentWeights(): WeightDto? =
        db().from("grade_weights").select {
            filter { eq("is_current", true) }
            limit(1)
        }.decodeSingleOrNull<WeightDto>()

    suspend fun finalGrades(): List<FinalGradeDto> =
        db().from("student_final_grades").select().decodeList<FinalGradeDto>()

    suspend fun quizzes(groupIds: List<Long>): List<QuizDto> {
        if (groupIds.isEmpty()) return emptyList()
        return db().from("quizzes").select {
            filter {
                isIn("class_group_id", groupIds)
                eq("is_published", true)
            }
        }.decodeList<QuizDto>()
    }

    suspend fun quizSubmissions(quizIds: List<Long>): List<SubmissionDto> {
        if (quizIds.isEmpty()) return emptyList()
        return db().from("assignment_submissions").select {
            filter {
                isIn("quiz_id", quizIds)
                filterNot("score", FilterOperator.IS, "null")
            }
        }.decodeList<SubmissionDto>()
    }

    suspend fun groupTasks(groupId: Long): List<TaskRowDto> =
        db().postgrest.rpc("list_group_tasks", buildJsonObject { put("p_group_id", groupId) })
            .decodeList<TaskRowDto>()

    suspend fun taskGrades(groupId: Long, kind: String): List<TaskGradeRowDto> =
        db().postgrest.rpc("list_task_grades", buildJsonObject {
            put("p_group_id", groupId)
            put("p_kind", kind)
        }).decodeList<TaskGradeRowDto>()
}
