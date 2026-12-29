package com.example.data

import android.content.Context
import android.util.Patterns
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val JCB_ADMIN_EMAIL = "ctechnumeriquevision@gmail.com"

enum class AuthMode(val label: String) {
    REGISTER("Inscription"),
    LOGIN("Connexion"),
    RESET("Mot de passe oublié")
}

fun formatFirebaseAuthError(error: Throwable): String {
    if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
        return error.message!!
    }
    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    return when {
        code == "ERROR_OPERATION_NOT_ALLOWED" ->
            "La connexion E-mail / Mot de passe n'est pas encore activée dans Firebase Authentication."
        error is FirebaseAuthWeakPasswordException || code == "ERROR_WEAK_PASSWORD" ->
            "Le mot de passe doit contenir au moins 6 caractères."
        error is FirebaseAuthUserCollisionException || code == "ERROR_EMAIL_ALREADY_IN_USE" ->
            "Cette adresse e-mail possède déjà un compte. Utilisez l'onglet « Connexion » ou « Mot de passe oublié »."
        error is FirebaseAuthInvalidUserException ||
            error is FirebaseAuthInvalidCredentialsException ||
            code in setOf("ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND") ->
            if (code == "ERROR_INVALID_EMAIL") {
                "Veuillez saisir une adresse e-mail valide."
            } else {
                "Adresse e-mail ou mot de passe incorrect."
            }
        code == "ERROR_INVALID_EMAIL" ->
            "Veuillez saisir une adresse e-mail valide."
        error is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" ->
            "Trop de tentatives. Patientez quelques instants puis réessayez."
        error is FirebaseNetworkException || code == "ERROR_NETWORK_REQUEST_FAILED" ->
            "Erreur réseau. Vérifiez votre connexion Internet."
        else -> error.localizedMessage ?: "Une erreur d'authentification est survenue."
    }
}

suspend fun registerWithEmail(
    context: Context,
    prenoms: String,
    nom: String,
    telephone: String,
    commune: String,
    email: String,
    password: String,
    confirmPassword: String,
    consentAccepted: Boolean
): Result<Unit> = withContext(NonCancellable) {
    try {
        val cleanPrenoms = prenoms.trim()
        val cleanNom = nom.trim()
        val cleanTel = telephone.trim()
        val cleanCommune = commune.trim().ifBlank { "Bondoukou" }
        val cleanEmail = email.trim()

        require(cleanPrenoms.isNotEmpty()) { "Veuillez renseigner vos prénoms." }
        require(cleanNom.isNotEmpty()) { "Veuillez renseigner votre nom." }
        require(cleanTel.length >= 6) { "Veuillez indiquer un numéro de téléphone valide (min. 6 caractères)." }
        require(cleanCommune.length >= 2) { "Veuillez indiquer votre commune (min. 2 caractères)." }
        require(cleanEmail.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            "Veuillez saisir une adresse e-mail valide."
        }
        require(password.length >= 6) { "Le mot de passe doit contenir au moins 6 caractères." }
        require(password == confirmPassword) { "Les deux mots de passe ne correspondent pas." }
        require(consentAccepted) {
            "Vous devez accepter les statuts, le règlement intérieur et le traitement de vos informations d'adhésion."
        }

        val cred = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val user = cred.user ?: throw IllegalStateException("Compte créé mais session introuvable.")

        val fullName = "$cleanPrenoms $cleanNom".trim()
        runCatching {
            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName)
                    .build()
            ).await()
        }

        val databaseId = context.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val basePayload = hashMapOf<String, Any>(
            "userId" to user.uid,
            "nom" to cleanNom,
            "prenoms" to cleanPrenoms,
            "telephone" to cleanTel,
            "commune" to cleanCommune,
            "sectionId" to "sec_bdk_centre",
            "status" to "PENDING",
            "consentAccepted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val userPayload = HashMap(basePayload).apply {
            put("email", cleanEmail)
            put("role", "MEMBER")
            put("notificationsEnabled", true)
        }

        val batch = db.batch()
        batch.set(db.collection("users").document(user.uid), userPayload)
        batch.set(db.collection("membership_requests").document(user.uid), basePayload)
        batch.commit().await()

        runCatching { user.sendEmailVerification().await() }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun signInWithEmail(
    email: String,
    password: String
): Result<Unit> {
    return try {
        val cleanEmail = email.trim()
        require(cleanEmail.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            "Veuillez saisir une adresse e-mail valide."
        }
        require(password.isNotEmpty()) { "Veuillez saisir votre mot de passe." }
        Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun sendPasswordReset(email: String): Result<Unit> {
    return try {
        val cleanEmail = email.trim()
        require(cleanEmail.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            "Veuillez saisir une adresse e-mail valide."
        }
        Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun resendEmailVerification(): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser ?: throw IllegalStateException("Aucune session active.")
        user.sendEmailVerification().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun reloadAndCheckEmailVerified(): Result<Boolean> {
    return try {
        val user = Firebase.auth.currentUser ?: throw IllegalStateException("Aucune session active.")
        user.reload().await()
        user.getIdToken(true).await()
        Result.success(user.isEmailVerified)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun signOutUser(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
            onSignOutComplete()
        }
    }
}
