package com.padc.moments.data.vos

data class PostEdit(
    val postId: String,
    val originalCaption: String,
    val originalImages: String
) {
    val photos = originalImages.split(',').map { it.trim() }.filter { it.isNotBlank() }

    fun changes(caption: String, images: List<String>): Map<String, String> = buildMap {
        if (caption != originalCaption) put("caption", caption)
        if (images != photos) put("image_url", images.joinToString(","))
    }

    fun matches(caption: String?, images: String?) =
        caption == originalCaption && images == originalImages
}
