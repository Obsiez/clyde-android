package com.example.util

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PickedContact(
    val phone: String,
    val name: String,
    val photoUri: String
)

object ContactPickerHelper {
    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    fun buildPhonePickIntent(): Intent =
        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

    /**
     * Reads phone number, display name, and contact photo from the contact picked via ACTION_PICK.
     * For reliable photo access on Android 11+, READ_CONTACTS should be granted prior to picking.
     */
    fun extractContact(context: Context, contactUri: Uri?): PickedContact? {
        if (contactUri == null) return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY
        )
        return try {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                    val thumbIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                    val contactIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val lookupKeyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                    val rawNumber = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
                    val rawName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val rawPhoto = if (photoIdx >= 0) cursor.getString(photoIdx).orEmpty() else ""
                    val rawThumb = if (thumbIdx >= 0) cursor.getString(thumbIdx).orEmpty() else ""
                    val contactId = if (contactIdIdx >= 0) cursor.getLong(contactIdIdx) else 0L
                    val lookupKey = if (lookupKeyIdx >= 0) cursor.getString(lookupKeyIdx).orEmpty() else ""
                    val cleaned = rawNumber.filter { it.isDigit() || it == '+' }
                    if (cleaned.isNotBlank()) {
                        var localPhoto = ""
                        if (rawPhoto.isNotBlank()) {
                            localPhoto = copyPhotoLocally(context, Uri.parse(rawPhoto))
                        }
                        if (localPhoto.isBlank() && rawThumb.isNotBlank()) {
                            localPhoto = copyPhotoLocally(context, Uri.parse(rawThumb))
                        }
                        if (localPhoto.isBlank() && contactId > 0L) {
                            localPhoto = copyContactPhotoById(context, contactId)
                        }
                        if (localPhoto.isBlank() && contactId > 0L && lookupKey.isNotBlank()) {
                            val lookupUri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
                            if (lookupUri != null) {
                                localPhoto = copyContactPhotoByUri(context, lookupUri)
                            }
                        }
                        if (localPhoto.isBlank() && hasContactsPermission(context)) {
                            localPhoto = lookupPhotoByPhone(context, cleaned)
                        }
                        PickedContact(phone = cleaned, name = rawName, photoUri = localPhoto)
                    } else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun lookupPhotoByPhone(context: Context, phone: String): String {
        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phone)
            )
            val cols = arrayOf(
                ContactsContract.PhoneLookup._ID,
                ContactsContract.PhoneLookup.PHOTO_URI,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
            )
            context.contentResolver.query(lookupUri, cols, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val id = c.getLong(0)
                    val pUri = c.getString(1).orEmpty()
                    val tUri = c.getString(2).orEmpty()
                    when {
                        pUri.isNotBlank() -> copyPhotoLocally(context, Uri.parse(pUri))
                        tUri.isNotBlank() -> copyPhotoLocally(context, Uri.parse(tUri))
                        id > 0L -> copyContactPhotoById(context, id)
                        else -> ""
                    }
                } else ""
            } ?: ""
        } catch (_: Exception) {
            ""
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

    private fun copyContactPhotoById(context: Context, contactId: Long): String {
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        return copyContactPhotoByUri(context, uri)
    }

    private fun copyContactPhotoByUri(context: Context, contactUri: Uri): String {
        return try {
            val stream = ContactsContract.Contacts.openContactPhotoInputStream(
                context.contentResolver,
                contactUri,
                true
            ) ?: ContactsContract.Contacts.openContactPhotoInputStream(
                context.contentResolver,
                contactUri,
                false
            ) ?: return ""
            val dir = File(context.filesDir, "contact_photos").apply { mkdirs() }
            val file = File(dir, "contact_${UUID.randomUUID()}.jpg")
            stream.use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            }
            if (file.length() > 0L) Uri.fromFile(file).toString() else ""
        } catch (_: Exception) {
            ""
        }
    }
}
