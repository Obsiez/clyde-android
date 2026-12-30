package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PickedContact(
    val phone: String,
    val name: String,
    val photoUri: String
)

object ContactPickerHelper {
    fun buildPhonePickIntent(): Intent =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    /**
     * Reads phone number, display name, and optional contact photo from the single contact URI
     * returned by ACTION_PICK. Requires zero runtime permissions.
     */
    fun extractContact(context: Context, contactUri: Uri?): PickedContact? {
        if (contactUri == null) return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI
        )
        return try {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                    val rawNumber = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
                    val rawName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val rawPhoto = if (photoIdx >= 0) cursor.getString(photoIdx).orEmpty() else ""
                    val cleaned = rawNumber.filter { it.isDigit() || it == '+' }
                    if (cleaned.isNotBlank()) {
                        val localPhoto = if (rawPhoto.isNotBlank()) copyPhotoLocally(context, Uri.parse(rawPhoto)) else ""
                        PickedContact(phone = cleaned, name = rawName, photoUri = localPhoto)
                    } else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun copyPhotoLocally(context: Context, uri: Uri): String {
        return try {
            val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
            val file = File(dir, "contact_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            } ?: return ""
            if (file.length() > 0L) Uri.fromFile(file).toString() else ""
        } catch (_: Exception) {
            ""
        }
    }
}
