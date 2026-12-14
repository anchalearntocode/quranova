package id.quranova.app.data

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

@Serializable
private data class MaterialInsert(
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    @SerialName("meeting_number") val meeting: Int,
    val title: String,
    @SerialName("content_text") val content: String?,
    @SerialName("file_storage_url") val fileUrl: String?,
)

@Serializable
private data class AttendanceUpsert(
    @SerialName("session_id") val sessionId: Long,
    @SerialName("student_id") val studentId: Long,
    val status: String,
    val notes: String? = null,
)

@Serializable
private data class MemorizationUpsert(
    @SerialName("student_id") val studentId: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("surah_id") val surahId: Int,
    @SerialName("is_passed") val isPassed: Boolean,
    val status: String,
    @SerialName("mentor_score") val score: Double? = null,
    @SerialName("mentor_notes") val notes: String? = null,
    @SerialName("verified_by_mentor_id") val mentorId: Long? = null,
)

@Serializable
private data class HafalanVideoUpsert(
    @SerialName("student_id") val studentId: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("surah_id") val surahId: Int,
    val status: String = "MENUNGGU_REVIEW",
    @SerialName("video_storage_path") val videoPath: String,
    @SerialName("video_storage_url") val videoUrl: String? = null,
    @SerialName("submitted_at") val submittedAt: String,
)

@Serializable
private data class AvailabilityInsert(
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("day_of_week") val day: Int,
    @SerialName("start_time") val start: String,
    @SerialName("end_time") val end: String,
)

@Serializable
private data class SessionInsert(
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("mentor_id") val mentorId: Long,
    @SerialName("meeting_number") val meeting: Int,
    @SerialName("session_date") val date: String,
    val topic: String,
)

@Serializable
private data class MentorScoreUpsert(
    @SerialName("student_id") val studentId: Long,
    @SerialName("class_id") val classId: Long,
    @SerialName("class_group_id") val groupId: Long,
    @SerialName("mentor_progress_score") val mentorScore: Double,
)

@Serializable
data class WhitelistInsert(
    val nim: String,
    @SerialName("student_name") val name: String,
    @SerialName("class_id") val classId: Long,
    @SerialName("assigned_group_id") val groupId: Long?,
    val gender: String,
    @SerialName("added_by_user_id") val addedByUserId: Long,
)

@Serializable
private data class DosenInsert(
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("nim_nip") val nimNip: String?,
    val role: String,
    @SerialName("is_active") val isActive: Boolean,
)

@Serializable
private data class NimRow(val nim: String)

@Serializable
private data class UserIdRow(val id: Long)

@Serializable
private data class GroupGenderRow(val id: Long, val gender: String)

private fun safeName(fileName: String): String =
    fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60)

/** Ambil path objek dari URL publik/bertanda tangan, atau nilai path mentah. */
internal fun materialPath(fileUrl: String): String? =
    storagePath(fileUrl, "materials")

/** Path objek bucket submissions dari URL publik/bertanda tangan atau path mentah. */
internal fun submissionPath(fileUrl: String): String? =
    storagePath(fileUrl, "submissions")

private fun storagePath(fileUrl: String, bucket: String): String? {
    val marker = listOf("/object/public/$bucket/", "/object/sign/$bucket/")
        .firstOrNull { fileUrl.contains(it) }
    val path = when {
        marker != null -> fileUrl.substringAfter(marker).substringBefore('?')
        fileUrl.startsWith("http") -> null
        else -> fileUrl
    }
    return path?.takeIf { it.isNotBlank() }
}

private fun nowIso(): String = Instant.now().toString()

/** Buang URL/header/token dari pesan error RPC; sisakan kalimat pesan server. */
private fun <T> Result<T>.mapRpcError(): Result<T> = recoverCatching { e ->
    val raw = e.message.orEmpty()
    val first = raw.substringBefore("\nURL:").substringBefore("URL:").trim()
    throw IllegalStateException(first.ifBlank { "Permintaan ditolak server." })
}

object RepoWrite {
    private fun db() = Cloud.client

    private inline fun <T> writeCatching(block: () -> T): Result<T> =
        runCatching(block).mapFriendlyError("Gagal menyimpan perubahan. Silakan coba lagi.")

    suspend fun uploadMaterial(
        groupId: Long,
        mentorId: Long,
        meeting: Int,
        title: String,
        content: String,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): Result<Unit> = writeCatching {
        val bucket = db().storage.from("materials")
        val path = "g$groupId/m$meeting-${System.currentTimeMillis()}-${safeName(fileName)}"
        bucket.upload(path, bytes) {
            upsert = true
            contentType = mime.let { io.ktor.http.ContentType.parse(it) }
        }
        val url = path
        db().from("learning_materials").insert(
            MaterialInsert(
                groupId = groupId,
                mentorId = mentorId,
                meeting = meeting,
                title = title.ifBlank { fileName },
                content = content.ifBlank { null },
                fileUrl = url,
            ),
        )
    }

    suspend fun updateMaterial(
        materialId: Long,
        groupId: Long,
        title: String,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): Result<Unit> = runCatching {
        val bucket = db().storage.from("materials")
        val path = "g$groupId/m-${System.currentTimeMillis()}-${safeName(fileName)}"
        bucket.upload(path, bytes) {
            upsert = true
            contentType = mime.let { io.ktor.http.ContentType.parse(it) }
        }
        val url = path
        db().from("learning_materials").update({
            set("title", title.ifBlank { fileName })
            set("file_storage_url", url)
        }) {
            filter { eq("id", materialId) }
        }
        val oldPath = (Live.materials.firstOrNull { it.id == materialId }?.url).let { old ->
            old?.let { materialPath(it) }
        }
        if (oldPath != null) {
            runCatching { bucket.delete(oldPath) }
        }
    }

    suspend fun deleteMaterial(materialId: Long): Result<Unit> = runCatching {
        val oldPath = (Live.materials.firstOrNull { it.id == materialId }?.url).let { old ->
            old?.let { materialPath(it) }
        }
        runCatching {
            db().from("learning_materials").delete { filter { eq("id", materialId) } }
        }.getOrElse { e ->
            val msg = e.message.orEmpty()
            if (msg.contains("23503") || msg.contains("foreign key", ignoreCase = true)) {
                error("MATERI_DIPAKAI_TUGAS")
            } else {
                throw e
            }
        }
        if (oldPath != null) {
            runCatching { db().storage.from("materials").delete(oldPath) }
        }
    }

    suspend fun gradeSubmission(
        submissionId: Long,
        score: Double,
        feedback: String?,
        mentorId: Long,
    ): Result<Unit> = writeCatching {
        db().from("assignment_submissions").update({
            set("score", score)
            set("mentor_feedback", feedback)
            set("graded_by_mentor_id", mentorId)
            set("graded_at", nowIso())
        }) {
            filter { eq("id", submissionId) }
        }
    }

    /** Unggah berkas hasil tugas (opsional) ke bucket submissions lalu kembalikan path objeknya. */
    suspend fun uploadSubmissionFile(
        studentId: Long,
        assignmentId: Long,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): Result<String> = writeCatching {
        val bucket = db().storage.from("submissions")
        val path = "u$studentId/a$assignmentId-${System.currentTimeMillis()}-${safeName(fileName)}"
        bucket.upload(path, bytes) {
            upsert = true
            contentType = mime.let { io.ktor.http.ContentType.parse(it) }
        }
        path
    }

    /** Mahasiswa mengirim komentar dan/atau berkas hasil tugas; nilai tetap diisi Pementor. */
    suspend fun saveSubmission(
        assignmentId: Long,
        summary: String,
        fileUrl: String?,
    ): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "student_save_submission",
            buildJsonObject {
                put("p_assignment_id", assignmentId)
                put("p_summary", summary.trim())
                put("p_file_url", fileUrl?.trim())
            },
        )
    }

    suspend fun saveAttendance(        sessionId: Long,
        studentId: Long,
        status: String,
        notes: String?,
    ): Result<Unit> = writeCatching {
        db().from("attendance_records").upsert(
            AttendanceUpsert(sessionId, studentId, status, notes),
        ) { onConflict = "session_id,student_id" }
    }

    suspend fun createAttendanceSession(
        groupId: Long,
        mentorId: Long,
        meetingNumber: Int,
        isoDate: String,
        topic: String,
    ): Result<Long> = writeCatching {
        val inserted = db().from("attendance_sessions").insert(
            SessionInsert(
                groupId = groupId,
                mentorId = mentorId,
                meeting = meetingNumber,
                date = isoDate.trim(),
                topic = topic.trim(),
            ),
        ) { select() }.decodeSingle<SessionDto>()
        inserted.id
    }

    suspend fun saveMentorScore(
        studentId: Long,
        classId: Long,
        groupId: Long,
        score: Double,
    ): Result<Unit> = writeCatching {
        db().from("student_final_grades").upsert(
            MentorScoreUpsert(
                studentId = studentId,
                classId = classId,
                groupId = groupId,
                mentorScore = score.coerceIn(0.0, 100.0),
            ),
        ) { onConflict = "student_id" }
    }

    suspend fun saveMemorization(
        studentId: Long,
        groupId: Long,
        surahId: Int,
        status: String,
        score: Double?,
        notes: String?,
        mentorId: Long?,
    ): Result<Unit> = writeCatching {
        db().from("memorization_checklists").upsert(
            MemorizationUpsert(
                studentId = studentId,
                groupId = groupId,
                surahId = surahId,
                isPassed = status == "LULUS",
                status = status,
                score = score,
                notes = notes,
                mentorId = mentorId,
            ),
        ) { onConflict = "student_id,surah_id" }
    }

    suspend fun uploadHafalanVideo(
        studentId: Long,
        groupId: Long,
        surahCatalogId: Int,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): Result<Unit> = writeCatching {
        val bucket = db().storage.from("hafalan")
        val path = "u$studentId/s$surahCatalogId-${System.currentTimeMillis()}-${safeName(fileName)}"
        bucket.upload(path, bytes) {
            upsert = true
            contentType = mime.let { io.ktor.http.ContentType.parse(it) }
        }
        // Bucket hafalan privat: hanya path yang disimpan, URL dibuat bertanda tangan
        // saat Pementor membuka video.
        db().from("memorization_checklists").upsert(
            HafalanVideoUpsert(
                studentId = studentId,
                groupId = groupId,
                surahId = surahCatalogId,
                videoPath = path,
                videoUrl = null,
                submittedAt = nowIso(),
            ),
        ) { onConflict = "student_id,surah_id" }
    }

    suspend fun reviewSetoran(
        memId: Long,
        approve: Boolean,
        score: Double,
        notes: String?,
        mentorId: Long,
    ): Result<Unit> = writeCatching {
        db().from("memorization_checklists").update({
            set("status", if (approve) "LULUS" else "PERLU_PERBAIKAN")
            set("is_passed", approve)
            set("mentor_score", score)
            set("mentor_notes", notes)
            set("verified_by_mentor_id", mentorId)
            set("verified_at", nowIso())
            set("reviewed_at", nowIso())
            if (approve) {
                set("video_storage_path", null as String?)
                set("video_storage_url", null as String?)
            }
        }) {
            filter { eq("id", memId) }
        }
    }

    suspend fun deleteHafalanVideo(path: String): Result<Unit> = writeCatching {
        db().storage.from("hafalan").delete(path)
    }

    suspend fun claimOffering(offeringId: Long, groupId: Long): Result<Long> = writeCatching {
        db().postgrest.rpc(
            "pj_claim_offering",
            buildJsonObject {
                put("p_offering_id", offeringId)
                put("p_group_id", groupId)
            },
        ).decodeAs<Long>()
    }

    suspend fun releaseAssignment(assignmentId: Long, reason: String): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "release_mentoring_assignment",
            buildJsonObject {
                put("p_assignment_id", assignmentId)
                put("p_reason", reason.trim())
            },
        )
        Unit
    }

    suspend fun saveOffering(
        day: Int,
        start: String,
        end: String,
        subuh: Boolean,
        offeringId: Long? = null,
    ): Result<Long> = writeCatching {
        db().postgrest.rpc(
            "mentor_save_offering",
            buildJsonObject {
                put("p_day", day)
                put("p_start", start)
                put("p_end", end)
                put("p_subuh", subuh)
                if (offeringId != null) put("p_id", offeringId)
            },
        ).decodeAs<Long>()
    }

    suspend fun withdrawOffering(offeringId: Long): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "mentor_withdraw_offering",
            buildJsonObject { put("p_id", offeringId) },
        )
        Unit
    }

    suspend fun saveTerm(name: String, startIso: String, endIso: String): Result<Long> = writeCatching {
        db().postgrest.rpc(
            "admin_save_term",
            buildJsonObject {
                put("p_name", name.trim())
                put("p_start", startIso)
                put("p_end", endIso)
            },
        ).decodeAs<Long>()
    }

    suspend fun addAvailability(
        groupId: Long,
        day: Int,
        start: String,
        end: String,
    ): Result<Unit> = writeCatching {
        db().from("class_availability").insert(
            AvailabilityInsert(groupId = groupId, day = day, start = start, end = end),
        )
    }

    suspend fun removeAvailability(id: Long): Result<Unit> = writeCatching {
        db().from("class_availability").delete { filter { eq("id", id) } }
    }

    // --- Aksi Admin (lewat RPC security definer, RBAC dicek di server) ---

    suspend fun adminCreateAccount(
        email: String,
        password: String,
        fullName: String,
        role: String,
        nimNip: String?,
        phone: String?,
        gender: String?,
    ): Result<Long> = writeCatching {
        db().postgrest.rpc(
            "admin_create_account",
            buildJsonObject {
                put("p_email", email.trim())
                put("p_password", password)
                put("p_full_name", fullName.trim())
                put("p_role", role)
                put("p_nim_nip", nimNip)
                put("p_phone", phone)
                put("p_gender", gender)
            },
        ).decodeAs<Long>()
    }

    suspend fun adminCreateClass(
        code: String,
        name: String,
        department: String,
        year: String,
        dosenId: Long,
        combined: Boolean,
    ): Result<Long> = writeCatching {
        db().postgrest.rpc(
            "admin_create_class",
            buildJsonObject {
                put("p_code", code.trim())
                put("p_name", name.trim())
                put("p_department", department.trim())
                put("p_year", year)
                put("p_dosen_id", dosenId)
                put("p_combined", combined)
            },
        ).decodeAs<Long>()
    }

    suspend fun adminSaveWeights(
        attendance: Int,
        assignment: Int,
        quiz: Int,
        memorization: Int,
        mentor: Int,
        minSurah: Int,
        siakad: Int,
    ): Result<Int> = writeCatching {
        db().postgrest.rpc(
            "admin_save_weights",
            buildJsonObject {
                put("p_attendance", attendance)
                put("p_assignment", assignment)
                put("p_quiz", quiz)
                put("p_memorization", memorization)
                put("p_mentor", mentor)
                put("p_min_surah", minSurah)
                put("p_siakad", siakad)
            },
        ).decodeAs<Int>()
    }

    suspend fun adminAddWhitelist(
        nim: String,
        name: String,
        classCode: String,
        gender: String,
        groupName: String?,
    ): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "admin_add_whitelist",
            buildJsonObject {
                put("p_nim", nim.trim())
                put("p_name", name.trim())
                put("p_class_code", classCode)
                put("p_gender", gender)
                put("p_group_name", groupName)
            },
        )
        Unit
    }

    suspend fun findExistingNims(nims: List<String>): Result<Set<String>> = runCatching {
        if (nims.isEmpty()) return@runCatching emptySet()
        val result = db().from("nim_whitelists").select(
            columns = Columns.list("nim"),
        ) {
            filter { isIn("nim", nims) }
        }
        result.decodeList<NimRow>().map { it.nim }.toSet()
    }

    suspend fun adminInsertWhitelistRows(
        rows: List<WhitelistInsert>,
        onChunk: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): Result<Int> = runCatching {
        var inserted = 0
        rows.chunked(50).forEachIndexed { index, chunk ->
            db().from("nim_whitelists").insert(chunk)
            inserted += chunk.size
            onChunk(inserted, rows.size)
        }
        inserted
    }

    suspend fun adminCreateDosen(
        fullName: String,
        email: String,
        nimNip: String?,
    ): Result<Long> = runCatching {
        val inserted = db().from("users").insert(
            DosenInsert(
                fullName = fullName.trim(),
                email = email.trim(),
                nimNip = nimNip?.trim()?.ifBlank { null },
                role = "DOSEN",
                isActive = true,
            ),
        ) {
            select()
        }
        inserted.decodeSingle<UserDto>().id
    }

    suspend fun adminUpdateAccount(
        userId: Long,
        fullName: String,
        nimNip: String?,
        phone: String?,
        gender: String?,
        role: String,
    ): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "admin_update_account",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_full_name", fullName.trim())
                put("p_nim_nip", nimNip)
                put("p_phone", phone)
                put("p_gender", gender)
                put("p_role", role)
            },
        )
        Unit
    }.mapRpcError()

    suspend fun adminDeleteAccount(userId: Long): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "admin_delete_account",
            buildJsonObject { put("p_user_id", userId) },
        )
        Unit
    }.mapRpcError()

    suspend fun adminDeleteClass(classId: Long, confirmCode: String): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "admin_delete_class",
            buildJsonObject {
                put("p_class_id", classId)
                put("p_confirm_code", confirmCode)
            },
        )
        Unit
    }.mapRpcError()

    suspend fun adminUpdateGroup(
        groupId: Long,
        groupName: String,
        targetMeetings: Int,
        combined: Boolean,
    ): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "admin_update_group",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_group_name", groupName.trim())
                put("p_target_meetings", targetMeetings)
                put("p_combined", combined)
            },
        )
        Unit
    }.mapRpcError()

    suspend fun adminDeleteGroup(groupId: Long): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "admin_delete_group",
            buildJsonObject { put("p_group_id", groupId) },
        )
        Unit
    }.mapRpcError()

    suspend fun findUserConflicts(email: String, nimNip: String?): Result<Pair<Boolean, Boolean>> = runCatching {
        val byEmail = db().from("users").select(Columns.list("id")) {
            filter { eq("email", email.trim()) }
        }.decodeList<UserIdRow>().isNotEmpty()

        val byNip = if (nimNip.isNullOrBlank()) false else {
            db().from("users").select(Columns.list("id")) {
                filter { eq("nim_nip", nimNip.trim()) }
            }.decodeList<UserIdRow>().isNotEmpty()
        }
        byEmail to byNip
    }

    /** Kelompok kelas untuk gender tertentu (untuk memindah assigned_group_id saat gender berubah). */
    suspend fun groupIdForGender(classId: Long, gender: String): Result<Long?> = runCatching {
        val rows = db().from("class_groups").select(Columns.list("id", "gender")) {
            filter { eq("class_id", classId) }
        }.decodeList<GroupGenderRow>()
        rows.firstOrNull { it.gender == gender }?.id
    }

    /**
     * Update satu baris whitelist. Untuk baris belum terdaftar boleh ubah nim/nama/gender;
     * untuk baris terdaftar/PJ hanya nama. Perubahan NIM dilakukan atomik dalam satu update.
     */
    suspend fun adminUpdateWhitelist(
        oldNim: String,
        newNim: String,
        name: String,
        gender: String,
        newGroupId: Long?,
        canChangeIdentity: Boolean,
    ): Result<Unit> = runCatching {
        db().from("nim_whitelists").update({
            set("student_name", name.trim())
            if (canChangeIdentity) {
                set("nim", newNim.trim())
                set("gender", gender)
                if (newGroupId != null) set("assigned_group_id", newGroupId)
            }
        }) {
            filter { eq("nim", oldNim) }
        }
        Unit
    }

    /** Hapus satu baris whitelist berdasarkan NIM (hanya untuk baris belum terdaftar & bukan PJ). */
    suspend fun adminDeleteWhitelist(nim: String): Result<Unit> = runCatching {
        db().from("nim_whitelists").delete {
            filter { eq("nim", nim) }
        }
        Unit
    }

    // --- Aksi Dosen ---

    suspend fun dosenVerifyWhitelist(nim: String): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "dosen_verify_whitelist",
            buildJsonObject { put("p_nim", nim) },
        )
        Unit
    }

    suspend fun dosenSetPj(groupId: Long, userId: Long): Result<Unit> = writeCatching {
        db().postgrest.rpc(
            "dosen_set_pj",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_user_id", userId)
            },
        )
        Unit
    }

    /** Dosen pengampu menetapkan Pementor kelompok tanpa menunggu War Booking PJ. */
    suspend fun dosenSetMentor(groupId: Long, mentorUserId: Long?): Result<Unit> = writeCatching {
        db().from("class_groups").update({
            set("active_mentor_id", mentorUserId)
            set("updated_at", nowIso())
        }) {
            filter { eq("id", groupId) }
        }
        Unit
    }

    data class GradeRow(
        val studentId: Long,
        val groupId: Long,
        val score: Double,
        val letter: String,
        val weightVersion: Int,
        val preNotes: String?,
        val postNotes: String?,
    )

    suspend fun dosenApproveGrades(rows: List<GradeRow>): Result<Int> = writeCatching {
        val payload = buildJsonArray {
            rows.forEach { r ->
                add(
                    buildJsonObject {
                        put("student_id", r.studentId)
                        put("group_id", r.groupId)
                        put("score", r.score)
                        put("letter", r.letter)
                        put("weight_version", r.weightVersion)
                        put("pre_notes", r.preNotes)
                        put("post_notes", r.postNotes)
                    },
                )
            }
        }
        db().postgrest.rpc(
            "dosen_approve_grades",
            buildJsonObject { put("p_rows", payload) },
        ).decodeAs<Int>()
    }

    // --- Aksi Pementor: tugas & kuis tautan berskor ---

    /** Buat (atau perbarui bila [taskId] diisi) tugas tautan; mengembalikan id tugas. */
    suspend fun saveTask(
        groupId: Long,
        title: String,
        description: String,
        links: List<String>,
        dueIso: String,
        taskId: Long? = null,
    ): Result<Long> = runCatching {
        val cleanLinks = links
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
        db().postgrest.rpc(
            "mentor_save_task",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_title", title.trim())
                put("p_description", description.trim())
                put("p_links", buildJsonArray { cleanLinks.forEach { add(JsonPrimitive(it)) } })
                put("p_due_date", dueIso)
                if (taskId != null) put("p_task_id", taskId)
            },
        ).decodeAs<Long>()
    }.mapRpcError()

    /** Buat (atau perbarui bila [quizId] diisi) kuis tautan (Google Form). */
    suspend fun saveQuiz(
        groupId: Long,
        title: String,
        description: String,
        link: String,
        dueIso: String,
        quizId: Long? = null,
    ): Result<Long> = runCatching {
        db().postgrest.rpc(
            "mentor_save_quiz",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_title", title.trim())
                put("p_description", description.trim())
                put("p_link", link.trim())
                put("p_due_date", dueIso)
                if (quizId != null) put("p_quiz_id", quizId)
            },
        ).decodeAs<Long>()
    }.mapRpcError()

    /** Hapus tugas beserta nilai mahasiswanya (cascade), lalu hitung ulang rata-rata. */
    suspend fun deleteTask(groupId: Long, taskId: Long): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "mentor_delete_task",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_task_id", taskId)
            },
        )
        Unit
    }.mapRpcError()

    /** Hapus kuis beserta nilai mahasiswanya (cascade), lalu hitung ulang rata-rata. */
    suspend fun deleteQuiz(groupId: Long, quizId: Long): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "mentor_delete_quiz",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_quiz_id", quizId)
            },
        )
        Unit
    }.mapRpcError()

    /** Nilai satu tugas/kuis untuk satu mahasiswa; rata-rata ikut masuk nilai akhir. */
    suspend fun saveTaskGrade(
        groupId: Long,
        kind: String,
        taskId: Long,
        studentId: Long,
        score: Double,
        feedback: String?,
    ): Result<Unit> = runCatching {
        db().postgrest.rpc(
            "mentor_save_task_grade",
            buildJsonObject {
                put("p_group_id", groupId)
                put("p_kind", kind)
                put("p_task_id", taskId)
                put("p_student_id", studentId)
                put("p_score", score.coerceIn(0.0, 100.0))
                put("p_feedback", feedback?.trim()?.ifBlank { null })
            },
        )
        Unit
    }.mapRpcError()
}
