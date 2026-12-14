package ru.kgu.taskcalendar

import java.time.LocalDate
import java.time.format.DateTimeFormatter


object DateTools {

    private val screenPattern = DateTimeFormatter.ofPattern("dd.MM.yyyy")


    fun toScreen(storedDate: String): String {
        return try {
            LocalDate.parse(storedDate).format(screenPattern)
        } catch (e: Exception) {
            storedDate
        }
    }


    fun parseOrToday(storedDate: String): LocalDate {
        return try {
            LocalDate.parse(storedDate)
        } catch (e: Exception) {
            LocalDate.now()
        }
    }
}