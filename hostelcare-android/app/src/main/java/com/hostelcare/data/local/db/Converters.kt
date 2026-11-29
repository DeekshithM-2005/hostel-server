package com.hostelcare.data.local.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.hostelcare.domain.model.Attachment
import com.hostelcare.domain.model.Comment
import com.hostelcare.domain.model.ComplaintStatus
import com.hostelcare.domain.model.ComplaintType
import com.hostelcare.domain.model.Priority
import com.hostelcare.domain.model.StatusHistory
import java.util.Date

class Converters {

    private val gson = Gson()

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? = value?.let { Date(it) }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? = date?.time

    @TypeConverter
    fun fromComplaintStatus(value: String?): ComplaintStatus? =
        value?.let { runCatching { ComplaintStatus.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun toComplaintStatus(status: ComplaintStatus?): String? = status?.name

    @TypeConverter
    fun fromPriority(value: String?): Priority? =
        value?.let { runCatching { Priority.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun toPriority(priority: Priority?): String? = priority?.name

    @TypeConverter
    fun fromComplaintType(value: String?): ComplaintType? =
        value?.let { runCatching { ComplaintType.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun toComplaintType(type: ComplaintType?): String? = type?.name

    @TypeConverter
    fun fromAttachmentList(attachments: List<Attachment>?): String? =
        attachments?.let { gson.toJson(it) }

    @TypeConverter
    fun toAttachmentList(json: String?): List<Attachment> =
        if (json.isNullOrBlank()) emptyList() else {
            val type = object : TypeToken<List<Attachment>>() {}.type
            runCatching<List<Attachment>> { gson.fromJson(json, type) }.getOrDefault(emptyList())
        }

    @TypeConverter
    fun fromStatusHistoryList(history: List<StatusHistory>?): String? =
        history?.let { gson.toJson(it) }

    @TypeConverter
    fun toStatusHistoryList(json: String?): List<StatusHistory> =
        if (json.isNullOrBlank()) emptyList() else {
            val type = object : TypeToken<List<StatusHistory>>() {}.type
            runCatching<List<StatusHistory>> { gson.fromJson(json, type) }.getOrDefault(emptyList())
        }

    @TypeConverter
    fun fromCommentList(comments: List<Comment>?): String? =
        comments?.let { gson.toJson(it) }

    @TypeConverter
    fun toCommentList(json: String?): List<Comment> =
        if (json.isNullOrBlank()) emptyList() else {
            val type = object : TypeToken<List<Comment>>() {}.type
            runCatching<List<Comment>> { gson.fromJson(json, type) }.getOrDefault(emptyList())
        }
}
