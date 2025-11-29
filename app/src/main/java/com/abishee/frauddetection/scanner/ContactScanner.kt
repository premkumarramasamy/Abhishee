package com.abishee.frauddetection.scanner

import android.content.Context
import android.database.Cursor
import android.provider.ContactsContract
import android.util.Log
import com.abishee.frauddetection.data.ContactInfo
import com.abishee.frauddetection.data.ContactSource

/**
 * Scans phone contacts for analysis
 */
class ContactScanner(private val context: Context) {

    companion object {
        private const val TAG = "ContactScanner"
    }

    /**
     * Scan all phone contacts
     */
    fun scanPhoneContacts(): List<ContactInfo> {
        val contacts = mutableListOf<ContactInfo>()

        try {
            val cursor: Cursor? = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE
                ),
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )

            cursor?.use {
                val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (it.moveToNext()) {
                    try {
                        val id = if (idIndex >= 0) it.getString(idIndex) else ""
                        val name = if (nameIndex >= 0) it.getString(nameIndex) ?: "Unknown" else "Unknown"
                        val phoneNumber = if (numberIndex >= 0) it.getString(numberIndex) ?: "" else ""

                        if (phoneNumber.isNotBlank()) {
                            contacts.add(
                                ContactInfo(
                                    id = id,
                                    name = name,
                                    phoneNumber = phoneNumber,
                                    sources = listOf(ContactSource.PHONE_CONTACTS)
                                )
                            )
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error reading contact", e)
                    }
                }
            }

            Log.d(TAG, "Scanned ${contacts.size} phone contacts")
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning phone contacts", e)
        }

        return contacts
    }

    /**
     * Get contact count without full scan
     */
    fun getContactCount(): Int {
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID),
                null,
                null,
                null
            )
            val count = cursor?.count ?: 0
            cursor?.close()
            count
        } catch (e: Exception) {
            Log.e(TAG, "Error getting contact count", e)
            0
        }
    }
}
