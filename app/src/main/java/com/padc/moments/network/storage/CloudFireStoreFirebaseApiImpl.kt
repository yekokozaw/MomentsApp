package com.padc.moments.network.storage

import com.padc.moments.data.vos.PostEdit

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import com.padc.moments.data.vos.MomentVO
import com.padc.moments.data.vos.UserVO
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.padc.moments.data.vos.CommentVO
import com.padc.moments.data.vos.ContactVo
import java.io.ByteArrayOutputStream
import java.util.UUID

@SuppressLint("StaticFieldLeak")
object CloudFireStoreFirebaseApiImpl : CloudFireStoreFirebaseApi {

    private var database: FirebaseFirestore = Firebase.firestore
    private val storageRef = FirebaseStorage.getInstance().reference



    override fun addUser(user: UserVO) {
        val userMap = hashMapOf(
            "id" to user.userId,
            "name" to user.userName,
            "phone_number" to user.phoneNumber,
            "email" to user.email,
            "password" to user.password,
            "birth_date" to user.birthDate,
            "gender" to user.gender,
            "qr_code" to user.userId,
            "image_url" to user.imageUrl,
            "fcm_key" to user.fcmKey,
            "grade" to user.grade
        )

        database.collection("users")
            .document(user.userId)
            .set(userMap)
            .addOnSuccessListener {
                Log.i("FirebaseCall", "Successfully Added")
            }.addOnFailureListener {
                Log.i("FirebaseCall", "Failed Added")
            }
    }

    override fun addUserToGroup(
        userId: String, grade: String, token: String, onSuccess: (String) -> Unit, onFailure: (String) -> Unit
    ) {
        val hashMap = hashMapOf("token" to token)
        database.collection(grade)
            .document(userId)
            .set(hashMap)
            .addOnSuccessListener {
                onSuccess("Successfully Added")
            }.addOnFailureListener {
                onFailure(it.message.toString())
            }
    }

    override fun deleteUserFromGroup(userId: String, grade: String) {
        database.collection(grade)
            .document(userId)
            .delete()
            .addOnCompleteListener {

            }
    }

    override fun updateFCMToken(
        userId: String, token: String, onSuccess: (String) -> Unit, onFailure: (String) -> Unit
    ) {
        database.collection("users")
            .document(userId)
            .update("fcm_key",token)
            .addOnFailureListener {
                onFailure(it.message.toString())
            }.addOnCompleteListener {
                onSuccess("token updated")
            }
    }

    private fun changeBitmapToUrlString(bitmap: Bitmap): Task<Uri> {
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos)
        val data = baos.toByteArray()

        val imageRef = storageRef.child("images/${UUID.randomUUID()}")
        val uploadTask = imageRef.putBytes(data)

        //Log.i("ImageURL", uploadTask.toString())

        uploadTask.addOnFailureListener {
            //Log.i("FileUpload", "File uploaded failed")
        }.addOnSuccessListener {
            //Log.i("FileUpload", "File uploaded successful")
        }

        val urlTask = uploadTask.continueWithTask {
            return@continueWithTask imageRef.downloadUrl
        }
        return urlTask
    }

    override fun updateAndUploadProfileImage(bitmap: Bitmap, user: UserVO) {

        val urlTask = changeBitmapToUrlString(bitmap)

        urlTask.addOnCompleteListener {
            val imageUrl = it.result?.toString()
            addUser(
                UserVO(
                    userId = user.userId,
                    userName = user.userName,
                    phoneNumber = user.phoneNumber,
                    email = user.email,
                    password = user.password,
                    grade = user.grade,
                    birthDate = user.birthDate,
                    gender = user.gender,
                    qrCode = user.userId,
                    imageUrl = imageUrl ?: "",
                    fcmKey = user.fcmKey
                )
            )
        }
    }

    override fun getUsers(onSuccess: (users: List<UserVO>) -> Unit, onFailure: (String) -> Unit) {
        database.collection("users")
            .addSnapshotListener { value, error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet Connection")
                } ?: run {
                    val userList: MutableList<UserVO> = arrayListOf()
                    val documentList = value?.documents ?: arrayListOf()
                    for (document in documentList) {
                        val data = document.data
                        val id = data?.get("id") as String
                        val name = data["name"] as String
                        val phoneNumber = data["phone_number"] as String
                        val email = data["email"] as String
                        val password = data["password"] as String
                        val birthDate = data["birth_date"] as String
                        val gender = data["gender"] as String
                        val qrCode = data["qr_code"] as String
                        val imageUrl = data["image_url"] as String
                        val fcmKey = data["fcm_key"].toString()
                        val grade = data["grade"].toString()
                        val user = UserVO(
                            id,
                            name,
                            phoneNumber,
                            email,
                            password,
                            birthDate,
                            gender,
                            qrCode,
                            imageUrl,
                            fcmKey,
                            grade
                        )
                        userList.add(user)
                    }
                    onSuccess(userList)
                }
            }
    }

    override fun getSpecificUser(
        userId: String,
        onSuccess: (UserVO) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection("users")
            .document(userId)
            .addSnapshotListener { value, error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet Connection")
                } ?: run {
                    val data = value?.data
                    //val userList: MutableList<UserVO> = arrayListOf()
                    val id = data?.get("id") as? String ?: "defaultId" // Provide a default value or handle null appropriately
                    val name = data?.get("name") as? String ?: "Unknown"
                    val phoneNumber = data?.get("phone_number") as? String ?: "Unknown"
                    val email = data?.get("email") as? String ?: "Unknown"
                    val password = data?.get("password") as? String ?: "Unknown"
                    val birthDate = data?.get("birth_date") as? String ?: "_"
                    val gender = data?.get("gender") as? String ?: "Unknown"
                    val qrCode = data?.get("qr_code") as? String ?: "_"
                    val imageUrl = data?.get("image_url") as? String ?: "null image"
                    val fcmKey = data?.get("fcm_key")?.toString() ?: "defaultFcmKey" // Convert to String safely
                    val grade = data?.get("grade") as? String ?: "Unknown"
                    val user = UserVO(
                        userId = id,
                        name,
                        phoneNumber,
                        email,
                        password,
                        birthDate,
                        gender,
                        qrCode,
                        imageUrl,
                        fcmKey,
                        grade = grade
                    )
                    onSuccess(user)
                }
            }
    }

    override fun updatePost(feed: String, edit: PostEdit, changes: Map<String, String>): Task<Boolean> {
        val post = database.collection(feed).document(edit.postId)
        return database.runTransaction { transaction ->
            val current = transaction.get(post)
            if (!edit.matches(current.getString("caption"), current.getString("image_url"))) {
                return@runTransaction false
            }
            transaction.update(post, changes)
            true
        }
    }

    override fun createMoment(moment: MomentVO,grade : String) {
        val userMap = hashMapOf(
            "id" to moment.id,
            "user_id" to moment.userId,
            "user_name" to moment.userName,
            "likes" to moment.likes,
            "user_profile_image" to moment.userProfileImage,
            "caption" to moment.caption,
            "image_url" to moment.imageUrl,
            "comment_size" to moment.commentCount
        )

        database.collection(grade)
            .document(moment.id)
            .set(userMap)
            .addOnSuccessListener {
                Log.i("FirebaseCall", "Successfully Added")
            }.addOnFailureListener {
                Log.i("FirebaseCall", "Failed Added")
            }
    }

    override fun deleteMoment(
        momentId: String,
        grade: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection(grade)
            .document(momentId)
            .delete()
            .addOnSuccessListener {
                onSuccess("Deleted successfully")
            }.addOnFailureListener {
                onFailure("Deleted failed")
            }
    }

    override fun updateAndUploadMomentImage(bitmap: Bitmap, onSuccess: (String) -> Unit, onFailure: (String) -> Unit) {
        val urlTask = changeBitmapToUrlString(bitmap)

        urlTask.addOnSuccessListener { imageUrl ->
            onSuccess(imageUrl.toString())
        }.addOnFailureListener {
            onFailure(it.message.toString())
        }
    }



    override fun getMoments(
        momentType : String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection(momentType)
            .addSnapshotListener { value, error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet Connection")
                } ?: run {
                    val momentList: MutableList<MomentVO> = arrayListOf()
                    val documentList = value?.documents ?: arrayListOf()
                    for (document in documentList) {
                        val data = document.data
                        val id = data?.get("id") as String
                        val userId = data["user_id"] as? String ?: ""
                        val userName = data["user_name"] as String
                        val userProfileImage = data["user_profile_image"] as String
                        val caption = data["caption"] as String
                        val imageUrl = data["image_url"] as String
                        val likes = data["likes"] as String
                        val likedList = data["Liked"] as? Map<String, String> ?: emptyMap()
                        val isBookmarked = data["is_bookmarked"] as? Boolean ?: false
                        val commentSize = data["comment_size"] as? Long ?: 0

                        val moment = MomentVO(
                            id,
                            userId,
                            userName,
                            userProfileImage,
                            caption,
                            imageUrl,
                            likedList,
                            likes,
                            isBookmarked = isBookmarked,
                            commentCount = commentSize.toInt()
                        )
                        momentList.add(moment)
                    }
                    onSuccess(momentList)
                }
            }
    }

    override fun getSingleMoment(
        momentType: String,
        momentId: String,
        onSuccess: (moment: MomentVO) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection(momentType)
            .document(momentId)
            .addSnapshotListener{value ,error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet Connection")
                } ?: run {
                    val data = value?.data
                    val id = data?.get("id") as String
                    val userId = data["user_id"] as? String ?: ""
                    val userName = data["user_name"] as String
                    val userProfileImage = data["user_profile_image"] as String
                    val caption = data["caption"] as String
                    val imageUrl = data["image_url"] as String
                    val likes = data["likes"] as String
                    val likedList = data["Liked"] as? Map<String, String> ?: emptyMap()
                    val isBookmarked = data["is_bookmarked"] as? Boolean ?: false
                    val commentSize = data["comment_size"] as? Long ?: 0
                    val moment = MomentVO(
                        "0",
                        userId,
                        userName,
                        userProfileImage,
                        caption,
                        imageUrl,
                        likedList,
                        likes,
                        isBookmarked = isBookmarked,
                        commentCount = commentSize.toInt()
                    )
                    onSuccess(moment)
                }

            }

    }

    override fun getTokenByGroup(
        group: String,
        onSuccess: (tokens: List<String>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection(group)
            .addSnapshotListener{value,error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet")
                } ?: run {
                    val tokenList : MutableList<String> = arrayListOf()
                    val documentList = value?.documents ?: arrayListOf()
                    for(document in documentList){
                        val token = document.data?.get("token") as String
                        tokenList.add(token)
                    }
                    onSuccess(tokenList)
                }
            }
    }

    override fun setMomentLike(momentId: String, grade: String, userId: String, userName: String, liked: Boolean, onFailure: (String) -> Unit) {
        // Firestore emits local snapshots immediately and rolls them back on rejection.
        // Update one map entry so concurrent reactions from other readers survive.
        val field = com.google.firebase.firestore.FieldPath.of("Liked", userId)
        val value: Any = if (liked) userName else com.google.firebase.firestore.FieldValue.delete()
        database.collection(grade).document(momentId).update(field, value)
            .addOnFailureListener { onFailure("Could not update your like. Please try again.") }
    }

    override fun getCommentFromMoment(
        momentId: String,
        momentType: String,
        onSuccess: (comments :List<CommentVO>)-> Unit,
        onFailure: (String) -> Unit
    ) {
        database.collection(momentType)
            .document(momentId)
            .collection("Comments")
            .addSnapshotListener { value, error ->
                error?.let {
                    onFailure(it.localizedMessage ?: "Check Internet Connection")
                } ?: run {
                    val commentList : MutableList<CommentVO> = arrayListOf()
                    val documentList = value?.documents ?: arrayListOf()
                    for (document in documentList){
                        val data = document.data ?: continue
                        val userName = data["userName"] as? String ?: "Anonymous"
                        val userProfile = data["userProfileImage"] as? String ?: ""
                        val comment = data["comment"] as? String ?: continue
                        val timeStamp = (data["timestamp"] as? Number)?.toLong()
                            ?: document.id.toLongOrNull() ?: 0L
                        val commentData =  CommentVO(
                            userName,
                            timeStamp,
                            userProfile,
                            comment,
                            documentId = document.id
                        )
                        commentList.add(commentData)
                    }
                    onSuccess(commentList.sortedBy { it.timestamp })
                }
            }
    }

    override fun addCommentToMoment(
        momentId: String,
        comment: CommentVO,
        momentType: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val post = database.collection(momentType).document(momentId)
        val ref = post.collection("Comments").document()
        database.runBatch { batch ->
            batch.set(ref, comment)
            batch.update(post, "comment_size", FieldValue.increment(1L))
        }.addOnSuccessListener { onSuccess("Done") }
            .addOnFailureListener { onFailure("Could not add comment") }
    }

    override fun deleteComment(
        momentId: String,
        momentType: String,
        commentId: String,
        onSuccess: () -> Unit,
        onFailure: () -> Unit
    ) {
        val post = database.collection(momentType).document(momentId)
        val ref = post.collection("Comments").document(commentId)
        database.runTransaction { transaction ->
            // Another admin may already have removed this comment.
            if (transaction.get(ref).exists()) {
                val count = transaction.get(post).getLong("comment_size") ?: 0L
                transaction.delete(ref)
                transaction.update(post, "comment_size", (count - 1L).coerceAtLeast(0L))
            }
            Unit
        }.addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure() }
    }

    override fun addMomentToUserBookmarked(currentUserId: String, moment: MomentVO) {
        val userMap = hashMapOf(
            "id" to moment.id,
            "Liked" to moment.likedList,
            "user_id" to moment.userId,
            "user_name" to moment.userName,
            "user_profile_image" to moment.userProfileImage,
            "caption" to moment.caption,
            "image_url" to moment.imageUrl
        )

        database.collection("users")
            .document(currentUserId)
            .collection("moments")
            .document(moment.id)
            .set(userMap)
            .addOnSuccessListener {
                Log.i("FirebaseCall", "Successfully Added")
            }.addOnFailureListener {
                Log.i("FirebaseCall", "Failed Added")
            }
    }

    override fun deleteMomentFromUserBookmarked(currentUserId: String, momentId: String) {
        database.collection("users")
            .document(currentUserId)
            .collection("moments")
            .document(momentId)
            .delete()
            .addOnSuccessListener {
                Log.i("FirebaseCall", "Successfully deleted")
            }.addOnFailureListener {
                Log.i("FirebaseCall", "Failed deleted")
            }
    }

    override fun getMomentsFromUserBookmarked(
        currentUserId: String,
        onSuccess: (moments: List<MomentVO>) -> Unit,
        onFailure: (String) -> Unit
    ) {
        onSuccess(listOf())
    }

    override fun fetchShowTelegram(
        onSuccess: (ContactVo) -> Unit,
        onFailure: (String) -> Unit
    ) {
        database
            .collection("365_settings")
            .document("contact_options") // your actual document ID
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    try {
                        val contactVo = document.toObject(ContactVo::class.java)
                        if (contactVo != null) {
                            onSuccess(contactVo)
                        }
                    } catch (e: Exception) {
                        onFailure("Failed to parse ContactVo: ${e.localizedMessage}")
                    }
                } else {
                    onFailure("Document does not exist")
                }
            }
            .addOnFailureListener { exception ->
                onFailure("Failed to fetch setting: ${exception.localizedMessage}")
            }
    }
}