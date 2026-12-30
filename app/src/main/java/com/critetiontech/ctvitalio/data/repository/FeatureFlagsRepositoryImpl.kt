package com.critetiontech.ctvitalio.data.repository

import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.FeatureFlagsRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Remote Config can't be written from the app, so a switch is saved to the Firestore doc
 * [COLLECTION]/[DOCUMENT]; the `publishFeatureFlags` Cloud Function (firebase/functions) copies it
 * into Remote Config, which every app is listening to.
 */
class FeatureFlagsRepositoryImpl : FeatureFlagsRepository {

    private val doc by lazy { FirebaseFirestore.getInstance().collection(COLLECTION).document(DOCUMENT) }

    override fun observeSaved(): Flow<DomainResult<Map<AppFeature, Boolean>?>> = callbackFlow {
        val registration = doc.addSnapshotListener { snap, e ->
            if (e != null) {
                trySend(DomainResult.Error(e))
                return@addSnapshotListener
            }
            trySend(DomainResult.Success(snap?.takeIf { it.exists() }?.let { s ->
                AppFeature.entries.mapNotNull { f -> s.getBoolean(f.key)?.let { f to it } }.toMap()
            }))
        }
        awaitClose { registration.remove() }
    }

    override suspend fun save(feature: AppFeature, enabled: Boolean, mobileNo: String, uhid: String): DomainResult<Unit> =
        suspendCancellableCoroutine { cont ->
            doc.set(
                mapOf(
                    feature.key to enabled,
                    "updatedBy" to mobileNo,
                    "updatedByUhid" to uhid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
                SetOptions.merge(),
            ).addOnCompleteListener { task ->
                if (cont.isActive) cont.resume(
                    if (task.isSuccessful) DomainResult.Success(Unit)
                    else DomainResult.Error(task.exception ?: Exception("Saving ${feature.key} failed"))
                )
            }
        }

    private companion object {
        const val COLLECTION = "cis_app_config"
        const val DOCUMENT = "feature_flags"
    }
}
