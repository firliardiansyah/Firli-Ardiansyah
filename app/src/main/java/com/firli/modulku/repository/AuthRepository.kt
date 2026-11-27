package com.firli.modulku.repository

import android.content.Context
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModulKuDao
import com.firli.modulku.data.local.ProfileEntity
import com.firli.modulku.data.local.SemesterEntity
import com.firli.modulku.data.preferences.AppSessionSettings
import com.firli.modulku.data.preferences.SessionPreferences
import com.firli.modulku.data.remote.SupabaseAuthRequest
import com.firli.modulku.data.remote.SupabaseClientProvider
import com.firli.modulku.data.remote.SupabaseProfileDto
import com.firli.modulku.data.remote.SupabaseRecoverRequest
import com.firli.modulku.domain.SyncState
import com.firli.modulku.utils.NetworkUtils
import com.firli.modulku.utils.SecurityUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AuthRepository(
    private val context: Context,
    private val dao: ModulKuDao,
    private val sessionPrefs: SessionPreferences
) {
    val sessionFlow: Flow<AppSessionSettings> = sessionPrefs.settingsFlow

    fun observeProfile(userId: String): Flow<ProfileEntity?> = dao.observeProfile(userId)

    val isSupabaseConfigured: Boolean
        get() = SupabaseClientProvider.isConfigured

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        university: String,
        major: String,
        semester: Int
    ): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (fullName.isBlank() || cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Nama, email valid, dan password minimal 6 karakter wajib diisi."))
        }

        val service = SupabaseClientProvider.getService()
        if (service != null && NetworkUtils.isOnline(context)) {
            return try {
                val response = service.signUp(
                    apiKey = SupabaseClientProvider.anonKey,
                    body = SupabaseAuthRequest(
                        email = cleanEmail,
                        password = password,
                        data = mapOf("full_name" to fullName.trim())
                    )
                )
                if (!response.isSuccessful) {
                    return Result.failure(IllegalStateException("Registrasi Supabase gagal (${response.code()}). Periksa konfigurasi atau email Anda."))
                }
                val body = response.body()
                val userId = body?.user?.id?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val token = body?.accessToken.orEmpty()

                val profile = ProfileEntity(
                    id = userId,
                    email = cleanEmail,
                    fullName = fullName.trim(),
                    university = university.trim(),
                    major = major.trim(),
                    currentSemester = semester.coerceIn(1, 8)
                )
                dao.upsertProfile(profile)
                seedInitialSemestersAndCourses(userId, semester.coerceIn(1, 8))

                if (token.isNotBlank()) {
                    service.upsertProfile(
                        apiKey = SupabaseClientProvider.anonKey,
                        bearer = "Bearer $token",
                        body = SupabaseProfileDto(
                            id = userId,
                            fullName = profile.fullName,
                            university = profile.university,
                            major = profile.major,
                            currentSemester = profile.currentSemester
                        )
                    )
                }
                sessionPrefs.saveSession(userId, cleanEmail, token, isSupabase = true)
                Result.success(
                    if (token.isBlank()) "Akun terdaftar di Supabase. Cek email verifikasi lalu login."
                    else "Akun Supabase berhasil dibuat."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Gagal terhubung ke Supabase: ${e.localizedMessage}"))
            }
        }

        // Local offline-first account registration (salted SHA-256)
        val existing = dao.getProfileByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("Email sudah terdaftar di perangkat ini. Silakan login."))
        }
        val userId = UUID.randomUUID().toString()
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(password, salt)
        val profile = ProfileEntity(
            id = userId,
            email = cleanEmail,
            fullName = fullName.trim(),
            university = university.trim(),
            major = major.trim(),
            currentSemester = semester.coerceIn(1, 8),
            passwordSalt = salt,
            passwordHash = hash
        )
        dao.upsertProfile(profile)
        seedInitialSemestersAndCourses(userId, semester.coerceIn(1, 8))
        sessionPrefs.saveSession(userId, cleanEmail, accessToken = "", isSupabase = false)
        return Result.success("Akun berhasil dibuat (Mode Lokal Offline).")
    }

    suspend fun login(email: String, password: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Email dan password tidak boleh kosong."))
        }

        val service = SupabaseClientProvider.getService()
        if (service != null && NetworkUtils.isOnline(context)) {
            return try {
                val response = service.signIn(
                    apiKey = SupabaseClientProvider.anonKey,
                    body = SupabaseAuthRequest(email = cleanEmail, password = password)
                )
                if (!response.isSuccessful) {
                    return Result.failure(IllegalArgumentException("Email atau password Supabase tidak valid."))
                }
                val body = response.body() ?: return Result.failure(IllegalStateException("Respons login kosong."))
                val token = body.accessToken.orEmpty()
                val userId = body.user?.id?.takeIf { it.isNotBlank() }
                    ?: return Result.failure(IllegalStateException("User ID tidak ditemukan."))

                val remoteProfiles = service.getProfile(
                    apiKey = SupabaseClientProvider.anonKey,
                    bearer = "Bearer $token",
                    idEq = "eq.$userId"
                ).body().orEmpty()

                val remote = remoteProfiles.firstOrNull()
                val localExisting = dao.getProfileById(userId)
                val merged = ProfileEntity(
                    id = userId,
                    email = cleanEmail,
                    fullName = remote?.fullName?.ifBlank { null } ?: localExisting?.fullName ?: cleanEmail.substringBefore("@"),
                    university = remote?.university ?: localExisting?.university.orEmpty(),
                    major = remote?.major ?: localExisting?.major.orEmpty(),
                    currentSemester = remote?.currentSemester ?: localExisting?.currentSemester ?: 1,
                    avatarUrl = remote?.avatarUrl ?: localExisting?.avatarUrl.orEmpty()
                )
                dao.upsertProfile(merged)
                seedInitialSemestersAndCourses(userId, merged.currentSemester)
                sessionPrefs.saveSession(userId, cleanEmail, token, isSupabase = true)
                Result.success("Login Supabase berhasil.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Gagal login ke Supabase: ${e.localizedMessage}"))
            }
        }

        // Local offline login
        val profile = dao.getProfileByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Akun tidak ditemukan secara lokal. Silakan daftar terlebih dahulu."))
        val valid = SecurityUtils.verifyPassword(password, profile.passwordSalt, profile.passwordHash)
        if (!valid) {
            return Result.failure(IllegalArgumentException("Password salah."))
        }
        seedInitialSemestersAndCourses(profile.id, profile.currentSemester)
        sessionPrefs.saveSession(profile.id, cleanEmail, accessToken = "", isSupabase = false)
        return Result.success("Login berhasil (Mode Lokal Offline).")
    }

    suspend fun sendPasswordReset(email: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Masukkan alamat email yang valid."))
        }

        val service = SupabaseClientProvider.getService()
        if (service != null && NetworkUtils.isOnline(context)) {
            return try {
                val res = service.recoverPassword(
                    apiKey = SupabaseClientProvider.anonKey,
                    body = SupabaseRecoverRequest(email = cleanEmail)
                )
                if (res.isSuccessful) {
                    Result.success("Tautan reset password telah dikirim ke $cleanEmail.")
                } else {
                    Result.failure(IllegalStateException("Gagal mengirim email reset (${res.code()})."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Kesalahan jaringan: ${e.localizedMessage}"))
            }
        }
        return Result.failure(
            IllegalStateException("Reset password via email memerlukan koneksi internet dan konfigurasi SUPABASE_URL + SUPABASE_ANON_KEY di Secrets.")
        )
    }

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        university: String,
        major: String,
        semester: Int,
        accessToken: String
    ): Result<Unit> {
        val current = dao.getProfileById(userId) ?: return Result.failure(IllegalStateException("Profil tidak ditemukan."))
        val updated = current.copy(
            fullName = fullName.trim().ifBlank { current.fullName },
            university = university.trim(),
            major = major.trim(),
            currentSemester = semester.coerceIn(1, 8),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProfile(updated)

        val service = SupabaseClientProvider.getService()
        if (service != null && accessToken.isNotBlank() && NetworkUtils.isOnline(context)) {
            try {
                service.upsertProfile(
                    apiKey = SupabaseClientProvider.anonKey,
                    bearer = "Bearer $accessToken",
                    body = SupabaseProfileDto(
                        id = updated.id,
                        fullName = updated.fullName,
                        university = updated.university,
                        major = updated.major,
                        currentSemester = updated.currentSemester,
                        avatarUrl = updated.avatarUrl
                    )
                )
            } catch (_: Exception) {
                // Saved locally; will sync later
            }
        }
        return Result.success(Unit)
    }

    suspend fun logout(accessToken: String) {
        val service = SupabaseClientProvider.getService()
        if (service != null && accessToken.isNotBlank() && NetworkUtils.isOnline(context)) {
            try {
                service.signOut(SupabaseClientProvider.anonKey, "Bearer $accessToken")
            } catch (_: Exception) {
            }
        }
        sessionPrefs.clearSession()
    }

    private suspend fun seedInitialSemestersAndCourses(userId: String, activeSemester: Int) {
        val semesters = (1..8).map { num ->
            val yearStart = 2023 + ((num - 1) / 2)
            SemesterEntity(
                id = "${userId}_sem_$num",
                userId = userId,
                semesterNumber = num,
                academicYear = "$yearStart/${yearStart + 1}",
                syncState = SyncState.LOCAL_ONLY.name
            )
        }
        dao.insertSemesters(semesters)

        if (dao.getCourseCount(userId) == 0) {
            val starterCourses = listOf(
                CourseEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    semesterNumber = activeSemester,
                    courseCode = "IF301",
                    courseName = "Algoritma & Struktur Data",
                    lecturerName = "Dr. Budi Santoso, M.Kom.",
                    academicYear = "2026/2027",
                    folderColorHex = "#0F294A"
                ),
                CourseEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    semesterNumber = activeSemester,
                    courseCode = "IF304",
                    courseName = "Basis Data Lanjut",
                    lecturerName = "Siti Rahma, S.T., M.T.",
                    academicYear = "2026/2027",
                    folderColorHex = "#1E4477"
                ),
                CourseEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    semesterNumber = activeSemester,
                    courseCode = "IF308",
                    courseName = "Pemrograman Perangkat Bergerak",
                    lecturerName = "Ahmad Fauzi, M.Cs.",
                    academicYear = "2026/2027",
                    folderColorHex = "#2563EB"
                )
            )
            dao.upsertCourses(starterCourses)
        }
    }
}
