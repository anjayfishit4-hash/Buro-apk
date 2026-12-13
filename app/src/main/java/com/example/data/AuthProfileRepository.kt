package com.example.data

import com.example.model.OwnerConfig
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.example.util.OperationType
import com.example.util.SecurityCrypto
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuthProfileRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeOwnerConfig(): Flow<OwnerConfig?> = flow {
        requireUserId()
        val ref = db.collection("system_config").document("owner")
        emitAll(
            ref.snapshots()
                .map { it.toObject(OwnerConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        requireUserId()
        val ref = db.collection("users").document(userId)
        emitAll(
            ref.snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    throw error
                }
        )
    }

    fun observePrivateInfo(userId: String): Flow<UserPrivateInfo?> = flow {
        requireUserId()
        val ref = db.collection("users").document(userId).collection("private").document("info")
        emitAll(
            ref.snapshots()
                .map { it.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.GET, ref.path)
                    throw error
                }
        )
    }

    fun observeActiveUsers(): Flow<List<UserProfile>> = flow {
        requireUserId()
        val query = db.collection("users").whereEqualTo("banned", false)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeAllUsersForOwner(): Flow<List<UserProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    suspend fun createInitialProfile(
        usernameRaw: String,
        displayNameRaw: String,
        bioRaw: String,
        avatarUrl: String,
        email: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val username = usernameRaw.trim().lowercase()
            require(username.matches(Regex("^[a-z0-9_.]{3,30}$"))) {
                "Username harus 3-30 karakter (huruf kecil, angka, _ atau .)"
            }
            val displayName = displayNameRaw.trim()
            require(displayName.length in 1..50) { "Nama tampilan harus 1-50 karakter" }
            val bio = bioRaw.trim().take(250)

            val usernameDoc = db.collection("usernames").document(username).get().await()
            if (usernameDoc.exists() && usernameDoc.getString("userId") != currentUid) {
                return Result.failure(IllegalArgumentException("Username @$username sudah digunakan"))
            }

            val batch = db.batch()
            if (!usernameDoc.exists()) {
                batch.set(
                    db.collection("usernames").document(username),
                    mapOf(
                        "userId" to currentUid,
                        "username" to username,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val userPayload = mapOf(
                "userId" to currentUid,
                "username" to username,
                "displayName" to displayName,
                "bio" to bio,
                "avatarUrl" to avatarUrl,
                "role" to "USER",
                "verifiedBlue" to false,
                "vipBadge" to false,
                "starBadge" to false,
                "ownerBadge" to false,
                "customBadges" to emptyList<String>(),
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "videosCount" to 0L,
                "warningCount" to 0L,
                "banned" to false,
                "restricted" to false,
                "privateAccount" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("users").document(currentUid), userPayload)

            val privatePayload = mapOf(
                "userId" to currentUid,
                "email" to email.take(200),
                "notifyLikes" to true,
                "notifyComments" to true,
                "notifyFollows" to true,
                "notifyMessages" to true,
                "notifySystem" to true,
                "blockedUserIds" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(
                db.collection("users").document(currentUid).collection("private").document("info"),
                privatePayload
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimInitialSuperOwner(
        passcode: String,
        bio: String,
        avatarUrl: String,
        email: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(passcode.length >= 8) { "Password Super Owner minimal 8 karakter" }

            val ownerRef = db.collection("system_config").document("owner")
            val existingOwner = ownerRef.get().await()
            if (existingOwner.exists()) {
                return Result.failure(IllegalStateException("Akun Super Owner sudah diinisialisasi."))
            }

            val hashed = SecurityCrypto.hashSecret(passcode)
            val ownerAuthRef = db.collection("system_config").document("owner_auth")

            // Step 1: Write system_config/owner and owner_auth first so isSuperOwner() rules resolve to true
            val batchConfig = db.batch()
            batchConfig.set(
                ownerRef,
                mapOf(
                    "ownerUid" to uid,
                    "username" to "vyro_official",
                    "displayName" to "VYRO OFFICIAL",
                    "initializedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batchConfig.set(
                ownerAuthRef,
                mapOf(
                    "ownerUid" to uid,
                    "passwordHash" to hashed.hashBase64,
                    "passwordSalt" to hashed.saltBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batchConfig.commit().await()

            // Step 2: Claim vyro_official username & create or promote user profile
            val usernameRef = db.collection("usernames").document("vyro_official")
            if (!usernameRef.get().await().exists()) {
                usernameRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to "vyro_official",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to "vyro_official",
                        "displayName" to "VYRO OFFICIAL",
                        "bio" to bio.ifBlank { "Official VYRO Super Owner • Connect • Share • Discover" },
                        "avatarUrl" to avatarUrl,
                        "role" to "SUPER_OWNER",
                        "verifiedBlue" to true,
                        "vipBadge" to true,
                        "starBadge" to true,
                        "ownerBadge" to true,
                        "customBadges" to emptyList<String>(),
                        "followersCount" to 0L,
                        "followingCount" to 0L,
                        "postsCount" to 0L,
                        "videosCount" to 0L,
                        "warningCount" to 0L,
                        "banned" to false,
                        "restricted" to false,
                        "privateAccount" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(uid).collection("private").document("info").set(
                    mapOf(
                        "userId" to uid,
                        "email" to email.take(200),
                        "notifyLikes" to true,
                        "notifyComments" to true,
                        "notifyFollows" to true,
                        "notifyMessages" to true,
                        "notifySystem" to true,
                        "blockedUserIds" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.update(
                    mapOf(
                        "username" to "vyro_official",
                        "displayName" to "VYRO OFFICIAL",
                        "role" to "SUPER_OWNER",
                        "verifiedBlue" to true,
                        "ownerBadge" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "system_config/owner")
            Result.failure(e)
        }
    }

    suspend fun verifyOwnerPasscode(passcode: String): Result<Boolean> {
        return try {
            requireUserId()
            val authDoc = db.collection("system_config").document("owner_auth").get().await()
            val storedHash = authDoc.getString("passwordHash") ?: ""
            val storedSalt = authDoc.getString("passwordSalt") ?: ""
            Result.success(SecurityCrypto.verifySecret(passcode, storedHash, storedSalt))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "system_config/owner_auth")
            Result.failure(e)
        }
    }

    suspend fun changeOwnerPasscode(currentPasscode: String, newPasscode: String): Result<Unit> {
        return try {
            requireUserId()
            require(newPasscode.length >= 8) { "Password baru minimal 8 karakter" }
            val authRef = db.collection("system_config").document("owner_auth")
            val authDoc = authRef.get().await()
            val storedHash = authDoc.getString("passwordHash") ?: ""
            val storedSalt = authDoc.getString("passwordSalt") ?: ""
            if (!SecurityCrypto.verifySecret(currentPasscode, storedHash, storedSalt)) {
                return Result.failure(IllegalArgumentException("Password saat ini tidak cocok"))
            }
            val hashed = SecurityCrypto.hashSecret(newPasscode)
            authRef.update(
                mapOf(
                    "passwordHash" to hashed.hashBase64,
                    "passwordSalt" to hashed.saltBase64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "system_config/owner_auth")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        currentProfile: UserProfile,
        newDisplayName: String,
        newUsernameRaw: String,
        newBio: String,
        newAvatarUrl: String,
        privateAccount: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            check(currentProfile.userId == currentUid) { "Tidak dapat mengubah profil pengguna lain" }
            val displayName = newDisplayName.trim()
            val username = newUsernameRaw.trim().lowercase()
            require(displayName.length in 1..50) { "Nama tampilan harus 1-50 karakter" }
            require(username.matches(Regex("^[a-z0-9_.]{3,30}$"))) { "Format username tidak valid" }

            if (username != currentProfile.username) {
                val checkDoc = db.collection("usernames").document(username).get().await()
                if (checkDoc.exists() && checkDoc.getString("userId") != currentUid) {
                    return Result.failure(IllegalArgumentException("Username @$username sudah terpakai"))
                }
                db.collection("usernames").document(username).set(
                    mapOf(
                        "userId" to currentUid,
                        "username" to username,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(currentUid).update(
                mapOf(
                    "displayName" to displayName,
                    "username" to username,
                    "bio" to newBio.trim().take(250),
                    "avatarUrl" to newAvatarUrl,
                    "privateAccount" to privateAccount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivateSettings(
        email: String,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean,
        notifySystem: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/private/info"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid).collection("private").document("info").update(
                mapOf(
                    "email" to email.trim().take(200),
                    "notifyLikes" to notifyLikes,
                    "notifyComments" to notifyComments,
                    "notifyFollows" to notifyFollows,
                    "notifyMessages" to notifyMessages,
                    "notifySystem" to notifySystem,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetUserId: String, currentBlocked: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/private/info"
        return try {
            val currentUid = requireUserId()
            require(targetUserId != currentUid) { "Tidak bisa memblokir diri sendiri" }
            val updated = if (targetUserId in currentBlocked) {
                currentBlocked - targetUserId
            } else {
                (currentBlocked + targetUserId).distinct().take(100)
            }
            db.collection("users").document(currentUid).collection("private").document("info").update(
                mapOf(
                    "blockedUserIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
